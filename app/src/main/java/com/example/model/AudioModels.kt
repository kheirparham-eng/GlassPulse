package com.example.model

data class AudioFolder(
    val path: String,
    val name: String,
    val trackCount: Int,
    val totalDurationMs: Long,
    val isHidden: Boolean = false
)

enum class PlayMode {
    SEQUENCE,
    SHUFFLE,
    REPEAT_ALL,
    REPEAT_ONE
}

enum class AppThemeStyle(val displayName: String, val subtitle: String) {
    DYNAMIC_GLASS("Dynamic Glass", "Vibrant album-art glow with translucent glass"),
    OLED_OBSIDIAN("OLED Obsidian", "Pure pitch-black canvas with dynamic rim light"),
    FROST_PRISM("Frost Prism", "Luminous crystal glass with rich prism accents")
}

enum class LibraryTab(val label: String) {
    HOME("Home"),
    ALBUMS("Albums"),
    PLAYLISTS("Playlists"),
    FAVORITES("Favorites")
}

data class EqualizerSettings(
    val isEnabled: Boolean = false,
    val presetName: String = "Audiophile Flat",
    val bandLevels: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val bassBoost: Float = 0f,
    val virtualizer: Float = 0f,
    val playbackSpeed: Float = 1.0f
)

data class ToastNotification(
    val id: Long = System.currentTimeMillis(),
    val title: String = "",
    val subtitle: String? = null,
    val badge: String? = null,
    val albumArtUri: String? = null,
    val isPlaying: Boolean = false,
    val iconType: ToastIconType = ToastIconType.INFO,
    val message: String = title
) {
    constructor(
        message: String,
        iconType: ToastIconType = ToastIconType.INFO,
        subtitle: String? = null,
        badge: String? = null,
        albumArtUri: String? = null,
        isPlaying: Boolean = false
    ) : this(
        id = System.currentTimeMillis(),
        title = message,
        subtitle = subtitle,
        badge = badge,
        albumArtUri = albumArtUri,
        isPlaying = isPlaying,
        iconType = iconType,
        message = message
    )
}

enum class ToastIconType {
    PLAY,
    QUEUE,
    FAVORITE,
    PLAYLIST,
    SETTINGS,
    FOLDER,
    DELETE,
    INFO,
    SUCCESS,
    ERROR,
    TIMER,
    MODE,
    HIDE
}

data class LyricLine(
    val timestampMs: Long,
    val text: String
)

data class SongLyrics(
    val trackId: Long,
    val rawText: String,
    val lines: List<LyricLine>,
    val isSynced: Boolean
)

object LyricsParser {
    private val LRC_TIMESTAMP_REGEX = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]""")

    fun parse(rawLrc: String): List<LyricLine> {
        val lines = mutableListOf<LyricLine>()
        if (rawLrc.isBlank()) return lines

        val stringLines = rawLrc.lines()
        for (line in stringLines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue

            val matches = LRC_TIMESTAMP_REGEX.findAll(trimmed).toList()
            if (matches.isNotEmpty()) {
                val text = trimmed.replace(LRC_TIMESTAMP_REGEX, "").trim()
                for (match in matches) {
                    val min = match.groupValues[1].toLongOrNull() ?: 0L
                    val sec = match.groupValues[2].toLongOrNull() ?: 0L
                    val msRaw = match.groupValues.getOrNull(3) ?: "0"
                    val ms = when (msRaw.length) {
                        1 -> (msRaw.toLongOrNull() ?: 0L) * 100
                        2 -> (msRaw.toLongOrNull() ?: 0L) * 10
                        else -> (msRaw.take(3).toLongOrNull() ?: 0L)
                    }
                    val totalMs = (min * 60 * 1000) + (sec * 1000) + ms
                    lines.add(LyricLine(timestampMs = totalMs, text = text))
                }
            } else if (trimmed.isNotBlank() && !trimmed.startsWith("[")) {
                // Plain line without timestamps
                lines.add(LyricLine(timestampMs = -1L, text = trimmed))
            }
        }
        return lines.sortedBy { it.timestampMs }
    }

    // Built-in synchronized audiophile lyrics for sample master tracks
    fun getBuiltInLyrics(track: AudioTrack): SongLyrics? {
        val lrc = when {
            track.title.contains("Liquid Glass", ignoreCase = true) -> """
                [00:00.00] Liquid Glass Reflection
                [00:06.50] Floating on a sea of obsidian light
                [00:14.00] Crystalline waves pulse through the night
                [00:22.50] Deep frequency resonating in space
                [00:30.00] Velvet echoes leaving no trace
                [00:39.00] (Synth Arpeggio Solo)
                [00:52.00] Sub-bass sweeps across the glass horizon
                [01:05.00] Spectral reflections are rising
                [01:18.00] High-fidelity harmonics surround the soul
                [01:32.00] 24-bit master taking control
                [01:48.00] Pure lossless acoustic dimension
                [02:02.00] Dissolving into infinite resonance...
            """.trimIndent()

            track.title.contains("Midnight Pulse", ignoreCase = true) -> """
                [00:00.00] Midnight Pulse (Lossless)
                [00:05.00] 192 kHz studio acoustic session
                [00:12.00] Clock ticks in pure analog time
                [00:20.00] Electric heartbeat in synchronized rhythm
                [00:31.00] Midnight shadows dance across the room
                [00:44.00] Bass vibrations pushing away the gloom
                [00:58.00] Dynamic range untouched and raw
                [01:12.00] The purest sound you ever saw
                [01:28.00] Solaris Drift through the neon air
                [01:42.00] Lossless clarity everywhere
                [02:00.00] The midnight pulse fades into morning light...
            """.trimIndent()

            track.title.contains("Obsidian Horizon", ignoreCase = true) -> """
                [00:00.00] Obsidian Horizon
                [00:08.00] Acoustic guitars warm the evening sky
                [00:18.00] Strings resonating as the clouds drift by
                [00:30.00] Natural timbre, rich and wide
                [00:45.00] Nowhere left for distortion to hide
                [01:00.00] (Acoustic Solo)
                [01:20.00] Sunlight reflecting off the black stone
                [01:38.00] You are listening, never alone
                [01:58.00] Studio PCM master perfection
                [02:20.00] Obsidian horizon, eternal reflection.
            """.trimIndent()

            track.title.contains("Aurora Borealis", ignoreCase = true) -> """
                [00:00.00] Aurora Borealis Resonance
                [00:07.00] Shimmering green and violet in the arctic sky
                [00:16.00] Cosmic waves floating by
                [00:27.00] Ambient synthesizers breathing slow
                [00:40.00] Ice crystals catching the magnetic glow
                [00:56.00] 96 kHz acoustic warmth
                [01:14.00] Guiding travelers to the North
                [01:35.00] Quantum solitude in liquid sound...
            """.trimIndent()

            track.title.contains("Elysian", ignoreCase = true) -> """
                [00:00.00] Elysian Velvet Breeze
                [00:06.00] Soft silk acoustic strings
                [00:15.00] Hearing the quiet beauty music brings
                [00:26.00] Gentle warmth in the afternoon sun
                [00:40.00] Another peaceful day has begun
                [00:58.00] Velvet breeze carrying the melody away...
            """.trimIndent()

            else -> null
        }

        return lrc?.let {
            val lines = parse(it)
            SongLyrics(
                trackId = track.id,
                rawText = it,
                lines = lines,
                isSynced = lines.any { line -> line.timestampMs >= 0 }
            )
        }
    }
}
