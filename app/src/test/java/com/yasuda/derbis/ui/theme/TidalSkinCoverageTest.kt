package com.yasuda.derbis.ui.theme

import java.io.File
import org.junit.Assert.*
import org.junit.Test

/** Source contracts complement actual native skin-switch and descendant captures. */
class TidalSkinCoverageTest {
    @Test fun materialSchemeDispatchIsBasedOnPaletteNotPreviousGlobalSkin() {
        val s = read("theme/DerbisColorScheme.kt")
        assertTrue(s.contains("if (palette.id == TidalPaletteId) return tidalColorScheme()"))
        assertTrue(s.contains("if (palette.id == SpotifyPaletteId)"))
        assertTrue(s.contains("if (palette.id == AppleMusicPaletteId) return appleMusicColorScheme(palette)"))
        assertTrue(s.contains("if (palette.id == YouTubeMusicPaletteId) return youTubeMusicColorScheme(palette)"))
    }
    @Test fun tidalHasOpaqueNeutralContainersAndItsOwnTypographyWithoutChangingPaletteAccent() {
        val s = read("theme/TidalTheme.kt")
        listOf("internal fun tidalColorScheme()", "primary = TidalDesign.white", "surfaceTint = Color.Transparent",
            "surfaceContainer = TidalDesign.surface", "internal val TidalShapes", "internal val TidalTypography",
            "typographyForFamily(LiquidGlassInter)", "val accent = Color(0xFF00FFFF)").forEach { assertTrue(it, s.contains(it)) }
        assertFalse(s.contains("LiquidGlassAnton"))
        assertFalse(s.contains("AppleMusic13"))
    }
    @Test fun liveSwitchInvalidatesShapesAndRetainsEveryExistingTypographyBranch() {
        val s = read("theme/DerbisTheme.kt")
        listOf("remember(cornerScale, pixel, prism, spotify, tidal)", "else if (tidal) TidalShapes",
            "if (pixel) PixelTypography", "else if (DerbisIsSpotify) SpotifyTypography",
            "else if (DerbisIsAppleMusic) AppleMusicTypography", "else if (DerbisIsYouTubeMusic) YouTubeMusicTypography",
            "else if (tidal) TidalTypography", "else if (prism) PrismTypography").forEach { assertTrue(it, s.contains(it)) }
    }
    @Test fun sharedPrismFallbacksExplicitlyExcludeTidal() {
        val s = read("theme/PrismTheme.kt")
        listOf("DerbisIsTidal -> SolidColor(TidalDesign.white)", "DerbisIsTidal -> Color.Transparent",
            "if (DerbisIsTidal) TidalDesign.elevated", "if (DerbisIsTidal) 2.dp", "if (DerbisIsTidal) 8.dp",
            "if (DerbisIsTidal || DerbisIsSpotify || DerbisIsAppleMusic || DerbisIsYouTubeMusic) RoundedCornerShape(corner)")
            .forEach { assertTrue(it, s.contains(it)) }
        assertTrue(read("theme/PrismSurfaces.kt").contains("if (DerbisIsTidal) return TidalDesign.surface"))
        assertTrue(read("theme/PrismSurfaces.kt").contains("if (palette.id == TidalPaletteId) PlayerSurfaceTokens("))
    }
    @Test fun sharedFiltersAndIconTilesUseNeutralTidalOnlyBranches() {
        val pills = read("components/DerbisFilterPill.kt")
        assertTrue(pills.contains("DerbisIsTidal -> if (selected) TidalDesign.white else TidalDesign.surface"))
        assertTrue(pills.contains("DerbisIsTidal -> if (selected) TidalDesign.black else TidalDesign.white"))
        val chrome = read("theme/SkinChrome.kt")
        listOf("if (DerbisIsTidal) CircleShape", "DerbisIsTidal -> TidalDesign.surface",
            "DerbisIsTidal -> TidalDesign.white", "if (DerbisIsTidal) TidalDesign.black").forEach { assertTrue(it, chrome.contains(it)) }
    }
    @Test fun artistAndQueueDropFacetAndBlueWashOnlyForTidal() {
        val artist = read("SkinArtistStyle.kt")
        assertTrue(artist.contains("if (DerbisIsTidal || DerbisIsSpotify"))
        assertTrue(artist.contains("!DerbisIsTidal && !DerbisIsSpotify"))
        val s = read("DerbisApp.kt")
        assertTrue(s.contains("remember(artistPalette, pixel, tidalArtist)"))
        assertTrue(s.contains("if (tidalArtist) TidalDesign.black to TidalDesign.white else if (pixel)"))
        assertTrue(s.contains("val queueAccent = if (DerbisIsTidal) TidalDesign.white else rememberNowPlayingAccent"))
        val backdrop = s.substringAfter("private fun QueueReferenceArtworkBackdrop(").substringBefore("private fun QueueReferenceCurrentTrack(")
        assertTrue(backdrop.contains("if (DerbisIsTidal) {"))
        assertTrue(backdrop.contains("SeamlessArtworkImage(")) // Other skins retain artwork-backed queues.
    }
    @Test fun queueHardcodedControlsAreNeutralOnlyForTidal() {
        val s = read("DerbisApp.kt")
        assertTrue(s.contains("val largeTidalQueue = DerbisIsTidal && LocalDensity.current.fontScale > 1.3f"))
        assertTrue(s.contains(".then(if (largeTidalQueue) Modifier.heightIn(max = queueHeaderMaxHeight)"))
        assertTrue(s.contains("val stackedTidalActions = DerbisIsTidal && LocalDensity.current.fontScale > 1.3f"))
        assertTrue(s.contains("screenHeightDp * 0.25f"))
        assertTrue(s.contains("val queueCardShape = RoundedCornerShape(if (DerbisIsTidal) 12.dp else 22.dp)"))
        assertTrue(s.contains("val accent = if (DerbisIsTidal) TidalDesign.white else Color(0xFFA284FA)"))
        assertTrue(s.contains("color = if (DerbisIsTidal) TidalDesign.white else Color(0xFFA284FA)"))
        assertTrue(s.contains("if (DerbisIsTidal && checked) TidalDesign.black else Color.White"))
    }
    @Test fun lyricsAdaptPresentationNotTimingSelectionOrPlaybackEngine() {
        val s = read("DerbisApp.kt").substringAfter("private fun AppleMusic13FullscreenLyrics(").substringBefore("private fun ImageLyricsSelectionHeader(")
        listOf("if (tidalLyrics) TidalTypography else AppleMusic13Typography", "if (tidalLyrics) LiquidGlassInter else AppleMusic13SfProFallbackFont",
            "if (!tidalLyrics && !imageShareSelectionMode && !liveLyricActive) 2.dp", "if (tidalLyrics || liveLyricActive) 1f else 0.94f",
            "rememberLyricsPlaybackClock(", "centerLyricsItem(", "toggleLyricsShareSelection(", "onCalibrateLine(line.startMs)",
            "onSeekToMs(", "showTranslation && line.translated.isNotBlank()", "showFurigana && hasKanji",
            "onShareLyrics(selectedImageShareLines)", "onTogglePlay()", "onPrevious()", "onNext()").forEach { assertTrue(it, s.contains(it)) }
        assertTrue(s.contains("} else if (imageShareSelectionMode) {"))
        assertTrue(s.contains("AppleMusic13LyricsArtworkBackdrop("))
    }
    @Test fun whiteTidalBadgesAndPlayButtonsKeepDarkReadableForegrounds() {
        assertTrue(read("DerbisApp.kt").contains("DerbisIsTidal -> TidalDesign.black"))
        assertTrue(read("SearchDiscography.kt").contains("if (com.yasuda.derbis.ui.theme.DerbisIsTidal) Color.Black else Color.White"))
        assertTrue(read("SkinHomeSections.kt").contains("color = if (DerbisIsTidal) TidalDesign.black else Color.White"))
        assertTrue(read("theme/HomeDesign.kt").contains("val ArtworkCorner: Dp get() = if (DerbisIsTidal) 2.dp"))
    }
    @Test fun detailDockNoLongerFallsThroughToGenericCyanMiniPlayer() {
        val s = read("AlbumNowPlayingDock.kt")
        val tidal = s.substringAfter("if (DerbisIsTidal) {").substringBefore("if (DerbisIsSpotify) {")
        assertTrue(s.indexOf("if (DerbisIsTidal)") < s.indexOf("if (DerbisIsSpotify)"))
        assertTrue(tidal.contains(".background(TidalDesign.elevated)"))
        assertTrue(tidal.contains("IconButton(onClick = onToggle"))
        assertTrue(tidal.contains("clickable(onClick = onOpenPlayer)"))
        assertTrue(tidal.contains("if (isResolving) DerbisLoadingIndicator"))
        assertFalse(tidal.contains("MiniPlayerToggleButton("))
    }
    @Test fun mediaDescendantsAlreadyRouteToNeutralTidalColorsAndHeroes() {
        val s = read("media/SkinMediaHero.kt")
        assertTrue(s.contains("if (DerbisIsTidal) return ImmersiveMediaColors("))
        assertTrue(read("media/ImmersiveMediaHero.kt").contains("skinMediaColors(primary)?.let { return it }"))
        assertTrue(read("media/ImmersiveMediaHero.kt").contains("TidalMediaHero("))
        assertTrue(read("components/DerbisTrackActionSheet.kt").contains("if (com.yasuda.derbis.ui.theme.DerbisIsTidal) RoundedCornerShape"))
    }
    private fun read(name: String): String = generateSequence(File(System.getProperty("user.dir"))) { it.parentFile }
        .map { File(it, "app/src/main/java/com/yasuda/derbis/ui/$name") }.first(File::isFile).readText()
}
