package com.yasuda.derbis.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import com.yasuda.derbis.ui.derbisSafeTopPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.domain.RepeatMode
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.ui.components.DerbisLoadingIndicator
import com.yasuda.derbis.ui.components.PlayerControlLabels
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.yasuda.derbis.ui.components.DerbisPressScale
import com.yasuda.derbis.ui.components.derbisPressable
import com.yasuda.derbis.ui.theme.TidalDesign

/**
 * An original Derbis editorial deck using the local TIDAL Style palette. It deliberately uses
 * only Derbis playback state and controls; it does not imply a TIDAL account or service link.
 */
@Composable
internal fun TidalMusicPlayerScene(
    track: Track,
    slots: PlayerDeckSlots,
    artworkCap: Dp,
    isPlaying: Boolean,
    isResolving: Boolean,
    shuffleOn: Boolean,
    repeatMode: RepeatMode,
    labels: PlayerControlLabels,
    onShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onRepeat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val qualityBadge = tidalQualityBadge(track)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1F1F1F), Color(0xFF0A0A0A), TidalDesign.black)))
            .derbisSafeTopPadding()
            .navigationBarsPadding()
    ) {
        CrossfadeSpotlightBackdropOverlay(modifier = Modifier.fillMaxSize())
        val gutter = 24.dp
        val artSize = minOf(maxWidth - gutter * 2, maxHeight * .46f, artworkCap)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = gutter, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            slots.header()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DERBIS PLAYING",
                    color = TidalDesign.muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.4.sp
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    audioQualityBadgeDrawableRes(qualityBadge.first)?.let { iconRes ->
                        AudioQualityVectorBadgeIcon(
                            drawableRes = iconRes,
                            tint = TidalDesign.white.copy(alpha = 0.86f),
                            height = 10.dp,
                            isPlaying = isPlaying
                        )
                    }
                    Text(
                        text = qualityBadge.first,
                        color = TidalDesign.white.copy(alpha = 0.86f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.9.sp
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = artSize),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(artSize)
                        .shadow(22.dp, RoundedCornerShape(16.dp), clip = false)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    slots.stage(track, Modifier.fillMaxSize(), 16.dp)
                    slots.gestures(track, Modifier.matchParentSize())
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = track.title,
                    color = TidalDesign.white,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    color = TidalDesign.muted,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            slots.engagement(track)
            slots.progress(PlayerProgressStyle.Classic)
            TidalMusicTransport(
                isPlaying = isPlaying,
                isResolving = isResolving,
                shuffleOn = shuffleOn,
                repeatMode = repeatMode,
                labels = labels,
                onShuffle = onShuffle,
                onPrevious = onPrevious,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onRepeat = onRepeat
            )
            slots.dock(track)
            Spacer(Modifier.height(10.dp))
        }
    }
}

private fun tidalQualityBadge(track: Track): Pair<String, Color> {
    val src = "${track.source} ${track.playbackManifest?.streams?.firstOrNull { it.selected }?.qualityLabel.orEmpty()}".lowercase()
    return when {
        src.contains("atmos") || src.contains("eac3") -> "DOLBY ATMOS" to TidalDesign.accent
        src.contains("24-bit") || src.contains("hi-res") || src.contains("hires") -> "MAX · FLAC" to Color(0xFFFFD43B)
        src.contains("flac") || src.contains("alac") || src.contains("wav") || src.contains("lossless") -> "FLAC · LOSSLESS" to TidalDesign.accent
        else -> "HIGH" to TidalDesign.muted
    }
}

@Composable
private fun TidalMusicTransport(
    isPlaying: Boolean,
    isResolving: Boolean,
    shuffleOn: Boolean,
    repeatMode: RepeatMode,
    labels: PlayerControlLabels,
    onShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onRepeat: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TidalModeButton(Icons.Rounded.Shuffle, labels.shuffle, shuffleOn, onShuffle)
        IconButton(onClick = onPrevious, modifier = Modifier.size(54.dp)) {
            Icon(Icons.Rounded.SkipPrevious, labels.previous, tint = TidalDesign.white, modifier = Modifier.size(36.dp))
        }
        Box(
            modifier = Modifier
                .size(72.dp)
                .shadow(14.dp, CircleShape, clip = false)
                .clip(CircleShape)
                .background(TidalDesign.white)
                .derbisPressable(onClick = onTogglePlay, pressedScale = DerbisPressScale.Control, role = Role.Button)
                .semantics { contentDescription = if (isPlaying) labels.pause else labels.play },
            contentAlignment = Alignment.Center
        ) {
            if (isResolving) {
                DerbisLoadingIndicator(color = TidalDesign.black, modifier = Modifier.size(28.dp))
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = TidalDesign.black,
                    modifier = Modifier.size(40.dp)
                )
            }
        }
        IconButton(onClick = onNext, modifier = Modifier.size(54.dp)) {
            Icon(Icons.Rounded.SkipNext, labels.next, tint = TidalDesign.white, modifier = Modifier.size(36.dp))
        }
        TidalModeButton(
            if (repeatMode == RepeatMode.One) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            labels.repeat,
            repeatMode != RepeatMode.Off,
            onRepeat
        )
    }
}

@Composable
private fun TidalModeButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
        IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
            Icon(
                icon,
                label,
                tint = if (active) TidalDesign.accent else TidalDesign.white.copy(alpha = 0.86f),
                modifier = Modifier.size(24.dp)
            )
        }
        if (active) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(TidalDesign.accent)
            )
        }
    }
}
