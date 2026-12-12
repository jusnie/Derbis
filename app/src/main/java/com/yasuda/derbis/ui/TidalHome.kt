package com.yasuda.derbis.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.domain.ExploreZone
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.ui.components.DerbisLoadingIndicator
import com.yasuda.derbis.ui.components.DerbisPlayingIndicator
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.theme.TidalDesign

/** Only renderers change: the existing home feed still owns order, refresh and visibility. */
internal fun tidalHomeShortcutColumns(width: Float, fontScale: Float): Int = when {
    width < 340f || fontScale > 1.3f -> 1
    width >= 720f -> 3
    else -> 2
}

internal fun tidalHomeCardWidth(width: Float, fontScale: Float, round: Boolean): Float {
    val target = if (round) 132f else if (fontScale > 1.3f) 188f else 164f
    return minOf(target, width.coerceAtLeast(0f) * 0.85f)
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TidalHomeHeader(
    greeting: String, name: String, hero: StudioHero?, inset: Dp,
    onSearch: () -> Unit, onSettings: () -> Unit,
    onOpenJam: (() -> Unit)?, onOpenThemeStudio: (() -> Unit)?, jamActive: Boolean,
) {
    val s = LocalDerbisStrings.current
    Column(Modifier.fillMaxWidth().testTag("tidal-home-header").semantics { testTagsAsResourceId = true }.padding(horizontal = inset)) {
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(s.home, color = TidalDesign.white, fontSize = 34.sp, lineHeight = 40.sp,
                fontWeight = FontWeight.Bold, letterSpacing = (-1).sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).semantics { heading() })
            IconButton(onClick = onSearch, modifier = Modifier.size(48.dp)) { Icon(Icons.Rounded.Search, s.search, tint = TidalDesign.white) }
            IconButton(onClick = onSettings, modifier = Modifier.size(48.dp)) { Icon(Icons.Rounded.Settings, s.settings, tint = TidalDesign.white) }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(listOf(greeting, name).filter(String::isNotBlank).distinct().joinToString(" · "),
                color = TidalDesign.muted, fontSize = 13.sp, lineHeight = 19.sp, maxLines = 2,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            onOpenJam?.let { openAction -> IconButton(onClick = openAction, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Groups, s.jamTitle, tint = if (jamActive) TidalDesign.accent else TidalDesign.muted)
            } }
            onOpenThemeStudio?.let { openAction -> IconButton(onClick = openAction, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Palette, s.themeStudio, tint = TidalDesign.muted)
            } }
        }
        if (hero != null) { Spacer(Modifier.height(16.dp)); TidalHomeHero(hero) }
        Spacer(Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TidalHomeHero(hero: StudioHero) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(TidalDesign.surface)
        .combinedClickable(onClick = hero.onOpen, onClickLabel = hero.label, role = Role.Button)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.55f)) {
            CoverImage(hero.track, Modifier.fillMaxSize())
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)))))
            Text(hero.label, color = TidalDesign.white, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.BottomStart).padding(16.dp))
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(hero.track.title, color = TidalDesign.white, fontSize = 24.sp, lineHeight = 29.sp,
                    fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(hero.lead.ifBlank { hero.track.artist }, color = TidalDesign.muted, fontSize = 13.sp,
                    lineHeight = 19.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.size(48.dp).background(TidalDesign.white, CircleShape), contentAlignment = Alignment.Center) {
                if (hero.isResolving) DerbisLoadingIndicator(color = TidalDesign.black, modifier = Modifier.size(22.dp))
                else Icon(if (hero.isCurrent && hero.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    null, tint = TidalDesign.black, modifier = Modifier.size(28.dp))
            }
        }
    }
}

