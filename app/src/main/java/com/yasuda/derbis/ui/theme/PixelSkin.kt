package com.yasuda.derbis.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.domain.DerbisFontPreset
import com.yasuda.derbis.domain.*

/*
 * Pixel — the pink pixel skin, and the descendant of Nocturne 78.
 *
 * Nocturne 78 was a dark skin with one gold accent and serif headings. Pixel keeps the same
 * skeleton (one palette, one chrome pass, no per-screen forks) and every reference that used to
 * say Nocturne now says Pixel, but nothing about the look is shared: the ground is blush paper,
 * the ink is a deep plum, the accent is a rose that clears 4.5:1 on every surface below, and the
 * chrome is hard-edged. Corners are 0 dp, headings are monospace, and every surface is a flat
 * rectangle rather than a rounded card — there is no blur, no glass film and no glow.
 *
 * The palette stays light, so `isLight` is true and the colour scheme is built with
 * lightColorScheme. Anything that assumes a dark ground has to read `isLight` rather than
 * assume black.
 */

private val PixelPaper = Color(0xFFFFF0F6)

private val PixelInkDeep = Color(0xFF4A1230)

private val PixelRose = Color(0xFFE8257A)

internal val PixelPalette = DerbisThemes.cosmic.copy(
    id = "pixel",
    label = "Pixel",
    emoji = "♥",
    isLight = true,
    followsCover = false,
    followsMood = false,
    black = PixelPaper,
    ink = Color(0xFFFFFAFC),
    panel = Color(0xFFFFD6E8),
    panelSoft = Color(0xFFFFC2DE),
    cyan = PixelRose,
    blue = Color(0xFFD9468F),
    violet = Color(0xFFEC4899),
    pink = Color(0xFFFF66A8),
    orange = Color(0xFFF48FB1),
    text = PixelInkDeep,
    muted = Color(0xFF8A3B62),
    outline = Color(0xFFC94884)
)

val DerbisIsPixel: Boolean get() = DerbisActivePalette.id == PixelPalette.id

/**
 * A pixel skin has no corners. Every shape role is the same hard rectangle, so a card, a sheet,
 * a button and a dialog all share one edge.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal val PixelShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(0.dp),
    large = RoundedCornerShape(0.dp),
    extraLarge = RoundedCornerShape(0.dp),
    largeIncreased = RoundedCornerShape(0.dp),
    extraLargeIncreased = RoundedCornerShape(0.dp),
    extraExtraLarge = RoundedCornerShape(0.dp)
)

internal val PixelTypography = derbisTypographyFor(DerbisFontPreset.System).let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = PixelifyFont, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
        displayMedium = base.displayMedium.copy(fontFamily = PixelifyFont, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
        displaySmall = base.displaySmall.copy(fontFamily = PixelifyFont, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
        headlineLarge = base.headlineLarge.copy(fontFamily = PixelifyFont, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
        headlineMedium = base.headlineMedium.copy(fontFamily = PixelifyFont, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
        headlineSmall = base.headlineSmall.copy(fontFamily = PixelifyFont, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
        titleLarge = base.titleLarge.copy(fontFamily = PixelifyFont, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
        titleMedium = base.titleMedium.copy(fontFamily = PixelifyFont, fontWeight = FontWeight.Bold, letterSpacing = 0.1.sp),
        titleSmall = base.titleSmall.copy(fontFamily = PixelifyFont, fontWeight = FontWeight.Bold, letterSpacing = 0.1.sp),
        bodyLarge = base.bodyLarge.copy(fontFamily = PixelifyFont, fontWeight = FontWeight.Normal, letterSpacing = 0.1.sp),
        bodyMedium = base.bodyMedium.copy(fontFamily = PixelifyFont, fontWeight = FontWeight.Normal, letterSpacing = 0.1.sp),
        bodySmall = base.bodySmall.copy(fontFamily = PixelifyFont, fontWeight = FontWeight.Normal, letterSpacing = 0.2.sp),
        labelLarge = base.labelLarge.copy(fontFamily = PixelifyFont, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp),
        labelMedium = base.labelMedium.copy(fontFamily = PixelifyFont, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
        labelSmall = base.labelSmall.copy(fontFamily = PixelifyFont, fontWeight = FontWeight.Bold, letterSpacing = 1.0.sp)
    )
}

internal object PixelDesign {
    val artworkCorner = 0.dp
    val cardCorner = 0.dp
    val panelCorner = 0.dp
    val controlCorner = 0.dp

    val border = 2.dp
    val shadowOffset = 3.dp

    val variant = Color(0xFFFFB3D4)
    val shadowTint = Color(0xFFF48FB8)
    val bevelHighlight = Color(0xFFFFFFFF)
    val mintBadge = Color(0xFF14B8A6)
    val cottonCandy = Color(0xFFFF85B8)
    val vinylBody = Color(0xFF4A1230)
}

internal fun pixelMiniSettings(saved: DerbisMiniPlayerStudioSettings): DerbisMiniPlayerStudioSettings {
    val userTuning = saved.tunings[MiniPlayerStyle.Floating] ?: saved.activeTuning()
    val tuning = DerbisMiniPlayerStudioSettings.spec(MiniPlayerStyle.Floating).defaults.copy(
        cornerDp = 0, heightDp = 66, artworkDp = 44, shadow = 0, glow = 0,
        artworkShape = MiniArtworkShape.Square, progress = MiniProgressStyle.Line,
        buttons = MiniButtonStyle.Outlined, colorMode = MiniColorMode.Theme,
        background = userTuning.background,
        opacity = userTuning.opacity,
        mascotHead = userTuning.mascotHead,
        pixelCharm = userTuning.pixelCharm,
        motion = MiniMotion.Reduced,
        controls = userTuning.controls, showClose = userTuning.showClose
    )
    return saved.copy(style = MiniPlayerStyle.Floating, tunings = saved.tunings + (MiniPlayerStyle.Floating to tuning))
}

internal fun pixelNavSettings(saved: DerbisNavigationStudioSettings): DerbisNavigationStudioSettings {
    val tuning = saved.activeTuning().copy(
        cornerDp = 0, heightDp = 64, indicator = NavIndicator.None,
        background = NavBackground.Solid, colorSource = NavColorSource.Theme,
        surfaceTone = NavSurfaceTone.Auto, motion = NavMotion.Minimal,
        opacity = 100, inactiveAlpha = 100, labels = NavLabelMode.Always
    )
    return saved.copy(style = NavStyle.Minimal, tunings = saved.tunings + (NavStyle.Minimal to tuning))
}
