package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.animation.core.LinearEasing
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.AudioTrack
import com.example.model.PlayMode
import com.example.ui.components.AmbientMeshBackground
import com.example.ui.components.WaveformVisualizer
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.ImmersiveOrange
import com.example.ui.theme.ImmersivePurple
import com.example.ui.theme.LiquidPink
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.bounceClickable
import com.example.ui.theme.interactiveScale
import com.example.ui.theme.liquidGlass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingSheet(
    track: AudioTrack?,
    isPlaying: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    waveformMagnitudes: List<Float>,
    playMode: PlayMode,
    isShuffleEnabled: Boolean = false,
    onToggleShuffle: () -> Unit = {},
    onArtistClick: (String) -> Unit = {},
    onAlbumClick: (String) -> Unit = {},
    onTogglePlay: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeek: (Float) -> Unit,
    onTogglePlayMode: () -> Unit,
    onToggleFavorite: (AudioTrack) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onAddToPlaylist: (AudioTrack) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }

    val displayPositionMs = if (isScrubbing && durationMs > 0) {
        (scrubFraction * durationMs).toLong().coerceIn(0L, durationMs)
    } else {
        currentPositionMs
    }

    val currentProgress = if (durationMs > 0) {
        (currentPositionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    } else 0f

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF050505),
        dragHandle = null,
        modifier = Modifier.fillMaxSize().testTag("now_playing_sheet")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Immersive Ambient Mesh Glow
            AmbientMeshBackground(
                currentTrack = track,
                isPlaying = isPlaying,
                modifier = Modifier.fillMaxSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header (Top Glass Bar)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Minimize button
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(GlassSurface)
                            .border(1.dp, GlassBorder, CircleShape)
                            .bounceClickable { onDismiss() }
                            .testTag("minimize_now_playing_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Minimize",
                            tint = TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Center Header Info (Clickable Album name)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .bounceClickable {
                                track?.album?.let { album ->
                                    if (album.isNotBlank() && album != "Local Music") {
                                        onAlbumClick(album)
                                    }
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "NOW PLAYING",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextTertiary,
                            letterSpacing = 2.5.sp
                        )
                        Text(
                            text = track?.album ?: "Local Library",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFF3D58E),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Top Action Icons: Repeat Mode & Favorite Heart (Shuffle button removed as requested)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Playback Mode (Repeat One / Repeat All / Sequence) Toggle
                        val isRepeatActive = playMode == PlayMode.REPEAT_ONE || playMode == PlayMode.REPEAT_ALL
                        val repeatBgColor = if (isRepeatActive) Color(0xFFF3D58E).copy(alpha = 0.22f) else GlassSurface
                        val repeatBorderColor = if (isRepeatActive) Color(0xFFF3D58E).copy(alpha = 0.6f) else GlassBorder

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(repeatBgColor)
                                .border(1.dp, repeatBorderColor, CircleShape)
                                .bounceClickable { onTogglePlayMode() }
                                .testTag("repeat_mode_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (playMode) {
                                    PlayMode.REPEAT_ONE -> Icons.Default.RepeatOne
                                    PlayMode.REPEAT_ALL -> Icons.Default.Repeat
                                    else -> Icons.Default.Repeat
                                },
                                contentDescription = when (playMode) {
                                    PlayMode.REPEAT_ONE -> "Repeat One"
                                    PlayMode.REPEAT_ALL -> "Repeat All"
                                    else -> "Sequential Order"
                                },
                                tint = if (isRepeatActive) Color(0xFFF3D58E) else TextTertiary,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        // Favorite Heart Button with vibrant feedback
                        val isFav = track?.isFavorite == true
                        val favBgColor = if (isFav) LiquidPink.copy(alpha = 0.22f) else GlassSurface
                        val favBorderColor = if (isFav) LiquidPink.copy(alpha = 0.6f) else GlassBorder

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(favBgColor)
                                .border(1.dp, favBorderColor, CircleShape)
                                .bounceClickable { track?.let { onToggleFavorite(it) } }
                                .testTag("now_playing_fav_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (isFav) "Favorited" else "Add to Favorites",
                                tint = if (isFav) LiquidPink else TextTertiary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Immersive Dynamic Ambient Glow Artwork with subtle Vinyl Rotation
                val vinylRotation by rememberInfiniteTransition(label = "vinyl").animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(24000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "vinylRotation"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 330.dp)
                        .aspectRatio(1f)
                        .shadow(
                            elevation = 36.dp,
                            shape = RoundedCornerShape(40.dp),
                            ambientColor = Color(0xFFF3D58E).copy(alpha = 0.35f),
                            spotColor = ImmersivePurple.copy(alpha = 0.45f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .liquidGlass(
                                shape = RoundedCornerShape(40.dp),
                                backgroundColor = Color(0x22111116),
                                borderColor = GlassBorderLight,
                                borderWidth = 1.2.dp
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!track?.albumArtUri.isNullOrEmpty()) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(track?.albumArtUri)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = "Album Art",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(40.dp))
                            )
                        } else {
                            // High-End Immersive Disc Art Placeholder with Gentle Vinyl Spin
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                Color(0xFF232B2F),
                                                Color(0xFF0F1517),
                                                Color(0xFF1B2326)
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(110.dp)
                                        .graphicsLayer {
                                            if (isPlaying) rotationZ = vinylRotation
                                        }
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.06f))
                                        .border(1.5.dp, Color(0xFFF3D58E).copy(alpha = 0.35f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = Color(0xFFF3D58E).copy(alpha = 0.7f),
                                        modifier = Modifier.size(52.dp)
                                    )
                                }
                            }
                        }

                        // Bottom-Right Sleep Timer shortcut
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(16.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape)
                                .bounceClickable { onOpenSleepTimer() }
                                .padding(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bedtime,
                                contentDescription = "Sleep Timer",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Title & Artist Typography
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = track?.title ?: "Select a Track",
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Normal,
                        color = TextPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        // Clickable Singer / Artist
                        Text(
                            text = track?.artist ?: "Unknown Artist",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .bounceClickable {
                                    track?.artist?.let { artist ->
                                        if (artist.isNotBlank() && artist != "Unknown Artist") {
                                            onArtistClick(artist)
                                        }
                                    }
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .testTag("now_playing_artist_name")
                        )
                        Text(
                            text = " • ",
                            color = TextMuted,
                            fontSize = 14.5.sp
                        )
                        // Clickable Album
                        Text(
                            text = track?.album ?: "Audio Master",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Normal,
                            color = TextTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .bounceClickable {
                                    track?.album?.let { album ->
                                        if (album.isNotBlank() && album != "Unknown Album") {
                                            onAlbumClick(album)
                                        }
                                    }
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .testTag("now_playing_album_name")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Ultra-Smooth Glowing Playback Duration Seek Bar & Timestamps
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ImmersiveSeekBar(
                        progress = currentProgress,
                        isScrubbing = isScrubbing,
                        onScrubStart = { frac ->
                            isScrubbing = true
                            scrubFraction = frac
                        },
                        onScrubChange = { frac ->
                            scrubFraction = frac
                        },
                        onScrubEnd = { frac ->
                            isScrubbing = false
                            onSeek(frac)
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatTime(displayPositionMs),
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = if (isScrubbing) ImmersiveOrange else TextTertiary,
                            fontWeight = if (isScrubbing) FontWeight.Bold else FontWeight.Medium
                        )
                        Text(
                            text = formatTime(durationMs),
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = TextTertiary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Dynamic Audio Waveform Spectrum (Pure Visualizer)
                WaveformVisualizer(
                    waveformMagnitudes = waveformMagnitudes,
                    progress = if (isScrubbing) scrubFraction else currentProgress,
                    accentColor = ImmersiveOrange,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Main Golden Playback Controls (Matching Reference Design)
                val GoldAccent = Color(0xFFF3D58E)
                val SlateMuted = Color(0xFF98A2A3)

                val playPauseScale by animateFloatAsState(
                    targetValue = if (isPlaying) 1.05f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                    label = "np_playScale"
                )

                val infiniteHalo = rememberInfiniteTransition(label = "haloTransition")
                val haloPulse by infiniteHalo.animateFloat(
                    initialValue = 0.2f,
                    targetValue = 0.55f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1600, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "haloPulse"
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Rewind / Previous Song (Double Arrow)
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .interactiveScale(0.84f)
                            .bounceClickable(targetScale = 0.88f) { onSkipPrevious() }
                            .testTag("prev_track_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_playback_rewind),
                            contentDescription = "Previous Track",
                            tint = GoldAccent,
                            modifier = Modifier.size(44.dp)
                        )
                    }

                    // Center Floating Play/Pause Glyph with Ambient Harmonic Halo
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .graphicsLayer {
                                scaleX = playPauseScale
                                scaleY = playPauseScale
                            }
                            .bounceClickable(targetScale = 0.90f) { onTogglePlay() }
                            .testTag("main_play_pause_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isPlaying) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .background(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                GoldAccent.copy(alpha = haloPulse * 0.4f),
                                                Color.Transparent
                                            )
                                        ),
                                        shape = CircleShape
                                    )
                            )
                        }

                        Icon(
                            painter = painterResource(if (isPlaying) R.drawable.ic_playback_pause else R.drawable.ic_playback_play),
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = GoldAccent,
                            modifier = Modifier.size(54.dp)
                        )
                    }

                    // Forward / Next Song (Double Arrow)
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .interactiveScale(0.84f)
                            .bounceClickable(targetScale = 0.88f) { onSkipNext() }
                            .testTag("next_track_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_playback_forward),
                            contentDescription = "Next Track",
                            tint = GoldAccent,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Bottom Secondary Action Row (Equalizer, Lyrics Pill, Queue with Shuffle)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Equalizer / DSP Sliders
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .interactiveScale(0.82f)
                            .bounceClickable { onOpenEqualizer() }
                            .testTag("equalizer_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_slider_tuner),
                            contentDescription = "Equalizer",
                            tint = SlateMuted,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    // Center Pill: Lyrics
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(26.dp))
                            .background(Color(0xFF263236))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(26.dp))
                            .interactiveScale(0.92f)
                            .bounceClickable { onOpenLyrics() }
                            .padding(horizontal = 24.dp, vertical = 11.dp)
                            .testTag("lyrics_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_chat_quotes),
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = "Lyrics",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Queue with Shuffle Icon
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .interactiveScale(0.82f)
                            .bounceClickable { onOpenQueue() }
                            .testTag("queue_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_queue_shuffle),
                            contentDescription = "Queue",
                            tint = SlateMuted,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ImmersiveSeekBar(
    progress: Float,
    isScrubbing: Boolean,
    onScrubStart: (Float) -> Unit,
    onScrubChange: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit
) {
    var localFraction by remember { mutableFloatStateOf(progress) }
    LaunchedEffect(progress) {
        if (!isScrubbing) {
            localFraction = progress
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = if (isScrubbing) localFraction.coerceIn(0f, 1f) else progress.coerceIn(0f, 1f),
        animationSpec = if (isScrubbing) tween(durationMillis = 0) else tween(durationMillis = 80),
        label = "seekProgress"
    )

    val thumbScale by animateFloatAsState(
        targetValue = if (isScrubbing) 1.35f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "thumbScale"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "pulseGlow")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    androidx.compose.foundation.Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .testTag("immersive_seek_bar")
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { offset ->
                        val frac = (offset.x / size.width).coerceIn(0f, 1f)
                        localFraction = frac
                        onScrubStart(frac)
                        val released = tryAwaitRelease()
                        if (released) {
                            onScrubEnd(frac)
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val frac = (offset.x / size.width).coerceIn(0f, 1f)
                        localFraction = frac
                        onScrubStart(frac)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width).coerceIn(0f, 1f)
                        localFraction = frac
                        onScrubChange(frac)
                    },
                    onDragEnd = {
                        onScrubEnd(localFraction)
                    },
                    onDragCancel = {
                        onScrubEnd(localFraction)
                    }
                )
            }
    ) {
        val w = size.width
        val h = size.height
        val trackHeight = (if (isScrubbing) 5.dp else 4.dp).toPx()
        val centerY = h / 2f
        val filledWidth = w * animatedProgress

        // Unfilled background glass track
        drawRoundRect(
            color = Color.White.copy(alpha = 0.12f),
            topLeft = Offset(0f, centerY - trackHeight / 2f),
            size = Size(w, trackHeight),
            cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
        )

        // Filled gradient track
        if (filledWidth > 0) {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        ImmersiveOrange,
                        LiquidPink,
                        ImmersivePurple
                    )
                ),
                topLeft = Offset(0f, centerY - trackHeight / 2f),
                size = Size(filledWidth, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            )
        }

        // Thumb knob with vibrant glowing outer halos
        val baseThumbRadius = 7.dp.toPx()
        val currentThumbRadius = baseThumbRadius * thumbScale
        val thumbCenterX = filledWidth.coerceIn(currentThumbRadius, w - currentThumbRadius)

        // Multi-layered pulsing halo glow
        drawCircle(
            color = ImmersiveOrange.copy(alpha = pulseAlpha * 0.45f),
            radius = currentThumbRadius * 2.4f,
            center = Offset(thumbCenterX, centerY)
        )

        drawCircle(
            color = LiquidPink.copy(alpha = 0.30f),
            radius = currentThumbRadius * 1.6f,
            center = Offset(thumbCenterX, centerY)
        )

        // Solid White thumb core
        drawCircle(
            color = Color.White,
            radius = currentThumbRadius,
            center = Offset(thumbCenterX, centerY)
        )

        // Outer crisp rim
        drawCircle(
            color = ImmersiveOrange,
            radius = currentThumbRadius,
            center = Offset(thumbCenterX, centerY),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.2.dp.toPx())
        )
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}
