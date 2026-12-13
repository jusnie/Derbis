package com.yasuda.derbis.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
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
    // Actual track palette, not an invented album/quality badge or a fixed generic black gradient.
    val canvas = lerp(Color(track.accentStart), Color.Black, 0.38f)
    BoxWithConstraints(
        modifier.fillMaxSize().testTag("tidal-player-scene").semantics { testTagsAsResourceId = true }
            .background(canvas).derbisSafeTopPadding().navigationBarsPadding()
    ) {
        val geometry = tidalPlayerGeometry(maxWidth.value, maxHeight.value, fontScale, artworkCap.value)
        val gutter = geometry.gutterDp.dp
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = gutter)) {
            // The handle is also a full-sized accessible collapse target.
            Box(Modifier.fillMaxWidth().height(36.dp).clickable(role = Role.Button, onClick = onCollapse)
                .semantics { contentDescription = strings.collapsePlayer }, contentAlignment = Alignment.Center) {
                Box(Modifier.width(32.dp).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.3f)))
            }
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // No fabricated artist portrait: use the actual artist's initial when none is supplied.
                Box(Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f))
                    .clickable(role = Role.Button) { onArtist(0) }
                    .semantics { contentDescription = strings.openArtist + ": " + track.artist }, contentAlignment = Alignment.Center) {
                    Text(track.artist.trim().take(1).uppercase(), color = TidalDesign.white, fontSize = 14.sp)
                }
                Spacer(Modifier.weight(1f))
                if (lyricsAction != null) {
                    TextButton(onClick = lyricsAction.onClick, enabled = lyricsAction.enabled && !lyricsAction.busy,
                        shape = CircleShape, colors = ButtonDefaults.textButtonColors(
                            containerColor = Color.White.copy(alpha = 0.09f), contentColor = TidalDesign.white)) {
                        Text(lyricsAction.label, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                IconButton(onClick = onOutput, modifier = Modifier.size(48.dp)) {
                    Icon(TidalIcons.Output, strings.phoneSpeaker, tint = TidalDesign.white, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.height(if (geometry.wide) 16.dp else 32.dp))
            val artwork: @Composable () -> Unit = {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(geometry.artworkDp.dp)) {
                        slots.stage(track, Modifier.fillMaxSize(), 0.dp)
                        slots.gestures(track, Modifier.matchParentSize())
                    }
                }
            }
            val details: @Composable () -> Unit = {
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).semantics {
                            contentDescription = strings.playingFrom + ": " + track.album.ifBlank { track.artist }
                        }) {
                            Text(track.title, color = TidalDesign.white, fontSize = 20.sp, lineHeight = 26.sp,
                                fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(4.dp))
                            PlayerArtistText(track, Color.White.copy(alpha = 0.65f), TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
                                strings.openArtist, onArtist, Modifier.fillMaxWidth().heightIn(min = 32.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        IconToggleButton(isFavorite, { onFavorite() }, modifier = Modifier.size(48.dp)) {
                            Icon(if (isFavorite) TidalIcons.Check else TidalIcons.Add,
                                strings.favoritesPlain, tint = TidalDesign.white, modifier = Modifier.size(24.dp))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    // The production slot preserves seeking, duration, buffering and stream errors.
                    slots.progress(PlayerProgressStyle.Classic)
                    Spacer(Modifier.height(4.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        TidalMusicTransport(isPlaying, isResolving, shuffleOn, repeatMode, labels,
                            onShuffle, onPrevious, onTogglePlay, onNext, onRepeat)
                    }
                    Spacer(Modifier.height(16.dp))
                    TidalPlayerActions(actions.filter { it.key == "queue" }, onShare, onMore)
                    slots.engagement(track)
                }
            }
            if (geometry.wide) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gutter), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { artwork() }
                    Box(Modifier.weight(1f)) { details() }
                }
            } else {
                artwork()
                Spacer(Modifier.height(28.dp))
                details()
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TidalPlayerActions(actions: List<PlayerDockAction>, onShare: () -> Unit, onMore: () -> Unit) {
    val strings = LocalDerbisStrings.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        actions.forEach { action -> key(action.key) {
            IconButton(onClick = action.onClick, enabled = action.enabled && !action.busy,
                modifier = Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)).semantics {
                    action.stateDescription?.let { stateDescription = it }
                    if (action.toggle) toggleableState = ToggleableState(action.active)
                }) {
                if (action.busy) DerbisLoadingIndicator(color = TidalDesign.white, modifier = Modifier.size(22.dp))
                else Icon(when (action.key) {
                    "queue" -> TidalIcons.Queue
                    "download" -> if (action.active) TidalIcons.Check else TidalIcons.Download
                    else -> action.icon // Keep user-facing Derbis features; do not fake a TIDAL destination.
                }, action.label, modifier = Modifier.size(22.dp),
                    tint = if (action.enabled) TidalDesign.white else TidalDesign.white.copy(alpha = 0.4f))
            }
        } }
        Spacer(Modifier.weight(1f))
        Row(Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.08f))) {
            IconButton(onClick = onShare, modifier = Modifier.size(48.dp)) {
                Icon(TidalIcons.Share, strings.shareSong, tint = TidalDesign.white, modifier = Modifier.size(22.dp))
            }
            IconButton(onClick = onMore, modifier = Modifier.size(48.dp)) {
                Icon(TidalIcons.More, strings.more, tint = TidalDesign.white, modifier = Modifier.size(22.dp))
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
        Icon(icon, label, tint = if (active) TidalDesign.white else TidalDesign.white.copy(alpha = 0.42f), modifier = Modifier.size(22.dp))
    }
}
