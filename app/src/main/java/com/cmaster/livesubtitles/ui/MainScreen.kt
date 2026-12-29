package com.cmaster.livesubtitles.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cmaster.livesubtitles.data.AudioSource
import com.cmaster.livesubtitles.data.CmasterSettings
import com.cmaster.livesubtitles.data.DisplayMode
import com.cmaster.livesubtitles.data.Languages
import com.cmaster.livesubtitles.data.PhoneAudioSttMode
import com.cmaster.livesubtitles.data.SessionState
import com.cmaster.livesubtitles.data.SubtitleColorPreset
import com.cmaster.livesubtitles.ui.theme.CmasterColors

@Composable
fun MainScreen(
    settings: CmasterSettings,
    session: SessionState,
    hasOverlayPermission: Boolean,
    onSelectSource: (AudioSource) -> Unit,
    onToggleAdvanced: (Boolean) -> Unit,
    onToggleSpeak: (Boolean) -> Unit,
    onToggleTapThrough: (Boolean) -> Unit,
    onToggleOffline: (Boolean) -> Unit,
    onStartOrStop: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPlans: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    onOpenInfo: (InfoTopic) -> Unit,
    onOpenSourceLang: () -> Unit,
    onOpenTargetLang: () -> Unit,
    onSwapLanguages: () -> Unit,
    onRequestOverlayPermission: () -> Unit
) {
    val srcLang = Languages.byCode(settings.sourceLangCode)
    val tgtLang = Languages.byCode(settings.targetLangCode)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CmasterColors.Background)
    ) {
        // Ambient top blue glow (matches screenshot 3)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF2858B8).copy(alpha = 0.72f),
                            Color(0xFF0E2154).copy(alpha = 0.35f),
                            Color.Transparent
                        ),
                        radius = 560f
                    )
                )
        )

        // Ambient center glow halo behind START button
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 180.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(420.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                if (session.isRunning) Color(0xFF3B82F6).copy(alpha = 0.45f)
                                else Color(0xFF1D4ED8).copy(alpha = 0.38f),
                                Color(0xFF0B1C4A).copy(alpha = 0.18f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        // Main vertical layout
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Top bar: gear (left), brand mark (center), minutes + cart (right)
            TopBar(
                settings = settings,
                session = session,
                onOpenSettings = onOpenSettings,
                onOpenHistory = onOpenHistory,
                onOpenPlans = onOpenPlans
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Source segmented toggle: Phone audio | Microphone
            SourceSegmentedToggle(
                selected = settings.source,
                onSelect = onSelectSource
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Scrollable middle area so small screens never clip
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Feature toggles card
                FeatureTogglesCard(
                    settings = settings,
                    onToggleAdvanced = onToggleAdvanced,
                    onToggleSpeak = onToggleSpeak,
                    onToggleTapThrough = onToggleTapThrough,
                    onToggleOffline = onToggleOffline,
                    onOpenTtsSettings = onOpenTtsSettings,
                    onOpenInfo = onOpenInfo
                )

                // Active live subtitle card (mirrors Screenshot 8 when running!)
                if (session.isRunning) {
                    Spacer(modifier = Modifier.height(16.dp))
                    LiveCaptionBox(session = session, settings = settings)
                } else {
                    Spacer(modifier = Modifier.height(52.dp))
                }

                // Glowing START / STOP Orb
                Spacer(modifier = Modifier.height(14.dp))
                GlowingStartOrb(
                    isRunning = session.isRunning,
                    elapsedSeconds = session.elapsedSeconds,
                    onClick = onStartOrStop
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Smart status / overlay permission / mode banner
                StatusBanner(
                    settings = settings,
                    session = session,
                    hasOverlayPermission = hasOverlayPermission,
                    onRequestOverlayPermission = onRequestOverlayPermission,
                    onOpenSettings = onOpenSettings,
                    onOpenPlans = onOpenPlans
                )

                Spacer(modifier = Modifier.height(14.dp))
            }

            // Bottom language selector bar: RECOGNITION ⇄ TRANSLATION
            BottomLanguageBar(
                sourceFlag = srcLang.flag,
                sourceName = srcLang.nativeName,
                targetFlag = tgtLang.flag,
                targetName = tgtLang.nativeName,
                onOpenSource = onOpenSourceLang,
                onOpenTarget = onOpenTargetLang,
                onSwap = onSwapLanguages
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun TopBar(
    settings: CmasterSettings,
    session: SessionState,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenPlans: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Gear + subtle History button
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircleIconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Subtitle Settings",
                    tint = Color(0xFFCBD5E1),
                    modifier = Modifier.size(22.dp)
                )
            }
            if (session.entries.isNotEmpty()) {
                Spacer(modifier = Modifier.width(8.dp))
                CircleIconButton(onClick = onOpenHistory) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = "Transcript History",
                        tint = Color(0xFF93C5FD),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Center: CM Cmaster emblem
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0F1B36))
                    .border(1.dp, CmasterColors.CyanAccent.copy(alpha = 0.55f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "CM",
                    color = CmasterColors.CyanAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Cmaster",
                color = CmasterColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Right: Minutes / Free label + Cart icon button
        Row(verticalAlignment = Alignment.CenterVertically) {
            val badgeLabel = if (settings.unlimitedMode) {
                "Free ∞"
            } else {
                "${settings.freeMinutesRemaining} min"
            }
            Text(
                text = badgeLabel,
                color = Color(0xFFCBD5E1),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(end = 8.dp)
            )
            CircleIconButton(onClick = onOpenPlans) {
                Icon(
                    imageVector = Icons.Rounded.ShoppingCart,
                    contentDescription = "Plans",
                    tint = Color(0xFFCBD5E1),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun CircleIconButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun SourceSegmentedToggle(
    selected: AudioSource,
    onSelect: (AudioSource) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(23.dp))
            .background(Color(0xFF0C152B).copy(alpha = 0.85f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(23.dp))
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SegmentTab(
            label = "Phone audio",
            active = selected == AudioSource.PHONE_AUDIO,
            modifier = Modifier.weight(1f),
            onClick = { onSelect(AudioSource.PHONE_AUDIO) }
        )
        SegmentTab(
            label = "Microphone",
            active = selected == AudioSource.MICROPHONE,
            modifier = Modifier.weight(1f),
            onClick = { onSelect(AudioSource.MICROPHONE) }
        )
    }
}

@Composable
private fun SegmentTab(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (active) CmasterColors.ActiveSegment else Color.Transparent,
        animationSpec = tween(180),
        label = "segBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (active) Color.White else CmasterColors.TextSecondary,
        animationSpec = tween(180),
        label = "segTxt"
    )

    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bgColor)
            .then(
                if (active) Modifier.border(
                    1.dp,
                    CmasterColors.ActiveSegmentBorder.copy(alpha = 0.45f),
                    RoundedCornerShape(20.dp)
                ) else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 14.5.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun FeatureTogglesCard(
    settings: CmasterSettings,
    onToggleAdvanced: (Boolean) -> Unit,
    onToggleSpeak: (Boolean) -> Unit,
    onToggleTapThrough: (Boolean) -> Unit,
    onToggleOffline: (Boolean) -> Unit,
    onOpenTtsSettings: () -> Unit,
    onOpenInfo: (InfoTopic) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CmasterColors.SurfaceCard.copy(alpha = 0.78f))
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        ToggleRow(
            title = "Advanced Translator",
            checked = settings.advancedTranslator,
            onCheckedChange = onToggleAdvanced,
            trailingIcon = {
                Icon(
                    imageVector = Icons.Outlined.HelpOutline,
                    contentDescription = "Info",
                    tint = Color(0xFF94A3B8),
                    modifier = Modifier
                        .size(21.dp)
                        .clickable { onOpenInfo(InfoTopic.ADVANCED_TRANSLATOR) }
                )
            }
        )
        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

        ToggleRow(
            title = "Speak Translations",
            checked = settings.speakTranslations,
            onCheckedChange = onToggleSpeak,
            trailingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Voice settings",
                    tint = Color(0xFF94A3B8),
                    modifier = Modifier
                        .size(21.dp)
                        .clickable(onClick = onOpenTtsSettings)
                )
            }
        )
        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

        ToggleRow(
            title = "Tap-through",
            checked = settings.tapThrough,
            onCheckedChange = onToggleTapThrough,
            trailingIcon = {
                Icon(
                    imageVector = Icons.Outlined.HelpOutline,
                    contentDescription = "Info",
                    tint = Color(0xFF94A3B8),
                    modifier = Modifier
                        .size(21.dp)
                        .clickable { onOpenInfo(InfoTopic.TAP_THROUGH) }
                )
            }
        )
        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

        ToggleRow(
            title = "Offline",
            badgeText = "3 days free",
            checked = settings.offlineMode,
            onCheckedChange = onToggleOffline,
            trailingIcon = {
                Icon(
                    imageVector = Icons.Outlined.HelpOutline,
                    contentDescription = "Info",
                    tint = Color(0xFF94A3B8),
                    modifier = Modifier
                        .size(21.dp)
                        .clickable { onOpenInfo(InfoTopic.OFFLINE) }
                )
            }
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    badgeText: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    trailingIcon: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = CmasterColors.TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
        if (badgeText != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF193066))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badgeText,
                    color = Color(0xFF93C5FD),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        trailingIcon()
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.scale(0.86f),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = CmasterColors.GlowBright,
                uncheckedThumbColor = Color(0xFF94A3B8),
                uncheckedTrackColor = Color(0xFF1E293B),
                uncheckedBorderColor = Color(0xFF475569)
            )
        )
    }
}

@Composable
private fun LiveCaptionBox(
    session: SessionState,
    settings: CmasterSettings
) {
    val origColor = parseComposeColor(settings.originalColorHex, Color(SubtitleColorPreset.WHITE.argb))
    val transColor = parseComposeColor(settings.translationColorHex, Color(SubtitleColorPreset.ORANGE.argb))
    val latestFinal = session.entries.lastOrNull()
    val origText = session.partialOriginal.ifBlank { latestFinal?.originalText.orEmpty() }
    val transText = session.partialTranslation.ifBlank { latestFinal?.translatedText.orEmpty() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0A0E1C).copy(alpha = 0.9f))
            .border(1.dp, CmasterColors.GlowBright.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(CmasterColors.SuccessGreen)
            )
            Text(
                text = session.statusText,
                color = CmasterColors.TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (origText.isBlank() && transText.isBlank()) {
            Text(
                text = "Speak or play audio — live subtitles appear here and in the floating window.",
                color = CmasterColors.TextMuted,
                fontSize = 14.sp,
                textAlign = TextAlign.Start
            )
        } else {
            if (settings.displayMode == DisplayMode.BOTH || settings.displayMode == DisplayMode.ORIGINAL) {
                Text(
                    text = origText,
                    color = origColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 22.sp,
                    maxLines = settings.maxLines,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (settings.displayMode == DisplayMode.BOTH && transText.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
            }
            if ((settings.displayMode == DisplayMode.BOTH || settings.displayMode == DisplayMode.TRANSLATION) && transText.isNotBlank()) {
                Text(
                    text = transText,
                    color = transColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 22.sp,
                    maxLines = settings.maxLines,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun GlowingStartOrb(
    isRunning: Boolean,
    elapsedSeconds: Int,
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orbPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isRunning) 1.07f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isRunning) 1000 else 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            // Outer halo ring
            Box(
                modifier = Modifier
                    .size(198.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                (if (isRunning) Color(0xFF93C5FD) else Color(0xFF3B82F6)).copy(alpha = 0.42f),
                                Color.Transparent
                            )
                        )
                    )
            )

            // Glossy 3D blue orb button
            Box(
                modifier = Modifier
                    .size(166.dp)
                    .shadow(
                        elevation = 28.dp,
                        shape = CircleShape,
                        ambientColor = CmasterColors.GlowBright,
                        spotColor = CmasterColors.GlowSoft
                    )
                    .clip(CircleShape)
                    .background(
                        if (isRunning) {
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFFC7D2FE),
                                    Color(0xFF818CF8),
                                    Color(0xFF4F46E5)
                                )
                            )
                        } else {
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF7CB2FF),
                                    Color(0xFF4C88FF),
                                    Color(0xFF2D66E8)
                                )
                            )
                        }
                    )
                    .border(
                        width = 1.5.dp,
                        color = Color.White.copy(alpha = 0.32f),
                        shape = CircleShape
                    )
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isRunning) "STOP" else "START",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    if (isRunning) {
                        val mm = elapsedSeconds / 60
                        val ss = elapsedSeconds % 60
                        Text(
                            text = "%02d:%02d".format(mm, ss),
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusBanner(
    settings: CmasterSettings,
    session: SessionState,
    hasOverlayPermission: Boolean,
    onRequestOverlayPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPlans: () -> Unit
) {
    val (iconEmoji, label, onClick) = when {
        !hasOverlayPermission -> Triple(
            "\uD83E\uDE9F",
            "Allow overlay to float subtitles over any app",
            onRequestOverlayPermission
        )
        session.errorBanner != null -> Triple(
            "\u26A0\uFE0F",
            session.errorBanner,
            onOpenSettings
        )
        settings.source == AudioSource.PHONE_AUDIO &&
            settings.phoneAudioSttMode == PhoneAudioSttMode.SPEAKER_LOOPBACK &&
            settings.geminiApiKey.isBlank() &&
            settings.openAiApiKey.isBlank() -> Triple(
            "\uD83D\uDCA1",
            "Free Acoustic Mode active · Add Gemini key for silent audio",
            onOpenSettings
        )
        else -> Triple(
            "\u2728",
            if (settings.unlimitedMode) "Free Cloud Engine ready · Dual Subtitles" else "Manage minutes & plans",
            onOpenPlans
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CmasterColors.AmberBg.copy(alpha = 0.92f))
            .border(1.dp, CmasterColors.AmberBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = iconEmoji, fontSize = 16.sp)
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            color = CmasterColors.TextPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = CmasterColors.Amber,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun BottomLanguageBar(
    sourceFlag: String,
    sourceName: String,
    targetFlag: String,
    targetName: String,
    onOpenSource: () -> Unit,
    onOpenTarget: () -> Unit,
    onSwap: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "RECOGNITION",
                color = CmasterColors.TextSecondary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Text(
                text = "TRANSLATION",
                color = CmasterColors.TextSecondary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(27.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF132752),
                            Color(0xFF0E1B3A),
                            Color(0xFF132752)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(27.dp))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenSource)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = sourceFlag, fontSize = 19.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = sourceName,
                    color = Color.White,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable(onClick = onSwap),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = "Swap languages",
                    tint = Color(0xFF93C5FD),
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenTarget)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Text(text = targetFlag, fontSize = 19.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = targetName,
                    color = Color.White,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

fun parseComposeColor(hex: String, fallback: Color): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}
