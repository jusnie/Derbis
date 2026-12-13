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

/** Mobile TIDAL reference structure. These are presentation slots, not replacement controllers. */
@Composable
internal fun TidalSearchHeader(
    query: String, isSearching: Boolean, recognitionAvailable: Boolean, recognitionBusy: Boolean,
    onQuery: (String) -> Unit, onSearch: (String) -> Unit, onClear: () -> Unit, onBack: () -> Unit,
    onVoice: () -> Unit, onRecognize: () -> Unit, onToggleLyrics: () -> Unit
) {
    val s = LocalDerbisStrings.current
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(TidalIcons.Back, s.back, tint = TidalDesign.white)
        }
        Row(Modifier.weight(1f).clip(RoundedCornerShape(2.dp)).background(Color.White)
            .heightIn(min = 48.dp).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(TidalIcons.Search, null, tint = Color.Black, modifier = Modifier.size(22.dp))
            BasicTextField(query, onQuery, Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 12.dp),
                singleLine = true, textStyle = TextStyle(color = Color.Black, fontFamily = LiquidGlassInter, fontSize = 16.sp),
                cursorBrush = SolidColor(Color.Black), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
                decorationBox = { field ->
                    Box {
                        if (query.isEmpty()) Text(s.search, color = Color(0xFF686868), fontSize = 16.sp, maxLines = 1)
                        field()
                    }
                })
            if (isSearching) DerbisLoadingIndicator(Modifier.size(22.dp).padding(end = 4.dp), Color.Black)
            if (query.isNotEmpty()) IconButton(onClick = onClear, modifier = Modifier.size(48.dp)) {
                Icon(TidalIcons.Close, s.clear, tint = Color.Black)
            }
        }
        Box {
            IconButton(onClick = { menu = true }, modifier = Modifier.size(40.dp)) {
                Icon(TidalIcons.MoreVertical, s.more, tint = TidalDesign.white)
            }
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem(text = { Text(s.voice) }, onClick = { menu = false; onVoice() })
                if (recognitionAvailable) DropdownMenuItem(
                    text = { Text(if (recognitionBusy) s.recognitionCancelAction else s.recognizeMusic) },
                    onClick = { menu = false; onRecognize() })
                DropdownMenuItem(text = { Text(s.lyrics) }, onClick = { menu = false; onToggleLyrics() })
            }
        }
    }
}

@Composable
internal fun TidalSearchTabs(selected: SearchFilter, hasArtists: Boolean, hasAlbums: Boolean, hasPlaylists: Boolean,
    onSelect: (SearchFilter) -> Unit) {
    val s = LocalDerbisStrings.current
    val tabs = buildList {
        add(SearchFilter.All to if (s.code == "en") "Top results" else s.topResult)
        if (hasArtists) add(SearchFilter.Artists to s.artistsLabelPlural)
        if (hasAlbums) add(SearchFilter.Albums to s.albumsPlain)
        add(SearchFilter.Songs to s.songsPlain)
        if (hasPlaylists) add(SearchFilter.Playlists to s.playlistsPlain)
        add(SearchFilter.Lyrics to s.lyrics)
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        tabs.forEach { (filter, label) ->
            val active = selected == filter
            Text(label, color = if (active) Color.Black else TidalDesign.muted, fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1,
                modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(if (active) Color.White else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(filter) }.semantics { this.selected = active }
                    .padding(horizontal = 16.dp, vertical = 12.dp))
        }
    }
}

@Composable
internal fun TidalFlatTrackRow(track: Track, onClick: () -> Unit, onLongClick: () -> Unit = {},
    selected: Boolean = false, current: Boolean = false, trailing: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().background(if (selected) TidalDesign.elevated else Color.Transparent)
        .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        .semantics { this.selected = selected }.padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CoverImage(track, Modifier.size(52.dp).clip(RoundedCornerShape(2.dp)))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(track.title, color = TidalDesign.white,
                fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, color = TidalDesign.muted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing()
    }
}

