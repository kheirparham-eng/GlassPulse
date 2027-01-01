package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.AudioTrack
import com.example.ui.theme.BadgeOrangeBg
import com.example.ui.theme.BadgeOrangeText
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.ImmersiveOrange
import com.example.ui.theme.ImmersivePurple
import com.example.ui.theme.LiquidPink
import com.example.ui.theme.LiquidViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.liquidGlass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongContextMenuSheet(
    track: AudioTrack?,
    isHolyTrack: Boolean = false,
    onPlayNext: ((AudioTrack) -> Unit)? = null,
    onAddToQueue: ((AudioTrack) -> Unit)? = null,
    onAddToPlaylist: ((AudioTrack) -> Unit)? = null,
    onToggleFavorite: ((AudioTrack) -> Unit)? = null,
    onToggleHoly: ((AudioTrack) -> Unit)? = null,
    onViewArtistProfile: ((String) -> Unit)? = null,
    onHideTrack: ((AudioTrack) -> Unit)? = null,
    onDeleteTrack: ((AudioTrack) -> Unit)? = null,
    onViewSongInfo: ((AudioTrack) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    if (track == null) return

    val sheetState = rememberModalBottomSheetState()
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0C0E17),
        dragHandle = null,
        modifier = Modifier.testTag("song_context_menu_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Drag handle pill
            Box(
                modifier = Modifier
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.2f))
                    .align(Alignment.CenterHorizontally)
            )

            // Header Song Card with Liquid Glass
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(
                        shape = RoundedCornerShape(20.dp),
                        backgroundColor = Color(0x351E2235),
                        borderColor = GlassBorderLight
                    )
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Thumbnail
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            brush = Brush.linearGradient(
                                listOf(track.ambientPrimaryColor, track.ambientSecondaryColor)
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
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
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Details
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${track.artist} • ${track.album}",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Text(
                            text = track.durationFormatted,
                            color = TextTertiary,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }

            // Action Items
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(
                        shape = RoundedCornerShape(22.dp),
                        backgroundColor = Color(0x28191C2E),
                        borderColor = Color.White.copy(alpha = 0.1f)
                    )
                    .padding(vertical = 6.dp)
            ) {
                if (onPlayNext != null) {
                    ContextMenuActionItem(
                        icon = Icons.Default.PlayArrow,
                        iconTint = ImmersiveOrange,
                        label = "Play Now",
                        subtitle = "Start playing this track immediately",
                        onClick = {
                            onDismiss()
                            onPlayNext(track)
                        }
                    )
                }

                if (onAddToQueue != null) {
                    ContextMenuActionItem(
                        icon = Icons.Default.QueueMusic,
                        iconTint = Color(0xFF06B6D4),
                        label = "Add to Queue",
                        subtitle = "Append track to upcoming queue",
                        onClick = {
                            onDismiss()
                            onAddToQueue(track)
                        }
                    )
                }

                if (onAddToPlaylist != null) {
                    ContextMenuActionItem(
                        icon = Icons.Default.PlaylistAdd,
                        iconTint = LiquidViolet,
                        label = "Add to Playlist",
                        subtitle = "Save to custom playlist collection",
                        onClick = {
                            onDismiss()
                            onAddToPlaylist(track)
                        }
                    )
                }

                if (onToggleFavorite != null) {
                    ContextMenuActionItem(
                        icon = if (track.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        iconTint = LiquidPink,
                        label = if (track.isFavorite) "Remove from Favorites" else "Add to Favorites",
                        subtitle = "Quick access favorite list",
                        onClick = {
                            onDismiss()
                            onToggleFavorite(track)
                        }
                    )
                }

                if (onToggleHoly != null) {
                    ContextMenuActionItem(
                        icon = Icons.Default.AutoAwesome,
                        iconTint = Color(0xFFF3D58E),
                        label = if (isHolyTrack) "Remove from HOLY" else "Add to HOLY (Classical)",
                        subtitle = "Smart classical music curation",
                        onClick = {
                            onDismiss()
                            onToggleHoly(track)
                        }
                    )
                }

                if (onHideTrack != null) {
                    ContextMenuActionItem(
                        icon = Icons.Default.VisibilityOff,
                        iconTint = Color(0xFFF59E0B),
                        label = "Hide Track from Library",
                        subtitle = "Hide from tracks, albums, and artist views",
                        onClick = {
                            onDismiss()
                            onHideTrack(track)
                        }
                    )
                }

                if (onViewSongInfo != null) {
                    ContextMenuActionItem(
                        icon = Icons.Default.Info,
                        iconTint = Color(0xFF38BDF8),
                        label = "View Song Info",
                        subtitle = "Inspect sample rate, bit depth, bitrate & path",
                        onClick = {
                            onDismiss()
                            onViewSongInfo(track)
                        }
                    )
                }

                if (onViewArtistProfile != null && track.artist.isNotBlank()) {
                    ContextMenuActionItem(
                        icon = Icons.Default.Person,
                        iconTint = Color(0xFF38BDF8),
                        label = "Artist Profile",
                        subtitle = "View discography and all songs by ${track.artist}",
                        onClick = {
                            onDismiss()
                            onViewArtistProfile(track.artist)
                        }
                    )
                }

                if (onDeleteTrack != null) {
                    ContextMenuActionItem(
                        icon = Icons.Default.DeleteOutline,
                        iconTint = Color(0xFFEF4444),
                        label = "Delete from Device",
                        subtitle = "Permanently delete audio file from phone storage",
                        isDestructive = true,
                        onClick = {
                            showDeleteConfirmDialog = true
                        }
                    )
                }
            }
        }
    }

    if (showDeleteConfirmDialog && onDeleteTrack != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            containerColor = Color(0xFF141724),
            title = {
                Text("Delete from Storage?", color = TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Are you sure you want to permanently delete \"${track.title}\" from your phone's storage? This action cannot be undone.",
                    color = TextSecondary,
                    fontSize = 13.5.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDismiss()
                        onDeleteTrack(track)
                    }
                ) {
                    Text("Delete Permanently", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ContextMenuActionItem(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    subtitle: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = if (isDestructive) Color(0xFFEF4444) else TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = TextTertiary,
                fontSize = 11.sp
            )
        }
    }
}
