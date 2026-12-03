package com.yasuda.derbis.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.Locale

internal val TorqueRiseShape = androidx.compose.foundation.shape.GenericShape { size, _ ->
    moveTo(0f, size.height * 0.56f)
    lineTo(size.width, size.height * 0.34f)
    lineTo(size.width, size.height)
    lineTo(0f, size.height)
    close()
}

internal val TorqueStripShape = androidx.compose.foundation.shape.GenericShape { size, _ ->
    moveTo(0f, size.height * 0.74f)
    lineTo(size.width, size.height * 0.62f)
    lineTo(size.width, size.height)
    lineTo(0f, size.height)
    close()
}

internal object SkinChrome {
    val active: Boolean get() = DerbisSkinManagesLayout
    val outerCorner: Dp get() = if (DerbisIsYouTubeMusic) YouTubeMusicDesign.chipCorner else if (DerbisIsAppleMusic) AppleMusicDesign.cornerL else if (DerbisIsPrism) PrismDesign.surfaceCorner else PixelDesign.cardCorner
    val innerCorner: Dp get() = if (DerbisIsPixel || DerbisIsAppleMusic) 0.dp else if (DerbisIsYouTubeMusic) YouTubeMusicDesign.artworkCorner else if (DerbisIsPrism) PrismDesign.controlCorner.coerceAtMost(6.dp) else 2.dp
    val fieldShape: Shape get() = RoundedCornerShape(if (DerbisIsPrism) PrismDesign.controlCorner else PixelDesign.controlCorner)
    val chipShape: Shape get() = when {
        DerbisIsYouTubeMusic -> YouTubeMusicDesign.chipShape
        DerbisIsTorque -> RoundedCornerShape(2.dp)
        DerbisIsPrism -> CircleShape
        else -> RoundedCornerShape(PixelDesign.controlCorner)
    }
    val iconShape: Shape get() = if (DerbisIsAppleMusic) RoundedCornerShape(AppleMusicDesign.cornerM) else if (DerbisIsPrism) PrismDesign.cut(PrismDesign.controlCorner) else RoundedCornerShape(PixelDesign.controlCorner)
    val iconBackground: Color get() = when {
        DerbisIsYouTubeMusic -> Color.Transparent
        DerbisIsAppleMusic -> AppleMusicDesign.accent
        DerbisIsTorque || DerbisIsIvory || DerbisIsSpotify -> Color.Transparent
        DerbisIsPrism -> PrismAccent.Tint
        DerbisIsPixel -> PixelPalette.ink
        else -> DerbisPanelSoft
    }
    val iconTint: Color get() = if (DerbisIsAppleMusic || DerbisIsYouTubeMusic) Color.White else if (DerbisIsTorque || DerbisIsIvory || DerbisIsSpotify || DerbisIsPixel) DerbisText else DerbisCyan
    val chipSelectedContainer: Color get() = when {
        DerbisIsYouTubeMusic -> Color.White
        DerbisIsAppleMusic -> AppleMusicDesign.accent
        DerbisIsTorque -> DerbisActivePalette.blue
        DerbisIsIvory -> IvoryDesign.ink
        DerbisIsSpotify -> SpotifyDesign.green
        DerbisIsPrism -> PrismAccent.Tint
        DerbisIsPixel -> PixelPalette.cyan
        else -> Color.Transparent
    }
    val chipSelectedContent: Color get() = if (DerbisIsYouTubeMusic) Color.Black else if (DerbisIsTorque || DerbisIsAppleMusic) Color.White else if (DerbisIsSpotify) Color.Black else if (DerbisIsIvory) IvoryDesign.onInk else if (DerbisIsPixel) PixelPalette.ink else DerbisCyan
    val labelsUppercase: Boolean get() = DerbisIsPixel || DerbisIsTorque

