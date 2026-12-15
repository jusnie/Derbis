package com.yasuda.derbis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.yasuda.derbis.data.apple.*
import com.yasuda.derbis.domain.*
import com.yasuda.derbis.ui.library.DerbisLibraryScreen
import com.yasuda.derbis.ui.library.DerbisPlaylistDetailScreen
import com.yasuda.derbis.ui.player.*
import com.yasuda.derbis.ui.theme.*
import com.yasuda.derbis.viewmodel.*

/** Production screen controllers/content; original local data, not provider/persistence/audio E2E. */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AppleWholeSkinAuditContent(root: DerbisViewModel, fixture: DerbisUiState, initialScene: String) {
    var scene by remember { mutableStateOf(initialScene) }
    var event by remember { mutableStateOf("Ready") }
    var playing by remember { mutableStateOf(false) }
    var current by remember { mutableIntStateOf(0) }
    var radioOpen by remember { mutableStateOf(false) }
    val tracks = remember { (1..8).map { fixture.currentTrack!!.copy(id = "apple-whole-$it", title = "Original track $it — Midnight Windows") } }
    val stations = remember {
        tracks.take(3).mapIndexed { index, track ->
            com.yasuda.derbis.feature.radio.RadioStation("original-radio-$index", "Derbis Radio ${index + 1}",
                "https://example.org/original-stream", "", track.thumbnailUrl, "", "Original station", "US", "English",
                listOf("Original music"), "AAC", 128, 0, 0, true)
        }
    }
    val empty = scene.endsWith("-empty")
    val playlists = remember { (1..4).map { Playlist("apple-list-$it", "Original collection $it", tracks.first().thumbnailUrl, tracks, 1L, 1L) } }
    val album = remember { AlbumHit("Midnight Windows", "Derbis Studio", "2026", tracks.first().thumbnailUrl, "Original album", "apple-whole-album") }
    val input = fixture.copy(favorites = if (empty) emptyList() else tracks,
        playlists = if (empty) emptyList() else playlists, queue = tracks, queueCurrentIndex = current,
        currentTrack = tracks[current], isPlaying = playing,
        exploreFreshTracks = tracks, exploreWorldFreshTracks = tracks.reversed(), isFreshCurrentsLoading = false,
        exploreNewReleases = listOf(album), isNewReleasesLoading = false,
        homeArtists = listOf(ArtistHit("Derbis Studio", "", "", 0, 0, "original-artist")))
    LaunchedEffect(event, scene) { android.util.Log.i("AppleSkinEvent", "$scene:$event") }
    val onEvent: (String) -> Unit = { event = it }
    val chrome = scene in listOf("home", "home-empty", "home-failure", "home-loading", "explore", "library", "library-empty", "library-songs", "search", "search-results", "search-artists")
    CompositionLocalProvider(
        LocalAppleSkinAccount provides { scene = "settings" },
        LocalAppleSkinRadio provides AppleSkinRadioNavigation(radioOpen) { radioOpen = it; event = "Radio:$it" }
    ) {
    Box(Modifier.fillMaxSize().background(AppleMusicDesign.background).testTag("apple-whole-$scene")
        .semantics { testTagsAsResourceId = true }) {
        when {
            scene.startsWith("home") -> {
                val actions = remember {
                    AppleMusicHomeActions(
                        play = { event = "Play:${it.id}" }, playFrom = { _, t -> event = "PlayFrom:${t.id}" },
                        playAll = { event = "PlayAll" }, openAlbum = { scene = "album" },
                        openArtist = { scene = "artist" }, openArtistByName = { scene = "artist" },
                        openCollection = { scene = "playlist" }, openSettings = { scene = "settings" },
                        pickCountry = { event = "PickCountry" }, onTrackActions = { event = "TrackActions:${it.id}" })
                }
                val data = AppleMusicHomeData("us", tracks[current].id, null,
                    if (empty) emptyList() else tracks, !empty, null,
                    if (empty) emptyList() else listOf(album), !empty,
                    if (empty) emptyList() else listOf(AppleMusicHomeCollection("original", "Original collection", tracks)),
                    input.homeArtists, !empty, emptyList(), countryLabel = "United States",
                    charts = if (empty) emptyList() else tracks, chartsTitle = "Original chart",
                    recentTracks = if (empty) emptyList() else tracks)
                val item = AppleCatalogItem("original-album", AppleCatalogItemKind.Album, "Midnight Windows", "Derbis Studio", artworkTemplate = tracks.first().thumbnailUrl)
                val page = AppleCatalogPage("us", listOf(
                    AppleCatalogShelf("hero", "Original spotlight", AppleCatalogShelfKind.Hero, listOf(item)),
                    AppleCatalogShelf("albums", "Original releases", AppleCatalogShelfKind.Grid, listOf(item))), 0L)
                val editorial = AppleMusicEditorialUiState(newMusic = page.takeIf { scene == "home" },
                    loading = scene == "home-loading", failed = scene == "home-failure")
                AppleMusicHomeBody(data, actions, rememberLazyListState(), tabBarBottomContentInset(true, false), false,
                    rememberPullToRefreshState(), { event = "Refresh" }, editorial,
                    { scene = "playlist" }, { event = "Retry" }, {})
            }
            scene == "player" || scene == "player-13" -> DerbisNowPlaying(
                remember(root) { PlayerViewModel(root) }, input.copy(positionMs = 22_000L, durationMs = 210_000L,
                    interfaceSettings = input.interfaceSettings.copy(playerVisualMode = PlayerVisualMode.AppleMusic13)),
                remember { PlayerMorphAnchors() }, { false }, PlayerCollapseActions({ scene = "home" }, {}, {}, {}))
            scene == "player-controls" -> {
                var position by remember { mutableLongStateOf(22_000L) }
                var favorite by remember { mutableStateOf(false) }
                AppleSkinReferencePlayer(tracks[current], playing, false, favorite,
                    PlayerDeckPlayback(position, 90_000L, 210_000L, null, "Lyrics", {
                        position = (210_000L * it).toLong(); event = "SkinSeek:$it"
                    }, {}),
                    onCollapse = { event = "SkinCollapse" }, onFavorite = { favorite = !favorite; event = "SkinFavorite:$favorite" },
                    onMore = { event = "SkinMore" }, onArtist = { event = "SkinArtist" },
                    onPrevious = { current = (current + tracks.size - 1) % tracks.size; event = "SkinPrevious" },
                    onTogglePlay = { playing = !playing; event = "SkinPlaying:$playing" },
                    onNext = { current = (current + 1) % tracks.size; event = "SkinNext" })
            }
            scene.startsWith("library") -> DerbisLibraryScreen(remember(root) { LibraryViewModel(root) }, input, { event = "Downloads" },
                librarySectionRequest = if (scene == "library-songs") "favorites" to 1L else null)
            scene == "genre" -> AppleMusicGenreScreen("Original category", "us", tracks[current].id, 24.dp,
                remember(root) { ExploreViewModel(root) }, { event = "GenreTrackActions" }, true, { scene = "explore" })
            scene == "explore" && radioOpen -> AppleMusicReferenceRadio(
                com.yasuda.derbis.feature.radio.LiveRadioUiState(stations = stations, canLoadMore = false),
                com.yasuda.derbis.ui.i18n.DerbisLiveRadioCatalog.forCode("en"),
                onPlay = { event = "RadioPlay:${it.uuid}" }, onFavorite = { event = "RadioFavorite:${it.uuid}" },
                onDirectory = { event = "RadioDirectory" }, onRetry = {}, onMore = {},
                artworkModel = { tracks.first().thumbnailUrl })
            scene == "explore" -> ExploreScreen(remember(root) { ExploreViewModel(root) }, input, radioOpen, true, { radioOpen = it }, { event = "Jam" })
            scene == "playlist" -> DerbisPlaylistDetailScreen(root, input.copy(openPlaylist = playlists.first()))
            scene.startsWith("collection") -> AppleMusicCollectionScreen("Original collection", "Derbis Studio", "Original fixture", "Local collection fixture", tracks.first().thumbnailUrl,
                tracks.first(), if (scene == "collection" ) tracks else emptyList(), tracks[current].id,
                loading = scene == "collection-loading", failed = scene == "collection-failure", bottomInset = 24.dp,
                onDismiss = { scene = "home" }, onPlay = { event = "CollectionPlay:${it.id}" },
                onPlayAll = { event = "CollectionPlayAll" }, onShuffle = { event = "CollectionShuffle" },
                onTrackActions = { event = "TrackActions:${it.id}" }, onRetry = { event = "CollectionRetry" })
            scene.startsWith("settings") -> SettingsAuditContent(input, scene.removePrefix("settings").removePrefix("-").takeIf { it.isNotEmpty() })
            scene == "lyrics" -> LyricsOverlay(input.copy(showLyrics = true),
                onTranslation = {}, onLoadVersions = {}, onSelectVersion = {}, onAutomatic = {},
                onAdjustTrackOffset = { _, _ -> }, onSetTrackOffset = { _, _ -> }, onAdjustLatencyOffset = { _, _, _ -> }, onClearLatencyOffset = {},
                onSeekToMs = { event = "LyricSeek" }, onPrevious = { event = "Previous" }, onTogglePlay = { playing = !playing }, onNext = { event = "Next" }, onClose = { scene = "home" })
            else -> AppleDestinationAuditContent(root, input, scene)
        }
        if (chrome) {
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                val mini = prismMiniSettings(DerbisMiniPlayerStudioSettings())
                StyledMiniPlayer(mini.style, mini.activeTuning(), MiniPlayerModel(tracks[current], playing, false, 0.3f, 0.5f, "", false, true, true, 1),
                    remember { PlayerMorphAnchors() }, { 0f }, { false },
                    MiniPlayerPlaybackActions({ event = "ExpandPlayer" }, { playing = !playing; event = "MiniToggle:$playing" },
                        { current = (current + 1) % tracks.size; event = "MiniNext" },
                        { current = (current + tracks.size - 1) % tracks.size }, { event = "MiniClose" }), MiniPlayerExpansionActions({}, {}, {}))
                val selected = when { scene.startsWith("library") -> DerbisTab.Library; scene.startsWith("search") -> DerbisTab.Search; scene == "explore" -> DerbisTab.Explore; else -> DerbisTab.Home }
                AppleMusicBottomTabs(rememberDerbisTabEntries(), selected, true, Modifier) { entry, _ ->
                    scene = when (entry.tab) { DerbisTab.Library -> "library"; DerbisTab.Search -> "search"; DerbisTab.Explore -> "explore"; else -> "home" }
                }
            }
        }
    }
}
}
