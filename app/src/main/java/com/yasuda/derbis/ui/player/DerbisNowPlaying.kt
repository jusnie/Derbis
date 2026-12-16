package com.yasuda.derbis.ui.player

import com.yasuda.derbis.ui.theme.*
import com.yasuda.derbis.ui.PlayerAccentPair
import com.yasuda.derbis.ui.theme.PixelPalette
import com.yasuda.derbis.ui.theme.DerbisIsPixel
import com.yasuda.derbis.domain.LyricsEngine
import com.yasuda.derbis.ui.lyrics.lyricsOffsetPosition
import com.yasuda.derbis.ui.lyrics.rememberLyricsAudioOutputRoute
import com.yasuda.derbis.ui.lyrics.rememberLyricsPlaybackClock
import com.yasuda.derbis.ui.sharing.TrackStoryShareSheet

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import com.yasuda.derbis.ui.derbisSafeTopPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Subject
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Interests
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.key
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel as composeViewModel
import com.yasuda.derbis.data.ArtworkPalette
import com.yasuda.derbis.data.ArtworkPaletteCache
import com.yasuda.derbis.data.PlaybackSourceIdentity
import com.yasuda.derbis.data.youtubeWatchUrl
import com.yasuda.derbis.domain.ArtistHit
import com.yasuda.derbis.domain.PlayerVisualMode
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.feature.cast.CastRouteButton
import com.yasuda.derbis.feature.radio.isLiveRadio
import com.yasuda.derbis.feature.radio.LiveRadioViewModel
import com.yasuda.derbis.feature.radio.RadioStation
import com.yasuda.derbis.ui.DerbisLayoutMode
import com.yasuda.derbis.ui.DerbisPlayerPane
import com.yasuda.derbis.ui.MotionBackdropPalette
import com.yasuda.derbis.ui.artwork.ArtworkPreviewOverlay
import com.yasuda.derbis.ui.artwork.livingArtworkColors
import com.yasuda.derbis.ui.artwork.rememberArtworkPalette
import com.yasuda.derbis.ui.GlassLensTier
import com.yasuda.derbis.ui.LocalDerbisGlassTier
import com.yasuda.derbis.ui.components.LocalDerbisPlayerBackdrop
import com.yasuda.derbis.ui.components.ModernListenTogetherVector
import com.yasuda.derbis.ui.components.PlayerControlLabels
import com.yasuda.derbis.ui.components.PlayerGlassIconButton
import com.yasuda.derbis.ui.components.PlayerIcon
import com.yasuda.derbis.ui.components.backdrop.backdrops.layerBackdrop
import com.yasuda.derbis.ui.components.rememberDerbisAppBackdrop
import com.yasuda.derbis.ui.harmonizePlayerAccents
import com.yasuda.derbis.ui.i18n.DerbisLiveRadioCatalog
import com.yasuda.derbis.ui.i18n.DerbisStrings
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.i18n.systemPlayerCopy
import com.yasuda.derbis.ui.i18n.technicalAudioInfoCopy
import com.yasuda.derbis.ui.i18n.trackCreditsCopy
import com.yasuda.derbis.ui.isDerbisCompactLandscape
import com.yasuda.derbis.ui.derbisCompactLandscapeVideoPaneWeight
import com.yasuda.derbis.ui.derbisContentMaxWidthDp
import com.yasuda.derbis.ui.derbisFoldAwareGutterDp
import com.yasuda.derbis.ui.derbisPlayerArtworkMaxWidthDp
import com.yasuda.derbis.ui.playerAmbienceOf
import com.yasuda.derbis.ui.rememberPlayerFixedAccents
import com.yasuda.derbis.ui.preferredPlayerArtworkUrl
import com.yasuda.derbis.ui.resolveDerbisLayoutMode
import com.yasuda.derbis.ui.resolveNowPlayingPane
import com.yasuda.derbis.ui.theme.DerbisCyan
import com.yasuda.derbis.ui.theme.DerbisHapticAction
import com.yasuda.derbis.ui.theme.DerbisPlayerDesign
import com.yasuda.derbis.ui.theme.DerbisPlayerShapes
import com.yasuda.derbis.ui.theme.DerbisSegment
import com.yasuda.derbis.ui.theme.DerbisViolet
import com.yasuda.derbis.ui.theme.LocalDerbisHaptics
import com.yasuda.derbis.ui.theme.LocalDerbisVisualCapabilities
import com.yasuda.derbis.viewmodel.DerbisUiState
import com.yasuda.derbis.viewmodel.PlayerViewModel
import android.os.SystemClock
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableLongStateOf
import kotlin.math.roundToInt

private const val CreditsPrefetchDelayMs = 1_200L
private const val CreditsCaptionRevealMs = 360
private val MinimumFittedPlayerHeight = 600.dp
private val ScrollingArtworkMax = 260.dp
private val HeaderSideReserve = 108.dp
private val HeaderButtonMinimumWidth = 40.dp
private val HeaderCenterMinimumWidth = 112.dp
private const val DefaultBackdropFocus = 0.34f
// UI identity only: stream provenance remains available in technical diagnostics.
internal const val PlayerMetadataSourceLabel = "DERBIS MUSIC METADATA"

/** Adds the active video resolution only when the player has a concrete selected quality. */
internal fun playerMetadataSourceLabel(activeQualityLabel: String?): String {
    val quality = activeQualityLabel?.trim().orEmpty()
    // The compact source line uses only the resolution number: “360p” becomes “360”.
    val resolution = quality.substringBefore('p').trim()
    return if (resolution.isBlank()) PlayerMetadataSourceLabel else "$PlayerMetadataSourceLabel • $resolution"
}

@Composable
fun DerbisNowPlaying(
    viewModel: PlayerViewModel,
    state: DerbisUiState,
    morphAnchors: PlayerMorphAnchors,
    morphActive: () -> Boolean,
    collapseActions: PlayerCollapseActions,
    modifier: Modifier = Modifier,
    motionSuspended: Boolean = false,
    videoSurfaceContent: (@Composable (Track, Modifier) -> Unit)? = null,
    gestureLayerContent: (@Composable (Track, PlayerGestureConfig, PlayerGestureMediaActions, PlayerGestureUiActions, androidx.compose.runtime.MutableState<PlayerVideoTransform>?, Modifier) -> Unit)? = null,
    engagementContent: (@Composable (Track) -> Unit)? = null,
    similarSongsContent: (@Composable (Track) -> Unit)? = null,
    errorContent: (@Composable () -> Unit)? = null,
    playlistDialogContent: (@Composable () -> Unit)? = null,
    onOpenPlaylistDialog: ((Track) -> Unit)? = null
) {
    val sharedMusicSkin = DerbisIsLiquidGlass || DerbisIsAppleMusic
    val selectedVisualMode = resolvePlayerVisualMode(
        mode = state.interfaceSettings.playerVisualMode,
        pixel = DerbisIsPixel,
        sharedMusicSkin = sharedMusicSkin,
        prism = DerbisIsPrism,
        tidal = DerbisIsTidal
    )
    val appleMusic13 = sharedMusicSkin ||
        (!DerbisSkinManagesLayout && selectedVisualMode.usesAppleMusicPlayerStyle())
    AppleMusicPlayerStyleScope(appleMusic13) {
        DerbisNowPlayingContent(
            viewModel, state, morphAnchors, morphActive, collapseActions, modifier, motionSuspended,
            videoSurfaceContent, gestureLayerContent, engagementContent,
            similarSongsContent, errorContent, playlistDialogContent, onOpenPlaylistDialog, selectedVisualMode, appleMusic13
        )
    }
}

