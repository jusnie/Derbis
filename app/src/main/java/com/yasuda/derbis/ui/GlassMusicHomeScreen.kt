/*
 * The Liquid Glass "Music Home" from the glass-skin mock, fed by real Derbis state.
 *
 * Layout, top to bottom: logo + gear, two-line greeting, goo filter chips (All / Music /
 * Podcasts / Derbis Jam), a jump-back-in grid, a Made-for-you album rail, New releases for you,
 * a Recently played list and a Your artists circle row — every section backed by live data and
 * hidden when it has none. There is intentionally no "Trending community playlists" rail: Derbis
 * has no community-playlist source to feed it, and the real_data scope forbids shipping the
 * mock's invented catalog. The Derbis Jam chip swaps the page for a live or idle Jam card; the
 * heavy lifting stays in the app's existing DerbisJamOverlay.
 *
 * The backdrop itself is painted by DerbisHomeAtmosphere (root) via GlassBackgroundEngine;
 * this screen draws only translucent chrome above it.
 */
package com.yasuda.derbis.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.layout.positionInParent
import kotlin.math.roundToInt
import com.yasuda.derbis.ui.theme.LiquidGlassAnton
import com.yasuda.derbis.ui.theme.LiquidGlassGooEase
import com.yasuda.derbis.ui.theme.LiquidGlassGooTrail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.yasuda.derbis.ui.components.derbisPressable
import com.yasuda.derbis.ui.theme.DerbisMotion
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material3.Icon
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.aspectRatio
import com.yasuda.derbis.ui.theme.liquidGlassSurface
import com.yasuda.derbis.ui.theme.liquidGlassStx
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.yasuda.derbis.data.buildPersonalizedHomeAlbumShelf
import com.yasuda.derbis.domain.AlbumHit
import com.yasuda.derbis.domain.ArtistHit

import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.viewmodel.HomeRenderSnapshot
import com.yasuda.derbis.viewmodel.HomeViewModel
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import com.yasuda.derbis.ui.theme.obsidianFeatheredBottom
import com.yasuda.derbis.ui.theme.obsidianGlassOrb
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private val GlassInk = Color(0xFFF5F5F7)
private val GlassDim = Color(0xFFA1A1AA)
// Artwork loading placeholder only — every visible glass surface uses the
// shared LiquidGlassReference recipe (film + 1px rim + dispersion).
private val GlassArtworkPlaceholder = Color.White.copy(alpha = 0.09f)
private val GlassPillRadius = 999.dp

