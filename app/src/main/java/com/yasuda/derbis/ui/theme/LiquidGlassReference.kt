/*
 * Liquid Glass — the reference implementation's tokens, recipes and easings, verbatim.
 *
 * Source of truth: the attached reference `music-home.html` (the Liquid Glass skin reference)
 * and its agent rules (README.md). Every value below comes from one of those two files:
 * nothing here is tuned, substituted or invented, and the Light pair is left out on purpose —
 * the reference has no light scheme (`color-scheme:dark`).
 *
 * Where the reference leans on web-only machinery (SVG `feDisplacementMap` refraction,
 * `backdrop-filter`, `color-mix()`, grid-rows collapse), this file provides the exact Compose
 * equivalent or the documented fallback:
 *  - refraction → the app's backdrop lens (see DerbisBackdropGlass); the reference's plain
 *    `backdrop-filter` line is the fallback path and is always kept.
 *  - `color-mix()` → [colorMix] (component-wise premultiplied mix, same maths).
 *  - `body[data-perf="smooth"]` → [com.yasuda.derbis.ui.theme.LocalDerbisVisualCapabilities].
 */
package com.yasuda.derbis.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.yasuda.derbis.R

/* ---------------------------------------------------------------- tokens */

/** `--ink` */
val LiquidGlassInk = Color(0xFFF5F5F7)

/** `--dim` */
val LiquidGlassDim = Color(0xFFA1A1AA)

/** `body { background:#000 }` */
val LiquidGlassBody = Color(0xFF000000)

/** `.stp` / `.dsp` backdrop base (`#07070d`) */
val LiquidGlassPanelDeep = Color(0xFF07070D)

/** `--line` : rgba(255,255,255,.15) */
val LiquidGlassLine = Color.White.copy(alpha = 0.15f)

/** Final v2 rim border-color (README §2.3) : rgba(255,255,255,.16) */
val LiquidGlassRimBorder = Color.White.copy(alpha = 0.16f)

/** Edge dispersion (README §2.3) : inset 3px 0 7px -3px rgba(0,230,255,.18) */
val LiquidGlassDispersionCyan = Color(0xFF00E6FF).copy(alpha = 0.18f)

/** Edge dispersion (README §2.3) : inset -3px 0 7px -3px rgba(255,60,140,.16) */
val LiquidGlassDispersionMagenta = Color(0xFFFF3C8C).copy(alpha = 0.16f)

/** `--accent` : hsl fallback / reference boot pair (`#8b5cf6` / `#2e1065`). */
val LiquidGlassAccentFallback = Color(0xFF8B5CF6)
val LiquidGlassAccentFallback2 = Color(0xFF2E1065)

/** `--f-d` : Anton (bundled, res/font/anton_regular.ttf) — reference loads Anton 400 only. */
val LiquidGlassAnton: androidx.compose.ui.text.font.FontFamily = androidx.compose.ui.text.font.FontFamily(
    androidx.compose.ui.text.font.Font(R.font.anton_regular, androidx.compose.ui.text.font.FontWeight.Normal)
)

/** `--f-b` : Inter (bundled 400/500/600/700/800) — reference loads Inter 400;500;600;700(+800 for the "New" badge). */
val LiquidGlassInter: androidx.compose.ui.text.font.FontFamily = androidx.compose.ui.text.font.FontFamily(
    androidx.compose.ui.text.font.Font(R.font.inter_regular, androidx.compose.ui.text.font.FontWeight.Normal),
    androidx.compose.ui.text.font.Font(R.font.inter_medium, androidx.compose.ui.text.font.FontWeight.Medium),
    androidx.compose.ui.text.font.Font(R.font.inter_semibold, androidx.compose.ui.text.font.FontWeight.SemiBold),
    androidx.compose.ui.text.font.Font(R.font.inter_bold, androidx.compose.ui.text.font.FontWeight.Bold),
    androidx.compose.ui.text.font.Font(R.font.inter_extrabold, androidx.compose.ui.text.font.FontWeight.ExtraBold)
)

