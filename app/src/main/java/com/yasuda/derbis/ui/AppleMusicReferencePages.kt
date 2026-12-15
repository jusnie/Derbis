package com.yasuda.derbis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.domain.*
import com.yasuda.derbis.viewmodel.DerbisUiState
import com.yasuda.derbis.ui.i18n.AppleMusicReferenceCopy
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.theme.AppleMusicDesign

internal val LocalAppleSkinAccount = staticCompositionLocalOf<() -> Unit> { {} }
internal class AppleSkinRadioNavigation(val open: Boolean, val change: (Boolean) -> Unit)
internal val LocalAppleSkinRadio = staticCompositionLocalOf { AppleSkinRadioNavigation(false, {}) }

@Composable
internal fun AppleMusicReferenceHeader(
    title: String, modifier: Modifier = Modifier, accountLabel: String = LocalDerbisStrings.current.more,
    onAccount: () -> Unit = LocalAppleSkinAccount.current,
    titleActionLabel: String? = null, onTitleAction: (() -> Unit)? = null
) {
    Row(modifier.fillMaxWidth().heightIn(min = 100.dp).padding(start = 16.dp, end = 5.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = AppleMusicDesign.label, fontSize = 35.sp, lineHeight = 42.sp,
            fontWeight = FontWeight.Bold, fontFamily = AppleMusicSkinDesign.font, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() }.then(
                if (onTitleAction != null) Modifier.clickable(role = Role.Button,
                    onClickLabel = titleActionLabel, onClick = onTitleAction) else Modifier))
        IconButton(onClick = onAccount, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.AccountCircle, accountLabel, tint = AppleMusicDesign.label, modifier = Modifier.size(40.dp))
        }
    }
}

@Composable
internal fun AppleMusicReferenceCategories(onSearch: (String) -> Unit) {
    val strings = LocalDerbisStrings.current
    val zones = remember(strings) { ExploreCatalog.getZones(strings) }
    val copy = AppleMusicReferenceCopy(strings)
    val categoryArt = listOf("pop-global", "rock-alt", "rnb-soul", "rnb-soul", "local-wave", "lofi-chill", "elettronica", "nuove-uscite", "afrobeats", "latino")
    val categories = if (copy.categoryNames.isNotEmpty()) copy.categoryNames.mapIndexed { index, name ->
        Triple(name, "$name music", categoryArt[index])
    } else zones.map { Triple(it.label, it.query, it.id) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AppleMusicSectionHeader(AppleMusicReferenceCopy(strings).categories)
        categories.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                pair.forEach { category ->
                    AppleMusicCategoryTile(category.first, exploreMoodHardFallbackPortraitUrl(category.third), false,
                        { onSearch(category.second) }, null, "", {}, Modifier.weight(1f),
                        fallbackPortrait = exploreMoodHardFallbackPortraitUrl("lofi-chill"))
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun AppleMusicReferenceBrowse(
    listState: LazyListState, state: DerbisUiState, bottomInset: Dp,
    onAlbum: (AlbumHit) -> Unit, onPlay: (Track) -> Unit,
    onNewReleases: () -> Unit, onMoods: () -> Unit, onCategory: (String) -> Unit, onRadio: () -> Unit, onJam: () -> Unit,
    onSettings: () -> Unit
) {
    val strings = LocalDerbisStrings.current
    val copy = AppleMusicReferenceCopy(strings)
    var menu by remember { mutableStateOf(false) }
    val albums = state.exploreNewReleases
    val tracks = (state.exploreFreshTracks + state.exploreWorldFreshTracks).distinctBy { it.id }
    val heroes = remember(albums, tracks, strings, onAlbum, onPlay) {
        albums.map { album -> AppleMusicHeroModel(album.browseId.ifBlank { album.title }, strings.newRelease,
            album.title, album.artist, "", album.thumbnailUrl, "", null) { onAlbum(album) } }.ifEmpty {
            tracks.take(8).map { track -> AppleMusicHeroModel(track.id, strings.newRelease, track.title,
                track.artist, "", track.largeThumbnailUrl.ifBlank { track.thumbnailUrl }, "", null) { onPlay(track) } }
        }
    }
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize().background(AppleMusicDesign.background).derbisSafeTopPadding(),
        contentPadding = PaddingValues(bottom = bottomInset), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item(key = "apple-browse-header") {
            Box {
                AppleMusicReferenceHeader(copy.browse, onAccount = { menu = true })
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem(text = { Text(strings.settings) }, onClick = { menu = false; onSettings() })
                    DropdownMenuItem(text = { Text(strings.newReleases) }, onClick = { menu = false; onNewReleases() })
                    DropdownMenuItem(text = { Text(strings.genres) }, onClick = { menu = false; onMoods() })
                    DropdownMenuItem(text = { Text(copy.radio) }, onClick = { menu = false; onRadio() })
                    DropdownMenuItem(text = { Text("Derbis Jam") }, onClick = { menu = false; onJam() })
                }
            }
        }
        if (heroes.isNotEmpty()) item(key = "apple-browse-banners") { AppleMusicHeroCarousel(heroes) }
        else item(key = "apple-browse-state") {
            if (state.isFreshCurrentsLoading || state.isNewReleasesLoading) {
                Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AppleMusicSkinDesign.accent)
                }
            } else AppleMusicNotice(strings.exploreEmpty, strings.newReleases, onNewReleases)
        }
        if (tracks.isNotEmpty()) item(key = "apple-browse-recommend") {
            Column {
                AppleMusicSectionHeader(copy.recommend, onNewReleases)
                AppleMusicCardCarousel(tracks.take(16).map { track ->
                    AppleMusicCardModel(track.id, track.title, track.artist, track.thumbnailUrl, track.explicit) { onPlay(track) }
                })
            }
        }
        if (albums.isNotEmpty()) item(key = "apple-browse-albums") {
            Column {
                AppleMusicSectionHeader(strings.newReleases, onNewReleases)
                AppleMusicCardCarousel(albums.map { album ->
                    AppleMusicCardModel(album.browseId.ifBlank { album.title }, album.title, album.artist,
                        album.thumbnailUrl, album.explicit) { onAlbum(album) }
                })
            }
        }
        item(key = "apple-browse-categories") { AppleMusicReferenceCategories(onCategory) }
    }
}
