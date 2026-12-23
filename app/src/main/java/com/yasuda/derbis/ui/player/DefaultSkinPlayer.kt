package com.yasuda.derbis.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.data.ArtworkPalette
import com.yasuda.derbis.data.ArtworkPaletteCache
import com.yasuda.derbis.domain.RepeatMode
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.feature.cast.CastRouteButton
import com.yasuda.derbis.ui.LocalAnimationsEnabled
import com.yasuda.derbis.ui.artwork.rememberArtworkPalette
import com.yasuda.derbis.ui.components.DerbisLoadingIndicator
import com.yasuda.derbis.ui.components.DerbisPressScale
import com.yasuda.derbis.ui.components.PlayerControlLabels
import com.yasuda.derbis.ui.components.derbisMarquee
import com.yasuda.derbis.ui.components.derbisPressable
import com.yasuda.derbis.ui.components.formatSeekbarMillis
import com.yasuda.derbis.ui.derbisSafeTopPadding
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.preferredPlayerArtworkUrl
import com.yasuda.derbis.ui.theme.DefaultSkinDesign
import com.yasuda.derbis.viewmodel.DerbisUiState
import com.yasuda.derbis.viewmodel.PlayerViewModel

internal fun defaultSkinArtworkForeground(accent: Color): Color {
    val light = accent.copy(alpha = 1f)
    return if (light.luminance() >= 0.35f) light else lerp(light, Color.White, 0.55f)
}

@Composable
internal fun DefaultSkinPlayerScene(
    track: Track,
    state: DerbisUiState,
    viewModel: PlayerViewModel,
    slots: PlayerDeckSlots,
    artworkCap: Dp,
    labels: PlayerControlLabels,
    onCollapse: () -> Unit,
    onMore: () -> Unit,
    onArtist: () -> Unit,
    onAddToPlaylist: () -> Unit,
    modifier: Modifier = Modifier
) {
    val addToPlaylist by rememberUpdatedState(onAddToPlaylist)
    val animated = LocalAnimationsEnabled.current
    val paletteKey = remember(track.id, track.thumbnailUrl, track.largeThumbnailUrl) {
        ArtworkPaletteCache.key(track.id, track.thumbnailUrl, track.largeThumbnailUrl)
    }
    val fallback = remember(track.accentStart, track.accentEnd) { ArtworkPalette(track.accentStart, track.accentEnd) }
    val palette by rememberArtworkPalette(paletteKey, preferredPlayerArtworkUrl(track), fallback, retainPreviousUntilLoaded = true)
    val glow by animateColorAsState(
        targetValue = Color(palette.start).copy(alpha = 1f),
        animationSpec = if (animated) tween(450) else snap(),
        label = "default-player-glow"
    )
    val foreground = defaultSkinArtworkForeground(glow)
    val base = DefaultSkinDesign.surface
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(base)
            .background(
                Brush.verticalGradient(
                    0f to lerp(glow, base, 0.35f),
                    0.45f to lerp(glow, base, 0.62f),
                    1f to lerp(glow, base, 0.88f)
                )
            )
            .background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.45f),
                    0.25f to Color.Transparent,
                    0.55f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.90f)
                )
            )
            .derbisSafeTopPadding()
            .navigationBarsPadding()
    ) {
        CrossfadeSpotlightBackdropOverlay(modifier = Modifier.fillMaxSize())
        val artSize = minOf(maxWidth - 40.dp, maxHeight * 0.5f, artworkCap)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DefaultPlayerTopBar(track, foreground, onCollapse, viewModel::openAudioQualityPanel)
            Box(
                modifier = Modifier
                    .padding(vertical = 16.dp)
                    .size(artSize)
                    .shadow(18.dp, RoundedCornerShape(percent = 2), clip = false)
                    .clip(RoundedCornerShape(percent = 2))
                    .pointerInput(track.id) {
                        detectTapGestures(
                            onTap = { addToPlaylist() },
                            onDoubleTap = { offset -> viewModel.seekBy(if (offset.x < size.width / 2f) -15_000L else 30_000L) }
                        )
                    }
            ) {
                slots.stage(track, Modifier.fillMaxSize(), artSize * 0.02f)
                slots.gestures(track, Modifier.matchParentSize())
            }
            DefaultPlayerTitle(
                track = track,
                favorite = track.id in state.favoriteIds,
                timerActive = state.sleepTimerMinutes > 0 || state.sleepTimerEndOfTrack,
                animated = animated,
                onArtist = onArtist,
                onTimer = viewModel::openSleepTimer,
                onFavorite = { viewModel.toggleFavorite(track) },
                onMore = onMore
            )
            DefaultPlayerSeek(track.id, state.positionMs, state.durationMs, Color(track.accentStart), viewModel::seekTo)
            slots.error()
            DefaultPlayerTransport(state, labels, viewModel)
            DefaultPlayerBottomBar(viewModel)
        }
    }
}

