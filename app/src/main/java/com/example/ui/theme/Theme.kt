package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ImmersiveDarkColorScheme = darkColorScheme(
    primary = ImmersiveOrange,
    onPrimary = TextPrimary,
    primaryContainer = ImmersiveOrangeDark,
    onPrimaryContainer = TextPrimary,
    secondary = ImmersivePurple,
    onSecondary = ObsidianDark,
    secondaryContainer = ImmersivePurpleDark,
    onSecondaryContainer = TextPrimary,
    tertiary = ImmersiveCyan,
    onTertiary = ObsidianDark,
    background = ObsidianDark,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorder,
    outlineVariant = GlassSurfaceSubtle
)

@Composable
fun GlassPulseTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ImmersiveDarkColorScheme,
        typography = Typography,
        content = content
    )
}
