package com.yasuda.derbis.ui.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.yasuda.derbis.domain.Playlist
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.ui.components.DerbisArtistAvatar
import com.yasuda.derbis.ui.components.DerbisRowText
import com.yasuda.derbis.ui.components.DerbisWavyProgress
import com.yasuda.derbis.ui.components.derbisArtistAccent
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.i18n.formatLibraryDuration
import com.yasuda.derbis.ui.theme.DerbisCardDesign
import com.yasuda.derbis.ui.theme.DerbisCyan
import com.yasuda.derbis.ui.theme.DerbisIsDefaultSkin
import com.yasuda.derbis.ui.theme.DerbisMuted
import com.yasuda.derbis.ui.theme.DerbisPanelSoft
import com.yasuda.derbis.ui.theme.DerbisPink
import com.yasuda.derbis.ui.theme.DerbisText
import com.yasuda.derbis.ui.theme.DerbisType
import com.yasuda.derbis.ui.components.DerbisPressScale
import com.yasuda.derbis.ui.components.derbisPressable
import com.yasuda.derbis.ui.player.LgExplicitBadge
import com.yasuda.derbis.ui.theme.LiquidGlassDim
import com.yasuda.derbis.ui.theme.LiquidGlassInk
import com.yasuda.derbis.ui.theme.LiquidGlassInter
import com.yasuda.derbis.ui.theme.LiquidGlassOnAccent
import com.yasuda.derbis.ui.theme.LiquidGlassOnAccentFill
import com.yasuda.derbis.ui.theme.liquidGlassSurface

