package com.yasuda.derbis.ui.player
import com.yasuda.derbis.ui.derbisSafeTopPadding
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import kotlin.math.abs
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.layout.layout


import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.yasuda.derbis.domain.RepeatMode
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.ui.components.DerbisLoadingIndicator
import com.yasuda.derbis.ui.components.DerbisPressScale
import com.yasuda.derbis.ui.components.PlayerControlLabels
import com.yasuda.derbis.ui.components.formatSeekbarMillis
import com.yasuda.derbis.ui.components.derbisPressable
import com.yasuda.derbis.ui.i18n.DerbisYouTubeMusicSkinStrings
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.rememberSpotifyCoverTone
import com.yasuda.derbis.ui.theme.YouTubeMusicDesign

@Composable
internal fun YouTubeMusicPlayerScene(
    track: Track, slots: PlayerDeckSlots, artworkCap: Dp, playing: Boolean,
    metadata: @Composable () -> Unit, transport: @Composable () -> Unit, modifier: Modifier = Modifier,
    canvas: AppleMusicCanvas? = null
) {
    BoxWithConstraints(modifier.fillMaxSize().background(Brush.verticalGradient(*YouTubeMusicDesign.playerGradient.toTypedArray()))) {
        val landscape = maxWidth > maxHeight
        val immersive = !landscape && canvas?.immersive == true
        val canvasAlpha by animateFloatAsState(if (immersive) 1f else 0f, label = "ytm-player-canvas-alpha")
        if (canvas != null && canvasAlpha > 0f) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = canvasAlpha }) {
                AppleMusicCanvasBackdrop(track, canvas, playing)
            }
        }
        val artwork: @Composable (Dp, Dp) -> Unit = { width, height ->
            Box(Modifier.size(width, height).testTag("youtube-player-artwork").graphicsLayer { alpha = 1f - canvasAlpha }) {
                if (!immersive) slots.stage(track, Modifier.fillMaxSize(), YouTubeMusicDesign.playerArtworkCorner)
            }
        }
        if (landscape) {
            YouTubeMusicLandscapeDeck(track, slots, minOf(maxHeight - 32.dp, artworkCap), artwork, metadata, transport)
        } else {
            YouTubeMusicPortraitDeck(track, slots, maxHeight, artworkCap, artwork, metadata, transport)
        }
    }
}

@Composable
private fun YouTubeMusicPortraitDeck(
    track: Track, slots: PlayerDeckSlots, viewportHeight: Dp, artworkCap: Dp, artwork: @Composable (Dp, Dp) -> Unit,
    metadata: @Composable () -> Unit, transport: @Composable () -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)).navigationBarsPadding()) {
        val availableHeight = maxHeight
        val artWidth = (maxWidth - 60.dp).coerceAtLeast(1.dp)
        val artHeight = minOf(viewportHeight * 0.41f, artworkCap).coerceAtLeast(1.dp)
        // Match the source's SpaceBetween column. Overflow at large text scrolls instead of
        // squeezing the artwork or hiding seek/transport. Insets belong to each reference slot.
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = availableHeight),
            verticalArrangement = Arrangement.SpaceBetween) {
            slots.header()
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { artwork(artWidth, artHeight) }
            Box(Modifier.padding(horizontal = 30.dp)) { metadata() }
            slots.engagement(track)
            slots.progress(PlayerProgressStyle.Classic)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { transport() }
            Spacer(Modifier.height(viewportHeight * 0.08f))
        }
    }
}

@Composable
private fun YouTubeMusicLandscapeDeck(
    track: Track, slots: PlayerDeckSlots, artworkSize: Dp, artwork: @Composable (Dp, Dp) -> Unit,
    metadata: @Composable () -> Unit, transport: @Composable () -> Unit
) {
    Box(Modifier.fillMaxSize().derbisSafeTopPadding().navigationBarsPadding().displayCutoutPadding()) {
        Row(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.fillMaxHeight().aspectRatio(1f, matchHeightConstraintsFirst = true), contentAlignment = Alignment.Center) {
                artwork(artworkSize, artworkSize)
            }
            Spacer(Modifier.width(24.dp))
            Column(
                Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(Modifier.padding(horizontal = 4.dp)) { slots.header() }
                metadata()
                slots.engagement(track)
                slots.progress(PlayerProgressStyle.Classic)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { transport() }
            }
        }
    }
}

@Composable
internal fun YouTubeMusicTransport(
    playing: Boolean, resolving: Boolean, shuffle: Boolean, repeat: RepeatMode,
    labels: PlayerControlLabels, onShuffle: () -> Unit, onPrevious: () -> Unit,
    onToggle: () -> Unit, onNext: () -> Unit, onRepeat: () -> Unit, modifier: Modifier = Modifier, compact: Boolean = false
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = if (compact) 48.dp else 56.dp)
            .testTag(if (compact) "youtube-compact-transport" else "youtube-player-transport"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        YouTubeMusicModeToggle(Icons.Rounded.Shuffle, labels.shuffle, shuffle, onShuffle)
        YouTubeMusicSkipButton(Icons.Rounded.SkipPrevious, labels.previous, onPrevious)
        Box(
            Modifier.size(if (compact) 40.dp else YouTubeMusicDesign.playerPlay).clip(CircleShape).background(Color.White)
                .derbisPressable(onClick = onToggle, role = Role.Button, pressedScale = DerbisPressScale.Control)
                .semantics { contentDescription = if (playing) labels.pause else labels.play },
            contentAlignment = Alignment.Center
        ) {
            if (resolving) DerbisLoadingIndicator(color = Color.Black, modifier = Modifier.size(32.dp))
            else Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(if (compact) 28.dp else 40.dp))
        }
        YouTubeMusicSkipButton(Icons.Rounded.SkipNext, labels.next, onNext)
        YouTubeMusicModeToggle(if (repeat == RepeatMode.One) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, labels.repeat, repeat != RepeatMode.Off, onRepeat)
    }
}

