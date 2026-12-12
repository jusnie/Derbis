package com.yasuda.derbis.ui.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.yasuda.derbis.domain.*
import java.time.LocalDate
import java.time.ZoneId

/** Original, deterministic local fixture. Hosts production recap/receipt/story, not provider E2E. */
@Composable
internal fun TidalRecapAuditContent(mode: String) {
    val currentYear = LocalDate.now().year
    var year by remember { mutableStateOf(currentYear) }
    var route by remember { mutableStateOf(if (mode == "recap-entry") "entry" else "recap") }
    var retrySucceeded by remember { mutableStateOf(false) }
    val empty = mode == "recap-empty"
    val snapshot = remember(year, empty) {
        val daily = (1..minOf(10, if (year == currentYear) LocalDate.now().monthValue else 12)).map { month ->
            ListeningInsightsActivityPoint(LocalDate.of(year, month, 1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                (month + 3) * 540_000L, (month + 3) * 3)
        }
        ListeningInsightsSnapshot(
            period = ListeningInsightsPeriod.HalfYear,
            metrics = if (empty) ListeningInsightsMetrics() else ListeningInsightsMetrics(
                listenedMs = 1_447_260_000L, countedPlays = 8421, distinctTracks = 1273, distinctArtists = 218),
            topArtists = if (empty) emptyList() else listOf("Derbis Studio", "Quiet Avenue", "The Midnight Letters", "Silver Coast", "Sunday Architecture")
                .mapIndexed { i, name -> ListeningInsightsArtist(name, plays = 913 - i * 113) },
            topTracks = if (empty) emptyList() else listOf("After the Rain", "A Place Called Home", "Somewhere Between the City and the Sea", "Morning Light", "Stay for a While")
                .mapIndexed { i, title -> ListeningInsightsTrack("recap-$i", title, "Derbis Studio", plays = 217 - i * 17) },
            topAlbums = if (empty) emptyList() else listOf("Open Windows", "The Long Way Home", "Small Hours")
                .mapIndexed { i, name -> ListeningInsightsAlbum(name, "Derbis Studio", plays = 421 - i * 71) },
            yearlyDailyActivity = daily,
            activity = daily, activeDays = if (empty) 0 else 158,
            biggestDay = if (empty) null else ListeningInsightsBiggestDay(LocalDate.of(year, 3, 14), 23_400_000L, 142)
        )
    }
    val state = ListeningWrappedState(year, snapshot.takeUnless { mode == "recap-loading" || (mode == "recap-error" && !retrySucceeded) },
        loading = mode == "recap-loading", failed = mode == "recap-error" && !retrySucceeded,
        years = listOf(currentYear, currentYear - 1, currentYear - 2))
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        when (route) {
            "entry" -> Column(Modifier.statusBarsPadding()) {
                TidalListeningShareEntries(year, { route = "recap" }, { route = "receipt" })
            }
            "recap" -> TidalListeningRecap(state, { route = "entry" }, { year = it }, { retrySucceeded = true }, { route = "story" })
            "story" -> ListeningWrappedStory(state, Color.White, { route = "recap" }, { year = it })
            "receipt" -> ListeningReceiptSheet(ListeningInsightsUiState(snapshot = snapshot, loading = false), Color.White,
                {}, { route = "entry" })
        }
    }
}
