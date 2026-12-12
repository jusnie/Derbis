package com.yasuda.derbis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.yasuda.derbis.domain.*
import com.yasuda.derbis.ui.library.DerbisLibraryScreen
import com.yasuda.derbis.ui.theme.TidalDesign
import com.yasuda.derbis.viewmodel.*

/** Real routed controllers with original deterministic catalog input. No network/audio E2E claim. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TidalDestinationsAuditContent(root: DerbisViewModel, fixture: DerbisUiState, initial: DerbisTab, mediaDetail: Boolean = false) {
    var tab by remember { mutableStateOf(initial) }
    var radioOpen by remember { mutableStateOf(false) }
    val tracks = remember { (1..6).map { fixture.currentTrack!!.copy(id = "tidal-destination-$it", title = "Original fixture $it") } }
    val playlists = remember { (1..6).map { Playlist("fixture-$it", "Original collection $it", tracks.first().thumbnailUrl, tracks, 1L, 1L) } }
    val input = fixture.copy(favorites = tracks, playlists = playlists, exploreFreshTracks = tracks,
        exploreWorldFreshTracks = tracks.reversed(), isFreshCurrentsLoading = false,
        exploreNewReleases = listOf(AlbumHit("Original release", "Derbis Studio", "2026", tracks.first().thumbnailUrl, "Original release", "fixture-album")),
        isNewReleasesLoading = false)
    val library = remember(root) { LibraryViewModel(root) }
    val explore = remember(root) { ExploreViewModel(root) }
    Box(Modifier.fillMaxSize().background(TidalDesign.black).testTag("tidal-destinations-host")
        .semantics { testTagsAsResourceId = true }) {
        if (mediaDetail) com.yasuda.derbis.ui.library.DerbisPlaylistDetailScreen(root, input.copy(openPlaylist = playlists.first()))
        else when (tab) {
            DerbisTab.Library -> DerbisLibraryScreen(library, input, onOpenDownloads = {})
            DerbisTab.Explore -> ExploreScreen(explore, input, radioOpen, true, { radioOpen = it }, {})
            else -> TidalHomeAuditContent(tracks.first())
        }
        if (tab == DerbisTab.Library || tab == DerbisTab.Explore) {
            TidalBottomChrome(modifier = Modifier.align(Alignment.BottomCenter), mini = {}, dock = {
                TidalBottomTabs(DerbisTabBarConfig(), tab) { entry -> entry.tab?.let { tab = it } }
            })
        }
    }
}
