package com.yasuda.derbis.ui.insights

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.yasuda.derbis.ui.derbisSafeTopPadding
import com.yasuda.derbis.ui.i18n.LocalDerbisStrings
import com.yasuda.derbis.ui.settings.SettingsIcons
import java.text.NumberFormat
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

private val RecapWhite = Color(0xFFF7F7F7)
private val RecapMuted = Color(0xFFA7A7A7)
private val RecapSurface = Color(0xFF161616)

/** Original Derbis adaptation of the scrolling Rewind pattern, not a TIDAL account integration. */
@Composable
internal fun TidalListeningRecap(
    state: ListeningWrappedState,
    onClose: () -> Unit,
    onSelectYear: (Int) -> Unit,
    onRetry: () -> Unit,
    onWatchStory: () -> Unit,
) {
    val strings = LocalDerbisStrings.current
    val copy = TidalRecapCopy.forCode(strings.code)
    val locale = remember(strings.code) { Locale.forLanguageTag(strings.code) }
    val number = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    val now = remember(state.year, state.snapshot) { System.currentTimeMillis() }
    val currentYear = LocalDate.now().year
    val snapshot = state.snapshot?.takeIf { it.hasSignal }
    var shareVisible by rememberSaveable(state.year) { mutableStateOf(false) }
    val list = key(state.year) { rememberLazyListState() }
    val months = remember(state.year, snapshot, now) {
        TidalRecapModel.months(state.year, snapshot?.yearlyDailyActivity.orEmpty(), now, ZoneId.systemDefault())
    }
    BackHandler(onBack = onClose)
    Box(Modifier.fillMaxSize().background(Color.Black).semantics { paneTitle = copy.recap }) {
        LazyColumn(state = list, modifier = Modifier.fillMaxSize().derbisSafeTopPadding().navigationBarsPadding(),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)) {
            item(key = "header") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(copy.record, color = RecapMuted, fontSize = 10.sp, letterSpacing = 1.8.sp,
                        modifier = Modifier.weight(1f))
                    IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                        Icon(SettingsIcons.Close, strings.close, tint = RecapWhite)
                    }
                }
            }
            item(key = "year") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val size = minOf(82f, maxWidth.value / (2.7f * LocalDensity.current.fontScale))
                        Text(state.year.takeIf { it > 0 }?.toString().orEmpty(), color = RecapWhite,
                            fontSize = size.sp, lineHeight = (size * 1.1f).sp, fontWeight = FontWeight.Black, letterSpacing = (-2).sp)
                    }
                    Text(strings.wrappedYearInMusic, color = RecapWhite, fontSize = 24.sp,
                        fontWeight = FontWeight.Medium, modifier = Modifier.semantics { heading() })
                    if (state.year == currentYear) Text(copy.soFar, color = RecapMuted, fontSize = 11.sp, letterSpacing = 2.sp)
                }
            }
            if (state.years.distinct().size > 1) item(key = "years") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.selectableGroup()) {
                    items(state.years.distinct(), key = { it }) { year ->
                        val selected = year == state.year
                        Text(year.toString(), color = if (selected) Color.Black else RecapWhite,
                            fontSize = 14.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.clip(CircleShape)
                                .background(if (selected) RecapWhite else RecapSurface)
                                .heightIn(min = 48.dp)
                                .clickable(role = Role.RadioButton) { if (!selected) onSelectYear(year) }
                                .semantics { this.selected = selected }
                                .padding(horizontal = 20.dp, vertical = 14.dp))
                    }
                }
            }
            when {
                state.loading -> item(key = "loading") {
                    Box(Modifier.fillMaxWidth().heightIn(min = 240.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = RecapWhite, modifier = Modifier.size(32.dp))
                    }
                }
                state.failed -> item(key = "error") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(strings.insightsError, color = RecapMuted)
                        RecapAction(copy.retry, SettingsIcons.Restore, onRetry)
                    }
                }
                snapshot == null -> item(key = "empty") { Text(copy.empty, color = RecapMuted) }
                else -> {
                    item(key = "minutes") {
                        RecapRule()
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val value = number.format(snapshot.metrics.listenedMs / 60_000L)
                            val size = minOf(64f, maxWidth.value / (value.length.coerceAtLeast(1) * 0.7f * LocalDensity.current.fontScale))
                            Text(value, color = RecapWhite, fontSize = size.sp, lineHeight = (size * 1.1f).sp,
                                fontWeight = FontWeight.Black, letterSpacing = (-1).sp)
                        }
                        Text(strings.receiptMinutesListened, color = RecapMuted, fontSize = 12.sp)
                        Spacer(Modifier.height(20.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            RecapMetric(number.format(snapshot.metrics.countedPlays), strings.wrappedPlaysUnit, Modifier.weight(1f))
                            RecapMetric(number.format(snapshot.metrics.distinctArtists), strings.artists, Modifier.weight(1f))
                        }
                    }
                    if (snapshot.topArtists.isNotEmpty()) {
                        item(key = "artists-heading") { RecapHeading(strings.topArtistsTitle) }
                        itemsIndexed(snapshot.topArtists.take(10), key = { index, _ -> "artist-$index" }) { index, artist ->
                            RecapRank(index + 1, artist.name, "${number.format(artist.plays)} ${strings.wrappedPlaysUnit}", artist.artworkUrl, true)
                        }
                    }
                    if (snapshot.topTracks.isNotEmpty()) {
                        item(key = "tracks-heading") { RecapHeading(strings.topTracksTitle) }
                        itemsIndexed(snapshot.topTracks.take(10), key = { index, _ -> "track-$index" }) { index, track ->
                            RecapRank(index + 1, track.title, track.artist, track.artworkUrl)
                        }
                    }
                    if (snapshot.topAlbums.isNotEmpty()) {
                        item(key = "albums-heading") { RecapHeading(strings.topAlbumsTitle) }
                        itemsIndexed(snapshot.topAlbums.take(10), key = { index, _ -> "album-$index" }) { index, album ->
                            RecapRank(index + 1, album.album, album.artist, album.artworkUrl)
                        }
                    }
                    snapshot.biggestDay?.let { day ->
                        item(key = "biggest-day") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                RecapHeading(strings.wrappedBiggestDayTitle)
                                Text(day.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)),
                                    color = RecapWhite, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                Text("${number.format(day.listenedMs / 60_000L)} ${strings.wrappedMinutesUnit}", color = RecapMuted)
                            }
                        }
                    }
                    item(key = "months-heading") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            RecapHeading(copy.months)
                            Text(strings.wrappedPlaysUnit, color = RecapMuted, fontSize = 12.sp)
                        }
                    }
                    items(months, key = { "month-${it.month}" }) { month ->
                        val label = Month.of(month.month).getDisplayName(TextStyle.FULL, locale)
                        val value = when {
                            month.future -> copy.future
                            month.plays == null -> "—"
                            else -> number.format(month.plays)
                        }
                        val largest = months.mapNotNull { it.plays }.maxOrNull()?.coerceAtLeast(1L) ?: 1L
                        Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
                            contentDescription = "$label: ${if (!month.future && month.plays == null) copy.missing else value}"
                        }, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(label, color = if (month.future) RecapMuted else RecapWhite, modifier = Modifier.weight(1f))
                                Text(value, color = RecapMuted)
                            }
                            if (month.plays != null && month.plays > 0L) Box(Modifier.fillMaxWidth().height(4.dp).background(RecapSurface, CircleShape)) {
                                Box(Modifier.fillMaxWidth((month.plays.toFloat() / largest).coerceIn(0.01f, 1f)).height(4.dp).background(RecapWhite, CircleShape))
                            }
                        }
                    }
                    item(key = "summary") {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            RecapRule()
                            Text(copy.note, color = RecapMuted, fontSize = 12.sp, lineHeight = 18.sp)
                            RecapHeading(copy.summary)
                            RecapAction(copy.share, SettingsIcons.Share) { shareVisible = true }
                            if (state.year == currentYear || snapshot.activeDays >= com.yasuda.derbis.domain.WRAPPED_MIN_ACTIVE_DAYS) {
                                RecapAction(copy.watch, SettingsIcons.Play, onWatchStory)
                            }
                        }
                    }
                }
            }
        }
        if (shareVisible && snapshot != null) {
            ListeningReceiptSheet(
                state = ListeningInsightsUiState(snapshot = snapshot, loading = false),
                accent = RecapWhite, onSelectPeriod = {}, onDismiss = { shareVisible = false }, recapYear = state.year)
        }
    }
}

