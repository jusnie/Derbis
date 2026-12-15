package com.yasuda.derbis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.yasuda.derbis.ui.components.DerbisLoadingIndicator
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yasuda.derbis.data.apple.AppleCatalogItem
import com.yasuda.derbis.data.apple.AppleCatalogItemKind
import com.yasuda.derbis.data.apple.AppleCatalogTracks
import com.yasuda.derbis.data.apple.AppleHomeShelf
import com.yasuda.derbis.data.apple.AppleHomeShelfRole
import com.yasuda.derbis.data.apple.AppleMusicHomeShelves
import com.yasuda.derbis.domain.AlbumHit
import com.yasuda.derbis.domain.ArtistHit
import com.yasuda.derbis.domain.ChartsCatalog
import com.yasuda.derbis.domain.HomeSection
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.ui.i18n.DerbisAppleMusicStrings
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.theme.AppleMusicDesign
import com.yasuda.derbis.viewmodel.AppleMusicEditorialViewModel

internal class AppleMusicHomeCollection(val id: String, val title: String, val tracks: List<Track>)

internal class AppleMusicHomeActions(
    val play: (Track) -> Unit,
    val playFrom: (List<Track>, Track) -> Unit,
    val playAll: (List<Track>) -> Unit,
    val openAlbum: (AlbumHit) -> Unit,
    val openArtist: (ArtistHit) -> Unit,
    val openArtistByName: (String) -> Unit,
    val openCollection: (String) -> Unit,
    val openSettings: () -> Unit,
    val pickCountry: () -> Unit,
    val onTrackActions: (Track) -> Unit
)

internal class AppleMusicHomeData(
    val selectedChartId: String,
    val currentId: String?,
    val soundtrack: StudioHero?,
    val personalTracks: List<Track>,
    val showPersonal: Boolean,
    val quickPicks: HomeSection?,
    val albums: List<AlbumHit>,
    val showAlbums: Boolean,
    val collections: List<AppleMusicHomeCollection>,
    val artists: List<ArtistHit>,
    val showArtists: Boolean,
    val forgottenFavorites: List<Track>,
    val countryLabel: String = "",
    val charts: List<Track> = emptyList(),
    val chartsTitle: String = "",
    val listener: HomeListener = HomeListener("", "", 0L, ""),
    val recentTracks: List<Track> = emptyList()
)

internal class HomeListener(val name: String, val photoPath: String, val photoVersion: Long, val avatarUrl: String)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AppleMusicHomeContent(
    data: AppleMusicHomeData,
    actions: AppleMusicHomeActions,
    homeListState: LazyListState,
    homeBottomInset: Dp,
    homeRefreshing: Boolean,
    homePullState: PullToRefreshState,
    onPullRefresh: () -> Unit
) {
    val strings = LocalDerbisStrings.current
    val editorialViewModel = viewModel<AppleMusicEditorialViewModel>()
    val editorial by editorialViewModel.state.collectAsStateWithLifecycle()
    val storefront = remember(data.selectedChartId) { ChartsCatalog.region(data.selectedChartId).country }
    LaunchedEffect(storefront, strings.code) { editorialViewModel.load(storefront, strings.code) }
    AppleMusicHomeBody(data, actions, homeListState, homeBottomInset, homeRefreshing, homePullState, onPullRefresh,
        editorial, editorialViewModel::openCollection,
        onReload = { editorialViewModel.load(storefront, strings.code, force = true) },
        collectionOverlay = { collection ->
            AppleMusicEditorialCollectionOverlay(collection, data.currentId, homeBottomInset, actions, editorialViewModel)
        })
}

