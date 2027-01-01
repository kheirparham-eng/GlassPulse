package com.example.ui.screens

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.data.local.HiddenAlbumEntity
import com.example.model.Album
import com.example.model.AlbumListeningProgress
import com.example.model.AlbumSortOption
import com.example.model.LibraryTab
import com.example.ui.components.AlbumCard
import com.example.ui.components.AlbumMiniPlayer
import com.example.ui.components.AmbientMeshBackground
import com.example.ui.components.ArtistProfileSheet
import com.example.ui.components.EqualizerDialog
import com.example.ui.components.FloatingGlassNavBar
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassToast
import com.example.ui.components.ManageFoldersSheet
import com.example.ui.components.ThemeCustomizationSheet
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.DynamicGlassPalette
import com.example.ui.theme.ImmersivePurple
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.liquidGlass
import com.example.ui.theme.rememberDynamicArtworkColors

@Composable
fun LibraryScreen(
    viewModel: PlayerViewModel,
    modifier: Modifier = Modifier
) {
    val selectedTab by viewModel.selectedTab.collectAsState()
    val themeStyle by viewModel.themeStyle.collectAsState()
    val isVinylMode by viewModel.isArtworkVinylMode.collectAsState()
    val showVisualizer by viewModel.showVisualizer.collectAsState()
    val crossfadeSeconds by viewModel.crossfadeSeconds.collectAsState()

    val filteredAlbums by viewModel.filteredAlbums.collectAsState()
    val pinnedAlbums by viewModel.pinnedAlbums.collectAsState()
    val activeAlbum by viewModel.activeAlbum.collectAsState()
    val activeTrackIndex by viewModel.activeTrackIndex.collectAsState()
    val currentTrack by viewModel.audioEngine.currentTrack.collectAsState()
    val isPlaying by viewModel.audioEngine.isPlaying.collectAsState()
    val currentPositionMs by viewModel.audioEngine.currentPositionMs.collectAsState()
    val durationMs by viewModel.audioEngine.durationMs.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val selectedAlbumForDetail by viewModel.selectedAlbumForDetail.collectAsState()
    val selectedArtistForProfile by viewModel.selectedArtistForProfile.collectAsState()
    val allArtists by viewModel.allArtists.collectAsState()
    val currentToast by viewModel.currentToast.collectAsState()
    val totalAlbumsCount by viewModel.totalAlbumsCount.collectAsState()
    val totalTracksCount by viewModel.totalTracksCount.collectAsState()
    val totalDurationFormatted by viewModel.totalLibraryDurationFormatted.collectAsState()
    val equalizerSettings by viewModel.equalizerSettings.collectAsState()
    val hiddenAlbums by viewModel.hiddenAlbums.collectAsState()
    val allFolders by viewModel.allFolders.collectAsState()
    val hiddenFolders by viewModel.hiddenFolders.collectAsState()
    val rawAllTracks by viewModel.rawAllTracks.collectAsState()
    val hiddenTracks by viewModel.hiddenTracks.collectAsState()
    val favoriteTracks by viewModel.favoriteTracks.collectAsState()
    val albumProgressMap by viewModel.albumProgressMap.collectAsState()

    var showEqDialog by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showHiddenAlbumsDialog by remember { mutableStateOf(false) }
    var showArtistsDialog by remember { mutableStateOf(false) }
    var showManageFoldersSheet by remember { mutableStateOf(false) }
    var showThemeSheet by remember { mutableStateOf(false) }

    // Dynamic album-art theming across the entire Liquid Glass app shell
    val activeArtUri = currentTrack?.albumArtUri?.ifBlank { null } ?: activeAlbum?.albumArtUri?.ifBlank { null }
    val (dynamicPrimary, dynamicSecondary) = rememberDynamicArtworkColors(
        artUri = activeArtUri,
        fallbackPrimary = activeAlbum?.primaryColor ?: AccentOrange,
        fallbackSecondary = activeAlbum?.secondaryColor ?: ImmersivePurple
    )
    val appPalette = remember(dynamicPrimary, dynamicSecondary, themeStyle) {
        DynamicGlassPalette(
            primary = dynamicPrimary,
            secondary = dynamicSecondary,
            themeStyle = themeStyle
        )
    }

    // Folder selection launcher
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        uri?.let { viewModel.scanFolderUri(it) }
    }

    // Audio file picker launcher
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.scanSingleUris(uris)
        }
    }

    // Android 11+ Scoped Storage permanent file deletion confirmation launcher
    val pendingDeleteRequest by viewModel.pendingDeleteRequest.collectAsState()
    val deleteRequestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onPendingDeleteResult(result.resultCode == Activity.RESULT_OK)
    }

    LaunchedEffect(pendingDeleteRequest) {
        val request = pendingDeleteRequest ?: return@LaunchedEffect
        try {
            deleteRequestLauncher.launch(
                IntentSenderRequest.Builder(request.intentSender).build()
            )
        } catch (e: Exception) {
            e.printStackTrace()
            viewModel.onPendingDeleteResult(false)
        }
    }

    val progressFraction = if (durationMs > 0) {
        (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val isMiniPlayerVisible = currentTrack != null && selectedAlbumForDetail == null
    val isNavBarVisible = selectedAlbumForDetail == null && selectedArtistForProfile == null
    val bottomListPadding = when {
        isMiniPlayerVisible && isNavBarVisible -> 178.dp
        isNavBarVisible -> 98.dp
        isMiniPlayerVisible -> 108.dp
        else -> 28.dp
    }

    CompositionLocalProvider(LocalGlassPalette provides appPalette) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(appPalette.scaffoldBase)
        ) {
            // Live Dynamic Album-Art Ambient Mesh Canvas
            AmbientMeshBackground(
                currentTrack = currentTrack,
                isPlaying = isPlaying,
                primaryColorOverride = dynamicPrimary,
                secondaryColorOverride = dynamicSecondary,
                themeStyle = themeStyle,
                modifier = Modifier.fillMaxSize()
            )

            // Main Shell Column
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // Top App Header Bar (adapts to selected tab)
                LibraryHeaderBar(
                    selectedTab = selectedTab,
                    searchQuery = searchQuery,
                    onSearchQueryChange = { viewModel.setSearchQuery(it) },
                    sortOption = sortOption,
                    showSortMenu = showSortMenu,
                    onShowSortMenuChange = { showSortMenu = it },
                    onSelectSortOption = { viewModel.setSortOption(it) },
                    hiddenAlbumsCount = hiddenAlbums.size,
                    hiddenFoldersCount = hiddenFolders.size,
                    onOpenHiddenAlbums = { showHiddenAlbumsDialog = true },
                    onOpenManageFolders = { showManageFoldersSheet = true },
                    onOpenThemeSheet = { showThemeSheet = true },
                    onScanDevice = { viewModel.scanDeviceAudio() },
                    onPickFolder = { folderPickerLauncher.launch(null) },
                    onPickFiles = { filePickerLauncher.launch(arrayOf("audio/*")) },
                    onOpenEqualizer = { showEqDialog = true },
                    isScanning = isScanning
                )

                // Smooth Animated Tab Content (Home • Albums • Playlists • Favorites)
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                    },
                    label = "libraryTabTransition",
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { tab ->
                    when (tab) {
                        LibraryTab.HOME -> {
                            HomeTabContent(
                                viewModel = viewModel,
                                bottomContentPadding = bottomListPadding,
                                onOpenThemeSheet = { showThemeSheet = true },
                                onOpenFoldersSheet = { showManageFoldersSheet = true },
                                onScanDevice = { viewModel.scanDeviceAudio() },
                                onPickFolder = { folderPickerLauncher.launch(null) },
                                onPickFiles = { filePickerLauncher.launch(arrayOf("audio/*")) },
                                modifier = Modifier.navigationBarsPadding()
                            )
                        }

                        LibraryTab.ALBUMS -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                // Library Stats Banner
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "$totalAlbumsCount ALBUMS • $totalTracksCount TRACKS",
                                            color = TextMuted,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.1.sp
                                        )

                                        if (allArtists.isNotEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color(0x2238BDF8))
                                                    .border(1.dp, Color(0x5538BDF8), RoundedCornerShape(8.dp))
                                                    .clickable { showArtistsDialog = true }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                                    .testTag("library_artists_btn")
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Person,
                                                        contentDescription = "Browse artists",
                                                        tint = Color(0xFF38BDF8),
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = "${allArtists.size} ARTISTS",
                                                        color = Color(0xFF38BDF8),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Text(
                                        text = totalDurationFormatted,
                                        color = TextSecondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                // Albums Grid / Pinned Section / Empty View
                                if (filteredAlbums.isEmpty() && !isScanning) {
                                    EmptyLibraryState(
                                        isSearchActive = searchQuery.isNotBlank(),
                                        searchQuery = searchQuery,
                                        onClearSearch = { viewModel.setSearchQuery("") },
                                        onScanDevice = { viewModel.scanDeviceAudio() },
                                        onPickFolder = { folderPickerLauncher.launch(null) },
                                        onPickFiles = { filePickerLauncher.launch(arrayOf("audio/*")) }
                                    )
                                } else {
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(2),
                                        contentPadding = PaddingValues(
                                            start = 12.dp,
                                            end = 12.dp,
                                            top = 6.dp,
                                            bottom = bottomListPadding
                                        ),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .navigationBarsPadding()
                                    ) {
                                        if (pinnedAlbums.isNotEmpty() && searchQuery.isBlank()) {
                                            item(span = { GridItemSpan(2) }) {
                                                PinnedAlbumsSection(
                                                    pinnedAlbums = pinnedAlbums,
                                                    activeAlbumId = activeAlbum?.id,
                                                    isPlaying = isPlaying,
                                                    albumProgressMap = albumProgressMap,
                                                    onAlbumClick = { viewModel.selectAlbumForDetail(it) },
                                                    onPlayAlbum = { viewModel.playAlbum(it, 0) },
                                                    onResumeAlbum = { viewModel.resumeAlbum(it) },
                                                    onRestartAlbum = { viewModel.restartAlbum(it) },
                                                    onClearProgress = { viewModel.clearAlbumProgress(it.id) },
                                                    onTogglePin = { viewModel.togglePinAlbum(it.id) },
                                                    onHideAlbum = { viewModel.hideAlbum(it) },
                                                    onViewArtistProfile = { viewModel.selectArtistForProfile(it) },
                                                    onDeleteAlbum = { viewModel.deleteAlbum(it) }
                                                )
                                            }
                                        }

                                        items(
                                            items = filteredAlbums,
                                            key = { it.id }
                                        ) { album ->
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

                        LibraryTab.PLAYLISTS -> {
                            PlaylistsTabContent(
                                viewModel = viewModel,
                                bottomContentPadding = bottomListPadding,
                                modifier = Modifier.navigationBarsPadding()
                            )
                        }

                        LibraryTab.FAVORITES -> {
                            FavoritesTabContent(
                                viewModel = viewModel,
                                bottomContentPadding = bottomListPadding,
                                modifier = Modifier.navigationBarsPadding()
                            )
                        }
                    }
                }
            }

            // Dedicated Artist Profile Sheet (Full Discography Experience)
            AnimatedVisibility(
                visible = selectedArtistForProfile != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                selectedArtistForProfile?.let { artistName ->
                    ArtistProfileSheet(
                        artistName = artistName,
                        viewModel = viewModel,
                        onBackClick = { viewModel.selectArtistForProfile(null) }
                    )
                }
            }

            // Unified Floating Bottom Dock: Now Playing Bar + Liquid Glass Bottom Navigation
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AlbumMiniPlayer(
                    activeAlbum = activeAlbum,
                    currentTrack = if (selectedAlbumForDetail == null) currentTrack else null,
                    activeTrackIndex = activeTrackIndex,
                    isPlaying = isPlaying,
                    progressFraction = progressFraction,
                    onExpandNowPlaying = { viewModel.openActiveAlbumNowPlaying() },
                    onTogglePlayPause = { viewModel.togglePlayPause() },
                    onSkipPrevious = { viewModel.skipToPreviousTrack() },
                    onSkipNext = { viewModel.skipToNextTrack() }
                )

                AnimatedVisibility(
                    visible = isNavBarVisible,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {
                    FloatingGlassNavBar(
                        selectedTab = selectedTab,
                        onSelectTab = { viewModel.selectTab(it) },
                        favoritesCount = favoriteTracks.size
                    )
                }
            }

            // Dedicated Album Detail & Now Playing Sheet (Full Experience)
            AnimatedVisibility(
                visible = selectedAlbumForDetail != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                selectedAlbumForDetail?.let { album ->
                    AlbumDetailNowPlayingSheet(
                        album = album,
                        viewModel = viewModel,
                        onBackClick = { viewModel.selectAlbumForDetail(null) }
                    )
                }
            }

            // Toast HUD Notification (floats cleanly above Now Playing bar & Bottom Nav)
            LiquidGlassToast(
                toast = currentToast,
                onDismiss = { viewModel.dismissToast() },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(
                        bottom = when {
                            isMiniPlayerVisible && isNavBarVisible -> 158.dp
                            isMiniPlayerVisible -> 88.dp
                            isNavBarVisible -> 76.dp
                            else -> 12.dp
                        }
                    )
            )

            // Appearance & Liquid Glass Theme Sheet
            if (showThemeSheet) {
                ThemeCustomizationSheet(
                    currentStyle = themeStyle,
                    isVinylMode = isVinylMode,
                    showVisualizer = showVisualizer,
                    crossfadeSeconds = crossfadeSeconds,
                    onSelectThemeStyle = { viewModel.setThemeStyle(it) },
                    onToggleVinylMode = { viewModel.toggleArtworkDisplayMode() },
                    onToggleVisualizer = { viewModel.toggleVisualizer() },
                    onSelectCrossfadeSeconds = { viewModel.setCrossfadeSeconds(it) },
                    onDismiss = { showThemeSheet = false }
                )
            }

            // Folder Manager & Voice Notes Exclusion Sheet
            if (showManageFoldersSheet) {
                ManageFoldersSheet(
                    folders = allFolders,
                    hiddenFolders = hiddenFolders,
                    rawAllTracks = rawAllTracks,
                    hiddenTracks = hiddenTracks,
                    onToggleHideFolder = { path, hide -> viewModel.toggleHideFolder(path, hide) },
                    onExcludeVoiceNotes = { viewModel.excludeVoiceNoteFolders() },
                    onUnhideAllFolders = { viewModel.unhideAllFolders() },
                    onUnhideTrack = { viewModel.unhideTrack(it) },
                    onUnhideAllTracks = { viewModel.unhideAllTracks() },
                    onDismiss = { showManageFoldersSheet = false }
                )
            }

            // Equalizer Dialog
            if (showEqDialog) {
                EqualizerDialog(
                    settings = equalizerSettings,
                    onSettingsChanged = { viewModel.updateEqualizerSettings(it) },
                    onDismiss = { showEqDialog = false }
                )
            }

            // Hidden Albums Dialog
            if (showHiddenAlbumsDialog) {
                HiddenAlbumsDialog(
                    hiddenAlbums = hiddenAlbums,
                    onUnhideAlbum = { viewModel.unhideAlbum(it) },
                    onUnhideAll = {
                        viewModel.unhideAllAlbums()
                        showHiddenAlbumsDialog = false
                    },
                    onDismiss = { showHiddenAlbumsDialog = false }
                )
            }

            // All Artists Browser Dialog
            if (showArtistsDialog) {
                ArtistsListDialog(
                    artists = allArtists,
                    onSelectArtist = { artistName ->
                        showArtistsDialog = false
                        viewModel.selectArtistForProfile(artistName)
                    },
                    onDismiss = { showArtistsDialog = false }
                )
            }
        }
    }
}

