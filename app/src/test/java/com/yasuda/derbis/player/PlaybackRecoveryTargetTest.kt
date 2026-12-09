package com.yasuda.derbis.player

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackRecoveryTargetTest {
    private val target = PlaybackRecoveryTarget(
        queueGeneration = 4L,
        queueIndex = 2,
        trackIdentity = "song-a",
        mediaId = "song-a",
        mediaUri = "https://example.test/audio-a",
        videoMode = false
    )

    private fun canRestore(current: PlaybackRecoveryTarget = target, positionMs: Long = 42_000L): Boolean =
        shouldApplyPlaybackRecovery(target, current, startedPositionMs = 42_000L, currentPositionMs = positionMs)

    @Test
    fun unchangedStalledPlaybackStillRecovers() {
        assertTrue(canRestore())
    }

    @Test
    fun queueReplacementOrReorderingInvalidatesDelayedRecovery() {
        assertFalse(canRestore(target.copy(queueGeneration = 5L)))
        assertFalse(canRestore(target.copy(queueIndex = 1)))
    }

    @Test
    fun skippingToAnotherSongCannotBeOverwrittenByOldResolution() {
        assertFalse(canRestore(target.copy(trackIdentity = "song-b")))
        assertFalse(canRestore(target.copy(mediaId = "song-b")))
    }

    @Test
    fun changingAudioVideoModeOrRefreshingTheStreamInvalidatesRecovery() {
        assertFalse(canRestore(target.copy(videoMode = true)))
        assertFalse(canRestore(target.copy(mediaUri = "https://example.test/refreshed")))
    }

    @Test
    fun seekForwardOrBackwardDuringResolutionWinsOverRecovery() {
        assertFalse(canRestore(positionMs = 50_000L))
        assertFalse(canRestore(positionMs = 20_000L))
    }

    @Test
    fun aStreamThatResumesAdvancingIsNotReprepared() {
        assertFalse(canRestore(positionMs = 43_000L))
        assertTrue(canRestore(positionMs = 42_250L))
        assertFalse(canRestore(positionMs = 42_251L))
    }

    @Test
    fun anEmptyPlayerForStickyRestoreIsAValidUnchangedTarget() {
        val empty = target.copy(mediaId = null, mediaUri = null)
        assertTrue(shouldApplyPlaybackRecovery(empty, empty, 0L, 0L))
        assertFalse(shouldApplyPlaybackRecovery(empty, target, 0L, 0L))
    }
}
