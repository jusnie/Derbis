package com.yasuda.derbis.player

/** Identifies the playback request that owns delayed recovery, not just the song's ID. */
internal data class PlaybackRecoveryTarget(
    val queueGeneration: Long,
    val queueIndex: Int,
    val trackIdentity: String?,
    val mediaId: String?,
    val mediaUri: String?,
    val videoMode: Boolean
)

internal fun shouldApplyPlaybackRecovery(
    expected: PlaybackRecoveryTarget,
    current: PlaybackRecoveryTarget,
    startedPositionMs: Long,
    currentPositionMs: Long
): Boolean = expected == current &&
    kotlin.math.abs(currentPositionMs.coerceAtLeast(0L) - startedPositionMs.coerceAtLeast(0L)) <= 250L
