package com.yasuda.derbis.ui.player

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * The Default skin's own vector icon set.
 *
 * The Default deck was drawing its icons from three different Material families at once: solid
 * blocks for radio, lyrics and info, thin outlines for queue, shuffle and repeat, and a heavy
 * filled glyph for cast. Side by side they read as three apps stapled together, and the solid
 * ones in particular looked dated next to the thin transport row.
 *
 * Every icon here is drawn to one rule set so the whole player reads as a single family:
 *
 * - a 24x24 viewport with the artwork kept inside a 20x20 live area, so every glyph has the same
 *   optical size instead of each Material icon carrying its own padding;
 * - a single 1.7 stroke for every outlined glyph, always with round caps and round joins, which
 *   is what keeps the edges smooth at player sizes;
 * - filled shapes only where the icon is a primary transport control (play, pause, skip) or is
 *   inherently solid, so weight is deliberate rather than accidental.
 */
internal object DefaultSkinIcons {

    /** One stroke width for every outlined glyph in the skin. */
    private const val Stroke = 1.7f

    private fun builder(name: String) = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    )

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        val k = r * 0.5522848f
        moveTo(cx + r, cy)
        curveTo(cx + r, cy + k, cx + k, cy + r, cx, cy + r)
        curveTo(cx - k, cy + r, cx - r, cy + k, cx - r, cy)
        curveTo(cx - r, cy - k, cx - k, cy - r, cx, cy - r)
        curveTo(cx + k, cy - r, cx + r, cy - k, cx + r, cy)
        close()
    }

    /** Three level-meter bars. */
    val Equalizer: ImageVector by lazy {
        builder("DefaultEqualizer").apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.2f, 10.0f); verticalLineTo(14.0f)
                moveTo(12.0f, 6.6f); verticalLineTo(17.4f)
                moveTo(17.8f, 9.0f); verticalLineTo(15.0f)
            }
        }.build()
    }

    /**
     * Cast: an outlined screen with the bottom-left corner left open for the two signal arcs.
     * Drawn at the skin's own stroke and inset, so it sits at the same optical weight as the
     * equalizer beside it instead of towering over it.
     */
    val Cast: ImageVector by lazy {
        builder("DefaultCast").apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = Stroke,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.4f, 4.4f)
                lineTo(18.2f, 4.4f)
                curveTo(19.42f, 4.4f, 20.4f, 5.38f, 20.4f, 6.6f)
                verticalLineTo(17.4f)
                curveTo(20.4f, 18.62f, 19.42f, 19.6f, 18.2f, 19.6f)
                lineTo(13.4f, 19.6f)
                // Quarter arcs about (4, 20). The control points run along the tangent at each end,
                // which is what makes them bulge outward; the first pass put them on the wrong
                // corner and the glyph came out as a solid-looking wedge.
                moveTo(4.0f, 9.4f)
                curveTo(9.855f, 9.4f, 14.6f, 14.145f, 14.6f, 20.0f)
                moveTo(4.0f, 14.0f)
                curveTo(7.314f, 14.0f, 10.0f, 16.686f, 10.0f, 20.0f)
            }
            path(fill = SolidColor(Color.White)) {
                circle(5.0f, 19.0f, 1.3f)
            }
        }.build()
    }

    val Shuffle: ImageVector by lazy {
        builder("DefaultShuffle").apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = Stroke,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.2f, 6.6f); lineTo(6.4f, 6.6f); lineTo(17.6f, 17.4f); lineTo(20.8f, 17.4f)
                moveTo(3.2f, 17.4f); lineTo(6.4f, 17.4f); lineTo(17.6f, 6.6f); lineTo(20.8f, 6.6f)
                moveTo(18.4f, 4.3f); lineTo(20.8f, 6.6f); lineTo(18.4f, 8.9f)
                moveTo(18.4f, 15.1f); lineTo(20.8f, 17.4f); lineTo(18.4f, 19.7f)
            }
        }.build()
    }

    val SkipPrevious: ImageVector by lazy {
        builder("DefaultSkipPrevious").apply {
            path(
                fill = SolidColor(Color.White),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.0f, 6.2f); lineTo(8.4f, 12.0f); lineTo(18.0f, 17.8f); close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(5.9f, 6.6f); verticalLineTo(17.4f)
            }
        }.build()
    }

    val SkipNext: ImageVector by lazy {
        builder("DefaultSkipNext").apply {
            path(
                fill = SolidColor(Color.White),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.0f, 6.2f); lineTo(15.6f, 12.0f); lineTo(6.0f, 17.8f); close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(18.1f, 6.6f); verticalLineTo(17.4f)
            }
        }.build()
    }

    /** The triangle is filled and stroked with a round join, which softens its corners. */
    val Play: ImageVector by lazy {
        builder("DefaultPlay").apply {
            path(
                fill = SolidColor(Color.White),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.0f, 5.9f); lineTo(18.2f, 11.6f); lineTo(8.0f, 17.3f); close()
            }
        }.build()
    }

    val Pause: ImageVector by lazy {
        builder("DefaultPause").apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(9.3f, 6.4f); verticalLineTo(17.6f)
                moveTo(14.7f, 6.4f); verticalLineTo(17.6f)
            }
        }.build()
    }

    val Repeat: ImageVector by lazy {
        builder("DefaultRepeat").apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = Stroke,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.6f, 7.4f); lineTo(16.4f, 7.4f)
                moveTo(16.4f, 4.9f); lineTo(18.9f, 7.4f); lineTo(16.4f, 9.9f)
                moveTo(16.4f, 16.6f); lineTo(7.6f, 16.6f)
                moveTo(7.6f, 14.1f); lineTo(5.1f, 16.6f); lineTo(7.6f, 19.1f)
            }
        }.build()
    }

    val RepeatOne: ImageVector by lazy {
        builder("DefaultRepeatOne").apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = Stroke,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.6f, 7.4f); lineTo(16.4f, 7.4f)
                moveTo(16.4f, 4.9f); lineTo(18.9f, 7.4f); lineTo(16.4f, 9.9f)
                moveTo(16.4f, 16.6f); lineTo(7.6f, 16.6f)
                moveTo(7.6f, 14.1f); lineTo(5.1f, 16.6f); lineTo(7.6f, 19.1f)
                moveTo(11.0f, 10.6f); lineTo(12.3f, 9.9f); lineTo(12.3f, 14.1f)
            }
        }.build()
    }

    /** Playlist lines with a single note, replacing the old mixed-weight queue glyph. */
    val Queue: ImageVector by lazy {
        builder("DefaultQueue").apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = Stroke,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.2f, 6.8f); horizontalLineTo(13.0f)
                moveTo(4.2f, 11.0f); horizontalLineTo(13.0f)
                moveTo(4.2f, 15.2f); horizontalLineTo(9.6f)
                moveTo(17.4f, 15.6f); verticalLineTo(8.4f); horizontalLineTo(20.4f)
            }
            path(fill = SolidColor(Color.White)) {
                circle(15.4f, 15.6f, 2.0f)
            }
        }.build()
    }

    /** Outlined radio, in place of the old solid cassette block. */
    val Radio: ImageVector by lazy {
        builder("DefaultRadio").apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = Stroke,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.6f, 6.6f)
                lineTo(18.4f, 6.6f)
                curveTo(19.62f, 6.6f, 20.6f, 7.58f, 20.6f, 8.8f)
                verticalLineTo(15.2f)
                curveTo(20.6f, 16.42f, 19.62f, 17.4f, 18.4f, 17.4f)
                lineTo(5.6f, 17.4f)
                curveTo(4.38f, 17.4f, 3.4f, 16.42f, 3.4f, 15.2f)
                verticalLineTo(8.8f)
                curveTo(3.4f, 7.58f, 4.38f, 6.6f, 5.6f, 6.6f)
                close()
                circle(8.2f, 12.0f, 2.5f)
                moveTo(13.4f, 10.4f); horizontalLineTo(17.8f)
                moveTo(13.4f, 13.6f); horizontalLineTo(16.4f)
            }
        }.build()
    }

    /** Outlined lyric bubble, in place of the old solid speech bubble. */
    val Lyrics: ImageVector by lazy {
        builder("DefaultLyrics").apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = Stroke,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.0f, 4.8f)
                lineTo(18.0f, 4.8f)
                curveTo(19.44f, 4.8f, 20.6f, 5.96f, 20.6f, 7.4f)
                verticalLineTo(13.8f)
                curveTo(20.6f, 15.24f, 19.44f, 16.4f, 18.0f, 16.4f)
                lineTo(9.8f, 16.4f)
                lineTo(6.4f, 19.8f)
                verticalLineTo(16.4f)
                lineTo(6.0f, 16.4f)
                curveTo(4.56f, 16.4f, 3.4f, 15.24f, 3.4f, 13.8f)
                verticalLineTo(7.4f)
                curveTo(3.4f, 5.96f, 4.56f, 4.8f, 6.0f, 4.8f)
                close()
                moveTo(7.4f, 9.0f); horizontalLineTo(16.6f)
                moveTo(7.4f, 12.4f); horizontalLineTo(13.4f)
            }
        }.build()
    }

    /** Outlined info circle, in place of the old filled disc. */
    val Info: ImageVector by lazy {
        builder("DefaultInfo").apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = Stroke,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                circle(12f, 12f, 8.4f)
            }
            path(fill = SolidColor(Color.White)) {
                circle(12f, 8.0f, 1.15f)
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 11.0f); verticalLineTo(16.4f)
            }
        }.build()
    }

    val HeartOutline: ImageVector by lazy {
        builder("DefaultHeartOutline").apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = Stroke,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                heart()
            }
        }.build()
    }

    val Heart: ImageVector by lazy {
        builder("DefaultHeart").apply {
            path(
                fill = SolidColor(Color.White),
                stroke = SolidColor(Color.White),
                strokeLineWidth = Stroke,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                heart()
            }
        }.build()
    }

    private fun PathBuilder.heart() {
        moveTo(12f, 20.2f)
        curveTo(12f, 20.2f, 3.6f, 15.2f, 3.6f, 9.4f)
        curveTo(3.6f, 6.7f, 5.7f, 4.7f, 8.2f, 4.7f)
        curveTo(9.9f, 4.7f, 11.3f, 5.6f, 12f, 6.9f)
        curveTo(12.7f, 5.6f, 14.1f, 4.7f, 15.8f, 4.7f)
        curveTo(18.3f, 4.7f, 20.4f, 6.7f, 20.4f, 9.4f)
        curveTo(20.4f, 15.2f, 12f, 20.2f, 12f, 20.2f)
        close()
    }

    val Timer: ImageVector by lazy {
        builder("DefaultTimer").apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = Stroke,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                circle(12f, 13.4f, 7.4f)
                moveTo(12f, 9.4f); verticalLineTo(13.4f); horizontalLineTo(15.0f)
                moveTo(9.6f, 2.8f); horizontalLineTo(14.4f)
                moveTo(12f, 2.8f); verticalLineTo(5.6f)
            }
        }.build()
    }

    val More: ImageVector by lazy {
        builder("DefaultMore").apply {
            path(fill = SolidColor(Color.White)) {
                circle(12f, 5.2f, 1.7f)
                circle(12f, 12f, 1.7f)
                circle(12f, 18.8f, 1.7f)
            }
        }.build()
    }

    private fun PathBuilder.star() {
        moveTo(12f, 3.4f)
        lineTo(14.12f, 9.09f)
        lineTo(20.18f, 9.34f)
        lineTo(15.42f, 13.11f)
        lineTo(17.05f, 18.96f)
        lineTo(12f, 15.6f)
        lineTo(6.95f, 18.96f)
        lineTo(8.58f, 13.11f)
        lineTo(3.82f, 9.34f)
        lineTo(9.88f, 9.09f)
        close()
    }

    val StarOutline: ImageVector by lazy {
        builder("DefaultStarOutline").apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = Stroke,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                star()
            }
        }.build()
    }

    val Star: ImageVector by lazy {
        builder("DefaultStar").apply {
            path(
                fill = SolidColor(Color.White),
                stroke = SolidColor(Color.White),
                strokeLineWidth = Stroke,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                star()
            }
        }.build()
    }

    val Close: ImageVector by lazy {
        builder("DefaultClose").apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = Stroke,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(6.4f, 6.4f); lineTo(17.6f, 17.6f)
                moveTo(17.6f, 6.4f); lineTo(6.4f, 17.6f)
            }
        }.build()
    }

    val PlaylistAdd: ImageVector by lazy {
        builder("DefaultPlaylistAdd").apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = Stroke,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.2f, 6.8f); horizontalLineTo(13.8f)
                moveTo(4.2f, 11.0f); horizontalLineTo(13.8f)
                moveTo(4.2f, 15.2f); horizontalLineTo(9.8f)
                moveTo(17.6f, 10.4f); verticalLineTo(18.0f)
                moveTo(13.8f, 14.2f); horizontalLineTo(21.4f)
            }
        }.build()
    }

    val Undo: ImageVector by lazy {
        builder("DefaultUndo").apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = Stroke,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.6f, 9.0f); horizontalLineTo(14.0f)
                curveTo(17.4f, 9.0f, 20.0f, 11.4f, 20.0f, 14.4f)
                curveTo(20.0f, 17.4f, 17.4f, 19.6f, 14.0f, 19.6f)
                moveTo(7.8f, 5.8f); lineTo(4.6f, 9.0f); lineTo(7.8f, 12.2f)
            }
        }.build()
    }
}
