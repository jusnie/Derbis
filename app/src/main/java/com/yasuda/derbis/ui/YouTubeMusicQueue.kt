package com.yasuda.derbis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.domain.Track
import com.yasuda.derbis.ui.i18n.systemPlayerCopy
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.i18n.DerbisYouTubeMusicSkinStrings
import com.yasuda.derbis.ui.player.YouTubeMusicSeekbar
import com.yasuda.derbis.ui.theme.YouTubeMusicDesign
import com.yasuda.derbis.viewmodel.DerbisUiState

/** Complementary queue: the selected reference repository does not supply a queue screen.
 * Shared QueueOverlay still owns identity, selection, swipe removal, reorder and dialogs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun YouTubeMusicQueueContent(state: DerbisUiState, current: Track?, entries: List<QueueEntry>,
    list: LazyListState, row: @Composable (Int, QueueEntry, Modifier) -> Unit,
    selection: @Composable () -> Unit, output: @Composable () -> Unit,
    onClose: () -> Unit, onSeek: (Float) -> Unit, onSave: () -> Unit, onClear: () -> Unit,
    onRadio: () -> Unit, onJam: () -> Unit, onCurrentMore: () -> Unit, onUndo: (() -> Unit)?, transport: @Composable () -> Unit) {
    val s = LocalDerbisStrings.current
    val copy = DerbisYouTubeMusicSkinStrings.forCode(s.code)
    var menu by remember { mutableStateOf(false) }
    var showOutput by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(YouTubeMusicDesign.background).derbisSafeTopPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 4.dp).testTag("youtube-queue-header"), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(copy.upNext, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                current?.let { Text(it.album.ifBlank { it.artist }, color = YouTubeMusicDesign.textSecondary,
                    fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            TextButton(onClick = onSave) { Text(copy.save, color = Color.White) }
            Box {
                YouTubeMusicIconAction(Icons.Rounded.MoreVert, s.more, { menu = true })
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem(text = { Text(s.clear) }, enabled = entries.isNotEmpty(), onClick = { menu = false; onClear() })
                    DropdownMenuItem(text = { Text(s.jamListenTogether) }, onClick = { menu = false; onJam() })
                    if (onUndo != null) DropdownMenuItem(text = { Text(s.undoRemoval) }, onClick = { menu = false; onUndo() })
                    DropdownMenuItem(text = { Text(s.systemPlayerCopy().outputTitle) }, onClick = { menu = false; showOutput = true })
                }
            }
            YouTubeMusicIconAction(Icons.Rounded.Close, s.close, onClose)
        }
        // Now-playing context and one correctly aligned progress strip, then compact transport.
        // No second full-size player or persistent system-volume slider beneath the queue.
        current?.let {
            YouTubeMusicSongRow(it, it.artist, true, copy.explicit,
                onClick = onClose, onMore = onCurrentMore, compact = true,
                background = YouTubeMusicDesign.surface)
        }
        YouTubeMusicSeekbar(state.positionMs, state.bufferedPositionMs, state.durationMs, onSeek,
            trackId = current?.id.orEmpty(), showTimes = false)
        Box(Modifier.testTag("youtube-queue-transport")) { transport() }
        LazyColumn(Modifier.weight(1f).testTag("youtube-queue-list"), state = list, contentPadding = PaddingValues(bottom = 24.dp)) {
            item("radio") {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(s.continuousRadio, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Switch(checked = state.radioEnabled, onCheckedChange = { onRadio() },
                        modifier = Modifier.testTag("youtube-queue-radio").semantics { contentDescription = s.continuousRadio })
                }
            }
            item("selection") { selection() }
            if (entries.isEmpty()) item("empty") {
                Text(s.queueEmpty, color = YouTubeMusicDesign.textSecondary, modifier = Modifier.padding(24.dp))
            }
            itemsIndexed(entries, key = { _, entry -> entry.key }) { index, entry -> row(index, entry, Modifier) }
        }
    }
    if (showOutput) ModalBottomSheet(onDismissRequest = { showOutput = false }, containerColor = YouTubeMusicDesign.surface) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).navigationBarsPadding()) { output() }
    }
}
