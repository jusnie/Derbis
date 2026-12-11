package com.yasuda.derbis.ui.player

internal data class TidalPlayerGeometry(val wide: Boolean, val gutterDp: Float, val artworkDp: Float)

/** All measurements are dp. Keep large type in the scrollable single-column layout. */
internal fun tidalPlayerGeometry(width: Float, height: Float, fontScale: Float, artworkCap: Float): TidalPlayerGeometry {
    val w = width.coerceAtLeast(0f)
    val h = height.coerceAtLeast(0f)
    val gutter = if (w < 360f) 20f else 28f
    val wide = w >= 700f && w > h * 1.15f && fontScale <= 1.5f
    val available = if (wide) (w - gutter * 3f) / 2f else w - gutter * 2f
    val heightCap = if (wide) h - 112f else h * 0.48f
    return TidalPlayerGeometry(wide, gutter, minOf(available, heightCap, artworkCap).coerceAtLeast(0f))
}
