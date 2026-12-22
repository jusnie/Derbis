package com.yasuda.derbis.ui

import com.yasuda.derbis.ui.theme.*
import com.yasuda.derbis.ui.theme.DerbisIsPixel

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.launch
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.data.ArtworkPalette
import com.yasuda.derbis.data.ArtworkPaletteCache
import com.yasuda.derbis.domain.MiniArtworkShape
import com.yasuda.derbis.domain.MiniBackground
import com.yasuda.derbis.domain.MiniButtonStyle
import com.yasuda.derbis.domain.MiniColorMode
import com.yasuda.derbis.domain.MiniControlSet
import com.yasuda.derbis.domain.MiniMotion
import com.yasuda.derbis.domain.MiniPlayerStyle
import com.yasuda.derbis.domain.MiniPlayerTuning
import com.yasuda.derbis.domain.MiniProgressStyle
import com.yasuda.derbis.domain.MiniTypography
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.feature.radio.isLiveRadio
import com.yasuda.derbis.ui.components.DerbisLoadingIndicator
import com.yasuda.derbis.ui.components.defaultGlassSurfaceTint
import com.yasuda.derbis.ui.components.derbisChromeGlass
import com.yasuda.derbis.ui.components.derbisLightweightGlass
import com.yasuda.derbis.ui.components.DerbisPlayPauseGlyph
import com.yasuda.derbis.ui.components.DerbisPressScale
import com.yasuda.derbis.ui.components.dockFoldHeight
import com.yasuda.derbis.ui.components.dockFoldWidth
import com.yasuda.derbis.ui.components.dockLerpHeight
import com.yasuda.derbis.ui.components.dockLerpSize
import com.yasuda.derbis.ui.components.derbisMarquee
import com.yasuda.derbis.ui.components.derbisPressable
import com.yasuda.derbis.ui.components.rememberDerbisPlayMorphShape
import com.yasuda.derbis.ui.i18n.DerbisLiveRadioCatalog
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.player.PlayerMorphAnchors
import com.yasuda.derbis.ui.player.PlayerMorphSlot
import com.yasuda.derbis.ui.player.PlayerSwipeMotion
import com.yasuda.derbis.ui.player.miniPlayerHorizontalGesturesEnabled
import com.yasuda.derbis.ui.player.playerAxisDragGestures
import com.yasuda.derbis.ui.player.playerMorphAnchor
import com.yasuda.derbis.ui.player.playerSwipeContentAlpha
import com.yasuda.derbis.ui.player.rememberPlayerSwipeMotion
import com.yasuda.derbis.ui.theme.DerbisHapticAction
import com.yasuda.derbis.ui.theme.DerbisMotion
import com.yasuda.derbis.ui.theme.DerbisPlayerDesign
import com.yasuda.derbis.ui.theme.DerbisTypeRhythm
import com.yasuda.derbis.ui.theme.LocalDerbisHaptics
import com.yasuda.derbis.ui.theme.LocalDerbisVisualCapabilities

private const val StyledMiniCarryFraction = 0.5f
private val FullRingProgress: () -> Float = { 1f }
private val StyledMiniTrayTop = 4.dp
private val StyledMiniTrayBottom = 10.dp
private val StyledMiniFloatingBottom: Dp get() = if (DerbisIsDefaultSkin) 4.dp else 12.dp
private val StyledMiniGutter = 12.dp
private val StyledMiniCompactShrink = 14.dp
private val StyledMiniMinHeight = 48.dp
private val StyledMiniLineHeight = 3.dp
private val StyledMiniRingStroke = 3.dp
private val StyledMiniDarkBase = PlayerDarkSurface
private val StyledMiniYtMusicSurface = Color.Black
private val StyledMiniYtMusicContentStart = 16.dp
private val StyledMiniEdgeProgressHeight = 2.dp
private val StyledMiniFixedDock: () -> Float = { 0f }
private val StyledMiniFullAttach: () -> Float = { 1f }
private val ConnectedMiniDefaultCorner = 28.dp
private val ConnectedMiniElevation = 6.dp
private val ConnectedSeamPlaying = 4.dp
private val ConnectedSeamPaused = 8.dp
private val ConnectedSeamFused = 2.dp
private val ConnectedBridgeMax = 3.dp
private val ConnectedBridgeMin = 1.5.dp
private val ConnectedBridgeInset = 18.dp

internal class MiniPlayerPalette(
    val accent: Color,
    val accentAlt: Color,
    val surface: Color,
    val content: Color,
    val contentMuted: Color,
    val onDark: Boolean
)

@Composable
private fun rememberMiniArtworkPalette(track: Track): ArtworkPalette {
    val context = LocalContext.current
    val fallback = remember(track.accentStart, track.accentEnd) {
        ArtworkPalette(track.accentStart, track.accentEnd)
    }
    val key = remember(track.id, track.thumbnailUrl, track.largeThumbnailUrl) {
        ArtworkPaletteCache.key(
            trackId = track.id,
            thumbnailUrl = track.thumbnailUrl,
            largeThumbnailUrl = track.largeThumbnailUrl
        )
    }
    val memory = remember(key) { ArtworkPaletteCache.peek(key) }
    val state = remember(key) { mutableStateOf(memory ?: fallback) }
    LaunchedEffect(key) {
        if (memory == null) {
            ArtworkPaletteCache.load(context, key)?.let { state.value = it }
        }
    }
    return state.value
}

@Composable
internal fun rememberMiniPlayerPalette(
    style: MiniPlayerStyle,
    tuning: MiniPlayerTuning,
    track: Track,
    animated: Boolean
): MiniPlayerPalette {
    val skinPalette = rememberSkinMiniPlayerPalette(track, animated)
    if (skinPalette != null) return skinPalette
    return rememberTunedMiniPlayerPalette(style, tuning, track, animated)
}

@Composable
private fun rememberSkinMiniPlayerPalette(track: Track, animated: Boolean): MiniPlayerPalette? {
    val scheme = MaterialTheme.colorScheme
    if (DerbisIsPixel) {
        val p = PixelPalette
        return MiniPlayerPalette(p.cyan, p.violet, p.ink, p.text, p.muted, false)
    }
    if (DerbisIsSpotify) {
        val artwork = rememberMiniArtworkPalette(track)
        val target = remember(artwork) { SpotifyDesign.miniSurface(Color(artwork.start)) }
        val surface by animateColorAsState(target, if (animated) DerbisPlayerDesign.paletteTween() else snap(), label = "spotify-mini-surface")
        return MiniPlayerPalette(Color.White, Color.White, surface, SpotifyDesign.text, SpotifyDesign.subdued, true)
    }
    if (DerbisIsAppleMusic) {
        val dark = !DerbisActivePalette.isLight
        val glassChrome = if (dark) Color(0xD81C1C22) else Color(0xE2F4F4F8)
        return MiniPlayerPalette(AppleMusicDesign.label, AppleMusicDesign.label, glassChrome, AppleMusicDesign.label, AppleMusicDesign.secondaryLabel, dark)
    }
    if (DerbisIsYouTubeMusic) {
        val artwork = rememberMiniArtworkPalette(track)
        val target = remember(artwork) { YouTubeMusicDesign.playerField(Color(artwork.start)) }
        val surface by animateColorAsState(target, if (animated) DerbisPlayerDesign.paletteTween() else snap(), label = "ytm-mini-surface")
        return MiniPlayerPalette(Color.White, Color.White, surface, YouTubeMusicDesign.text, YouTubeMusicDesign.textSecondary, true)
    }
    if (DerbisIsTidal) {
        val artwork = rememberMiniArtworkPalette(track)
        val target = remember(artwork) { TidalDesign.miniSurface(Color(artwork.start)) }
        val surface by animateColorAsState(target, if (animated) DerbisPlayerDesign.paletteTween() else snap(), label = "tidal-mini-surface")
        return MiniPlayerPalette(TidalDesign.white, TidalDesign.accent, surface, TidalDesign.white, TidalDesign.muted, true)
    }

    if (DerbisIsPrism) {
        return MiniPlayerPalette(scheme.primary, scheme.tertiary, prismGlassColor(), scheme.onSurface, scheme.onSurfaceVariant, !DerbisActivePalette.isLight)
    }
    return null
}

