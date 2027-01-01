package com.cmaster.livesubtitles.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

object SettingsRepository {
    private const val PREFS_NAME = "cmaster_ocr_prefs"
    private lateinit var prefs: SharedPreferences

    private val _settings = MutableStateFlow(CmasterSettings())
    val settings: StateFlow<CmasterSettings> = _settings.asStateFlow()

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _settings.value = load()
    }

    fun update(transform: (CmasterSettings) -> CmasterSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        save(next)
    }

    private fun load(): CmasterSettings {
        if (!::prefs.isInitialized) return CmasterSettings()
        return CmasterSettings(
            sourceScript = safeEnum(prefs.getString("sourceScript", null), OcrScript.CHINESE),
            sourceLangCode = prefs.getString("sourceLangCode", "zh") ?: "zh",
            targetLangCode = prefs.getString("targetLangCode", "en") ?: "en",
            ignorePinyin = prefs.getBoolean("ignorePinyin", true),
            showOcrBox = prefs.getBoolean("showOcrBox", true),
            tapThrough = prefs.getBoolean("tapThrough", false),
            autoClearBlank = prefs.getBoolean("autoClearBlank", true),
            ocrSensitivityPct = prefs.getInt("ocrSensitivityPct", 4).coerceIn(1, 25),
            ocrSpeed = safeEnum(prefs.getString("ocrSpeed", null), OcrSpeed.FAST),
            portraitRegion = loadRegion("portrait"),
            landscapeRegion = loadRegion("landscape"),
            displayMode = safeEnum(prefs.getString("displayMode", null), DisplayMode.BOTH),
            subtitleLayout = safeEnum(prefs.getString("subtitleLayout", null), SubtitleLayout.BLOCKS),
            originalColorHex = prefs.getString("originalColorHex", SubtitleColorPreset.WHITE.hex)
                ?: SubtitleColorPreset.WHITE.hex,
            translationColorHex = prefs.getString("translationColorHex", SubtitleColorPreset.ORANGE.hex)
                ?: SubtitleColorPreset.ORANGE.hex,
            alignment = safeEnum(prefs.getString("alignment", null), SubtitleAlign.CENTER),
            font = safeEnum(prefs.getString("font", null), SubtitleFont.SYSTEM),
            fontSizePx = prefs.getInt("fontSizePx", 18).coerceIn(12, 34),
            maxLines = prefs.getInt("maxLines", 3).coerceIn(1, 6),
            bgOpacity = prefs.getInt("bgOpacity", 82).coerceIn(0, 100),
            autoClearSeconds = prefs.getInt("autoClearSeconds", 8).coerceIn(0, 30),
            minDisplaySeconds = prefs.getInt("minDisplaySeconds", 2).coerceIn(1, 8),
            phraseDelayMs = prefs.getInt("phraseDelayMs", 500).coerceIn(0, 2000),
            visibleHistoryLines = prefs.getInt("visibleHistoryLines", 3).coerceIn(1, 6),
            overlayX = prefs.getInt("overlayX", 24),
            overlayY = prefs.getInt("overlayY", 180),
            overlayWidthDp = prefs.getInt("overlayWidthDp", 340).coerceIn(200, 640),
            overlayHeightDp = prefs.getInt("overlayHeightDp", 136).coerceIn(68, 420)
        )
    }

    private fun save(s: CmasterSettings) {
        if (!::prefs.isInitialized) return
        val editor = prefs.edit()
            .putString("sourceScript", s.sourceScript.name)
            .putString("sourceLangCode", s.sourceLangCode)
            .putString("targetLangCode", s.targetLangCode)
            .putBoolean("ignorePinyin", s.ignorePinyin)
            .putBoolean("showOcrBox", s.showOcrBox)
            .putBoolean("tapThrough", s.tapThrough)
            .putBoolean("autoClearBlank", s.autoClearBlank)
            .putInt("ocrSensitivityPct", s.ocrSensitivityPct)
            .putString("ocrSpeed", s.ocrSpeed.name)
            .putString("displayMode", s.displayMode.name)
            .putString("subtitleLayout", s.subtitleLayout.name)
            .putString("originalColorHex", s.originalColorHex)
            .putString("translationColorHex", s.translationColorHex)
            .putString("alignment", s.alignment.name)
            .putString("font", s.font.name)
            .putInt("fontSizePx", s.fontSizePx)
            .putInt("maxLines", s.maxLines)
            .putInt("bgOpacity", s.bgOpacity)
            .putInt("autoClearSeconds", s.autoClearSeconds)
            .putInt("minDisplaySeconds", s.minDisplaySeconds)
            .putInt("phraseDelayMs", s.phraseDelayMs)
            .putInt("visibleHistoryLines", s.visibleHistoryLines)
            .putInt("overlayX", s.overlayX)
            .putInt("overlayY", s.overlayY)
            .putInt("overlayWidthDp", s.overlayWidthDp)
            .putInt("overlayHeightDp", s.overlayHeightDp)

        saveRegion(editor, "portrait", s.portraitRegion)
        saveRegion(editor, "landscape", s.landscapeRegion)
        editor.apply()
    }

    private fun loadRegion(prefix: String): OcrRegion? {
        if (!prefs.getBoolean("${prefix}_set", false)) return null
        return OcrRegion(
            rx = prefs.getFloat("${prefix}_rx", 0.05f),
            ry = prefs.getFloat("${prefix}_ry", 0.7f),
            rw = prefs.getFloat("${prefix}_rw", 0.9f),
            rh = prefs.getFloat("${prefix}_rh", 0.14f)
        )
    }

    private fun saveRegion(editor: SharedPreferences.Editor, prefix: String, r: OcrRegion?) {
        if (r == null) {
            editor.putBoolean("${prefix}_set", false)
        } else {
            editor.putBoolean("${prefix}_set", true)
                .putFloat("${prefix}_rx", r.rx)
                .putFloat("${prefix}_ry", r.ry)
                .putFloat("${prefix}_rw", r.rw)
                .putFloat("${prefix}_rh", r.rh)
        }
    }

    private inline fun <reified T : Enum<T>> safeEnum(name: String?, fallback: T): T {
        if (name == null) return fallback
        return runCatching { enumValueOf<T>(name) }.getOrDefault(fallback)
    }
}

