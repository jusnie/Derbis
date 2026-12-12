package com.yasuda.derbis.ui.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.domain.Playlist
import com.yasuda.derbis.ui.TidalDestinationRow
import com.yasuda.derbis.ui.TidalHomeGrid
import com.yasuda.derbis.ui.TidalHomeSectionTitle
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.theme.TidalDesign

/** Tidal-language adaptation; existing library controller still owns every destination and mutation. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TidalCollectionOverview(
    entries: List<LibrarySectionEntry>, playlists: List<Playlist>, favoriteCount: Int, recentCount: Int,
    onCategory: (LibraryCategory) -> Unit, onFavorites: () -> Unit, onRecent: () -> Unit,
    onInsights: () -> Unit, onOpenPlaylist: (Playlist) -> Unit, onPlaylistActions: (Playlist) -> Unit,
) {
    val s = LocalDerbisStrings.current
    Column(Modifier.fillMaxWidth().testTag("tidal-collection-overview").semantics { testTagsAsResourceId = true }) {
        entries.forEach { entry ->
            TidalDestinationRow(entry.category.sectionIcon(), entry.category.libraryLabel(s), entry.summary,
                onClick = { onCategory(entry.category) })
        }
        HorizontalDivider(color = TidalDesign.elevated, modifier = Modifier.padding(vertical = 12.dp))
        TidalDestinationRow(Icons.Rounded.FavoriteBorder, s.favoritesPlain, s.formatTrackCount(favoriteCount), onFavorites)
        TidalDestinationRow(Icons.Rounded.History, s.listeningHistory, s.formatTrackCount(recentCount), onRecent)
        TidalDestinationRow(Icons.Rounded.Insights, s.pulseTitle, onClick = onInsights)
        if (playlists.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            TidalHomeSectionTitle(s.playlistsPlain, 0.dp) {
                TextButton(onClick = { onCategory(LibraryCategory.Playlists) }) { Text(s.showAll, color = TidalDesign.muted) }
            }
            TidalHomeGrid(playlists.take(4), 0.dp) { playlist, cell ->
                TidalCollectionPlaylist(playlist, cell, { onOpenPlaylist(playlist) }, { onPlaylistActions(playlist) })
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TidalCollectionPlaylist(playlist: Playlist, modifier: Modifier, onOpen: () -> Unit, onActions: () -> Unit) {
    val s = LocalDerbisStrings.current
    Column(modifier.combinedClickable(onClick = onOpen, onLongClick = onActions, onClickLabel = playlist.name, role = Role.Button),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LibraryArtwork(playlist.coverUrl.ifBlank { playlist.tracks.firstOrNull()?.thumbnailUrl.orEmpty() }, playlist.name,
            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(2.dp)), RoundedCornerShape(2.dp), false)
        Text(playlist.name, color = TidalDesign.white, fontSize = 14.sp, lineHeight = 20.sp,
            fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(s.formatTrackCount(playlist.tracks.size), color = TidalDesign.muted, fontSize = 13.sp,
            lineHeight = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