@Composable
private fun rememberTunedMiniPlayerPalette(
    style: MiniPlayerStyle,
    tuning: MiniPlayerTuning,
    track: Track,
    animated: Boolean
): MiniPlayerPalette {
    val scheme = MaterialTheme.colorScheme
    val artwork = rememberMiniArtworkPalette(track)
    val targets = when (tuning.colorMode) {
        MiniColorMode.Artwork -> remember(artwork) {
            harmonizePlayerAccents(Color(artwork.start), Color(artwork.end))
        }
        MiniColorMode.Theme -> PlayerAccentPair(scheme.primary, scheme.tertiary)
        MiniColorMode.Custom -> remember(tuning.customColor) {
            val custom = Color(tuning.customColor)
            PlayerAccentPair(custom, custom.playerMix(Color.White, 0.32f))
        }
    }
    val spec = if (animated) DerbisPlayerDesign.paletteTween<Color>() else snap()
    val accent by animateColorAsState(targets.primary, spec, label = "styled-mini-accent")
    val accentAlt by animateColorAsState(targets.secondary, spec, label = "styled-mini-accent-alt")
    val surface = when (style) {
        MiniPlayerStyle.Floating -> scheme.surfaceContainerHigh.playerMix(
            accent,
            if (DerbisIsDefaultSkin && tuning.colorMode == MiniColorMode.Artwork) 0.30f else 0.08f
        )
        MiniPlayerStyle.UltraCompact -> scheme.surfaceContainerHighest.playerMix(accent, 0.06f)
        MiniPlayerStyle.LiquidGlass -> scheme.surfaceContainerHighest
        MiniPlayerStyle.YtMusic -> StyledMiniYtMusicSurface
        MiniPlayerStyle.Connected -> scheme.surfaceContainerHigh.playerMix(accent, 0.12f)
        else -> StyledMiniDarkBase
    }
    val onDark = surface.luminance() < 0.45f
    val content = if (onDark) DerbisPlayerDesign.TextPrimary else scheme.onSurface
    val muted = if (onDark) DerbisPlayerDesign.TextSecondary else scheme.onSurfaceVariant
    return MiniPlayerPalette(accent, accentAlt, surface, content, muted, onDark)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun miniArtworkShape(shape: MiniArtworkShape): Shape = when (shape) {
    MiniArtworkShape.Cookie -> MaterialShapes.Cookie9Sided.toShape()
    MiniArtworkShape.Circle -> CircleShape
    MiniArtworkShape.Rounded -> RoundedCornerShape(28)
    MiniArtworkShape.Clover -> MaterialShapes.Clover4Leaf.toShape()
    MiniArtworkShape.Square -> RoundedCornerShape(12)
}

private fun miniTitleStyle(typography: MiniTypography, compact: Boolean): TextStyle {
    val base = if (compact || DerbisIsDefaultSkin) 14f else 15f
    val pixelFamily = if (DerbisIsPixel) PixelifyFont else null
    return when (typography) {
        MiniTypography.Standard -> TextStyle(
            fontFamily = pixelFamily,
            fontSize = base.sp,
            lineHeight = DerbisTypeRhythm.lineHeight(base.sp),
            fontWeight = if (DerbisIsPixel) FontWeight.Bold else FontWeight.SemiBold,
            letterSpacing = if (DerbisIsPixel) 0.sp else (-0.2).sp
        )
        MiniTypography.Bold -> TextStyle(
            fontFamily = pixelFamily,
            fontSize = (base + 1f).sp,
            lineHeight = DerbisTypeRhythm.lineHeight((base + 1f).sp),
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = if (DerbisIsPixel) 0.sp else (-0.4).sp
        )
        MiniTypography.Editorial -> TextStyle(
            fontFamily = pixelFamily ?: FontFamily.Serif,
            fontSize = (base + 2f).sp,
            lineHeight = DerbisTypeRhythm.lineHeight((base + 2f).sp),
            fontWeight = if (DerbisIsPixel) FontWeight.Bold else FontWeight.Medium,
            letterSpacing = 0.sp
        )
    }
}

private fun miniArtistStyle(typography: MiniTypography, compact: Boolean): TextStyle {
    val base = if (compact) 12f else if (DerbisIsDefaultSkin) 12.8f else 13f
    val pixelFamily = if (DerbisIsPixel) PixelifyFont else null
    return when (typography) {
        MiniTypography.Editorial -> TextStyle(
            fontFamily = pixelFamily,
            fontSize = (base - 2f).sp,
            lineHeight = DerbisTypeRhythm.lineHeight(base.sp),
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp
        )
        else -> TextStyle(
            fontFamily = pixelFamily,
            fontSize = base.sp,
            lineHeight = DerbisTypeRhythm.lineHeight(base.sp),
            fontWeight = FontWeight.Medium
        )
    }
}

private class StyledMiniLayout(style: MiniPlayerStyle, tuning: MiniPlayerTuning) {
    val height = tuning.heightDp.dp
    val compactHeight = (height - StyledMiniCompactShrink).coerceAtLeast(StyledMiniMinHeight)
    val artworkSize = tuning.artworkDp.dp
    val artworkCompact = (artworkSize * 0.8f).coerceAtMost(compactHeight - 8.dp)
    val gutter = when (style) {
        MiniPlayerStyle.Floating, MiniPlayerStyle.LiquidGlass, MiniPlayerStyle.SuperExpressive, MiniPlayerStyle.YtMusic,
        MiniPlayerStyle.Connected -> tuning.insetDp.dp
        else -> StyledMiniGutter
    }
    val topGap = if (style == MiniPlayerStyle.YtMusic) 0.dp else StyledMiniTrayTop
    val bottomGap = when (style) {
        MiniPlayerStyle.Floating, MiniPlayerStyle.LiquidGlass -> StyledMiniFloatingBottom
        MiniPlayerStyle.YtMusic, MiniPlayerStyle.Connected -> 0.dp
        else -> StyledMiniTrayBottom
    }
}

@Composable
private fun rememberMiniContainerShape(
    style: MiniPlayerStyle,
    tuning: MiniPlayerTuning,
    height: Dp,
    playing: Boolean,
    animated: Boolean
): Shape {
    val expressiveCorner by animateDpAsState(
        targetValue = if (playing) height / 2 else height * 0.34f,
        animationSpec = if (animated) {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
        } else {
            snap()
        },
        label = "styled-mini-corner"
    )
    return if (style == MiniPlayerStyle.SuperExpressive) {
        RoundedCornerShape(expressiveCorner)
    } else {
        RoundedCornerShape(skinMiniPlayerCorner(tuning))
    }
}

private fun Modifier.morphAnchorWhen(
    enabled: Boolean,
    anchors: PlayerMorphAnchors?,
    slot: PlayerMorphSlot
): Modifier = if (enabled && anchors != null) playerMorphAnchor(anchors, slot) else this

@Composable
private fun MiniFillProgress(progress: () -> Float, palette: MiniPlayerPalette) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val width = size.width * progress().coerceIn(0f, 1f)
                val start = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
                drawRect(
                    color = palette.accent.copy(alpha = if (palette.onDark) 0.24f else 0.16f),
                    topLeft = Offset(start, 0f),
                    size = Size(width, size.height)
                )
            }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun StyledMiniPlayer(
    style: MiniPlayerStyle,
    tuning: MiniPlayerTuning,
    model: MiniPlayerModel,
    morphAnchors: PlayerMorphAnchors?,
    compaction: () -> Float,
    artworkHidden: () -> Boolean,
    playbackActions: MiniPlayerPlaybackActions,
    expansionActions: MiniPlayerExpansionActions,
    interactive: Boolean = true,
    link: DockLink? = null
) {
    val track = model.track
    val liveRadio = track.isLiveRadio()
    val animated = model.animated && tuning.motion != MiniMotion.Reduced
    val haptics = LocalDerbisHaptics.current
    val palette = rememberMiniPlayerPalette(style, tuning, track, model.animated)
    val progressState = animateFloatAsState(
        targetValue = model.progress.coerceIn(0f, 1f),
        animationSpec = if (model.animated) tween(420, easing = LinearOutSlowInEasing) else snap(),
        label = "styled-mini-progress"
    )
    val progress: () -> Float = { progressState.value }
    val swipe = rememberPlayerSwipeMotion(animated)
    val layout = remember(style, tuning) { StyledMiniLayout(style, tuning) }
    val dockCompaction = miniDockCompaction(style, compaction)
    val containerShape = rememberMiniContainerShape(style, tuning, layout.height, model.isPlaying, animated)
    val interaction = rememberMiniInteraction(interactive, model, liveRadio, playbackActions, expansionActions, swipe)
    val connected = style == MiniPlayerStyle.Connected
    val attach = link?.attach ?: StyledMiniFullAttach
    val fuse = link?.fuse ?: dockCompaction
    val seam = if (connected) rememberConnectedSeam(model.isPlaying, animated, attach, fuse) else null
    val connectedOuter = minOf(link?.outerCorner ?: ConnectedMiniDefaultCorner, layout.height / 2)
    val pixelCharm = if (DerbisIsPixel) resolvePixelCharm(tuning.pixelCharm, track.id) else null
    val charmExtra = if (pixelCharm != null) 24.dp else 0.dp
    val effectiveHeight = layout.height + charmExtra
    val effectiveCompactHeight = layout.compactHeight + charmExtra

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (seam != null && tuning.progress == MiniProgressStyle.Line && !liveRadio) {
                    Modifier.connectedSeamBridge(seam, attach, progress, palette, layout.gutter)
                } else {
                    Modifier
                }
            )
            .padding(start = layout.gutter, end = layout.gutter, top = layout.topGap, bottom = layout.bottomGap)
            .then(if (seam != null) Modifier.dockBottomGap(seam) else Modifier)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .dockLerpHeight(dockCompaction, effectiveHeight, effectiveCompactHeight)
                .morphAnchorWhen(interactive, morphAnchors, PlayerMorphSlot.MiniCard)
                .then(
                    if (connected) {
                        Modifier.dockLinkedClip(ConnectedMiniElevation, palette.content.copy(alpha = 0.08f)) {
                            connectedMiniShape(connectedOuter, attach(), fuse())
                        }
                    } else {
                        Modifier
                            .miniDepth(style, tuning, palette, containerShape)
                            .clip(containerShape)
                    }
                )
                .miniBackground(
                    style,
                    tuning,
                    palette,
                    containerShape,
                    coverTint = LocalNavArtworkSeed.current?.primary
                )
                .miniOutline(style, palette, containerShape)
                .then(interaction)
        ) {
            MiniBackdropLayers(style, tuning, track, palette, progress, liveRadio)
            Column(modifier = Modifier.fillMaxSize()) {
                if (pixelCharm != null) {
                    PixelCharmBanner(
                        charm = pixelCharm,
                        paused = !model.isPlaying
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(
                            start = miniContentStart(style, tuning),
                            end = 6.dp,
                            bottom = if (DerbisIsPixel && tuning.progress == MiniProgressStyle.Line && !liveRadio) {
                                6.dp
                            } else {
                                miniContentBottom(tuning)
                            }
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniTrackContent(
                        style = style,
                        tuning = tuning,
                        model = model,
                        palette = palette,
                        layout = layout,
                        swipe = swipe,
                        animated = animated,
                        liveRadio = liveRadio,
                        anchors = morphAnchors.takeIf { interactive },
                        compaction = dockCompaction,
                        artworkHidden = artworkHidden,
                        onToggle = playbackActions.toggle.takeIf { interactive }
                    )
                    MiniStyledControls(
                        style = style,
                        tuning = tuning,
                        palette = palette,
                        isPlaying = model.isPlaying,
                        isResolving = model.isResolving,
                        liveRadio = liveRadio,
                        progress = progress,
                        animated = animated,
                        compaction = dockCompaction,
                        playbackActions = playbackActions,
                        onToggle = {
                            if (tuning.motion == MiniMotion.Expressive) haptics.perform(DerbisHapticAction.Transport)
                            playbackActions.toggle()
                        }
                    )
                }
            }
            if (!liveRadio) {
                MiniBottomProgress(
                    style = style,
                    tuning = tuning,
                    palette = palette,
                    progress = progress,
                    attach = attach,
                    height = effectiveHeight,
                    waving = model.isPlaying && animated
                )
            }
        }
    }
}