@Composable
private fun DerbisNowPlayingContent(
    viewModel: PlayerViewModel,
    state: DerbisUiState,
    morphAnchors: PlayerMorphAnchors,
    morphActive: () -> Boolean,
    collapseActions: PlayerCollapseActions,
    modifier: Modifier,
    motionSuspended: Boolean,
    videoSurfaceContent: (@Composable (Track, Modifier) -> Unit)?,
    gestureLayerContent: (@Composable (Track, PlayerGestureConfig, PlayerGestureMediaActions, PlayerGestureUiActions, androidx.compose.runtime.MutableState<PlayerVideoTransform>?, Modifier) -> Unit)?,
    engagementContent: (@Composable (Track) -> Unit)?,
    similarSongsContent: (@Composable (Track) -> Unit)?,
    errorContent: (@Composable () -> Unit)?,
    playlistDialogContent: (@Composable () -> Unit)?,
    onOpenPlaylistDialog: ((Track) -> Unit)?,
    selectedVisualMode: PlayerVisualMode,
    appleMusicDeck: Boolean
) {
    val strings = LocalDerbisStrings.current
    val track = state.currentTrack
    val liveRadio = track?.isLiveRadio() == true
    val liveRadioStrings = DerbisLiveRadioCatalog.forCode(strings.code)
    val playerContext = LocalContext.current
    val playerActivity = playerContext as? Activity
    val audioManager = remember(playerContext) { playerContext.getSystemService(AudioManager::class.java) }
    val hapticFeedback = LocalDerbisHaptics.current
    val density = LocalDensity.current
    val rightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl
    val artworkUrl = track?.let(::preferredPlayerArtworkUrl).orEmpty()
    val pixel = DerbisIsPixel
    val appleMusicPalette = LocalAppleMusicPlayerPalette.current
    val appleMusicPlayer = appleMusicDeck
    val visualMode = selectedVisualMode
    val animated = state.animationsEnabled
    val lyricsAudioRoute = rememberLyricsAudioOutputRoute()
    val lyricsEffectiveOffsetMs = remember(track?.id, lyricsAudioRoute, state.lyricsLatencyProfiles) {
        state.lyricsLatencyProfiles.effectiveOffsetMs(track?.id, lyricsAudioRoute?.stableKey, lyricsAudioRoute?.bluetooth == true)
    }
    // Keeps the compact Apple Music 13 lyric highlight smooth between player progress updates with latency calibration.
    val appleMusicLyricsClock = rememberLyricsPlaybackClock(
        trackKey = track?.id.orEmpty(),
        reportedPositionMs = lyricsOffsetPosition(state.positionMs, lyricsEffectiveOffsetMs),
        isPlaying = state.lyricsClockPlaying,
        speed = state.playbackSpeed,
        smoothingEnabled = animated && (appleMusicDeck || DerbisIsSpotify) && (state.activeLyric != null || state.lyricsSynced)
    )
    val lyricsEngine = remember { LyricsEngine() }

    val fallbackPalette = remember(track?.accentStart, track?.accentEnd) {
        ArtworkPalette(track?.accentStart ?: DerbisCyan.toArgb(), track?.accentEnd ?: DerbisViolet.toArgb())
    }
    val paletteKey = remember(track?.id, track?.thumbnailUrl, track?.largeThumbnailUrl) {
        if (track != null) {
            ArtworkPaletteCache.key(
                trackId = track.id,
                thumbnailUrl = track.thumbnailUrl,
                largeThumbnailUrl = track.largeThumbnailUrl
            )
        } else ""
    }
    val paletteArtworkUrl = track?.let { current ->
        artworkUrl.ifBlank { current.largeThumbnailUrl.ifBlank { current.thumbnailUrl } }
    }.orEmpty()
    // TIDAL is artwork-toned even though it shares Prism's component family.
    val fixedAccents = if (DerbisIsTidal) null else if (appleMusicPalette != null) {
        PlayerAccentPair(appleMusicPalette.cyan, appleMusicPalette.violet)
    } else if (DerbisIsPrism) PlayerAccentPair(DerbisCyan, DerbisViolet) else rememberPlayerFixedAccents(state.interfaceSettings)
    val activePalette by rememberArtworkPalette(
        paletteKey = if (fixedAccents == null) paletteKey else "",
        artworkUrl = paletteArtworkUrl,
        fallback = fallbackPalette
    )
    // Animated artwork and Canvas only need the user toggle. The Spotify canvas provider simply
    // returns nothing when it has no match, so a Spotify session is not a requirement here.
    val motionArtworkAllowed = state.interfaceSettings.motionArtworkEnabled
    // Lite Mode stops expensive Canvas decoding and animated artwork before it reaches the player.
    val motionEnabled = animated && !state.interfaceSettings.liteMode && !state.isVideoMode && !motionSuspended && motionArtworkAllowed
    var canvasBackdropPalette by remember(track?.id, state.isVideoMode) {
        mutableStateOf<MotionBackdropPalette?>(null)
    }
    val rawPrimaryTarget = Color(activePalette.start)
    val rawSecondaryTarget = Color(activePalette.end)
    val artworkTargets = remember(rawPrimaryTarget, rawSecondaryTarget) {
        harmonizePlayerAccents(rawPrimaryTarget, rawSecondaryTarget)
    }
    val harmonizedTargets = fixedAccents ?: artworkTargets
    val primaryTarget = harmonizedTargets.primary
    val secondaryTarget = harmonizedTargets.secondary
    val primary by animateColorAsState(
        targetValue = primaryTarget,
        animationSpec = DerbisPlayerDesign.motion(animated, DerbisPlayerDesign.paletteTween()),
        label = "player-primary-color"
    )
    val secondary by animateColorAsState(
        targetValue = secondaryTarget,
        animationSpec = DerbisPlayerDesign.motion(animated, DerbisPlayerDesign.paletteTween()),
        label = "player-secondary-color"
    )
    // Pure black is the OLED switch, not a background style: the deck keeps its artwork backdrop
    // and only the control surfaces go black.
    val amoled = state.interfaceSettings.pureBlack && !pixel
    val surfaces = if (appleMusicPalette != null) prismPlayerSurfaces(appleMusicPalette) else if (DerbisIsPrism) prismPlayerSurfaces(DerbisActivePalette) else remember(primaryTarget, amoled, pixel) { playerSurfaceTokens(primaryTarget, amoled, pixel) }
    val heroTone by animateColorAsState(
        targetValue = surfaces.hero,
        animationSpec = DerbisPlayerDesign.motion(animated, DerbisPlayerDesign.paletteTween()),
        label = "player-hero-tone"
    )
    val livingArtwork = remember(primaryTarget, secondaryTarget) {
        livingArtworkColors(primaryTarget, secondaryTarget)
    }
    val playerControlLabels = remember(strings) {
        PlayerControlLabels(
            shuffle = strings.shuffle,
            previous = strings.previous,
            play = strings.play,
            pause = strings.pause,
            next = strings.next,
            repeat = strings.repeat
        )
    }
    var showActions by remember { mutableStateOf(false) }
    var showTrackStoryShare by remember(track?.id) { mutableStateOf(false) }
    var showTechnicalAudioInfo by remember(track?.id) { mutableStateOf(false) }
    var showTrackCredits by remember(track?.id) { mutableStateOf(false) }
    var creditWriters by remember { mutableStateOf<Pair<String, List<String>>?>(null) }
    LaunchedEffect(track?.id, track?.composer, liveRadio) {
        val current = track
        if (current == null || liveRadio) return@LaunchedEffect
        delay(CreditsPrefetchDelayMs)
        val writers = viewModel.trackCredits(current, false).writers
        creditWriters = current.id to writers
    }
    var showAudioRouteCenter by rememberSaveable { mutableStateOf(false) }
    var showDeck by rememberSaveable { mutableStateOf(false) }
    var downloadRemovalTrackId by rememberSaveable { mutableStateOf<String?>(null) }
    var showArtistPicker by remember(track?.id) { mutableStateOf(false) }
    var openArtistPickerAfterActions by remember(track?.id) { mutableStateOf(false) }
    var playerArtistHits by remember(track?.id, track?.artist, track?.artistBrowseIds) {
        mutableStateOf(emptyList<ArtistHit>())
    }
    LaunchedEffect(track?.id, track?.artist, track?.artistBrowseIds) {
        val activeTrack = track
        playerArtistHits = emptyList()
        if (activeTrack == null || activeTrack.isLiveRadio()) {
            showArtistPicker = false
            return@LaunchedEffect
        }
        playerArtistHits = viewModel.playerArtistHits(activeTrack, resolveArtwork = false)
        playerArtistHits = viewModel.playerArtistHits(activeTrack, resolveArtwork = true)
        if (playerArtistHits.size < 2) showArtistPicker = false
    }
    LaunchedEffect(state.isVideoMode, track == null) {
        if (state.isVideoMode || track == null) {
            showDeck = false
            showAudioRouteCenter = false
        }
    }
    var mediaSeekFeedbackMs by remember(track?.id) { mutableStateOf(0L) }
    var mediaSeekFeedbackEvent by remember(track?.id) { mutableIntStateOf(0) }
    var gestureFeedback by remember(track?.id) { mutableStateOf("") }
    var gestureFeedbackEvent by remember(track?.id) { mutableIntStateOf(0) }
    val swipe = rememberPlayerSwipeMotion(animated)
    val swipeOffset: () -> Float = { swipe.offsetFor(track?.id) }
    val stepDirection = rememberTrackStepDirection(
        trackId = track?.id,
        queue = state.queue,
        queueIndex = state.queueCurrentIndex
    )
    val lyricsFlip = rememberPlayerLyricsFlipState()
    val lyricsFlipDepth = LocalDerbisVisualCapabilities.current.depthTransitions
    val latestMorphActive by rememberUpdatedState(morphActive)

    LaunchedEffect(mediaSeekFeedbackEvent) {
        if (mediaSeekFeedbackEvent > 0) {
            delay(650L)
            mediaSeekFeedbackMs = 0L
        }
    }
    LaunchedEffect(gestureFeedbackEvent) {
        if (gestureFeedbackEvent > 0) {
            delay(700L)
            gestureFeedback = ""
        }
    }

    // Pausing must never shrink or drop the album artwork. Playback state changes only the
    // transport glyph and animated media layers; the player artwork retains its full geometry.
    val artRestScale = 1f
    val artRestOffset = 0.dp
    SideEffect {
        morphAnchors.updateFullRest(artRestScale, with(density) { artRestOffset.toPx() })
    }
    val artScale by animateFloatAsState(
        targetValue = artRestScale,
        animationSpec = DerbisPlayerDesign.motion(animated, DerbisPlayerDesign.expressiveSpring()),
        label = "artwork-scale"
    )
    val artOffset by animateDpAsState(
        targetValue = artRestOffset,
        animationSpec = DerbisPlayerDesign.motion(animated, DerbisPlayerDesign.expressiveSpring()),
        label = "artwork-offset"
    )

    val stageBackdrop = rememberDerbisAppBackdrop(
        enabled = appleMusicDeck && LocalDerbisGlassTier.current != GlassLensTier.Efficient,
        background = Color.Black
    )

    CompositionLocalProvider(LocalDerbisPlayerBackdrop provides stageBackdrop) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            // Pixel's ground is blush paper, not black. Every other skin wants the near-black
            // stage, which is why this was a literal; but a literal is exactly what a skin
            // cannot reach, so under Pixel the stage was the one screen still painted black.
            .background(if (pixel) PixelPalette.black else Color.Black)
    ) {
        val layoutMode = resolveDerbisLayoutMode(maxWidth.value, maxHeight.value)
        val compactLandscape = isDerbisCompactLandscape(maxWidth.value, maxHeight.value)
        val playerPane = resolveNowPlayingPane(maxWidth.value, maxHeight.value, state.isVideoMode)
        val appleMusicCanvas = AppleMusicCanvas(state.motionArtwork, motionEnabled && !lyricsFlip.lyricsSettled, state.interfaceSettings.canvasQuality, livingArtwork)
        val appleMusicImmersive = appleMusicPlayer && appleMusicCanvasImmersive(appleMusicCanvas, maxWidth, maxHeight, state.isVideoMode)
        val showTopArtistCluster = playerArtistHits.size > 1 &&
            !DerbisIsAppleMusic &&
            !appleMusicImmersive &&
            !liveRadio &&
            !state.isVideoMode &&
            playerPane != DerbisPlayerPane.SideBySide
        val deckLayout = when {
            DerbisSkinManagesLayout && !pixel && !appleMusicDeck && !DerbisIsTidal -> PlayerDeckLayout.Derbis
            else -> resolvePlayerDeckLayout(
                mode = visualMode,
                isVideoMode = state.isVideoMode,
                isLiveRadio = liveRadio,
                pane = playerPane,
                hasTrack = track != null
            )
        }
        val deckMode = if (liveRadio) PlayerVisualMode.Artwork else resolvePlayerDeckVisualMode(visualMode, deckLayout)
        val deckOwnsStageGestures = !(DerbisIsSpotify && !state.isVideoMode && !liveRadio) &&
            deckLayout != PlayerDeckLayout.Derbis
        // The immersive portrait stage (Derbis layout, stacked pane, ordinary tracks) runs the
        // sharp cover edge-to-edge behind the controls, so there is no square hero for the
        // lyrics face to flip — suppress the flip there; lyrics stay one tap away as usual.
        // Video-mode tracks with no playable video surface fall back to the same artwork card;
        // they get the immersive stage too. A real visible video keeps its own 16:9 stage.
        // The Apple Music 13 layout joins it: the Apple Music style skin and the forced
        // Apple Music 13 mode both render this stage — the approved player-UI target
        // (preview/music-app-native) — instead of the old reference portrait deck.
        val videoSurfaceVisible = state.isVideoMode && track?.videoUrl?.isNotBlank() == true && videoSurfaceContent != null
        val immersiveArtworkDeck = track != null && !liveRadio && !videoSurfaceVisible &&
            artworkUrl.isNotBlank() &&
            (deckLayout == PlayerDeckLayout.Derbis || deckLayout == PlayerDeckLayout.AppleMusic13) &&
            playerPane != DerbisPlayerPane.SideBySide
        // The artwork-melt stage records its own backdrop too — the same rule Liquid Glass
        // uses above. The sharp cover and its drifting palette are what the press-and-hold
        // droplet magnifies (the reference's pre-rendered uBg), not the page behind the
        // player. Creation is free until something samples the layer; it is only recorded
        // when the melt branch attaches it below, and the Efficient glass tier skips it.
        val meltBackdrop = rememberDerbisAppBackdrop(
            enabled = immersiveArtworkDeck && LocalDerbisGlassTier.current != GlassLensTier.Efficient,
            background = Color.Black
        )
        val lyricsFlipAvailable = !DerbisIsSpotify && track != null && !liveRadio && !state.isVideoMode && !immersiveArtworkDeck && deckLayout.showsLyricsFace()
        LaunchedEffect(lyricsFlipAvailable) {
            snapshotFlow { latestMorphActive() }.collect { active ->
                if (!lyricsFlipAvailable || active) lyricsFlip.snapTo(PlayerLyricsFace.Player)
            }
        }
        val lyricsFlipSwipeModifier = Modifier.playerLyricsFlipDrag(
            state = lyricsFlip,
            enabled = lyricsFlipAvailable,
            rightToLeft = rightToLeft,
            depth = lyricsFlipDepth
        )
        SideEffect {
            morphAnchors.updateLanding(
                when (deckLayout) {
                    PlayerDeckLayout.Flow -> if (pixel) PlayerMorphLanding.Rounded else if (state.isPlaying) PlayerMorphLanding.FlowPlaying else PlayerMorphLanding.FlowPaused
                    else -> PlayerMorphLanding.Rounded
                }
            )
        }
        val motionBackdropVisible = !liveRadio
        LaunchedEffect(
            motionEnabled,
            motionBackdropVisible,
            state.motionArtwork?.identityKey
        ) {
            val activeIdentity = state.motionArtwork?.identityKey
            if (
                !canvasBackdropPaletteMatches(
                    palette = canvasBackdropPalette,
                    motionEnabled = motionEnabled,
                    motionBackdropVisible = motionBackdropVisible,
                    activeIdentity = activeIdentity
                )
            ) {
                canvasBackdropPalette = null
            }
        }
        val canvasBackdropTargets = canvasBackdropPalette
            ?.takeIf { fixedAccents == null }
            ?.takeIf { palette ->
                canvasBackdropPaletteMatches(
                    palette = palette,
                    motionEnabled = motionEnabled,
                    motionBackdropVisible = motionBackdropVisible,
                    activeIdentity = state.motionArtwork?.identityKey
                )
            }
            ?.let { palette -> harmonizePlayerAccents(palette.primary, palette.secondary) }
        val backdropPrimaryTarget = canvasBackdropTargets?.primary ?: primaryTarget
        val backdropSecondaryTarget = canvasBackdropTargets?.secondary ?: secondaryTarget
        val backdropAmbience = remember(backdropPrimaryTarget, backdropSecondaryTarget) {
            playerAmbienceOf(backdropPrimaryTarget, backdropSecondaryTarget)
        }
        val acceptDynamicBackdropPalette: (MotionBackdropPalette?) -> Unit = { palette ->
            val activeIdentity = state.motionArtwork?.identityKey
            if (palette == null || (activeIdentity != null && palette.identityKey == activeIdentity)) {
                canvasBackdropPalette = palette
            }
        }
        val compactPlayer = layoutMode == DerbisLayoutMode.Compact && (maxWidth < 380.dp || maxHeight < 720.dp)
        val fitsViewport = maxHeight >= MinimumFittedPlayerHeight || playerPane == DerbisPlayerPane.SideBySide
        val gutter = if (immersiveArtworkDeck) {
            if (DerbisIsAppleMusic && maxWidth < 320.dp) 20.dp else 28.dp
        } else if (state.isVideoMode) {
            DerbisPlayerDesign.SpaceMd
        } else {
            derbisFoldAwareGutterDp(layoutMode, compactPlayer).dp
        }
        val detailMaxWidth = derbisContentMaxWidthDp(layoutMode).dp
        val artworkCap = derbisPlayerArtworkMaxWidthDp(playerPane, layoutMode).dp
        val containerHeightPx = with(density) { maxHeight.toPx() }
        val scrollingArtworkHeight = min(maxWidth - gutter * 2, ScrollingArtworkMax)

        val artworkPreviewAvailable = !liveRadio && !state.isVideoMode && artworkUrl.isNotBlank() && deckMode == PlayerVisualMode.Artwork
        var showArtworkPreview by remember(track?.id, state.isVideoMode) { mutableStateOf(false) }
        // Hold-to-reveal droplet for the immersive artwork stage (artwork melt player).
        var immersiveLensCenter by remember(track?.id) { mutableStateOf<Offset?>(null) }
        var videoFullscreen by remember(track?.id, state.isVideoMode) { mutableStateOf(false) }
        val videoTransform = remember(track?.id, state.isVideoMode) {
            mutableStateOf(PlayerVideoTransform.None)
        }
        BackHandler(enabled = videoFullscreen) {
            videoFullscreen = false
        }

        var rootCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
        var stageTopPx by remember { mutableIntStateOf(-1) }
        var stageBottomPx by remember { mutableIntStateOf(-1) }
        val backdropFocus = if (stageBottomPx > 0 && containerHeightPx > 0f) {
            ((stageTopPx + stageBottomPx) / 2f / containerHeightPx).coerceIn(0.1f, 0.9f)
        } else {
            DefaultBackdropFocus
        }

        // The immersive stage matches the iOS .fill reference: pure black canvas with sharp art,
        // no artwork-tinted drift underneath — skip the ambience host for it. Everyone else keeps
        // the violet field.
        if (!immersiveArtworkDeck) {
            PlayerVisualHost(
                artworkUrl = artworkUrl,
                ambience = backdropAmbience,
                animationsEnabled = animated,
                isPlaying = state.isPlaying,
                fixedColors = fixedAccents != null,
                backdropFocus = backdropFocus,
                modifier = Modifier.fillMaxSize().then(
                    if (stageBackdrop != null) Modifier.layerBackdrop(stageBackdrop) else Modifier
                )
            )
        }

        val headerButtonFill = surfaces.controlQuiet
        val headerButtonBorder = surfaces.segmentOutline
        val headerButtonSize = if (compactPlayer) DerbisPlayerDesign.HeaderButtonCompact else DerbisPlayerDesign.HeaderButton
        val headerSlotWidth = maxOf(headerButtonSize, HeaderButtonMinimumWidth)
        val headerPolicy = playerHeaderPolicy(
            isVideoMode = state.isVideoMode,
            isLiveRadio = liveRadio,
            hasTrack = track != null,
            hasSubtitles = track?.videoSubtitleTracks?.isNotEmpty() == true,
            videoQualityAvailable = state.videoQuality.available,
            slotWidthDp = headerSlotWidth.value,
            spacingDp = DerbisPlayerDesign.SpaceXs.value,
            sideReserveDp = HeaderSideReserve.value
        )
        val headerCentered = headerPolicy.centerLocked

        val headerLeading: @Composable () -> Unit = {
            PlayerGlassIconButton(
                icon = Icons.Rounded.KeyboardArrowDown,
                contentDescription = strings.collapsePlayer,
                size = headerButtonSize,
                iconSize = 24.dp,
                fill = headerButtonFill,
                borderTop = headerButtonBorder,
                borderBottom = headerButtonBorder,
                onClick = collapseActions.collapse
            )
        }
        val headerCenter: @Composable () -> Unit = {
            // Music-only playback: metadata for an optional video counterpart must never replace
            // the normal player identity with a song/video switch.
            PlayerSourceEyebrow(
                label = strings.playingFrom,
                source = playerMetadataSourceLabel(
                    activeQualityLabel = state.videoQuality.activeLabel.takeIf { state.isVideoMode }
                ),
                surfaces = surfaces,
                appleMusic = appleMusicPlayer
            )
        }
        val headerTrailing: @Composable () -> Unit = {
            // The full-bleed Apple Music 13 deck presents the reference top bar: leading
            // collapse, centred eyebrow, trailing overflow only — the cast button lives on
            // the dock's red headphones (audio studio) instead.
            if (!state.isVideoMode && !liveRadio && !appleMusicPlayer) {
                CastRouteButton(modifier = Modifier.size(headerButtonSize))
            }

            if (track != null) {
                PlayerGlassIconButton(
                    icon = Icons.Rounded.MoreHoriz,
                    contentDescription = strings.more,
                    size = headerButtonSize,
                    iconSize = 22.dp,
                    fill = headerButtonFill,
                    borderTop = headerButtonBorder,
                    borderBottom = headerButtonBorder,
                    onClick = { showActions = true }
                )
            }
        }

        val headerRow: @Composable (Boolean) -> Unit = { centered ->
            if (centered) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(DerbisPlayerDesign.MinimumTouchTarget)
                ) {
                    Row(
                        modifier = Modifier.align(Alignment.CenterStart),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DerbisPlayerDesign.SpaceXs)
                    ) { headerLeading() }
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = HeaderSideReserve),
                        contentAlignment = Alignment.Center
                    ) { headerCenter() }
                    Row(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DerbisPlayerDesign.SpaceXs)
                    ) { headerTrailing() }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(DerbisPlayerDesign.MinimumTouchTarget),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DerbisPlayerDesign.SpaceXs)
                ) {
                    headerLeading()
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) { headerCenter() }
                    headerTrailing()
                }
            }
        }
        val headerBlock: @Composable () -> Unit = {
            if (DerbisIsYouTubeMusic) {
                YouTubeMusicPlayerHeader(collapseActions.collapse, { showActions = true },
                    onQueue = viewModel::openQueue, onLyrics = viewModel::openLyrics) {
                    CastRouteButton(modifier = Modifier.size(48.dp))
                }
            } else if (immersiveArtworkDeck && track != null) {
                MeltTopBar(
                    // Mock eyebrow: always "PLAYING FROM ALBUM" (already localized).
                    eyebrow = if (track.album.isBlank()) strings.playingFrom else strings.glassPlayingFromAlbum,
                    source = track.album.ifBlank { track.artist },
                    collapseLabel = strings.collapsePlayer,
                    moreLabel = strings.more,
                    onCollapse = collapseActions.collapse,
                    onMore = { showActions = true },
                    adaptiveHeight = DerbisIsAppleMusic
                )
            } else {
                headerRow(headerCentered)
            }
        }

        val stageGestureBlock: @Composable (Track, Modifier) -> Unit = { activeTrack, gestureModifier ->
            val videoGesturesEnabled = state.isVideoMode && activeTrack.videoUrl.isNotBlank()
            val gesturesAllowed = !liveRadio &&
                (state.interfaceSettings.swipeTrackChangeEnabled || videoGesturesEnabled) &&
                !videoFullscreen &&
                lyricsFlip.playerSettled
            Box(modifier = gestureModifier) {
                if (gesturesAllowed && gestureLayerContent != null) {
                    gestureLayerContent(
                        activeTrack,
                        PlayerGestureConfig(
                            trackId = activeTrack.id,
                            settings = state.interfaceSettings,
                            playbackSpeed = state.playbackSpeed,
                            environment = PlayerGestureEnvironment(
                                activity = playerActivity,
                                audioManager = audioManager,
                                brightnessLabel = strings.brightness,
                                volumeLabel = strings.volume,
                                rightToLeft = rightToLeft
                            )
                        ),
                        PlayerGestureMediaActions(
                            seekBy = { delta ->
                                viewModel.seekBy(delta)
                                hapticFeedback.perform(DerbisHapticAction.TrackSwipe)
                                mediaSeekFeedbackMs = delta
                                mediaSeekFeedbackEvent += 1
                            },
                            togglePlay = viewModel::togglePlay,
                            next = viewModel::next,
                            previous = viewModel::previous,
                            swipeOffset = { offset -> swipe.follow(activeTrack.id, offset) },
                            swipeSettled = { committed ->
                                swipe.release(committed, carry = deckLayout == PlayerDeckLayout.Vinyl)
                            },
                            temporarySpeed = viewModel::setTemporaryPlaybackSpeed
                        ),
                        PlayerGestureUiActions(
                            feedback = { message ->
                                gestureFeedback = message
                                gestureFeedbackEvent += 1
                            },
                            haptic = {
                                hapticFeedback.perform(DerbisHapticAction.TrackSwipe)
                            },
                            toggleFavorite = { viewModel.toggleFavorite(activeTrack) },
                            openQueue = viewModel::openQueue,
                            openLyrics = viewModel::openLyrics,
                            collapse = collapseActions,
                            artworkPreview = if (artworkPreviewAvailable) {
                                { showArtworkPreview = true }
                            } else {
                                null
                            }
                        ),
                        videoTransform.takeIf { videoGesturesEnabled },
                        Modifier.matchParentSize()
                    )
                }
                PlayerGestureFeedbackPill(
                    text = gestureFeedback,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        val mediaHeroBlock: @Composable (Track, Dp, Dp?) -> Unit = { activeTrack, heroSize, cornerOverride ->
            val artworkCorner = cornerOverride ?: DerbisPlayerShapes.artworkCorner(heroSize)
            Box(
                modifier = if (DerbisIsYouTubeMusic && !state.isVideoMode) {
                    Modifier.fillMaxSize()
                } else if (state.isVideoMode) {
                    Modifier.aspectRatio(16f / 9f)
                } else {
                    Modifier.size(heroSize)
                },
                contentAlignment = Alignment.Center
            ) {
                if (state.isVideoMode && activeTrack.videoUrl.isNotBlank() && videoSurfaceContent != null) {
                    val zoom = videoTransform.value
                    if (!videoFullscreen) {
                        val videoShape = RoundedCornerShape(cornerOverride ?: DerbisPlayerDesign.CornerMd)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = artScale
                                    scaleY = artScale
                                    translationY = artOffset.toPx()
                                    shadowElevation = 24.dp.toPx()
                                    shape = videoShape
                                    clip = true
                                }
                        ) {
                            videoSurfaceContent(
                                activeTrack,
                                Modifier
                                    .matchParentSize()
                                    .graphicsLayer {
                                        scaleX = zoom.scale
                                        scaleY = zoom.scale
                                        translationX = zoom.offsetX
                                        translationY = zoom.offsetY
                                    }
                            )
                        }
                    }
                } else {
                    PlayerArtworkHero(
                        track = activeTrack,
                        artworkUrl = artworkUrl,
                        motionArtwork = state.motionArtwork,
                        livingArtwork = livingArtwork,
                        animationsEnabled = animated && !state.isVideoMode,
                        motionEnabled = motionEnabled && !lyricsFlip.lyricsSettled,
                        isPlaying = state.isPlaying,
                        cornerRadius = artworkCorner,
                        canvasQuality = state.interfaceSettings.canvasQuality,
                        morphAnchors = morphAnchors,
                        morphActive = morphActive,
                        swipeOffset = if (deckLayout == PlayerDeckLayout.Vinyl) ({ 0f }) else swipeOffset,
                        artScale = artScale,
                        artOffset = artOffset,
                        modifier = Modifier
                            .fillMaxSize()
                            .playerLyricsFlipFace(
                                state = lyricsFlip,
                                back = false,
                                depth = lyricsFlipDepth,
                                rightToLeft = rightToLeft
                            ),
                        // The Canvas palette feeds the wet wash behind the deck when dynamic
                        // accents are active; skins with fixed palettes skip GPU frame readbacks.
                        dynamicBackdropEnabled = motionBackdropVisible && fixedAccents == null,
                        onDynamicBackdropPalette = acceptDynamicBackdropPalette
                    )
                    if (lyricsFlipAvailable && lyricsFlip.lyricsComposed) {
                        PlayerLyricsCard(
                            trackId = activeTrack.id,
                            lines = state.lyrics,
                            synced = state.lyricsSynced,
                            loading = state.lyricsLoading,
                            positionMs = state.positionMs,
                            isPlaying = state.lyricsClockPlaying,
                            playbackSpeed = state.playbackSpeed,
                            latencyProfiles = state.lyricsLatencyProfiles,
                            interactive = lyricsFlip.lyricsSettled,
                            animated = animated,
                            cornerRadius = artworkCorner,
                            surfaces = surfaces,
                            accent = primaryTarget,
                            onSeekToMs = { positionMs ->
                                if (state.durationMs > 0L) {
                                    viewModel.seekTo((positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f))
                                }
                            },
                            onShowArtwork = { lyricsFlip.show(PlayerLyricsFace.Player, lyricsFlipDepth) },
                            onOpenFullLyrics = viewModel::openLyrics,
                            modifier = Modifier
                                .matchParentSize()
                                .zIndex(19f)
                                .then(lyricsFlipSwipeModifier)
                                .playerLyricsFlipFace(
                                    state = lyricsFlip,
                                    back = true,
                                    depth = lyricsFlipDepth,
                                    rightToLeft = rightToLeft,
                                    frontVisible = true
                                )
                        )
                    }
                }

                val videoGesturesEnabled = state.isVideoMode && activeTrack.videoUrl.isNotBlank()
                if (!deckOwnsStageGestures) {
                    stageGestureBlock(
                        activeTrack,
                        Modifier
                            .matchParentSize()
                            .zIndex(if (videoGesturesEnabled) 21f else 20f)
                    )
                }

                if (videoGesturesEnabled && !videoFullscreen) {
                    PlayerGlassIconButton(
                        icon = Icons.Rounded.Fullscreen,
                        contentDescription = strings.enterImmersive,
                        size = DerbisPlayerDesign.HeaderButton,
                        iconSize = 21.dp,
                        fill = Color.Black.copy(alpha = 0.42f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = DerbisPlayerDesign.SpaceSm, bottom = DerbisPlayerDesign.SpaceSm)
                            .zIndex(23f),
                        onClick = { videoFullscreen = true }
                    )
                }

                if (showArtworkPreview && artworkPreviewAvailable) {
                    ArtworkPreviewOverlay(
                        artworkUrl = artworkUrl,
                        title = activeTrack.title,
                        previewLabel = strings.artworkPreview,
                        closeLabel = strings.close,
                        saveLabel = strings.saveArtwork,
                        savedMessage = strings.artworkSaved,
                        saveFailedMessage = strings.artworkSaveFailed,
                        onFeedback = { message ->
                            gestureFeedback = message
                            gestureFeedbackEvent += 1
                        },
                        onDismiss = { showArtworkPreview = false }
                    )
                }

            }
        }

        val stageBlock: @Composable (Track, Modifier, Dp?) -> Unit = { activeTrack, stageModifier, stageCorner ->
            BoxWithConstraints(
                modifier = stageModifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coordinates ->
                        val root = rootCoordinates ?: return@onGloballyPositioned
                        if (!root.isAttached || !coordinates.isAttached) return@onGloballyPositioned
                        val top = root.localPositionOf(coordinates, Offset.Zero).y.roundToInt()
                        val bottom = top + coordinates.size.height
                        if (top != stageTopPx) stageTopPx = top
                        if (bottom != stageBottomPx) stageBottomPx = bottom
                    },
                contentAlignment = Alignment.Center
            ) {
                val heroSize = minOf(maxWidth, maxHeight, artworkCap)
                if (heroSize > 0.dp) {
                    mediaHeroBlock(activeTrack, heroSize, stageCorner)
                }
            }
        }

        val metadataBlock: @Composable (Track) -> Unit = { activeTrack ->
            if (activeTrack.isLiveRadio()) {
                PlayerLiveRadioMetadata(
                    track = activeTrack,
                    station = state.liveRadioStation,
                    animated = animated,
                    nowPlaying = when {
                        state.isResolving && state.liveRadioReconnectAttempt > 0 -> DerbisLiveRadioCatalog.reconnecting(strings.code)
                        else -> state.playerError ?: state.liveRadioNowPlaying
                    },
                    liveLabel = liveRadioStrings.live,
                    details = state.liveRadioStation?.let { station ->
                        listOf(station.country, station.language, station.qualityLabel)
                            .filter(String::isNotBlank)
                            .joinToString(" · ")
                    }.orEmpty(),
                    surfaces = surfaces,
                    compact = compactPlayer
                )
            } else if (DerbisIsYouTubeMusic) {
                YouTubeMusicPlayerMetadata(activeTrack) { viewModel.openArtist(activeTrack) }
            } else {
                PlayerTrackMetadata(
                    track = activeTrack,
                    isFavorite = activeTrack.id in state.favoriteIds,
                    surfaces = surfaces,
                    animationsEnabled = animated,
                    stepDirection = stepDirection,
                    compact = compactPlayer,
                    openArtistLabel = strings.openArtist,
                    favoritesLabel = strings.favoritesPlain,
                    // Same timeline as the lyrics page: latency, device and per-track offsets
                    // are already folded into the clock, so this preview cannot drift from it.
                    activeLyric = if (state.lyricsSynced && state.lyrics.isNotEmpty()) {
                        lyricsEngine.currentLine(appleMusicLyricsClock.positionMs, state.lyrics)
                    } else {
                        state.activeLyric
                    },
                    lyricsLoading = state.lyricsLoading,
                    // Apple Music 13 retains its own word-timed line directly beneath metadata;
                    // other decks show their active preview here while all retain the Lyrics link.
                    showLyricPreview = !appleMusicPlayer,
                    lyricsLabel = strings.lyrics,
                    onOpenLyrics = viewModel::openLyrics,
                    onArtistClick = { artistIndex ->
                        playerArtistHits.getOrNull(artistIndex)?.let(viewModel::openArtist)
                            ?: viewModel.openArtist(activeTrack, artistIndex)
                    },
                    onToggleFavorite = { viewModel.toggleFavorite(activeTrack) },
                    modifier = lyricsFlipSwipeModifier
                )
            }
        }

        val latestSeekTrackId by rememberUpdatedState(track?.id)
        val progressBlock: @Composable (PlayerProgressStyle) -> Unit = { style ->
            if (liveRadio) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = DerbisPlayerDesign.SpaceMd)
                        .height(DerbisPlayerDesign.TrackHeight)
                        .background(
                            heroTone.copy(alpha = if (state.isResolving) 0.36f else 0.9f),
                            CircleShape
                        )
                )
            } else if (DerbisIsYouTubeMusic) {
                key(track?.id) {
                    YouTubeMusicSeekbar(state.positionMs, state.bufferedPositionMs, state.durationMs,
                        onSeek = { fraction -> if (track?.id == latestSeekTrackId) viewModel.seekTo(fraction) }, trackId = track?.id.orEmpty())
                }
            } else if (appleMusicPlayer) {
                key(track?.id) {
                    AppleMusicSeekbar(
                        positionMs = state.positionMs,
                        bufferedMs = state.bufferedPositionMs,
                        durationMs = state.durationMs,
                        onSeek = { fraction ->
                            if (appleMusicCanCommitSeek(track?.id, latestSeekTrackId)) viewModel.seekTo(fraction)
                        }
                    )
                }
                errorContent?.invoke()
            } else {
                PlayerProgress(
                    positionMs = state.positionMs,
                    bufferedPositionMs = state.bufferedPositionMs,
                    durationMs = state.durationMs,
                    activeColor = if (pixel) primary else heroTone,
                    secondaryColor = secondary,
                    surfaces = surfaces,
                    isPlaying = state.isPlaying,
                    playbackSpeed = state.playbackSpeed.coerceIn(0.5f, 2f),
                    animationsEnabled = animated,
                    motionActive = !motionSuspended,
                    compact = compactPlayer,
                    crossfadeSeconds = state.audioSettings.crossfadeSeconds,
                    onSeek = if (DerbisIsTidal) {
                        { fraction: Float ->
                            if (tidalCanCommitSeek(track?.id, latestSeekTrackId)) viewModel.seekTo(fraction)
                        }
                    } else viewModel::seekTo,
                    style = style
                )
            }
        }

        val transportBlock: @Composable () -> Unit = {
            if (liveRadio) {
                PlayerLiveRadioTransport(
                    isPlaying = state.isPlaying,
                    isResolving = state.isResolving,
                    surfaces = surfaces,
                    compact = compactPlayer,
                    animated = animated,
                    strings = strings,
                    onStop = viewModel::closePlayer,
                    onToggle = viewModel::togglePlay
                )
            } else if (DerbisIsYouTubeMusic) {
                YouTubeMusicTransport(state.isPlaying, state.isResolving, state.shuffleEnabled, state.repeatMode,
                    playerControlLabels, viewModel::toggleShuffle, viewModel::previous, viewModel::togglePlay,
                    viewModel::next, viewModel::toggleRepeat)
            } else if (appleMusicPlayer) {
                AppleMusicTransport(
                    playing = state.isPlaying,
                    resolving = state.isResolving,
                    shuffle = state.shuffleEnabled,
                    repeat = state.repeatMode,
                    labels = playerControlLabels,
                    onShuffle = viewModel::toggleShuffle,
                    onPrevious = viewModel::previous,
                    onToggle = viewModel::togglePlay,
                    onNext = viewModel::next,
                    onRepeat = viewModel::toggleRepeat
                )
            } else {
                PlayerTransportBar(
                    isPlaying = state.isPlaying,
                    isResolving = state.isResolving,
                    shuffleOn = state.shuffleEnabled,
                    repeatMode = state.repeatMode,
                    surfaces = surfaces,
                    compact = compactPlayer,
                    animated = animated,
                    labels = playerControlLabels,
                    onShuffle = viewModel::toggleShuffle,
                    onPrevious = viewModel::previous,
                    onTogglePlay = viewModel::togglePlay,
                    onNext = viewModel::next,
                    onRepeat = viewModel::toggleRepeat
                )
            }
        }

        val dockActionsFor: @Composable (Track) -> List<PlayerDockAction> = { activeTrack ->
            val isDownloaded = activeTrack.id in state.downloadedTrackIds
            remember(
                activeTrack.id,
                state.showLyrics,
                state.isVideoMode,
                state.isOfflineExporting,
                isDownloaded,
                selectedVisualMode,
                visualMode,
                pixel,
                DerbisSkinManagesLayout,
                DerbisSkinLabel,
                strings,
                viewModel,
                hapticFeedback
            ) {
                playerDockActions(
                    strings = strings,
                    visualMode = selectedVisualMode,
                    presentedMode = visualMode,
                    showLyrics = state.showLyrics,
                    videoMode = state.isVideoMode,
                    isDownloaded = isDownloaded,
                    isExporting = state.isOfflineExporting,
                    onLyrics = viewModel::openLyrics,
                    onQueue = viewModel::openQueue,
                    onOpenDeck = { showDeck = true },
                    onDownload = if (isDownloaded) {
                        { downloadRemovalTrackId = activeTrack.id }
                    } else {
                        viewModel::exportCurrentTrack
                    }
                )
            }
        }

        val dockBlock: @Composable (Track) -> Unit = { activeTrack ->
            PlayerActionDock(
                actions = dockActionsFor(activeTrack),
                surfaces = surfaces,
                compact = compactPlayer,
                animated = animated
            )
        }

        val controlsTailBlock: @Composable ColumnScope.(Track) -> Unit = { activeTrack ->
            if (!activeTrack.isLiveRadio()) {
                engagementContent?.invoke(activeTrack)
            }
            Spacer(modifier = Modifier.height(if (compactPlayer) DerbisPlayerDesign.SpaceXs else DerbisPlayerDesign.SpaceSm))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                progressBlock(PlayerProgressStyle.Classic)
            }
            errorContent?.invoke()
            Spacer(modifier = Modifier.height(if (compactPlayer) DerbisPlayerDesign.SpaceXs else DerbisPlayerDesign.SpaceMd))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                transportBlock()
            }
            if (!activeTrack.isLiveRadio()) {
                Spacer(modifier = Modifier.height(if (compactPlayer) DerbisPlayerDesign.SpaceMd else DerbisPlayerDesign.SpaceLg + DerbisPlayerDesign.SpaceXs))
                dockBlock(activeTrack)
            }
        }

        // The melt player's preview line under the artist row shows the same clocked line as the
        // lyrics page, so the two can never drift apart.
        val meltLyricLine = if (state.lyricsSynced && state.lyrics.isNotEmpty()) {
            lyricsEngine.currentLine(appleMusicLyricsClock.positionMs, state.lyrics)
        } else {
            state.activeLyric
        }
        val meltLyricPreview = meltLyricLine?.text?.takeIf { it.isNotBlank() }

        val appleMeltControlsWidth = maxWidth - gutter * 2
        val controlsBlock: @Composable ColumnScope.(Track) -> Unit = { activeTrack ->
            if (immersiveArtworkDeck) {
                Spacer(modifier = Modifier.height(if (compactPlayer) DerbisPlayerDesign.SpaceXs else DerbisPlayerDesign.SpaceSm))
                MeltMetadataRow(
                    title = activeTrack.title,
                    artist = activeTrack.artist,
                    explicit = activeTrack.explicit,
                    activeLyric = meltLyricPreview,
                    isFavorite = activeTrack.id in state.favoriteIds,
                    favoritesLabel = strings.favoritesPlain,
                    openLyrics = viewModel::openLyrics,
                    onToggleFavorite = {
                        viewModel.toggleFavorite(activeTrack)
                        hapticFeedback.perform(DerbisHapticAction.Confirm)
                    },
                    animationsEnabled = animated
                )
                Spacer(modifier = Modifier.height(22.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    if (DerbisIsAppleMusic) {
                        key(activeTrack.id) {
                            AppleMusicSeekbar(
                                positionMs = state.positionMs,
                                bufferedMs = state.bufferedPositionMs,
                                durationMs = state.durationMs,
                                onSeek = { fraction ->
                                    if (appleMusicCanCommitSeek(activeTrack.id, latestSeekTrackId)) viewModel.seekTo(fraction)
                                },
                                meltStyle = true
                            )
                        }
                    } else {
                        LgSeekbar(
                            positionMs = state.positionMs,
                            durationMs = state.durationMs,
                            onSeek = viewModel::seekTo,
                            trackHeight = 9.dp,
                            timeLabelSize = 15.sp,
                            timeLabelTopPadding = 8.dp
                        )
                    }
                }
                errorContent?.invoke()
                Spacer(modifier = Modifier.height(30.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    MeltTransportControls(
                        isPlaying = state.isPlaying,
                        shuffleOn = state.shuffleEnabled,
                        repeatMode = state.repeatMode,
                        accent = heroTone,
                        labels = playerControlLabels,
                        onShuffle = viewModel::toggleShuffle,
                        onPrevious = viewModel::previous,
                        onTogglePlay = viewModel::togglePlay,
                        onNext = viewModel::next,
                        onRepeat = viewModel::toggleRepeat,
                        animationsEnabled = animated,
                        compact = DerbisIsAppleMusic && appleMeltControlsWidth < 300.dp,
                        appleAccessibility = DerbisIsAppleMusic
                    )
                }
                Spacer(modifier = Modifier.height(38.dp))
                MeltDock(
                    lyricsActive = state.showLyrics,
                    queueActive = state.showQueue,
                    // Speaker keeps no label (mock .o-lbl:empty); external routes show the system name.
                    deviceLabel = lyricsAudioRoute?.takeIf { it.external || it.wired || it.bluetooth }
                        ?.displayName?.takeIf { it.isNotBlank() },
                    lyricsLabel = strings.lyrics,
                    queueLabel = strings.queue,
                    outputLabel = strings.phoneSpeaker,
                    onLyrics = viewModel::openLyrics,
                    onOutput = { showAudioRouteCenter = true },
                    onQueue = viewModel::openQueue,
                    accent = heroTone,
                    playing = state.isPlaying,
                    horizontalInset = if (DerbisIsAppleMusic) appleMusicDockInset(appleMeltControlsWidth.value).dp else 46.dp,
                    touchTarget = if (DerbisIsAppleMusic) 48.dp else 44.dp
                )
            } else {
                metadataBlock(activeTrack)
                controlsTailBlock(activeTrack)
            }
        }

        val rootModifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { rootCoordinates = it }

        val coverBlock: @Composable (Track, Dp, Dp?) -> Unit = { coverTrack, coverSize, cornerOverride ->
            val coverCorner = cornerOverride ?: DerbisPlayerShapes.artworkCorner(coverSize)
            val coverUrl = remember(coverTrack.id, coverTrack.largeThumbnailUrl, coverTrack.thumbnailUrl) {
                preferredPlayerArtworkUrl(coverTrack)
            }
            PlayerArtworkCover(
                track = coverTrack,
                artworkUrl = coverUrl,
                cornerRadius = coverCorner,
                modifier = Modifier.size(coverSize)
            )
        }
        val deckQueue = remember(state.queue, track?.id, track?.playlistEntryId) {
            playerDeckQueue(
                queue = state.queue,
                trackId = track?.id.orEmpty(),
                playlistEntryId = track?.playlistEntryId.orEmpty()
            )
        }

        val deckSlots = PlayerDeckSlots(
            header = headerBlock,
            stage = stageBlock,
            gestures = stageGestureBlock,
            controls = controlsBlock,
            controlsWithoutMetadata = controlsTailBlock,
            engagement = { activeTrack ->
                if (DerbisIsYouTubeMusic && !activeTrack.isLiveRadio()) {
                    YouTubeMusicPlayerActions(activeTrack.id in state.favoriteIds,
                        onFavorite = { viewModel.toggleFavorite(activeTrack) },
                        onComments = viewModel::openYoutubeComments,
                        onSave = { onOpenPlaylistDialog?.invoke(activeTrack) ?: run { showActions = true } },
                        onShare = { showTrackStoryShare = true },
                        onDownload = viewModel::exportCurrentTrack, onRadio = viewModel::startSongRadio)
                } else if (!activeTrack.isLiveRadio() && engagementContent != null) {
                    engagementContent(activeTrack)
                    Spacer(modifier = Modifier.height(if (compactPlayer) DerbisPlayerDesign.SpaceXs else DerbisPlayerDesign.SpaceSm))
                }
            },
            progress = { style ->
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    progressBlock(style)
                }
                errorContent?.invoke()
            },
            error = { errorContent?.invoke() },
            cover = coverBlock,
            queue = deckQueue,
            dock = dockBlock,
            dockActions = dockActionsFor,
            creditsEyebrow = creditWriters
                ?.takeIf { it.second.isNotEmpty() && !appleMusicPlayer }
                ?.let { (id, writers) ->
                    PlayerCreditsEyebrow(
                        trackId = id,
                        heading = strings.trackCreditsCopy().writtenBy,
                        names = writers,
                        contentDescription = strings.trackCreditsCopy().title,
                        onClick = { showTrackCredits = true }
                    )
                },
            // The Flow studio chip bar (iOS parity): Endless, speed, vocal cut, sleep/studio.
            chips = if (!liveRadio && !state.isVideoMode && !compactPlayer) {
                {
                    StudioChipsSlot(
                        state = state,
                        strings = strings,
                        accent = surfaces.hero,
                        accentContent = surfaces.heroContent,
                        compact = compactPlayer,
                        onToggleEndless = viewModel::toggleEndlessListening,
                        onCycleSpeed = viewModel::cycleSpeed,
                        onToggleKaraoke = { viewModel.setKaraokeMode(!state.audioSettings.karaokeMode) },
                        onOpenSleepTimer = viewModel::openSleepTimer,
                        onOpenSimilarSongs = { showActions = true },
                        onOpenAudioStudio = viewModel::openAudioQualityPanel
                    )
                }
            } else {
                {}
            }
        )
        val deckModifier = rootModifier
            .widthIn(max = detailMaxWidth)
            .align(Alignment.TopCenter)

        // The active line is derived, not remembered against the clock: reading the clock
        // position as a remember key recomputed this binary search on every frame and recomposed
        // the whole deck with it. A derived value only invalidates when the line actually
        // changes, and the word row inside the deck reads the clock itself.
        val currentLyricLine by remember(state.lyrics, state.lyricsSynced, appleMusicLyricsClock) {
            derivedStateOf {
                if (state.lyricsSynced && state.lyrics.isNotEmpty()) {
                    lyricsEngine.currentLine(appleMusicLyricsClock.positionMs, state.lyrics)
                } else null
            }
        }

        val deckPlayback = PlayerDeckPlayback(
            positionMs = state.positionMs,
            bufferedPositionMs = state.bufferedPositionMs,
            durationMs = state.durationMs,
            // Same clock as the lyrics page, so the inline line cannot drift from it.
            activeLyric = currentLyricLine ?: state.activeLyric,
            lyricsLabel = strings.lyrics,
            onSeek = viewModel::seekTo,
            onOpenLyrics = viewModel::openLyrics
        )

        // YouTube Music and Prism own scene arms. Apple app skin has a separate reference
        // arm below; the Apple Music 13 deck / Liquid Glass routing remains as before.
        val sceneArmWanted = DerbisIsYouTubeMusic ||
            (DerbisIsPrism && !DerbisIsTidal && !DerbisIsLiquidGlass && !appleMusicPlayer)
        // The Apple app skin now owns its reference player. The selectable Apple Music 13
        // deck and Liquid Glass scene below remain separate and unchanged.
        if (DerbisIsAppleMusic && track != null) {
            AppleSkinReferencePlayer(
                track = track, playing = state.isPlaying, resolving = state.isResolving,
                favorite = track.id in state.favoriteIds,
                playback = if (liveRadio) PlayerDeckPlayback(0L, 0L, 0L, null, strings.lyrics, {}, viewModel::openLyrics) else deckPlayback,
                onCollapse = collapseActions.collapse, onFavorite = { viewModel.toggleFavorite(track) },
                onMore = { showActions = true }, onArtist = { viewModel.openArtist(track) },
                onPrevious = viewModel::previous, onTogglePlay = viewModel::togglePlay, onNext = viewModel::next,
                modifier = deckModifier,
                artworkModifier = Modifier.playerMorphAnchor(morphAnchors, PlayerMorphSlot.Full),
                notice = { errorContent?.invoke() },
                video = if (state.isVideoMode) ({ videoModifier -> stageBlock(track, videoModifier, 10.dp) }) else null
            )
        } else if (DerbisIsSpotify && track != null && !state.isVideoMode && !liveRadio) {
            SpotifyClassicPlayerScene(
                track = track, state = state, viewModel = viewModel, slots = deckSlots,
                positionProvider = { appleMusicLyricsClock.positionMs },
                effectiveOffsetMs = lyricsEffectiveOffsetMs,
                canvas = appleMusicCanvas,
                onCollapse = collapseActions.collapse,
                onMore = { showActions = true },
                onAddToPlaylist = { onOpenPlaylistDialog?.invoke(track) ?: run { showActions = true } },
                onArtist = { artistIndex ->
                    playerArtistHits.getOrNull(artistIndex)?.let(viewModel::openArtist)
                        ?: viewModel.openArtist(track, artistIndex)
                },
                modifier = deckModifier
            )
        } else if (sceneArmWanted && track != null && (!state.isVideoMode || appleMusicPlayer) && !liveRadio && (playerPane != DerbisPlayerPane.SideBySide || appleMusicPlayer)) {
            if (DerbisIsYouTubeMusic) {
                YouTubeMusicPlayerScene(
                    track, deckSlots, artworkCap, state.isPlaying,
                    metadata = { metadataBlock(track) }, transport = transportBlock, modifier = deckModifier,
                    canvas = AppleMusicCanvas(state.motionArtwork, motionEnabled && !lyricsFlip.lyricsSettled, state.interfaceSettings.canvasQuality, livingArtwork)
                )
            } else if (appleMusicPlayer) {
                if (appleMusicDeck && !state.isVideoMode && maxWidth <= maxHeight) {
                    // NOTE (2026-12-01, owner decision): Apple Music 13 now falls through to the
                    // artwork-melt immersive stage instead of this reference scene — this slot is
                    // unreachable since the sceneArmWanted AM13 clause was removed. Kept (not
                    // deleted) only until the melt stage is verified on device; delete then.
                    LiquidGlassPlayerScene(
                        track = track,
                        state = state,
                        viewModel = viewModel,
                        collapse = collapseActions.collapse,
                        activeLyric = currentLyricLine ?: state.activeLyric,
                        lyricPositionMs = appleMusicLyricsClock.positionMs,
                        lyricPositionProvider = { appleMusicLyricsClock.positionMs },
                        modifier = deckModifier
                    )
                } else {
                    AppleMusicPlayerScene(
                        track, deckSlots, artworkCap, state.isPlaying,
                        metadata = { metadataBlock(track) }, transport = transportBlock, modifier = deckModifier,
                        canvas = appleMusicCanvas,
                        video = state.isVideoMode,
                        activeLyric = currentLyricLine ?: state.activeLyric,
                        lyricPositionProvider = { appleMusicLyricsClock.positionMs },
                        lyricLines = state.lyrics,
                        onAudioOutput = viewModel::openMixLab
                    )
                }
            } else {
                PrismPlayerScene(
                    track, deckSlots, artworkCap, metadata = { metadataBlock(track) }, transport = transportBlock, modifier = deckModifier, playing = state.isPlaying,
                    activeLyric = currentLyricLine ?: state.activeLyric,
                    lyricPositionMs = appleMusicLyricsClock.positionMs,
                    lyricPositionProvider = { appleMusicLyricsClock.positionMs }
                )
            }
        } else if (deckLayout == PlayerDeckLayout.TidalMusic && track != null) {
            TidalMusicPlayerScene(
                track = track,
                artists = playerArtistHits,
                artworkColor = Color(activePalette.start),
                slots = deckSlots,
                artworkCap = artworkCap,
                isPlaying = state.isPlaying,
                isResolving = state.isResolving,
                shuffleOn = state.shuffleEnabled,
                repeatMode = state.repeatMode,
                labels = playerControlLabels,
                isFavorite = track.id in state.favoriteIds,
                onFavorite = { viewModel.toggleFavorite(track) },
                onArtist = { artistIndex ->
                    playerArtistHits.getOrNull(artistIndex)?.let(viewModel::openArtist)
                        ?: viewModel.openArtist(track, artistIndex)
                },
                onCollapse = collapseActions.collapse,
                onMore = { showActions = true },
                onOutput = { showAudioRouteCenter = true },
                onShare = { showTrackStoryShare = true },
                onShuffle = viewModel::toggleShuffle,
                onPrevious = viewModel::previous,
                onTogglePlay = viewModel::togglePlay,
                onNext = viewModel::next,
                onRepeat = viewModel::toggleRepeat,
                modifier = deckModifier
            )
        } else if (deckLayout == PlayerDeckLayout.Sleeve && track != null) {
            PlayerSleeveDeck(
                track = track,
                slots = deckSlots,
                surfaces = surfaces,
                isFavorite = track.id in state.favoriteIds,
                queuePosition = playerDeckQueuePosition(state.queue, track.id),
                isPlaying = state.isPlaying,
                animated = animated,
                compact = compactPlayer,
                scrollable = !fitsViewport,
                gutter = gutter,
                artworkCap = artworkCap,
                stepDirection = stepDirection,
                onArtistClick = { artistIndex ->
                    playerArtistHits.getOrNull(artistIndex)?.let(viewModel::openArtist)
                        ?: viewModel.openArtist(track, artistIndex)
                },
                onToggleFavorite = { viewModel.toggleFavorite(track) },
                headlineModifier = lyricsFlipSwipeModifier,
                modifier = deckModifier
            )
        } else if (deckLayout == PlayerDeckLayout.Flow && track != null) {
            PlayerFlowDeck(
                track = track,
                slots = deckSlots,
                surfaces = surfaces,
                isFavorite = track.id in state.favoriteIds,
                isPlaying = state.isPlaying,
                isResolving = state.isResolving,
                shuffleOn = state.shuffleEnabled,
                repeatMode = state.repeatMode,
                labels = playerControlLabels,
                animated = animated,
                compact = compactPlayer,
                scrollable = !fitsViewport,
                gutter = gutter,
                artworkCap = artworkCap,
                stepDirection = stepDirection,
                onArtistClick = { artistIndex ->
                    playerArtistHits.getOrNull(artistIndex)?.let(viewModel::openArtist)
                        ?: viewModel.openArtist(track, artistIndex)
                },
                onToggleFavorite = { viewModel.toggleFavorite(track) },
                onShuffle = viewModel::toggleShuffle,
                onPrevious = viewModel::previous,
                onTogglePlay = viewModel::togglePlay,
                onNext = viewModel::next,
                onRepeat = viewModel::toggleRepeat,
                headlineModifier = lyricsFlipSwipeModifier,
                modifier = deckModifier
            )
        } else if (deckLayout == PlayerDeckLayout.Expressive && track != null) {
            PlayerExpressiveDeck(
                track = track,
                slots = deckSlots,
                surfaces = surfaces,
                isFavorite = track.id in state.favoriteIds,
                isPlaying = state.isPlaying,
                isResolving = state.isResolving,
                shuffleOn = state.shuffleEnabled,
                repeatMode = state.repeatMode,
                labels = playerControlLabels,
                animated = animated,
                compact = compactPlayer,
                scrollable = !fitsViewport,
                gutter = gutter,
                onArtistClick = { artistIndex ->
                    playerArtistHits.getOrNull(artistIndex)?.let(viewModel::openArtist)
                        ?: viewModel.openArtist(track, artistIndex)
                },
                onToggleFavorite = { viewModel.toggleFavorite(track) },
                onShuffle = viewModel::toggleShuffle,
                onPrevious = viewModel::previous,
                onTogglePlay = viewModel::togglePlay,
                onNext = viewModel::next,
                onRepeat = viewModel::toggleRepeat,
                headlineModifier = lyricsFlipSwipeModifier,
                modifier = deckModifier
            )
        } else if (deckLayout == PlayerDeckLayout.Poster && track != null) {
            PlayerPosterDeck(
                track = track,
                slots = deckSlots,
                surfaces = surfaces,
                isFavorite = track.id in state.favoriteIds,
                animated = animated,
                compact = compactPlayer,
                scrollable = !fitsViewport,
                gutter = gutter,
                onArtistClick = { artistIndex ->
                    playerArtistHits.getOrNull(artistIndex)?.let(viewModel::openArtist)
                        ?: viewModel.openArtist(track, artistIndex)
                },
                onToggleFavorite = { viewModel.toggleFavorite(track) },
                headlineModifier = lyricsFlipSwipeModifier,
                modifier = deckModifier
            )
        } else if (deckLayout == PlayerDeckLayout.Pulse && track != null) {
            PlayerPulseDeck(
                track = track,
                slots = deckSlots,
                surfaces = surfaces,
                accent = heroTone,
                isFavorite = track.id in state.favoriteIds,
                isPlaying = state.isPlaying,
                isResolving = state.isResolving,
                shuffleOn = state.shuffleEnabled,
                repeatMode = state.repeatMode,
                labels = playerControlLabels,
                queuePosition = playerDeckQueuePosition(state.queue, track.id),
                seekStepMs = state.interfaceSettings.doubleTapSeekSeconds * 1_000L,
                animated = animated,
                compact = compactPlayer,
                scrollable = !fitsViewport,
                gutter = gutter,
                artworkCap = artworkCap,
                stepDirection = stepDirection,
                onArtistClick = { artistIndex ->
                    playerArtistHits.getOrNull(artistIndex)?.let(viewModel::openArtist)
                        ?: viewModel.openArtist(track, artistIndex)
                },
                onToggleFavorite = { viewModel.toggleFavorite(track) },
                onShuffle = viewModel::toggleShuffle,
                onPrevious = viewModel::previous,
                onTogglePlay = viewModel::togglePlay,
                onNext = viewModel::next,
                onRepeat = viewModel::toggleRepeat,
                onSeekBy = viewModel::seekBy,
                headlineModifier = lyricsFlipSwipeModifier,
                modifier = deckModifier
            )
        } else if (deckLayout == PlayerDeckLayout.One && track != null) {
            PlayerDerbisOneDeck(
                track = track,
                slots = deckSlots,
                playback = deckPlayback,
                isPlaying = state.isPlaying,
                isResolving = state.isResolving,
                shuffleOn = state.shuffleEnabled,
                repeatMode = state.repeatMode,
                labels = playerControlLabels,
                animated = animated,
                compact = compactPlayer,
                scrollable = !fitsViewport,
                gutter = gutter,
                artworkCap = artworkCap,
                onArtistClick = { artistIndex ->
                    playerArtistHits.getOrNull(artistIndex)?.let(viewModel::openArtist)
                        ?: viewModel.openArtist(track, artistIndex)
                },
                onShuffle = viewModel::toggleShuffle,
                onPrevious = viewModel::previous,
                onTogglePlay = viewModel::togglePlay,
                onNext = viewModel::next,
                onRepeat = viewModel::toggleRepeat,
                headlineModifier = lyricsFlipSwipeModifier,
                modifier = deckModifier
            )
        } else if (deckLayout == PlayerDeckLayout.Frost && track != null) {
            PlayerFrostDeck(
                track = track,
                slots = deckSlots,
                surfaces = surfaces,
                playback = deckPlayback,
                isPlaying = state.isPlaying,
                isResolving = state.isResolving,
                shuffleOn = state.shuffleEnabled,
                repeatMode = state.repeatMode,
                labels = playerControlLabels,
                animated = animated,
                compact = compactPlayer,
                scrollable = !fitsViewport,
                gutter = gutter,
                artworkCap = artworkCap,
                onArtistClick = { artistIndex ->
                    playerArtistHits.getOrNull(artistIndex)?.let(viewModel::openArtist)
                        ?: viewModel.openArtist(track, artistIndex)
                },
                onShuffle = viewModel::toggleShuffle,
                onPrevious = viewModel::previous,
                onTogglePlay = viewModel::togglePlay,
                onNext = viewModel::next,
                onRepeat = viewModel::toggleRepeat,
                headlineModifier = lyricsFlipSwipeModifier,
                modifier = deckModifier
            )
        } else if (deckLayout == PlayerDeckLayout.Vinyl && track != null) {
            PlayerVinylDeck(
                track = track,
                slots = deckSlots,
                surfaces = surfaces,
                playback = deckPlayback,
                isPlaying = state.isPlaying,
                isResolving = state.isResolving,
                shuffleOn = state.shuffleEnabled,
                repeatMode = state.repeatMode,
                labels = playerControlLabels,
                animated = animated,
                compact = compactPlayer,
                scrollable = !fitsViewport,
                gutter = gutter,
                artworkCap = artworkCap,
                swipeOffsetPx = swipeOffset,
                onArtistClick = { artistIndex ->
                    playerArtistHits.getOrNull(artistIndex)?.let(viewModel::openArtist)
                        ?: viewModel.openArtist(track, artistIndex)
                },
                onShuffle = viewModel::toggleShuffle,
                onPrevious = viewModel::previous,
                onTogglePlay = viewModel::togglePlay,
                onNext = viewModel::next,
                onRepeat = viewModel::toggleRepeat,
                headlineModifier = lyricsFlipSwipeModifier,
                modifier = deckModifier
            )
        } else if (playerPane == DerbisPlayerPane.SideBySide && track != null && compactLandscape && !state.isVideoMode) {
            Row(
                modifier = rootModifier
                    .widthIn(max = detailMaxWidth)
                    .align(Alignment.TopCenter)
                    .derbisSafeTopPadding()
                    .navigationBarsPadding()
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                    .padding(horizontal = gutter, vertical = DerbisPlayerDesign.SpaceSm),
                horizontalArrangement = Arrangement.spacedBy(DerbisPlayerDesign.SpaceXl),
                verticalAlignment = Alignment.CenterVertically
            ) {
                stageBlock(
                    track,
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(vertical = DerbisPlayerDesign.SpaceSm),
                    null
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        headerRow(headerCentered && maxWidth - HeaderSideReserve * 2 >= HeaderCenterMinimumWidth)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        controlsBlock(track)
                    }
                }
            }
        } else if (playerPane == DerbisPlayerPane.SideBySide && track != null) {
            val stageWeight = if (compactLandscape) derbisCompactLandscapeVideoPaneWeight(maxWidth.value) else 1f
            Column(
                modifier = rootModifier
                    .widthIn(max = detailMaxWidth)
                    .align(Alignment.TopCenter)
                    .derbisSafeTopPadding()
                    .navigationBarsPadding()
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                    .padding(
                        horizontal = gutter,
                        vertical = if (compactLandscape) DerbisPlayerDesign.SpaceSm else DerbisPlayerDesign.SpaceMd
                    )
            ) {
                headerBlock()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(DerbisPlayerDesign.SpaceXl),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    stageBlock(
                        track,
                        Modifier
                            .weight(stageWeight)
                            .fillMaxHeight()
                            .padding(vertical = if (compactLandscape) DerbisPlayerDesign.SpaceSm else DerbisPlayerDesign.SpaceMd),
                        null
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        controlsBlock(track)
                    }
                }
            }
        } else {
            // Immersive stage (chill mode): the sharp cover runs edge-to-edge behind the
            // whole pane and melts into the artwork-tinted field, so the header, type and
            // transport float over the art instead of under a square card.
            Box(
                modifier = rootModifier
                    .widthIn(max = detailMaxWidth)
                    .align(Alignment.TopCenter)
            ) {
                if (immersiveArtworkDeck) {
                    // Artwork-melt player (preview/now-playing-player.html): the sharp cover sits on a
                    // slow-drifting palette taken from the artwork itself and fades into it — the
                    // controls never sit on a flat brand colour. (The Liquid Glass skin keeps the
                    // iOS .fill veil; this path is the artwork-melt design.) The melt records into
                    // its own optical layer so the hold droplet refracts the cover, like Liquid Glass.
                    CompositionLocalProvider(LocalDerbisPlayerBackdrop provides meltBackdrop) {
                        ArtworkMeltBackdrop(
                            artworkUrl = artworkUrl,
                            primary = backdropPrimaryTarget,
                            secondary = backdropSecondaryTarget,
                            animationsEnabled = animated,
                            modifier = Modifier.fillMaxSize().then(
                                meltBackdrop?.let { Modifier.layerBackdrop(it) } ?: Modifier
                            )
                        )
                        // Long-press the artwork to wake the lyric droplet (mock artzone hold).
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.66f)
                                .artworkHoldLens(
                                    onCenter = { center -> immersiveLensCenter = center },
                                    onReveal = { hapticFeedback.perform(DerbisHapticAction.Confirm) }
                                )
                        )
                        ArtworkLyricLensOverlay(
                            center = immersiveLensCenter,
                            lines = state.lyrics,
                            positionProvider = { appleMusicLyricsClock.positionMs },
                            fallbackPositionMs = lyricsOffsetPosition(state.positionMs, lyricsEffectiveOffsetMs),
                            accent = primaryTarget
                        )
                    }
                }
                if (DerbisIsAppleMusic && immersiveArtworkDeck && track != null) {
                    // Measure the actual Apple controls instead of relying on the shared fit estimate.
                    BoxWithConstraints(Modifier.fillMaxSize().derbisSafeTopPadding().navigationBarsPadding()) {
                        Column(
                            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                                .heightIn(min = maxHeight)
                                .padding(start = gutter, end = gutter, top = DerbisPlayerDesign.SpaceXs, bottom = 34.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CompositionLocalProvider(LocalDerbisPlayerBackdrop provides meltBackdrop) { headerBlock() }
                            Column(Modifier.fillMaxWidth()) { controlsBlock(track) }
                        }
                    }
                } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .derbisSafeTopPadding()
                        .navigationBarsPadding()
                        .then(if (fitsViewport) Modifier else Modifier.verticalScroll(rememberScrollState()))
                        .padding(
                            start = gutter,
                            end = gutter,
                            top = DerbisPlayerDesign.SpaceXs,
                            bottom = if (immersiveArtworkDeck) 34.dp else if (compactPlayer) DerbisPlayerDesign.SpaceMd else DerbisPlayerDesign.SpaceXl
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CompositionLocalProvider(LocalDerbisPlayerBackdrop provides (if (immersiveArtworkDeck) meltBackdrop else stageBackdrop)) {
                        headerBlock()
                    }
                    if (track == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.emptyPlayer,
                                color = surfaces.contentMuted,
                                fontSize = 14.sp
                            )
                        }
                    } else if (immersiveArtworkDeck) {
                        // No square hero: art already lives behind everything; hold the controls
                        // low like the reference so the fold of the art stays visible.
                        if (fitsViewport) {
                            Spacer(modifier = Modifier.weight(1f))
                        } else {
                            Spacer(modifier = Modifier.height(scrollingArtworkHeight))
                        }
                        controlsBlock(track)
                    } else {
                        val stageSpacing = if (compactPlayer) DerbisPlayerDesign.SpaceMd else DerbisPlayerDesign.SpaceXl
                        stageBlock(
                            track,
                            if (fitsViewport) {
                                Modifier
                                    .weight(1f)
                                    .padding(top = stageSpacing - DerbisPlayerDesign.SpaceXs, bottom = stageSpacing)
                            } else {
                                Modifier
                                    .height(scrollingArtworkHeight)
                                    .padding(vertical = DerbisPlayerDesign.SpaceMd)
                            },
                            null
                        )
                        controlsBlock(track)
                    }
                }
                }
            }
        }

        if (videoFullscreen &&
            state.isVideoMode &&
            track != null &&
            track.videoUrl.isNotBlank() &&
            videoSurfaceContent != null
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .zIndex(100f)
            ) {
                val zoom = videoTransform.value
                videoSurfaceContent(
                    track,
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom.scale
                            scaleY = zoom.scale
                            translationX = zoom.offsetX
                            translationY = zoom.offsetY
                        }
                )
                if (gestureLayerContent != null) {
                    gestureLayerContent(
                        track,
                        PlayerGestureConfig(
                            trackId = track.id,
                            settings = state.interfaceSettings,
                            playbackSpeed = state.playbackSpeed,
                            environment = PlayerGestureEnvironment(
                                activity = playerActivity,
                                audioManager = audioManager,
                                brightnessLabel = strings.brightness,
                                volumeLabel = strings.volume,
                                rightToLeft = rightToLeft
                            )
                        ),
                        PlayerGestureMediaActions(
                            seekBy = { delta ->
                                viewModel.seekBy(delta)
                                hapticFeedback.perform(DerbisHapticAction.TrackSwipe)
                                mediaSeekFeedbackMs = delta
                                mediaSeekFeedbackEvent += 1
                            },
                            togglePlay = viewModel::togglePlay,
                            next = viewModel::next,
                            previous = viewModel::previous,
                            swipeOffset = { offset -> swipe.follow(track.id, offset) },
                            swipeSettled = { committed -> swipe.release(committed, carry = false) },
                            temporarySpeed = viewModel::setTemporaryPlaybackSpeed
                        ),
                        PlayerGestureUiActions(
                            feedback = { message ->
                                gestureFeedback = message
                                gestureFeedbackEvent += 1
                            },
                            haptic = {
                                hapticFeedback.perform(DerbisHapticAction.TrackSwipe)
                            },
                            toggleFavorite = { viewModel.toggleFavorite(track) },
                            openQueue = viewModel::openQueue,
                            openLyrics = viewModel::openLyrics,
                            collapse = collapseActions
                        ),
                        videoTransform,
                        Modifier
                            .matchParentSize()
                            .zIndex(101f)
                    )
                }
                PlayerGlassIconButton(
                    icon = Icons.Rounded.CloseFullscreen,
                    contentDescription = strings.exitImmersive,
                    size = DerbisPlayerDesign.MinimumTouchTarget,
                    iconSize = 22.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .derbisSafeTopPadding()
                        .padding(top = DerbisPlayerDesign.SpaceSm, end = DerbisPlayerDesign.SpaceSm)
                        .zIndex(102f),
                    onClick = { videoFullscreen = false }
                )
            }
        }

        val captionWriters = creditWriters?.takeIf { it.first == track?.id }?.second.orEmpty()
        AnimatedVisibility(
            // Apple Music 13 keeps the upper artwork area clean; credits remain available from
            // the player actions instead of floating as a written-by overlay.
            visible = captionWriters.isNotEmpty() &&
                !liveRadio &&
                !appleMusicPlayer &&
                !appleMusicImmersive &&
                !state.isVideoMode &&
                playerPane != DerbisPlayerPane.SideBySide &&
                deckLayout != PlayerDeckLayout.Pulse &&
                // Same rule on the glass player, whichever deck is selected.
                !DerbisIsLiquidGlass,
            enter = fadeIn(tween(if (animated) CreditsCaptionRevealMs else 0)),
            exit = fadeOut(tween(if (animated) CreditsCaptionRevealMs / 2 else 0)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .derbisSafeTopPadding()
                .padding(
                    end = gutter,
                    top = DerbisPlayerDesign.MinimumTouchTarget + DerbisPlayerDesign.SpaceLg
                )
                .zIndex(24f)
        ) {
            PlayerCreditsCaption(
                heading = strings.trackCreditsCopy().writtenBy,
                names = captionWriters,
                contentDescription = strings.trackCreditsCopy().title,
                surfaces = surfaces,
                onClick = { showTrackCredits = true }
            )
        }

        if (showTopArtistCluster) {
            PlayerTopArtistCluster(
                artists = playerArtistHits,
                surfaces = surfaces,
                contentDescription = strings.openArtist,
                onClick = { showArtistPicker = true },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .derbisSafeTopPadding()
                    .padding(
                        start = gutter,
                        top = DerbisPlayerDesign.MinimumTouchTarget + DerbisPlayerDesign.SpaceLg
                    )
                    .zIndex(24f)
            )
        }

        if (showActions && track != null) {
            val sheetActions = playerSheetActions(
                track = track,
                state = state,
                strings = strings,
                onAddToPlaylist = { onOpenPlaylistDialog?.invoke(track) },
                onStartRadio = {
                    viewModel.startSongRadio()
                    viewModel.openQueue()
                    hapticFeedback.perform(DerbisHapticAction.Confirm)
                },
                onShare = {
                    showActions = false
                    showTrackStoryShare = true
                },
                onOpenJam = {
                    showActions = false
                    viewModel.openJam()
                },
                onSleepTimer = viewModel::openSleepTimer,
                onSpeed = viewModel::cycleSpeed,
                onNormalization = viewModel::toggleAudioNormalization,
                onAudioOutput = {
                    showActions = false
                    showAudioRouteCenter = true
                },
                onAudioSettings = viewModel::openAudioQualityPanel,
                onTechnicalAudioInfo = {
                    showActions = false
                    showTechnicalAudioInfo = true
                },
                onTrackCredits = {
                    showActions = false
                    showTrackCredits = true
                },
                onRefreshMotionArtwork = {
                    showActions = false
                    viewModel.refreshCurrentMotionArtwork()
                    hapticFeedback.perform(DerbisHapticAction.Confirm)
                },
                onAmbient = viewModel::openAmbient,
                onOpenArtist = {
                    if (playerArtistHits.size > 1) {
                        openArtistPickerAfterActions = true
                    } else {
                        viewModel.openArtist(track)
                    }
                }
            ) + if (DerbisIsAppleMusic) {
                // Reference chrome has only favorite/More; retain the missing dock controls here.
                dockActionsFor(track).map { action ->
                    PlayerSheetAction("apple-skin-${action.key}", action.icon, action.label,
                        onClick = { showActions = false; action.onClick() },
                        value = action.stateDescription, active = action.active,
                        busy = action.busy, enabled = action.enabled && !action.busy)
                } + listOf(
                    PlayerSheetAction("apple-skin-shuffle", Icons.Rounded.Shuffle, strings.shuffle,
                        onClick = viewModel::toggleShuffle, active = state.shuffleEnabled),
                    PlayerSheetAction("apple-skin-repeat", Icons.Rounded.Repeat, strings.repeat,
                        onClick = viewModel::toggleRepeat, value = state.repeatMode.name,
                        active = state.repeatMode != com.yasuda.derbis.domain.RepeatMode.Off)
                ) + PlayerSheetAction("apple-skin-output", Icons.AutoMirrored.Rounded.VolumeUp, strings.systemPlayerCopy().outputTitle,
                    onClick = { showActions = false; showAudioRouteCenter = true })
            } else if (DerbisIsSpotify || DerbisIsTidal) {
                // TIDAL's compact footer and Classic's below-lyrics space belongs to the artist card. Preserve the
                // removed dock's unique actions in More; lyrics/queue already have controls.
                dockActionsFor(track).filter { it.key == "visual-mode" || it.key == "download" }.map { action ->
                    PlayerSheetAction(
                        key = "classic-${action.key}", icon = action.icon, label = action.label,
                        value = action.stateDescription, active = action.active, busy = action.busy,
                        enabled = action.enabled && !action.busy,
                        onClick = { showActions = false; action.onClick() },
                    )
                }
            } else emptyList()
            PlayerActionsSheet(
                track = track,
                artworkUrl = artworkUrl,
                surfaces = surfaces,
                animated = animated,
                actions = sheetActions,
                onDismiss = {
                    showActions = false
                    if (openArtistPickerAfterActions) {
                        openArtistPickerAfterActions = false
                        showArtistPicker = true
                    }
                },
                engagementContent = if (engagementContent != null && !liveRadio) {
                    { engagementContent(track) }
                } else {
                    null
                },
                discoverContent = if (similarSongsContent != null && !liveRadio) {
                    { similarSongsContent(track) }
                } else {
                    null
                }
            )
        }

        if (showArtistPicker && track != null) {
            PlayerArtistPickerSheet(
                track = track,
                artists = playerArtistHits,
                title = strings.openArtist,
                surfaces = surfaces,
                animated = animated,
                onArtistClick = { artistIndex ->
                    showArtistPicker = false
                    playerArtistHits.getOrNull(artistIndex)?.let(viewModel::openArtist)
                        ?: viewModel.openArtist(track, artistIndex)
                },
                onDismiss = { showArtistPicker = false }
            )
        }

        if (showTechnicalAudioInfo && track != null) {
            TechnicalAudioInfoSheet(
                track = track,
                audioSettings = state.audioSettings,
                audioNormalization = state.audioNormalization,
                onDismiss = { showTechnicalAudioInfo = false }
            )
        }

        if (showTrackCredits && track != null && !track.isLiveRadio()) {
            TrackCreditsSheet(
                track = track,
                artworkUrl = artworkUrl,
                artists = playerArtistHits,
                animated = animated,
                loadCredits = viewModel::trackCredits,
                onOpenArtist = { artistIndex ->
                    showTrackCredits = false
                    playerArtistHits.getOrNull(artistIndex)?.let(viewModel::openArtist)
                        ?: viewModel.openArtist(track, artistIndex)
                },
                onDismiss = { showTrackCredits = false }
            )
        }

        if (showAudioRouteCenter && track != null && !state.isVideoMode) {
            AudioRouteCenterSheet(
                surfaces = surfaces,
                animated = animated,
                playing = state.isPlaying,
                onDismiss = { showAudioRouteCenter = false }
            )
        }

        if (showTrackStoryShare && track != null) {
            TrackStoryShareSheet(
                track = track,
                currentPositionMs = state.positionMs,
                durationMs = state.durationMs,
                onOpenJam = {
                    showTrackStoryShare = false
                    viewModel.openJam()
                },
                onDismiss = { showTrackStoryShare = false }
            )
        }

        val removalTrackId = downloadRemovalTrackId
        if (removalTrackId != null && (track?.id != removalTrackId || removalTrackId !in state.downloadedTrackIds)) {
            SideEffect { downloadRemovalTrackId = null }
        }
        if (removalTrackId != null && track?.id == removalTrackId && removalTrackId in state.downloadedTrackIds) {
            PlayerRemoveDownloadDialog(
                title = strings.removeDownloadPrompt,
                cancelLabel = strings.cancel,
                removeLabel = strings.remove,
                onDismiss = { downloadRemovalTrackId = null },
                onConfirm = {
                    downloadRemovalTrackId = null
                    viewModel.deleteTrackDownload(removalTrackId)
                }
            )
        }

        if (showDeck && track != null && !state.isVideoMode) {
            PlayerDeckSheet(
                track = track,
                artworkUrl = artworkUrl,
                selected = selectedVisualMode,
                surfaces = surfaces,
                accent = heroTone,
                animated = animated,
                onSelect = { mode ->
                    if (mode != selectedVisualMode) {
                        viewModel.setPlayerVisualMode(mode)
                        hapticFeedback.perform(DerbisHapticAction.Confirm)
                    }
                },
                onDismiss = { showDeck = false }
            )
        }

        playlistDialogContent?.invoke()
    }
    }
}

