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
import com.example.model.AudioTrack
import com.example.ui.theme.ImmersiveBlue
import com.example.ui.theme.ImmersiveOrange
import com.example.ui.theme.ImmersivePurple
import com.example.ui.theme.ObsidianDark
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AmbientMeshBackground(
    currentTrack: AudioTrack?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val baseOrange = ImmersiveOrange
    val basePurple = ImmersivePurple
    val baseBlue = ImmersiveBlue

    val targetPrimary = currentTrack?.ambientPrimaryColor ?: baseOrange
    val targetSecondary = currentTrack?.ambientSecondaryColor ?: basePurple

    val animatedPrimary by animateColorAsState(
        targetValue = targetPrimary,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "meshPrimary"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = targetSecondary,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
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
        // Deep obsidian solid base (#050505)
        drawRect(color = ObsidianDark)

        val w = size.width
        val h = size.height

        // Orb 1: Top-Left Orange Ambient Glow (bg-orange-600/20 blur)
        val x1 = w * 0.15f + (cos(phase.toDouble()) * w * 0.10f).toFloat()
        val y1 = h * 0.10f + (sin(phase.toDouble()) * h * 0.08f).toFloat()
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    animatedPrimary.copy(alpha = if (isPlaying) 0.35f else 0.22f),
                    animatedPrimary.copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = Offset(x1, y1),
                radius = w * 0.80f
            ),
            center = Offset(x1, y1),
            radius = w * 0.80f
        )

        // Orb 2: Center-Right Deep Purple Glow (bg-purple-900/30 blur)
        val x2 = w * 0.85f + (sin(phase.toDouble() * 0.8) * w * 0.12f).toFloat()
        val y2 = h * 0.50f + (cos(phase.toDouble() * 0.8) * h * 0.10f).toFloat()
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    animatedSecondary.copy(alpha = if (isPlaying) 0.30f else 0.18f),
                    animatedSecondary.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(x2, y2),
                radius = w * 0.85f
            ),
            center = Offset(x2, y2),
            radius = w * 0.85f
        )

        // Orb 3: Bottom-Left Blue/Indigo Atmospheric Blur (bg-blue-900/20 blur)
        val x3 = w * 0.35f + (cos(phase.toDouble() * 1.2) * w * 0.08f).toFloat()
        val y3 = h * 0.90f + (sin(phase.toDouble() * 1.2) * h * 0.06f).toFloat()
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    baseBlue.copy(alpha = if (isPlaying) 0.25f else 0.14f),
                    Color.Transparent
                ),
                center = Offset(x3, y3),
                radius = w * 0.70f
            ),
            center = Offset(x3, y3),
            radius = w * 0.70f
        )
    }
}
