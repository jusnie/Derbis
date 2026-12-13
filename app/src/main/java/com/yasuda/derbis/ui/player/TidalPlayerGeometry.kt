package com.yasuda.derbis.ui.player

internal data class TidalPlayerGeometry(
    val wide: Boolean,
    val gutterDp: Float,
    val artworkDp: Float,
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
    return TidalPlayerGeometry(wide, gutter, artwork, artworkTop, artworkGap)
}

internal fun tidalProgressFraction(positionMs: Long, durationMs: Long): Float =
    if (durationMs > 0L) (positionMs.toDouble() / durationMs.toDouble()).toFloat().coerceIn(0f, 1f) else 0f

internal data class TidalProgressGeometry(
    val playedEndPx: Float,
    val bufferedEndPx: Float,
    val thumbLeftPx: Float,
    val thumbWidthPx: Float,
)

/** Handle stays inside the rail at both endpoints; buffer shares its playback coordinates. */
internal fun tidalProgressGeometry(widthPx: Float, thumbWidthPx: Float, progress: Float, buffered: Float): TidalProgressGeometry {
    val width = widthPx.takeIf { it.isFinite() }?.coerceAtLeast(0f) ?: 0f
    val thumb = thumbWidthPx.takeIf { it.isFinite() }?.coerceIn(0f, width) ?: 0f
    val fraction = progress.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
    val buffer = buffered.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
    val left = (width - thumb) * fraction
    val bufferEnd = when (buffer) {
        0f -> 0f
        1f -> width
        else -> thumb / 2f + (width - thumb) * buffer
    }
    return TidalProgressGeometry(left + thumb / 2f, bufferEnd, left, thumb)
}

/** 48dp Queue + centered 96dp selector + 96dp trailing actions need 288dp to not overlap. */
internal fun tidalFooterNeedsTwoRows(contentWidthDp: Float): Boolean = contentWidthDp < 288f

/** A cancelled gesture from a disposed track must never seek the newly selected track. */
internal fun tidalCanCommitSeek(requestTrackId: String?, currentTrackId: String?): Boolean =
    !requestTrackId.isNullOrBlank() && requestTrackId == currentTrackId
