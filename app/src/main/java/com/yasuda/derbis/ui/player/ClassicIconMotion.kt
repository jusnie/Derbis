package com.yasuda.derbis.ui.player

import androidx.annotation.DrawableRes
import com.yasuda.derbis.R

internal enum class ClassicMotionIcon(@param:DrawableRes val resource: Int) {
    AudioDetails(R.drawable.ic_classic_audio_details),
    Headphones(R.drawable.ic_classic_headphones),
    PlaylistAdd(R.drawable.ic_classic_playlist_add),
    Queue(R.drawable.ic_classic_queue),
    Timing(R.drawable.ic_classic_lyrics_timing),
    Share(R.drawable.ic_classic_share),
    Expand(R.drawable.ic_classic_expand),
}

internal data class ClassicIconPartMotion(
    val x: Float = 0f, val y: Float = 0f, val degrees: Float = 0f,
    val pivotX: Float = 12f, val pivotY: Float = 12f,
)

/** Motion is in the glyph's 24-unit coordinate space; never scales or fades the button. */
internal fun classicIconPartMotion(icon: ClassicMotionIcon, part: String, progress: Float): ClassicIconPartMotion {
    val p = progress.coerceIn(0f, 1f)
    return when {
        icon == ClassicMotionIcon.AudioDetails && part == "detail" -> ClassicIconPartMotion(degrees = -12f * p)
        icon == ClassicMotionIcon.Headphones && part == "headset" -> ClassicIconPartMotion(y = -0.4f * p, degrees = -8f * p, pivotY = 8f)
        icon == ClassicMotionIcon.PlaylistAdd && part == "plus" -> ClassicIconPartMotion(degrees = 90f * p, pivotX = 18.25f, pivotY = 17f)
        icon == ClassicMotionIcon.Queue && part.startsWith("line") -> ClassicIconPartMotion(x = if (part == "line2") -1.8f * p else 1.2f * p)
        icon == ClassicMotionIcon.Timing && part == "hand" -> ClassicIconPartMotion(degrees = 135f * p, pivotY = 12.75f)
        icon == ClassicMotionIcon.Share && part == "arrow" -> ClassicIconPartMotion(y = -1.25f * p)
        icon == ClassicMotionIcon.Expand && part == "upper" -> ClassicIconPartMotion(x = -1.4f * p, y = -1.4f * p)
        icon == ClassicMotionIcon.Expand && part == "lower" -> ClassicIconPartMotion(x = 1.4f * p, y = 1.4f * p)
        else -> ClassicIconPartMotion()
    }
}