object SessionBus {
    private val _state = MutableStateFlow(SessionState())
    val state: StateFlow<SessionState> = _state.asStateFlow()

    fun update(transform: (SessionState) -> SessionState) {
        _state.update(transform)
    }

    fun showSubtitle(original: String, translation: String, latencyMs: Long) {
        val now = System.currentTimeMillis()
        _state.update { cur ->
            val newEntry = SubtitleEntry(
                originalText = original,
                translatedText = translation,
                latencyMs = latencyMs,
                timestampMs = now
            )

            // Smart rolling queue:
            // - If new text is just an extension / minor OCR jitter of the last line,
            //   update the last line in-place instead of pushing a duplicate upward!
            // - Otherwise, append it so previous line moves UP cleanly!
            val prevLast = cur.visibleLines.lastOrNull()
            val shouldReplaceLast = prevLast != null && isSameOrExtension(prevLast.originalText, original) &&
                (now - prevLast.timestampMs) < 2500L

            val nextVisible = if (shouldReplaceLast) {
                cur.visibleLines.dropLast(1) + newEntry
            } else {
                (cur.visibleLines + newEntry).takeLast(8)
            }

            val nextHistory = if (shouldReplaceLast && cur.entries.isNotEmpty()) {
                cur.entries.dropLast(1) + newEntry
            } else {
                (cur.entries + newEntry).takeLast(80)
            }

            cur.copy(
                currentOriginal = original,
                currentTranslation = translation,
                visibleLines = nextVisible,
                lastLineShownAtMs = now,
                lastLatencyMs = latencyMs,
                entries = nextHistory,
                errorBanner = null,
                statusText = "⚡ ${latencyMs}ms"
            )
        }
    }

    private fun isSameOrExtension(prev: String, next: String): Boolean {
        val a = prev.trim()
        val b = next.trim()
        if (a == b) return true
        if (a.length >= 2 && b.length >= 2 && (b.startsWith(a) || a.startsWith(b))) return true
        return false
    }

    fun pruneExpiredVisible(maxAgeMs: Long) {
        val cutoff = System.currentTimeMillis() - maxAgeMs
        _state.update { cur ->
            if (cur.visibleLines.isEmpty()) return@update cur
            val kept = cur.visibleLines.filter { it.timestampMs >= cutoff }
            if (kept.size == cur.visibleLines.size) cur
            else cur.copy(
                visibleLines = kept,
                currentOriginal = kept.lastOrNull()?.originalText.orEmpty(),
                currentTranslation = kept.lastOrNull()?.translatedText.orEmpty()
            )
        }
    }

    fun clearCurrent() {
        _state.update {
            it.copy(currentOriginal = "", currentTranslation = "", visibleLines = emptyList())
        }
    }

    fun clearHistory() {
        _state.update {
            it.copy(entries = emptyList(), visibleLines = emptyList(), currentOriginal = "", currentTranslation = "")
        }
    }
}
