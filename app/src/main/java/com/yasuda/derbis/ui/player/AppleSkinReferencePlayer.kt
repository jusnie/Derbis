package com.yasuda.derbis.ui.player

import androidx.compose.foundation.focusable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.ui.CoverImage
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.preferredPlayerArtworkUrl


/** Independent Apple SKIN scene. Apple Music 13's scene, tokens and deck selection are not used. */
@Composable
internal fun AppleSkinReferencePlayer(
    track: Track, playing: Boolean, resolving: Boolean, favorite: Boolean,
    playback: PlayerDeckPlayback, onCollapse: () -> Unit, onFavorite: () -> Unit,
    onMore: () -> Unit, onArtist: () -> Unit,
    onPrevious: () -> Unit, onTogglePlay: () -> Unit, onNext: () -> Unit,
    modifier: Modifier = Modifier,
    artworkModifier: Modifier = Modifier,
    notice: @Composable () -> Unit = {},
    video: (@Composable (Modifier) -> Unit)? = null
) {
    val strings = LocalDerbisStrings.current
    val url = remember(track.id, track.thumbnailUrl, track.largeThumbnailUrl) { preferredPlayerArtworkUrl(track) }
    val palette by rememberAppleSkinArtworkPalette(track.id, url)
    val field = remember(palette) { Brush.linearGradient(listOf(Color(palette.start), Color(palette.end)),
        start = Offset(0f, Float.POSITIVE_INFINITY), end = Offset(Float.POSITIVE_INFINITY, 0f)) }
    BoxWithConstraints(modifier.fillMaxSize().background(field).testTag("apple-skin-reference-player")) {
        val landscape = maxWidth > maxHeight
        val cover = 350.dp.coerceAtMost(if (landscape) maxHeight - 80.dp else maxWidth - 32.dp).coerceAtLeast(0.dp)
        // At reference size this is 60 + 350 + 60 + metadata + seek + transport.
        // Short displays scroll instead of clipping or shrinking accessible text.
        if (landscape) {
            Row(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(25.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(30.dp)) {
                ReferencePlayerArtwork(track, cover, video, artworkModifier)
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    ReferencePlayerControls(track, playing, resolving, favorite, playback, onFavorite, onMore, onArtist, onPrevious, onTogglePlay, onNext)
                    notice()
                }
            }
        } else {
            BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                val viewportHeight = maxHeight
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = viewportHeight),
                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(60.dp))
                    ReferencePlayerArtwork(track, cover, video, artworkModifier)
                    Spacer(Modifier.height(60.dp))
                    ReferencePlayerControls(track, playing, resolving, favorite, playback, onFavorite, onMore, onArtist, onPrevious, onTogglePlay, onNext)
                    notice()
                }
            }
        }

        Box(Modifier.align(Alignment.TopCenter).statusBarsPadding().size(width = 100.dp, height = 48.dp)
            .pointerInput(onCollapse) {
                var distance = 0f
                detectVerticalDragGestures(onDragStart = { distance = 0f },
                    onDragEnd = { if (distance > 48.dp.toPx()) onCollapse() }) { change, amount ->
                    change.consume(); distance += amount
                }
            }
            .clickable(role = Role.Button, onClickLabel = strings.close, onClick = onCollapse)
            .semantics { contentDescription = strings.close }, contentAlignment = Alignment.Center) {
            Box(Modifier.size(width = 48.dp, height = 5.dp).clip(CircleShape).background(Color.White))
        }
    }
}

@Composable
private fun ReferencePlayerArtwork(track: Track, size: androidx.compose.ui.unit.Dp, video: (@Composable (Modifier) -> Unit)?, modifier: Modifier) {
    val shape = RoundedCornerShape(10.dp)
    Box(modifier.size(size).shadow(10.dp, shape).clip(shape)) {
        if (video != null) video(Modifier.fillMaxSize()) else CoverImage(track, Modifier.fillMaxSize())
    }
}

