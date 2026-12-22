package com.yasuda.derbis.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.yasuda.derbis.R
import com.yasuda.derbis.domain.AlbumHit
import com.yasuda.derbis.domain.ArtistHit
import com.yasuda.derbis.domain.FollowedArtist
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.ui.components.DerbisLoadingIndicator
import com.yasuda.derbis.ui.components.DerbisPressScale
import com.yasuda.derbis.ui.components.DerbisSectionHeader
import com.yasuda.derbis.ui.components.derbisPressable
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.theme.DefaultSkinDesign
import com.yasuda.derbis.ui.theme.DerbisBlack
import com.yasuda.derbis.ui.theme.DerbisMuted
import com.yasuda.derbis.ui.theme.DerbisPanel
import com.yasuda.derbis.ui.theme.DerbisText

internal class DefaultSkinHomeHistory(
    val recent: List<Track>,
    val mostPlayed: List<Track>,
    val favorites: List<Track>,
    val followed: List<FollowedArtist>,
    val newReleases: List<Track>
)

internal fun defaultHomeAlbums(tracks: List<Track>, limit: Int): List<AlbumHit> =
    tracks.asSequence()
        .filter { it.album.isNotBlank() && !it.album.equals(it.title, ignoreCase = true) }
        .distinctBy { it.albumBrowseId.ifBlank { "${it.artist}|${it.album}".lowercase() } }
        .take(limit)
        .map { track ->
            AlbumHit(
                title = track.album,
                artist = track.artist,
                year = "",
                thumbnailUrl = track.largeThumbnailUrl.ifBlank { track.thumbnailUrl },
                query = "${track.artist} ${track.album}".trim(),
                browseId = track.albumBrowseId
            )
        }
        .toList()

private class HomeArtistItem(val name: String, val artworkUrl: String, val hit: ArtistHit?)

