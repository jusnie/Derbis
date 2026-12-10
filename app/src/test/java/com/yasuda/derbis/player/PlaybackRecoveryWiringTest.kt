package com.yasuda.derbis.player

import java.nio.file.Files
import java.nio.file.Path
import org.junit.Assert.assertTrue
import org.junit.Test

/** Wiring guards complement the pure policy tests; they are not device/audio-output tests. */
class PlaybackRecoveryWiringTest {
    private fun service(): String = sequenceOf(
        Path.of("app/src/main/java/com/yasuda/derbis/player/PlaybackService.kt"),
        Path.of("src/main/java/com/yasuda/derbis/player/PlaybackService.kt")
    ).first(Files::exists).let(Files::readString)

    @Test
    fun asyncResolutionIsValidatedBeforeAnyQueueOrPlayerReplacement() {
        val restore = service().substringAfter("private suspend fun restoreCurrentPlayback(")
            .substringBefore("private fun startPlaybackWatchdog(")
        val guard = restore.indexOf("!shouldApplyPlaybackRecovery(")
        val queueWrite = restore.indexOf("queueEngine.updateTrackAt(")
        val playerWrite = restore.indexOf("player.setMediaItem(")
        assertTrue(guard > 0)
        assertTrue(queueWrite > guard)
        assertTrue(playerWrite > queueWrite)
        assertTrue(restore.contains("mediaSession?.player !== player"))
        assertTrue(restore.contains("playbackPausedByUser || shouldAbortActiveRecoveryRestore"))
    }

    @Test
    fun slowBufferProgressIsCheckedBeforeSchedulingWatchdogRecovery() {
        val watchdog = service().substringAfter("private fun inspectPlaybackWatchdog(")
            .substringBefore("private fun isPlaybackExpected(")
        val progress = watchdog.indexOf("watchdogBufferProgress.observe(")
        val recovery = watchdog.indexOf("scheduleWatchdogRecovery(")
        assertTrue(progress > 0)
        assertTrue(recovery > progress)
        assertTrue(watchdog.contains("if (fillingBuffer)"))
    }

    @Test
    fun retryBackoffChecksTheObservedPositionNotTheRequestedResumePosition() {
        val attempt = service().substringAfter("private suspend fun attemptServiceRecovery(")
            .substringBefore("private fun stopServiceRecoveryPausedByUser(")
        val delay = attempt.indexOf("delay(plan.delaysMs[attempt])")
        val guard = attempt.indexOf("shouldApplyPlaybackRecovery(")
        val restore = attempt.indexOf("restoreCurrentPlayback(")
        assertTrue(delay >= 0 && guard > delay && restore > guard)
        assertTrue(attempt.contains("plan.observedPositionMs"))
        assertTrue(attempt.contains("positionMs = plan.positionMs"))
    }
}