@Composable
private fun ReferencePlayerControls(
    track: Track, playing: Boolean, resolving: Boolean, favorite: Boolean,
    playback: PlayerDeckPlayback, onFavorite: () -> Unit, onMore: () -> Unit, onArtist: () -> Unit,
    onPrevious: () -> Unit, onTogglePlay: () -> Unit, onNext: () -> Unit
) {
    val strings = LocalDerbisStrings.current
    val metadataLines = if (LocalDensity.current.fontScale > 1.3f) 2 else 1
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(start = 25.dp, end = 22.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(track.title, color = Color.White, fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold,
                    fontSize = 18.sp, lineHeight = 21.sp, maxLines = metadataLines, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                Text(track.artist, color = Color.White, fontFamily = FontFamily.Default, fontSize = 14.sp, lineHeight = 16.sp,
                    maxLines = metadataLines, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(role = Role.Button, onClickLabel = strings.openArtist, onClick = onArtist))
            }
            // Keep the reference's 33 + 5 + 29 visual group. Compose expands the
            // clickable hit regions without inserting two 48dp layout boxes.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Stars, strings.favorites, tint = if (favorite) Color.White else Color(0xDFE4E4E4),
                    modifier = Modifier.size(33.dp).clickable(role = Role.Button, onClick = onFavorite).semantics {
                        stateDescription = if (favorite) strings.favorites else strings.addToFavorites
                    })
                Spacer(Modifier.width(5.dp))
                Box(Modifier.size(29.dp).clip(CircleShape).background(Color(0x9E888888))
                    .clickable(role = Role.Button, onClick = onMore), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.MoreHoriz, strings.more, tint = Color.White, modifier = Modifier.size(29.dp))
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            AppleSkinReferenceSeekbar(track.id, playback.positionMs, playback.durationMs, playback.onSeek, Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                ReferencePlayerTime(appleSkinPlayerTime(playback.positionMs))
                ReferencePlayerTime(appleSkinPlayerTime((playback.durationMs - playback.positionMs).coerceAtLeast(0L)))
            }
            Spacer(Modifier.height(30.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                ReferenceTransportButton(Icons.Rounded.FastRewind, strings.previous, onPrevious)
                Box(Modifier.size(86.dp), contentAlignment = Alignment.Center) {
                    if (resolving) CircularProgressIndicator(Modifier.size(38.dp), color = Color.White)
                    else ReferenceTransportButton(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        if (playing) strings.pause else strings.play, onTogglePlay)
                }
                ReferenceTransportButton(Icons.Rounded.FastForward, strings.next, onNext)
            }
        }
    }
}

@Composable
private fun ReferenceTransportButton(icon: ImageVector, label: String, action: () -> Unit) {
    IconButton(onClick = action, modifier = Modifier.size(86.dp)) {
        Icon(icon, label, tint = Color.White, modifier = Modifier.size(70.dp))
    }
}

@Composable
private fun ReferencePlayerTime(value: String) {
    Text(value, color = Color.White, fontFamily = FontFamily.Default, fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold)
}

internal fun appleSkinPlayerTime(milliseconds: Long): String {
    val seconds = milliseconds.coerceAtLeast(0L) / 1000L
    return "${seconds / 60L}:${(seconds % 60L).toString().padStart(2, '0')}"
}

internal fun appleSkinSeekFraction(x: Float, width: Float): Float =
    if (!x.isFinite() || !width.isFinite() || width <= 0f) 0f else (x / width).coerceIn(0f, 1f)

/** A five-dp track with no thumb, including while dragging; no Apple Music 13 seek code reused. */
@Composable
internal fun AppleSkinReferenceSeekbar(
    trackId: String, positionMs: Long, durationMs: Long, onSeek: (Float) -> Unit, modifier: Modifier = Modifier
) {
    val seekLabel = LocalDerbisStrings.current.gestureActionSeek
    val reported = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    var drag by remember(trackId) { mutableStateOf<Float?>(null) }
    val callback by rememberUpdatedState(onSeek)
    val current by rememberUpdatedState(drag ?: reported)
    val enabled = durationMs > 0L
    Canvas(modifier.height(20.dp).layout { measurable, constraints ->
        // Match the 20dp visual slider slot while keeping a 48dp gesture/semantics region.
        val touchHeight = 48.dp.roundToPx()
        val child = measurable.measure(constraints.copy(minHeight = touchHeight, maxHeight = touchHeight))
        val visualHeight = constraints.constrainHeight(20.dp.roundToPx())
        layout(child.width, visualHeight) { child.place(0, (visualHeight - touchHeight) / 2) }
    }.padding(horizontal = 24.dp).testTag("apple-skin-seek")
        .semantics {
            contentDescription = seekLabel
            progressBarRangeInfo = ProgressBarRangeInfo(drag ?: reported, 0f..1f)
            setProgress { value -> if (enabled) { callback(appleSkinSeekFraction(value, 1f)); true } else false }
        }
        .onKeyEvent { event ->
            if (!enabled || event.type != KeyEventType.KeyDown) false
            else when (event.key) {
                Key.DirectionLeft -> { callback((current - 0.05f).coerceAtLeast(0f)); true }
                Key.DirectionRight -> { callback((current + 0.05f).coerceAtMost(1f)); true }
                else -> false
            }
        }
        .focusable(enabled)
        .pointerInput(trackId, enabled) {
            detectTapGestures { offset -> if (enabled) callback(appleSkinSeekFraction(offset.x, size.width.toFloat())) }
        }
        .pointerInput(trackId, enabled) {
            detectHorizontalDragGestures(
                onDragStart = { if (enabled) drag = appleSkinSeekFraction(it.x, size.width.toFloat()) },
                onHorizontalDrag = { change, _ -> if (enabled) { change.consume(); drag = appleSkinSeekFraction(change.position.x, size.width.toFloat()) } },
                onDragEnd = { drag?.let { callback(it) }; drag = null }, onDragCancel = { drag = null })
        }) {
        val thickness = 5.dp.toPx()
        val y = (size.height - thickness) / 2f
        drawRoundRect(Color(0xFF505050), Offset(0f, y), Size(size.width, thickness), CornerRadius(thickness / 2))
        drawRoundRect(Color(0xFFE9E9E9), Offset(0f, y), Size(size.width * (drag ?: reported), thickness), CornerRadius(thickness / 2))
    }
}