    fun label(text: String, locale: Locale): String = if (labelsUppercase) text.uppercase(locale) else text
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SkinSwitch(checked: Boolean, modifier: Modifier = Modifier) {
    // The Liquid Glass pill animates with the reference's --e spring (.3,1.5,.45,1) over
    // 350ms; the other skins keep the motion-scheme spatial spec.
    val liquidGlass = DerbisIsLiquidGlass
    val spec = if (liquidGlass) {
        tween<Float>(durationMillis = 350, easing = LiquidGlassToggle)
    } else {
        MaterialTheme.motionScheme.defaultSpatialSpec()
    }
    val travel by animateFloatAsState(if (checked) 1f else 0f, spec, label = "skin-switch")
    val accent = if (DerbisIsTorque) DerbisActivePalette.blue else DerbisCyan
    val (width, height) = skinSwitchDimensions()
    Canvas(modifier.size(width = width, height = height)) {
        drawSkinSwitch(checked, travel, accent, DerbisMuted)
    }
}

private fun skinSwitchDimensions(): Pair<Dp, Dp> = when {
    DerbisIsLiquidGlass -> 50.dp to 30.dp
    DerbisIsPixel -> 38.dp to 20.dp
    DerbisIsAppleMusic -> 51.dp to 31.dp
    DerbisIsYouTubeMusic -> 40.dp to 24.dp
    else -> 52.dp to 26.dp
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSkinSwitch(
    checked: Boolean,
    travel: Float,
    accent: Color,
    idle: Color
) {
    val stroke = 1.5.dp.toPx()
    val inset = 3.dp.toPx()
    when {
        DerbisIsLiquidGlass -> drawLiquidGlassSwitch(travel)
        DerbisIsPixel -> drawPixelSwitch(checked, travel)
        DerbisIsTorque -> drawTorqueSwitch(checked, travel, accent, idle, stroke, inset)
        DerbisIsIvory -> drawIvorySwitch(travel, IvoryDesign.ink, IvoryDesign.onInk, idle, stroke)
        DerbisIsSpotify -> drawSpotifySwitch(travel)
        DerbisIsAppleMusic -> drawAppleMusicSwitch(travel)
        DerbisIsYouTubeMusic -> drawYouTubeMusicSwitch(travel)
        else -> drawRectangularSwitch(checked, travel, accent, idle, stroke, inset)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPixelSwitch(checked: Boolean, travel: Float) {
    val p = PixelPalette
    val border = 2.dp.toPx()
    val w = size.width
    val h = size.height
    drawRect(color = if (checked) p.cyan else p.black, size = Size(w, h))
    drawRect(
        color = if (checked) p.cyan else p.text,
        topLeft = Offset(border / 2f, border / 2f),
        size = Size(w - border, h - border),
        style = Stroke(width = border)
    )
    val knob = 12.dp.toPx()
    val pad = (h - knob) / 2f
    val x = pad + (w - knob - pad * 2f) * travel
    drawRect(
        color = if (checked) p.ink else p.text,
        topLeft = Offset(x, pad),
        size = Size(knob, knob)
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTorqueSwitch(checked: Boolean, travel: Float, accent: Color, idle: Color, stroke: Float, inset: Float) {
    val w = size.width
    val h = size.height
    val slant = h * 0.45f
    val track = Path().apply {
        moveTo(slant, 0f); lineTo(w, 0f); lineTo(w - slant, h); lineTo(0f, h); close()
    }
    if (checked) drawPath(track, accent.copy(alpha = 0.25f))
    drawPath(track, if (checked) accent else idle, style = Stroke(stroke))
    val thumbWidth = w * 0.46f
    val x = slant * 0.25f + (w - thumbWidth - slant * 0.5f) * travel
    val thumb = Path().apply {
        moveTo(x + slant, inset); lineTo(x + thumbWidth, inset)
        lineTo(x + thumbWidth - slant, h - inset); lineTo(x, h - inset); close()
    }
    drawPath(thumb, if (checked) accent else idle)

}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLiquidGlassSwitch(travel: Float) {
    // The mock's .sw: 50x30, radius 15, off rgba(255,255,255,.18), on #3bb8ff
    // (.dsp .dr .sw.on), 24px white knob sliding 20px, 3px inset, .35s var(--sp).
    val h = size.height
    val radius = CornerRadius(h / 2)
    drawRoundRect(lerp(Color.White.copy(alpha = 0.18f), LiquidGlassOnAccent, travel), cornerRadius = radius)
    val knob = 24.dp.toPx()
    val inset = 3.dp.toPx()
    val x = inset + (size.width - knob - inset * 2) * travel
    // .sw i box-shadow: 0 2px 6px rgba(0,0,0,.3)
    drawCircle(Color.Black.copy(alpha = 0.30f), knob / 2, Offset(x + knob / 2, h / 2 + 2.dp.toPx()))
    drawCircle(Color.White, knob / 2, Offset(x + knob / 2, h / 2))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawIvorySwitch(travel: Float, ink: Color, onInk: Color, idle: Color, stroke: Float) {
    val radius = CornerRadius(size.height / 2)
    drawRoundRect(ink.copy(alpha = travel), cornerRadius = radius)
    drawRoundRect(androidx.compose.ui.graphics.lerp(idle.copy(alpha = 0.6f), ink, travel), cornerRadius = radius, style = Stroke(stroke))
    val dot = size.height * 0.16f + size.height * 0.06f * travel
    val x = size.height / 2 + (size.width - size.height) * travel
    drawCircle(androidx.compose.ui.graphics.lerp(idle, onInk, travel), dot, Offset(x, size.height / 2))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawAppleMusicSwitch(travel: Float) {
    val trackHeight = size.height
    drawRoundRect(
        androidx.compose.ui.graphics.lerp(AppleMusicDesign.secondaryFill, AppleMusicSystemGreen, travel),
        cornerRadius = CornerRadius(trackHeight / 2)
    )
    val radius = trackHeight / 2 - 2.dp.toPx()
    val x = trackHeight / 2 + (size.width - trackHeight) * travel
    drawCircle(Color.Black.copy(alpha = 0.10f), radius + 0.6.dp.toPx(), Offset(x, size.height / 2 + 1.dp.toPx()))
    drawCircle(Color.White, radius, Offset(x, size.height / 2))
}

private val AppleMusicSystemGreen = Color(0xFF11D964)

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawYouTubeMusicSwitch(travel: Float) {
    val trackHeight = 14.dp.toPx()
    val thumb = 10.dp.toPx()
    val top = (size.height - trackHeight) / 2f
    val trackColor = androidx.compose.ui.graphics.lerp(YouTubeMusicDesign.textTertiary, Color.White.copy(alpha = 0.5f), travel)
    val thumbColor = androidx.compose.ui.graphics.lerp(YouTubeMusicDesign.textSecondary, Color.White, travel)
    drawRoundRect(trackColor, androidx.compose.ui.geometry.Offset(thumb, top), androidx.compose.ui.geometry.Size(size.width - thumb * 2f, trackHeight), androidx.compose.ui.geometry.CornerRadius(trackHeight / 2f))
    drawCircle(thumbColor, thumb, androidx.compose.ui.geometry.Offset(thumb + (size.width - thumb * 2f) * travel, size.height / 2f))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSpotifySwitch(travel: Float) {
    val trackHeight = size.height * 0.8f
    val top = (size.height - trackHeight) / 2
    drawRoundRect(
        androidx.compose.ui.graphics.lerp(SpotifyDesign.faint, SpotifyDesign.green, travel),
        Offset(0f, top), androidx.compose.ui.geometry.Size(size.width, trackHeight), CornerRadius(trackHeight / 2)
    )
    val radius = trackHeight / 2 - 2.dp.toPx()
    val x = trackHeight / 2 + (size.width - trackHeight) * travel
    drawCircle(androidx.compose.ui.graphics.lerp(SpotifyDesign.subdued, Color.White, travel), radius, Offset(x, size.height / 2))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawRectangularSwitch(checked: Boolean, travel: Float, accent: Color, idle: Color, stroke: Float, inset: Float) {
    val w = size.width
    val h = size.height
    val radius = CornerRadius(3.dp.toPx())
    if (checked) drawRoundRect(accent.copy(alpha = 0.22f), cornerRadius = radius)
    drawRoundRect(if (checked) accent else idle, cornerRadius = radius, style = Stroke(stroke))
    val thumb = h - inset * 2
    val x = inset + (w - thumb - inset * 2) * travel
    drawRoundRect(if (checked) accent else idle, Offset(x, inset), Size(thumb, thumb), CornerRadius(2.dp.toPx()))
}