/** Production content boundary shared by the live route and deterministic native audit host. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AppleMusicHomeBody(
    data: AppleMusicHomeData, actions: AppleMusicHomeActions,
    homeListState: LazyListState, homeBottomInset: Dp, homeRefreshing: Boolean,
    homePullState: PullToRefreshState, onPullRefresh: () -> Unit,
    editorial: com.yasuda.derbis.viewmodel.AppleMusicEditorialUiState,
    onOpenEditorialCollection: (AppleCatalogItem) -> Unit,
    onReload: () -> Unit,
    collectionOverlay: @Composable (com.yasuda.derbis.viewmodel.AppleMusicCollectionUiState) -> Unit
) {
    val homeRadio = LocalHomeRadio.current
    val strings = LocalDerbisStrings.current
    val copy = remember(strings.code) { DerbisAppleMusicStrings.forCode(strings.code) }
    val shelves = remember(editorial.newMusic) { AppleMusicHomeShelves.select(editorial.newMusic) }
    val statusBarTop = derbisSafeTopInset()
    val openItem = remember(actions, onOpenEditorialCollection) { appleMusicItemOpener(actions, onOpenEditorialCollection) }
    var derbisChartOpen by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    var seeAllShelfId by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val plan = AppleMusicHomePlan.of(shelves, appleMusicDerbisBlocks(data, actions, copy, strings) { derbisChartOpen = true })
    val reload = onReload
    Box(Modifier.fillMaxSize().background(AppleMusicDesign.background)) {
        LazyColumn(
            state = homeListState,
            modifier = Modifier.fillMaxSize().pullToRefresh(isRefreshing = homeRefreshing, state = homePullState, onRefresh = {
                onPullRefresh()
                reload()
            }),
            contentPadding = PaddingValues(top = statusBarTop + 8.dp, bottom = homeBottomInset),
            verticalArrangement = Arrangement.spacedBy(AppleMusicSkinDesign.sectionGap)
        ) {
            item(key = "apple-home-title", contentType = "apple-home-title") {
                AppleMusicHomeTitle(strings.home, copy.more, data.countryLabel, actions)
            }
            appleMusicHomeNotices(editorial, shelves.isEmpty(), copy, reload)
            if (shelves.isEmpty() && editorial.loading) {
                item(key = "apple-home-loading", contentType = "apple-notice") {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        DerbisLoadingIndicator(color = AppleMusicDesign.secondaryLabel,
                            modifier = Modifier.size(28.dp).testTag("apple-home-loading"))
                    }
                }
            } else if (shelves.isEmpty() && plan.leading.isEmpty() && !editorial.failed &&
                !(homeRadio.visible && homeRadio.stations.isNotEmpty())) {
                item(key = "apple-home-empty", contentType = "apple-notice") {
                    AppleMusicNotice(copy.editorialUnavailable, copy.editorialRetry, reload)
                }
            }
            favoriteRadioSection(homeRadio)
            appleMusicHomeSections(plan) { homeShelf ->
                AppleMusicEditorialShelf(homeShelf, data.currentId, copy.explicit, openItem, actions.onTrackActions, featured = true) { seeAllShelfId = homeShelf.shelf.id }
            }
        }
        AppleMusicHomeTopChrome(statusBarTop, homeRefreshing, homePullState)
        if (derbisChartOpen && data.charts.isNotEmpty()) {
            AppleMusicTrackListScreen(
                title = data.chartsTitle, curator = "Derbis", caption = data.countryLabel, tracks = data.charts,
                currentId = data.currentId, bottomInset = homeBottomInset, actions = actions, ranked = true
            ) { derbisChartOpen = false }
        }
        plan.shelf(seeAllShelfId)?.let { homeShelf ->
            AppleMusicShelfScreen(homeShelf, data.currentId, copy.explicit, homeBottomInset, openItem, actions.onTrackActions) { seeAllShelfId = null }
        }
        editorial.collection?.let { collection -> collectionOverlay(collection) }
    }
}

private class AppleMusicHomePlan(
    val shelves: List<AppleHomeShelf>,
    val leading: List<AppleHomeBlock>,
    val chartBlock: AppleHomeBlock?,
    val chartIndex: Int
) {
    fun shelf(id: String?): AppleHomeShelf? = id?.let { wanted -> shelves.firstOrNull { it.shelf.id == wanted } }

    fun blocksAfter(index: Int): List<AppleHomeBlock> {
        val slot = SLOTS.indexOfFirst { it.coerceAtMost(shelves.lastIndex) == index }
        if (slot < 0) return emptyList()
        val last = SLOTS.indexOfLast { it.coerceAtMost(shelves.lastIndex) == index }
        return leading.subList(slot.coerceAtMost(leading.size), (last + 1).coerceAtMost(leading.size))
    }

    fun trailing(): List<AppleHomeBlock> = leading.drop(SLOTS.size)

    companion object {
        private val SLOTS = listOf(0, 3, 5, 7, 8, 9, 10)

        fun of(shelves: List<AppleHomeShelf>, blocks: List<AppleHomeBlock>): AppleMusicHomePlan {
            val chartIndex = shelves.indexOfFirst { it.role == AppleHomeShelfRole.Charts }
            val chartBlock = blocks.firstOrNull { it.first == TOP50_KEY }?.takeIf { chartIndex >= 0 }
            val leading = if (chartBlock != null) blocks.filter { it.first != TOP50_KEY } else blocks
            return AppleMusicHomePlan(shelves, leading, chartBlock, chartIndex)
        }
    }
}

private typealias AppleHomeBlock = Pair<String, @Composable () -> Unit>

private const val TOP50_KEY = "derbis-top50"

private fun androidx.compose.foundation.lazy.LazyListScope.appleMusicHomeNotices(
    editorial: com.yasuda.derbis.viewmodel.AppleMusicEditorialUiState,
    noShelves: Boolean,
    copy: com.yasuda.derbis.ui.i18n.AppleMusicSkinCopy,
    reload: () -> Unit
) {
    if (noShelves && editorial.failed) {
        item(key = "apple-home-unavailable", contentType = "apple-notice") { AppleMusicNotice(copy.editorialUnavailable, copy.editorialRetry, reload) }
    }
    if (!noShelves && editorial.stale) {
        item(key = "apple-home-stale", contentType = "apple-notice") { AppleMusicNotice(copy.editorialOffline, null, null) }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.appleMusicHomeSections(
    plan: AppleMusicHomePlan,
    shelfContent: @Composable (AppleHomeShelf) -> Unit
) {
    if (plan.shelves.isEmpty()) {
        appleMusicHomeBlocks(plan.leading)
        return
    }
    plan.shelves.forEachIndexed { index, homeShelf ->
        if (index == plan.chartIndex) plan.chartBlock?.let { appleMusicHomeBlocks(listOf(it)) }
        item(key = "apple-shelf-${homeShelf.shelf.id}-$index", contentType = "apple-${homeShelf.role}") { shelfContent(homeShelf) }
        appleMusicHomeBlocks(plan.blocksAfter(index))
    }
    appleMusicHomeBlocks(plan.trailing())
}

private fun androidx.compose.foundation.lazy.LazyListScope.appleMusicHomeBlocks(blocks: List<AppleHomeBlock>) {
    blocks.forEach { (key, block) -> item(key = key, contentType = key) { block() } }
}

private fun appleMusicItemOpener(
    actions: AppleMusicHomeActions,
    openCollection: (AppleCatalogItem) -> Unit
): (AppleCatalogItem, List<Track>) -> Unit = { item, siblings ->
    when (item.kind) {
        AppleCatalogItemKind.Album -> actions.openAlbum(item.toAlbumHit())
        AppleCatalogItemKind.Playlist -> openCollection(item)
        AppleCatalogItemKind.Artist -> actions.openArtistByName(item.title)
        AppleCatalogItemKind.Song -> AppleCatalogTracks.fromItem(item)?.let { track -> actions.playFrom(siblings.ifEmpty { listOf(track) }, track) }
        else -> Unit
    }
}

private fun AppleCatalogItem.toAlbumHit(): AlbumHit = AlbumHit(
    title = title, artist = subtitle, year = "", thumbnailUrl = coverUrl(600),
    query = "$title $subtitle".trim(), explicit = explicit,
    canonicalUrl = url, metadataProvider = AppleCatalogTracks.SOURCE
)

private fun AppleMusicHomeActions.playShuffled(tracks: List<Track>) {
    val shuffled = tracks.shuffled()
    shuffled.firstOrNull()?.let { first -> playFrom(shuffled, first) }
}

@Composable
private fun AppleMusicHomeTitle(title: String, moreLabel: String, countryLabel: String, actions: AppleMusicHomeActions) {
    Column {
        AppleMusicReferenceHeader(title, accountLabel = moreLabel, onAccount = actions.openSettings,
            titleActionLabel = countryLabel, onTitleAction = actions.pickCountry.takeIf { countryLabel.isNotBlank() })
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun androidx.compose.foundation.layout.BoxScope.AppleMusicHomeTopChrome(statusBarTop: Dp, refreshing: Boolean, pullState: PullToRefreshState) {
    Box(
        Modifier.fillMaxWidth().height(statusBarTop + 12.dp)
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(AppleMusicDesign.background, AppleMusicDesign.background.copy(alpha = 0.92f), Color.Transparent)))
    )
    PullToRefreshDefaults.LoadingIndicator(
        state = pullState,
        isRefreshing = refreshing,
        modifier = Modifier.align(Alignment.TopCenter).padding(top = statusBarTop + 16.dp)
    )
}

@Composable
private fun AppleMusicTrackListScreen(
    title: String,
    curator: String,
    caption: String,
    tracks: List<Track>,
    currentId: String?,
    bottomInset: Dp,
    actions: AppleMusicHomeActions,
    ranked: Boolean,
    onDismiss: () -> Unit
) {
    AppleMusicCollectionScreen(
        title = title, curator = curator, caption = caption, description = "",
        artworkUrl = "", artworkTrack = tracks.firstOrNull(), tracks = tracks, currentId = currentId,
        loading = false, failed = false, bottomInset = bottomInset, onDismiss = onDismiss,
        onPlay = { track -> actions.playFrom(tracks, track) },
        onPlayAll = { actions.playAll(tracks) },
        onShuffle = { actions.playShuffled(tracks) },
        onTrackActions = actions.onTrackActions,
        ranked = ranked
    )
}

@Composable
private fun AppleMusicEditorialCollectionOverlay(
    collection: com.yasuda.derbis.viewmodel.AppleMusicCollectionUiState,
    currentId: String?,
    bottomInset: Dp,
    actions: AppleMusicHomeActions,
    editorialViewModel: AppleMusicEditorialViewModel
) {
    AppleMusicCollectionScreen(
        title = collection.title,
        curator = collection.curator,
        caption = "",
        description = collection.description,
        artworkUrl = collection.artworkUrl,
        artworkTrack = collection.tracks.firstOrNull(),
        tracks = collection.tracks,
        currentId = currentId,
        loading = collection.loading,
        failed = collection.failed,
        bottomInset = bottomInset,
        onDismiss = editorialViewModel::closeCollection,
        onPlay = { track -> actions.playFrom(collection.tracks, track) },
        onPlayAll = { actions.playAll(collection.tracks) },
        onShuffle = { actions.playShuffled(collection.tracks) },
        onTrackActions = actions.onTrackActions,
        onRetry = editorialViewModel::retryCollection,
        ranked = AppleMusicHomeShelves.chartParts(collection.title) != null
    )
}

private fun appleMusicDerbisBlocks(
    data: AppleMusicHomeData,
    actions: AppleMusicHomeActions,
    copy: com.yasuda.derbis.ui.i18n.AppleMusicSkinCopy,
    strings: com.yasuda.derbis.ui.i18n.DerbisStrings,
    openCharts: () -> Unit
): List<AppleHomeBlock> = listOfNotNull(
    cardsBlock("apple-recently-played", com.yasuda.derbis.ui.i18n.AppleMusicReferenceCopy(strings).recentlyPlayed,
        data.recentTracks.take(20).map { track ->
            AppleMusicCardModel(track.id, track.title, track.artist, track.thumbnailUrl, track.explicit) { actions.playFrom(data.recentTracks, track) }
        }, copy.explicit),
    songsBlock(TOP50_KEY, data.chartsTitle, data.charts, data, actions, copy.explicit, openCharts, limit = 20),
    soundtrackBlock(data.soundtrack),
    cardsBlock("derbis-orbit", strings.personalOrbitTitle, data.personalTracks.takeIf { data.showPersonal }.orEmpty().map { track ->
        AppleMusicCardModel(track.id, track.title, track.artist, track.thumbnailUrl, track.explicit) { actions.playFrom(data.personalTracks, track) }
    }, copy.explicit),
    data.quickPicks?.let { section ->
        songsBlock(
            "derbis-quick-picks",
            section.title.ifBlank { strings.quickPicks },
            section.tracks,
            data,
            actions,
            copy.explicit,
            startRadioFromSelection = true
        )
    },
    cardsBlock("derbis-albums", strings.albumsForYou, data.albums.takeIf { data.showAlbums }.orEmpty().map { album ->
        AppleMusicCardModel("album-${album.title}-${album.artist}", album.title, album.artist, album.thumbnailUrl, album.explicit) { actions.openAlbum(album) }
    }, copy.explicit),
    cardsBlock("derbis-collections", "Derbis", data.collections.map { collection -> collection.toCard(copy.songs, actions) }, copy.explicit),
    cardsBlock("derbis-artists", strings.trendingArtists, data.artists.takeIf { data.showArtists }.orEmpty().map { artist ->
        AppleMusicCardModel("artist-${artist.browseId.ifBlank { artist.name }}", artist.name, "", artist.thumbnailUrl, circular = true) { actions.openArtist(artist) }
    }, copy.explicit),
    songsBlock("derbis-forgotten", strings.forgottenFavorites, data.forgottenFavorites, data, actions, copy.explicit)
)

private fun AppleMusicHomeCollection.toCard(songs: (Int) -> String, actions: AppleMusicHomeActions): AppleMusicCardModel {
    val cover = tracks.firstOrNull()
    return AppleMusicCardModel(
        "collection-$id", title, songs(tracks.size), cover?.largeThumbnailUrl?.ifBlank { cover.thumbnailUrl }.orEmpty()
    ) { actions.openCollection(id) }
}

private fun songsBlock(
    key: String,
    title: String,
    tracks: List<Track>,
    data: AppleMusicHomeData,
    actions: AppleMusicHomeActions,
    explicitLabel: String,
    onSeeAll: (() -> Unit)? = null,
    limit: Int = tracks.size,
    startRadioFromSelection: Boolean = false
): AppleHomeBlock? {
    if (tracks.isEmpty()) return null
    return key to @Composable {
        Column {
            AppleMusicSectionHeader(title, onSeeAll)
            AppleMusicSongColumns(
                tracks.take(limit),
                4,
                data.currentId,
                explicitLabel,
                { track ->
                    if (startRadioFromSelection) actions.play(track) else actions.playFrom(tracks, track)
                },
                actions.onTrackActions
            )
        }
    }
}

private fun cardsBlock(key: String, title: String, cards: List<AppleMusicCardModel>, explicitLabel: String): AppleHomeBlock? {
    if (cards.isEmpty()) return null
    return key to @Composable {
        Column {
            AppleMusicSectionHeader(title)
            AppleMusicCardCarousel(cards, explicitLabel = explicitLabel)
        }
    }
}

private fun soundtrackBlock(hero: StudioHero?): AppleHomeBlock? {
    hero ?: return null
    return "derbis-soundtrack" to @Composable {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AppleMusicSectionHeader(hero.label)
            Box(Modifier.padding(horizontal = AppleMusicDesign.gutter)) {
                AppleMusicHeroCard(
                    AppleMusicHeroModel(
                        key = "soundtrack-${hero.track.id}", heading = "", title = hero.track.artist, subtitle = hero.track.title,
                        description = hero.lead, imageUrl = hero.artistArtworkUrl,
                        coverUrl = hero.track.largeThumbnailUrl.ifBlank { hero.track.thumbnailUrl },
                        backgroundColor = Color(hero.track.accentStart), onClick = hero.onOpen
                    )
                )
            }
        }
    }
}
@Composable
internal fun AppleMusicEditorialShelf(
    homeShelf: AppleHomeShelf,
    currentId: String?,
    explicitLabel: String,
    openItem: (AppleCatalogItem, List<Track>) -> Unit,
    onTrackActions: (Track) -> Unit,
    featured: Boolean = false,
    onSeeAll: () -> Unit
) {
    val shelf = homeShelf.shelf
    val referenceHeading = LocalDerbisStrings.current.selectedForYou
    when (homeShelf.role) {
        AppleHomeShelfRole.Hero -> Column {
            if (featured) AppleMusicSectionHeader(com.yasuda.derbis.ui.i18n.AppleMusicReferenceCopy(LocalDerbisStrings.current).topPicks)
            AppleMusicHeroCarousel(
            remember(shelf, featured, referenceHeading) {
                shelf.items.map { item ->
                    AppleMusicHeroModel(
                        key = item.id, heading = item.heading.ifBlank { if (featured) referenceHeading else "" }, title = item.title, subtitle = item.subtitle,
                        description = item.description, imageUrl = item.heroUrl(1200),
                        coverUrl = if (item.coverArtworkTemplate.isNotBlank()) item.coverUrl(if (featured) 600 else 200) else "",
                        backgroundColor = item.backgroundColor?.let(::Color), onClick = { openItem(item, emptyList()) }
                    )
                }
            }, featured = featured
            )
        }
        AppleHomeShelfRole.Songs -> {
            val pairs = remember(shelf) { shelf.items.mapNotNull { item -> AppleCatalogTracks.fromItem(item)?.let { item to it } } }
            val tracks = remember(pairs) { pairs.map { it.second } }
            Column {
                AppleMusicSectionHeader(shelf.title, onSeeAll)
                AppleMusicSongColumns(tracks, shelf.rows.coerceAtLeast(1), currentId, explicitLabel, { track ->
                    pairs.firstOrNull { it.second.id == track.id }?.let { (item, _) -> openItem(item, tracks) }
                }, onTrackActions)
            }
        }
        AppleHomeShelfRole.Cards -> Column {
            AppleMusicSectionHeader(shelf.title, onSeeAll)
            AppleMusicCardCarousel(
                remember(shelf) {
                    shelf.items.map { item ->
                        AppleMusicCardModel(item.id, item.title, item.subtitle, item.artworkUrl(400), item.explicit, item.kind == AppleCatalogItemKind.Artist) { openItem(item, emptyList()) }
                    }
                },
                rows = shelf.rows,
                explicitLabel = explicitLabel
            )
        }
        AppleHomeShelfRole.Charts -> Column {
            AppleMusicSectionHeader(shelf.title, onSeeAll)
            AppleMusicChartCarousel(
                remember(shelf) {
                    shelf.items.mapNotNull { item ->
                        val (badge, name) = AppleMusicHomeShelves.chartParts(item.title) ?: return@mapNotNull null
                        AppleMusicChartCardModel(item.id, badge, name, item.title, item.subtitle) { openItem(item, emptyList()) }
                    }
                }
            )
        }
    }
}

@Composable
internal fun AppleMusicShelfScreen(
    homeShelf: AppleHomeShelf,
    currentId: String?,
    explicitLabel: String,
    bottomInset: Dp,
    openItem: (AppleCatalogItem, List<Track>) -> Unit,
    onTrackActions: (Track) -> Unit,
    onDismiss: () -> Unit
) {
    androidx.activity.compose.BackHandler(onBack = onDismiss)
    val shelf = homeShelf.shelf
    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val collapsed by remember { androidx.compose.runtime.derivedStateOf { gridState.firstVisibleItemIndex > 0 } }
    val tracks = remember(shelf) { shelf.items.mapNotNull(AppleCatalogTracks::fromItem) }
    Box(Modifier.fillMaxSize().background(AppleMusicDesign.background)) {
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(if (homeShelf.role == AppleHomeShelfRole.Songs) 1 else 2),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = AppleMusicDesign.gutter, end = AppleMusicDesign.gutter, top = derbisSafeTopInset() + 52.dp, bottom = bottomInset + 24.dp),
            horizontalArrangement = Arrangement.spacedBy(AppleMusicDesign.itemGap),
            verticalArrangement = Arrangement.spacedBy(if (homeShelf.role == AppleHomeShelfRole.Songs) 0.dp else 20.dp)
        ) {
            item(key = "title", span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                androidx.compose.material3.Text(
                    shelf.title, style = androidx.compose.material3.MaterialTheme.typography.headlineLarge, color = AppleMusicDesign.label,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }
            when (homeShelf.role) {
                AppleHomeShelfRole.Songs -> items(tracks.size, key = { tracks[it].id }) { index ->
                    val track = tracks[index]
                    AppleMusicSongRow(track, track.id == currentId, explicitLabel, index < tracks.lastIndex, {
                        shelf.items.firstOrNull { AppleCatalogTracks.fromItem(it)?.id == track.id }?.let { openItem(it, tracks) }
                    }, { onTrackActions(track) })
                }
                AppleHomeShelfRole.Charts -> items(shelf.items.size, key = { shelf.items[it].id }) { index ->
                    val item = shelf.items[index]
                    val parts = AppleMusicHomeShelves.chartParts(item.title)
                    if (parts != null) {
                        AppleMusicChartCard(AppleMusicChartCardModel(item.id, parts.first, parts.second, item.title, item.subtitle) { openItem(item, emptyList()) })
                    }
                }
                else -> items(shelf.items.size, key = { shelf.items[it].id }) { index ->
                    val item = shelf.items[index]
                    AppleMusicSquareCard(
                        AppleMusicCardModel(item.id, item.title, item.subtitle, item.artworkUrl(400), item.explicit, item.kind == AppleCatalogItemKind.Artist) { openItem(item, emptyList()) },
                        explicitLabel
                    )
                }
            }
        }
        AppleMusicNavigationBar(title = shelf.title, collapsed = collapsed, onBack = onDismiss)
    }
}