@Composable
private fun DefaultPlayerTopBar(track: Track, foreground: Color, onCollapse: () -> Unit, onEqualizer: () -> Unit) {
    val strings = LocalDerbisStrings.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 23.dp, end = 20.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .derbisPressable(
                    onClick = onCollapse,
                    role = Role.Button,
                    onClickLabel = strings.collapsePlayer,
                    pressedScale = DerbisPressScale.Row
                ),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = strings.playingFrom.uppercase(),
                color = foreground,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.album.ifBlank { track.source },
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        DefaultPlayerButton(
            icon = Icons.Rounded.Equalizer,
            label = strings.equalizer,
            iconSize = 22.dp,
            tint = Color.White,
            container = foreground.copy(alpha = 0.18f),
            shape = CircleShape,
            onClick = onEqualizer,
            modifier = Modifier.size(44.dp)
        )
        CastRouteButton(
            modifier = Modifier.size(44.dp).clip(CircleShape).background(foreground.copy(alpha = 0.18f)),
            tint = DefaultSkinDesign.cast
        )
    }
}

@Composable
private fun DefaultPlayerTitle(
    track: Track,
    favorite: Boolean,
    timerActive: Boolean,
    animated: Boolean,
    onArtist: () -> Unit,
    onTimer: () -> Unit,
    onFavorite: () -> Unit,
    onMore: () -> Unit
) {
    val strings = LocalDerbisStrings.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 23.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = track.title,
                color = Color.White,
                fontSize = 17.6.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().derbisMarquee(enabled = animated, repeatDelayMillis = 3_200)
            )
            Text(
                text = track.artist,
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 14.4.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .derbisPressable(
                        onClick = onArtist,
                        role = Role.Button,
                        onClickLabel = strings.openArtist,
                        pressedScale = DerbisPressScale.Row
                    )
                    .padding(vertical = 4.dp)
            )
        }
        DefaultPlayerButton(
            icon = Icons.Rounded.Timer,
            label = strings.sleepTimer,
            iconSize = 23.dp,
            tint = if (timerActive) DefaultSkinDesign.favorite else Color.White.copy(alpha = 0.65f),
            onClick = onTimer,
            modifier = Modifier.width(44.dp).height(48.dp)
        )
        DefaultPlayerButton(
            icon = if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            label = strings.favorite,
            iconSize = 24.dp,
            tint = if (favorite) DefaultSkinDesign.favorite else Color.White.copy(alpha = 0.85f),
            onClick = onFavorite,
            modifier = Modifier.width(44.dp).height(48.dp),
            checked = favorite
        )
        DefaultPlayerButton(
            icon = Icons.Rounded.MoreVert,
            label = strings.more,
            iconSize = 24.dp,
            tint = Color.White.copy(alpha = 0.85f),
            onClick = onMore,
            modifier = Modifier.width(44.dp).height(48.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DefaultPlayerSeek(trackId: String, positionMs: Long, durationMs: Long, accent: Color, onSeek: (Float) -> Unit) {
    val strings = LocalDerbisStrings.current
    var dragged by remember(trackId) { mutableStateOf<Float?>(null) }
    val played = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val fraction = dragged ?: played
    val sliderState = rememberSliderState(value = fraction, trackRange = 0f..1f)
    SideEffect { sliderState.value = fraction }
    val shownMs = if (dragged != null) (fraction * durationMs).toLong() else positionMs
    val spec by rememberPlayerAudioSpec()
    val bitrate = remember(spec) { spec.bitrateKbps?.let { "$it kbps" }.orEmpty() }
    val openPipeline = LocalOpenAudioPipeline.current
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 19.dp)) {
        Slider(
            state = sliderState,
            onValueChange = { dragged = it },
            onValueChangeFinished = {
                dragged?.let(onSeek)
                dragged = null
            },
            enabled = durationMs > 0,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = strings.nowPlaying },
            thumb = {
                Box(Modifier.size(14.dp).background(accent, CircleShape))
            },
            track = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .background(Color.White.copy(alpha = 0.22f), CircleShape)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(fraction)
                            .height(5.dp)
                            .background(accent, CircleShape)
                    )
                }
            }
        )
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            DefaultPlayerTime(formatSeekbarMillis(shownMs), TextAlign.Start, Modifier.width(56.dp))
            // The quality badge — OPUS, FLAC, HI-FI, LOSSLESS, DOLBY ATMOS — centred under the
            // seekbar. It renders nothing until the stream resolves a quality worth naming.
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PlayerLiveQualityBadge(
                    tint = Color.White.copy(alpha = 0.95f),
                    containerColor = Color.White.copy(alpha = 0.16f),
                    borderColor = Color.White.copy(alpha = 0.30f),
                    onClick = openPipeline,
                    modifier = Modifier,
                    large = true
                )
                if (bitrate.isNotEmpty()) {
                    Text(
                        text = bitrate,
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 9.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            DefaultPlayerTime(
                "-" + formatSeekbarMillis((durationMs - shownMs).coerceAtLeast(0L)),
                TextAlign.End,
                Modifier.width(56.dp)
            )
        }
    }
}

