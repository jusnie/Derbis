package com.yasuda.derbis.ui.player

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.domain.LyricLine
import com.yasuda.derbis.ui.GlassLensTier
import com.yasuda.derbis.ui.LocalDerbisGlassAccessibility
import com.yasuda.derbis.ui.LocalDerbisGlassTier
import com.yasuda.derbis.ui.components.LocalDerbisPlayerBackdrop
import com.yasuda.derbis.ui.components.backdrop.backdrops.LayerBackdrop
import com.yasuda.derbis.ui.components.backdrop.drawBackdrop
import com.yasuda.derbis.ui.components.backdrop.effects.droplet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.withTimeoutOrNull

private val LensWidth = 212.dp
private val LensHeight = 228.dp
private val LensFallbackShape = RoundedCornerShape(percent = 50)
private const val HoldRevealDelayMs = 150L

@Composable
internal fun ArtworkLyricLensOverlay(
    center: Offset?,
    lines: List<LyricLine>,
    positionProvider: (() -> Long)?,
    fallbackPositionMs: Long,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val backdrop = LocalDerbisPlayerBackdrop.current
    val tier = LocalDerbisGlassTier.current
    val refractionReady = backdrop != null &&
        tier != GlassLensTier.Efficient &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        !LocalDerbisGlassAccessibility.current.increasedContrast
    if (refractionReady) {
        RefractionDropletLens(
            backdrop = backdrop!!,
            center = center,
            lines = lines,
            positionProvider = positionProvider,
            fallbackPositionMs = fallbackPositionMs,
            accent = accent,
            modifier = modifier
        )
    } else {
        LiquidChromeDropletLens(
            center = center,
            lines = lines,
            positionProvider = positionProvider,
            fallbackPositionMs = fallbackPositionMs,
            accent = accent,
            modifier = modifier
        )
    }
}

