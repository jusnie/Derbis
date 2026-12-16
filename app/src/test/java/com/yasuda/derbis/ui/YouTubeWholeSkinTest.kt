package com.yasuda.derbis.ui

import java.nio.file.Files
import java.nio.file.Path
import org.junit.Assert.*
import org.junit.Test

/** Routing/preservation contracts supplement (not replace) the native screen audit. */
class YouTubeWholeSkinTest {
    private fun source(name: String): String = sequenceOf(
        Path.of("app/src/main/java/com/yasuda/derbis/ui", name), Path.of("src/main/java/com/yasuda/derbis/ui", name)
    ).first(Files::exists).let(Files::readString)

    @Test fun `home audit and live feed use the same content boundary`() {
        val s = source("YouTubeMusicHome.kt")
        assertTrue(s.contains("YouTubeMusicHomeBody(data, actions, homeListState"))
        assertTrue(s.contains("onLoadMore()"))
        assertTrue(s.contains("onSelectChip"))
        assertTrue(s.contains("homeViewModel::requestPreview"))
        assertTrue(s.contains("allShelves.filter { it !== quickPicks }"))
    }
    @Test fun `reference navigation has three destinations and search stays in header`() {
        val s = source("YouTubeMusicChrome.kt")
        assertTrue(s.contains("listOf(DerbisTab.Home, DerbisTab.Explore, DerbisTab.Library)"))
        assertFalse(s.contains("+ entries.filter"))
        assertTrue(source("YouTubeMusicComponents.kt").contains("YouTubeMusicIconAction(Icons.Outlined.Search, searchLabel, onSearch)"))
    }
    @Test fun `listen again grid has two rows not the previous three`() {
        val s = source("YouTubeMusicHomeCards.kt")
        assertTrue(s.contains("private const val SpeedGridRows = 2"))
        assertTrue(s.contains("tracks.chunked(SpeedGridColumns * SpeedGridRows)"))
    }
    @Test fun `player keeps real action callbacks and does not synthesize provider counts`() {
        val s = source("player/DerbisNowPlaying.kt")
        for (callback in listOf("onComments = viewModel::openYoutubeComments", "onDownload = viewModel::exportCurrentTrack", "onRadio = viewModel::startSongRadio")) assertTrue(s.contains(callback))
        val identity = source("player/YouTubeMusicPlayerIdentity.kt")
        assertFalse(identity.contains("toggleVideoMode"))
        assertFalse(identity.contains("countText ="))
        assertTrue(identity.contains("maxOf(48.dp.roundToPx(), visual.roundToPx())"))
    }
    @Test fun `queue passes original row keys selection reorder undo and output`() {
        val queue = source("YouTubeMusicQueue.kt")
        assertTrue(queue.contains("key = { _, entry -> entry.key }"))
        assertTrue(queue.contains("selection()"))
        assertTrue(queue.contains("output()"))
        assertTrue(queue.contains("transport()"))
        val app = source("DerbisApp.kt")
        assertTrue(app.contains("onUndo = if (state.queueUndoAvailable) onUndo else null"))
        assertTrue(app.contains("modifier = buildReorderModifier(index).semantics"))
    }
    @Test fun `dedicated lyrics retains shared clock offsets selection translation and calibration`() {
        val s = source("YouTubeMusicLyrics.kt")
        for (contract in listOf("rememberLyricsPlaybackClock", "lyricsOffsetPosition", "toggleLyricsShareSelection", "onCalibrateLine(line.startMs)", "line.translated", "line.romanized", "onOpenOptions()", "onOpenQueue()")) assertTrue(contract, s.contains(contract))
        assertFalse(s.contains("TidalIcons"))
        assertFalse(s.contains("AppleMusic13"))
    }
    @Test fun `player small screen can scroll without shrinking art into controls`() {
        val s = source("player/YouTubeMusicPlayer.kt")
        assertTrue(s.contains("viewportHeight * 0.41f"))
        assertTrue(s.contains("verticalScroll(rememberScrollState()).heightIn(min = availableHeight)"))
        assertTrue(s.contains("YouTubeMusicLandscapeDeck"))
    }
    @Test fun `reference seek is not a Material slider with independent thumb and fill geometry`() {
        val s = source("player/YouTubeMusicPlayer.kt")
        assertFalse(s.contains("rememberSliderState"))
        assertTrue(s.contains("youTubeSeekThumbX(current, size.width, edge)"))
        assertTrue(s.contains("strokeWidth = 1.dp.toPx()"))
        assertTrue(s.contains("radius = 6.dp.toPx()"))
        assertTrue(s.contains("finally { dragging = null }"))
        assertTrue(s.contains("setProgress { value ->"))
        assertTrue(s.contains("Key.DirectionRight"))
    }
    @Test fun `queue has no false selection checks or permanently visible output sliders`() {
        val s = source("YouTubeMusicQueue.kt")
        assertTrue(s.contains("if (showOutput) ModalBottomSheet"))
        assertTrue(s.indexOf("YouTubeMusicSeekbar(") < s.indexOf("transport()"))
        assertTrue(s.indexOf("transport()") < s.indexOf("LazyColumn(Modifier.weight(1f)"))
        val rows = source("DerbisApp.kt").substringAfter("if (DerbisIsYouTubeMusic) {\n                YouTubeMusicSongRow")
            .substringBefore("} else if (DerbisIsTidal)")
        assertFalse(rows.contains("Icon(Icons.Rounded.CheckCircle, strings.selectTrack"))
        assertTrue(rows.contains("Icons.Rounded.DragHandle"))
    }
    @Test fun `player header uses plain Derbis branding instead of the Song pill`() {
        val header = source("player/YouTubeMusicPlayerIdentity.kt")
            .substringBefore("internal fun YouTubeMusicPlayerMetadata")
        assertTrue(header.contains("Text(\"Derbis\", color = Color.White"))
        assertFalse(header.contains("Text(s.song"))
        assertFalse(header.contains(".background("))
    }
    @Test fun `reference player removes extra footer and centres its header independently of side controls`() {
        val s = source("player/YouTubeMusicPlayerIdentity.kt")
        assertTrue(s.contains("Modifier.align(Alignment.Center).width(YouTubeMusicDesign.segmentWidth)"))
        assertTrue(s.contains("Text(s.queue)"))
        assertTrue(s.contains("Text(s.lyrics)"))
        assertFalse(source("player/YouTubeMusicPlayer.kt").contains("YouTubeMusicPlayerTabs"))
    }
}
