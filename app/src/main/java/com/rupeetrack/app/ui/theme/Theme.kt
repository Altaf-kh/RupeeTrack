package com.rupeetrack.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color(0xFFFFFDF8),
    primaryContainer = TealPrimaryContainer,
    onPrimaryContainer = TealOnPrimaryContainer,
    secondary = TealSecondary,
    onSecondary = Color(0xFFFFFDF8),
    background = PaperCanvasLight,
    onBackground = PaperInkLight,
    surface = PaperCardLight,
    onSurface = PaperInkLight,
    surfaceVariant = PaperRecessedLight,
    onSurfaceVariant = PaperInkMutedLight,
    outline = PaperBorderLight,
    error = DebitRed,
    onError = Color(0xFFFFFDF8)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8CC5B0),
    onPrimary = Color(0xFF10241D),
    primaryContainer = Color(0xFF233A32),
    onPrimaryContainer = Color(0xFFD9EAE3),
    secondary = HeroGlow,
    onSecondary = Color(0xFF2A1D0B),
    background = PaperCanvasDark,
    onBackground = PaperInkDark,
    surface = PaperCardDark,
    onSurface = PaperInkDark,
    surfaceVariant = PaperRecessedDark,
    onSurfaceVariant = PaperInkMutedDark,
    outline = PaperBorderDark,
    error = DebitRedGlow,
    onError = Color(0xFF3A120D)
)

@Composable
fun RupeeTrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = RupeeTrackTypography,
        content = content
    )
}
