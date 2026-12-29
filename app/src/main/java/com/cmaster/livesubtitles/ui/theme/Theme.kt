package com.cmaster.livesubtitles.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object CmasterColors {
    val Background = Color(0xFF05070D)
    val BackgroundDeep = Color(0xFF030408)
    val GlowBlue = Color(0xFF2563EB)
    val GlowBright = Color(0xFF3B82F6)
    val GlowSoft = Color(0xFF60A5FA)
    val CyanAccent = Color(0xFF67E8F9)

    val SurfaceSheet = Color(0xFF131730)
    val SurfaceCard = Color(0xFF0E1529)
    val SurfaceCardAlt = Color(0xFF19213E)
    val SurfaceElevated = Color(0xFF1E2748)
    val BorderSubtle = Color(0xFF253257)
    val BorderBright = Color(0xFF3B82F6)

    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)

    val Amber = Color(0xFFF59E0B)
    val AmberText = Color(0xFFFB923C)
    val AmberBg = Color(0xFF261808)
    val AmberBorder = Color(0xFF78440E)

    val ActiveSegment = Color(0xFF224285)
    val ActiveSegmentBorder = Color(0xFF3B82F6)
    val SuccessGreen = Color(0xFF4ADE80)
    val DangerRed = Color(0xFFF87171)
}

private val CmasterDarkScheme = darkColorScheme(
    primary = CmasterColors.GlowBright,
    onPrimary = Color.White,
    secondary = CmasterColors.Amber,
    onSecondary = Color.Black,
    background = CmasterColors.Background,
    onBackground = CmasterColors.TextPrimary,
    surface = CmasterColors.SurfaceSheet,
    onSurface = CmasterColors.TextPrimary,
    surfaceVariant = CmasterColors.SurfaceCardAlt,
    onSurfaceVariant = CmasterColors.TextSecondary,
    outline = CmasterColors.BorderSubtle
)

@Composable
fun CmasterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CmasterDarkScheme,
        content = content
    )
}
