package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.model.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Collections

/**
 * In-memory LRU cache for song cover thumbnails so scrolling queues and lists
 * display artwork immediately without flickering or repeating ID3 extraction.
 */
private object TrackCoverCache {
    private const val MAX_CACHE_KB = 12 * 1024 // 12 MB
    private const val MAX_MISSING_ENTRIES = 512

    private val bitmapCache = object : LruCache<String, Bitmap>(MAX_CACHE_KB) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return (value.allocationByteCount / 1024).coerceAtLeast(1)
        }
    }

    private val missingKeys: MutableSet<String> = Collections.synchronizedSet(
        LinkedHashSet<String>()
    )

    fun keyFor(track: AudioTrack, targetPx: Int): String {
        val bucket = if (targetPx <= 256) 256 else 512
        return "${track.id}|${track.uriString}|${track.albumArtUri.orEmpty()}|$bucket"
    }

    fun get(key: String): Bitmap? = bitmapCache.get(key)

    fun isKnownMissing(key: String): Boolean = missingKeys.contains(key)

    fun put(key: String, bitmap: Bitmap) {
        missingKeys.remove(key)
        bitmapCache.put(key, bitmap)
    }

    fun markMissing(key: String) {
        synchronized(missingKeys) {
            if (missingKeys.size >= MAX_MISSING_ENTRIES) {
                missingKeys.clear()
            }
            missingKeys.add(key)
        }
    }
}

/**
 * 3-tier artwork loader that reliably resolves song cover art across Android 7–15,
 * scoped storage, MediaStore tracks, and SAF-imported audio files:
 *  1. MediaStore / custom `albumArtUri` via Coil.
 *  2. Android 10+ `ContentResolver.loadThumbnail` directly on the audio file URI.
 *  3. Embedded ID3 / FLAC / M4A artwork extracted via `MediaMetadataRetriever`
 *     with downsampling to keep memory usage tight.
 */
suspend fun loadTrackCoverBitmap(
    context: Context,
    track: AudioTrack,
    targetPx: Int
): Bitmap? {
    val cacheKey = TrackCoverCache.keyFor(track, targetPx)
    TrackCoverCache.get(cacheKey)?.let { return it }
    if (TrackCoverCache.isKnownMissing(cacheKey)) return null

    val clampedPx = targetPx.coerceIn(96, 512)
    val loaded = withContext(Dispatchers.IO) {
        // Tier 1: albumArtUri via Coil
        val artUri = track.albumArtUri
        if (!artUri.isNullOrBlank() && !artUri.startsWith("sample://")) {
            try {
                val request = ImageRequest.Builder(context)
                    .data(artUri)
                    .size(clampedPx, clampedPx)
                    .allowHardware(false)
                    .build()
                val result = context.imageLoader.execute(request)
                if (result is SuccessResult) {
                    val bmp = (result.drawable as? BitmapDrawable)?.bitmap
                    if (bmp != null && !bmp.isRecycled) {
                        return@withContext bmp
                    }
                }
            } catch (_: Exception) {}
        }

        // Tier 2: Android 10+ ContentResolver.loadThumbnail on the audio content URI
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && track.uriString.startsWith("content://")) {
            try {
                val bmp = context.contentResolver.loadThumbnail(
                    Uri.parse(track.uriString),
                    Size(clampedPx, clampedPx),
                    null
                )
                if (!bmp.isRecycled) {
                    return@withContext bmp
                }
            } catch (_: Exception) {}
        }

        // Tier 3: Embedded cover art directly from the audio file via MediaMetadataRetriever
        if (track.uriString.isNotBlank() && !track.uriString.startsWith("sample://")) {
            val retriever = MediaMetadataRetriever()
            try {
                if (track.uriString.startsWith("content://") || track.uriString.startsWith("file://")) {
                    retriever.setDataSource(context, Uri.parse(track.uriString))
                } else {
                    retriever.setDataSource(track.uriString)
                }
                val bytes = retriever.embeddedPicture
                if (bytes != null && bytes.isNotEmpty()) {
                    decodeSampledBitmap(bytes, clampedPx)?.let { return@withContext it }
                }
            } catch (_: Exception) {
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {}
            }
        }

        null
    }

    if (loaded != null) {
        TrackCoverCache.put(cacheKey, loaded)
    } else {
        TrackCoverCache.markMissing(cacheKey)
    }
    return loaded
}

