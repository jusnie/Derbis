package com.yasuda.derbis.ui.player
import com.yasuda.derbis.ui.derbisSafeTopPadding


import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.domain.RepeatMode
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.ui.rememberSpotifyCoverTone
import com.yasuda.derbis.ui.components.DerbisLoadingIndicator
import com.yasuda.derbis.ui.components.PlayerControlLabels
import com.yasuda.derbis.ui.components.formatSeekbarMillis
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.theme.*

@Composable
internal fun SpotifyPlayerScene(
    track: Track, slots: PlayerDeckSlots, artworkCap: Dp,
    metadata: @Composable () -> Unit, transport: @Composable () -> Unit, modifier: Modifier = Modifier
) {
    val tone by rememberSpotifyCoverTone(track, SpotifyDesign::heroSurface)
    val field = Brush.verticalGradient(0f to tone, 0.62f to lerp(tone, SpotifyDesign.base, 0.55f), 1f to lerp(tone, SpotifyDesign.base, 0.8f))
    BoxWithConstraints(modifier.fillMaxSize().background(field).derbisSafeTopPadding().navigationBarsPadding()) {
        val gutter = 24.dp
        val artSize = minOf(maxWidth - gutter * 2, maxHeight * 0.46f, artworkCap)
        val viewport = maxHeight
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Column(Modifier.fillMaxWidth().heightIn(min = viewport), verticalArrangement = Arrangement.SpaceBetween) {
                Box(Modifier.padding(horizontal = 4.dp)) { slots.header() }
                Box(Modifier.fillMaxWidth().padding(horizontal = gutter, vertical = 8.dp), contentAlignment = Alignment.Center) {
                    slots.stage(track, Modifier.size(artSize), SpotifyDesign.cornerLarge)
                }
                Column(Modifier.fillMaxWidth().padding(horizontal = gutter), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    metadata()
                    slots.progress(PlayerProgressStyle.Classic)
                }
                Box(Modifier.padding(horizontal = 12.dp)) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { transport() }
                }
                Column(Modifier.fillMaxWidth().padding(start = gutter, end = gutter, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    slots.engagement(track)
                    slots.dock(track)
                }
            }
        }
    }
}

@Composable
internal fun SpotifyTransport(
    playing: Boolean, resolving: Boolean, shuffle: Boolean, repeat: RepeatMode,
    labels: PlayerControlLabels, onShuffle: () -> Unit, onPrevious: () -> Unit,
    onToggle: () -> Unit, onNext: () -> Unit, onRepeat: () -> Unit, modifier: Modifier = Modifier
) {
    Row(modifier.fillMaxWidth().height(96.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
        SpotifyModeToggle(Icons.Rounded.Shuffle, labels.shuffle, shuffle, onShuffle)
        IconButton(onClick = onPrevious, modifier = Modifier.size(52.dp)) {
            Icon(Icons.Rounded.SkipPrevious, labels.previous, tint = SpotifyDesign.text, modifier = Modifier.size(42.dp))
        }
        Box(
            Modifier.size(96.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onToggle)
                .semantics { contentDescription = if (playing) labels.pause else labels.play },
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.size(72.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                if (resolving) DerbisLoadingIndicator(color = Color.Black, modifier = Modifier.size(28.dp))
                else Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(40.dp))
            }
        }
        IconButton(onClick = onNext, modifier = Modifier.size(52.dp)) {
            Icon(Icons.Rounded.SkipNext, labels.next, tint = SpotifyDesign.text, modifier = Modifier.size(42.dp))
        }
        SpotifyModeToggle(
            if (repeat == RepeatMode.One) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, labels.repeat, repeat != RepeatMode.Off, onRepeat,
            stateLabel = when (repeat) {
                RepeatMode.All -> androidx.compose.ui.res.stringResource(com.yasuda.derbis.R.string.notification_repeat_all)
                RepeatMode.One -> androidx.compose.ui.res.stringResource(com.yasuda.derbis.R.string.notification_repeat_one)
                else -> null
            }
        )
    }
}

@Composable
private fun SpotifyModeToggle(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit, stateLabel: String? = null) {
    Column(
        Modifier.size(48.dp).clip(CircleShape).toggleable(value = active, role = Role.Switch, onValueChange = { onClick() })
            .semantics {
                contentDescription = label
                if (stateLabel != null) stateDescription = stateLabel
            },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = if (active) SpotifyDesign.green else SpotifyDesign.text, modifier = Modifier.size(32.dp))
        Box(Modifier.padding(top = 3.dp).size(4.dp).clip(CircleShape).background(if (active) SpotifyDesign.green else Color.Transparent))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SpotifySeekbar(positionMs: Long, bufferedMs: Long, durationMs: Long, onSeek: (Float) -> Unit, modifier: Modifier = Modifier,
    timeFontSize: TextUnit = 11.sp, timeColor: Color = SpotifyDesign.subdued, timeFontWeight: FontWeight? = null,
    showThumb: Boolean = true
) {
    var dragging by remember(durationMs) { mutableStateOf<Float?>(null) }
    val fraction = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val sliderState = rememberSliderState(value = dragging ?: fraction, trackRange = 0f..1f)
    val seekLabel = LocalDerbisStrings.current.gestureActionSeek
    val shape = RoundedCornerShape(2.dp)
    SideEffect { sliderState.value = dragging ?: fraction }
    Column(modifier.fillMaxWidth()) {
        Slider(
            state = sliderState, onValueChange = { dragging = it },
            onValueChangeFinished = { dragging?.let(onSeek); dragging = null },
            enabled = durationMs > 0L, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { contentDescription = seekLabel },
            // A zero-width thumb leaves a continuous line with no knob or thumb gap.
            // Keep the Slider itself for touch/keyboard/accessibility seeking.
            thumb = {
                if (showThumb) Box(Modifier.size(if (dragging != null) 12.dp else 8.dp).clip(CircleShape).background(Color.White))
                else Spacer(Modifier.size(0.dp))
            },
            track = { state ->
                Box(Modifier.fillMaxWidth().height(5.dp).clip(shape).background(Color.White.copy(alpha = 0.3f))) {
                    val buffered = if (durationMs > 0L) (bufferedMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
                    Box(Modifier.fillMaxWidth(buffered).fillMaxHeight().background(Color.White.copy(alpha = 0.12f)))
                    Box(Modifier.fillMaxWidth(state.value.coerceIn(0f, 1f)).fillMaxHeight().clip(shape).background(if (dragging != null) SpotifyDesign.green else Color.White))
                }
            }
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatSeekbarMillis(dragging?.let { (durationMs * it).toLong() } ?: positionMs), style = MaterialTheme.typography.labelSmall, fontSize = timeFontSize, color = timeColor, fontWeight = timeFontWeight)
            Text(formatSeekbarMillis(durationMs), style = MaterialTheme.typography.labelSmall, fontSize = timeFontSize, color = timeColor, fontWeight = timeFontWeight)
        }
    }
}
