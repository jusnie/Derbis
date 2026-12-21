package com.yasuda.derbis.ui.player

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.yasuda.derbis.player.CrossfadeProgress
import com.yasuda.derbis.player.PlaybackService
import com.yasuda.derbis.ui.theme.DerbisIsPixel
import com.yasuda.derbis.ui.theme.LocalAnimationsEnabled
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

private fun clamp01(v: Float): Float = v.coerceIn(0f, 1f)

private fun easeOutQuart(t: Float): Float {
    val inv = 1f - clamp01(t)
    return 1f - inv * inv * inv * inv
}

private fun easeInOutCubic(t: Float): Float {
    val c = clamp01(t)
    return if (c < 0.5f) 4f * c * c * c else 1f - (-2f * c + 2f).pow(3) / 2f
}

private fun lerpFloat(start: Float, end: Float, fraction: Float): Float =
    start + (end - start) * fraction

internal fun CrossfadeProgress.supportsDualCoverVisual(): Boolean =
    active && fromArtworkUrl.isNotBlank() && toArtworkUrl.isNotBlank() && fromArtworkUrl != toArtworkUrl

@Composable
internal fun CrossfadeDualCoverStage(
    crossfade: CrossfadeProgress,
    cornerRadius: Dp,
    modifier: Modifier = Modifier
) {
    if (!crossfade.supportsDualCoverVisual() || !LocalAnimationsEnabled.current) return

    val smoothedFraction by animateFloatAsState(
        targetValue = crossfade.fraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 180, easing = LinearEasing),
        label = "crossfade-dual-cover-fraction"
    )

    val context = LocalContext.current
    val fromRequest = remember(crossfade.fromArtworkUrl) {
        ImageRequest.Builder(context)
            .data(crossfade.fromArtworkUrl)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .crossfade(false)
            .build()
    }
    val toRequest = remember(crossfade.toArtworkUrl) {
        ImageRequest.Builder(context)
            .data(crossfade.toArtworkUrl)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .crossfade(false)
            .build()
    }

    val shape = if (DerbisIsPixel || cornerRadius <= 0.dp) RectangleShape else RoundedCornerShape(cornerRadius)
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val stagePx = with(density) { minOf(maxWidth, maxHeight).toPx() }.coerceAtLeast(1f)
        val gapPx = with(density) { 12.dp.toPx() }
        val halfScale = ((stagePx - gapPx) / 2f / stagePx).coerceIn(0.42f, 0.49f)
        val leftSlotX = -(stagePx - stagePx * halfScale) / 2f
        val rightSlotX = (stagePx - stagePx * halfScale) / 2f
        val offLeftX = -stagePx * 1.12f
        val offRightX = stagePx * 1.12f

        // 0.5x unhurried cinematic pacing synced directly to actual crossfade duration:
        // Phase 1 (0.00 -> 0.34): Solid split open (outgoing scales left, incoming glides in from right)
        // Phase 2 (0.34 -> 0.66): Side-by-side showcase with gentle stage-light dimming (100% opaque)
        // Phase 3 (0.66 -> 1.00): Outgoing slides cleanly off left, incoming expands smoothly to full hero
        val t = smoothedFraction
        val p1 = easeOutQuart(clamp01(t / 0.34f))
        val p2 = clamp01((t - 0.34f) / 0.32f)
        val p3 = easeInOutCubic(clamp01((t - 0.66f) / 0.34f))

        val scaleA = when {
            t <= 0.34f -> lerpFloat(1f, halfScale, p1)
            else -> halfScale
        }
        val xA = when {
            t <= 0.34f -> lerpFloat(0f, leftSlotX, p1)
            t <= 0.66f -> leftSlotX
            else -> lerpFloat(leftSlotX, offLeftX, p3)
        }
        val dimA = when {
            t <= 0.34f -> lerpFloat(0f, 0.14f, p1)
            t <= 0.66f -> lerpFloat(0.14f, 0.32f, p2)
            else -> lerpFloat(0.32f, 0.40f, p3)
        }

        val scaleB = when {
            t <= 0.66f -> halfScale
            else -> lerpFloat(halfScale, 1f, p3)
        }
        val xB = when {
            t <= 0.34f -> lerpFloat(offRightX, rightSlotX, p1)
            t <= 0.66f -> rightSlotX
            else -> lerpFloat(rightSlotX, 0f, p3)
        }
        val dimB = when {
            t <= 0.34f -> lerpFloat(0.14f, 0.04f, p1)
            t <= 0.66f -> lerpFloat(0.04f, 0f, p2)
            else -> 0f
        }

        // Outgoing album cover — strictly 100% solid opaque (zero alpha fade)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = xA
                    scaleX = scaleA
                    scaleY = scaleA
                    alpha = 1f
                }
                .shadow(16.dp, shape, clip = false)
                .clip(shape)
        ) {
            AsyncImage(
                model = fromRequest,
                contentDescription = crossfade.fromTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (dimA > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = dimA))
                )
            }
        }

        // Incoming album cover — strictly 100% solid opaque (zero alpha fade)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = xB
                    scaleX = scaleB
                    scaleY = scaleB
                    alpha = 1f
                }
                .shadow(20.dp, shape, clip = false)
                .clip(shape)
        ) {
            AsyncImage(
                model = toRequest,
                contentDescription = crossfade.toTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (dimB > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = dimB))
                )
            }
        }
    }
}

