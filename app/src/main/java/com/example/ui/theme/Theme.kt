package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val FluxColorScheme = darkColorScheme(
    primary = FluxCyan,
    onPrimary = MidnightBase,
    primaryContainer = FluxBlue.copy(alpha = 0.28f),
    onPrimaryContainer = TextPrimary,
    secondary = FluxPurple,
    onSecondary = TextPrimary,
    secondaryContainer = FluxPurple.copy(alpha = 0.26f),
    onSecondaryContainer = TextPrimary,
    tertiary = FluxPink,
    onTertiary = TextPrimary,
    background = MidnightBase,
    onBackground = TextPrimary,
    surface = MidnightIndigo,
    onSurface = TextPrimary,
    surfaceVariant = GlassFillElevated,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorderBright,
    error = FluxCoral,
    onError = Color.White
)

val LocalLightweightGlass = staticCompositionLocalOf { false }

@Composable
fun FluxPartyTheme(
    lightweightGlass: Boolean = false,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLightweightGlass provides lightweightGlass) {
        MaterialTheme(
            colorScheme = FluxColorScheme,
            typography = FluxTypography,
            content = content
        )
    }
}
