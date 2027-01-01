package com.example.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.model.AppThemeStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import android.graphics.Color as AndroidColor

data class DynamicGlassPalette(
    val primary: Color = AccentOrange,
    val secondary: Color = ImmersivePurple,
    val themeStyle: AppThemeStyle = AppThemeStyle.DYNAMIC_GLASS
) {
    val scaffoldBase: Color
        get() = when (themeStyle) {
            AppThemeStyle.DYNAMIC_GLASS -> Color(0xFF090B13)
            AppThemeStyle.OLED_OBSIDIAN -> Color(0xFF000000)
            AppThemeStyle.FROST_PRISM -> Color(0xFF0E1322)
        }

    val cardSurface: Color
        get() = when (themeStyle) {
            AppThemeStyle.DYNAMIC_GLASS -> Color(0x38191D2E)
            AppThemeStyle.OLED_OBSIDIAN -> Color(0xCC0B0C10)
            AppThemeStyle.FROST_PRISM -> Color(0x4D222B45)
        }

    val navSurface: Color
        get() = when (themeStyle) {
            AppThemeStyle.DYNAMIC_GLASS -> Color(0xE8131624)
            AppThemeStyle.OLED_OBSIDIAN -> Color(0xF507080C)
            AppThemeStyle.FROST_PRISM -> Color(0xE61C2338)
        }

    val glassBorder: Color
        get() = when (themeStyle) {
            AppThemeStyle.DYNAMIC_GLASS -> Color.White.copy(alpha = 0.18f)
            AppThemeStyle.OLED_OBSIDIAN -> primary.copy(alpha = 0.22f)
            AppThemeStyle.FROST_PRISM -> Color.White.copy(alpha = 0.28f)
        }
}

val LocalGlassPalette = compositionLocalOf { DynamicGlassPalette() }

private object ArtworkColorCache {
    private val cache = ConcurrentHashMap<String, Pair<Color, Color>>()

    fun get(uri: String): Pair<Color, Color>? = cache[uri]
    fun put(uri: String, colors: Pair<Color, Color>) {
        if (cache.size > 160) {
            cache.clear()
        }
        cache[uri] = colors
    }
}

@Composable
fun rememberDynamicArtworkColors(
    artUri: String?,
    fallbackPrimary: Color = AccentOrange,
    fallbackSecondary: Color = ImmersivePurple
): Pair<Color, Color> {
    val context = LocalContext.current
    var extracted by remember(artUri, fallbackPrimary, fallbackSecondary) {
        val cached = artUri?.let { ArtworkColorCache.get(it) }
        mutableStateOf(cached ?: (fallbackPrimary to fallbackSecondary))
    }

    LaunchedEffect(artUri) {
        if (artUri.isNullOrBlank()) {
            extracted = fallbackPrimary to fallbackSecondary
            return@LaunchedEffect
        }
        val cached = ArtworkColorCache.get(artUri)
        if (cached != null) {
            extracted = cached
            return@LaunchedEffect
        }
        val sampled = extractColorsFromUri(context, artUri)
        if (sampled != null) {
            ArtworkColorCache.put(artUri, sampled)
            extracted = sampled
        } else {
            extracted = fallbackPrimary to fallbackSecondary
        }
    }

    val animatedPrimary by animateColorAsState(
        targetValue = extracted.first,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "dynamicArtworkPrimary"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = extracted.second,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "dynamicArtworkSecondary"
    )

    return animatedPrimary to animatedSecondary
}

private suspend fun extractColorsFromUri(
    context: Context,
    artUri: String
): Pair<Color, Color>? = withContext(Dispatchers.IO) {
    try {
        val loader = ImageLoader(context)
        val request = ImageRequest.Builder(context)
            .data(artUri)
            .size(32, 32)
            .allowHardware(false)
            .build()
        val result = loader.execute(request) as? SuccessResult ?: return@withContext null
        val bitmap = (result.drawable as? BitmapDrawable)?.bitmap ?: return@withContext null
        sampleVibrantPair(bitmap)
    } catch (_: Exception) {
        null
    }
}

