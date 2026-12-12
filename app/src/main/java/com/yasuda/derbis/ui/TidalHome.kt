package com.yasuda.derbis.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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

/** May 2026 Home language; no invented uploads, staff curation or notifications. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TidalHomeHeader(
    inset: Dp, onSearch: () -> Unit, onSettings: () -> Unit,
    onOpenJam: (() -> Unit)?, onOpenThemeStudio: (() -> Unit)?, jamActive: Boolean,
) {
    val s = LocalDerbisStrings.current
    var menuOpen by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().testTag("tidal-home-header")
        .semantics { testTagsAsResourceId = true }.padding(horizontal = inset, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(s.home, color = TidalDesign.white, fontSize = 30.sp, lineHeight = 36.sp,
            fontWeight = FontWeight.Bold, letterSpacing = (-0.7).sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() })
        IconButton(onClick = onSearch, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.Search, s.search, tint = TidalDesign.white)
        }
        IconButton(onClick = onSettings, modifier = Modifier.size(48.dp).background(TidalDesign.surface, CircleShape)) {
            Icon(Icons.Rounded.Settings, s.settings, tint = TidalDesign.white)
        }
        if (onOpenJam != null || onOpenThemeStudio != null) {
            Box {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.MoreVert, s.more, tint = TidalDesign.white)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    onOpenJam?.let { openAction -> DropdownMenuItem(
                        text = { Text(s.jamTitle) },
                        leadingIcon = { Icon(Icons.Rounded.Groups, null,
                            tint = if (jamActive) TidalDesign.white else TidalDesign.muted) },
                        onClick = { menuOpen = false; openAction() }) }
                    onOpenThemeStudio?.let { openAction -> DropdownMenuItem(
                        text = { Text(s.themeStudio) }, leadingIcon = { Icon(Icons.Rounded.Palette, null) },
                        onClick = { menuOpen = false; openAction() }) }
                }
            }
        }
    }
}

@Composable
internal fun TidalHomeSectionTitle(title: String, inset: Dp, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit) {
    Row(modifier.fillMaxWidth().padding(horizontal = inset).heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = TidalDesign.white, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() })
        actions()
    }
}

/** Non-scrolling rows inside the existing vertical lazy feed; every item remains reachable. */
@Composable
internal fun <T> TidalHomeGrid(items: List<T>, inset: Dp, modifier: Modifier = Modifier,
    content: @Composable (T, Modifier) -> Unit) {
    val scale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = inset)) {
        val columns = tidalHomeShortcutColumns((maxWidth + inset * 2).value, scale)
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            items.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    row.forEach { item -> content(item, Modifier.weight(1f)) }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TidalHomeArtworkShelf(items: List<StudioShelfItem>, isPlaying: Boolean, inset: Dp, modifier: Modifier) {
    TidalHomeGrid(items, inset, modifier) { item, cell ->
        Column(cell.combinedClickable(onClick = item.onClick, onLongClick = item.onLongClick,
            role = Role.Button, onClickLabel = item.title)) {
            Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(if (item.round) CircleShape else RoundedCornerShape(2.dp))) {
                item.artwork(Modifier.fillMaxSize(), item.round)
                if (item.current) Box(Modifier.align(Alignment.BottomEnd).padding(8.dp).size(28.dp)
                    .background(TidalDesign.black, CircleShape), contentAlignment = Alignment.Center) {
                    DerbisPlayingIndicator(playing = isPlaying, color = TidalDesign.white, size = 12.dp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(item.title, color = TidalDesign.white, fontSize = 14.sp, lineHeight = 20.sp,
                fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (item.subtitle.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(item.subtitle, color = TidalDesign.muted, fontSize = 14.sp, lineHeight = 22.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TidalHomeCompactShelf(items: List<StudioShelfItem>, isPlaying: Boolean, inset: Dp, modifier: Modifier) {
    TidalHomeGrid(items, inset, modifier) { item, cell ->
        Row(cell.heightIn(min = 64.dp).combinedClickable(onClick = item.onClick,
            onLongClick = item.onLongClick, onClickLabel = item.title, role = Role.Button),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(48.dp).clip(if (item.round) CircleShape else RoundedCornerShape(2.dp))) {
                item.artwork(Modifier.fillMaxSize(), item.round)
            }
            Text(item.title, color = TidalDesign.white, fontSize = 13.sp, lineHeight = 18.sp,
                fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (item.current) DerbisPlayingIndicator(playing = isPlaying, color = TidalDesign.white, size = 10.dp)
        }
    }
}

/** Four previews per category, with the complete feed data in a real lazy browser. */
@Composable
internal fun TidalHomeShelfSection(
    title: String, items: List<StudioShelfItem>, isPlaying: Boolean, inset: Dp,
    compact: Boolean, onPlayAll: (() -> Unit)? = null, modifier: Modifier = Modifier,
) {
    val s = LocalDerbisStrings.current
    var showAll by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TidalHomeSectionTitle(title, inset) {
            TextButton(onClick = { showAll = true }) {
                Text(s.showAll, color = TidalDesign.muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (compact) TidalHomeCompactShelf(items.take(4), isPlaying, inset, Modifier)
        else TidalHomeArtworkShelf(items.take(4), isPlaying, inset, Modifier)
    }
    if (showAll) Dialog(onDismissRequest = { showAll = false },
        properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val scale = LocalDensity.current.fontScale
        BoxWithConstraints(Modifier.fillMaxSize().background(TidalDesign.black).safeDrawingPadding()) {
            val columns = tidalHomeShortcutColumns(maxWidth.value, scale)
            Column {
                TidalHomeSectionTitle(title, inset) {
                    onPlayAll?.let { action -> TextButton(onClick = { showAll = false; action() }) {
                        Text(s.playAll, color = TidalDesign.white, fontSize = 13.sp)
                    } }
                    IconButton(onClick = { showAll = false }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, s.close, tint = TidalDesign.white)
                    }
                }
                LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    itemsIndexed(items.chunked(columns), key = { _, row -> row.first().key }) { _, row ->
                        val navigable = row.map { item -> StudioShelfItem(item.key, item.title, item.subtitle,
                            item.current, item.round, item.artwork,
                            onClick = { showAll = false; item.onClick() },
                            onLongClick = item.onLongClick?.let { action -> { showAll = false; action() } }) }
                        if (compact) TidalHomeCompactShelf(navigable, isPlaying, inset, Modifier)
                        else TidalHomeArtworkShelf(navigable, isPlaying, inset, Modifier)
                    }
                }
            }
        }
    }
}

/** The reference's Show all opens a real collection browser, never a decorative link. */
@Composable
internal fun TidalHomeCollectionsShelf(
    title: String, collections: List<StudioCollection>, covers: Map<String, List<Track>>,
    inset: Dp, onOpen: (String) -> Unit,
) {
    val s = LocalDerbisStrings.current
    var showAll by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TidalHomeSectionTitle(title, inset) {
            TextButton(onClick = { showAll = true }) {
                Text(s.showAll, color = TidalDesign.muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        TidalHomeGrid(collections.take(4), inset) { collection, cell ->
            TidalHomeCollectionCard(collection, covers[collection.id].orEmpty(), onOpen, cell)
        }
    }
    if (showAll) Dialog(onDismissRequest = { showAll = false },
        properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val scale = LocalDensity.current.fontScale
        BoxWithConstraints(Modifier.fillMaxSize().background(TidalDesign.black).safeDrawingPadding()) {
            val columns = tidalHomeShortcutColumns(maxWidth.value, scale)
            Column {
                TidalHomeSectionTitle(title, inset) {
                    IconButton(onClick = { showAll = false }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, s.close, tint = TidalDesign.white)
                    }
                }
                LazyColumn(contentPadding = PaddingValues(start = inset, end = inset, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    itemsIndexed(collections.chunked(columns), key = { _, row -> row.first().id }) { _, row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            row.forEach { collection ->
                                TidalHomeCollectionCard(collection, covers[collection.id].orEmpty(),
                                    { id -> showAll = false; onOpen(id) }, Modifier.weight(1f))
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
internal fun TidalHomeCollectionCard(collection: StudioCollection, tracks: List<Track>, onOpen: (String) -> Unit, modifier: Modifier = Modifier.width(180.dp)) {
    Column(modifier.combinedClickable(onClick = { onOpen(collection.id) }, onClickLabel = collection.title, role = Role.Button),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(2.dp)).background(TidalDesign.surface)) {
            if (tracks.size < 4) {
                if (tracks.isNotEmpty()) CoverImage(tracks.first(), Modifier.fillMaxSize())
                else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.MusicNote, null, tint = TidalDesign.muted) }
            } else tracks.take(4).chunked(2).forEach { row ->
                Row(Modifier.weight(1f)) { row.forEach { track -> Box(Modifier.weight(1f).fillMaxHeight()) { CoverImage(track, Modifier.fillMaxSize()) } } }
            }
        }
        Text(collection.title, color = TidalDesign.white, fontSize = 14.sp, fontWeight = FontWeight.Medium,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (collection.subtitle.isNotBlank()) Text(collection.subtitle, color = TidalDesign.muted, fontSize = 14.sp, lineHeight = 22.sp,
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

/** Honest Derbis filter: collection feed, not unsupported official Staff Picks/Uploads. */
internal fun tidalHomeSectionOrder(
    order: List<com.yasuda.derbis.domain.HomeSectionId>, collectionsOnly: Boolean
): List<com.yasuda.derbis.domain.HomeSectionId> = if (!collectionsOnly) order else order.filter {
    it == com.yasuda.derbis.domain.HomeSectionId.EditorialCollections
}

@Composable
internal fun TidalHomeFilters(collectionsOnly: Boolean, onChange: (Boolean) -> Unit) {
    val s = LocalDerbisStrings.current
    TidalFilterPills(listOf("for-you" to s.mixForYou, "collections" to s.collectionsTitle),
        if (collectionsOnly) "collections" else "for-you", { onChange(it == "collections") },
        Modifier.fillMaxWidth().padding(horizontal = 16.dp))
}
