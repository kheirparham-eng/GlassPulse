package com.example.model

import androidx.compose.ui.graphics.Color

data class Album(
    val id: String,
    val name: String,
    val artist: String,
    val year: Int = 0,
    val albumArtUri: String? = null,
    val tracks: List<AudioTrack> = emptyList(),
    val isPinned: Boolean = false,
    val dateAdded: Long = 0L
) {
    val trackCount: Int get() = tracks.size

    val totalDurationMs: Long get() = tracks.sumOf { it.durationMs }

    val hasMultipleDiscs: Boolean
        get() = tracks.map { it.discNumber }.distinct().count { it > 0 } > 1

    val durationFormatted: String
        get() {
            val totalSecs = (totalDurationMs / 1000).coerceAtLeast(0)
            val hours = totalSecs / 3600
            val minutes = (totalSecs % 3600) / 60
            val seconds = totalSecs % 60
            return if (hours > 0) {
                "${hours}h ${minutes}m"
            } else {
                "${minutes}m ${seconds}s"
            }
        }

    val fullDurationFormatted: String
        get() {
            val totalSecs = (totalDurationMs / 1000).coerceAtLeast(0)
            val hours = totalSecs / 3600
            val minutes = (totalSecs % 3600) / 60
            val seconds = totalSecs % 60
            return if (hours > 0) {
                "%d:%02d:%02d".format(hours, minutes, seconds)
            } else {
                "%02d:%02d".format(minutes, seconds)
            }
        }

    val primaryColor: Color
        get() = tracks.firstOrNull()?.ambientPrimaryColor ?: Color(0xFFF97316)

    val secondaryColor: Color
        get() = tracks.firstOrNull()?.ambientSecondaryColor ?: Color(0xFFA855F7)

    val isHiRes: Boolean
        get() = tracks.any { it.isHiRes }
}

enum class AlbumSortOption(val displayName: String) {
    ARTIST("Artist A-Z"),
    YEAR("Release Year"),
    DATE_ADDED("Recently Added"),
    TITLE("Album Name"),
    TRACK_COUNT("Track Count")
}

data class ArtistProfile(
    val name: String,
    val albums: List<Album> = emptyList(),
    val tracks: List<AudioTrack> = emptyList(),
    val totalDurationMs: Long = 0L,
    val isHiRes: Boolean = false,
    val primaryColor: Color = Color(0xFFF97316),
    val secondaryColor: Color = Color(0xFFA855F7)
) {
    val albumCount: Int get() = albums.size
    val trackCount: Int get() = tracks.size
    val durationFormatted: String
        get() {
            val totalSecs = (totalDurationMs / 1000).coerceAtLeast(0)
            val hours = totalSecs / 3600
            val minutes = (totalSecs % 3600) / 60
            return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
        }
}

data class AlbumListeningProgress(
    val albumId: String,
    val lastTrackId: Long = 0L,
    val lastTrackIndex: Int = 0,
    val lastPositionMs: Long = 0L,
    val listenedDurationMs: Long = 0L,
    val totalDurationMs: Long = 0L,
    val progressPercent: Float = 0f,
    val completedTracksCount: Int = 0,
    val lastListenedTimestamp: Long = System.currentTimeMillis()
) {
    val isCompleted: Boolean get() = progressPercent >= 0.92f
    val hasProgress: Boolean get() = progressPercent > 0.01f || lastTrackIndex > 0 || lastPositionMs > 4000L
    val progressPercentageInt: Int get() = (progressPercent * 100).toInt().coerceIn(0, 100)
    val progressStatusText: String
        get() = when {
            isCompleted -> "Completed"
            hasProgress -> "$progressPercentageInt% listened"
            else -> "Unplayed"
        }
}