private fun defaultHomeArtists(
    tracks: List<Track>,
    followed: List<FollowedArtist>,
    known: List<ArtistHit>,
    limit: Int
): List<HomeArtistItem> {
    val knownByName = known.associateBy { it.name.lowercase() }
    val followedByName = followed.associateBy { it.name.lowercase() }
    return tracks.asSequence()
        .filter { it.artist.isNotBlank() }
        .distinctBy { it.artist.lowercase() }
        .take(limit)
        .map { track ->
            val key = track.artist.lowercase()
            val hit = knownByName[key]
            val artwork = hit?.thumbnailUrl.orEmpty()
                .ifBlank { followedByName[key]?.thumbnailUrl.orEmpty() }
                .ifBlank { track.thumbnailUrl }
            HomeArtistItem(track.artist, artwork, hit)
        }
        .toList()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DefaultSkinHomeContent(
    data: AppleMusicHomeData,
    history: DefaultSkinHomeHistory,
    actions: AppleMusicHomeActions,
    homeListState: LazyListState,
    homeBottomInset: Dp,
    homeRefreshing: Boolean,
    homePullState: PullToRefreshState,
    onPullRefresh: () -> Unit
) {
    val strings = LocalDerbisStrings.current
    val personal = remember(data.personalTracks, data.quickPicks) {
        (data.personalTracks + data.quickPicks?.tracks.orEmpty()).distinctBy { it.id }
    }
    val recentAlbums = remember(history.recent) { defaultHomeAlbums(history.recent, 50) }
    val favoriteAlbums = remember(history.favorites) { defaultHomeAlbums(history.favorites, 15) }
    val recentArtists = remember(history.recent, history.followed, data.artists) {
        defaultHomeArtists(history.recent, history.followed, data.artists, 25)
    }
    val topArtists = remember(history.mostPlayed, history.followed, data.artists) {
        defaultHomeArtists(history.mostPlayed, history.followed, data.artists, 25)
    }
    val followed = remember(history.followed) {
        history.followed.take(20).map { artist ->
            HomeArtistItem(
                artist.name,
                artist.thumbnailUrl,
                ArtistHit(artist.name, "", artist.thumbnailUrl, 0xFF4A4458.toInt(), 0xFF2B2930.toInt(), artist.browseId)
            )
        }
    }
    val trending = remember(data.artists) { data.artists.map { HomeArtistItem(it.name, it.thumbnailUrl, it) } }
    val onRepeat = remember(history.mostPlayed) { history.mostPlayed.take(25) }
    val recentSongs = remember(history.recent) { history.recent.distinctBy { it.id }.take(60) }
    val topSongs = remember(history.mostPlayed) { history.mostPlayed.distinctBy { it.id }.take(60) }
    val nothingToShow = personal.isEmpty() && recentSongs.isEmpty() && topSongs.isEmpty() && data.albums.isEmpty() &&
        data.artists.isEmpty() && data.charts.isEmpty() && data.collections.isEmpty() && history.newReleases.isEmpty()

    PullToRefreshBox(
        isRefreshing = homeRefreshing,
        onRefresh = onPullRefresh,
        state = homePullState,
        modifier = Modifier.fillMaxSize().background(DerbisBlack)
    ) {
        LazyColumn(
            state = homeListState,
            contentPadding = PaddingValues(bottom = homeBottomInset + 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize().statusBarsPadding()
        ) {
            item(key = "default-icon", contentType = "icon") {
                Image(
                    painter = painterResource(R.drawable.derbis_logo),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(DerbisText),
                    modifier = Modifier.padding(start = DefaultSkinDesign.gutter, top = 8.dp).size(59.dp)
                )
            }
            item(key = "default-shortcuts", contentType = "shortcuts") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = DefaultSkinDesign.gutter),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .derbisPressable(
                                onClick = actions.openSettings,
                                role = Role.Button,
                                pressedScale = DerbisPressScale.Control
                            )
                            .padding(4.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Settings, strings.settings, tint = DerbisText, modifier = Modifier.size(19.dp))
                    }
                    if (personal.isNotEmpty()) {
                        HomePill(strings.mixForYou, Modifier.weight(1f, fill = false)) { actions.playAll(personal.shuffled()) }
                    }
                    if (history.favorites.isNotEmpty()) {
                        HomePill(strings.favoritesPlain, Modifier.weight(1f, fill = false)) {
                            actions.playAll(history.favorites.shuffled())
                        }
                    }
                }
            }
            if (nothingToShow) {
                item(key = "default-loading", contentType = "loading") {
                    Box(Modifier.fillMaxWidth().padding(top = 80.dp), contentAlignment = Alignment.Center) {
                        DerbisLoadingIndicator(color = DerbisText, modifier = Modifier.size(36.dp))
                    }
                }
            }
            if (onRepeat.isNotEmpty()) {
                item(key = "default-on-repeat", contentType = "feature") {
                    HomeFeatureRow(onRepeat, actions)
                }
            }
            albumRow("default-recent-albums", null, recentAlbums, 190.dp, 10.dp, 1, actions)
            trackTileRow("default-new-releases", strings.newReleases, history.newReleases.take(36), actions)
            artistRow("default-recent-artists", strings.artists, recentArtists, actions)
            songGrid("default-history", strings.listeningHistory, recentSongs, data.currentId, actions)
            artistRow("default-followed", strings.followedArtistsTitle, followed, actions)
            songGrid("default-top-songs", strings.popularTracks, topSongs, data.currentId, actions)
            albumRow("default-favorite-albums", strings.favoritesPlain, favoriteAlbums, 150.dp, 12.dp, 1, actions)
            artistRow("default-top-artists", strings.pulseTopArtists, topArtists, actions)
            songGrid("default-forgotten", strings.forgottenFavorites, data.forgottenFavorites, data.currentId, actions)
            if (data.showPersonal) songGrid("default-picks", strings.quickPicks, personal.take(30), data.currentId, actions)
            if (data.showAlbums) albumRow("default-albums", strings.albumsForYou, data.albums, 150.dp, 14.dp, 2, actions)
            if (data.collections.isNotEmpty()) {
                item(key = "default-collections-header", contentType = "header") { HomeHeader(strings.collectionsTitle) }
                item(key = "default-collections", contentType = "collections") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = DefaultSkinDesign.gutter),
                        horizontalArrangement = Arrangement.spacedBy(15.dp)
                    ) {
                        items(data.collections, key = { it.id }) { collection ->
                            HomeTile(
                                title = collection.title,
                                subtitle = "",
                                artworkUrl = collection.tracks.firstOrNull()?.thumbnailUrl.orEmpty(),
                                width = 190.dp,
                                onClick = { actions.openCollection(collection.id) }
                            )
                        }
                    }
                }
            }
            if (data.showArtists) artistRow("default-trending", strings.trendingArtists, trending, actions)
            if (data.charts.isNotEmpty()) {
                item(key = "default-chart-header", contentType = "header") {
                    HomeHeader(data.chartsTitle, onOpen = actions.pickCountry) { actions.playAll(data.charts) }
                }
                item(key = "default-chart", contentType = "songs") {
                    HomeSongColumns(data.charts.take(50), data.currentId, actions)
                }
            }
        }
    }
}

