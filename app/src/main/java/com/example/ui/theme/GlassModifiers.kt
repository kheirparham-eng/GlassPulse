package com.example.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(20.dp),
    backgroundColor: Color = Color(0x28FFFFFF),
    borderColor: Color = Color(0x33FFFFFF),
    borderWidth: Dp = 0.8.dp,
    hasGlossyShine: Boolean = true
): Modifier = this
    .clip(shape)
    .background(
        color = backgroundColor,
        shape = shape
    )
    .border(
        width = borderWidth,
        brush = Brush.verticalGradient(
            colors = listOf(
                borderColor.copy(alpha = (borderColor.alpha * 1.6f).coerceAtMost(0.65f)),
                borderColor.copy(alpha = (borderColor.alpha * 0.45f).coerceAtLeast(0.06f))
            )
        ),
        shape = shape
    )
    .then(
        if (hasGlossyShine) {
            Modifier.drawWithContent {
                drawContent()
                // Top specular glass refraction highlight
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.38f),
                            Color.White.copy(alpha = 0.16f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(size.width * 0.08f, 1.2f),
                    end = Offset(size.width * 0.92f, 1.2f),
                    strokeWidth = 1.4f
                )
            }
        } else Modifier
    )

fun Modifier.liquidGlassPill(
    isSelected: Boolean,
    activeColor: Color = LiquidViolet
): Modifier = this
    .clip(RoundedCornerShape(50))
    .background(
        color = if (isSelected) activeColor.copy(alpha = 0.90f) else Color(0x1EFFFFFF),
        shape = RoundedCornerShape(50)
    )
    .border(
        width = 0.8.dp,
        brush = Brush.verticalGradient(
            colors = if (isSelected) listOf(
                Color.White.copy(alpha = 0.6f),
                Color.White.copy(alpha = 0.25f)
            ) else listOf(
                Color.White.copy(alpha = 0.30f),
                Color.White.copy(alpha = 0.08f)
            )
        ),
        shape = RoundedCornerShape(50)
    )
    .then(
        Modifier.drawWithContent {
            drawContent()
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = if (isSelected) 0.52f else 0.26f),
                        Color.Transparent
                    )
                ),
                start = Offset(size.width * 0.15f, 1f),
                end = Offset(size.width * 0.85f, 1f),
                strokeWidth = 1.1f
            )
        }
    )

/**
 * Interactive touch scale-down effect with fluid GPU-accelerated spring physics.
 */
fun Modifier.interactiveScale(
    targetScale: Float = 0.96f
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) targetScale else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "interactiveScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Clickable wrapper with silky spring bounce, subtle press-alpha sheen, and crisp haptic tick.
 */
fun Modifier.bounceClickable(
    interactionSource: MutableInteractionSource? = null,
    targetScale: Float = 0.94f,
    enableHaptics: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val isPressed by source.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current

    val scale by animateFloatAsState(
        targetValue = if (isPressed) targetScale else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "bounceClickScale"
    )
    val pressAlpha by animateFloatAsState(
        targetValue = if (isPressed) 0.86f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "bounceClickAlpha"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = pressAlpha
        }
        .clickable(
            interactionSource = source,
            indication = null,
            onClick = {
                if (enableHaptics) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            }
        )
}
