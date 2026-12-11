package com.yasuda.derbis.ui.player

import com.yasuda.derbis.domain.LyricLine

/** Classic's 20dp gutters, square stage and minimum 30dp artwork gaps, bounded for tablets. */
internal data class SpotifyClassicGeometry(val artworkDp: Float, val artworkGapDp: Float, val wide: Boolean)

internal fun spotifyClassicGeometry(widthDp: Float, heightDp: Float, fontScale: Float): SpotifyClassicGeometry {
    val width = widthDp.coerceAtLeast(0f)
    val height = heightDp.coerceAtLeast(0f)
    val wide = width > height && width >= 600f
    val artwork = if (wide) minOf((width - 72f) * 0.43f, height - 100f, 440f)
        else minOf((width - 40f).coerceAtLeast(0f), 480f)
    val info = 278f + (fontScale.coerceAtLeast(1f) - 1f) * 84f
    val gap = if (wide) 30f else ((height - 64f - artwork - info - 30f) / 2f).coerceIn(30f, 72f)
    return SpotifyClassicGeometry(artwork.coerceAtLeast(0f), gap, wide)
}

/** No invented timing for plain lyrics. Offset has the same sign as the full lyrics page. */
internal fun spotifyClassicSeekFraction(line: LyricLine, synced: Boolean, offsetMs: Long, durationMs: Long): Float? {
    if (!synced || durationMs <= 0L || line.isMetadata || line.isInstrumental) return null
    return ((line.startMs.toDouble() + offsetMs.toDouble()) / durationMs.toDouble()).toFloat().coerceIn(0f, 1f)
}

internal fun spotifyClassicShareLines(lines: List<LyricLine>): List<LyricLine> =
    playerLyricsCardLines(lines).filterNot { it.isInstrumental }

/** Classic distinguishes history (large, dim), current (large, white), future (small, dim). */
internal data class SpotifyClassicLineFocus(val large: Boolean, val current: Boolean)
internal fun spotifyClassicFullscreenLineFocus(index: Int, active: Int, synced: Boolean) =
    SpotifyClassicLineFocus(large = !synced || index <= active, current = !synced || index == active)

/** Enforce the share limit in the event handler as well as in disabled UI state. */
internal fun spotifyClassicToggleShareSelection(selected: Set<Int>, index: Int, checked: Boolean): Set<Int> = when {
    !checked -> selected - index
    index in selected || selected.size < com.yasuda.derbis.ui.lyrics.LYRICS_SHARE_MAX_LINES -> selected + index
    else -> selected
}

/** Classic rich-sync keeps each wipe inside its own timing interval, including short syllables. */
internal fun spotifyClassicWordProgress(nowMs: Long, startMs: Long, endMs: Long): Float =
    ((nowMs.toDouble() - startMs.toDouble()) / (endMs.toDouble() - startMs.toDouble()).coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)

internal fun spotifyClassicCharacterProgress(wordProgress: Float, index: Int, count: Int): Float =
    (wordProgress * count.coerceAtLeast(1) - index).coerceIn(0f, 1f)

internal fun spotifyClassicWordEnd(line: LyricLine, index: Int): Long {
    line.words.getOrNull(index + 1)?.let { return it.startMs }
    val word = line.words[index]
    if (line.endMs != Long.MAX_VALUE && line.endMs > word.startMs) return line.endMs
    val previous = line.words.getOrNull(index - 1)
    val duration = if (previous != null && previous.startMs < word.startMs) word.startMs - previous.startMs else 500L
    return if (Long.MAX_VALUE - duration < word.startMs) Long.MAX_VALUE else word.startMs + duration
}
