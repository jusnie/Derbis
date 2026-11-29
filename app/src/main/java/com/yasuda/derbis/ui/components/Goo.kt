/*
 * The reference's gooey filter (`url(#goo)` in music-home.html): a blurred white blob pair
 * thresholded through an alpha-gain/offset colour matrix, so overlapping or chasing blobs
 * merge into a single metaball instead of two pills sliding past each other.
 *
 * RenderEffect requires API 31; below it the caller still gets two sliding rounded rects
 * (no metaball bridge), which reads as a plain moving indicator.
 */
package com.yasuda.derbis.ui.components

import android.os.Build
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorMatrixColorFilter
import androidx.compose.ui.graphics.asAndroidColorFilter
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer

/** alpha' = 24a − 12 — the feColorMatrix threshold used by the reference's `url(#goo)`. */
internal val GooThresholdMatrix = ColorMatrix(
    floatArrayOf(
        1f, 0f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f, 0f,
        0f, 0f, 1f, 0f, 0f,
        0f, 0f, 0f, 24f, -12f
    )
)

/** Wraps the layer in the reference's blur + alpha-threshold chain. API < 31: no-op. */
internal fun Modifier.gooBlurThreshold(blurPx: Float = 12f): Modifier =
    if (Build.VERSION.SDK_INT >= 31) {
        graphicsLayer {
            val blur = android.graphics.RenderEffect.createBlurEffect(blurPx, blurPx, android.graphics.Shader.TileMode.CLAMP)
            // inner = blur applied first, outer = alpha threshold — the SVG filter order.
            renderEffect = android.graphics.RenderEffect.createColorFilterEffect(
                ColorMatrixColorFilter(GooThresholdMatrix).asAndroidColorFilter(),
                blur
            ).asComposeRenderEffect()
        }
    } else {
        this
    }
