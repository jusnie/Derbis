package com.yasuda.derbis.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.yasuda.derbis.ui.derbisSafeTopPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import com.yasuda.derbis.ui.pixelHardShadow
import com.yasuda.derbis.ui.theme.DerbisIsLiquidGlass
import com.yasuda.derbis.ui.theme.DerbisIsPixel
import com.yasuda.derbis.ui.theme.DerbisViolet
import com.yasuda.derbis.ui.theme.PixelDesign
import com.yasuda.derbis.ui.theme.PixelPalette
import com.yasuda.derbis.ui.theme.PixelifyFont
import androidx.compose.ui.geometry.Offset
import kotlin.math.sin
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.yasuda.derbis.domain.RepeatMode
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.ui.PlayerDarkSurface
import com.yasuda.derbis.ui.components.DerbisLoadingIndicator
import com.yasuda.derbis.ui.components.DerbisPlayPauseGlyph
import com.yasuda.derbis.ui.components.DerbisPressScale
import com.yasuda.derbis.ui.components.PlayerControlLabels
import com.yasuda.derbis.ui.components.PlayerIcon
import com.yasuda.derbis.ui.components.derbisPressable
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.playerMix
import com.yasuda.derbis.ui.theme.DerbisHapticAction
import com.yasuda.derbis.ui.theme.DerbisMotion
import com.yasuda.derbis.ui.theme.DerbisPlayerDesign
import com.yasuda.derbis.ui.theme.LocalDerbisHaptics

private val FlowScrollingStage = 300.dp
private val FlowStageCorner = 0.dp
private val FlowCoverShadow = 22.dp
private const val FlowCoverPressScale = 0.965f
private const val FlowLightPlaying = 0.46f
private const val FlowLightPaused = 0.24f
private const val FlowLightAmoledFactor = 0.55f
private const val FlowLightReach = 0.86f
private const val FlowFloorDepth = 0.86f
private const val FlowFloorStart = 0.46f
private const val FlowArtistAlpha = 0.74f
private const val FlowFixedActionCount = 2

internal const val FlowLeafMajor = 0.34f
internal const val FlowLeafMinor = 0.09f
internal const val FlowRestCorner = 0.19f
private const val FlowSideMajor = 0.42f
private const val FlowSideMinor = 0.16f
private const val FlowPressedCorner = 0.5f

internal data class FlowLeafShape(
    val major: Float,
    val minor: Float,
    val mirrored: Boolean = false
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val side = size.minDimension
        val big = (side * major).coerceIn(0f, side / 2)
        val small = (side * minor).coerceIn(0f, side / 2)
        val startLeads = if (mirrored) layoutDirection == LayoutDirection.Rtl else layoutDirection == LayoutDirection.Ltr
        val topLeft = if (startLeads) big else small
        val topRight = if (startLeads) small else big
        return Outline.Rounded(
            RoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = size.height,
                topLeftCornerRadius = CornerRadius(topLeft),
                topRightCornerRadius = CornerRadius(topRight),
                bottomRightCornerRadius = CornerRadius(topLeft),
                bottomLeftCornerRadius = CornerRadius(topRight)
            )
        )
    }
}

internal fun flowCoverShape(playProgress: Float): FlowLeafShape = FlowLeafShape(
    major = lerp(FlowRestCorner, FlowLeafMajor, playProgress),
    minor = lerp(FlowRestCorner, FlowLeafMinor, playProgress)
)

internal fun flowLandingShape(fraction: Float, startCorner: Float, side: Float, playing: Boolean): FlowLeafShape {
    val progress = if (playing) 1f else 0f
    val start = if (side > 0f) (startCorner / side).coerceIn(0f, 0.5f) else 0f
    return FlowLeafShape(
        major = lerp(start, lerp(FlowRestCorner, FlowLeafMajor, progress), fraction),
        minor = lerp(start, lerp(FlowRestCorner, FlowLeafMinor, progress), fraction)
    )
}

