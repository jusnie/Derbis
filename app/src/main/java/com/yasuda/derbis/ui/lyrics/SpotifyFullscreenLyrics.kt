package com.yasuda.derbis.ui.lyrics

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.materialkolor.hct.Hct
import com.yasuda.derbis.domain.LyricLine
import com.yasuda.derbis.ui.centerLyricsItem
import com.yasuda.derbis.ui.components.formatSeekbarMillis
import com.yasuda.derbis.ui.derbisSafeTopPadding
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.theme.SpotifyTypography
import com.yasuda.derbis.viewmodel.DerbisUiState
import kotlinx.coroutines.delay

internal fun spotifyExpandedLyricsColor(accentStart: Color, accentEnd: Color): Color {
    val startHct = Hct.fromInt(accentStart.toArgb())
    val endHct = Hct.fromInt(accentEnd.toArgb())
    val chosen = if (startHct.chroma >= endHct.chroma * 0.85) startHct else endHct
    val chroma = chosen.chroma.coerceIn(28.0, 56.0)
    val tone = chosen.tone.coerceIn(36.0, 48.0)
    return Color(Hct.from(chosen.hue, chroma, tone).toInt())
}

@Composable
internal fun SpotifyFullscreenLyrics(
    state: DerbisUiState,
    accentStart: Color,
    accentEnd: Color,
    onSeekToMs: (Long) -> Unit,
    onTogglePlay: () -> Unit,
    onShareLyrics: (List<LyricLine>) -> Unit,
    onOpenQueue: () -> Unit,
    onOpenOptions: () -> Unit,
    onClose: () -> Unit,
    lyricsOffsetMs: Long,
    showTranslation: Boolean,
    showRomanization: Boolean,
    calibrateMode: Boolean,
    onCalibrateLine: (Long) -> Unit
) {
    val strings = LocalDerbisStrings.current
    val track = state.currentTrack
    val lyrics = state.lyrics
    val listState = rememberLazyListState()
    val cardColor = remember(accentStart, accentEnd) {
        spotifyExpandedLyricsColor(accentStart, accentEnd)
    }

    val clock = rememberLyricsPlaybackClock(
        trackKey = track?.id.orEmpty(),
        reportedPositionMs = state.positionMs,
        isPlaying = state.lyricsClockPlaying,
        speed = state.audioSettings.playbackSpeed,
        smoothingEnabled = state.lyricsSynced && state.animationsEnabled
    )
    val latestOffsetMs by rememberUpdatedState(lyricsOffsetMs)
    val activeIndex by remember(lyrics, state.lyricsSynced, clock) {
        derivedStateOf {
            if (state.lyricsSynced) {
                activeLyricIndex(lyricsOffsetPosition(clock.positionMs, latestOffsetMs), lyrics)
            } else {
                -1
            }
        }
    }

    var manualScroll by remember(track?.id) { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var releaseTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> {
                    dragging = true
                    manualScroll = true
                }
                is DragInteraction.Stop, is DragInteraction.Cancel -> {
                    dragging = false
                    releaseTick++
                }
            }
        }
    }
    LaunchedEffect(releaseTick, dragging) {
        if (manualScroll && !dragging) {
            delay(3_600L)
            manualScroll = false
        }
    }

    var shareSelectionMode by rememberSaveable(track?.id) { mutableStateOf(false) }
    var shareRange by remember(track?.id, lyrics) { mutableStateOf<IntRange?>(null) }
    val selectedShareLines = remember(lyrics, shareRange) {
        lyricsShareSelectedLines(shareRange, lyrics)
    }

    BackHandler(enabled = shareSelectionMode) {
        shareSelectionMode = false
        shareRange = null
    }

    LaunchedEffect(activeIndex, lyrics.size, manualScroll, shareSelectionMode) {
        if (activeIndex >= 0 && lyrics.isNotEmpty() && !manualScroll && !shareSelectionMode) {
            runCatching {
                centerLyricsItem(
                    listState = listState,
                    index = activeIndex,
                    animate = state.animationsEnabled,
                    anchorFraction = 0.30f
                )
            }
        }
    }

    var dragProgress by remember(track?.id) { mutableStateOf<Float?>(null) }
    val progress = if (state.durationMs > 0L) {
        (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val shownProgress = dragProgress ?: progress
    val shownPosition = (state.durationMs * shownProgress).toLong()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cardColor)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent()
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .derbisSafeTopPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SpotifyLyricsCircleAction(
                    onClick = {
                        if (shareSelectionMode) {
                            shareSelectionMode = false
                            shareRange = null
                        } else {
                            onClose()
                        }
                    },
                    contentDescription = strings.closeLyrics
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (shareSelectionMode) strings.selectVerses else track?.title.orEmpty().ifBlank { strings.lyrics },
                        color = Color.White,
                        style = SpotifyTypography.titleSmall.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (shareSelectionMode) {
                            "${selectedShareLines.size}/$LYRICS_SHARE_MAX_LINES ${strings.linesLabel.lowercase()}"
                        } else {
                            track?.artist.orEmpty()
                        },
                        color = Color.White.copy(alpha = 0.78f),
                        style = SpotifyTypography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }

                SpotifyLyricsCircleAction(
                    onClick = onOpenOptions,
                    contentDescription = strings.options
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 22.dp,
                        end = 22.dp,
                        top = 24.dp,
                        bottom = 36.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    if (lyrics.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 72.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (state.lyricsLoading) strings.searchingLyrics else strings.lyricsUnavailable,
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            lyrics,
                            key = { index, line -> "spotify-lyrics-${line.startMs}-${line.role}-$index" }
                        ) { index, line ->
                            val isActive = state.lyricsSynced && index == activeIndex
                            val isPast = state.lyricsSynced && activeIndex >= 0 && index < activeIndex
                            val isSelected = shareSelectionMode && shareRange?.contains(index) == true && isLyricsShareSelectable(line)

                            val targetColor = when {
                                shareSelectionMode && isSelected -> Color.White
                                shareSelectionMode -> Color.Black.copy(alpha = 0.44f)
                                !state.lyricsSynced -> Color.White
                                isActive -> Color.White
                                isPast -> Color.White.copy(alpha = 0.72f)
                                else -> Color.Black.copy(alpha = 0.44f)
                            }
                            val textColor by animateColorAsState(
                                targetValue = targetColor,
                                animationSpec = tween(if (state.animationsEnabled) 180 else 0),
                                label = "spotify-lyric-color"
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) Color.Black.copy(alpha = 0.24f) else Color.Transparent)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        enabled = state.lyricsSynced || shareSelectionMode
                                    ) {
                                        when {
                                            shareSelectionMode -> {
                                                if (isLyricsShareSelectable(line)) {
                                                    shareRange = toggleLyricsShareSelection(shareRange, index, lyrics)
                                                }
                                            }
                                            calibrateMode -> onCalibrateLine(line.startMs)
                                            else -> onSeekToMs((line.startMs + lyricsOffsetMs).coerceAtLeast(0L))
                                        }
                                    }
                                    .padding(horizontal = if (isSelected) 10.dp else 0.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = line.text,
                                    color = textColor,
                                    style = SpotifyTypography.headlineSmall.copy(
                                        fontSize = 24.sp,
                                        lineHeight = 33.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.3).sp
                                    )
                                )
                                if (showRomanization && line.romanized.isNotBlank()) {
                                    Text(
                                        text = line.romanized,
                                        color = textColor.copy(alpha = 0.78f),
                                        fontSize = 15.sp,
                                        lineHeight = 20.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(top = 3.dp)
                                    )
                                }
                                if (showTranslation && line.translated.isNotBlank()) {
                                    Text(
                                        text = line.translated,
                                        color = textColor.copy(alpha = 0.85f),
                                        fontSize = 16.sp,
                                        lineHeight = 22.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }

                        if (state.lyricsProvider.isNotBlank()) {
                            item {
                                Text(
                                    text = "${strings.lyricsSource}: ${state.lyricsProvider}",
                                    color = Color.Black.copy(alpha = 0.42f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(top = 12.dp)
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(26.dp)
                        .background(
                            Brush.verticalGradient(
                                0f to cardColor,
                                1f to Color.Transparent
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(34.dp)
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                1f to cardColor
                            )
                        )
                )
            }

            if (shareSelectionMode) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = {
                            onShareLyrics(selectedShareLines)
                            shareSelectionMode = false
                            shareRange = null
                        },
                        enabled = selectedShareLines.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black,
                            disabledContainerColor = Color.White.copy(alpha = 0.34f),
                            disabledContentColor = Color.Black.copy(alpha = 0.50f)
                        ),
                        shape = CircleShape,
                        modifier = Modifier
                            .height(50.dp)
                            .widthIn(min = 168.dp)
                    ) {
                        Text(
                            text = strings.shareLyricsContinue,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 4.dp, bottom = 14.dp)
                ) {
                    Slider(
                        value = shownProgress,
                        onValueChange = { dragProgress = it },
                        onValueChangeFinished = {
                            dragProgress?.let { onSeekToMs((state.durationMs * it).toLong()) }
                            dragProgress = null
                        },
                        enabled = state.durationMs > 0L,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatSeekbarMillis(shownPosition),
                            color = Color.White.copy(alpha = 0.80f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (state.durationMs > 0L) {
                                "-" + formatSeekbarMillis((state.durationMs - shownPosition).coerceAtLeast(0L))
                            } else {
                                "--:--"
                            },
                            color = Color.White.copy(alpha = 0.80f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SpotifyLyricsCircleAction(
                            onClick = if (state.lyricsSynced) onOpenOptions else onOpenQueue,
                            contentDescription = if (state.lyricsSynced) strings.options else strings.queue,
                            background = Color.Transparent
                        ) {
                            Icon(
                                imageVector = if (state.lyricsSynced) Icons.Rounded.Timer else Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.90f),
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable(role = Role.Button, onClick = onTogglePlay)
                                .semantics {
                                    contentDescription = if (state.isPlaying) strings.pause else strings.play
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        SpotifyLyricsCircleAction(
                            onClick = {
                                if (lyrics.any(::isLyricsShareSelectable)) {
                                    shareSelectionMode = true
                                    shareRange = activeIndex
                                        .takeIf { idx -> lyrics.getOrNull(idx)?.let(::isLyricsShareSelectable) == true }
                                        ?.let { idx -> toggleLyricsShareSelection(null, idx, lyrics) }
                                } else {
                                    onOpenQueue()
                                }
                            },
                            contentDescription = strings.shareLyrics,
                            background = Color.Transparent
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.90f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotifyLyricsCircleAction(
    onClick: () -> Unit,
    contentDescription: String,
    background: Color = Color.Black.copy(alpha = 0.24f),
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
