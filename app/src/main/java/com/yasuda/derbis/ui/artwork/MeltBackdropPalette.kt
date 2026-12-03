package com.yasuda.derbis.ui.artwork

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.bitmapConfig
import coil3.request.crossfade
import coil3.toBitmap
import com.yasuda.derbis.data.DerbisArtworkCache
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import kotlin.math.roundToInt

/**
 * The two tones that go into the artwork-melt gradient. They intentionally do not reuse the
 * generic artwork palette: that one heavily weights saturated pixels, which turns a blue album
 * cover with a red mouth into a red backdrop. The melt wants the reference `coverPalette()`
 * weights instead.
 */
internal data class MeltBackdropTargets(
    val primary: Color,
    val secondary: Color
) {
    /** Owner requested that the melt ui never carry artwork hues into its wash. */
    fun desaturated(): MeltBackdropTargets = MeltBackdropTargets(
        primary = primary.toMeltGrey(),
        secondary = secondary.toMeltGrey()
    )
}

private fun Color.toMeltGrey(): Color {
    val grey = 0.299f * red + 0.587f * green + 0.114f * blue
    return Color(grey.coerceIn(0f, 1f), grey.coerceIn(0f, 1f), grey.coerceIn(0f, 1f), alpha)
}

@Composable
internal fun rememberMeltBackdropTargets(
    artworkUrl: String,
    fallbackPrimary: Color,
    fallbackSecondary: Color
): State<MeltBackdropTargets> {
    val context = LocalContext.current
    val fallback = remember(fallbackPrimary, fallbackSecondary) {
        MeltBackdropTargets(fallbackPrimary, fallbackSecondary)
    }
    val state = remember(artworkUrl, fallbackPrimary, fallbackSecondary) {
        mutableStateOf(MeltBackdropTargetCache.get(artworkUrl)?.desaturated() ?: fallback.desaturated())
    }
    val latestFallback by rememberUpdatedState(fallback)

    LaunchedEffect(artworkUrl) {
        if (artworkUrl.isBlank()) {
            state.value = latestFallback.desaturated()
            return@LaunchedEffect
        }
        MeltBackdropTargetCache.get(artworkUrl)?.let { cached ->
            state.value = cached.desaturated()
            return@LaunchedEffect
        }
        val extracted = extractMeltBackdropTargets(context, artworkUrl)?.desaturated() ?: latestFallback.desaturated()
        MeltBackdropTargetCache.put(artworkUrl, extracted)
        state.value = extracted
    }
    return state
}

private object MeltBackdropTargetCache {
    private const val LIMIT = 48
    private val cache = LruCache<String, MeltBackdropTargets>(LIMIT)

    @Synchronized
    fun get(url: String): MeltBackdropTargets? = cache.get(url)

    @Synchronized
    fun put(url: String, targets: MeltBackdropTargets) {
        cache.put(url, targets)
    }
}

private suspend fun extractMeltBackdropTargets(
    context: android.content.Context,
    artworkUrl: String
): MeltBackdropTargets? = withContext(Dispatchers.IO) {
    val request = ImageRequest.Builder(context)
        .data(DerbisArtworkCache.small(artworkUrl))
        .size(32, 32)
        .allowHardware(false)
        .bitmapConfig(Bitmap.Config.ARGB_8888)
        .crossfade(false)
        .diskCachePolicy(CachePolicy.ENABLED)
        .memoryCachePolicy(CachePolicy.DISABLED)
        .build()
    val bitmap = try {
        SingletonImageLoader.get(context).execute(request).image?.toBitmap()
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Timber.d(error, "Melt backdrop palette decode failed")
        null
    } ?: return@withContext null
    withContext(Dispatchers.Default) {
        bitmap.toMeltBackdropTargets()
    }
}

private data class MeltBucket(
    var count: Int = 0,
    var red: Float = 0f,
    var green: Float = 0f,
    var blue: Float = 0f
) {
    fun add(r: Int, g: Int, b: Int) {
        count += 1
        red += r
        green += g
        blue += b
    }

    fun toCandidate(): MeltCandidate {
        val safeCount = count.coerceAtLeast(1)
        val r = red / safeCount
        val g = green / safeCount
        val b = blue / safeCount
        val mx = maxOf(r, g, b)
        val mn = minOf(r, g, b)
        val sat = if (mx == 0f) 0f else (mx - mn) / mx
        val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
        return MeltCandidate(r, g, b, count, sat, lum)
    }
}

private data class MeltCandidate(
    val red: Float,
    val green: Float,
    val blue: Float,
    val count: Int,
    val saturation: Float,
    val luminance: Float
)

private fun Bitmap.toMeltBackdropTargets(): MeltBackdropTargets? {
    if (width <= 0 || height <= 0) return null
    val sample = if (width == 32 && height == 32) this else Bitmap.createScaledBitmap(this, 32, 32, true)
    val pixels = IntArray(sample.width * sample.height)
    sample.getPixels(pixels, 0, sample.width, 0, 0, sample.width, sample.height)

    var avgRed = 0.0
    var avgGreen = 0.0
    var avgBlue = 0.0
    val buckets = HashMap<Int, MeltBucket>(64)
    pixels.forEach { pixel ->
        val r = pixel ushr 16 and 0xFF
        val g = pixel ushr 8 and 0xFF
        val b = pixel and 0xFF
        avgRed += r
        avgGreen += g
        avgBlue += b
        val key = ((r ushr 5) shl 6) or ((g ushr 5) shl 3) or (b ushr 5)
        buckets.getOrPut(key) { MeltBucket() }.add(r, g, b)
    }

    val main = buckets.values.maxByOrNull { bucket ->
        val candidate = bucket.toCandidate()
        candidate.count * (0.35f + candidate.saturation)
    }?.toCandidate() ?: return null
    val dark = buckets.values.maxByOrNull { bucket ->
        val candidate = bucket.toCandidate()
        candidate.count * (0.30f + candidate.saturation) * if (candidate.luminance < 0.5f) 1f else 0.15f
    }?.toCandidate() ?: main

    val count = pixels.size.coerceAtLeast(1)
    val avg = floatArrayOf(
        (avgRed / count).toFloat(),
        (avgGreen / count).toFloat(),
        (avgBlue / count).toFloat()
    )

    fun byte(value: Float) = value.coerceIn(0f, 255f).roundToInt()
    val primary = Color(
        red = byte(main.red * 0.7f + avg[0] * 0.3f) / 255f,
        green = byte(main.green * 0.7f + avg[1] * 0.3f) / 255f,
        blue = byte(main.blue * 0.7f + avg[2] * 0.3f) / 255f,
        alpha = 1f
    )
    val secondary = Color(
        red = byte(dark.red) / 255f,
        green = byte(dark.green) / 255f,
        blue = byte(dark.blue) / 255f,
        alpha = 1f
    )
    if (sample !== this) sample.recycle()
    return MeltBackdropTargets(primary, secondary)
}
