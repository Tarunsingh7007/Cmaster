package com.cmaster.livesubtitles.data

import java.util.UUID

enum class AudioSource {
    PHONE_AUDIO,
    MICROPHONE
}

enum class DisplayMode(val label: String) {
    BOTH("Both"),
    ORIGINAL("Original"),
    TRANSLATION("Translation")
}

enum class SubtitleLayout(val label: String) {
    BLOCKS("Blocks"),
    BY_PHRASE("By phrase")
}

enum class SubtitleAlign(val label: String) {
    LEFT("Left"),
    CENTER("Center")
}

enum class SubtitleFont(val label: String) {
    SYSTEM("System"),
    SANS_SERIF("Sans Serif"),
    SERIF("Serif"),
    MONOSPACE("Monospace")
}

enum class TranslationProvider(val label: String, val subtitle: String) {
    FREE_WEB("Free Cloud", "No API key needed (Google / MyMemory)"),
    GEMINI("Gemini AI", "Context-aware neural translation (key required)"),
    OPENAI("OpenAI GPT-4o mini", "Natural subtitle phrasing (key required)"),
    DEEPL("DeepL", "High-precision literary translation (key required)")
}

enum class PhoneAudioSttMode(val label: String, val subtitle: String) {
    GEMINI_AUDIO("Gemini Audio (Free tier)", "Direct internal audio · no pause · 1-call translate"),
    GROQ_WHISPER("Groq Whisper (Free tier)", "Ultra-fast 99 langs · no pause · auto-detect"),
    OPENAI_WHISPER("OpenAI Whisper", "Direct internal audio · no pause")
}

enum class SubtitleColorPreset(val hex: String, val argb: Int, val label: String) {
    WHITE("#FFFFFF", 0xFFFFFFFF.toInt(), "White"),
    GRAY("#D1D5DB", 0xFFD1D5DB.toInt(), "Gray"),
    YELLOW("#FDE047", 0xFFFDE047.toInt(), "Yellow"),
    GREEN("#4ADE80", 0xFF4ADE80.toInt(), "Green"),
    BLUE("#60A5FA", 0xFF60A5FA.toInt(), "Blue"),
    ORANGE("#FB923C", 0xFFFB923C.toInt(), "Orange"),
    RED("#F87171", 0xFFF87171.toInt(), "Red");

    companion object {
        val speakerColors: IntArray = intArrayOf(
            0xFFFFFFFF.toInt(),
            0xFF38BDF8.toInt(),
            0xFF4ADE80.toInt(),
            0xFFFDE047.toInt(),
            0xFFC084FC.toInt(),
            0xFFFB923C.toInt()
        )
    }
}

data class LanguageItem(
    val code: String,          // e.g. "en", "zh-CN", "es", "auto"
    val bcp47: String,         // e.g. "en-US", "zh-CN", "es-ES"
    val englishName: String,
    val nativeName: String,
    val flag: String,
    val supportsStt: Boolean = true,
    val isRtl: Boolean = false
)

data class SubtitleEntry(
    val id: String = UUID.randomUUID().toString(),
    val originalText: String,
    val translatedText: String = "",
    val speakerId: Int = 1,
    val detectedLang: String = "",
    val timestampMs: Long = System.currentTimeMillis(),
    val isFinal: Boolean = true
)

data class CmasterSettings(
    val source: AudioSource = AudioSource.PHONE_AUDIO,
    val sourceLangCode: String = "auto",
    val targetLangCode: String = "en",
    val interfaceLangCode: String = "en",

    // Main screen quick toggles
    val advancedTranslator: Boolean = true,
    val speakTranslations: Boolean = false,
    val tapThrough: Boolean = false,
    val offlineMode: Boolean = false,

    // Subtitle Settings
    val displayMode: DisplayMode = DisplayMode.BOTH,
    val subtitleLayout: SubtitleLayout = SubtitleLayout.BLOCKS,
    val showSpeaker: Boolean = false,
    val originalColorHex: String = SubtitleColorPreset.WHITE.hex,
    val translationColorHex: String = SubtitleColorPreset.ORANGE.hex,
    val alignment: SubtitleAlign = SubtitleAlign.LEFT,
    val font: SubtitleFont = SubtitleFont.SYSTEM,
    val fontSizePx: Int = 17,
    val maxLines: Int = 3,
    val bgOpacity: Int = 82,           // 0..100 %
    val autoClearSeconds: Int = 8,     // 0 = Off

    // TTS Settings
    val ttsRate: Float = 1.0f,
    val ttsPitch: Float = 1.0f,

    // AI / Free Engine Settings
    val translationProvider: TranslationProvider = TranslationProvider.FREE_WEB,
    val phoneAudioSttMode: PhoneAudioSttMode = PhoneAudioSttMode.GEMINI_AUDIO,
    val geminiApiKey: String = "",
    val groqApiKey: String = "",
    val openAiApiKey: String = "",
    val deepLApiKey: String = "",

    // Overlay position & width
    val overlayX: Int = 24,
    val overlayY: Int = 110,
    val overlayWidthDp: Int = 328,

    // Account & usage
    val freeMinutesRemaining: Int = 999,
    val unlimitedMode: Boolean = true,
    val signedInEmail: String = ""
) {
    fun hasAnyCloudSttKey(): Boolean =
        geminiApiKey.isNotBlank() || groqApiKey.isNotBlank() || openAiApiKey.isNotBlank()

    fun activeCloudSttMode(): PhoneAudioSttMode? = when (phoneAudioSttMode) {
        PhoneAudioSttMode.GEMINI_AUDIO -> when {
            geminiApiKey.isNotBlank() -> PhoneAudioSttMode.GEMINI_AUDIO
            groqApiKey.isNotBlank() -> PhoneAudioSttMode.GROQ_WHISPER
            openAiApiKey.isNotBlank() -> PhoneAudioSttMode.OPENAI_WHISPER
            else -> null
        }
        PhoneAudioSttMode.GROQ_WHISPER -> when {
            groqApiKey.isNotBlank() -> PhoneAudioSttMode.GROQ_WHISPER
            geminiApiKey.isNotBlank() -> PhoneAudioSttMode.GEMINI_AUDIO
            openAiApiKey.isNotBlank() -> PhoneAudioSttMode.OPENAI_WHISPER
            else -> null
        }
        PhoneAudioSttMode.OPENAI_WHISPER -> when {
            openAiApiKey.isNotBlank() -> PhoneAudioSttMode.OPENAI_WHISPER
            groqApiKey.isNotBlank() -> PhoneAudioSttMode.GROQ_WHISPER
            geminiApiKey.isNotBlank() -> PhoneAudioSttMode.GEMINI_AUDIO
            else -> null
        }
    }
}

data class SessionState(
    val isRunning: Boolean = false,
    val activeSource: AudioSource = AudioSource.PHONE_AUDIO,
    val statusText: String = "Ready",
    val detectedSourceLang: String = "",
    val entries: List<SubtitleEntry> = emptyList(),
    val partialOriginal: String = "",
    val partialTranslation: String = "",
    val isTapThroughActive: Boolean = false,
    val isOverlayVisible: Boolean = true,
    val errorBanner: String? = null,
    val elapsedSeconds: Int = 0
)
