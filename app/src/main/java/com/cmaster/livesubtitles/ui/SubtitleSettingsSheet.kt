package com.cmaster.livesubtitles.ui

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cmaster.livesubtitles.data.CmasterSettings
import com.cmaster.livesubtitles.data.DisplayMode
import com.cmaster.livesubtitles.data.Languages
import com.cmaster.livesubtitles.data.PhoneAudioSttMode
import com.cmaster.livesubtitles.data.SubtitleAlign
import com.cmaster.livesubtitles.data.SubtitleColorPreset
import com.cmaster.livesubtitles.data.SubtitleFont
import com.cmaster.livesubtitles.data.SubtitleLayout
import com.cmaster.livesubtitles.data.TranslationProvider
import com.cmaster.livesubtitles.ui.theme.CmasterColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubtitleSettingsSheet(
    settings: CmasterSettings,
    onUpdate: ((CmasterSettings) -> CmasterSettings) -> Unit,
    onOpenSignIn: () -> Unit,
    onOpenSupport: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var langMenuOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val uiLang = Languages.byCode(settings.interfaceLangCode)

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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
        ) {
            // Header
            Text(
                text = "Subtitle Settings",
                color = CmasterColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )

            // Scrollable body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                // INTERFACE LANGUAGE
                SectionLabel("INTERFACE LANGUAGE")
                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(25.dp))
                            .background(CmasterColors.SurfaceCardAlt)
                            .border(1.dp, CmasterColors.BorderSubtle, RoundedCornerShape(25.dp))
                            .clickable { langMenuOpen = true }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = uiLang.flag, fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = uiLang.englishName,
                            color = CmasterColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = null,
                            tint = CmasterColors.TextSecondary
                        )
                    }
                    DropdownMenu(
                        expanded = langMenuOpen,
                        onDismissRequest = { langMenuOpen = false },
                        containerColor = CmasterColors.SurfaceCardAlt
                    ) {
                        Languages.INTERFACE_LANGUAGES.forEach { lang ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "${lang.flag}  ${lang.nativeName}",
                                        color = CmasterColors.TextPrimary
                                    )
                                },
                                onClick = {
                                    onUpdate { it.copy(interfaceLangCode = lang.code) }
                                    langMenuOpen = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // ACCOUNT
                SectionLabel("ACCOUNT")
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(CmasterColors.SurfaceCardAlt)
                        .clickable(onClick = onOpenSignIn)
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = if (settings.signedInEmail.isBlank()) "Sign in" else settings.signedInEmail,
                        color = if (settings.signedInEmail.isBlank()) Color(0xFF3B82F6) else CmasterColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // SUPPORT
                SectionLabel("SUPPORT")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(CmasterColors.SurfaceCardAlt)
                        .clickable(onClick = onOpenSupport)
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Email,
                        contentDescription = null,
                        tint = Color(0xFF3B82F6),
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Contact Support",
                        color = CmasterColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // DISPLAY MODE: Both | Original | Translation
                SectionLabel("DISPLAY MODE")
                SegmentedRow(
                    options = DisplayMode.entries.map { it.label },
                    selectedIndex = DisplayMode.entries.indexOf(settings.displayMode),
                    onSelect = { idx ->
                        onUpdate { it.copy(displayMode = DisplayMode.entries[idx]) }
                    }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // SUBTITLE LAYOUT: Blocks | By phrase
                SectionLabel("SUBTITLE LAYOUT")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LayoutOptionCard(
                        title = "Blocks",
                        isByPhrase = false,
                        selected = settings.subtitleLayout == SubtitleLayout.BLOCKS,
                        modifier = Modifier.weight(1f),
                        onClick = { onUpdate { it.copy(subtitleLayout = SubtitleLayout.BLOCKS) } }
                    )
                    LayoutOptionCard(
                        title = "By phrase",
                        isByPhrase = true,
                        selected = settings.subtitleLayout == SubtitleLayout.BY_PHRASE,
                        modifier = Modifier.weight(1f),
                        onClick = { onUpdate { it.copy(subtitleLayout = SubtitleLayout.BY_PHRASE) } }
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "By phrase puts each translation right under its phrase.",
                    color = CmasterColors.TextSecondary,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(22.dp))

                // SHOW WHO IS SPEAKING
                SectionLabel("SHOW WHO IS SPEAKING")
                SettingsToggleRow(
                    title = "Show who is speaking",
                    description = "Each speaker gets their own color. Works with online recognition.",
                    checked = settings.showSpeaker,
                    onCheckedChange = { v -> onUpdate { it.copy(showSpeaker = v) } }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // SPOKEN TRANSLATION
                SectionLabel("SPOKEN TRANSLATION")
                SettingsToggleRow(
                    title = "Speak Translations",
                    description = "Headphones work best. Through the speaker, the app removes its own voice from the microphone and keeps listening while the translation plays, but words spoken over the voice can sometimes be missed.",
                    checked = settings.speakTranslations,
                    onCheckedChange = { v -> onUpdate { it.copy(speakTranslations = v) } }
                )

                Spacer(modifier = Modifier.height(22.dp))

                // ORIGINAL TEXT COLOR
                SectionLabel("ORIGINAL TEXT COLOR")
                ColorSwatchRow(
                    selectedHex = settings.originalColorHex,
                    onSelect = { hex -> onUpdate { it.copy(originalColorHex = hex) } }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // TRANSLATION TEXT COLOR
                SectionLabel("TRANSLATION TEXT COLOR")
                ColorSwatchRow(
                    selectedHex = settings.translationColorHex,
                    onSelect = { hex -> onUpdate { it.copy(translationColorHex = hex) } }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // TEXT ALIGNMENT
                SectionLabel("TEXT ALIGNMENT")
                SegmentedRow(
                    options = SubtitleAlign.entries.map { it.label },
                    selectedIndex = SubtitleAlign.entries.indexOf(settings.alignment),
                    onSelect = { idx ->
                        onUpdate { it.copy(alignment = SubtitleAlign.entries[idx]) }
                    }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // FONT
                SectionLabel("FONT")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SubtitleFont.entries.forEach { font ->
                        val active = font == settings.font
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color(0xFF1D346A) else CmasterColors.SurfaceCardAlt)
                                .border(
                                    width = 1.dp,
                                    color = if (active) CmasterColors.GlowBright else CmasterColors.BorderSubtle,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { onUpdate { it.copy(font = font) } }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = font.label,
                                color = if (active) Color.White else CmasterColors.TextSecondary,
                                fontSize = 13.5.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                fontFamily = composeFontFamily(font)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // FONT SIZE
                SectionLabel("FONT SIZE")
                LabeledSlider(
                    valueLabel = "${settings.fontSizePx} px",
                    value = settings.fontSizePx.toFloat(),
                    range = 12f..34f,
                    steps = 21,
                    onValueChange = { v -> onUpdate { it.copy(fontSizePx = v.roundToInt()) } }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // MAX LINES
                SectionLabel("MAX LINES")
                LabeledSlider(
                    valueLabel = "${settings.maxLines}",
                    value = settings.maxLines.toFloat(),
                    range = 1f..6f,
                    steps = 4,
                    onValueChange = { v -> onUpdate { it.copy(maxLines = v.roundToInt()) } }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // BACKGROUND OPACITY
                SectionLabel("BACKGROUND OPACITY")
                LabeledSlider(
                    valueLabel = "${settings.bgOpacity}%",
                    value = settings.bgOpacity.toFloat(),
                    range = 0f..100f,
                    steps = 9,
                    onValueChange = { v -> onUpdate { it.copy(bgOpacity = v.roundToInt()) } }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // AUTO CLEAR
                SectionLabel("AUTO CLEAR")
                LabeledSlider(
                    valueLabel = if (settings.autoClearSeconds == 0) "Off" else "${settings.autoClearSeconds} s",
                    value = settings.autoClearSeconds.toFloat(),
                    range = 0f..30f,
                    steps = 9,
                    onValueChange = { v -> onUpdate { it.copy(autoClearSeconds = v.roundToInt()) } }
                )

                Spacer(modifier = Modifier.height(24.dp))

                // AI ENGINE & OPTIONAL API KEYS
                SectionLabel("TRANSLATION ENGINE (FREE OR BYOK)")
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TranslationProvider.entries.forEach { provider ->
                        val active = settings.translationProvider == provider
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) Color(0xFF192B5C) else CmasterColors.SurfaceCardAlt)
                                .border(
                                    1.dp,
                                    if (active) CmasterColors.GlowBright else CmasterColors.BorderSubtle,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onUpdate { it.copy(translationProvider = provider) } }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = provider.label,
                                    color = CmasterColors.TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = provider.subtitle,
                                    color = CmasterColors.TextSecondary,
                                    fontSize = 11.5.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(if (active) CmasterColors.GlowBright else Color.Transparent)
                                    .border(
                                        2.dp,
                                        if (active) Color.White else CmasterColors.TextMuted,
                                        CircleShape
                                    )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                SectionLabel("PHONE AUDIO CAPTURE ENGINE")
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PhoneAudioSttMode.entries.forEach { mode ->
                        val active = settings.phoneAudioSttMode == mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) Color(0xFF192B5C) else CmasterColors.SurfaceCardAlt)
                                .border(
                                    1.dp,
                                    if (active) CmasterColors.GlowBright else CmasterColors.BorderSubtle,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onUpdate { it.copy(phoneAudioSttMode = mode) } }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.label,
                                    color = CmasterColors.TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = mode.subtitle,
                                    color = CmasterColors.TextSecondary,
                                    fontSize = 11.5.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(if (active) CmasterColors.GlowBright else Color.Transparent)
                                    .border(
                                        2.dp,
                                        if (active) Color.White else CmasterColors.TextMuted,
                                        CircleShape
                                    )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "For non-pausing YouTube / Phone Audio captions, paste a free Gemini or Groq key below. (No credit card required.)",
                    color = CmasterColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                Spacer(modifier = Modifier.height(10.dp))

                ApiKeyFieldWithLink(
                    label = "Gemini API Key (free tier)",
                    linkLabel = "Get free key ↗",
                    value = settings.geminiApiKey,
                    onValueChange = { key -> onUpdate { it.copy(geminiApiKey = key) } },
                    onOpenLink = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey")))
                        }
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                ApiKeyFieldWithLink(
                    label = "Groq API Key (free tier · ultra-fast Whisper)",
                    linkLabel = "Get free key ↗",
                    value = settings.groqApiKey,
                    onValueChange = { key -> onUpdate { it.copy(groqApiKey = key) } },
                    onOpenLink = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://console.groq.com/keys")))
                        }
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                ApiKeyField(
                    label = "OpenAI API Key (optional — Whisper / GPT-4o mini)",
                    value = settings.openAiApiKey,
                    onValueChange = { key -> onUpdate { it.copy(openAiApiKey = key) } }
                )
                Spacer(modifier = Modifier.height(10.dp))
                ApiKeyField(
                    label = "DeepL API Key (optional — Free :fx or Pro)",
                    value = settings.deepLApiKey,
                    onValueChange = { key -> onUpdate { it.copy(deepLApiKey = key) } }
                )

                Spacer(modifier = Modifier.height(22.dp))
            }

            // PINNED LIVE PREVIEW BAR (matches Screenshots 1, 2, 4!)
            LiveSubtitlePreviewFooter(settings = settings)
        }
    }
}

@Composable
private fun LiveSubtitlePreviewFooter(settings: CmasterSettings) {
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
            if (settings.displayMode == DisplayMode.BOTH || settings.displayMode == DisplayMode.ORIGINAL) {
                Text(
                    text = if (settings.showSpeaker) "S1: こんにちは！お元気ですか？" else "こんにちは！お元気ですか？",
                    color = origColor,
                    fontSize = (spSize.value - 1f).coerceAtLeast(12f).sp,
                    fontFamily = fontFamily,
                    textAlign = align,
                    maxLines = settings.maxLines
                )
            }
            if (settings.displayMode == DisplayMode.BOTH) {
                Spacer(modifier = Modifier.height(2.dp))
            }
            if (settings.displayMode == DisplayMode.BOTH || settings.displayMode == DisplayMode.TRANSLATION) {
                Text(
                    text = "Hi! How are you? Fine, thanks. And you?",
                    color = transColor,
                    fontSize = spSize,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily,
                    textAlign = align,
                    maxLines = settings.maxLines
                )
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
private fun SegmentedRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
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
                    fontSize = 13.5.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun LayoutOptionCard(
    title: String,
    isByPhrase: Boolean,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0B0F21))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) CmasterColors.GlowBright else CmasterColors.BorderSubtle,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Mini bar illustration matching Screenshot 2
        Column(
            modifier = Modifier.width(74.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (!isByPhrase) {
                BarLine(Color.White, 1.0f)
                BarLine(Color.White, 0.7f)
                Spacer(modifier = Modifier.height(2.dp))
                BarLine(CmasterColors.AmberText, 0.95f)
                BarLine(CmasterColors.AmberText, 0.65f)
            } else {
                BarLine(Color.White, 0.85f)
                BarLine(CmasterColors.AmberText, 1.0f)
                Spacer(modifier = Modifier.height(2.dp))
                BarLine(Color.White, 0.68f)
                BarLine(CmasterColors.AmberText, 0.78f)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            color = CmasterColors.TextPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun BarLine(color: Color, fraction: Float) {
    Box(
        modifier = Modifier
            .fillMaxWidth(fraction)
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(color)
    )
}

@Composable
private fun SettingsToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                color = CmasterColors.TextPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.scale(0.88f),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = CmasterColors.GlowBright,
                    uncheckedThumbColor = Color(0xFF94A3B8),
                    uncheckedTrackColor = Color(0xFF1E293B),
                    uncheckedBorderColor = Color(0xFF475569)
                )
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = description,
            color = CmasterColors.TextSecondary,
            fontSize = 12.5.sp,
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun ColorSwatchRow(
    selectedHex: String,
    onSelect: (String) -> Unit
) {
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
                    .then(
                        if (selected) Modifier.border(3.dp, Color(0xFF3B82F6), CircleShape)
                        else Modifier
                    )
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = valueLabel,
            color = CmasterColors.TextPrimary,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(56.dp)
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

@Composable
private fun ApiKeyFieldWithLink(
    label: String,
    linkLabel: String,
    value: String,
    onValueChange: (String) -> Unit,
    onOpenLink: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = CmasterColors.TextSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = linkLabel,
                color = CmasterColors.GlowSoft,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable(onClick = onOpenLink)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text("Paste key here…", color = CmasterColors.TextMuted, fontSize = 13.sp) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CmasterColors.SurfaceCardAlt,
                unfocusedContainerColor = CmasterColors.SurfaceCardAlt,
                focusedBorderColor = CmasterColors.GlowBright,
                unfocusedBorderColor = CmasterColors.BorderSubtle,
                focusedTextColor = CmasterColors.TextPrimary,
                unfocusedTextColor = CmasterColors.TextPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ApiKeyField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = CmasterColors.TextSecondary, fontSize = 12.sp) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = CmasterColors.SurfaceCardAlt,
            unfocusedContainerColor = CmasterColors.SurfaceCardAlt,
            focusedBorderColor = CmasterColors.GlowBright,
            unfocusedBorderColor = CmasterColors.BorderSubtle,
            focusedTextColor = CmasterColors.TextPrimary,
            unfocusedTextColor = CmasterColors.TextPrimary
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

fun composeFontFamily(font: SubtitleFont): FontFamily {
    return when (font) {
        SubtitleFont.SYSTEM -> FontFamily.Default
        SubtitleFont.SANS_SERIF -> FontFamily.SansSerif
        SubtitleFont.SERIF -> FontFamily.Serif
        SubtitleFont.MONOSPACE -> FontFamily.Monospace
    }
}
