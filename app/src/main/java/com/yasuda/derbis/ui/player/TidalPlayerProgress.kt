package com.yasuda.derbis.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.ui.components.formatSeekbarMillis
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings

/** A single drawing plane keeps the thin rail, buffer and rectangular scrubber centered. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TidalPlayerProgress(positionMs: Long, bufferedPositionMs: Long, durationMs: Long,
    onSeek: (Float) -> Unit, modifier: Modifier = Modifier) {
    var drag by remember(durationMs) { mutableStateOf<Float?>(null) }
    val progress = tidalProgressFraction(positionMs, durationMs)
    val slider = rememberSliderState(value = progress, trackRange = 0f..1f)
    // Synchronize on release as well as playback ticks; don't retain a cancelled drag value.
    SideEffect { slider.value = drag ?: progress }
    val seekLabel = LocalDerbisStrings.current.gestureActionSeek
    Column(modifier.fillMaxWidth()) {
        Slider(state = slider, onValueChange = { drag = it.coerceIn(0f, 1f) },
            onValueChangeFinished = { drag?.let(onSeek); drag = null }, enabled = durationMs > 0L,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { contentDescription = seekLabel },
            // Material owns tap/drag, keyboard and accessibility. Draw the handle ourselves
            // with the rail, not in Material's independently positioned thumb slot.
            // The transparent slot keeps Material's measured/accessible target 48dp tall.
            thumb = { Spacer(Modifier.width(0.dp).height(48.dp)) },
            track = { state ->
                Canvas(Modifier.fillMaxWidth().height(10.dp)) {
                    val railHeight = 2.dp.toPx()
                    val railY = center.y - railHeight / 2f
                    val geometry = tidalProgressGeometry(size.width, 3.dp.toPx(), state.value,
                        tidalProgressFraction(bufferedPositionMs, durationMs))
                    drawRect(Color.White.copy(alpha = 0.22f), Offset(0f, railY), Size(size.width, railHeight))
                    if (durationMs > 0L) {
                        drawRect(Color.White.copy(alpha = 0.32f), Offset(0f, railY), Size(geometry.bufferedEndPx, railHeight))
                        drawRect(Color.White, Offset(0f, railY), Size(geometry.playedEndPx, railHeight))
                        drawRect(Color.White, Offset(geometry.thumbLeftPx, center.y - size.height / 2f),
                            Size(geometry.thumbWidthPx, size.height))
                    }
                }
            })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val elapsed = drag?.let { (it * durationMs.coerceAtLeast(0L)).toLong() }
                ?: positionMs.coerceIn(0L, durationMs.coerceAtLeast(0L))
            Text(formatSeekbarMillis(elapsed), color = Color.White.copy(alpha = TidalMutedContentAlpha), fontSize = 10.sp, lineHeight = 12.sp)
            Text(formatSeekbarMillis(durationMs.coerceAtLeast(0L)),
                color = Color.White.copy(alpha = TidalMutedContentAlpha), fontSize = 10.sp, lineHeight = 12.sp)
        }
    }
}
