package com.example.model

import androidx.compose.ui.graphics.Color

data class AudioTrack(
    val id: Long = 0,
    val title: String,
    val artist: String = "Unknown Artist",
    val album: String = "Unknown Album",
    val durationMs: Long = 0,
    val uriString: String,
    val albumArtUri: String? = null,
    val bitDepth: Int = 16,
    val sampleRateHz: Int = 44100,
    val format: String = "MP3",
    val bitrateKbps: Int = 320,
    val sizeBytes: Long = 0,
    val folderPath: String = "",
    val isFavorite: Boolean = false,
    val isHoly: Boolean = false,
    val dateAdded: Long = System.currentTimeMillis(),
    val trackNumber: Int = 0,
    val discNumber: Int = 1,
    val year: Int = 0
) {
    val durationFormatted: String
        get() {
            val totalSecs = (durationMs / 1000).coerceAtLeast(0)
            val minutes = totalSecs / 60
            val seconds = totalSecs % 60
            return "%02d:%02d".format(minutes, seconds)
        }

    val isHiRes: Boolean
        get() = bitDepth >= 24 || sampleRateHz >= 48000 || format.equals("FLAC", ignoreCase = true)

    val formatBadgeText: String
        get() = when {
            format.equals("FLAC", ignoreCase = true) && bitDepth >= 24 -> "FLAC ${bitDepth}-BIT"
            format.equals("FLAC", ignoreCase = true) -> "FLAC 16-BIT"
            format.equals("WAV", ignoreCase = true) -> "WAV PCM"
            format.equals("AAC", ignoreCase = true) -> "AAC $bitrateKbps"
            else -> "$format $bitrateKbps KBPS"
        }

    val ambientPrimaryColor: Color
        get() {
            val hash = (title + artist).hashCode()
            return when (Math.abs(hash) % 5) {
                0 -> Color(0xFFF97316) // Immersive Orange
                1 -> Color(0xFFA855F7) // Immersive Purple
                2 -> Color(0xFF06B6D4) // Immersive Cyan
                3 -> Color(0xFFEC4899) // Immersive Pink
                else -> Color(0xFF6366F1) // Indigo
            }
        }

    val ambientSecondaryColor: Color
        get() {
            val hash = (artist + album).hashCode()
            return when (Math.abs(hash) % 5) {
                0 -> Color(0xFFA855F7) // Purple
                1 -> Color(0xFFF97316) // Orange
                2 -> Color(0xFFEC4899) // Pink
                3 -> Color(0xFF1E3A8A) // Blue
                else -> Color(0xFF06B6D4) // Cyan
            }
        }
}