@Composable
private fun rememberConnectedSeam(
    playing: Boolean,
    animated: Boolean,
    attach: () -> Float,
    fuse: () -> Float
): () -> Dp {
    val rest = animateDpAsState(
        targetValue = if (playing) ConnectedSeamPlaying else ConnectedSeamPaused,
        animationSpec = if (animated) {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
        } else {
            snap()
        },
        label = "connected-mini-seam"
    )
    return remember(rest, attach, fuse) {
        {
            val joined = lerp(rest.value, ConnectedSeamFused, fuse().coerceIn(0f, 1f))
            lerp(StyledMiniFloatingBottom, joined, attach().coerceIn(0f, 1f))
        }
    }
}

private fun connectedMiniShape(outer: Dp, attach: Float, fuse: Float): Shape {
    val inner = dockLinkInnerCorner(outer, attach, fuse)
    return RoundedCornerShape(topStart = outer, topEnd = outer, bottomEnd = inner, bottomStart = inner)
}

private fun Modifier.dockBottomGap(gap: () -> Dp): Modifier = layout { measurable, constraints ->
    val extra = gap().roundToPx().coerceAtLeast(0)
    val placeable = measurable.measure(constraints.offset(vertical = -extra))
    layout(placeable.width, placeable.height + extra) { placeable.place(0, 0) }
}

private fun Modifier.connectedSeamBridge(
    seam: () -> Dp,
    attach: () -> Float,
    progress: () -> Float,
    palette: MiniPlayerPalette,
    gutter: Dp
): Modifier = drawBehind {
    val presence = attach().coerceIn(0f, 1f)
    val gap = seam().toPx()
    val start = (gutter + ConnectedBridgeInset).toPx()
    val length = size.width - start * 2f
    if (presence <= 0f || gap <= 0f || length <= 0f) return@drawBehind
    val thickness = (gap - 1.dp.toPx()).coerceIn(ConnectedBridgeMin.toPx(), ConnectedBridgeMax.toPx())
    val top = size.height - gap / 2f - thickness / 2f
    val corner = CornerRadius(thickness / 2f)
    drawRoundRect(
        color = palette.surface,
        topLeft = Offset(start, top),
        size = Size(length, thickness),
        cornerRadius = corner,
        alpha = presence
    )
    val filled = length * progress().coerceIn(0f, 1f)
    if (filled > 0f) {
        val left = if (layoutDirection == LayoutDirection.Rtl) start + length - filled else start
        drawRoundRect(
            color = palette.accent,
            topLeft = Offset(left, top),
            size = Size(filled, thickness),
            cornerRadius = corner,
            alpha = presence
        )
    }
}

