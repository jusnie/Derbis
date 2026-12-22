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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.data.ArtworkPalette
import com.yasuda.derbis.data.ArtworkPaletteCache
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.feature.radio.isLiveRadio
import com.yasuda.derbis.ui.components.DerbisDockProgress
import com.yasuda.derbis.ui.artwork.rememberArtworkPalette
import com.yasuda.derbis.ui.components.DerbisPressScale
import com.yasuda.derbis.ui.components.DerbisRowText
import com.yasuda.derbis.ui.components.derbisDockSurface
import com.yasuda.derbis.ui.components.derbisPressable
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.theme.DerbisCardDesign
import com.yasuda.derbis.ui.theme.DerbisCyan
import com.yasuda.derbis.ui.theme.DerbisIsDefaultSkin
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
    if (DerbisIsSpotify) {
        SpotifyNowPlayingBar(track, isPlaying, isResolving, progress, onToggle, onOpenPlayer, modifier)
        return
    }
    if (DerbisIsDefaultSkin) {
        DefaultNowPlayingDock(track, isPlaying, isResolving, progress, onToggle, onOpenPlayer, modifier)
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

@Composable
private fun DefaultNowPlayingDock(
    track: Track,
    isPlaying: Boolean,
    isResolving: Boolean,
    progress: Float,
    onToggle: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier
) {
    val strings = LocalDerbisStrings.current
    val scheme = MaterialTheme.colorScheme
    val paletteKey = remember(track.id, track.thumbnailUrl, track.largeThumbnailUrl) {
        ArtworkPaletteCache.key(track.id, track.thumbnailUrl, track.largeThumbnailUrl)
    }
    val fallback = remember(track.accentStart, track.accentEnd) { ArtworkPalette(track.accentStart, track.accentEnd) }
    val palette by rememberArtworkPalette(paletteKey, preferredPlayerArtworkUrl(track), fallback, retainPreviousUntilLoaded = true)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(CircleShape)
            .background(lerp(scheme.surfaceContainerHigh, Color(palette.start).copy(alpha = 1f), 0.30f))
            .clickable(onClick = onOpenPlayer)
            .padding(start = 7.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CoverImage(track, Modifier.size(42.dp).clip(CircleShape))
        Column(modifier = Modifier.weight(1f)) {
            Text(track.title, color = scheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, color = scheme.onSurface.copy(alpha = 0.65f), fontSize = 12.8.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .derbisPressable(onClick = onToggle, role = Role.Button, pressedScale = DerbisPressScale.Control),
            contentAlignment = Alignment.Center
        ) {
            DefaultMiniRing(scheme.onSurface, scheme.onSurface.copy(alpha = 0.14f), 42.dp, isResolving) { progress }
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) strings.pause else strings.play,
                tint = scheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
