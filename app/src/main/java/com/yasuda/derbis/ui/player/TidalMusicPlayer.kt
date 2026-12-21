package com.yasuda.derbis.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.data.ArtworkPalette
import com.yasuda.derbis.data.ArtworkPaletteCache
import com.yasuda.derbis.domain.RepeatMode
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.ui.LocalAnimationsEnabled
import com.yasuda.derbis.ui.artwork.rememberArtworkPalette
import com.yasuda.derbis.ui.components.DerbisLoadingIndicator
import com.yasuda.derbis.ui.components.DerbisPressScale
import com.yasuda.derbis.ui.components.PlayerControlLabels
import com.yasuda.derbis.ui.components.derbisMarquee
import com.yasuda.derbis.ui.components.derbisPressable
import com.yasuda.derbis.ui.derbisSafeTopPadding
import com.yasuda.derbis.ui.preferredPlayerArtworkUrl
import com.yasuda.derbis.ui.theme.TidalDesign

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
    val liveAudioSpec by rememberPlayerAudioSpec()
    val qualityBadge = remember(track, liveAudioSpec) { tidalQualityBadge(track, liveAudioSpec) }
    val animated = LocalAnimationsEnabled.current
    val paletteKey = remember(track.id, track.thumbnailUrl, track.largeThumbnailUrl) {
        ArtworkPaletteCache.key(track.id, track.thumbnailUrl, track.largeThumbnailUrl)
    }
    val fallback = remember(track.accentStart, track.accentEnd) {
        ArtworkPalette(track.accentStart, track.accentEnd)
    }
    val extracted by rememberArtworkPalette(paletteKey, preferredPlayerArtworkUrl(track), fallback, retainPreviousUntilLoaded = true)
    val targetHero = remember(extracted) { TidalDesign.heroSurface(Color(extracted.start)) }
    val heroColor by animateColorAsState(
        targetValue = targetHero,
        animationSpec = if (animated) tween(450) else snap(),
        label = "tidal-player-hero"
    )
    val midColor = remember(heroColor) { lerp(heroColor, TidalDesign.black, 0.58f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to heroColor,
                        0.52f to midColor,
                        0.92f to TidalDesign.black,
                        1.0f to TidalDesign.black
                    )
                )
            )
            .derbisSafeTopPadding()
            .navigationBarsPadding()
    ) {
        CrossfadeSpotlightBackdropOverlay(modifier = Modifier.fillMaxSize())
        val gutter = 24.dp
        val artSize = minOf(maxWidth - gutter * 2, maxHeight * .47f, artworkCap)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = gutter, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            slots.header()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = track.album.ifBlank { "NOW PLAYING" }.uppercase(),
                    color = TidalDesign.white.copy(alpha = 0.68f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 10.dp)
                )
                val badgeTint = qualityBadge.second
                val openPipeline = LocalOpenAudioPipeline.current
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(badgeTint.copy(alpha = 0.14f))
                        .border(0.8.dp, badgeTint.copy(alpha = 0.48f), RoundedCornerShape(4.dp))
                        .then(
                            if (openPipeline != null) {
                                Modifier.clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = openPipeline)
                            } else Modifier
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    audioQualityBadgeDrawableRes(qualityBadge.first)?.let { iconRes ->
                        AudioQualityVectorBadgeIcon(
                            drawableRes = iconRes,
                            tint = badgeTint,
                            height = 10.dp,
                            isPlaying = isPlaying
                        )
                    }
                    Text(
                        text = qualityBadge.first,
                        color = badgeTint,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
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
                        .shadow(24.dp, RoundedCornerShape(8.dp), clip = false)
                        .clip(RoundedCornerShape(8.dp))
                ) {
                    slots.stage(track, Modifier.fillMaxSize(), 8.dp)
                    slots.gestures(track, Modifier.matchParentSize())
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = track.title,
                    color = TidalDesign.white,
                    fontSize = 22.sp,
                    lineHeight = 27.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().derbisMarquee(enabled = animated, repeatDelayMillis = 3_200)
                )
                Text(
                    text = track.artist,
                    color = Color(0xFFB3B3BC),
                    fontSize = 15.sp,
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

private fun tidalQualityBadge(track: Track, spec: PlayerAudioSpec): Pair<String, Color> {
    val live = playerAudioBadgeLabel(spec)
    if (live.isNotEmpty()) {
        val lower = live.lowercase()
        return when {
            lower.contains("atmos") -> "DOLBY ATMOS" to TidalDesign.accent
            lower.contains("hi-fi") || lower.contains("hi-res") || lower.contains("24-bit") -> "MAX · ${live.uppercase()}" to TidalDesign.gold
            lower.contains("flac") || lower.contains("lossless") || lower.contains("alac") -> live.uppercase() to TidalDesign.accent
            else -> live.uppercase() to TidalDesign.white.copy(alpha = 0.86f)
        }
    }
    val src = "${track.source} ${track.playbackManifest?.streams?.firstOrNull { it.selected }?.qualityLabel.orEmpty()}".lowercase()
    return when {
        src.contains("atmos") || src.contains("eac3") -> "DOLBY ATMOS" to TidalDesign.accent
        src.contains("24-bit") || src.contains("hi-res") || src.contains("hires") -> "MAX · FLAC" to TidalDesign.gold
        src.contains("flac") || src.contains("alac") || src.contains("wav") || src.contains("lossless") -> "HIGH · FLAC" to TidalDesign.accent
        src.contains("opus") -> "OPUS" to TidalDesign.white.copy(alpha = 0.86f)
        src.contains("aac") -> "AAC" to TidalDesign.white.copy(alpha = 0.86f)
        else -> "HIGH" to TidalDesign.white.copy(alpha = 0.86f)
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
        IconButton(onClick = onPrevious, modifier = Modifier.size(52.dp)) {
            Icon(Icons.Rounded.SkipPrevious, labels.previous, tint = TidalDesign.white, modifier = Modifier.size(34.dp))
        }
        Box(
            modifier = Modifier
                .requiredSize(64.dp)
                .shadow(14.dp, CircleShape, clip = false)
                .clip(CircleShape)
                .background(TidalDesign.white)
                .derbisPressable(onClick = onTogglePlay, pressedScale = DerbisPressScale.Control, role = Role.Button)
                .semantics { contentDescription = if (isPlaying) labels.pause else labels.play },
            contentAlignment = Alignment.Center
        ) {
            if (isResolving) {
                DerbisLoadingIndicator(color = TidalDesign.black, modifier = Modifier.size(26.dp))
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = TidalDesign.black,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        IconButton(onClick = onNext, modifier = Modifier.size(52.dp)) {
            Icon(Icons.Rounded.SkipNext, labels.next, tint = TidalDesign.white, modifier = Modifier.size(34.dp))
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
