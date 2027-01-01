package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.ToastIconType
import com.example.model.ToastNotification
import com.example.ui.theme.BadgeOrangeBg
import com.example.ui.theme.BadgeOrangeText
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.ImmersiveOrange
import com.example.ui.theme.ImmersivePurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.liquidGlass

@Composable
fun LiquidGlassToast(
    toast: ToastNotification?,
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = toast != null,
        enter = slideInVertically(
            initialOffsetY = { it * 2 },
            animationSpec = spring(dampingRatio = 0.8f, stiffness = 400f)
        ),
        exit = slideOutVertically(
            targetOffsetY = { it * 2 },
            animationSpec = spring(dampingRatio = 0.8f, stiffness = 400f)
        ),
        modifier = modifier
    ) {
        if (toast != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding()
                    .pointerInput(toast.id) {
                        detectVerticalDragGestures { _, dragAmount ->
                            if (dragAmount > 20f) {
                                onDismiss()
                            }
                        }
                    },
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 440.dp)
                        .shadow(
                            elevation = 24.dp,
                            shape = RoundedCornerShape(22.dp),
                            ambientColor = ImmersiveOrange.copy(alpha = 0.35f),
                            spotColor = ImmersivePurple.copy(alpha = 0.45f)
                        )
                        .liquidGlass(
                            shape = RoundedCornerShape(22.dp),
                            backgroundColor = Color(0xDD0D0F18),
                            borderColor = GlassBorderLight,
                            borderWidth = 1.2.dp
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("liquid_glass_toast")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Thumbnail or Glowing Icon
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFF1E2130),
                                            Color(0xFF121420)
                                        )
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!toast.albumArtUri.isNullOrEmpty()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(toast.albumArtUri)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = when (toast.iconType) {
                                        ToastIconType.PLAY -> Icons.Default.PlayArrow
                                        ToastIconType.QUEUE -> Icons.Default.QueueMusic
                                        ToastIconType.FAVORITE -> Icons.Default.Favorite
                                        ToastIconType.PLAYLIST -> Icons.Default.MusicNote
                                        ToastIconType.SETTINGS -> Icons.Default.GraphicEq
                                        ToastIconType.FOLDER -> Icons.Default.Folder
                                        ToastIconType.DELETE -> Icons.Default.Delete
                                        ToastIconType.INFO -> Icons.Default.Info
                                        ToastIconType.SUCCESS -> Icons.Default.Check
                                        ToastIconType.ERROR -> Icons.Default.Close
                                        ToastIconType.TIMER -> Icons.Default.HourglassTop
                                        ToastIconType.MODE -> Icons.Default.Repeat
                                        ToastIconType.HIDE -> Icons.Default.VisibilityOff
                                    },
                                    contentDescription = null,
                                    tint = when (toast.iconType) {
                                        ToastIconType.PLAY, ToastIconType.QUEUE, ToastIconType.MODE -> ImmersiveOrange
                                        ToastIconType.FAVORITE -> Color(0xFFEC4899)
                                        ToastIconType.PLAYLIST -> Color(0xFFF3D58E)
                                        ToastIconType.DELETE, ToastIconType.ERROR -> Color(0xFFEF4444)
                                        ToastIconType.SUCCESS -> Color(0xFF10B981)
                                        ToastIconType.TIMER -> Color(0xFFA855F7)
                                        ToastIconType.HIDE -> Color(0xFFA78BFA)
                                        else -> Color(0xFF06B6D4)
                                    },
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        // Text Details
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = toast.title,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )

                                if (!toast.badge.isNullOrBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(BadgeOrangeBg)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = toast.badge.uppercase(),
                                            color = BadgeOrangeText,
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp
                                        )
                                    }
                                }
                            }

                            if (!toast.subtitle.isNullOrBlank()) {
                                Text(
                                    text = toast.subtitle,
                                    color = TextSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Close / Dismiss button (accessible 48dp touch target)
                        androidx.compose.material3.IconButton(
                            onClick = onDismiss
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.10f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss Toast",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
