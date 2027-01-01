package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LiquidViolet

@Composable
fun WaveformVisualizer(
    waveformMagnitudes: List<Float>,
    progress: Float,
    modifier: Modifier = Modifier,
    accentColor: Color = LiquidViolet
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 60),
        label = "waveformProgress"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .testTag("waveform_visualizer")
    ) {
        val count = waveformMagnitudes.size.coerceAtLeast(1)
        val barWidth = (size.width / (count * 1.5f)).coerceAtLeast(3f)
        val spacing = (size.width - (count * barWidth)) / (count - 1).coerceAtLeast(1)

        val playedBrush = Brush.verticalGradient(
            colors = listOf(
                accentColor,
                LiquidCyan
            )
        )

        val unplayedBrush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.30f),
                Color.White.copy(alpha = 0.08f)
            )
        )

        for (i in 0 until count) {
            val magnitude = waveformMagnitudes.getOrElse(i) { 0.2f }.coerceIn(0.08f, 1.0f)
            val barHeight = (size.height * magnitude * 0.85f).coerceAtLeast(4f)
            val x = i * (barWidth + spacing)
            val y = (size.height - barHeight) / 2f

            val isPlayed = (x / size.width) <= animatedProgress

            drawRoundRect(
                brush = if (isPlayed) playedBrush else unplayedBrush,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

