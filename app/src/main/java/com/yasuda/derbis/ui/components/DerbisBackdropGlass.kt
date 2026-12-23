/*
 * Liquid Glass rendering for the Derbis Liquid Glass skin.
 *
 * The engine is Kyant0/backdrop v2.0.0 (Apache-2.0), vendored under this package
 * (see [com.yasuda.derbis.ui.components.backdrop]). The integration values and the
 * draw pipeline are adapted from EchoMusicApp/Echo-Music's GlassEffectConfig and
 * Modifier.liquidGlass (GPL-3.0), by way of kushagrasinghx/BitChord's LiquidGlass.kt
 * (GPL-3.0). Derbis is GPL-3.0-only, so the whole chain stays under the same terms.
 *
 * What this replaces: the previous hand-rolled RenderEffect pipeline sampled a
 * backdrop that only ever contained the atmospheric gradient, so every panel looked
 * like flat tinted glass. Here the page itself is recorded into a layer and every
 * glass surface samples it — real blur, vibrancy and lens refraction of the artwork
 * and text underneath, the way Apple's material behaves.
 */
package com.yasuda.derbis.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.yasuda.derbis.ui.components.backdrop.DerbisGlassSafety
import com.yasuda.derbis.ui.components.backdrop.drawBackdrop
import com.yasuda.derbis.ui.components.backdrop.backdrops.LayerBackdrop
import com.yasuda.derbis.ui.components.backdrop.backdrops.rememberLayerBackdrop
import com.yasuda.derbis.ui.components.backdrop.effects.blur
import com.yasuda.derbis.ui.components.backdrop.effects.colorControls
import com.yasuda.derbis.ui.components.backdrop.effects.lens
import com.yasuda.derbis.ui.components.backdrop.highlight.Highlight
import com.yasuda.derbis.ui.components.backdrop.highlight.HighlightElement
import com.yasuda.derbis.ui.GlassLensTier
import com.yasuda.derbis.ui.LocalDerbisGlassAccessibility
import com.yasuda.derbis.ui.LocalDerbisGlassTier
import com.yasuda.derbis.ui.components.backdrop.internal.ShapeProvider
import com.yasuda.derbis.ui.components.backdrop.shadow.Shadow

/**
 * The page layer every Liquid Glass surface samples. Null when the glass engine is
 * off — no skin selected, glass disabled, or the device cannot render it — and each
 * surface then falls back to its opaque material.
 */
val LocalDerbisAppBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

/**
 * The player deck's own artwork backdrop, recorded separately from the page:
 * the Liquid Glass reference player paints its full-bleed blurred-cover scene
 * here, and the press-and-hold droplet magnifies that recording — not the page
 * behind the player, which the droplet has no business revealing. Null outside
 * the glass skin.
 */
val LocalDerbisPlayerBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

/**
 * The backdrop pipeline needs [android.graphics.RenderEffect] on a
 * [android.graphics.RenderNode], which is Android 12 (API 31) and up.
 */
fun isBackdropGlassSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
    sdkInt >= Build.VERSION_CODES.S

/** Smoked Obsidian glass defaults: deep dark-tinted stealth glass, crisp 8dp blur, clean rim lens, zero rainbow fringe. */
private const val VIBRANCY_SATURATION = 1.30f
private const val LENS_BLUR_RADIUS_DP = 8f
private const val FROST_BLUR_RADIUS_DP = 12f
private const val LENS_HEIGHT_DP = 14f
private const val LENS_AMOUNT_DP = 28f
private const val PLAYER_CIRCLE_BLUR_DP = 8f
private const val PLAYER_CIRCLE_LENS_HEIGHT_DP = 8f
private const val PLAYER_CIRCLE_LENS_AMOUNT_DP = 16f

/**
 * Fraction of the surface resolution the backdrop is recorded and processed at on Full tier.
 * Higher resolution keeps refracted edges crisp through the convex lens instead of smearing.
 */
const val DERBIS_GLASS_RESOLUTION_SCALE = 0.66f