private fun miniDockCompaction(style: MiniPlayerStyle, compaction: () -> Float): () -> Float =
    if (style == MiniPlayerStyle.YtMusic || DerbisIsAppleMusic) StyledMiniFixedDock else compaction

private fun miniContentBottom(tuning: MiniPlayerTuning): Dp =
    if (tuning.progress == MiniProgressStyle.Wavy) 4.dp else 0.dp

@Composable
private fun rememberMiniInteraction(
    interactive: Boolean,
    model: MiniPlayerModel,
    liveRadio: Boolean,
    playbackActions: MiniPlayerPlaybackActions,
    expansionActions: MiniPlayerExpansionActions,
    swipe: PlayerSwipeMotion
): Modifier {
    if (!interactive) return Modifier
    return Modifier.miniInteraction(
        trackId = model.track.id,
        model = model,
        horizontalGesturesEnabled = miniPlayerHorizontalGesturesEnabled(
            gesturesEnabled = model.gesturesEnabled,
            swipeTrackChangeEnabled = model.swipeTrackChangeEnabled,
            liveRadio = liveRadio
        ),
        rightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl,
        playbackActions = playbackActions,
        expansionActions = expansionActions,
        swipe = swipe,
        expandLabel = LocalDerbisStrings.current.expandPlayer
    )
}

@Composable
private fun MiniBackdropLayers(
    style: MiniPlayerStyle,
    tuning: MiniPlayerTuning,
    track: Track,
    palette: MiniPlayerPalette,
    progress: () -> Float,
    liveRadio: Boolean
) {
    if (DerbisIsPixel && tuning.background == MiniBackground.Mascots) {
        PixelMascotTiledBackdrop(
            head = tuning.mascotHead,
            opacityPercent = tuning.opacity
        )
    } else if ((style == MiniPlayerStyle.ArtworkFocus || DerbisIsPixel) && tuning.background == MiniBackground.Artwork) {
        MiniArtworkBackdrop(track = track, palette = palette)
    }
    if (tuning.progress == MiniProgressStyle.Fill && !liveRadio) {
        MiniFillProgress(progress = progress, palette = palette)
    }
}

@Composable
private fun RowScope.MiniTrackContent(
    style: MiniPlayerStyle,
    tuning: MiniPlayerTuning,
    model: MiniPlayerModel,
    palette: MiniPlayerPalette,
    layout: StyledMiniLayout,
    swipe: PlayerSwipeMotion,
    animated: Boolean,
    liveRadio: Boolean,
    anchors: PlayerMorphAnchors?,
    compaction: () -> Float,
    artworkHidden: () -> Boolean,
    onToggle: (() -> Unit)?
) {
    val track = model.track
    val playLabel = if (model.isPlaying) LocalDerbisStrings.current.pause else LocalDerbisStrings.current.play
    val motion = LocalDerbisVisualCapabilities.current.microMotion && animated
    val radioStrings = DerbisLiveRadioCatalog.forCode(LocalDerbisStrings.current.code)
    AnimatedContent(
        targetState = track,
        modifier = Modifier
            .weight(1f)
            .clipToBounds()
            .onSizeChanged { size -> swipe.carryLimitPx = size.width * StyledMiniCarryFraction },
        transitionSpec = { DerbisMotion.miniTrackSwap(animated) },
        contentKey = { it.id },
        label = "styled-mini-track"
    ) { shownTrack ->
        val current = shownTrack.id == track.id
        Row(
            modifier = Modifier.graphicsLayer {
                val offset = swipe.offsetFor(shownTrack.id)
                translationX = offset
                alpha = playerSwipeContentAlpha(offset, size.width)
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (style == MiniPlayerStyle.UltraCompact) 10.dp else 12.dp)
        ) {
            MiniStyledArtwork(
                track = shownTrack,
                style = style,
                tuning = tuning,
                palette = palette,
                playing = current && model.isPlaying,
                animated = animated,
                modifier = Modifier
                    .morphAnchorWhen(current, anchors, PlayerMorphSlot.Mini)
                    .dockLerpSize(compaction, layout.artworkSize, layout.artworkCompact)
                    .animateEnterExit(enter = DerbisMotion.miniArtworkEnter(motion), exit = ExitTransition.None)
                    .graphicsLayer { alpha = if (current && artworkHidden()) 0f else 1f }
                    .then(
                        if (DerbisIsDefaultSkin && current && onToggle != null) {
                            Modifier.derbisPressable(onClick = onToggle, onClickLabel = playLabel, pressedScale = DerbisPressScale.Control)
                        } else {
                            Modifier
                        }
                    )
            )
            MiniStyledMetadata(
                track = shownTrack,
                style = style,
                tuning = tuning,
                palette = palette,
                subtitle = miniSubtitle(shownTrack, liveRadio, model.liveNowPlaying, radioStrings.live),
                playing = current && model.isPlaying,
                animated = animated,
                compaction = compaction,
                modifier = Modifier
                    .weight(1f)
                    .animateEnterExit(
                        enter = DerbisMotion.miniMetadataEnter(motion, model.stepDirection),
                        exit = ExitTransition.None
                    )
            )
        }
    }
}

private fun miniSubtitle(track: Track, liveRadio: Boolean, nowPlaying: String, liveLabel: String): String =
    if (liveRadio) nowPlaying.ifBlank { "$liveLabel / ${track.artist}" } else track.artist