@Composable
private fun DefaultPlayerTime(text: String, align: TextAlign, modifier: Modifier) {
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.65f),
        fontSize = 11.1.sp,
        textAlign = align,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
private fun DefaultPlayerTransport(state: DerbisUiState, labels: PlayerControlLabels, viewModel: PlayerViewModel) {
    val repeatOn = state.repeatMode != RepeatMode.Off
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DefaultPlayerMode(Icons.Rounded.Shuffle, labels.shuffle, state.shuffleEnabled, viewModel::toggleShuffle)
        DefaultPlayerButton(Icons.Rounded.SkipPrevious, labels.previous, 28.dp, Color.White, onClick = viewModel::previous, modifier = Modifier.size(52.dp))
        Box(modifier = Modifier.size(72.dp), contentAlignment = Alignment.Center) {
            if (state.isResolving) {
                DerbisLoadingIndicator(color = Color.White, modifier = Modifier.size(44.dp))
            } else {
                DefaultPlayerButton(
                    icon = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    label = if (state.isPlaying) labels.pause else labels.play,
                    iconSize = 50.dp,
                    tint = Color.White,
                    onClick = viewModel::togglePlay,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        DefaultPlayerButton(Icons.Rounded.SkipNext, labels.next, 28.dp, Color.White, onClick = viewModel::next, modifier = Modifier.size(52.dp))
        DefaultPlayerMode(
            if (state.repeatMode == RepeatMode.One) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            labels.repeat,
            repeatOn,
            viewModel::toggleRepeat
        )
    }
}

@Composable
private fun DefaultPlayerMode(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    DefaultPlayerButton(
        icon = icon,
        label = label,
        iconSize = 23.dp,
        tint = if (active) DefaultSkinDesign.modeActive.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.65f),
        container = if (active) DefaultSkinDesign.modeActiveContainer.copy(alpha = 0.20f) else Color.Transparent,
        shape = RoundedCornerShape(percent = 25),
        onClick = onClick,
        modifier = Modifier.size(48.dp),
        checked = active
    )
}

@Composable
private fun DefaultPlayerBottomBar(viewModel: PlayerViewModel) {
    val strings = LocalDerbisStrings.current
    val openPipeline = LocalOpenAudioPipeline.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val item = Modifier.width(70.dp).height(48.dp)
        val tint = Color.White.copy(alpha = 0.85f)
        DefaultPlayerButton(Icons.AutoMirrored.Rounded.QueueMusic, strings.queue, 24.dp, tint, onClick = viewModel::openQueue, modifier = item)
        DefaultPlayerButton(Icons.Rounded.Radio, strings.mix, 24.dp, tint, onClick = viewModel::startSongRadio, modifier = item)
        DefaultPlayerButton(Icons.Rounded.Lyrics, strings.showLyrics, 24.dp, tint, onClick = viewModel::openLyrics, modifier = item)
        if (openPipeline != null) {
            DefaultPlayerButton(Icons.Rounded.Info, strings.audioQuality, 24.dp, tint, onClick = openPipeline, modifier = item)
        }
    }
}

@Composable
private fun DefaultPlayerButton(
    icon: ImageVector,
    label: String,
    iconSize: Dp,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    container: Color = Color.Transparent,
    shape: Shape = CircleShape,
    checked: Boolean? = null
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(container)
            .derbisPressable(
                onClick = onClick,
                role = if (checked == null) Role.Button else Role.Switch,
                pressedScale = DerbisPressScale.Control
            )
            .semantics { if (checked != null) toggleableState = ToggleableState(checked) },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(iconSize))
    }
}
