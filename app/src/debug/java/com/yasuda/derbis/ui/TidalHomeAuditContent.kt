package com.yasuda.derbis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yasuda.derbis.domain.DerbisTab
import com.yasuda.derbis.domain.DerbisTabBarConfig
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.player.PlayerMorphAnchors
import com.yasuda.derbis.ui.theme.TidalDesign

/** Original fixtures in production home/dock components; not full feed/navigation E2E. */
@Composable
internal fun TidalHomeAuditContent(track: Track, animationsEnabled: Boolean = false) {
    val s = LocalDerbisStrings.current
    val tracks = remember(track) { (1..6).map { track.copy(id = "tidal-home-fixture-$it", title = "Original fixture $it") } }
    var current by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var collectionsOnly by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(DerbisTab.Home) }
    var event by remember { mutableStateOf("Ready") }
    val items = tracks.mapIndexed { index, fixture ->
        StudioShelfItem(fixture.id, fixture.title, fixture.artist, current == index, false,
            artwork = { modifier, _ -> CoverImage(fixture, modifier) },
            onClick = { current = index; event = fixture.title }, onLongClick = { event = "Actions: ${fixture.title}" })
    }
    val collections = remember(tracks) { (1..6).map { index ->
        StudioCollection("fixture-$index", "Original collection $index", "Generated visual-test content", tracks, TidalDesign.accent)
    } }
    val anchors = remember { PlayerMorphAnchors() }
    val playback = MiniPlayerPlaybackActions(
        open = { event = "Expand player" }, toggle = { playing = !playing; event = if (playing) "Playing" else "Paused" },
        next = { current = (current + 1) % tracks.size; event = "Next" },
        previous = { current = (current + tracks.size - 1) % tracks.size; event = "Previous" }, close = { event = "Close player" })
    Box(Modifier.fillMaxSize().background(TidalDesign.black)) {
        LazyColumn(Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 32.dp, bottom = tabBarBottomContentInset(true, false)),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item { TidalHomeHeader(16.dp, { event = s.search }, { event = s.settings }, null, null, false) }
            item { TidalHomeFilters(collectionsOnly, { collectionsOnly = it }) }
            item { TidalHomeCollectionsShelf(s.collectionsTitle, collections,
                collections.associate { it.id to it.tracks }, 16.dp, { event = "Collection: $it" }) }
            if (!collectionsOnly) item { TidalHomeShelfSection(s.albumsForYou, items, playing, 16.dp, compact = false) }
            if (!collectionsOnly) item { TidalHomeShelfSection(s.quickPicks, items, playing, 16.dp, compact = true) }
        }
        // Always-visible fixture event output makes callbacks testable, not no-op mock controls.
        Text(event, color = TidalDesign.muted, modifier = Modifier.align(Alignment.TopCenter))
        TidalBottomChrome(modifier = Modifier.align(Alignment.BottomCenter), mini = {
            TidalMiniPlayer(MiniPlayerModel(tracks[current], playing, false, 0.3f, 0.5f, "", animationsEnabled, true, true, 1),
                anchors, { false }, playback, MiniPlayerExpansionActions({}, {}, {}))
        }, dock = {
            TidalBottomTabs(DerbisTabBarConfig(), selected) { entry ->
                entry.tab?.let { selected = it }; event = "Tab: ${entry.spoken}"
            }
        })
    }
}