private fun backdropScaleForTier(tier: GlassLensTier): Float = when (tier) {
    GlassLensTier.Full -> DERBIS_GLASS_RESOLUTION_SCALE
    GlassLensTier.Balanced -> 0.45f
    GlassLensTier.Efficient -> 0.25f
}

/**
 * Records the page into [LocalDerbisAppBackdrop]. Only drawn when the glass skin is
 * active: recording a whole page into a layer that nothing samples is pure cost.
 */
@Composable
fun rememberDerbisAppBackdrop(enabled: Boolean, background: Color): LayerBackdrop? {
    if (!enabled || !isBackdropGlassSupported() || DerbisGlassSafety.disabled) return null
    return rememberLayerBackdrop(
        onDraw = {
            // Reaching this lambda means the GPU path is live for this process; the
            // crash guard uses that to decide whether a process death is worth
            // blaming on glass.
            DerbisGlassSafety.noteDrawn()
            // A layer records only what is drawn into it. Pages here paint no
            // background of their own, so without this floor the recording is
            // transparent and the glass has nothing to blur.
            drawRect(background)
            drawContent()
        }
    )
}

/**
 * Renders this composable as a Smoked Obsidian Liquid Glass surface sampling
 * [LocalDerbisAppBackdrop]: restrained vibrancy, crisp optical blur, clean convex lens
 * refraction without rainbow fringe, a razor-sharp silver specular rim, and deep smoked tint.
 *
 * Returns the receiver unchanged when no backdrop is available, so callers keep
 * their own opaque fallback for unsupported devices and for the low-transparency
 * accessibility settings.
 *
 * [shape] should be a [CornerBasedShape]; anything else keeps a plain frosted panel.
 */
@Composable
fun Modifier.derbisBackdropGlass(
    shape: CornerBasedShape,
    tint: Color = Color.Transparent,
    lensEnabled: Boolean = true,
    /** Optional accent used for the artwork bloom under the content (defaults off for callers without artwork). */
    bloom: Color? = null,
    /** Multiplier on the optical blur radius — bars and docks ask for a softer, smoother frost. */
    blurRadiusScale: Float = 1f,
    /** Multiplier on the smoked tint — lower values give clearer, more see-through glass. */
    smokeScale: Float = 1f,
    /** Whether to draw the specular rim stroke along the shape edge. */
    rimBorder: Boolean = true
): Modifier {
    val backdrop = LocalDerbisAppBackdrop.current
        ?.takeUnless { DerbisGlassSafety.disabled }
        ?: return this
    val density = LocalDensity.current
    val tier = LocalDerbisGlassTier.current
    val accessibility = LocalDerbisGlassAccessibility.current
    val scale = backdropScaleForTier(tier)
    val showLens = lensEnabled &&
        tier != GlassLensTier.Efficient &&
        !accessibility.increasedContrast &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val blurDp = if (showLens) LENS_BLUR_RADIUS_DP else FROST_BLUR_RADIUS_DP
    val blurPx = with(density) { blurDp.dp.toPx() } * scale * blurRadiusScale
    val lensHeightPx = with(density) { LENS_HEIGHT_DP.dp.toPx() } * scale
    val lensAmountPx = with(density) { LENS_AMOUNT_DP.dp.toPx() } * scale
    val surfaceTint = tint.takeIf { it.alpha > 0f }
    val isLight = com.yasuda.derbis.ui.theme.DerbisActivePalette.isLight

    val prominentRim = lensEnabled
    val sheen = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to Color.White.copy(alpha = if (prominentRim) 0.54f else 0.36f),
            0.24f to Color.White.copy(alpha = if (prominentRim) 0.14f else 0.09f),
            0.64f to Color.White.copy(alpha = 0.04f),
            1.0f to Color.White.copy(alpha = if (prominentRim) 0.18f else 0.12f)
        )
    )
    val glow = bloom?.takeIf { it.alpha > 0f }
    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            colorControls(saturation = VIBRANCY_SATURATION)
            blur(blurPx)
            if (showLens) {
                lens(
                    refractionHeight = lensHeightPx,
                    refractionAmount = lensAmountPx,
                    depthEffect = true,
                    chromaticAberration = false
                )
            }
        },
        highlight = { Highlight.Default },
        shadow = {
            val radius = if (prominentRim) 20.dp else 12.dp
            val offset = DpOffset(0.dp, if (prominentRim) 10.dp else 5.dp)
            val strength = when {
                isLight -> 0.12f
                prominentRim -> 0.62f
                else -> 0.42f
            }
            Shadow(radius = radius, offset = offset, color = Color.Black.copy(alpha = strength))
        },
        onDrawSurface = {
            if (!isLight && smokeScale > 0f) {
                drawRect(
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFF0A0C14).copy(alpha = (if (prominentRim) 0.46f else 0.52f) * smokeScale),
                            0.55f to Color(0xFF07080E).copy(alpha = (if (prominentRim) 0.54f else 0.60f) * smokeScale),
                            1.0f to Color(0xFF05060B).copy(alpha = (if (prominentRim) 0.64f else 0.68f) * smokeScale)
                        )
                    ),
                    size = size
                )
            }
            if (surfaceTint != null && smokeScale > 0f) {
                drawRect(color = surfaceTint.copy(alpha = surfaceTint.alpha * smokeScale), size = size)
            }
            if (glow != null && size.maxDimension > 1f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glow.copy(alpha = 0.14f),
                            glow.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.16f),
                        radius = (size.maxDimension * 0.78f).coerceAtLeast(1f)
                    ),
                    size = size
                )
            }
            drawRect(
                brush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = if (prominentRim) 0.10f else 0.07f),
                        0.28f to Color.White.copy(alpha = 0.02f),
                        0.54f to Color.Transparent
                    )
                ),
                size = size
            )
        },
        backdropScale = scale
    ).then(
        if (rimBorder) Modifier.border(1.dp, sheen, shape) else Modifier
    )
}

