package com.yasuda.derbis.ui.liquidglass

// 1:1 ports of the music-home.html inline SVG glyphs used by the Liquid Glass settings
// surface. Same viewBoxes, path data, stroke widths, caps and joins as the source markup.
// (LiquidGlassPlayer.kt carries the player's glyph set; the two helpers below are duplicated
// deliberately so this file stays self-contained.)

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp

internal fun lgSvgPath(d: String): Path = PathParser().parsePathString(d).toPath()

internal fun lgRoundedRectPath(x: Float, y: Float, w: Float, h: Float, r: Float): String =
    "M${x + r} $y H${x + w - r} A$r $r 0 0 1 ${x + w} ${y + r} V${y + h - r} " +
        "A$r $r 0 0 1 ${x + w - r} ${y + h} H${x + r} A$r $r 0 0 1 $x ${y + h - r} " +
        "V${y + r} A$r $r 0 0 1 ${x + r} $y Z"

@Composable
internal fun rememberLgSvgPath(d: String): Path = remember(d) { lgSvgPath(d) }

@Composable
private fun LgGlyphCanvas(
    viewBox: Float,
    size: Dp,
    modifier: Modifier,
    content: androidx.compose.ui.graphics.drawscope.DrawScope.(scale: Float) -> Unit
) {
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension / viewBox
        withTransform({ scale(s, s, Offset.Zero) }) { this.content(s) }
    }
}

/** .sts search icon — circle + handle, stroke 2.4. */
@Composable
internal fun LgGlyphSearch(tint: Color, size: Dp, modifier: Modifier = Modifier) {
    val handle = rememberLgSvgPath("m20 20-3.5-3.5")
    LgGlyphCanvas(24f, size, modifier) {
        drawCircle(tint, radius = 7f, center = Offset(11f, 11f), style = Stroke(width = 2.4f))
        drawPath(handle, tint, style = Stroke(width = 2.4f, cap = StrokeCap.Round))
    }
}

