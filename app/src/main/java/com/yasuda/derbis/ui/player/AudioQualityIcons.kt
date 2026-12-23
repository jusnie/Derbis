package com.yasuda.derbis.ui.player

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import java.util.Locale
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.yasuda.derbis.R
import com.yasuda.derbis.player.PlaybackService
import com.yasuda.derbis.ui.LocalAnimationsEnabled

@DrawableRes
internal fun audioQualityBadgeDrawableRes(label: String): Int? {
    val normalized = label.lowercase()
    return when {
        normalized.contains("atmos") || normalized.contains("dolby") -> R.drawable.ic_audio_dolby_atmos
        normalized.contains("hi-res") || normalized.contains("hires") ||
            normalized.contains("hi-fi") || normalized.contains("max") -> R.drawable.ic_audio_hires
        normalized.contains("lossless") || normalized.contains("flac") ||
            normalized.contains("alac") || normalized.contains("wav") -> R.drawable.ic_audio_lossless
        else -> null
    }
}

@Composable
internal fun rememberAudioBadgeIsPlaying(): State<Boolean> {
    val player by PlaybackService.activePlayerFlow.collectAsStateWithLifecycle()
    val playing = remember { mutableStateOf(false) }
    DisposableEffect(player) {
        val current = player
        if (current == null) {
            playing.value = false
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    playing.value = isPlaying
                }
            }
            playing.value = current.isPlaying
            current.addListener(listener)
            onDispose { current.removeListener(listener) }
        }
    }
    return playing
}

@Composable
internal fun AudioQualityVectorBadgeIcon(
    @DrawableRes drawableRes: Int,
    tint: Color,
    height: Dp = 12.dp,
    isPlaying: Boolean? = null,
    modifier: Modifier = Modifier
) {
    val observedPlaying by rememberAudioBadgeIsPlaying()
    val active = (isPlaying ?: observedPlaying) && LocalAnimationsEnabled.current
    val motionModifier = if (active) {
        val transition = rememberInfiniteTransition(label = "audio-quality-badge-motion")
        when (drawableRes) {
            R.drawable.ic_audio_dolby_atmos -> {
                val pulse by transition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "dolby-atmos-pulse"
                )
                Modifier.graphicsLayer {
                    // Opacity only: scaling the layer resamples the vector and softens its edges.
                    translationY = (-0.5f + 1.0f * pulse) * density
                    alpha = 0.74f + 0.26f * pulse
                }
            }

            R.drawable.ic_audio_lossless -> {
                val wave by transition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "lossless-wave-pulse"
                )
                Modifier.graphicsLayer {
                    // Opacity + sub-pixel drift keep the strokes crisp; no layer scaling.
                    translationX = (-0.9f + 1.8f * wave) * density
                    alpha = 0.78f + 0.22f * wave
                }
            }

            else -> {
                val resonance by transition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "hires-resonance-pulse"
                )
                Modifier.graphicsLayer {
                    // Opacity + sub-pixel drift keep the strokes crisp; no layer scaling.
                    translationY = (-0.6f + 1.2f * resonance) * density
                    alpha = 0.72f + 0.28f * resonance
                }
            }
        }
    } else {
        Modifier
    }

    Icon(
        painter = painterResource(id = drawableRes),
        contentDescription = null,
        tint = tint,
        modifier = modifier
            .height(height)
            .width(height * 1.5f)
            .then(motionModifier)
    )
}

internal val LocalOpenAudioPipeline = androidx.compose.runtime.compositionLocalOf<(() -> Unit)?> { null }

@Composable
internal fun PlayerLiveQualityBadge(
    isPlaying: Boolean? = null,
    tint: Color = Color.White.copy(alpha = 0.88f),
    containerColor: Color = Color.White.copy(alpha = 0.12f),
    borderColor: Color = Color.White.copy(alpha = 0.18f),
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    /** Larger type and chrome for hero placements like the Default player's seekbar. */
    large: Boolean = false
) {
    val spec by rememberPlayerAudioSpec()
    val label = remember(spec) { playerAudioBadgeLabel(spec) }
    if (label.isEmpty()) return
    val openPipeline = LocalOpenAudioPipeline.current
    val effectiveOnClick = onClick ?: openPipeline
    val pixel = com.yasuda.derbis.ui.theme.DerbisIsPixel
    val shape = if (pixel) androidx.compose.ui.graphics.RectangleShape else RoundedCornerShape(6.dp)
    val resolvedTint = if (pixel) com.yasuda.derbis.ui.theme.PixelPalette.text else tint
    val resolvedBg = if (pixel) com.yasuda.derbis.ui.theme.PixelPalette.panel else containerColor
    val resolvedBorder = if (pixel) com.yasuda.derbis.ui.theme.PixelPalette.outline else borderColor
    Row(
        modifier = modifier
            .clip(shape)
            .background(resolvedBg)
            .border(if (pixel) 1.5.dp else 0.7.dp, resolvedBorder, shape)
            .then(
                if (effectiveOnClick != null) {
                    Modifier.clickable(role = Role.Button, onClick = effectiveOnClick)
                } else Modifier
            )
            .padding(horizontal = if (large) 10.dp else 8.dp, vertical = if (large) 4.dp else 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (large) 6.dp else 5.dp)
    ) {
        audioQualityBadgeDrawableRes(label)?.let { iconRes ->
            AudioQualityVectorBadgeIcon(
                drawableRes = iconRes,
                tint = resolvedTint,
                height = if (large) 13.dp else 10.dp,
                isPlaying = isPlaying
            )
        }
        Text(
            text = label.uppercase(Locale.ROOT),
            color = resolvedTint,
            fontSize = if (large) 11.5.sp else 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.7.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
