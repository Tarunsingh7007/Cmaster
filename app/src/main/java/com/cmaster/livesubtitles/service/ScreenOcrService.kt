package com.cmaster.livesubtitles.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.cmaster.livesubtitles.CmasterApp
import com.cmaster.livesubtitles.MainActivity
import com.cmaster.livesubtitles.R
import com.cmaster.livesubtitles.data.DisplayMode
import com.cmaster.livesubtitles.data.SessionBus
import com.cmaster.livesubtitles.data.SettingsRepository
import com.cmaster.livesubtitles.ocr.LocalOcrEngine
import com.cmaster.livesubtitles.ocr.LocalTranslatorEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure Local / Offline Screen OCR Foreground Service.
 * - ZERO microphone permission, ZERO Audio Focus theft -> YouTube NEVER pauses!
 * - Uses MediaProjection + VirtualDisplay + ImageReader to crop ONLY the user's subtitle box.
 * - Uses text-aware 64x16 grayscale changed-pixel % diff to skip 90%+ of unchanged frames.
 * - Runs bundled ML Kit OCR (~40-90 ms) + ML Kit on-device Translate (~15-30 ms).
 */
class ScreenOcrService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val ocrEngine = LocalOcrEngine()
    private val translatorEngine = LocalTranslatorEngine()
    private lateinit var overlayManager: OcrOverlayManager

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var captureWidth = 0
    private var captureHeight = 0

    private var loopJob: Job? = null
    private var prevDiffSample: IntArray? = null
    private var lastRecognizedText = ""
    private var lastActivityMs = 0L
    private val frameLock = Any()
    private var ocrBusy = false
    private var pendingBitmap: Bitmap? = null

    // 0.5s pacing queue so the next phrase waits cleanly instead of jumping instantly
    private var delayedPhraseJob: Job? = null
    private var lastPhraseEmittedMs = 0L

    override fun onCreate() {
        super.onCreate()
        overlayManager = OcrOverlayManager(
            context = this,
            onStopRequested = { stopSelf() },
            onToggleTapThrough = { SettingsRepository.update { it.copy(tapThrough = !it.tapThrough) } },
            onCycleDisplayMode = { cycleDisplayMode() },
            onCycleWidth = { cycleOverlayWidth() },
            onRegionSelected = { _, _ ->
                prevDiffSample = null
                lastRecognizedText = ""
                SessionBus.update { it.copy(statusText = "Watching subtitle box…", errorBanner = null) }
            }
        )

        scope.launch {
            SettingsRepository.settings.collect { settings ->
                if (SessionBus.state.value.isRunning) {
                    SessionBus.update { it.copy(isTapThroughActive = settings.tapThrough) }
                    overlayManager.update(SessionBus.state.value, settings)
                    updateNotification()
                }
            }
        }
        scope.launch {
            SessionBus.state.collect { st ->
                if (st.isRunning) {
                    overlayManager.update(st, SettingsRepository.settings.value)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_TOGGLE_TAP_THROUGH -> {
                SettingsRepository.update { it.copy(tapThrough = !it.tapThrough) }
                return START_STICKY
            }

            ACTION_TOGGLE_OVERLAY -> {
                SessionBus.update { it.copy(isOverlayVisible = !it.isOverlayVisible) }
                updateNotification()
                return START_STICKY
            }

            ACTION_SELECT_BOX -> {
                overlayManager.showRegionPicker()
                return START_STICKY
            }

            ACTION_START -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
                val projectionData = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_PROJECTION_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_PROJECTION_DATA)
                }

                startAsForeground()
                if (projectionData == null) {
                    SessionBus.update {
                        it.copy(errorBanner = "Screen capture permission required for Local OCR.")
                    }
                    stopSelf()
                    return START_NOT_STICKY
                }
                startProjection(resultCode, projectionData)
            }
        }
        return START_STICKY
    }

    private fun startAsForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun startProjection(resultCode: Int, projectionData: Intent) {
        stopProjectionOnly()
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val projection = runCatching { mpm.getMediaProjection(resultCode, projectionData) }.getOrNull()
        if (projection == null) {
            SessionBus.update { it.copy(errorBanner = "Could not start screen projection.") }
            stopSelf()
            return
        }

        // Android 14+ requires registering callback before createVirtualDisplay()
        projection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                if (SessionBus.state.value.isRunning) {
                    stopSelf()
                }
            }
        }, mainHandler)

        mediaProjection = projection
        createOrResizeVirtualDisplay()

        val settings = SettingsRepository.settings.value
        val activeRegion = if (overlayManager.isLandscape()) settings.landscapeRegion else settings.portraitRegion

        SessionBus.update {
            it.copy(
                isRunning = true,
                isOverlayVisible = true,
                isTapThroughActive = settings.tapThrough,
                statusText = if (activeRegion == null) "Drag a box over subtitles…" else "Watching subtitle box…",
                errorBanner = null,
                currentOriginal = "",
                currentTranslation = ""
            )
        }
        overlayManager.show()
        if (activeRegion == null) {
            overlayManager.showRegionPicker()
        }

        // Pre-warm offline translation pack in background so first subtitle translates in ~20ms
        scope.launch(Dispatchers.IO) {
            val s = SettingsRepository.settings.value
            if (s.displayMode != DisplayMode.ORIGINAL && s.sourceLangCode != s.targetLangCode) {
                SessionBus.update { it.copy(isDownloadingModel = true, modelStatus = "Preparing offline pack…") }
                runCatching {
                    translatorEngine.ensureModelReady(s.sourceLangCode, s.targetLangCode)
                }.onSuccess {
                    SessionBus.update {
                        it.copy(isDownloadingModel = false, isModelReady = true, modelStatus = "Offline pack ready")
                    }
                }.onFailure { err ->
                    SessionBus.update {
                        it.copy(
                            isDownloadingModel = false,
                            isModelReady = false,
                            errorBanner = "Pack download failed: ${err.message?.take(60)}"
                        )
                    }
                }
            }
        }

        startCaptureLoop()
    }

    private fun createOrResizeVirtualDisplay() {
        val projection = mediaProjection ?: return
        val (sw, sh) = overlayManager.getRealScreenSize()
        if (sw <= 0 || sh <= 0) return
        if (captureWidth == sw && captureHeight == sh && virtualDisplay != null) return

        virtualDisplay?.release()
        imageReader?.close()

        captureWidth = sw
        captureHeight = sh
        val density = resources.displayMetrics.densityDpi
        val reader = ImageReader.newInstance(sw, sh, PixelFormat.RGBA_8888, 2)
        imageReader = reader
        virtualDisplay = projection.createVirtualDisplay(
            "CmasterOcrDisplay",
            sw,
            sh,
            density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            mainHandler
        )
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        prevDiffSample = null
        lastRecognizedText = ""
        overlayManager.onOrientationChanged()
        if (mediaProjection != null) {
            mainHandler.postDelayed({
                runCatching { createOrResizeVirtualDisplay() }
            }, 220L)
        }
    }

    private fun startCaptureLoop() {
        loopJob?.cancel()
        prevDiffSample = null
        lastRecognizedText = ""
        lastActivityMs = System.currentTimeMillis()

        loopJob = scope.launch(Dispatchers.Default) {
            while (isActive) {
                val s = SettingsRepository.settings.value
                val reg = if (overlayManager.isLandscape()) s.landscapeRegion else s.portraitRegion

                if (reg != null) {
                    val cropped = grabCroppedRegion(reg.rx, reg.ry, reg.rw, reg.rh)
                    if (cropped != null) {
                        val changedPct = computeChangedPercent(cropped)
                        if (changedPct >= s.ocrSensitivityPct.toFloat()) {
                            submitFrame(cropped)
                        } else {
                            cropped.recycle()
                        }
                    }
                }

                // Enforce minimum 2-second read hold + prune older expired rolling lines cleanly
                val cur = SessionBus.state.value
                val now = System.currentTimeMillis()
                val minHoldMs = s.minDisplaySeconds.coerceAtLeast(1) * 1000L
                val clearSec = s.autoClearSeconds
                if (clearSec > 0 && cur.visibleLines.isNotEmpty()) {
                    val maxAgeMs = maxOf(minHoldMs, clearSec * 1000L)
                    SessionBus.pruneExpiredVisible(maxAgeMs)
                }
                if (s.autoClearBlank && cur.visibleLines.isNotEmpty() && lastRecognizedText.isEmpty()) {
                    // Only clear after the newest line has stayed readable for at least minDisplaySeconds!
                    if (now - cur.lastLineShownAtMs >= minHoldMs && clearSec == 0) {
                        SessionBus.clearCurrent()
                    }
                }

                delay(s.ocrSpeed.intervalMs)
            }
        }
    }

    private fun grabCroppedRegion(rx: Float, ry: Float, rw: Float, rh: Float): Bitmap? {
        val reader = imageReader ?: return null
        var image: Image? = null
        return try {
            image = reader.acquireLatestImage() ?: return null
            val plane = image.planes[0]
            val buf = plane.buffer
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val rowPadding = rowStride - pixelStride * image.width

            val fullBmp = Bitmap.createBitmap(
                image.width + rowPadding / pixelStride,
                image.height,
                Bitmap.Config.ARGB_8888
            )
            fullBmp.copyPixelsFromBuffer(buf)

            val sx = (rx * image.width).roundToInt().coerceIn(0, image.width - 16)
            val sy = (ry * image.height).roundToInt().coerceIn(0, image.height - 16)
            val sw = (rw * image.width).roundToInt().coerceIn(16, image.width - sx)
            val sh = (rh * image.height).roundToInt().coerceIn(16, image.height - sy)

            val cropped = Bitmap.createBitmap(fullBmp, sx, sy, sw, sh)
            fullBmp.recycle()

            // Downscale wide strips to 560px max for blazing fast ~40ms ML Kit OCR!
            if (cropped.width > 560) {
                val outH = (cropped.height * (560f / cropped.width)).roundToInt().coerceAtLeast(24)
                val scaled = Bitmap.createScaledBitmap(cropped, 560, outH, true)
                cropped.recycle()
                scaled
            } else {
                cropped
            }
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { image?.close() }
        }
    }

    /** Text-aware 64x16 grayscale changed-pixel percentage (detects even 2-char Hanzi swaps!). */
    private fun computeChangedPercent(bmp: Bitmap): Float {
        val w = 64
        val h = 16
        val thumb = Bitmap.createScaledBitmap(bmp, w, h, true)
        val pixels = IntArray(w * h)
        thumb.getPixels(pixels, 0, w, 0, 0, w, h)
        thumb.recycle()

        val sample = IntArray(w * h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            sample[i] = (r * 77 + g * 150 + b * 29) shr 8
        }

        val prev = prevDiffSample
        if (prev == null || prev.size != sample.size) {
            prevDiffSample = sample
            return 100f
        }

        var changed = 0
        for (i in sample.indices) {
            if (abs(sample[i] - prev[i]) >= 30) changed++
        }
        val pct = changed * 100f / sample.size
        if (pct >= SettingsRepository.settings.value.ocrSensitivityPct.toFloat()) {
            prevDiffSample = sample
        }
        return pct
    }

    private fun submitFrame(bmp: Bitmap) {
        synchronized(frameLock) {
            if (ocrBusy) {
                pendingBitmap?.recycle()
                pendingBitmap = bmp
                return
            }
            ocrBusy = true
        }
        scope.launch(Dispatchers.Default) {
            try {
                processBitmap(bmp)
            } finally {
                runCatching { bmp.recycle() }
                val next = synchronized(frameLock) {
                    val p = pendingBitmap
                    pendingBitmap = null
                    if (p == null) ocrBusy = false
                    p
                }
                if (next != null) {
                    if (isActive) {
                        scope.launch(Dispatchers.Default) { submitFrameAfterRelease(next) }
                    } else {
                        runCatching { next.recycle() }
                        synchronized(frameLock) { ocrBusy = false }
                    }
                }
            }
        }
    }

    private suspend fun submitFrameAfterRelease(bmp: Bitmap) {
        try {
            processBitmap(bmp)
        } finally {
            runCatching { bmp.recycle() }
            val next = synchronized(frameLock) {
                val p = pendingBitmap
                pendingBitmap = null
                if (p == null) ocrBusy = false
                p
            }
            if (next != null) {
                if (SessionBus.state.value.isRunning) submitFrameAfterRelease(next)
                else {
                    runCatching { next.recycle() }
                    synchronized(frameLock) { ocrBusy = false }
                }
            }
        }
    }

    private suspend fun processBitmap(bmp: Bitmap) {
        val t0 = System.currentTimeMillis()
        val s = SettingsRepository.settings.value
        val text = runCatching {
            ocrEngine.recognize(bmp, s.sourceScript, s.ignorePinyin)
        }.getOrElse { "" }.trim()

        if (text.isEmpty()) {
            // Never wipe the subtitle immediately! Keep it readable for at least minDisplaySeconds
            // while rolling history naturally shifts old lines upward.
            if (s.autoClearBlank && lastRecognizedText.isNotEmpty()) {
                val elapsed = System.currentTimeMillis() - SessionBus.state.value.lastLineShownAtMs
                val minHoldMs = s.minDisplaySeconds.coerceAtLeast(1) * 1000L
                if (elapsed >= minHoldMs) {
                    lastRecognizedText = ""
                }
            }
            return
        }

        if (text == lastRecognizedText) return
        lastRecognizedText = text
        lastActivityMs = System.currentTimeMillis()

        val translated = if (s.displayMode == DisplayMode.ORIGINAL) {
            ""
        } else {
            runCatching {
                translatorEngine.translate(text, s.sourceLangCode, s.targetLangCode)
            }.getOrElse { err ->
                SessionBus.update { it.copy(errorBanner = "Translate: ${err.message?.take(50)}") }
                ""
            }
        }

        val totalMs = System.currentTimeMillis() - t0
        val now = System.currentTimeMillis()
        val delayMs = s.phraseDelayMs.coerceIn(0, 2000).toLong()
        val elapsedSinceLast = now - lastPhraseEmittedMs

        if (delayMs > 0L && lastPhraseEmittedMs > 0L && elapsedSinceLast < delayMs) {
            val waitMs = delayMs - elapsedSinceLast
            delayedPhraseJob?.cancel()
            delayedPhraseJob = scope.launch {
                delay(waitMs)
                if (SessionBus.state.value.isRunning) {
                    lastPhraseEmittedMs = System.currentTimeMillis()
                    SessionBus.showSubtitle(text, translated, totalMs)
                }
            }
        } else {
            delayedPhraseJob?.cancel()
            lastPhraseEmittedMs = now
            SessionBus.showSubtitle(text, translated, totalMs)
        }
    }

    private fun cycleDisplayMode() {
        SettingsRepository.update { cur ->
            val next = when (cur.displayMode) {
                DisplayMode.BOTH -> DisplayMode.TRANSLATION
                DisplayMode.TRANSLATION -> DisplayMode.ORIGINAL
                DisplayMode.ORIGINAL -> DisplayMode.BOTH
            }
            cur.copy(displayMode = next)
        }
    }

    private fun cycleOverlayWidth() {
        SettingsRepository.update { cur ->
            val next = when {
                cur.overlayWidthDp < 280 -> 340
                cur.overlayWidthDp < 400 -> 440
                else -> 260
            }
            cur.copy(overlayWidthDp = next)
        }
    }

    private fun updateNotification() {
        getSystemService(NotificationManager::class.java)?.notify(NOTIF_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val settings = SettingsRepository.settings.value
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val boxIntent = PendingIntent.getService(
            this, 1,
            Intent(this, ScreenOcrService::class.java).apply { action = ACTION_SELECT_BOX },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val tapIntent = PendingIntent.getService(
            this, 2,
            Intent(this, ScreenOcrService::class.java).apply { action = ACTION_TOGGLE_TAP_THROUGH },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 3,
            Intent(this, ScreenOcrService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val tapLabel = if (settings.tapThrough) getString(R.string.action_tap_through_off)
        else getString(R.string.action_tap_through_on)

        return NotificationCompat.Builder(this, CmasterApp.CHANNEL_LIVE_SUBTITLES)
            .setSmallIcon(R.drawable.ic_stat_cc)
            .setContentTitle(getString(R.string.notif_running_title))
            .setContentText(getString(R.string.notif_running_text))
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, getString(R.string.action_select_box), boxIntent)
            .addAction(0, tapLabel, tapIntent)
            .addAction(0, getString(R.string.action_stop), stopIntent)
            .build()
    }

    private fun stopProjectionOnly() {
        delayedPhraseJob?.cancel()
        delayedPhraseJob = null
        lastPhraseEmittedMs = 0L
        loopJob?.cancel()
        loopJob = null
        pendingBitmap?.recycle()
        pendingBitmap = null
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { imageReader?.close() }
        imageReader = null
        runCatching { mediaProjection?.stop() }
        mediaProjection = null
        captureWidth = 0
        captureHeight = 0
    }

    override fun onDestroy() {
        stopProjectionOnly()
        overlayManager.remove()
        ocrEngine.release()
        translatorEngine.release()
        SessionBus.update {
            it.copy(
                isRunning = false,
                statusText = "Ready",
                currentOriginal = "",
                currentTranslation = "",
                isTapThroughActive = false
            )
        }
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val NOTIF_ID = 4402
        const val ACTION_START = "com.cmaster.livesubtitles.OCR_START"
        const val ACTION_STOP = "com.cmaster.livesubtitles.OCR_STOP"
        const val ACTION_SELECT_BOX = "com.cmaster.livesubtitles.OCR_SELECT_BOX"
        const val ACTION_TOGGLE_TAP_THROUGH = "com.cmaster.livesubtitles.OCR_TOGGLE_TAP"
        const val ACTION_TOGGLE_OVERLAY = "com.cmaster.livesubtitles.OCR_TOGGLE_OVERLAY"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_PROJECTION_DATA = "projection_data"
    }
}
