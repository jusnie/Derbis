package com.yasuda.derbis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.i18n.DerbisYouTubeMusicSkinStrings
import com.yasuda.derbis.ui.player.YouTubeMusicSeekbar
import com.yasuda.derbis.ui.theme.YouTubeMusicDesign
import com.yasuda.derbis.viewmodel.DerbisUiState

/** YouTube-only shell; selection, swipe removal and reorder remain owned by QueueOverlay. */
@Composable
internal fun YouTubeMusicQueueContent(state: DerbisUiState, current: Track?, entries: List<QueueEntry>,
    list: LazyListState, row: @Composable (Int, QueueEntry, Modifier) -> Unit,
    selection: @Composable () -> Unit, output: @Composable () -> Unit,
    onClose: () -> Unit, onSeek: (Float) -> Unit, onSave: () -> Unit, onClear: () -> Unit,
    onRadio: () -> Unit, onJam: () -> Unit, onCurrentMore: () -> Unit, onUndo: (() -> Unit)?, transport: @Composable () -> Unit) {
    val s = LocalDerbisStrings.current
    val copy = DerbisYouTubeMusicSkinStrings.forCode(s.code)
    Column(Modifier.fillMaxSize().background(YouTubeMusicDesign.background).derbisSafeTopPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(vertical = 12.dp)) {
                Text(copy.upNext, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                current?.let { Text(it.album.ifBlank { it.artist }, color = YouTubeMusicDesign.textSecondary,
                    fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            YouTubeMusicIconAction(Icons.Rounded.Close, s.close, onClose)
        }
        LazyColumn(Modifier.weight(1f), state = list, contentPadding = PaddingValues(bottom = 24.dp)) {
            if (current != null) item("current-track") {
                YouTubeMusicSongRow(current, current.artist, true, copy.explicit,
                    onClick = onClose, onMore = onCurrentMore, compact = true,
                    background = YouTubeMusicDesign.surface)
            }
            item("queue-actions") {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onSave) { Text(copy.save, color = Color.White) }
                    TextButton(onClick = onClear, enabled = entries.isNotEmpty()) { Text(s.clear, color = YouTubeMusicDesign.textSecondary) }
                    TextButton(onClick = onJam) { Text(s.jamListenTogether, color = Color.White) }
                    if (onUndo != null) TextButton(onClick = onUndo) { Text(s.undoRemoval, color = Color.White) }
                }
            }
            item("radio") {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s.continuousRadio, color = Color.White, fontSize = 16.sp)
                        Text(s.continuousRadioSubtitle, color = YouTubeMusicDesign.textSecondary, fontSize = 12.sp)
                    }
                    Switch(checked = state.radioEnabled, onCheckedChange = { onRadio() },
                        modifier = Modifier.semantics { contentDescription = s.continuousRadio })
                }
            }
            item("selection") { selection() }
            if (entries.isEmpty()) item("empty") {
                Text(s.queueEmpty, color = YouTubeMusicDesign.textSecondary, modifier = Modifier.padding(24.dp))
            }
            itemsIndexed(entries, key = { _, entry -> entry.key }) { index, entry -> row(index, entry, Modifier) }
            item("output") { Box(Modifier.padding(horizontal = 16.dp)) { output() } }
        }
        transport()
        Box(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
            YouTubeMusicSeekbar(state.positionMs, state.bufferedPositionMs, state.durationMs, onSeek)
        }
    }
}
