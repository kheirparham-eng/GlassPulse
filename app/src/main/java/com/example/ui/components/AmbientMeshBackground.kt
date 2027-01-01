package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.model.AppThemeStyle
import com.example.model.AudioTrack
import com.example.ui.theme.ImmersiveBlue
import com.example.ui.theme.ImmersiveOrange
import com.example.ui.theme.ImmersivePurple
import com.example.ui.theme.LocalGlassPalette
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AmbientMeshBackground(
    currentTrack: AudioTrack?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    primaryColorOverride: Color? = null,
    secondaryColorOverride: Color? = null,
    themeStyle: AppThemeStyle = LocalGlassPalette.current.themeStyle
) {
    val targetPrimary = primaryColorOverride
        ?: currentTrack?.ambientPrimaryColor
        ?: ImmersiveOrange
    val targetSecondary = secondaryColorOverride
        ?: currentTrack?.ambientSecondaryColor
        ?: ImmersivePurple

    val baseColor = when (themeStyle) {
        AppThemeStyle.DYNAMIC_GLASS -> Color(0xFF070911)
        AppThemeStyle.OLED_OBSIDIAN -> Color(0xFF000000)
        AppThemeStyle.FROST_PRISM -> Color(0xFF0D1323)
    }

    val intensityScale = when (themeStyle) {
        AppThemeStyle.DYNAMIC_GLASS -> 1.0f
        AppThemeStyle.OLED_OBSIDIAN -> 0.48f
        AppThemeStyle.FROST_PRISM -> 1.28f
    }

    val animatedBase by animateColorAsState(
        targetValue = baseColor,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "meshBase"
    )
    val animatedPrimary by animateColorAsState(
        targetValue = targetPrimary,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "meshPrimary"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = targetSecondary,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "meshSecondary"
    )

    val transition = rememberInfiniteTransition(label = "meshMotion")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (isPlaying) 14000 else 28000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "meshPhase"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = animatedBase)

        val w = size.width
        val h = size.height

        // Orb 1: Top-Left Primary Album-Art Glow
        val x1 = w * 0.16f + (cos(phase.toDouble()) * w * 0.12f).toFloat()
        val y1 = h * 0.12f + (sin(phase.toDouble()) * h * 0.08f).toFloat()
        val primaryAlpha = ((if (isPlaying) 0.36f else 0.22f) * intensityScale).coerceAtMost(0.50f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    animatedPrimary.copy(alpha = primaryAlpha),
                    animatedPrimary.copy(alpha = primaryAlpha * 0.32f),
                    Color.Transparent
                ),
                center = Offset(x1, y1),
                radius = w * 0.85f
            ),
            center = Offset(x1, y1),
            radius = w * 0.85f
        )

        // Orb 2: Center-Right Secondary Album-Art Glow
        val x2 = w * 0.86f + (sin(phase.toDouble() * 0.8) * w * 0.12f).toFloat()
        val y2 = h * 0.48f + (cos(phase.toDouble() * 0.8) * h * 0.10f).toFloat()
        val secondaryAlpha = ((if (isPlaying) 0.30f else 0.18f) * intensityScale).coerceAtMost(0.45f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    animatedSecondary.copy(alpha = secondaryAlpha),
                    animatedSecondary.copy(alpha = secondaryAlpha * 0.30f),
                    Color.Transparent
                ),
                center = Offset(x2, y2),
                radius = w * 0.90f
            ),
            center = Offset(x2, y2),
            radius = w * 0.90f
        )

        // Orb 3: Bottom-Left Atmospheric Depth Glow
        val x3 = w * 0.32f + (cos(phase.toDouble() * 1.2) * w * 0.09f).toFloat()
        val y3 = h * 0.88f + (sin(phase.toDouble() * 1.2) * h * 0.06f).toFloat()
        val blueAlpha = ((if (isPlaying) 0.22f else 0.12f) * intensityScale).coerceAtMost(0.35f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    ImmersiveBlue.copy(alpha = blueAlpha),
                    Color.Transparent
                ),
                center = Offset(x3, y3),
                radius = w * 0.72f
            ),
            center = Offset(x3, y3),
            radius = w * 0.72f
        )
    }
}
