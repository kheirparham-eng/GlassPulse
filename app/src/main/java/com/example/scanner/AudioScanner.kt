package com.example.scanner

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.database.Cursor
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import com.example.model.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

data class DeviceAudioScanResult(
    val tracks: List<AudioTrack>,
    val succeeded: Boolean
)

object AudioScanner {

    val SAMPLE_TRACKS: List<AudioTrack> = emptyList()

    private val SUPPORTED_EXTENSIONS = listOf(
        ".mp3", ".flac", ".wav", ".m4a", ".aac", ".ogg", ".opus", ".wma", ".alac"
    )

    private val WHITESPACE_REGEX = Regex("""\s+""")

    fun normalizeMetaKey(value: String): String {
        val cleaned = value.trim().lowercase().replace(WHITESPACE_REGEX, " ")
        return when (cleaned) {
            "", "<unknown>", "unknown", "unknown artist", "unknown album", "local library" -> ""
            else -> cleaned
        }
    }

    /**
     * Content-based fingerprint used to detect duplicates across MediaStore re-indexing,
     * symlinked paths (/sdcard vs /storage/emulated/0), and SAF folder/file imports.
     */
    fun trackFingerprint(track: AudioTrack): String {
        val normTitle = normalizeMetaKey(track.title)
        val normArtist = normalizeMetaKey(track.artist)
        val normAlbum = normalizeMetaKey(track.album)
        // 2-second bucket absorbs minor rounding differences between MediaStore and MediaMetadataRetriever
        val durationBucket = (track.durationMs / 2000L).coerceAtLeast(0L)
        return "$normTitle|$normArtist|$normAlbum|$durationBucket"
    }

    /**
     * Deduplicates tracks by URI and content fingerprint, keeping the highest-quality entry
     * (preferring MediaStore IDs with album art & file metadata) while preserving favorite flags.
     */
    fun deduplicateTracks(tracks: List<AudioTrack>): List<AudioTrack> {
        if (tracks.size <= 1) return tracks

        val byUri = LinkedHashMap<String, AudioTrack>(tracks.size)
        for (track in tracks) {
            val existing = byUri[track.uriString]
            byUri[track.uriString] = if (existing == null) track else pickBetterTrack(existing, track)
        }

        val byFingerprint = LinkedHashMap<String, AudioTrack>(byUri.size)
        for (track in byUri.values) {
            val fp = trackFingerprint(track)
            val normTitle = normalizeMetaKey(track.title)
            // If title is completely empty, fall back to unique URI key to avoid over-merging
            val key = if (normTitle.isEmpty()) "uri:${track.uriString}" else fp
            val existing = byFingerprint[key]
            byFingerprint[key] = if (existing == null) track else pickBetterTrack(existing, track)
        }

        return byFingerprint.values.toList()
    }

    private fun pickBetterTrack(a: AudioTrack, b: AudioTrack): AudioTrack {
        val mergedFavorite = a.isFavorite || b.isFavorite
        val scoreA = trackQualityScore(a)
        val scoreB = trackQualityScore(b)
        val winner = if (scoreB > scoreA) b else a
        return if (winner.isFavorite != mergedFavorite) winner.copy(isFavorite = mergedFavorite) else winner
    }

    private fun trackQualityScore(track: AudioTrack): Int {
        var score = 0
        if (track.id > 0L) score += 100 // Prefer native MediaStore tracks over negative SAF IDs
        if (!track.albumArtUri.isNullOrBlank()) score += 25
        if (track.folderPath.isNotBlank() && !track.folderPath.startsWith("/Imported")) score += 15
        if (track.sizeBytes > 0L) score += 10
        if (track.trackNumber > 0) score += 5
        if (track.year > 0) score += 5
        if (track.isFavorite) score += 2
        return score
    }

    /**
     * Checks whether an audio file still exists and is readable on device storage.
     * Eliminates ghost MediaStore rows and deleted SAF-imported files.
     */
    fun isTrackStillAccessible(
        context: Context,
        uriString: String,
        dataPath: String? = null
    ): Boolean {
        if (uriString.isBlank()) return false
        if (uriString.startsWith("sample://")) return true

        // Fast file-system check when a real filesystem path is available
        if (!dataPath.isNullOrBlank()) {
            try {
                val file = File(dataPath)
                if (file.exists() && file.isFile) {
                    return file.length() > 0L
                }
                // If parent directory exists and is readable, a missing file is definitively deleted
                val parent = file.parentFile
                if (parent != null && parent.exists() && parent.canRead() && !file.exists()) {
                    return false
                }
            } catch (_: Exception) {
                // Fall through to ContentResolver verification under scoped storage
            }
        }

        return try {
            val uri = Uri.parse(uriString)
            if (uriString.startsWith("file://")) {
                val path = uri.path ?: return false
                val f = File(path)
                f.exists() && f.isFile && f.length() > 0L
            } else {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    // AssetFileDescriptor.UNKNOWN_LENGTH (-1) is valid for some providers; 0 means empty/invalid
                    afd.length != 0L
                } ?: false
            }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun scanDeviceAudio(context: Context): List<AudioTrack> {
        return scanDeviceAudioWithStatus(context).tracks
    }

    suspend fun scanDeviceAudioWithStatus(context: Context): DeviceAudioScanResult = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<AudioTrack>()
        val seenCanonicalPaths = HashSet<String>()
        var succeeded = false

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.YEAR
        )

