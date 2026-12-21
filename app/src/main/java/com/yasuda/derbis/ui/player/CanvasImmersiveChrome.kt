package com.yasuda.derbis.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.yasuda.derbis.domain.DerbisCanvasQuality
import com.yasuda.derbis.feature.motion.MotionArtwork
import com.yasuda.derbis.ui.MotionArtworkLayer
import com.yasuda.derbis.ui.MotionArtworkPresentation
import kotlinx.coroutines.delay

internal const val CANVAS_IMMERSIVE_IDLE_TIMEOUT_MS = 5_000L

@Immutable
internal data class CanvasImmersiveState(
    val eligible: Boolean,
    val chromeHidden: Boolean,
    val chromeAlpha: Float,
    val canvasOverlayAlpha: Float,
    val wake: () -> Unit,
    val noteInteraction: () -> Unit
)

@Composable
internal fun rememberCanvasImmersiveState(
    canvasPlaying: Boolean,
    trackKey: String,
    animated: Boolean,
    idleTimeoutMs: Long = CANVAS_IMMERSIVE_IDLE_TIMEOUT_MS
): CanvasImmersiveState {
    var touchToken by remember(trackKey) { mutableIntStateOf(0) }
    var chromeHidden by remember(trackKey) { mutableStateOf(false) }

    LaunchedEffect(canvasPlaying, trackKey, touchToken) {
        chromeHidden = false
        if (canvasPlaying) {
            delay(idleTimeoutMs)
            chromeHidden = true
        }
    }

    val effectiveHidden = canvasPlaying && chromeHidden
    val chromeAlpha by animateFloatAsState(
        targetValue = if (effectiveHidden) 0f else 1f,
        animationSpec = if (!animated) snap() else tween(durationMillis = if (effectiveHidden) 550 else 240),
        label = "canvas-immersive-chrome-alpha"
    )
    val canvasOverlayAlpha by animateFloatAsState(
        targetValue = if (effectiveHidden) 1f else 0f,
        animationSpec = if (!animated) snap() else tween(durationMillis = if (effectiveHidden) 550 else 240),
        label = "canvas-immersive-overlay-alpha"
    )

    return CanvasImmersiveState(
        eligible = canvasPlaying,
        chromeHidden = effectiveHidden,
        chromeAlpha = chromeAlpha,
        canvasOverlayAlpha = canvasOverlayAlpha,
        wake = {
            chromeHidden = false
            touchToken += 1
        },
        noteInteraction = {
            if (chromeHidden) chromeHidden = false
            touchToken += 1
        }
    )
}

internal fun Modifier.canvasImmersiveTouchObserver(
    state: CanvasImmersiveState
): Modifier = pointerInput(state.eligible, state.chromeHidden) {
    if (!state.eligible) return@pointerInput
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        if (state.chromeHidden) {
            down.consume()
            state.wake()
        } else {
            state.noteInteraction()
        }
    }
}

@Composable
internal fun CanvasImmersiveFullScreenLayer(
    artwork: MotionArtwork?,
    quality: DerbisCanvasQuality,
    alpha: Float,
    modifier: Modifier = Modifier
) {
    if (artwork == null || alpha <= 0.01f) return
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { this.alpha = alpha }
            .background(Color.Black)
    ) {
        MotionArtworkLayer(
            artwork = artwork,
            enabled = true,
            cornerRadius = 0.dp,
            presentation = MotionArtworkPresentation.Immersive,
            quality = quality,
            modifier = Modifier.fillMaxSize(),
            staticArtwork = {}
        )
    }
}
