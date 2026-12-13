package com.yasuda.derbis.ui.player

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class TidalMusicPlayerTest {
    @Test fun portraitArtworkIsSquareAndRespectsTheGutters() {
        val g = tidalPlayerGeometry(412f, 860f, 1f, 480f)
        assertFalse(g.wide)
        assertEquals(28f, g.gutterDp, 0f)
        assertEquals(356f, g.artworkDp, 0.01f)
    }
    @Test fun landscapeUsesTwoColumnsWithoutOverflowingHeight() {
        val g = tidalPlayerGeometry(900f, 440f, 1f, 480f)
        assertTrue(g.wide)
        assertEquals(328f, g.artworkDp, 0.01f)
    }
    @Test fun largeTypeUsesScrollableSingleColumn() {
        assertFalse(tidalPlayerGeometry(900f, 440f, 2f, 480f).wide)
        assertFalse(tidalPlayerGeometry(650f, 400f, 1f, 480f).wide)
    }
    @Test fun compactPhonesAndInvalidMeasurementsNeverCreateNegativeArtwork() {
        assertEquals(20f, tidalPlayerGeometry(320f, 640f, 1f, 480f).gutterDp, 0f)
        assertEquals(0f, tidalPlayerGeometry(0f, 0f, 1f, 480f).artworkDp, 0f)
        assertEquals(0f, tidalPlayerGeometry(-100f, -1f, 1f, 480f).artworkDp, 0f)
        assertEquals(0f, tidalPlayerGeometry(400f, 800f, 1f, -1f).artworkDp, 0f)
        assertEquals(200f, tidalPlayerGeometry(1000f, 1600f, 1f, 200f).artworkDp, 0f)
    }
    @Test fun editorialLayoutPreservesRealArtworkAndPlaybackSlots() {
        val source = read("TidalMusicPlayer.kt")
        listOf("slots.stage(track, Modifier.fillMaxSize(), 0.dp)", "slots.gestures(track", "slots.progress(PlayerProgressStyle.Classic)",
            "slots.engagement(track)", "slots.dockActions(track)", "PlayerArtistText(track", "onFavorite()", "onClick = onCollapse",
            "onClick = onMore", "verticalScroll(rememberScrollState())", "maxLines = 2", "TextOverflow.Ellipsis",
            "LocalLayoutDirection provides LayoutDirection.Ltr").forEach { assertTrue(it, source.contains(it)) }
        assertFalse(source.contains("DERBIS PLAYING"))
        assertFalse(source.contains("RoundedCornerShape(20.dp)"))
        assertFalse(source.contains("MAX"))
        assertFalse(source.contains("LOSSLESS"))
    }
    @Test fun actionsKeepDisabledBusyAndToggleStatesAndTransportKeepsRepeatOne() {
        val source = read("TidalMusicPlayer.kt")
        listOf("action.enabled && !action.busy", "action.stateDescription", "ToggleableState(action.active)", "onClick = action.onClick",
            "TidalIcons.RepeatOne", "DerbisLoadingIndicator", "labels.pause else labels.play", "Modifier.size(48.dp)",
            "isResolving", "strings.playingFrom", "strings.openArtist").forEach { assertTrue(it, source.contains(it)) }
    }
    @Test fun mobile2026HierarchyUsesArtworkTonePlusActionAndUnboxedPlayback() {
        val source = read("TidalMusicPlayer.kt")
        listOf("Color(track.accentStart)", "lyricsAction.onClick", "onClick = onOutput", "TidalIcons.Check else TidalIcons.Add",
            "fontSize = 20.sp", "slots.stage(track, Modifier.fillMaxSize(), 0.dp)", "TidalIcons.Queue", "TidalIcons.More",
            "onClick = onShare", "TidalIcons.Share", "actions.filter { it.key == \"queue\" }")
            .forEach { assertTrue(it, source.contains(it)) }
        val transport = source.substringAfter("private fun TidalMusicTransport(")
        assertFalse(transport.contains(".background("))
        assertFalse(transport.contains("TidalDesign.accent"))
        assertFalse(source.contains("Icons.Rounded.Favorite"))
        assertTrue(read("DerbisNowPlaying.kt").contains("if (DerbisIsSpotify || DerbisIsTidal)"))
        assertTrue(read("DerbisNowPlaying.kt").contains("onShare = { showTrackStoryShare = true }"))
    }
    @Test fun thinTidalProgressDispatchesBeforePrismWithoutChangingOtherSkins() {
        val source = read("PlayerProgress.kt")
        assertTrue(source.indexOf("if (com.yasuda.derbis.ui.theme.DerbisIsTidal)") < source.indexOf("if (PlayerPrismStyle)"))
        val rail = read("TidalPlayerProgress.kt")
        listOf("rememberSliderState", "drag?.let(onSeek)", "durationMs > 0", "bufferedPositionMs", "formatSeekbarMillis",
            "Modifier.height(2.dp)", "Modifier.width(3.dp).height(12.dp)", "drawStopIndicator = null")
            .forEach { assertTrue(it, rail.contains(it)) }
    }
    @Test fun tidalSkinAlwaysRoutesToItsOwnResponsiveSceneWithMediaFallbacks() {
        com.yasuda.derbis.domain.PlayerVisualMode.entries.forEach { saved ->
            assertEquals(com.yasuda.derbis.domain.PlayerVisualMode.TidalMusic,
                resolvePlayerVisualMode(saved, false, false, true, true))
        }
        com.yasuda.derbis.ui.DerbisPlayerPane.entries.forEach { pane ->
            assertEquals(PlayerDeckLayout.TidalMusic, resolvePlayerDeckLayout(
                com.yasuda.derbis.domain.PlayerVisualMode.TidalMusic, false, false, pane, true))
            assertEquals(PlayerDeckLayout.Derbis, resolvePlayerDeckLayout(
                com.yasuda.derbis.domain.PlayerVisualMode.TidalMusic, true, false, pane, true))
            assertEquals(PlayerDeckLayout.Derbis, resolvePlayerDeckLayout(
                com.yasuda.derbis.domain.PlayerVisualMode.TidalMusic, false, true, pane, true))
        }
        assertTrue(read("DerbisNowPlaying.kt").contains("!appleMusicDeck && !DerbisIsTidal -> PlayerDeckLayout.Derbis"))
    }
    private fun read(name: String): String = generateSequence(File(System.getProperty("user.dir"))) { it.parentFile }
        .map { File(it, "app/src/main/java/com/yasuda/derbis/ui/player/$name") }.first(File::isFile).readText()
}
