package com.pranavgoyal.aurasyncotg.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AuraLightColorScheme = lightColorScheme(
    primary = IosBlue,
    onPrimary = Color.White,
    primaryContainer = IosBlueSoft,
    onPrimaryContainer = IosBlueDeep,
    secondary = IosMint,
    onSecondary = Color.White,
    secondaryContainer = IosMintSoft,
    onSecondaryContainer = Color(0xFF146C2E),
    tertiary = IosIndigo,
    background = AuraBgTop,
    onBackground = TextPrimary,
    surface = GlassWhiteStrong,
    onSurface = TextPrimary,
    surfaceVariant = AuraBgBottom,
    onSurfaceVariant = TextSecondary,
    error = IosCoral,
    onError = Color.White,
    outline = GlassBorder
)

@Composable
fun AuraSyncOTGTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AuraLightColorScheme,
        typography = AuraTypography,
        shapes = AuraShapes,
        content = content
    )
}
