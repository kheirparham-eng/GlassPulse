package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LiquidViolet

@Composable
fun WaveformVisualizer(
    waveformMagnitudes: List<Float>,
    progress: Float,
    modifier: Modifier = Modifier,
    accentColor: Color = AccentOrange,
    secondaryColor: Color = LiquidViolet,
    isPlaying: Boolean = true,
    onSeekFraction: ((Float) -> Unit)? = null
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 80),
        label = "waveformProgress"
    )
    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(durationMillis = 600),
        label = "waveformAccent"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = secondaryColor,
        animationSpec = tween(durationMillis = 600),
        label = "waveformSecondary"
    )

    val latestSeek by rememberUpdatedState(onSeekFraction)

    val interactiveModifier = if (onSeekFraction != null) {
        modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (size.width > 0) {
                        latestSeek?.invoke((offset.x / size.width).coerceIn(0f, 1f))
                    }
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    if (size.width > 0) {
                        change.consume()
                        latestSeek?.invoke((change.position.x / size.width).coerceIn(0f, 1f))
                    }
                }
            }
    } else {
        modifier
    }

    Canvas(
        modifier = interactiveModifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("waveform_visualizer")
    ) {
        val count = waveformMagnitudes.size.coerceAtLeast(1)
        val barWidth = (size.width / (count * 1.65f)).coerceAtLeast(3.5f)
        val spacing = if (count > 1) {
            (size.width - (count * barWidth)) / (count - 1)
        } else 0f

        val playedBrush = Brush.verticalGradient(
            colors = listOf(
                animatedAccent,
                animatedSecondary,
                LiquidCyan.copy(alpha = 0.85f)
            )
        )

        val unplayedBrush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isPlaying) 0.34f else 0.20f),
                Color.White.copy(alpha = 0.08f)
            )
        )

        // Subtle center baseline shimmer
        drawLine(
            color = Color.White.copy(alpha = 0.08f),
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 1.dp.toPx()
        )

        for (i in 0 until count) {
            val rawMag = waveformMagnitudes.getOrElse(i) { 0.16f }.coerceIn(0.08f, 1.0f)
            val magnitude = if (isPlaying) rawMag else (rawMag * 0.45f).coerceAtLeast(0.12f)
            val barHeight = (size.height * magnitude * 0.88f).coerceAtLeast(6f)
            val x = i * (barWidth + spacing)
            val y = (size.height - barHeight) / 2f

            val barCenterFraction = (x + barWidth / 2f) / size.width.coerceAtLeast(1f)
            val isPlayed = barCenterFraction <= animatedProgress

            if (isPlayed && isPlaying) {
                // Soft ambient glow halo behind played bar
                drawRoundRect(
                    color = animatedAccent.copy(alpha = 0.22f),
                    topLeft = Offset(x - 1.5f, (y - 2f).coerceAtLeast(0f)),
                    size = Size(barWidth + 3f, (barHeight + 4f).coerceAtMost(size.height)),
                    cornerRadius = CornerRadius(barWidth, barWidth)
                )
            }

            drawRoundRect(
                brush = if (isPlayed) playedBrush else unplayedBrush,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
