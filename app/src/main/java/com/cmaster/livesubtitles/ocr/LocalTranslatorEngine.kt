package com.cmaster.livesubtitles.ocr

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions

/**
 * 100% On-Device / Offline Google ML Kit Translator.
 * Downloads a compact ~30 MB language pack ONCE, then translates in ~15–30 ms offline!
 */
class LocalTranslatorEngine {
    private var translator: Translator? = null
    private var currentPair: Pair<String, String>? = null
    private var readyPair: Pair<String, String>? = null

    private val cache = object : LinkedHashMap<String, String>(256, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean {
            return size > 500
        }
    }

    private fun getTranslator(sourceCode: String, targetCode: String): Translator {
        val pair = sourceCode to targetCode
        if (currentPair == pair && translator != null) return translator!!
        release()
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceCode)
            .setTargetLanguage(targetCode)
            .build()
        val created = Translation.getClient(options)
        translator = created
        currentPair = pair
        readyPair = null
        return created
    }

    suspend fun areModelsDownloaded(sourceCode: String, targetCode: String): Boolean {
        if (sourceCode == targetCode) return true
        val modelMgr = RemoteModelManager.getInstance()
        val downloaded = runCatching {
            modelMgr.getDownloadedModels(TranslateRemoteModel::class.java).awaitResult()
        }.getOrNull().orEmpty()
        val langs = downloaded.map { it.language }.toSet()
        return sourceCode in langs && targetCode in langs
    }

    suspend fun ensureModelReady(sourceCode: String, targetCode: String) {
        if (sourceCode == targetCode) {
            readyPair = sourceCode to targetCode
            return
        }
        val pair = sourceCode to targetCode
        if (readyPair == pair) return
        val client = getTranslator(sourceCode, targetCode)
        // Allow cellular OR Wi-Fi so one-time ~30MB pack downloads reliably on mobile
        val conditions = DownloadConditions.Builder().build()
        client.downloadModelIfNeeded(conditions).awaitResult()
        readyPair = pair
    }

    suspend fun translate(text: String, sourceCode: String, targetCode: String): String {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return ""
        if (sourceCode == targetCode) return cleaned

        val cacheKey = "$sourceCode|$targetCode|$cleaned"
        synchronized(cache) {
            cache[cacheKey]?.let { return it }
        }

        val pair = sourceCode to targetCode
        if (readyPair != pair) {
            ensureModelReady(sourceCode, targetCode)
        }

        val out = getTranslator(sourceCode, targetCode).translate(cleaned).awaitResult().trim()
        if (out.isNotEmpty()) {
            synchronized(cache) {
                cache[cacheKey] = out
            }
        }
        return out
    }

    fun release() {
        runCatching { translator?.close() }
        translator = null
        currentPair = null
        readyPair = null
    }
}
