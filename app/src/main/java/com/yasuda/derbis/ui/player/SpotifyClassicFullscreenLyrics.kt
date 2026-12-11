/*
 * Adapted from SimpMusic FullscreenLyricsContent.kt / LyricsView.kt (GPLv3),
 * revision 5f4321aa05db535af1f6359f87eeceeb0fb82b3d, SimpMusic contributors.
 * Presentation only; Derbis owns playback, providers, clock, offsets and sharing.
 */
package com.yasuda.derbis.ui.player

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.data.KanjiFurigana
import com.yasuda.derbis.domain.LyricLine
import com.yasuda.derbis.ui.InstantArtworkPlaceholder
import com.yasuda.derbis.ui.KaraokeWordTimedText
import com.yasuda.derbis.ui.artwork.SeamlessArtworkImage
import com.yasuda.derbis.ui.centerLyricsItem
import com.yasuda.derbis.ui.components.PlayerControlLabels
import com.yasuda.derbis.ui.components.derbisMarquee
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.lyrics.*
import com.yasuda.derbis.ui.preferredPlayerArtworkUrl
import com.yasuda.derbis.ui.rememberSpotifyCoverTone
import com.yasuda.derbis.ui.theme.SpotifyDesign
import com.yasuda.derbis.viewmodel.DerbisUiState
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Android uses upstream's full-height, rectangular sheet, not the Apple/Spicy renderer. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SpotifyClassicFullscreenLyrics(
    state: DerbisUiState,
    offsetMs: Long,
    showRomanization: Boolean,
    showFurigana: Boolean,
    calibrating: Boolean,
    onCalibrate: (Long) -> Unit,
    onSeekToMs: (Long) -> Unit,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: (List<LyricLine>) -> Unit,
    onOpenQueue: () -> Unit,
    onOpenOptions: () -> Unit,
    onOpenTiming: () -> Unit,
    onOpenInfo: () -> Unit,
    onClose: () -> Unit
) {
    val track = state.currentTrack ?: return
    val s = LocalDerbisStrings.current
    val tone by rememberSpotifyCoverTone(track, SpotifyDesign::heroSurface)
    val clock = rememberLyricsPlaybackClock(track.id, state.positionMs, state.lyricsClockPlaying,
        state.playbackSpeed, state.lyricsSynced && state.animationsEnabled)
    val latestOffset by rememberUpdatedState(offsetMs)
    val position: () -> Long = remember(clock) { { lyricsOffsetPosition(clock.positionMs, latestOffset) } }
    var controls by rememberSaveable(track.id) { mutableStateOf(true) }
    var interaction by remember { mutableIntStateOf(0) }
    var sharing by rememberSaveable(track.id) { mutableStateOf(false) }
    val shareable = remember(state.lyrics) { spotifyClassicShareLines(state.lyrics) }
    var selected by remember(track.id, state.lyrics) { mutableStateOf(emptySet<Int>()) }
    val view = LocalView.current
    DisposableEffect(view, state.lyrics.isNotEmpty()) {
        val before = view.keepScreenOn
        if (state.lyrics.isNotEmpty()) view.keepScreenOn = true
        onDispose { view.keepScreenOn = before }
    }
    LaunchedEffect(controls, interaction, sharing) {
        if (controls && !sharing) { delay(4_000); controls = false }
    }
    fun reveal() { controls = true; interaction++ }
    val configuration = LocalConfiguration.current
    val landscape = configuration.screenWidthDp > configuration.screenHeightDp
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    SpotifyClassicTypography {
        ModalBottomSheet(
            onDismissRequest = onClose, sheetState = sheet,
            containerColor = Color.Black, contentColor = Color.White,
            dragHandle = {}, shape = RectangleShape,
            sheetMaxWidth = if (landscape) Dp.Unspecified else BottomSheetDefaults.SheetMaxWidth,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
            modifier = Modifier.fillMaxHeight()
        ) {
            BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black).clickable(
                interactionSource = remember { MutableInteractionSource() }, indication = null
            ) { reveal() }) {
                val controlCap = minOf(260.dp, maxHeight * 0.42f)
                val compactHeader = maxWidth < 360.dp || LocalDensity.current.fontScale > 1.2f
                ClassicLyricsGradient(tone, state.animationsEnabled)
                // Upstream Android keeps the portrait content even when the phone rotates;
                // its side-by-side branch is desktop-only. Do not silently substitute that branch.
                Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = if (compactHeader) 20.dp else 36.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        // Thumbnail also provides an explicit accessible dismissal target in
                        // addition to Android Back/swipe-to-dismiss (upstream sheet behavior).
                        Box(Modifier.size(48.dp).clip(RoundedCornerShape(4.dp)).clickable(onClickLabel = s.closeLyrics, onClick = onClose), contentAlignment = Alignment.Center) {
                            SeamlessArtworkImage(preferredPlayerArtworkUrl(track), Modifier.size(45.dp), fallback = { InstantArtworkPlaceholder(Modifier.fillMaxSize()) })
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(track.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                                color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth().derbisMarquee(state.animationsEnabled, 3_200))
                            Spacer(Modifier.height(2.dp))
                            Text(track.artist, fontSize = 11.sp, color = Color.White.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(12.dp))
                        if (!compactHeader) {
                        IconToggleButton(track.id in state.favoriteIds, { onToggleFavorite(); reveal() }) {
                            Icon(if (track.id in state.favoriteIds) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                s.favoritesPlain, tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                        if (shareable.isNotEmpty()) IconButton(onClick = { sharing = true; selected = emptySet(); reveal() }) {
                            Icon(Icons.Rounded.Share, s.shareLyrics, tint = Color.White)
                        }
                        }
                        IconButton(onClick = { reveal(); onOpenOptions() }) { Icon(Icons.Rounded.MoreVert, s.options, tint = Color.White) }
                    }
                    if (compactHeader) Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.End) {
                        IconToggleButton(track.id in state.favoriteIds, { onToggleFavorite(); reveal() }) {
                            Icon(if (track.id in state.favoriteIds) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, s.favoritesPlain, tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                        if (shareable.isNotEmpty()) IconButton(onClick = { sharing = true; selected = emptySet(); reveal() }) {
                            Icon(Icons.Rounded.Share, s.shareLyrics, tint = Color.White)
                        }
                    }
                    Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 50.dp)) {
                        ClassicFullscreenLines(state, position, offsetMs, showRomanization, showFurigana,
                            calibrating, onCalibrate, onSeekToMs, Modifier.fillMaxSize())
                        if (state.lyricsSynced && state.lyrics.isNotEmpty()) FilledTonalIconButton(
                            onClick = { reveal(); onOpenTiming() },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Color.White.copy(alpha = 0.15f), contentColor = Color.White),
                            modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 12.dp)
                        ) { Icon(Icons.Rounded.Timer, s.lyricsCalibrate) }
                    }
                    // Always-visible seek/time; only the transport and info/queue row auto-hide.
                    Column(Modifier.heightIn(max = controlCap).verticalScroll(rememberScrollState())) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            key(track.id) {
                                SpotifySeekbar(state.positionMs, state.bufferedPositionMs, state.durationMs,
                                    { fraction -> reveal(); onSeekToMs((fraction * state.durationMs).toLong()) },
                                    Modifier.padding(horizontal = 40.dp), timeFontSize = 13.sp,
                                    timeColor = Color.White, timeFontWeight = FontWeight.Normal)
                            }
                            AnimatedVisibility(controls,
                                enter = if (state.animationsEnabled) expandVertically(tween(300)) else EnterTransition.None,
                                exit = if (state.animationsEnabled) shrinkVertically(tween(300)) else ExitTransition.None
                            ) {
                                SpotifyTransport(state.isPlaying, state.isResolving, state.shuffleEnabled, state.repeatMode,
                                    PlayerControlLabels(s.shuffle, s.previous, s.play, s.pause, s.next, s.repeat),
                                    { reveal(); onToggleShuffle() }, { reveal(); onPrevious() },
                                    { reveal(); onTogglePlay() }, { reveal(); onNext() }, { reveal(); onToggleRepeat() },
                                    Modifier.padding(horizontal = if (compactHeader) 12.dp else 20.dp))
                            }
                        }
                        AnimatedVisibility(controls,
                            enter = if (state.animationsEnabled) expandVertically(tween(300)) else EnterTransition.None,
                            exit = if (state.animationsEnabled) shrinkVertically(tween(300)) else ExitTransition.None
                        ) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 28.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                IconButton(onClick = { reveal(); onOpenInfo() }) { Icon(Icons.Rounded.Info, s.audioQuality, tint = Color.White) }
                                IconButton(onClick = { reveal(); onOpenQueue() }) { Icon(Icons.AutoMirrored.Rounded.QueueMusic, s.queue, tint = Color.White) }
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                    }
                }
            }
        }
        if (sharing) AlertDialog(onDismissRequest = { sharing = false; reveal() },
            title = { Text(s.selectVerses) },
            text = {
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    itemsIndexed(shareable) { index, line ->
                        val enabled = index in selected || selected.size < LYRICS_SHARE_MAX_LINES
                        Row(Modifier.fillMaxWidth().clickable(enabled = enabled) {
                            selected = spotifyClassicToggleShareSelection(selected, index, index !in selected)
                        }, verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(index in selected, { checked -> selected = spotifyClassicToggleShareSelection(selected, index, checked) }, enabled = enabled)
                            Text(line.text, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
                        }
                    }
                }
            }, confirmButton = {
                TextButton(enabled = selected.isNotEmpty(), onClick = {
                    onShare(selected.sorted().take(LYRICS_SHARE_MAX_LINES).mapNotNull(shareable::getOrNull)); sharing = false; reveal()
                }) { Text(s.shareLyricsContinue) }
            }, dismissButton = { TextButton(onClick = { sharing = false; reveal() }) { Text(s.cancel) } })
    }
}