@Composable
private fun PlayerSourceEyebrow(
    label: String,
    source: String,
    surfaces: PlayerSurfaceTokens,
    appleMusic: Boolean = false
) {
    if (appleMusic) {
        // Reference top bar: one calm, sentence-case context label, no caps stack.
        Text(
            text = source.lowercase().replaceFirstChar { it.titlecase() },
            color = surfaces.content,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        return
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            color = surfaces.contentFaint,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = source,
            color = surfaces.contentMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.2.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlayerLiveRadioMetadata(
    track: Track,
    station: RadioStation?,
    animated: Boolean,
    nowPlaying: String,
    liveLabel: String,
    details: String,
    surfaces: PlayerSurfaceTokens,
    compact: Boolean
) {
    val context = LocalContext.current
    val factory = remember(context.applicationContext) { LiveRadioViewModel.factory(context.applicationContext) }
    val radioViewModel: LiveRadioViewModel = composeViewModel(key = "derbis-live-radio", factory = factory)
    val radioState by radioViewModel.state.collectAsStateWithLifecycle()
    val strings = LocalDerbisStrings.current
    LaunchedEffect(station?.uuid) { radioViewModel.refreshFavorites() }
    val titleSize = if (compact) 22.sp else 26.sp
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DerbisPlayerDesign.SpaceXs)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = track.title,
                color = surfaces.content,
                fontSize = titleSize,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (station != null) {
                val favorite = radioState.favorites.any { it.uuid.equals(station.uuid, ignoreCase = true) }
                PlayerFavoriteButton(
                    trackId = track.id,
                    isFavorite = favorite,
                    surfaces = surfaces,
                    label = if (favorite) strings.removeFromFavorites else strings.addToFavorites,
                    animated = animated,
                    onToggle = { radioViewModel.toggleFavorite(station) }
                )
            }
        }
        Text(
            text = nowPlaying.ifBlank { liveLabel },
            color = if (nowPlaying.isBlank()) surfaces.activeContent else surfaces.contentMuted,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (details.isNotBlank()) {
            Text(
                text = details,
                color = surfaces.contentFaint,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PlayerLiveRadioTransport(
    isPlaying: Boolean,
    isResolving: Boolean,
    surfaces: PlayerSurfaceTokens,
    compact: Boolean,
    animated: Boolean,
    strings: DerbisStrings,
    onStop: () -> Unit,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (compact) DerbisPlayerDesign.TransportHeightCompact else DerbisPlayerDesign.TransportHeight),
        horizontalArrangement = Arrangement.spacedBy(DerbisPlayerDesign.TransportGap)
    ) {
        PlayerSegmentButton(
            position = DerbisSegment.Leading,
            weight = 1f,
            container = surfaces.control,
            innerCorner = DerbisPlayerDesign.TransportInnerCorner,
            contentDescription = strings.close,
            animated = animated,
            outline = surfaces.segmentOutline,
            onClick = onStop
        ) {
            PlayerIcon(Icons.Rounded.Stop, surfaces.content, Modifier.size(DerbisPlayerDesign.TransportGlyph))
        }
        PlayerSegmentButton(
            position = DerbisSegment.Trailing,
            weight = 2f,
            container = surfaces.hero,
            innerCorner = DerbisPlayerDesign.TransportInnerCorner,
            contentDescription = if (isPlaying) strings.pause else strings.play,
            animated = animated,
            enabled = !isResolving,
            haptic = DerbisHapticAction.Transport,
            onClick = onToggle
        ) {
            PlayerIcon(
                icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                tint = surfaces.heroContent,
                modifier = Modifier.size(DerbisPlayerDesign.TransportPlayGlyph)
            )
        }
    }
}

private fun playerDockActions(
    strings: DerbisStrings,
    visualMode: PlayerVisualMode,
    presentedMode: PlayerVisualMode,
    showLyrics: Boolean,
    videoMode: Boolean,
    isDownloaded: Boolean,
    isExporting: Boolean,
    onLyrics: () -> Unit,
    onQueue: () -> Unit,
    onOpenDeck: () -> Unit,
    onDownload: () -> Unit
): List<PlayerDockAction> {
    return buildList {
        add(
            PlayerDockAction(
                key = "lyrics",
                icon = Icons.AutoMirrored.Rounded.Subject,
                label = strings.lyrics,
                active = showLyrics,
                onClick = onLyrics
            )
        )
        add(
            PlayerDockAction(
                key = "queue",
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                label = strings.queue,
                onClick = onQueue
            )
        )
        if (!videoMode) {
            add(
                PlayerDockAction(
                    key = "visual-mode",
                    icon = visualModeIcon(presentedMode),
                    label = if (DerbisSkinManagesLayout) DerbisSkinLabel else visualModeLabel(strings),
                    stateDescription = if (DerbisSkinManagesLayout) DerbisSkinLabel else visualModeStateDescription(visualMode, strings),
                    active = presentedMode != PlayerVisualMode.Artwork,
                    toggle = false,
                    onClick = onOpenDeck
                )
            )
        }
        add(
            PlayerDockAction(
                key = "download",
                icon = if (isDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                label = when {
                    isExporting -> strings.downloadInProgress
                    isDownloaded -> strings.downloaded
                    else -> strings.download
                },
                active = isDownloaded || isExporting,
                busy = isExporting,
                onClick = onDownload
            )
        )
    }
}

@Composable
private fun PlayerRemoveDownloadDialog(
    title: String,
    cancelLabel: String,
    removeLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
        title = { Text(title, textAlign = TextAlign.Center) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(removeLabel, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(cancelLabel) } }
    )
}

private fun canvasBackdropPaletteMatches(
    palette: MotionBackdropPalette?,
    motionEnabled: Boolean,
    motionBackdropVisible: Boolean,
    activeIdentity: String?
): Boolean {
    val presentationActive = motionEnabled && motionBackdropVisible
    val identityMatches = activeIdentity != null && palette?.identityKey == activeIdentity
    return presentationActive && identityMatches
}

private fun Track.isLocalMotionArtworkTrack(): Boolean {
    if (source.equals("Offline", ignoreCase = true)) return true
    val cleanStreamUrl = streamUrl.trim()
    return cleanStreamUrl.startsWith("content://", ignoreCase = true) ||
        cleanStreamUrl.startsWith("file://", ignoreCase = true)
}

private fun playerSheetActions(
    track: Track,
    state: DerbisUiState,
    strings: DerbisStrings,
    onAddToPlaylist: () -> Unit,
    onStartRadio: () -> Unit,
    onShare: () -> Unit,
    onOpenJam: () -> Unit,
    onSleepTimer: () -> Unit,
    onSpeed: () -> Unit,
    onNormalization: () -> Unit,
    onAudioOutput: () -> Unit,
    onAudioSettings: () -> Unit,
    onTechnicalAudioInfo: () -> Unit,
    onTrackCredits: () -> Unit,
    onRefreshMotionArtwork: () -> Unit,
    onAmbient: () -> Unit,
    onOpenArtist: () -> Unit
): List<PlayerSheetAction> {
    val sleepActive = state.sleepTimerMinutes > 0 || state.sleepTimerEndOfTrack
    val sleepAction = PlayerSheetAction(
        key = "sleep",
        icon = Icons.Rounded.Bedtime,
        label = strings.sleepTimer,
        value = when {
            state.sleepTimerEndOfTrack -> strings.sleepTimerEndOfTrack
            state.sleepTimerMinutes > 0 -> strings.formatSleepTimerMinutes(state.sleepTimerMinutes)
            else -> null
        },
        active = sleepActive,
        onClick = onSleepTimer
    )
    val audioOutputAction = if (
        playerAudioRoutePlacement(
            isVideoMode = state.isVideoMode,
            hasTrack = true
        ) == PlayerAudioRoutePlacement.Overflow
    ) {
        PlayerSheetAction(
            key = "audio-output",
            icon = Icons.AutoMirrored.Rounded.VolumeUp,
            label = strings.systemPlayerCopy().outputTitle,
            onClick = onAudioOutput
        )
    } else {
        null
    }
    val audioAction = PlayerSheetAction(
        key = "audio",
        icon = Icons.Rounded.Tune,
        label = strings.audioQuality,
        onClick = onAudioSettings
    )
    val technicalAudioAction = PlayerSheetAction(
        key = "technical-audio-info",
        icon = Icons.Rounded.Info,
        label = strings.technicalAudioInfoCopy().title,
        onClick = onTechnicalAudioInfo
    )
    val ambientAction = PlayerSheetAction(
        key = "ambient",
        icon = Icons.Rounded.Nightlight,
        label = strings.ambientMode,
        onClick = onAmbient
    )
    val refreshMotionArtworkAction = if (
        state.animationsEnabled &&
        state.motionArtworkEnabled &&
        !state.isVideoMode &&
        !track.isLocalMotionArtworkTrack()
    ) {
        PlayerSheetAction(
            key = "refresh-motion-artwork",
            icon = Icons.Rounded.Refresh,
            label = strings.motionArtwork,
            value = strings.exploreSamplesRetry,
            onClick = onRefreshMotionArtwork
        )
    } else {
        null
    }
    if (track.isLiveRadio()) {
        return listOfNotNull(
            sleepAction,
            audioOutputAction,
            audioAction,
            technicalAudioAction,
            ambientAction
        )
    }

    val canStartRadio = !state.jam.isActive || state.jam.isHost
    return listOfNotNull(
        PlayerSheetAction(
            key = "playlist",
            icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
            label = strings.addToPlaylist,
            onClick = onAddToPlaylist
        ),
        PlayerSheetAction(
            key = "radio",
            icon = Icons.Rounded.Radio,
            label = strings.startRadio,
            enabled = canStartRadio,
            onClick = onStartRadio
        ),
        PlayerSheetAction(
            key = "share",
            icon = Icons.Rounded.Share,
            label = strings.share,
            onClick = onShare
        ),
        PlayerSheetAction(
            key = "listen_together",
            icon = ModernListenTogetherVector,
            label = strings.jamListenTogether,
            onClick = onOpenJam
        ),
        sleepAction,
        PlayerSheetAction(
            key = "speed",
            icon = Icons.Rounded.Speed,
            label = strings.tempo,
            value = "${formatPlaybackSpeed(state.playbackSpeed)}x",
            active = state.playbackSpeed != 1f,
            keepsSheetOpen = true,
            onClick = onSpeed
        ),
        PlayerSheetAction(
            key = "normalization",
            icon = Icons.AutoMirrored.Rounded.VolumeUp,
            label = strings.normalizationShort,
            active = state.audioNormalization,
            toggle = true,
            keepsSheetOpen = true,
            onClick = onNormalization
        ),
        audioOutputAction,
        audioAction,
        PlayerSheetAction(
            key = "track-credits",
            icon = Icons.Rounded.Groups,
            label = strings.trackCreditsCopy().title,
            onClick = onTrackCredits
        ),
        technicalAudioAction,
        refreshMotionArtworkAction,
        ambientAction,
        PlayerSheetAction(
            key = "artist",
            icon = Icons.Rounded.Person,
            label = strings.openArtist,
            onClick = onOpenArtist
        )
    )
}

internal fun formatPlaybackSpeed(speed: Float): String =
    if (speed % 1f == 0f) speed.toInt().toString() else speed.toString().trimEnd('0').trimEnd('.')

private fun shareTrack(context: Context, track: Track, strings: DerbisStrings) {
    val videoId = PlaybackSourceIdentity.sourceVideoId(track)
    val text = buildString {
        append(track.title)
        if (track.artist.isNotBlank()) append(" — ").append(track.artist)
        if (videoId.isNotBlank()) {
            append("\nhttps://derbis-web.vercel.app/t/").append(videoId)
        }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "${track.title} — ${track.artist}")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, strings.shareSong))
}

internal fun visualModeLabel(strings: DerbisStrings): String =
    strings.playerVisualMode

internal fun visualModeStateDescription(
    mode: PlayerVisualMode,
    strings: DerbisStrings
): String = when (mode) {
    PlayerVisualMode.Artwork -> strings.playerVisualModeArtwork
    PlayerVisualMode.CanvasCard -> strings.playerVisualModeCanvasCard
    PlayerVisualMode.AppleMusic13 -> strings.playerDeckAppleMusic13
    PlayerVisualMode.TidalMusic -> strings.playerDeckTidalMusic
    PlayerVisualMode.Pulse -> strings.playerDeckPulse
    PlayerVisualMode.Flow -> strings.playerDeckFlow
    PlayerVisualMode.Frost -> strings.playerDeckFrost
    PlayerVisualMode.DerbisOne -> strings.playerDeckDerbisOne
    PlayerVisualMode.Vinyl -> strings.playerDeckVinyl
}

internal fun visualModeIcon(mode: PlayerVisualMode): ImageVector = when (mode) {
    PlayerVisualMode.Artwork -> Icons.Rounded.Image
    PlayerVisualMode.CanvasCard -> Icons.Rounded.AutoAwesome
    PlayerVisualMode.AppleMusic13 -> Icons.Rounded.Album
    PlayerVisualMode.TidalMusic -> Icons.Rounded.GraphicEq
    PlayerVisualMode.Pulse -> Icons.Rounded.GraphicEq
    PlayerVisualMode.Flow -> Icons.Rounded.Waves
    PlayerVisualMode.Frost -> Icons.Rounded.BlurOn
    PlayerVisualMode.DerbisOne -> Icons.Rounded.Circle
    PlayerVisualMode.Vinyl -> Icons.Rounded.MusicNote
}

@Composable
private fun PlayerGestureFeedbackPill(text: String, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = text.isNotBlank(),
        modifier = modifier,
        enter = fadeIn(animationSpec = tween(110)),
        exit = fadeOut(animationSpec = tween(180))
    ) {
        Surface(
            color = Color.Black.copy(alpha = 0.74f),
            border = BorderStroke(DerbisPlayerDesign.Hairline, Color.White.copy(alpha = 0.16f)),
            shape = CircleShape
        ) {
            Text(
                text = text,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
            )
        }
    }
}

