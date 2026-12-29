package com.cmaster.livesubtitles.engine

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.cmaster.livesubtitles.data.Languages
import java.util.Locale

/**
 * Continuous streaming SpeechRecognizer manager for Microphone mode
 * (and free no-key Acoustic Loopback mode for Phone Audio).
 */
class MicRecognizerManager(
    private val context: Context,
    private val onPartial: (String) -> Unit,
    private val onFinal: (text: String, speakerId: Int) -> Unit,
    private val onStatus: (String) -> Unit,
    private val onError: (String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var running = false
    private var langCode = "auto"
    private var preferOffline = false
    private var lastFinalTimestamp = 0L
    private var currentSpeakerId = 1
    private var restartScheduled = false

    fun start(sourceLangCode: String, offline: Boolean) {
        langCode = sourceLangCode
        preferOffline = offline
        running = true
        mainHandler.post { initAndListen() }
    }

    fun updateLanguage(sourceLangCode: String, offline: Boolean) {
        langCode = sourceLangCode
        preferOffline = offline
        if (running) {
            mainHandler.post {
                stopInternal()
                scheduleRestart(180L)
            }
        }
    }

    fun stop() {
        running = false
        mainHandler.post {
            mainHandler.removeCallbacksAndMessages(null)
            restartScheduled = false
            stopInternal()
        }
    }

    private fun stopInternal() {
        runCatching {
            recognizer?.stopListening()
            recognizer?.cancel()
            recognizer?.destroy()
        }
        recognizer = null
    }

    private fun initAndListen() {
        if (!running) return
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("No speech recognition service found on this device. Install Google Speech Services or add a Gemini/OpenAI key in Settings.")
            return
        }

        stopInternal()

        val sr = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = sr

        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                onStatus("Listening…")
            }

            override fun onBeginningOfSpeech() {
                onStatus("Hearing speech…")
            }

            override fun onRmsChanged(rmsdB: Float) {}

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                onStatus("Finalizing…")
            }

            override fun onError(error: Int) {
                if (!running) return
                val delay = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> 120L
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> 600L
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                        onStatus("Reconnecting speech engine…")
                        1200L
                    }
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                        onError("Microphone permission is required.")
                        running = false
                        return
                    }
                    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                    SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> {
                        onError("Selected language isn't available offline on this device.")
                        1500L
                    }
                    else -> 350L
                }
                scheduleRestart(delay)
            }

            override fun onResults(results: Bundle?) {
                val best = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()

                if (best.isNotBlank()) {
                    val now = System.currentTimeMillis()
                    if (lastFinalTimestamp > 0 && now - lastFinalTimestamp > 3200L) {
                        currentSpeakerId = (currentSpeakerId % 4) + 1
                    }
                    lastFinalTimestamp = now
                    onFinal(best, currentSpeakerId)
                }

                if (running) {
                    scheduleRestart(100L)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotBlank()) {
                    onPartial(partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1400L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 950L)

            if (preferOffline) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }

            if (langCode != "auto" && langCode.isNotBlank()) {
                val bcp = Languages.byCode(langCode).bcp47.ifBlank { Locale.getDefault().toLanguageTag() }
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, bcp)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, bcp)
            } else {
                // System default hints multilingual detection when available
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, Locale.getDefault().toLanguageTag())
            }
        }

        runCatching {
            sr.startListening(intent)
        }.onFailure { err ->
            onError("Could not start microphone recognition: ${err.message}")
            scheduleRestart(900L)
        }
    }

    private fun scheduleRestart(delayMs: Long) {
        if (!running || restartScheduled) return
        restartScheduled = true
        mainHandler.postDelayed({
            restartScheduled = false
            if (running) initAndListen()
        }, delayMs)
    }
}
