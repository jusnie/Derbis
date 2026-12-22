package com.yasuda.derbis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.theme.TidalDesign

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SymfoniumSkinHomeContent(
    isTidal: Boolean,
    data: AppleMusicHomeData,
    actions: AppleMusicHomeActions,
    onOpenSearch: () -> Unit,
    homeListState: LazyListState,
    homeBottomInset: Dp,
    homeRefreshing: Boolean,
    homePullState: PullToRefreshState,
    onPullRefresh: () -> Unit
) {
    val strings = LocalDerbisStrings.current
    val bgColor = Color(0xFF000000)
    val surfaceColor = if (isTidal) TidalDesign.elevated else Color(0xFF1A1A1E)
    val surfaceHigh = if (isTidal) TidalDesign.surfaceHigh else Color(0xFF24242A)
    val accentColor = if (isTidal) TidalDesign.white else Color(0xFFFA2E47)
    val highlightColor = if (isTidal) TidalDesign.highlight else Color(0xFFFA2E47)
    val textColor = Color(0xFFFFFFFF)
    val mutedColor = Color(0xFFBABDBD)
    val outlineColor = Color(0xFF52545C).copy(alpha = 0.45f)
    val cardRadius = 8.dp

    val quickTracks: List<Track> = (data.personalTracks + data.quickPicks?.tracks.orEmpty()).distinctBy { it.id }

    PullToRefreshBox(
        isRefreshing = homeRefreshing,
        onRefresh = onPullRefresh,
        state = homePullState,
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        LazyColumn(
            state = homeListState,
            contentPadding = PaddingValues(bottom = homeBottomInset + 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            item(key = "symf_home_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(highlightColor)
                            )
                            Text(
                                text = if (isTidal) "TIDAL" else "DERBIS",
                                color = mutedColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp
                            )
                        }
                        Text(
                            text = strings.home,
                            color = textColor,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SymfHeaderIconButton(
                            icon = Icons.Rounded.Search,
                            contentDescription = strings.search,
                            surface = surfaceColor,
                            outline = outlineColor,
                            tint = textColor,
                            onClick = onOpenSearch
                        )
                        SymfHeaderIconButton(
                            icon = Icons.Rounded.Settings,
                            contentDescription = strings.settings,
                            surface = surfaceColor,
                            outline = outlineColor,
                            tint = textColor,
                            onClick = actions.openSettings
                        )
                    }
                }
            }

            item(key = "symf_shortcuts") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (quickTracks.isNotEmpty()) {
                        item {
                            SymfShortcutPill(
                                icon = Icons.Rounded.Shuffle,
                                label = strings.shuffle,
                                surface = surfaceColor,
                                outline = outlineColor,
                                iconTint = accentColor,
                                textColor = textColor,
                                corner = cardRadius,
                                onClick = { actions.playAll(quickTracks.shuffled()) }
                            )
                        }
                    }
                    if (data.charts.isNotEmpty()) {
                        item {
                            SymfShortcutPill(
                                icon = Icons.Rounded.PlayArrow,
                                label = strings.playAll,
                                surface = surfaceColor,
                                outline = outlineColor,
                                iconTint = accentColor,
                                textColor = textColor,
                                corner = cardRadius,
                                onClick = { actions.playAll(data.charts) }
                            )
                        }
                    }
                    if (data.countryLabel.isNotBlank()) {
                        item {
                            SymfShortcutPill(
                                icon = Icons.Rounded.Public,
                                label = data.countryLabel,
                                surface = surfaceColor,
                                outline = outlineColor,
                                iconTint = accentColor,
                                textColor = textColor,
                                corner = cardRadius,
                                onClick = actions.pickCountry
                            )
                        }
                    }
                    item {
                        SymfShortcutPill(
                            icon = Icons.Rounded.Album,
                            label = strings.settings,
                            surface = surfaceColor,
                            outline = outlineColor,
                            iconTint = accentColor,
                            textColor = textColor,
                            corner = cardRadius,
                            onClick = actions.openSettings
                        )
                    }
                }
            }

            if (isTidal && quickTracks.size >= 4) {
                item(key = "tidal_quick_grid") {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val gridItems = quickTracks.take(6)
                        gridItems.chunked(2).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                row.forEach { track ->
                                    val isCurrent = track.id == data.currentId
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(54.dp)
                                            .clip(RoundedCornerShape(cardRadius))
                                            .background(if (isCurrent) surfaceHigh else surfaceColor)
                                            .border(0.8.dp, if (isCurrent) accentColor.copy(alpha = 0.55f) else outlineColor, RoundedCornerShape(cardRadius))
                                            .clickable(role = Role.Button) { actions.playFrom(quickTracks, track) },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AsyncImage(
                                            model = track.thumbnailUrl,
                                            contentDescription = track.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(RoundedCornerShape(topStart = cardRadius, bottomStart = cardRadius))
                                        )
                                        Text(
                                            text = track.title,
                                            color = if (isCurrent) accentColor else textColor,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        )
                                    }
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            if (data.showAlbums && data.albums.isNotEmpty()) {
                item(key = "symf_albums") {
                    SymfSectionHeader(
                        title = "Albums",
                        textColor = textColor,
                        accentColor = accentColor
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(data.albums.take(12), key = { it.browseId.ifBlank { "${it.title}_${it.artist}" } }) { album ->
                            Column(
                                modifier = Modifier
                                    .width(142.dp)
                                    .clickable(role = Role.Button) { actions.openAlbum(album) },
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AsyncImage(
                                    model = album.thumbnailUrl,
                                    contentDescription = album.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(cardRadius))
                                        .background(surfaceColor)
                                )
                                Text(
                                    text = album.title,
                                    color = textColor,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = album.artist,
                                    color = mutedColor,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (quickTracks.isNotEmpty()) {
                item(key = "symf_quick_picks") {
                    SymfSectionHeader(
                        title = strings.quickPicks,
                        textColor = textColor,
                        accentColor = accentColor
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(quickTracks.take(16).chunked(3)) { columnTracks ->
                            Column(
                                modifier = Modifier.width(280.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                columnTracks.forEach { track ->
                                    SymfTrackRow(
                                        track = track,
                                        isCurrent = track.id == data.currentId,
                                        surface = surfaceColor,
                                        surfaceHigh = surfaceHigh,
                                        accent = accentColor,
                                        textColor = textColor,
                                        mutedColor = mutedColor,
                                        corner = cardRadius,
                                        onClick = { actions.playFrom(quickTracks, track) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (data.showArtists && data.artists.isNotEmpty()) {
                item(key = "symf_artists") {
                    SymfSectionHeader(
                        title = strings.artists,
                        textColor = textColor,
                        accentColor = accentColor
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(data.artists.take(12), key = { it.browseId.ifBlank { it.name } }) { artist ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .width(88.dp)
                                    .clickable(role = Role.Button) { actions.openArtist(artist) }
                            ) {
                                AsyncImage(
                                    model = artist.thumbnailUrl,
                                    contentDescription = artist.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(82.dp)
                                        .clip(CircleShape)
                                        .background(surfaceColor)
                                )
                                Text(
                                    text = artist.name,
                                    color = textColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (data.charts.isNotEmpty()) {
                item(key = "symf_charts") {
                    SymfSectionHeader(
                        title = data.chartsTitle.ifBlank { "Charts" },
                        textColor = textColor,
                        accentColor = accentColor
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(data.charts.take(15), key = { "chart_${it.id}" }) { track ->
                            val isCurrent = track.id == data.currentId
                            Column(
                                modifier = Modifier
                                    .width(136.dp)
                                    .clickable(role = Role.Button) { actions.playFrom(data.charts, track) },
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AsyncImage(
                                    model = track.thumbnailUrl,
                                    contentDescription = track.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(cardRadius))
                                        .background(surfaceColor)
                                )
                                Text(
                                    text = track.title,
                                    color = if (isCurrent) accentColor else textColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    color = mutedColor,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            data.collections.take(4).forEach { collection ->
                if (collection.tracks.isNotEmpty()) {
                    item(key = "symf_col_${collection.id}") {
                        SymfSectionHeader(
                            title = collection.title,
                            textColor = textColor,
                            accentColor = accentColor
                        )
                        Spacer(Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(collection.tracks.take(12), key = { "${collection.id}_${it.id}" }) { track ->
                                Column(
                                    modifier = Modifier
                                        .width(136.dp)
                                        .clickable(role = Role.Button) { actions.playFrom(collection.tracks, track) },
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AsyncImage(
                                        model = track.thumbnailUrl,
                                        contentDescription = track.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(cardRadius))
                                            .background(surfaceColor)
                                    )
                                    Text(
                                        text = track.title,
                                        color = if (track.id == data.currentId) accentColor else textColor,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = track.artist,
                                        color = mutedColor,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SymfHeaderIconButton(
    icon: ImageVector,
    contentDescription: String,
    surface: Color,
    outline: Color,
    tint: Color,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(surface)
            .border(0.8.dp, outline, CircleShape)
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SymfShortcutPill(
    icon: ImageVector,
    label: String,
    surface: Color,
    outline: Color,
    iconTint: Color,
    textColor: Color,
    corner: Dp,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(corner))
            .background(surface)
            .border(0.8.dp, outline, RoundedCornerShape(corner))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
        Text(
            text = label,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SymfSectionHeader(
    title: String,
    textColor: Color,
    accentColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accentColor)
        )
        Text(
            text = title,
            color = textColor,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SymfTrackRow(
    track: Track,
    isCurrent: Boolean,
    surface: Color,
    surfaceHigh: Color,
    accent: Color,
    textColor: Color,
    mutedColor: Color,
    corner: Dp,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(corner))
            .background(if (isCurrent) surfaceHigh else surface.copy(alpha = 0.65f))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AsyncImage(
            model = track.thumbnailUrl,
            contentDescription = track.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(corner))
                .background(surface)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = track.title,
                color = if (isCurrent) accent else textColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                color = mutedColor,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
