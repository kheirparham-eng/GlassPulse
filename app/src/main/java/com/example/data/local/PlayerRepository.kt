package com.example.data.local

import com.example.model.AlbumListeningProgress
import com.example.model.AudioTrack
import com.example.model.EqualizerSettings
import com.example.model.LyricsParser
import com.example.model.SongLyrics
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PlayerRepository(private val playerDao: PlayerDao) {

    val allTracks: Flow<List<AudioTrack>> = playerDao.getAllTracks().map { list ->
        list.map { it.toAudioTrack() }
    }

    val favoriteTracks: Flow<List<AudioTrack>> = playerDao.getFavoriteTracks().map { list ->
        list.map { it.toAudioTrack() }
    }

    val allPlaylists: Flow<List<PlaylistEntity>> = playerDao.getAllPlaylists()

    val hiddenFolders: Flow<List<String>> = playerDao.getHiddenFolders().map { list ->
        list.map { it.path }
    }

    val hiddenTracks: Flow<List<Long>> = playerDao.getHiddenTracks().map { list ->
        list.map { it.trackId }
    }

    val allLyricsTrackIds: Flow<Set<Long>> = playerDao.getAllLyricsTrackIds().map { list ->
        list.toSet()
    }

    val savedEqualizer: Flow<EqualizerSettings?> = playerDao.getSavedEqualizerPreset().map { entity ->
        entity?.let {
            EqualizerSettings(
                isEnabled = it.isEnabled,
                presetName = it.presetName,
                bandLevels = listOf(it.band0, it.band1, it.band2, it.band3, it.band4),
                bassBoost = it.bassBoost,
                virtualizer = it.virtualizer
            )
        }
    }

    fun getTracksForPlaylist(playlistId: Long): Flow<List<AudioTrack>> {
        return playerDao.getTracksForPlaylist(playlistId).map { list ->
            list.map { it.toAudioTrack() }
        }
    }

    suspend fun getAllTracksDirect(): List<AudioTrack> {
        return playerDao.getAllTracksDirect().map { it.toAudioTrack() }
    }

    suspend fun insertTracks(tracks: List<AudioTrack>) {
        playerDao.insertTracks(tracks.map { TrackEntity.fromAudioTrack(it) })
    }

    suspend fun syncTracks(tracksToUpsert: List<AudioTrack>, trackIdsToDelete: List<Long>) {
        playerDao.syncCachedTracks(
            tracksToUpsert = tracksToUpsert.map { TrackEntity.fromAudioTrack(it) },
            trackIdsToDelete = trackIdsToDelete
        )
    }

    suspend fun insertTrack(track: AudioTrack) {
        playerDao.insertTrack(TrackEntity.fromAudioTrack(track))
    }

    suspend fun deleteTrack(trackId: Long) {
        playerDao.deleteTrack(trackId)
        playerDao.deletePlaylistRefsByTrackIds(listOf(trackId))
    }

    suspend fun deleteTracks(tracks: List<AudioTrack>) {
        if (tracks.isEmpty()) return
        val ids = tracks.map { it.id }
        ids.chunked(500).forEach { chunk ->
            playerDao.deleteTracksByIds(chunk)
            playerDao.deletePlaylistRefsByTrackIds(chunk)
        }
    }

    suspend fun setFavorite(trackId: Long, isFavorite: Boolean) {
        playerDao.setFavorite(trackId, isFavorite)
    }

    suspend fun createPlaylist(name: String): Long {
        return playerDao.insertPlaylist(PlaylistEntity(name = name))
    }

    suspend fun deletePlaylist(playlist: PlaylistEntity) {
        playerDao.deletePlaylist(playlist)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
        playerDao.addTrackToPlaylist(PlaylistTrackCrossRef(playlistId = playlistId, trackId = trackId))
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        playerDao.removeTrackFromPlaylist(playlistId, trackId)
    }

    suspend fun hideFolder(path: String) {
        playerDao.hideFolder(HiddenFolderEntity(path = path))
    }

    suspend fun unhideFolder(path: String) {
        playerDao.unhideFolder(path)
    }

    suspend fun unhideAllFolders() {
        playerDao.unhideAllFolders()
    }

    suspend fun hideTrack(trackId: Long) {
        playerDao.hideTrack(HiddenTrackEntity(trackId = trackId))
    }

    suspend fun unhideTrack(trackId: Long) {
        playerDao.unhideTrack(trackId)
    }

    suspend fun unhideAllTracks() {
        playerDao.unhideAllTracks()
    }

    fun getLyricsForTrack(trackId: Long): Flow<SongLyrics?> {
        return playerDao.getLyricsForTrack(trackId).map { entity ->
            entity?.let {
                val lines = LyricsParser.parse(it.lyricsText)
                SongLyrics(
                    trackId = it.trackId,
                    rawText = it.lyricsText,
                    lines = lines,
                    isSynced = it.isSynced
                )
            }
        }
    }

    suspend fun saveLyrics(trackId: Long, lyricsText: String, isSynced: Boolean) {
        playerDao.saveLyrics(
            TrackLyricsEntity(
                trackId = trackId,
                lyricsText = lyricsText,
                isSynced = isSynced
            )
        )
    }

    suspend fun deleteLyrics(trackId: Long) {
        playerDao.deleteLyrics(trackId)
    }

    suspend fun saveEqualizerSettings(settings: EqualizerSettings) {
        val entity = EqualizerPresetEntity(
            presetName = settings.presetName,
            band0 = settings.bandLevels.getOrElse(0) { 0f },
            band1 = settings.bandLevels.getOrElse(1) { 0f },
            band2 = settings.bandLevels.getOrElse(2) { 0f },
            band3 = settings.bandLevels.getOrElse(3) { 0f },
            band4 = settings.bandLevels.getOrElse(4) { 0f },
            bassBoost = settings.bassBoost,
            virtualizer = settings.virtualizer,
            isEnabled = settings.isEnabled
        )
        playerDao.saveEqualizerPreset(entity)
    }

    suspend fun clearTracks() {
        playerDao.clearTracks()
    }

    // Playback Statistics
    val allPlaybackStats: Flow<List<TrackPlaybackStatsEntity>> = playerDao.getAllPlaybackStats()
    val totalListeningTimeMs: Flow<Long> = playerDao.getTotalListeningTimeMs().map { it ?: 0L }
    val totalPlaysCount: Flow<Int> = playerDao.getTotalPlaysCount().map { it ?: 0 }

    suspend fun recordTrackListening(trackId: Long, durationMs: Long, completedOrOver30s: Boolean) {
        val existing = playerDao.getStatsForTrackDirect(trackId)
        val newPlayCount = (existing?.playCount ?: 0) + (if (completedOrOver30s) 1 else 0)
        val newDuration = (existing?.totalListeningDurationMs ?: 0L) + durationMs
        val now = System.currentTimeMillis()
        val updated = TrackPlaybackStatsEntity(
            trackId = trackId,
            playCount = newPlayCount,
            lastPlayedTimestamp = if (completedOrOver30s) now else (existing?.lastPlayedTimestamp ?: now),
            totalListeningDurationMs = newDuration
        )
        playerDao.insertOrUpdateStats(updated)
    }

    // HOLY Overrides
    val holyOverrides: Flow<Map<Long, Boolean>> = playerDao.getHolyOverrides().map { list ->
        list.associate { it.trackId to it.isIncluded }
    }

    suspend fun setHolyOverride(trackId: Long, isIncluded: Boolean) {
        playerDao.setHolyOverride(
            HolyPlaylistOverrideEntity(
                trackId = trackId,
                isIncluded = isIncluded
            )
        )
    }

    suspend fun removeHolyOverride(trackId: Long) {
        playerDao.removeHolyOverride(trackId)
    }

    // Pinned Albums
    val pinnedAlbumIds: Flow<Set<String>> = playerDao.getPinnedAlbumIds().map { it.toSet() }

    suspend fun pinAlbum(albumId: String) {
        playerDao.pinAlbum(PinnedAlbumEntity(albumId = albumId))
    }

    suspend fun unpinAlbum(albumId: String) {
        playerDao.unpinAlbum(albumId)
    }

    // Hidden Albums
    val hiddenAlbumIds: Flow<Set<String>> = playerDao.getHiddenAlbumIds().map { it.toSet() }
    val hiddenAlbums: Flow<List<HiddenAlbumEntity>> = playerDao.getHiddenAlbums()

    suspend fun hideAlbum(albumId: String, albumName: String = "", artistName: String = "") {
        playerDao.hideAlbum(HiddenAlbumEntity(albumId = albumId, albumName = albumName, artistName = artistName))
    }

    suspend fun unhideAlbum(albumId: String) {
        playerDao.unhideAlbum(albumId)
    }

    suspend fun unhideAllAlbums() {
        playerDao.unhideAllAlbums()
    }

    // Album Progress
    val allAlbumProgress: Flow<Map<String, AlbumListeningProgress>> = playerDao.getAllAlbumProgress().map { list ->
        list.associate { it.albumId to it.toDomain() }
    }

    suspend fun saveAlbumProgress(progress: AlbumListeningProgress) {
        playerDao.saveAlbumProgress(AlbumProgressEntity.fromDomain(progress))
    }

    suspend fun clearAlbumProgress(albumId: String) {
        playerDao.clearAlbumProgress(albumId)
    }

    suspend fun clearAllAlbumProgress() {
        playerDao.clearAllAlbumProgress()
    }
}
