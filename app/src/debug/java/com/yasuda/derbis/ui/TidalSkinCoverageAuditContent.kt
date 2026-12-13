package com.yasuda.derbis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.yasuda.derbis.domain.*
import com.yasuda.derbis.ui.components.DerbisFilterPill
import com.yasuda.derbis.ui.theme.*
import com.yasuda.derbis.viewmodel.*

/** Production descendants with original local state. Not provider, persistence or playback E2E. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TidalSkinCoverageAuditContent(root: DerbisViewModel, fixture: DerbisUiState, initialScene: String) {
    var scene by remember { mutableStateOf(initialScene) }
    var event by remember { mutableStateOf("Ready") }
    var queueRadioEnabled by remember { mutableStateOf(fixture.radioEnabled) }
    val tracks = remember { (1..6).map { fixture.currentTrack!!.copy(id = "coverage-$it", title = "Original track $it") } }
    val album = remember { AlbumHit("Midnight Windows", "Derbis Studio", "2026", tracks.first().thumbnailUrl, "Original album", "coverage-album") }
    LaunchedEffect(event) { android.util.Log.i("TidalCoverageEvent", event) }
    val input = fixture.copy(queue = tracks, queueCurrentIndex = 0, radioEnabled = queueRadioEnabled,
        artistProfile = fixture.artistProfile?.copy(topSongs = tracks),
        albumDetail = AlbumDetail(album, "Original local album fixture", tracks))
    Box(Modifier.fillMaxSize().background(DerbisBlack).testTag("skin-coverage-$scene")
        .semantics { testTagsAsResourceId = true }) {
        when (scene) {
            "search", "search-results", "search-artists" -> {
                val resultScene = scene != "search"
                SearchScreen(remember(root) { SearchViewModel(root) }, input.copy(
                    query = if (resultScene) "Derbis" else "",
                    recentSearches = if (resultScene) emptyList() else tracks.take(3),
                    searchFilter = if (scene == "search-artists") SearchFilter.Artists else SearchFilter.All,
                    searchData = if (resultScene) SearchResults(topTrack = tracks.first(), songs = tracks,
                        artists = listOf(ArtistHit("Derbis Studio", "", tracks.first().thumbnailUrl, 0, 0, "fixture-artist")),
                        albums = listOf(album)) else SearchResults(),
                    isSearching = false, searchPending = false))
            }
            "queue" -> QueueOverlay(
                state = input,
                onPlay = { _ -> event = "onPlay" },
                onPrevious = { event = "onPrevious" },
                onTogglePlay = { event = "onTogglePlay" },
                onNext = { event = "onNext" },
                onSeek = { _ -> event = "onSeek" },
                onToggleShuffle = { event = "onToggleShuffle" },
                onToggleRepeat = { event = "onToggleRepeat" },
                onToggleFavorite = { _ -> event = "onToggleFavorite" },
                onRemove = { _ -> event = "onRemove" },
                onRemoveSelected = { _ -> event = "onRemoveSelected" },
                onMove = { _, _ -> event = "onMove" },
                onUndo = { event = "onUndo" },
                onToggleRadio = { queueRadioEnabled = !queueRadioEnabled; event = "onToggleRadio=$queueRadioEnabled" },
                onOpenJam = { event = "onOpenJam" },
                onLoadMoreEndless = { event = "onLoadMoreEndless" },
                onPrepareQueuePlaylist = { _ -> event = "onPrepareQueuePlaylist" },
                onDismissQueuePlaylist = { event = "onDismissQueuePlaylist" },
                onTrackActions = { _ -> event = "onTrackActions" },
                onAddSelectedToPlaylist = { _, _ -> event = "onAddSelectedToPlaylist" },
                onCreatePlaylistWithSelected = { _, _ -> event = "onCreatePlaylistWithSelected" },
                onDownloadSelected = { _ -> event = "onDownloadSelected" },
                onClose = { scene = "chrome" }
            )
            "artist" -> ArtistOverlay(
                state = input,
                onPlay = { _ -> event = "onPlay" },
                onPlayFrom = { _, _ -> event = "onPlayFrom" },
                onPlayAll = { _ -> event = "onPlayAll" },
                onToggleFavorite = { _ -> event = "onToggleFavorite" },
                onPlayTracksNext = { _ -> event = "onPlayTracksNext" },
                onAddTracksToQueue = { _ -> event = "onAddTracksToQueue" },
                onToggleFavorites = { _ -> event = "onToggleFavorites" },
                onExportTracks = { _ -> event = "onExportTracks" },
                onAddTracksToPlaylist = { _, _ -> event = "onAddTracksToPlaylist" },
                onCreatePlaylistWithTracks = { _, _ -> event = "onCreatePlaylistWithTracks" },
                onToggleFollow = { event = "onToggleFollow" },
                onToggleExclude = { _, _ -> event = "onToggleExclude" },
                onTogglePinToHome = { _ -> event = "onTogglePinToHome" },
                onOpenArtist = { _ -> event = "onOpenArtist" },
                onOpenRelease = { _, _ -> event = "onOpenRelease" },
                onOpenPlaylist = { _ -> event = "onOpenPlaylist" },
                onTogglePlayback = { event = "onTogglePlayback" },
                onOpenPlayer = { event = "onOpenPlayer" },
                onClose = { scene = "chrome" }
            )
            "album" -> AlbumOverlay(
                state = input,
                onPlayAll = { event = "onPlayAll" },
                onShuffleAll = { event = "onShuffleAll" },
                onPlay = { _ -> event = "onPlay" },
                onTogglePlayback = { event = "onTogglePlayback" },
                onFavorite = { _ -> event = "onFavorite" },
                onToggleAlbumFavorite = { event = "onToggleAlbumFavorite" },
                onDownload = { _ -> event = "onDownload" },
                onDownloadAlbum = { event = "onDownloadAlbum" },
                onRetry = { event = "onRetry" },
                onTogglePinToHome = { _ -> event = "onTogglePinToHome" },
                onAddToPlaylist = { _, _ -> event = "onAddToPlaylist" },
                onCreatePlaylistWithTrack = { _, _ -> event = "onCreatePlaylistWithTrack" },
                onPlayTracksNext = { _ -> event = "onPlayTracksNext" },
                onAddTracksToQueue = { _ -> event = "onAddTracksToQueue" },
                onToggleFavorites = { _ -> event = "onToggleFavorites" },
                onExportTracks = { _ -> event = "onExportTracks" },
                onAddTracksToPlaylist = { _, _ -> event = "onAddTracksToPlaylist" },
                onCreatePlaylistWithTracks = { _, _ -> event = "onCreatePlaylistWithTracks" },
                onOpenAlbumArtist = { event = "onOpenAlbumArtist" },
                onOpenTrackArtist = { _ -> event = "onOpenTrackArtist" },
                onOpenPlayer = { event = "onOpenPlayer" },
                onClose = { scene = "chrome" }
            )            else -> SkinCoverageChrome(event) { event = it }
        }
    }
}

@Composable
private fun SkinCoverageChrome(event: String, onEvent: (String) -> Unit) {
    var filter by remember { mutableStateOf("Songs") }
    var query by remember { mutableStateOf("") }
    var skinIndex by remember { mutableIntStateOf(0) }
    val schemes = listOf("TIDAL" to DerbisSkin.TidalStyle, "Spotify" to DerbisSkin.SpotifyStyle,
        "Apple" to DerbisSkin.AppleMusicStyle, "YouTube" to DerbisSkin.YouTubeMusicStyle,
        "Glass" to DerbisSkin.LiquidGlass, "Pixel" to DerbisSkin.Pixel, "Default" to DerbisSkin.Default)
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
        contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item { Text("Shared surfaces", style = MaterialTheme.typography.headlineLarge, color = DerbisText) }
        item {
            Text(DerbisActivePalette.label, color = DerbisMuted)
            Text("Event: $event", color = DerbisMuted)
            Text("TIDAL shapes: ${MaterialTheme.shapes == TidalShapes}", color = DerbisMuted)
        }
        item {
            Button(onClick = {
                skinIndex = (skinIndex + 1) % schemes.size
                val (label, skin) = schemes[skinIndex]
                DerbisThemeController.apply(DerbisThemes.COSMIC, skin = skin)
                onEvent("Selected $label")
            }) { Text("Next skin") }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(schemes) { (label, skin) ->
                    TextButton(onClick = {
                        DerbisThemeController.apply(DerbisThemes.COSMIC, skin = skin)
                        onEvent("Selected $label")
                    }) { Text(label) }
                }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Songs", "Artists", "Albums")) { label ->
                    DerbisFilterPill(label, filter == label, { filter = label; onEvent("Filter $label") })
                }
            }
        }
        item {
            OutlinedTextField(query, { query = it }, label = { Text("Search") }, modifier = Modifier.fillMaxWidth(),
                shape = SkinChrome.fieldShape, leadingIcon = { Icon(Icons.Rounded.Search, null) })
        }
        item {
            Surface(shape = MaterialTheme.shapes.large, color = prismGlassColor()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Shared card", style = MaterialTheme.typography.titleLarge)
                    Text("Opaque surfaces, bundled type and consistent corners.")
                    Button(onClick = { onEvent("Primary action") }) { Text("Primary action") }
                }
            }
        }
        item { Spacer(Modifier.fillMaxWidth().height(4.dp).background(PrismAccent.gradient())) }
        item { Text("Palette: ${DerbisActivePalette.id}", color = DerbisMuted) }
    }
}
