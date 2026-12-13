package com.yasuda.derbis.ui.player

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import com.yasuda.derbis.ui.playerContrastRatio
import com.yasuda.derbis.ui.theme.TidalDesign

internal const val TidalMutedContentAlpha = 0.78f

/** Preserve the cover tone, darkening only as much as readable text and button fills need. */
internal fun tidalPlayerCanvas(artwork: Color): Color {
    val opaque = (if (artwork == Color.Unspecified) Color(0xFF171717) else artwork).copy(alpha = 1f)
    fun readable(canvas: Color): Boolean {
        val button = Color.White.copy(alpha = 0.12f).compositeOver(canvas)
        val muted = TidalDesign.white.copy(alpha = TidalMutedContentAlpha).compositeOver(canvas)
        return playerContrastRatio(TidalDesign.white, button) >= 4.5f &&
            playerContrastRatio(muted, canvas) >= 4.5f
    }
    if (readable(opaque)) return opaque
    var low = 0f
    var high = 1f
    repeat(16) {
        val middle = (low + high) / 2f
        if (readable(lerp(opaque, Color.Black, middle))) high = middle else low = middle
    }
    return lerp(opaque, Color.Black, high).copy(alpha = 1f)
}