private fun LazyListScope.albumRow(
    key: String,
    title: String?,
    albums: List<AlbumHit>,
    size: Dp,
    spacing: Dp,
    rows: Int,
    actions: AppleMusicHomeActions
) {
    if (albums.isEmpty()) return
    if (title != null) item(key = "$key-header", contentType = "header") { HomeHeader(title) }
    item(key = key, contentType = "albums") {
        LazyRow(
            contentPadding = PaddingValues(horizontal = DefaultSkinDesign.gutter),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            items(albums.chunked(rows)) { column ->
                Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                    column.forEach { album ->
                        HomeTile(album.title, album.artist, album.thumbnailUrl, size, onClick = { actions.openAlbum(album) })
                    }
                }
            }
        }
    }
}

private fun LazyListScope.trackTileRow(key: String, title: String, tracks: List<Track>, actions: AppleMusicHomeActions) {
    if (tracks.isEmpty()) return
    item(key = "$key-header", contentType = "header") { HomeHeader(title) { actions.playAll(tracks) } }
    item(key = key, contentType = "albums") {
        LazyRow(
            contentPadding = PaddingValues(horizontal = DefaultSkinDesign.gutter),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(tracks.chunked(2)) { column ->
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    column.forEach { track ->
                        HomeTile(
                            title = track.title,
                            subtitle = track.artist,
                            artworkUrl = track.thumbnailUrl,
                            width = 150.dp,
                            onClick = { actions.playFrom(tracks, track) },
                            onLongClick = { actions.onTrackActions(track) }
                        )
                    }
                }
            }
        }
    }
}

private fun LazyListScope.artistRow(key: String, title: String, artists: List<HomeArtistItem>, actions: AppleMusicHomeActions) {
    if (artists.isEmpty()) return
    item(key = "$key-header", contentType = "header") { HomeHeader(title) }
    item(key = key, contentType = "artists") {
        LazyRow(
            contentPadding = PaddingValues(horizontal = DefaultSkinDesign.gutter),
            horizontalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            items(artists) { artist ->
                HomeTile(
                    title = artist.name,
                    subtitle = "",
                    artworkUrl = artist.artworkUrl,
                    width = 130.dp,
                    shape = CircleShape,
                    onClick = { artist.hit?.let(actions.openArtist) ?: actions.openArtistByName(artist.name) }
                )
            }
        }
    }
}

private fun LazyListScope.songGrid(
    key: String,
    title: String,
    tracks: List<Track>,
    currentId: String?,
    actions: AppleMusicHomeActions
) {
    if (tracks.isEmpty()) return
    item(key = "$key-header", contentType = "header") { HomeHeader(title) { actions.playAll(tracks) } }
    item(key = key, contentType = "songs") { HomeSongColumns(tracks, currentId, actions) }
}

