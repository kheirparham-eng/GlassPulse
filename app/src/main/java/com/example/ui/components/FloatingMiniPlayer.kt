package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.AudioTrack
import com.example.ui.theme.ImmersiveOrange
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.bounceClickable
import com.example.ui.theme.interactiveScale
import com.example.ui.theme.liquidGlass

@Composable
fun FloatingMiniPlayer(
    track: AudioTrack?,
    isPlaying: Boolean,
    progress: Float,
    onTogglePlay: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onExpandNowPlaying: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = track != null,
        enter = slideInVertically(
            initialOffsetY = { it },
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
        ),
        exit = slideOutVertically(
            targetOffsetY = { it },
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
        ),
        modifier = modifier
    ) {
        if (track != null) {
            val playScale by animateFloatAsState(
                targetValue = if (isPlaying) 1.05f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "playScale"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .shadow(
                        elevation = 20.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = track.ambientPrimaryColor.copy(alpha = 0.55f),
                        spotColor = track.ambientSecondaryColor.copy(alpha = 0.65f)
                    )
                    .liquidGlass(
                        shape = RoundedCornerShape(24.dp),
                        backgroundColor = Color(0x45141724),
                        borderColor = Color.White.copy(alpha = 0.32f),
                        borderWidth = 0.8.dp
                    )
                    .bounceClickable(targetScale = 0.98f) { onExpandNowPlaying() }
                    .testTag("floating_mini_player")
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Artwork Thumbnail with Glossy Border
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF1E2235))
                            .border(0.8.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!track.albumArtUri.isNullOrEmpty()) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(track.albumArtUri)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.95f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Metadata info (Clean Title & Artist)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = track.title,
                            color = TextPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = track.artist,
                                color = TextSecondary,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Text(
                                text = "•",
                                color = TextTertiary,
                                fontSize = 10.sp
                            )
                            Text(
                                text = track.durationFormatted,
                                color = TextTertiary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Playback Controls Row: Previous, Play/Pause, Next
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Previous Song Button (Double Arrow)
                        IconButton(
                            onClick = onSkipPrevious,
                            modifier = Modifier
                                .size(36.dp)
                                .interactiveScale(0.85f)
                                .bounceClickable(targetScale = 0.86f) { onSkipPrevious() }
                                .testTag("mini_prev_btn")
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_playback_rewind),
                                contentDescription = "Previous Song",
                                tint = Color(0xFFF3D58E),
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        // Circular Progress + Play/Pause Button
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .scale(playScale),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                progress = { progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxSize(),
                                color = Color(0xFFF3D58E),
                                trackColor = Color.White.copy(alpha = 0.14f),
                                strokeWidth = 2.5.dp
                            )

                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                Color(0xFFF3D58E).copy(alpha = 0.25f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                                    .interactiveScale(0.88f)
                                    .bounceClickable(targetScale = 0.88f) { onTogglePlay() }
                                    .testTag("mini_play_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(if (isPlaying) R.drawable.ic_playback_pause else R.drawable.ic_playback_play),
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = Color(0xFFF3D58E),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Next Song Button (Double Arrow)
                        IconButton(
                            onClick = onSkipNext,
                            modifier = Modifier
                                .size(36.dp)
                                .interactiveScale(0.85f)
                                .bounceClickable(targetScale = 0.86f) { onSkipNext() }
                                .testTag("mini_next_btn")
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_playback_forward),
                                contentDescription = "Next Song",
                                tint = Color(0xFFF3D58E),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
