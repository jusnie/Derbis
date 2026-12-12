package com.yasuda.derbis.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import java.util.Locale

/** Original Derbis TIDAL-style presentation; no TIDAL account or audio-quality claims. */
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
    onShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onRepeat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalDerbisStrings.current
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(
        modifier.fillMaxSize().testTag("tidal-player-scene").semantics { testTagsAsResourceId = true }
            .background(Brush.verticalGradient(listOf(Color(0xFF181B1F), TidalDesign.black, TidalDesign.black)))
            .derbisSafeTopPadding().navigationBarsPadding()
    ) {
        val geometry = tidalPlayerGeometry(maxWidth.value, maxHeight.value, fontScale, artworkCap.value)
        val gutter = geometry.gutterDp.dp
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = gutter)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onCollapse, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowDown, strings.collapsePlayer, tint = TidalDesign.white)
                }
                Column(Modifier.weight(1f).padding(horizontal = 8.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(strings.playingFrom.uppercase(Locale.forLanguageTag(strings.code)),
                        color = TidalDesign.muted, fontSize = 10.sp, letterSpacing = 1.4.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    Text(track.album.ifBlank { track.artist }, color = TidalDesign.white,
                        fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onMore, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.MoreHoriz, strings.more, tint = TidalDesign.white)
                }
            }
            Spacer(Modifier.height(if (geometry.wide) 18.dp else 24.dp))
            val artwork: @Composable () -> Unit = {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(geometry.artworkDp.dp)) {
                        slots.stage(track, Modifier.fillMaxSize(), 6.dp)
                        slots.gestures(track, Modifier.matchParentSize())
                    }
                }
            }
            val details: @Composable () -> Unit = {
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(track.title, color = TidalDesign.white, fontSize = 28.sp, lineHeight = 34.sp,
                                fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(8.dp))
                            PlayerArtistText(track, TidalDesign.muted, TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
                                strings.openArtist, onArtist, Modifier.fillMaxWidth().heightIn(min = 32.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        IconToggleButton(isFavorite, { onFavorite() }, modifier = Modifier.size(48.dp)) {
                            Icon(if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                strings.favoritesPlain, tint = if (isFavorite) TidalDesign.accent else TidalDesign.white,
                                modifier = Modifier.size(26.dp))
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    // Existing slot preserves scrubbing, buffering, duration and stream errors.
                    slots.progress(PlayerProgressStyle.Classic)
                    Spacer(Modifier.height(4.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        TidalMusicTransport(isPlaying, isResolving, shuffleOn, repeatMode, labels,
                            onShuffle, onPrevious, onTogglePlay, onNext, onRepeat)
                    }
                    Spacer(Modifier.height(28.dp))
                    TidalPlayerActions(slots.dockActions(track))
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
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun TidalPlayerActions(actions: List<PlayerDockAction>) {
    if (actions.isEmpty()) return
    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        actions.forEach { action -> key(action.key) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = action.onClick, enabled = action.enabled && !action.busy,
                    modifier = Modifier.size(48.dp).semantics {
                        action.stateDescription?.let { stateDescription = it }
                        if (action.toggle) toggleableState = ToggleableState(action.active)
                    }) {
                    if (action.busy) DerbisLoadingIndicator(color = TidalDesign.muted, modifier = Modifier.size(22.dp))
                    else Icon(action.icon, action.label, modifier = Modifier.size(22.dp),
                        tint = if (!action.enabled) TidalDesign.muted.copy(alpha = 0.4f)
                            else if (action.active) TidalDesign.accent else TidalDesign.muted)
                }
                Text(action.label, color = TidalDesign.muted, fontSize = 11.sp, lineHeight = 15.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 4.dp))
            }
        } }
    }
}

@Composable
private fun TidalMusicTransport(
    isPlaying: Boolean, isResolving: Boolean, shuffleOn: Boolean, repeatMode: RepeatMode,
    labels: PlayerControlLabels, onShuffle: () -> Unit, onPrevious: () -> Unit,
    onTogglePlay: () -> Unit, onNext: () -> Unit, onRepeat: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        TidalModeButton(Icons.Rounded.Shuffle, labels.shuffle, shuffleOn, onShuffle)
        IconButton(onClick = onPrevious, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.SkipPrevious, labels.previous, tint = TidalDesign.white, modifier = Modifier.size(32.dp))
        }
        Box(Modifier.size(72.dp).clip(CircleShape).background(TidalDesign.white)
            .clickable(role = Role.Button, onClick = onTogglePlay)
            .semantics { contentDescription = if (isPlaying) labels.pause else labels.play }, contentAlignment = Alignment.Center) {
            if (isResolving) DerbisLoadingIndicator(color = TidalDesign.black, modifier = Modifier.size(28.dp))
            else Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null,
                tint = TidalDesign.black, modifier = Modifier.size(38.dp))
        }
        IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.SkipNext, labels.next, tint = TidalDesign.white, modifier = Modifier.size(32.dp))
        }
        TidalModeButton(if (repeatMode == RepeatMode.One) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            labels.repeat, repeatMode != RepeatMode.Off, onRepeat)
    }
}

@Composable
private fun TidalModeButton(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconToggleButton(active, { onClick() }, modifier = Modifier.size(48.dp)) {
            Icon(icon, label, tint = if (active) TidalDesign.white else TidalDesign.muted, modifier = Modifier.size(22.dp))
        }
        Box(Modifier.size(3.dp).clip(CircleShape).background(if (active) TidalDesign.accent else Color.Transparent))
    }
}
