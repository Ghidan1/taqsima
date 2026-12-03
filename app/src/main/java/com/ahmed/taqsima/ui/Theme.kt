package com.ahmed.taqsima.ui

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Taqsima dark theme — same slate/teal Zaghlol identity as Zaghlol Caller /
 * Zaghlol Remote, with a football-green accent for the pitch.
 */
val TealAccent = Color(0xFF14B8A6)
val TealDarkText = Color(0xFF042F2E)
val CardSurface = Color(0xFF1A2233)
val DpadSurface = Color(0xFF232E45)
val ButtonBorder = Color(0xFF2C3A52)
val PitchGreen = Color(0xFF22C55E)
val TeamAmber = Color(0xFFF59E0B)
val MutedText = Color(0xFF94A3B8)

/** Team 1 = teal, team 2 = pitch green, team 3 = amber. */
val TeamColors = listOf(TealAccent, PitchGreen, TeamAmber)

private val DarkColors = darkColorScheme(
    primary = TealAccent,
    onPrimary = TealDarkText,
    primaryContainer = Color(0xFF0F766E),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = MutedText,
    onSecondary = Color(0xFF0F172A),
    background = Color(0xFF0F1420),
    onBackground = Color(0xFFF1F5F9),
    surface = CardSurface,
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = DpadSurface,
    onSurfaceVariant = MutedText,
    outline = ButtonBorder,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
)

@Composable
fun TaqsimaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkColors, content = content)
}
