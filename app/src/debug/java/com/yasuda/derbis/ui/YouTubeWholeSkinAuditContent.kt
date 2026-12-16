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
internal fun YouTubeWholeSkinAuditContent(root: DerbisViewModel, fixture: DerbisUiState, initialScene: String) {
    var scene by remember { mutableStateOf(initialScene) }
    var event by remember { mutableStateOf("Ready") }
    var playing by remember { mutableStateOf(false) }
    var current by remember { mutableIntStateOf(0) }
    var radioOpen by remember { mutableStateOf(false) }
    val tracks = remember { (1..8).map { fixture.currentTrack!!.copy(id = "youtube-whole-$it", title = "Original track $it — Midnight Windows") } }
    val empty = scene.endsWith("-empty")
    val playlists = remember { (1..4).map { Playlist("youtube-list-$it", "Original collection $it", tracks.first().thumbnailUrl, tracks, 1L, 1L) } }
    val album = remember { AlbumHit("Midnight Windows", "Derbis Studio", "2026", tracks.first().thumbnailUrl, "Original album", "youtube-whole-album") }
    val input = fixture.copy(favorites = if (empty) emptyList() else tracks,
        playlists = if (empty) emptyList() else playlists, queue = tracks, queueCurrentIndex = current,
        currentTrack = tracks[current], isPlaying = playing,
        exploreFreshTracks = tracks, exploreWorldFreshTracks = tracks.reversed(), isFreshCurrentsLoading = false,
        exploreNewReleases = listOf(album), isNewReleasesLoading = false,
        homeArtists = listOf(ArtistHit("Derbis Studio", "", "", 0, 0, "original-artist")))
    LaunchedEffect(event, scene) { android.util.Log.i("YouTubeSkinEvent", "$scene:$event") }
    val onEvent: (String) -> Unit = { event = it }
    val chrome = scene in listOf("home", "home-empty", "home-failure", "home-loading", "explore", "library", "library-empty", "library-songs", "search", "search-results", "search-artists")
    Box(Modifier.fillMaxSize().background(YouTubeMusicDesign.background).testTag("youtube-whole-$scene")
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
                val items = tracks.map { YoutubeMusicHomeItem(it.id, YoutubeMusicHomeItemKind.Song, it.title, it.artist, it.thumbnailUrl, track = it) }
                val shelves = if (empty || scene == "home-failure" || scene == "home-loading") emptyList() else listOf(
                    YoutubeMusicHomeShelf("quick", "Quick picks", "", "", YoutubeMusicHomeShelfStyle.ListColumns, items),
                    YoutubeMusicHomeShelf("albums", "Albums for you", "", "", YoutubeMusicHomeShelfStyle.Cards,
                        listOf(YoutubeMusicHomeItem("album", YoutubeMusicHomeItemKind.Album, album.title, album.artist, album.thumbnailUrl, album = album))))
                var selected by remember { mutableStateOf("") }
                YouTubeMusicHomeBody(data, YouTubeMusicHomeActions(actions, { scene = "playlist" }, { scene = "search" }),
                    rememberLazyListState(), tabBarBottomContentInset(true, false), false, rememberPullToRefreshState(),
                    { event = "Refresh" }, YouTubeMusicHomeUiState(chips = listOf(YoutubeMusicHomeChip("Relax", "relax"),
                        YoutubeMusicHomeChip("Workout", "workout"), YoutubeMusicHomeChip("Focus", "focus")),
                        selectedChip = selected, shelves = shelves, loading = scene == "home-loading", failed = scene == "home-failure"),
                    emptyMap(), { selected = it; event = "Chip:$it" }, {}, { event = "Retry" }, {})
            }
            scene == "seek" -> YouTubeSeekAuditContent()
            scene == "player" || scene == "player-reference" -> DerbisNowPlaying(
                remember(root) { PlayerViewModel(root) }, if (scene == "player-reference") input.copy(currentTrack = input.currentTrack?.copy(title = "After the Rain")) else input,
                remember { PlayerMorphAnchors() }, { false }, PlayerCollapseActions({ scene = "home" }, {}, {}, {}))
            scene.startsWith("library") -> DerbisLibraryScreen(remember(root) { LibraryViewModel(root) }, input, { event = "Downloads" },
                librarySectionRequest = if (scene == "library-songs") "favorites" to 1L else null)
            scene == "explore" -> ExploreScreen(remember(root) { ExploreViewModel(root) }, input, false, true, {}, { event = "Jam" })
            scene == "playlist" -> DerbisPlaylistDetailScreen(root, input.copy(openPlaylist = playlists.first()))
            scene.startsWith("settings") -> SettingsAuditContent(input, scene.removePrefix("settings").removePrefix("-").takeIf { it.isNotEmpty() })
            scene == "lyrics" -> LyricsOverlay(input.copy(showLyrics = true),
                onTranslation = {}, onLoadVersions = {}, onSelectVersion = {}, onAutomatic = {},
                onAdjustTrackOffset = { _, _ -> }, onSetTrackOffset = { _, _ -> }, onAdjustLatencyOffset = { _, _, _ -> }, onClearLatencyOffset = {},
                onSeekToMs = { event = "LyricSeek" }, onPrevious = { event = "Previous" }, onTogglePlay = { playing = !playing }, onNext = { event = "Next" }, onClose = { scene = "home" })
            else -> YouTubeDestinationAuditContent(root, input, scene)
        }
        if (chrome) {
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                val mini = prismMiniSettings(DerbisMiniPlayerStudioSettings())
                StyledMiniPlayer(mini.style, mini.activeTuning(), MiniPlayerModel(tracks[current], playing, false, 0.3f, 0.5f, "", false, true, true, 1),
                    remember { PlayerMorphAnchors() }, { 0f }, { false },
                    MiniPlayerPlaybackActions({ scene = "player"; event = "ExpandPlayer" }, { playing = !playing; event = "MiniToggle:$playing" },
                        { current = (current + 1) % tracks.size; event = "MiniNext" },
                        { current = (current + tracks.size - 1) % tracks.size }, { event = "MiniClose" }), MiniPlayerExpansionActions({}, {}, {}))
                val selected = when { scene.startsWith("library") -> DerbisTab.Library; scene.startsWith("search") -> DerbisTab.Search; scene == "explore" -> DerbisTab.Explore; else -> DerbisTab.Home }
                YouTubeMusicBottomTabs(rememberDerbisTabEntries(), selected, true, Modifier) { entry, _ ->
                    scene = when (entry.tab) { DerbisTab.Library -> "library"; DerbisTab.Search -> "search"; DerbisTab.Explore -> "explore"; else -> "home" }
                }
            }
        }
    }
}