@Composable
private fun Modifier.miniInteraction(
    trackId: String,
    model: MiniPlayerModel,
    horizontalGesturesEnabled: Boolean,
    rightToLeft: Boolean,
    playbackActions: MiniPlayerPlaybackActions,
    expansionActions: MiniPlayerExpansionActions,
    swipe: PlayerSwipeMotion,
    expandLabel: String
): Modifier {
    val haptics = LocalDerbisHaptics.current
    return playerAxisDragGestures(
        key = "$trackId:$horizontalGesturesEnabled",
        enabled = model.gesturesEnabled,
        rightToLeft = rightToLeft,
        edgeZonesEnabled = false
    ) { event ->
        handleMiniPlayerDragEvent(
            event = event,
            trackId = trackId,
            playbackActions = playbackActions,
            expansionActions = expansionActions,
            haptics = haptics,
            horizontalGesturesEnabled = horizontalGesturesEnabled,
            swipe = swipe
        )
    }
        .semantics { onClick(label = expandLabel, action = null) }
        .derbisPressable(onClick = playbackActions.open, pressedScale = DerbisPressScale.Row)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BoxScope.MiniBottomProgress(
    style: MiniPlayerStyle,
    tuning: MiniPlayerTuning,
    palette: MiniPlayerPalette,
    progress: () -> Float,
    attach: () -> Float,
    height: Dp,
    waving: Boolean
) {
    when (tuning.progress) {
        MiniProgressStyle.Line -> when (style) {
            MiniPlayerStyle.YtMusic -> MiniEdgeProgress(
                progress = progress,
                palette = palette,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
            MiniPlayerStyle.Connected -> MiniLineProgress(
                progress = progress,
                palette = palette,
                inset = (tuning.cornerDp.dp * 0.7f).coerceAtLeast(12.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .graphicsLayer { alpha = 1f - attach().coerceIn(0f, 1f) }
            )
            else -> MiniLineProgress(
                progress = progress,
                palette = palette,
                inset = if (DerbisIsPixel) 0.dp else if (DerbisIsSpotify) 8.dp else (tuning.cornerDp.dp * 0.7f).coerceAtLeast(12.dp),
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
        MiniProgressStyle.Wavy -> LinearWavyProgressIndicator(
            progress = progress,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = height * 0.42f, end = height * 0.42f, bottom = 4.dp)
                .height(8.dp),
            color = palette.accent.playerMix(Color.White, 0.42f),
            trackColor = palette.content.copy(alpha = 0.14f),
            amplitude = { if (waving) 1f else 0f }
        )
        else -> Unit
    }
}

private fun miniContentStart(style: MiniPlayerStyle, tuning: MiniPlayerTuning): Dp {
    val vertical = (tuning.heightDp - tuning.artworkDp).dp / 2
    return when (style) {
        MiniPlayerStyle.SuperExpressive -> vertical.coerceIn(8.dp, 14.dp)
        MiniPlayerStyle.ArtworkFocus -> vertical.coerceIn(6.dp, 10.dp)
        MiniPlayerStyle.YtMusic -> StyledMiniYtMusicContentStart
        else -> vertical.coerceIn(6.dp, 12.dp)
    }
}

private fun Modifier.miniDepth(
    style: MiniPlayerStyle,
    tuning: MiniPlayerTuning,
    palette: MiniPlayerPalette,
    shape: Shape
): Modifier {
    val accentElevation = (tuning.glow * 0.26f).dp
    val shadowElevation = (tuning.shadow * 0.22f).dp
    return when (style) {
        MiniPlayerStyle.SuperExpressive -> if (tuning.glow == 0) this else shadow(
            elevation = accentElevation,
            shape = shape,
            ambientColor = palette.accent.copy(alpha = 0.42f),
            spotColor = palette.accent.copy(alpha = 0.60f)
        )
        MiniPlayerStyle.LiquidGlass -> if (tuning.glow == 0) this else shadow(
            elevation = accentElevation * 0.7f,
            shape = shape,
            ambientColor = palette.accent.copy(alpha = 0.28f),
            spotColor = palette.accent.copy(alpha = 0.36f)
        )
        MiniPlayerStyle.ArtworkFocus -> if (tuning.shadow == 0) this else shadow(
            elevation = shadowElevation,
            shape = shape,
            ambientColor = palette.accent.copy(alpha = 0.30f),
            spotColor = Color.Black.copy(alpha = 0.50f)
        )
        else -> if (DerbisIsPixel) {
            pixelHardShadow(offset = 2.dp, color = PixelPalette.outline)
        } else if (tuning.shadow == 0) {
            this
        } else {
            shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.18f),
                spotColor = Color.Black.copy(alpha = 0.32f)
            )
        }
    }
}

private fun Modifier.miniBackground(
    style: MiniPlayerStyle,
    tuning: MiniPlayerTuning,
    palette: MiniPlayerPalette,
    shape: Shape,
    coverTint: Color? = null
): Modifier = when (style) {
    MiniPlayerStyle.LiquidGlass -> {
        val tint = palette.surface.playerMix(palette.accent, 0.10f)
        val alpha = tuning.opacity / 100f
        val fill = tint.copy(alpha = (alpha + 0.32f).coerceAtMost(0.96f))
        val sheen = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent))
        // Taurus parity: the iOS mini player glass is tinted by the current artwork
        // (ambientPrimary @ 0.25), not a neutral chrome. The cover seed is read by the
        // @Composable caller and passed in as [coverTint]; when nothing is playing the
        // iOS engine falls back to #16243E.
        val cover = (coverTint ?: Color(0xFF16243E)).copy(alpha = 0.25f)
        derbisChromeGlass(
            shape = shape,
            tint = if (palette.onDark) cover else defaultGlassSurfaceTint(isLight = true),
            fallback = Modifier.derbisLightweightGlass(shape, fill, rim = true)
        ).drawBehind { drawRect(sheen) }
    }
    MiniPlayerStyle.Floating -> if (DerbisIsPixel) {
        when (tuning.background) {
            MiniBackground.Mascots -> background(PixelPalette.black)
            MiniBackground.Gradient -> background(
                Brush.horizontalGradient(listOf(PixelPalette.ink, PixelPalette.panel))
            )
            MiniBackground.Artwork -> background(PixelPalette.ink)
            MiniBackground.Solid -> background(PixelPalette.ink)
        }
    } else {
        background(palette.surface)
    }
    MiniPlayerStyle.UltraCompact, MiniPlayerStyle.YtMusic,
    MiniPlayerStyle.Connected -> background(palette.surface)
    MiniPlayerStyle.ArtworkFocus -> if (tuning.background == MiniBackground.Artwork) {
        background(StyledMiniDarkBase)
    } else {
        miniExpressiveFill(palette, MiniBackground.Gradient)
    }
    else -> miniExpressiveFill(palette, tuning.background)
}

private fun Modifier.miniExpressiveFill(palette: MiniPlayerPalette, background: MiniBackground): Modifier =
    drawWithCache {
        val fill = if (background == MiniBackground.Solid) {
            Brush.horizontalGradient(
                listOf(
                    StyledMiniDarkBase.playerAmbienceMix(palette.accent, 0.46f),
                    StyledMiniDarkBase.playerAmbienceMix(palette.accent, 0.46f)
                )
            )
        } else {
            Brush.linearGradient(
                colorStops = arrayOf(
                    0f to StyledMiniDarkBase.playerAmbienceMix(palette.accent, 0.58f),
                    0.6f to StyledMiniDarkBase.playerAmbienceMix(palette.accentAlt, 0.34f),
                    1f to StyledMiniDarkBase.playerAmbienceMix(palette.accentAlt, 0.26f)
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
        }
        val glow = Brush.radialGradient(
            colors = listOf(palette.accent.copy(alpha = 0.30f), Color.Transparent),
            center = Offset(size.height * 0.5f, size.height * 0.5f),
            radius = size.height * 1.6f
        )
        val sheen = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.08f), Color.Transparent))
        onDrawWithContent {
            drawRect(fill)
            drawRect(glow)
            drawRect(sheen)
            drawContent()
        }
    }

private fun Modifier.miniOutline(style: MiniPlayerStyle, palette: MiniPlayerPalette, shape: Shape): Modifier =
    when (style) {
        MiniPlayerStyle.LiquidGlass -> border(
            width = DerbisPlayerDesign.Hairline,
            brush = Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.05f))
            ),
            shape = shape
        )
        MiniPlayerStyle.Floating -> when {
            DerbisIsSpotify -> this
            DerbisIsPixel -> border(PixelDesign.border, PixelPalette.outline, shape)
            DerbisIsAppleMusic -> border(
                width = 0.7.dp,
                brush = Brush.verticalGradient(
                    if (!DerbisActivePalette.isLight) listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.07f))
                    else listOf(Color.White.copy(alpha = 0.85f), Color.Black.copy(alpha = 0.10f))
                ),
                shape = shape
            )
            else -> border(
                width = DerbisPlayerDesign.Hairline,
                color = palette.content.copy(alpha = 0.08f),
                shape = shape
            )
        }
        else -> this
    }

