package com.yasuda.derbis.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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
internal fun YouTubeMusicPlayerHeader(onCollapse: () -> Unit, onMore: () -> Unit, output: @Composable () -> Unit) {
    val s = LocalDerbisStrings.current
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        YouTubeMusicIconAction(Icons.Rounded.KeyboardArrowDown, s.collapsePlayer, onCollapse)
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Box(Modifier.width(YouTubeMusicDesign.segmentWidth).heightIn(min = YouTubeMusicDesign.segmentHeight)
                .clip(CircleShape).background(Color.White.copy(alpha = 0.12f)).padding(3.dp), contentAlignment = Alignment.Center) {
                Text(s.song, color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth().clip(CircleShape).background(Color.White).padding(horizontal = 12.dp, vertical = 3.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        output()
        YouTubeMusicIconAction(Icons.Rounded.MoreVert, s.more, onMore)
    }
}

@Composable
internal fun YouTubeMusicPlayerMetadata(track: Track, onArtist: () -> Unit) {
    val s = LocalDerbisStrings.current
    Column(Modifier.fillMaxWidth()) {
        Text(track.title, color = Color.White, fontSize = 26.sp, lineHeight = 31.sp,
            fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() })
        Text(track.artist, color = Color.White.copy(alpha = 0.72f), fontSize = 16.sp, lineHeight = 22.sp,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.heightIn(min = 48.dp).derbisPressable(onClick = onArtist, role = Role.Button)
                .semantics { contentDescription = "${s.openArtist}: ${track.artist}" }.padding(vertical = 10.dp))
    }
}

/** No fabricated counts: every action delegates to the existing live player controller. */
@Composable
internal fun YouTubeMusicPlayerActions(favorite: Boolean, onFavorite: () -> Unit, onComments: () -> Unit,
    onSave: () -> Unit, onShare: () -> Unit, onDownload: () -> Unit, onRadio: () -> Unit) {
    val s = LocalDerbisStrings.current
    val copy = DerbisYouTubeMusicSkinStrings.forCode(s.code)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        YouTubeMusicActionPill(Icons.Rounded.ThumbUp, if (favorite) s.removeFromFavorites else s.addToFavorites, onFavorite, favorite)
        YouTubeMusicActionPill(Icons.Rounded.ChatBubbleOutline, s.totalComments, onComments)
        YouTubeMusicActionPill(Icons.Rounded.PlaylistAdd, copy.save, onSave)
        YouTubeMusicActionPill(Icons.Rounded.Share, copy.share, onShare)
        YouTubeMusicActionPill(Icons.Rounded.Download, copy.download, onDownload)
        YouTubeMusicActionPill(Icons.Rounded.Radio, copy.radio, onRadio)
    }
}

@Composable
private fun YouTubeMusicActionPill(icon: ImageVector, label: String, onClick: () -> Unit, active: Boolean = false) {
    // 36dp visual capsule inside a 48dp touch target.
    Box(Modifier.heightIn(min = 48.dp).derbisPressable(onClick = onClick, role = Role.Button)
        .semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Row(Modifier.clip(CircleShape).background(if (active) Color.White else YouTubeMusicDesign.surfaceRaised)
            .padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val color = if (active) Color.Black else Color.White
            Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
            Text(label, color = color, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}