@Composable
internal fun TidalSearchArtistRow(artist: ArtistHit, onClick: () -> Unit) {
    val s = LocalDerbisStrings.current
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.size(60.dp).clip(CircleShape).background(TidalDesign.elevated), contentAlignment = Alignment.Center) {
            if (artist.thumbnailUrl.isNotBlank()) coil3.compose.AsyncImage(artist.thumbnailUrl, null,
                modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            else Icon(TidalIcons.Person, null, tint = TidalDesign.muted)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(artist.name, color = TidalDesign.white, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(s.artistLabel, color = TidalDesign.muted, fontSize = 14.sp, maxLines = 1)
        }
        Box {
            var menu by remember { mutableStateOf(false) }
            IconButton(onClick = { menu = true }) { Icon(TidalIcons.MoreVertical, s.options, tint = TidalDesign.muted) }
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem(text = { Text(s.openArtist) }, onClick = { menu = false; onClick() })
            }
        }
    }
}

@Composable
internal fun TidalQueueContent(state: DerbisUiState, currentTrack: Track?, entries: List<QueueEntry>,
    listState: LazyListState, row: @Composable (Int, QueueEntry, Modifier) -> Unit,
    selection: @Composable () -> Unit, onCurrentMore: () -> Unit, onClose: () -> Unit, onPrevious: () -> Unit, onTogglePlay: () -> Unit,
    onNext: () -> Unit, onSeek: (Float) -> Unit, onShuffle: () -> Unit, onRepeat: () -> Unit,
    onClear: () -> Unit, onSave: () -> Unit, onToggleRadio: () -> Unit, onUndo: (() -> Unit)?,
    onOpenJam: () -> Unit, output: @Composable () -> Unit) {
    val s = LocalDerbisStrings.current
    var menu by remember { mutableStateOf(false) }
    var showOutput by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(TidalDesign.black).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(TidalIcons.Back, s.back, tint = TidalDesign.white) }
            Text(s.queue, Modifier.weight(1f), color = TidalDesign.white, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Box {
                IconButton(onClick = { menu = true }) { Icon(TidalIcons.More, s.more, tint = TidalDesign.white) }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem(text = { Text(s.save) }, onClick = { menu = false; onSave() })
                    DropdownMenuItem(text = { Text(s.clear) }, onClick = { menu = false; onClear() }, enabled = entries.isNotEmpty())
                    if (onUndo != null) DropdownMenuItem(text = { Text(s.undoRemoval) }, onClick = { menu = false; onUndo() })
                    DropdownMenuItem(text = { Text(s.volume) }, onClick = { menu = false; showOutput = true })
                }
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)) {
            if (currentTrack != null) item(key = "tidal-queue-current") {
                Text(s.playingFrom + ": " + currentTrack.album.ifBlank { currentTrack.artist }, color = TidalDesign.muted,
                    fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(bottom = 10.dp))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(TidalDesign.elevated)
                    .padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        TidalFlatTrackRow(currentTrack, onClick = onTogglePlay, current = true) {
                            IconButton(onClick = onCurrentMore) {
                                Icon(TidalIcons.More, s.options, tint = TidalDesign.white)
                            }
                        }
                    }
                }
            }
            item(key = "tidal-next-up") {
                BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp)) {
                    // Keep actions beside Next Up, but let large text/narrow screens wrap below it.
                    val stacked = maxWidth < 320.dp || LocalDensity.current.fontScale > 1.3f
                    val title: @Composable () -> Unit = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(if (s.code == "en") "Next Up" else s.playNext, color = TidalDesign.white, fontSize = 16.sp,
                                fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
                            if (entries.isNotEmpty()) Text(entries.size.toString(), color = TidalDesign.muted, fontSize = 11.sp)
                        }
                    }
                    val actions: @Composable () -> Unit = {
                        FlowRow(modifier = Modifier.widthIn(max = if (stacked) maxWidth else maxWidth - 90.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(onClick = onOpenJam,
                                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(16.dp))
                                    .background(TidalDesign.elevated)) {
                                Icon(painterResource(R.drawable.ic_tidal_jam), contentDescription = "Derbis Jam",
                                    tint = TidalDesign.white, modifier = Modifier.size(22.dp))
                            }
                            Row(Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp))
                                .background(TidalDesign.elevated)
                                .toggleable(value = state.radioEnabled, role = Role.Switch, onValueChange = { onToggleRadio() })
                                .semantics { contentDescription = s.continuousRadio }
                                .padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(if (s.code == "en") "Endless Listening" else s.continuousRadio,
                                    color = TidalDesign.white, fontSize = 12.sp, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium,
                                    modifier = Modifier.widthIn(max = 180.dp))
                                Switch(checked = state.radioEnabled, onCheckedChange = null,
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.Black,
                                        checkedTrackColor = Color.White, uncheckedThumbColor = TidalDesign.muted,
                                        uncheckedTrackColor = TidalDesign.surface, uncheckedBorderColor = TidalDesign.muted))
                            }
                        }
                    }
                    if (stacked) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { title(); actions() }
                    else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f)) { title() }
                        actions()
                    }
                }
            }
            if (entries.isEmpty()) item { Text(s.queueEmpty, color = TidalDesign.muted, modifier = Modifier.padding(vertical = 24.dp)) }
            itemsIndexed(entries, key = { _, entry -> "tidal-queue-${entry.key}" }) { index, entry -> row(index, entry, Modifier) }
        }
        selection()
        TidalQueueSeekStrip(state, onSeek)
        // A small transport strip, not the generic queue's full player + volume dashboard.
        TidalCompactTransport(state, onPrevious, onTogglePlay, onNext, onShuffle, onRepeat)
    }
    if (showOutput) AlertDialog(onDismissRequest = { showOutput = false }, title = { Text(s.volume) },
        text = { output() }, confirmButton = { TextButton(onClick = { showOutput = false }) { Text(s.close) } })
}

