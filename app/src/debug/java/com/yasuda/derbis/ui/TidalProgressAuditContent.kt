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
import com.yasuda.derbis.ui.player.TidalPlayerProgress
import java.io.File

/** Real production progress component; stateful seek callback probe, not audio playback E2E. */
@Composable
internal fun TidalProgressAuditContent(events: File) {
    var position by remember { mutableStateOf(22_000L) }
    var duration by remember { mutableStateOf(210_000L) }
    Column(Modifier.fillMaxSize().background(Color(0xFF506D75)).safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Production TIDAL progress · callback fixture", color = Color.White)
        Spacer(Modifier.height(24.dp))
        TidalPlayerProgress(position, 140_000L, duration, onSeek = { fraction ->
            position = (fraction * duration).toLong()
            events.appendText("$fraction\n")
        })
        TextButton(onClick = { duration = 0L; position = 0L }) { Text("Unknown duration", color = Color.White) }
    }
}

/** Missing first portrait and failed second image must not change either callback index. */
@Composable
internal fun TidalArtistAuditContent() {
    var selected by remember { mutableStateOf(-1) }
    val artists = remember {
        listOf(
            com.yasuda.derbis.domain.ArtistHit("First artist", "", "", 0, 0, "first"),
            com.yasuda.derbis.domain.ArtistHit("Second artist", "", "file:///missing-audit-portrait.png", 0, 0, "second")
        )
    }
    Column(Modifier.fillMaxSize().background(Color(0xFF172936)).safeDrawingPadding(),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Selected artist: $selected", color = Color.White)
        com.yasuda.derbis.ui.player.TidalArtistPortraits(artists) { selected = it }
    }
}
