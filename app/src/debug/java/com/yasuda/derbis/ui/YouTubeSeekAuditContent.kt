package com.yasuda.derbis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.yasuda.derbis.ui.player.YouTubeMusicSeekbar

/** Only a debug state harness: the seek component and its pointer handling are production. */
@Composable
internal fun YouTubeSeekAuditContent() {
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(100_000L) }
    var track by remember { mutableIntStateOf(0) }
    var event by remember { mutableStateOf("Ready") }
    LaunchedEffect(event) { android.util.Log.i("YouTubeSkinEvent", event) }
    Column(Modifier.fillMaxSize().background(Color.Black).derbisSafeTopPadding().padding(top = 100.dp)) {
        Text("Seek fixture", color = Color.White)
        YouTubeMusicSeekbar(position, 90_000L, duration, {
            position = (duration * it).toLong(); event = "Seek:$it"
        }, trackId = track.toString())
        Text(event, color = Color.White)
        TextButton(onClick = { position = 0L; event = "Start" }) { Text("Start") }
        TextButton(onClick = { position = 50_000L; event = "Middle" }) { Text("Middle") }
        TextButton(onClick = { position = 100_000L; event = "End" }) { Text("End") }
        TextButton(onClick = { duration = 0L; position = 0L; event = "Unknown" }) { Text("Unknown duration") }
        TextButton(onClick = { track++; duration = 100_000L; position = 0L; event = "Switch:$track" }) { Text("Switch track") }
    }
}