@Composable
internal fun TidalCompactTransport(state: DerbisUiState, onPrevious: () -> Unit, onTogglePlay: () -> Unit,
    onNext: () -> Unit, onShuffle: () -> Unit, onRepeat: () -> Unit) {
    val s = LocalDerbisStrings.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onShuffle) { Icon(painterResource(R.drawable.ic_tidal_shuffle), s.shuffle,
            tint = if (state.shuffleEnabled) TidalDesign.white else TidalDesign.muted, modifier = Modifier.size(22.dp)) }
        IconButton(onClick = onPrevious) { Icon(painterResource(R.drawable.ic_tidal_previous), s.previous, tint = TidalDesign.white, modifier = Modifier.size(30.dp)) }
        IconButton(onClick = onTogglePlay, modifier = Modifier.size(56.dp)) {
            Icon(painterResource(if (state.isPlaying) R.drawable.ic_tidal_pause else R.drawable.ic_tidal_play),
                if (state.isPlaying) s.pause else s.play, tint = TidalDesign.white, modifier = Modifier.size(44.dp))
        }
        IconButton(onClick = onNext) { Icon(painterResource(R.drawable.ic_tidal_next), s.next, tint = TidalDesign.white, modifier = Modifier.size(30.dp)) }
        IconButton(onClick = onRepeat) { Icon(painterResource(if (state.repeatMode == RepeatMode.One) R.drawable.ic_tidal_repeat_one else R.drawable.ic_tidal_repeat), s.repeat,
            tint = if (state.repeatMode == RepeatMode.Off) TidalDesign.muted else TidalDesign.white, modifier = Modifier.size(22.dp)) }
    }
}

