package com.yasuda.derbis.ui.playlistimport

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import com.yasuda.derbis.ui.derbisSafeTopPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yasuda.derbis.nexus.playlistimport.CandidateOrigin
import com.yasuda.derbis.nexus.playlistimport.ImportEntry
import com.yasuda.derbis.nexus.playlistimport.ImportEntryStatus
import com.yasuda.derbis.nexus.playlistimport.ImportFlag
import com.yasuda.derbis.nexus.playlistimport.ImportReviewFilter
import com.yasuda.derbis.nexus.playlistimport.MatchConfidence
import com.yasuda.derbis.nexus.playlistimport.MatchEvaluation
import com.yasuda.derbis.nexus.playlistimport.MatchSignal
import com.yasuda.derbis.nexus.playlistimport.PlaylistImportReview
import com.yasuda.derbis.ui.i18n.PlaylistImportHubCopy
import com.yasuda.derbis.ui.theme.DerbisCyan
import com.yasuda.derbis.ui.theme.DerbisInk
import com.yasuda.derbis.ui.theme.DerbisMuted
import com.yasuda.derbis.ui.theme.DerbisOnAccent
import com.yasuda.derbis.ui.theme.DerbisOrange
import com.yasuda.derbis.ui.theme.DerbisPanel
import com.yasuda.derbis.ui.theme.DerbisPink
import com.yasuda.derbis.ui.theme.DerbisText
import com.yasuda.derbis.viewmodel.PlaylistImportController
import com.yasuda.derbis.viewmodel.PlaylistImportStep
import com.yasuda.derbis.viewmodel.PlaylistImportUiState
import kotlin.math.abs
import androidx.compose.foundation.shape.RoundedCornerShape
import com.yasuda.derbis.ui.theme.obsidianSheetSurface

private const val WIDE_LAYOUT_DP = 840

@Composable
internal fun PlaylistImportReviewScreen(
    state: PlaylistImportUiState,
    copy: PlaylistImportHubCopy,
    controller: PlaylistImportController
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wide = maxWidth >= WIDE_LAYOUT_DP.dp
        val focused = state.focusedPosition?.let { state.entries.getOrNull(it) }
        Row(modifier = Modifier.fillMaxSize()) {
            ReviewList(
                state = state,
                copy = copy,
                controller = controller,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            if (wide && focused != null) {
                Surface(
                    color = DerbisPanel,
                    modifier = Modifier.width(420.dp).fillMaxHeight().derbisSafeTopPadding().navigationBarsPadding()
                ) {
                    TrackReviewContent(focused, state, copy, controller, Modifier.fillMaxSize())
                }
            }
        }
        if (!wide && focused != null) TrackReviewSheet(focused, state, copy, controller)
    }
}

