package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.Album
import com.example.model.AudioTrack
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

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

        val primaryAccent by animateColorAsState(
            targetValue = activeAlbum?.primaryColor ?: track.ambientPrimaryColor,
            animationSpec = tween(500),
            label = "miniPrimary"
        )
        val secondaryAccent by animateColorAsState(
            targetValue = activeAlbum?.secondaryColor ?: track.ambientSecondaryColor,
            animationSpec = tween(500),
            label = "miniSecondary"
        )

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

        val artUri = track.albumArtUri?.ifBlank { null } ?: activeAlbum?.albumArtUri?.ifBlank { null }
        var artLoadFailed by remember(artUri) { mutableStateOf(false) }
        var dragX by remember { mutableFloatStateOf(0f) }

        val cardShape = RoundedCornerShape(22.dp)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = cardShape,
                    ambientColor = primaryAccent.copy(alpha = 0.45f),
                    spotColor = Color.Black.copy(alpha = 0.85f)
                )
                .clip(cardShape)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xF2151826),
                            Color(0xF2111420),
                            Color(0xF2171929)
                        )
                    )
                )
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            primaryAccent.copy(alpha = 0.16f),
                            Color.Transparent,
                            secondaryAccent.copy(alpha = 0.12f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.24f),
                            Color.White.copy(alpha = 0.08f)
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
                .clickable(onClick = onExpandNowPlaying)
                .testTag("now_playing_bar")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Album Art Thumbnail with guaranteed gradient fallback + live playing equalizer badge
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        primaryAccent.copy(alpha = 0.75f),
                                        Color(0xFF141826),
                                        secondaryAccent.copy(alpha = 0.70f)
                                    )
                                )
                            )
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.20f),
                                shape = RoundedCornerShape(13.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!artUri.isNullOrEmpty() && !artLoadFailed) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(artUri)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = "Now playing album cover",
                                contentScale = ContentScale.Crop,
                                onError = { artLoadFailed = true },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Album,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.88f),
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        if (isPlaying) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(3.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .padding(horizontal = 3.dp, vertical = 2.dp)
                            ) {
                                MiniPlayingBars(accentColor = AccentOrange)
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

                    // Controls with accessible 48.dp touch targets
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onSkipPrevious,
                            modifier = Modifier.testTag("mini_prev_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipPrevious,
                                contentDescription = "Previous track",
                                tint = Color.White.copy(alpha = 0.90f),
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        IconButton(
                            onClick = onTogglePlayPause,
                            modifier = Modifier.testTag("mini_play_pause_btn")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        brush = Brush.linearGradient(
                                            listOf(AccentOrange, Color(0xFFEA580C))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onSkipNext,
                            modifier = Modifier.testTag("mini_next_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "Next track",
                                tint = Color.White.copy(alpha = 0.90f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Crisp edge-to-edge bottom progress track (never collides with artwork/text)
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
                                    listOf(AccentOrange, primaryAccent, Color(0xFFA855F7))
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
