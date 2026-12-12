package com.yasuda.derbis.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.domain.DerbisDockActions
import com.yasuda.derbis.domain.DerbisDockIcons
import com.yasuda.derbis.domain.DerbisTab
import com.yasuda.derbis.domain.DerbisTabBarConfig
import com.yasuda.derbis.feature.radio.isLiveRadio
import com.yasuda.derbis.ui.components.DerbisLoadingIndicator
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.player.*
import com.yasuda.derbis.ui.theme.LocalDerbisHaptics
import com.yasuda.derbis.ui.theme.TidalDesign

internal val TidalDockSurface = Color(0xFF1E1E1E)
internal val TidalDockSelected = Color(0xFF2D2D2D)
internal val TidalDockIdle = Color(0xFF777777)
internal val TidalDockNavigationHeight = 64.dp

internal fun tidalDockMiniHeight(fontScale: Float): Float = maxOf(80f, 40f * fontScale + 24f)

/** Only the untouched default gets Tidal's Home / Explore / Search / Collection order. */
internal fun tidalDockEntries(entries: List<DerbisDockEntry>, defaultOrder: Boolean): List<DerbisDockEntry> {
    if (!defaultOrder) return entries
    val order = listOf(DerbisDockActions.Home, DerbisDockActions.Explore, DerbisDockActions.Search, DerbisDockActions.Library)
    return entries.sortedBy { order.indexOf(it.action).let { index -> if (index < 0) order.size else index } }
}

