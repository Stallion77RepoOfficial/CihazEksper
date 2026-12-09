package com.cihazeksper.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Sade, yuksek kontrastli, profesyonel donanim teshis paleti
val NavyBg = Color(0xFF0B0E14)
val CardBg = Color(0xFF141923)
val SurfaceElevated = Color(0xFF1B2230)
val CardBorder = Color(0xFF263042)
val AccentBlue = Color(0xFF3B82F6)
val AccentGreen = Color(0xFF10B981)
val AccentAmber = Color(0xFFF59E0B)
val AccentRed = Color(0xFFEF4444)
val TextPrimary = Color(0xFFF1F5F9)
val TextMuted = Color(0xFF8A96A8)

private val CihazEksperColors = darkColorScheme(
    primary = AccentBlue,
    secondary = AccentGreen,
    background = NavyBg,
    surface = CardBg,
    surfaceVariant = SurfaceElevated,
    outline = CardBorder,
    onPrimary = Color(0xFFFFFFFF),
    onBackground = TextPrimary,
    onSurface = TextPrimary
)

@Composable
fun CihazEksperTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CihazEksperColors,
        content = content
    )
}
