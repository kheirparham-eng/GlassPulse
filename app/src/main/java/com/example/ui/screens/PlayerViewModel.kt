package com.example.ui.screens

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.IntentSender
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.HiddenAlbumEntity
import com.example.data.local.PlayerRepository
import com.example.data.local.PlaylistEntity
import com.example.model.Album
import com.example.model.AlbumListeningProgress
import com.example.model.AlbumSortOption
import com.example.model.AppThemeStyle
import com.example.model.ArtistListeningStat
import com.example.model.ArtistProfile
import com.example.model.AudioFolder
import com.example.model.AudioTrack
import com.example.model.EqualizerSettings
import com.example.model.LibraryTab
import com.example.model.ListeningStatsSummary
import com.example.model.LyricsParser
import com.example.model.PlayMode
import com.example.model.SmartMix
import com.example.model.SongLyrics
import com.example.model.ToastIconType
import com.example.model.ToastNotification
import com.example.model.TrackPlayStat
import com.example.player.AudioEngine
import com.example.scanner.AudioScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class PendingDeleteRequest(
    val tracks: List<AudioTrack>,
    val albumIdToClose: String?,
    val intentSender: IntentSender,
    val displayLabel: String
)

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: PlayerRepository
    val audioEngine: AudioEngine = AudioEngine.getInstance(application)
    private val prefs = application.getSharedPreferences("glasspulse_album_prefs", Context.MODE_PRIVATE)

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()
    private var lastSilentSyncTimestampMs: Long = 0L

    private val _pendingDeleteRequest = MutableStateFlow<PendingDeleteRequest?>(null)
    val pendingDeleteRequest: StateFlow<PendingDeleteRequest?> = _pendingDeleteRequest.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedTab = MutableStateFlow(LibraryTab.HOME)
    val selectedTab: StateFlow<LibraryTab> = _selectedTab.asStateFlow()

    private val initialThemeStyle: AppThemeStyle = try {
        val saved = prefs.getString("app_theme_style", AppThemeStyle.DYNAMIC_GLASS.name)
        AppThemeStyle.valueOf(saved ?: AppThemeStyle.DYNAMIC_GLASS.name)
    } catch (_: Exception) {
        AppThemeStyle.DYNAMIC_GLASS
    }

    private val _themeStyle = MutableStateFlow(initialThemeStyle)
    val themeStyle: StateFlow<AppThemeStyle> = _themeStyle.asStateFlow()

    private val _showVisualizer = MutableStateFlow(prefs.getBoolean("show_visualizer", true))
    val showVisualizer: StateFlow<Boolean> = _showVisualizer.asStateFlow()

    private val initialSortOption: AlbumSortOption = try {
        val saved = prefs.getString("album_sort_option", AlbumSortOption.ARTIST.name)
        AlbumSortOption.valueOf(saved ?: AlbumSortOption.ARTIST.name)
    } catch (_: Exception) {
        AlbumSortOption.ARTIST
    }

    private val _sortOption = MutableStateFlow(initialSortOption)
    val sortOption: StateFlow<AlbumSortOption> = _sortOption.asStateFlow()

    // Playback state delegated directly to AudioEngine singleton so background & reopen stay synced
    val playMode: StateFlow<PlayMode> = audioEngine.playMode
    val activeAlbum: StateFlow<Album?> = audioEngine.activeAlbum
    val activeTrackIndex: StateFlow<Int> = audioEngine.activeTrackIndex
    val queue: StateFlow<List<AudioTrack>> = audioEngine.queue
    val sleepTimerRemainingSeconds: StateFlow<Int?> = audioEngine.sleepTimerRemainingSeconds
    val stopAfterCurrentTrack: StateFlow<Boolean> = audioEngine.stopAfterCurrentTrack
    val crossfadeSeconds: StateFlow<Int> = audioEngine.crossfadeSeconds

    // Artwork presentation mode: true = Vinyl Record Spin, false = Glossy Sleeve Cover
    private val _isArtworkVinylMode = MutableStateFlow(prefs.getBoolean("is_vinyl_mode", false))
    val isArtworkVinylMode: StateFlow<Boolean> = _isArtworkVinylMode.asStateFlow()

    // Selected album for detail inspection (tracks live changes via albums flow)
    private val _selectedAlbumFallback = MutableStateFlow<Album?>(null)
    val selectedAlbumForDetail: StateFlow<Album?>

    // Selected artist for Artist Profile inspection
    private val _selectedArtistForProfile = MutableStateFlow<String?>(null)
    val selectedArtistForProfile: StateFlow<String?> = _selectedArtistForProfile.asStateFlow()

    // Toast notification state
    private val _currentToast = MutableStateFlow<ToastNotification?>(null)
    val currentToast: StateFlow<ToastNotification?> = _currentToast.asStateFlow()
    private var toastJob: Job? = null

    // Hidden Folders, Hidden Tracks & Hidden Albums
    val hiddenFolders: StateFlow<List<String>>
    val hiddenTracks: StateFlow<List<Long>>
    val hiddenAlbums: StateFlow<List<HiddenAlbumEntity>>
    val hiddenAlbumIds: StateFlow<Set<String>>

    val rawAllTracks: StateFlow<List<AudioTrack>>
    val allVisibleTracks: StateFlow<List<AudioTrack>>
    val favoriteTracks: StateFlow<List<AudioTrack>>
    val pinnedAlbumIds: StateFlow<Set<String>>

    // Playlists
    val playlists: StateFlow<List<PlaylistEntity>>

    // Folders for Folder Manager & Voice Note exclusion
    val allFolders: StateFlow<List<AudioFolder>>

    // Lyrics
    val currentTrackLyrics: StateFlow<SongLyrics?>
    val allLyricsTrackIds: StateFlow<Set<Long>>

    // Equalizer
    private val _equalizerSettings = MutableStateFlow(
        EqualizerSettings(playbackSpeed = prefs.getFloat("playback_speed", 1.0f))
    )
    val equalizerSettings: StateFlow<EqualizerSettings> = _equalizerSettings.asStateFlow()

    // Grouped Albums list & Home shelves
    val albums: StateFlow<List<Album>>
    val filteredAlbums: StateFlow<List<Album>>
    val pinnedAlbums: StateFlow<List<Album>>
    val continueListeningAlbums: StateFlow<List<Album>>
    val recentlyAddedAlbums: StateFlow<List<Album>>

    // Real-time Listening Stats & Smart Mixes
    val listeningStats: StateFlow<ListeningStatsSummary>
    val smartMixes: StateFlow<List<SmartMix>>

    // Stats
    val totalAlbumsCount: StateFlow<Int>
    val totalTracksCount: StateFlow<Int>
    val totalLibraryDurationFormatted: StateFlow<String>
    val allArtists: StateFlow<List<String>>

    // Album Listening Progress
    val albumProgressMap: StateFlow<Map<String, AlbumListeningProgress>>

    companion object {
        private val VOICE_NOTE_KEYWORDS = listOf(
            "whatsapp",
            "voice note",
            "voicenote",
            "voice recorder",
            "voicerecorder",
            "sound recorder",
            "soundrecorder",
            "recordings",
            "call recording",
            "callrecord",
            "telegram",
            "viber",
            "signal",
            "ringtones",
            "alarms",
            "notifications",
            "voice_memo",
            "voicememo"
        )

        fun isLikelyVoiceNoteFolder(folderPath: String): Boolean {
            val normalized = folderPath.lowercase()
            return VOICE_NOTE_KEYWORDS.any { keyword -> normalized.contains(keyword) }
        }
    }

    init {
        val db = AppDatabase.getInstance(application)
        repository = PlayerRepository(db.playerDao())

        albumProgressMap = repository.allAlbumProgress.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            emptyMap()
        )

        hiddenFolders = repository.hiddenFolders.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            emptyList()
        )

        hiddenTracks = repository.hiddenTracks.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            emptyList()
        )

        hiddenAlbums = repository.hiddenAlbums.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            emptyList()
        )

        hiddenAlbumIds = repository.hiddenAlbumIds.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            emptySet()
        )

        pinnedAlbumIds = repository.pinnedAlbumIds.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            emptySet()
        )

        playlists = repository.allPlaylists.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            emptyList()
        )

        allLyricsTrackIds = repository.allLyricsTrackIds.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            emptySet()
        )

        rawAllTracks = repository.allTracks.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            emptyList()
        )

        allFolders = combine(
            rawAllTracks,
            hiddenFolders
        ) { tracks, hiddenList ->
            tracks
                .groupBy { it.folderPath.ifBlank { "Device Storage" } }
                .map { (path, folderTracks) ->
                    val folderName = path.trimEnd('/').substringAfterLast('/').ifBlank { path }
                    AudioFolder(
                        path = path,
                        name = folderName,
                        trackCount = folderTracks.size,
                        totalDurationMs = folderTracks.sumOf { it.durationMs },
                        isHidden = hiddenList.any { it.equals(path, ignoreCase = true) }
                    )
                }
                .sortedWith(
                    compareByDescending<AudioFolder> { isLikelyVoiceNoteFolder(it.path) }
                        .thenByDescending { it.trackCount }
                        .thenBy { it.name.lowercase() }
                )
        }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

        allVisibleTracks = combine(
            rawAllTracks,
            hiddenFolders,
            hiddenTracks
        ) { tracks, foldersToHide, tracksToHide ->
            tracks.filter { track ->
                !tracksToHide.contains(track.id) &&
                        foldersToHide.none { hiddenFolder ->
                            track.folderPath.equals(hiddenFolder, ignoreCase = true) ||
                                    track.folderPath.startsWith("$hiddenFolder/", ignoreCase = true)
                        }
            }
        }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

        favoriteTracks = allVisibleTracks.map { tracks ->
            tracks.filter { it.isFavorite }
                .sortedByDescending { it.dateAdded }
        }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

        currentTrackLyrics = audioEngine.currentTrack
            .flatMapLatest { track ->
                if (track == null) {
                    flowOf(null)
                } else {
                    repository.getLyricsForTrack(track.id).map { saved ->
                        saved ?: loadLocalLrcOrBuiltIn(track)
                    }
                }
            }
            .stateIn(viewModelScope, SharingStarted.Lazily, null)

        // Group deduplicated tracks into Albums (excluding hidden albums)
        albums = combine(
            allVisibleTracks,
            pinnedAlbumIds,
            hiddenAlbumIds
        ) { visibleTracks, pinnedIds, hiddenIds ->
            val dedupedTracks = AudioScanner.deduplicateTracks(visibleTracks)
            val grouped = dedupedTracks.groupBy { track ->
                val normAlbum = if (track.album.isBlank() || track.album.equals("<unknown>", ignoreCase = true)) {
                    "Unknown Album"
                } else track.album.trim()
                val normArtist = if (track.artist.isBlank() || track.artist.equals("<unknown>", ignoreCase = true)) {
                    "Unknown Artist"
                } else track.artist.trim()
                "${normAlbum.lowercase()}|${normArtist.lowercase()}"
            }.filterKeys { key ->
                hiddenIds.none { it.equals(key, ignoreCase = true) }
            }

            grouped.map { (key, trackList) ->
                val first = trackList.first()
                val albumName = if (first.album.isBlank() || first.album.equals("<unknown>", ignoreCase = true)) {
                    "Unknown Album"
                } else first.album.trim()
                val albumArtist = trackList.map { it.artist }.distinctBy { it.lowercase() }.let {
                    if (it.size == 1 && it.first().isNotBlank() && !it.first().equals("<unknown>", ignoreCase = true)) {
                        it.first()
                    } else if (it.size > 1) {
                        "Various Artists"
                    } else {
                        "Unknown Artist"
                    }
                }

                // Chronological sorting: Disc Number -> Track Number -> Title
                val sortedChronologicalTracks = trackList.sortedWith(
                    compareBy<AudioTrack> { it.discNumber }
                        .thenBy { if (it.trackNumber > 0) it.trackNumber else 9999 }
                        .thenBy { it.title }
                )

                val albumArt = trackList.firstNotNullOfOrNull { it.albumArtUri?.ifBlank { null } }
                val maxYear = trackList.maxOfOrNull { it.year } ?: 0
                val dateAdded = trackList.maxOfOrNull { it.dateAdded } ?: 0L
                val isPinned = pinnedIds.any { it.equals(key, ignoreCase = true) }

                Album(
                    id = key,
                    name = albumName,
                    artist = albumArtist,
                    year = maxYear,
                    albumArtUri = albumArt,
                    tracks = sortedChronologicalTracks,
                    isPinned = isPinned,
                    dateAdded = dateAdded
                )
            }
        }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

        // Keep selected album live-synced with latest pin state & tracks
        selectedAlbumForDetail = combine(
            _selectedAlbumFallback,
            albums,
            activeAlbum
        ) { selected, allAlbums, currentActive ->
            if (selected == null) {
                null
            } else {
                allAlbums.firstOrNull { it.id == selected.id }
                    ?: currentActive?.takeIf { it.id == selected.id }
                    ?: selected
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

        // Filtered & Sorted Albums
        filteredAlbums = combine(
            albums,
            _searchQuery,
            _sortOption
        ) { allAlbums, query, sort ->
            val filtered = if (query.isBlank()) {
                allAlbums
            } else {
                allAlbums.filter { album ->
                    album.name.contains(query, ignoreCase = true) ||
                            album.artist.contains(query, ignoreCase = true) ||
                            (album.year > 0 && album.year.toString().contains(query)) ||
                            album.tracks.any { it.title.contains(query, ignoreCase = true) }
                }
            }

            val comparator: Comparator<Album> = when (sort) {
                AlbumSortOption.ARTIST -> compareBy<Album> { it.artist.lowercase() }.thenBy { it.name.lowercase() }
                AlbumSortOption.YEAR -> compareByDescending<Album> { it.year }.thenBy { it.name.lowercase() }
                AlbumSortOption.DATE_ADDED -> compareByDescending<Album> { it.dateAdded }
                AlbumSortOption.TITLE -> compareBy<Album> { it.name.lowercase() }
                AlbumSortOption.TRACK_COUNT -> compareByDescending<Album> { it.trackCount }.thenBy { it.name.lowercase() }
            }

            filtered.sortedWith(
                compareByDescending<Album> { it.isPinned }.then(comparator)
            )
        }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

        pinnedAlbums = albums.map { list ->
            list.filter { it.isPinned }
        }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

        continueListeningAlbums = combine(
            albums,
            albumProgressMap
        ) { allAlbums, progressMap ->
            allAlbums
                .filter { album ->
                    val progress = progressMap[album.id]
                    progress != null && progress.hasProgress && !progress.isCompleted
                }
                .sortedByDescending { album ->
                    progressMap[album.id]?.lastListenedTimestamp ?: 0L
                }
                .take(8)
        }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

        recentlyAddedAlbums = albums.map { list ->
            list.sortedByDescending { it.dateAdded }.take(10)
        }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

        totalAlbumsCount = albums.map { it.size }
            .stateIn(viewModelScope, SharingStarted.Lazily, 0)

        totalTracksCount = allVisibleTracks.map { it.size }
            .stateIn(viewModelScope, SharingStarted.Lazily, 0)

        totalLibraryDurationFormatted = allVisibleTracks.map { tracks ->
            val totalSecs = (tracks.sumOf { it.durationMs } / 1000).coerceAtLeast(0)
            val hours = totalSecs / 3600
            val mins = (totalSecs % 3600) / 60
            if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
        }.stateIn(viewModelScope, SharingStarted.Lazily, "0m")

        allArtists = albums.map { list ->
            list.map { it.artist }
                .filter { it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true) }
                .distinct()
                .sortedWith(String.CASE_INSENSITIVE_ORDER)
        }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

        // Restore persisted smooth crossfade setting
        audioEngine.setCrossfadeSeconds(prefs.getInt("crossfade_seconds", 2))

        // Reactive Listening Stats & Most Played summary
        listeningStats = combine(
            allVisibleTracks,
            repository.allPlaybackStats
        ) { visibleTracks, statsList ->
            val trackMap = visibleTracks.associateBy { it.id }
            val resolved = statsList.mapNotNull { entity ->
                val track = trackMap[entity.trackId] ?: return@mapNotNull null
                if (entity.playCount <= 0 && entity.totalListeningDurationMs <= 0L) return@mapNotNull null
                TrackPlayStat(
                    track = track,
                    playCount = entity.playCount,
                    totalListeningMs = entity.totalListeningDurationMs,
                    lastPlayedTimestamp = entity.lastPlayedTimestamp
                )
            }
            val topTracks = resolved
                .filter { it.playCount > 0 || it.totalListeningMs >= 5000L }
                .sortedWith(
                    compareByDescending<TrackPlayStat> { it.playCount }
                        .thenByDescending { it.totalListeningMs }
                        .thenByDescending { it.lastPlayedTimestamp }
                )
            val recentlyPlayed = resolved
                .filter { it.lastPlayedTimestamp > 0L }
                .sortedByDescending { it.lastPlayedTimestamp }
            val topArtists = resolved
                .groupBy { it.track.artist.ifBlank { "Unknown Artist" } }
                .map { (artistName, items) ->
                    val leadTrack = items.maxByOrNull { it.playCount * 60_000L + it.totalListeningMs }?.track
                    ArtistListeningStat(
                        artist = artistName,
                        playCount = items.sumOf { it.playCount },
                        totalListeningMs = items.sumOf { it.totalListeningMs },
                        sampleTrack = leadTrack
                    )
                }
                .filter { it.playCount > 0 || it.totalListeningMs >= 5000L }
                .sortedWith(
                    compareByDescending<ArtistListeningStat> { it.playCount }
                        .thenByDescending { it.totalListeningMs }
                )

            ListeningStatsSummary(
                totalPlays = statsList.sumOf { it.playCount },
                totalListeningMs = statsList.sumOf { it.totalListeningDurationMs },
                uniqueTracksPlayed = resolved.size,
                topTracks = topTracks,
                topArtists = topArtists,
                recentlyPlayed = recentlyPlayed
            )
        }.stateIn(viewModelScope, SharingStarted.Lazily, ListeningStatsSummary())

        // Smart Mixes derived from listening stats & library traits
        smartMixes = combine(
            allVisibleTracks,
            favoriteTracks,
            listeningStats
        ) { visibleTracks, favorites, stats ->
            if (visibleTracks.isEmpty()) return@combine emptyList()
            val mixes = mutableListOf<SmartMix>()

            val mostPlayedTracks = stats.topTracks.map { it.track }.take(25)
            if (mostPlayedTracks.isNotEmpty()) {
                mixes.add(
                    SmartMix(
                        id = "smart_most_played",
                        title = "Most Played",
                        subtitle = "${stats.totalPlays} total plays • On repeat",
                        badge = "TOP MIX",
                        tracks = mostPlayedTracks,
                        primaryColor = Color(0xFFF97316),
                        secondaryColor = Color(0xFFEC4899)
                    )
                )
            }

            val recentTracks = stats.recentlyPlayed.map { it.track }.take(25)
            if (recentTracks.isNotEmpty()) {
                mixes.add(
                    SmartMix(
                        id = "smart_recently_played",
                        title = "Recently Played",
                        subtitle = "${recentTracks.size} tracks from recent sessions",
                        badge = "HISTORY",
                        tracks = recentTracks,
                        primaryColor = Color(0xFF06B6D4),
                        secondaryColor = Color(0xFF6366F1)
                    )
                )
            }

            val hiResTracks = visibleTracks.filter { it.isHiRes }
            if (hiResTracks.isNotEmpty()) {
                mixes.add(
                    SmartMix(
                        id = "smart_hires_gems",
                        title = "Hi-Res Showcase",
                        subtitle = "${hiResTracks.size} lossless & studio tracks",
                        badge = "LOSSLESS",
                        tracks = hiResTracks.take(30),
                        primaryColor = Color(0xFF38BDF8),
                        secondaryColor = Color(0xFFA855F7)
                    )
                )
            }

            val playedIds = stats.topTracks.map { it.track.id }.toSet()
            val forgotten = visibleTracks.filter { it.id !in playedIds }.ifEmpty { visibleTracks }
            if (forgotten.isNotEmpty()) {
                mixes.add(
                    SmartMix(
                        id = "smart_rediscover",
                        title = "Rediscover Mix",
                        subtitle = "${forgotten.size} fresh picks from your library",
                        badge = "DISCOVER",
                        tracks = forgotten.take(30),
                        primaryColor = Color(0xFF10B981),
                        secondaryColor = Color(0xFF06B6D4)
                    )
                )
            }

            if (favorites.isNotEmpty() && mixes.size < 4) {
                mixes.add(
                    SmartMix(
                        id = "smart_favorites",
                        title = "Liked Mix",
                        subtitle = "${favorites.size} favorite songs",
                        badge = "LIKED",
                        tracks = favorites,
                        primaryColor = Color(0xFFF43F5E),
                        secondaryColor = Color(0xFFA855F7)
                    )
                )
            }

            mixes
        }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

        // Listen for full album completion to persist 100% progress & notify UI
        audioEngine.setOnAlbumCompletedListener { completedAlbum ->
            if (completedAlbum.tracks.isNotEmpty() && !completedAlbum.id.startsWith("playlist_") && !completedAlbum.id.startsWith("favorites_")) {
                val progress = AlbumListeningProgress(
                    albumId = completedAlbum.id,
                    lastTrackId = completedAlbum.tracks.last().id,
                    lastTrackIndex = completedAlbum.tracks.size - 1,
                    lastPositionMs = completedAlbum.tracks.last().durationMs,
                    listenedDurationMs = completedAlbum.totalDurationMs,
                    totalDurationMs = completedAlbum.totalDurationMs,
                    progressPercent = 1.0f,
                    completedTracksCount = completedAlbum.tracks.size,
                    lastListenedTimestamp = System.currentTimeMillis()
                )
                viewModelScope.launch {
                    repository.saveAlbumProgress(progress)
                }
            }
            showToast("Playback finished", ToastIconType.SUCCESS)
        }

        // Continuous Album Progress & Listening Stats Tracker
        viewModelScope.launch {
            var trackedTrackId: Long? = null
            var accumulatedSessionMs = 0L
            var pendingDbDeltaMs = 0L
            var playCountedForTrack = false

            while (true) {
                delay(1500)
                try {
                    val album = activeAlbum.value
                    val track = audioEngine.currentTrack.value
                    val isPlaying = audioEngine.isPlaying.value
                    val pos = audioEngine.currentPositionMs.value

                    // Reset per-song session counters on track change
                    if (track?.id != trackedTrackId) {
                        val prevId = trackedTrackId
                        if (prevId != null && pendingDbDeltaMs > 0L) {
                            repository.recordTrackListening(prevId, pendingDbDeltaMs, completedOrOver30s = false)
                        }
                        trackedTrackId = track?.id
                        accumulatedSessionMs = 0L
                        pendingDbDeltaMs = 0L
                        playCountedForTrack = false
                    }

                    // Record active listening duration & count play once >= 10s heard
                    if (track != null && isPlaying) {
                        accumulatedSessionMs += 1500L
                        pendingDbDeltaMs += 1500L
                        val minPlayThresholdMs = (track.durationMs / 3L).coerceIn(4_000L, 10_000L)
                        val shouldCountPlay = !playCountedForTrack && accumulatedSessionMs >= minPlayThresholdMs
                        if (shouldCountPlay || pendingDbDeltaMs >= 4500L) {
                            if (shouldCountPlay) playCountedForTrack = true
                            val deltaToSave = pendingDbDeltaMs
                            pendingDbDeltaMs = 0L
                            repository.recordTrackListening(
                                trackId = track.id,
                                durationMs = deltaToSave,
                                completedOrOver30s = shouldCountPlay
                            )
                        }
                    }

                    val isTrackableAlbum = album != null &&
                            !album.id.startsWith("artist_") &&
                            !album.id.startsWith("playlist_") &&
                            !album.id.startsWith("favorites_") &&
                            !album.id.startsWith("queue_") &&
                            !album.id.startsWith("smart_") &&
                            !album.id.startsWith("home_")
                    if (isTrackableAlbum && track != null && isPlaying && album!!.tracks.isNotEmpty()) {
                        val trackIdx = album.tracks.indexOfFirst { it.id == track.id }.let {
                            if (it >= 0) it else activeTrackIndex.value
                        }.coerceIn(0, album.tracks.size - 1)

                        var listenedMs = 0L
                        for (i in 0 until trackIdx) {
                            listenedMs += album.tracks[i].durationMs
                        }
                        listenedMs += pos
                        val totalAlbumDur = album.totalDurationMs.coerceAtLeast(1L)
                        val percent = (listenedMs.toFloat() / totalAlbumDur).coerceIn(0f, 1f)

                        val progress = AlbumListeningProgress(
                            albumId = album.id,
                            lastTrackId = track.id,
                            lastTrackIndex = trackIdx,
                            lastPositionMs = pos,
                            listenedDurationMs = listenedMs,
                            totalDurationMs = totalAlbumDur,
                            progressPercent = percent,
                            completedTracksCount = trackIdx,
                            lastListenedTimestamp = System.currentTimeMillis()
                        )
                        repository.saveAlbumProgress(progress)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        // Load saved equalizer preset (preserving saved playbackSpeed & migrating old noisy defaults)
        viewModelScope.launch {
            repository.savedEqualizer.collect { saved ->
                if (saved != null) {
                    val savedSpeed = prefs.getFloat("playback_speed", 1.0f)
                    val migratedDefault = !prefs.getBoolean("audio_fx_clean_defaults_v1", false) &&
                            saved.presetName == "Audiophile Flat" &&
                            saved.bandLevels.all { kotlin.math.abs(it) < 0.05f } &&
                            saved.bassBoost <= 0.2f &&
                            saved.virtualizer <= 0.2f

                    val merged = if (migratedDefault) {
                        prefs.edit().putBoolean("audio_fx_clean_defaults_v1", true).apply()
                        val clean = EqualizerSettings(
                            isEnabled = false,
                            presetName = "Audiophile Flat",
                            bandLevels = listOf(0f, 0f, 0f, 0f, 0f),
                            bassBoost = 0f,
                            virtualizer = 0f,
                            playbackSpeed = savedSpeed
                        )
                        repository.saveEqualizerSettings(clean)
                        clean
                    } else {
                        prefs.edit().putBoolean("audio_fx_clean_defaults_v1", true).apply()
                        saved.copy(playbackSpeed = savedSpeed)
                    }
                    _equalizerSettings.value = merged
                    audioEngine.applyEqualizerSettings(merged)
                } else {
                    prefs.edit().putBoolean("audio_fx_clean_defaults_v1", true).apply()
                }
            }
        }
    }

    // --- Navigation & Visual Theme Preferences ---

    fun selectTab(tab: LibraryTab) {
        _selectedTab.value = tab
    }

    fun setThemeStyle(style: AppThemeStyle) {
        _themeStyle.value = style
        prefs.edit().putString("app_theme_style", style.name).apply()
        showToast("Theme: ${style.displayName}", ToastIconType.SETTINGS)
    }

    fun toggleVisualizer() {
        val next = !_showVisualizer.value
        _showVisualizer.value = next
        prefs.edit().putBoolean("show_visualizer", next).apply()
        showToast(
            if (next) "Live Visualizer Enabled" else "Live Visualizer Hidden",
            ToastIconType.SETTINGS
        )
    }

    fun setCrossfadeSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(0, 8)
        prefs.edit().putInt("crossfade_seconds", clamped).apply()
        audioEngine.setCrossfadeSeconds(clamped)
        showToast(
            if (clamped == 0) "Crossfade Disabled" else "Smooth Crossfade: ${clamped}s",
            ToastIconType.SETTINGS
        )
    }

    // --- Core Album & TrackList Playback Engine ---

    fun playAlbum(album: Album, startTrackIndex: Int = 0, startPositionMs: Long = 0L) {
        if (album.tracks.isEmpty()) return
        audioEngine.playAlbum(album, startTrackIndex, startPositionMs)
    }

    fun playTrackList(
        id: String,
        title: String,
        artistSubtitle: String,
        tracks: List<AudioTrack>,
        startIndex: Int = 0,
        shuffle: Boolean = false
    ) {
        if (tracks.isEmpty()) return
        val effectiveTracks = if (shuffle) tracks.shuffled() else tracks
        val boundedIdx = if (shuffle) 0 else startIndex.coerceIn(0, effectiveTracks.lastIndex)
        val collectionAlbum = Album(
            id = id,
            name = title,
            artist = artistSubtitle,
            year = effectiveTracks.maxOfOrNull { it.year } ?: 0,
            albumArtUri = effectiveTracks.getOrNull(boundedIdx)?.albumArtUri
                ?: effectiveTracks.firstNotNullOfOrNull { it.albumArtUri },
            tracks = effectiveTracks
        )
        playAlbum(collectionAlbum, boundedIdx, 0L)
    }

    fun resumeAlbum(album: Album) {
        if (album.tracks.isEmpty()) return
        val progress = albumProgressMap.value[album.id]
        if (progress != null && progress.hasProgress && !progress.isCompleted) {
            val targetTrackIndex = if (progress.lastTrackIndex in album.tracks.indices) {
                progress.lastTrackIndex
            } else {
                val idx = album.tracks.indexOfFirst { it.id == progress.lastTrackId }
                if (idx >= 0) idx else 0
            }
            val trackDuration = album.tracks[targetTrackIndex].durationMs.coerceAtLeast(1L)
            val targetPosition = progress.lastPositionMs.coerceIn(0L, trackDuration)
            playAlbum(album, targetTrackIndex, targetPosition)
            showToast(
                "Resumed '${album.name}' • Track ${targetTrackIndex + 1} (${progress.progressPercentageInt}%)",
                ToastIconType.PLAY
            )
        } else {
            playAlbum(album, 0, 0L)
        }
    }

    fun restartAlbum(album: Album) {
        viewModelScope.launch {
            repository.clearAlbumProgress(album.id)
        }
        playAlbum(album, 0, 0L)
        showToast("Restarting '${album.name}'", ToastIconType.INFO)
    }

    fun clearAlbumProgress(albumId: String) {
        viewModelScope.launch {
            repository.clearAlbumProgress(albumId)
            showToast("Album progress reset", ToastIconType.SUCCESS)
        }
    }

    fun openActiveAlbumNowPlaying() {
        val target = activeAlbum.value
            ?: audioEngine.currentTrack.value?.let { track ->
                albums.value.firstOrNull { it.tracks.any { t -> t.id == track.id } }
            }
            ?: filteredAlbums.value.firstOrNull()
        if (target != null) {
            _selectedArtistForProfile.value = null
            _selectedAlbumFallback.value = target
        }
    }

    fun skipToNextTrack() {
        val skipped = audioEngine.skipToNextTrack()
        if (!skipped) {
            showToast("End of queue reached", ToastIconType.INFO)
        }
    }

    fun skipToPreviousTrack() {
        audioEngine.skipToPreviousTrack()
    }

    fun togglePlayPause() {
        if (audioEngine.currentTrack.value == null) {
            val firstAlbum = albums.value.firstOrNull()
            if (firstAlbum != null && firstAlbum.tracks.isNotEmpty()) {
                playAlbum(firstAlbum, 0)
                return
            }
        }
        audioEngine.togglePlayPause()
    }

    fun seekToFraction(fraction: Float) {
        val dur = audioEngine.durationMs.value
        if (dur > 0) {
            val targetMs = (fraction * dur).toLong().coerceIn(0L, dur)
            audioEngine.seekTo(targetMs)
        }
    }

    fun seekToMs(targetMs: Long) {
        audioEngine.seekTo(targetMs)
    }

    fun seekRelative(deltaSeconds: Int) {
        audioEngine.seekRelative(deltaSeconds)
    }

    fun setVolume(volume: Float) {
        audioEngine.setVolume(volume)
    }

    // --- Interactive Queue ---

    fun playNext(track: AudioTrack) {
        audioEngine.playNext(track)
        showToast("Playing next: ${track.title}", ToastIconType.QUEUE)
    }

    fun addToQueue(track: AudioTrack) {
        audioEngine.addToQueue(track)
        showToast("Added to queue: ${track.title}", ToastIconType.QUEUE)
    }

    fun playTrackAt(index: Int) {
        audioEngine.playTrackAt(index)
    }

    fun removeFromQueue(index: Int) {
        audioEngine.removeFromQueue(index)
        showToast("Removed from queue", ToastIconType.QUEUE)
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        audioEngine.moveQueueItem(fromIndex, toIndex)
    }

    fun shuffleUpcomingQueue() {
        audioEngine.shuffleUpcomingQueue()
        showToast("Shuffled upcoming tracks", ToastIconType.MODE)
    }

    fun clearUpcomingQueue() {
        audioEngine.clearUpcomingQueue()
        showToast("Cleared upcoming queue", ToastIconType.QUEUE)
    }

    fun setPlayInOrder() {
        audioEngine.setPlayMode(PlayMode.SEQUENCE)
        showToast("Play in Order", ToastIconType.MODE)
    }

    fun togglePlayMode() {
        val next = when (playMode.value) {
            PlayMode.SEQUENCE -> PlayMode.REPEAT_ALL
            PlayMode.REPEAT_ALL -> PlayMode.REPEAT_ONE
            PlayMode.REPEAT_ONE -> PlayMode.SEQUENCE
            PlayMode.SHUFFLE -> PlayMode.SEQUENCE
        }
        audioEngine.setPlayMode(next)
        val msg = when (next) {
            PlayMode.SEQUENCE -> "Album Sequence (Stop at end)"
            PlayMode.REPEAT_ALL -> "Repeat Queue"
            PlayMode.REPEAT_ONE -> "Repeat Track"
            PlayMode.SHUFFLE -> "Album Sequence"
        }
        showToast(msg, ToastIconType.MODE)
    }

    fun toggleArtworkDisplayMode() {
        val newMode = !_isArtworkVinylMode.value
        _isArtworkVinylMode.value = newMode
        prefs.edit().putBoolean("is_vinyl_mode", newMode).apply()
        showToast(
            if (newMode) "Vinyl Record View Enabled" else "Glossy Sleeve View Enabled",
            ToastIconType.INFO
        )
    }

    fun togglePinAlbum(albumId: String) {
        viewModelScope.launch {
            if (pinnedAlbumIds.value.contains(albumId)) {
                repository.unpinAlbum(albumId)
                showToast("Album Unpinned", ToastIconType.INFO)
            } else {
                repository.pinAlbum(albumId)
                showToast("Album Pinned to Top", ToastIconType.SUCCESS)
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOption(option: AlbumSortOption) {
        _sortOption.value = option
        prefs.edit().putString("album_sort_option", option.name).apply()
        showToast("Sorted by: ${option.displayName}", ToastIconType.INFO)
    }

    fun selectAlbumForDetail(album: Album?) {
        _selectedAlbumFallback.value = album
    }

    // --- Playlists ---

    fun getTracksForPlaylist(playlistId: Long): Flow<List<AudioTrack>> {
        return combine(
            repository.getTracksForPlaylist(playlistId),
            hiddenFolders,
            hiddenTracks
        ) { tracks, foldersToHide, tracksToHide ->
            tracks.filter { track ->
                !tracksToHide.contains(track.id) &&
                        foldersToHide.none { hiddenFolder ->
                            track.folderPath.equals(hiddenFolder, ignoreCase = true) ||
                                    track.folderPath.startsWith("$hiddenFolder/", ignoreCase = true)
                        }
            }
        }
    }

    fun createPlaylist(name: String, initialTrack: AudioTrack? = null) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val playlistId = repository.createPlaylist(trimmed)
            if (initialTrack != null) {
                repository.addTrackToPlaylist(playlistId, initialTrack.id)
                showToast("Created '$trimmed' & added track", ToastIconType.PLAYLIST)
            } else {
                showToast("Playlist '$trimmed' created", ToastIconType.PLAYLIST)
            }
        }
    }

    fun deletePlaylist(playlist: PlaylistEntity) {
        viewModelScope.launch {
            repository.deletePlaylist(playlist)
            showToast("Deleted playlist '${playlist.name}'", ToastIconType.DELETE)
        }
    }

    fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, trackId)
            val name = playlists.value.firstOrNull { it.id == playlistId }?.name ?: "Playlist"
            showToast("Added to '$name'", ToastIconType.PLAYLIST)
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
            showToast("Removed from playlist", ToastIconType.PLAYLIST)
        }
    }

    // --- Lyrics ---

    private suspend fun loadLocalLrcOrBuiltIn(track: AudioTrack): SongLyrics? = withContext(Dispatchers.IO) {
        try {
            val candidateDirs = buildList {
                if (track.folderPath.isNotBlank()) {
                    val directDir = File(track.folderPath)
                    if (directDir.exists() && directDir.isDirectory) add(directDir)
                    val extRoot = Environment.getExternalStorageDirectory()
                    if (extRoot != null) {
                        val relDir = File(extRoot, track.folderPath.trimStart('/'))
                        if (relDir.exists() && relDir.isDirectory) add(relDir)
                    }
                }
            }
            val baseTitle = track.title.trim()
            val sanitizedTitle = baseTitle.replace(Regex("""[\\/:*?"<>|]"""), "_")
            val fileNames = listOf(
                "$baseTitle.lrc",
                "$sanitizedTitle.lrc",
                "${track.artist.trim()} - $baseTitle.lrc"
            ).distinct()

            for (dir in candidateDirs) {
                for (name in fileNames) {
                    val lrcFile = File(dir, name)
                    if (lrcFile.exists() && lrcFile.canRead() && lrcFile.length() in 1..512_000) {
                        val content = lrcFile.readText()
                        val parsed = LyricsParser.parse(content)
                        if (parsed.isNotEmpty()) {
                            return@withContext SongLyrics(
                                trackId = track.id,
                                rawText = content,
                                lines = parsed,
                                isSynced = parsed.any { it.timestampMs >= 0L }
                            )
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }
        LyricsParser.getBuiltInLyrics(track)
    }

    fun saveLyrics(trackId: Long, rawText: String) {
        viewModelScope.launch {
            val trimmed = rawText.trim()
            if (trimmed.isEmpty()) {
                repository.deleteLyrics(trackId)
                showToast("Lyrics cleared", ToastIconType.INFO)
                return@launch
            }
            val lines = LyricsParser.parse(trimmed)
            val isSynced = lines.any { it.timestampMs >= 0L }
            repository.saveLyrics(trackId, trimmed, isSynced)
            showToast(
                if (isSynced) "Synchronized lyrics saved" else "Lyrics saved",
                ToastIconType.SUCCESS
            )
        }
    }

    // --- Folder Manager & Voice Note Exclusion ---

    fun toggleHideFolder(folderPath: String, hide: Boolean) {
        viewModelScope.launch {
            if (hide) {
                repository.hideFolder(folderPath)
                val shortName = folderPath.trimEnd('/').substringAfterLast('/').ifBlank { folderPath }
                showToast("Excluded folder: $shortName", ToastIconType.FOLDER)
            } else {
                repository.unhideFolder(folderPath)
                val shortName = folderPath.trimEnd('/').substringAfterLast('/').ifBlank { folderPath }
                showToast("Restored folder: $shortName", ToastIconType.FOLDER)
            }
        }
    }

    fun excludeVoiceNoteFolders() {
        viewModelScope.launch {
            val foldersToExclude = allFolders.value.filter {
                !it.isHidden && isLikelyVoiceNoteFolder(it.path)
            }
            if (foldersToExclude.isEmpty()) {
                showToast("No active voice-note folders detected", ToastIconType.INFO)
                return@launch
            }
            for (folder in foldersToExclude) {
                repository.hideFolder(folder.path)
            }
            showToast(
                "Excluded ${foldersToExclude.size} voice-note folder${if (foldersToExclude.size == 1) "" else "s"}",
                ToastIconType.SUCCESS
            )
        }
    }

    fun unhideAllFolders() {
        viewModelScope.launch {
            repository.unhideAllFolders()
            showToast("All folders restored", ToastIconType.FOLDER)
        }
    }

    fun unhideTrack(trackId: Long) {
        viewModelScope.launch {
            repository.unhideTrack(trackId)
            showToast("Track restored", ToastIconType.SUCCESS)
        }
    }

    fun unhideAllTracks() {
        viewModelScope.launch {
            repository.unhideAllTracks()
            showToast("All hidden tracks restored", ToastIconType.SUCCESS)
        }
    }

    // --- Equalizer ---

    fun updateEqualizerSettings(settings: EqualizerSettings) {
        _equalizerSettings.value = settings
        prefs.edit().putFloat("playback_speed", settings.playbackSpeed).apply()
        audioEngine.applyEqualizerSettings(settings)
        viewModelScope.launch {
            repository.saveEqualizerSettings(settings)
        }
    }

    // --- Sleep Timer ---

    fun setSleepTimer(minutes: Int) {
        audioEngine.startSleepTimer(minutes)
        if (minutes > 0) {
            showToast("Sleep timer set for $minutes min", ToastIconType.TIMER)
        } else {
            showToast("Sleep timer cancelled", ToastIconType.TIMER)
        }
    }

    fun setStopAfterCurrentTrack(enabled: Boolean) {
        audioEngine.setStopAfterCurrentTrack(enabled)
        if (enabled) {
            showToast("Playback will stop after current track", ToastIconType.TIMER)
        } else {
            showToast("Sleep timer cancelled", ToastIconType.TIMER)
        }
    }

    fun cancelSleepTimer() {
        audioEngine.cancelSleepTimer()
        showToast("Sleep timer turned off", ToastIconType.TIMER)
    }

    // --- Scanning & File Management ---

    private fun hasAudioReadPermission(): Boolean {
        val app = getApplication<Application>()
        val audioPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(app, audioPerm) == PackageManager.PERMISSION_GRANTED
    }

    fun scanDeviceAudio(silent: Boolean = false) {
        if (_isScanning.value) return
        if (!hasAudioReadPermission()) return
        val now = System.currentTimeMillis()
        if (silent && (now - lastSilentSyncTimestampMs) < 4_000L) return

        viewModelScope.launch {
            _isScanning.value = true
            try {
                val app = getApplication<Application>()
                val scanResult = AudioScanner.scanDeviceAudioWithStatus(app)
                if (!scanResult.succeeded) {
                    if (!silent) {
                        showToast("Could not read device audio library", ToastIconType.ERROR)
                    }
                    return@launch
                }

                lastSilentSyncTimestampMs = System.currentTimeMillis()

                // Reconcile freshly scanned MediaStore tracks with Room cache:
                // 1) Prune deleted MediaStore & SAF tracks
                // 2) Deduplicate MediaStore + SAF tracks
                // 3) Preserve user's Favorite hearts across rescans & ID changes
                val syncOutcome = withContext(Dispatchers.IO) {
                    val existingTracks = repository.getAllTracksDirect()
                    val favoriteIds = existingTracks.filter { it.isFavorite }.map { it.id }.toSet()
                    val favoriteFingerprints = existingTracks
                        .filter { it.isFavorite }
                        .map { AudioScanner.trackFingerprint(it) }
                        .toSet()

                    // Keep only SAF-imported tracks (negative IDs) whose file still exists
                    val validSafTracks = existingTracks.filter { track ->
                        track.id < 0L && AudioScanner.isTrackStillAccessible(app, track.uriString)
                    }

                    // Merge MediaStore tracks first so they win over SAF duplicates
                    val merged = AudioScanner.deduplicateTracks(scanResult.tracks + validSafTracks)
                        .map { track ->
                            val isFav = track.isFavorite ||
                                    track.id in favoriteIds ||
                                    AudioScanner.trackFingerprint(track) in favoriteFingerprints
                            if (isFav != track.isFavorite) track.copy(isFavorite = isFav) else track
                        }

                    val finalIds = merged.map { it.id }.toSet()
                    val staleIds = existingTracks.map { it.id }.filterNot { it in finalIds }

                    repository.syncTracks(tracksToUpsert = merged, trackIdsToDelete = staleIds)
                    Pair(merged.size, staleIds.toSet())
                }

                val (finalCount, removedIds) = syncOutcome
                if (removedIds.isNotEmpty()) {
                    audioEngine.removeTracksFromActivePlaylist(removedIds)
                }

                if (!silent) {
                    when {
                        finalCount == 0 -> showToast("No local audio files found", ToastIconType.INFO)
                        removedIds.isNotEmpty() -> showToast(
                            "Library synced: $finalCount tracks (${removedIds.size} cleaned)",
                            ToastIconType.SUCCESS
                        )
                        else -> showToast("Scanned $finalCount audio tracks", ToastIconType.SUCCESS)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                if (!silent) {
                    showToast("Scan error: ${e.localizedMessage}", ToastIconType.ERROR)
                }
            } finally {
                _isScanning.value = false
            }
        }
    }

    private suspend fun mergeImportedTracksWithoutDuplicates(imported: List<AudioTrack>): Int = withContext(Dispatchers.IO) {
        if (imported.isEmpty()) return@withContext 0
        val existing = repository.getAllTracksDirect()
        val existingUris = existing.map { it.uriString }.toSet()
        val existingFingerprints = existing.map { AudioScanner.trackFingerprint(it) }.toSet()

        val genuinelyNew = AudioScanner.deduplicateTracks(imported).filter { track ->
            val fp = AudioScanner.trackFingerprint(track)
            track.uriString !in existingUris && fp !in existingFingerprints
        }

        if (genuinelyNew.isNotEmpty()) {
            repository.insertTracks(genuinelyNew)
        }
        genuinelyNew.size
    }

    fun scanFolderUri(treeUri: Uri) {
        viewModelScope.launch {
            _isScanning.value = true
            try {
                val scanned = AudioScanner.scanFolderUri(getApplication(), treeUri)
                if (scanned.isNotEmpty()) {
                    val addedCount = mergeImportedTracksWithoutDuplicates(scanned)
                    if (addedCount > 0) {
                        showToast("Imported $addedCount new tracks from folder", ToastIconType.SUCCESS)
                    } else {
                        showToast("All tracks in folder are already in library", ToastIconType.INFO)
                    }
                } else {
                    showToast("No audio files found in selected folder", ToastIconType.INFO)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                showToast("Folder scan failed", ToastIconType.ERROR)
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun scanSingleUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isScanning.value = true
            try {
                val scanned = AudioScanner.scanSingleUris(getApplication(), uris)
                if (scanned.isNotEmpty()) {
                    val addedCount = mergeImportedTracksWithoutDuplicates(scanned)
                    if (addedCount > 0) {
                        showToast("Imported $addedCount new audio files", ToastIconType.SUCCESS)
                    } else {
                        showToast("Selected files are already in library", ToastIconType.INFO)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                showToast("Audio import failed", ToastIconType.ERROR)
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun toggleFavoriteTrack(track: AudioTrack) {
        viewModelScope.launch {
            val nextFav = !track.isFavorite
            repository.setFavorite(track.id, nextFav)
            showToast(
                if (nextFav) "Added '${track.title}' to Favorites" else "Removed from Favorites",
                ToastIconType.FAVORITE
            )
        }
    }

    fun hideTrack(track: AudioTrack) {
        viewModelScope.launch {
            repository.hideTrack(track.id)
            audioEngine.removeTrackFromActivePlaylist(track.id)
            showToast("Track hidden: ${track.title}", ToastIconType.HIDE)
        }
    }

    fun deleteTrack(track: AudioTrack) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val deletedDirectly = AudioScanner.deleteTrackFromStorage(app, track)
            val stillExists = withContext(Dispatchers.IO) {
                AudioScanner.isTrackStillAccessible(app, track.uriString)
            }

            if (!deletedDirectly && stillExists) {
                val sender = AudioScanner.buildDeleteRequestIntentSender(app, listOf(track))
                if (sender != null) {
                    _pendingDeleteRequest.value = PendingDeleteRequest(
                        tracks = listOf(track),
                        albumIdToClose = null,
                        intentSender = sender,
                        displayLabel = track.title
                    )
                    return@launch
                }
            }

            repository.deleteTrack(track.id)
            audioEngine.removeTrackFromActivePlaylist(track.id)
            showToast("Track removed: ${track.title}", ToastIconType.DELETE)
        }
    }

    fun deleteAlbum(album: Album) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val remainingTracks = mutableListOf<AudioTrack>()
            val deletedNow = mutableListOf<AudioTrack>()

            for (track in album.tracks) {
                val deleted = AudioScanner.deleteTrackFromStorage(app, track)
                val stillExists = if (deleted) {
                    false
                } else {
                    withContext(Dispatchers.IO) {
                        AudioScanner.isTrackStillAccessible(app, track.uriString)
                    }
                }
                if (stillExists) {
                    remainingTracks.add(track)
                } else {
                    deletedNow.add(track)
                }
            }

            if (deletedNow.isNotEmpty()) {
                repository.deleteTracks(deletedNow)
                audioEngine.removeTracksFromActivePlaylist(deletedNow.map { it.id }.toSet())
            }

            if (remainingTracks.isNotEmpty()) {
                val sender = AudioScanner.buildDeleteRequestIntentSender(app, remainingTracks)
                if (sender != null) {
                    _pendingDeleteRequest.value = PendingDeleteRequest(
                        tracks = remainingTracks,
                        albumIdToClose = album.id,
                        intentSender = sender,
                        displayLabel = album.name
                    )
                    return@launch
                }
                // Fallback if OS couldn't create delete intent (e.g. non-MediaStore read-only URI)
                repository.deleteTracks(remainingTracks)
                audioEngine.removeTracksFromActivePlaylist(remainingTracks.map { it.id }.toSet())
            }

            if (activeAlbum.value?.id == album.id) {
                audioEngine.clearActiveAlbum()
            }
            if (_selectedAlbumFallback.value?.id == album.id) {
                _selectedAlbumFallback.value = null
            }
            showToast("Album removed: ${album.name}", ToastIconType.DELETE)
        }
    }

    fun onPendingDeleteResult(confirmed: Boolean) {
        val req = _pendingDeleteRequest.value ?: return
        _pendingDeleteRequest.value = null
        if (!confirmed) {
            showToast("Deletion cancelled", ToastIconType.INFO)
            return
        }
        viewModelScope.launch {
            repository.deleteTracks(req.tracks)
            audioEngine.removeTracksFromActivePlaylist(req.tracks.map { it.id }.toSet())
            if (req.albumIdToClose != null) {
                if (activeAlbum.value?.id == req.albumIdToClose) {
                    audioEngine.clearActiveAlbum()
                }
                if (_selectedAlbumFallback.value?.id == req.albumIdToClose) {
                    _selectedAlbumFallback.value = null
                }
            }
            showToast("Deleted: ${req.displayLabel}", ToastIconType.DELETE)
        }
    }

    fun hideAlbum(album: Album) {
        viewModelScope.launch {
            repository.hideAlbum(album.id, album.name, album.artist)
            if (activeAlbum.value?.id == album.id) {
                audioEngine.clearActiveAlbum()
            }
            if (_selectedAlbumFallback.value?.id == album.id) {
                _selectedAlbumFallback.value = null
            }
            showToast("Album hidden: ${album.name}", ToastIconType.HIDE)
        }
    }

    fun unhideAlbum(albumId: String) {
        viewModelScope.launch {
            repository.unhideAlbum(albumId)
            showToast("Album restored", ToastIconType.SUCCESS)
        }
    }

    fun unhideAllAlbums() {
        viewModelScope.launch {
            repository.unhideAllAlbums()
            showToast("All albums restored", ToastIconType.SUCCESS)
        }
    }

    fun selectArtistForProfile(artistName: String?) {
        _selectedArtistForProfile.value = artistName
    }

    fun getArtistProfile(
        artistName: String,
        allAlbums: List<Album> = albums.value,
        visibleTracks: List<AudioTrack> = allVisibleTracks.value
    ): ArtistProfile {
        val artistAlbums = allAlbums.filter {
            it.artist.equals(artistName, ignoreCase = true) ||
                    it.tracks.any { t -> t.artist.equals(artistName, ignoreCase = true) }
        }.sortedWith(
            compareByDescending<Album> { it.year }
                .thenBy { it.name }
        )

        val artistTracks = visibleTracks.filter {
            it.artist.equals(artistName, ignoreCase = true)
        }.sortedWith(
            compareBy<AudioTrack> { it.album }
                .thenBy { it.discNumber }
                .thenBy { if (it.trackNumber > 0) it.trackNumber else 9999 }
                .thenBy { it.title }
        )

        val totalDur = artistTracks.sumOf { it.durationMs }
        val isHiRes = artistTracks.any { it.isHiRes }
        val primaryCol = artistAlbums.firstOrNull()?.primaryColor
            ?: artistTracks.firstOrNull()?.ambientPrimaryColor
            ?: Color(0xFFF97316)
        val secondaryCol = artistAlbums.firstOrNull()?.secondaryColor
            ?: artistTracks.firstOrNull()?.ambientSecondaryColor
            ?: Color(0xFFA855F7)

        return ArtistProfile(
            name = artistName,
            albums = artistAlbums,
            tracks = artistTracks,
            totalDurationMs = totalDur,
            isHiRes = isHiRes,
            primaryColor = primaryCol,
            secondaryColor = secondaryCol
        )
    }

    fun playArtistDiscography(artistName: String, shuffle: Boolean = false) {
        val profile = getArtistProfile(artistName)
        if (profile.tracks.isEmpty()) return

        val tracksToPlay = if (shuffle) profile.tracks.shuffled() else profile.tracks
        val discographyAlbum = Album(
            id = "artist_${artistName}_${if (shuffle) "shuffle" else "all"}",
            name = if (shuffle) "$artistName • Mix" else "$artistName Discography",
            artist = artistName,
            year = profile.albums.maxOfOrNull { it.year } ?: 0,
            albumArtUri = profile.albums.firstNotNullOfOrNull { it.albumArtUri }
                ?: tracksToPlay.firstNotNullOfOrNull { it.albumArtUri },
            tracks = tracksToPlay
        )

        playAlbum(discographyAlbum, 0)
        showToast(
            message = if (shuffle) "Shuffling: $artistName" else "Playing: $artistName",
            iconType = ToastIconType.PLAY
        )
    }

    fun playArtistTrack(track: AudioTrack) {
        val album = albums.value.firstOrNull { it.tracks.any { t -> t.id == track.id } }
        if (album != null) {
            val idx = album.tracks.indexOfFirst { it.id == track.id }
            playAlbum(album, idx.coerceAtLeast(0))
        } else {
            val singleAlbum = Album(
                id = "${track.album}|${track.artist}",
                name = track.album,
                artist = track.artist,
                year = track.year,
                albumArtUri = track.albumArtUri,
                tracks = listOf(track)
            )
            playAlbum(singleAlbum, 0)
        }
    }

    fun showToast(message: String, iconType: ToastIconType = ToastIconType.INFO) {
        toastJob?.cancel()
        _currentToast.value = ToastNotification(message = message, iconType = iconType)
        toastJob = viewModelScope.launch {
            delay(2400)
            _currentToast.value = null
        }
    }

    fun dismissToast() {
        toastJob?.cancel()
        _currentToast.value = null
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.setOnAlbumCompletedListener(null)
    }
}