@Composable
internal fun PlayerFlowDeck(
    track: Track,
    slots: PlayerDeckSlots,
    surfaces: PlayerSurfaceTokens,
    isFavorite: Boolean,
    isPlaying: Boolean,
    isResolving: Boolean,
    shuffleOn: Boolean,
    repeatMode: RepeatMode,
    labels: PlayerControlLabels,
    animated: Boolean,
    compact: Boolean,
    scrollable: Boolean,
    gutter: Dp,
    artworkCap: Dp,
    stepDirection: Int,
    onArtistClick: (Int) -> Unit,
    onToggleFavorite: () -> Unit,
    onShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onRepeat: () -> Unit,
    modifier: Modifier = Modifier,
    headlineModifier: Modifier = Modifier
) {
    val metrics = flowDeckMetrics(compact)
    val glow by animateColorAsState(
        targetValue = surfaces.glow.copy(alpha = 1f),
        animationSpec = DerbisPlayerDesign.motion(animated, DerbisPlayerDesign.paletteTween()),
        label = "player-flow-glow"
    )
    val playProgress = animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = if (animated) {
            spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)
        } else {
            snap()
        },
        label = "player-flow-play"
    )
    val pixel = DerbisIsPixel
    val defaultFlat = !pixel && !com.yasuda.derbis.ui.theme.DerbisIsPrism
    val floor = when {
        pixel -> Color.Transparent
        surfaces.amoled -> Color.Black
        defaultFlat -> glow.playerMix(Color.Black, 0.72f)
        else -> glow.playerMix(PlayerDarkSurface, FlowFloorDepth)
    }
    Column(
        modifier = modifier
            .then(
                when {
                    pixel -> Modifier
                    defaultFlat -> Modifier.drawBehind {
                        drawRect(
                            Brush.verticalGradient(
                                0f to glow.playerMix(Color.Black, 0.40f).copy(alpha = 0.60f),
                                0.55f to glow.playerMix(Color.Black, 0.60f).copy(alpha = 0.78f),
                                1f to floor,
                                startY = 0f,
                                endY = size.height
                            )
                        )
                    }
                    else -> Modifier.drawBehind {
                        drawRect(
                            Brush.verticalGradient(
                                FlowFloorStart to Color.Transparent,
                                1f to floor,
                                startY = 0f,
                                endY = size.height
                            )
                        )
                    }
                }
            )
            .derbisSafeTopPadding()
            .navigationBarsPadding()
            .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(
                start = gutter,
                end = gutter,
                top = DerbisPlayerDesign.SpaceXs,
                bottom = metrics.bottom
            )
    ) {
        slots.header()
        FlowStage(
            track = track,
            slots = slots,
            glow = glow,
            amoled = surfaces.amoled,
            playProgress = playProgress,
            animated = animated,
            artworkCap = artworkCap,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (scrollable) Modifier.height(FlowScrollingStage) else Modifier.weight(1f))
                .padding(top = if (defaultFlat) 0.dp else metrics.stagePadding, bottom = if (defaultFlat) 20.dp else metrics.stagePadding)
        )
        FlowHeadline(
            track = track,
            surfaces = surfaces,
            isFavorite = isFavorite,
            animated = animated,
            compact = compact,
            stepDirection = stepDirection,
            onArtistClick = onArtistClick,
            onToggleFavorite = onToggleFavorite,
            modifier = headlineModifier
        )
        Spacer(Modifier.height(metrics.headlineGap))
        slots.engagement(track)
        slots.progress(if (defaultFlat) PlayerProgressStyle.Classic else PlayerProgressStyle.Expressive)
        Spacer(Modifier.height(metrics.progressGap))
        FlowTransport(
            isPlaying = isPlaying,
            isResolving = isResolving,
            playProgress = playProgress,
            labels = labels,
            metrics = metrics,
            surfaces = surfaces,
            animated = animated,
            onPrevious = onPrevious,
            onTogglePlay = onTogglePlay,
            onNext = onNext
        )
        Spacer(Modifier.height(metrics.actionGap))
        slots.chips()
        FlowActionRow(
            track = track,
            slots = slots,
            surfaces = surfaces,
            shuffleOn = shuffleOn,
            repeatMode = repeatMode,
            labels = labels,
            animated = animated,
            onShuffle = onShuffle,
            onRepeat = onRepeat
        )
    }
}

