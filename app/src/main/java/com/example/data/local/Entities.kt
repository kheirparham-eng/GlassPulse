package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.AlbumListeningProgress
import com.example.model.AudioTrack

@Entity(tableName = "cached_tracks")
data class TrackEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val uriString: String,
    val albumArtUri: String?,
    val format: String,
    val bitrateKbps: Int,
    val sampleRateHz: Int,
    val bitDepth: Int,
    val folderPath: String,
    val sizeBytes: Long,
    val isFavorite: Boolean,
    val dateAdded: Long,
    val trackNumber: Int = 0,
    val discNumber: Int = 1,
    val year: Int = 0
) {
    fun toAudioTrack(): AudioTrack {
        return AudioTrack(
            id = id,
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            uriString = uriString,
            albumArtUri = albumArtUri,
            format = format,
            bitrateKbps = bitrateKbps,
            sampleRateHz = sampleRateHz,
            bitDepth = bitDepth,
            folderPath = folderPath,
            sizeBytes = sizeBytes,
            isFavorite = isFavorite,
            dateAdded = dateAdded,
            trackNumber = trackNumber,
            discNumber = discNumber,
            year = year
        )
    }

    companion object {
        fun fromAudioTrack(track: AudioTrack): TrackEntity {
            return TrackEntity(
                id = track.id,
                title = track.title,
                artist = track.artist,
                album = track.album,
                durationMs = track.durationMs,
                uriString = track.uriString,
                albumArtUri = track.albumArtUri,
                format = track.format,
                bitrateKbps = track.bitrateKbps,
                sampleRateHz = track.sampleRateHz,
                bitDepth = track.bitDepth,
                folderPath = track.folderPath,
                sizeBytes = track.sizeBytes,
                isFavorite = track.isFavorite,
                dateAdded = track.dateAdded,
                trackNumber = track.trackNumber,
                discNumber = track.discNumber,
                year = track.year
            )
        }
    }
}

@Entity(tableName = "pinned_albums")
data class PinnedAlbumEntity(
    @PrimaryKey val albumId: String,
    val pinnedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "hidden_albums")
data class HiddenAlbumEntity(
    @PrimaryKey val albumId: String,
    val albumName: String = "",
    val artistName: String = "",
    val hiddenAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val iconName: String = "playlist"
)

@Entity(tableName = "playlist_tracks", primaryKeys = ["playlistId", "trackId"])
data class PlaylistTrackCrossRef(
    val playlistId: Long,
    val trackId: Long,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "equalizer_preset")
data class EqualizerPresetEntity(
    @PrimaryKey val id: Int = 1,
    val presetName: String,
    val band0: Float,
    val band1: Float,
    val band2: Float,
    val band3: Float,
    val band4: Float,
    val bassBoost: Float,
    val virtualizer: Float,
    val isEnabled: Boolean
)

@Entity(tableName = "hidden_folders")
data class HiddenFolderEntity(
    @PrimaryKey val path: String,
    val hiddenAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "hidden_tracks")
data class HiddenTrackEntity(
    @PrimaryKey val trackId: Long,
    val hiddenAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "track_lyrics")
data class TrackLyricsEntity(
    @PrimaryKey val trackId: Long,
    val lyricsText: String,
    val isSynced: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "track_playback_stats")
data class TrackPlaybackStatsEntity(
    @PrimaryKey val trackId: Long,
    val playCount: Int = 0,
    val lastPlayedTimestamp: Long = 0L,
    val totalListeningDurationMs: Long = 0L
)

@Entity(tableName = "holy_playlist_overrides")
data class HolyPlaylistOverrideEntity(
    @PrimaryKey val trackId: Long,
    val isIncluded: Boolean, // true = manually added to HOLY, false = manually removed from HOLY
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "album_progress")
data class AlbumProgressEntity(
    @PrimaryKey val albumId: String,
    val lastTrackId: Long = 0L,
    val lastTrackIndex: Int = 0,
    val lastPositionMs: Long = 0L,
    val listenedDurationMs: Long = 0L,
    val totalDurationMs: Long = 0L,
    val progressPercent: Float = 0f,
    val completedTracksCount: Int = 0,
    val lastListenedTimestamp: Long = System.currentTimeMillis()
) {
    fun toDomain(): AlbumListeningProgress {
        return AlbumListeningProgress(
            albumId = albumId,
            lastTrackId = lastTrackId,
            lastTrackIndex = lastTrackIndex,
            lastPositionMs = lastPositionMs,
            listenedDurationMs = listenedDurationMs,
            totalDurationMs = totalDurationMs,
            progressPercent = progressPercent,
            completedTracksCount = completedTracksCount,
            lastListenedTimestamp = lastListenedTimestamp
        )
    }

    companion object {
        fun fromDomain(domain: AlbumListeningProgress): AlbumProgressEntity {
            return AlbumProgressEntity(
                albumId = domain.albumId,
                lastTrackId = domain.lastTrackId,
                lastTrackIndex = domain.lastTrackIndex,
                lastPositionMs = domain.lastPositionMs,
                listenedDurationMs = domain.listenedDurationMs,
                totalDurationMs = domain.totalDurationMs,
                progressPercent = domain.progressPercent,
                completedTracksCount = domain.completedTracksCount,
                lastListenedTimestamp = domain.lastListenedTimestamp
            )
        }
    }
}