@Composable
private fun ReviewList(
    state: PlaylistImportUiState,
    copy: PlaylistImportHubCopy,
    controller: PlaylistImportController,
    modifier: Modifier
) {
    val counts = state.counts
    val visible = remember(state.entries, state.filter) {
        state.entries.indices.filter { PlaylistImportReview.matches(state.entries[it], state.filter) }
    }
    val saving = state.step == PlaylistImportStep.SAVING
    Box(modifier = modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().derbisSafeTopPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item(key = "top") { ImportTopBar(copy["reviewTitle"], controller::close, copy["back"]) }
            item(key = "hero") {
                state.descriptor?.let { descriptor ->
                    PlaylistImportHero(descriptor, state.entries, counts.total, copy) {
                        Text(
                            copy.format("matchPercent", "percent" to counts.matchPercent),
                            color = DerbisText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            item(key = "name") {
                OutlinedTextField(
                    value = state.playlistName,
                    onValueChange = controller::setPlaylistName,
                    label = { Text(copy["playlistName"]) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    shape = ImportRowShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = DerbisText,
                        unfocusedTextColor = DerbisText,
                        focusedBorderColor = DerbisCyan.copy(alpha = 0.7f),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                        cursorColor = DerbisCyan
                    )
                )
            }
            item(key = "filters") {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        ImportReviewFilter.ALL to "${copy["filterAll"]} ${counts.total}",
                        ImportReviewFilter.MATCHED to "${copy["filterMatched"]} ${counts.matched}",
                        ImportReviewFilter.REVIEW to "${copy["filterReview"]} ${counts.review}",
                        ImportReviewFilter.MISSING to "${copy["filterMissing"]} ${counts.missing + counts.skipped}",
                        ImportReviewFilter.DUPLICATES to "${copy["filterRepeats"]} ${counts.duplicates}",
                        ImportReviewFilter.ERRORS to "${copy["statusError"]} ${counts.errors}"
                    ).forEach { (filter, label) ->
                        FilterChip(
                            selected = state.filter == filter,
                            onClick = { controller.setFilter(filter) },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DerbisCyan.copy(alpha = 0.18f),
                                selectedLabelColor = DerbisText,
                                labelColor = DerbisMuted
                            )
                        )
                    }
                }
            }
            if (state.filter == ImportReviewFilter.REVIEW && counts.review > 0) {
                item(key = "accept-all") {
                    TextButton(onClick = controller::acceptAllSuggestions, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(copy.format("acceptSuggestions", "count" to counts.review), color = DerbisCyan)
                    }
                }
            }
            if (counts.errors > 0) {
                item(key = "retry-errors") {
                    TextButton(onClick = controller::retryUnresolved, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(copy["retryUnresolved"], color = DerbisCyan)
                    }
                }
            }
            items(visible, key = { state.entries[it].identity.position }) { position ->
                ReviewRow(state.entries[position], copy) { controller.openEntry(position) }
            }
        }
        ReviewBottomBar(
            ready = counts.ready,
            attention = counts.review + counts.missing + counts.errors,
            merged = counts.mergedRepeats,
            saving = saving,
            failure = state.failure,
            copy = copy,
            onConfirm = controller::confirm,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun ReviewBottomBar(
    ready: Int,
    attention: Int,
    merged: Int,
    saving: Boolean,
    failure: com.yasuda.derbis.domain.PlaylistImportFailureKind?,
    copy: PlaylistImportHubCopy,
    onConfirm: () -> Unit,
    modifier: Modifier
) {
    val strings = com.yasuda.derbis.ui.i18n.LocalDerbisStrings.current
    val reviewGlass = com.yasuda.derbis.ui.theme.DerbisIsLiquidGlass
    Surface(
        color = if (reviewGlass) Color.Transparent else DerbisInk.copy(alpha = 0.97f),
        modifier = modifier.fillMaxWidth().obsidianSheetSurface(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
    ) {
        Column(
            modifier = Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
            Text(
                copy.format("readyAttention", "ready" to ready, "attention" to attention),
                color = DerbisText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (merged > 0) Text(copy.format("mergedNote", "count" to merged), color = DerbisMuted, fontSize = 12.sp)
            if (failure != null) {
                Text(issueMessage(failure, null, copy, strings.code), color = DerbisPink, fontSize = 12.sp)
            }
            Button(
                onClick = onConfirm,
                enabled = ready > 0 && !saving,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DerbisCyan, contentColor = DerbisOnAccent),
                shape = ImportShape
            ) {
                if (saving) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = DerbisOnAccent, strokeWidth = 2.dp)
                } else {
                    Text(copy.format("importAction", "count" to ready), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private data class StatusVisual(val icon: ImageVector, val tint: Color, val labelKey: String)

private fun statusVisual(entry: ImportEntry): StatusVisual = when (entry.status) {
    ImportEntryStatus.MATCHED, ImportEntryStatus.PENDING -> StatusVisual(Icons.Rounded.CheckCircle, DerbisCyan, "statusMatched")
    ImportEntryStatus.REVIEW -> StatusVisual(Icons.AutoMirrored.Rounded.HelpOutline, DerbisOrange, "statusReview")
    ImportEntryStatus.MISSING -> StatusVisual(Icons.Rounded.RemoveCircleOutline, DerbisPink, "statusMissing")
    ImportEntryStatus.SKIPPED -> StatusVisual(Icons.Rounded.Block, DerbisMuted, "statusSkipped")
    ImportEntryStatus.ERROR -> StatusVisual(Icons.AutoMirrored.Rounded.HelpOutline, DerbisOrange, "statusError")
}

internal fun durationLabel(ms: Long): String {
    if (ms <= 0L) return ""
    val total = ms / 1000
    return "%d:%02d".format(total / 60, total % 60)
}

@Composable
private fun ReviewRow(entry: ImportEntry, copy: PlaylistImportHubCopy, onClick: () -> Unit) {
    val visual = statusVisual(entry)
    val status = copy[visual.labelKey]
    val selected = entry.selected?.candidate
    val description = listOfNotNull(
        entry.identity.label,
        selected?.let { "${it.title} — ${it.artistLine}" },
        copy.format("statusDescription", "status" to status)
    ).joinToString(". ")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ImportRowShape)
            .clickable(onClick = onClick)
            .background(if (entry.status == ImportEntryStatus.REVIEW) DerbisOrange.copy(alpha = 0.05f) else Color.Transparent)
            .heightIn(min = 64.dp)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ArtworkBox(
            url = entry.identity.artworkUrl.ifBlank { selected?.artworkUrl.orEmpty() },
            modifier = Modifier.size(48.dp).clip(ImportRowShape)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(entry.identity.title, color = DerbisText, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(entry.identity.artistLine, color = DerbisMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (selected != null && entry.status != ImportEntryStatus.SKIPPED) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        if (selected.origin == CandidateOrigin.LOCAL) Icons.Rounded.PhoneAndroid else Icons.Rounded.Cloud,
                        contentDescription = null,
                        tint = DerbisMuted,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        "${selected.title} · ${selected.artistLine}",
                        color = DerbisMuted.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (ImportFlag.DUPLICATE_SOURCE in entry.flags || ImportFlag.COLLISION in entry.flags) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Repeat, contentDescription = null, tint = DerbisMuted, modifier = Modifier.size(12.dp))
                    Text(
                        if (ImportFlag.COLLISION in entry.flags) copy["collisionNote"] else copy["repeatedNote"],
                        color = DerbisMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(visual.icon, contentDescription = null, tint = visual.tint, modifier = Modifier.size(16.dp))
                Text(status, color = visual.tint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            val duration = durationLabel(entry.identity.durationMs.takeIf { it > 0 } ?: selected?.durationMs ?: 0L)
            if (duration.isNotBlank()) Text(duration, color = DerbisMuted, fontSize = 11.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackReviewSheet(
    entry: ImportEntry,
    state: PlaylistImportUiState,
    copy: PlaylistImportHubCopy,
    controller: PlaylistImportController
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    ModalBottomSheet(
        onDismissRequest = controller::closeEntry,
        sheetState = sheetState,
        containerColor = DerbisPanel
    ) {
        TrackReviewContent(entry, state, copy, controller, Modifier.fillMaxWidth())
    }
}

internal fun confidenceLabel(confidence: MatchConfidence, copy: PlaylistImportHubCopy): String = when (confidence) {
    MatchConfidence.EXACT -> copy["confExact"]
    MatchConfidence.EXCELLENT -> copy["confExcellent"]
    MatchConfidence.GOOD -> copy["confGood"]
    MatchConfidence.REVIEW -> copy["confReview"]
    MatchConfidence.UNRESOLVED -> copy["confUnresolved"]
}

internal fun reasonLabels(evaluation: MatchEvaluation, copy: PlaylistImportHubCopy): List<String> =
    evaluation.reasons.mapNotNull { reason ->
        when (reason.signal) {
            MatchSignal.DIRECT_ID -> copy["rDirect"]
            MatchSignal.ISRC_MATCH -> copy["rIsrc"]
            MatchSignal.ISRC_CONFLICT -> copy.format("rVersionConflict", "detail" to "ISRC")
            MatchSignal.TITLE_EXACT -> copy["rTitleExact"]
            MatchSignal.TITLE_CLOSE -> copy["rTitleClose"]
            MatchSignal.TITLE_WEAK, MatchSignal.TITLE_MISMATCH -> copy["rTitleWeak"]
            MatchSignal.ARTIST_EXACT, MatchSignal.ARTIST_PRIMARY -> copy["rArtistExact"]
            MatchSignal.ARTIST_PARTIAL -> copy["rArtistPartial"]
            MatchSignal.ARTIST_FEATURED_ONLY -> copy["rArtistFeatured"]
            MatchSignal.ARTIST_MISMATCH -> copy["rArtistMismatch"]
            MatchSignal.ARTIST_UNKNOWN -> null
            MatchSignal.ALBUM_SAME -> copy["rAlbumSame"]
            MatchSignal.ALBUM_EDITION, MatchSignal.ALBUM_DIFFERENT -> copy["rAlbumDifferent"]
            MatchSignal.DURATION_CLOSE, MatchSignal.DURATION_DRIFT, MatchSignal.DURATION_FAR -> {
                val seconds = abs(reason.deltaMs) / 1000.0
                copy.format("rDuration", "delta" to "%s%.1f s".format(if (reason.deltaMs >= 0) "+" else "−", seconds))
            }
            MatchSignal.DURATION_UNKNOWN -> copy["rDurationUnknown"]
            MatchSignal.VERSION_MATCH -> copy["rVersionMatch"]
            MatchSignal.VERSION_CONFLICT, MatchSignal.VERSION_SOFT_DIFFERENCE ->
                copy.format("rVersionConflict", "detail" to reason.detail.replace('_', ' '))
            MatchSignal.EXPLICIT_CONFLICT -> copy["rExplicit"]
            MatchSignal.SONG_ENTITY -> copy["rSong"]
            MatchSignal.VIDEO_UPLOAD -> copy["rVideo"]
            MatchSignal.UNAVAILABLE -> copy["rUnavailable"]
        }
    }

@Composable
internal fun TrackReviewContent(
    entry: ImportEntry,
    state: PlaylistImportUiState,
    copy: PlaylistImportHubCopy,
    controller: PlaylistImportController,
    modifier: Modifier
) {
    val position = entry.identity.position
    var query by rememberSaveable(position) { mutableStateOf("${entry.identity.title} ${entry.identity.primaryArtist}".trim()) }
    var origin by rememberSaveable(position) { mutableStateOf(CandidateOrigin.ONLINE) }
    val manual = state.manualSearch?.takeIf { it.position == position }
    LazyColumn(
        modifier = modifier.padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "source") {
            SectionLabel(copy["sheetSource"])
            CandidateSummary(
                title = entry.identity.title,
                artist = entry.identity.artistLine,
                detail = listOf(entry.identity.album, durationLabel(entry.identity.durationMs)).filter(String::isNotBlank).joinToString(" · "),
                artwork = entry.identity.artworkUrl
            )
        }
        entry.selected?.let { selected ->
            item(key = "selected") {
                SectionLabel(copy["sheetSelected"])
                EvaluationCard(selected, copy, isSelected = !entry.skipped, onUse = null)
            }
        }
        val alternatives = entry.alternatives.filter { it.candidate.id != entry.selected?.candidate?.id }
        if (alternatives.isNotEmpty()) {
            item(key = "alternatives-label") { SectionLabel(copy["sheetAlternatives"]) }
            items(alternatives, key = { "alt-${it.candidate.id}" }) { evaluation ->
                EvaluationCard(evaluation, copy, isSelected = false) {
                    controller.chooseCandidate(position, evaluation.candidate.id)
                    controller.closeEntry()
                }
            }
        }
        item(key = "manual") {
            SectionLabel(copy["searchManually"])
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(CandidateOrigin.ONLINE to copy["searchOnline"], CandidateOrigin.LOCAL to copy["searchLocal"]).forEach { (value, label) ->
                    FilterChip(
                        selected = origin == value,
                        onClick = {
                            origin = value
                            if (manual != null) controller.manualSearch(position, query, value)
                        },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text(copy["searchPlaceholder"]) },
                modifier = Modifier.fillMaxWidth(),
                shape = ImportRowShape,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { controller.manualSearch(position, query, origin) }),
                trailingIcon = {
                    androidx.compose.material3.IconButton(onClick = { controller.manualSearch(position, query, origin) }) {
                        Icon(Icons.Rounded.Search, contentDescription = copy["searchManually"])
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = DerbisText, unfocusedTextColor = DerbisText)
            )
        }
        if (manual != null) {
            if (manual.loading) {
                item(key = "manual-loading") {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = DerbisCyan, modifier = Modifier.size(28.dp))
                    }
                }
            } else if (manual.failed) {
                item(key = "manual-error") { Text(copy["statusError"], color = DerbisMuted, fontSize = 13.sp) }
            } else if (manual.results.isEmpty()) {
                item(key = "manual-empty") { Text(copy["noResults"], color = DerbisMuted, fontSize = 13.sp) }
            } else {
                items(manual.results, key = { "manual-${it.candidate.id}" }) { evaluation ->
                    EvaluationCard(evaluation, copy, isSelected = false) {
                        controller.chooseManual(position, evaluation.candidate)
                        controller.closeEntry()
                    }
                }
            }
        }
        item(key = "actions") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                if (entry.selected != null && entry.status == ImportEntryStatus.REVIEW) {
                    Button(
                        onClick = {
                            controller.acceptSuggestion(position)
                            controller.closeEntry()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DerbisCyan, contentColor = DerbisOnAccent),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(copy["useMatch"]) }
                }
                OutlinedButton(
                    onClick = {
                        controller.skip(position)
                        controller.closeEntry()
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(copy["skipTrack"]) }
                TextButton(onClick = { controller.restoreAutomatic(position) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(copy["restoreAuto"], color = DerbisCyan)
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        color = DerbisMuted,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
    )
}

@Composable
private fun CandidateSummary(title: String, artist: String, detail: String, artwork: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ArtworkBox(artwork, Modifier.size(56.dp).clip(ImportRowShape))
        Column(Modifier.weight(1f)) {
            Text(title, color = DerbisText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(artist, color = DerbisMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (detail.isNotBlank()) Text(detail, color = DerbisMuted.copy(alpha = 0.8f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun EvaluationCard(
    evaluation: MatchEvaluation,
    copy: PlaylistImportHubCopy,
    isSelected: Boolean,
    onUse: (() -> Unit)?
) {
    val candidate = evaluation.candidate
    Surface(
        color = if (isSelected) DerbisCyan.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.03f),
        shape = ImportRowShape,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onUse != null) Modifier.clip(ImportRowShape).clickable(onClick = onUse) else Modifier)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CandidateSummary(
                title = candidate.title,
                artist = candidate.artistLine,
                detail = listOf(
                    candidate.album,
                    durationLabel(candidate.durationMs),
                    if (candidate.origin == CandidateOrigin.LOCAL) copy["local"] else copy["online"]
                ).filter(String::isNotBlank).joinToString(" · "),
                artwork = candidate.artworkUrl
            )
            Text(
                "${confidenceLabel(evaluation.confidence, copy)} · ${evaluation.score}",
                color = if (evaluation.confidence.autoAccepted) DerbisCyan else DerbisOrange,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            val reasons = reasonLabels(evaluation, copy)
            if (reasons.isNotEmpty()) {
                Text(reasons.joinToString(" · "), color = DerbisMuted, fontSize = 12.sp, lineHeight = 17.sp)
            }
            if (onUse != null) {
                OutlinedButton(onClick = onUse, modifier = Modifier.heightIn(min = 48.dp)) { Text(copy["useMatch"]) }
            }
        }
    }
}