@Composable
private fun LibraryHeaderBar(
    selectedTab: LibraryTab,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    sortOption: AlbumSortOption,
    showSortMenu: Boolean,
    onShowSortMenuChange: (Boolean) -> Unit,
    onSelectSortOption: (AlbumSortOption) -> Unit,
    hiddenAlbumsCount: Int,
    hiddenFoldersCount: Int,
    onOpenHiddenAlbums: () -> Unit,
    onOpenManageFolders: () -> Unit,
    onOpenThemeSheet: () -> Unit,
    onScanDevice: () -> Unit,
    onPickFolder: () -> Unit,
    onPickFiles: () -> Unit,
    onOpenEqualizer: () -> Unit,
    isScanning: Boolean
) {
    val palette = LocalGlassPalette.current
    val accentColor = palette.primary
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    var isSearchFocused by remember { mutableStateOf(false) }

    val headerIconRes = when (selectedTab) {
        LibraryTab.HOME -> R.drawable.ic_glass_home_filled
        LibraryTab.ALBUMS -> R.drawable.ic_glass_albums_filled
        LibraryTab.PLAYLISTS -> R.drawable.ic_glass_playlists_filled
        LibraryTab.FAVORITES -> R.drawable.ic_glass_heart_filled
    }
    val headerTitle = when (selectedTab) {
        LibraryTab.HOME -> "GlassPulse"
        LibraryTab.ALBUMS -> "Albums"
        LibraryTab.PLAYLISTS -> "Playlists"
        LibraryTab.FAVORITES -> "Favorites"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        // App Title & Actions Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(accentColor.copy(alpha = 0.28f), palette.secondary.copy(alpha = 0.22f))
                            )
                        )
                        .border(1.dp, accentColor.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(headerIconRes),
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Text(
                    text = headerTitle,
                    color = TextPrimary,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Appearance & Crossfade button (48dp touch target + spring animation)
                GlassIconButton(
                    onClick = onOpenThemeSheet,
                    iconRes = R.drawable.ic_glass_palette,
                    contentDescription = "Theme & Appearance",
                    tint = accentColor,
                    iconSize = 20.dp,
                    visualSize = 38.dp,
                    isActive = true,
                    activeAccent = accentColor,
                    modifier = Modifier.testTag("library_theme_btn")
                )

                // Folder Manager / Exclude Voice Notes button (48dp touch target)
                GlassIconButton(
                    onClick = onOpenManageFolders,
                    iconRes = R.drawable.ic_glass_folders,
                    contentDescription = "Manage Folders",
                    tint = if (hiddenFoldersCount > 0) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.88f),
                    iconSize = 20.dp,
                    visualSize = 38.dp,
                    isActive = hiddenFoldersCount > 0,
                    activeAccent = Color(0xFFFBBF24),
                    modifier = Modifier.testTag("library_folders_btn")
                )

                // Equalizer button (48dp touch target)
                GlassIconButton(
                    onClick = onOpenEqualizer,
                    iconRes = R.drawable.ic_glass_eq,
                    contentDescription = "Equalizer",
                    tint = Color.White.copy(alpha = 0.88f),
                    iconSize = 20.dp,
                    visualSize = 38.dp,
                    modifier = Modifier.testTag("library_eq_btn")
                )

                // Rescan device button (48dp touch target)
                if (isScanning) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("library_scan_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = accentColor,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    GlassIconButton(
                        onClick = onScanDevice,
                        iconRes = R.drawable.ic_glass_scan,
                        contentDescription = "Scan Device Audio",
                        tint = Color.White.copy(alpha = 0.88f),
                        iconSize = 20.dp,
                        visualSize = 38.dp,
                        modifier = Modifier.testTag("library_scan_btn")
                    )
                }
            }
        }

        // Search Capsule & Sort Filter Row (visible on Albums tab)
        if (selectedTab == LibraryTab.ALBUMS) {
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Full Width Search Capsule
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .liquidGlass(
                            shape = RoundedCornerShape(22.dp),
                            backgroundColor = palette.cardSurface,
                            borderColor = if (isSearchFocused) accentColor.copy(alpha = 0.7f) else palette.glassBorder,
                            borderWidth = 1.dp
                        )
                        .padding(start = 12.dp, end = 4.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = if (isSearchFocused) accentColor else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(accentColor),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(focusRequester)
                                .onFocusChanged { isSearchFocused = it.isFocused }
                                .testTag("library_search_input"),
                            decorationBox = { innerTextField ->
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search albums, artists, years...",
                                        color = TextMuted,
                                        fontSize = 13.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                innerTextField()
                            }
                        )

                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.testTag("clear_search_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = TextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Sort & Import Capsule with directly anchored DropdownMenu
                Box {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .liquidGlass(
                                shape = RoundedCornerShape(22.dp),
                                backgroundColor = palette.cardSurface,
                                borderColor = palette.glassBorder
                            )
                            .clickable { onShowSortMenuChange(true) }
                            .padding(horizontal = 12.dp)
                            .testTag("library_sort_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = "Sort and library options",
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = sortOption.displayName,
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }

                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { onShowSortMenuChange(false) },
                        modifier = Modifier.liquidGlass(
                            shape = RoundedCornerShape(16.dp),
                            backgroundColor = Color(0xFF171A29),
                            borderColor = Color.White.copy(alpha = 0.2f)
                        )
                    ) {
                        AlbumSortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option.displayName,
                                        color = if (option == sortOption) accentColor else TextPrimary,
                                        fontWeight = if (option == sortOption) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    onShowSortMenuChange(false)
                                    onSelectSortOption(option)
                                }
                            )
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                        DropdownMenuItem(
                            text = { Text("Import Music Folder", color = TextPrimary, fontWeight = FontWeight.Medium) },
                            leadingIcon = {
                                Icon(Icons.Default.CreateNewFolder, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                onShowSortMenuChange(false)
                                onPickFolder()
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("Import Audio Files", color = TextPrimary, fontWeight = FontWeight.Medium) },
                            leadingIcon = {
                                Icon(Icons.Default.AudioFile, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                onShowSortMenuChange(false)
                                onPickFiles()
                            }
                        )

                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (hiddenFoldersCount > 0) "Folder Manager ($hiddenFoldersCount hidden)" else "Folder Manager",
                                    color = Color(0xFFFBBF24),
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Default.FolderOff, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                onShowSortMenuChange(false)
                                onOpenManageFolders()
                            }
                        )

                        if (hiddenAlbumsCount > 0) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Hidden Albums ($hiddenAlbumsCount)",
                                        color = Color(0xFFA78BFA),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = Color(0xFFA78BFA), modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    onShowSortMenuChange(false)
                                    onOpenHiddenAlbums()
                                }
                            )
                        }
                    }
                }

                if (isSearchFocused) {
                    TextButton(
                        onClick = {
                            focusManager.clearFocus()
                            onSearchQueryChange("")
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            color = accentColor,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PinnedAlbumsSection(
    pinnedAlbums: List<Album>,
    activeAlbumId: String?,
    isPlaying: Boolean,
    albumProgressMap: Map<String, AlbumListeningProgress>,
    onAlbumClick: (Album) -> Unit,
    onPlayAlbum: (Album) -> Unit,
    onResumeAlbum: (Album) -> Unit,
    onRestartAlbum: (Album) -> Unit,
    onClearProgress: (Album) -> Unit,
    onTogglePin: (Album) -> Unit,
    onHideAlbum: (Album) -> Unit,
    onViewArtistProfile: (String) -> Unit,
    onDeleteAlbum: (Album) -> Unit
) {
    val accent = LocalGlassPalette.current.primary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.PushPin,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "PINNED ALBUMS",
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(pinnedAlbums, key = { "pinned_${it.id}" }) { album ->
                Box(modifier = Modifier.width(148.dp)) {
                    AlbumCard(
                        album = album,
                        isCurrentlyPlaying = activeAlbumId == album.id && isPlaying,
                        albumProgress = albumProgressMap[album.id],
                        onAlbumClick = { onAlbumClick(album) },
                        onPlayAlbum = { onPlayAlbum(album) },
                        onResumeAlbum = { onResumeAlbum(album) },
                        onRestartAlbum = { onRestartAlbum(album) },
                        onClearProgress = { onClearProgress(album) },
                        onTogglePin = { onTogglePin(album) },
                        onHideAlbum = { onHideAlbum(album) },
                        onViewArtistProfile = { onViewArtistProfile(it) },
                        onDeleteAlbum = { onDeleteAlbum(album) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryState(
    isSearchActive: Boolean,
    searchQuery: String,
    onClearSearch: () -> Unit,
    onScanDevice: () -> Unit,
    onPickFolder: () -> Unit,
    onPickFiles: () -> Unit
) {
    val accent = LocalGlassPalette.current.primary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .clip(CircleShape)
                    .background(Color(0x221B1F33))
                    .border(1.5.dp, Color.White.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isSearchActive) Icons.Default.Search else Icons.Default.Album,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(46.dp)
                )
            }

            Text(
                text = if (isSearchActive) "No Matching Albums" else "No Albums Found",
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = if (isSearchActive) {
                    "Nothing matched \"$searchQuery\". Try a different album, artist, or track title."
                } else {
                    "Import local audio files or select a music folder from device storage to begin your album listening journey."
                },
                color = TextSecondary,
                fontSize = 13.5.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))

            if (isSearchActive) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .background(accent)
                        .clickable(onClick = onClearSearch)
                        .padding(horizontal = 24.dp, vertical = 14.dp)
                        .testTag("empty_clear_search_btn")
                ) {
                    Text("Clear Search", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(accent)
                            .clickable(onClick = onScanDevice)
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                            .testTag("empty_scan_btn")
                    ) {
                        Text("Scan Device", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .liquidGlass(
                                shape = RoundedCornerShape(16.dp),
                                backgroundColor = Color(0x33202438),
                                borderColor = Color.White.copy(alpha = 0.2f)
                            )
                            .clickable(onClick = onPickFolder)
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                            .testTag("empty_folder_btn")
                    ) {
                        Text("Import Folder", color = TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                TextButton(
                    onClick = onPickFiles,
                    modifier = Modifier.testTag("empty_files_btn")
                ) {
                    Icon(Icons.Default.AudioFile, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Or Pick Individual Audio Files", color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun HiddenAlbumsDialog(
    hiddenAlbums: List<HiddenAlbumEntity>,
    onUnhideAlbum: (String) -> Unit,
    onUnhideAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalGlassPalette.current.primary

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .liquidGlass(
                    shape = RoundedCornerShape(24.dp),
                    backgroundColor = Color(0xFF141726),
                    borderColor = Color.White.copy(alpha = 0.2f)
                )
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0x33A78BFA))
                                .border(1.dp, Color(0x66A78BFA), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = Color(0xFFA78BFA), modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text("Hidden Albums", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("${hiddenAlbums.size} album${if (hiddenAlbums.size == 1) "" else "s"} hidden", color = TextMuted, fontSize = 12.sp)
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextMuted, modifier = Modifier.size(18.dp))
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                if (hiddenAlbums.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No hidden albums", color = TextMuted, fontSize = 14.sp)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(hiddenAlbums, key = { it.albumId }) { hidden ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.05f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = hidden.albumName.ifBlank { "Unknown Album" },
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (hidden.artistName.isNotBlank()) {
                                        Text(
                                            text = hidden.artistName,
                                            color = TextMuted,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0x22A78BFA))
                                        .border(1.dp, Color(0x55A78BFA), RoundedCornerShape(8.dp))
                                        .clickable { onUnhideAlbum(hidden.albumId) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.Visibility, contentDescription = null, tint = Color(0xFFA78BFA), modifier = Modifier.size(14.dp))
                                        Text("Unhide", color = Color(0xFFA78BFA), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onUnhideAll) {
                            Icon(Icons.Default.Restore, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Unhide All Albums", color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistsListDialog(
    artists: List<String>,
    onSelectArtist: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var artistSearch by remember { mutableStateOf("") }
    val filteredArtists = remember(artists, artistSearch) {
        if (artistSearch.isBlank()) artists
        else artists.filter { it.contains(artistSearch, ignoreCase = true) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .liquidGlass(
                    shape = RoundedCornerShape(24.dp),
                    backgroundColor = Color(0xF0121524),
                    borderColor = Color(0xFF38BDF8).copy(alpha = 0.4f),
                    borderWidth = 1.2.dp
                )
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF38BDF8).copy(alpha = 0.2f))
                                .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(20.dp))
                        }

                        Column {
                            Text("Library Artists", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("${artists.size} total discovered", color = TextSecondary, fontSize = 12.sp)
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextMuted, modifier = Modifier.size(18.dp))
                    }
                }

                if (artists.size > 6) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White.copy(alpha = 0.07f))
                            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                            BasicTextField(
                                value = artistSearch,
                                onValueChange = { artistSearch = it },
                                singleLine = true,
                                textStyle = TextStyle(color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                                cursorBrush = SolidColor(Color(0xFF38BDF8)),
                                modifier = Modifier.weight(1f),
                                decorationBox = { innerTextField ->
                                    if (artistSearch.isEmpty()) {
                                        Text("Filter artists...", color = TextMuted, fontSize = 13.sp)
                                    }
                                    innerTextField()
                                }
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                if (filteredArtists.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (artistSearch.isNotBlank()) "No artists match \"$artistSearch\"" else "No artists found",
                            color = TextMuted,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredArtists, key = { it }) { artistName ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.05f))
                                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                                    .clickable { onSelectArtist(artistName) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF6366F1)))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(artistName.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }

                                    Text(
                                        text = artistName,
                                        color = TextPrimary,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Text("View Profile →", color = Color(0xFF38BDF8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
