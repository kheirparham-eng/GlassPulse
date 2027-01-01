package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Album
import com.example.model.AudioTrack
import com.example.model.PlayMode
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.AmbientMeshBackground
import com.example.ui.components.EqualizerDialog
import com.example.ui.components.LyricsViewerSheet
import com.example.ui.components.QueueSheet
import com.example.ui.components.SleepTimerSheet
import com.example.ui.components.SongInfoDialog
import com.example.ui.components.VinylDiscArt
import com.example.ui.components.WaveformVisualizer
import com.example.ui.theme.DynamicGlassPalette
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.liquidGlass
import com.example.ui.theme.rememberDynamicArtworkColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AlbumDetailNowPlayingSheet(
    album: Album,
    viewModel: PlayerViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackClick)

    val activeAlbum by viewModel.activeAlbum.collectAsState()
    val activeTrackIndex by viewModel.activeTrackIndex.collectAsState()
    val queue by viewModel.queue.collectAsState()
    val currentTrack by viewModel.audioEngine.currentTrack.collectAsState()
    val isPlaying by viewModel.audioEngine.isPlaying.collectAsState()
    val currentPositionMs by viewModel.audioEngine.currentPositionMs.collectAsState()
    val durationMs by viewModel.audioEngine.durationMs.collectAsState()
    val volume by viewModel.audioEngine.volume.collectAsState()
    val waveformMagnitudes by viewModel.audioEngine.waveformMagnitudes.collectAsState()
    val playMode by viewModel.playMode.collectAsState()
    val isVinylMode by viewModel.isArtworkVinylMode.collectAsState()
    val showVisualizer by viewModel.showVisualizer.collectAsState()
    val themeStyle by viewModel.themeStyle.collectAsState()
    val equalizerSettings by viewModel.equalizerSettings.collectAsState()
    val albumProgressMap by viewModel.albumProgressMap.collectAsState()
    val sleepTimerRemainingSeconds by viewModel.sleepTimerRemainingSeconds.collectAsState()
    val stopAfterCurrentTrack by viewModel.stopAfterCurrentTrack.collectAsState()
    val currentLyrics by viewModel.currentTrackLyrics.collectAsState()
    val allLyricsTrackIds by viewModel.allLyricsTrackIds.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val allVisibleTracks by viewModel.allVisibleTracks.collectAsState()

    var showEqDialog by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var showLyricsSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteAlbumConfirm by remember { mutableStateOf(false) }
    var trackForInfo by remember { mutableStateOf<AudioTrack?>(null) }
    var trackForPlaylist by remember { mutableStateOf<AudioTrack?>(null) }
    var trackForDeleteConfirm by remember { mutableStateOf<AudioTrack?>(null) }

    // Smooth scrubbing state so Slider never jitters MediaPlayer mid-drag
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }

    val isThisAlbumActive = activeAlbum?.id == album.id
    val effectivePlayingTrack = if (isThisAlbumActive) currentTrack else null
    val displayedTrack = effectivePlayingTrack ?: album.tracks.firstOrNull()
    val liveFavoriteState = remember(displayedTrack?.id, allVisibleTracks) {
        displayedTrack?.let { t ->
            allVisibleTracks.firstOrNull { it.id == t.id }?.isFavorite ?: t.isFavorite
        } ?: false
    }

    // Extract dynamic album-art palette for Liquid Glass ambient glow & accents
    val artUriForPalette = displayedTrack?.albumArtUri?.ifBlank { null } ?: album.albumArtUri?.ifBlank { null }
    val (dynamicPrimary, dynamicSecondary) = rememberDynamicArtworkColors(
        artUri = artUriForPalette,
        fallbackPrimary = album.primaryColor,
        fallbackSecondary = album.secondaryColor
    )
    val sheetPalette = remember(dynamicPrimary, dynamicSecondary, themeStyle) {
        DynamicGlassPalette(
            primary = dynamicPrimary,
            secondary = dynamicSecondary,
            themeStyle = themeStyle
        )
    }

    val savedProgress = albumProgressMap[album.id]
    val hasActiveSleepTimer = (sleepTimerRemainingSeconds != null && (sleepTimerRemainingSeconds ?: 0) > 0) || stopAfterCurrentTrack

    // Calculate total album progress (live when active, saved when inactive)
    val albumProgressFraction = if (isThisAlbumActive) {
        val safeIdx = activeTrackIndex.coerceIn(0, album.tracks.size)
        val completedDuration = album.tracks.take(safeIdx).sumOf { it.durationMs }
        val elapsed = completedDuration + currentPositionMs
        if (album.totalDurationMs > 0) (elapsed.toFloat() / album.totalDurationMs.toFloat()).coerceIn(0f, 1f) else 0f
    } else {
        savedProgress?.progressPercent?.coerceIn(0f, 1f) ?: 0f
    }

    val currentTrackPositionText = if (isThisAlbumActive) {
        "Track ${(activeTrackIndex + 1).coerceIn(1, album.trackCount.coerceAtLeast(1))} of ${album.trackCount}"
    } else if (savedProgress != null && savedProgress.hasProgress && !savedProgress.isCompleted) {
        "Paused at Track ${(savedProgress.lastTrackIndex + 1).coerceIn(1, album.trackCount.coerceAtLeast(1))} of ${album.trackCount}"
    } else {
        "${album.trackCount} Tracks"
    }

    val liveTrackFraction = if (durationMs > 0 && isThisAlbumActive) {
        (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val sliderValue = if (isScrubbing) scrubFraction else liveTrackFraction

    CompositionLocalProvider(LocalGlassPalette provides sheetPalette) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(sheetPalette.scaffoldBase)
        ) {
            // Dynamic Animated Album-Color Ambient Mesh Background
            AmbientMeshBackground(
                currentTrack = displayedTrack,
                isPlaying = isThisAlbumActive && isPlaying,
                primaryColorOverride = dynamicPrimary,
                secondaryColorOverride = dynamicSecondary,
                themeStyle = themeStyle,
                modifier = Modifier.fillMaxSize()
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(bottom = 36.dp)
            ) {
                // Top Navigation & Action Bar
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("now_playing_back_btn")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .liquidGlass(
                                        shape = CircleShape,
                                        backgroundColor = sheetPalette.cardSurface,
                                        borderColor = sheetPalette.glassBorder
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back to Library",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = if (isThisAlbumActive && isPlaying) "NOW PLAYING" else "ALBUM EXPERIENCE",
                                color = dynamicPrimary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            )
                            Text(
                                text = album.name,
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Pin Toggle
                            IconButton(
                                onClick = { viewModel.togglePinAlbum(album.id) },
                                modifier = Modifier.testTag("pin_album_btn")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .liquidGlass(
                                            shape = CircleShape,
                                            backgroundColor = if (album.isPinned) dynamicPrimary.copy(alpha = 0.25f) else sheetPalette.cardSurface,
                                            borderColor = if (album.isPinned) dynamicPrimary else sheetPalette.glassBorder
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (album.isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                                        contentDescription = if (album.isPinned) "Unpin Album" else "Pin Album",
                                        tint = if (album.isPinned) dynamicPrimary else Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }

                            // More / Context Menu
                            Box {
                                IconButton(
                                    onClick = { showMenu = true },
                                    modifier = Modifier.testTag("album_options_btn")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .liquidGlass(
                                                shape = CircleShape,
                                                backgroundColor = sheetPalette.cardSurface,
                                                borderColor = sheetPalette.glassBorder
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "Album options",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false },
                                    modifier = Modifier.liquidGlass(
                                        shape = RoundedCornerShape(16.dp),
                                        backgroundColor = Color(0xFF171A29),
                                        borderColor = Color.White.copy(alpha = 0.2f)
                                    )
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(if (isVinylMode) "Switch to Glossy Sleeve" else "Switch to Vinyl Record", color = TextPrimary) },
                                        leadingIcon = { Icon(Icons.Default.Album, contentDescription = null, tint = dynamicPrimary) },
                                        onClick = {
                                            showMenu = false
                                            viewModel.toggleArtworkDisplayMode()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (showVisualizer) "Hide Live Visualizer" else "Show Live Visualizer", color = TextPrimary) },
                                        leadingIcon = { Icon(Icons.Default.Equalizer, contentDescription = null, tint = dynamicSecondary) },
                                        onClick = {
                                            showMenu = false
                                            viewModel.toggleVisualizer()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Sleep Timer", color = TextPrimary) },
                                        leadingIcon = { Icon(Icons.Default.Bedtime, contentDescription = null, tint = LiquidCyan) },
                                        onClick = {
                                            showMenu = false
                                            showSleepTimerSheet = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("View Artist Profile", color = TextPrimary) },
                                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF38BDF8)) },
                                        onClick = {
                                            showMenu = false
                                            viewModel.selectArtistForProfile(album.artist)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Audiophile Equalizer", color = TextPrimary) },
                                        leadingIcon = { Icon(Icons.Default.GraphicEq, contentDescription = null, tint = Color(0xFF38BDF8)) },
                                        onClick = {
                                            showMenu = false
                                            showEqDialog = true
                                        }
                                    )
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                                    DropdownMenuItem(
                                        text = { Text("Delete Album", color = Color(0xFFEF4444)) },
                                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFEF4444)) },
                                        onClick = {
                                            showMenu = false
                                            showDeleteAlbumConfirm = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Hero Artwork (Vinyl or Glossy Sleeve with swipe and double-tap gestures)
                item {
                    VinylDiscArt(
                        track = displayedTrack,
                        isPlaying = isThisAlbumActive && isPlaying,
                        isVinylMode = isVinylMode,
                        onSwipeNext = { if (isThisAlbumActive) viewModel.skipToNextTrack() },
                        onSwipePrevious = { if (isThisAlbumActive) viewModel.skipToPreviousTrack() },
                        onDoubleTapPlayPause = {
                            if (isThisAlbumActive) {
                                viewModel.togglePlayPause()
                            } else {
                                viewModel.resumeAlbum(album)
                            }
                        },
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                    )
                }

                // Album Metadata & Information Section
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isThisAlbumActive && currentTrack != null) currentTrack!!.title else album.name,
                            color = TextPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, dynamicPrimary.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                                .clickable { viewModel.selectArtistForProfile(album.artist) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Artist Profile",
                                tint = dynamicPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = album.artist,
                                color = dynamicPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Album Attributes FlowRow
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            if (album.year > 0) {
                                BadgePill(text = "${album.year}", color = TextSecondary)
                            }
                            BadgePill(text = "${album.trackCount} Tracks", color = TextSecondary)
                            BadgePill(text = album.durationFormatted, color = TextSecondary)
                            if (album.isHiRes) {
                                BadgePill(text = "HI-RES 24-BIT", color = Color(0xFF38BDF8))
                            }
                            if (hasActiveSleepTimer) {
                                val label = if (stopAfterCurrentTrack) {
                                    "STOP AFTER TRACK"
                                } else {
                                    val secs = sleepTimerRemainingSeconds ?: 0
                                    "SLEEP %02d:%02d".format(secs / 60, secs % 60)
                                }
                                BadgePill(text = label, color = LiquidCyan)
                            }
                        }
                    }
                }

                // Liquid Glass Controls, Live Visualizer, Scrubber & Quick-Action Bar
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                            .liquidGlass(
                                shape = RoundedCornerShape(26.dp),
                                backgroundColor = sheetPalette.cardSurface,
                                borderColor = dynamicPrimary.copy(alpha = 0.28f)
                            )
                            .padding(16.dp)
                    ) {
                        // Album Progress Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currentTrackPositionText,
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${(albumProgressFraction * 100).toInt()}% of Collection",
                                color = dynamicPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Live Reactive Waveform Visualizer (interactive seekable bars)
                        AnimatedVisibility(
                            visible = showVisualizer,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column {
                                Spacer(modifier = Modifier.height(10.dp))
                                WaveformVisualizer(
                                    waveformMagnitudes = waveformMagnitudes,
                                    progress = sliderValue,
                                    accentColor = dynamicPrimary,
                                    secondaryColor = dynamicSecondary,
                                    isPlaying = isThisAlbumActive && isPlaying,
                                    onSeekFraction = if (isThisAlbumActive && durationMs > 0L) {
                                        { fraction -> viewModel.seekToFraction(fraction) }
                                    } else null
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Smooth Track Position Slider (commits seek on release for zero stutter)
                        Slider(
                            value = sliderValue,
                            enabled = isThisAlbumActive && durationMs > 0L,
                            onValueChange = { fraction ->
                                if (isThisAlbumActive) {
                                    isScrubbing = true
                                    scrubFraction = fraction
                                }
                            },
                            onValueChangeFinished = {
                                if (isThisAlbumActive && isScrubbing) {
                                    viewModel.seekToFraction(scrubFraction)
                                }
                                isScrubbing = false
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = dynamicPrimary,
                                activeTrackColor = dynamicPrimary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                                disabledThumbColor = Color.White.copy(alpha = 0.35f),
                                disabledActiveTrackColor = Color.White.copy(alpha = 0.25f),
                                disabledInactiveTrackColor = Color.White.copy(alpha = 0.10f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("now_playing_seek_slider")
                        )

                        // Elapsed / Remaining Time Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val durMs = if (isThisAlbumActive) {
                                durationMs.coerceAtLeast(0L)
                            } else {
                                album.tracks.firstOrNull()?.durationMs ?: 0L
                            }
                            val displayCurrentMs = if (isThisAlbumActive) {
                                if (isScrubbing && durMs > 0L) (scrubFraction * durMs).toLong() else currentPositionMs
                            } else 0L

                            Text(
                                text = formatDurationMs(displayCurrentMs),
                                color = if (isScrubbing) dynamicPrimary else TextSecondary,
                                fontSize = 11.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Medium
                            )

                            Text(
                                text = formatDurationMs(durMs),
                                color = TextSecondary,
                                fontSize = 11.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Playback Controls Row (All >= 48dp touch targets)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { viewModel.togglePlayMode() },
                                modifier = Modifier.testTag("play_mode_btn")
                            ) {
                                Icon(
                                    imageVector = when (playMode) {
                                        PlayMode.REPEAT_ONE -> Icons.Default.RepeatOne
                                        PlayMode.REPEAT_ALL -> Icons.Default.Repeat
                                        PlayMode.SEQUENCE, PlayMode.SHUFFLE -> Icons.Default.Repeat
                                    },
                                    contentDescription = when (playMode) {
                                        PlayMode.REPEAT_ONE -> "Repeat Track"
                                        PlayMode.REPEAT_ALL -> "Repeat Queue"
                                        else -> "Album Sequence"
                                    },
                                    tint = when (playMode) {
                                        PlayMode.SEQUENCE, PlayMode.SHUFFLE -> Color.White.copy(alpha = 0.45f)
                                        else -> dynamicPrimary
                                    },
                                    modifier = Modifier.size(23.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    if (isThisAlbumActive) {
                                        viewModel.skipToPreviousTrack()
                                    } else {
                                        viewModel.playAlbum(album, 0)
                                    }
                                },
                                modifier = Modifier.testTag("now_playing_prev_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipPrevious,
                                    contentDescription = "Previous Track",
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }

                            // Master Play / Pause Button with Dynamic Album-Art Gradient
                            Box(
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(CircleShape)
                                    .background(
                                        brush = Brush.linearGradient(
                                            listOf(dynamicPrimary, dynamicSecondary)
                                        )
                                    )
                                    .border(1.2.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                    .clickable {
                                        if (isThisAlbumActive) {
                                            viewModel.togglePlayPause()
                                        } else {
                                            viewModel.resumeAlbum(album)
                                        }
                                    }
                                    .testTag("now_playing_play_pause_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isThisAlbumActive && isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isThisAlbumActive && isPlaying) "Pause" else "Play",
                                    tint = Color.White,
                                    modifier = Modifier.size(36.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    if (isThisAlbumActive) {
                                        viewModel.skipToNextTrack()
                                    } else {
                                        viewModel.playAlbum(album, 0)
                                    }
                                },
                                modifier = Modifier.testTag("now_playing_next_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = "Next Track",
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }

                            IconButton(
                                onClick = { showSleepTimerSheet = true },
                                modifier = Modifier.testTag("sleep_timer_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bedtime,
                                    contentDescription = "Sleep Timer",
                                    tint = if (hasActiveSleepTimer) LiquidCyan else Color.White.copy(alpha = 0.65f),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Quick-Access Feature Dock: Favorite • Lyrics • Up Next Queue • Visualizer
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NowPlayingQuickPill(
                                icon = if (liveFavoriteState) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                label = "Favorite",
                                isActive = liveFavoriteState,
                                activeColor = Color(0xFFF43F5E),
                                onClick = {
                                    displayedTrack?.let { viewModel.toggleFavoriteTrack(it) }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("now_playing_favorite_btn")
                            )

                            NowPlayingQuickPill(
                                icon = Icons.Default.Lyrics,
                                label = "Lyrics",
                                isActive = currentLyrics != null && isThisAlbumActive,
                                activeColor = dynamicPrimary,
                                onClick = { showLyricsSheet = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("now_playing_lyrics_btn")
                            )

                            NowPlayingQuickPill(
                                icon = Icons.AutoMirrored.Filled.QueueMusic,
                                label = if (queue.isNotEmpty()) "Queue (${queue.size})" else "Queue",
                                isActive = queue.isNotEmpty(),
                                activeColor = dynamicSecondary,
                                onClick = {
                                    if (queue.isEmpty() && album.tracks.isNotEmpty()) {
                                        viewModel.playAlbum(album, 0)
                                    }
                                    showQueueSheet = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("now_playing_queue_btn")
                            )

                            NowPlayingQuickPill(
                                icon = Icons.Default.Equalizer,
                                label = "Waves",
                                isActive = showVisualizer,
                                activeColor = LiquidCyan,
                                onClick = { viewModel.toggleVisualizer() },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("now_playing_visualizer_btn")
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Volume Slider & Quick EQ Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeDown,
                                contentDescription = "Volume Down",
                                tint = Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.size(18.dp)
                            )
                            Slider(
                                value = volume,
                                onValueChange = { viewModel.setVolume(it) },
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = Color.White.copy(alpha = 0.85f),
                                    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Volume Up",
                                tint = Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.size(18.dp)
                            )
                            IconButton(
                                onClick = { showEqDialog = true },
                                modifier = Modifier.testTag("now_playing_eq_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GraphicEq,
                                    contentDescription = "Equalizer",
                                    tint = if (equalizerSettings.isEnabled && (equalizerSettings.bassBoost > 0 || equalizerSettings.virtualizer > 0 || equalizerSettings.playbackSpeed != 1.0f)) {
                                        dynamicPrimary
                                    } else {
                                        Color.White.copy(alpha = 0.7f)
                                    },
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                // Tracklist Header
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 22.dp, end = 22.dp, top = 12.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TRACKLIST",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )

                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(dynamicPrimary.copy(alpha = 0.18f))
                                .border(1.dp, dynamicPrimary.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .clickable { viewModel.playAlbum(album, 0) }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = dynamicPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Play All",
                                color = dynamicPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Multi-disc grouped tracks or straight chronological track list
                val discGroups = album.tracks.groupBy { it.discNumber }
                val hasMultipleDiscs = album.hasMultipleDiscs

                discGroups.forEach { (discNumber, discTracks) ->
                    if (hasMultipleDiscs) {
                        item(key = "disc_header_$discNumber") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "DISC $discNumber",
                                    color = dynamicPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(1.dp)
                                        .background(Color.White.copy(alpha = 0.15f))
                                )
                            }
                        }
                    }

                    itemsIndexed(discTracks, key = { idx, t -> "${t.id}_$idx" }) { _, track ->
                        val globalIndex = album.tracks.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                        val isTrackPlaying = isThisAlbumActive && currentTrack?.id == track.id
                        val isFav = allVisibleTracks.firstOrNull { it.id == track.id }?.isFavorite ?: track.isFavorite

                        AlbumTrackRow(
                            trackNumberDisplay = if (track.trackNumber > 0) track.trackNumber.toString() else (globalIndex + 1).toString(),
                            track = track.copy(isFavorite = isFav),
                            accentColor = dynamicPrimary,
                            isPlaying = isTrackPlaying && isPlaying,
                            isSelected = isTrackPlaying,
                            onClick = { viewModel.playAlbum(album, globalIndex) },
                            onPlayNext = { viewModel.playNext(track) },
                            onAddToQueue = { viewModel.addToQueue(track) },
                            onAddToPlaylist = { trackForPlaylist = track },
                            onToggleFavorite = { viewModel.toggleFavoriteTrack(track.copy(isFavorite = isFav)) },
                            onViewInfo = { trackForInfo = track },
                            onHideTrack = { viewModel.hideTrack(track) },
                            onRequestDeleteTrack = { trackForDeleteConfirm = track }
                        )
                    }
                }
            }
        }

        // Synchronized Local .LRC Lyrics Viewer Sheet
        if (showLyricsSheet) {
            LyricsViewerSheet(
                track = displayedTrack,
                lyrics = currentLyrics,
                currentPositionMs = currentPositionMs,
                isPlaying = isPlaying,
                onTogglePlay = { viewModel.togglePlayPause() },
                onSeekToMs = { viewModel.seekToMs(it) },
                onSaveLyrics = { trackId, text -> viewModel.saveLyrics(trackId, text) },
                onDismiss = { showLyricsSheet = false }
            )
        }

        // Interactive Up Next Queue Sheet
        if (showQueueSheet) {
            QueueSheet(
                queue = queue,
                currentIndex = activeTrackIndex,
                currentTrack = currentTrack,
                isPlaying = isPlaying,
                currentPositionMs = currentPositionMs,
                durationMs = durationMs,
                playMode = playMode,
                isShuffleEnabled = playMode == PlayMode.SHUFFLE,
                hasLyrics = { track -> track.id in allLyricsTrackIds },
                onTogglePlay = { viewModel.togglePlayPause() },
                onPlayInOrder = { viewModel.setPlayInOrder() },
                onShuffleUpcoming = { viewModel.shuffleUpcomingQueue() },
                onPlayTrackAt = { viewModel.playTrackAt(it) },
                onRemoveFromQueue = { viewModel.removeFromQueue(it) },
                onMoveQueueItem = { from, to -> viewModel.moveQueueItem(from, to) },
                onClearQueue = { viewModel.clearUpcomingQueue() },
                onShuffleQueue = { viewModel.shuffleUpcomingQueue() },
                onOpenEqualizer = {
                    showQueueSheet = false
                    showEqDialog = true
                },
                onDismiss = { showQueueSheet = false }
            )
        }

        // Add to Playlist Sheet
        if (trackForPlaylist != null) {
            AddToPlaylistSheet(
                track = trackForPlaylist,
                playlists = playlists,
                onCreatePlaylist = { name -> viewModel.createPlaylist(name, trackForPlaylist) },
                onSelectPlaylist = { playlistId, trackId -> viewModel.addTrackToPlaylist(playlistId, trackId) },
                onDismiss = { trackForPlaylist = null }
            )
        }

        if (showEqDialog) {
            EqualizerDialog(
                settings = equalizerSettings,
                onSettingsChanged = { viewModel.updateEqualizerSettings(it) },
                onDismiss = { showEqDialog = false }
            )
        }

        if (showSleepTimerSheet) {
            SleepTimerSheet(
                remainingSeconds = sleepTimerRemainingSeconds,
                stopAfterCurrentTrack = stopAfterCurrentTrack,
                onSetTimerMinutes = { viewModel.setSleepTimer(it) },
                onStopAfterCurrentTrack = { viewModel.setStopAfterCurrentTrack(true) },
                onCancelTimer = { viewModel.cancelSleepTimer() },
                onDismiss = { showSleepTimerSheet = false }
            )
        }

        trackForInfo?.let { infoTrack ->
            SongInfoDialog(
                track = infoTrack,
                onDismiss = { trackForInfo = null }
            )
        }

        if (showDeleteAlbumConfirm) {
            AlertDialog(
                onDismissRequest = { showDeleteAlbumConfirm = false },
                containerColor = Color(0xFF141724),
                title = {
                    Text("Delete Album?", color = TextPrimary, fontWeight = FontWeight.Bold)
                },
                text = {
                    Text(
                        "Permanently delete \"${album.name}\" (${album.trackCount} tracks) from device storage? This cannot be undone.",
                        color = TextSecondary,
                        fontSize = 13.5.sp
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDeleteAlbumConfirm = false
                            viewModel.deleteAlbum(album)
                            onBackClick()
                        }
                    ) {
                        Text("Delete", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteAlbumConfirm = false }) {
                        Text("Cancel", color = TextSecondary)
                    }
                }
            )
        }

        trackForDeleteConfirm?.let { trackToDelete ->
            AlertDialog(
                onDismissRequest = { trackForDeleteConfirm = null },
                containerColor = Color(0xFF141724),
                title = {
                    Text("Delete Track?", color = TextPrimary, fontWeight = FontWeight.Bold)
                },
                text = {
                    Text(
                        "Permanently delete \"${trackToDelete.title}\" from your device? This cannot be undone.",
                        color = TextSecondary,
                        fontSize = 13.5.sp
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            trackForDeleteConfirm = null
                            viewModel.deleteTrack(trackToDelete)
                        }
                    ) {
                        Text("Delete", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { trackForDeleteConfirm = null }) {
                        Text("Cancel", color = TextSecondary)
                    }
                }
            )
        }
    }
}

@Composable
private fun NowPlayingQuickPill(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isActive) activeColor.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f))
            .border(
                width = 1.dp,
                color = if (isActive) activeColor.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.10f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isActive) activeColor else TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                color = if (isActive) activeColor else TextSecondary,
                fontSize = 9.5.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AlbumTrackRow(
    trackNumberDisplay: String,
    track: AudioTrack,
    accentColor: Color,
    isPlaying: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleFavorite: () -> Unit,
    onViewInfo: () -> Unit,
    onHideTrack: () -> Unit,
    onRequestDeleteTrack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showTrackMenu by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) accentColor.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.04f))
            .border(
                width = if (isSelected) 1.dp else 0.dp,
                color = if (isSelected) accentColor.copy(alpha = 0.4f) else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Track number or playing wave indicator
        Box(
            modifier = Modifier.size(28.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Text(
                    text = trackNumberDisplay,
                    color = TextMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Track Details
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = track.title,
                color = if (isSelected) accentColor else TextPrimary,
                fontSize = 14.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = track.artist,
                    color = TextSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (track.isHiRes) {
                    Text(
                        text = "• ${track.format} ${track.bitDepth}-bit",
                        color = Color(0xFF38BDF8),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (track.isFavorite) {
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = "Favorite",
                tint = Color(0xFFF43F5E),
                modifier = Modifier.size(14.dp)
            )
        }

        // Duration
        Text(
            text = track.durationFormatted,
            color = if (isSelected) accentColor else TextSecondary,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium
        )

        // Track Context Menu Button (accessible 48dp touch target)
        Box {
            IconButton(onClick = { showTrackMenu = true }) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "Track options",
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            DropdownMenu(
                expanded = showTrackMenu,
                onDismissRequest = { showTrackMenu = false },
                modifier = Modifier.liquidGlass(
                    shape = RoundedCornerShape(14.dp),
                    backgroundColor = Color(0xFF171A29),
                    borderColor = Color.White.copy(alpha = 0.2f)
                )
            ) {
                DropdownMenuItem(
                    text = { Text("Play Next", color = TextPrimary) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null, tint = accentColor) },
                    onClick = {
                        showTrackMenu = false
                        onPlayNext()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Add to Queue", color = TextPrimary) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null, tint = LiquidCyan) },
                    onClick = {
                        showTrackMenu = false
                        onAddToQueue()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Add to Playlist", color = TextPrimary) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null, tint = Color(0xFFA78BFA)) },
                    onClick = {
                        showTrackMenu = false
                        onAddToPlaylist()
                    }
                )
                DropdownMenuItem(
                    text = { Text(if (track.isFavorite) "Remove from Favorites" else "Add to Favorites", color = TextPrimary) },
                    leadingIcon = {
                        Icon(
                            imageVector = if (track.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = null,
                            tint = Color(0xFFF43F5E)
                        )
                    },
                    onClick = {
                        showTrackMenu = false
                        onToggleFavorite()
                    }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                DropdownMenuItem(
                    text = { Text("Song Info", color = TextPrimary) },
                    leadingIcon = { Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF38BDF8)) },
                    onClick = {
                        showTrackMenu = false
                        onViewInfo()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Hide Track", color = TextPrimary) },
                    leadingIcon = { Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = Color(0xFFA78BFA)) },
                    onClick = {
                        showTrackMenu = false
                        onHideTrack()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Delete from Device", color = Color(0xFFEF4444)) },
                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFEF4444)) },
                    onClick = {
                        showTrackMenu = false
                        onRequestDeleteTrack()
                    }
                )
            }
        }
    }
}

@Composable
private fun BadgePill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black.copy(alpha = 0.5f))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun formatDurationMs(ms: Long): String {
    val totalSecs = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSecs / 60L
    val secs = totalSecs % 60L
    return "%02d:%02d".format(mins, secs)
}