/**
 * Smoked Obsidian refractive glass for the player's icon buttons: crisp 8dp blur, subtle
 * convex lens on API 33+ without rainbow fringe, dark smoked tint, and sharp silver rim.
 */
@Composable
fun Modifier.derbisPlayerFrostCircle(): Modifier {
    val obsidian = com.yasuda.derbis.ui.theme.DerbisIsLiquidGlass
    val backdrop = LocalDerbisPlayerBackdrop.current
        ?.takeUnless { DerbisGlassSafety.disabled }
    if (backdrop == null) {
        return this
            .clip(CircleShape)
            .background(if (obsidian) Color(0xFF07080E).copy(alpha = 0.62f) else Color.White.copy(alpha = 0.28f))
            .border(1.dp, Color.White.copy(alpha = if (obsidian) 0.34f else 0.50f), CircleShape)
    }
    val density = LocalDensity.current
    val tier = LocalDerbisGlassTier.current
    val accessibility = LocalDerbisGlassAccessibility.current
    val scale = if (obsidian) backdropScaleForTier(tier) else if (tier == GlassLensTier.Efficient) 0.25f else DERBIS_GLASS_RESOLUTION_SCALE
    val blurPx = with(density) { (if (obsidian) PLAYER_CIRCLE_BLUR_DP else 14f).dp.toPx() } * scale
    val showLens = obsidian &&
        tier != GlassLensTier.Efficient &&
        !accessibility.increasedContrast &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val lensHeightPx = with(density) { PLAYER_CIRCLE_LENS_HEIGHT_DP.dp.toPx() } * scale
    val lensAmountPx = with(density) { PLAYER_CIRCLE_LENS_AMOUNT_DP.dp.toPx() } * scale
    val rim = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to Color.White.copy(alpha = 0.54f),
            0.35f to Color.White.copy(alpha = 0.14f),
            1.0f to Color.White.copy(alpha = 0.22f)
        )
    )
    return drawBackdrop(
        backdrop = backdrop,
        shape = { CircleShape },
        effects = {
            colorControls(saturation = if (obsidian) VIBRANCY_SATURATION else 1.6f)
            blur(blurPx)
            if (showLens) {
                lens(
                    refractionHeight = lensHeightPx,
                    refractionAmount = lensAmountPx,
                    depthEffect = true,
                    chromaticAberration = false
                )
            }
        },
        highlight = if (obsidian) ({ Highlight.Default }) else null,
        shadow = null,
        onDrawSurface = {
            if (obsidian) {
                drawRect(Color(0xFF07080E).copy(alpha = 0.48f))
                drawRect(
                    Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White.copy(alpha = 0.16f),
                            0.36f to Color.White.copy(alpha = 0.04f),
                            0.68f to Color.Transparent
                        )
                    )
                )
            } else {
                drawRect(Color.White.copy(alpha = 0.28f))
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.55f),
                        0.3f to Color.White.copy(alpha = 0.12f),
                        0.62f to Color.Transparent
                    )
                )
            }
        },
        backdropScale = scale
    ).then(
        if (obsidian) Modifier.border(1.dp, rim, CircleShape)
        else Modifier.border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
    )
}

