package com.yasuda.derbis.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.domain.RepeatMode
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.domain.ArtistHit
import coil3.compose.AsyncImage
import com.yasuda.derbis.ui.components.DerbisLoadingIndicator
import com.yasuda.derbis.ui.components.PlayerControlLabels
import com.yasuda.derbis.ui.derbisSafeTopPadding
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.theme.TidalDesign
import com.yasuda.derbis.ui.theme.TidalIcons

/** Mobile 2026 reference hierarchy; the existing deck still owns media state and every action. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TidalMusicPlayerScene(
    track: Track,
    artists: List<ArtistHit>,
    artworkColor: Color,
    slots: PlayerDeckSlots,
    artworkCap: Dp,
    isPlaying: Boolean,
    isResolving: Boolean,
    shuffleOn: Boolean,
    repeatMode: RepeatMode,
    labels: PlayerControlLabels,
    isFavorite: Boolean,
    onFavorite: () -> Unit,
    onArtist: (Int) -> Unit,
    onCollapse: () -> Unit,
    onMore: () -> Unit,
    onOutput: () -> Unit,
    onShare: () -> Unit,
    onShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onRepeat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalDerbisStrings.current
    val fontScale = LocalDensity.current.fontScale
    val actions = slots.dockActions(track)
    val lyricsAction = actions.firstOrNull { it.key == "lyrics" }
    BackHandler(onBack = onCollapse)
    val canvas = remember(artworkColor) { tidalPlayerCanvas(artworkColor) }
    BoxWithConstraints(
        modifier.fillMaxSize().testTag("tidal-player-scene").semantics { testTagsAsResourceId = true }
            .background(canvas).derbisSafeTopPadding().navigationBarsPadding()
    ) {
        val geometry = tidalPlayerGeometry(maxWidth.value, maxHeight.value, fontScale, artworkCap.value)
        val gutter = geometry.gutterDp.dp
        val scroll = rememberScrollState()
        val artwork: @Composable () -> Unit = {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.size(geometry.artworkDp.dp)) {
                    slots.stage(track, Modifier.fillMaxSize(), 0.dp)
                    slots.gestures(track, Modifier.matchParentSize())
                }
            }
        }
        val metadataAndProgress: @Composable () -> Unit = {
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).semantics {
                        contentDescription = strings.playingFrom + ": " + track.album.ifBlank { track.artist }
                    }) {
                        Text(track.title, color = TidalDesign.white, fontSize = 18.sp, lineHeight = 24.sp,
                            fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(4.dp))
                        PlayerArtistText(track, Color.White.copy(alpha = TidalMutedContentAlpha), TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
                            strings.openArtist, onArtist, Modifier.fillMaxWidth().heightIn(min = 24.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    IconToggleButton(isFavorite, { onFavorite() }, modifier = Modifier.size(48.dp)) {
                        Icon(if (isFavorite) TidalIcons.Check else TidalIcons.Add,
                            strings.favoritesPlain, tint = TidalDesign.white, modifier = Modifier.size(24.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                // The production slot preserves seeking, duration, buffering and stream errors.
                key(track.id) { slots.progress(PlayerProgressStyle.Classic) }
            }
        }
        val controlsAndFooter: @Composable () -> Unit = {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                TidalMusicTransport(isPlaying, isResolving, shuffleOn, repeatMode, labels,
                    onShuffle, onPrevious, onTogglePlay, onNext, onRepeat)
            }
            Spacer(Modifier.height(12.dp))
            TidalPlayerActions(actions.filter { it.key == "queue" }, lyricsAction, onShare, onMore)
        }
        // Minimum viewport height anchors the footer; actual content height decides scrolling.
        // No estimated "fits" budget: wrapped titles, errors and font scale can all add height.
        Column(Modifier.fillMaxSize().verticalScroll(scroll).heightIn(min = maxHeight)
            .padding(horizontal = gutter), verticalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TidalArtistPortraits(artists, onArtist)
                    Box(Modifier.weight(1f).heightIn(min = 48.dp), contentAlignment = Alignment.CenterEnd) {
                        if (lyricsAction != null) TextButton(onClick = lyricsAction.onClick,
                            enabled = lyricsAction.enabled && !lyricsAction.busy,
                            contentPadding = PaddingValues(horizontal = 16.dp), shape = CircleShape,
                            colors = ButtonDefaults.textButtonColors(containerColor = Color.White.copy(alpha = 0.09f),
                                contentColor = TidalDesign.white)) {
                            Text(lyricsAction.label, fontSize = 12.sp, lineHeight = 16.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    IconButton(onClick = onOutput, modifier = Modifier.size(48.dp)) {
                        Box(Modifier.size(32.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.07f)),
                            contentAlignment = Alignment.Center) {
                            Icon(TidalIcons.Output, strings.phoneSpeaker, tint = TidalDesign.white, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Spacer(Modifier.height(if (geometry.wide) 16.dp else (geometry.artworkTopDp - 48f).coerceAtLeast(0f).dp))
                if (geometry.wide) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gutter), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { artwork() }
                        Column(Modifier.weight(1f)) { metadataAndProgress(); Spacer(Modifier.height(16.dp)); controlsAndFooter() }
                    }
                } else {
                    artwork()
                    Spacer(Modifier.height(geometry.artworkGapDp.dp))
                    metadataAndProgress()
                }
            }
            Column(Modifier.fillMaxWidth()) {
                if (!geometry.wide) {
                    // Leave only the required gap here; SpaceBetween supplies spare room.
                    Spacer(Modifier.height(4.dp))
                    controlsAndFooter()
                }
                if (fontScale > 1.3f || geometry.wide) slots.engagement(track)
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
internal fun TidalArtistPortraits(artists: List<ArtistHit>, onArtist: (Int) -> Unit) {
    val strings = LocalDerbisStrings.current
    Row {
        val portrait: @Composable (ArtistHit?, Int) -> Unit = { artist, index ->
            IconButton(onClick = { onArtist(index) }, modifier = Modifier.size(48.dp).semantics {
                contentDescription = strings.openArtist + (artist?.name?.takeIf { it.isNotBlank() }?.let { ": $it" } ?: "")
            }) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center) {
                    Icon(TidalIcons.Person, null, tint = TidalDesign.white, modifier = Modifier.size(18.dp))
                    if (artist != null && artist.thumbnailUrl.isNotBlank()) key(artist.browseId, artist.thumbnailUrl) {
                        AsyncImage(artist.thumbnailUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
        if (artists.isEmpty()) portrait(null, 0)
        else artists.take(2).forEachIndexed { index, artist -> portrait(artist, index) }
    }
}

@Composable
private fun TidalPlayerActions(actions: List<PlayerDockAction>, lyricsAction: PlayerDockAction?,
    onShare: () -> Unit, onMore: () -> Unit) {
    val strings = LocalDerbisStrings.current
    val queue: @Composable () -> Unit = {
        Row {
            actions.forEach { action -> key(action.key) {
                IconButton(onClick = action.onClick, enabled = action.enabled && !action.busy,
                    modifier = Modifier.size(48.dp).semantics {
                        action.stateDescription?.let { stateDescription = it }
                        if (action.toggle) toggleableState = ToggleableState(action.active)
                    }) {
                    Box(Modifier.size(32.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center) {
                        if (action.busy) DerbisLoadingIndicator(color = TidalDesign.white, modifier = Modifier.size(18.dp))
                        else Icon(TidalIcons.Queue, action.label, modifier = Modifier.size(18.dp),
                            tint = if (action.enabled) TidalDesign.white else TidalDesign.white.copy(alpha = 0.4f))
                    }
                }
            } }
        }
    }
    val selector: @Composable () -> Unit = {
        if (lyricsAction != null) Box(Modifier.width(96.dp).height(48.dp), contentAlignment = Alignment.Center) {
            Row(Modifier.width(28.dp).height(18.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.5f)),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(Color.White))
                Box(Modifier.size(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.35f)))
            }
            // Two real navigation targets: current Player and the existing Lyrics route.
            Row(Modifier.fillMaxSize().selectableGroup()) {
                Box(Modifier.size(48.dp).selectable(selected = true, role = Role.Tab, onClick = {})
                    .semantics { contentDescription = strings.player })
                Box(Modifier.size(48.dp).selectable(selected = false, role = Role.Tab,
                    enabled = lyricsAction.enabled && !lyricsAction.busy, onClick = lyricsAction.onClick)
                    .semantics { contentDescription = lyricsAction.label })
            }
        }
    }
    val shareAndMore: @Composable () -> Unit = {
        Row {
            IconButton(onClick = onShare, modifier = Modifier.size(48.dp)) {
                Box(Modifier.size(32.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
                    Icon(TidalIcons.ShareAndroid, strings.shareSong, tint = TidalDesign.white, modifier = Modifier.size(18.dp))
                }
            }
            IconButton(onClick = onMore, modifier = Modifier.size(48.dp)) {
                Box(Modifier.size(32.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
                    Icon(TidalIcons.More, strings.more, tint = TidalDesign.white, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (tidalFooterNeedsTwoRows(maxWidth.value)) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    queue(); shareAndMore()
                }
                selector()
            }
        } else {
            Box(Modifier.fillMaxWidth().height(48.dp)) {
                Box(Modifier.align(Alignment.CenterStart)) { queue() }
                Box(Modifier.align(Alignment.Center)) { selector() }
                Box(Modifier.align(Alignment.CenterEnd)) { shareAndMore() }
            }
        }
    }
}

@Composable
private fun TidalMusicTransport(
    isPlaying: Boolean, isResolving: Boolean, shuffleOn: Boolean, repeatMode: RepeatMode,
    labels: PlayerControlLabels, onShuffle: () -> Unit, onPrevious: () -> Unit,
    onTogglePlay: () -> Unit, onNext: () -> Unit, onRepeat: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        TidalModeButton(TidalIcons.Shuffle, labels.shuffle, shuffleOn, onShuffle)
        IconButton(onClick = onPrevious, modifier = Modifier.size(48.dp)) {
            Icon(TidalIcons.Previous, labels.previous, tint = TidalDesign.white, modifier = Modifier.size(28.dp))
        }
        IconButton(onClick = onTogglePlay, modifier = Modifier.size(64.dp)) {
            if (isResolving) DerbisLoadingIndicator(color = TidalDesign.white, modifier = Modifier.size(28.dp))
            else Icon(if (isPlaying) TidalIcons.Pause else TidalIcons.Play,
                if (isPlaying) labels.pause else labels.play, tint = TidalDesign.white, modifier = Modifier.size(40.dp))
        }
        IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
            Icon(TidalIcons.Next, labels.next, tint = TidalDesign.white, modifier = Modifier.size(28.dp))
        }
        TidalModeButton(if (repeatMode == RepeatMode.One) TidalIcons.RepeatOne else TidalIcons.Repeat,
            labels.repeat, repeatMode != RepeatMode.Off, onRepeat)
    }
}

@Composable
private fun TidalModeButton(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    IconToggleButton(active, { onClick() }, modifier = Modifier.size(48.dp)) {
        Icon(icon, label, tint = if (active) TidalDesign.white else TidalDesign.white.copy(alpha = TidalMutedContentAlpha), modifier = Modifier.size(22.dp))
    }
}
