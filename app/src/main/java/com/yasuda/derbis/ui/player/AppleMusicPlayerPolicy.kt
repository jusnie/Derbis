package com.yasuda.derbis.ui.player

/** Missing, disabled and busy actions must not dispatch clicks. */
internal fun appleMusicActionEnabled(action: PlayerDockAction?): Boolean =
    action != null && action.enabled && !action.busy

/** A cancelled old gesture must never seek a newly selected track. */
internal fun appleMusicCanCommitSeek(requestTrackId: String?, currentTrackId: String?): Boolean =
    !requestTrackId.isNullOrBlank() && requestTrackId == currentTrackId

/** Three dock groups need 48 + 112 + 48dp; decorative inset must yield first. */
internal fun appleMusicDockInset(contentWidthDp: Float): Float =
    ((contentWidthDp - 208f) / 2f).coerceIn(0f, 46f)