private fun decodeSampledBitmap(bytes: ByteArray, targetPx: Int): Bitmap? {
    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)

    var sampleSize = 1
    val width = boundsOpts.outWidth
    val height = boundsOpts.outHeight
    if (width > 0 && height > 0) {
        while ((width / (sampleSize * 2)) >= targetPx && (height / (sampleSize * 2)) >= targetPx) {
            sampleSize *= 2
        }
    }

    val decodeOpts = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
}

/**
 * Reusable rounded song cover thumbnail with reliable 3-tier artwork loading,
 * ambient gradient fallback when a track has no artwork, and an optional overlay slot.
 */
@Composable
fun TrackCoverArt(
    track: AudioTrack,
    size: Dp,
    cornerRadius: Dp = 14.dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    borderColor: Color = Color.White.copy(alpha = 0.16f),
    elevation: Dp = 2.dp,
    overlay: @Composable BoxScope.() -> Unit = {}
) {
    val context = LocalContext.current
    val targetPx = with(LocalDensity.current) { (size.toPx() * 2f).toInt().coerceIn(128, 512) }
    val cacheKey = TrackCoverCache.keyFor(track, targetPx)

    val bitmap by produceState<Bitmap?>(
        initialValue = TrackCoverCache.get(cacheKey),
        key1 = cacheKey
    ) {
        if (value == null) {
            value = loadTrackCoverBitmap(context, track, targetPx)
        }
    }

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = elevation, shape = shape, clip = false)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        track.ambientPrimaryColor.copy(alpha = 0.72f),
                        track.ambientSecondaryColor.copy(alpha = 0.72f)
                    )
                )
            )
            .border(width = 1.dp, color = borderColor, shape = shape),
        contentAlignment = Alignment.Center
    ) {
        val coverBitmap = bitmap
        if (coverBitmap != null && !coverBitmap.isRecycled) {
            Image(
                bitmap = coverBitmap.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = contentDescription,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(size * 0.46f)
            )
        }

        overlay()
    }
}

/**
 * Full-bleed cover art image loader backed by the exact same 3-tier LRU cache
 * (Coil albumArtUri -> Android 10+ ContentResolver.loadThumbnail -> MediaMetadataRetriever ID3 art).
 * Ideal for AlbumCard, VinylDiscArt, Hero Cards, and Playlist covers.
 */
@Composable
fun TrackCoverImage(
    track: AudioTrack?,
    modifier: Modifier = Modifier,
    fallbackArtUri: String? = null,
    targetPx: Int = 512,
    contentDescription: String? = null,
    fallback: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val resolvedTrack = track ?: fallbackArtUri?.takeIf { it.isNotBlank() }?.let { artUri ->
        AudioTrack(
            id = artUri.hashCode().toLong(),
            title = "",
            uriString = "",
            albumArtUri = artUri
        )
    }

    val cacheKey = resolvedTrack?.let { TrackCoverCache.keyFor(it, targetPx) }
    val bitmap by produceState<Bitmap?>(
        initialValue = cacheKey?.let { TrackCoverCache.get(it) },
        key1 = cacheKey
    ) {
        if (value == null && resolvedTrack != null) {
            value = loadTrackCoverBitmap(context, resolvedTrack, targetPx)
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        val coverBitmap = bitmap
        if (coverBitmap != null && !coverBitmap.isRecycled) {
            Image(
                bitmap = coverBitmap.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            fallback()
        }
    }
}