/**
 * Hosts the Flow studio chip bar under the transport, including the sleep-timer label that has to
 * tick on its own clock without recomposing the whole deck.
 */
@Composable
private fun StudioChipsSlot(
    state: DerbisUiState,
    strings: com.yasuda.derbis.ui.i18n.DerbisStrings,
    accent: Color,
    accentContent: Color,
    compact: Boolean,
    onToggleEndless: () -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleKaraoke: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenSimilarSongs: () -> Unit,
    onOpenAudioStudio: () -> Unit
) {
    val deadline = state.sleepTimerDeadlineElapsedRealtimeMs
    var tickMs by remember(deadline) { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(deadline) {
        while (deadline > 0L) {
            tickMs = SystemClock.elapsedRealtime()
            if (tickMs >= deadline) break
            delay(1_000L)
        }
    }
    val sleepLabel = when {
        state.sleepTimerEndOfTrack -> strings.sleepTimerEndOfTrack
        deadline > 0L -> {
            val remainingMs = (deadline - tickMs).coerceAtLeast(0L)
            val minutes = ((remainingMs + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
            "${minutes}m"
        }
        else -> null
    }
    PlayerStudioChipBar(
        radioEnabled = state.radioEnabled,
        playbackSpeed = state.playbackSpeed,
        karaokeMode = state.audioSettings.karaokeMode,
        sleepTimerLabel = sleepLabel,
        accent = accent,
        accentContent = accentContent,
        onToggleEndless = onToggleEndless,
        onCycleSpeed = onCycleSpeed,
        onToggleKaraoke = onToggleKaraoke,
        onOpenSleepTimer = onOpenSleepTimer,
        onOpenSimilarSongs = onOpenSimilarSongs,
        onOpenAudioStudio = onOpenAudioStudio
    )
    Spacer(modifier = Modifier.height(if (compact) DerbisPlayerDesign.SpaceXs else DerbisPlayerDesign.SpaceSm))
}