@Composable
private fun HomeHeader(title: String, onOpen: (() -> Unit)? = null, onPlayAll: (() -> Unit)? = null) {
    val strings = LocalDerbisStrings.current
    DerbisSectionHeader(
        title = title,
        onTitleClick = onOpen,
        modifier = Modifier.padding(horizontal = DefaultSkinDesign.gutter),
        actions = {
            if (onPlayAll != null) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .derbisPressable(onClick = onPlayAll, role = Role.Button, pressedScale = DerbisPressScale.Control),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, strings.playAll, tint = DerbisText, modifier = Modifier.size(24.dp))
                }
            }
        }
    )
}

@Composable
private fun HomePill(label: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .derbisPressable(onClick = onClick, role = Role.Button, pressedScale = DerbisPressScale.Control)
            .padding(vertical = 5.dp)
            .border(1.dp, DerbisText, CircleShape)
            .padding(horizontal = 18.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = DerbisText,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HomeFeatureRow(tracks: List<Track>, actions: AppleMusicHomeActions) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val size = minOf(400.dp, maxWidth - DefaultSkinDesign.gutter * 2)
        LazyRow(
            contentPadding = PaddingValues(horizontal = DefaultSkinDesign.gutter),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            items(tracks, key = { it.id }) { track ->
                HomeTile(
                    title = track.title,
                    subtitle = track.artist,
                    artworkUrl = track.largeThumbnailUrl.ifBlank { track.thumbnailUrl },
                    width = size,
                    onClick = { actions.playFrom(tracks, track) },
                    onLongClick = { actions.onTrackActions(track) }
                )
            }
        }
    }
}

@Composable
private fun HomeTile(
    title: String,
    subtitle: String,
    artworkUrl: String,
    width: Dp,
    onClick: () -> Unit,
    shape: Shape = DefaultSkinDesign.coverShape,
    onLongClick: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .width(width)
            .derbisPressable(
                onClick = onClick,
                role = Role.Button,
                onLongClick = onLongClick,
                pressedScale = DerbisPressScale.Tile
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AsyncImage(
            model = artworkUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(shape).background(DerbisPanel)
        )
        Text(
            text = title,
            color = DerbisText,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp)
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                color = DerbisMuted,
                fontSize = 12.8.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeSongColumns(tracks: List<Track>, currentId: String?, actions: AppleMusicHomeActions) {
    val shape = RoundedCornerShape(DefaultSkinDesign.corner)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DefaultSkinDesign.gutter)
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .padding(vertical = 8.dp)
    ) {
        val columnWidth = minOf(350.dp, maxWidth - 20.dp)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            items(tracks.chunked(5)) { column ->
                Column(modifier = Modifier.width(columnWidth)) {
                    column.forEach { track ->
                        HomeSongRow(track, track.id == currentId, { actions.playFrom(tracks, track) }) { actions.onTrackActions(track) }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeSongRow(track: Track, current: Boolean, onPlay: () -> Unit, onMore: () -> Unit) {
    val strings = LocalDerbisStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .derbisPressable(
                onClick = onPlay,
                role = Role.Button,
                onClickLabel = strings.play,
                onLongClick = onMore,
                pressedScale = DerbisPressScale.Row
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AsyncImage(
            model = track.thumbnailUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(48.dp).clip(DefaultSkinDesign.coverShape).background(DerbisPanel)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = if (current) MaterialTheme.colorScheme.primary else DerbisText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(text = track.artist, color = DerbisMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .derbisPressable(onClick = onMore, role = Role.Button, pressedScale = DerbisPressScale.Control),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.MoreVert, strings.more, tint = DerbisMuted, modifier = Modifier.size(20.dp))
        }
    }
}