/**
 * Chrome-strength glass for bars, docks and panels: samples the page backdrop with the
 * full BitChord recipe when the Liquid Glass skin is active, and otherwise falls through
 * to the caller's own frosted or solid material.
 *
 * Wrapped in [composed] because the call sites are plain `Modifier` extensions.
 */
fun Modifier.derbisChromeGlass(
    shape: Shape,
    tint: Color,
    fallback: Modifier,
    /** Artwork accent for the bloom wash, when the caller has it. Bars and docks pass the
     *  dominant artwork colour; panels pass null and draw their own bloom. */
    bloom: Color? = null,
    /** Multiplier on the optical blur radius — bars and docks ask for a softer, smoother frost. */
    blurRadiusScale: Float = 1f,
    /** Multiplier on the smoked tint — lower values give clearer, more see-through glass. */
    smokeScale: Float = 1f,
    /** Whether to draw the specular rim stroke along the shape edge. */
    rimBorder: Boolean = true
): Modifier = composed {
    val backdropShape = shape as? CornerBasedShape
    if (backdropShape != null && LocalDerbisAppBackdrop.current != null) {
        this.derbisBackdropGlass(
            shape = backdropShape,
            tint = tint,
            bloom = bloom,
            blurRadiusScale = blurRadiusScale,
            smokeScale = smokeScale,
            rimBorder = rimBorder
        )
    } else {
        this.then(fallback)
    }
}

/** BitChord's edge hairline, drawn where the glass rim itself is not rendered. */
internal val DerbisGlassEdgeWidth = 0.5.dp

internal fun derbisGlassEdgeColor(isLight: Boolean): Color =
    if (isLight) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.10f)

/**
 * The Taurus optical substrate, drawn locally by every lightweight glass surface.
 *
 * The iOS material never samples the page: each surface paints its own small "field" (the skin
 * atmosphere plus the accent ramps), films it and rims it. This is the Android twin of that
 * substrate, used wherever a surface cannot or must not sample the recorded page layer — inside
 * a recorded page, on Android 11 and older, in the cheap tiers. The blooms are soft by
 * construction (large radial gradients), so no blur pass is required and the cost stays a single
 * draw pass.
 *
 * Layer order mirrors the iOS material: base, field blooms, caller film, content, sheen.
 */
private object DerbisOpticalSubstrate {
    // The cool spectral refraction ramp of the Liquid Glass skin (night pair / light pair).
    val accentDark = Color(0xFF38BDF8)    // nightStart (iOS liquidGlass accent)
    val accentLight = Color(0xFF007B9B)   // lightStart
    val secondaryDark = Color(0xFF818CF8)  // nightEnd (iOS liquidGlass secondaryAccent)
    val secondaryLight = Color(0xFF5E5CC6) // lightEnd

    val baseDark = Color(0xFF080A10)
    // iOS light field paints pure white underneath the blooms; kept here for parity.
    val baseLight = Color(0xFFFFFFFF)

    fun base(isLight: Boolean): Color = if (isLight) baseLight else baseDark
    fun accent(isLight: Boolean): Color = if (isLight) accentLight else accentDark
    fun secondary(isLight: Boolean): Color = if (isLight) secondaryLight else secondaryDark
}

