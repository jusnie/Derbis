package com.yasuda.derbis.ui.player
import com.yasuda.derbis.ui.derbisSafeTopPadding


import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Subject
import androidx.compose.animation.animateColorAsState
import com.yasuda.derbis.ui.components.derbisMarquee
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yasuda.derbis.player.audio.isDolbyAtmosStream
import com.yasuda.derbis.data.KanjiFurigana
import com.yasuda.derbis.ui.lyrics.KaraokeFuriganaWordTimedText
import com.yasuda.derbis.ui.lyrics.wordHighlightTimings
import com.yasuda.derbis.player.PlaybackService
import com.yasuda.derbis.domain.DerbisCanvasQuality
import com.yasuda.derbis.domain.RepeatMode
import com.yasuda.derbis.domain.LyricWord
import com.yasuda.derbis.feature.motion.DerbisCanvasCatalogProvider
import com.yasuda.derbis.feature.motion.MotionArtwork
import com.yasuda.derbis.ui.artwork.LivingArtworkColors
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.domain.LyricLine
import com.yasuda.derbis.ui.LocalAnimationsEnabled
import com.yasuda.derbis.ui.KaraokeWordTimedText
import com.yasuda.derbis.ui.InstantArtworkPlaceholder
import com.yasuda.derbis.ui.MotionArtworkLayer
import com.yasuda.derbis.ui.MotionArtworkPresentation
import com.yasuda.derbis.ui.preferredPlayerArtworkUrl
import com.yasuda.derbis.ui.artwork.SeamlessArtworkImage
import com.yasuda.derbis.ui.components.DerbisLoadingIndicator
import com.yasuda.derbis.ui.components.PlayerControlLabels
import com.yasuda.derbis.ui.components.formatSeekbarMillis
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.theme.AppleMusicDesign
import com.yasuda.derbis.ui.theme.AppleMusicShapes
import com.yasuda.derbis.ui.theme.DerbisIsPixel
import com.yasuda.derbis.ui.theme.PixelPalette
import com.yasuda.derbis.ui.theme.AppleMusic13SfProFallbackFont
import com.yasuda.derbis.ui.theme.AppleMusic13Typography
import com.yasuda.derbis.ui.theme.AppleMusicVibrant
import com.yasuda.derbis.ui.theme.DerbisIsAppleMusic
import com.yasuda.derbis.ui.theme.DerbisIsPrism
import com.yasuda.derbis.ui.theme.DerbisPalette
import com.yasuda.derbis.ui.theme.appleMusicColorScheme
import com.yasuda.derbis.ui.theme.appleMusicPalette

private const val ImmersiveCanvasMinAspect = 1.4f
private val AppleMusic13ArtworkCorner = 24.dp

internal val LocalAppleMusicPlayerPalette = staticCompositionLocalOf<DerbisPalette?> { null }

internal val PlayerAppleMusicStyle: Boolean
    @Composable @ReadOnlyComposable get() = DerbisIsAppleMusic || LocalAppleMusicPlayerPalette.current != null

internal val PlayerPrismStyle: Boolean
    @Composable @ReadOnlyComposable get() = DerbisIsPrism || LocalAppleMusicPlayerPalette.current != null

@Composable
internal fun AppleMusicPlayerStyleScope(enabled: Boolean, content: @Composable () -> Unit) {
    if (!enabled) {
        content()
        return
    }
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val palette = remember(systemDark) { appleMusicPalette(systemDark) }
    val colorScheme = remember(palette) { appleMusicColorScheme(palette) }
    CompositionLocalProvider(LocalAppleMusicPlayerPalette provides palette) {
        MaterialTheme(colorScheme = colorScheme, typography = AppleMusic13Typography, shapes = AppleMusicShapes, content = content)
    }
}

@Immutable
internal class AppleMusicCanvas(
    val artwork: MotionArtwork?,
    val enabled: Boolean,
    val quality: DerbisCanvasQuality,
    val livingArtwork: LivingArtworkColors?
) {
    val immersive: Boolean
        get() {
            val current = artwork ?: return false
            val width = current.width
            val height = current.height
            if (width == null || height == null) return enabled && current.provider == DerbisCanvasCatalogProvider.PROVIDER_ID
            return enabled && height > width
        }
}

internal fun appleMusicCanvasImmersive(canvas: AppleMusicCanvas?, width: Dp, height: Dp, video: Boolean): Boolean =
    height > width * ImmersiveCanvasMinAspect && !video && canvas?.immersive == true

@Composable
internal fun AppleMusicPlayerScene(
    track: Track, slots: PlayerDeckSlots, artworkCap: Dp, playing: Boolean,
    metadata: @Composable () -> Unit, transport: @Composable () -> Unit, modifier: Modifier = Modifier,
    canvas: AppleMusicCanvas? = null, video: Boolean = false,
    activeLyric: LyricLine? = null,
    lyricPositionMs: Long = 0L,
    lyricPositionProvider: (() -> Long)? = null,
    lyricLines: List<LyricLine> = emptyList(),
    onAudioOutput: (() -> Unit)? = null
) {
    // The Apple Music 13 deck deliberately lets the adaptive artwork ambience show through,
    // then protects controls with a neutral, translucent lower scrim.
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.10f),
                    0.36f to Color.Transparent,
                    0.68f to Color.Black.copy(alpha = 0.22f),
                    1f to Color.Black.copy(alpha = 0.48f)
                )
            )
    ) {
        val landscape = maxWidth > maxHeight
        // The portrait deck owns a full-bleed cover treatment below. A verified provider loop
        // appears there only when the listener has explicitly enabled Animated artwork.
        val immersive = false
        val artwork: @Composable (Dp) -> Unit = { size ->
            if (video) AppleMusicPlayerVideo(track, slots, size) else AppleMusicPlayerArtwork(track, slots, size, { 0f }, showStage = true)
        }
        if (landscape) {
            AppleMusicLandscapeDeck(
                track = track,
                slots = slots,
                artworkSize = minOf(maxHeight - 34.dp, artworkCap),
                artwork = artwork,
                metadata = metadata,
                transport = transport,
                activeLyric = activeLyric,
                lyricPositionMs = lyricPositionMs,
                lyricPositionProvider = lyricPositionProvider
            )
        } else {
            AppleMusicPortraitDeck(
                track = track,
                slots = slots,
                artworkCap = if (video) maxWidth else artworkCap,
                immersive = immersive,
                video = video,
                artwork = artwork,
                metadata = metadata,
                transport = transport,
                activeLyric = activeLyric,
                lyricPositionMs = lyricPositionMs,
                lyricPositionProvider = lyricPositionProvider,
                canvas = canvas,
                playing = playing,
                lyricLines = lyricLines,
                onAudioOutput = onAudioOutput
            )
        }
    }
}

