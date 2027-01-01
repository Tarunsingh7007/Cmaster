package com.cmaster.livesubtitles

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.cmaster.livesubtitles.data.SessionBus
import com.cmaster.livesubtitles.data.SettingsRepository
import com.cmaster.livesubtitles.ocr.LocalTranslatorEngine
import com.cmaster.livesubtitles.service.ScreenOcrService
import com.cmaster.livesubtitles.ui.MainScreen
import com.cmaster.livesubtitles.ui.ScriptPickerSheet
import com.cmaster.livesubtitles.ui.SubtitleSettingsSheet
import com.cmaster.livesubtitles.ui.TargetLanguageSheet
import com.cmaster.livesubtitles.ui.TranscriptHistoryDialog
import com.cmaster.livesubtitles.ui.theme.CmasterTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var hasOverlayPermission = mutableStateOf(false)
    private val modelChecker = LocalTranslatorEngine()

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        launchScreenCaptureConsent()
    }

    private val mediaProjectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val intent = Intent(this, ScreenOcrService::class.java).apply {
                action = ScreenOcrService.ACTION_START
                putExtra(ScreenOcrService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(ScreenOcrService.EXTRA_PROJECTION_DATA, result.data)
            }
            ContextCompat.startForegroundService(this, intent)
        } else {
            Toast.makeText(this, "Screen capture cancelled.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        refreshOverlayPermission()

        setContent {
            CmasterTheme {
                val settings by SettingsRepository.settings.collectAsState()
                val session by SessionBus.state.collectAsState()
                val overlayAllowed by hasOverlayPermission

                var showSettings by remember { mutableStateOf(false) }
                var showScriptPicker by remember { mutableStateOf(false) }
                var showTargetPicker by remember { mutableStateOf(false) }
                var showHistory by remember { mutableStateOf(false) }

                LaunchedEffect(settings.sourceLangCode, settings.targetLangCode) {
                    checkOfflinePack(settings.sourceLangCode, settings.targetLangCode)
                }

                MainScreen(
                    settings = settings,
                    session = session,
                    hasOverlayPermission = overlayAllowed,
                    onToggleIgnorePinyin = { v -> SettingsRepository.update { it.copy(ignorePinyin = v) } },
                    onToggleShowBox = { v -> SettingsRepository.update { it.copy(showOcrBox = v) } },
                    onToggleTapThrough = { v -> SettingsRepository.update { it.copy(tapThrough = v) } },
                    onToggleAutoClearBlank = { v -> SettingsRepository.update { it.copy(autoClearBlank = v) } },
                    onStartOrStop = {
                        if (session.isRunning) {
                            startService(Intent(this, ScreenOcrService::class.java).apply {
                                action = ScreenOcrService.ACTION_STOP
                            })
                        } else {
                            requestPermissionsAndStart()
                        }
                    },
                    onSelectBoxNow = {
                        startService(Intent(this, ScreenOcrService::class.java).apply {
                            action = ScreenOcrService.ACTION_SELECT_BOX
                        })
                    },
                    onDownloadPack = {
                        downloadOfflinePack(settings.sourceLangCode, settings.targetLangCode)
                    },
                    onOpenSettings = { showSettings = true },
                    onOpenHistory = { showHistory = true },
                    onOpenSourceScript = { showScriptPicker = true },
                    onOpenTargetLang = { showTargetPicker = true },
                    onRequestOverlayPermission = { openOverlayPermissionSettings() }
                )

                if (showSettings) {
                    SubtitleSettingsSheet(
                        settings = settings,
                        onUpdate = { transform -> SettingsRepository.update(transform) },
                        onResetSavedBoxes = {
                            SettingsRepository.update { it.copy(portraitRegion = null, landscapeRegion = null) }
                            Toast.makeText(this, "Saved boxes cleared.", Toast.LENGTH_SHORT).show()
                        },
                        onDismiss = { showSettings = false }
                    )
                }

                if (showScriptPicker) {
                    ScriptPickerSheet(
                        selected = settings.sourceScript,
                        onSelect = { script ->
                            SettingsRepository.update {
                                it.copy(sourceScript = script, sourceLangCode = script.translateCode)
                            }
                        },
                        onDismiss = { showScriptPicker = false }
                    )
                }

                if (showTargetPicker) {
                    TargetLanguageSheet(
                        selectedCode = settings.targetLangCode,
                        onSelect = { code -> SettingsRepository.update { it.copy(targetLangCode = code) } },
                        onDismiss = { showTargetPicker = false }
                    )
                }

                if (showHistory) {
                    TranscriptHistoryDialog(
                        entries = session.entries,
                        onClear = { SessionBus.clearHistory() },
                        onDismiss = { showHistory = false }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshOverlayPermission()
    }

    override fun onDestroy() {
        modelChecker.release()
        super.onDestroy()
    }

    private fun checkOfflinePack(src: String, tgt: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            val ready = runCatching { modelChecker.areModelsDownloaded(src, tgt) }.getOrDefault(false)
            SessionBus.update {
                it.copy(
                    isModelReady = ready,
                    modelStatus = if (ready) "Offline pack ready" else "Pack download needed"
                )
            }
        }
    }

    private fun downloadOfflinePack(src: String, tgt: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            SessionBus.update { it.copy(isDownloadingModel = true, errorBanner = null) }
            runCatching {
                modelChecker.ensureModelReady(src, tgt)
            }.onSuccess {
                SessionBus.update { it.copy(isDownloadingModel = false, isModelReady = true, errorBanner = null) }
            }.onFailure { err ->
                SessionBus.update {
                    it.copy(
                        isDownloadingModel = false,
                        isModelReady = false,
                        errorBanner = "Download failed: ${err.message?.take(60)}"
                    )
                }
            }
        }
    }

    private fun refreshOverlayPermission() {
        hasOverlayPermission.value = Settings.canDrawOverlays(this)
    }

    private fun openOverlayPermissionSettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
    }

    private fun requestPermissionsAndStart() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Enable 'Display over other apps' first.", Toast.LENGTH_LONG).show()
            openOverlayPermissionSettings()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        launchScreenCaptureConsent()
    }

    private fun launchScreenCaptureConsent() {
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        mediaProjectionLauncher.launch(mpm.createScreenCaptureIntent())
    }
}
