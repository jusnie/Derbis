package com.yasuda.derbis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import com.yasuda.derbis.ui.theme.DerbisIsTidal
import com.yasuda.derbis.ui.theme.TidalDesign
import com.yasuda.derbis.ui.theme.TidalIcons
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.components.DerbisLoadingIndicator
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.feature.radio.isLiveRadio
import com.yasuda.derbis.ui.components.DerbisDockProgress
import com.yasuda.derbis.ui.components.DerbisRowText
import com.yasuda.derbis.ui.components.derbisDockSurface
import com.yasuda.derbis.ui.theme.DerbisCardDesign
import com.yasuda.derbis.ui.theme.DerbisCyan
import com.yasuda.derbis.ui.theme.DerbisIsSpotify

@Composable
internal fun AlbumNowPlayingDock(
    track: Track,
    isPlaying: Boolean,
    isResolving: Boolean,
    progress: Float,
    animated: Boolean,
    onToggle: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (com.yasuda.derbis.ui.theme.DerbisIsAppleMusic) {
        AppleMusicDetailDock(track, isPlaying, isResolving, onToggle, onOpenPlayer, modifier)
        return
    }
    if (DerbisIsTidal) {
        val strings = LocalDerbisStrings.current
        Column(modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp))
            .background(TidalDesign.elevated).clickable(onClick = onOpenPlayer)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CoverImage(track, Modifier.size(44.dp).clip(RoundedCornerShape(2.dp)))
                DerbisRowText(title = track.title, subtitle = track.artist, modifier = Modifier.weight(1f))
                IconButton(onClick = onToggle, modifier = Modifier.size(48.dp)) {
                    Box(Modifier.size(40.dp).background(TidalDesign.white, CircleShape), contentAlignment = Alignment.Center) {
                        if (isResolving) DerbisLoadingIndicator(color = TidalDesign.black, modifier = Modifier.size(20.dp))
                        else Icon(if (isPlaying) TidalIcons.Pause else TidalIcons.Play,
                            if (isPlaying) strings.pause else strings.play, tint = TidalDesign.black,
                            modifier = Modifier.size(28.dp))
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(2.dp).background(TidalDesign.muted.copy(alpha = 0.25f))) {
                Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(2.dp).background(TidalDesign.white))
            }
        }
        return
    }
    if (DerbisIsSpotify) {
        SpotifyNowPlayingBar(track, isPlaying, isResolving, progress, onToggle, onOpenPlayer, modifier)
        return
    }
    if (YouTubeMusicDetailDock(track, isPlaying, isResolving, progress, onToggle, onOpenPlayer, modifier)) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .derbisDockSurface()
            .clickable(onClick = onOpenPlayer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(start = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(DerbisCardDesign.ThumbShape)
            ) {
                CoverImage(track, Modifier.fillMaxSize())
            }
            DerbisRowText(
                title = track.title,
                subtitle = track.artist,
                modifier = Modifier.weight(1f)
            )
            MiniPlayerToggleButton(
                isPlaying = isPlaying,
                isResolving = isResolving,
                liveRadio = track.isLiveRadio(),
                progress = { progress },
                accent = DerbisCyan,
                animated = animated,
                onToggle = onToggle
            )
        }
        DerbisDockProgress(progress = progress)
    }
}
