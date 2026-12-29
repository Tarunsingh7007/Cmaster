package com.cmaster.livesubtitles.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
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
import com.cmaster.livesubtitles.data.AudioSource
import com.cmaster.livesubtitles.data.DisplayMode
import com.cmaster.livesubtitles.data.PhoneAudioSttMode
import com.cmaster.livesubtitles.data.SessionBus
import com.cmaster.livesubtitles.data.SettingsRepository
import com.cmaster.livesubtitles.data.SubtitleEntry
import com.cmaster.livesubtitles.engine.AudioChunkEncoder
import com.cmaster.livesubtitles.engine.CloudSttEngine
import com.cmaster.livesubtitles.engine.MicRecognizerManager
import com.cmaster.livesubtitles.engine.TranslationEngine
import com.cmaster.livesubtitles.engine.TtsSpeaker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class LiveSubtitleService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val translationEngine = TranslationEngine()
    private val cloudSttEngine = CloudSttEngine()
    private lateinit var ttsSpeaker: TtsSpeaker
    private lateinit var overlayManager: OverlayManager
    private var micManager: MicRecognizerManager? = null

    private var mediaProjection: MediaProjection? = null
    private var audioRecord: AudioRecord? = null
    private var audioCaptureJob: Job? = null
    private var partialTranslateJob: Job? = null
    private var timerJob: Job? = null
    private var autoClearJob: Job? = null
    private var lastActivityMs: Long = 0L

    override fun onCreate() {
        super.onCreate()
        ttsSpeaker = TtsSpeaker(this)
        overlayManager = OverlayManager(
            context = this,
            onStopRequested = { stopSelf() },
            onToggleTapThrough = { toggleTapThrough() },
            onCycleDisplayMode = { cycleDisplayMode() },
            onCycleWidth = { cycleOverlayWidth() }
        )

        // Keep overlay synced reactively with settings & live session updates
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
                toggleTapThrough()
                return START_STICKY
            }

            ACTION_TOGGLE_OVERLAY -> {
                SessionBus.update { it.copy(isOverlayVisible = !it.isOverlayVisible) }
                updateNotification()
                return START_STICKY
            }

            ACTION_START -> {
                val settings = SettingsRepository.settings.value
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
                val projectionData = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_PROJECTION_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_PROJECTION_DATA)
                }

                startAsForeground(settings.source, hasProjection = projectionData != null)
                startSession(settings.source, resultCode, projectionData)
            }
        }
        return START_STICKY
    }

    private fun startAsForeground(source: AudioSource, hasProjection: Boolean) {
        val notification = buildNotification()
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                var fgType = ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                if (source == AudioSource.PHONE_AUDIO && hasProjection) {
                    fgType = fgType or ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                }
                runCatching {
                    startForeground(NOTIF_ID, notification, fgType)
                }.onFailure {
                    val singleType = if (source == AudioSource.PHONE_AUDIO && hasProjection) {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                    } else {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                    }
                    startForeground(NOTIF_ID, notification, singleType)
                }
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && source == AudioSource.PHONE_AUDIO && hasProjection -> {
                startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
            }
            else -> {
                startForeground(NOTIF_ID, notification)
            }
        }
    }

    private fun startSession(
        source: AudioSource,
        resultCode: Int,
        projectionData: Intent?
    ) {
        stopCaptureOnly()
        val settings = SettingsRepository.settings.value
        lastActivityMs = System.currentTimeMillis()

        SessionBus.update {
            it.copy(
                isRunning = true,
                activeSource = source,
                statusText = if (source == AudioSource.PHONE_AUDIO) "Capturing phone audio…" else "Listening to microphone…",
                isTapThroughActive = settings.tapThrough,
                isOverlayVisible = true,
                errorBanner = null,
                elapsedSeconds = 0
            )
        }
        overlayManager.show()
        startTimers()

        if (source == AudioSource.PHONE_AUDIO) {
            val canUseDirectAi = (settings.phoneAudioSttMode == PhoneAudioSttMode.GEMINI_AUDIO && settings.geminiApiKey.isNotBlank()) ||
                (settings.phoneAudioSttMode == PhoneAudioSttMode.OPENAI_WHISPER && settings.openAiApiKey.isNotBlank())

            if (canUseDirectAi && projectionData != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startPhoneAudioCapture(resultCode, projectionData)
            } else {
                // Free no-key mode: gracefully run Acoustic Loopback via SpeechRecognizer
                if (!canUseDirectAi && settings.phoneAudioSttMode != PhoneAudioSttMode.SPEAKER_LOOPBACK) {
                    SessionBus.update {
                        it.copy(
                            statusText = "No API key set — using Acoustic Free mode",
                            errorBanner = "Add a Gemini or OpenAI key in Settings for silent internal audio."
                        )
                    }
                } else {
                    SessionBus.update {
                        it.copy(statusText = "Acoustic mode — listening to device audio")
                    }
                }
                startMicrophoneCapture()
            }
        } else {
            startMicrophoneCapture()
        }
    }

    private fun startMicrophoneCapture() {
        val settings = SettingsRepository.settings.value
        val mgr = MicRecognizerManager(
            context = this,
            onPartial = { partial ->
                lastActivityMs = System.currentTimeMillis()
                SessionBus.update { it.copy(partialOriginal = partial, statusText = "Hearing speech…") }
                schedulePartialTranslation(partial)
            },
            onFinal = { text, speakerId ->
                lastActivityMs = System.currentTimeMillis()
                partialTranslateJob?.cancel()
                handleFinalTranscript(text, speakerId)
            },
            onStatus = { status ->
                SessionBus.update { it.copy(statusText = status) }
            },
            onError = { err ->
                SessionBus.update { it.copy(errorBanner = err, statusText = err) }
            }
        )
        micManager = mgr
        mgr.start(settings.sourceLangCode, settings.offlineMode)
    }

    @SuppressLint("MissingPermission")
    private fun startPhoneAudioCapture(resultCode: Int, projectionData: Intent) {
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val projection = runCatching { mpm.getMediaProjection(resultCode, projectionData) }.getOrNull()
        if (projection == null) {
            SessionBus.update {
                it.copy(
                    errorBanner = "Screen capture permission wasn't granted. Falling back to mic mode.",
                    statusText = "Falling back to microphone…"
                )
            }
            startMicrophoneCapture()
            return
        }

        // Android 14+ requires registering a callback before creating AudioPlaybackCapture
        projection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                if (SessionBus.state.value.isRunning) {
                    SessionBus.update { it.copy(statusText = "Phone audio projection stopped") }
                    stopSelf()
                }
            }
        }, mainHandler)

        mediaProjection = projection

        val captureConfig = AudioPlaybackCaptureConfiguration.Builder(projection)
            .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
            .addMatchingUsage(AudioAttributes.USAGE_GAME)
            .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
            .build()

        val sampleRate = 16000
        val audioFormat = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
            .build()

        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val record = runCatching {
            AudioRecord.Builder()
                .setAudioFormat(audioFormat)
                .setBufferSizeInBytes(minBuf * 2)
                .setAudioPlaybackCaptureConfig(captureConfig)
                .build()
        }.getOrNull()

        if (record == null || record.state != AudioRecord.STATE_INITIALIZED) {
            SessionBus.update {
                it.copy(
                    errorBanner = "Internal audio capture unavailable on this stream. Using acoustic mode.",
                    statusText = "Acoustic mode active"
                )
            }
            startMicrophoneCapture()
            return
        }

        audioRecord = record
        val encoder = AudioChunkEncoder(sampleRate = sampleRate)

        audioCaptureJob = scope.launch(Dispatchers.IO) {
            runCatching { record.startRecording() }.onFailure {
                SessionBus.update { s ->
                    s.copy(errorBanner = "Audio capture failed to start.", statusText = "Capture error")
                }
                return@launch
            }
            SessionBus.update { it.copy(statusText = "Listening to internal phone audio…") }

            val buf = ByteArray(3200) // ~100ms chunks at 16kHz 16-bit mono
            while (isActive) {
                val read = record.read(buf, 0, buf.size)
                if (read > 0) {
                    val wav = encoder.feed(buf, read)
                    if (wav != null) {
                        lastActivityMs = System.currentTimeMillis()
                        launch { processWavChunk(wav) }
                    }
                } else {
                    delay(20)
                }
            }
        }
    }

    private suspend fun processWavChunk(wavBytes: ByteArray) {
        val settings = SettingsRepository.settings.value
        val result = runCatching {
            cloudSttEngine.transcribeWav(wavBytes, settings)
        }.onFailure { err ->
            SessionBus.update {
                it.copy(errorBanner = "Cloud STT error: ${err.message?.take(60)}")
            }
        }.getOrNull() ?: return

        if (result.originalText.isBlank()) return
        SessionBus.update { it.copy(errorBanner = null) }

        val finalTranslated = if (result.translatedText.isNotBlank()) {
            result.translatedText
        } else {
            translationEngine.translate(
                text = result.originalText,
                sourceLang = result.detectedLang.ifBlank { settings.sourceLangCode },
                targetLang = settings.targetLangCode,
                settings = settings
            ).translatedText
        }

        SessionBus.addFinalEntry(
            SubtitleEntry(
                originalText = result.originalText,
                translatedText = finalTranslated,
                speakerId = 1,
                detectedLang = result.detectedLang,
                isFinal = true
            )
        )

        if (settings.speakTranslations && finalTranslated.isNotBlank()) {
            ttsSpeaker.speak(finalTranslated, settings.targetLangCode, settings.ttsRate, settings.ttsPitch)
        }
    }

    private fun schedulePartialTranslation(partialText: String) {
        partialTranslateJob?.cancel()
        val settings = SettingsRepository.settings.value
        if (settings.displayMode == com.cmaster.livesubtitles.data.DisplayMode.ORIGINAL) return

        partialTranslateJob = scope.launch {
            delay(320L)
            val res = translationEngine.translate(
                text = partialText,
                sourceLang = settings.sourceLangCode,
                targetLang = settings.targetLangCode,
                settings = settings
            )
            SessionBus.update { cur ->
                if (cur.partialOriginal == partialText) {
                    cur.copy(
                        partialTranslation = res.translatedText,
                        detectedSourceLang = res.detectedSourceLang.ifBlank { cur.detectedSourceLang }
                    )
                } else cur
            }
        }
    }

    private fun handleFinalTranscript(text: String, speakerId: Int) {
        val settings = SettingsRepository.settings.value
        scope.launch {
            val translated = if (settings.displayMode == com.cmaster.livesubtitles.data.DisplayMode.ORIGINAL) {
                ""
            } else {
                val res = translationEngine.translate(
                    text = text,
                    sourceLang = settings.sourceLangCode,
                    targetLang = settings.targetLangCode,
                    settings = settings
                )
                res.translatedText
            }

            SessionBus.addFinalEntry(
                SubtitleEntry(
                    originalText = text,
                    translatedText = translated,
                    speakerId = speakerId,
                    detectedLang = if (settings.sourceLangCode != "auto") settings.sourceLangCode else "",
                    isFinal = true
                )
            )

            if (settings.speakTranslations && translated.isNotBlank()) {
                ttsSpeaker.speak(translated, settings.targetLangCode, settings.ttsRate, settings.ttsPitch)
            }
        }
    }

    private fun startTimers() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (isActive) {
                delay(1000L)
                SessionBus.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
            }
        }

        autoClearJob?.cancel()
        autoClearJob = scope.launch {
            while (isActive) {
                delay(1000L)
                val clearSec = SettingsRepository.settings.value.autoClearSeconds
                if (clearSec > 0 && lastActivityMs > 0) {
                    val idleMs = System.currentTimeMillis() - lastActivityMs
                    val st = SessionBus.state.value
                    if (idleMs >= clearSec * 1000L && (st.entries.isNotEmpty() || st.partialOriginal.isNotBlank())) {
                        SessionBus.update {
                            it.copy(partialOriginal = "", partialTranslation = "", entries = emptyList())
                        }
                    }
                }
            }
        }
    }

    private fun toggleTapThrough() {
        SettingsRepository.update { it.copy(tapThrough = !it.tapThrough) }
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
                cur.overlayWidthDp < 280 -> 328
                cur.overlayWidthDp < 360 -> 384
                else -> 252
            }
            cur.copy(overlayWidthDp = next)
        }
    }

    private fun updateNotification() {
        val nm = getSystemService(NotificationManager::class.java)
        nm?.notify(NOTIF_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val settings = SettingsRepository.settings.value
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, LiveSubtitleService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val tapIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, LiveSubtitleService::class.java).apply { action = ACTION_TOGGLE_TAP_THROUGH },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val hideIntent = PendingIntent.getService(
            this,
            3,
            Intent(this, LiveSubtitleService::class.java).apply { action = ACTION_TOGGLE_OVERLAY },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentText = if (settings.source == AudioSource.PHONE_AUDIO) {
            getString(R.string.notif_running_phone)
        } else {
            getString(R.string.notif_running_mic)
        }

        val tapLabel = if (settings.tapThrough) {
            getString(R.string.action_tap_through_off)
        } else {
            getString(R.string.action_tap_through_on)
        }

        return NotificationCompat.Builder(this, CmasterApp.CHANNEL_LIVE_SUBTITLES)
            .setSmallIcon(R.drawable.ic_stat_cc)
            .setContentTitle(getString(R.string.notif_running_title))
            .setContentText(contentText)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, tapLabel, tapIntent)
            .addAction(0, getString(R.string.action_toggle_overlay), hideIntent)
            .addAction(0, getString(R.string.action_stop), stopIntent)
            .build()
    }

    private fun stopCaptureOnly() {
        partialTranslateJob?.cancel()
        audioCaptureJob?.cancel()
        micManager?.stop()
        micManager = null

        runCatching {
            audioRecord?.stop()
            audioRecord?.release()
        }
        audioRecord = null

        runCatching { mediaProjection?.stop() }
        mediaProjection = null
    }

    override fun onDestroy() {
        stopCaptureOnly()
        timerJob?.cancel()
        autoClearJob?.cancel()
        overlayManager.remove()
        ttsSpeaker.release()
        SessionBus.update {
            it.copy(
                isRunning = false,
                statusText = "Ready",
                partialOriginal = "",
                partialTranslation = "",
                isTapThroughActive = false
            )
        }
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val NOTIF_ID = 4401
        const val ACTION_START = "com.cmaster.livesubtitles.START"
        const val ACTION_STOP = "com.cmaster.livesubtitles.STOP"
        const val ACTION_TOGGLE_TAP_THROUGH = "com.cmaster.livesubtitles.TOGGLE_TAP"
        const val ACTION_TOGGLE_OVERLAY = "com.cmaster.livesubtitles.TOGGLE_OVERLAY"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_PROJECTION_DATA = "projection_data"
    }
}
