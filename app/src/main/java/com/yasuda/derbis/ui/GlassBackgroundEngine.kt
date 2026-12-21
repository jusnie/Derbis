/*
 * The Liquid Glass page background from the glass-skin mock.
 *
 * Four modes share one stack: a black canvas, a mode layer, and a dimming veil. Glow paints a
 * static radial field in the accent pair; Animated drifts four blobs through the frame (skipped
 * when motion is off); Blur paints the current artwork, scaled and heavily blurred, plus an
 * accent tint; Custom decodes the user-picked image from internal storage and does the same.
 * Every mode honours intensity (how much of the colour field shows), blur (Blur/Custom), brightness
 * (the veil) and the accent override (hue/lightness or "follow the artwork").
 */
package com.yasuda.derbis.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale.Companion.Crop
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.yasuda.derbis.ui.theme.LiquidGlassEaseInOut
import com.yasuda.derbis.ui.theme.liquidGlassEllipseGlow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.platform.LocalContext
import com.yasuda.derbis.domain.DerbisBackgroundMode
import com.yasuda.derbis.domain.DerbisInterfaceSettings
import java.io.File
import kotlin.math.max

internal data class GlassAccentPair(val primary: Color, val secondary: Color)

private fun hsv(hue: Float, saturation: Float, value: Float): Color =
    Color(android.graphics.Color.HSVToColor(floatArrayOf(((hue % 360f) + 360f) % 360f, saturation, value)))

/** Accent pair for the background field: the override hue/lightness, or the artwork/theme accent. */
internal fun resolveGlassAccents(settings: DerbisInterfaceSettings, fallbackAccent: Color): GlassAccentPair {
    val hue = settings.glassAccentHue
    if (hue >= 0) {
        // iOS parity: secondary = hue + 28, saturation .65, brightness max(.12, lightness*.45)
        val primary = hsv(hue.toFloat(), 0.72f, (settings.glassAccentLightness.coerceIn(0, 100) / 100f))
        val secondary = hsv(
            hue.toFloat() + 28f,
            0.65f,
            max(0.12f, settings.glassAccentLightness * 0.45f / 100f)
        )
        return GlassAccentPair(primary, secondary)
    }
    val hsvFallback = FloatArray(3)
    android.graphics.Color.colorToHSV(fallbackAccent.toArgb(), hsvFallback)
    val secondary = hsv(hsvFallback[0] + 32f, (hsvFallback[1] * 0.85f).coerceIn(0.25f, 1f), hsvFallback[2] * 0.5f)
    return GlassAccentPair(fallbackAccent, secondary)
}

/**
 * The drift shared by the blur and custom-image layers (`dr1` 16s / `dr2` 20s,
 * ease-in-out, infinite alternate). `body[data-motion=off]` freezes the layer
 * instead of animating it, so when motion is disabled the drift snaps to 0
 * (the base transform) rather than playing.
 */
@Composable
private fun rememberBackgroundDrift(durationMillis: Int, motion: Boolean): Float {
    if (!motion) return 0f
    val transition = rememberInfiniteTransition(label = "glass-background-image-drift")
    val value by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(durationMillis, easing = LiquidGlassEaseInOut), RepeatMode.Reverse),
        label = "drift"
    )
    return value
}

private const val MAX_BACKGROUND_BITMAP_PX = 1440

/**
 * The mock's four background modes. Always opaque black underneath; callers composite
 * translucent content above.
 */
