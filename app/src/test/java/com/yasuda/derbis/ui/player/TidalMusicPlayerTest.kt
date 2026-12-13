package com.yasuda.derbis.ui.player

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.yasuda.derbis.ui.playerContrastRatio
import com.yasuda.derbis.ui.theme.TidalDesign
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class TidalMusicPlayerTest {
    @Test fun portraitArtworkIsSquareAndRespectsTheGutters() {
        val g = tidalPlayerGeometry(412f, 860f, 1f, 480f)
        assertFalse(g.wide)
        assertEquals(24f, g.gutterDp, 0f)
        assertEquals(364f, g.artworkDp, 0.01f)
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
        assertEquals(16f, tidalPlayerGeometry(320f, 640f, 1f, 480f).gutterDp, 0f)
        assertEquals(0f, tidalPlayerGeometry(0f, 0f, 1f, 480f).artworkDp, 0f)
        assertEquals(0f, tidalPlayerGeometry(-100f, -1f, 1f, 480f).artworkDp, 0f)
        assertEquals(0f, tidalPlayerGeometry(400f, 800f, 1f, -1f).artworkDp, 0f)
        assertEquals(200f, tidalPlayerGeometry(1000f, 1600f, 1f, 200f).artworkDp, 0f)
    }
    @Test fun editorialLayoutPreservesRealArtworkAndPlaybackSlots() {
        val source = read("TidalMusicPlayer.kt")
        listOf("slots.stage(track, Modifier.fillMaxSize(), 0.dp)", "slots.gestures(track", "slots.progress(PlayerProgressStyle.Classic)",
            "slots.engagement(track)", "slots.dockActions(track)", "PlayerArtistText(track", "onFavorite()", "BackHandler(onBack = onCollapse)",
            "onClick = onMore", ".verticalScroll(scroll)", "maxLines = 2", "TextOverflow.Ellipsis",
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
        listOf("tidalPlayerCanvas(artworkColor)", "lyricsAction.onClick", "onClick = onOutput", "TidalIcons.Check else TidalIcons.Add",
            "fontSize = 18.sp", "slots.stage(track, Modifier.fillMaxSize(), 0.dp)", "TidalIcons.Queue", "TidalIcons.More",
            "onClick = onShare", "TidalIcons.ShareAndroid", "actions.filter { it.key == \"queue\" }")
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
        listOf("rememberSliderState", "drag?.let(onSeek)", "durationMs > 0L", "bufferedPositionMs", "formatSeekbarMillis",
            "Canvas(Modifier.fillMaxWidth().height(10.dp))", "val railHeight = 2.dp.toPx()", "heightIn(min = 48.dp)",
            "center.y - railHeight / 2f", "geometry.thumbLeftPx", "thumb = { Spacer(Modifier.width(0.dp).height(48.dp)) }",
            "SideEffect { slider.value = drag ?: progress }", "contentDescription = seekLabel")
            .forEach { assertTrue(it, rail.contains(it)) }
    }
    @Test fun tidalProgressClampsInvalidTimesWithoutInventingDuration() {
        assertEquals(0f, tidalProgressFraction(100L, 0L), 0f)
        assertEquals(0f, tidalProgressFraction(100L, -1L), 0f)
        assertEquals(0f, tidalProgressFraction(-100L, 200L), 0f)
        assertEquals(1f, tidalProgressFraction(300L, 200L), 0f)
        assertEquals(0.25f, tidalProgressFraction(50L, 200L), 0f)
        assertEquals(1f, tidalProgressFraction(Long.MAX_VALUE, Long.MAX_VALUE), 0f)
    }
    @Test fun tidalScrubberCentersOnPlayedEdgeAndStaysInsideAtEndpoints() {
        for (fraction in listOf(0f, 0.1f, 0.5f, 0.9f, 1f)) {
            val g = tidalProgressGeometry(300f, 3f, fraction, fraction)
            assertEquals(g.thumbLeftPx + g.thumbWidthPx / 2f, g.playedEndPx, 0.001f)
            assertTrue(g.thumbLeftPx >= 0f)
            assertTrue(g.thumbLeftPx + g.thumbWidthPx <= 300f)
            if (fraction > 0f && fraction < 1f) assertEquals(g.playedEndPx, g.bufferedEndPx, 0f)
        }
        assertEquals(0f, tidalProgressGeometry(300f, 3f, 0f, 0f).thumbLeftPx, 0f)
        assertEquals(297f, tidalProgressGeometry(300f, 3f, 1f, 1f).thumbLeftPx, 0f)
        assertEquals(150f, tidalProgressGeometry(300f, 3f, 0.5f, 0.5f).playedEndPx, 0f)
    }
    @Test fun tidalRailAndBufferHandleTinyOrInvalidMeasurement() {
        for (width in listOf(-1f, 0f, 1f, 3f, 12f, 300f, Float.NaN)) {
            val g = tidalProgressGeometry(width, 3f, Float.NaN, Float.POSITIVE_INFINITY)
            assertTrue(g.playedEndPx.isFinite())
            assertTrue(g.thumbLeftPx >= 0f)
            assertEquals(0f, g.bufferedEndPx, 0f)
            if (width.isFinite() && width >= 0f) assertTrue(g.thumbLeftPx + g.thumbWidthPx <= width)
        }
        assertEquals(0f, tidalProgressGeometry(300f, 3f, 0.5f, -1f).bufferedEndPx, 0f)
        assertEquals(300f, tidalProgressGeometry(300f, 3f, 0.5f, 2f).bufferedEndPx, 0f)
    }
    @Test fun singleAndroidReferencePinsFooterAndUsesRealArtistArtworkWithoutInitialBadge() {
        val source = read("TidalMusicPlayer.kt")
        listOf("heightIn(min = maxHeight)", "Arrangement.SpaceBetween", "geometry.artworkTopDp", "geometry.artworkGapDp",
            "artists.take(2).forEachIndexed { index, artist -> portrait(artist, index) }", "AsyncImage(artist.thumbnailUrl", "TidalIcons.ShareAndroid",
            "selectableGroup()", "onClick = lyricsAction.onClick", "Modifier.size(32.dp)")
            .forEach { assertTrue(it, source.contains(it)) }
        assertFalse(source.contains("track.artist.trim().take(1)"))
        assertFalse(source.contains("Modifier.width(32.dp).height(4.dp)"))
        assertFalse(source.contains("lerp(Color(track.accentStart), Color.Black, 0.38f)"))
        assertTrue(read("DerbisNowPlaying.kt").contains("artists = playerArtistHits"))
    }
    @Test fun actualContentHeightDecidesScrollingInsteadOfAStaleFitBudget() {
        val source = read("TidalMusicPlayer.kt")
        assertTrue(source.contains("fillMaxSize().verticalScroll(scroll).heightIn(min = maxHeight)"))
        assertTrue(source.contains("verticalArrangement = Arrangement.SpaceBetween"))
        assertFalse(source.contains("geometry.portraitFits"))
        assertTrue(source.contains("key(track.id) { slots.progress(PlayerProgressStyle.Classic) }"))
        val portrait = tidalPlayerGeometry(412f, 860f, 1f, 480f)
        assertEquals(154.8f, portrait.artworkTopDp, 0.01f)
        assertEquals(68f, portrait.artworkGapDp, 0.01f)
    }
    @Test fun artworkExtractionIsNotDisabledByTheSharedPrismFamily() {
        val source = read("DerbisNowPlaying.kt")
        assertTrue(source.contains("val fixedAccents = if (DerbisIsTidal) null else if (appleMusicPalette != null)"))
        assertTrue(source.contains("artworkColor = Color(activePalette.start)"))
        assertFalse(read("TidalMusicPlayer.kt").contains("Color(track.accentStart)"))
    }
    @Test fun brightSaturatedAndNeutralCoversMeetMeasuredTextAndButtonContrast() {
        val levels = listOf(0, 51, 102, 153, 204, 255)
        for (r in levels) for (g in levels) for (b in levels) {
            val canvas = tidalPlayerCanvas(Color(r, g, b))
            val button = Color.White.copy(alpha = 0.12f).compositeOver(canvas)
            assertEquals(1f, canvas.alpha, 0f)
            assertTrue("button: $r $g $b", playerContrastRatio(TidalDesign.white, button) >= 4.5f)
            assertTrue("muted text: $r $g $b", playerContrastRatio(TidalDesign.white.copy(alpha = TidalMutedContentAlpha), canvas) >= 4.5f)
        }
    }
    @Test fun readableDarkCoversKeepTheirToneAndTransparentInputsBecomeOpaque() {
        val dark = Color(0xFF172936)
        assertEquals(dark, tidalPlayerCanvas(dark))
        for (input in listOf(Color.Transparent, Color.Unspecified, Color.White.copy(alpha = 0.2f))) {
            assertEquals(1f, tidalPlayerCanvas(input).alpha, 0f)
            assertTrue(playerContrastRatio(Color.White, tidalPlayerCanvas(input)) >= 4.5f)
        }
    }
    @Test fun separateArtistTargetsPreserveUnfilteredIndicesAndAlwaysHaveAFallback() {
        val source = read("TidalMusicPlayer.kt").substringAfter("internal fun TidalArtistPortraits(")
            .substringBefore("private fun TidalPlayerActions(")
        assertTrue(source.contains("artists.take(2).forEachIndexed { index, artist -> portrait(artist, index) }"))
        assertTrue(source.contains("onClick = { onArtist(index) }"))
        assertTrue(source.contains("Icon(TidalIcons.Person, null"))
        assertFalse(source.contains("artists.filter"))
        assertFalse(source.contains("onArtist(0)"))
    }
    @Test fun staleSeekCompletionCannotSeekANewOrMissingTrack() {
        assertTrue(tidalCanCommitSeek("first", "first"))
        assertFalse(tidalCanCommitSeek("first", "second"))
        assertFalse(tidalCanCommitSeek("first", null))
        assertFalse(tidalCanCommitSeek(null, null))
        assertFalse(tidalCanCommitSeek("", ""))
        val source = read("DerbisNowPlaying.kt")
        assertTrue(source.contains("val latestSeekTrackId by rememberUpdatedState(track?.id)"))
        assertTrue(source.contains("if (tidalCanCommitSeek(track?.id, latestSeekTrackId)) viewModel.seekTo(fraction)"))
    }
    @Test fun narrowFooterStacksRowsBeforeTouchTargetsOverlap() {
        for (width in listOf(200f, 248f, 280f, 287.9f)) assertTrue(tidalFooterNeedsTwoRows(width))
        for (width in listOf(288f, 300f, 364f, 800f)) assertFalse(tidalFooterNeedsTwoRows(width))
        assertTrue(read("TidalMusicPlayer.kt").contains("if (tidalFooterNeedsTwoRows(maxWidth.value))"))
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