private fun pathOf(outline: Outline): Path = when (outline) {
    is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
    is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
    is Outline.Generic -> outline.path
}

/**
 * BitChord's lightweight glass, rebuilt to the Taurus optical recipe: a locally-drawn field
 * (base + two accent blooms), the caller's film, the ceiling sheen above the content and, when
 * [rim] is set, the dispersed lens-band fringe and the directional [Highlight] — with no sample
 * of the page behind. This is what a content row, a card or a control draws when it must not
 * sample the layer it is being recorded into, and what every surface draws when the backdrop
 * engine cannot run at all (Android 11 and older, high-contrast materials).
 */
fun Modifier.derbisLightweightGlass(
    shape: Shape,
    fill: Color,
    rim: Boolean = false,
    hairline: Boolean = true
): Modifier {
    val corner = shape as? CornerBasedShape
    val isLight = com.yasuda.derbis.ui.theme.DerbisActivePalette.isLight
    val base = DerbisOpticalSubstrate.base(isLight)
    val accent = DerbisOpticalSubstrate.accent(isLight)
    val secondary = DerbisOpticalSubstrate.secondary(isLight)
    return this
        .clip(shape)
        .drawWithContent {
            // Base: the near-black pane the field is lit on top of.
            drawRect(base)
            if (size.maxDimension > 1f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.20f),
                            accent.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(0f, 0f),
                        radius = (size.maxDimension * 0.92f).coerceAtLeast(1f)
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            secondary.copy(alpha = 0.17f),
                            secondary.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 1.08f, size.height * 1.12f),
                        radius = (size.maxDimension * 0.86f).coerceAtLeast(1f)
                    )
                )
                if (rim) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                secondary.copy(alpha = 0.11f),
                                Color.Transparent
                            ),
                            center = Offset(0f, size.height * 1.1f),
                            radius = (size.maxDimension * 0.7f).coerceAtLeast(1f)
                        )
                    )
                }
            }
            // Film: the caller's tint sits over the field and under the content.
            drawRect(fill)
            drawContent()
            // Sheen: the short light a ceiling throws across the upper third of a pane.
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = if (rim) 0.15f else 0.10f),
                    0.26f to Color.White.copy(alpha = 0.03f),
                    0.52f to Color.Transparent
                )
            )
        }
        .then(
            if (rim) {
                Modifier.drawWithContent {
                    drawContent()
                    val outline = shape.createOutline(size, layoutDirection, this)
                    val fringe = pathOf(outline)
                    val stroke = 1.4.dp.toPx()
                    val shift = 0.7.dp.toPx()
                    // Two sub-pixel-offset gradient strokes split the accent into its colour
                    // fringes — the refraction cue a flat fill can never imitate.
                    withTransform({ translate(shift, 0f) }) {
                        drawPath(
                            fringe,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.30f),
                                    Color.White.copy(alpha = 0.14f),
                                    secondary.copy(alpha = 0.24f)
                                ),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height)
                            ),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke),
                            blendMode = BlendMode.Plus
                        )
                    }
                    withTransform({ translate(-shift, 0f) }) {
                        drawPath(
                            fringe,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    secondary.copy(alpha = 0.22f),
                                    Color.White.copy(alpha = 0.10f),
                                    accent.copy(alpha = 0.26f)
                                ),
                                start = Offset(size.width, size.height),
                                end = Offset.Zero
                            ),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke),
                            blendMode = BlendMode.Plus
                        )
                    }
                }
            } else {
                Modifier
            }
        )
        .then(
            if (rim && corner != null) {
                HighlightElement(
                    shapeProvider = ShapeProvider { corner },
                    highlight = { Highlight.Default }
                )
            } else {
                Modifier
            }
        )
        .then(
            if (hairline) Modifier.border(DerbisGlassEdgeWidth, derbisGlassEdgeColor(isLight), shape) else Modifier
        )
}


internal fun defaultGlassSurfaceTint(isLight: Boolean): Color =
    if (isLight) {
        Color.White.copy(alpha = 0.34f)
    } else {
        Color.White.copy(alpha = 0.08f)
    }
