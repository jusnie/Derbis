package com.yasuda.derbis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.theme.AppleMusicDesign

/** Detail routes use the Apple mini's chrome, type and plain transport, not the generic progress ring. */
@Composable
internal fun AppleMusicDetailDock(
    track: Track, isPlaying: Boolean, isResolving: Boolean,
    onToggle: () -> Unit, onOpen: () -> Unit, modifier: Modifier = Modifier,
    onNext: (() -> Unit)? = null, nextEnabled: Boolean = true, nextLabel: String = ""
) {
    val strings = LocalDerbisStrings.current
    Row(
        modifier.fillMaxWidth().heightIn(min = appleMiniContentHeightDp(LocalDensity.current.fontScale).dp)
            .clip(CircleShape).background(AppleMusicDesign.chrome)
            .border(0.5.dp, AppleMusicDesign.chromeStroke, CircleShape)
            .clickable(role = Role.Button, onClickLabel = strings.openPlayer, onClick = onOpen)
            .padding(start = 10.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CoverImage(track, Modifier.size(30.dp).clip(RoundedCornerShape(6.dp)))
        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
            Text(track.title, color = AppleMusicDesign.label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium, lineHeight = 16.sp),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, color = AppleMusicDesign.secondaryLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onToggle, enabled = !isResolving, modifier = Modifier.size(48.dp)
            .semantics { contentDescription = if (isPlaying) strings.pause else strings.play }) {
            if (isResolving) CircularProgressIndicator(Modifier.size(22.dp), color = AppleMusicDesign.label, strokeWidth = 2.dp)
            else Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                if (isPlaying) strings.pause else strings.play, tint = AppleMusicDesign.label, modifier = Modifier.size(28.dp))
        }
        if (onNext != null) IconButton(onClick = onNext, enabled = nextEnabled, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.SkipNext, nextLabel.ifBlank { strings.next },
                tint = if (nextEnabled) AppleMusicDesign.label else AppleMusicDesign.tertiaryLabel)
        }
    }
}
