package com.cmaster.livesubtitles.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cmaster.livesubtitles.data.CmasterSettings
import com.cmaster.livesubtitles.data.DisplayMode
import com.cmaster.livesubtitles.data.OcrSpeed
import com.cmaster.livesubtitles.data.SubtitleAlign
import com.cmaster.livesubtitles.data.SubtitleColorPreset
import com.cmaster.livesubtitles.data.SubtitleFont
import com.cmaster.livesubtitles.data.SubtitleLayout
import com.cmaster.livesubtitles.ui.theme.CmasterColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubtitleSettingsSheet(
    settings: CmasterSettings,
    onUpdate: ((CmasterSettings) -> CmasterSettings) -> Unit,
    onResetSavedBoxes: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CmasterColors.SurfaceSheet,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.45f))
            )
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.88f)) {
            Text(
                text = "OCR Subtitle Settings",
                color = CmasterColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                SectionLabel("CAPTURE SPEED")
                SegmentedRow(
                    options = OcrSpeed.entries.map { it.label.substringBefore(" (") },
                    selectedIndex = OcrSpeed.entries.indexOf(settings.ocrSpeed),
                    onSelect = { idx -> onUpdate { it.copy(ocrSpeed = OcrSpeed.entries[idx]) } }
                )

                Spacer(modifier = Modifier.height(18.dp))

                SectionLabel("CHANGE SENSITIVITY (LOWER = MORE SENSITIVE)")
                LabeledSlider(
                    valueLabel = "${settings.ocrSensitivityPct}%",
                    value = settings.ocrSensitivityPct.toFloat(),
                    range = 1f..25f,
                    steps = 23,
                    onValueChange = { v -> onUpdate { it.copy(ocrSensitivityPct = v.roundToInt()) } }
                )

                Spacer(modifier = Modifier.height(18.dp))

                SectionLabel("MIN READ TIME (BEFORE DISAPPEARING)")
                LabeledSlider(
                    valueLabel = "${settings.minDisplaySeconds} s",
                    value = settings.minDisplaySeconds.toFloat(),
                    range = 1f..8f,
                    steps = 6,
                    onValueChange = { v -> onUpdate { it.copy(minDisplaySeconds = v.roundToInt()) } }
                )

                Spacer(modifier = Modifier.height(18.dp))

                SectionLabel("NEXT PHRASE DELAY (PACING)")
                LabeledSlider(
                    valueLabel = "%.1f s".format(settings.phraseDelayMs / 1000f),
                    value = settings.phraseDelayMs.toFloat(),
                    range = 0f..2000f,
                    steps = 19,
                    onValueChange = { v ->
                        val snapped = ((v / 100f).roundToInt() * 100).coerceIn(0, 2000)
                        onUpdate { it.copy(phraseDelayMs = snapped) }
                    }
                )

                Spacer(modifier = Modifier.height(18.dp))

                SectionLabel("ROLLING LINES (OLD LINES MOVE UP)")
                LabeledSlider(
                    valueLabel = "${settings.visibleHistoryLines}",
                    value = settings.visibleHistoryLines.toFloat(),
                    range = 1f..6f,
                    steps = 4,
                    onValueChange = { v -> onUpdate { it.copy(visibleHistoryLines = v.roundToInt()) } }
                )

                Spacer(modifier = Modifier.height(18.dp))

                SectionLabel("TRANSLATION BOX WIDTH")
                LabeledSlider(
                    valueLabel = "${settings.overlayWidthDp} dp",
                    value = settings.overlayWidthDp.toFloat(),
                    range = 200f..560f,
                    steps = 17,
                    onValueChange = { v -> onUpdate { it.copy(overlayWidthDp = v.roundToInt()) } }
                )

                Spacer(modifier = Modifier.height(18.dp))

                SectionLabel("TRANSLATION BOX HEIGHT")
                LabeledSlider(
                    valueLabel = "${settings.overlayHeightDp} dp",
                    value = settings.overlayHeightDp.toFloat(),
                    range = 72f..360f,
                    steps = 17,
                    onValueChange = { v -> onUpdate { it.copy(overlayHeightDp = v.roundToInt()) } }
                )

                Spacer(modifier = Modifier.height(18.dp))

                SectionLabel("DISPLAY MODE")
                SegmentedRow(
                    options = DisplayMode.entries.map { it.label },
                    selectedIndex = DisplayMode.entries.indexOf(settings.displayMode),
                    onSelect = { idx -> onUpdate { it.copy(displayMode = DisplayMode.entries[idx]) } }
                )

                Spacer(modifier = Modifier.height(18.dp))

                SectionLabel("SUBTITLE LAYOUT")
                SegmentedRow(
                    options = SubtitleLayout.entries.map { it.label },
                    selectedIndex = SubtitleLayout.entries.indexOf(settings.subtitleLayout),
                    onSelect = { idx -> onUpdate { it.copy(subtitleLayout = SubtitleLayout.entries[idx]) } }
                )

                Spacer(modifier = Modifier.height(18.dp))

                SectionLabel("ORIGINAL TEXT COLOR")
                ColorSwatchRow(settings.originalColorHex) { hex ->
                    onUpdate { it.copy(originalColorHex = hex) }
                }

                Spacer(modifier = Modifier.height(18.dp))

                SectionLabel("TRANSLATION TEXT COLOR")
                ColorSwatchRow(settings.translationColorHex) { hex ->
                    onUpdate { it.copy(translationColorHex = hex) }
                }

                Spacer(modifier = Modifier.height(18.dp))

                SectionLabel("TEXT ALIGNMENT")
                SegmentedRow(
                    options = SubtitleAlign.entries.map { it.label },
                    selectedIndex = SubtitleAlign.entries.indexOf(settings.alignment),
                    onSelect = { idx -> onUpdate { it.copy(alignment = SubtitleAlign.entries[idx]) } }
                )

                Spacer(modifier = Modifier.height(18.dp))

                SectionLabel("FONT")
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SubtitleFont.entries.forEach { font ->
                        val active = font == settings.font
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color(0xFF1D346A) else CmasterColors.SurfaceCardAlt)
                                .border(1.dp, if (active) CmasterColors.GlowBright else CmasterColors.BorderSubtle, RoundedCornerShape(10.dp))
                                .clickable { onUpdate { it.copy(font = font) } }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = font.label,
                                color = if (active) Color.White else CmasterColors.TextSecondary,
                                fontSize = 13.5.sp,
                                fontFamily = composeFontFamily(font)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                SectionLabel("FONT SIZE")
                LabeledSlider("${settings.fontSizePx} px", settings.fontSizePx.toFloat(), 12f..34f, 21) { v ->
                    onUpdate { it.copy(fontSizePx = v.roundToInt()) }
                }

                Spacer(modifier = Modifier.height(14.dp))

                SectionLabel("MAX LINES")
                LabeledSlider("${settings.maxLines}", settings.maxLines.toFloat(), 1f..6f, 4) { v ->
                    onUpdate { it.copy(maxLines = v.roundToInt()) }
                }

                Spacer(modifier = Modifier.height(14.dp))

                SectionLabel("BACKGROUND OPACITY")
                LabeledSlider("${settings.bgOpacity}%", settings.bgOpacity.toFloat(), 0f..100f, 9) { v ->
                    onUpdate { it.copy(bgOpacity = v.roundToInt()) }
                }

                Spacer(modifier = Modifier.height(14.dp))

                SectionLabel("AUTO CLEAR")
                LabeledSlider(
                    if (settings.autoClearSeconds == 0) "Off" else "${settings.autoClearSeconds} s",
                    settings.autoClearSeconds.toFloat(), 0f..30f, 9
                ) { v -> onUpdate { it.copy(autoClearSeconds = v.roundToInt()) } }

                Spacer(modifier = Modifier.height(20.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CmasterColors.SurfaceCardAlt)
                        .border(1.dp, CmasterColors.BorderSubtle, RoundedCornerShape(12.dp))
                        .clickable(onClick = onResetSavedBoxes)
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Reset Saved Subtitle Boxes",
                        color = CmasterColors.DangerRed,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
            }

            // Pinned live preview footer
            val bgAlpha = (settings.bgOpacity.coerceIn(0, 100) / 100f).coerceIn(0.15f, 1f)
            val origColor = parseComposeColor(settings.originalColorHex, Color.White)
            val transColor = parseComposeColor(settings.translationColorHex, CmasterColors.AmberText)
            val align = if (settings.alignment == SubtitleAlign.CENTER) TextAlign.Center else TextAlign.Start
            val fontFamily = composeFontFamily(settings.font)
            val spSize = settings.fontSizePx.coerceIn(13, 24).sp

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CmasterColors.SurfaceSheet)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = bgAlpha))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = if (settings.alignment == SubtitleAlign.CENTER) Alignment.CenterHorizontally else Alignment.Start
                ) {
                    if (settings.displayMode != DisplayMode.TRANSLATION) {
                        Text("可是这只也不行", color = origColor, fontSize = spSize, fontFamily = fontFamily, textAlign = align)
                    }
                    if (settings.displayMode == DisplayMode.BOTH) Spacer(modifier = Modifier.height(2.dp))
                    if (settings.displayMode != DisplayMode.ORIGINAL) {
                        Text(
                            "But this one doesn't work either.",
                            color = transColor,
                            fontSize = spSize,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily,
                            textAlign = align
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = CmasterColors.TextSecondary,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.7.sp,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun SegmentedRow(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF0C1226))
            .border(1.dp, CmasterColors.BorderSubtle, RoundedCornerShape(22.dp))
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { idx, label ->
            val active = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(19.dp))
                    .background(if (active) CmasterColors.ActiveSegment else Color.Transparent)
                    .clickable { onSelect(idx) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (active) Color.White else CmasterColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(selectedHex: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SubtitleColorPreset.entries.forEach { preset ->
            val selected = preset.hex.equals(selectedHex, ignoreCase = true)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .then(if (selected) Modifier.border(3.dp, Color(0xFF3B82F6), CircleShape) else Modifier)
                    .padding(if (selected) 3.dp else 0.dp)
                    .clip(CircleShape)
                    .background(Color(preset.argb))
                    .clickable { onSelect(preset.hex) }
            )
        }
    }
}

@Composable
private fun LabeledSlider(
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = valueLabel,
            color = CmasterColors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(68.dp)
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF3B82F6),
                activeTrackColor = Color(0xFF3B82F6),
                inactiveTrackColor = Color(0xFF283457)
            )
        )
    }
}

fun composeFontFamily(font: SubtitleFont): FontFamily = when (font) {
    SubtitleFont.SYSTEM -> FontFamily.Default
    SubtitleFont.SANS_SERIF -> FontFamily.SansSerif
    SubtitleFont.SERIF -> FontFamily.Serif
    SubtitleFont.MONOSPACE -> FontFamily.Monospace
}
