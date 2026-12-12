package com.yasuda.derbis.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/** A traveling displacement, zero at both ends; no scale, opacity or idle animation. */
internal fun tidalLiquidDisplacement(y: Float, progress: Float): Float {
    if (progress <= 0f || progress >= 1f) return 0f
    val envelope = sin(PI * progress).toFloat()
    return sin(y * PI * 2 - progress * PI * 3).toFloat() * envelope
}

internal class TidalLiquidTouch(
    val source: MutableInteractionSource,
    val progress: State<Float>,
    val click: () -> Unit,
)

@Composable
internal fun rememberTidalLiquidTouch(enabled: Boolean = true, animationsEnabled: Boolean = true): TidalLiquidTouch {
    val source = remember { MutableInteractionSource() }
    val phase = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    var job by remember { mutableStateOf<Job?>(null) }
    var pressHandled by remember { mutableStateOf(false) }
    val allowed = LocalAnimationsEnabled.current && animationsEnabled && enabled
    val start: () -> Unit = {
        if (allowed) {
            job?.cancel()
            job = scope.launch {
                phase.snapTo(0f)
                phase.animateTo(1f, tween(560, easing = LinearEasing))
            }
        }
    }
    val latestStart by rememberUpdatedState(start)
    LaunchedEffect(source, allowed) {
        if (!allowed) {
            job?.cancel()
            phase.snapTo(1f)
            pressHandled = false
        }
        source.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> { pressHandled = true; latestStart() }
                is PressInteraction.Cancel -> {
                    pressHandled = false
                    job?.cancel()
                    job = scope.launch { phase.animateTo(1f, tween(110)) }
                }
                else -> Unit // Quick release completes the wave rather than cutting it off.
            }
        }
    }
    // Mask immediately when disabled, including the frame before the effect cancels.
    val visiblePhase = remember(allowed) { derivedStateOf { if (allowed) phase.value else 1f } }
    return TidalLiquidTouch(source, visiblePhase) {
        // Keyboard / TalkBack activation need not emit a pointer press.
        if (!pressHandled) start()
        pressHandled = false
    }
}

/** Slice only the small visual, never its 48dp hit area, semantics or layout. */
internal fun Modifier.tidalLiquidWave(progress: () -> Float, amplitude: Float = 2.4f): Modifier = drawWithContent {
    val phase = progress()
    if (phase <= 0f || phase >= 1f) {
        drawContent()
    } else {
        val bands = 32
        val bandHeight = size.height / bands
        repeat(bands) { band ->
            val top = band * bandHeight
            clipRect(left = -size.width, top = top, right = size.width * 2, bottom = top + bandHeight) {
                translate(left = tidalLiquidDisplacement((band + 0.5f) / bands, phase) * amplitude * density) {
                    this@drawWithContent.drawContent()
                }
            }
        }
    }
}