@Composable
private fun AppleMusicPlayerArtwork(
    track: Track, slots: PlayerDeckSlots, size: Dp, canvasAlpha: () -> Float, showStage: Boolean
) {
    // Artwork is a stable hero in this deck.  Toggling play/pause changes media state, not
    // its geometry, so paused tracks retain exactly the same card size and position.
    val artElevation by animateDpAsState(
        targetValue = 18.dp,
        animationSpec = if (LocalAnimationsEnabled.current) spring(dampingRatio = 0.78f, stiffness = 420f) else spring(stiffness = 100_000f),
        label = "apple-player-artwork-elevation"
    )
    val crossfade by PlaybackService.crossfadeProgressFlow.collectAsStateWithLifecycle()
    val crossfadeDual = crossfade.supportsDualCoverVisual()
    Box(
        Modifier.size(size)
            .graphicsLayer { alpha = if (crossfadeDual) 1f else 1f - canvasAlpha() }
            .shadow(artElevation, RoundedCornerShape(AppleMusic13ArtworkCorner), clip = false,
                ambientColor = Color.Black.copy(alpha = 0.38f), spotColor = Color.Black.copy(alpha = 0.52f))
    ) {
        if (showStage || crossfadeDual) slots.stage(track, Modifier.fillMaxSize(), AppleMusic13ArtworkCorner)
    }
}

@Composable
private fun AppleMusicPlayerVideo(track: Track, slots: PlayerDeckSlots, width: Dp) {
    Box(
        Modifier.width(width).aspectRatio(16f / 9f)
            .shadow(15.dp, RoundedCornerShape(AppleMusicDesign.cornerL), clip = false,
                ambientColor = Color.Black.copy(alpha = 0.35f), spotColor = Color.Black.copy(alpha = 0.45f))
    ) {
        slots.stage(track, Modifier.fillMaxSize(), AppleMusicDesign.cornerL)
    }
}

@Composable
private fun AppleMusicGrabber() {
    Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.width(36.dp).height(5.dp).clip(CircleShape).background(AppleMusicVibrant.secondary))
    }
}

@Composable
private fun AppleMusicPortraitDeck(
    track: Track,
    slots: PlayerDeckSlots,
    artworkCap: Dp,
    immersive: Boolean,
    video: Boolean,
    artwork: @Composable (Dp) -> Unit,
    metadata: @Composable () -> Unit,
    transport: @Composable () -> Unit,
    activeLyric: LyricLine? = null,
    lyricPositionMs: Long = 0L,
    lyricPositionProvider: (() -> Long)? = null,
    canvas: AppleMusicCanvas? = null,
    playing: Boolean = false,
    lyricLines: List<LyricLine> = emptyList(),
    onAudioOutput: (() -> Unit)? = null
) {
    if (video) {
        AppleMusicVideoPortraitDeck(
            track, slots, artworkCap, immersive, artwork, metadata, transport,
            activeLyric, lyricPositionMs, lyricPositionProvider
        )
    } else {
        AppleMusic13ReferencePortraitDeck(
            track, slots, metadata, transport, activeLyric, lyricPositionMs,
            lyricPositionProvider, canvas, playing, lyricLines, onAudioOutput
        )
    }
}

/**
 * Derbis' Apple Music 13-inspired portrait player. Its cover is a full-bleed scene:
 * the image fills the upper stage without distortion and fades into the deck's own controls.
 * This is an original Derbis treatment, not a reference-app layout.
 */