private fun sampleVibrantPair(bitmap: Bitmap): Pair<Color, Color>? {
    val width = bitmap.width
    val height = bitmap.height
    if (width <= 0 || height <= 0) return null

    // Quantize pixels into 12 hue buckets to find dominant vibrant & complementary tones
    val bucketCount = 12
    val bucketScores = FloatArray(bucketCount)
    val bucketR = FloatArray(bucketCount)
    val bucketG = FloatArray(bucketCount)
    val bucketB = FloatArray(bucketCount)
    val bucketWeights = FloatArray(bucketCount)
    val hsv = FloatArray(3)

    val stepX = (width / 16).coerceAtLeast(1)
    val stepY = (height / 16).coerceAtLeast(1)

    for (y in 0 until height step stepY) {
        for (x in 0 until width step stepX) {
            val pixel = bitmap.getPixel(x, y)
            if (AndroidColor.alpha(pixel) < 160) continue
            AndroidColor.colorToHSV(pixel, hsv)
            val hue = hsv[0]
            val sat = hsv[1]
            val value = hsv[2]
            if (value < 0.14f) continue

            val bucket = ((hue / 30f).toInt()).coerceIn(0, bucketCount - 1)
            val vibrancyWeight = (sat * sat * 2.2f + 0.15f) * (if (value in 0.25f..0.92f) 1.2f else 0.6f)
            bucketScores[bucket] += vibrancyWeight
            bucketWeights[bucket] += vibrancyWeight
            bucketR[bucket] += AndroidColor.red(pixel) * vibrancyWeight
            bucketG[bucket] += AndroidColor.green(pixel) * vibrancyWeight
            bucketB[bucket] += AndroidColor.blue(pixel) * vibrancyWeight
        }
    }

    val bestPrimaryBucket = bucketScores.indices.maxByOrNull { bucketScores[it] } ?: return null
    if (bucketScores[bestPrimaryBucket] <= 0.1f) return null

    val primaryColor = refineForDarkGlass(
        r = (bucketR[bestPrimaryBucket] / bucketWeights[bestPrimaryBucket]).toInt(),
        g = (bucketG[bestPrimaryBucket] / bucketWeights[bestPrimaryBucket]).toInt(),
        b = (bucketB[bestPrimaryBucket] / bucketWeights[bestPrimaryBucket]).toInt(),
        minSat = 0.50f,
        minVal = 0.72f
    )

    // Choose a visually distinct second bucket (at least 2 hue buckets away) for rich gradient contrast
    val bestSecondaryBucket = bucketScores.indices
        .filter { idx ->
            val dist = kotlin.math.abs(idx - bestPrimaryBucket)
            val circularDist = minOf(dist, bucketCount - dist)
            circularDist >= 2 && bucketScores[idx] > 0.1f
        }
        .maxByOrNull { bucketScores[it] }

    val secondaryColor = if (bestSecondaryBucket != null) {
        refineForDarkGlass(
            r = (bucketR[bestSecondaryBucket] / bucketWeights[bestSecondaryBucket]).toInt(),
            g = (bucketG[bestSecondaryBucket] / bucketWeights[bestSecondaryBucket]).toInt(),
            b = (bucketB[bestSecondaryBucket] / bucketWeights[bestSecondaryBucket]).toInt(),
            minSat = 0.45f,
            minVal = 0.58f
        )
    } else {
        // Shift hue by +45 degrees for a harmonious analogous accent
        val shifted = FloatArray(3)
        AndroidColor.colorToHSV(
            AndroidColor.rgb(
                (primaryColor.red * 255).toInt(),
                (primaryColor.green * 255).toInt(),
                (primaryColor.blue * 255).toInt()
            ),
            shifted
        )
        shifted[0] = (shifted[0] + 48f) % 360f
        shifted[1] = shifted[1].coerceIn(0.45f, 0.85f)
        shifted[2] = (shifted[2] * 0.82f).coerceIn(0.45f, 0.78f)
        Color(AndroidColor.HSVToColor(shifted))
    }

    return primaryColor to secondaryColor
}

private fun refineForDarkGlass(
    r: Int,
    g: Int,
    b: Int,
    minSat: Float,
    minVal: Float
): Color {
    val hsv = FloatArray(3)
    AndroidColor.RGBToHSV(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255), hsv)
    hsv[1] = hsv[1].coerceIn(minSat, 0.88f)
    hsv[2] = hsv[2].coerceIn(minVal, 0.94f)
    return Color(AndroidColor.HSVToColor(hsv))
}
