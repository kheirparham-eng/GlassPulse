package com.example.model

import androidx.compose.ui.graphics.Color

data class TrackPlayStat(
    val track: AudioTrack,
    val playCount: Int,
    val totalListeningMs: Long,
    val lastPlayedTimestamp: Long
)

data class ArtistListeningStat(
    val artist: String,
    val playCount: Int,
    val totalListeningMs: Long,
    val sampleTrack: AudioTrack?
)

data class SmartMix(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val tracks: List<AudioTrack>,
    val primaryColor: Color,
    val secondaryColor: Color
)

data class ListeningStatsSummary(
    val totalPlays: Int = 0,
    val totalListeningMs: Long = 0L,
    val uniqueTracksPlayed: Int = 0,
    val topTracks: List<TrackPlayStat> = emptyList(),
    val topArtists: List<ArtistListeningStat> = emptyList(),
    val recentlyPlayed: List<TrackPlayStat> = emptyList()
) {
    val totalListeningFormatted: String
        get() {
            val totalMinutes = (totalListeningMs / 60_000L).coerceAtLeast(0L)
            val hours = totalMinutes / 60L
            val mins = totalMinutes % 60L
            return when {
                hours > 0L -> "${hours}h ${mins}m"
                totalMinutes > 0L -> "${totalMinutes}m"
                totalListeningMs >= 1000L -> "${totalListeningMs / 1000L}s"
                else -> "0m"
            }
        }
}
