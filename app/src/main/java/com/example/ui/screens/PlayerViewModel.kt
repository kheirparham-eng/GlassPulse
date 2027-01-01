package com.example.ui.screens

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.HiddenAlbumEntity
import com.example.data.local.PlayerRepository
import com.example.model.Album
import com.example.model.AlbumListeningProgress
import com.example.model.AlbumSortOption
import com.example.model.ArtistProfile
import com.example.model.AudioTrack
import com.example.model.EqualizerSettings
import com.example.model.PlayMode
import com.example.model.ToastIconType
import com.example.model.ToastNotification
import com.example.player.AudioEngine
import com.example.scanner.AudioScanner
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: PlayerRepository
    val audioEngine: AudioEngine = AudioEngine.getInstance(application)
    private val prefs = application.getSharedPreferences("glasspulse_album_prefs", Context.MODE_PRIVATE)

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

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
    val sleepTimerRemainingSeconds: StateFlow<Int?> = audioEngine.sleepTimerRemainingSeconds
    val stopAfterCurrentTrack: StateFlow<Boolean> = audioEngine.stopAfterCurrentTrack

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
    val pinnedAlbumIds: StateFlow<Set<String>>

    // Equalizer
    private val _equalizerSettings = MutableStateFlow(
        EqualizerSettings(playbackSpeed = prefs.getFloat("playback_speed", 1.0f))
    )
    val equalizerSettings: StateFlow<EqualizerSettings> = _equalizerSettings.asStateFlow()

    // Grouped Albums list
    val albums: StateFlow<List<Album>>
    val filteredAlbums: StateFlow<List<Album>>
    val pinnedAlbums: StateFlow<List<Album>>

    // Stats
    val totalAlbumsCount: StateFlow<Int>
    val totalTracksCount: StateFlow<Int>
    val totalLibraryDurationFormatted: StateFlow<String>
    val allArtists: StateFlow<List<String>>

    // Album Listening Progress
    val albumProgressMap: StateFlow<Map<String, AlbumListeningProgress>>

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

        rawAllTracks = repository.allTracks.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            emptyList()
        )

        allVisibleTracks = combine(
            rawAllTracks,
            hiddenFolders,
            hiddenTracks
        ) { tracks, foldersToHide, tracksToHide ->
            tracks.filter { track ->
                !tracksToHide.contains(track.id) &&
                        foldersToHide.none { hiddenFolder ->
                            track.folderPath.startsWith(hiddenFolder, ignoreCase = true)
                        }
            }
        }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

        // Group tracks into Albums (excluding hidden albums)
        albums = combine(
            allVisibleTracks,
            pinnedAlbumIds,
            hiddenAlbumIds
        ) { visibleTracks, pinnedIds, hiddenIds ->
            val grouped = visibleTracks.groupBy { track ->
                val normAlbum = if (track.album.isBlank() || track.album.equals("<unknown>", ignoreCase = true)) {
                    "Unknown Album"
                } else track.album.trim()
                val normArtist = if (track.artist.isBlank() || track.artist.equals("<unknown>", ignoreCase = true)) {
                    "Unknown Artist"
                } else track.artist.trim()
                "$normAlbum|$normArtist"
            }.filterKeys { key -> !hiddenIds.contains(key) }

            grouped.map { (key, trackList) ->
                val first = trackList.first()
                val albumName = if (first.album.isBlank() || first.album.equals("<unknown>", ignoreCase = true)) {
                    "Unknown Album"
                } else first.album.trim()
                val albumArtist = trackList.map { it.artist }.distinct().let {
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
                val isPinned = pinnedIds.contains(key)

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

            // Pinned albums float to the top
            filtered.sortedWith(
                compareByDescending<Album> { it.isPinned }.then(comparator)
            )
        }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

        pinnedAlbums = albums.map { list ->
            list.filter { it.isPinned }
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

        // Listen for full album completion to persist 100% progress & notify UI
        audioEngine.setOnAlbumCompletedListener { completedAlbum ->
            if (completedAlbum.tracks.isNotEmpty()) {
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
            showToast("Album completed", ToastIconType.SUCCESS)
        }

        // Continuous Album Listening Progress Tracker
        viewModelScope.launch {
            while (true) {
                delay(1500)
                try {
                    val album = activeAlbum.value
                    val track = audioEngine.currentTrack.value
                    val isPlaying = audioEngine.isPlaying.value
                    val pos = audioEngine.currentPositionMs.value
                    if (album != null && track != null && isPlaying && album.tracks.isNotEmpty() && !album.id.startsWith("artist_")) {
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

        // Load saved equalizer preset (preserving saved playbackSpeed)
        viewModelScope.launch {
            repository.savedEqualizer.collect { saved ->
                if (saved != null) {
                    val savedSpeed = prefs.getFloat("playback_speed", 1.0f)
                    val merged = saved.copy(playbackSpeed = savedSpeed)
                    _equalizerSettings.value = merged
                    audioEngine.applyEqualizerSettings(merged)
                }
            }
        }
    }

    // --- Core Album Playback Engine ---

    fun playAlbum(album: Album, startTrackIndex: Int = 0, startPositionMs: Long = 0L) {
        if (album.tracks.isEmpty()) return
        audioEngine.playAlbum(album, startTrackIndex, startPositionMs)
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
            showToast("End of album reached", ToastIconType.INFO)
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

    fun seekRelative(deltaSeconds: Int) {
        audioEngine.seekRelative(deltaSeconds)
    }

    fun setVolume(volume: Float) {
        audioEngine.setVolume(volume)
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
            PlayMode.REPEAT_ALL -> "Repeat Album"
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

    fun scanDeviceAudio() {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            try {
                val scanned = AudioScanner.scanDeviceAudio(getApplication())
                if (scanned.isNotEmpty()) {
                    repository.insertTracks(scanned)
                    showToast("Scanned ${scanned.size} audio tracks", ToastIconType.SUCCESS)
                } else {
                    showToast("No local audio files found", ToastIconType.INFO)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                showToast("Scan error: ${e.localizedMessage}", ToastIconType.ERROR)
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun scanFolderUri(treeUri: Uri) {
        viewModelScope.launch {
            _isScanning.value = true
            try {
                val scanned = AudioScanner.scanFolderUri(getApplication(), treeUri)
                if (scanned.isNotEmpty()) {
                    repository.insertTracks(scanned)
                    showToast("Imported ${scanned.size} tracks from folder", ToastIconType.SUCCESS)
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
                    repository.insertTracks(scanned)
                    showToast("Imported ${scanned.size} audio files", ToastIconType.SUCCESS)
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
            AudioScanner.deleteTrackFromStorage(getApplication(), track)
            repository.deleteTrack(track.id)
            audioEngine.removeTrackFromActivePlaylist(track.id)
            showToast("Track removed: ${track.title}", ToastIconType.DELETE)
        }
    }

    fun deleteAlbum(album: Album) {
        viewModelScope.launch {
            for (track in album.tracks) {
                AudioScanner.deleteTrackFromStorage(getApplication(), track)
            }
            repository.deleteTracks(album.tracks)
            if (activeAlbum.value?.id == album.id) {
                audioEngine.clearActiveAlbum()
            }
            if (_selectedAlbumFallback.value?.id == album.id) {
                _selectedAlbumFallback.value = null
            }
            showToast("Album removed: ${album.name}", ToastIconType.DELETE)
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

    fun getArtistProfile(artistName: String, allAlbums: List<Album> = albums.value, visibleTracks: List<AudioTrack> = allVisibleTracks.value): ArtistProfile {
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
        // Detach UI callback to avoid leaking destroyed ViewModel while keeping AudioEngine playing in background
        audioEngine.setOnAlbumCompletedListener(null)
    }
}