@Composable
private fun AppleMusic13ReferencePortraitDeck(
    track: Track,
    slots: PlayerDeckSlots,
    metadata: @Composable () -> Unit,
    transport: @Composable () -> Unit,
    activeLyric: LyricLine?,
    lyricPositionMs: Long,
    lyricPositionProvider: (() -> Long)?,
    canvas: AppleMusicCanvas?,
    playing: Boolean,
    lyricLines: List<LyricLine> = emptyList(),
    onAudioOutput: (() -> Unit)? = null
) {
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Swap: Apple Music 13 now owns the stretched, full-bleed cover presentation.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .fillMaxHeight(AppleMusic13StretchedArtworkHeight)
        ) {
            AppleMusic13StretchedArtwork(track, canvas, playing)
        }

        // Preserve artwork gestures without putting an invisible surface over the controls.
        var lensCenter by remember { mutableStateOf<Offset?>(null) }
        val holdHaptic = LocalHapticFeedback.current
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .fillMaxHeight(AppleMusic13GestureStageHeight)
                .derbisSafeTopPadding()
                .artworkHoldLens(
                    onCenter = { center -> lensCenter = center },
                    onReveal = {
                        holdHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                )
        ) {
            slots.gestures(track, Modifier.matchParentSize())
            // Hold-to-reveal droplet: blurred lyrics under a chrome bead of glass.
            ArtworkLyricLensOverlay(
                center = lensCenter,
                lines = lyricLines,
                positionProvider = lyricPositionProvider,
                fallbackPositionMs = lyricPositionMs,
                accent = AppleMusicDesign.accent
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .derbisSafeTopPadding()
                .padding(horizontal = 4.dp)
        ) {
            slots.header()
        }

        val inset = if (maxWidth < 390.dp) 20.dp else 28.dp
        val dockActions = slots.dockActions(track)
        val openLyricsAction = dockActions.firstOrNull { it.key == "lyrics" }?.onClick
        val swipeHaptic = LocalHapticFeedback.current
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = inset)
                .then(
                    if (openLyricsAction != null) {
                        Modifier.pointerInput(openLyricsAction) {
                            var draggedY = 0f
                            detectVerticalDragGestures(
                                onDragStart = { draggedY = 0f },
                                onVerticalDrag = { _, dragAmount -> draggedY += dragAmount },
                                onDragEnd = {
                                    if (draggedY < -72.dp.toPx()) {
                                        swipeHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        openLyricsAction()
                                    }
                                    draggedY = 0f
                                },
                                onDragCancel = { draggedY = 0f }
                            )
                        }
                    } else Modifier
                )
        ) {
            Box(Modifier.fillMaxWidth().clipToBounds()) { metadata() }
            Box(Modifier.padding(top = 4.dp)) { slots.engagement(track) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.11f))
                    .border(
                        width = 0.6.dp,
                        brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.06f))),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .then(
                        if (openLyricsAction != null) {
                            Modifier.clickable(role = Role.Button, onClickLabel = LocalDerbisStrings.current.lyrics, onClick = openLyricsAction)
                        } else Modifier
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.FormatQuote,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.80f),
                        modifier = Modifier.size(16.dp)
                    )
                    Box(Modifier.weight(1f)) {
                        if (activeLyric?.text?.isNotBlank() == true) {
                            AppleMusic13InlineLyrics(
                                line = activeLyric,
                                positionMs = lyricPositionMs,
                                positionProvider = lyricPositionProvider
                            )
                        } else {
                            Text(
                                text = LocalDerbisStrings.current.lyrics,
                                color = Color.White.copy(alpha = 0.82f),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = "›",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Box(Modifier.padding(horizontal = 2.dp)) {
                slots.progress(PlayerProgressStyle.Classic)
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(Modifier.padding(horizontal = 4.dp)) { transport() }
            }
            PlayerOutputVolume(
                contentColor = Color.White,
                mutedColor = Color.White.copy(alpha = 0.64f),
                activeColor = Color.White,
                trackColor = Color.White.copy(alpha = 0.22f),
                condensed = true,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
            AppleMusic13ReferenceDock(
                actions = dockActions,
                onAudioOutput = onAudioOutput
            )
            Spacer(Modifier.height(AppleMusicDesign.playerActionBottom + 4.dp))
        }
    }
}

private val AppleMusic13InlineLyricSize = 15.sp
private val AppleMusic13InlineLyricLineHeight = 20.sp
private val AppleMusic13InlineLyricHeight = 40.dp

private const val AppleMusic13StretchedArtworkHeight = 0.74f
private const val AppleMusic13GestureStageHeight = 0.58f
private val AppleMusic13ArtworkFade = Brush.verticalGradient(
    0.00f to Color.Transparent,
    0.48f to Color.Transparent,
    0.76f to Color.Black.copy(alpha = 0.36f),
    1.00f to Color.Black
)

@Composable
private fun AppleMusic13StretchedArtwork(
    track: Track,
    canvas: AppleMusicCanvas?,
    playing: Boolean
) {
    val artworkUrl = preferredPlayerArtworkUrl(track)
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        MotionArtworkLayer(
            artwork = canvas?.artwork,
            enabled = canvas?.enabled == true,
            cornerRadius = 0.dp,
            presentation = MotionArtworkPresentation.Immersive,
            quality = canvas?.quality ?: DerbisCanvasQuality.Auto,
            staticArtworkMotionEnabled = false,
            modifier = Modifier.fillMaxSize()
        ) {
            SeamlessArtworkImage(
                url = artworkUrl,
                modifier = Modifier.fillMaxSize(),
                fallback = { InstantArtworkPlaceholder(modifier = Modifier.fillMaxSize()) }
            )
        }
        Box(Modifier.fillMaxSize().background(AppleMusic13ArtworkFade))
    }
}

@Composable
private fun rememberAppleMusicActiveOutputLabel(fallback: String): String {
    val context = androidx.compose.ui.platform.LocalContext.current
    return remember(context, fallback) {
        runCatching {
            val am = context.getSystemService(android.content.Context.AUDIO_SERVICE) as? android.media.AudioManager
            val devices = am?.getDevices(android.media.AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
            val external = devices.firstOrNull { d ->
                d.type == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    d.type == android.media.AudioDeviceInfo.TYPE_BLE_HEADSET ||
                    d.type == android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    d.type == android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    d.type == android.media.AudioDeviceInfo.TYPE_USB_HEADSET
            }
            external?.productName?.toString()?.takeIf { it.isNotBlank() } ?: fallback
        }.getOrDefault(fallback)
    }
}

@Composable
private fun AppleMusic13ReferenceDock(
    actions: List<PlayerDockAction>,
    onAudioOutput: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val strings = LocalDerbisStrings.current
    val lyrics = actions.firstOrNull { it.key == "lyrics" }
    val queue = actions.firstOrNull { it.key == "queue" }
    val outputName = rememberAppleMusicActiveOutputLabel(strings.phoneSpeaker)
    val glyphColor = Color.White.copy(alpha = 0.94f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape)
                .background(if (lyrics?.active == true) Color.White.copy(alpha = 0.20f) else Color.Transparent)
                .clickable(role = Role.Button, enabled = lyrics != null) { lyrics?.onClick?.invoke() }
                .semantics { contentDescription = strings.lyrics },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.FormatQuote, null,
                tint = if (lyrics?.active == true) Color.White else glyphColor,
                modifier = Modifier.size(24.dp)
            )
        }

        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
                .clickable(role = Role.Button, enabled = onAudioOutput != null) { onAudioOutput?.invoke() }
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .semantics { contentDescription = outputName },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Rounded.Headphones, null, tint = Color.White.copy(alpha = 0.90f), modifier = Modifier.size(18.dp))
            Text(
                text = outputName,
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 150.dp)
            )
        }

        Box(
            Modifier.size(44.dp).clip(CircleShape)
                .background(if (queue?.active == true) Color.White.copy(alpha = 0.20f) else Color.Transparent)
                .clickable(role = Role.Button, enabled = queue != null) { queue?.onClick?.invoke() }
                .semantics { contentDescription = strings.queue },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.AutoMirrored.Rounded.Subject, null, tint = glyphColor, modifier = Modifier.size(23.dp))
        }
    }
}