@Composable
internal fun TidalHomeSectionTitle(title: String, inset: Dp, actions: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = inset).heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = TidalDesign.white, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() })
        actions()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TidalHomeArtworkShelf(items: List<StudioShelfItem>, isPlaying: Boolean, inset: Dp, modifier: Modifier) {
    val scale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val width = maxWidth.value
        LazyRow(contentPadding = PaddingValues(horizontal = inset), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            itemsIndexed(items, key = { index, item -> "$index:${item.key}" }) { _, item ->
                Column(Modifier.width(tidalHomeCardWidth(width, scale, item.round).dp)
                    .combinedClickable(onClick = item.onClick, onLongClick = item.onLongClick, role = Role.Button, onClickLabel = item.title),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(if (item.round) CircleShape else RoundedCornerShape(6.dp))) {
                        item.artwork(Modifier.fillMaxSize(), item.round)
                        if (item.current) Box(Modifier.align(Alignment.BottomEnd).padding(8.dp).size(28.dp)
                            .background(TidalDesign.black, CircleShape), contentAlignment = Alignment.Center) {
                            DerbisPlayingIndicator(playing = isPlaying, color = TidalDesign.accent, size = 12.dp)
                        }
                    }
                    Text(item.title, color = TidalDesign.white, fontSize = 14.sp, lineHeight = 19.sp,
                        fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (item.subtitle.isNotBlank()) Text(item.subtitle, color = TidalDesign.muted,
                        fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TidalHomeCompactShelf(items: List<StudioShelfItem>, isPlaying: Boolean, inset: Dp, modifier: Modifier) {
    val scale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val pageWidth = (maxWidth - inset * 2).coerceAtLeast(0.dp)
        val columns = tidalHomeShortcutColumns(maxWidth.value, scale)
        val pages = remember(items, columns) { items.chunked(columns * 3) }
        LazyRow(contentPadding = PaddingValues(horizontal = inset), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexed(pages, key = { index, page -> "$index:${page.first().key}" }) { _, page ->
                Column(Modifier.width(pageWidth), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    page.chunked(columns).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { item ->
                                Row(Modifier.weight(1f).heightIn(min = 64.dp).clip(RoundedCornerShape(4.dp)).background(TidalDesign.surface)
                                    .combinedClickable(onClick = item.onClick, onLongClick = item.onLongClick, onClickLabel = item.title, role = Role.Button)
                                    .padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(Modifier.size(44.dp).clip(if (item.round) CircleShape else RoundedCornerShape(3.dp))) {
                                        item.artwork(Modifier.fillMaxSize(), item.round)
                                    }
                                    Text(item.title, color = TidalDesign.white, fontSize = 12.sp, lineHeight = 17.sp,
                                        fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    if (item.current) DerbisPlayingIndicator(playing = isPlaying, color = TidalDesign.accent, size = 10.dp)
                                }
                            }
                            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TidalHomeCollectionCard(collection: StudioCollection, tracks: List<Track>, onOpen: (String) -> Unit) {
    Column(Modifier.width(180.dp).combinedClickable(onClick = { onOpen(collection.id) }, onClickLabel = collection.title, role = Role.Button),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.size(180.dp).clip(RoundedCornerShape(6.dp)).background(TidalDesign.surface)) {
            if (tracks.size < 4) {
                if (tracks.isNotEmpty()) CoverImage(tracks.first(), Modifier.fillMaxSize())
                else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.MusicNote, null, tint = TidalDesign.muted) }
            } else tracks.take(4).chunked(2).forEach { row ->
                Row(Modifier.weight(1f)) { row.forEach { track -> Box(Modifier.weight(1f).fillMaxHeight()) { CoverImage(track, Modifier.fillMaxSize()) } } }
            }
        }
        Text(collection.title, color = TidalDesign.white, fontSize = 14.sp, fontWeight = FontWeight.Medium,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (collection.subtitle.isNotBlank()) Text(collection.subtitle, color = TidalDesign.muted, fontSize = 12.sp,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TidalHomeGenreChips(zones: List<ExploreZone>, contentPadding: PaddingValues, onSelect: (ExploreZone) -> Unit, modifier: Modifier) {
    LazyRow(modifier.fillMaxWidth(), contentPadding = contentPadding, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(zones, key = { _, zone -> "tidal-zone-${zone.id}" }) { _, zone ->
            Box(Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(4.dp)).background(TidalDesign.surface)
                .combinedClickable(onClick = { onSelect(zone) }, onClickLabel = zone.label, role = Role.Button)
                .padding(horizontal = 16.dp, vertical = 14.dp), contentAlignment = Alignment.Center) {
                Text(zone.label, color = TidalDesign.white, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TidalHomeFeatureCard(title: String, subtitle: String, artwork: Track?, onOpen: () -> Unit, modifier: Modifier) {
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(TidalDesign.surface)
        .combinedClickable(onClick = onOpen, onClickLabel = title, role = Role.Button).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = TidalDesign.white, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) Text(subtitle, color = TidalDesign.muted, fontSize = 13.sp,
                maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        if (artwork != null) Box(Modifier.size(88.dp).clip(RoundedCornerShape(4.dp))) { CoverImage(artwork, Modifier.fillMaxSize()) }
    }
}
