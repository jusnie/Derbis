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
        assertTrue(identity.contains("heightIn(min = 48.dp)"))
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
        assertTrue(s.contains("maxHeight * 0.41f"))
        assertTrue(s.contains("Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()))"))
        assertTrue(s.contains("YouTubeMusicLandscapeDeck"))
    }
}
