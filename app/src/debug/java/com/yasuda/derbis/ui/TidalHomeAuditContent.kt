package com.yasuda.derbis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.theme.TidalDesign

/** Paused original fixtures in production components; not full home-feed/navigation E2E. */
@Composable
internal fun TidalHomeAuditContent(track: Track) {
    val s = LocalDerbisStrings.current
    val tracks = remember(track) { (1..6).map { track.copy(id = "tidal-home-fixture-$it", title = "Original fixture $it") } }
    val items = remember(tracks) { tracks.map { fixture ->
        StudioShelfItem(fixture.id, fixture.title, fixture.artist, false, false,
            artwork = { modifier, _ -> CoverImage(fixture, modifier) }, onClick = {}, onLongClick = {})
    } }
    val hero = remember(track) { StudioHero(track, "", emptyList(), "Original home fixture", track.artist,
        false, false, false, false, {}) }
    LazyColumn(Modifier.fillMaxSize().background(TidalDesign.black),
        contentPadding = PaddingValues(top = 32.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item { TidalHomeHeader("Original visual fixture", "", hero, 24.dp, {}, {}, null, null, false) }
        item { TidalHomeSectionTitle(s.quickPicks, 24.dp) {} }
        item { TidalHomeCompactShelf(items, false, 24.dp, Modifier) }
        item { TidalHomeSectionTitle(s.albumsForYou, 24.dp) {} }
        item { TidalHomeArtworkShelf(items, false, 24.dp, Modifier) }
        item { TidalHomeSectionTitle(s.collectionsTitle, 24.dp) {} }
        item { Row(Modifier.padding(horizontal = 24.dp)) {
            TidalHomeCollectionCard(StudioCollection("fixture", "Original collection", "Generated visual-test content", tracks, TidalDesign.accent), tracks, {})
        } }
    }
}