@Composable
internal fun GlassBackgroundEngine(
    settings: DerbisInterfaceSettings,
    accent: Color,
    artworkUrl: String? = null,
    modifier: Modifier = Modifier
) {
    val accents = resolveGlassAccents(settings, accent)
    val intensity = (settings.glassBackgroundIntensity.coerceIn(20, 100) / 100f)
    // iOS parity (GlassBackgroundView.veil): (100 - brightness)/100 * 0.85 (default 72 → 0.238)
    val veil = (100 - settings.glassBackgroundBrightness.coerceIn(15, 100)) / 100f * 0.85f
    val effectiveMotion = settings.glassBackgroundMotion && LocalAnimationsEnabled.current

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        when (settings.glassBackgroundMode) {
            DerbisBackgroundMode.Glow -> GlowLayer(accents, intensity)
            DerbisBackgroundMode.Animated -> AnimatedLayer(
                accents = accents,
                intensity = intensity,
                motion = effectiveMotion
            )
            DerbisBackgroundMode.ArtworkBlur -> ArtworkBlurLayer(
                settings = settings,
                accents = accents,
                intensity = intensity,
                artworkUrl = artworkUrl,
                motion = effectiveMotion
            )
            DerbisBackgroundMode.CustomImage -> CustomImageLayer(
                settings = settings,
                accents = accents,
                intensity = intensity,
                motion = effectiveMotion
            )
        }
        if (veil > 0.01f) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = veil)))
        }
    }
}

@Composable
private fun GlowLayer(accents: GlassAccentPair, intensity: Float) {
    // body[data-bg=glow] .glow { opacity: var(--int) } — the layer carries the intensity.
    // .glow { radial-gradient(75% 38% at 12% 14%, var(--accent), transparent 70%),
    //         radial-gradient(65% 34% at 95% 70%, var(--a2), transparent 70%),
    //         radial-gradient(50% 25% at 40% 100%, var(--accent), transparent 70%) }
    Box(Modifier.fillMaxSize().alpha(intensity)) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            liquidGlassEllipseGlow(accents.primary, 0.12f, 0.14f, 0.75f, 0.38f, 0.70f)
            liquidGlassEllipseGlow(accents.secondary, 0.95f, 0.70f, 0.65f, 0.34f, 0.70f)
            liquidGlassEllipseGlow(accents.primary, 0.40f, 1.00f, 0.50f, 0.25f, 0.70f)
        }
    }
}

/** radial-gradient(closest-side, color, transparent) — the `.anim i` blobs. */
private fun DrawScope.drawGlassRadial(color: Color, center: Offset, radius: Float, alpha: Float) {
    if (radius <= 0f) return
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(0f to color.copy(alpha = alpha), 1f to Color.Transparent),
            center = center,
            radius = radius
        )
    )
}

/** CSS 0% / 50% / 100% keyframe triple for `animation-direction: alternate`. */
private fun piecewise3(t: Float, a: Float, b: Float, c: Float): Float =
    if (t <= 0.5f) a + (b - a) * (t / 0.5f) else b + (c - b) * ((t - 0.5f) / 0.5f)

/** CSS 0% / 100% keyframe pair. */
private fun piecewise2(t: Float, a: Float, b: Float): Float = a + (b - a) * t

@Composable
private fun AnimatedLayer(accents: GlassAccentPair, intensity: Float, motion: Boolean) {
    if (!motion) {
        // body[data-motion=off] .anim i { animation:none } — frozen frame, no per-frame cost.
        Box(Modifier.fillMaxSize().alpha(intensity)) {
            BlobLayer(accents, t1 = 0f, t2 = 0f, t3 = 0f, t4 = 0f)
        }
        return
    }
    val drift = rememberInfiniteTransition(label = "glass-background-drift")
    // CSS `ease-in-out` = cubic-bezier(.42,0,.58,1) — not FastOutSlowInEasing.
    val t1 by drift.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(11000, easing = LiquidGlassEaseInOut), RepeatMode.Reverse),
        label = "drift-1"
    )
    val t2 by drift.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(14000, easing = LiquidGlassEaseInOut), RepeatMode.Reverse),
        label = "drift-2"
    )
    val t3 by drift.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(9000, easing = LiquidGlassEaseInOut), RepeatMode.Reverse),
        label = "drift-3"
    )
    val t4 by drift.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(12000, easing = LiquidGlassEaseInOut), RepeatMode.Reverse),
        label = "drift-4"
    )
    Box(Modifier.fillMaxSize().alpha(intensity)) {
        BlobLayer(accents, t1, t2, t3, t4)
    }
}

