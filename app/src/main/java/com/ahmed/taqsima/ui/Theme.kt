package com.ahmed.taqsima.ui

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Taqsima palette (Ember design direction, v1.2.0):
 * deep slate background, football-green CTA, teal secondary, and a
 * distinct accent per level so the 2x2 grid is scannable at a glance.
 */
val AppBackground = Color(0xFF0F172A)
val CardSurface = Color(0xFF1E293B)
val ElevatedSurface = Color(0xFF334155)
val PitchGreen = Color(0xFF22C55E)
val TealAccent = Color(0xFF2DD4BF)
val TextPrimary = Color(0xFFF8FAFC)
val MutedText = Color(0xFF94A3B8)
val ErrorColor = Color(0xFFF87171)

/** Backwards-compatible aliases used across Screens.kt. */
val DpadSurface = ElevatedSurface
val ButtonBorder = ElevatedSurface
val TealDarkText = Color(0xFF052E16)
val TeamAmber = Color(0xFF6EE7B7)

/** Per-level accents: sky, violet, amber, rose. */
val LevelAccents = listOf(
    Color(0xFF38BDF8),
    Color(0xFFA78BFA),
    Color(0xFFFBBF24),
    Color(0xFFFB7185),
)

/** Results teams stay in the green/teal family for readability. */
val TeamColors = listOf(PitchGreen, TealAccent, TeamAmber)

private val DarkColors = darkColorScheme(
    primary = PitchGreen,
    onPrimary = TealDarkText,
    primaryContainer = Color(0xFF14532D),
    onPrimaryContainer = Color(0xFFDCFCE7),
    secondary = TealAccent,
    onSecondary = Color(0xFF042F2E),
    background = AppBackground,
    onBackground = TextPrimary,
    surface = CardSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedSurface,
    onSurfaceVariant = MutedText,
    outline = ElevatedSurface,
    error = ErrorColor,
    onError = Color(0xFF450A0A),
)

@Composable
fun TaqsimaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkColors, content = content)
}
