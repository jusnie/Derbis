/*
 * Classic presentation adapted from SimpMusic (GPLv3), revision
 * 5f4321aa05db535af1f6359f87eeceeb0fb82b3d. Copyright SimpMusic contributors.
 * Derbis adaptation: existing player actions, artwork/Canvas, timing, sharing and accessibility.
 * See THIRD_PARTY_NOTICES.md. No upstream playback/network implementation is used.
 */
package com.yasuda.derbis.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import com.yasuda.derbis.ui.preferredPlayerArtworkUrl
import com.yasuda.derbis.ui.InstantArtworkPlaceholder
import com.yasuda.derbis.ui.components.derbisMarquee
import com.yasuda.derbis.ui.MotionArtworkLayer
import com.yasuda.derbis.ui.MotionArtworkPresentation
import com.yasuda.derbis.ui.artwork.SeamlessArtworkImage
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.feature.cast.CastRouteButton
import com.yasuda.derbis.ui.derbisSafeTopPadding
import com.yasuda.derbis.ui.rememberSpotifyCoverTone
import com.yasuda.derbis.ui.components.PlayerControlLabels
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.lyrics.*
import com.yasuda.derbis.ui.theme.SpotifyDesign
import com.yasuda.derbis.viewmodel.DerbisUiState
import com.yasuda.derbis.viewmodel.PlayerViewModel
import kotlinx.coroutines.delay

@Composable
internal fun SpotifyClassicPlayerScene(
    track: Track,
    state: DerbisUiState,
    viewModel: PlayerViewModel,
    slots: PlayerDeckSlots,
    positionProvider: () -> Long,
    effectiveOffsetMs: Long,
    onCollapse: () -> Unit,
    onMore: () -> Unit,
    onArtist: (Int) -> Unit,
    onAddToPlaylist: () -> Unit,
    modifier: Modifier = Modifier,
    canvas: AppleMusicCanvas? = null
) {
    val strings = LocalDerbisStrings.current
    val seed by rememberSpotifyCoverTone(track, SpotifyDesign::heroSurface)
    val tone by animateColorAsState(seed, if (state.animationsEnabled) tween(450) else snap(), label = "classic-palette")
    val pageScroll = rememberScrollState()
    SpotifyClassicTypography {
    BoxWithConstraints(modifier.fillMaxSize().background(SpotifyDesign.base)) {
        val viewportHeight = maxHeight
        val fontScale = LocalDensity.current.fontScale
        val geometry = spotifyClassicGeometry(maxWidth.value, maxHeight.value, fontScale)
        val density = LocalDensity.current
        val viewportPx = with(density) { viewportHeight.toPx() }
        val immersiveCanvas = !geometry.wide && canvas?.immersive == true
        var measuredInfoPx by remember(fontScale, geometry.wide) { mutableIntStateOf(0) }
        val infoHeight = with(density) { measuredInfoPx.toDp() }
        val artworkGap = if (measuredInfoPx > 0 && !geometry.wide) {
            ((viewportHeight - 64.dp - geometry.artworkDp.dp - infoHeight - 30.dp) / 2).coerceIn(30.dp, 72.dp)
        } else geometry.artworkGapDp.dp
        val crossfade by com.yasuda.derbis.player.PlaybackService.crossfadeProgressFlow.collectAsStateWithLifecycle()
        val crossfadeDual = crossfade.supportsDualCoverVisual()
        if (immersiveCanvas) {
            MotionArtworkLayer(
                artwork = canvas?.artwork, enabled = canvas?.enabled == true,
                cornerRadius = 0.dp, presentation = MotionArtworkPresentation.Immersive,
                quality = canvas?.quality ?: state.interfaceSettings.canvasQuality,
                staticArtworkMotionEnabled = false,
                modifier = Modifier.fillMaxWidth().height(viewportHeight).graphicsLayer { translationY = -pageScroll.value.toFloat() }
            ) {
                SeamlessArtworkImage(url = preferredPlayerArtworkUrl(track), modifier = Modifier.fillMaxSize(), fallback = { InstantArtworkPlaceholder(Modifier.fillMaxSize()) })
            }
        }
        Box(
            Modifier.fillMaxSize().drawWithCache {
                val field = Brush.linearGradient(listOf(tone, SpotifyDesign.base), Offset.Zero, Offset(size.width, viewportPx))
                val fade = Brush.verticalGradient(listOf(Color.Transparent, SpotifyDesign.base), endY = viewportPx * 0.95f)
                onDrawBehind {
                    val area = Size(size.width, viewportPx.coerceAtMost(size.height))
                    if (!immersiveCanvas) drawRect(field, size = area)
                    drawRect(fade, size = area)
                }
            }
        )
        CrossfadeSpotlightBackdropOverlay(modifier = Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().verticalScroll(pageScroll).derbisSafeTopPadding().navigationBarsPadding()
        ) {
            Column(Modifier.fillMaxWidth().heightIn(min = (viewportHeight - 24.dp).coerceAtLeast(0.dp))) {
                SpotifyClassicHeader(track, onCollapse, onMore)
                if (geometry.wide) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(0.43f), contentAlignment = Alignment.Center) {
                            slots.stage(track, Modifier.size(geometry.artworkDp.dp), 4.dp)
                        }
                        Spacer(Modifier.width(24.dp))
                        Column(Modifier.weight(0.57f)) {
                            SpotifyClassicInfo(track, state, viewModel, slots, onArtist, onAddToPlaylist, immersiveCanvas, Modifier.onSizeChanged { measuredInfoPx = it.height })
                        }
                    }
                } else {
                    Spacer(Modifier.height(artworkGap))
                    Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
                        if (immersiveCanvas && !crossfadeDual) slots.gestures(track, Modifier.size(geometry.artworkDp.dp))
                        else slots.stage(
                            track,
                            Modifier
                                .size(geometry.artworkDp.dp)
                                .shadow(18.dp, RoundedCornerShape(8.dp), clip = false),
                            8.dp
                        )
                    }
                    Box(Modifier.fillMaxWidth().height(artworkGap).padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
                        val line by remember(state.lyrics, state.lyricsSynced, positionProvider) {
                            derivedStateOf {
                                if (state.lyricsSynced) {
                                    state.lyrics.getOrNull(activeLyricIndex(positionProvider(), state.lyrics))?.text.orEmpty()
                                } else ""
                            }
                        }
                        if (line.isNotBlank()) Text(line, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable(onClickLabel = strings.showLyrics, onClick = viewModel::openLyrics))
                    }
                    SpotifyClassicInfo(track, state, viewModel, slots, onArtist, onAddToPlaylist, immersiveCanvas, Modifier.onSizeChanged { measuredInfoPx = it.height })
                }
                Spacer(Modifier.height(16.dp))
            }
            Column(Modifier.widthIn(max = 720.dp).fillMaxWidth().align(Alignment.CenterHorizontally).padding(horizontal = 20.dp)) {
                SpotifyClassicLyricsCard(track, state, viewModel, tone, positionProvider, effectiveOffsetMs)
                Spacer(Modifier.height(16.dp))
                SpotifyClassicRetainedActions(track, slots)
                slots.engagement(track)
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
}

