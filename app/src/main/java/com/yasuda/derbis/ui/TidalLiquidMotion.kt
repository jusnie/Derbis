package com.yasuda.derbis.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.sin

/** A traveling displacement, zero at both ends; no scale, opacity or idle animation. */
internal fun tidalLiquidDisplacement(y: Float, progress: Float): Float {
    if (progress <= 0f || progress >= 1f) return 0f
    val envelope = sin(PI * progress).toFloat()
    return sin(y * PI * 2 - progress * PI * 3).toFloat() * envelope
}

/** Deform only the gray selection background, never glyphs, hit areas or layout. */
internal fun Modifier.tidalLiquidWave(progress: () -> Float, amplitude: Float = 3.2f): Modifier = drawWithContent {
    val phase = progress()
    if (phase <= 0f || phase >= 1f) {
        drawContent()
    } else {
        val bands = 32
        val bandHeight = size.height / bands
        repeat(bands) { band ->
            val top = band * bandHeight
            clipRect(left = -size.width, top = top, right = size.width * 2, bottom = top + bandHeight) {
                translate(left = tidalLiquidDisplacement((band + 0.5f) / bands, phase) * amplitude * density) {
                    this@drawWithContent.drawContent()
                }
            }
        }
    }
}