@Composable
private fun AppleMusicVideoPortraitDeck(
    track: Track,
    slots: PlayerDeckSlots,
    artworkCap: Dp,
    immersive: Boolean,
    artwork: @Composable (Dp) -> Unit,
    metadata: @Composable () -> Unit,
    transport: @Composable () -> Unit,
    activeLyric: LyricLine?,
    lyricPositionMs: Long,
    lyricPositionProvider: (() -> Long)? = null
) {
    Column(Modifier.fillMaxSize().derbisSafeTopPadding().navigationBarsPadding()) {
        AppleMusicGrabber()
        Box(Modifier.padding(horizontal = 4.dp)) { slots.header() }
        BoxWithConstraints(
            Modifier.fillMaxWidth().weight(1f).padding(horizontal = AppleMusicDesign.playerArtworkInset, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) { artwork(minOf(maxWidth, maxHeight, artworkCap)) }
        Box(Modifier.padding(horizontal = AppleMusicDesign.playerMetadataInset - 16.dp).clipToBounds()) { metadata() }
        if (!immersive) Box(Modifier.padding(horizontal = AppleMusicDesign.playerMetadataInset - 16.dp)) { slots.engagement(track) }
        AppleMusic13InlineLyrics(
            line = activeLyric,
            positionMs = lyricPositionMs,
            modifier = Modifier.padding(horizontal = AppleMusicDesign.playerSeekbarInset, vertical = 4.dp)
        )
        Box(Modifier.padding(horizontal = AppleMusicDesign.playerSeekbarInset)) { slots.progress(PlayerProgressStyle.Classic) }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(Modifier.padding(horizontal = 16.dp)) { transport() }
        }
        Box(Modifier.fillMaxWidth().padding(bottom = AppleMusicDesign.playerActionBottom)) { AppleMusicDockRow(slots.dockActions(track)) }
    }
}

internal fun appleMusic13UsesWordTiming(line: LyricLine?): Boolean =
    line?.words?.any { word -> word.text.isNotBlank() && word.endMs > word.startMs } == true

/**
 * The inline line and the lyrics page share one word timeline. The deck used to build its own
 * by stretching the tokens across the whole line - the same mistake that made the highlight lag
 * the vocal, fixed once in [wordHighlightTimings] instead of twice.
 */
internal fun resolveOrSynthesizeLineWords(line: LyricLine): List<LyricWord> =
    wordHighlightTimings(line)