/** Dedicated line-synced lyric presentation; all state, offsets and callbacks remain production. */
@Composable
internal fun TidalExpandedLyrics(state: DerbisUiState, lyricsOffsetMs: Long, showTranslation: Boolean,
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
    val top = lerp(track?.let { Color(it.accentStart) } ?: TidalDesign.elevated, Color.Black, 0.55f)
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(top, Color.Black)))
        .statusBarsPadding().navigationBarsPadding()) {
        if (track != null) {
            CoverImage(track, Modifier.matchParentSize().blur(72.dp))
            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.68f)))
        }
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (sharing) { sharing = false; shareRange = null } else onClose() }) {
                    Icon(TidalIcons.Back, s.back, tint = TidalDesign.white)
                }
                if (sharing) Text(s.selectVerses, color = TidalDesign.white, modifier = Modifier.weight(1f))
                else Spacer(Modifier.weight(1f))
                if (sharing) TextButton(enabled = selected.isNotEmpty(), onClick = { onShare(selected); sharing = false; shareRange = null }) {
                    Text(s.shareLyricsContinue, color = TidalDesign.white)
                }
            }
            Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = 0.09f)).padding(start = 10.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (track != null) CoverImage(track, Modifier.size(48.dp).clip(RoundedCornerShape(2.dp)))
                Column(Modifier.weight(1f)) {
                    Text(track?.title ?: s.lyrics, color = TidalDesign.white, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track?.artist.orEmpty(), color = TidalDesign.white, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box {
                    IconButton(onClick = { wake(); menu = true }) { Icon(TidalIcons.More, s.options, tint = TidalDesign.white) }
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
                    contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 64.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(28.dp)) {
                    if (lyrics.isEmpty()) item { Text(if (state.lyricsLoading) s.searchingLyrics else s.lyricsUnavailable, color = TidalDesign.muted) }
                    itemsIndexed(lyrics, key = { i, line -> "tidal-line-${line.startMs}-$i" }) { i, line ->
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
                                color.copy(alpha = 0.8f), 30.sp, 38.sp, fontWeight = FontWeight.Bold, fontFamily = LiquidGlassInter)
                            else Text(line.text, color = color, fontFamily = LiquidGlassInter, fontSize = 30.sp,
                                lineHeight = 38.sp, fontWeight = FontWeight.Bold)
                            if (showRomanization && line.romanized.isNotBlank()) Text(line.romanized, color = color.copy(alpha = 0.8f), fontSize = 16.sp)
                            if (showTranslation && line.translated.isNotBlank()) Text(line.translated, color = color.copy(alpha = 0.8f), fontSize = 16.sp)
                        }
                    }
                }
                // Tapping empty lyric space restores transport without intercepting verse seeking/scrolling.
                if (!controls && !sharing) TextButton(onClick = { wake() }, modifier = Modifier.align(Alignment.BottomCenter)) {
                    Icon(TidalIcons.Play, s.expandPlayer, tint = TidalDesign.muted)
                }
            }
            AnimatedVisibility(controls && !sharing) {
                TidalCompactTransport(state, onPrevious, onTogglePlay, onNext, onShuffle, onRepeat)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TidalQueueSeekStrip(state: DerbisUiState, onSeek: (Float) -> Unit) {
    val s = LocalDerbisStrings.current
    var drag by remember(state.currentTrack?.id) { mutableStateOf<Float?>(null) }
    val progress = if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
    val colors = SliderDefaults.colors(activeTrackColor = TidalDesign.white, inactiveTrackColor = TidalDesign.elevated)
    val sliderState = rememberSliderState(value = progress, trackRange = 0f..1f)
    LaunchedEffect(progress) { if (drag == null) sliderState.value = progress }
    Slider(state = sliderState, onValueChange = { sliderState.value = it; drag = it },
        onValueChangeFinished = { drag?.let(onSeek); drag = null }, enabled = state.durationMs > 0,
        thumb = {}, colors = colors,
        track = { SliderDefaults.Track(sliderState = it, colors = colors,
            modifier = Modifier.height(2.dp), drawStopIndicator = null, thumbTrackGapSize = 0.dp) },
        modifier = Modifier.fillMaxWidth().height(24.dp).padding(horizontal = 20.dp)
            .semantics { contentDescription = s.player })
}
