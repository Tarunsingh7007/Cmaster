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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.cmaster.livesubtitles.data.AudioSource
import com.cmaster.livesubtitles.data.PhoneAudioSttMode
import com.cmaster.livesubtitles.data.SessionBus
import com.cmaster.livesubtitles.data.SettingsRepository
import com.cmaster.livesubtitles.engine.TtsSpeaker
import com.cmaster.livesubtitles.service.LiveSubtitleService
import com.cmaster.livesubtitles.ui.InfoDialog
import com.cmaster.livesubtitles.ui.InfoTopic
import com.cmaster.livesubtitles.ui.LanguagePickerSheet
import com.cmaster.livesubtitles.ui.MainScreen
import com.cmaster.livesubtitles.ui.PlansDialog
import com.cmaster.livesubtitles.ui.SignInDialog
import com.cmaster.livesubtitles.ui.SubtitleSettingsSheet
import com.cmaster.livesubtitles.ui.SupportDialog
import com.cmaster.livesubtitles.ui.TranscriptHistoryDialog
import com.cmaster.livesubtitles.ui.TtsSettingsDialog
import com.cmaster.livesubtitles.ui.theme.CmasterTheme

class MainActivity : ComponentActivity() {

    private var hasOverlayPermission = mutableStateOf(false)
    private var pendingStartAfterPermission = false
    private lateinit var previewTts: TtsSpeaker

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val micGranted = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (micGranted && pendingStartAfterPermission) {
            pendingStartAfterPermission = false
            proceedToStartService()
        } else if (!micGranted) {
            pendingStartAfterPermission = false
            Toast.makeText(this, "Microphone permission is required for live captions.", Toast.LENGTH_LONG).show()
        }
    }

    private val mediaProjectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            launchSubtitleService(result.resultCode, result.data)
        } else {
            Toast.makeText(this, "Screen capture cancelled — starting in Acoustic mode.", Toast.LENGTH_SHORT).show()
            launchSubtitleService(0, null)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        previewTts = TtsSpeaker(this)
        refreshOverlayPermission()

        setContent {
            CmasterTheme {
                val settings by SettingsRepository.settings.collectAsState()
                val session by SessionBus.state.collectAsState()
                val overlayAllowed by hasOverlayPermission

                var showSettings by remember { mutableStateOf(false) }
                var showPlans by remember { mutableStateOf(false) }
                var showHistory by remember { mutableStateOf(false) }
                var showTtsDialog by remember { mutableStateOf(false) }
                var showSignIn by remember { mutableStateOf(false) }
                var showSupport by remember { mutableStateOf(false) }
                var activeInfoTopic by remember { mutableStateOf<InfoTopic?>(null) }
                var langPickerMode by remember { mutableStateOf<Boolean?>(null) } // true=source, false=target

                MainScreen(
                    settings = settings,
                    session = session,
                    hasOverlayPermission = overlayAllowed,
                    onSelectSource = { src ->
                        SettingsRepository.update { it.copy(source = src) }
                    },
                    onToggleAdvanced = { v ->
                        SettingsRepository.update { it.copy(advancedTranslator = v) }
                    },
                    onToggleSpeak = { v ->
                        SettingsRepository.update { it.copy(speakTranslations = v) }
                    },
                    onToggleTapThrough = { v ->
                        SettingsRepository.update { it.copy(tapThrough = v) }
                    },
                    onToggleOffline = { v ->
                        SettingsRepository.update { it.copy(offlineMode = v) }
                    },
                    onStartOrStop = {
                        if (session.isRunning) {
                            stopSubtitleService()
                        } else {
                            requestPermissionsAndStart()
                        }
                    },
                    onOpenSettings = { showSettings = true },
                    onOpenPlans = { showPlans = true },
                    onOpenHistory = { showHistory = true },
                    onOpenTtsSettings = { showTtsDialog = true },
                    onOpenInfo = { activeInfoTopic = it },
                    onOpenSourceLang = { langPickerMode = true },
                    onOpenTargetLang = { langPickerMode = false },
                    onSwapLanguages = {
                        SettingsRepository.update { cur ->
                            if (cur.sourceLangCode == "auto") {
                                cur.copy(sourceLangCode = cur.targetLangCode, targetLangCode = "en")
                            } else {
                                cur.copy(sourceLangCode = cur.targetLangCode, targetLangCode = cur.sourceLangCode)
                            }
                        }
                    },
                    onRequestOverlayPermission = { openOverlayPermissionSettings() }
                )

                if (showSettings) {
                    SubtitleSettingsSheet(
                        settings = settings,
                        onUpdate = { transform -> SettingsRepository.update(transform) },
                        onOpenSignIn = { showSignIn = true },
                        onOpenSupport = { showSupport = true },
                        onDismiss = { showSettings = false }
                    )
                }

                langPickerMode?.let { isSource ->
                    LanguagePickerSheet(
                        isSourcePicker = isSource,
                        selectedSourceCode = settings.sourceLangCode,
                        selectedTargetCode = settings.targetLangCode,
                        onSelect = { code ->
                            SettingsRepository.update { cur ->
                                if (isSource) cur.copy(sourceLangCode = code)
                                else cur.copy(targetLangCode = code)
                            }
                        },
                        onSwap = {
                            SettingsRepository.update { cur ->
                                if (cur.sourceLangCode == "auto") {
                                    cur.copy(sourceLangCode = cur.targetLangCode, targetLangCode = "en")
                                } else {
                                    cur.copy(sourceLangCode = cur.targetLangCode, targetLangCode = cur.sourceLangCode)
                                }
                            }
                        },
                        onDismiss = { langPickerMode = null }
                    )
                }

                activeInfoTopic?.let { topic ->
                    InfoDialog(topic = topic, onDismiss = { activeInfoTopic = null })
                }

                if (showTtsDialog) {
                    TtsSettingsDialog(
                        settings = settings,
                        onUpdate = { transform -> SettingsRepository.update(transform) },
                        onTestSpeak = {
                            previewTts.speak(
                                "Hello! This is Cmaster spoken translation.",
                                settings.targetLangCode,
                                settings.ttsRate,
                                settings.ttsPitch
                            )
                        },
                        onDismiss = { showTtsDialog = false }
                    )
                }

                if (showPlans) {
                    PlansDialog(settings = settings, onDismiss = { showPlans = false })
                }

                if (showSignIn) {
                    SignInDialog(
                        currentEmail = settings.signedInEmail,
                        onSave = { mail -> SettingsRepository.update { it.copy(signedInEmail = mail) } },
                        onDismiss = { showSignIn = false }
                    )
                }

                if (showSupport) {
                    SupportDialog(onDismiss = { showSupport = false })
                }

                if (showHistory) {
                    TranscriptHistoryDialog(
                        entries = session.entries,
                        onClear = { SessionBus.clearCaptions() },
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
        previewTts.release()
        super.onDestroy()
    }

    private fun refreshOverlayPermission() {
        hasOverlayPermission.value = Settings.canDrawOverlays(this)
    }

    private fun openOverlayPermissionSettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        runCatching { startActivity(intent) }
    }

    private fun requestPermissionsAndStart() {
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.RECORD_AUDIO)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        if (needed.isNotEmpty()) {
            pendingStartAfterPermission = true
            micPermissionLauncher.launch(needed.toTypedArray())
            return
        }

        proceedToStartService()
    }

    private fun proceedToStartService() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(
                this,
                "Grant 'Display over other apps' so Cmaster subtitles float above videos.",
                Toast.LENGTH_LONG
            ).show()
            openOverlayPermissionSettings()
            // Still allow in-app captions immediately even before overlay permission is toggled!
        }

        val settings = SettingsRepository.settings.value
        val needsProjection = settings.source == AudioSource.PHONE_AUDIO && (
            (settings.phoneAudioSttMode == PhoneAudioSttMode.GEMINI_AUDIO && settings.geminiApiKey.isNotBlank()) ||
                (settings.phoneAudioSttMode == PhoneAudioSttMode.OPENAI_WHISPER && settings.openAiApiKey.isNotBlank())
            )

        if (needsProjection) {
            val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            mediaProjectionLauncher.launch(mpm.createScreenCaptureIntent())
        } else {
            launchSubtitleService(0, null)
        }
    }

    private fun launchSubtitleService(resultCode: Int, projectionData: Intent?) {
        val intent = Intent(this, LiveSubtitleService::class.java).apply {
            action = LiveSubtitleService.ACTION_START
            putExtra(LiveSubtitleService.EXTRA_RESULT_CODE, resultCode)
            if (projectionData != null) {
                putExtra(LiveSubtitleService.EXTRA_PROJECTION_DATA, projectionData)
            }
        }
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopSubtitleService() {
        val intent = Intent(this, LiveSubtitleService::class.java).apply {
            action = LiveSubtitleService.ACTION_STOP
        }
        startService(intent)
    }
}