/** .stx close — stroke 2.4 by default (search-field "qx" clear uses 2.6). */
@Composable
internal fun LgGlyphClose(tint: Color, size: Dp, modifier: Modifier = Modifier, strokeWidth: Float = 2.4f) {
    val path = rememberLgSvgPath("M6 6l12 12M18 6 6 18")
    LgGlyphCanvas(24f, size, modifier) {
        drawPath(path, tint, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
    }
}

/** .chips bar — the mock's Derbis Jam people glyph: circle head + two shoulders, 2.2 round caps/joins. */
@Composable
internal fun LgJamIcon(tint: Color, size: Dp, modifier: Modifier = Modifier) {
    val body = rememberLgSvgPath("M2.5 20c0-3.6 2.9-6 6.5-6s6.5 2.4 6.5 6M16 4.8a3.5 3.5 0 0 1 0 6.4M18.5 14.4c1.9.8 3 2.7 3 5.6")
    LgGlyphCanvas(24f, size, modifier) {
        drawCircle(tint, radius = 3.5f, center = Offset(9f, 8f), style = Stroke(width = 2.2f))
        drawPath(body, tint, style = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** .stx / detail-page back — stroke 2.6, round caps/joins. */
@Composable
internal fun LgGlyphBack(tint: Color, size: Dp, modifier: Modifier = Modifier) {
    val path = rememberLgSvgPath("m15 5-7 7 7 7")
    LgGlyphCanvas(24f, size, modifier) {
        drawPath(path, tint, style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** .ch chevron right — stroke 2.2, round caps/joins. */
@Composable
internal fun LgGlyphChevronRight(tint: Color, size: Dp, modifier: Modifier = Modifier) {
    val path = rememberLgSvgPath("m9 5 7 7-7 7")
    LgGlyphCanvas(24f, size, modifier) {
        drawPath(path, tint, style = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** The settings hub category glyphs (.si .ic svg, white on gradient tiles). */
@Composable
internal fun LgSettingsHubGlyph(metaId: String, tint: Color, size: Dp, modifier: Modifier = Modifier) {
    when (metaId) {
        "skins" -> {
            val cards = rememberLgSvgPath(lgRoundedRectPath(3.5f, 6f, 12f, 15f, 2.5f))
            val pen = rememberLgSvgPath("M12 4.5l7.2 1.9a2 2 0 0 1 1.4 2.4l-2 7.6")
            LgGlyphCanvas(24f, size, modifier) {
                withTransform({ rotate(-12f, pivot = Offset(9.5f, 13.5f)) }) {
                    drawPath(cards, tint, style = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                drawPath(pen, tint, style = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        "design" -> {
            val palette = rememberLgSvgPath("M12 3a9 9 0 1 0 0 18c1.4 0 2-.9 2-1.8 0-1.3-1-1.5-1-2.7 0-1 .8-1.5 1.8-1.5H17a4 4 0 0 0 4-4C21 6.6 17 3 12 3Z")
            LgGlyphCanvas(24f, size, modifier) {
                drawPath(palette, tint, style = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                for (dot in listOf(Offset(7.8f, 11f), Offset(10.5f, 7.2f), Offset(15f, 7.8f))) {
                    drawCircle(tint, radius = 1f, center = dot)
                }
            }
        }
        "home" -> {
            val house = rememberLgSvgPath("M4 11 12 4l8 7v9h-5v-6H9v6H4z")
            LgGlyphCanvas(24f, size, modifier) {
                drawPath(house, tint, style = Stroke(width = 2f, join = StrokeJoin.Round))
            }
        }
        "player" -> {
            val play = rememberLgSvgPath("M8 5v14l11-7z")
            LgGlyphCanvas(24f, size, modifier) { drawPath(play, tint) }
        }
        "audio" -> {
            val bars = rememberLgSvgPath("M5 10v4M9 7v10M13 4v16M17 8v8M21 11v2")
            LgGlyphCanvas(24f, size, modifier) {
                drawPath(bars, tint, style = Stroke(width = 2f, cap = StrokeCap.Round))
            }
        }
        "lyrics" -> {
            val chart = rememberLgSvgPath("M3 17l5-5 4 3 6-7")
            val sparkle1 = rememberLgSvgPath("M19 3l.8 1.9 1.9.8-1.9.8L19 8.4l-.8-1.9-1.9-.8 1.9-.8z")
            val sparkle2 = rememberLgSvgPath("M5 5l.6 1.4 1.4.6-1.4.6L5 9l-.6-1.4L3 7l1.4-.6z")
            LgGlyphCanvas(24f, size, modifier) {
                drawPath(chart, tint, style = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(sparkle1, tint)
                drawPath(sparkle2, tint)
            }
        }
        "jam" -> {
            val shoulders = rememberLgSvgPath("M2.5 20c0-3.6 2.9-6 6.5-6s6.5 2.4 6.5 6M16 4.8a3.5 3.5 0 0 1 0 6.4M18.5 14.4c1.9.8 3 2.7 3 5.6")
            LgGlyphCanvas(24f, size, modifier) {
                drawCircle(tint, radius = 3.5f, center = Offset(9f, 8f), style = Stroke(width = 2f))
                drawPath(shoulders, tint, style = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        "downloads" -> {
            val arrow = rememberLgSvgPath("M12 4v11M7 11l5 5 5-5M5 20h14")
            LgGlyphCanvas(24f, size, modifier) {
                drawPath(arrow, tint, style = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        "backup" -> {
            val vault = rememberLgSvgPath("M3.5 12a8.5 8.5 0 1 0 2.6-6.1L3.5 8.5M3.5 4v4.5H8M12 7.5V12l3 2")
            LgGlyphCanvas(24f, size, modifier) {
                drawPath(vault, tint, style = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        "youtube_music" -> {
            val shoulders = rememberLgSvgPath("M6.5 18c1.3-2.3 3.2-3.3 5.5-3.3s4.2 1 5.5 3.3")
            LgGlyphCanvas(24f, size, modifier) {
                drawCircle(tint, radius = 9f, center = Offset(12f, 12f), style = Stroke(width = 2f))
                drawCircle(tint, radius = 3f, center = Offset(12f, 10f), style = Stroke(width = 2f))
                drawPath(shoulders, tint, style = Stroke(width = 2f, cap = StrokeCap.Round))
            }
        }
        "integrations" -> {
            val link = rememberLgSvgPath("M10 14a4.5 4.5 0 0 0 6.4 0l3-3a4.5 4.5 0 0 0-6.4-6.4l-1 1M14 10a4.5 4.5 0 0 0-6.4 0l-3 3A4.5 4.5 0 0 0 11 19.4l1-1")
            LgGlyphCanvas(24f, size, modifier) {
                drawPath(link, tint, style = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        "system" -> {
            // the #gearS symbol: evenodd gear body + .22 rim + three spokes + hub dot
            val gear = remember(Unit) {
                lgSvgPath(
                    "M11.27 2.53L11.49 0.71L12.51 0.71L12.73 2.53L12.93 2.55L13.46 0.79L14.47 0.97L14.36 2.80L14.55 2.85L15.38 1.22L16.34 1.57L15.92 3.35L16.10 3.43L17.20 1.97L18.09 2.48L17.37 4.16L17.53 4.28L18.86 3.02L19.65 3.68L18.65 5.21L18.79 5.35L20.32 4.35L20.98 5.14L19.72 6.47L19.84 6.63L21.52 5.91L22.03 6.80L20.57 7.90L20.65 8.08L22.43 7.66L22.78 8.62L21.15 9.45L21.20 9.64L23.03 9.53L23.21 10.54L21.45 11.07L21.47 11.27L23.29 11.49L23.29 12.51L21.47 12.73L21.45 12.93L23.21 13.46L23.03 14.47L21.20 14.36L21.15 14.55L22.78 15.38L22.43 16.34L20.65 15.92L20.57 16.10L22.03 17.20L21.52 18.09L19.84 17.37L19.72 17.53L20.98 18.86L20.32 19.65L18.79 18.65L18.65 18.79L19.65 20.32L18.86 20.98L17.53 19.72L17.37 19.84L18.09 21.52L17.20 22.03L16.10 20.57L15.92 20.65L16.34 22.43L15.38 22.78L14.55 21.15L14.36 21.20L14.47 23.03L13.46 23.21L12.93 21.45L12.73 21.47L12.51 23.29L11.49 23.29L11.27 21.47L11.07 21.45L10.54 23.21L9.53 23.03L9.64 21.20L9.45 21.15L8.62 22.78L7.66 22.43L8.08 20.65L7.90 20.57L6.80 22.03L5.91 21.52L6.63 19.84L6.47 19.72L5.14 20.98L4.35 20.32L5.35 18.79L5.21 18.65L3.68 19.65L3.02 18.86L4.28 17.53L4.16 17.37L2.48 18.09L1.97 17.20L3.43 16.10L3.35 15.92L1.57 16.34L1.22 15.38L2.85 14.55L2.80 14.36L0.97 14.47L0.79 13.46L2.55 12.93L2.53 12.73L0.71 12.51L0.71 11.49L2.53 11.27L2.55 11.07L0.79 10.54L0.97 9.53L2.80 9.64L2.85 9.45L1.22 8.62L1.57 7.66L3.35 8.08L3.43 7.90L1.97 6.80L2.48 5.91L4.16 6.63L4.28 6.47L3.02 5.14L3.68 4.35L5.21 5.35L5.35 5.21L4.35 3.68L5.14 3.02L6.47 4.28L6.63 4.16L5.91 2.48L6.80 1.97L7.90 3.43L8.08 3.35L7.66 1.57L8.62 1.22L9.45 2.85L9.64 2.80L9.53 0.97L10.54 0.79L11.07 2.55ZM12 4A8 8 0 1 0 12 20A8 8 0 1 0 12 4Z"
                ).apply { fillType = PathFillType.EvenOdd }
            }
            val spokes = rememberLgSvgPath("M12 12L12.00 4.40M12 12L18.58 15.80M12 12L5.42 15.80")
            LgGlyphCanvas(24f, size, modifier) {
                drawPath(gear, tint)
                drawCircle(tint.copy(alpha = 0.22f), radius = 6.6f, center = Offset(12f, 12f))
                drawPath(spokes, tint, style = Stroke(width = 1.8f, cap = StrokeCap.Round))
                drawCircle(tint, radius = 2.1f, center = Offset(12f, 12f))
            }
        }
        "network" -> {
            val meridians = rememberLgSvgPath("M3 12h18M12 3c2.5 2.6 3.8 5.6 3.8 9S14.500 18.400 12 21c-2.5-2.600-3.800-5.600-3.800-9S9.500 5.600 12 3Z")
            LgGlyphCanvas(24f, size, modifier) {
                drawCircle(tint, radius = 9f, center = Offset(12f, 12f), style = Stroke(width = 2f))
                drawPath(meridians, tint, style = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        "app" -> {
            val strokes = rememberLgSvgPath("M12 11v6M12 7.500v.01")
            LgGlyphCanvas(24f, size, modifier) {
                drawCircle(tint, radius = 9f, center = Offset(12f, 12f), style = Stroke(width = 2f))
                drawPath(strokes, tint, style = Stroke(width = 2f, cap = StrokeCap.Round))
            }
        }
        else -> {
            val fallback = rememberLgSvgPath("M12 11v6M12 7.500v.01")
            LgGlyphCanvas(24f, size, modifier) {
                drawCircle(tint, radius = 9f, center = Offset(12f, 12f), style = Stroke(width = 2f))
                drawPath(fallback, tint, style = Stroke(width = 2f, cap = StrokeCap.Round))
            }
        }
    }
}
