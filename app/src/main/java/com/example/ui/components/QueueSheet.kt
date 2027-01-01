package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.AudioTrack
import com.example.model.PlayMode
import com.example.ui.theme.bounceClickable
import com.example.ui.theme.interactiveScale
import kotlin.math.roundToInt

// Exact Color Palette matching the Reference Design
private val QueueBackground = Color(0xFF131F21)
private val QueueCardSurface = Color(0xFF182528)
private val QueueGoldAccent = Color(0xFFF3D58E)
private val QueueSlateMuted = Color(0xFF8A9A9C)
private val QueueSlateDark = Color(0xFF263336)
private val QueueTextPrimary = Color(0xFFFFFFFF)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(
    queue: List<AudioTrack>,
    currentIndex: Int,
    currentTrack: AudioTrack?,
    isPlaying: Boolean,
    currentPositionMs: Long = 0L,
    durationMs: Long = 0L,
    playMode: PlayMode = PlayMode.SEQUENCE,
    isShuffleEnabled: Boolean = false,
    hasLyrics: (AudioTrack) -> Boolean = { false },
    onTogglePlay: () -> Unit = {},
    onSetPlayMode: (PlayMode) -> Unit = {},
    onToggleShuffle: () -> Unit = {},
    onPlayInOrder: () -> Unit = {},
    onShuffleUpcoming: () -> Unit = {},
    onPlayTrackAt: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onClearQueue: () -> Unit,
    onShuffleQueue: () -> Unit,
    onOpenEqualizer: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    val palette = com.example.ui.theme.LocalGlassPalette.current
    val activeAccent = palette.primary

    // Drag-to-reorder state
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val itemHeightPx = with(LocalDensity.current) { 72.dp.toPx() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.scaffoldBase,
        dragHandle = null,
        modifier = Modifier
            .fillMaxSize()
            .testTag("queue_sheet")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AmbientMeshBackground(
                currentTrack = currentTrack,
                isPlaying = isPlaying,
                primaryColorOverride = palette.primary,
                secondaryColorOverride = palette.secondary,
                themeStyle = palette.themeStyle,
                modifier = Modifier.fillMaxSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top Mini Now-Playing Strip
                if (currentTrack != null) {
                    TopMiniTrackBar(
                        track = currentTrack,
                        isPlaying = isPlaying,
                        currentPositionMs = currentPositionMs,
                        durationMs = durationMs,
                        accentColor = activeAccent,
                        onTogglePlay = onTogglePlay
                    )
                }

                // Top Drag Handle Chevron (48dp touch target)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("queue_dismiss_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Dismiss Queue",
                            tint = QueueSlateMuted.copy(alpha = 0.8f),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                // Main Queue Header: Title + Track Count + Clear Up Next
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Up Next Queue",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = QueueTextPrimary,
                            letterSpacing = (-0.5).sp
                        )
                        Text(
                            text = "${queue.size} songs • ${formatTotalDuration(queue.sumOf { it.durationMs })}",
                            fontSize = 12.5.sp,
                            color = QueueSlateMuted,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (queue.size > currentIndex + 1) {
                        androidx.compose.material3.TextButton(
                            onClick = onClearQueue,
                            modifier = Modifier.testTag("queue_clear_upcoming_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ClearAll,
                                contentDescription = null,
                                tint = activeAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Clear Next",
                                color = activeAccent,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Reorderable Queue Song List
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(
                        items = queue,
                        key = { index, track -> "${track.id}_$index" }
                    ) { index, track ->
                        val isCurrent = index == currentIndex
                        val isDraggingThis = draggingIndex == index

                        val elevation by animateDpAsState(
                            targetValue = if (isDraggingThis) 14.dp else 0.dp,
                            label = "dragElevation"
                        )
                        val scale by animateFloatAsState(
                            targetValue = if (isDraggingThis) 1.03f else 1f,
                            label = "dragScale"
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (isDraggingThis) 10f else 1f)
                                .offset {
                                    if (isDraggingThis) {
                                        IntOffset(0, dragOffsetY.roundToInt())
                                    } else {
                                        IntOffset.Zero
                                    }
                                }
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    shadowElevation = elevation.toPx()
                                }
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    when {
                                        isDraggingThis -> palette.navSurface
                                        isCurrent -> activeAccent.copy(alpha = 0.14f)
                                        else -> Color.White.copy(alpha = 0.04f)
                                    }
                                )
                                .border(
                                    width = if (isDraggingThis || isCurrent) 1.dp else 0.dp,
                                    color = if (isDraggingThis || isCurrent) activeAccent.copy(alpha = 0.45f) else Color.Transparent,
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .padding(vertical = 4.dp, horizontal = 4.dp)
                        ) {
                            QueueTrackRowItem(
                                track = track,
                                isCurrent = isCurrent,
                                isPlaying = isPlaying && isCurrent,
                                hasLyrics = hasLyrics(track),
                                accentColor = activeAccent,
                                onPlay = { onPlayTrackAt(index) },
                                onRemove = { onRemoveFromQueue(index) },
                                onDragStarted = {
                                    draggingIndex = index
                                    dragOffsetY = 0f
                                },
                                onDrag = { dragDelta ->
                                    dragOffsetY += dragDelta
                                    val targetMove = (dragOffsetY / itemHeightPx).toInt()
                                    if (targetMove != 0) {
                                        val newIdx = (index + targetMove).coerceIn(0, queue.size - 1)
                                        if (newIdx != index) {
                                            onMoveQueueItem(index, newIdx)
                                            draggingIndex = newIdx
                                            dragOffsetY -= targetMove * itemHeightPx
                                        }
                                    }
                                },
                                onDragEnded = {
                                    draggingIndex = null
                                    dragOffsetY = 0f
                                }
                            )
                        }
                    }
                }

                // Bottom Segmented Pill Control Bar
                QueueBottomSegmentedBar(
                    playMode = playMode,
                    isShuffleEnabled = isShuffleEnabled,
                    accentColor = activeAccent,
                    onPlayInOrder = onPlayInOrder,
                    onShuffleUpcoming = onShuffleUpcoming
                )
            }
        }
    }
}

