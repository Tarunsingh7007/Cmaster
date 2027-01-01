package com.cmaster.livesubtitles.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

object SettingsRepository {
    private const val PREFS_NAME = "cmaster_prefs"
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
            source = safeEnum(prefs.getString("source", null), AudioSource.PHONE_AUDIO),
            sourceLangCode = prefs.getString("sourceLangCode", "auto") ?: "auto",
            targetLangCode = prefs.getString("targetLangCode", "en") ?: "en",
            interfaceLangCode = prefs.getString("interfaceLangCode", "en") ?: "en",
            advancedTranslator = prefs.getBoolean("advancedTranslator", true),
            speakTranslations = prefs.getBoolean("speakTranslations", false),
            tapThrough = prefs.getBoolean("tapThrough", false),
            offlineMode = prefs.getBoolean("offlineMode", false),
            displayMode = safeEnum(prefs.getString("displayMode", null), DisplayMode.BOTH),
            subtitleLayout = safeEnum(prefs.getString("subtitleLayout", null), SubtitleLayout.BLOCKS),
            showSpeaker = prefs.getBoolean("showSpeaker", false),
            originalColorHex = prefs.getString("originalColorHex", SubtitleColorPreset.WHITE.hex)
                ?: SubtitleColorPreset.WHITE.hex,
            translationColorHex = prefs.getString("translationColorHex", SubtitleColorPreset.ORANGE.hex)
                ?: SubtitleColorPreset.ORANGE.hex,
            alignment = safeEnum(prefs.getString("alignment", null), SubtitleAlign.LEFT),
            font = safeEnum(prefs.getString("font", null), SubtitleFont.SYSTEM),
            fontSizePx = prefs.getInt("fontSizePx", 17).coerceIn(12, 34),
            maxLines = prefs.getInt("maxLines", 3).coerceIn(1, 6),
            bgOpacity = prefs.getInt("bgOpacity", 82).coerceIn(0, 100),
            autoClearSeconds = prefs.getInt("autoClearSeconds", 8).coerceIn(0, 30),
            ttsRate = prefs.getFloat("ttsRate", 1.0f).coerceIn(0.5f, 2.0f),
            ttsPitch = prefs.getFloat("ttsPitch", 1.0f).coerceIn(0.5f, 2.0f),
            translationProvider = safeEnum(
                prefs.getString("translationProvider", null),
                TranslationProvider.FREE_WEB
            ),
            phoneAudioSttMode = safeEnum(
                prefs.getString("phoneAudioSttMode", null),
                PhoneAudioSttMode.GEMINI_AUDIO
            ),
            geminiApiKey = prefs.getString("geminiApiKey", "") ?: "",
            groqApiKey = prefs.getString("groqApiKey", "") ?: "",
            openAiApiKey = prefs.getString("openAiApiKey", "") ?: "",
            deepLApiKey = prefs.getString("deepLApiKey", "") ?: "",
            overlayX = prefs.getInt("overlayX", 24),
            overlayY = prefs.getInt("overlayY", 110),
            overlayWidthDp = prefs.getInt("overlayWidthDp", 328).coerceIn(220, 420),
            freeMinutesRemaining = prefs.getInt("freeMinutesRemaining", 999),
            unlimitedMode = prefs.getBoolean("unlimitedMode", true),
            signedInEmail = prefs.getString("signedInEmail", "") ?: ""
        )
    }

    private fun save(s: CmasterSettings) {
        if (!::prefs.isInitialized) return
        prefs.edit()
            .putString("source", s.source.name)
            .putString("sourceLangCode", s.sourceLangCode)
            .putString("targetLangCode", s.targetLangCode)
            .putString("interfaceLangCode", s.interfaceLangCode)
            .putBoolean("advancedTranslator", s.advancedTranslator)
            .putBoolean("speakTranslations", s.speakTranslations)
            .putBoolean("tapThrough", s.tapThrough)
            .putBoolean("offlineMode", s.offlineMode)
            .putString("displayMode", s.displayMode.name)
            .putString("subtitleLayout", s.subtitleLayout.name)
            .putBoolean("showSpeaker", s.showSpeaker)
            .putString("originalColorHex", s.originalColorHex)
            .putString("translationColorHex", s.translationColorHex)
            .putString("alignment", s.alignment.name)
            .putString("font", s.font.name)
            .putInt("fontSizePx", s.fontSizePx)
            .putInt("maxLines", s.maxLines)
            .putInt("bgOpacity", s.bgOpacity)
            .putInt("autoClearSeconds", s.autoClearSeconds)
            .putFloat("ttsRate", s.ttsRate)
            .putFloat("ttsPitch", s.ttsPitch)
            .putString("translationProvider", s.translationProvider.name)
            .putString("phoneAudioSttMode", s.phoneAudioSttMode.name)
            .putString("geminiApiKey", s.geminiApiKey)
            .putString("groqApiKey", s.groqApiKey)
            .putString("openAiApiKey", s.openAiApiKey)
            .putString("deepLApiKey", s.deepLApiKey)
            .putInt("overlayX", s.overlayX)
            .putInt("overlayY", s.overlayY)
            .putInt("overlayWidthDp", s.overlayWidthDp)
            .putInt("freeMinutesRemaining", s.freeMinutesRemaining)
            .putBoolean("unlimitedMode", s.unlimitedMode)
            .putString("signedInEmail", s.signedInEmail)
            .apply()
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

    fun addFinalEntry(entry: SubtitleEntry, maxHistory: Int = 80) {
        _state.update { cur ->
            val updated = (cur.entries + entry).takeLast(maxHistory)
            cur.copy(
                entries = updated,
                partialOriginal = "",
                partialTranslation = "",
                detectedSourceLang = entry.detectedLang.ifBlank { cur.detectedSourceLang }
            )
        }
    }

    fun clearCaptions() {
        _state.update {
            it.copy(
                entries = emptyList(),
                partialOriginal = "",
                partialTranslation = ""
            )
        }
    }
}