@Composable
private fun AppleMusic13InlineLyrics(
    line: LyricLine?,
    positionMs: Long,
    modifier: Modifier = Modifier,
    positionProvider: (() -> Long)? = null
) {
    val activeLine = line?.takeIf { it.text.isNotBlank() }
    // Reading the clock through a lambda keeps the per-frame update inside the word row: the
    // deck composable above it only recomposes when the line itself changes.
    val readPosition: () -> Long = positionProvider ?: { positionMs }
    AnimatedContent(
        targetState = activeLine,
        transitionSpec = {
            // Swiping up transition between lines:
            // Outgoing line slides up and fades out
            // Incoming line slides up from below and fades in
            (slideInVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                initialOffsetY = { fullHeight -> (fullHeight * 0.85f).toInt() }
            ) + fadeIn(animationSpec = tween(320)))
            .togetherWith(
                slideOutVertically(
                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                    targetOffsetY = { fullHeight -> -(fullHeight * 0.85f).toInt() }
                ) + fadeOut(animationSpec = tween(240))
            )
        },
        // One fixed height, clipped: the incoming line rises inside this box and cannot paint
        // over the seek bar beneath it, and a wrapped long line cannot push the bar down.
        modifier = modifier
            .fillMaxWidth()
            .height(AppleMusic13InlineLyricHeight)
            .clipToBounds(),
        label = "apple-music-inline-lyrics-swipe-up"
    ) { currentLine ->
        if (currentLine != null) {
            val words = remember(currentLine) { resolveOrSynthesizeLineWords(currentLine) }
            val hasKanji = remember(currentLine.text) { KanjiFurigana.containsKanji(currentLine.text) }
            Box(modifier = Modifier.fillMaxWidth()) {
                if (hasKanji) {
                    KaraokeFuriganaWordTimedText(
                        lineText = currentLine.text,
                        words = words,
                        positionProvider = readPosition,
                        isActive = true,
                        fontSize = AppleMusic13InlineLyricSize,
                        lineHeight = AppleMusic13InlineLyricLineHeight,
                        textAlign = TextAlign.Start,
                        inactiveColor = Color.White.copy(alpha = 0.45f),
                        completedColor = Color.White,
                        activeColor = Color.White,
                        pendingColor = Color.White.copy(alpha = 0.45f),
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = AppleMusic13SfProFallbackFont,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.28f),
                            offset = Offset(0f, 1f),
                            blurRadius = 6f
                        )
                    )
                } else {
                    KaraokeWordTimedText(
                        lineText = currentLine.text,
                        words = words,
                        positionProvider = readPosition,
                        isActive = true,
                        fontSize = AppleMusic13InlineLyricSize,
                        lineHeight = AppleMusic13InlineLyricLineHeight,
                        textAlign = TextAlign.Start,
                        inactiveColor = Color.White.copy(alpha = 0.45f),
                        completedColor = Color.White,
                        activeColor = Color.White,
                        pendingColor = Color.White.copy(alpha = 0.45f),
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = AppleMusic13SfProFallbackFont,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.28f),
                            offset = Offset(0f, 1f),
                            blurRadius = 6f
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun AppleMusicLandscapeDeck(
    track: Track, slots: PlayerDeckSlots, artworkSize: Dp, artwork: @Composable (Dp) -> Unit,
    metadata: @Composable () -> Unit, transport: @Composable () -> Unit,
    activeLyric: LyricLine? = null, lyricPositionMs: Long = 0L,
    lyricPositionProvider: (() -> Long)? = null
) {
    Box(Modifier.fillMaxSize().derbisSafeTopPadding().navigationBarsPadding().displayCutoutPadding()) {
        AppleMusicGrabber()
        Row(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.fillMaxHeight().aspectRatio(1f, matchHeightConstraintsFirst = true), contentAlignment = Alignment.Center) {
                artwork(artworkSize)
            }
            Spacer(Modifier.width(24.dp))
            Column(
                Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(Modifier.padding(horizontal = 4.dp)) { slots.header() }
                metadata()
                AppleMusic13InlineLyrics(
                    line = activeLyric,
                    positionMs = lyricPositionMs,
                    modifier = Modifier.padding(vertical = 4.dp),
                    positionProvider = lyricPositionProvider
                )
                slots.progress(PlayerProgressStyle.Classic)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { transport() }
                AppleMusicDockRow(slots.dockActions(track))
            }
        }
    }
}


@Composable
internal fun AppleMusicTransport(
    playing: Boolean, resolving: Boolean, shuffle: Boolean, repeat: RepeatMode,
    labels: PlayerControlLabels, onShuffle: () -> Unit, onPrevious: () -> Unit,
    onToggle: () -> Unit, onNext: () -> Unit, onRepeat: () -> Unit, modifier: Modifier = Modifier
) {
    Row(modifier.fillMaxWidth().height(80.dp), verticalAlignment = Alignment.CenterVertically) {
        AppleMusicModeToggle(Icons.Rounded.Shuffle, labels.shuffle, shuffle, null, onShuffle)
        val compactWidth = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 390
        val gap = if (compactWidth) AppleMusicDesign.playerTransportGap / 2 else AppleMusicDesign.playerTransportGap
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevious, modifier = Modifier.size(AppleMusicDesign.playerSkipIcon + AppleMusicDesign.playerControlPadding * 2)) {
                Icon(Icons.Rounded.FastRewind, labels.previous, tint = AppleMusicVibrant.primary, modifier = Modifier.size(AppleMusicDesign.playerSkipIcon))
            }
            Box(
                Modifier.size(AppleMusicDesign.playerPlayIcon + AppleMusicDesign.playerControlPadding * 2).clip(CircleShape).clickable(role = Role.Button, onClick = onToggle)
                    .semantics { contentDescription = if (playing) labels.pause else labels.play },
                contentAlignment = Alignment.Center
            ) {
                if (resolving) DerbisLoadingIndicator(color = AppleMusicVibrant.primary, modifier = Modifier.size(30.dp))
                else Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = AppleMusicVibrant.primary, modifier = Modifier.size(AppleMusicDesign.playerPlayIcon + 10.dp))
            }
            IconButton(onClick = onNext, modifier = Modifier.size(AppleMusicDesign.playerSkipIcon + AppleMusicDesign.playerControlPadding * 2)) {
                Icon(Icons.Rounded.FastForward, labels.next, tint = AppleMusicVibrant.primary, modifier = Modifier.size(AppleMusicDesign.playerSkipIcon))
            }
        }
        AppleMusicModeToggle(
            if (repeat == RepeatMode.One) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, labels.repeat, repeat != RepeatMode.Off,
            when (repeat) {
                RepeatMode.All -> androidx.compose.ui.res.stringResource(com.yasuda.derbis.R.string.notification_repeat_all)
                RepeatMode.One -> androidx.compose.ui.res.stringResource(com.yasuda.derbis.R.string.notification_repeat_one)
                else -> null
            },
            onRepeat
        )
    }
}