/**
 * Top Mini Track Bar with Album Art thumbnail, Title, Artist, Play/Pause, and Progress Bar
 */
@Composable
private fun TopMiniTrackBar(
    track: AudioTrack,
    isPlaying: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    accentColor: Color = QueueGoldAccent,
    onTogglePlay: () -> Unit
) {
    val progress = if (durationMs > 0) currentPositionMs.toFloat() / durationMs.toFloat() else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Album Art Thumbnail (Rounded)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF222B2E)),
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
                        tint = QueueSlateMuted,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Title & Artist
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = QueueTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = track.artist.ifBlank { "Unknown Artist" },
                    fontSize = 12.5.sp,
                    color = QueueSlateMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Play / Pause Action Button (Solid White Triangle)
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .interactiveScale(0.85f)
                    .bounceClickable(targetScale = 0.88f) { onTogglePlay() }
                    .testTag("queue_top_play_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(if (isPlaying) R.drawable.ic_playback_pause else R.drawable.ic_playback_play),
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = QueueTextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Thin Horizontal Progress Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction = progress.coerceIn(0f, 1f))
                    .background(Color.White.copy(alpha = 0.7f), shape = CircleShape)
            )
        }
    }
}

/**
 * Single Queue Row Item matching exact Reference Design
 */
@Composable
private fun QueueTrackRowItem(
    track: AudioTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    hasLyrics: Boolean,
    accentColor: Color = QueueGoldAccent,
    onPlay: () -> Unit,
    onRemove: () -> Unit = {},
    onDragStarted: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnded: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .interactiveScale(0.98f)
            .bounceClickable(targetScale = 0.98f) { onPlay() }
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Thumbnail with Animated Equalizer Bars Overlay when Active
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF222B2E))
                .shadow(elevation = 2.dp, shape = RoundedCornerShape(16.dp)),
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
                    tint = QueueSlateMuted,
                    modifier = Modifier.size(26.dp)
                )
            }

            // Visualizer Overlay on Active Playing Track (Solid White 4 Bars as in Screenshot)
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center
                ) {
                    EqualizerVisualizerBars(isPlaying = isPlaying)
                }
            }
        }

        // Song Title and Subtitle (Artist - Album + Optional LYRICS Pill)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (isCurrent) accentColor else QueueTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(3.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Subtle LYRICS badge ONLY for tracks that truly have lyrics
                if (hasLyrics) {
                    Box(
                        modifier = Modifier
                            .border(1.dp, QueueSlateMuted.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp, vertical = 0.5.dp)
                    ) {
                        Text(
                            text = "LYRICS",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = QueueSlateMuted,
                            letterSpacing = 0.5.sp
                        )
                    }
                }

                Text(
                    text = buildString {
                        append(track.artist.ifBlank { "Unknown Artist" })
                        if (track.album.isNotBlank() && track.album != "Local Music") {
                            append(" - ")
                            append(track.album)
                        }
                    },
                    fontSize = 12.5.sp,
                    color = QueueSlateMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Remove from queue button (48dp touch target)
        androidx.compose.material3.IconButton(
            onClick = onRemove,
            modifier = Modifier.testTag("queue_remove_${track.id}")
        ) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.ClearAll,
                contentDescription = "Remove from queue",
                tint = QueueSlateMuted.copy(alpha = 0.72f),
                modifier = Modifier.size(18.dp)
            )
        }

        // Drag Handle Icon (=) on the right (48dp touch target)
        Box(
            modifier = Modifier
                .size(48.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { onDragStarted() },
                        onDragEnd = { onDragEnded() },
                        onDragCancel = { onDragEnded() },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            onDrag(dragAmount)
                        }
                    )
                }
                .testTag("reorder_handle_${track.id}"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_reorder_handle),
                contentDescription = "Drag to reorder",
                tint = QueueSlateMuted.copy(alpha = 0.85f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * 4-Bar Animated Equalizer Visualizer matching the reference screenshot overlay
 */
@Composable
private fun EqualizerVisualizerBars(isPlaying: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "eqAnimation")

    val bar1Height by infiniteTransition.animateFloat(
        initialValue = 6f,
        targetValue = 20f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar1"
    )

    val bar2Height by infiniteTransition.animateFloat(
        initialValue = 18f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(360, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar2"
    )

    val bar3Height by infiniteTransition.animateFloat(
        initialValue = 8f,
        targetValue = 22f,
        animationSpec = infiniteRepeatable(
            animation = tween(480, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar3"
    )

    val bar4Height by infiniteTransition.animateFloat(
        initialValue = 16f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(390, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar4"
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val heights = if (isPlaying) {
            listOf(bar1Height.dp, bar2Height.dp, bar3Height.dp, bar4Height.dp)
        } else {
            listOf(10.dp, 16.dp, 12.dp, 8.dp)
        }

        heights.forEach { h ->
            Box(
                modifier = Modifier
                    .width(3.2.dp)
                    .height(h)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

/**
 * Bottom 2 Segmented Pill Bar:
 * - Middle/Left: Play in Order
 * - Right: Shuffle Next Songs in Queue
 */
@Composable
private fun QueueBottomSegmentedBar(
    playMode: PlayMode,
    isShuffleEnabled: Boolean,
    accentColor: Color = QueueGoldAccent,
    onPlayInOrder: () -> Unit,
    onShuffleUpcoming: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val isOrderActive = playMode == PlayMode.SEQUENCE && !isShuffleEnabled

        // Button 1: Play in Order
        QueuePillButtonWithLabel(
            iconRes = R.drawable.ic_repeat_all,
            label = "Play in Order",
            contentDescription = "Play in Order",
            isActive = isOrderActive,
            accentColor = accentColor,
            modifier = Modifier.weight(1f),
            onClick = { onPlayInOrder() }
        )

        // Button 2: Shuffle Next
        QueuePillButtonWithLabel(
            iconRes = R.drawable.ic_shuffle_mode,
            label = "Shuffle Next",
            contentDescription = "Shuffle Next Songs",
            isActive = isShuffleEnabled,
            accentColor = accentColor,
            modifier = Modifier.weight(1f),
            onClick = { onShuffleUpcoming() }
        )
    }
}

@Composable
private fun QueuePillButtonWithLabel(
    iconRes: Int,
    label: String,
    contentDescription: String,
    isActive: Boolean,
    accentColor: Color = QueueGoldAccent,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val backgroundColor = if (isActive) accentColor else QueueSlateDark
    val contentColor = if (isActive) Color.White else QueueTextPrimary
    val iconColor = if (isActive) Color.White else accentColor

    Box(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(backgroundColor)
            .border(
                width = 1.dp,
                color = if (isActive) QueueGoldAccent else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(26.dp)
            )
            .interactiveScale(0.92f)
            .bounceClickable(targetScale = 0.90f) { onClick() }
            .testTag("queue_pill_${contentDescription.lowercase().replace(' ', '_')}"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                tint = iconColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

private fun formatTotalDuration(durationMs: Long): String {
    val totalSeconds = durationMs / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format("%dh %02dm", hours, minutes)
    } else {
        String.format("%dm %02ds", minutes, seconds)
    }
}