private class LiquidDropletShape(
    private val time: Float,
    private val wobbleAmp: Float,
    private val velX: Float,
    private val velY: Float
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        if (size.width <= 0f || size.height <= 0f) {
            return Outline.Generic(Path())
        }
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val rx = size.width * 0.475f
        val ry = size.height * 0.475f
        val amp = wobbleAmp.coerceIn(0.01f, 0.085f)
        val steps = 48
        val vxNorm = (velX / 1400f).coerceIn(-0.45f, 0.45f)
        val vyNorm = (velY / 1400f).coerceIn(-0.45f, 0.45f)

        val points = Array(steps) { i ->
            val theta = (i.toFloat() / steps) * (2f * PI.toFloat())
            val c = cos(theta)
            val s = sin(theta)
            val wave1 = sin(2f * theta + time * 3.1f) * 0.46f
            val wave2 = sin(3f * theta - time * 4.3f) * 0.34f
            val wave3 = sin(5f * theta + time * 2.5f) * 0.20f
            val dragLag = (c * vxNorm + s * vyNorm) * 0.055f
            val radialScale = 1f + amp * (wave1 + wave2 + wave3) - dragLag
            Offset(
                x = cx + rx * radialScale * c,
                y = cy + ry * radialScale * s
            )
        }

        val path = Path()
        for (i in 0 until steps) {
            val prev = points[(i - 1 + steps) % steps]
            val curr = points[i]
            val next = points[(i + 1) % steps]
            val midPrev = Offset((prev.x + curr.x) * 0.5f, (prev.y + curr.y) * 0.5f)
            val midNext = Offset((curr.x + next.x) * 0.5f, (curr.y + next.y) * 0.5f)
            if (i == 0) {
                path.moveTo(midPrev.x, midPrev.y)
            }
            path.quadraticTo(curr.x, curr.y, midNext.x, midNext.y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

private class DropletPhysics {
    val posXState = mutableFloatStateOf(Float.NaN)
    val posYState = mutableFloatStateOf(Float.NaN)
    val velXState = mutableFloatStateOf(0f)
    val velYState = mutableFloatStateOf(0f)
    val speedState = mutableFloatStateOf(0f)
    val scaleXState = mutableFloatStateOf(1f)
    val scaleYState = mutableFloatStateOf(1f)
    val wobbleState = mutableFloatStateOf(0.85f)
    val contourWobbleState = mutableFloatStateOf(0.022f)

    private var targetX = Float.NaN
    private var targetY = Float.NaN
    private var dirX = 0f
    private var dirY = 1f
    private var squash = 0f
    private var squashVel = 0f
    private var lastTargetX = Float.NaN
    private var lastTargetY = 0f
    private var lastNanos = 0L

    fun onPosition(x: Float, y: Float, nanos: Long, snap: Boolean = false) {
        targetX = x
        targetY = y
        if (snap || posXState.floatValue.isNaN()) {
            posXState.floatValue = x
            posYState.floatValue = y
            velXState.floatValue = 0f
            velYState.floatValue = 0f
            squash = 0.14f
            squashVel = -1.6f
            lastTargetX = x
            lastTargetY = y
            lastNanos = nanos
            return
        }
        val dt = (nanos - lastNanos) / 1_000_000_000f
        if (dt <= 0.0005f) return
        val dx = x - lastTargetX
        val dy = y - lastTargetY
        val instant = hypot(dx, dy) / dt
        speedState.floatValue = speedState.floatValue * 0.55f + instant * 0.45f
        if (instant > 24f) {
            val inv = 1f / instant
            var nx = dirX * 0.65f + dx * inv * 0.35f
            var ny = dirY * 0.65f + dy * inv * 0.35f
            val n = hypot(nx, ny)
            if (n > 0.001f) {
                nx /= n
                ny /= n
            }
            dirX = nx
            dirY = ny
        }
        squashVel += (instant / 620f).coerceAtMost(1.35f) * 2.5f
        lastTargetX = x
        lastTargetY = y
        lastNanos = nanos
    }

    fun tick(dtSeconds: Float) {
        val dt = dtSeconds.coerceIn(0f, 0.04f)
        if (dt <= 0f) return

        if (!targetX.isNaN() && !posXState.floatValue.isNaN()) {
            val stiffness = 240f
            val damping = 17.5f
            val ax = (targetX - posXState.floatValue) * stiffness - velXState.floatValue * damping
            val ay = (targetY - posYState.floatValue) * stiffness - velYState.floatValue * damping
            velXState.floatValue += ax * dt
            velYState.floatValue += ay * dt
            posXState.floatValue += velXState.floatValue * dt
            posYState.floatValue += velYState.floatValue * dt
        }

        val followSpeed = hypot(velXState.floatValue, velYState.floatValue)
        val decay = 0.88f.pow(dt * 60f)
        val speed = maxOf(speedState.floatValue * decay, followSpeed)
        speedState.floatValue = speed

        squashVel += (-squash * 175f - squashVel * 9.8f) * dt
        squash = (squash + squashVel * dt).coerceIn(-1.45f, 1.45f)

        val stretch = (speed * 0.00018f).coerceAtMost(0.24f)
        val sx = (1f + stretch * kotlin.math.abs(dirX) - stretch * kotlin.math.abs(dirY) * 0.45f + squash * 0.14f)
            .coerceIn(0.84f, 1.24f)
        val sy = (1f + stretch * kotlin.math.abs(dirY) - stretch * kotlin.math.abs(dirX) * 0.45f - squash * 0.14f)
            .coerceIn(0.84f, 1.24f)
        scaleXState.floatValue = sx
        scaleYState.floatValue = sy
        wobbleState.floatValue = 0.85f + (speed * 0.00085f).coerceAtMost(0.85f)
        contourWobbleState.floatValue = (0.018f + (speed * 0.000032f) + kotlin.math.abs(squash) * 0.024f)
            .coerceIn(0.018f, 0.072f)
    }
}

@Composable
private fun LocalizedLensLyricsPortal(
    stageWidth: Dp,
    stageHeight: Dp,
    lensLeftPx: Float,
    lensTopPx: Float,
    windowLines: List<LyricLine>,
    positionMs: Long,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = 1.07f
                scaleY = 1.07f
            },
        contentAlignment = Alignment.TopStart
    ) {
        Column(
            modifier = Modifier
                .wrapContentSize(align = Alignment.TopStart, unbounded = true)
                .size(stageWidth, stageHeight)
                .offset { IntOffset(-lensLeftPx.roundToInt(), -lensTopPx.roundToInt()) }
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            windowLines.forEach { line ->
                val isCurrent = line.startMs <= positionMs && positionMs < line.endMs
                Text(
                    text = line.text,
                    color = Color.White.copy(alpha = if (isCurrent) 0.98f else 0.56f),
                    fontSize = if (isCurrent) 22.sp else 18.sp,
                    lineHeight = if (isCurrent) 27.sp else 23.sp,
                    fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun LiquidChromeDropletLens(
    center: Offset?,
    lines: List<LyricLine>,
    positionProvider: (() -> Long)?,
    fallbackPositionMs: Long,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val alpha by animateFloatAsState(
        targetValue = if (center != null) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "lyric-lens-alpha"
    )
    var lastCenter by remember { mutableStateOf(Offset(120f, 140f)) }
    val physics = remember { DropletPhysics() }
    val timeState = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(center) {
        if (center != null) {
            val firstWake = alpha <= 0.05f
            lastCenter = center
            physics.onPosition(center.x, center.y, System.nanoTime(), snap = firstWake)
        }
    }

    if (alpha <= 0.012f) {
        return
    }

    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { frame ->
                val dt = if (last == 0L) 0f else (frame - last) / 1_000_000_000f
                last = frame
                physics.tick(dt)
                timeState.floatValue = frame / 1_000_000_000f
            }
        }
    }

    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(140)
            tick += 1
        }
    }
    @Suppress("UNUSED_EXPRESSION") tick
    val positionMs = positionProvider?.invoke() ?: fallbackPositionMs

    val activeLines = remember(lines) {
        lines.filter { !it.isMetadata && !it.isInstrumental && it.text.isNotBlank() }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val stageWidthDp = maxWidth
        val stageHeightDp = maxHeight
        val lensW = with(density) { LensWidth.toPx() }
        val lensH = with(density) { LensHeight.toPx() }
        val maxW = constraints.maxWidth.toFloat()
        val maxH = constraints.maxHeight.toFloat()

        val rawX = if (physics.posXState.floatValue.isNaN()) (center ?: lastCenter).x else physics.posXState.floatValue
        val rawY = if (physics.posYState.floatValue.isNaN()) (center ?: lastCenter).y else physics.posYState.floatValue
        val cx = rawX.coerceIn(lensW / 2f + 4f, (maxW - lensW / 2f - 4f).coerceAtLeast(lensW / 2f + 4f))
        val cy = rawY.coerceIn(lensH / 2f + 4f, (maxH - lensH / 2f - 4f).coerceAtLeast(lensH / 2f + 4f))
        val lensLeftPx = cx - lensW / 2f
        val lensTopPx = cy - lensH / 2f

        val windowLines = rememberLyricWindow(activeLines, positionMs)
        val dropletShape = LiquidDropletShape(
            time = timeState.floatValue,
            wobbleAmp = physics.contourWobbleState.floatValue,
            velX = physics.velXState.floatValue,
            velY = physics.velYState.floatValue
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(lensLeftPx.roundToInt(), lensTopPx.roundToInt()) }
                .size(LensWidth, LensHeight)
                .alpha(alpha)
                .graphicsLayer {
                    scaleX = physics.scaleXState.floatValue
                    scaleY = physics.scaleYState.floatValue
                }
                .shadow(elevation = 24.dp, shape = dropletShape, clip = false)
                .clip(dropletShape)
        ) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0xFF0A0B10).copy(alpha = 0.56f),
                            0.35f to Color(0xFF0D0E15).copy(alpha = 0.44f),
                            0.72f to Color(0xFF090A10).copy(alpha = 0.52f),
                            1f to accent.copy(alpha = 0.34f)
                        )
                    )
            )

            LocalizedLensLyricsPortal(
                stageWidth = stageWidthDp,
                stageHeight = stageHeightDp,
                lensLeftPx = lensLeftPx,
                lensTopPx = lensTopPx,
                windowLines = windowLines,
                positionMs = positionMs
            )

            Box(
                Modifier
                    .matchParentSize()
                    .drawBehind {
                        if (size.width <= 0f || size.height <= 0f) return@drawBehind
                        val shiftX = (-physics.velXState.floatValue * 0.000045f).coerceIn(-0.08f, 0.08f)
                        val shiftY = (-physics.velYState.floatValue * 0.000045f).coerceIn(-0.08f, 0.08f)
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.30f),
                                    Color(0xFFB5ECFF).copy(alpha = 0.10f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * (0.32f + shiftX), size.height * (0.20f + shiftY)),
                                radius = (size.width * 0.55f).coerceAtLeast(1f)
                            )
                        )
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.22f)
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.5f),
                                radius = (size.maxDimension * 0.54f).coerceAtLeast(1f)
                            )
                        )
                        val ripple = (physics.speedState.floatValue / 1400f).coerceIn(0f, 1f)
                        if (ripple > 0.05f) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.16f * ripple),
                                radius = size.minDimension * (0.36f + 0.05f * sin(timeState.floatValue * 8f)),
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                        }
                    }
            )

            Box(
                Modifier
                    .matchParentSize()
                    .border(
                        width = 1.6.dp,
                        brush = Brush.linearGradient(
                            0f to Color.White.copy(alpha = 0.78f),
                            0.32f to Color(0xFFA8E8FF).copy(alpha = 0.32f),
                            0.68f to accent.copy(alpha = 0.44f),
                            1f to Color.White.copy(alpha = 0.46f)
                        ),
                        shape = dropletShape
                    )
            )
        }
    }
}