@Composable
private fun AppleMusicModeToggle(icon: ImageVector, label: String, active: Boolean, stateLabel: String?, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(RoundedCornerShape(AppleMusicDesign.cornerM))
            .toggleable(value = active, role = Role.Switch, onValueChange = { onClick() })
            .semantics {
                contentDescription = label
                if (stateLabel != null) stateDescription = stateLabel
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(34.dp).clip(RoundedCornerShape(AppleMusicDesign.cornerM))
                    .background(if (active) AppleMusicDesign.accent.copy(alpha = 0.16f) else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    null,
                    tint = if (active) AppleMusicDesign.accent else AppleMusicVibrant.secondary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.height(2.dp))
            if (active) {
                Box(Modifier.size(4.dp).clip(CircleShape).background(AppleMusicDesign.accent))
            } else {
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppleMusicSeekbar(
    positionMs: Long,
    bufferedMs: Long,
    durationMs: Long,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    /** Supplying the track lets the quality badge fall back to its manifest before playback resolves. */
    track: Track? = null,
    /**
     * Pre-resolved quality label. The badge deep inside this seekbar could end up reading an empty
     * spec and rendering a blank 19dp gap between the times; DerbisNowPlaying already resolves the
     * spec for the other decks, so it computes the label there and hands it down.
     */
    qualityLabel: String? = null
) {
    val crossfade by PlaybackService.crossfadeProgressFlow.collectAsStateWithLifecycle()
    var dragging by remember(durationMs) { mutableStateOf<Float?>(null) }
    val fraction = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val sliderState = rememberSliderState(value = dragging ?: fraction, trackRange = 0f..1f)
    val seekLabel = LocalDerbisStrings.current.gestureActionSeek
    val barHeight by animateDpAsState(if (dragging != null) 11.dp else 7.dp, label = "apple-seekbar-height")
    SideEffect { sliderState.value = dragging ?: fraction }

    val crossfadeAlpha by animateFloatAsState(
        targetValue = if (crossfade.active) 1f else 0f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "apple-crossfade-alpha"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "apple-crossfade-rgb")
    val hue by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        ),
        label = "apple-crossfade-hue"
    )

    val rgbBrush = remember(hue) {
        val c1 = Color.hsv(hue % 360f, 0.92f, 1f)
        val c2 = Color.hsv((hue + 72f) % 360f, 0.92f, 1f)
        val c3 = Color.hsv((hue + 144f) % 360f, 0.92f, 1f)
        val c4 = Color.hsv((hue + 216f) % 360f, 0.92f, 1f)
        val c5 = Color.hsv((hue + 288f) % 360f, 0.92f, 1f)
        Brush.horizontalGradient(listOf(c1, c2, c3, c4, c5))
    }

    Column(modifier.fillMaxWidth()) {
        Slider(
            state = sliderState, onValueChange = { dragging = it },
            onValueChangeFinished = { dragging?.let(onSeek); dragging = null },
            enabled = durationMs > 0L, modifier = Modifier.fillMaxWidth().heightIn(min = 36.dp).semantics { contentDescription = seekLabel },
            thumb = { Spacer(Modifier.size(1.dp)) },
            track = { state ->
                val shape = RoundedCornerShape(barHeight / 2)
                val activeFraction = state.value.coerceIn(0f, 1f)
                Box(Modifier.fillMaxWidth().height(barHeight)) {
                    val buffered = if (durationMs > 0L) (bufferedMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
                    // Inactive track with buffered background
                    Box(Modifier.fillMaxWidth().fillMaxHeight().clip(shape).background(AppleMusicVibrant.tertiary)) {
                        Box(Modifier.fillMaxWidth(buffered).fillMaxHeight().background(AppleMusicVibrant.quaternary))
                    }

                    // Active progress bar: RGB applied directly and only to the progress bar track itself
                    if (activeFraction > 0f) {
                        Box(
                            Modifier
                                .fillMaxWidth(activeFraction)
                                .fillMaxHeight()
                                .clip(shape)
                                .background(AppleMusicVibrant.primary)
                        )
                        // RGB progress overlay applied strictly within the progress bar bounds
                        if (crossfadeAlpha > 0.01f) {
                            Box(
                                Modifier
                                    .fillMaxWidth(activeFraction)
                                    .fillMaxHeight()
                                    .clip(shape)
                                    .graphicsLayer { alpha = crossfadeAlpha }
                                    .background(rgbBrush)
                            )
                        }
                    }
                }
            }
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
            val clockSlotWidth = (46f * fontScale).dp
            val timeStyle = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                fontFeatureSettings = "tnum"
            )
            val shown = dragging?.let { (durationMs * it).toLong() } ?: positionMs
            val timeColor = AppleMusicVibrant.primary
            Text(
                // TEMPORARY DIAGNOSTIC - reverted in the next commit.
                text = formatSeekbarMillis(shown) + " DBGSEEK",
                style = timeStyle,
                color = Color.Red,
                maxLines = 2,
                softWrap = false,
                modifier = Modifier.width(clockSlotWidth)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                AppleMusicAudioBadge(
                    isCrossfading = crossfade.active,
                    track = track,
                    labelOverride = qualityLabel
                )
            }
            Text(
                text = if (durationMs > 0L) "-" + formatSeekbarMillis((durationMs - shown).coerceAtLeast(0L)) else formatSeekbarMillis(0L),
                style = timeStyle,
                color = timeColor,
                textAlign = TextAlign.End,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.width(clockSlotWidth)
            )
        }
    }
}

/**
 * The stream-quality badge, falling back to the track's own resolved manifest.
 *
 * The badge used to read only the live player's spec, so the Apple Music 13 deck showed an empty
 * 19dp gap between the two times whenever playback had not published a stream yet - on a paused
 * or still-resolving track the slot was simply blank. The manifest the track already carries
 * knows the codec, bitrate and sample rate, so it is used until the player reports its own.
 */
@Composable
private fun AppleMusicAudioBadge(
    modifier: Modifier = Modifier,
    isCrossfading: Boolean = false,
    track: Track? = null,
    labelOverride: String? = null
) {
    val liveSpec by rememberPlayerAudioSpec()
    val fallbackSpec = remember(track) { trackAudioSpecFallback(track) }
    val spec = if (liveSpec.isEmpty) fallbackSpec else liveSpec
    val resolved = remember(spec) { appleMusicAudioBadgeLabel(spec) }
    val label = labelOverride?.takeIf { it.isNotBlank() } ?: resolved
    val pixel = DerbisIsPixel
    val badgeState = if (isCrossfading) CROSSFADING_BADGE_TOKEN else label
    Box(
        modifier = modifier
            .wrapContentWidth()
            .heightIn(min = 19.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = badgeState,
            transitionSpec = {
                fadeIn(animationSpec = tween(durationMillis = 260)) togetherWith
                    fadeOut(animationSpec = tween(durationMillis = 200))
            },
            contentAlignment = Alignment.Center,
            label = "apple-music-badge-crossfade-text"
        ) { currentState ->
            if (currentState == CROSSFADING_BADGE_TOKEN) {
                Text(
                    text = "Crossfading",
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        letterSpacing = 0.2.sp
                    ),
                    color = if (pixel) PixelPalette.text else AppleMusicVibrant.secondary
                )
            } else if (currentState.isNotEmpty()) {
                val badgeShape = if (pixel) RectangleShape else RoundedCornerShape(6.dp)
                val badgeBg = if (pixel) PixelPalette.panel else Color.White.copy(alpha = 0.08f)
                // Secondary (45% white) all but vanished over light artwork; the badge is now legible
                // on any cover while still reading as secondary to the times beside it.
                val badgeFg = if (pixel) PixelPalette.text else Color.White.copy(alpha = 0.82f)
                val openPipeline = LocalOpenAudioPipeline.current
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    modifier = Modifier
                        .wrapContentWidth()
                        .clip(badgeShape)
                        .background(badgeBg)
                        .then(
                            if (pixel) Modifier.border(1.dp, PixelPalette.outline, RectangleShape)
                            else Modifier
                        )
                        .then(
                            if (openPipeline != null) Modifier.clickable(role = Role.Button, onClick = openPipeline)
                            else Modifier
                        )
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    val badgeIconRes = audioQualityBadgeDrawableRes(currentState)
                    if (badgeIconRes != null) {
                        AudioQualityVectorBadgeIcon(
                            drawableRes = badgeIconRes,
                            tint = badgeFg,
                            height = 11.dp
                        )
                    } else {
                        SoundWaveIcon(
                            tint = badgeFg,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        currentState,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium, fontSize = 11.sp),
                        color = badgeFg
                    )
                }
            } else {
                // TEMPORARY DIAGNOSTIC - reverted in the next commit.
                Text(
                    "DBG ov=[" + (labelOverride ?: "null") + "] rs=[" + resolved +
                        "] liveEmpty=" + liveSpec.isEmpty + " fbEmpty=" + fallbackSpec.isEmpty,
                    fontSize = 8.sp,
                    maxLines = 2,
                    color = Color.Red
                )
            }
        }
    }
}