@Composable
private fun RecapMetric(value: String, label: String, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(value, color = RecapWhite, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text(label, color = RecapMuted, fontSize = 12.sp)
    }
}

@Composable
private fun RecapRule() { Spacer(Modifier.fillMaxWidth().padding(vertical = 12.dp).height(1.dp).background(Color(0xFF242424))) }

@Composable
private fun RecapHeading(text: String) {
    Text(text, color = RecapWhite, fontSize = 40.sp, lineHeight = 44.sp, fontWeight = FontWeight.Medium,
        letterSpacing = (-1.5).sp, modifier = Modifier.padding(top = 16.dp).semantics { heading() })
}

@Composable
private fun RecapRank(rank: Int, title: String, subtitle: String, artwork: String, round: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(56.dp).clip(if (round) CircleShape else RoundedCornerShape(4.dp)).background(RecapSurface),
                contentAlignment = Alignment.Center) {
                Text(title.take(1), color = RecapMuted, fontSize = 22.sp)
                if (artwork.isNotBlank()) AsyncImage(model = artwork, contentDescription = null,
                    modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            Text(String.format(Locale.ROOT, "%02d", rank), color = RecapWhite, fontSize = 25.sp, fontWeight = FontWeight.Medium)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = RecapWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = RecapMuted, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF202020)))
    }
}

@Composable
private fun RecapAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(RecapSurface)
        .clickable(role = Role.Button, onClick = onClick).heightIn(min = 56.dp).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, null, tint = RecapWhite, modifier = Modifier.size(22.dp))
        Text(label, color = RecapWhite, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Icon(SettingsIcons.Chevron, null, tint = RecapMuted, modifier = Modifier.size(18.dp))
    }
}

@Composable
internal fun TidalListeningShareEntries(year: Int, onRecap: () -> Unit, onReceipt: () -> Unit) {
    val strings = LocalDerbisStrings.current
    val copy = TidalRecapCopy.forCode(strings.code)
    Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RecapAction("${copy.recap} $year", SettingsIcons.Restore, onRecap)
        RecapAction(copy.receipt, SettingsIcons.FileOpen, onReceipt)
    }
}
