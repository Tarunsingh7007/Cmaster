package com.cmaster.livesubtitles.data

import java.util.UUID

enum class OcrScript(val label: String, val flag: String, val translateCode: String) {
    CHINESE("Chinese (中文)", "\uD83C\uDDE8\uD83C\uDDF3", "zh"),
    JAPANESE("Japanese (日本語)", "\uD83C\uDDEF\uD83C\uDDF5", "ja"),
    KOREAN("Korean (한국어)", "\uD83C\uDDF0\uD83C\uDDF7", "ko"),
    DEVANAGARI("Hindi / Devanagari", "\uD83C\uDDEE\uD83C\uDDF3", "hi"),
    LATIN("English / Latin", "\uD83C\uDDFA\uD83C\uDDF8", "en")
}

enum class OcrSpeed(val label: String, val intervalMs: Long) {
    FAST("⚡ Fast (~100ms)", 100L),
    BALANCED("Balanced (~180ms)", 180L),
    BATTERY("Battery (~320ms)", 320L)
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

enum class SubtitleColorPreset(val hex: String, val argb: Int, val label: String) {
    WHITE("#FFFFFF", 0xFFFFFFFF.toInt(), "White"),
    GRAY("#D1D5DB", 0xFFD1D5DB.toInt(), "Gray"),
    YELLOW("#FDE047", 0xFFFDE047.toInt(), "Yellow"),
    GREEN("#4ADE80", 0xFF4ADE80.toInt(), "Green"),
    BLUE("#60A5FA", 0xFF60A5FA.toInt(), "Blue"),
    ORANGE("#FB923C", 0xFFFB923C.toInt(), "Orange"),
    RED("#F87171", 0xFFF87171.toInt(), "Red")
}

/** Normalized screen coordinates (0f..1f) so saved boxes adapt to resizing. */
data class OcrRegion(
    val rx: Float,
    val ry: Float,
    val rw: Float,
    val rh: Float
)

data class LanguageItem(
    val code: String,          // ML Kit BCP-47 short code (e.g. "en", "zh", "hi")
    val englishName: String,
    val nativeName: String,
    val flag: String
)

data class SubtitleEntry(
    val id: String = UUID.randomUUID().toString(),
    val originalText: String,
    val translatedText: String = "",
    val latencyMs: Long = 0L,
    val timestampMs: Long = System.currentTimeMillis()
)

data class CmasterSettings(
    val sourceScript: OcrScript = OcrScript.CHINESE,
    val sourceLangCode: String = "zh",
    val targetLangCode: String = "en",

    // Quick toggles
    val ignorePinyin: Boolean = true,
    val showOcrBox: Boolean = true,
    val tapThrough: Boolean = false,
    val autoClearBlank: Boolean = true,

    // OCR tuning
    val ocrSensitivityPct: Int = 4,     // 1..25 (% changed pixels)
    val ocrSpeed: OcrSpeed = OcrSpeed.FAST,

    // Saved capture regions per orientation
    val portraitRegion: OcrRegion? = null,
    val landscapeRegion: OcrRegion? = null,

    // Subtitle appearance
    val displayMode: DisplayMode = DisplayMode.BOTH,
    val subtitleLayout: SubtitleLayout = SubtitleLayout.BLOCKS,
    val originalColorHex: String = SubtitleColorPreset.WHITE.hex,
    val translationColorHex: String = SubtitleColorPreset.ORANGE.hex,
    val alignment: SubtitleAlign = SubtitleAlign.CENTER,
    val font: SubtitleFont = SubtitleFont.SYSTEM,
    val fontSizePx: Int = 18,
    val maxLines: Int = 3,
    val bgOpacity: Int = 82,
    val autoClearSeconds: Int = 8,
    val minDisplaySeconds: Int = 2,     // Each line stays visible at least 2s before blank auto-clear
    val phraseDelayMs: Int = 500,       // Minimum 0.5s gap before the next new phrase moves in
    val visibleHistoryLines: Int = 3,   // How many rolling lines show at once (newest bottom, older move UP)

    // Overlay position & resizable size
    val overlayX: Int = 24,
    val overlayY: Int = 180,
    val overlayWidthDp: Int = 340,
    val overlayHeightDp: Int = 136      // Fixed resizable box height (dp)
)

data class SessionState(
    val isRunning: Boolean = false,
    val statusText: String = "Ready",
    val modelStatus: String = "Checking offline pack…",
    val isModelReady: Boolean = false,
    val isDownloadingModel: Boolean = false,
    val entries: List<SubtitleEntry> = emptyList(),
    val visibleLines: List<SubtitleEntry> = emptyList(), // Rolling queue shown in overlay (oldest top -> newest bottom)
    val currentOriginal: String = "",
    val currentTranslation: String = "",
    val lastLineShownAtMs: Long = 0L,
    val lastLatencyMs: Long = 0L,
    val isTapThroughActive: Boolean = false,
    val isOverlayVisible: Boolean = true,
    val errorBanner: String? = null
)
