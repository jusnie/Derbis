package com.yasuda.derbis.ui.settings

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint

/**
 * Settings-only neutral chrome. Composite before desaturating so translucent badges,
 * animated switches, graphs and brand icons cannot leak the app's accent color.
 * No global palette mutation: leaving Settings restores the selected skin unchanged.
 * Dialogs have their own window and must apply this modifier to their own surface.
 */
internal fun Modifier.settingsMonochrome(): Modifier = drawWithCache {
    val paint = Paint().apply {
        colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    onDrawWithContent {
        val canvas = drawContext.canvas
        canvas.saveLayer(Rect(Offset.Zero, size), paint)
        try {
            drawContent()
        } finally {
            canvas.restore()
        }
    }
}
