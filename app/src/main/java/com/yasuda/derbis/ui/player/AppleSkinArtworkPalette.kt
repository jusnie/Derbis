package com.yasuda.derbis.ui.player

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.bitmapConfig
import coil3.toBitmap
import com.yasuda.derbis.data.ArtworkPalette
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Separate from the app-wide normalized accent cache: never recolor another player or skin.
private val appleSkinPalettes by lazy { LruCache<String, ArtworkPalette>(64) }

internal fun appleSkinPaletteColors(dominant: Int?, muted: Int?, previous: ArtworkPalette): ArtworkPalette =
    ArtworkPalette(dominant ?: previous.start, muted ?: previous.end)

/** Reference player uses the artwork's dominant/muted swatches, not two boosted accent colors. */
@Composable
internal fun rememberAppleSkinArtworkPalette(trackId: String, artworkUrl: String): State<ArtworkPalette> {
    val context = LocalContext.current.applicationContext
    val key = "$trackId|$artworkUrl"
    val state = remember { mutableStateOf(ArtworkPalette(0xFFFFFFFF.toInt(), 0xFF000000.toInt())) }
    LaunchedEffect(key) {
        appleSkinPalettes.get(key)?.let { state.value = it; return@LaunchedEffect }
        if (artworkUrl.isBlank()) return@LaunchedEffect
        val previous = state.value
        val palette = try {
            withContext(Dispatchers.IO) {
                val request = ImageRequest.Builder(context).data(artworkUrl).size(200, 200)
                    .allowHardware(false).bitmapConfig(Bitmap.Config.ARGB_8888).build()
                val bitmap = SingletonImageLoader.get(context).execute(request).image?.toBitmap()
                    ?: return@withContext null
                withContext(Dispatchers.Default) {
                    val swatches = Palette.from(bitmap).maximumColorCount(16).resizeBitmapArea(200 * 200).generate()
                    appleSkinPaletteColors(swatches.dominantSwatch?.rgb, swatches.mutedSwatch?.rgb, previous)
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null // Decode/network failures keep the last field, as in the reference.
        }
        if (palette != null) {
            appleSkinPalettes.put(key, palette)
            state.value = palette
        }
    }
    return state
}