@Composable
private fun RefractionDropletLens(
    backdrop: LayerBackdrop,
    center: Offset?,
    lines: List<LyricLine>,
    positionProvider: (() -> Long)?,
    fallbackPositionMs: Long,
    accent: Color,
    modifier: Modifier
) {
    val chromatic = LocalDerbisGlassTier.current == GlassLensTier.Full
    val alpha by animateFloatAsState(
        targetValue = if (center != null) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "lens-alpha"
    )
    var lastCenter by remember { mutableStateOf(Offset(120f, 140f)) }
    val physics = remember { DropletPhysics() }
    val timeState = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(center) {
        if (center != null) {
            val firstWake = alpha <= 0.05f
            lastCenter = center
            physics.onPosition(center.x, center.y, System.nanoTime(), snap = firstWake)
        }
    }

    if (alpha <= 0.012f) {
        return
    }

    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { frame ->
                val dt = if (last == 0L) 0f else (frame - last) / 1_000_000_000f
                last = frame
                physics.tick(dt)
                timeState.floatValue = frame / 1_000_000_000f
            }
        }
    }

    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(140)
            tick += 1
        }
    }
    @Suppress("UNUSED_EXPRESSION") tick
    val positionMs = positionProvider?.invoke() ?: fallbackPositionMs

    val activeLines = remember(lines) {
        lines.filter { !it.isMetadata && !it.isInstrumental && it.text.isNotBlank() }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val stageWidthDp = maxWidth
        val stageHeightDp = maxHeight
        val lensW = with(density) { LensWidth.toPx() }
        val lensH = with(density) { LensHeight.toPx() }
        val maxW = constraints.maxWidth.toFloat()
        val maxH = constraints.maxHeight.toFloat()

        val rawX = if (physics.posXState.floatValue.isNaN()) (center ?: lastCenter).x else physics.posXState.floatValue
        val rawY = if (physics.posYState.floatValue.isNaN()) (center ?: lastCenter).y else physics.posYState.floatValue
        val cx = rawX.coerceIn(lensW / 2f + 4f, (maxW - lensW / 2f - 4f).coerceAtLeast(lensW / 2f + 4f))
        val cy = rawY.coerceIn(lensH / 2f + 4f, (maxH - lensH / 2f - 4f).coerceAtLeast(lensH / 2f + 4f))
        val lensLeftPx = cx - lensW / 2f
        val lensTopPx = cy - lensH / 2f

        val windowLines = rememberLyricWindow(activeLines, positionMs)
        val dropletShape = LiquidDropletShape(
            time = timeState.floatValue,
            wobbleAmp = physics.contourWobbleState.floatValue,
            velX = physics.velXState.floatValue,
            velY = physics.velYState.floatValue
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(lensLeftPx.roundToInt(), lensTopPx.roundToInt()) }
                .size(LensWidth, LensHeight)
                .alpha(alpha)
                .graphicsLayer {
                    scaleX = physics.scaleXState.floatValue
                    scaleY = physics.scaleYState.floatValue
                }
                .shadow(elevation = 24.dp, shape = dropletShape, clip = false)
                .clip(dropletShape)
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { LensFallbackShape },
                    effects = {
                        droplet(
                            time = timeState.floatValue,
                            magnification = 1.18f,
                            wobble = physics.wobbleState.floatValue,
                            chromaticAberration = chromatic
                        )
                    },
                    highlight = null,
                    shadow = null,
                    onDrawSurface = {
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.42f),
                                0.35f to Color.Black.copy(alpha = 0.28f),
                                0.72f to Color.Black.copy(alpha = 0.32f),
                                1f to Color.Black.copy(alpha = 0.48f)
                            ),
                            size = size
                        )
                    },
                    backdropScale = 0.5f
                )
        ) {
            LocalizedLensLyricsPortal(
                stageWidth = stageWidthDp,
                stageHeight = stageHeightDp,
                lensLeftPx = lensLeftPx,
                lensTopPx = lensTopPx,
                windowLines = windowLines,
                positionMs = positionMs
            )

            Box(
                Modifier
                    .matchParentSize()
                    .drawBehind {
                        if (size.width <= 0f || size.height <= 0f) return@drawBehind
                        val shiftX = (-physics.velXState.floatValue * 0.000045f).coerceIn(-0.08f, 0.08f)
                        val shiftY = (-physics.velYState.floatValue * 0.000045f).coerceIn(-0.08f, 0.08f)
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.28f),
                                    Color(0xFFB5ECFF).copy(alpha = 0.08f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * (0.32f + shiftX), size.height * (0.20f + shiftY)),
                                radius = (size.width * 0.56f).coerceAtLeast(1f)
                            )
                        )
                    }
            )

            Box(
                Modifier
                    .matchParentSize()
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            0f to Color.White.copy(alpha = 0.72f),
                            0.35f to Color(0xFFA8E8FF).copy(alpha = 0.28f),
                            0.72f to accent.copy(alpha = 0.38f),
                            1f to Color.White.copy(alpha = 0.40f)
                        ),
                        shape = dropletShape
                    )
            )
        }
    }
}