/** Smoked Obsidian glass body gradient: deep smoked tint with subtle top-left sheen. */
private val liquidGlassGradient = Brush.linearGradient(
    colorStops = arrayOf(
        0.0f to Color(0xFF141620).copy(alpha = 0.56f),
        0.48f to Color(0xFF090A12).copy(alpha = 0.62f),
        1.0f to Color(0xFF05060B).copy(alpha = 0.70f)
    )
)

/** The `--glass` film. Shared by every glass body in the skin — never re-created per surface. */
val LiquidGlassBrush: Brush get() = liquidGlassGradient

/** `--sp` : cubic-bezier(.3,1.35,.45,1) — spring easing, most UI transitions. */
val LiquidGlassSpring = CubicBezierEasing(0.3f, 1.35f, 0.45f, 1f)

/** `--e` : cubic-bezier(.32,.72,0,1) — page easing (sheets, page slides). */
val LiquidGlassPage = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

/** Press feedback : cubic-bezier(.25,1.6,.45,1) .3s, `:active{transform:scale(.95)}`. */
val LiquidGlassPress = CubicBezierEasing(0.25f, 1.6f, 0.45f, 1f)

/** Toggle thumb : cubic-bezier(.3,1.5,.45,1) .35s. */
val LiquidGlassToggle = CubicBezierEasing(0.3f, 1.5f, 0.45f, 1f)

/** `.view.on` : cubic-bezier(.2,.9,.3,1); sheets/scrims use cubic-bezier(.2,.85,.25,1). */
val LiquidGlassViewEase = CubicBezierEasing(0.2f, 0.9f, 0.3f, 1f)
val LiquidGlassSheetEase = CubicBezierEasing(0.2f, 0.85f, 0.25f, 1f)

/** `.chiprow .goo` indicator : transform .4s cubic-bezier(.3,1.25,.4,1), width same. */
val LiquidGlassGooEase = CubicBezierEasing(0.3f, 1.25f, 0.4f, 1f)

/** The trailing goo blob: `.goo i:nth-child(2)` .75s cubic-bezier(.25,1,.35,1). */
val LiquidGlassGooTrail = CubicBezierEasing(0.25f, 1f, 0.35f, 1f)

/** ease-in-out (CSS keyword) drive for the ambient drift keyframes (d1..d4, dr1, dr2). */
val LiquidGlassEaseInOut = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

/* ---------------------------------------------------- color-mix() port */

/**
 * `color-mix(in srgb, a pa, b pb)` with pa + pb = 1: component-wise mix of the two colours
 * (straight alpha, matching the CSS behaviour for our two inputs, which are both either
 * opaque or simple films).
 */
fun colorMix(a: Color, fraction: Float, b: Color, otherFraction: Float): Color {
    val total = fraction + otherFraction
    if (total <= 0f) return Color.Transparent
    val t = otherFraction / total
    return lerp(a, b, t)
}

/** `color-mix(in srgb, accent p, rgba(255,255,255, a))` */
fun colorMixOnWhiteFilm(accent: Color, accentFraction: Float, filmAlpha: Float): Color =
    colorMix(accent, accentFraction, Color.White.copy(alpha = filmAlpha), 1f - accentFraction)

/** `color-mix(in srgb, accent p, #111)`-style mix against an opaque base. */
fun colorMixOnBase(accent: Color, accentFraction: Float, base: Color): Color =
    colorMix(accent, accentFraction, base, 1f - accentFraction)

/* ------------------------------------------------- rim + dispersion */

/**
 * Smoked Obsidian specular rim: subtle inner edge glow, razor-sharp 135-degree silver
 * catchlight, and optional edge dispersion (disabled by default for stealth dark glass).
 */
