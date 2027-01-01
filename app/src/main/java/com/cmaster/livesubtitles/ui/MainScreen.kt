package com.cmaster.livesubtitles.ui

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
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cmaster.livesubtitles.data.CmasterSettings
import com.cmaster.livesubtitles.data.DisplayMode
import com.cmaster.livesubtitles.data.Languages
import com.cmaster.livesubtitles.data.SessionState
import com.cmaster.livesubtitles.data.SubtitleColorPreset
import com.cmaster.livesubtitles.ui.theme.CmasterColors

@Composable
fun MainScreen(
    settings: CmasterSettings,
    session: SessionState,
    hasOverlayPermission: Boolean,
    onToggleIgnorePinyin: (Boolean) -> Unit,
    onToggleShowBox: (Boolean) -> Unit,
    onToggleTapThrough: (Boolean) -> Unit,
    onToggleAutoClearBlank: (Boolean) -> Unit,
    onStartOrStop: () -> Unit,
    onSelectBoxNow: () -> Unit,
    onDownloadPack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSourceScript: () -> Unit,
    onOpenTargetLang: () -> Unit,
    onRequestOverlayPermission: () -> Unit
) {
    val srcScript = settings.sourceScript
    val tgtLang = Languages.byCode(settings.targetLangCode)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CmasterColors.Background)
    ) {
        // Ambient top blue glow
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

        // Ambient center glow halo behind START orb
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
                                if (session.isRunning) Color(0xFF38BDF8).copy(alpha = 0.42f)
                                else Color(0xFF1D4ED8).copy(alpha = 0.38f),
                                Color(0xFF0B1C4A).copy(alpha = 0.18f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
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
                                contentDescription = "History",
                                tint = CmasterColors.CyanAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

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
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Cmaster OCR",
                        color = CmasterColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0E2A38))
                        .border(1.dp, CmasterColors.CyanAccent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "100% Local",
                        color = CmasterColors.CyanAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Subtitle mode pill banner
            Text(
                text = "Offline Screen Subtitle OCR · Never pauses YouTube",
                color = CmasterColors.TextSecondary,
                fontSize = 12.5.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Quick OCR toggles card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(CmasterColors.SurfaceCard.copy(alpha = 0.78f))
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    ToggleRow("Ignore pinyin / ruby", settings.ignorePinyin, onToggleIgnorePinyin)
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                    ToggleRow("Show dashed OCR box", settings.showOcrBox, onToggleShowBox)
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                    ToggleRow("Tap-through mode", settings.tapThrough, onToggleTapThrough)
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                    ToggleRow("Clear when line disappears", settings.autoClearBlank, onToggleAutoClearBlank)
                }

                // Quick Redraw Box button when running
                if (session.isRunning) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0E2A3A))
                            .border(1.dp, CmasterColors.CyanAccent.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                            .clickable(onClick = onSelectBoxNow)
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "⬚ Select / Redraw Subtitle Box",
                            color = CmasterColors.CyanAccent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    LiveOcrPreviewBox(session = session, settings = settings)
                } else {
                    Spacer(modifier = Modifier.height(44.dp))
                }

                // Glowing START / STOP Orb
                Spacer(modifier = Modifier.height(14.dp))
                GlowingStartOrb(
                    isRunning = session.isRunning,
                    latencyMs = session.lastLatencyMs,
                    onClick = onStartOrStop
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Offline model / permission status banner
                val (emoji, text, action) = when {
                    !hasOverlayPermission -> Triple(
                        "\uD83E\uDE9F",
                        "Tap to allow 'Display over other apps'",
                        onRequestOverlayPermission
                    )
                    session.errorBanner != null -> Triple(
                        "\u26A0\uFE0F",
                        session.errorBanner,
                        onDownloadPack
                    )
                    session.isDownloadingModel -> Triple(
                        "\u23F3",
                        "Downloading offline translation pack (~30 MB)…",
                        {}
                    )
                    !session.isModelReady -> Triple(
                        "\u2B07\uFE0F",
                        "Download offline ${settings.sourceLangCode.uppercase()} → ${settings.targetLangCode.uppercase()} pack (one-time)",
                        onDownloadPack
                    )
                    else -> Triple(
                        "\u26A1",
                        "Offline pack ready · No mic, no API key, no pause!",
                        onOpenSettings
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (session.isModelReady && hasOverlayPermission && session.errorBanner == null)
                                Color(0xFF0A2420) else CmasterColors.AmberBg
                        )
                        .border(
                            1.dp,
                            if (session.isModelReady && hasOverlayPermission && session.errorBanner == null)
                                Color(0xFF1E6F5C) else CmasterColors.AmberBorder,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable(onClick = action)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = emoji, fontSize = 15.sp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = text,
                        color = CmasterColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = if (session.isModelReady) CmasterColors.SuccessGreen else CmasterColors.Amber,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
            }

            // Bottom language bar: OCR SCRIPT → TARGET LANGUAGE
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("OCR SCRIPT", color = CmasterColors.TextSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("TRANSLATE TO", color = CmasterColors.TextSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(27.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF132752), Color(0xFF0E1B3A), Color(0xFF132752))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(27.dp))
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenSourceScript)
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(srcScript.flag, fontSize = 19.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = srcScript.label.substringBefore(" ("),
                            color = Color.White,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text("→", color = CmasterColors.CyanAccent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenTargetLang)
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(tgtLang.flag, fontSize = 19.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tgtLang.nativeName,
                            color = CmasterColors.AmberText,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CircleIconButton(onClick: () -> Unit, content: @Composable () -> Unit) {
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
private fun ToggleRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = CmasterColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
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
private fun LiveOcrPreviewBox(session: SessionState, settings: CmasterSettings) {
    val origColor = parseComposeColor(settings.originalColorHex, Color(SubtitleColorPreset.WHITE.argb))
    val transColor = parseComposeColor(settings.translationColorHex, Color(SubtitleColorPreset.ORANGE.argb))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0A0E1C).copy(alpha = 0.92f))
            .border(1.dp, CmasterColors.CyanAccent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(session.statusText, color = CmasterColors.CyanAccent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(6.dp))
        if (session.currentOriginal.isBlank() && session.currentTranslation.isBlank()) {
            Text(
                "Switch to your video and watch subtitles translate instantly.",
                color = CmasterColors.TextMuted,
                fontSize = 13.5.sp
            )
        } else {
            if (settings.displayMode != DisplayMode.TRANSLATION) {
                Text(session.currentOriginal, color = origColor, fontSize = 15.sp, maxLines = 2)
            }
            if (settings.displayMode == DisplayMode.BOTH && session.currentTranslation.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
            }
            if (settings.displayMode != DisplayMode.ORIGINAL && session.currentTranslation.isNotBlank()) {
                Text(
                    session.currentTranslation,
                    color = transColor,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun GlowingStartOrb(isRunning: Boolean, latencyMs: Long, onClick: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "orbPulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isRunning) 1.07f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isRunning) 950 else 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(198.dp)
                .scale(pulse)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            (if (isRunning) Color(0xFF38BDF8) else Color(0xFF3B82F6)).copy(alpha = 0.42f),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .size(166.dp)
                .shadow(28.dp, CircleShape, ambientColor = CmasterColors.GlowBright, spotColor = CmasterColors.GlowSoft)
                .clip(CircleShape)
                .background(
                    if (isRunning) Brush.verticalGradient(listOf(Color(0xFF67E8F9), Color(0xFF0EA5E9), Color(0xFF0369A1)))
                    else Brush.verticalGradient(listOf(Color(0xFF7CB2FF), Color(0xFF4C88FF), Color(0xFF2D66E8)))
                )
                .border(1.5.dp, Color.White.copy(alpha = 0.34f), CircleShape)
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
                if (isRunning && latencyMs > 0) {
                    Text(
                        text = "${latencyMs} ms",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

fun parseComposeColor(hex: String, fallback: Color): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
