package com.example.model

/**
 * Intelligent Classical Music Detection Engine
 * Scans track metadata (Title, Artist/Composer, Album, Genre, Path)
 * using case-insensitive regex and keyword matching.
 */
object ClassicalDetectionEngine {

    private val FORMS_AND_TERMS = listOf(
        "symphony", "opus", "concerto", "sonata",
        "prelude", "nocturne", "etude", "fugue", "waltz",
        "adagio", "allegro", "andante", "suite", "rhapsody",
        "movement", "orchestra", "philharmonic", "chamber",
        "requiem", "overture", "minuet", "cantata", "oratorio",
        "aria", "allegretto", "largo", "vivace", "presto", "intermezzo"
    )

    private val COMPOSERS = listOf(
        "chopin", "beethoven", "mozart", "bach", "tchaikovsky",
        "vivaldi", "debussy", "rachmaninoff", "brahms", "liszt",
        "schubert", "handel", "paganini", "satie", "ravel",
        "mendelssohn", "dvorak", "haydn", "mahler", "strauss",
        "schumann", "verdi", "puccini", "wagner", "grieg", "saint-saens",
        "holst", "shostakovich", "prokofiev", "stravinsky", "bizet",
        "rossini", "faure", "sibelius", "elgar", "telemann"
    )

    private val GENRES = listOf(
        "classical", "instrumental", "baroque", "romantic", "neoclassical", "orchestral"
    )

    // Regex for matching Opus numbers (e.g., "Op. 9", "Op.27", "Opus 49") or Numbers (e.g., "No. 2", "No.14")
    private val OPUS_NO_REGEX = Regex("(?i)\\b(op\\.?\\s*\\d+|opus\\s*\\d+|no\\.?\\s*\\d+|mov\\.?\\s*\\d+|k\\.?\\s*\\d+|bwv\\s*\\d+)\\b")

    /**
     * Determines if a track belongs to the Classical genre
     */
    fun isClassicalTrack(track: AudioTrack): Boolean {
        val title = track.title.lowercase()
        val artist = track.artist.lowercase()
        val album = track.album.lowercase()
        val path = track.folderPath.lowercase()

        val combined = "$title $artist $album $path"

        // 1. Opus / Catalog number regex matching (e.g. Op. 28, BWV 1004, K. 545, No. 1)
        if (OPUS_NO_REGEX.containsMatchIn(title) || OPUS_NO_REGEX.containsMatchIn(album)) {
            return true
        }

        // 2. Famous Classical Composers
        for (composer in COMPOSERS) {
            if (combined.contains(composer)) return true
        }

        // 3. Classical forms and musical terms
        for (term in FORMS_AND_TERMS) {
            if (combined.contains(term)) return true
        }

        // 4. Genre keywords
        for (genre in GENRES) {
            if (combined.contains(genre)) return true
        }

        return false
    }
}