@Composable
internal fun CrossfadeSpotlightBackdropOverlay(
    modifier: Modifier = Modifier
) {
    if (!LocalAnimationsEnabled.current) return
    val crossfade by PlaybackService.crossfadeProgressFlow.collectAsStateWithLifecycle()
    if (!crossfade.active) return

    val smoothedFraction by animateFloatAsState(
        targetValue = crossfade.fraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 180, easing = LinearEasing),
        label = "crossfade-spotlight-fraction"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val beamStrength = sin(smoothedFraction * PI).toFloat().coerceIn(0f, 1f)
        if (beamStrength <= 0.005f) return@Canvas

        val sweep = easeInOutCubic(smoothedFraction)
        val w = size.width
        val h = size.height
        val primaryRadius = maxOf(w, h) * 0.62f

        // Primary soft diagonal volumetric light shaft from top-right through artwork center
        withTransform({
            translate(
                left = w * lerpFloat(0.76f, 0.42f, sweep),
                top = h * 0.34f
            )
            rotate(degrees = 33f, pivot = Offset.Zero)
            scale(scaleX = 0.34f, scaleY = 1.48f, pivot = Offset.Zero)
        }) {
            drawCircle(
                brush = Brush.radialGradient(
                    0.00f to Color.White.copy(alpha = 0.28f * beamStrength),
                    0.38f to Color(0xFFEBD0F5).copy(alpha = 0.16f * beamStrength),
                    0.72f to Color(0xFFB888CC).copy(alpha = 0.06f * beamStrength),
                    1.00f to Color.Transparent,
                    center = Offset.Zero,
                    radius = primaryRadius
                ),
                radius = primaryRadius,
                center = Offset.Zero,
                blendMode = BlendMode.Screen
            )
        }

        // Secondary soft center-seam light spill behind the two covers
        val seamRadius = maxOf(w, h) * 0.46f
        withTransform({
            translate(left = w * 0.50f, top = h * 0.44f)
            rotate(degrees = -12f, pivot = Offset.Zero)
            scale(scaleX = 0.30f, scaleY = 1.35f, pivot = Offset.Zero)
        }) {
            drawCircle(
                brush = Brush.radialGradient(
                    0.00f to Color.White.copy(alpha = 0.20f * beamStrength),
                    0.45f to Color(0xFFDCC2EB).copy(alpha = 0.10f * beamStrength),
                    1.00f to Color.Transparent,
                    center = Offset.Zero,
                    radius = seamRadius
                ),
                radius = seamRadius,
                center = Offset.Zero,
                blendMode = BlendMode.Screen
            )
        }
    }
}
