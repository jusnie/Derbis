package com.yasuda.derbis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.yasuda.derbis.ui.player.AppleMusicSeekbar
import java.io.File

/** Real production progress component; stateful seek callback probe, not audio playback E2E. */
@Composable
internal fun AppleProgressAuditContent(events: File) {
    var position by remember { mutableStateOf(22_000L) }
    var duration by remember { mutableStateOf(210_000L) }
    Column(Modifier.fillMaxSize().background(Color(0xFF506D75)).safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Production Apple progress · callback fixture", color = Color.White)
        Spacer(Modifier.height(24.dp))
        AppleMusicSeekbar(position, 140_000L, duration, onSeek = { fraction ->
            position = (fraction * duration).toLong()
            events.appendText("$fraction\n")
        }, meltStyle = true)
        TextButton(onClick = { duration = 0L; position = 0L }) { Text("Unknown duration", color = Color.White) }
    }
}
