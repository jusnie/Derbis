package com.yasuda.derbis.ui.player

internal data class TidalPlayerGeometry(
    val wide: Boolean,
    val gutterDp: Float,
    val artworkDp: Float,
    val portraitFits: Boolean,
    val artworkTopDp: Float,
    val artworkGapDp: Float,
)

/** One Android phone reference: art starts at ~18% of usable height; footer is bottom anchored. */
internal fun tidalPlayerGeometry(width: Float, height: Float, fontScale: Float, artworkCap: Float): TidalPlayerGeometry {
    val w = width.coerceAtLeast(0f)
    val h = height.coerceAtLeast(0f)
    val gutter = if (w < 360f) 16f else 24f
    val wide = w >= 700f && w > h * 1.15f && fontScale <= 1.5f
    val available = if (wide) (w - gutter * 3f) / 2f else w - gutter * 2f
    val heightCap = if (wide) h - 112f else h * 0.47f
    val artwork = minOf(available, heightCap, artworkCap).coerceAtLeast(0f)
    val artworkTop = (h * 0.18f).coerceIn(72f, 180f)
    val artworkGap = (h * 0.08f).coerceIn(28f, 68f)
    // Metadata, rail, transport, footer and spacing need room before using weighted layout.
    // Long metadata still wraps/ellipsizes; large text always uses the scrollable fallback.
    val minimumHeight = artworkTop + artwork + artworkGap + 216f + 64f * (fontScale - 1f).coerceAtLeast(0f)
    val fits = !wide && fontScale <= 1.3f && h >= minimumHeight
    return TidalPlayerGeometry(wide, gutter, artwork, fits, artworkTop, artworkGap)
}
