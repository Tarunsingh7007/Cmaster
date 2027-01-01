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
            autoClearSeconds = prefs.getInt("autoClearSeconds", 6).coerceIn(0, 30),
            overlayX = prefs.getInt("overlayX", 24),
            overlayY = prefs.getInt("overlayY", 180),
            overlayWidthDp = prefs.getInt("overlayWidthDp", 328).coerceIn(220, 460)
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
            .putInt("overlayX", s.overlayX)
            .putInt("overlayY", s.overlayY)
            .putInt("overlayWidthDp", s.overlayWidthDp)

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
        _state.update { cur ->
            val entry = SubtitleEntry(
                originalText = original,
                translatedText = translation,
                latencyMs = latencyMs
            )
            cur.copy(
                currentOriginal = original,
                currentTranslation = translation,
                lastLatencyMs = latencyMs,
                entries = (cur.entries + entry).takeLast(80),
                errorBanner = null,
                statusText = "⚡ ${latencyMs}ms"
            )
        }
    }

    fun clearCurrent() {
        _state.update {
            it.copy(currentOriginal = "", currentTranslation = "")
        }
    }

    fun clearHistory() {
        _state.update {
            it.copy(entries = emptyList(), currentOriginal = "", currentTranslation = "")
        }
    }
}
