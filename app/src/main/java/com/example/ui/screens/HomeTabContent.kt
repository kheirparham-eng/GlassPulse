package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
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
import com.example.model.Album
import com.example.model.AlbumListeningProgress
import com.example.model.LibraryTab
import com.example.ui.components.AlbumCard
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.liquidGlass
import java.util.Calendar

@Composable
fun HomeTabContent(
    viewModel: PlayerViewModel,
    bottomContentPadding: androidx.compose.ui.unit.Dp,
    onOpenThemeSheet: () -> Unit,
    onOpenFoldersSheet: () -> Unit,
    onScanDevice: () -> Unit,
    onPickFolder: () -> Unit,
    onPickFiles: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val albums by viewModel.albums.collectAsState()
    val allVisibleTracks by viewModel.allVisibleTracks.collectAsState()
    val pinnedAlbums by viewModel.pinnedAlbums.collectAsState()
    val continueListening by viewModel.continueListeningAlbums.collectAsState()
    val recentlyAdded by viewModel.recentlyAddedAlbums.collectAsState()
    val albumProgressMap by viewModel.albumProgressMap.collectAsState()
    val activeAlbum by viewModel.activeAlbum.collectAsState()
    val isPlaying by viewModel.audioEngine.isPlaying.collectAsState()
    val hiddenFolders by viewModel.hiddenFolders.collectAsState()
    val favoriteTracks by viewModel.favoriteTracks.collectAsState()
    val totalDuration by viewModel.totalLibraryDurationFormatted.collectAsState()

    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good Morning"
            in 12..17 -> "Good Afternoon"
            in 18..22 -> "Good Evening"
            else -> "Late Night Session"
        }
    }

    if (albums.isEmpty()) {
        EmptyHomeLibraryPrompt(
            onScanDevice = onScanDevice,
            onPickFolder = onPickFolder,
            onPickFiles = onPickFiles,
            modifier = modifier
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Hero Greeting & Dynamic Liquid Glass Stats Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .liquidGlass(
                        shape = RoundedCornerShape(24.dp),
                        backgroundColor = palette.cardSurface,
                        borderColor = palette.primary.copy(alpha = 0.30f)
                    )
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                palette.primary.copy(alpha = 0.16f),
                                Color.Transparent,
                                palette.secondary.copy(alpha = 0.12f)
                            )
                        )
                    )
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = greeting.uppercase(),
                                color = palette.primary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${albums.size} Albums • ${allVisibleTracks.size} Tracks",
                                color = TextPrimary,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$totalDuration total listening library",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }

                        // Instant Shuffle All FAB Pill
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    brush = Brush.linearGradient(
                                        listOf(palette.primary, palette.secondary)
                                    )
                                )
                                .clickable {
                                    viewModel.playTrackList(
                                        id = "home_shuffle_${System.currentTimeMillis()}",
                                        title = "Library Shuffle",
                                        artistSubtitle = "${allVisibleTracks.size} Tracks",
                                        tracks = allVisibleTracks,
                                        shuffle = true
                                    )
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("home_shuffle_all_btn")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shuffle,
                                    contentDescription = "Shuffle all tracks",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Shuffle",
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Quick Action Pills Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HomeQuickActionChip(
                            icon = Icons.Default.Palette,
                            label = palette.themeStyle.displayName,
                            accent = palette.primary,
                            onClick = onOpenThemeSheet,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_theme_chip")
                        )
                        HomeQuickActionChip(
                            icon = Icons.Default.FolderOff,
                            label = if (hiddenFolders.isNotEmpty()) "Folders (${hiddenFolders.size})" else "Folders",
                            accent = Color(0xFFA78BFA),
                            onClick = onOpenFoldersSheet,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_folders_chip")
                        )
                        HomeQuickActionChip(
                            icon = Icons.Default.Favorite,
                            label = "${favoriteTracks.size} Liked",
                            accent = Color(0xFFF43F5E),
                            onClick = { viewModel.selectTab(LibraryTab.FAVORITES) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_favorites_chip")
                        )
                    }
                }
            }
        }

        // Continue Listening Shelf
        if (continueListening.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HomeSectionHeader(
                        icon = Icons.Default.History,
                        title = "CONTINUE LISTENING",
                        accent = palette.primary
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(continueListening, key = { "continue_${it.id}" }) { album ->
                            val progress = albumProgressMap[album.id]
                            ContinueListeningCard(
                                album = album,
                                progress = progress,
                                accentColor = palette.primary,
                                onOpenAlbum = { viewModel.selectAlbumForDetail(album) },
                                onResume = { viewModel.resumeAlbum(album) }
                            )
                        }
                    }
                }
            }
        }

        // Pinned Albums Shelf
        if (pinnedAlbums.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomeSectionHeader(
                        icon = Icons.Default.PushPin,
                        title = "PINNED ALBUMS",
                        accent = palette.primary
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(pinnedAlbums, key = { "home_pinned_${it.id}" }) { album ->
                            Box(modifier = Modifier.width(156.dp)) {
                                AlbumCard(
                                    album = album,
                                    isCurrentlyPlaying = activeAlbum?.id == album.id && isPlaying,
                                    albumProgress = albumProgressMap[album.id],
                                    onAlbumClick = { viewModel.selectAlbumForDetail(album) },
                                    onPlayAlbum = { viewModel.playAlbum(album, 0) },
                                    onResumeAlbum = { viewModel.resumeAlbum(album) },
                                    onRestartAlbum = { viewModel.restartAlbum(album) },
                                    onClearProgress = { viewModel.clearAlbumProgress(album.id) },
                                    onTogglePin = { viewModel.togglePinAlbum(album.id) },
                                    onHideAlbum = { viewModel.hideAlbum(album) },
                                    onViewArtistProfile = { viewModel.selectArtistForProfile(it) },
                                    onDeleteAlbum = { viewModel.deleteAlbum(album) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recently Added Shelf
        if (recentlyAdded.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomeSectionHeader(
                        icon = Icons.Default.AutoAwesome,
                        title = "RECENTLY ADDED",
                        accent = palette.secondary
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(recentlyAdded, key = { "recent_${it.id}" }) { album ->
                            Box(modifier = Modifier.width(156.dp)) {
                                AlbumCard(
                                    album = album,
                                    isCurrentlyPlaying = activeAlbum?.id == album.id && isPlaying,
                                    albumProgress = albumProgressMap[album.id],
                                    onAlbumClick = { viewModel.selectAlbumForDetail(album) },
                                    onPlayAlbum = { viewModel.playAlbum(album, 0) },
                                    onResumeAlbum = { viewModel.resumeAlbum(album) },
                                    onRestartAlbum = { viewModel.restartAlbum(album) },
                                    onClearProgress = { viewModel.clearAlbumProgress(album.id) },
                                    onTogglePin = { viewModel.togglePinAlbum(album.id) },
                                    onHideAlbum = { viewModel.hideAlbum(album) },
                                    onViewArtistProfile = { viewModel.selectArtistForProfile(it) },
                                    onDeleteAlbum = { viewModel.deleteAlbum(album) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeSectionHeader(
    icon: ImageVector,
    title: String,
    accent: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = title,
            color = accent,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp
        )
    }
}

@Composable
private fun HomeQuickActionChip(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.32f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            color = TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ContinueListeningCard(
    album: Album,
    progress: AlbumListeningProgress?,
    accentColor: Color,
    onOpenAlbum: () -> Unit,
    onResume: () -> Unit
) {
    val palette = LocalGlassPalette.current
    var artFailed by remember(album.albumArtUri) { mutableStateOf(false) }
    val percent = progress?.progressPercent?.coerceIn(0f, 1f) ?: 0f

    Box(
        modifier = Modifier
            .width(268.dp)
            .liquidGlass(
                shape = RoundedCornerShape(20.dp),
                backgroundColor = palette.cardSurface,
                borderColor = palette.glassBorder
            )
            .clickable(onClick = onOpenAlbum)
            .padding(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(album.primaryColor.copy(alpha = 0.75f), album.secondaryColor.copy(alpha = 0.65f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (!album.albumArtUri.isNullOrBlank() && !artFailed) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(album.albumArtUri)
                                .crossfade(true)
                                .build(),
                            contentDescription = album.name,
                            contentScale = ContentScale.Crop,
                            onError = { artFailed = true },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Album,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = album.name,
                        color = TextPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = album.artist,
                        color = TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (progress != null) {
                        Text(
                            text = "Track ${progress.lastTrackIndex + 1} • ${progress.progressPercentageInt}%",
                            color = accentColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onResume),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(accentColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Resume ${album.name}",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(percent)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        }
    }
}

@Composable
private fun EmptyHomeLibraryPrompt(
    onScanDevice: () -> Unit,
    onPickFolder: () -> Unit,
    onPickFiles: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .clip(CircleShape)
                    .background(palette.primary.copy(alpha = 0.16f))
                    .border(1.2.dp, palette.primary.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Album,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(44.dp)
                )
            }

            Text(
                text = "Welcome to GlassPulse Audio",
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Scan your device storage or import a music folder to experience dynamic Liquid Glass albums, synced lyrics, and audiophile EQ.",
                color = TextSecondary,
                fontSize = 13.5.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.primary)
                        .clickable(onClick = onScanDevice)
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Text("Scan Device", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .liquidGlass(shape = RoundedCornerShape(16.dp), backgroundColor = palette.cardSurface)
                        .clickable(onClick = onPickFolder)
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Text("Import Folder", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                }
            }

            androidx.compose.material3.TextButton(onClick = onPickFiles) {
                Text("Pick Individual Audio Files", color = palette.primary, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
