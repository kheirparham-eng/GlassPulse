package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Immersive UI Obsidian Foundations
val ObsidianDark = Color(0xFF050505)
val ObsidianSurface = Color(0xFF0D0D11)
val ObsidianSurfaceElevated = Color(0xFF14141B)

// Immersive Glass Frosted Panels & Borders
val GlassSurface = Color(0x1AFFFFFF) // 10% white
val GlassSurfaceSubtle = Color(0x0DFFFFFF) // 5% white
val GlassSurfaceHeavy = Color(0x2EFFFFFF) // 18% white
val GlassBorder = Color(0x26FFFFFF) // 15% white
val GlassBorderLight = Color(0x38FFFFFF) // 22% white
val GlassHighlight = Color(0x40FFFFFF) // Specular highlight

// Immersive UI Vibrant Accents (Orange to Purple Glow)
val ImmersiveOrange = Color(0xFFF97316) // Vibrant Orange 500
val ImmersiveOrangeDark = Color(0xFFEA580C) // Orange 600
val ImmersivePurple = Color(0xFFA855F7) // Purple 500
val ImmersivePurpleDark = Color(0xFF581C87) // Deep Purple 900
val ImmersiveBlue = Color(0xFF1E3A8A) // Deep Blue 900
val ImmersiveCyan = Color(0xFF06B6D4) // Cyan 500
val ImmersivePink = Color(0xFFEC4899) // Pink 500

// Compatibility aliases for theme components
val LiquidViolet = ImmersivePurple
val LiquidIndigo = ImmersivePurpleDark
val LiquidCyan = ImmersiveCyan
val LiquidPink = ImmersivePink
val LiquidAmber = ImmersiveOrange

val AccentOrange = ImmersiveOrange
val AccentOrangeDark = ImmersiveOrangeDark
val AccentPurple = ImmersivePurple
val AccentCyan = ImmersiveCyan
val AccentPink = ImmersivePink

// Typography Tokens
val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xCCFFFFFF) // 80% white
val TextTertiary = Color(0x9EFFFFFF) // 62% white
val TextMuted = Color(0x8CFFFFFF) // 55% white

// Badges
val BadgeOrangeBg = Color(0x4D000000)
val BadgeOrangeText = Color(0xFFFB923C)

// Gradients
val ImmersiveSeekGradient = Brush.horizontalGradient(
    colors = listOf(ImmersiveOrange, ImmersivePurple)
)

val ImmersivePlayButtonGradient = Brush.verticalGradient(
    colors = listOf(Color(0x2EFFFFFF), Color(0x14FFFFFF))
)
