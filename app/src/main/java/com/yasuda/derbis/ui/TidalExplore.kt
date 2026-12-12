package com.yasuda.derbis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.yasuda.derbis.domain.ExploreZone
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.theme.TidalDesign

/** Real discovery data/actions, using the verified Home language. Not an official Explore replica. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TidalExploreContent(
    listState: LazyListState, bottomInset: Dp, zones: List<ExploreZone>, tracks: List<Track>, loading: Boolean,
    onSearch: () -> Unit, onSettings: () -> Unit, onNewReleases: () -> Unit, onMoods: () -> Unit,
    onZone: (ExploreZone) -> Unit, onRadio: () -> Unit, onJam: () -> Unit,
    mixTools: @Composable () -> Unit,
    onPlay: (Track) -> Unit, trackActions: @Composable (Track) -> Unit,
) {
    val s = LocalDerbisStrings.current
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize().background(TidalDesign.black)
        .derbisSafeTopPadding().testTag("tidal-explore").semantics { testTagsAsResourceId = true },
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item(key = "tidal-explore-header") { TidalPageHeader(s.explore, onSettings = onSettings) }
        item(key = "tidal-explore-search") {
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(8.dp))
                .background(TidalDesign.surface).clickable(role = Role.Button, onClickLabel = s.search, onClick = onSearch)
                .padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Rounded.Search, null, tint = TidalDesign.muted)
                Text(s.searchSongsArtists, color = TidalDesign.muted, fontSize = 15.sp, lineHeight = 22.sp,
                    modifier = Modifier.weight(1f))
            }
        }
        item(key = "tidal-explore-shortcuts") {
            TidalFilterPills(listOf("releases" to s.newReleases, "moods" to s.exploreMoods), "", {
                if (it == "releases") onNewReleases() else onMoods()
            })
        }
        item(key = "tidal-explore-fresh-title") {
            TidalHomeSectionTitle(s.newReleases, 0.dp) {
                TextButton(onClick = onNewReleases) { Text(s.showAll, color = TidalDesign.muted) }
            }
        }
        item(key = "tidal-explore-fresh") {
            when {
                tracks.isNotEmpty() -> TidalHomeGrid(tracks.take(4), 0.dp) { track, cell ->
                    Column(cell, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Column(Modifier.fillMaxWidth().clickable(onClickLabel = "${s.play}, ${track.title}",
                            role = Role.Button, onClick = { onPlay(track) })) {
                            Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(2.dp)).background(TidalDesign.surface)) {
                                AsyncImage(track.thumbnailUrl, null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                Icon(Icons.Rounded.PlayArrow, null, tint = TidalDesign.white,
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).size(28.dp)
                                        .background(TidalDesign.black, RoundedCornerShape(50)))
                            }
                            Text(track.title, color = TidalDesign.white, fontSize = 14.sp, lineHeight = 20.sp,
                                fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 8.dp))
                            Text(track.artist, color = TidalDesign.muted, fontSize = 13.sp, lineHeight = 20.sp,
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        trackActions(track)
                    }
                }
                loading -> Box(Modifier.fillMaxWidth().heightIn(min = 120.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = TidalDesign.white, modifier = Modifier.size(28.dp))
                }
                else -> Text(s.exploreEmpty, color = TidalDesign.muted, fontSize = 14.sp, lineHeight = 22.sp)
            }
        }
        item(key = "tidal-explore-genres-title") { TidalHomeSectionTitle(s.genres, 0.dp) {} }
        item(key = "tidal-explore-genres") {
            TidalHomeGrid(zones, 0.dp) { zone, cell ->
                Box(cell.heightIn(min = 88.dp).clip(RoundedCornerShape(4.dp)).background(TidalDesign.surface)
                    .clickable(role = Role.Button, onClickLabel = zone.label, onClick = { onZone(zone) })
                    .padding(16.dp), contentAlignment = Alignment.CenterStart) {
                    Text(zone.label, color = TidalDesign.white, fontSize = 17.sp, lineHeight = 24.sp,
                        fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        item(key = "tidal-explore-mix") { mixTools() }
        item(key = "tidal-explore-tools") {
            Column {
                TidalDestinationRow(Icons.Rounded.Radio, com.yasuda.derbis.ui.i18n.DerbisLiveRadioCatalog.forCode(s.code).title, onClick = onRadio)
                TidalDestinationRow(Icons.Rounded.Groups, s.jamTitle, onClick = onJam)
            }
        }
    }
}