internal val LibraryRowShape = DerbisCardDesign.EditorialShape
internal val LibraryArtworkShape = DerbisCardDesign.ThumbShape
internal val LibraryCardShape = DerbisCardDesign.SurfaceShape

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LibraryTrackRow(
    track: Track,
    selected: Boolean,
    selectionActive: Boolean,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    isDownloaded: Boolean,
    downloadProgress: Int?,
    metadata: String? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    onFavorite: () -> Unit,
    onDownload: () -> Unit,
    onQueue: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    onEditTags: (() -> Unit)? = null,
    onKeepOffline: (() -> Unit)? = null,
    onDeleteDownload: (() -> Unit)? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    onChangeMatch: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalDerbisStrings.current
    var menuExpanded by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(LibraryRowShape)
            .background(if (selected) DerbisCyan.copy(alpha = 0.14f) else Color.Transparent)
            .semantics { this.selected = selected }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(start = DerbisCardDesign.RowHorizontalPadding, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(contentAlignment = Alignment.Center) {
            LibraryArtwork(
                url = track.largeThumbnailUrl.ifBlank { track.thumbnailUrl },
                title = track.title,
                modifier = Modifier.size(DerbisCardDesign.RowThumb),
                shape = LibraryArtworkShape,
                selected = selected
            )
            if (isPlaying) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(LibraryArtworkShape)
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.GraphicEq,
                        contentDescription = strings.playing,
                        tint = DerbisCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Spacer(Modifier.width(DerbisCardDesign.RowTextGap))
        Column(modifier = Modifier.weight(1f)) {
            DerbisRowText(
                title = track.title,
                subtitle = libraryTrackSubtitle(track, metadata),
                titleColor = if (isCurrent) DerbisCyan else DerbisText,
                downloaded = isDownloaded,
                favorite = isFavorite,
                downloadedLabel = strings.downloaded,
                favoriteLabel = strings.favoritesPlain
            )
            if (downloadProgress != null) {
                DerbisWavyProgress(
                    progress = downloadProgress.coerceIn(0, 100) / 100f,
                    color = DerbisCyan,
                    trackColor = DerbisPanelSoft,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                )
            }
        }
        if (selectionActive) {
            Icon(
                if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) DerbisCyan else DerbisMuted.copy(alpha = 0.35f),
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        } else {
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        Icons.Rounded.MoreVert,
                        contentDescription = strings.songOptions,
                        tint = DerbisMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(strings.play) },
                        leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isFavorite) strings.removeFromFavorites else strings.addToFavorites) },
                        leadingIcon = {
                            Icon(
                                if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                tint = if (isFavorite) DerbisPink else LocalContentColor.current
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onFavorite()
                        }
                    )
                    if (onQueue != null) {
                        DropdownMenuItem(
                            text = { Text(strings.addToQueue) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onQueue()
                            }
                        )
                    }
                    if (onAddToPlaylist != null) {
                        DropdownMenuItem(
                            text = { Text(strings.addToPlaylist) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onAddToPlaylist()
                            }
                        )
                    }
                    if (onEditTags != null) {
                        DropdownMenuItem(
                            text = { Text(strings.localEditTags) },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEditTags()
                            }
                        )
                    }
                    if (onKeepOffline != null) {
                        DropdownMenuItem(
                            text = { Text(strings.saveOffline) },
                            leadingIcon = { Icon(Icons.Rounded.DownloadDone, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onKeepOffline()
                            }
                        )
                    }
                    if (onDeleteDownload != null) {
                        DropdownMenuItem(
                            text = { Text(strings.deleteDownload, color = DerbisPink) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Delete, contentDescription = null, tint = DerbisPink)
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteDownload()
                            }
                        )
                    } else if (!isDownloaded && downloadProgress == null) {
                        DropdownMenuItem(
                            text = { Text(strings.download) },
                            leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onDownload()
                            }
                        )
                    }
                    if (onChangeMatch != null) {
                        DropdownMenuItem(
                            text = { Text(com.yasuda.derbis.ui.i18n.playlistImportHubCopy(strings.code)["changeMatch"], color = DerbisText) },
                            leadingIcon = {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = DerbisCyan)
                            },
                            onClick = {
                                menuExpanded = false
                                onChangeMatch()
                            }
                        )
                    }
                    if (onRemoveFromPlaylist != null) {
                        DropdownMenuItem(
                            text = { Text(strings.removeFromPlaylist, color = DerbisPink) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Delete, contentDescription = null, tint = DerbisPink)
                            },
                            onClick = {
                                menuExpanded = false
                                onRemoveFromPlaylist()
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun libraryTrackSubtitle(track: Track, metadata: String?): String {
    val identity = listOf(track.artist, track.album).filter(String::isNotBlank).joinToString(" · ")
    val extra = metadata?.trim().orEmpty()
    return listOf(identity, extra).filter(String::isNotBlank).joinToString(" · ")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LibraryPlaylistRow(
    playlist: Playlist,
    selected: Boolean,
    selectionActive: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onPlay: () -> Unit
) {
    val strings = LocalDerbisStrings.current
    Surface(
        color = if (selected) DerbisCyan.copy(alpha = 0.14f) else Color.Transparent,
        shape = LibraryRowShape,
        border = if (selected) BorderStroke(1.dp, DerbisCyan.copy(alpha = 0.55f)) else null,
        modifier = Modifier
            .fillMaxWidth()
            .clip(LibraryRowShape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            LibraryArtwork(playlist.coverUrl, playlist.name, Modifier.size(64.dp), LibraryArtworkShape, selected)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    playlist.name,
                    color = DerbisText,
                    style = DerbisType.contentTitle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${strings.formatTrackCount(playlist.size)} · ${strings.formatLibraryDuration(playlist.tracks.sumOf { it.durationMs })}",
                    color = DerbisMuted,
                    style = DerbisType.caption
                )
            }
            if (selectionActive) {
                Icon(
                    if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (selected) DerbisCyan else DerbisMuted.copy(alpha = 0.35f)
                )
            } else {
                IconButton(onClick = onPlay, enabled = playlist.tracks.isNotEmpty()) {
                    Icon(
                        Icons.AutoMirrored.Rounded.PlaylistPlay,
                        contentDescription = "${strings.play}, ${playlist.name}",
                        tint = if (playlist.tracks.isNotEmpty()) DerbisCyan else DerbisMuted.copy(alpha = 0.35f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LibraryAlbumRow(
    album: LibraryAlbum,
    selected: Boolean,
    selectionActive: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onPlay: () -> Unit
) {
    val strings = LocalDerbisStrings.current
    Surface(
        color = if (selected) DerbisCyan.copy(alpha = 0.14f) else Color.Transparent,
        shape = LibraryRowShape,
        border = if (selected) BorderStroke(1.dp, DerbisCyan.copy(alpha = 0.55f)) else null,
        modifier = Modifier
            .fillMaxWidth()
            .clip(LibraryRowShape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            LibraryArtwork(album.artworkUrl, album.title, Modifier.size(56.dp), LibraryArtworkShape, selected)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    album.title,
                    color = DerbisText,
                    style = DerbisType.contentTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    listOf(album.artist, album.year, strings.formatTrackCount(album.tracks.size))
                        .filter(String::isNotBlank)
                        .joinToString(" · "),
                    color = DerbisMuted,
                    style = DerbisType.caption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selectionActive) {
                Icon(
                    if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (selected) DerbisCyan else DerbisMuted.copy(alpha = 0.35f)
                )
            } else {
                IconButton(onClick = onPlay) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = strings.play, tint = DerbisCyan)
                }
            }
        }
    }
}

/** Follow/Following pill for artist rows (Library) — same labels as the artist profile. */
@Composable
private fun FollowPill(
    isFollowed: Boolean,
    onClick: () -> Unit
) {
    val strings = LocalDerbisStrings.current
    val shape = RoundedCornerShape(999.dp)
    Surface(
        shape = shape,
        color = if (isFollowed) DerbisCyan.copy(alpha = 0.16f) else Color.Transparent,
        border = BorderStroke(1.dp, if (isFollowed) DerbisCyan.copy(alpha = 0.6f) else DerbisMuted.copy(alpha = 0.45f)),
        modifier = Modifier.clickable(onClick = onClick, role = androidx.compose.ui.semantics.Role.Button)
    ) {
        Text(
            text = if (isFollowed) strings.followingArtist else strings.followArtist,
            color = if (isFollowed) DerbisCyan else DerbisText,
            fontSize = 12.sp,
            fontWeight = if (isFollowed) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LibraryArtistRow(
    artist: LibraryArtist,
    selected: Boolean,
    selectionActive: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onPlay: () -> Unit,
    isFollowed: Boolean = false,
    onFollow: (() -> Unit)? = null
) {
    val strings = LocalDerbisStrings.current
    Surface(
        color = if (selected) DerbisCyan.copy(alpha = 0.14f) else Color.Transparent,
        shape = LibraryRowShape,
        border = if (selected) BorderStroke(1.dp, DerbisCyan.copy(alpha = 0.55f)) else null,
        modifier = Modifier
            .fillMaxWidth()
            .clip(LibraryRowShape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            LibraryArtistAvatar(artist = artist, size = 56.dp, selected = selected)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    artist.name,
                    color = DerbisText,
                    style = DerbisType.contentTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${strings.formatTrackCount(artist.tracks.size)} · ${strings.libraryTitle}",
                    color = DerbisMuted,
                    fontSize = 11.sp
                )
            }
            if (selectionActive) {
                Icon(
                    if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (selected) DerbisCyan else DerbisMuted.copy(alpha = 0.35f)
                )
            } else {
                if (onFollow != null) {
                    FollowPill(isFollowed = isFollowed, onClick = onFollow)
                    Spacer(Modifier.width(6.dp))
                }
                if (artist.tracks.isNotEmpty()) {
                    IconButton(onClick = onPlay) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = strings.play, tint = DerbisCyan)
                    }
                }
            }
        }
    }
}

@Composable
internal fun LibraryPlaylistGridRow(
    playlists: List<Playlist>,
    selectedKeys: Set<String>,
    selectionActive: Boolean,
    onOpen: (Playlist) -> Unit,
    onSelect: (Playlist) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        playlists.forEach { playlist ->
            LibraryPlaylistGridCard(
                playlist = playlist,
                selected = "playlist:${playlist.id}" in selectedKeys,
                selectionActive = selectionActive,
                onClick = { onOpen(playlist) },
                onLongClick = { onSelect(playlist) },
                modifier = Modifier.weight(1f)
            )
        }
        if (playlists.size == 1) Spacer(Modifier.weight(1f))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryPlaylistGridCard(
    playlist: Playlist,
    selected: Boolean,
    selectionActive: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier
) {
    val strings = LocalDerbisStrings.current
    Column(modifier = modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        Box {
            LibraryArtwork(
                playlist.coverUrl,
                playlist.name,
                Modifier.fillMaxWidth().aspectRatio(1f),
                LibraryCardShape,
                selected
            )
            if (selectionActive) {
                Icon(
                    if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (selected) DerbisCyan else Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            playlist.name,
            color = DerbisText,
            style = DerbisType.cardTitle,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(strings.formatTrackCount(playlist.size), color = DerbisMuted, style = DerbisType.caption)
    }
}

@Composable
internal fun LibraryAlbumGridRows(
    albums: List<LibraryAlbum>,
    selectedKeys: Set<String>,
    selectionActive: Boolean,
    onOpen: (LibraryAlbum) -> Unit,
    onSelect: (LibraryAlbum) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        albums.chunked(2).forEach { rowItems ->
            LibraryAlbumGridRow(
                albums = rowItems,
                selectedKeys = selectedKeys,
                selectionActive = selectionActive,
                onOpen = onOpen,
                onSelect = onSelect
            )
        }
    }
}

@Composable
internal fun LibraryAlbumGridRow(
    albums: List<LibraryAlbum>,
    selectedKeys: Set<String>,
    selectionActive: Boolean,
    onOpen: (LibraryAlbum) -> Unit,
    onSelect: (LibraryAlbum) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        albums.forEach { album ->
            LibraryAlbumGridCard(
                album = album,
                selected = "album:${album.key}" in selectedKeys,
                selectionActive = selectionActive,
                onClick = { onOpen(album) },
                onLongClick = { onSelect(album) },
                modifier = Modifier.weight(1f)
            )
        }
        if (albums.size == 1) Spacer(Modifier.weight(1f))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryAlbumGridCard(
    album: LibraryAlbum,
    selected: Boolean,
    selectionActive: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier
) {
    Column(modifier = modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        Box {
            LibraryArtwork(
                album.artworkUrl,
                album.title,
                Modifier.fillMaxWidth().aspectRatio(1f),
                LibraryCardShape,
                selected
            )
            if (selectionActive) {
                Icon(
                    if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (selected) DerbisCyan else Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            album.title,
            color = DerbisText,
            style = DerbisType.cardTitle,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            listOf(album.artist, album.year).filter(String::isNotBlank).joinToString(" · "),
            color = DerbisMuted,
            style = DerbisType.caption,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

internal fun libraryArtistColumns(): Int = if (DerbisIsDefaultSkin) 3 else 2

@Composable
internal fun LibraryArtistGridRow(
    artists: List<LibraryArtist>,
    selectedKeys: Set<String>,
    selectionActive: Boolean,
    onOpen: (LibraryArtist) -> Unit,
    onSelect: (LibraryArtist) -> Unit,
    isFollowed: (LibraryArtist) -> Boolean = { false },
    onFollow: ((LibraryArtist) -> Unit)? = null
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        artists.forEach { artist ->
            LibraryArtistGridCard(
                artist = artist,
                selected = "artist:${artist.key}" in selectedKeys,
                selectionActive = selectionActive,
                onClick = { onOpen(artist) },
                onLongClick = { onSelect(artist) },
                isFollowed = isFollowed(artist),
                onFollow = onFollow?.let { follow -> { follow(artist) } },
                modifier = Modifier.weight(1f)
            )
        }
        repeat(libraryArtistColumns() - artists.size) { Spacer(Modifier.weight(1f)) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryArtistGridCard(
    artist: LibraryArtist,
    selected: Boolean,
    selectionActive: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    isFollowed: Boolean = false,
    onFollow: (() -> Unit)? = null,
    modifier: Modifier
) {
    val strings = LocalDerbisStrings.current
    Column(
        modifier = modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            LibraryArtistAvatar(artist = artist, size = if (DerbisIsDefaultSkin) 100.dp else 152.dp, selected = selected)
            if (selectionActive) {
                Icon(
                    if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (selected) DerbisCyan else Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            artist.name,
            color = DerbisText,
            style = DerbisType.cardTitle,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(strings.formatTrackCount(artist.tracks.size), color = DerbisMuted, style = DerbisType.caption)
        if (!selectionActive && onFollow != null) {
            Spacer(Modifier.height(6.dp))
            FollowPill(isFollowed = isFollowed, onClick = onFollow)
        }
    }
}

@Composable
internal fun LibraryArtistAvatar(
    artist: LibraryArtist,
    size: Dp,
    selected: Boolean
) {
    val accent = derbisArtistAccent(artist.browseId.ifBlank { artist.key })
    DerbisArtistAvatar(
        name = artist.name,
        thumbnailUrl = artist.artworkUrl,
        accentStart = accent.first,
        accentEnd = accent.second,
        size = size,
        ringOverride = if (selected) DerbisCyan else null
    )
}

@Composable
internal fun LibraryArtwork(
    url: String,
    title: String,
    modifier: Modifier,
    shape: androidx.compose.ui.graphics.Shape,
    selected: Boolean
) {
    var failed by remember(url) { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.surfaceContainerHigh)
            .then(if (selected) Modifier.border(2.dp, DerbisCyan, shape) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (url.isNotBlank() && !failed) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = { failed = true },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                Icons.Rounded.LibraryMusic,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

/**
 * Liquid Glass flat playlist/library track row (mirrors the Step-7 queue rows and the
 * Step-8a album LG rows): no cyan film, on-accent film when selected, explicit badge,
 * current-row artwork scrim + GraphicEq in on-accent. Behavior is identical to
 * [LibraryTrackRow] — same callbacks, same semantics, same a11y wiring; destructive
 * entries keep DerbisPink. Used only when the Liquid Glass skin is active; the classic
 * row is unchanged for every other skin and for the non-LG path.
 */
@Composable
internal fun PlaylistTrackRowLiquidGlass(
    track: Track,
    selected: Boolean,
    selectionActive: Boolean,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    isDownloaded: Boolean,
    downloadProgress: Int?,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    onFavorite: () -> Unit,
    onDownload: () -> Unit,
    onQueue: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    onChangeMatch: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalDerbisStrings.current
    var menuExpanded by remember { mutableStateOf(false) }
    val rowShape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .heightIn(min = DerbisCardDesign.RowHeight)
            .liquidGlassSurface(rowShape, shadowDp = 4.dp, shadowAlpha = 0.28f)
            .then(
                when {
                    selected -> Modifier.background(LiquidGlassOnAccentFill)
                    isCurrent -> Modifier.background(Color.White.copy(alpha = 0.08f))
                    else -> Modifier
                }
            )
            .semantics { this.selected = selected }
            .derbisPressable(
                onClick = onClick,
                pressedScale = DerbisPressScale.Row,
                role = if (selectionActive) Role.Checkbox else Role.Button,
                onClickLabel = if (selectionActive) strings.selectTrack else strings.play,
                onLongClickLabel = strings.selectTrack,
                onLongClick = onLongClick
            )
            .padding(start = 14.dp, end = 6.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(contentAlignment = Alignment.Center) {
            LibraryArtwork(
                url = track.largeThumbnailUrl.ifBlank { track.thumbnailUrl },
                title = track.title,
                modifier = Modifier.size(DerbisCardDesign.RowThumb).clip(RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                // LG selection is expressed by the row film; no cyan border around the thumb.
                selected = false
            )
            if (isPlaying) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.GraphicEq,
                        contentDescription = strings.playing,
                        tint = LiquidGlassOnAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Spacer(Modifier.width(DerbisCardDesign.RowTextGap))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DerbisCardDesign.RowLineGap)) {
            Text(
                text = track.title,
                color = if (isCurrent) LiquidGlassOnAccent else LiquidGlassInk,
                fontFamily = LiquidGlassInter,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subtitle = libraryTrackSubtitle(track, null)
            if (subtitle.isNotBlank() || isDownloaded || isFavorite || track.explicit) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isFavorite) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = strings.favoritesPlain,
                            tint = DerbisPink,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    if (isDownloaded) {
                        Icon(
                            imageVector = Icons.Rounded.DownloadDone,
                            contentDescription = strings.downloaded,
                            tint = LiquidGlassOnAccent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    if (track.explicit) {
                        LgExplicitBadge(size = 14.dp)
                    }
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            color = LiquidGlassDim,
                            fontFamily = LiquidGlassInter,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (downloadProgress != null) {
                DerbisWavyProgress(
                    progress = downloadProgress.coerceIn(0, 100) / 100f,
                    color = LiquidGlassOnAccent,
                    trackColor = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                )
            }
        }
        if (selectionActive) {
            Icon(
                if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) LiquidGlassOnAccent else LiquidGlassDim,
                modifier = Modifier.padding(horizontal = 12.dp).size(25.dp)
            )
        } else {
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = strings.songOptions, tint = LiquidGlassDim)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(strings.play) },
                        leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isFavorite) strings.removeFromFavorites else strings.addToFavorites) },
                        leadingIcon = {
                            Icon(
                                if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                tint = if (isFavorite) DerbisPink else LocalContentColor.current
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onFavorite()
                        }
                    )
                    if (onQueue != null) {
                        DropdownMenuItem(
                            text = { Text(strings.addToQueue) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onQueue()
                            }
                        )
                    }
                    if (onAddToPlaylist != null) {
                        DropdownMenuItem(
                            text = { Text(strings.addToPlaylist) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onAddToPlaylist()
                            }
                        )
                    }
                    if (!isDownloaded && downloadProgress == null) {
                        DropdownMenuItem(
                            text = { Text(strings.download) },
                            leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onDownload()
                            }
                        )
                    }
                    if (onChangeMatch != null) {
                        DropdownMenuItem(
                            text = { Text(com.yasuda.derbis.ui.i18n.playlistImportHubCopy(strings.code)["changeMatch"], color = LocalContentColor.current) },
                            leadingIcon = {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = LiquidGlassOnAccent)
                            },
                            onClick = {
                                menuExpanded = false
                                onChangeMatch()
                            }
                        )
                    }
                    if (onRemoveFromPlaylist != null) {
                        DropdownMenuItem(
                            text = { Text(strings.removeFromPlaylist, color = DerbisPink) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Delete, contentDescription = null, tint = DerbisPink)
                            },
                            onClick = {
                                menuExpanded = false
                                onRemoveFromPlaylist()
                            }
                        )
                    }
                }
            }
        }
    }
}