@Composable
private fun MiniArtworkBackdrop(track: Track, palette: MiniPlayerPalette) {
    Box(modifier = Modifier.fillMaxSize()) {
        CoverImage(
            track = track,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.35f
                    scaleY = 1.35f
                    alpha = 0.85f
                }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val scrim = if (!palette.onDark) {
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0f to palette.surface.copy(alpha = 0.72f),
                                0.5f to palette.surface.copy(alpha = 0.86f),
                                1f to palette.surface.copy(alpha = 0.92f)
                            )
                        )
                    } else {
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0f to StyledMiniDarkBase.playerAmbienceMix(palette.accent, 0.30f).copy(alpha = 0.55f),
                                0.45f to StyledMiniDarkBase.playerAmbienceMix(palette.accent, 0.34f).copy(alpha = 0.86f),
                                1f to StyledMiniDarkBase.playerAmbienceMix(palette.accentAlt, 0.24f).copy(alpha = 0.94f)
                            )
                        )
                    }
                    onDrawBehind { drawRect(scrim) }
                }
        )
    }
}

@Composable
private fun MiniStyledArtwork(
    track: Track,
    style: MiniPlayerStyle,
    tuning: MiniPlayerTuning,
    palette: MiniPlayerPalette,
    modifier: Modifier,
    playing: Boolean = false,
    animated: Boolean = false
) {
    if (DerbisIsSpotify) {
        Box(modifier.clip(SpotifyDesign.tileShape).background(SpotifyDesign.placeholder)) { CoverImage(track, Modifier.fillMaxSize()) }
        return
    }
    if (DerbisIsAppleMusic) {
        Box(modifier.clip(AppleMusicDesign.thumbShape).background(AppleMusicDesign.placeholder)) { CoverImage(track, Modifier.fillMaxSize()) }
        return
    }
    if (DerbisIsYouTubeMusic) {
        Box(modifier.background(YouTubeMusicDesign.placeholder)) { CoverImage(track, Modifier.fillMaxSize()) }
        return
    }
    if (DerbisIsTidal) {
        Box(modifier.clip(TidalDesign.coverShape).background(TidalDesign.elevated)) { CoverImage(track, Modifier.fillMaxSize()) }
        return
    }
    if (DerbisIsPixel) {
        Box(modifier.border(1.5.dp, PixelPalette.text, RectangleShape)) { CoverImage(track, Modifier.fillMaxSize()) }
        return
    }
    if (DerbisIsPrism) {
        SkinSpinningArtwork(track, playing, animated, modifier)
        return
    }
    if (DerbisIsDefaultSkin && style == MiniPlayerStyle.Floating && tuning.artworkShape == MiniArtworkShape.Circle) {
        val rotation = rememberMiniArtworkRotation(playing, animated)
        Box(modifier.clip(CircleShape).graphicsLayer { rotationZ = rotation.value }) {
            CoverImage(track, Modifier.fillMaxSize())
        }
        return
    }
    val shape = miniArtworkShape(tuning.artworkShape)
    Box(
        modifier = modifier
            .then(
                if (style == MiniPlayerStyle.ArtworkFocus) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.40f),
                        spotColor = Color.Black.copy(alpha = 0.50f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(palette.accent.copy(alpha = 0.20f))
    ) {
        CoverImage(track, Modifier.fillMaxSize())
    }
}

@Composable
private fun MiniStyledMetadata(
    track: Track,
    style: MiniPlayerStyle,
    tuning: MiniPlayerTuning,
    palette: MiniPlayerPalette,
    subtitle: String,
    playing: Boolean,
    animated: Boolean,
    compaction: () -> Float,
    modifier: Modifier
) {
    val compact = style == MiniPlayerStyle.UltraCompact
    val editorial = tuning.typography == MiniTypography.Editorial
    Column(modifier = modifier, verticalArrangement = Arrangement.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (style == MiniPlayerStyle.SuperExpressive) {
                MiniEqualizerBars(
                    playing = playing,
                    animated = animated,
                    color = palette.accent.playerMix(Color.White, 0.45f),
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(12.dp)
                )
            }
            Text(
                text = track.title,
                color = palette.content,
                style = if (DerbisIsSpotify) MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, lineHeight = 17.sp) else if (DerbisIsYouTubeMusic) MaterialTheme.typography.titleMedium else if (DerbisIsAppleMusic) MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium, lineHeight = 16.sp) else miniTitleStyle(tuning.typography, compact),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.derbisMarquee(enabled = animated, repeatDelayMillis = 3_200)
            )
        }
        Text(
            text = if (editorial) subtitle.uppercase() else subtitle,
            color = palette.contentMuted,
            style = if (DerbisIsSpotify) MaterialTheme.typography.bodySmall else if (DerbisIsYouTubeMusic) MaterialTheme.typography.bodyLarge else if (DerbisIsAppleMusic) MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal) else miniArtistStyle(tuning.typography, compact),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = if (compact) Modifier else Modifier.dockFoldHeight(compaction)
        )
    }
}

@Composable
private fun MiniEqualizerBars(playing: Boolean, animated: Boolean, color: Color, modifier: Modifier) {
    if (playing && animated) {
        MiniMovingEqualizerBars(color = color, modifier = modifier)
    } else {
        val levels = if (playing) MiniEqualizerPlayingLevels else MiniEqualizerRestingLevels
        Canvas(modifier = modifier) { drawMiniEqualizer(levels, color) }
    }
}

private val MiniEqualizerPlayingLevels = floatArrayOf(0.7f, 1f, 0.55f)
private val MiniEqualizerRestingLevels = floatArrayOf(0.35f, 0.35f, 0.35f)

@Composable
private fun MiniMovingEqualizerBars(color: Color, modifier: Modifier) {
    val transition = rememberInfiniteTransition(label = "styled-mini-eq")
    val first = transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "styled-mini-eq-1"
    )
    val second = transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(380), RepeatMode.Reverse),
        label = "styled-mini-eq-2"
    )
    val third = transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(640), RepeatMode.Reverse),
        label = "styled-mini-eq-3"
    )
    Canvas(modifier = modifier) {
        drawMiniEqualizer(floatArrayOf(first.value, second.value, third.value), color)
    }
}

private fun DrawScope.drawMiniEqualizer(levels: FloatArray, color: Color) {
    val barWidth = size.width / 5f
    for (index in levels.indices) {
        val barHeight = size.height * levels[index]
        drawRoundRect(
            color = color,
            topLeft = Offset(index * barWidth * 2f, size.height - barHeight),
            size = Size(barWidth, barHeight),
            cornerRadius = CornerRadius(barWidth / 2f)
        )
    }
}

@Composable
private fun MiniLineProgress(
    progress: () -> Float,
    palette: MiniPlayerPalette,
    inset: Dp,
    modifier: Modifier
) {
    val pixel = DerbisIsPixel
    val emphasis = if (palette.onDark) Color.White else Color.Black
    val spotify = DerbisIsSpotify
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = inset, end = inset, bottom = if (spotify || pixel) 0.dp else 4.dp)
            .height(if (pixel) 6.dp else if (spotify) 2.dp else StyledMiniLineHeight)
            .drawBehind {
                if (pixel) {
                    val rule = 1.5.dp.toPx()
                    drawRect(color = PixelPalette.outline, topLeft = Offset.Zero, size = Size(size.width, rule))
                    val barTop = rule
                    val barH = (size.height - rule).coerceAtLeast(1f)
                    drawRect(color = PixelPalette.panel, topLeft = Offset(0f, barTop), size = Size(size.width, barH))
                    val width = size.width * progress().coerceIn(0f, 1f)
                    val start = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
                    drawRect(color = PixelPalette.pink, topLeft = Offset(start, barTop), size = Size(width, barH))
                } else {
                    val radius = CornerRadius(size.height / 2f)
                    drawRoundRect(color = palette.content.copy(alpha = if (spotify) 0.3f else 0.14f), cornerRadius = radius)
                    val width = size.width * progress().coerceIn(0f, 1f)
                    val start = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
                    drawRoundRect(
                        color = palette.accent.playerMix(emphasis, 0.25f),
                        topLeft = Offset(start, 0f),
                        size = Size(width, size.height),
                        cornerRadius = radius
                    )
                }
            }
    )
}

