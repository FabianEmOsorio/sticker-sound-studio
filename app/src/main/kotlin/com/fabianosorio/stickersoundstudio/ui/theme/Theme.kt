package com.fabianosorio.stickersoundstudio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val StudioBg = Color(0xFF0B0E14)
val StudioSurface = Color(0xFF141923)
val StudioSurfaceVariant = Color(0xFF1D2432)
val StudioBorder = Color(0xFF2B3447)

val AccentGreen = Color(0xFF25D366)
val AccentCyan = Color(0xFF22D3EE)
val AccentPurple = Color(0xFFA855F7)
val AccentAmber = Color(0xFFF59E0B)
val AccentEmerald = Color(0xFF10B981)
val AccentRose = Color(0xFFF43F5E)

val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)

private val DarkStudioColorScheme = darkColorScheme(
    primary = AccentGreen,
    onPrimary = Color(0xFF062110),
    primaryContainer = Color(0xFF133A24),
    onPrimaryContainer = Color(0xFFB7F5CD),
    secondary = AccentCyan,
    onSecondary = Color(0xFF04232A),
    tertiary = AccentPurple,
    background = StudioBg,
    onBackground = TextPrimary,
    surface = StudioSurface,
    onSurface = TextPrimary,
    surfaceVariant = StudioSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = StudioBorder,
    error = AccentRose,
    onError = Color.White
)

@Composable
fun StickerSoundStudioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkStudioColorScheme,
        typography = Typography,
        content = content
    )
}