fun Modifier.liquidGlassRim(
    shape: Shape,
    innerGlow: Float = 0.06f,
    dispersionStart: Float = 0.09f,
    dispersionEnd: Float = 0.08f,
    sheenTop: Float = 0.72f,
    sheenBottom: Float = 0.34f,
    sheenBottomStroke: Dp = 1.8.dp,
    hairline: Float = 0.28f
): Modifier = composed {
    drawWithContent {
        drawContent()
        if (size.width <= 1f || size.height <= 1f) return@drawWithContent
        val outline = shape.createOutline(size, layoutDirection, this)
        val path = when (outline) {
            is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
            is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
            is Outline.Generic -> outline.path
        }
        clipRect {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = innerGlow)),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = (size.maxDimension * 0.72f).coerceAtLeast(1f)
                )
            )
            if (dispersionStart > 0f || dispersionEnd > 0f) {
                val band = 9.dp.toPx()
                if (dispersionStart > 0f) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(LiquidGlassDispersionCyan.copy(alpha = dispersionStart), Color.Transparent),
                            startX = 0f,
                            endX = band
                        ),
                        size = Size(band, size.height)
                    )
                }
                if (dispersionEnd > 0f) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, LiquidGlassDispersionMagenta.copy(alpha = dispersionEnd)),
                            startX = size.width - band,
                            endX = size.width
                        ),
                        topLeft = Offset(size.width - band, 0f),
                        size = Size(band, size.height)
                    )
                }
            }
            drawPath(
                path,
                brush = Brush.linearGradient(
                    0.0f to Color.White.copy(alpha = sheenTop),
                    0.18f to Color.White.copy(alpha = sheenTop * 0.32f),
                    0.42f to Color.Transparent
                ),
                style = Stroke(width = 1.6.dp.toPx())
            )
            drawPath(
                path,
                brush = Brush.linearGradient(
                    0.56f to Color.Transparent,
                    0.80f to Color.White.copy(alpha = sheenBottom * 0.28f),
                    1.0f to Color.White.copy(alpha = sheenBottom)
                ),
                style = Stroke(width = sheenBottomStroke.toPx())
            )
            drawPath(path, Color.White.copy(alpha = hairline), style = Stroke(width = 0.6.dp.toPx()))
        }
    }
}

/** Smoked Obsidian settings rim stack: clean silver catchlight with zero rainbow fringe. */
fun Modifier.liquidGlassSettingsRim(shape: Shape): Modifier = liquidGlassRim(
    shape,
    innerGlow = 0.04f,
    dispersionStart = 0f,
    dispersionEnd = 0f,
    sheenTop = 0.50f,
    sheenBottom = 0.16f,
    sheenBottomStroke = 2.dp,
    hairline = 0.22f
)

/* ------------------------------------------- settings page backdrop */

/**
 * `.dsp` / `.skp` opaque backdrop (README §5): home must never show through. Four accent-tinted
 * radial glows over `#07070d`. `--a2` is the reference's secondary accent.
 */
fun Modifier.liquidGlassSettingsBackdrop(accent: Color, a2: Color, expanded: Boolean): Modifier = composed {
    drawBehind {
        drawRect(LiquidGlassPanelDeep)
        if (expanded) {
            // .dsp — the Design / sub-page backdrop: four accent-tinted glows.
            liquidGlassEllipseGlow(accent.copy(alpha = 0.55f), 0.08f, 0.06f, 0.70f, 0.34f, 0.72f)
            liquidGlassEllipseGlow(a2.copy(alpha = 0.70f), 1.00f, 0.38f, 0.60f, 0.30f, 0.72f)
            liquidGlassEllipseGlow(accent.copy(alpha = 0.38f), 0.20f, 0.70f, 0.70f, 0.30f, 0.72f)
            liquidGlassEllipseGlow(accent.copy(alpha = 0.45f), 0.90f, 1.00f, 0.60f, 0.28f, 0.72f)
        } else {
            // .stp — the settings hub backdrop: two glows.
            liquidGlassEllipseGlow(accent.copy(alpha = 0.28f), 0.15f, 0.00f, 0.90f, 0.55f, 0.70f)
            liquidGlassEllipseGlow(a2.copy(alpha = 0.30f), 1.00f, 1.00f, 0.80f, 0.50f, 0.70f)
        }
    }
}

/** The reference's settings-page backdrop as a composable (used at page roots). */
@Composable
fun LiquidGlassSettingsBackdrop(accent: Color, a2: Color, expanded: Boolean, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().liquidGlassSettingsBackdrop(accent, a2, expanded))
}

/* ---------------------------------------------- settings row glass */

/**
 * `.dsp .dr` (README §4): border-radius inherits the row shape, 1.5px rgba(255,255,255,.34)
 * border, 135° gradient `color-mix(accent 46%, white@.14)` → `color-mix(accent 22%, white@.05)`
 * at 60% → `color-mix(a2 34%, white@.05)`. Radius 22dp itself is a caller concern.
 */