@Composable
private fun ClassicFullscreenLines(
    state: DerbisUiState, position: () -> Long, offsetMs: Long,
    romanization: Boolean, furigana: Boolean, calibrating: Boolean,
    onCalibrate: (Long) -> Unit, onSeek: (Long) -> Unit, modifier: Modifier
) {
    val s = LocalDerbisStrings.current
    val lines = remember(state.lyrics) { playerLyricsCardLines(state.lyrics) }
    val currentPosition by rememberUpdatedState(position)
    val active by remember(lines, state.lyricsSynced) { derivedStateOf { if (state.lyricsSynced) activeLyricIndex(currentPosition(), lines) else -1 } }
    val list = rememberLazyListState()
    var height by remember { mutableIntStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    var manual by remember { mutableStateOf(false) }
    var release by remember { mutableIntStateOf(0) }
    var positioned by remember(lines) { mutableStateOf(false) }
    LaunchedEffect(list) {
        list.interactionSource.interactions.collect {
            when (it) {
                is DragInteraction.Start -> { dragging = true; manual = true }
                is DragInteraction.Stop, is DragInteraction.Cancel -> { dragging = false; release++ }
            }
        }
    }
    LaunchedEffect(release, dragging) { if (release > 0 && !dragging) { delay(3_500); manual = false } }
    LaunchedEffect(active, height, manual, lines) {
        if (!manual && active in lines.indices && height > 0) {
            // A 20 -> 23sp Classic handover can rewrap the active row; measure it first.
            withFrameNanos { }
            centerLyricsItem(list, active, state.animationsEnabled && positioned, 0.5f)
            positioned = true
        }
    }
    Box(modifier) {
        if (lines.isEmpty()) Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            if (state.lyricsLoading) CircularProgressIndicator(color = Color.White)
            Spacer(Modifier.height(12.dp))
            Text(if (state.lyricsLoading) s.playerLyricsSearching else s.playerLyricsUnavailable, color = Color.White, fontSize = 13.sp)
        } else LazyColumn(state = list, modifier = Modifier.fillMaxSize().onSizeChanged { height = it.height }) {
            itemsIndexed(lines, key = { i, line -> "$i:${line.startMs}" }) { index, line ->
                val focus = spotifyClassicFullscreenLineFocus(index, active, state.lyricsSynced)
                val bold = focus.large || line.words.isNotEmpty()
                val current = focus.current
                val target = spotifyClassicSeekFraction(line, state.lyricsSynced, offsetMs, state.durationMs)
                Crossfade(bold, animationSpec = if (state.animationsEnabled) tween(300) else snap(), label = "classic-line-size") { large ->
                    Column(Modifier.fillMaxWidth().clickable(enabled = target != null) {
                        if (calibrating) onCalibrate(line.startMs)
                        else target?.let { onSeek((it.toDouble() * state.durationMs).toLong()) }
                    }.padding(vertical = 12.dp)) {
                        val size = if (large) 23.sp else 20.sp
                        val color = if (current) Color.White else Color.LightGray.copy(alpha = 0.35f)
                        when {
                            furigana && KanjiFurigana.containsKanji(line.text) -> FuriganaRubyLine(
                                lineText = line.text, baseColor = color, rubyColor = color, fontSize = size,
                                lineHeight = size * 1.35f, fontWeight = FontWeight.Bold)
                            state.lyricsSynced && line.words.isNotEmpty() -> KaraokeWordTimedText(
                                line.text, line.words, currentPosition, current, size, size * 1.35f,
                                androidx.compose.ui.text.style.TextAlign.Start, color, Color.White, Color.White,
                                Color.LightGray.copy(alpha = 0.6f), FontWeight.Bold,
                                fontFamily = MaterialTheme.typography.bodyLarge.fontFamily)
                            else -> Text(line.text, color = color, fontSize = size, lineHeight = size * 1.35f, fontWeight = FontWeight.Bold)
                        }
                        if (romanization && line.romanized.isNotBlank()) Text(line.romanized, fontSize = 13.sp,
                            color = if (current) Color.White.copy(alpha = 0.7f) else Color.LightGray.copy(alpha = 0.3f))
                        if (state.lyricsTranslationEnabled && line.translated.isNotBlank()) Text(line.translated, fontSize = 13.sp,
                            color = if (current) Color.Yellow else Color(0xFF97971A).copy(alpha = 0.3f))
                    }
                }
            }
            item {
                Text(state.lyricsProvider, fontSize = 11.sp, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.padding(vertical = 16.dp))
            }
        }
    }
}

/** Same five-stop drifting gradient and periods as the pinned upstream, with reduced-motion support. */
@Composable
private fun ClassicLyricsGradient(seed: Color, animated: Boolean) {
    val color by animateColorAsState(seed, if (animated) tween(1200) else snap(), label = "classic-lyrics-color")
    var angle = -45f
    var x = -1500f
    var y = -1000f
    if (animated) {
        val loop = rememberInfiniteTransition(label = "classic-lyrics-gradient")
        val a by loop.animateFloat(-45f, 45f, infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Reverse), label = "angle")
        val dx by loop.animateFloat(-1500f, 1500f, infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Reverse), label = "x")
        val dy by loop.animateFloat(-1000f, 1000f, infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Reverse), label = "y")
        angle = a; x = dx; y = dy
    }
    val radians = angle * PI.toFloat() / 180f
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(
        listOf(color, color.copy(alpha = 0.95f), color.copy(alpha = 0.85f), Color.Black.copy(alpha = 0.9f), Color.Black),
        Offset(x + cos(radians) * 800f, y + sin(radians) * 800f),
        Offset(x + 2500f - cos(radians) * 800f, y + 2500f - sin(radians) * 800f)
    )))
}
