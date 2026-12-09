package com.yasuda.derbis.player

import androidx.media3.common.Player
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackBufferProgressTest {
    @Test
    fun fillingBufferDoesNotLookLikeAStalledStream() {
        val progress = PlaybackBufferProgress()
        assertFalse(progress.observe(Player.STATE_BUFFERING, 42_000L, 42_000L))
        assertTrue(progress.observe(Player.STATE_BUFFERING, 42_000L, 42_800L))
        assertTrue(progress.observe(Player.STATE_BUFFERING, 42_000L, 43_600L))
        assertTrue(progress.observe(Player.STATE_BUFFERING, 42_000L, 44_400L))
    }

    @Test
    fun slowButAdvancingDownloadCanFillForLongerThanTheWatchdogTimeout() {
        val progress = PlaybackBufferProgress()
        var lastAdvanceMs = 0L
        for (elapsedMs in 0L..30_000L step 5_000L) {
            if (progress.observe(Player.STATE_BUFFERING, 0L, elapsedMs / 10L)) lastAdvanceMs = elapsedMs
            assertTrue(elapsedMs - lastAdvanceMs < 15_000L)
        }
    }

    @Test
    fun stoppedDownloadStillAllowsBoundedRecovery() {
        val progress = PlaybackBufferProgress()
        progress.observe(Player.STATE_BUFFERING, 0L, 1_000L)
        repeat(10) { assertFalse(progress.observe(Player.STATE_BUFFERING, 0L, 1_000L)) }
    }

    @Test
    fun adequatelyBufferedButStuckOutputIsNotHiddenByMoreDownloads() {
        val progress = PlaybackBufferProgress()
        progress.observe(Player.STATE_BUFFERING, 42_000L, 47_000L)
        assertFalse(progress.observe(Player.STATE_BUFFERING, 42_000L, 48_000L))
        assertFalse(progress.observe(Player.STATE_BUFFERING, 42_000L, 50_000L))
    }

    @Test
    fun readyStateCannotPostponeOutputStallRecovery() {
        val progress = PlaybackBufferProgress()
        progress.observe(Player.STATE_BUFFERING, 0L, 500L)
        assertFalse(progress.observe(Player.STATE_READY, 0L, 1_000L))
        assertFalse(progress.observe(Player.STATE_READY, 0L, 2_000L))
    }

    @Test
    fun smallBufferAdvancesAccumulateInsteadOfBeingForgotten() {
        val progress = PlaybackBufferProgress()
        progress.observe(Player.STATE_BUFFERING, 0L, 0L)
        assertFalse(progress.observe(Player.STATE_BUFFERING, 0L, 40L))
        assertFalse(progress.observe(Player.STATE_BUFFERING, 0L, 80L))
        assertTrue(progress.observe(Player.STATE_BUFFERING, 0L, 120L))
    }

    @Test
    fun newTrackOrSeekStartsANewBufferBaseline() {
        val progress = PlaybackBufferProgress()
        progress.observe(Player.STATE_BUFFERING, 0L, 3_000L)
        progress.reset()
        assertFalse(progress.observe(Player.STATE_BUFFERING, 0L, 4_000L))
        assertFalse(progress.observe(Player.STATE_BUFFERING, 0L, 100L))
        assertTrue(progress.observe(Player.STATE_BUFFERING, 0L, 500L))
    }
}
