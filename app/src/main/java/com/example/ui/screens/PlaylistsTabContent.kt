package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.PlaylistEntity
import com.example.model.AudioTrack
import com.example.ui.components.SongInfoDialog
import com.example.ui.components.TrackCoverArt
import com.example.ui.components.TrackCoverImage
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.bounceClickable
import com.example.ui.theme.liquidGlass

@Composable
fun PlaylistsTabContent(
    viewModel: PlayerViewModel,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val playlists by viewModel.playlists.collectAsState()
    val currentTrack by viewModel.audioEngine.currentTrack.collectAsState()
    val isPlaying by viewModel.audioEngine.isPlaying.collectAsState()

    var selectedPlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var playlistToDelete by remember { mutableStateOf<PlaylistEntity?>(null) }
    var newName by remember { mutableStateOf("") }

    if (selectedPlaylist != null) {
        val playlist = selectedPlaylist!!
        PlaylistDetailContent(
            playlist = playlist,
            viewModel = viewModel,
            currentTrack = currentTrack,
            isPlaying = isPlaying,
            bottomContentPadding = bottomContentPadding,
            onBack = { selectedPlaylist = null },
            modifier = modifier
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Create New Playlist Hero Card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(
                        shape = RoundedCornerShape(20.dp),
                        backgroundColor = palette.cardSurface,
                        borderColor = palette.primary.copy(alpha = 0.35f)
                    )
                    .clickable { showCreateDialog = true }
                    .padding(16.dp)
                    .testTag("create_playlist_card"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(listOf(palette.primary, palette.secondary))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Create New Playlist",
                        color = TextPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Organize favorite tracks for any mood or session",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        if (playlists.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp, horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = null,
                            tint = palette.primary.copy(alpha = 0.7f),
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "No Playlists Yet",
                            color = TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Create a playlist above, or tap the 3-dot menu on any track to add songs into a playlist.",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(playlists, key = { it.id }) { playlist ->
                PlaylistRowCard(
                    playlist = playlist,
                    viewModel = viewModel,
                    onClick = { selectedPlaylist = playlist },
                    onDeleteRequest = { playlistToDelete = playlist }
                )
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = Color(0xFF141724),
            title = { Text("New Playlist", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    placeholder = { Text("e.g., Late Night Chill", color = TextMuted) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = palette.primary,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        cursorColor = palette.primary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newName.isNotBlank()) {
                            viewModel.createPlaylist(newName.trim())
                            newName = ""
                            showCreateDialog = false
                        }
                    }
                ) {
                    Text("Create", color = palette.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    playlistToDelete?.let { pl ->
        AlertDialog(
            onDismissRequest = { playlistToDelete = null },
            containerColor = Color(0xFF141724),
            title = { Text("Delete Playlist?", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Remove playlist \"${pl.name}\"? Your audio files will remain untouched on your device.",
                    color = TextSecondary,
                    fontSize = 13.5.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deletePlaylist(pl)
                        playlistToDelete = null
                    }
                ) {
                    Text("Delete", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { playlistToDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun PlaylistRowCard(
    playlist: PlaylistEntity,
    viewModel: PlayerViewModel,
    onClick: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val tracksFlow = remember(playlist.id) { viewModel.getTracksForPlaylist(playlist.id) }
    val tracks by tracksFlow.collectAsState(initial = emptyList())
    val leadTrack = tracks.firstOrNull()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bounceClickable(targetScale = 0.975f, onClick = onClick)
            .liquidGlass(
                shape = RoundedCornerShape(18.dp),
                backgroundColor = palette.cardSurface,
                borderColor = palette.glassBorder
            )
            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TrackCoverImage(
            track = leadTrack,
            targetPx = 200,
            contentDescription = playlist.name,
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(palette.primary.copy(alpha = 0.65f), palette.secondary.copy(alpha = 0.65f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_glass_playlists_filled),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlist.name,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${tracks.size} track${if (tracks.size == 1) "" else "s"}",
                color = TextSecondary,
                fontSize = 12.sp
            )
        }

        if (tracks.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .bounceClickable(targetScale = 0.88f) {
                        viewModel.playTrackList(
                            id = "playlist_${playlist.id}",
                            title = playlist.name,
                            artistSubtitle = "Playlist • ${tracks.size} Tracks",
                            tracks = tracks,
                            startIndex = 0
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(palette.primary.copy(alpha = 0.22f))
                        .border(1.dp, palette.primary.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_glass_play),
                        contentDescription = "Play ${playlist.name}",
                        tint = palette.primary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        IconButton(onClick = onDeleteRequest) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Delete playlist",
                tint = TextMuted,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun PlaylistDetailContent(
    playlist: PlaylistEntity,
    viewModel: PlayerViewModel,
    currentTrack: AudioTrack?,
    isPlaying: Boolean,
    bottomContentPadding: Dp,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val palette = LocalGlassPalette.current
    val tracksFlow = remember(playlist.id) { viewModel.getTracksForPlaylist(playlist.id) }
    val tracks by tracksFlow.collectAsState(initial = emptyList())
    var trackForInfo by remember { mutableStateOf<AudioTrack?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(
                        shape = RoundedCornerShape(22.dp),
                        backgroundColor = palette.cardSurface,
                        borderColor = palette.primary.copy(alpha = 0.30f)
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Playlists",
                            tint = TextPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PLAYLIST",
                            color = palette.primary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )
                        Text(
                            text = playlist.name,
                            color = TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${tracks.size} track${if (tracks.size == 1) "" else "s"}",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                if (tracks.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.primary)
                                .clickable {
                                    viewModel.playTrackList(
                                        id = "playlist_${playlist.id}",
                                        title = playlist.name,
                                        artistSubtitle = "Playlist • ${tracks.size} Tracks",
                                        tracks = tracks,
                                        startIndex = 0
                                    )
                                }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Text("Play All", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                                .clickable {
                                    viewModel.playTrackList(
                                        id = "playlist_${playlist.id}",
                                        title = playlist.name,
                                        artistSubtitle = "Playlist • Shuffle",
                                        tracks = tracks,
                                        shuffle = true
                                    )
                                }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Shuffle, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(17.dp))
                                Text("Shuffle", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

        if (tracks.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "This playlist is empty. Add tracks from any album or Now Playing menu.",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            itemsIndexed(tracks, key = { idx, t -> "${t.id}_$idx" }) { index, track ->
                val isCurrent = currentTrack?.id == track.id
                var showMenu by remember { mutableStateOf(false) }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bounceClickable(targetScale = 0.975f) {
                            viewModel.playTrackList(
                                id = "playlist_${playlist.id}",
                                title = playlist.name,
                                artistSubtitle = "Playlist • ${tracks.size} Tracks",
                                tracks = tracks,
                                startIndex = index
                            )
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isCurrent) palette.primary.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f))
                        .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TrackCoverArt(
                        track = track,
                        size = 46.dp,
                        cornerRadius = 11.dp,
                        borderColor = if (isCurrent) palette.primary.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.15f),
                        contentDescription = "${track.title} cover"
                    ) {
                        if (isCurrent) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.50f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(if (isPlaying) R.drawable.ic_glass_waves else R.drawable.ic_glass_play),
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            color = if (isCurrent) palette.primary else TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.artist,
                            color = TextSecondary,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = track.durationFormatted,
                        color = TextSecondary,
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace
                    )

                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Track options", tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier.liquidGlass(
                                shape = RoundedCornerShape(14.dp),
                                backgroundColor = Color(0xFF171A29),
                                borderColor = Color.White.copy(alpha = 0.2f)
                            )
                        ) {
                            DropdownMenuItem(
                                text = { Text("Play Next", color = TextPrimary) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null, tint = palette.primary) },
                                onClick = { showMenu = false; viewModel.playNext(track) }
                            )
                            DropdownMenuItem(
                                text = { Text("Add to Queue", color = TextPrimary) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null, tint = LiquidCyan) },
                                onClick = { showMenu = false; viewModel.addToQueue(track) }
                            )
                            DropdownMenuItem(
                                text = { Text(if (track.isFavorite) "Remove Favorite" else "Add Favorite", color = TextPrimary) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (track.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = null,
                                        tint = Color(0xFFF43F5E)
                                    )
                                },
                                onClick = { showMenu = false; viewModel.toggleFavoriteTrack(track) }
                            )
                            DropdownMenuItem(
                                text = { Text("Song Info", color = TextPrimary) },
                                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF38BDF8)) },
                                onClick = { showMenu = false; trackForInfo = track }
                            )
                            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                            DropdownMenuItem(
                                text = { Text("Remove from Playlist", color = Color(0xFFEF4444)) },
                                leadingIcon = { Icon(Icons.Default.RemoveCircleOutline, contentDescription = null, tint = Color(0xFFEF4444)) },
                                onClick = {
                                    showMenu = false
                                    viewModel.removeTrackFromPlaylist(playlist.id, track.id)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    trackForInfo?.let { infoTrack ->
        SongInfoDialog(track = infoTrack, onDismiss = { trackForInfo = null })
    }
}
