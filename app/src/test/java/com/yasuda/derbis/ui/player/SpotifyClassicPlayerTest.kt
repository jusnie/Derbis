package com.yasuda.derbis.ui.player

import com.yasuda.derbis.domain.LyricLine
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class SpotifyClassicPlayerTest {
    private val line = LyricLine(10_000, 20_000, "Original test line")
    @Test fun portraitUsesReferenceGuttersAndSquareSize() {
        assertEquals(353f, spotifyClassicGeometry(393f, 820f, 1f).artworkDp, 0.001f)
        assertFalse(spotifyClassicGeometry(393f, 820f, 1f).wide)
    }
    @Test fun artworkAndGapsAreBoundedOnTablets() {
        val result = spotifyClassicGeometry(1000f, 1400f, 1f)
        assertEquals(480f, result.artworkDp, 0.001f)
        assertTrue(result.artworkGapDp in 30f..72f)
    }
    @Test fun shortPortraitKeepsMinimumGapAndAllowsPageScrolling() {
        val result = spotifyClassicGeometry(320f, 500f, 1f)
        assertEquals(280f, result.artworkDp, 0.001f)
        assertEquals(30f, result.artworkGapDp, 0.001f)
    }
    @Test fun largeFontDoesNotEnlargeArtworkOrCreateNegativeGaps() {
        val normal = spotifyClassicGeometry(393f, 820f, 1f)
        val large = spotifyClassicGeometry(393f, 820f, 2f)
        assertEquals(normal.artworkDp, large.artworkDp, 0f)
        assertTrue(large.artworkGapDp >= 30f && large.artworkGapDp <= normal.artworkGapDp)
    }
    @Test fun landscapeUsesTwoColumnsAndBoundedArtwork() {
        val result = spotifyClassicGeometry(820f, 393f, 1f)
        assertTrue(result.wide)
        assertTrue(result.artworkDp in 0f..293f)
    }
    @Test fun zeroSizeDoesNotProduceNegativeArtwork() {
        assertEquals(0f, spotifyClassicGeometry(0f, 0f, 1f).artworkDp, 0f)
    }
    @Test fun tapToSeekAddsTheSameEffectiveOffsetTheClockSubtracts() {
        assertEquals(0.12f, spotifyClassicSeekFraction(line, true, 2_000, 100_000)!!, 0.0001f)
        assertEquals(0.08f, spotifyClassicSeekFraction(line, true, -2_000, 100_000)!!, 0.0001f)
    }
    @Test fun seekIsClampedAndNeverInventsTiming() {
        assertEquals(0f, spotifyClassicSeekFraction(line, true, -30_000, 100_000)!!, 0f)
        assertEquals(1f, spotifyClassicSeekFraction(line, true, 200_000, 100_000)!!, 0f)
        assertNull(spotifyClassicSeekFraction(line, false, 0, 100_000))
        assertNull(spotifyClassicSeekFraction(line, true, 0, 0))
    }
    @Test fun instrumentalAndMetadataAreNotSeekTargets() {
        assertNull(spotifyClassicSeekFraction(line.copy(isInstrumental = true), true, 0, 100_000))
        assertNull(spotifyClassicSeekFraction(line.copy(isMetadata = true), true, 0, 100_000))
    }
    @Test fun lyricSharingKeepsRealTextAndTranslationsWithoutMarkers() {
        val translated = line.copy(translated = "Original translation")
        assertEquals(listOf(translated), spotifyClassicShareLines(listOf(translated, line.copy(isMetadata = true), line.copy(isInstrumental = true), line.copy(text = " "))))
    }
    @Test fun spotifyIsScopedToNormalMusicAndPreservesOtherScenes() {
        val source = read("ui/player/DerbisNowPlaying.kt")
        assertTrue(source.contains("if (DerbisIsSpotify && track != null && !state.isVideoMode && !liveRadio)"))
        assertTrue(source.contains("effectiveOffsetMs = lyricsEffectiveOffsetMs"))
        assertTrue(source.contains("onAddToPlaylist = { onOpenPlaylistDialog?.invoke(track)"))
        assertTrue(source.contains("else if (sceneArmWanted"))
    }
    @Test fun bottomCardUsesRealStateAndExistingShareAndFullscreenDestinations() {
        val source = read("ui/player/SpotifyClassicPlayer.kt")
        assertTrue(source.contains(".height(300.dp)"))
        assertTrue(source.contains("state.lyricsProvider"))
        assertTrue(source.contains("state.lyricsLoading"))
        assertTrue(source.contains("state.lyricsTranslationEnabled"))
        assertTrue(source.contains("LyricsShareSheet(captured)"))
        assertTrue(source.contains("onClick = vm::openLyrics"))
        assertTrue(source.contains("SpotifyClassicArtistCard(track, state, viewModel, onArtist)"))
        assertTrue(source.contains("slots.stage(track"))
        assertFalse(source.contains("slotsPlaceholder"))
    }
    @Test fun lyricOnlyChangesAreNotSuppressedByPlayerProjection() {
        val source = read("viewmodel/DerbisScreenViewModels.kt").substringAfter("internal fun playerProjection(")
        listOf("isAudioRendering", "lyricsSynced", "lyricsProvider", "lyricsTranslationEnabled", "lyricsLatencyProfiles").forEach {
            assertTrue("Player projection must observe $it", source.contains("$it = state.$it"))
        }
    }
    @Test fun fullscreenUsesClassicHistoryCurrentAndFutureTreatment() {
        assertEquals(SpotifyClassicLineFocus(true, false), spotifyClassicFullscreenLineFocus(1, 2, true))
        assertEquals(SpotifyClassicLineFocus(true, true), spotifyClassicFullscreenLineFocus(2, 2, true))
        assertEquals(SpotifyClassicLineFocus(false, false), spotifyClassicFullscreenLineFocus(3, 2, true))
        assertEquals(SpotifyClassicLineFocus(false, false), spotifyClassicFullscreenLineFocus(0, -1, true))
        assertEquals(SpotifyClassicLineFocus(true, true), spotifyClassicFullscreenLineFocus(4, -1, false))
    }
    @Test fun expandedSpotifyRoutesToSourceAdaptationWithoutReplacingOtherSkins() {
        val root = read("ui/DerbisApp.kt")
        assertTrue(root.contains("if (DerbisIsSpotify && !isSpicyLyrics && track != null && !state.isVideoMode && !track.isLiveRadio())"))
        assertTrue(root.contains("SpotifyClassicFullscreenLyrics("))
        assertTrue(root.contains("else if (DerbisIsPixel)"))
        assertTrue(root.contains("SpicyFullscreenLyrics("))
        assertTrue(root.contains("AppleMusic13FullscreenLyrics("))
        val scene = read("ui/player/SpotifyClassicFullscreenLyrics.kt")
        listOf("padding(horizontal = 50.dp)", "delay(4_000)", "size(45.dp)", "14.sp", "11.sp",
            "SpotifyClassicLyricsLine(", "centerLyricsItem(",
            "onOpenTiming()", "onShare(", "SpotifyClassicTypography", "skipPartiallyExpanded = true",
            "RectangleShape", "lyricsOffsetPosition(", "LYRICS_SHARE_MAX_LINES").forEach {
            assertTrue("Missing Classic contract: $it", scene.contains(it))
        }
        assertFalse(scene.contains("AppleMusic13FullscreenLyrics"))
    }
    @Test fun expandedShareLimitIsEnforcedEvenBeforeCheckboxRecomposition() {
        val five = (0..4).toSet()
        assertEquals(five, spotifyClassicToggleShareSelection(five, 5, true))
        assertEquals(five - 2, spotifyClassicToggleShareSelection(five, 2, false))
        assertEquals(five, spotifyClassicToggleShareSelection(five, 2, true))
        assertEquals(setOf(1), spotifyClassicToggleShareSelection(emptySet(), 1, true))
    }
    @Test fun classicRowsDoNotDelegateToDerbisKaraokeOrInheritMaterialLeading() {
        val source = read("ui/player/SpotifyClassicLyricsLine.kt")
        listOf("if (large) 23.sp else 20.sp", "Spacer(Modifier.height(12.dp))", "Arrangement.spacedBy(4.dp)",
            "Color.LightGray.copy(alpha = 0.35f)", "Color.LightGray.copy(alpha = 0.6f)",
            "LocalTextStyle provides TextStyle.Default", "TextDirection.ContentOrLtr", "Color.Yellow",
            "spotifyClassicCharacterProgress(").forEach { assertTrue(it, source.contains(it)) }
        assertFalse(source.contains("KaraokeWordTimedText"))
        assertFalse(read("ui/player/SpotifyClassicFullscreenLyrics.kt").contains("KaraokeWordTimedText"))
        assertTrue(read("ui/player/SpotifyClassicPlayer.kt").contains("SpotifyClassicLyricsLine("))
    }
    @Test fun classicWipeIsLinearClampedAndRespectsShortSyllablesAndSeeking() {
        assertEquals(0f, spotifyClassicWordProgress(999, 1000, 1040), 0f)
        assertEquals(0.5f, spotifyClassicWordProgress(1020, 1000, 1040), 0.0001f)
        assertEquals(1f, spotifyClassicWordProgress(1040, 1000, 1040), 0f)
        assertEquals(0f, spotifyClassicWordProgress(1000, 1000, 1040), 0f)
        assertEquals(1f, spotifyClassicWordProgress(5000, 1000, 1040), 0f)
        assertEquals(1f, spotifyClassicCharacterProgress(0.5f, 0, 3), 0f)
        assertEquals(0.5f, spotifyClassicCharacterProgress(0.5f, 1, 3), 0.0001f)
        assertEquals(0f, spotifyClassicCharacterProgress(0.5f, 2, 3), 0f)
    }
    @Test fun classicWordEndsUseNextStartAndEstimateOnlyMissingLastEnds() {
        val words = listOf(com.yasuda.derbis.domain.LyricWord(1000, 1005, "First"), com.yasuda.derbis.domain.LyricWord(1040, 1050, "last"))
        val timed = line.copy(endMs = 1100, words = words)
        assertEquals(1040L, spotifyClassicWordEnd(timed, 0))
        assertEquals(1100L, spotifyClassicWordEnd(timed, 1))
        assertEquals(1080L, spotifyClassicWordEnd(timed.copy(endMs = Long.MAX_VALUE), 1))
        assertEquals(1500L, spotifyClassicWordEnd(timed.copy(endMs = 0, words = words.take(1)), 0))
    }
    @Test fun spotifyProgressIsLineOnlyWithoutChangingOtherSkinsOrSeeking() {
        val seekbar = read("ui/player/SpotifyPlayer.kt").substringAfter("internal fun SpotifySeekbar(")
        assertTrue(seekbar.contains("showThumb: Boolean = true"))
        assertTrue(seekbar.contains("if (showThumb) Box("))
        assertTrue(seekbar.contains("else Spacer(Modifier.size(0.dp))"))
        assertTrue(seekbar.contains("heightIn(min = 48.dp)"))
        assertTrue(seekbar.contains("dragging?.let(onSeek)"))
        assertTrue(read("ui/player/SpotifyClassicPlayer.kt").contains("showThumb = false"))
        assertTrue(read("ui/player/SpotifyClassicFullscreenLyrics.kt").contains("showThumb = false"))
        assertFalse(read("ui/player/PrismPlayer.kt").contains("showThumb = false"))
    }
    @Test fun classicArtistAreaFollowsLyricsInsteadOfASecondActionDock() {
        val source = read("ui/player/SpotifyClassicPlayer.kt")
        assertTrue(source.indexOf("SpotifyClassicArtistCard(track") > source.indexOf("SpotifyClassicLyricsCard(track"))
        assertFalse(source.contains("SpotifyClassicRetainedActions"))
        val card = read("ui/player/SpotifyClassicArtistCard.kt")
        listOf("height(250.dp)", "RoundedCornerShape(8.dp)", "Color(0xFF212121)",
            "artist.thumbnailUrl", "artist.subscribers.isNotBlank()", "vm.openArtist(artist)",
            "vm.playerPrimaryArtistHit(track)").forEach { assertTrue(it, card.contains(it)) }
        val root = read("ui/player/DerbisNowPlaying.kt")
        assertTrue(root.contains("dockActionsFor(track).filter"))
        assertTrue(root.contains("it.key == \"visual-mode\" || it.key == \"download\""))
    }
    @Test fun artistCardRejectsAStaleUnrelatedArtistProfile() {
        val track = com.yasuda.derbis.domain.Track(
            id = "test", title = "Test", artist = "First Artist", album = "Test", durationMs = 1000,
            streamUrl = "", videoUrl = "", thumbnailUrl = "album-cover", largeThumbnailUrl = "album-cover", source = "Test", moodTags = emptySet(),
            energy = 0, vocal = 0, replayScore = 0, cacheScore = 0, accentStart = 0, accentEnd = 0)
        val profile = com.yasuda.derbis.domain.ArtistProfile(
            browseId = "UCfirst", name = "First Artist", subscribers = "Real audience", monthlyListeners = "",
            thumbnailUrl = "artist-photo", bannerUrl = "", topSongs = emptyList(), albums = emptyList(), singles = emptyList(), accentStart = 0, accentEnd = 0)
        assertEquals("artist-photo", spotifyClassicArtistProfile(track, profile)?.thumbnailUrl)
        assertNull(spotifyClassicArtistProfile(track, profile.copy(name = "Unrelated Artist")))
        assertNull(spotifyClassicArtistProfile(track.copy(artistBrowseIds = listOf("UCsecond")), profile))
        assertNull(spotifyClassicArtistProfile(track, null))
    }
    @Test fun classicUtilityIconsUseIosInspiredGeometryAndCommentsAreRemoved() {
        val source = read("ui/player/SpotifyClassicPlayer.kt")
        assertFalse(source.contains("openYoutubeComments"))
        assertFalse(source.contains("ChatBubbleOutline"))
        val resources = read("ui/player/ClassicIconMotion.kt")
        listOf("audio_details", "headphones", "playlist_add", "queue", "lyrics_timing", "share", "expand").forEach { name ->
            assertTrue(name, resources.contains("R.drawable.ic_classic_$name"))
            val icon = generateSequence(File(System.getProperty("user.dir"))) { it.parentFile }
                .map { File(it, "app/src/main/res/drawable/ic_classic_$name.xml") }.first(File::isFile).readText()
            assertTrue(name, icon.contains("android:viewportWidth=\"24\""))
            assertTrue(name, icon.contains("Original Derbis iOS-inspired icon"))
            assertTrue("Named animated parts: $name", icon.contains("<group android:name="))
            assertTrue(name, icon.contains("android:strokeWidth=\"2.25\""))
            assertTrue(name, icon.contains("android:strokeLineCap=\"round\""))
            if (name == "queue") assertTrue(icon.contains("android:autoMirrored=\"true\""))
        }
        val expanded = read("ui/player/SpotifyClassicFullscreenLyrics.kt")
        listOf("AudioDetails", "Queue", "Share", "Timing").forEach {
            assertTrue("Expanded lyrics shares $it", expanded.contains("ClassicMotionIcon.$it"))
        }
        listOf("AudioDetails", "Headphones", "PlaylistAdd", "Queue", "Timing", "Share", "Expand").forEach {
            assertTrue("Classic touch motion: $it", source.contains("ClassicMotionIcon.$it"))
        }
        listOf("vm::openAudioQualityPanel", "vm::openMixLab", "onClick = onAddToPlaylist", "vm::openQueue", "CastRouteButton(modifier = Modifier.size(48.dp))").forEach {
            assertTrue("Retain action: $it", source.contains(it))
        }
    }
    @Test fun iconPartsMoveInsteadOfScalingOrFading() {
        assertEquals(-1.25f, classicIconPartMotion(ClassicMotionIcon.Share, "arrow", 1f).y, 0f)
        assertEquals(ClassicIconPartMotion(), classicIconPartMotion(ClassicMotionIcon.Share, "box", 1f))
        assertEquals(135f, classicIconPartMotion(ClassicMotionIcon.Timing, "hand", 1f).degrees, 0f)
        assertEquals(ClassicIconPartMotion(), classicIconPartMotion(ClassicMotionIcon.Timing, "body", 1f))
        assertTrue(classicIconPartMotion(ClassicMotionIcon.Queue, "line1", 1f).x > 0f)
        assertTrue(classicIconPartMotion(ClassicMotionIcon.Queue, "line2", 1f).x < 0f)
        assertEquals(ClassicIconPartMotion(), classicIconPartMotion(ClassicMotionIcon.Queue, "bullets", 1f))
        assertEquals(-classicIconPartMotion(ClassicMotionIcon.Expand, "upper", 1f).x,
            classicIconPartMotion(ClassicMotionIcon.Expand, "lower", 1f).x, 0f)
    }
    @Test fun touchMotionReturnsEveryIconPartToItsRestingPositionAndClampsInput() {
        val parts = listOf("body", "detail", "headset", "lines", "plus", "line1", "line2", "line3", "bullets", "hand", "box", "arrow", "upper", "lower")
        ClassicMotionIcon.entries.forEach { icon -> parts.forEach { part ->
            val rest = classicIconPartMotion(icon, part, 0f)
            assertEquals(0f, rest.x, 0f)
            assertEquals(0f, rest.y, 0f)
            assertEquals(0f, rest.degrees, 0f)
            assertEquals(rest, classicIconPartMotion(icon, part, -1f))
            assertEquals(classicIconPartMotion(icon, part, 1f), classicIconPartMotion(icon, part, 2f))
        } }
    }
    @Test fun iconTouchPreservesReducedMotionImmediateActionsAndAccessibleTargets() {
        val source = read("ui/player/ClassicMotionIconButton.kt")
        listOf("PressInteraction.Press", "PressInteraction.Cancel", "if (!pressHandled) play()",
            "LocalAnimationsEnabled.current", "modifier.size(48.dp)", "Role.Button", "contentDescription = label",
            "indication = null", "amount.animateTo(0f", "onClick()", "LayoutDirection.Rtl").forEach {
            assertTrue("Touch contract: $it", source.contains(it))
        }
        assertFalse(source.contains("scaleX ="))
        assertFalse(source.contains("scaleY ="))
        assertFalse(source.contains("animateFloatAsState"))
        assertFalse(source.contains("infiniteRepeatable"))
        assertFalse(source.contains("delay("))
    }
    private fun read(path: String): String = generateSequence(File(System.getProperty("user.dir"))) { it.parentFile }
        .map { File(it, "app/src/main/java/com/yasuda/derbis/$path") }.first(File::isFile).readText()
}