@Composable
private fun rememberLyricWindow(lines: List<LyricLine>, positionMs: Long): List<LyricLine> {
    return remember(lines, positionMs / 600L) {
        if (lines.isEmpty()) {
            emptyList()
        } else {
            val activeIndex = lines.indexOfLast { it.startMs <= positionMs }.let { if (it >= 0) it else 0 }
            val half = 3
            val lower = (activeIndex - half).coerceIn(0, (lines.size - (half * 2 + 1)).coerceAtLeast(0))
            lines.subList(lower, minOf(lines.size, lower + half * 2 + 1)).toList()
        }
    }
}

internal fun Modifier.artworkHoldLens(
    onCenter: (Offset?) -> Unit,
    onReveal: () -> Unit
): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        onCenter(null)
        val down = awaitFirstDown(requireUnconsumed = false)
        val start = down.position
        val slop = viewConfiguration.touchSlop

        var moved = false
        var releasedEarly = false
        val revealDeadline = System.currentTimeMillis() + HoldRevealDelayMs
        while (true) {
            val remaining = revealDeadline - System.currentTimeMillis()
            if (remaining <= 0L) break
            val event = withTimeoutOrNull(remaining) { awaitPointerEvent() }
            if (event == null) break
            var allUp = true
            for (change in event.changes) {
                if (change.pressed) {
                    allUp = false
                    if (hypot((change.position - start).x, (change.position - start).y) > slop) {
                        moved = true
                    }
                }
            }
            if (allUp) releasedEarly = true
            if (moved || releasedEarly) break
        }
        if (moved || releasedEarly) {
            onCenter(null)
            return@awaitEachGesture
        }
        onCenter(start)
        onReveal()

        while (true) {
            val event = awaitPointerEvent()
            var anyPressed = false
            for (change in event.changes) {
                if (change.pressed) {
                    anyPressed = true
                    change.consume()
                    onCenter(change.position)
                }
            }
            if (!anyPressed) break
        }
        onCenter(null)
    }
}