@Composable
private fun MiniEdgeProgress(progress: () -> Float, palette: MiniPlayerPalette, modifier: Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(StyledMiniEdgeProgressHeight)
            .drawBehind {
                drawRect(color = if (DerbisIsYouTubeMusic) YouTubeMusicDesign.divider else palette.content.copy(alpha = 0.18f))
                val width = size.width * progress().coerceIn(0f, 1f)
                val start = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
                drawRect(color = palette.content, topLeft = Offset(start, 0f), size = Size(width, size.height))
            }
    )
}

@Composable
private fun MiniStyledControls(
    style: MiniPlayerStyle,
    tuning: MiniPlayerTuning,
    palette: MiniPlayerPalette,
    isPlaying: Boolean,
    isResolving: Boolean,
    liveRadio: Boolean,
    progress: () -> Float,
    animated: Boolean,
    compaction: () -> Float,
    playbackActions: MiniPlayerPlaybackActions,
    onToggle: () -> Unit
) {
    val strings = LocalDerbisStrings.current
    // music-home.html `#mini .round.tap svg` (mtap) / `#pp.tap svg` (mplay) — Liquid Glass mini only.
    val liquidGlass = style == MiniPlayerStyle.LiquidGlass
    val skipSize = 38.dp * (tuning.controlScale / 100f)
    val skipBackground = when (tuning.buttons) {
        MiniButtonStyle.Plain, MiniButtonStyle.Outlined -> Color.Transparent
        else -> palette.content.copy(alpha = 0.10f)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (tuning.controls == MiniControlSet.Full && !liveRadio) {
            Box(modifier = Modifier.dockFoldWidth(compaction)) {
                MiniStyledIconButton(
                    icon = Icons.Rounded.SkipPrevious,
                    contentDescription = strings.previous,
                    tint = palette.content,
                    background = skipBackground,
                    size = skipSize,
                    onClick = playbackActions.previous,
                    liquidGlass = liquidGlass,
                    tapBounce = -1f,
                    animated = animated
                )
            }
        }
        MiniStyledPlayButton(
            style = style,
            tuning = tuning,
            palette = palette,
            isPlaying = isPlaying,
            isResolving = isResolving,
            liveRadio = liveRadio,
            progress = progress,
            animated = animated,
            liquidGlass = liquidGlass,
            onToggle = onToggle
        )
        Row(modifier = Modifier.dockFoldWidth(compaction), verticalAlignment = Alignment.CenterVertically) {
            if (tuning.controls != MiniControlSet.Essential && !liveRadio) {
                MiniStyledIconButton(
                    icon = Icons.Rounded.SkipNext,
                    contentDescription = strings.next,
                    tint = palette.content,
                    background = skipBackground,
                    size = skipSize,
                    onClick = playbackActions.next,
                    liquidGlass = liquidGlass,
                    tapBounce = 1f,
                    animated = animated
                )
            }
            if (tuning.showClose) {
                Box(
                    modifier = Modifier
                        .sizeIn(minWidth = 40.dp, minHeight = DerbisPlayerDesign.MinimumTouchTarget)
                        .derbisPressable(onClick = playbackActions.close, pressedScale = DerbisPressScale.Control),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.closePlayer,
                        tint = palette.content.copy(alpha = 0.55f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniStyledIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    background: Color,
    size: Dp,
    onClick: () -> Unit,
    liquidGlass: Boolean = false,
    tapBounce: Float = 0f,
    animated: Boolean = true
) {
    val pixel = DerbisIsPixel
    // music-home.html `#mini .round.tap svg` — mtap .45s: scale(.7) translateX(∓3px) at 30%, identity after.
    val tap = remember { Animatable(1f) }
    val tapScope = rememberCoroutineScope()
    val bouncePx = with(LocalDensity.current) { 3.dp.toPx() } * tapBounce
    val handleClick: () -> Unit = {
        if (animated && liquidGlass && tapBounce != 0f) {
            tapScope.launch {
                tap.snapTo(0f)
                tap.animateTo(1f, tween(450, easing = DerbisMotion.Easings.MockMtap))
            }
        }
        onClick()
    }
    Box(
        modifier = Modifier
            .sizeIn(minWidth = DerbisPlayerDesign.MinimumTouchTarget, minHeight = DerbisPlayerDesign.MinimumTouchTarget)
            .derbisPressable(
                onClick = handleClick,
                pressedScale = if (liquidGlass) 0.95f else DerbisPressScale.Control,
                pressSpec = if (liquidGlass) DerbisMotion.mockPress400 else null
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .background(background, if (pixel) RectangleShape else CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (pixel) PixelIcons.resolve(icon) else icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(if (DerbisIsDefaultSkin) size * 0.605f else size * 0.58f).graphicsLayer {
                    if (liquidGlass && tapBounce != 0f) {
                        val p = tap.value
                        val seg = if (p <= 0.3f) p / 0.3f else (1f - p) / 0.7f
                        scaleX = 1f - 0.3f * seg
                        scaleY = 1f - 0.3f * seg
                        translationX = bouncePx * seg
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MiniStyledPlayButton(
    style: MiniPlayerStyle,
    tuning: MiniPlayerTuning,
    palette: MiniPlayerPalette,
    isPlaying: Boolean,
    isResolving: Boolean,
    liveRadio: Boolean,
    progress: () -> Float,
    animated: Boolean,
    liquidGlass: Boolean = false,
    onToggle: () -> Unit
) {
    // music-home.html `#pp.tap svg` — mplay .5s: scale(.5) rotate(-90deg) opacity(.3) → identity.
    val tap = remember { Animatable(1f) }
    val tapScope = rememberCoroutineScope()
    val handleToggle: () -> Unit = {
        if (animated && liquidGlass) {
            tapScope.launch {
                tap.snapTo(0f)
                tap.animateTo(1f, tween(500, easing = DerbisMotion.Easings.MockMplay))
            }
        }
        onToggle()
    }
    val strings = LocalDerbisStrings.current
    val baseCore = if (style == MiniPlayerStyle.UltraCompact) 34.dp else 40.dp
    val core = baseCore * (tuning.controlScale / 100f)
    val ring = tuning.progress == MiniProgressStyle.Ring
    val outer = if (!ring) core else if (DerbisIsDefaultSkin) core + 2.dp else core + 16.dp
    val pixel = DerbisIsPixel
    val morphShape = rememberDerbisPlayMorphShape(playing = isPlaying, animated = animated)
    val coreShape = if (pixel) RectangleShape else if (style == MiniPlayerStyle.SuperExpressive) morphShape else CircleShape
    val fillColor = if (pixel) PixelPalette.cyan else miniPlayFillColor(tuning.buttons, palette)
    val glyphColor = if (pixel) PixelPalette.ink else miniPlayGlyphColor(tuning.buttons, palette, fillColor)
    val outlineColor = if (pixel) PixelPalette.text else palette.content.copy(alpha = 0.45f)
    val buttonStyle = if (pixel) MiniButtonStyle.Outlined else tuning.buttons
    Box(
        modifier = Modifier
            .sizeIn(minWidth = DerbisPlayerDesign.MinimumTouchTarget, minHeight = DerbisPlayerDesign.MinimumTouchTarget)
            .size(outer)
            .semantics(mergeDescendants = true) {}
            .derbisPressable(
                onClick = handleToggle,
                pressedScale = if (liquidGlass) 0.95f else DerbisPressScale.Control,
                pressSpec = if (liquidGlass) DerbisMotion.mockPress400 else null
            ),
        contentAlignment = Alignment.Center
    ) {
        if (ring) {
            MiniPlayRing(
                palette = palette,
                size = outer,
                isPlaying = isPlaying,
                isResolving = isResolving,
                liveRadio = liveRadio,
                progress = progress,
                animated = animated
            )
        }
        MiniPlayCore(
            size = core,
            shape = coreShape,
            buttons = buttonStyle,
            fill = fillColor,
            glyph = glyphColor,
            outline = outlineColor,
            loading = isResolving && !ring,
            isPlaying = isPlaying,
            description = if (isPlaying) strings.pause else strings.play,
            tap = if (liquidGlass) tap else null
        )
    }
}

@Composable
private fun MiniPlayCore(
    size: Dp,
    shape: Shape,
    buttons: MiniButtonStyle,
    fill: Color,
    glyph: Color,
    outline: Color,
    loading: Boolean,
    isPlaying: Boolean,
    description: String,
    tap: Animatable<Float, AnimationVector1D>? = null
) {
    val border = if (buttons == MiniButtonStyle.Outlined) Modifier.border(BorderStroke(1.5.dp, outline), shape) else Modifier
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(fill)
            .then(border),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            DerbisLoadingIndicator(modifier = Modifier.size(size * 0.7f), color = glyph)
        } else {
            Box(
                modifier = if (tap != null) {
                    Modifier.graphicsLayer {
                        val p = tap.value
                        scaleX = 0.5f + 0.5f * p
                        scaleY = 0.5f + 0.5f * p
                        rotationZ = -90f * (1f - p)
                        alpha = 0.3f + 0.7f * p
                    }
                } else {
                    Modifier
                }
            ) {
                DerbisPlayPauseGlyph(
                    playing = isPlaying,
                    color = glyph,
                    contentDescription = description,
                    modifier = Modifier.size(if (buttons == MiniButtonStyle.Plain && !DerbisIsDefaultSkin) size * 0.68f else size * 0.5f)
                )
            }
        }
    }
}

private fun miniPlayFillColor(buttons: MiniButtonStyle, palette: MiniPlayerPalette): Color = when (buttons) {
    MiniButtonStyle.Filled -> if (palette.onDark) palette.accent.playerMix(Color.White, 0.62f) else palette.accent
    MiniButtonStyle.Tonal -> palette.accent.copy(alpha = if (palette.onDark) 0.30f else 0.18f)
    else -> Color.Transparent
}

private fun miniPlayGlyphColor(buttons: MiniButtonStyle, palette: MiniPlayerPalette, fill: Color): Color = when (buttons) {
    MiniButtonStyle.Filled -> if (fill.luminance() > 0.45f) PlayerDarkSurface else Color.White
    MiniButtonStyle.Tonal -> palette.accent.playerMix(
        if (palette.onDark) Color.White else Color.Black,
        if (palette.onDark) 0.70f else 0.25f
    )
    else -> palette.content
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MiniPlayRing(
    palette: MiniPlayerPalette,
    size: Dp,
    isPlaying: Boolean,
    isResolving: Boolean,
    liveRadio: Boolean,
    progress: () -> Float,
    animated: Boolean
) {
    val ringColor = palette.accent.playerMix(
        if (palette.onDark) Color.White else Color.Black,
        if (palette.onDark) 0.62f else 0.15f
    )
    val ringTrack = palette.content.copy(alpha = 0.14f)
    val ringStroke = with(LocalDensity.current) { Stroke(width = StyledMiniRingStroke.toPx(), cap = StrokeCap.Round) }
    when {
        DerbisIsDefaultSkin -> DefaultMiniRing(ringColor, ringTrack, size, isResolving, if (liveRadio) FullRingProgress else progress)
        isResolving -> CircularWavyProgressIndicator(
            modifier = Modifier.size(size),
            color = ringColor,
            trackColor = ringTrack,
            stroke = ringStroke,
            trackStroke = ringStroke
        )
        else -> CircularWavyProgressIndicator(
            progress = if (liveRadio) FullRingProgress else progress,
            modifier = Modifier.size(size),
            color = ringColor,
            trackColor = ringTrack,
            stroke = ringStroke,
            trackStroke = ringStroke,
            amplitude = { if (isPlaying && animated && !liveRadio) 1f else 0f }
        )
    }
}

@Composable
internal fun DefaultMiniRing(color: Color, track: Color, size: Dp, loading: Boolean, progress: () -> Float) {
    if (loading) {
        CircularProgressIndicator(Modifier.size(size), color = color, trackColor = track, strokeWidth = StyledMiniRingStroke)
    } else {
        CircularProgressIndicator(
            progress = progress,
            modifier = Modifier.size(size),
            color = color,
            trackColor = track,
            strokeWidth = StyledMiniRingStroke
        )
    }
}

@Composable
internal fun MiniPlayerStylePreview(
    style: MiniPlayerStyle,
    tuning: MiniPlayerTuning,
    model: MiniPlayerModel,
    modifier: Modifier = Modifier
) {
    val playback = remember { MiniPlayerPlaybackActions({}, {}, {}, {}, {}) }
    val expansion = remember { MiniPlayerExpansionActions({}, {}, {}) }
    val anchors = remember { PlayerMorphAnchors() }
    Box(modifier = modifier) {
        if (style == MiniPlayerStyle.Original) {
            MiniPlayer(
                model = model.copy(gesturesEnabled = false),
                morphAnchors = anchors,
                compaction = { 0f },
                artworkHidden = { false },
                playbackActions = playback,
                expansionActions = expansion
            )
        } else {
            StyledMiniPlayer(
                style = style,
                tuning = tuning,
                model = model,
                morphAnchors = null,
                compaction = { 0f },
                artworkHidden = { false },
                playbackActions = playback,
                expansionActions = expansion,
                interactive = false
            )
        }
    }
}

@Composable
private fun rememberMiniArtworkRotation(playing: Boolean, animated: Boolean): Animatable<Float, AnimationVector1D> {
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(playing, animated) {
        if (!playing || !animated) return@LaunchedEffect
        while (true) {
            rotation.snapTo(rotation.value % 360f)
            rotation.animateTo(rotation.value + 360f, tween(14_000, easing = androidx.compose.animation.core.LinearEasing))
        }
    }
    return rotation
}

@Composable
private fun SkinSpinningArtwork(track: Track, playing: Boolean, animated: Boolean, modifier: Modifier) {
    val rotation = rememberMiniArtworkRotation(playing, animated)
    Box(modifier.clip(CircleShape).background(PrismAccent.gradient()).padding(2.dp).clip(CircleShape).background(DerbisBlack).padding(1.dp)) {
        Box(Modifier.fillMaxSize().graphicsLayer { rotationZ = rotation.value }.clip(CircleShape)) {
            CoverImage(track, Modifier.fillMaxSize())
        }
        Box(Modifier.align(Alignment.Center).size(7.dp).clip(CircleShape).background(DerbisBlack))
    }
}