/** One opaque floating surface, not two independently styled pills. Shared by the app and audit. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TidalBottomChrome(
    modifier: Modifier = Modifier,
    mini: @Composable () -> Unit,
    dock: @Composable () -> Unit,
) {
    Column(modifier.widthIn(max = 560.dp).fillMaxWidth().navigationBarsPadding()
        .padding(horizontal = 8.dp, vertical = 8.dp)
        .clip(RoundedCornerShape(40.dp)).background(TidalDockSurface)
        .testTag("tidal-bottom-chrome").semantics { testTagsAsResourceId = true }) {
        mini()
        dock()
    }
}

@Composable
internal fun TidalMiniPlayer(
    model: MiniPlayerModel,
    morphAnchors: PlayerMorphAnchors,
    artworkHidden: () -> Boolean,
    playbackActions: MiniPlayerPlaybackActions,
    expansionActions: MiniPlayerExpansionActions,
) {
    val s = LocalDerbisStrings.current
    val track = model.track
    val liveRadio = track.isLiveRadio()
    val horizontalGestures = miniPlayerHorizontalGesturesEnabled(model.gesturesEnabled, model.swipeTrackChangeEnabled, liveRadio)
    val swipe = rememberPlayerSwipeMotion(model.animated)
    val haptics = LocalDerbisHaptics.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val fontScale = LocalDensity.current.fontScale
    Row(Modifier.fillMaxWidth().testTag("tidal-mini-player").heightIn(min = tidalDockMiniHeight(fontScale).dp)
        .playerMorphAnchor(morphAnchors, PlayerMorphSlot.MiniCard)
        .playerAxisDragGestures(key = "tidal-mini:${track.id}:$horizontalGestures", enabled = model.gesturesEnabled,
            rightToLeft = rtl, edgeZonesEnabled = false) { event ->
            handleMiniPlayerDragEvent(event, track.id, playbackActions, expansionActions, haptics, horizontalGestures, swipe)
        }
        .clickable(onClickLabel = s.expandPlayer, role = Role.Button, onClick = playbackActions.open)
        .padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).clip(RoundedCornerShape(2.dp))
            .onSizeChanged { swipe.carryLimitPx = it.width * 0.5f }
            .graphicsLayer { translationX = swipe.offsetFor(track.id) },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(44.dp).playerMorphAnchor(morphAnchors, PlayerMorphSlot.Mini)
                .clip(RoundedCornerShape(2.dp)).graphicsLayer { alpha = if (artworkHidden()) 0f else 1f }) {
                CoverImage(track, Modifier.fillMaxSize())
            }
            Column(Modifier.weight(1f)) {
                Text(track.title, color = TidalDesign.white, fontSize = 14.sp, lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (liveRadio) model.liveNowPlaying.ifBlank { track.artist } else track.artist,
                    color = TidalDesign.muted, fontSize = 14.sp, lineHeight = 20.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(8.dp))
        val playTouch = rememberTidalLiquidTouch(animationsEnabled = model.animated)
        Box(Modifier.size(48.dp)
            .semantics { contentDescription = if (model.isPlaying) s.pause else s.play }
            .clickable(interactionSource = playTouch.source, indication = null, role = Role.Button) {
                playTouch.click()
                playbackActions.toggle()
            }, contentAlignment = Alignment.Center) {
            Box(Modifier.size(40.dp).tidalLiquidWave({ playTouch.progress.value })
                .background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                if (model.isResolving) DerbisLoadingIndicator(color = Color.Black, modifier = Modifier.size(20.dp))
                else Icon(if (model.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    null, tint = Color.Black, modifier = Modifier.size(28.dp))
            }
        }
        val nextTouch = rememberTidalLiquidTouch(enabled = !liveRadio, animationsEnabled = model.animated)
        Box(Modifier.size(48.dp).clickable(interactionSource = nextTouch.source, indication = null,
            enabled = !liveRadio, role = Role.Button) {
            nextTouch.click()
            playbackActions.next()
        }, contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.SkipNext, s.next, tint = if (liveRadio) TidalDockIdle else TidalDesign.white,
                modifier = Modifier.size(26.dp).tidalLiquidWave({ nextTouch.progress.value }))
        }
    }
}

@Composable
internal fun TidalBottomTabs(config: DerbisTabBarConfig, selected: DerbisTab, onAction: (DerbisDockEntry) -> Unit) {
    val entries = tidalDockEntries(rememberDockEntries(config), config.items == DerbisTabBarConfig.defaultItems())
    val selectedKey = derbisDockSelectionKey(selected)
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
        // Five/six custom slots keep accessible targets on narrow screens; never drop a destination.
        val slotWidth = maxOf(48.dp, maxWidth / entries.size.coerceAtLeast(1))
        val activeIndex = entries.indexOfFirst { derbisDockEntrySelected(it, selectedKey) }
        val motionAllowed = LocalAnimationsEnabled.current
        val position by animateFloatAsState(activeIndex.coerceAtLeast(0).toFloat(),
            animationSpec = if (motionAllowed) tween(420) else snap(), label = "tidal-liquid-selection")
        val selectionPhase = remember { androidx.compose.animation.core.Animatable(1f) }
        var previousKey by remember { mutableStateOf(selectedKey) }
        LaunchedEffect(selectedKey, motionAllowed) {
            if (motionAllowed && previousKey != selectedKey) {
                previousKey = selectedKey
                selectionPhase.snapTo(0f)
                selectionPhase.animateTo(1f, tween(560, easing = androidx.compose.animation.core.LinearEasing))
            } else {
                previousKey = selectedKey
                selectionPhase.snapTo(1f)
            }
        }
        // Highlight and slots share scroll coordinates. Relative offset mirrors correctly in RTL.
        Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            Box(Modifier.width(slotWidth * entries.size).height(48.dp)) {
                if (activeIndex >= 0) Box(Modifier.offset(x = slotWidth * (if (motionAllowed) position else activeIndex.toFloat()))
                    .width(slotWidth).height(48.dp)
                    .tidalLiquidWave({ if (motionAllowed) selectionPhase.value else 1f }, amplitude = 3.2f)
                    .background(TidalDockSelected, CircleShape))
                Row(Modifier.selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                    entries.forEach { entry ->
                        key(entry.key) {
                            val active = derbisDockEntrySelected(entry, selectedKey)
                            val color = if (active) TidalDesign.white else TidalDockIdle
                            val touch = rememberTidalLiquidTouch()
                            Box(Modifier.width(slotWidth).height(48.dp)
                                .selectable(selected = active, interactionSource = touch.source, indication = null,
                                    role = Role.Tab, onClick = { touch.click(); onAction(entry) })
                                .semantics { contentDescription = entry.spoken }, contentAlignment = Alignment.Center) {
                                Box(Modifier.tidalLiquidWave({ touch.progress.value }), contentAlignment = Alignment.Center) {
                                    // Respect user-picked icons; only skin the catalog's builtin glyphs.
                                    val skinGlyph = entry.key == entry.action && entry.iconId == DerbisDockIcons.defaultFor(entry.action)
                                    when {
                                        skinGlyph && entry.action == DerbisDockActions.Home -> TidalHomeNote(color)
                                        skinGlyph && entry.action == DerbisDockActions.Library -> TidalCollectionGlyph(color)
                                        skinGlyph && entry.action == DerbisDockActions.Explore -> Icon(Icons.Outlined.Explore, null, tint = color, modifier = Modifier.size(26.dp))
                                        else -> Icon(if (active) entry.icon else entry.unselectedIcon, null, tint = color, modifier = Modifier.size(26.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TidalHomeNote(color: Color) {
    Canvas(Modifier.size(28.dp)) {
        val unit = size.width / 28f
        fun p(x: Float, y: Float) = Offset(x * unit, y * unit)
        drawLine(color, p(9f, 22f), p(9f, 5f), 2.3f * unit)
        drawLine(color, p(22f, 19f), p(22f, 2f), 2.3f * unit)
        drawLine(color, p(9f, 5f), p(22f, 2f), 2.3f * unit)
        drawOval(color, p(2f, 19f), androidx.compose.ui.geometry.Size(8f * unit, 6f * unit))
        drawOval(color, p(15f, 16f), androidx.compose.ui.geometry.Size(8f * unit, 6f * unit))
    }
}

@Composable
private fun TidalCollectionGlyph(color: Color) {
    Canvas(Modifier.size(28.dp)) {
        val unit = size.width / 28f
        drawLine(color, Offset(7f * unit, 4f * unit), Offset(2f * unit, 25f * unit), 2.7f * unit, StrokeCap.Butt)
        drawLine(color, Offset(14f * unit, 4f * unit), Offset(14f * unit, 25f * unit), 2.7f * unit, StrokeCap.Butt)
        drawLine(color, Offset(22f * unit, 4f * unit), Offset(22f * unit, 25f * unit), 2.7f * unit, StrokeCap.Butt)
    }
}