        val selectionParts = mutableListOf(
            "${MediaStore.Audio.Media.IS_MUSIC} != 0",
            "${MediaStore.Audio.Media.DURATION} > 5000",
            "${MediaStore.Audio.Media.SIZE} > 0"
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            selectionParts.add("${MediaStore.MediaColumns.IS_TRASHED} = 0")
            selectionParts.add("${MediaStore.MediaColumns.IS_PENDING} = 0")
        }
        val selection = selectionParts.joinToString(" AND ")
        val sortOrder = "${MediaStore.Audio.Media.ALBUM} ASC, ${MediaStore.Audio.Media.TRACK} ASC, ${MediaStore.Audio.Media.TITLE} ASC"

        try {
            val cursor: Cursor? = context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )

            if (cursor != null) {
                succeeded = true
                cursor.use {
                    val idCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val artistCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val albumCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                    val albumIdCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                    val durationCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                    val mimeCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                    val sizeCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                    val dataCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                    val dateAddedCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                    val trackCol = it.getColumnIndex(MediaStore.Audio.Media.TRACK)
                    val yearCol = it.getColumnIndex(MediaStore.Audio.Media.YEAR)

                    while (it.moveToNext()) {
                        val id = it.getLong(idCol)
                        val rawTitle = it.getString(titleCol)?.trim().orEmpty()
                        val rawArtist = it.getString(artistCol)?.trim().orEmpty()
                        val rawAlbum = it.getString(albumCol)?.trim().orEmpty()
                        val albumId = it.getLong(albumIdCol)
                        val duration = it.getLong(durationCol).coerceAtLeast(0L)
                        val mime = it.getString(mimeCol) ?: "audio/mpeg"
                        val size = it.getLong(sizeCol).coerceAtLeast(0L)
                        val dataPath = it.getString(dataCol) ?: ""
                        val dateAdded = it.getLong(dateAddedCol)
                        val rawTrackNo = if (trackCol >= 0) it.getInt(trackCol) else 0
                        val discNumber = if (rawTrackNo >= 1000) rawTrackNo / 1000 else 1
                        val trackNumber = if (rawTrackNo >= 1000) rawTrackNo % 1000 else rawTrackNo
                        val year = if (yearCol >= 0) it.getInt(yearCol) else 0

                        val contentUri = ContentUris.withAppendedId(
                            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                            id
                        ).toString()

                        // Skip stale MediaStore ghost rows whose underlying file was already deleted
                        if (!isTrackStillAccessible(context, contentUri, dataPath)) {
                            continue
                        }

                        // Skip canonical path duplicates (e.g., /sdcard vs /storage/emulated/0)
                        if (dataPath.isNotBlank()) {
                            val canonicalPath = try {
                                File(dataPath).canonicalPath.lowercase()
                            } catch (_: Exception) {
                                dataPath.lowercase()
                            }
                            if (!seenCanonicalPaths.add(canonicalPath)) {
                                continue
                            }
                        }

                        val albumArtUri = if (albumId > 0L) {
                            "content://media/external/audio/albumart/$albumId"
                        } else null

                        val folderPath = if (dataPath.isNotEmpty()) File(dataPath).parent ?: "/Music" else "/Music"
                        val fileNameFallback = if (dataPath.isNotEmpty()) {
                            File(dataPath).nameWithoutExtension
                        } else {
                            "Audio Track $id"
                        }

                        val cleanTitle = if (rawTitle.isNotBlank() && !rawTitle.equals("<unknown>", ignoreCase = true)) {
                            rawTitle
                        } else {
                            fileNameFallback
                        }
                        val cleanArtist = if (rawArtist.isNotBlank() && !rawArtist.equals("<unknown>", ignoreCase = true)) {
                            rawArtist
                        } else {
                            "Unknown Artist"
                        }
                        val cleanAlbum = if (rawAlbum.isNotBlank() && !rawAlbum.equals("<unknown>", ignoreCase = true)) {
                            rawAlbum
                        } else {
                            "Local Library"
                        }

                        val format = when {
                            mime.contains("flac", ignoreCase = true) || dataPath.endsWith(".flac", ignoreCase = true) -> "FLAC"
                            mime.contains("wav", ignoreCase = true) || dataPath.endsWith(".wav", ignoreCase = true) -> "WAV"
                            mime.contains("ogg", ignoreCase = true) || mime.contains("opus", ignoreCase = true) -> "OGG"
                            mime.contains("aac", ignoreCase = true) || mime.contains("mp4", ignoreCase = true) || dataPath.endsWith(".m4a", ignoreCase = true) -> "AAC"
                            else -> "MP3"
                        }

                        tracks.add(
                            AudioTrack(
                                id = id,
                                title = cleanTitle,
                                artist = cleanArtist,
                                album = cleanAlbum,
                                durationMs = duration,
                                uriString = contentUri,
                                albumArtUri = albumArtUri,
                                format = format,
                                bitrateKbps = calculateBitrate(size, duration, format),
                                sampleRateHz = if (format == "FLAC") 96000 else 44100,
                                bitDepth = if (format == "FLAC") 24 else 16,
                                sizeBytes = size,
                                folderPath = folderPath,
                                dateAdded = dateAdded * 1000L,
                                trackNumber = trackNumber,
                                discNumber = discNumber.coerceAtLeast(1),
                                year = year
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            succeeded = false
        }

        DeviceAudioScanResult(
            tracks = deduplicateTracks(tracks),
            succeeded = succeeded
        )
    }

    suspend fun scanSingleUris(context: Context, uris: List<Uri>): List<AudioTrack> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<AudioTrack>()
        for (uri in uris) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {}

            val track = extractMetadataFromUri(
                context = context,
                uri = uri,
                sizeBytes = 0L,
                folderPath = "/Imported Files",
                fallbackName = uri.lastPathSegment?.substringAfterLast("/") ?: "Imported Track"
            )
            if (track != null) {
                tracks.add(track)
            }
        }
        deduplicateTracks(tracks)
    }

    suspend fun scanFolderUri(context: Context, treeUri: Uri): List<AudioTrack> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<AudioTrack>()
        try {
            try {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {}

            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            scanDocumentTreeRecursive(
                context = context,
                treeUri = treeUri,
                parentDocId = rootDocId,
                folderLabel = "/Imported Folder",
                depth = 0,
                outTracks = tracks
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
        deduplicateTracks(tracks)
    }

    private fun scanDocumentTreeRecursive(
        context: Context,
        treeUri: Uri,
        parentDocId: String,
        folderLabel: String,
        depth: Int,
        outTracks: MutableList<AudioTrack>
    ) {
        if (depth > 5) return
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE
        )

        try {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)

                while (cursor.moveToNext()) {
                    val childDocId = cursor.getString(idIdx) ?: continue
                    val name = cursor.getString(nameIdx) ?: "Track"
                    val mime = cursor.getString(mimeIdx) ?: ""
                    val size = cursor.getLong(sizeIdx).coerceAtLeast(0L)

                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        scanDocumentTreeRecursive(
                            context = context,
                            treeUri = treeUri,
                            parentDocId = childDocId,
                            folderLabel = "$folderLabel/$name",
                            depth = depth + 1,
                            outTracks = outTracks
                        )
                    } else if (isSupportedAudio(mime, name)) {
                        val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childDocId)
                        val track = extractMetadataFromUri(context, fileUri, size, folderLabel, name)
                        if (track != null) {
                            outTracks.add(track)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun isSupportedAudio(mime: String, fileName: String): Boolean {
        if (mime.startsWith("audio/", ignoreCase = true)) return true
        val lower = fileName.lowercase()
        return SUPPORTED_EXTENSIONS.any { lower.endsWith(it) }
    }

    private fun deterministicTrackId(uriString: String): Long {
        // Stable negative ID space so SAF imports never collide with MediaStore positive IDs or duplicate on re-import
        var hash = 1125899906842597L
        for (ch in uriString) {
            hash = 31L * hash + ch.code.toLong()
        }
        return -abs(hash).coerceAtLeast(1L)
    }

    private fun extractMetadataFromUri(
        context: Context,
        uri: Uri,
        sizeBytes: Long,
        folderPath: String,
        fallbackName: String
    ): AudioTrack? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)

            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.trim()?.ifBlank { null }
                ?: fallbackName.substringBeforeLast(".")
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.trim()?.ifBlank { null }
                ?: "Unknown Artist"
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.trim()?.ifBlank { null }
                ?: "Unknown Album"
            val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            val durationMs = durationStr?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
            val mime = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE) ?: "audio/mpeg"
            val trackNoStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
            val trackNo = trackNoStr?.substringBefore("/")?.trim()?.toIntOrNull() ?: 0
            val discNoStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DISC_NUMBER)
            val discNo = discNoStr?.substringBefore("/")?.trim()?.toIntOrNull() ?: 1
            val yearStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)
                ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE)
            val year = yearStr?.take(4)?.toIntOrNull() ?: 0

            val format = when {
                mime.contains("flac", true) || fallbackName.endsWith(".flac", true) -> "FLAC"
                mime.contains("wav", true) || fallbackName.endsWith(".wav", true) -> "WAV"
                mime.contains("ogg", true) || mime.contains("opus", true) || fallbackName.endsWith(".ogg", true) || fallbackName.endsWith(".opus", true) -> "OGG"
                mime.contains("aac", true) || mime.contains("mp4", true) || fallbackName.endsWith(".m4a", true) || fallbackName.endsWith(".aac", true) -> "AAC"
                else -> "MP3"
            }

            AudioTrack(
                id = deterministicTrackId(uri.toString()),
                title = title,
                artist = artist,
                album = album,
                durationMs = durationMs,
                uriString = uri.toString(),
                albumArtUri = null,
                format = format,
                bitrateKbps = calculateBitrate(sizeBytes, durationMs, format),
                sampleRateHz = if (format == "FLAC") 96000 else 44100,
                bitDepth = if (format == "FLAC") 24 else 16,
                sizeBytes = sizeBytes,
                folderPath = folderPath,
                dateAdded = System.currentTimeMillis(),
                trackNumber = trackNo,
                discNumber = discNo.coerceAtLeast(1),
                year = year
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {}
        }
    }

    private fun calculateBitrate(sizeBytes: Long, durationMs: Long, format: String): Int {
        if (sizeBytes > 0 && durationMs > 0) {
            val seconds = durationMs / 1000.0
            val bits = sizeBytes * 8
            val kbps = (bits / seconds / 1000).toInt()
            if (kbps in 64..9216) return kbps
        }
        return when (format) {
            "FLAC" -> 1411
            "WAV" -> 1411
            "AAC" -> 256
            "OGG" -> 192
            else -> 320
        }
    }

    /**
     * Builds an official Android 11+ MediaStore.createDeleteRequest IntentSender so users
     * can permanently delete audio files owned by other apps under Scoped Storage.
     */
    fun buildDeleteRequestIntentSender(context: Context, tracks: List<AudioTrack>): IntentSender? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val mediaUris = tracks.mapNotNull { track ->
            when {
                track.uriString.startsWith("content://media/") -> Uri.parse(track.uriString)
                track.id > 0L -> ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, track.id)
                else -> null
            }
        }.filter { uri ->
            isTrackStillAccessible(context, uri.toString())
        }.distinct()

        if (mediaUris.isEmpty()) return null
        return try {
            MediaStore.createDeleteRequest(context.contentResolver, mediaUris).intentSender
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun deleteTrackFromStorage(context: Context, track: AudioTrack): Boolean = withContext(Dispatchers.IO) {
        var deleted = false
        try {
            val uri = Uri.parse(track.uriString)

            if (DocumentsContract.isDocumentUri(context, uri)) {
                try {
                    deleted = DocumentsContract.deleteDocument(context.contentResolver, uri)
                } catch (_: Exception) {}
            }

            if (!deleted && (track.uriString.startsWith("content://media/") || track.uriString.startsWith("content://"))) {
                try {
                    val rows = context.contentResolver.delete(uri, null, null)
                    if (rows > 0) deleted = true
                } catch (_: Exception) {}
            }

            if (!deleted && track.id > 0) {
                try {
                    val mediaStoreUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        track.id
                    )
                    val rows = context.contentResolver.delete(mediaStoreUri, null, null)
                    if (rows > 0) deleted = true
                } catch (_: Exception) {}
            }

            if (!deleted) {
                if (track.uriString.startsWith("file://")) {
                    try {
                        val file = File(uri.path ?: "")
                        if (file.exists()) {
                            deleted = file.delete()
                        }
                    } catch (_: Exception) {}
                }

                if (!deleted && track.folderPath.isNotEmpty() && !track.folderPath.startsWith("/Imported")) {
                    try {
                        val folder = File(track.folderPath)
                        if (folder.exists() && folder.isDirectory) {
                            val candidate = folder.listFiles()?.firstOrNull { file ->
                                file.nameWithoutExtension.equals(track.title, ignoreCase = true)
                            }
                            if (candidate != null && candidate.exists()) {
                                deleted = candidate.delete()
                            }
                        }
                    } catch (_: Exception) {}
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        deleted
    }
}