private const val CROSSFADING_BADGE_TOKEN = "__crossfading__"

@Composable
internal fun SoundWaveIcon(
    modifier: Modifier = Modifier,
    tint: Color = AppleMusicVibrant.secondary
) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val strokeW = size.width * (1.6f / 24f)
        val bars = listOf(
            0.175f to (0.425f to 0.575f),
            0.283f to (0.377f to 0.623f),
            0.392f to (0.302f to 0.698f),
            0.500f to (0.200f to 0.800f),
            0.608f to (0.302f to 0.698f),
            0.717f to (0.377f to 0.623f),
            0.825f to (0.425f to 0.575f)
        )
        for ((xf, yPair) in bars) {
            drawLine(
                color = tint,
                start = Offset(xf * size.width, yPair.first * size.height),
                end = Offset(xf * size.width, yPair.second * size.height),
                strokeWidth = strokeW,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        }
    }
}

/**
 * The single label the Apple Music skin puts on the now-playing badge.
 *
 * It reads the same [PlayerAudioSpec.quality] the other skins badge, so both agree: a lossless
 * source reads Lossless, a hi-res one or a 320 kbps upgrade reads Hi-Fi, and only the lossy
 * streams below that name their codec with the bitrate that backs it up.
 */
internal fun appleMusicAudioBadgeLabel(spec: PlayerAudioSpec): String =
    playerAudioBadgeLabel(spec)