@Composable
private fun SpotifyClassicHeader(track: Track, onCollapse: () -> Unit, onMore: () -> Unit) {
    val s = LocalDerbisStrings.current
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onCollapse, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.KeyboardArrowDown, s.collapsePlayer, tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Column(Modifier.weight(1f).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(s.playingFrom.uppercase(java.util.Locale.forLanguageTag(s.code)), color = Color(0xFFB3B3B3),
                fontSize = 9.5.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.album.ifBlank { track.artist }, color = Color.White, fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onMore, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.MoreVert, s.more, tint = Color.White, modifier = Modifier.size(23.dp))
        }
    }
}

@Composable
private fun SpotifyClassicInfo(
    track: Track, state: DerbisUiState, vm: PlayerViewModel, slots: PlayerDeckSlots, onArtist: (Int) -> Unit, onAddToPlaylist: () -> Unit,
    canvasThumbnail: Boolean, modifier: Modifier = Modifier
) {
    val s = LocalDerbisStrings.current
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp).heightIn(min = 62.dp), verticalAlignment = Alignment.CenterVertically) {
            if (canvasThumbnail) {
                slots.cover(track, 55.dp, 4.dp)
                Spacer(Modifier.width(10.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(track.title, fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = Color.White,
                    maxLines = if (state.animationsEnabled) 1 else 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().derbisMarquee(enabled = state.animationsEnabled, repeatDelayMillis = 3_200))
                Spacer(Modifier.height(2.dp))
                PlayerArtistText(track, Color(0xFFB3B3B3), TextStyle(fontSize = 13.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium), s.openArtist, onArtist)
                val audioSpec by rememberPlayerAudioSpec()
                val qualityLabel = remember(audioSpec) { playerAudioBadgeLabel(audioSpec) }
                if (qualityLabel.isNotEmpty()) {
                    val isLosslessOrAtmos = qualityLabel.contains("FLAC", ignoreCase = true) ||
                        qualityLabel.contains("Lossless", ignoreCase = true) ||
                        qualityLabel.contains("Hi-Fi", ignoreCase = true) ||
                        qualityLabel.contains("Atmos", ignoreCase = true)
                    val badgeColor = if (isLosslessOrAtmos) SpotifyDesign.green else Color(0xFFA0A0A0)
                    val openPipeline = LocalOpenAudioPipeline.current
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(role = Role.Button, onClick = openPipeline ?: vm::openAudioQualityPanel)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(badgeColor)
                        )
                        audioQualityBadgeDrawableRes(qualityLabel)?.let { iconRes ->
                            AudioQualityVectorBadgeIcon(
                                drawableRes = iconRes,
                                tint = badgeColor,
                                height = 10.dp,
                                isPlaying = state.isPlaying
                            )
                        }
                        Text(
                            text = qualityLabel,
                            color = badgeColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            val liked = track.id in state.favoriteIds
            IconToggleButton(checked = liked, onCheckedChange = { vm.toggleFavorite(track) }, modifier = Modifier.size(48.dp)) {
                Icon(if (liked) Icons.Rounded.CheckCircle else Icons.Rounded.AddCircleOutline, s.favoritesPlain,
                    tint = if (liked) SpotifyDesign.green else Color.White, modifier = Modifier.size(28.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        key(track.id) {
            SpotifySeekbar(state.positionMs, state.bufferedPositionMs, state.durationMs, vm::seekTo, Modifier.padding(horizontal = 20.dp))
        }
        }
        slots.error()
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        SpotifyTransport(state.isPlaying, state.isResolving, state.shuffleEnabled, state.repeatMode,
            PlayerControlLabels(s.shuffle, s.previous, s.play, s.pause, s.next, s.repeat),
            vm::toggleShuffle, vm::previous, vm::togglePlay, vm::next, vm::toggleRepeat, Modifier.padding(horizontal = 12.dp))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = vm::openAudioQualityPanel) { Icon(Icons.Rounded.Info, s.audioQuality, tint = Color.White, modifier = Modifier.size(22.dp)) }
            IconButton(onClick = vm::openMixLab) { Icon(Icons.Rounded.Headphones, s.audioEngine, tint = Color.White, modifier = Modifier.size(22.dp)) }
            CastRouteButton(modifier = Modifier.size(48.dp))
            Spacer(Modifier.weight(1f))
            IconButton(onClick = vm::openYoutubeComments) { Icon(Icons.Rounded.ChatBubbleOutline, s.totalComments, tint = Color.White, modifier = Modifier.size(22.dp)) }
            // The existing actions sheet owns the real add-to-playlist flow.
            IconButton(onClick = onAddToPlaylist) { Icon(Icons.Rounded.PlaylistAdd, s.addToPlaylist, tint = Color.White, modifier = Modifier.size(24.dp)) }
            IconButton(onClick = vm::openQueue) { Icon(Icons.AutoMirrored.Rounded.QueueMusic, s.queue, tint = Color.White, modifier = Modifier.size(24.dp)) }
        }
    }
}

@Composable
private fun SpotifyClassicRetainedActions(track: Track, slots: PlayerDeckSlots) {
    val actions = slots.dockActions(track)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        actions.forEach { action ->
            IconButton(onClick = { if (!action.busy) action.onClick() }, enabled = action.enabled, modifier = Modifier.size(48.dp)) {
                Icon(action.icon, action.label, tint = if (action.active) SpotifyDesign.green else Color.White.copy(alpha = 0.8f))
            }
        }
    }
}

@Composable
private fun SpotifyClassicLyricsCard(
    track: Track, state: DerbisUiState, vm: PlayerViewModel, tone: Color,
    positionProvider: () -> Long, effectiveOffsetMs: Long
) {
    val s = LocalDerbisStrings.current
    val lines = remember(state.lyrics) { playerLyricsCardLines(state.lyrics) }
    val shareable = remember(state.lyrics) { spotifyClassicShareLines(state.lyrics) }
    var showOffset by rememberSaveable(track.id) { mutableStateOf(false) }
    var shareSelecting by rememberSaveable(track.id) { mutableStateOf(false) }
    var selected by remember(track.id, state.lyrics) { mutableStateOf(setOf<Int>()) }
    var snapshot by remember(track.id) { mutableStateOf<LyricsShareSnapshot?>(null) }
    Surface(color = tone, contentColor = Color.White, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(s.lyrics, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (state.lyricsSynced && lines.isNotEmpty()) IconButton(onClick = { showOffset = !showOffset }) {
                    Icon(Icons.Rounded.Timer, s.lyricsCalibrate, tint = Color.White, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { selected = emptySet(); shareSelecting = true }, enabled = shareable.isNotEmpty()) {
                    Icon(Icons.Rounded.Share, s.shareLyrics, tint = Color.White.copy(alpha = if (shareable.isEmpty()) 0.4f else 1f), modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = vm::openLyrics) {
                    Icon(Icons.Rounded.OpenInFull, s.playerLyricsOpenFull, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
            if (showOffset && state.lyricsSynced) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { vm.adjustLyricsTrackOffset(track.id, -500L) }) { Icon(Icons.Rounded.Remove, s.lyricsOffsetEarlier, tint = Color.White) }
                    Text(formatLyricsOffsetSeconds(state.lyricsLatencyProfiles.trackOffsetMs(track.id)), color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.setLyricsTrackOffset(track.id, 0L) }) { Text(s.lyricsOffsetReset, color = Color.White) }
                    IconButton(onClick = { vm.adjustLyricsTrackOffset(track.id, 500L) }) { Icon(Icons.Rounded.Add, s.lyricsOffsetLater, tint = Color.White) }
                }
            }
            Spacer(Modifier.height(14.dp))
            Box(Modifier.fillMaxWidth().height(280.dp)) {
                if (lines.isEmpty()) {
                    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                        if (state.lyricsLoading) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.height(12.dp))
                        Text(if (state.lyricsLoading) s.playerLyricsSearching else s.playerLyricsUnavailable,
                            color = Color.White.copy(alpha = 0.8f), textAlign = TextAlign.Center)
                        if (!state.lyricsLoading) TextButton(onClick = vm::openLyrics) { Text(s.changeLyrics, color = Color.White) }
                    }
                } else key(track.id) {
                    SpotifyClassicLyricsList(state, positionProvider, effectiveOffsetMs) { fraction -> vm.seekTo(fraction) }
                }
            }
            Spacer(Modifier.height(14.dp))
            if (lines.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White)
                            .clickable(role = Role.Button, onClick = vm::openLyrics)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(s.showLyrics, color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(if (state.lyricsSynced) s.lyricsSyncedStatus else s.lyricsUnsyncedStatus,
                            fontSize = 11.sp, color = Color.White.copy(alpha = 0.78f), maxLines = 1)
                        if (state.lyricsProvider.isNotBlank()) Text(state.lyricsProvider, fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.78f), maxLines = 1)
                    }
                }
            }
        }
    }
    if (shareSelecting) AlertDialog(
        onDismissRequest = { shareSelecting = false }, title = { Text(s.selectVerses) },
        text = {
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                itemsIndexed(shareable) { index, line ->
                    val canSelect = index in selected || selected.size < LYRICS_SHARE_MAX_LINES
                    Row(Modifier.fillMaxWidth().clickable(enabled = canSelect) { selected = if (index in selected) selected - index else selected + index }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(index in selected, enabled = canSelect, onCheckedChange = { selected = if (it) selected + index else selected - index })
                        Text(line.text, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(enabled = selected.isNotEmpty(), onClick = {
            snapshot = lyricsShareSnapshot(track, selected.sorted().mapNotNull(shareable::getOrNull))
            shareSelecting = false
        }) { Text(s.shareLyricsContinue) } },
        dismissButton = { TextButton(onClick = { shareSelecting = false }) { Text(s.cancel) } }
    )
    snapshot?.let { captured -> LyricsShareSheet(captured) { snapshot = null } }
}

@Composable
private fun SpotifyClassicLyricsList(state: DerbisUiState, positionProvider: () -> Long, offsetMs: Long, onSeek: (Float) -> Unit) {
    val lines = remember(state.lyrics) { playerLyricsCardLines(state.lyrics) }
    val currentPosition by rememberUpdatedState(positionProvider)
    val active by remember(lines, state.lyricsSynced) { derivedStateOf { if (state.lyricsSynced) activeLyricIndex(currentPosition(), lines) else -1 } }
    val list = rememberLazyListState()
    var manual by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var released by remember { mutableIntStateOf(0) }
    LaunchedEffect(list) {
        list.interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> { dragging = true; manual = true }
                is DragInteraction.Stop, is DragInteraction.Cancel -> { dragging = false; released++ }
            }
        }
    }
    LaunchedEffect(released, dragging) { if (released > 0 && !dragging) { delay(2_600); manual = false } }
    LaunchedEffect(active, manual, lines) {
        if (active in lines.indices && !manual) {
            if (state.animationsEnabled) list.animateScrollToItem(active) else list.scrollToItem(active)
        }
    }
    LazyColumn(state = list, contentPadding = PaddingValues(top = 18.dp, bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        itemsIndexed(lines, key = { i, line -> "$i:${line.startMs}" }) { index, line ->
            val fraction = spotifyClassicSeekFraction(line, state.lyricsSynced, offsetMs, state.durationMs)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).clickable(enabled = fraction != null, role = Role.Button) { fraction?.let(onSeek) }.padding(vertical = 4.dp)) {
                Text(line.text, color = if (!state.lyricsSynced || index == active) Color.White else Color.White.copy(alpha = 0.45f),
                    fontSize = 23.sp, lineHeight = 31.sp, fontWeight = FontWeight.Bold)
                if (state.lyricsTranslationEnabled && line.translated.isNotBlank()) Text(line.translated,
                    color = Color.White.copy(alpha = 0.78f), fontSize = 15.sp, lineHeight = 21.sp)
            }
        }
    }
}