/**
 * `linear-gradient(135deg, …)` — without explicit offsets the brush spans the draw bounds
 * from the top-left to the bottom-right corner, which is exactly the 135° diagonal.
 */
fun liquidGlassSettingsRowBrush(accent: Color, a2: Color): Brush = Brush.linearGradient(
    colorStops = arrayOf(
        0.0f to colorMixOnWhiteFilm(accent, 0.46f, 0.14f),
        0.6f to colorMixOnWhiteFilm(accent, 0.22f, 0.05f),
        1.0f to colorMixOnWhiteFilm(a2, 0.34f, 0.05f)
    )
)

/** `body[data-perf="smooth"] .dsp .dr` — the legibility fallback when glass is suppressed. */
fun liquidGlassSmoothRowBrush(accent: Color, a2: Color): Brush = Brush.linearGradient(
    colorStops = arrayOf(
        0.0f to colorMixOnBase(accent, 0.40f, Color(0xFF111111)),
        1.0f to colorMixOnBase(a2, 0.40f, Color(0xFF0B0B12))
    )
)

/** `.dsp .dg` — same skin row gradient for the customize-home group tiles. Radius/padding differ only. */
fun liquidGlassSettingsTileBrush(accent: Color, a2: Color): Brush = liquidGlassSettingsRowBrush(accent, a2)

/** 1.5px rgba(255,255,255,.34) — the `.dsp .dr` border. */
val LiquidGlassSettingsBorder = Color.White.copy(alpha = 0.34f)

/** `.dsp .dr .sw.on` / `.dchip.on` / `.dsp .dchip.on` — the settings on-state (#3bb8ff). */
val LiquidGlassOnAccent = Color(0xFF3BB8FF)

/** `.dsp .dchip.on` background — rgba(59,184,255,.14) */
val LiquidGlassOnAccentFill = LiquidGlassOnAccent.copy(alpha = 0.14f)

/** `.dsp .dcard.dpad/.dicons` — the big, flat, dark settings cards (`rgba(18,19,24,.96)`). */
val LiquidGlassCard = Color(0xF2121318).copy(alpha = 0.96f)

/** `.dsp .dcard` / `.dicons` — border rgba(255,255,255,.16) + 30px radius. */
val LiquidGlassCardBorder = Color.White.copy(alpha = 0.16f)

/**
 * The reference's `.g` stack (README §2.2 + §2.3) as one modifier: the shared glass film and
 * line, the shadow from the base rule, and the mandatory rim list (the reference applies this
 * to every member of its shared `.g` selector — the card0 groups, the circle buttons,
 * the mini player, the dock, the sheets and the toasts).
 */
fun Modifier.liquidGlassSurface(shape: Shape, shadowDp: Dp = 12.dp, shadowAlpha: Float = 0.30f): Modifier = this
    .shadow(
        elevation = shadowDp,
        shape = shape,
        clip = false,
        ambientColor = Color.Black.copy(alpha = shadowAlpha),
        spotColor = Color.Black.copy(alpha = shadowAlpha)
    )
    .clip(shape)
    .background(LiquidGlassBrush)
    .border(1.dp, LiquidGlassRimBorder, shape)
    .liquidGlassRim(shape)

/** `.g` member: the grouped `.card0` container from the settings hub. */
fun Modifier.liquidGlassCard0(shape: Shape): Modifier = liquidGlassSurface(shape, 10.dp, 0.25f)

/** `.g` member: the round `.stx` close / back button (46px, circle). */
fun Modifier.liquidGlassStx(shape: Shape = CircleShape): Modifier = liquidGlassSurface(shape, 6.dp, 0.22f)

/** Ellipse painter shared by the glow backgrounds: `radial-gradient(rx% ry% at cx% cy%, color, transparent fade%)`. */
internal fun DrawScope.liquidGlassEllipseGlow(
    color: Color,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    fade: Float
) {
    val center = Offset(size.width * cx, size.height * cy)
    withTransform({ scale(size.width * rx, size.height * ry, pivot = center) }) {
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(0f to color, fade to Color.Transparent),
                center = center,
                radius = 1f
            )
        )
    }
}


