package com.yasuda.derbis.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.ui.i18n.AppleMusicReferenceCopy
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.theme.AppleMusicDesign

@Composable
internal fun AppleReferenceArtistSongs(tracks: List<Track>, visibleCount: Int, currentId: String?, onExpand: () -> Unit,
    onPlay: (Track) -> Unit, onMore: (Track) -> Unit) {
    val strings = LocalDerbisStrings.current
    Column(Modifier.fillMaxWidth()) {
        AppleMusicSectionHeader(AppleMusicReferenceCopy(strings).topSongs, onExpand)
        tracks.take(visibleCount).forEach { track ->
            Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
                HorizontalDivider(Modifier.padding(start = 58.dp, top = 6.dp, bottom = 6.dp), thickness = 0.4.dp, color = AppleMusicDesign.separator)
                Row(Modifier.fillMaxWidth().heightIn(min = 50.dp).clickable(role = Role.Button, onClick = { onPlay(track) }), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(50.dp).clip(RoundedCornerShape(8.dp))) { CoverImage(track, Modifier.fillMaxSize()) }
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text(track.title, color = if (track.id == currentId) AppleMusicSkinDesign.accent else AppleMusicDesign.label,
                            fontFamily = FontFamily.Default, fontSize = 20.sp, lineHeight = 25.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(listOf(track.album, track.year).filter(String::isNotBlank).joinToString(" · ").ifBlank { track.artist },
                            color = AppleMusicDesign.secondaryLabel, fontFamily = FontFamily.Default, fontSize = 15.sp, lineHeight = 20.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onMore(track) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.MoreHoriz, strings.more, tint = AppleMusicDesign.label)
                    }
                }
            }
        }
    }
}