@Composable
private fun FlowStage(
    track: Track,
    slots: PlayerDeckSlots,
    glow: Color,
    amoled: Boolean,
    playProgress: State<Float>,
    animated: Boolean,
    artworkCap: Dp,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val pressScale = animateFloatAsState(
        targetValue = if (pressed && animated) FlowCoverPressScale else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "player-flow-press"
    )
    val pixel = DerbisIsPixel
    val defaultFlat = !pixel && !com.yasuda.derbis.ui.theme.DerbisIsPrism
    val lightScale = if (amoled) FlowLightAmoledFactor else 1f
    BoxWithConstraints(
        modifier = modifier
            .then(
                if (pixel || defaultFlat) {
                    Modifier
                } else {
                    Modifier.drawBehind {
                        val light = lerp(FlowLightPaused, FlowLightPlaying, playProgress.value) * lightScale
                        val radius = size.minDimension * FlowLightReach
                        drawCircle(
                            brush = Brush.radialGradient(
                                0f to glow.copy(alpha = light),
                                0.55f to glow.copy(alpha = light * 0.36f),
                                1f to Color.Transparent,
                                center = center,
                                radius = radius
                            ),
                            radius = radius,
                            center = center
                        )
                    }
                }
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    pressed = true
                    waitForUpOrCancellation(pass = PointerEventPass.Initial)
                    pressed = false
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val side = minOf(maxWidth, maxHeight, artworkCap)
        if (pixel) {
            KawaiiPinkPixelStage(
                track = track,
                slots = slots,
                isPlaying = playProgress.value > 0.5f,
                animated = animated,
                maxWidth = maxWidth,
                maxHeight = maxHeight,
                artworkCap = artworkCap
            )
        } else {
            slots.stage(
                track,
                Modifier
                    .size(side)
                    .graphicsLayer {
                        val progress = playProgress.value
                        scaleX = if (defaultFlat) 1f else pressScale.value
                        scaleY = if (defaultFlat) 1f else pressScale.value
                        shape = if (defaultFlat) RoundedCornerShape(12.dp) else flowCoverShape(progress)
                        clip = true
                        shadowElevation = if (defaultFlat) 24.dp.toPx() else FlowCoverShadow.toPx() * lerp(0.45f, 1f, progress)
                        ambientShadowColor = if (defaultFlat) Color.Black else glow
                        spotShadowColor = if (defaultFlat) Color.Black else glow
                    },
                if (defaultFlat) 12.dp else FlowStageCorner
            )
        }
        slots.gestures(track, Modifier.matchParentSize())
    }
}

private class FlowDeckMetrics(
    val playSize: Dp,
    val sideSize: Dp,
    val bottom: Dp,
    val stagePadding: Dp,
    val headlineGap: Dp,
    val progressGap: Dp,
    val actionGap: Dp
)

private val FlowRegularMetrics = FlowDeckMetrics(
    playSize = 88.dp,
    sideSize = 64.dp,
    bottom = DerbisPlayerDesign.SpaceMd,
    stagePadding = DerbisPlayerDesign.SpaceLg,
    headlineGap = DerbisPlayerDesign.SpaceMd,
    progressGap = DerbisPlayerDesign.SpaceSm,
    actionGap = DerbisPlayerDesign.SpaceMd
)

private val FlowCompactMetrics = FlowDeckMetrics(
    playSize = 74.dp,
    sideSize = 56.dp,
    bottom = DerbisPlayerDesign.SpaceSm,
    stagePadding = DerbisPlayerDesign.SpaceSm,
    headlineGap = DerbisPlayerDesign.SpaceSm,
    progressGap = DerbisPlayerDesign.SpaceXs,
    actionGap = DerbisPlayerDesign.SpaceXs
)

private fun flowDeckMetrics(compact: Boolean): FlowDeckMetrics =
    if (compact) FlowCompactMetrics else FlowRegularMetrics

@Composable
private fun FlowHeadline(
    track: Track,
    surfaces: PlayerSurfaceTokens,
    isFavorite: Boolean,
    animated: Boolean,
    compact: Boolean,
    stepDirection: Int,
    onArtistClick: (Int) -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalDerbisStrings.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom
    ) {
        AnimatedContent(
            targetState = track,
            modifier = Modifier.weight(1f),
            transitionSpec = { DerbisMotion.trackChange(animated, stepDirection) },
            contentKey = { it.id },
            label = "player-flow-headline"
        ) { shown ->
            Column(modifier = Modifier.fillMaxWidth()) {
                val eyebrow = playerDeckAlbumEyebrow(shown)
                if (eyebrow.isNotEmpty()) {
                    Text(
                        text = eyebrow,
                        color = surfaces.contentFaint,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(DerbisPlayerDesign.SpaceXs))
                }
                val titleSize = flowTitleSize(shown.title, compact)
                Text(
                    text = shown.title,
                    color = surfaces.content,
                    fontSize = titleSize,
                    lineHeight = titleSize * 1.1f,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.6).sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(Modifier.height(DerbisPlayerDesign.SpaceXs))
                PlayerArtistText(
                    track = shown,
                    color = if (DerbisIsPixel) surfaces.contentMuted else surfaces.content.copy(alpha = FlowArtistAlpha),
                    style = androidx.compose.material3.LocalTextStyle.current.merge(
                        TextStyle(
                            fontSize = if (compact) 14.sp else 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    ),
                    onClickLabel = strings.openArtist,
                    onArtistClick = onArtistClick,
                    enabled = shown.id == track.id
                )
                PlayerLiveQualityBadge(
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
        PlayerFavoriteButton(
            trackId = track.id,
            isFavorite = isFavorite,
            surfaces = surfaces,
            label = strings.favoritesPlain,
            animated = animated,
            onToggle = onToggleFavorite
        )
    }
}

internal fun flowTitleSize(title: String, compact: Boolean): TextUnit {
    val length = title.trim().length
    val base = when {
        length <= 14 -> 34f
        length <= 26 -> 30f
        length <= 40 -> 26f
        else -> 23f
    }
    return (if (compact) base - 4f else base).sp
}

@Composable
private fun FlowTransport(
    isPlaying: Boolean,
    isResolving: Boolean,
    playProgress: State<Float>,
    labels: PlayerControlLabels,
    metrics: FlowDeckMetrics,
    surfaces: PlayerSurfaceTokens,
    animated: Boolean,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit
) {
    val hero by animateColorAsState(
        targetValue = surfaces.hero,
        animationSpec = DerbisPlayerDesign.motion(animated, DerbisPlayerDesign.paletteTween()),
        label = "player-flow-hero"
    )
    val heroContent by animateColorAsState(
        targetValue = surfaces.heroContent,
        animationSpec = DerbisPlayerDesign.motion(animated, DerbisPlayerDesign.paletteTween()),
        label = "player-flow-hero-content"
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DerbisPlayerDesign.SpaceLg, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FlowSideButton(
            icon = Icons.Rounded.SkipPrevious,
            label = labels.previous,
            size = metrics.sideSize,
            mirrored = true,
            container = surfaces.control,
            content = surfaces.content,
            animated = animated,
            onClick = onPrevious
        )
        FlowPlayButton(
            isPlaying = isPlaying,
            isResolving = isResolving,
            playProgress = playProgress,
            labels = labels,
            size = metrics.playSize,
            container = hero,
            content = heroContent,
            animated = animated,
            onClick = onTogglePlay
        )
        FlowSideButton(
            icon = Icons.Rounded.SkipNext,
            label = labels.next,
            size = metrics.sideSize,
            mirrored = false,
            container = surfaces.control,
            content = surfaces.content,
            animated = animated,
            onClick = onNext
        )
    }
}

@Composable
private fun flowPressProgress(interaction: MutableInteractionSource, animated: Boolean): State<Float> {
    val isPressed by interaction.collectIsPressedAsState()
    return animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = if (animated) {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
        } else {
            snap()
        },
        label = "player-flow-control-press"
    )
}

@Composable
private fun FlowPlayButton(
    isPlaying: Boolean,
    isResolving: Boolean,
    playProgress: State<Float>,
    labels: PlayerControlLabels,
    size: Dp,
    container: Color,
    content: Color,
    animated: Boolean,
    onClick: () -> Unit
) {
    val haptics = LocalDerbisHaptics.current
    val interaction = remember { MutableInteractionSource() }
    val press = flowPressProgress(interaction, animated)
    val pixel = DerbisIsPixel
    val liquidGlass = DerbisIsLiquidGlass
    val defaultFlat = !pixel && !com.yasuda.derbis.ui.theme.DerbisIsPrism
    val playSquircle = RoundedCornerShape(size / 2f + (18.dp - size / 2f) * playProgress.value)
    val label = if (isPlaying) labels.pause else labels.play
    val glyphColor = if (defaultFlat) Color.White else content
    Box(
        modifier = Modifier
            .then(if (liquidGlass) Modifier.width(size + 8.dp).height(size) else Modifier.size(size))
            .then(
                when {
                    pixel -> Modifier
                        .pixelHardShadow(offset = PixelDesign.shadowOffset, color = PixelPalette.outline)
                        .background(container, RectangleShape)
                        .border(PixelDesign.border, PixelPalette.text, RectangleShape)

                    liquidGlass -> Modifier
                        .shadow(
                            elevation = 14.dp,
                            shape = playSquircle,
                            ambientColor = container.copy(alpha = 0.30f),
                            spotColor = container.copy(alpha = 0.38f)
                        )
                        .clip(playSquircle)
                        .background(Brush.linearGradient(listOf(container, container.playerMix(DerbisViolet, 0.42f))))

                    defaultFlat -> Modifier.clip(RoundedCornerShape(percent = 50))

                    else -> Modifier
                        .graphicsLayer {
                            val progress = playProgress.value
                            val pressed = press.value
                            shape = FlowLeafShape(
                                major = lerp(lerp(FlowRestCorner * 1.6f, FlowLeafMajor, progress), FlowPressedCorner, pressed),
                                minor = lerp(lerp(FlowRestCorner * 1.6f, FlowLeafMinor * 1.4f, progress), FlowPressedCorner, pressed)
                            )
                            clip = true
                        }
                        .background(container)
                }
            )
            .derbisPressable(
                onClick = {
                    haptics.perform(DerbisHapticAction.Transport)
                    onClick()
                },
                interactionSource = interaction,
                pressedScale = DerbisPressScale.Control,
                role = Role.Button
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        if (isResolving) {
            DerbisLoadingIndicator(color = glyphColor, modifier = Modifier.size(size * 0.46f))
        } else {
            DerbisPlayPauseGlyph(
                playing = isPlaying,
                color = glyphColor,
                modifier = Modifier.size(if (defaultFlat) size * 0.54f else size * 0.4f),
                animateMorph = animated
            )
        }
    }
}

@Composable
private fun FlowSideButton(
    icon: ImageVector,
    label: String,
    size: Dp,
    mirrored: Boolean,
    container: Color,
    content: Color,
    animated: Boolean,
    onClick: () -> Unit
) {
    val pixel = DerbisIsPixel
    val liquidGlass = DerbisIsLiquidGlass
    val defaultFlat = !pixel && !com.yasuda.derbis.ui.theme.DerbisIsPrism
    val haptics = LocalDerbisHaptics.current
    val interaction = remember { MutableInteractionSource() }
    val press = flowPressProgress(interaction, animated)
    val capsule = RoundedCornerShape(percent = 50)
    Box(
        modifier = Modifier
            .size(size)
            .then(
                when {
                    pixel -> Modifier
                        .pixelHardShadow(offset = 2.dp, color = PixelPalette.outline)
                        .background(container, RectangleShape)
                        .border(PixelDesign.border, PixelPalette.outline, RectangleShape)

                    liquidGlass -> Modifier
                        .clip(capsule)
                        .background(container, capsule)

                    defaultFlat -> Modifier.clip(capsule)

                    else -> Modifier
                        .graphicsLayer {
                            val pressed = press.value
                            shape = FlowLeafShape(
                                major = lerp(FlowSideMajor, FlowPressedCorner, pressed),
                                minor = lerp(FlowSideMinor, FlowPressedCorner, pressed),
                                mirrored = mirrored
                            )
                            clip = true
                        }
                        .background(container)
                }
            )
            .derbisPressable(
                onClick = {
                    haptics.perform(DerbisHapticAction.Transport)
                    onClick()
                },
                interactionSource = interaction,
                pressedScale = DerbisPressScale.Control,
                role = Role.Button
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        PlayerIcon(icon, content, Modifier.size(if (defaultFlat) size * 0.56f else size * 0.44f))
    }
}

@Composable
private fun FlowActionRow(
    track: Track,
    slots: PlayerDeckSlots,
    surfaces: PlayerSurfaceTokens,
    shuffleOn: Boolean,
    repeatMode: RepeatMode,
    labels: PlayerControlLabels,
    animated: Boolean,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit
) {
    val dockActions = slots.dockActions(track)
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val controlCount = FlowFixedActionCount + dockActions.size
        val fits = maxWidth >= DerbisPlayerDesign.MinimumTouchTarget * controlCount
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (fits) Modifier else Modifier.horizontalScroll(rememberScrollState())),
            horizontalArrangement = if (fits) Arrangement.SpaceBetween else Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerToggleControl(
                icon = Icons.Rounded.Shuffle,
                label = labels.shuffle,
                active = shuffleOn,
                toggle = true,
                surfaces = surfaces,
                animated = animated,
                glyph = DerbisPlayerDesign.TransportModeGlyph,
                onClick = onShuffle
            )
            dockActions.forEach { action ->
                PlayerToggleControl(
                    icon = action.icon,
                    label = action.label,
                    active = action.active,
                    toggle = action.toggle,
                    surfaces = surfaces,
                    animated = animated,
                    glyph = DerbisPlayerDesign.TransportModeGlyph,
                    onClick = action.onClick,
                    enabled = action.enabled,
                    busy = action.busy,
                    stateDescription = action.stateDescription
                )
            }
            PlayerToggleControl(
                icon = if (repeatMode == RepeatMode.One) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                label = labels.repeat,
                active = repeatMode != RepeatMode.Off,
                toggle = true,
                surfaces = surfaces,
                animated = animated,
                glyph = DerbisPlayerDesign.TransportModeGlyph,
                onClick = onRepeat
            )
        }
    }
}

@Composable
private fun KawaiiPinkPixelStage(
    track: Track,
    slots: PlayerDeckSlots,
    isPlaying: Boolean,
    animated: Boolean,
    maxWidth: Dp,
    maxHeight: Dp,
    artworkCap: Dp
) {
    val p = PixelPalette
    val activeMotion = isPlaying && animated
    val phase = if (activeMotion) {
        val transition = rememberInfiniteTransition(label = "kawaii-pixel-stage")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 6.2831855f,
            animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), AnimRepeatMode.Restart),
            label = "kawaii-pixel-phase"
        ).value
    } else {
        0f
    }
    val vinylSpin = if (activeMotion) {
        val transition = rememberInfiniteTransition(label = "kawaii-pixel-vinyl")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), AnimRepeatMode.Restart),
            label = "kawaii-pixel-spin"
        ).value
    } else {
        0f
    }

    val coverSide = minOf(maxWidth - 44.dp, maxHeight - 72.dp, artworkCap).coerceAtLeast(140.dp)
    val vinylPeek = (coverSide * 0.24f).coerceAtMost(56.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .pixelHardShadow(offset = 2.dp, color = PixelDesign.shadowTint)
                .background(p.ink, RectangleShape)
                .border(PixelDesign.border, p.outline, RectangleShape)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(if (isPlaying) PixelDesign.mintBadge else p.muted, RectangleShape)
            )
            Text(
                text = if (isPlaying) "♥ NOW PLAYING" else "♡ PAUSED",
                color = if (isPlaying) p.cyan else p.muted,
                fontFamily = PixelifyFont,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp
            )
        }

        Box(
            modifier = Modifier
                .width(coverSide + vinylPeek)
                .height(coverSide),
            contentAlignment = Alignment.CenterStart
        ) {
            Canvas(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(coverSide * 0.90f)
                    .graphicsLayer { rotationZ = vinylSpin }
            ) {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(color = PixelDesign.vinylBody, radius = r, center = c)
                drawCircle(
                    color = PixelDesign.cottonCandy.copy(alpha = 0.28f),
                    radius = r * 0.80f,
                    center = c,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                )
                drawCircle(
                    color = PixelDesign.cottonCandy.copy(alpha = 0.22f),
                    radius = r * 0.62f,
                    center = c,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                )
                drawCircle(color = PixelDesign.cottonCandy, radius = r * 0.34f, center = c)
                drawCircle(color = p.ink, radius = r * 0.11f, center = c)
            }

            slots.stage(
                track,
                Modifier
                    .size(coverSide)
                    .padding(end = 4.dp, bottom = 4.dp)
                    .pixelHardShadow(offset = 4.dp, color = PixelDesign.shadowTint)
                    .background(p.ink, RectangleShape)
                    .border(PixelDesign.border, p.outline, RectangleShape),
                PixelDesign.artworkCorner
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .padding(horizontal = 4.dp)
        ) {
            val cols = 20
            val rows = 6
            val gapX = 3.dp.toPx()
            val gapY = 2.dp.toPx()
            val cellW = ((size.width - gapX * (cols - 1)) / cols).coerceAtLeast(2f)
            val cellH = ((size.height - gapY * (rows - 1)) / rows).coerceAtLeast(2f)
            for (col in 0 until cols) {
                val wave = if (isPlaying) {
                    val v1 = sin(phase * 1.5f + col * 0.55f)
                    val v2 = sin(phase * 2.3f - col * 0.35f)
                    (((v1 + v2) * 0.25f) + 0.55f).coerceIn(0.15f, 1f)
                } else {
                    0.18f
                }
                val litRows = (wave * rows).toInt().coerceIn(1, rows)
                for (row in 0 until rows) {
                    val fromBottom = rows - 1 - row
                    val isLit = fromBottom < litRows
                    val color = when {
                        !isLit -> p.panel.copy(alpha = 0.55f)
                        fromBottom >= rows - 1 -> PixelDesign.mintBadge
                        fromBottom >= rows - 3 -> PixelDesign.cottonCandy
                        else -> p.cyan
                    }
                    drawRect(
                        color = color,
                        topLeft = Offset(col * (cellW + gapX), row * (cellH + gapY)),
                        size = Size(cellW, cellH)
                    )
                }
            }
        }
    }
}