@Composable
private fun AppleMusicDockRow(actions: List<PlayerDockAction>) {
    if (actions.isEmpty()) return
    Row(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        actions.forEach { action ->
            Box(
                Modifier.size(AppleMusicDesign.playerActionIcon + AppleMusicDesign.playerActionPadding * 2)
                    .clip(RoundedCornerShape(AppleMusicDesign.cornerM))
                    .clickable(enabled = action.enabled, role = Role.Button, onClick = action.onClick)
                    .semantics {
                        contentDescription = action.label
                        action.stateDescription?.let { stateDescription = it }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.size(AppleMusicDesign.playerActionIcon + 8.dp).clip(RoundedCornerShape(AppleMusicDesign.cornerM))
                        .background(if (action.active) AppleMusicVibrant.primary else Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    if (action.busy) DerbisLoadingIndicator(color = AppleMusicVibrant.secondary, modifier = Modifier.size(20.dp))
                    else Icon(
                        action.icon, null,
                        tint = if (action.active) Color.Black.copy(alpha = 0.78f) else if (action.enabled) AppleMusicVibrant.secondary else AppleMusicVibrant.tertiary,
                        modifier = Modifier.size(AppleMusicDesign.playerActionIcon - 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun AppleMusicPlayerMenu(actions: List<PlayerSheetAction>, onPerform: (PlayerSheetAction) -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(AppleMusicDesign.cornerXl)).background(AppleMusicVibrant.quaternary)
    ) {
        actions.forEachIndexed { index, action ->
            key(action.key) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .clickable(enabled = action.enabled && !action.busy, role = Role.Button) { onPerform(action) }
                        .semantics {
                            contentDescription = listOfNotNull(action.label, action.value).joinToString(", ")
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            action.label, style = MaterialTheme.typography.bodyLarge,
                            color = if (action.enabled) AppleMusicVibrant.primary else AppleMusicVibrant.tertiary,
                            maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        action.value?.let { value ->
                            Text(value, style = MaterialTheme.typography.bodySmall, color = AppleMusicVibrant.secondary, maxLines = 1)
                        }
                    }
                    if (action.busy) DerbisLoadingIndicator(color = AppleMusicVibrant.secondary, modifier = Modifier.size(20.dp))
                    else Icon(
                        action.icon, null,
                        tint = if (action.active) AppleMusicDesign.accent else AppleMusicVibrant.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (index < actions.lastIndex) {
                    HorizontalDivider(Modifier.padding(start = 16.dp), thickness = 0.5.dp, color = AppleMusicVibrant.tertiary)
                }
            }
        }
    }
}

@Composable
internal fun AppleMusicNewUiPlayerScene(
    track: Track,
    state: com.yasuda.derbis.viewmodel.DerbisUiState,
    viewModel: com.yasuda.derbis.viewmodel.PlayerViewModel,
    slots: PlayerDeckSlots,
    primaryAccent: Color,
    secondaryAccent: Color,
    canvas: AppleMusicCanvas?,
    activeLyric: LyricLine?,
    lyricPositionMs: Long,
    lyricPositionProvider: (() -> Long)?,
    deviceLabel: String?,
    onCollapse: () -> Unit,
    onMore: () -> Unit,
    onOpenOutput: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalDerbisStrings.current
    val holdHaptic = LocalHapticFeedback.current
    val animated = state.animationsEnabled
    val isFavorite = track.id in state.favoriteIds
    val fieldTop by animateColorAsState(
        targetValue = AppleMusicDesign.playerField(primaryAccent),
        animationSpec = tween(if (animated) 480 else 0),
        label = "am-new-bg-top"
    )
    val fieldBottom by animateColorAsState(
        targetValue = AppleMusicDesign.playerFieldDeep(secondaryAccent),
        animationSpec = tween(if (animated) 480 else 0),
        label = "am-new-bg-bottom"
    )
    var lensCenter by remember { mutableStateOf<Offset?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(fieldBottom, fieldTop),
                    start = Offset(0f, Float.POSITIVE_INFINITY),
                    end = Offset(Float.POSITIVE_INFINITY, 0f)
                )
            )
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.14f),
                        0.45f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.42f)
                    )
                )
        )

        val inset = if (maxWidth < 390.dp) 22.dp else 28.dp
        val artSide = minOf(maxWidth - inset * 2, maxHeight * 0.40f).coerceAtLeast(210.dp)
        val crossfade by PlaybackService.crossfadeProgressFlow.collectAsStateWithLifecycle()
        val crossfadeDual = animated && !state.interfaceSettings.liteMode && crossfade.supportsDualCoverVisual()
        val artScale by animateFloatAsState(
            targetValue = if (state.isPlaying) 1f else 0.86f,
            animationSpec = if (animated) spring(dampingRatio = 0.76f, stiffness = 360f) else spring(stiffness = 100_000f),
            label = "am-flat-art-scale"
        )
        val artShadow by animateDpAsState(
            targetValue = if (state.isPlaying) 24.dp else 10.dp,
            animationSpec = if (animated) spring(dampingRatio = 0.80f, stiffness = 360f) else spring(stiffness = 100_000f),
            label = "am-flat-art-shadow"
        )
        val resolvedDeviceLabel = deviceLabel?.takeIf { it.isNotBlank() }
            ?: rememberAppleMusicActiveOutputLabel(strings.phoneSpeaker)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .pointerInput(track.id) {
                    var draggedY = 0f
                    detectVerticalDragGestures(
                        onDragStart = { draggedY = 0f },
                        onVerticalDrag = { _, dragAmount -> draggedY += dragAmount },
                        onDragEnd = {
                            if (draggedY < -72.dp.toPx()) {
                                holdHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.openLyrics()
                            }
                            draggedY = 0f
                        },
                        onDragCancel = { draggedY = 0f }
                    )
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = 6.dp)
                    .artworkHoldLens(
                        onCenter = { lensCenter = it },
                        onReveal = { holdHaptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (crossfadeDual) {
                    CrossfadeDualCoverStage(
                        crossfade = crossfade,
                        cornerRadius = 0.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    MotionArtworkLayer(
                        artwork = canvas?.artwork,
                        enabled = canvas?.enabled == true,
                        cornerRadius = 0.dp,
                        presentation = MotionArtworkPresentation.Card,
                        quality = canvas?.quality ?: DerbisCanvasQuality.Auto,
                        staticArtworkMotionEnabled = false,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        SeamlessArtworkImage(
                            url = preferredPlayerArtworkUrl(track),
                            modifier = Modifier.fillMaxSize(),
                            contentDescription = track.title,
                            fallback = { InstantArtworkPlaceholder(modifier = Modifier.fillMaxSize()) }
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.42f),
                                1f to Color.Transparent
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.55f to primaryAccent.copy(alpha = 0.48f),
                                1f to primaryAccent.copy(alpha = 0.94f)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .derbisSafeTopPadding()
                        .fillMaxWidth()
                        .clickable(role = Role.Button, onClickLabel = strings.collapsePlayer, onClick = onCollapse)
                        .padding(top = 8.dp, bottom = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .width(42.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.55f))
                    )
                }
                slots.gestures(track, Modifier.matchParentSize())
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = inset),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = Color.White,
                        fontSize = 20.sp,
                        lineHeight = 25.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .derbisMarquee(enabled = animated, repeatDelayMillis = 2600)
                    )
                    Text(
                        text = track.artist,
                        color = Color.White.copy(alpha = 0.70f),
                        fontSize = 16.sp,
                        lineHeight = 21.sp,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClickLabel = strings.favoritesPlain) {
                            viewModel.toggleFavorite(track)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = strings.favoritesPlain,
                        tint = if (isFavorite) AppleMusicDesign.accent else Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(25.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .clickable(role = Role.Button, onClickLabel = strings.more, onClick = onMore),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = strings.more,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Box(Modifier.fillMaxWidth()) {
                slots.progress(PlayerProgressStyle.Classic)
            }

            Spacer(Modifier.height(14.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(42.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = viewModel::previous, modifier = Modifier.size(56.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.FastRewind,
                            contentDescription = strings.previous,
                            tint = Color.White,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                    IconButton(onClick = viewModel::togglePlay, modifier = Modifier.size(66.dp)) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (state.isPlaying) strings.pause else strings.play,
                            tint = Color.White,
                            modifier = Modifier.size(54.dp)
                        )
                    }
                    IconButton(onClick = viewModel::next, modifier = Modifier.size(56.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.FastForward,
                            contentDescription = strings.next,
                            tint = Color.White,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            PlayerOutputVolume(
                contentColor = Color.White,
                mutedColor = Color.White.copy(alpha = 0.62f),
                activeColor = Color.White,
                trackColor = Color.White.copy(alpha = 0.24f),
                condensed = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (state.showLyrics) Color.White.copy(alpha = 0.22f) else Color.Transparent)
                        .clickable(role = Role.Button, onClick = viewModel::openLyrics)
                        .semantics { contentDescription = strings.lyrics },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FormatQuote,
                        contentDescription = null,
                        tint = if (state.showLyrics) Color.White else Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(23.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable(role = Role.Button, onClick = onOpenOutput)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .semantics { contentDescription = resolvedDeviceLabel },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Devices,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = resolvedDeviceLabel,
                        color = Color.White.copy(alpha = 0.86f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 150.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (state.showQueue) Color.White.copy(alpha = 0.22f) else Color.Transparent)
                        .clickable(role = Role.Button, onClick = viewModel::openQueue)
                        .semantics { contentDescription = strings.queue },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = if (state.showQueue) Color.White else Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            }
        }

        ArtworkLyricLensOverlay(
            center = lensCenter,
            lines = state.lyrics,
            positionProvider = lyricPositionProvider,
            fallbackPositionMs = lyricPositionMs,
            accent = AppleMusicDesign.accent,
            modifier = Modifier.fillMaxSize()
        )
    }
}
