package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayerDao {
    @Query("SELECT * FROM cached_tracks ORDER BY title ASC")
    fun getAllTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM cached_tracks")
    suspend fun getAllTracksDirect(): List<TrackEntity>

    @Query("SELECT * FROM cached_tracks WHERE isFavorite = 1 ORDER BY dateAdded DESC")
    fun getFavoriteTracks(): Flow<List<TrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTracks(tracks: List<TrackEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrack(track: TrackEntity)

    @Update
    suspend fun updateTrack(track: TrackEntity)

    @Query("UPDATE cached_tracks SET isFavorite = :isFavorite WHERE id = :trackId")
    suspend fun setFavorite(trackId: Long, isFavorite: Boolean)

    @Query("DELETE FROM cached_tracks WHERE id = :trackId")
    suspend fun deleteTrack(trackId: Long)

    @Query("DELETE FROM cached_tracks WHERE id IN (:trackIds)")
    suspend fun deleteTracksByIds(trackIds: List<Long>)

    @Query("DELETE FROM playlist_tracks WHERE trackId IN (:trackIds)")
    suspend fun deletePlaylistRefsByTrackIds(trackIds: List<Long>)

    @Query("DELETE FROM cached_tracks")
    suspend fun clearTracks()

    @Transaction
    suspend fun syncCachedTracks(tracksToUpsert: List<TrackEntity>, trackIdsToDelete: List<Long>) {
        if (trackIdsToDelete.isNotEmpty()) {
            trackIdsToDelete.chunked(500).forEach { chunk ->
                deleteTracksByIds(chunk)
                deletePlaylistRefsByTrackIds(chunk)
            }
        }
        if (tracksToUpsert.isNotEmpty()) {
            tracksToUpsert.chunked(500).forEach { chunk ->
                insertTracks(chunk)
            }
        }
    }

    // Playlists
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun getAllPlaylists(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Delete
    suspend fun deletePlaylist(playlist: PlaylistEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addTrackToPlaylist(crossRef: PlaylistTrackCrossRef)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long)

    @Query("""
        SELECT t.* FROM cached_tracks t
        INNER JOIN playlist_tracks pt ON t.id = pt.trackId
        WHERE pt.playlistId = :playlistId
        ORDER BY pt.addedAt ASC
    """)
    fun getTracksForPlaylist(playlistId: Long): Flow<List<TrackEntity>>

    // Equalizer preset
    @Query("SELECT * FROM equalizer_preset WHERE id = 1")
    fun getSavedEqualizerPreset(): Flow<EqualizerPresetEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveEqualizerPreset(preset: EqualizerPresetEntity)

    // Hidden Folders
    @Query("SELECT * FROM hidden_folders ORDER BY hiddenAt DESC")
    fun getHiddenFolders(): Flow<List<HiddenFolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun hideFolder(folder: HiddenFolderEntity)

    @Query("DELETE FROM hidden_folders WHERE path = :path")
    suspend fun unhideFolder(path: String)

    @Query("DELETE FROM hidden_folders")
    suspend fun unhideAllFolders()

    // Hidden Tracks
    @Query("SELECT * FROM hidden_tracks ORDER BY hiddenAt DESC")
    fun getHiddenTracks(): Flow<List<HiddenTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun hideTrack(track: HiddenTrackEntity)

    @Query("DELETE FROM hidden_tracks WHERE trackId = :trackId")
    suspend fun unhideTrack(trackId: Long)

    @Query("DELETE FROM hidden_tracks")
    suspend fun unhideAllTracks()

    // Track Lyrics
    @Query("SELECT * FROM track_lyrics WHERE trackId = :trackId")
    fun getLyricsForTrack(trackId: Long): Flow<TrackLyricsEntity?>

    @Query("SELECT trackId FROM track_lyrics")
    fun getAllLyricsTrackIds(): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveLyrics(lyrics: TrackLyricsEntity)

    @Query("DELETE FROM track_lyrics WHERE trackId = :trackId")
    suspend fun deleteLyrics(trackId: Long)

    // Track Playback Statistics
    @Query("SELECT * FROM track_playback_stats")
    fun getAllPlaybackStats(): Flow<List<TrackPlaybackStatsEntity>>

    @Query("SELECT * FROM track_playback_stats WHERE trackId = :trackId")
    suspend fun getStatsForTrackDirect(trackId: Long): TrackPlaybackStatsEntity?

    @Query("SELECT * FROM track_playback_stats WHERE trackId = :trackId")
    fun getStatsForTrack(trackId: Long): Flow<TrackPlaybackStatsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateStats(stats: TrackPlaybackStatsEntity)

    @Query("SELECT SUM(totalListeningDurationMs) FROM track_playback_stats")
    fun getTotalListeningTimeMs(): Flow<Long?>

    @Query("SELECT SUM(playCount) FROM track_playback_stats")
    fun getTotalPlaysCount(): Flow<Int?>

    // HOLY Playlist Overrides
    @Query("SELECT * FROM holy_playlist_overrides")
    fun getHolyOverrides(): Flow<List<HolyPlaylistOverrideEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setHolyOverride(override: HolyPlaylistOverrideEntity)

    @Query("DELETE FROM holy_playlist_overrides WHERE trackId = :trackId")
    suspend fun removeHolyOverride(trackId: Long)

    // Pinned Albums
    @Query("SELECT albumId FROM pinned_albums")
    fun getPinnedAlbumIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun pinAlbum(pinnedAlbum: PinnedAlbumEntity)

    @Query("DELETE FROM pinned_albums WHERE albumId = :albumId")
    suspend fun unpinAlbum(albumId: String)

    // Hidden Albums
    @Query("SELECT * FROM hidden_albums ORDER BY hiddenAt DESC")
    fun getHiddenAlbums(): Flow<List<HiddenAlbumEntity>>

    @Query("SELECT albumId FROM hidden_albums")
    fun getHiddenAlbumIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun hideAlbum(hiddenAlbum: HiddenAlbumEntity)

    @Query("DELETE FROM hidden_albums WHERE albumId = :albumId")
    suspend fun unhideAlbum(albumId: String)

    @Query("DELETE FROM hidden_albums")
    suspend fun unhideAllAlbums()

    // Album Listening Progress
    @Query("SELECT * FROM album_progress")
    fun getAllAlbumProgress(): Flow<List<AlbumProgressEntity>>

    @Query("SELECT * FROM album_progress WHERE albumId = :albumId")
    suspend fun getAlbumProgress(albumId: String): AlbumProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAlbumProgress(progress: AlbumProgressEntity)

    @Query("DELETE FROM album_progress WHERE albumId = :albumId")
    suspend fun clearAlbumProgress(albumId: String)

    @Query("DELETE FROM album_progress")
    suspend fun clearAllAlbumProgress()
}