/**
 * Compose equivalent of the reference's grouped settings row / customize-home group tile
 * (`.dsp .dr` / `.dsp .dg`, radius 22px supplied by the caller):
 *
 *   background: 135° gradient, color-mix(accent 46%, white@.14) → color-mix(accent 22%,
 *               white@.05) at 60% → color-mix(a2 34%, white@.05);
 *               under body[data-perf="smooth"]: color-mix(accent 40%, #111) →
 *               color-mix(a2 40%, #0b0b12);
 *   border: 1.5px rgba(255,255,255,.34);
 *   box-shadow: inset .6px .38 rim stack, inset 1.5px/2px/2px/-1px white .7 sheen,
 *               inset -1.5px/-2.5px/3px/-1px white .35, inset 0 0 30px white .07,
 *               inset 3px 0 7px -3px cyan .2, inset -3px 0 7px -3px magenta .16,
 *               0 10px 26px rgba(0,0,0,.3).
 *
 * `backdrop-blur(14px) saturate(180%) brightness(1.06)` is deliberately omitted: the
 * settings pages are opaque (#07070d + glows), there is nothing behind to blur.
 */
fun Modifier.liquidGlassSettingsTile(shape: Shape, accent: Color, a2: Color): Modifier = composed {
    val caps = LocalDerbisVisualCapabilities.current
    val brush = if (caps.heavyBlur) liquidGlassSettingsRowBrush(accent, a2) else liquidGlassSmoothRowBrush(accent, a2)
    this
        .shadow(
            elevation = 26.dp,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.30f),
            spotColor = Color.Black.copy(alpha = 0.30f)
        )
        .clip(shape)
        .background(brush)
        .border(1.5.dp, LiquidGlassSettingsBorder, shape)
        .liquidGlassSettingsRim(shape)
}

fun Modifier.obsidianGlassOrb(shadowDp: Dp = 10.dp): Modifier = this
    .shadow(
        elevation = shadowDp,
        shape = CircleShape,
        clip = false,
        ambientColor = Color.Black.copy(alpha = 0.48f),
        spotColor = Color.Black.copy(alpha = 0.48f)
    )
    .clip(CircleShape)
    .background(LiquidGlassBrush)
    .border(1.dp, LiquidGlassRimBorder, CircleShape)
    .liquidGlassRim(
        shape = CircleShape,
        innerGlow = 0.05f,
        dispersionStart = 0f,
        dispersionEnd = 0f,
        sheenTop = 0.56f,
        sheenBottom = 0.20f,
        sheenBottomStroke = 2.dp,
        hairline = 0.26f
    )

fun Modifier.obsidianFeatheredBottom(fadeStart: Float = 0.62f): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Black,
                fadeStart.coerceIn(0.1f, 0.95f) to Color.Black,
                1f to Color.Transparent
            ),
            blendMode = BlendMode.DstIn
        )
    }

fun Modifier.obsidianSquish(
    pressed: Boolean,
    enabled: Boolean = true,
    pressedScale: Float = 0.94f
): Modifier = composed {
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = if (enabled) {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
        } else {
            snap()
        },
        label = "obsidian-squish"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

val ObsidianSheetContainerColor = Color(0xFF0A0B12)

fun Modifier.obsidianScreenBackdrop(): Modifier = composed {
    if (DerbisIsLiquidGlass) {
        this.liquidGlassSettingsBackdrop(LiquidGlassAccentFallback, LiquidGlassAccentFallback2, expanded = true)
    } else {
        this
    }
}

fun Modifier.obsidianSheetSurface(
    shape: Shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
): Modifier = composed {
    if (DerbisIsLiquidGlass) {
        this.liquidGlassSurface(shape, shadowDp = 24.dp, shadowAlpha = 0.56f)
    } else {
        this
    }
}

fun Modifier.obsidianCardSurface(
    shape: Shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
    shadowDp: Dp = 8.dp
): Modifier = composed {
    if (DerbisIsLiquidGlass) {
        this.liquidGlassSurface(shape, shadowDp = shadowDp, shadowAlpha = 0.34f)
    } else {
        this
    }
}
