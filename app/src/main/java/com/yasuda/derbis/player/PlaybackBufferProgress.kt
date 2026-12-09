package com.yasuda.derbis.player

import androidx.media3.common.Player

/**
 * A stationary playhead is expected while loading. Let an advancing, still-small buffer fill
 * rather than throwing it away in a watchdog restore. A sufficiently buffered stuck renderer
 * and a genuinely stopped download must still reach the normal bounded recovery path.
 */
internal class PlaybackBufferProgress {
    private var lastBufferedPositionMs: Long? = null

    fun observe(playbackState: Int, positionMs: Long, bufferedPositionMs: Long): Boolean {
        if (playbackState != Player.STATE_BUFFERING) {
            reset()
            return false
        }
        val buffered = bufferedPositionMs.coerceAtLeast(0L)
        val previous = lastBufferedPositionMs
        if (previous == null || buffered < previous) {
            lastBufferedPositionMs = buffered
            return false
        }
        // Compare against the last significant sample, so small increments accumulate.
        if (buffered - previous <= 80L) return false
        lastBufferedPositionMs = buffered
        return (buffered - positionMs.coerceAtLeast(0L)).coerceAtLeast(0L) < 6_000L
    }

    fun reset() {
        lastBufferedPositionMs = null
    }
}
