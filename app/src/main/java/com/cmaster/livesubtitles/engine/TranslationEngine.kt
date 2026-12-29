package com.cmaster.livesubtitles.engine

import com.cmaster.livesubtitles.data.CmasterSettings
import com.cmaster.livesubtitles.data.Languages
import com.cmaster.livesubtitles.data.TranslationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class TranslationResult(
    val translatedText: String,
    val detectedSourceLang: String = ""
)

class TranslationEngine {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private val cache = object : LinkedHashMap<String, TranslationResult>(128, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, TranslationResult>?): Boolean {
            return size > 250
        }
    }

    suspend fun translate(
        text: String,
        sourceLang: String,
        targetLang: String,
        settings: CmasterSettings
    ): TranslationResult = withContext(Dispatchers.IO) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return@withContext TranslationResult("")

        // Skip redundant translation when explicit source == target
        val normSrc = sourceLang.lowercase()
        val normTgt = targetLang.lowercase()
        if (normSrc != "auto" && normSrc == normTgt) {
            return@withContext TranslationResult(cleaned, normSrc)
        }

        val provider = resolveProvider(settings)
        val cacheKey = "${provider.name}|$normSrc|$normTgt|${settings.advancedTranslator}|$cleaned"
        synchronized(cache) {
            cache[cacheKey]?.let { return@withContext it }
        }

        val result = when (provider) {
            TranslationProvider.GEMINI -> runCatching {
                translateWithGemini(cleaned, sourceLang, targetLang, settings)
            }.getOrElse { translateFreeFallback(cleaned, sourceLang, targetLang) }

            TranslationProvider.OPENAI -> runCatching {
                translateWithOpenAi(cleaned, sourceLang, targetLang, settings)
            }.getOrElse { translateFreeFallback(cleaned, sourceLang, targetLang) }

            TranslationProvider.DEEPL -> runCatching {
                translateWithDeepL(cleaned, sourceLang, targetLang, settings)
            }.getOrElse { translateFreeFallback(cleaned, sourceLang, targetLang) }

            TranslationProvider.FREE_WEB -> translateFreeFallback(cleaned, sourceLang, targetLang)
        }

        if (result.translatedText.isNotBlank()) {
            synchronized(cache) {
                cache[cacheKey] = result
            }
        }
        result
    }

    private fun resolveProvider(settings: CmasterSettings): TranslationProvider {
        return when (settings.translationProvider) {
            TranslationProvider.GEMINI ->
                if (settings.geminiApiKey.isNotBlank()) TranslationProvider.GEMINI else TranslationProvider.FREE_WEB
            TranslationProvider.OPENAI ->
                if (settings.openAiApiKey.isNotBlank()) TranslationProvider.OPENAI else TranslationProvider.FREE_WEB
            TranslationProvider.DEEPL ->
                if (settings.deepLApiKey.isNotBlank()) TranslationProvider.DEEPL else TranslationProvider.FREE_WEB
            TranslationProvider.FREE_WEB -> TranslationProvider.FREE_WEB
        }
    }

    private fun translateFreeFallback(
        text: String,
        sourceLang: String,
        targetLang: String
    ): TranslationResult {
        val gtx = runCatching { translateWithGoogleGtx(text, sourceLang, targetLang) }.getOrNull()
        if (gtx != null && gtx.translatedText.isNotBlank()) return gtx

        val myMem = runCatching { translateWithMyMemory(text, sourceLang, targetLang) }.getOrNull()
        if (myMem != null && myMem.translatedText.isNotBlank()) return myMem

        return TranslationResult(text, "")
    }

    private fun translateWithGoogleGtx(
        text: String,
        sourceLang: String,
        targetLang: String
    ): TranslationResult {
        val encoded = URLEncoder.encode(text, "UTF-8")
        val sl = if (sourceLang.isBlank()) "auto" else sourceLang
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=$sl&tl=$targetLang&dt=t&q=$encoded"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0")
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("GTX HTTP ${resp.code}")
            val body = resp.body?.string().orEmpty()
            val root = JSONArray(body)
            val segments = root.optJSONArray(0) ?: return TranslationResult("")
            val sb = StringBuilder()
            for (i in 0 until segments.length()) {
                val seg = segments.optJSONArray(i) ?: continue
                val piece = seg.optString(0, "")
                sb.append(piece)
            }
            val detected = root.optString(2, "")
            return TranslationResult(sb.toString().trim(), detected)
        }
    }

    private fun translateWithMyMemory(
        text: String,
        sourceLang: String,
        targetLang: String
    ): TranslationResult {
        val encoded = URLEncoder.encode(text, "UTF-8")
        val sl = if (sourceLang.isBlank() || sourceLang == "auto") "en" else sourceLang.substringBefore("-")
        val tl = targetLang.substringBefore("-")
        val url = "https://api.mymemory.translated.net/get?q=$encoded&langpair=$sl|$tl"
        val req = Request.Builder().url(url).build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("MyMemory HTTP ${resp.code}")
            val json = JSONObject(resp.body?.string().orEmpty())
            val translated = json.optJSONObject("responseData")?.optString("translatedText", "").orEmpty()
            return TranslationResult(translated.trim(), sourceLang)
        }
    }

    private fun translateWithGemini(
        text: String,
        sourceLang: String,
        targetLang: String,
        settings: CmasterSettings
    ): TranslationResult {
        val tgtName = Languages.byCode(targetLang).englishName
        val styleNote = if (settings.advancedTranslator) {
            "Use natural, concise live-subtitle phrasing that preserves idioms and tone."
        } else {
            "Give a direct, faithful translation."
        }
        val srcNote = if (sourceLang == "auto" || sourceLang.isBlank()) {
            "Detect the source language automatically."
        } else {
            "The source language is ${Languages.byCode(sourceLang).englishName}."
        }
        val prompt = "$srcNote Translate the following spoken subtitle into $tgtName. $styleNote " +
            "Return ONLY the translated text with no quotes or explanations.\n\n$text"

        val payload = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", prompt) })
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.2)
            })
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=${settings.geminiApiKey.trim()}"
        val req = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Gemini HTTP ${resp.code}")
            val json = JSONObject(resp.body?.string().orEmpty())
            val out = json.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text", "")
                .orEmpty()
                .trim()
            return TranslationResult(out, sourceLang)
        }
    }

    private fun translateWithOpenAi(
        text: String,
        sourceLang: String,
        targetLang: String,
        settings: CmasterSettings
    ): TranslationResult {
        val tgtName = Languages.byCode(targetLang).englishName
        val styleNote = if (settings.advancedTranslator) {
            "Keep phrasing natural and concise for live video subtitles."
        } else {
            "Translate accurately and literally."
        }
        val payload = JSONObject().apply {
            put("model", "gpt-4o-mini")
            put("temperature", 0.2)
            put("messages", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "system")
                    put("content", "You are a real-time subtitle translator. Translate into $tgtName. $styleNote Reply ONLY with the translation.")
                })
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", text)
                })
            })
        }

        val req = Request.Builder()
            .url("https://api.openai.com/v1/chat/completions")
            .header("Authorization", "Bearer ${settings.openAiApiKey.trim()}")
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("OpenAI HTTP ${resp.code}")
            val json = JSONObject(resp.body?.string().orEmpty())
            val out = json.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content", "")
                .orEmpty()
                .trim()
            return TranslationResult(out, sourceLang)
        }
    }

    private fun translateWithDeepL(
        text: String,
        sourceLang: String,
        targetLang: String,
        settings: CmasterSettings
    ): TranslationResult {
        val key = settings.deepLApiKey.trim()
        val host = if (key.endsWith(":fx")) "https://api-free.deepl.com" else "https://api.deepl.com"
        val deepLTarget = when (targetLang.lowercase()) {
            "en" -> "EN-US"
            "pt" -> "PT-BR"
            "zh-cn", "zh" -> "ZH-HANS"
            "zh-tw" -> "ZH-HANT"
            else -> targetLang.substringBefore("-").uppercase()
        }

        val formBuilder = FormBody.Builder()
            .add("text", text)
            .add("target_lang", deepLTarget)
        if (sourceLang.isNotBlank() && sourceLang != "auto") {
            formBuilder.add("source_lang", sourceLang.substringBefore("-").uppercase())
        }

        val req = Request.Builder()
            .url("$host/v2/translate")
            .header("Authorization", "DeepL-Auth-Key $key")
            .post(formBuilder.build())
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("DeepL HTTP ${resp.code}")
            val json = JSONObject(resp.body?.string().orEmpty())
            val first = json.optJSONArray("translations")?.optJSONObject(0)
            val out = first?.optString("text", "").orEmpty().trim()
            val detected = first?.optString("detected_source_language", "").orEmpty().lowercase()
            return TranslationResult(out, detected)
        }
    }
}
