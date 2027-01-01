package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.Album
import com.example.model.AlbumListeningProgress
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.liquidGlass

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AlbumCard(
    album: Album,
    isCurrentlyPlaying: Boolean,
    albumProgress: AlbumListeningProgress? = null,
    onAlbumClick: () -> Unit,
    onPlayAlbum: () -> Unit,
    onResumeAlbum: () -> Unit = onPlayAlbum,
    onRestartAlbum: () -> Unit = onPlayAlbum,
    onClearProgress: () -> Unit = {},
    onTogglePin: () -> Unit,
    onHideAlbum: () -> Unit = {},
    onViewArtistProfile: (String) -> Unit = {},
    onDeleteAlbum: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val artUri = album.albumArtUri?.ifBlank { null }
    var artLoadFailed by remember(artUri) { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = onAlbumClick,
                onLongClick = { showMenu = true }
            )
            .padding(4.dp)
    ) {
        // Square Album Artwork Container
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .shadow(
                    elevation = if (isCurrentlyPlaying) 16.dp else 8.dp,
                    shape = RoundedCornerShape(18.dp),
                    ambientColor = if (isCurrentlyPlaying) AccentOrange else Color.Black,
                    spotColor = if (isCurrentlyPlaying) Color(0xFFA855F7) else Color.Transparent
                )
                .liquidGlass(
                    shape = RoundedCornerShape(18.dp),
                    backgroundColor = Color(0x28181A28),
                    borderColor = if (isCurrentlyPlaying) AccentOrange.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.18f),
                    borderWidth = if (isCurrentlyPlaying) 1.6.dp else 1.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            if (!artUri.isNullOrEmpty() && !artLoadFailed) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(artUri)
                        .crossfade(true)
                        .build(),
                    contentDescription = album.name,
                    contentScale = ContentScale.Crop,
                    onError = { artLoadFailed = true },
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(18.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    album.primaryColor.copy(alpha = 0.80f),
                                    Color(0xFF10121F),
                                    album.secondaryColor.copy(alpha = 0.70f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Album,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.75f),
                        modifier = Modifier.size(54.dp)
                    )
                }
            }

            // Gloss sheen overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.12f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.45f)
                            )
                        )
                    )
            )

            // Pinned or Playing indicator badge at top-start
            if (isCurrentlyPlaying || album.isPinned) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (album.isPinned) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.72f))
                                .border(1.dp, AccentOrange.copy(alpha = 0.8f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = "Pinned",
                                tint = AccentOrange,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    if (isCurrentlyPlaying) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(AccentOrange.copy(alpha = 0.90f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = "Playing",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            // High-Res & Year Badge
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (album.isHiRes) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.75f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "HI-RES",
                            color = Color(0xFF38BDF8),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (album.year > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.75f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${album.year}",
                            color = TextSecondary,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Album Listening Progress Bar (Bottom edge glow)
            if (albumProgress != null && albumProgress.hasProgress) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp))
                        .background(Color.Black.copy(alpha = 0.5f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(albumProgress.progressPercent.coerceIn(0.03f, 1f))
                            .background(
                                brush = Brush.horizontalGradient(
                                    if (albumProgress.isCompleted) listOf(Color(0xFF10B981), Color(0xFF34D399))
                                    else listOf(AccentOrange, Color(0xFF38BDF8))
                                )
                            )
                    )
                }
            }

            // Bottom Quick Play Button (48.dp touch target wrapping 36.dp circle visual)
            val hasSavedProgress = albumProgress?.hasProgress == true && !albumProgress.isCompleted
            IconButton(
                onClick = if (hasSavedProgress) onResumeAlbum else onPlayAlbum,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.linearGradient(
                                if (hasSavedProgress) listOf(Color(0xFF38BDF8), Color(0xFF0284C7))
                                else listOf(AccentOrange, Color(0xFFEA580C))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = if (hasSavedProgress) "Resume Album" else "Play Album",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Duration / Progress badge at bottom left
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 8.dp, bottom = 10.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.78f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                if (albumProgress != null && albumProgress.hasProgress) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (albumProgress.isCompleted) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = "DONE",
                                color = Color(0xFF10B981),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                text = "${albumProgress.progressPercentageInt}%",
                                color = Color(0xFF38BDF8),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "• T${albumProgress.lastTrackIndex + 1}",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else {
                    Text(
                        text = "${album.trackCount} trks • ${album.durationFormatted}",
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Context Dropdown Menu
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                modifier = Modifier.liquidGlass(
                    shape = RoundedCornerShape(16.dp),
                    backgroundColor = Color(0xFF171A29),
                    borderColor = Color.White.copy(alpha = 0.2f)
                )
            ) {
                if (albumProgress != null && albumProgress.hasProgress && !albumProgress.isCompleted) {
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text("Resume Album", color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text(
                                    "From Track ${albumProgress.lastTrackIndex + 1} (${albumProgress.progressPercentageInt}%)",
                                    color = Color(0xFF38BDF8),
                                    fontSize = 11.sp
                                )
                            }
                        },
                        leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color(0xFF38BDF8)) },
                        onClick = {
                            showMenu = false
                            onResumeAlbum()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Restart from Beginning", color = TextPrimary) },
                        leadingIcon = { Icon(Icons.Default.Replay, contentDescription = null, tint = AccentOrange) },
                        onClick = {
                            showMenu = false
                            onRestartAlbum()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Reset Progress", color = TextMuted) },
                        leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null, tint = TextMuted) },
                        onClick = {
                            showMenu = false
                            onClearProgress()
                        }
                    )
                } else {
                    DropdownMenuItem(
                        text = { Text("Play Full Album", color = TextPrimary) },
                        leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null, tint = AccentOrange) },
                        onClick = {
                            showMenu = false
                            onPlayAlbum()
                        }
                    )
                    if (albumProgress?.isCompleted == true) {
                        DropdownMenuItem(
                            text = { Text("Play Again from Start", color = TextPrimary) },
                            leadingIcon = { Icon(Icons.Default.Replay, contentDescription = null, tint = AccentOrange) },
                            onClick = {
                                showMenu = false
                                onRestartAlbum()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Reset Progress", color = TextMuted) },
                            leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null, tint = TextMuted) },
                            onClick = {
                                showMenu = false
                                onClearProgress()
                            }
                        )
                    }
                }
                DropdownMenuItem(
                    text = { Text(if (album.isPinned) "Unpin from Top" else "Pin Album to Top", color = TextPrimary) },
                    leadingIcon = {
                        Icon(
                            if (album.isPinned) Icons.Outlined.PushPin else Icons.Default.PushPin,
                            contentDescription = null,
                            tint = Color.White
                        )
                    },
                    onClick = {
                        showMenu = false
                        onTogglePin()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Artist Profile", color = TextPrimary) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8)
                        )
                    },
                    onClick = {
                        showMenu = false
                        onViewArtistProfile(album.artist)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Hide Album", color = TextPrimary) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.VisibilityOff,
                            contentDescription = null,
                            tint = Color(0xFFA78BFA)
                        )
                    },
                    onClick = {
                        showMenu = false
                        onHideAlbum()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Delete Album", color = Color(0xFFEF4444)) },
                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFEF4444)) },
                    onClick = {
                        showMenu = false
                        showDeleteConfirm = true
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Album Title
        Text(
            text = album.name,
            color = if (isCurrentlyPlaying) AccentOrange else TextPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // Artist Name
        Text(
            text = album.artist,
            color = TextMuted,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clickable { onViewArtistProfile(album.artist) }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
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
                        showDeleteConfirm = false
                        onDeleteAlbum()
                    }
                ) {
                    Text("Delete", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
