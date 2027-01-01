package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.AudioTrack
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.SongInfoDialog
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.liquidGlass

private val HeartRose = Color(0xFFF43F5E)

@Composable
fun FavoritesTabContent(
    viewModel: PlayerViewModel,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val favoriteTracks by viewModel.favoriteTracks.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val currentTrack by viewModel.audioEngine.currentTrack.collectAsState()
    val isPlaying by viewModel.audioEngine.isPlaying.collectAsState()

    var trackForPlaylist by remember { mutableStateOf<AudioTrack?>(null) }
    var trackForInfo by remember { mutableStateOf<AudioTrack?>(null) }

    val totalDurationFormatted = remember(favoriteTracks) {
        val totalSecs = (favoriteTracks.sumOf { it.durationMs } / 1000L).coerceAtLeast(0L)
        val hours = totalSecs / 3600L
        val mins = (totalSecs % 3600L) / 60L
        if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Favorites Hero Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(
                        shape = RoundedCornerShape(24.dp),
                        backgroundColor = palette.cardSurface,
                        borderColor = HeartRose.copy(alpha = 0.35f)
                    )
                    .background(
                        Brush.horizontalGradient(
                            listOf(HeartRose.copy(alpha = 0.18f), Color.Transparent, palette.secondary.copy(alpha = 0.12f))
                        )
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.linearGradient(listOf(HeartRose, Color(0xFFBE123C)))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "FAVORITE TRACKS",
                            color = HeartRose,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp
                        )
                        Text(
                            text = "${favoriteTracks.size} Liked Song${if (favoriteTracks.size == 1) "" else "s"}",
                            color = TextPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$totalDurationFormatted total runtime",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                if (favoriteTracks.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(HeartRose)
                                .clickable {
                                    viewModel.playTrackList(
                                        id = "favorites_all",
                                        title = "Favorites",
                                        artistSubtitle = "${favoriteTracks.size} Liked Songs",
                                        tracks = favoriteTracks,
                                        startIndex = 0
                                    )
                                }
                                .padding(vertical = 11.dp)
                                .testTag("favorites_play_all_btn"),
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
                                        id = "favorites_shuffle",
                                        title = "Favorites • Shuffle",
                                        artistSubtitle = "${favoriteTracks.size} Liked Songs",
                                        tracks = favoriteTracks,
                                        shuffle = true
                                    )
                                }
                                .padding(vertical = 11.dp)
                                .testTag("favorites_shuffle_btn"),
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

        if (favoriteTracks.isEmpty()) {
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
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = HeartRose.copy(alpha = 0.6f),
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "No Favorite Tracks Yet",
                            color = TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap the heart button on Now Playing or inside any track menu to collect your favorite songs here.",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            itemsIndexed(favoriteTracks, key = { _, t -> t.id }) { index, track ->
                val isCurrent = currentTrack?.id == track.id
                var artFailed by remember(track.albumArtUri) { mutableStateOf(false) }
                var showMenu by remember { mutableStateOf(false) }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isCurrent) palette.primary.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f))
                        .border(
                            width = if (isCurrent) 1.dp else 0.dp,
                            color = if (isCurrent) palette.primary.copy(alpha = 0.4f) else Color.Transparent,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable {
                            viewModel.playTrackList(
                                id = "favorites_all",
                                title = "Favorites",
                                artistSubtitle = "${favoriteTracks.size} Liked Songs",
                                tracks = favoriteTracks,
                                startIndex = index
                            )
                        }
                        .padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!track.albumArtUri.isNullOrBlank() && !artFailed) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(track.albumArtUri)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = track.title,
                                contentScale = ContentScale.Crop,
                                onError = { artFailed = true },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (isCurrent) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.5f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(22.dp)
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
                            text = "${track.artist} • ${track.album}",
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

                    IconButton(onClick = { viewModel.toggleFavoriteTrack(track) }) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = "Remove from Favorites",
                            tint = HeartRose,
                            modifier = Modifier.size(19.dp)
                        )
                    }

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
                                text = { Text("Add to Playlist", color = TextPrimary) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null, tint = Color(0xFFA78BFA)) },
                                onClick = { showMenu = false; trackForPlaylist = track }
                            )
                            DropdownMenuItem(
                                text = { Text("Song Info", color = TextPrimary) },
                                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF38BDF8)) },
                                onClick = { showMenu = false; trackForInfo = track }
                            )
                        }
                    }
                }
            }
        }
    }

    if (trackForPlaylist != null) {
        AddToPlaylistSheet(
            track = trackForPlaylist,
            playlists = playlists,
            onCreatePlaylist = { name -> viewModel.createPlaylist(name, trackForPlaylist) },
            onSelectPlaylist = { playlistId, trackId -> viewModel.addTrackToPlaylist(playlistId, trackId) },
            onDismiss = { trackForPlaylist = null }
        )
    }

    trackForInfo?.let { infoTrack ->
        SongInfoDialog(track = infoTrack, onDismiss = { trackForInfo = null })
    }
}
