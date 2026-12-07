package com.yasuda.derbis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.yasuda.derbis.ui.components.backdrop.backdrops.LayerBackdrop
import com.yasuda.derbis.ui.components.backdrop.drawBackdrop
import com.yasuda.derbis.ui.components.backdrop.effects.blur
import com.yasuda.derbis.ui.components.backdrop.effects.colorControls
import com.yasuda.derbis.ui.components.backdrop.effects.lens

/** Owned by the artist destination, never gated on the selected app skin. */
internal val LocalArtistGlassBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

/** Samples the recorded scene, not the button content. White/neutral material only:
 * album palettes never tint the film, rim or text. Older/reduced-effects devices
 * get an explicit non-blurred fallback rather than blurring their labels.
 */
@Composable
internal fun Modifier.artistWhiteGlass(prominent: Boolean = false): Modifier {
    val backdrop = LocalArtistGlassBackdrop.current
    val highContrast = LocalDerbisGlassAccessibility.current.increasedContrast
    val rim = Brush.linearGradient(listOf(
        Color.White.copy(alpha = 0.8f), Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.45f)
    ))
    val base = if (backdrop == null || highContrast) {
        this.clip(CircleShape).background(
            if (highContrast) Color(0xFF343437) else Color.White.copy(alpha = if (prominent) 0.38f else 0.24f)
        )
    } else {
        val scale = 0.33f
        val density = LocalDensity.current
        val frost = with(density) { 18.dp.toPx() } * scale
        val refraction = with(density) { 10.dp.toPx() } * scale
        val lensAllowed = LocalDerbisGlassTier.current != GlassLensTier.Efficient
        this.drawBackdrop(
            backdrop = backdrop,
            shape = { CircleShape },
            effects = {
                colorControls(saturation = 0f)
                blur(frost)
                if (lensAllowed) lens(refractionHeight = refraction, refractionAmount = refraction * 0.5f)
            },
            highlight = null,
            shadow = null,
            onDrawSurface = {
                drawRect(Color.White.copy(alpha = if (prominent) 0.32f else 0.18f))
                drawRect(Brush.verticalGradient(listOf(
                    Color.White.copy(alpha = 0.24f), Color.Transparent, Color.White.copy(alpha = 0.05f)
                )))
            },
            backdropScale = scale
        )
    }
    return base.border(1.dp, rim, CircleShape)
}