private enum class GlassHomeFilter { All, Music, Podcasts, Jam }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun GlassMusicHomeScreen(
    viewModel: HomeViewModel,
    renderSnapshot: HomeRenderSnapshot,
    homeListState: LazyListState,
    onPullRefresh: () -> Unit,
    onTrackActions: (Track) -> Unit = {}
) {
    val state = renderSnapshot.state
    val derived = renderSnapshot.derived
    val strings = LocalDerbisStrings.current
    val clipboard = LocalClipboardManager.current
    val homeRefreshing by viewModel.homeRefreshing.collectAsStateWithLifecycle()
    val homePullState = rememberPullToRefreshState()
    val hour by rememberCurrentGreetingHour()

    var filter by rememberSaveable { mutableStateOf(GlassHomeFilter.All) }

    val greetingLines = remember(state.userName, strings, hour) {
        strings.formatGreeting(state.userName, hour)
            .split(", ", limit = 2)
            .map { it.uppercase() }
    }

    val recent = remember(state.recentListens) { state.recentListens.distinctBy { it.id } }
    val quickPickPool = remember(derived.quickPicks, state.charts, state.personalOrbitTracks, state.tracks) {
        (derived.quickPicks?.tracks.orEmpty() + state.personalOrbitTracks + state.charts + state.tracks)
            .distinctBy { it.id }
    }
    val jumpTracks = remember(recent, quickPickPool) {
        (recent + quickPickPool).distinctBy { it.id }.take(6)
    }
    val jumpIsRecent = recent.isNotEmpty()
    val newReleaseTracks = remember(derived.newReleases, state.homeSections) {
        val primary = derived.newReleases?.tracks.orEmpty()
        if (primary.isNotEmpty()) primary else state.homeSections.firstOrNull()?.tracks.orEmpty().take(12)
    }
    val homeAlbums = remember(
        state.homeAlbums,
        state.personalOrbitTracks,
        state.recentListens,
        state.favorites,
        derived.quickPicks?.tracks,
        newReleaseTracks,
        state.homeSections,
        state.charts,
        state.tracks,
        state.languageCode
    ) {
        buildPersonalizedHomeAlbumShelf(
            primaryAlbums = state.homeAlbums,
            personalTracks = state.personalOrbitTracks,
            recentTracks = state.recentListens,
            favoriteTracks = state.favorites,
            quickPickTracks = derived.quickPicks?.tracks.orEmpty(),
            localizedReleaseTracks = newReleaseTracks,
            localizedSections = state.homeSections,
            chartTracks = state.charts,
            fallbackTracks = state.tracks
        ).take(20)
    }
    val artists: List<ArtistHit> = remember(state.homeArtists, state.followedArtists) {
        val followedHits = state.followedArtists.map { followed ->
            ArtistHit(
                name = followed.name,
                subscribers = "",
                thumbnailUrl = followed.thumbnailUrl,
                accentStart = 0,
                accentEnd = 0,
                browseId = followed.browseId
            )
        }
        (followedHits + state.homeArtists)
            .distinctBy { it.browseId.ifBlank { it.name } }
            .take(14)
    }
    val recentRows = remember(recent, quickPickPool) {
        if (recent.isNotEmpty()) {
            recent.take(6)
        } else {
            quickPickPool.drop(6).ifEmpty { quickPickPool }.take(8)
        }
    }
    val navigationBarInset = WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding()
    val bottomInset = (if (state.currentTrack != null) 158.dp else 92.dp) + navigationBarInset
    val topInset = derbisSafeTopInset() + 8.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    0.00f to Color(0xFF0A0B10).copy(alpha = 0.72f),
                    0.35f to Color(0xFF06070B).copy(alpha = 0.56f),
                    1.00f to Color(0xFF030407).copy(alpha = 0.82f)
                )
            )
    ) {
        LazyColumn(
            state = homeListState,
            modifier = Modifier
                .fillMaxSize()
                .pullToRefresh(isRefreshing = homeRefreshing, state = homePullState, onRefresh = onPullRefresh),
            contentPadding = PaddingValues(top = topInset, bottom = bottomInset),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item(key = "glass-header", contentType = "glass-header") {
                GlassHomeHeader(
                    greetingLines = greetingLines,
                    subtitle = strings.continueListening,
                    onSearch = viewModel::openSearch,
                    onSettings = viewModel::openSettings
                )
            }
            item(key = "glass-chips", contentType = "glass-chips") {
                GlassHomeChips(
                    filter = filter,
                    onSelect = { filter = it }
                )
            }

            when (filter) {
                GlassHomeFilter.Jam -> {
                    item(key = "glass-jam", contentType = "glass-jam") {
                        GlassJamPreview(
                            jam = state.jam,
                            onOpenJam = viewModel::openJam,
                            onCopyCode = { code ->
                                clipboard.setText(AnnotatedString("Join my Derbis Jam: $code"))
                            }
                        )
                    }
                }
                GlassHomeFilter.Podcasts -> {
                    item(key = "glass-podcasts", contentType = "glass-podcasts") {
                        GlassEmptyNote(strings.glassHomePodcastsEmpty)
                    }
                }
                GlassHomeFilter.All, GlassHomeFilter.Music -> {
                    if (jumpTracks.isNotEmpty()) {
                        item(key = "glass-jump-title", contentType = "glass-section-title") {
                            GlassSectionHeader(if (jumpIsRecent) strings.continueListening else "Quick picks")
                        }
                        item(key = "glass-jump-grid", contentType = "glass-jump-grid") {
                            GlassQuickPickGrid(
                                tracks = jumpTracks,
                                currentTrackId = state.currentTrack?.id,
                                onPlay = { track -> viewModel.playFrom(jumpTracks, track) },
                                onTrackActions = onTrackActions
                            )
                        }
                    }
                    if (homeAlbums.isNotEmpty()) {
                        item(key = "glass-made-title", contentType = "glass-section-title") {
                            GlassSectionHeader(strings.albumsForYou)
                        }
                        item(key = "glass-made-rail", contentType = "glass-made-rail") {
                            GlassAlbumRail(
                                albums = homeAlbums,
                                onOpen = { album -> viewModel.openAlbum(album) }
                            )
                        }
                    }
                    if (newReleaseTracks.isNotEmpty()) {
                        item(key = "glass-new-title", contentType = "glass-section-title") {
                            GlassSectionHeader(strings.newReleases)
                        }
                        item(key = "glass-new-rail", contentType = "glass-new-rail") {
                            GlassReleaseRail(
                                tracks = newReleaseTracks,
                                onPlay = { track -> viewModel.playFrom(newReleaseTracks, track) },
                                onTrackActions = onTrackActions
                            )
                        }
                    }
                    if (recentRows.isNotEmpty()) {
                        item(key = "glass-recent-title", contentType = "glass-section-title") {
                            GlassSectionHeader(if (jumpIsRecent) strings.listeningHistory else "Trending now")
                        }
                        item(key = "glass-recent-list", contentType = "glass-recent-list") {
                            GlassRecentList(
                                tracks = recentRows,
                                currentTrackId = state.currentTrack?.id,
                                onPlay = { track -> viewModel.playFrom(recentRows, track) },
                                onTrackActions = onTrackActions
                            )
                        }
                    }
                    if (artists.isNotEmpty()) {
                        item(key = "glass-artists-title", contentType = "glass-section-title") {
                            GlassSectionHeader(strings.topArtistsTitle)
                        }
                        item(key = "glass-artists-rail", contentType = "glass-artists-rail") {
                            GlassArtistCircleRow(
                                artists = artists,
                                onOpen = { hit -> viewModel.openArtistFromHit(hit) }
                            )
                        }
                    }
                    if (jumpTracks.isEmpty() && homeAlbums.isEmpty() && newReleaseTracks.isEmpty() && recentRows.isEmpty() && artists.isEmpty()) {
                        item(key = "glass-empty", contentType = "glass-empty") {
                            GlassEmptyNote(strings.glassHomeEmpty)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassHomeHeader(
    greetingLines: List<String>,
    subtitle: String,
    onSearch: () -> Unit,
    onSettings: () -> Unit
) {
    val collabProfile by com.yasuda.derbis.feature.collab.CollaborativePlaylistStore.profile.collectAsStateWithLifecycle()
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clickable(onClick = onSearch),
                contentAlignment = Alignment.CenterStart
            ) {
                DerbisPrismaticLogo(size = 36.dp)
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .obsidianGlassOrb(8.dp)
                    .semantics { contentDescription = "Search" }
                    .derbisPressable(onClick = onSearch, pressedScale = 0.94f, pressSpec = DerbisMotion.mockPress400, role = androidx.compose.ui.semantics.Role.Button),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = GlassInk, modifier = Modifier.size(21.dp))
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .obsidianGlassOrb(8.dp)
                    .semantics { contentDescription = "Settings" }
                    .derbisPressable(onClick = onSettings, pressedScale = 0.94f, pressSpec = DerbisMotion.mockPress400, role = androidx.compose.ui.semantics.Role.Button),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = null, tint = GlassInk, modifier = Modifier.size(21.dp))
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .border(1.2.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                    .derbisPressable(onClick = onSettings, pressedScale = 0.94f, pressSpec = DerbisMotion.mockPress400, role = androidx.compose.ui.semantics.Role.Button),
                contentAlignment = Alignment.Center
            ) {
                AnimatedDerbisUserIcon(
                    icon = collabProfile.avatarIcon,
                    size = 40.dp,
                    active = false
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        greetingLines.forEach { line ->
            androidx.compose.material3.Text(
                text = line,
                color = GlassInk,
                // music-home.html `.top h1`: var(--f-d) Anton 44px / .95 line-height / .01em
                fontSize = 44.sp,
                fontWeight = FontWeight.Normal,
                fontFamily = LiquidGlassAnton,
                letterSpacing = 0.44.sp,
                lineHeight = 42.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(6.dp))
        androidx.compose.material3.Text(
            text = subtitle,
            color = GlassDim,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun GlassHomeChips(
    filter: GlassHomeFilter,
    onSelect: (GlassHomeFilter) -> Unit
) {
    // music-home.html `.chiprow`: content-width chips over a white pill indicator that
    // slides (400ms cubic-bezier(.3,1.25,.4,1)) and trails (750ms cubic-bezier(.25,1,.35,1)).
    // The mock's SVG metaball filter was tried and removed — its blur+alpha-threshold
    // blew out on-device into a screen-edge blob; the idle end state is identical.
    val options = listOf(
        GlassHomeFilter.All to "All",
        GlassHomeFilter.Music to "Music",
        GlassHomeFilter.Podcasts to "Podcasts",
        GlassHomeFilter.Jam to "Derbis Jam"
    )
    val widths = remember { mutableStateMapOf<GlassHomeFilter, Int>() }
    val offsets = remember { mutableStateMapOf<GlassHomeFilter, Int>() }
    val animated = LocalAnimationsEnabled.current
    val specMain = if (animated) tween<Float>(durationMillis = 400, easing = LiquidGlassGooEase) else androidx.compose.animation.core.snap()
    val specTrail = if (animated) tween<Float>(durationMillis = 750, easing = LiquidGlassGooTrail) else androidx.compose.animation.core.snap()
    val mainX by animateFloatAsState((offsets[filter] ?: 0).toFloat(), specMain, label = "glass-chip-goo-x")
    val mainW by animateFloatAsState((widths[filter] ?: 0).toFloat(), specMain, label = "glass-chip-goo-w")
    val trailX by animateFloatAsState((offsets[filter] ?: 0).toFloat(), specTrail, label = "glass-chip-goo-trail-x")
    val trailW by animateFloatAsState((widths[filter] ?: 0).toFloat(), specTrail, label = "glass-chip-goo-trail-w")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Box(Modifier.wrapContentWidth()) {
            // Two crisp sliding pills instead of the reference's SVG metaball filter: the
            // blur+alpha-threshold RenderEffect blew out on-device (screen-edge white blob).
            // The mock's idle end state — black text on one solid white pill — is identical.
            androidx.compose.foundation.Canvas(
                Modifier
                    .matchParentSize()
            ) {
                val radius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f)
                if (mainW > 0f) {
                    drawRoundRect(Color.White, androidx.compose.ui.geometry.Offset(trailX, 0f), androidx.compose.ui.geometry.Size(trailW, size.height), radius)
                    drawRoundRect(Color.White, androidx.compose.ui.geometry.Offset(mainX, 0f), androidx.compose.ui.geometry.Size(mainW, size.height), radius)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { (option, label) ->
                    val selected = option == filter
                    val textColor = if (selected) Color.Black else GlassInk
                    Row(
                        modifier = Modifier
                            .height(34.dp)
                            .onGloballyPositioned { coordinates ->
                                widths[option] = coordinates.size.width
                                offsets[option] = coordinates.positionInParent().x.roundToInt()
                            }
                            .then(
                                if (selected) {
                                    Modifier.clip(RoundedCornerShape(GlassPillRadius))
                                } else {
                                    Modifier.liquidGlassStx(RoundedCornerShape(GlassPillRadius))
                                }
                            )
                            .clickable { onSelect(option) }
                            .padding(horizontal = 15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (option == GlassHomeFilter.Jam) {
                            com.yasuda.derbis.ui.liquidglass.LgJamIcon(textColor, 15.dp)
                            Spacer(Modifier.width(6.dp))
                        }
                        androidx.compose.material3.Text(
                            text = label,
                            color = textColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassSectionHeader(title: String) {
    androidx.compose.material3.Text(
        text = title,
        color = GlassInk,
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun GlassArtwork(
    url: String,
    contentDescription: String?,
    modifier: Modifier,
    corner: androidx.compose.ui.unit.Dp = 11.dp
) {
    val context = LocalContext.current
    val request = remember(url) {
        ImageRequest.Builder(context).data(url.takeIf { it.isNotBlank() }).crossfade(true).build()
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(GlassArtworkPlaceholder)
    ) {
        if (url.isNotBlank()) {
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GlassQuickPickGrid(
    tracks: List<Track>,
    currentTrackId: String?,
    onPlay: (Track) -> Unit,
    onTrackActions: (Track) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        tracks.chunked(2).forEach { rowTracks ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowTracks.forEach { track ->
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .liquidGlassSurface(RoundedCornerShape(16.dp), 6.dp, 0.22f)
                            .derbisPressable(onClick = { onPlay(track) }, onLongClick = { onTrackActions(track) }, pressedScale = 0.95f, role = androidx.compose.ui.semantics.Role.Button, pressSpec = DerbisMotion.mockPress300)
                            .padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassArtwork(
                            url = track.thumbnailUrl,
                            contentDescription = track.title,
                            modifier = Modifier.size(44.dp),
                            corner = 11.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        androidx.compose.material3.Text(
                            text = track.title,
                            color = if (track.id == currentTrackId) GlassInk else GlassInk.copy(alpha = 0.92f),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 15.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }
                }
                if (rowTracks.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun GlassAlbumRail(
    albums: List<AlbumHit>,
    onOpen: (AlbumHit) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        albums.forEach { album ->
            Column(
                modifier = Modifier
                    .width(152.dp)
                    .liquidGlassSurface(RoundedCornerShape(20.dp), 6.dp, 0.22f)
                    .derbisPressable(onClick = { onOpen(album) }, pressedScale = 0.95f, role = androidx.compose.ui.semantics.Role.Button, pressSpec = DerbisMotion.mockPress300)
                    .padding(start = 8.dp, top = 8.dp, end = 8.dp, bottom = 12.dp)
            ) {
                GlassArtwork(
                    url = album.thumbnailUrl,
                    contentDescription = album.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .obsidianFeatheredBottom(fadeStart = 0.72f),
                    corner = 14.dp
                )
                Spacer(Modifier.height(10.dp))
                androidx.compose.material3.Text(
                    text = album.title,
                    color = GlassInk,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                androidx.compose.material3.Text(
                    text = listOfNotNull(album.artist.takeIf { it.isNotBlank() }, album.year.takeIf { it.isNotBlank() }).joinToString(" · "),
                    color = GlassDim,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GlassReleaseRail(
    tracks: List<Track>,
    onPlay: (Track) -> Unit,
    onTrackActions: (Track) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        tracks.forEach { track ->
            Column(
                modifier = Modifier
                    .width(152.dp)
                    .liquidGlassSurface(RoundedCornerShape(20.dp), 6.dp, 0.22f)
                    .derbisPressable(onClick = { onPlay(track) }, onLongClick = { onTrackActions(track) }, pressedScale = 0.95f, role = androidx.compose.ui.semantics.Role.Button, pressSpec = DerbisMotion.mockPress300)
                    .padding(start = 8.dp, top = 8.dp, end = 8.dp, bottom = 12.dp)
            ) {
                Box {
                    GlassArtwork(
                        url = track.thumbnailUrl,
                        contentDescription = track.title,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                        corner = 14.dp
                    )
                    TextGlassBadge(text = "New", modifier = Modifier.padding(8.dp).align(Alignment.TopStart))
                }
                Spacer(Modifier.height(10.dp))
                androidx.compose.material3.Text(
                    text = track.title,
                    color = GlassInk,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                androidx.compose.material3.Text(
                    text = listOfNotNull(track.artist.takeIf { it.isNotBlank() }, track.year.takeIf { it.isNotBlank() }).joinToString(" · "),
                    color = GlassDim,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TextGlassBadge(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(GlassPillRadius))
            .background(Color.White.copy(alpha = 0.92f))
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        androidx.compose.material3.Text(
            text = text,
            color = Color.Black,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GlassRecentList(
    tracks: List<Track>,
    currentTrackId: String?,
    onPlay: (Track) -> Unit,
    onTrackActions: (Track) -> Unit
) {
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .liquidGlassSurface(RoundedCornerShape(22.dp), 6.dp, 0.22f)
            .padding(6.dp)
    ) {
        tracks.forEach { track ->
            val current = track.id == currentTrackId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .derbisPressable(onClick = { onPlay(track) }, onLongClick = { onTrackActions(track) }, pressedScale = 0.95f, role = androidx.compose.ui.semantics.Role.Button, pressSpec = DerbisMotion.mockPress300)
                    .padding(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassArtwork(
                    url = track.thumbnailUrl,
                    contentDescription = track.title,
                    modifier = Modifier.size(44.dp),
                    corner = 8.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    androidx.compose.material3.Text(
                        text = track.title,
                        color = if (current) GlassInk else GlassInk.copy(alpha = 0.95f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    androidx.compose.material3.Text(
                        text = track.artist,
                        color = GlassDim,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                // Provider's explicit flag only — the mock's fake flag is not reproduced.
                if (track.explicit) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(GlassInk.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Text(
                            text = "E",
                            color = GlassInk,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }
                androidx.compose.material3.Text(
                    text = formatGlassTrackTime(track.durationMs),
                    color = GlassDim,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun GlassArtistCircleRow(
    artists: List<ArtistHit>,
    onOpen: (ArtistHit) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        artists.forEach { artist ->
            GlassArtistCircleButton(artist = artist, onOpen = onOpen)
        }
    }
}

/** music-home.html `.ar:active canvas` — the press scales the 76px circle, never the label. */
@Composable
private fun GlassArtistCircleButton(
    artist: ArtistHit,
    onOpen: (ArtistHit) -> Unit
) {
    val artistInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val artistPressed by artistInteraction.collectIsPressedAsState()
    val artistScale by animateFloatAsState(
        targetValue = if (artistPressed) 0.94f else 1f,
        animationSpec = DerbisMotion.mockPress300,
        label = "artist-press"
    )
    Column(
        modifier = Modifier
            .width(76.dp)
            .clickable(
                interactionSource = artistInteraction,
                indication = null,
                role = androidx.compose.ui.semantics.Role.Button
            ) { onOpen(artist) },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GlassArtwork(
            url = artist.thumbnailUrl,
            contentDescription = artist.name,
            modifier = Modifier
                .size(76.dp)
                .graphicsLayer { scaleX = artistScale; scaleY = artistScale }
                .border(2.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(999.dp)),
            corner = 999.dp
        )
        Spacer(Modifier.height(7.dp))
        androidx.compose.material3.Text(
            text = artist.name,
            color = GlassInk,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GlassJamPreview(
    jam: com.yasuda.derbis.feature.jam.JamUiState,
    onOpenJam: () -> Unit,
    onCopyCode: (String) -> Unit
) {
    val strings = LocalDerbisStrings.current
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        val active = jam.isActive
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSurface(RoundedCornerShape(24.dp), 10.dp, 0.25f)
                .padding(18.dp)
        ) {
            if (!active) {
                androidx.compose.material3.Text(
                    text = strings.jamListenTogether,
                    color = GlassInk,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                androidx.compose.material3.Text(
                    text = strings.jamListenTogetherSubtitle,
                    color = GlassDim,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp
                )
                Spacer(Modifier.height(16.dp))
                GlassPrimaryButton(text = strings.jamStartListenTogether, onClick = onOpenJam)
                Spacer(Modifier.height(10.dp))
                androidx.compose.material3.Text(
                    text = strings.jamLocalNetworkOnly,
                    color = GlassDim,
                    fontSize = 11.5.sp
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color(0xFFFF4D6D)))
                    Spacer(Modifier.width(6.dp))
                    androidx.compose.material3.Text(
                        text = "LIVE",
                        color = Color(0xFFFF4D6D),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(10.dp))
                    androidx.compose.material3.Text(
                        text = strings.glassJamListeningCount(jam.session?.participants?.size ?: 1),
                        color = GlassDim,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.height(10.dp))
                androidx.compose.material3.Text(
                    text = jam.code.ifBlank { "—" },
                    color = GlassInk,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 4.sp
                )
                Spacer(Modifier.height(4.dp))
                androidx.compose.material3.Text(
                    text = if (jam.isHost) strings.glassJamHostingNote else strings.glassJamJoinedNote,
                    color = GlassDim,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassPrimaryButton(text = strings.glassJamOpenJam, onClick = onOpenJam, modifier = Modifier.weight(1f))
                    GlassSecondaryButton(text = strings.glassJamCopyCode, onClick = {
                        if (jam.code.isNotBlank()) onCopyCode(jam.code)
                    })
                }
            }
        }
    }
}

@Composable
private fun GlassPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.Text(
            text = text,
            color = Color.Black,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun GlassSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .liquidGlassSurface(RoundedCornerShape(16.dp), 6.dp, 0.22f)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.Text(
            text = text,
            color = GlassInk,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun GlassEmptyNote(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .liquidGlassSurface(RoundedCornerShape(22.dp), 6.dp, 0.22f)
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.Text(
            text = text,
            color = GlassDim,
            fontSize = 14.sp,
            lineHeight = 21.sp
        )
    }
}


private fun formatGlassTrackTime(durationMs: Long): String {
    if (durationMs <= 0L) return ""
    val totalSeconds = durationMs / 1000
    val minutes = totalSeconds / 60
    val seconds = (totalSeconds % 60).toInt()
    return "$minutes:" + if (seconds < 10) "0$seconds" else "$seconds"
}

