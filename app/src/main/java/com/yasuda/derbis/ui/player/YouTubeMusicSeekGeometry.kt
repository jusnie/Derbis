package com.yasuda.derbis.ui.player

/** One coordinate system for paint, tap, drag and accessibility (values are pixels). */
internal fun youTubeSeekFraction(x: Float, width: Float, inset: Float): Float {
    if (!x.isFinite() || !width.isFinite() || !inset.isFinite() || width <= 0f) return 0f
    val edge = inset.coerceIn(0f, width / 2f)
    val length = width - edge * 2f
    return if (length > 0f) ((x - edge) / length).coerceIn(0f, 1f) else 0f
}

internal fun youTubeSeekThumbX(fraction: Float, width: Float, inset: Float): Float {
    if (!width.isFinite() || !inset.isFinite() || width <= 0f) return 0f
    val edge = inset.coerceIn(0f, width / 2f)
    val value = if (fraction.isFinite()) fraction.coerceIn(0f, 1f) else 0f
    return edge + (width - 2f * edge) * value
}

internal fun youTubeSeekProgress(positionMs: Long, durationMs: Long): Float =
    if (durationMs > 0L) (positionMs.toDouble() / durationMs.toDouble()).toFloat().coerceIn(0f, 1f) else 0f