@Composable
private fun BlobLayer(accents: GlassAccentPair, t1: Float, t2: Float, t3: Float, t4: Float) {
    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        // 1vmax = one percent of the larger viewport side (CSS vmax).
        val vm = max(w, h) / 100f
        // color-mix(in srgb, var(--accent) 50%, #fff) — the pale fourth blob.
        val pale = androidx.compose.ui.graphics.lerp(accents.primary, Color.White, 0.5f)

        // blob 1 — --accent, 95vmax, top:-30vmax left:-35vmax, d1 11s alternate.
        //   d1: 0% (0,0,s1) → 50% (48,8,s1.25) → 100% (18,50,s0.9)
        run {
            val radius = 95f * vm / 2f * piecewise3(t1, 1f, 1.25f, 0.9f)
            val cx = -35f * vm + 47.5f * vm + piecewise3(t1, 0f, 48f, 18f) * vm
            val cy = -30f * vm + 47.5f * vm + piecewise3(t1, 0f, 8f, 50f) * vm
            drawGlassRadial(accents.primary, Offset(cx, cy), radius, alpha = 1f)
        }
        // blob 2 — --a2, 95vmax, bottom:-35vmax right:-40vmax, d2 14s alternate.
        //   d2: 0% (0,0,s1) → 50% (-45,-12,s1.2) → 100% (-15,-50,s0.85)
        run {
            val radius = 95f * vm / 2f * piecewise3(t2, 1f, 1.2f, 0.85f)
            val cx = (w - 55f * vm + 47.5f * vm) + piecewise3(t2, 0f, -45f, -15f) * vm
            val cy = (h - 60f * vm + 47.5f * vm) + piecewise3(t2, 0f, -12f, -50f) * vm
            drawGlassRadial(accents.secondary, Offset(cx, cy), radius, alpha = 1f)
        }
        // blob 3 — --accent, 60vmax, top:30% left:15%, opacity .8, d3 9s alternate.
        //   d3: 0% (-20,-10,s1) → 100% (40,25,s1.4)
        run {
            val radius = 60f * vm / 2f * piecewise2(t3, 1f, 1.4f)
            val cx = 0.15f * w + 30f * vm + piecewise2(t3, -20f, 40f) * vm
            val cy = 0.30f * h + 30f * vm + piecewise2(t3, -10f, 25f) * vm
            drawGlassRadial(accents.primary.copy(alpha = 0.8f), Offset(cx, cy), radius, alpha = 1f)
        }
        // blob 4 — color-mix(accent 50%, #fff), 50vmax, top:0 right:-15vmax, opacity .6, d4 12s alternate.
        //   d4: 0% (0,0,s1) → 100% (-50,40,s1.3)
        run {
            val radius = 50f * vm / 2f * piecewise2(t4, 1f, 1.3f)
            val cx = (w - 35f * vm + 25f * vm) + piecewise2(t4, 0f, -50f) * vm
            val cy = 25f * vm + piecewise2(t4, 0f, 40f) * vm
            drawGlassRadial(pale.copy(alpha = 0.6f), Offset(cx, cy), radius, alpha = 1f)
        }
    }
}

