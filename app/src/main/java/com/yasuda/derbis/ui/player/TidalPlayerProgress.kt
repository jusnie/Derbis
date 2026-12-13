package com.yasuda.derbis.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.ui.components.formatSeekbarMillis

/** Thin mobile-reference rail. Position, buffer and seeking remain owned by the production player. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TidalPlayerProgress(positionMs: Long, bufferedPositionMs: Long, durationMs: Long,
    onSeek: (Float) -> Unit, modifier: Modifier = Modifier) {
    var drag by remember { mutableStateOf<Float?>(null) }
    val progress = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val slider = rememberSliderState(value = progress, trackRange = 0f..1f)
    LaunchedEffect(progress) { if (drag == null) slider.value = progress }
    val colors = SliderDefaults.colors(activeTrackColor = Color.White, inactiveTrackColor = Color.White.copy(alpha = 0.22f))
    Column(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth()) {
            val buffer = if (durationMs > 0) (bufferedPositionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
            // Buffer is a quiet underlay, not a separate invented quality indicator.
            Box(Modifier.fillMaxWidth(buffer).height(2.dp).background(Color.White.copy(alpha = 0.12f))
                .align(androidx.compose.ui.Alignment.CenterStart))
            Slider(state = slider, onValueChange = { slider.value = it; drag = it },
                onValueChangeFinished = { drag?.let(onSeek); drag = null }, enabled = durationMs > 0,
                colors = colors, thumb = { Box(Modifier.width(3.dp).height(10.dp).background(Color.White)) },
                track = { SliderDefaults.Track(sliderState = it, colors = colors, modifier = Modifier.height(2.dp),
                    drawStopIndicator = null, thumbTrackGapSize = 0.dp) }, modifier = Modifier.fillMaxWidth().height(24.dp))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val elapsed = drag?.let { (it * durationMs).toLong() } ?: positionMs
            Text(formatSeekbarMillis(elapsed), color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp, lineHeight = 12.sp)
            Text(formatSeekbarMillis(durationMs),
                color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp, lineHeight = 12.sp)
        }
    }
}
