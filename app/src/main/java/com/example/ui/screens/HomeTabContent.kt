package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PushPin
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.Album
import com.example.model.AlbumListeningProgress
import com.example.model.LibraryTab
import com.example.model.ListeningStatsSummary
import com.example.model.SmartMix
import com.example.model.TrackPlayStat
import com.example.ui.components.AlbumCard
import com.example.ui.components.ListeningStatsSheet
import com.example.ui.components.TrackCoverArt
import com.example.ui.components.TrackCoverImage
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.bounceClickable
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
    val currentTrack by viewModel.audioEngine.currentTrack.collectAsState()
    val isPlaying by viewModel.audioEngine.isPlaying.collectAsState()
    val hiddenFolders by viewModel.hiddenFolders.collectAsState()
    val favoriteTracks by viewModel.favoriteTracks.collectAsState()
    val totalDuration by viewModel.totalLibraryDurationFormatted.collectAsState()
    val listeningStats by viewModel.listeningStats.collectAsState()
    val smartMixes by viewModel.smartMixes.collectAsState()

    var showStatsSheet by remember { mutableStateOf(false) }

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
                        shape = RoundedCornerShape(26.dp),
                        backgroundColor = palette.cardSurface,
                        borderColor = palette.primary.copy(alpha = 0.34f)
                    )
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                palette.primary.copy(alpha = 0.18f),
                                Color.Transparent,
                                palette.secondary.copy(alpha = 0.14f)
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
                                text = "$totalDuration offline audio library",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }

                        // Instant Shuffle All FAB Pill with Spring Bounce
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .bounceClickable(targetScale = 0.91f) {
                                    viewModel.playTrackList(
                                        id = "home_shuffle_${System.currentTimeMillis()}",
                                        title = "Library Shuffle",
                                        artistSubtitle = "${allVisibleTracks.size} Tracks",
                                        tracks = allVisibleTracks,
                                        shuffle = true
                                    )
                                }
                                .shadow(
                                    elevation = 12.dp,
                                    shape = RoundedCornerShape(16.dp),
                                    ambientColor = palette.primary.copy(alpha = 0.55f),
                                    spotColor = palette.secondary.copy(alpha = 0.55f)
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    brush = Brush.linearGradient(
                                        listOf(palette.primary, palette.secondary)
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                                .testTag("home_shuffle_all_btn")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_glass_shuffle),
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

                    // Interactive Listening Stats Strip (tap to inspect full Listening Insights)
                    ListeningStatsBannerCard(
                        stats = listeningStats,
                        accent = palette.primary,
                        secondaryAccent = palette.secondary,
                        onClick = { showStatsSheet = true }
                    )

                    // Quick Action Pills Row with Custom Icons & Spring Animations
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HomeQuickActionChip(
                            iconRes = R.drawable.ic_glass_palette,
                            label = palette.themeStyle.displayName,
                            accent = palette.primary,
                            onClick = onOpenThemeSheet,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_theme_chip")
                        )
                        HomeQuickActionChip(
                            iconRes = R.drawable.ic_glass_folders,
                            label = if (hiddenFolders.isNotEmpty()) "Folders (${hiddenFolders.size})" else "Folders",
                            accent = Color(0xFFA78BFA),
                            onClick = onOpenFoldersSheet,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_folders_chip")
                        )
                        HomeQuickActionChip(
                            iconRes = R.drawable.ic_glass_heart_filled,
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

        // Smart Mixes Shelf (Most Played, Recently Played, Hi-Res Showcase, Rediscover)
        if (smartMixes.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HomeSectionHeaderCustom(
                        iconRes = R.drawable.ic_glass_stats,
                        title = "SMART MIXES FOR YOU",
                        accent = palette.primary
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(smartMixes, key = { it.id }) { mix ->
                            SmartMixCard(
                                mix = mix,
                                onPlayMix = {
                                    viewModel.playTrackList(
                                        id = mix.id,
                                        title = mix.title,
                                        artistSubtitle = mix.subtitle,
                                        tracks = mix.tracks,
                                        startIndex = 0,
                                        shuffle = mix.id == "smart_rediscover"
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // Most Played Tracks Compact Shelf
        if (listeningStats.topTracks.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_glass_waves),
                                contentDescription = null,
                                tint = palette.secondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "MOST PLAYED TRACKS",
                                color = palette.secondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp
                            )
                        }

                        Text(
                            text = "See Insights",
                            color = palette.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .bounceClickable(targetScale = 0.94f) { showStatsSheet = true }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("home_see_insights_btn")
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val topFive = listeningStats.topTracks.take(5)
                        topFive.forEachIndexed { idx, stat ->
                            MostPlayedTrackRow(
                                rank = idx + 1,
                                stat = stat,
                                isCurrent = currentTrack?.id == stat.track.id,
                                accent = palette.primary,
                                onClick = {
                                    viewModel.playTrackList(
                                        id = "smart_most_played",
                                        title = "Most Played",
                                        artistSubtitle = "${listeningStats.totalPlays} total plays",
                                        tracks = listeningStats.topTracks.map { it.track },
                                        startIndex = idx
                                    )
                                }
                            )
                        }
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

    if (showStatsSheet) {
        ListeningStatsSheet(
            stats = listeningStats,
            currentTrackId = currentTrack?.id,
            onPlayMostPlayed = { startIndex ->
                val tracks = listeningStats.topTracks.map { it.track }
                if (tracks.isNotEmpty()) {
                    viewModel.playTrackList(
                        id = "smart_most_played",
                        title = "Most Played",
                        artistSubtitle = "${listeningStats.totalPlays} total plays",
                        tracks = tracks,
                        startIndex = startIndex
                    )
                }
            },
            onSelectArtist = { artist -> viewModel.selectArtistForProfile(artist) },
            onDismiss = { showStatsSheet = false }
        )
    }
}

@Composable
private fun ListeningStatsBannerCard(
    stats: ListeningStatsSummary,
    accent: Color,
    secondaryAccent: Color,
    onClick: () -> Unit
) {
    val topArtistName = stats.topArtists.firstOrNull()?.artist ?: "Play to unlock"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bounceClickable(targetScale = 0.97f, onClick = onClick)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("home_listening_stats_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.30f), secondaryAccent.copy(alpha = 0.25f))
                    )
                )
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_glass_stats),
                contentDescription = "Listening Stats",
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (stats.totalPlays > 0) "${stats.totalListeningFormatted} listened • ${stats.totalPlays} plays"
                else "Listening Insights",
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (stats.topArtists.isNotEmpty()) "Top Artist: $topArtistName"
                else "Tap to view stats & top tracks",
                color = TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.16f))
                .padding(horizontal = 9.dp, vertical = 5.dp)
        ) {
            Text(
                text = "STATS",
                color = accent,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
private fun SmartMixCard(
    mix: SmartMix,
    onPlayMix: () -> Unit
) {
    val leadTrack = mix.tracks.firstOrNull()
    val shape = RoundedCornerShape(22.dp)

    Box(
        modifier = Modifier
            .width(196.dp)
            .height(142.dp)
            .bounceClickable(targetScale = 0.95f, onClick = onPlayMix)
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = mix.primaryColor.copy(alpha = 0.42f),
                spotColor = Color.Black.copy(alpha = 0.7f)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        mix.primaryColor.copy(alpha = 0.85f),
                        Color(0xFF131626),
                        mix.secondaryColor.copy(alpha = 0.80f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.08f))
                ),
                shape = shape
            )
            .testTag("smart_mix_${mix.id}")
    ) {
        // Subtle blended real cover art background
        if (leadTrack != null) {
            TrackCoverImage(
                track = leadTrack,
                targetPx = 320,
                contentDescription = null,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(modifier = Modifier.fillMaxSize())
            }
        }

        // Rich Liquid Glass tinted scrim for guaranteed legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            mix.primaryColor.copy(alpha = 0.45f),
                            Color(0xBB0C0F1C),
                            Color(0xEE090B14)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.48f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = mix.badge,
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.1.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                        .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_glass_play),
                        contentDescription = "Play ${mix.title}",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = mix.title,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = mix.subtitle,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MostPlayedTrackRow(
    rank: Int,
    stat: TrackPlayStat,
    isCurrent: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val palette = LocalGlassPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bounceClickable(targetScale = 0.97f, onClick = onClick)
            .liquidGlass(
                shape = RoundedCornerShape(16.dp),
                backgroundColor = if (isCurrent) accent.copy(alpha = 0.16f) else palette.cardSurface,
                borderColor = if (isCurrent) accent.copy(alpha = 0.55f) else palette.glassBorder,
                hasGlossyShine = false
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "$rank",
            color = if (rank == 1) accent else TextMuted,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.width(18.dp),
            textAlign = TextAlign.Center
        )

        TrackCoverArt(
            track = stat.track,
            size = 44.dp,
            cornerRadius = 11.dp,
            borderColor = if (isCurrent) accent else Color.White.copy(alpha = 0.18f),
            contentDescription = "${stat.track.title} cover"
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stat.track.title,
                color = if (isCurrent) accent else TextPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stat.track.artist,
                color = TextSecondary,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(accent.copy(alpha = 0.15f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = "${stat.playCount} plays",
                color = accent,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold
            )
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
private fun HomeSectionHeaderCustom(
    @DrawableRes iconRes: Int,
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
            painter = painterResource(iconRes),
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
    @DrawableRes iconRes: Int,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .bounceClickable(targetScale = 0.93f, onClick = onClick)
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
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
    val percent = progress?.progressPercent?.coerceIn(0f, 1f) ?: 0f
    val leadTrack = album.tracks.getOrNull(progress?.lastTrackIndex ?: 0) ?: album.tracks.firstOrNull()

    Box(
        modifier = Modifier
            .width(272.dp)
            .bounceClickable(targetScale = 0.97f, onClick = onOpenAlbum)
            .liquidGlass(
                shape = RoundedCornerShape(20.dp),
                backgroundColor = palette.cardSurface,
                borderColor = palette.glassBorder
            )
            .padding(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TrackCoverImage(
                    track = leadTrack,
                    fallbackArtUri = album.albumArtUri,
                    targetPx = 220,
                    contentDescription = album.name,
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(album.primaryColor.copy(alpha = 0.78f), album.secondaryColor.copy(alpha = 0.70f))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_glass_albums_filled),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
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
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .bounceClickable(targetScale = 0.88f, onClick = onResume),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_glass_play),
                            contentDescription = "Resume ${album.name}",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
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
                    painter = painterResource(R.drawable.ic_glass_albums_filled),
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
                text = "Scan your device storage or import a music folder to experience dynamic Liquid Glass albums, listening stats, and smooth crossfade.",
                color = TextSecondary,
                fontSize = 13.5.sp,
                textAlign = TextAlign.Center
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .bounceClickable(targetScale = 0.93f, onClick = onScanDevice)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.primary)
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Text("Scan Device", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .bounceClickable(targetScale = 0.93f, onClick = onPickFolder)
                        .liquidGlass(shape = RoundedCornerShape(16.dp), backgroundColor = palette.cardSurface)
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