@Composable
private fun ArtworkBlurLayer(
    settings: DerbisInterfaceSettings,
    accents: GlassAccentPair,
    intensity: Float,
    artworkUrl: String?,
    motion: Boolean
) {
    val blurDp = settings.glassBackgroundBlur.dpClamp()
    val context = LocalContext.current
    // body[data-bg=blur] .blur { opacity: var(--int) }; .blur canvas drifts on
    // `dr1` (16s ease-in-out alternate): scale(1.35) -> scale(1.6) + translate(±4%,±3%) rotate(6deg).
    val drift = rememberBackgroundDrift(16000, motion)
    Box(Modifier.fillMaxSize().clipToBounds()) {
        if (!artworkUrl.isNullOrBlank()) {
            val request = androidx.compose.runtime.remember(artworkUrl) {
                ImageRequest.Builder(context)
                    .data(artworkUrl)
                    .crossfade(false)
                    .build()
            }
            val scale = 1.35f + 0.25f * drift
            // iOS artworkBlur art: .saturation(1.15) .opacity(0.35 + 0.55 * intensity)
            val saturation = androidx.compose.runtime.remember(intensity) {
                androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(1.15f) }
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = Crop,
                colorFilter = androidx.compose.ui.graphics.ColorFilter.colorMatrix(saturation),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        // dr1: translate3d(±4%,±3%) rotate(0→6deg) — from is (-4%,-3%) rotate 0.
                        translationX = size.width * 0.08f * drift - size.width * 0.04f
                        translationY = size.height * 0.06f * drift - size.height * 0.03f
                        rotationZ = 6f * drift
                        alpha = 0.35f + 0.55f * intensity
                    }
                    .blur(blurDp)
            )
        } else {
            // No artwork playing: the mock's procedural canvas field — a diagonal
            // accent→a2 gradient with a soft white highlight and an accent bloom.
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize().alpha(intensity)) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(accents.primary, accents.secondary),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                )
                drawCircle(Color.White.copy(alpha = 0.5f), radius = size.maxDimension * 0.24f, center = Offset(size.width * 0.75f, size.height * 0.25f))
                drawGlassRadial(accents.primary, center = Offset(size.width * 0.19f, size.height * 0.81f), radius = size.maxDimension * 0.38f, alpha = 1f)
            }
        }
        // Accent tint to keep the palette coherent with the rest of the design.
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            drawGlassRadial(accents.primary, center = Offset(size.width * 0.2f, size.height * 0.12f), radius = max(size.width, size.height) * 0.7f, alpha = 0.28f * intensity)
        }
    }
}

@Composable
private fun CustomImageLayer(
    settings: DerbisInterfaceSettings,
    accents: GlassAccentPair,
    intensity: Float,
    motion: Boolean
) {
    val blurDp = settings.glassBackgroundBlur.dpClamp()
    val path = settings.glassBackgroundImage
    val image by produceState<ImageBitmap?>(initialValue = null, path) {
        value = withContext(Dispatchers.IO) {
            if (path.isBlank() || !File(path).isFile) return@withContext null
            runCatching {
                // Decode at a capped resolution: a 12MP gallery shot is ~48MB of heap otherwise.
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                var sample = 1
                while (bounds.outWidth / sample > MAX_BACKGROUND_BITMAP_PX ||
                    bounds.outHeight / sample > MAX_BACKGROUND_BITMAP_PX
                ) {
                    sample *= 2
                }
                BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
            }.getOrNull()
        }
    }
    // .img drifts on `dr2` (20s ease-in-out alternate): scale(1.15) -> scale(1.32) + translate(±2%,±1.5%).
    val drift = rememberBackgroundDrift(20000, motion)
    Box(Modifier.fillMaxSize().clipToBounds()) {
        val bitmap = image
        if (bitmap != null) {
            androidx.compose.foundation.Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.15f + 0.17f * drift
                        scaleY = 1.15f + 0.17f * drift
                        translationX = size.width * 0.04f * (drift - 0.5f)
                        translationY = size.height * 0.03f * (drift - 0.5f)
                    }
                    .blur(blurDp)
                    .alpha(0.45f + 0.45f * intensity)
            ) {
                // Cover-crop: scale so the bitmap fills the frame, then center.
                val srcW = bitmap.width.toFloat().coerceAtLeast(1f)
                val srcH = bitmap.height.toFloat().coerceAtLeast(1f)
                val scale = max(size.width / srcW, size.height / srcH)
                val dstW = (srcW * scale).toInt().coerceAtLeast(1)
                val dstH = (srcH * scale).toInt().coerceAtLeast(1)
                drawImage(
                    image = bitmap,
                    dstOffset = androidx.compose.ui.unit.IntOffset(
                        (size.width - dstW).toInt() / 2,
                        (size.height - dstH).toInt() / 2
                    ),
                    dstSize = androidx.compose.ui.unit.IntSize(dstW, dstH)
                )
            }
        } else {
            GlowLayer(accents, intensity)
        }
    }
}

private fun Int.dpClamp() =
    androidx.compose.ui.unit.Dp(this.toFloat().coerceIn(0f, 80f))
