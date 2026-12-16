package com.yasuda.derbis.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import com.yasuda.derbis.R
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.yasuda.derbis.viewmodel.DerbisUiState
import com.yasuda.derbis.data.KanjiFurigana
import com.yasuda.derbis.domain.*
import com.yasuda.derbis.ui.components.DerbisLoadingIndicator
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.lyrics.*
import com.yasuda.derbis.ui.theme.*
import kotlinx.coroutines.delay

/** Complementary YouTube lyrics presentation, using the shared timing/selection engine.
 * Translation, calibration, sharing and queue navigation remain real overlay callbacks. */
@Composable
internal fun YouTubeMusicExpandedLyrics(state: DerbisUiState, lyricsOffsetMs: Long, showTranslation: Boolean,
    showRomanization: Boolean, showFurigana: Boolean, calibrateMode: Boolean,
    onCalibrateLine: (Long) -> Unit, onSeekToMs: (Long) -> Unit, onPrevious: () -> Unit,
    onTogglePlay: () -> Unit, onNext: () -> Unit, onShuffle: () -> Unit, onRepeat: () -> Unit,
    onOpenQueue: () -> Unit, onOpenOptions: () -> Unit, onClose: () -> Unit,
    onFavorite: () -> Unit, onShare: (List<LyricLine>) -> Unit) {
    val s = LocalDerbisStrings.current
    val track = state.currentTrack
    val lyrics = state.lyrics
    val list = rememberLazyListState()
    val clock = rememberLyricsPlaybackClock(trackKey = track?.id.orEmpty(), reportedPositionMs = state.positionMs,
        isPlaying = state.lyricsClockPlaying, speed = state.audioSettings.playbackSpeed,
        smoothingEnabled = state.lyricsSynced && state.animationsEnabled)
    val offset by rememberUpdatedState(lyricsOffsetMs)
    val active by remember(lyrics, state.lyricsSynced, clock) {
        derivedStateOf { if (state.lyricsSynced) activeLyricIndex(lyricsOffsetPosition(clock.positionMs, offset), lyrics) else -1 }
    }
    var manualScroll by remember(track?.id) { mutableStateOf(false) }
    var shareRange by remember(track?.id, lyrics) { mutableStateOf<IntRange?>(null) }
    var sharing by rememberSaveable(track?.id) { mutableStateOf(false) }
    val selected = remember(shareRange, lyrics) { lyricsShareSelectedLines(shareRange, lyrics) }
    var menu by remember { mutableStateOf(false) }
    var controls by remember(track?.id) { mutableStateOf(true) }
    var interaction by remember { mutableIntStateOf(0) }
    fun wake() { controls = true; interaction++ }
    val scroll = remember(track?.id) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: androidx.compose.ui.geometry.Offset, source: NestedScrollSource): androidx.compose.ui.geometry.Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) { manualScroll = true; wake() }
                return androidx.compose.ui.geometry.Offset.Zero
            }
        }
    }
    LaunchedEffect(manualScroll, list.isScrollInProgress, interaction) {
        if (manualScroll && !list.isScrollInProgress) { delay(5_000); manualScroll = false }
    }
    LaunchedEffect(active, manualScroll, sharing) {
        if (active >= 0 && !manualScroll && !sharing) centerLyricsItem(list, active, state.animationsEnabled, anchorFraction = 0.36f)
    }
    LaunchedEffect(interaction, sharing) { if (!sharing) { delay(5_000); controls = false } }
    BackHandler(sharing) { sharing = false; shareRange = null }
    Box(Modifier.fillMaxSize().background(YouTubeMusicDesign.surface)
        .statusBarsPadding().navigationBarsPadding()) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (sharing) { sharing = false; shareRange = null } else onClose() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, s.back, tint = Color.White)
                }
                if (sharing) Text(s.selectVerses, color = Color.White, modifier = Modifier.weight(1f))
                else Spacer(Modifier.weight(1f))
                if (sharing) TextButton(enabled = selected.isNotEmpty(), onClick = { onShare(selected); sharing = false; shareRange = null }) {
                    Text(s.shareLyricsContinue, color = Color.White)
                }
            }
            Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = 0.09f)).padding(start = 10.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (track != null) CoverImage(track, Modifier.size(48.dp).clip(RoundedCornerShape(2.dp)))
                Column(Modifier.weight(1f)) {
                    Text(track?.title ?: s.lyrics, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track?.artist.orEmpty(), color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box {
                    IconButton(onClick = { wake(); menu = true }) { Icon(Icons.Rounded.MoreVert, s.options, tint = Color.White) }
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem(text = { Text(s.options) }, onClick = { menu = false; onOpenOptions() })
                        DropdownMenuItem(text = { Text(if (track != null && track.id in state.favoriteIds) s.removeFromFavorites else s.addToFavorites) },
                            enabled = track != null, onClick = { menu = false; onFavorite() })
                        DropdownMenuItem(text = { Text(s.queue) }, onClick = { menu = false; onOpenQueue() })
                        DropdownMenuItem(text = { Text(s.shareLyrics) }, enabled = lyrics.any(::isLyricsShareSelectable), onClick = {
                            menu = false; sharing = true
                            shareRange = active.takeIf { it >= 0 }?.let { toggleLyricsShareSelection(null, it, lyrics) }
                        })
                    }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(Modifier.fillMaxSize().nestedScroll(scroll), state = list,
                    contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 36.dp, bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    if (lyrics.isEmpty()) item { Text(if (state.lyricsLoading) s.searchingLyrics else s.lyricsUnavailable, color = YouTubeMusicDesign.textSecondary) }
                    itemsIndexed(lyrics, key = { i, line -> "youtube-line-${line.startMs}-$i" }) { i, line ->
                        val picked = sharing && shareRange?.contains(i) == true
                        val color = if (picked) Color.Black else if (i == active || !state.lyricsSynced) Color.White else Color.White.copy(alpha = 0.38f)
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp))
                            .background(if (picked) Color.White else Color.Transparent)
                            .combinedClickable(onClick = {
                                wake()
                                when {
                                    sharing -> if (isLyricsShareSelectable(line)) shareRange = toggleLyricsShareSelection(shareRange, i, lyrics)
                                    calibrateMode -> onCalibrateLine(line.startMs)
                                    state.lyricsSynced -> onSeekToMs((line.startMs + lyricsOffsetMs).coerceAtLeast(0L))
                                }
                            }, onLongClick = {
                                if (isLyricsShareSelectable(line)) { sharing = true; shareRange = toggleLyricsShareSelection(null, i, lyrics) }
                            }).semantics { this.selected = picked }.padding(vertical = 4.dp)) {
                            if (showFurigana && KanjiFurigana.containsKanji(line.text)) FuriganaRubyLine(line.text, color,
                                color.copy(alpha = 0.8f), 28.sp, 36.sp, fontWeight = FontWeight.Bold, fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif)
                            else Text(line.text, color = color, fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif, fontSize = 28.sp,
                                lineHeight = 36.sp, fontWeight = FontWeight.Bold)
                            if (showRomanization && line.romanized.isNotBlank()) Text(line.romanized, color = color.copy(alpha = 0.8f), fontSize = 16.sp)
                            if (showTranslation && line.translated.isNotBlank()) Text(line.translated, color = color.copy(alpha = 0.8f), fontSize = 16.sp)
                        }
                    }
                }
                // Tapping empty lyric space restores transport without intercepting verse seeking/scrolling.
                if (!controls && !sharing) TextButton(onClick = { wake() }, modifier = Modifier.align(Alignment.BottomCenter)) {
                    Icon(Icons.Rounded.PlayArrow, s.expandPlayer, tint = YouTubeMusicDesign.textSecondary)
                }
            }
            AnimatedVisibility(controls && !sharing) {
                com.yasuda.derbis.ui.player.YouTubeMusicTransport(state.isPlaying, state.isResolving, state.shuffleEnabled, state.repeatMode,
                    com.yasuda.derbis.ui.components.PlayerControlLabels(s.shuffle, s.previous, s.play, s.pause, s.next, s.repeat),
                    onShuffle, onPrevious, onTogglePlay, onNext, onRepeat, Modifier.padding(horizontal = 20.dp))
            }
        }
    }
}

