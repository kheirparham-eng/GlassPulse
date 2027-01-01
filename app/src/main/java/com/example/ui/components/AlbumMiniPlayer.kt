package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.Album
import com.example.model.AudioTrack
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.bounceClickable
import com.example.ui.theme.rememberDynamicArtworkColors

@Composable
fun AlbumMiniPlayer(
    activeAlbum: Album?,
    currentTrack: AudioTrack?,
    activeTrackIndex: Int,
    isPlaying: Boolean,
    progressFraction: Float,
    onExpandNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = currentTrack != null,
        enter = slideInVertically(
            initialOffsetY = { it },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + fadeIn(tween(220)),
        exit = slideOutVertically(
            targetOffsetY = { it },
            animationSpec = tween(200)
        ) + fadeOut(tween(180)),
        modifier = modifier
    ) {
        val track = currentTrack ?: return@AnimatedVisibility

        val latestOnSkipNext by rememberUpdatedState(onSkipNext)
        val latestOnSkipPrevious by rememberUpdatedState(onSkipPrevious)

        val artUri = track.albumArtUri?.ifBlank { null } ?: activeAlbum?.albumArtUri?.ifBlank { null }
        val (primaryAccent, secondaryAccent) = rememberDynamicArtworkColors(
            artUri = artUri,
            fallbackPrimary = activeAlbum?.primaryColor ?: track.ambientPrimaryColor,
            fallbackSecondary = activeAlbum?.secondaryColor ?: track.ambientSecondaryColor
        )
        val palette = LocalGlassPalette.current

        val totalTracks = activeAlbum?.trackCount?.coerceAtLeast(1) ?: 1
        val displayTrackIndex = (activeTrackIndex + 1).coerceIn(1, totalTracks)
        val subtitleText = buildString {
            val artistOrAlbum = track.artist.takeIf {
                it.isNotBlank() && !it.equals("Unknown Artist", ignoreCase = true)
            } ?: activeAlbum?.name ?: track.album
            append(artistOrAlbum)
            if (totalTracks > 1) {
                append(" • ")
                append("$displayTrackIndex/$totalTracks")
            }
        }

        var dragX by remember { mutableFloatStateOf(0f) }
        val cardShape = RoundedCornerShape(24.dp)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .bounceClickable(targetScale = 0.985f, enableHaptics = false, onClick = onExpandNowPlaying)
                .shadow(
                    elevation = 22.dp,
                    shape = cardShape,
                    ambientColor = primaryAccent.copy(alpha = 0.48f),
                    spotColor = Color.Black.copy(alpha = 0.85f)
                )
                .clip(cardShape)
                .background(palette.navSurface)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            primaryAccent.copy(alpha = 0.22f),
                            Color.Transparent,
                            secondaryAccent.copy(alpha = 0.16f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            primaryAccent.copy(alpha = 0.42f),
                            Color.White.copy(alpha = 0.10f)
                        )
                    ),
                    shape = cardShape
                )
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragX = 0f },
                        onHorizontalDrag = { _, dragAmount -> dragX += dragAmount },
                        onDragEnd = {
                            if (dragX < -65f) {
                                latestOnSkipNext()
                            } else if (dragX > 65f) {
                                latestOnSkipPrevious()
                            }
                            dragX = 0f
                        }
                    )
                }
                .testTag("now_playing_bar")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Reliable 3-tier Cover Art Thumbnail with live equalizer pill
                    TrackCoverArt(
                        track = track,
                        size = 48.dp,
                        cornerRadius = 14.dp,
                        borderColor = primaryAccent.copy(alpha = 0.55f),
                        contentDescription = "Now playing album cover"
                    ) {
                        if (isPlaying) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(3.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color.Black.copy(alpha = 0.74f))
                                    .padding(horizontal = 3.dp, vertical = 2.dp)
                            ) {
                                MiniPlayingBars(accentColor = primaryAccent)
                            }
                        }
                    }

                    // Track & Artist / Album Metadata
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = track.title,
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitleText,
                            color = TextSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Spring-animated Transport Controls with Custom Icons (48dp touch targets)
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassIconButton(
                            onClick = onSkipPrevious,
                            iconRes = R.drawable.ic_glass_skip_prev,
                            contentDescription = "Previous track",
                            tint = Color.White.copy(alpha = 0.92f),
                            iconSize = 20.dp,
                            visualSize = 36.dp,
                            modifier = Modifier.testTag("mini_prev_btn")
                        )

                        GlassPlayPauseButton(
                            isPlaying = isPlaying,
                            primaryColor = primaryAccent,
                            secondaryColor = secondaryAccent,
                            onClick = onTogglePlayPause,
                            buttonSize = 40.dp,
                            iconSize = 20.dp,
                            modifier = Modifier.testTag("mini_play_pause_btn")
                        )

                        GlassIconButton(
                            onClick = onSkipNext,
                            iconRes = R.drawable.ic_glass_skip_next,
                            contentDescription = "Next track",
                            tint = Color.White.copy(alpha = 0.92f),
                            iconSize = 20.dp,
                            visualSize = 36.dp,
                            modifier = Modifier.testTag("mini_next_btn")
                        )
                    }
                }

                // Dynamic Album-Colored Edge-to-Edge Progress Track
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.10f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction = progressFraction.coerceIn(0f, 1f))
                            .background(
                                brush = Brush.horizontalGradient(
                                    listOf(primaryAccent, secondaryAccent)
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniPlayingBars(accentColor: Color) {
    val transition = rememberInfiniteTransition(label = "miniEqBars")
    val bar1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.95f,
        targetValue = 0.30f,
        animationSpec = infiniteRepeatable(
            animation = tween(360, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.40f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(
            animation = tween(500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar3"
    )

    Row(
        modifier = Modifier.height(10.dp),
        horizontalArrangement = Arrangement.spacedBy(1.5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(bar1, bar2, bar3).forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .fillMaxHeight(fraction)
                    .clip(RoundedCornerShape(1.dp))
                    .background(accentColor)
            )
        }
    }
}
