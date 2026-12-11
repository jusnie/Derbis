package com.yasuda.derbis.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.yasuda.derbis.ui.LocalAnimationsEnabled
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

private data class ClassicIconPath(val part: String, val path: Path, val style: VectorPath)

/**
 * Touch moves the glyph's named parts. No button scale, alpha transition, ripple or idle loop.
 * Press starts a finite gesture; a quick release does not cut it short. Cancel settles home.
 * Actions fire immediately on click, never after waiting for the animation.
 */
@Composable
internal fun ClassicMotionIconButton(
    icon: ClassicMotionIcon,
    label: String,
    onClick: () -> Unit,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    iconSize: Dp = 24.dp,
    containerColor: Color = Color.Transparent,
) {
    val source = remember { MutableInteractionSource() }
    val amount = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var motionJob by remember { mutableStateOf<Job?>(null) }
    var pressHandled by remember { mutableStateOf(false) }
    val motionAllowed = animationsEnabled && LocalAnimationsEnabled.current
    val play: () -> Unit = {
        if (enabled && motionAllowed) {
            motionJob?.cancel()
            motionJob = scope.launch {
                amount.snapTo(0f)
                amount.animateTo(1f, tween(170, easing = FastOutSlowInEasing))
                amount.animateTo(0f, tween(250, easing = FastOutSlowInEasing))
            }
        }
    }
    val latestPlay by rememberUpdatedState(play)
    LaunchedEffect(source, enabled, motionAllowed) {
        if (!enabled || !motionAllowed) {
            motionJob?.cancel()
            amount.snapTo(0f)
            pressHandled = false
        }
        source.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> { pressHandled = true; latestPlay() }
                is PressInteraction.Cancel -> {
                    pressHandled = false
                    motionJob?.cancel()
                    motionJob = scope.launch { amount.animateTo(0f, tween(110)) }
                }
                // Release is not cancellation: let even a very short tap finish its movement.
                else -> Unit
            }
        }
    }
    val vector = ImageVector.vectorResource(icon.resource)
    val paths = remember(vector) {
        vector.root.filterIsInstance<VectorGroup>().flatMap { group ->
            group.filterIsInstance<VectorPath>().map { path ->
                ClassicIconPath(group.name, PathParser().addPathNodes(path.pathData).toPath().apply {
                    fillType = path.pathFillType
                }, path)
            }
        }
    }
    val mirrored = icon == ClassicMotionIcon.Queue && LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        modifier = modifier.size(48.dp)
            .background(containerColor, CircleShape)
            .semantics { contentDescription = label }
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button) {
                // TalkBack/semantic clicks may have no physical PressInteraction.
                if (!pressHandled) play()
                pressHandled = false
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(iconSize)) {
            val progress = amount.value
            // Coordinate normalization only. Press never changes icon or button size.
            scale(size.width / 24f, size.height / 24f, pivot = Offset.Zero) {
                scale(if (mirrored) -1f else 1f, 1f, pivot = Offset(12f, 12f)) {
                    paths.forEach { layer ->
                        val movement = classicIconPartMotion(icon, layer.part, progress)
                        withTransform({
                            translate(movement.x, movement.y)
                            rotate(movement.degrees, Offset(movement.pivotX, movement.pivotY))
                        }) {
                            val style = layer.style
                            // Disabled colour is static, never a touch/fade effect.
                            val visibility = if (enabled) 1f else 0.4f
                            style.fill?.let { drawPath(layer.path, it, alpha = style.fillAlpha * visibility) }
                            style.stroke?.let {
                                drawPath(layer.path, it, alpha = style.strokeAlpha * visibility,
                                    style = Stroke(style.strokeLineWidth, style.strokeLineMiter, style.strokeLineCap, style.strokeLineJoin))
                            }
                        }
                    }
                }
            }
        }
    }
}
