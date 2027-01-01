package com.cmaster.livesubtitles.engine

import android.util.Base64
import com.cmaster.livesubtitles.data.CmasterSettings
import com.cmaster.livesubtitles.data.Languages
import com.cmaster.livesubtitles.data.PhoneAudioSttMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class SttTranscript(
    val originalText: String,
    val translatedText: String = "",
    val detectedLang: String = ""
)

/**
 * Cloud STT client for non-pausing AudioRecord streams (internal Phone Audio via
 * AudioPlaybackCapture OR non-focus-stealing Microphone AudioRecord).
 * - Gemini 2.0 Flash transcribes + translates in ONE low-latency call.
 * - Groq Whisper (whisper-large-v3-turbo) offers ultra-fast free-tier transcription.
 * - OpenAI Whisper transcribes WAV chunks (then TranslationEngine translates).
 */
class CloudSttEngine {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val wavMedia = "audio/wav".toMediaType()

    suspend fun transcribeWav(
        wavBytes: ByteArray,
        settings: CmasterSettings
    ): SttTranscript = withContext(Dispatchers.IO) {
        when (settings.activeCloudSttMode()) {
            PhoneAudioSttMode.GEMINI_AUDIO -> transcribeWithGemini(wavBytes, settings)
            PhoneAudioSttMode.GROQ_WHISPER -> transcribeWithOpenAiCompatibleWhisper(
                url = "https://api.groq.com/openai/v1/audio/transcriptions",
                apiKey = settings.groqApiKey,
                model = "whisper-large-v3-turbo",
                wavBytes = wavBytes,
                settings = settings
            )
            PhoneAudioSttMode.OPENAI_WHISPER -> transcribeWithOpenAiCompatibleWhisper(
                url = "https://api.openai.com/v1/audio/transcriptions",
                apiKey = settings.openAiApiKey,
                model = "whisper-1",
                wavBytes = wavBytes,
                settings = settings
            )
            null -> SttTranscript("")
        }
    }

    private fun transcribeWithGemini(wavBytes: ByteArray, settings: CmasterSettings): SttTranscript {
        val b64 = Base64.encodeToString(wavBytes, Base64.NO_WRAP)
        val srcLabel = if (settings.sourceLangCode == "auto") {
            "auto-detect the spoken language"
        } else {
            "the spoken language is ${Languages.byCode(settings.sourceLangCode).englishName}"
        }
        val tgtLabel = Languages.byCode(settings.targetLangCode).englishName

        val instruction = """
            Transcribe the speech in this audio clip accurately ($srcLabel), and translate it into $tgtLabel.
            If there is only silence, music, or noise with no intelligible speech, return {"original":"","translation":"","lang":""}.
            Return ONLY valid JSON with keys: "original", "translation", "lang" (ISO 2-letter code).
        """.trimIndent()

        val payload = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", instruction) })
                        put(JSONObject().apply {
                            put("inline_data", JSONObject().apply {
                                put("mime_type", "audio/wav")
                                put("data", b64)
                            })
                        })
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.1)
                put("response_mime_type", "application/json")
            })
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=${settings.geminiApiKey.trim()}"
        val req = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Gemini Audio HTTP ${resp.code}")
            val json = JSONObject(resp.body?.string().orEmpty())
            val rawText = json.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text", "")
                .orEmpty()
                .trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            if (rawText.isBlank()) return SttTranscript("")
            return runCatching {
                val parsed = JSONObject(rawText)
                SttTranscript(
                    originalText = parsed.optString("original", "").trim(),
                    translatedText = parsed.optString("translation", "").trim(),
                    detectedLang = parsed.optString("lang", "").trim()
                )
            }.getOrDefault(SttTranscript(originalText = rawText))
        }
    }

    private fun transcribeWithOpenAiCompatibleWhisper(
        url: String,
        apiKey: String,
        model: String,
        wavBytes: ByteArray,
        settings: CmasterSettings
    ): SttTranscript {
        val bodyBuilder = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("model", model)
            .addFormDataPart("response_format", "verbose_json")
            .addFormDataPart("file", "chunk.wav", wavBytes.toRequestBody(wavMedia))

        if (settings.sourceLangCode != "auto" && settings.sourceLangCode.isNotBlank()) {
            bodyBuilder.addFormDataPart("language", settings.sourceLangCode.substringBefore("-"))
        }

        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer ${apiKey.trim()}")
            .post(bodyBuilder.build())
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("$model HTTP ${resp.code}")
            val json = JSONObject(resp.body?.string().orEmpty())
            val text = json.optString("text", "").trim()
            val lang = json.optString("language", "").trim()
            return SttTranscript(originalText = text, detectedLang = lang)
        }
    }
}
