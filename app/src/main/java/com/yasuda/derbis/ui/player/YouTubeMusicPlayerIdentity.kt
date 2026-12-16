package com.yasuda.derbis.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.ui.YouTubeMusicIconAction
import com.yasuda.derbis.ui.components.derbisPressable
import com.yasuda.derbis.ui.i18n.DerbisYouTubeMusicSkinStrings
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.theme.YouTubeMusicDesign

/** Audio-only identity: do not introduce a decorative/nonfunctional Video switch. */
@Composable
internal fun YouTubeMusicPlayerHeader(onCollapse: () -> Unit, onMore: () -> Unit,
    onQueue: () -> Unit, onLyrics: () -> Unit, output: @Composable () -> Unit) {
    val s = LocalDerbisStrings.current
    var menu by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth().height(40.dp).layout { measurable, constraints ->
        val touch = 48.dp.roundToPx()
        val child = measurable.measure(constraints.copy(minHeight = touch, maxHeight = touch))
        val visual = constraints.constrainHeight(40.dp.roundToPx())
        layout(child.width, visual) { child.place(0, (visual - touch) / 2) }
    }.testTag("youtube-player-header")) {
        Box(Modifier.align(Alignment.CenterStart)) {
            YouTubeMusicIconAction(Icons.Rounded.KeyboardArrowDown, s.collapsePlayer, onCollapse)
        }
        Box(Modifier.align(Alignment.Center).width(YouTubeMusicDesign.segmentWidth)
            .heightIn(min = YouTubeMusicDesign.segmentHeight).clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f)).padding(3.dp).testTag("youtube-song-pill"), contentAlignment = Alignment.Center) {
            Text(s.song, color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth().clip(CircleShape).background(Color.White).padding(horizontal = 12.dp, vertical = 3.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
        Box(Modifier.align(Alignment.CenterEnd)) {
            YouTubeMusicIconAction(Icons.Rounded.MoreVert, s.more, { menu = true })
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem(text = { Text(s.queue) }, onClick = { menu = false; onQueue() })
                DropdownMenuItem(text = { Text(s.lyrics) }, onClick = { menu = false; onLyrics() })
                DropdownMenuItem(text = { Text(s.options) }, onClick = { menu = false; onMore() })
                output()
            }
        }
    }
}

@Composable
internal fun YouTubeMusicPlayerMetadata(track: Track, onArtist: () -> Unit) {
    val s = LocalDerbisStrings.current
    Column(Modifier.fillMaxWidth().heightIn(min = 43.dp).testTag("youtube-player-metadata")
        .derbisPressable(onClick = onArtist, role = Role.Button)
        .semantics { contentDescription = "${s.openArtist}: ${track.artist}" }) {
        Text(track.title, color = Color.White, fontSize = 22.sp, lineHeight = 26.sp,
            fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() })
        Text(track.artist, color = Color.White.copy(alpha = 0.54f), fontSize = 14.sp, lineHeight = 17.sp,
            fontWeight = FontWeight.Light,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier)
    }
}

/** No fabricated counts: every action delegates to the existing live player controller. */
@Composable
internal fun YouTubeMusicPlayerActions(favorite: Boolean, onFavorite: () -> Unit, onComments: () -> Unit,
    onSave: () -> Unit, onShare: () -> Unit, onDownload: () -> Unit, onRadio: () -> Unit) {
    val s = LocalDerbisStrings.current
    val copy = DerbisYouTubeMusicSkinStrings.forCode(s.code)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 15.dp).testTag("youtube-player-actions"), horizontalArrangement = Arrangement.spacedBy(15.dp)) {
        YouTubeMusicActionPill(Icons.Rounded.Favorite, s.favorite, onFavorite, favorite,
            actionLabel = if (favorite) s.removeFromFavorites else s.addToFavorites)
        YouTubeMusicActionPill(Icons.Rounded.ChatBubbleOutline, s.commentsLabel, onComments)
        YouTubeMusicActionPill(Icons.Rounded.PlaylistAdd, copy.save, onSave)
        YouTubeMusicActionPill(Icons.Rounded.Share, copy.share, onShare)
        YouTubeMusicActionPill(Icons.Rounded.Download, copy.download, onDownload)
        YouTubeMusicActionPill(Icons.Rounded.Radio, copy.radio, onRadio)
    }
}

@Composable
private fun YouTubeMusicActionPill(icon: ImageVector, label: String, onClick: () -> Unit, active: Boolean = false, actionLabel: String = label) {
    // Reference 32dp visual shelf with a 48dp target extending into the free space.
    val visual = 32.dp * maxOf(1f, LocalDensity.current.fontScale)
    Box(Modifier.height(visual).layout { measurable, constraints ->
        val touchHeight = maxOf(48.dp.roundToPx(), visual.roundToPx())
        val child = measurable.measure(constraints.copy(minHeight = touchHeight, maxHeight = touchHeight))
        val visualHeight = constraints.constrainHeight(visual.roundToPx())
        layout(child.width, visualHeight) { child.place(0, (visualHeight - touchHeight) / 2) }
    }.derbisPressable(onClick = onClick, role = Role.Button)
        .semantics { contentDescription = actionLabel }, contentAlignment = Alignment.Center) {
        Row(Modifier.clip(CircleShape).background(if (active) Color.White else Color.White.copy(alpha = 0.12f))
            .heightIn(min = 32.dp).padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val color = if (active) Color.Black else Color.White
            Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
            Text(label, color = color, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
        }
    }
}
