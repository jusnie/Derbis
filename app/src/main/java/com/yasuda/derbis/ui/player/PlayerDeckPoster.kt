package com.yasuda.derbis.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.ui.derbisSafeTopPadding
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.theme.DerbisMotion
import com.yasuda.derbis.ui.theme.DerbisPlayerDesign
import java.util.Locale

private val PosterStageCorner = 0.dp

@Composable
internal fun PlayerPosterDeck(
    track: Track,
    slots: PlayerDeckSlots,
    surfaces: PlayerSurfaceTokens,
    playback: PlayerDeckPlayback,
    lyrics: List<com.yasuda.derbis.domain.LyricLine>,
    lyricPositionMs: Long,
    accent: Color,
    isPlaying: Boolean,
    isResolving: Boolean,
    isFavorite: Boolean,
    animated: Boolean,
    compact: Boolean,
    scrollable: Boolean,
    gutter: Dp,
    onArtistClick: (Int) -> Unit,
    onToggleFavorite: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onMore: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenOutput: () -> Unit,
    modifier: Modifier = Modifier,
    headlineModifier: Modifier = Modifier
) {
    val strings = LocalDerbisStrings.current
    val stageTopTint = remember(accent) { lerp(Color(0xFF283640), accent, 0.30f) }
    val stageBottomTint = remember(accent) { lerp(Color(0xFF0B1116), accent, 0.14f) }
    val pastelAccent = remember(accent) { lerp(accent, Color.White, 0.52f) }
    val pillFill = remember(accent) { lerp(Color(0xFF2F404C), accent, 0.24f).copy(alpha = 0.72f) }

    val arcClipShape = remember {
        GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, h * 0.74f)
            quadraticTo(w * 0.56f, h * 0.96f, 0f, h * 0.98f)
            close()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to stageTopTint,
                    0.55f to stageTopTint,
                    1.0f to stageBottomTint
                )
            )
    ) {
        val artworkHeight = (maxHeight * if (compact) 0.42f else 0.46f).coerceIn(240.dp, 420.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(artworkHeight)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(arcClipShape)
                ) {
                    slots.stage(
                        track,
                        Modifier.fillMaxSize(),
                        PosterStageCorner
                    )
                    slots.gestures(track, Modifier.matchParentSize())
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp)
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.45f),
                                    1f to Color.Transparent
                                )
                            )
                    )
                }

                Box(
                    modifier = Modifier
                        .derbisSafeTopPadding()
                        .padding(start = gutter, end = gutter, top = DerbisPlayerDesign.SpaceXs)
                ) {
                    slots.header()
                }

                PosterArcScrubber(
                    progress = playback.fraction(),
                    positionMs = playback.positionMs,
                    durationMs = playback.duration,
                    accentColor = pastelAccent,
                    onSeek = playback.onSeek,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(112.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = gutter, vertical = 6.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PosterLyricStage(
                        activeLyric = playback.activeLyric,
                        lyrics = lyrics,
                        lyricPositionMs = lyricPositionMs,
                        lyricsLabel = playback.lyricsLabel,
                        onOpenLyrics = playback.onOpenLyrics,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(4.dp))

                    AnimatedContent(
                        targetState = track,
                        modifier = headlineModifier.fillMaxWidth(),
                        transitionSpec = { DerbisMotion.contentSwap(animated) },
                        contentKey = { it.id },
                        label = "poster-headline"
                    ) { shown ->
                        val isCurrent = shown.id == track.id
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = shown.title,
                                color = pastelAccent,
                                fontSize = if (compact) 23.sp else 27.sp,
                                lineHeight = if (compact) 26.sp else 30.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.semantics { heading() }
                            )
                            PlayerArtistText(
                                track = shown,
                                color = Color.White.copy(alpha = 0.72f),
                                style = TextStyle(
                                    fontSize = if (compact) 14.sp else 15.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                onClickLabel = strings.openArtist,
                                onArtistClick = onArtistClick,
                                enabled = isCurrent
                            )
                            val eyebrow = playerDeckAlbumEyebrow(shown)
                            if (eyebrow.isNotBlank()) {
                                Text(
                                    text = eyebrow,
                                    color = pastelAccent.copy(alpha = 0.85f),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    PosterRailButton(
                        icon = Icons.Rounded.MoreHoriz,
                        contentDescription = strings.more,
                        containerColor = pillFill,
                        iconTint = pastelAccent,
                        onClick = onMore
                    )
                    PosterRailButton(
                        icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = strings.favoritesPlain,
                        containerColor = pillFill,
                        iconTint = if (isFavorite) pastelAccent else Color.White.copy(alpha = 0.88f),
                        onClick = onToggleFavorite
                    )
                    PosterRailButton(
                        icon = Icons.Rounded.FastRewind,
                        contentDescription = strings.previous,
                        containerColor = pillFill,
                        iconTint = pastelAccent,
                        onClick = onPrevious
                    )
                    PosterPlayPauseButton(
                        isPlaying = isPlaying,
                        isResolving = isResolving,
                        contentDescription = if (isPlaying) strings.pause else strings.play,
                        containerColor = pillFill,
                        iconTint = pastelAccent,
                        onClick = onTogglePlay
                    )
                    PosterRailButton(
                        icon = Icons.Rounded.FastForward,
                        contentDescription = strings.next,
                        containerColor = pillFill,
                        iconTint = pastelAccent,
                        onClick = onNext
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = gutter)
                    .padding(top = 4.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PlayerLiveQualityBadge(
                    isPlaying = isPlaying,
                    tint = Color.White.copy(alpha = 0.88f),
                    containerColor = pillFill.copy(alpha = 0.55f),
                    borderColor = pastelAccent.copy(alpha = 0.30f)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = playback.onOpenLyrics) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = playback.lyricsLabel,
                            tint = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(onClick = onOpenOutput) {
                        Icon(
                            imageVector = Icons.Rounded.Cast,
                            contentDescription = strings.audioQuality,
                            tint = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(onClick = onOpenQueue) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = strings.queue,
                            tint = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PosterLyricStage(
    activeLyric: com.yasuda.derbis.domain.LyricLine?,
    lyrics: List<com.yasuda.derbis.domain.LyricLine>,
    lyricPositionMs: Long,
    lyricsLabel: String,
    onOpenLyrics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeIdx = remember(activeLyric, lyrics) {
        if (activeLyric == null) -1
        else lyrics.indexOfFirst { it.startMs == activeLyric.startMs && it.text == activeLyric.text }
    }
    val nextLines = remember(activeIdx, lyrics) {
        if (activeIdx >= 0) {
            lyrics.drop(activeIdx + 1)
                .filter { !it.isInstrumental && !it.isMetadata && it.text.isNotBlank() }
                .take(2)
        } else {
            emptyList()
        }
    }

    Column(
        modifier = modifier
            .clickable(role = Role.Button, onClick = onOpenLyrics)
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        val current = activeLyric?.takeIf { it.text.isNotBlank() }
        if (current != null) {
            if (current.words.isNotEmpty()) {
                val annotated = remember(current.words, lyricPositionMs) {
                    androidx.compose.ui.text.buildAnnotatedString {
                        current.words.forEachIndexed { idx, word ->
                            val isActiveWord = lyricPositionMs in word.startMs..word.endMs
                            val isSung = lyricPositionMs > word.endMs
                            val wordColor = when {
                                isActiveWord -> Color.White
                                isSung -> Color.White.copy(alpha = 0.94f)
                                else -> Color.White.copy(alpha = 0.40f)
                            }
                            val wordSize = if (isActiveWord) 27.sp else 23.sp
                            pushStyle(
                                androidx.compose.ui.text.SpanStyle(
                                    color = wordColor,
                                    fontSize = wordSize,
                                    fontWeight = FontWeight.Black,
                                    shadow = if (isActiveWord) {
                                        androidx.compose.ui.graphics.Shadow(
                                            color = Color.White.copy(alpha = 0.55f),
                                            blurRadius = 18f
                                        )
                                    } else null
                                )
                            )
                            append(word.text)
                            pop()
                            if (idx < current.words.lastIndex) append(" ")
                        }
                    }
                }
                Text(
                    text = annotated,
                    style = TextStyle(
                        lineHeight = 30.sp,
                        letterSpacing = (-0.6).sp,
                        lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
                            alignment = androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
                            trim = androidx.compose.ui.text.style.LineHeightStyle.Trim.Both
                        )
                    ),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = current.text,
                    color = Color.White,
                    style = TextStyle(
                        fontSize = 25.sp,
                        lineHeight = 29.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.6).sp,
                        shadow = androidx.compose.ui.graphics.Shadow(
                            color = Color.White.copy(alpha = 0.42f),
                            blurRadius = 16f
                        ),
                        lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
                            alignment = androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
                            trim = androidx.compose.ui.text.style.LineHeightStyle.Trim.Both
                        )
                    ),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (current.romanized.isNotBlank()) {
                Text(
                    text = current.romanized,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (current.translated.isNotBlank() && current.translated != current.romanized) {
                Text(
                    text = current.translated,
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            nextLines.forEachIndexed { idx, upcoming ->
                Text(
                    text = upcoming.text,
                    color = Color.White.copy(alpha = if (idx == 0) 0.40f else 0.24f),
                    fontSize = if (idx == 0) 20.sp else 18.sp,
                    lineHeight = if (idx == 0) 23.sp else 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Text(
                text = lyricsLabel,
                color = Color.White.copy(alpha = 0.42f),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PosterArcScrubber(
    progress: Float,
    positionMs: Long,
    durationMs: Long,
    accentColor: Color,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(progress) }
    val shownFraction = (if (dragging) dragFraction else progress).coerceIn(0f, 1f)
    val elapsedMs = if (dragging && durationMs > 0L) (shownFraction * durationMs).toLong() else positionMs
    val remainingMs = (durationMs - elapsedMs).coerceAtLeast(0L)

    val fullPath = remember { Path() }
    val activePath = remember { Path() }
    val pathMeasure = remember { PathMeasure() }

    Box(
        modifier = modifier
            .pointerInput(onSeek) {
                detectTapGestures { offset ->
                    val frac = ((offset.x - 16.dp.toPx()) / (size.width - 32.dp.toPx()).coerceAtLeast(1f))
                        .coerceIn(0f, 1f)
                    onSeek(frac)
                }
            }
            .pointerInput(onSeek) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        dragFraction = ((offset.x - 16.dp.toPx()) / (size.width - 32.dp.toPx()).coerceAtLeast(1f))
                            .coerceIn(0f, 1f)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFraction = ((change.position.x - 16.dp.toPx()) / (size.width - 32.dp.toPx()).coerceAtLeast(1f))
                            .coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        dragging = false
                        onSeek(dragFraction)
                    },
                    onDragCancel = { dragging = false }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val padStart = w * 0.09f
            val padEnd = w * 0.91f
            fullPath.reset()
            fullPath.moveTo(padStart, h * 0.90f)
            fullPath.quadraticTo(w * 0.56f, h * 0.82f, padEnd, h * 0.14f)
            drawPath(
                path = fullPath,
                color = Color.White.copy(alpha = 0.26f),
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
            )
            if (shownFraction > 0.002f) {
                pathMeasure.setPath(fullPath, false)
                activePath.reset()
                pathMeasure.getSegment(0f, pathMeasure.length * shownFraction, activePath, true)
                drawPath(
                    path = activePath,
                    color = accentColor,
                    style = Stroke(width = 6.5.dp.toPx(), cap = StrokeCap.Round)
                )
                val tip = pathMeasure.getPosition(pathMeasure.length * shownFraction)
                if (tip != Offset.Unspecified) {
                    drawCircle(color = accentColor.copy(alpha = 0.35f), radius = if (dragging) 12.dp.toPx() else 9.dp.toPx(), center = tip)
                    drawCircle(color = Color.White, radius = if (dragging) 7.5.dp.toPx() else 6.5.dp.toPx(), center = tip)
                }
            }
        }
        Text(
            text = formatPosterTime(elapsedMs),
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 10.dp, bottom = 2.dp)
        )
        Text(
            text = "-${formatPosterTime(remainingMs)}",
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 10.dp, top = 2.dp)
        )
    }
}

@Composable
private fun PosterRailButton(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(containerColor)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
private fun PosterPlayPauseButton(
    isPlaying: Boolean,
    isResolving: Boolean,
    contentDescription: String,
    containerColor: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(containerColor)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isResolving) {
            CircularProgressIndicator(
                color = iconTint,
                strokeWidth = 2.dp,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

private fun formatPosterTime(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1_000L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}
