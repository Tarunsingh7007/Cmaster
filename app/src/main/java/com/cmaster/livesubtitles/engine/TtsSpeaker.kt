package com.cmaster.livesubtitles.engine

import android.content.Context
import android.speech.tts.TextToSpeech
import com.cmaster.livesubtitles.data.Languages
import java.util.Locale

class TtsSpeaker(context: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var currentLangCode = ""

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = (status == TextToSpeech.SUCCESS)
        }
    }

    fun speak(text: String, targetLangCode: String, rate: Float = 1.0f, pitch: Float = 1.0f) {
        val cleaned = text.trim()
        if (!ready || cleaned.isEmpty()) return
        val engine = tts ?: return

        if (currentLangCode != targetLangCode) {
            currentLangCode = targetLangCode
            val bcp = Languages.byCode(targetLangCode).bcp47
            val locale = if (bcp.isNotBlank()) Locale.forLanguageTag(bcp) else Locale.getDefault()
            runCatching { engine.language = locale }
        }

        engine.setSpeechRate(rate.coerceIn(0.5f, 2.0f))
        engine.setPitch(pitch.coerceIn(0.5f, 2.0f))
        engine.speak(cleaned, TextToSpeech.QUEUE_ADD, null, "cmaster_${System.currentTimeMillis()}")
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
    }

    fun release() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ready = false
    }
}