@Composable
private fun YouTubeMusicSkipButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).derbisPressable(onClick = onClick, role = Role.Button, pressedScale = DerbisPressScale.Control)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(YouTubeMusicDesign.playerSkip))
    }
}

@Composable
private fun YouTubeMusicModeToggle(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape)
            .toggleable(value = active, role = Role.Switch, onValueChange = { onClick() })
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = if (active) Color.White else Color.White.copy(alpha = 0.7f), modifier = Modifier.size(YouTubeMusicDesign.playerSide))
        if (active) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp).size(4.dp).clip(CircleShape).background(Color.White))
    }
}

/** Reference: 1dp track, 6dp thumb radius, 24dp track and 25dp timestamp insets.
 * No Material Slider defaults: its thumb gaps/padding did not share our custom track geometry.
 * bufferedMs remains API-compatible; the chosen reference has no separate buffer stripe.
 */
@Composable
internal fun YouTubeMusicSeekbar(positionMs: Long, bufferedMs: Long, durationMs: Long, onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier, trackId: String = "", showTimes: Boolean = true) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        var dragging by remember(trackId, durationMs) { mutableStateOf<Float?>(null) }
        val reported = youTubeSeekProgress(positionMs, durationMs)
        val callback by rememberUpdatedState(onSeek)
        val enabled = durationMs > 0L
        val current by rememberUpdatedState(dragging ?: reported)
        val seekLabel = LocalDerbisStrings.current.gestureActionSeek
        Column(modifier.fillMaxWidth()) {
            Canvas(Modifier.fillMaxWidth().height(48.dp).testTag("youtube-seek")
                .semantics {
                    contentDescription = seekLabel
                    progressBarRangeInfo = ProgressBarRangeInfo(current, 0f..1f)
                    if (!enabled) disabled()
                    setProgress { value ->
                        if (enabled && value.isFinite()) { callback(value.coerceIn(0f, 1f)); true } else false
                    }
                }
                .onKeyEvent { event ->
                    if (!enabled || event.type != KeyEventType.KeyDown) false
                    else when (event.key) {
                        Key.DirectionLeft -> { callback((current - 0.05f).coerceAtLeast(0f)); true }
                        Key.DirectionRight -> { callback((current + 0.05f).coerceAtMost(1f)); true }
                        else -> false
                    }
                }.focusable(enabled)
                .pointerInput(trackId, durationMs, enabled) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (!enabled) return@awaitEachGesture
                        var seeking = false
                        try {
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                                    ?: break
                                if (change.isConsumed) break
                                val delta = change.position - down.position
                                if (!seeking && change.pressed) {
                                    // Let the portrait page own vertical scrolling. Once horizontal
                                    // seeking starts, consume through UP and commit that final X.
                                    if (abs(delta.y) > viewConfiguration.touchSlop && abs(delta.y) > abs(delta.x)) break
                                    if (abs(delta.x) > viewConfiguration.touchSlop) seeking = true
                                }
                                val value = youTubeSeekFraction(change.position.x, size.width.toFloat(), 24.dp.toPx())
                                if (seeking) { change.consume(); dragging = value }
                                if (!change.pressed) {
                                    change.consume()
                                    callback(value)
                                    break
                                }
                            }
                        } finally { dragging = null }
                    }
                }) {
                val edge = 24.dp.toPx().coerceAtMost(size.width / 2)
                val end = size.width - edge
                val x = youTubeSeekThumbX(current, size.width, edge)
                val y = size.height / 2f
                drawLine(Color(0xFF9E9E9E), Offset(edge, y), Offset(end, y), strokeWidth = 1.dp.toPx())
                drawLine(Color.White, Offset(edge, y), Offset(x, y), strokeWidth = 1.dp.toPx())
                drawCircle(Color.White, radius = 6.dp.toPx(), center = Offset(x, y))
            }
            if (showTimes) Row(Modifier.fillMaxWidth().padding(horizontal = 25.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                val shown = dragging?.let { (durationMs * it).toLong() } ?: positionMs.coerceIn(0L, durationMs.coerceAtLeast(0L))
                Text(formatSeekbarMillis(shown), fontSize = 12.sp, lineHeight = 14.sp, color = Color.White)
                Text(formatSeekbarMillis(durationMs.coerceAtLeast(0L)), fontSize = 12.sp, lineHeight = 14.sp, color = Color.White)
            }
        }
    }
}
