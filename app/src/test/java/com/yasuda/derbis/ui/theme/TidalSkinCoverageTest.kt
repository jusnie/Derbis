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
    @Test fun tidalSearchUsesWhiteFieldAndMovesUtilitiesToRealMenu() {
        val s = read("TidalBrowseSurfaces.kt")
        val header = s.substringAfter("internal fun TidalSearchHeader(").substringBefore("internal fun TidalSearchTabs(")
        assertTrue(header.contains(".background(Color.White)"))
        listOf("onSearch(query)", "onQuery", "onClear", "onVoice()", "onRecognize()", "onToggleLyrics()", "DropdownMenu(menu").forEach { assertTrue(it, header.contains(it)) }
        assertTrue(read("DerbisApp.kt").contains("if (DerbisIsTidal) {\n        TidalSearchHeader("))
    }
    @Test fun tidalSearchKeepsLiveResultsAndSelectionButNotGenericHeroCards() {
        val s = read("DerbisApp.kt")
        assertTrue(s.contains("if (filter == SearchFilter.Artists || DerbisIsTidal)"))
        assertTrue(s.contains("TidalFlatTrackRow(track, current = track.id == currentTrackId"))
        assertTrue(s.contains("if (!DerbisIsTidal) item(key = \"search-taste-hints\""))
        listOf("viewModel::setSearchFilter", "viewModel.loadMoreSearchSection(filter)", "selection.resolveSelected", "SearchTrackActionsMenu(track, menu").forEach { assertTrue(it, s.contains(it)) }
    }
    @Test fun tidalQueueDispatchesBeforeOtherShellsAndSharesMutationEngine() {
        val s = read("DerbisApp.kt").substringAfter("internal fun QueueOverlay(").substringBefore("private fun QueueReferenceArtworkBackdrop(")
        assertTrue(s.contains("if (DerbisIsTidal) {\n        TidalQueueContent("))
        listOf("queueListState, queueTrackRow", "onRemove(QueueRemovalTarget(track", "buildReorderModifier(index)", "latestMove(dragIndex, dragIndex + 1)", "onRemoveSelected(upcomingEntries.map", "onPrepareQueuePlaylist(state.activeQueueSpaceId)", "QueueSelectionBar(").forEach { assertTrue(it, s.contains(it)) }
    }
    @Test fun tidalQueueDoesNotReuseTheGenericDashboard() {
        val s = read("TidalBrowseSurfaces.kt").substringAfter("internal fun TidalQueueContent(").substringBefore("internal fun TidalCompactTransport(")
        assertTrue(s.contains("Next Up"))
        assertTrue(s.contains("LazyColumn(Modifier.weight(1f)"))
        assertTrue(s.contains("TidalQueueSeekStrip(state, onSeek)"))
        assertFalse(s.contains("QueueReferencePlaybackRail("))
        assertFalse(s.contains("PlayerOutputVolume("))
        listOf("onSave()", "onClear()", "onToggleRadio()", "selection()", "output()").forEach { assertTrue(it, s.contains(it)) }
    }
    @Test fun tidalNextUpExposesJamAndStateBackedEndlessSwitch() {
        val s = read("TidalBrowseSurfaces.kt").substringAfter("item(key = \"tidal-next-up\")").substringBefore("if (entries.isEmpty())")
        listOf("Next Up", "Derbis Jam", "onClick = onOpenJam", "state.radioEnabled", "role = Role.Switch",
            "onToggleRadio()", "Switch(checked = state.radioEnabled", "LocalDensity.current.fontScale", "FlowRow(")
            .forEach { assertTrue(it, s.contains(it)) }
        val menu = read("TidalBrowseSurfaces.kt").substringAfter("internal fun TidalQueueContent(").substringBefore("LazyColumn(")
        assertFalse(menu.contains("onOpenJam()"))
        assertFalse(menu.contains("onToggleRadio()"))
    }
    @Test fun tidalNextUpUsesVectorJamAndSingleLineEndlessLabel() {
        val s = read("TidalBrowseSurfaces.kt").substringAfter("item(key = \"tidal-next-up\")").substringBefore("if (entries.isEmpty())")
        assertTrue(s.contains("IconButton(onClick = onOpenJam"))
        assertTrue(s.contains("painterResource(R.drawable.ic_tidal_jam)"))
        assertTrue(s.contains("contentDescription = \"Derbis Jam\""))
        assertTrue(s.contains("\"Endless Listening\""))
        assertTrue(s.contains("fontSize = 12.sp, maxLines = 1"))
        assertFalse(s.contains("Endless\\nListening"))
    }
    @Test fun tidalCompactTransportUsesSharedOriginalVectorAssetsAndExistingCallbacks() {
        val s = read("TidalBrowseSurfaces.kt").substringAfter("internal fun TidalCompactTransport(").substringBefore("internal fun TidalExpandedLyrics(")
        listOf("ic_tidal_shuffle", "ic_tidal_previous", "ic_tidal_play", "ic_tidal_pause", "ic_tidal_next",
            "ic_tidal_repeat_one", "ic_tidal_repeat", "onClick = onShuffle", "onClick = onPrevious",
            "onClick = onTogglePlay", "onClick = onNext", "onClick = onRepeat", "state.shuffleEnabled", "RepeatMode.One")
            .forEach { assertTrue(it, s.contains(it)) }
        assertFalse(s.contains("Icons.Rounded."))
    }
    @Test fun tidalSearchAlbumCardsBypassPrismArtworkAndDoNotChangeOtherStyles() {
        val s = read("SearchDiscography.kt")
        assertTrue(s.contains("TidalSearchCard(card, actions, modifier, onClick)"))
        assertTrue(read("DerbisApp.kt").contains("TidalAlbumHitRow(albums, onClick, onDownload)"))
        assertTrue(read("DerbisApp.kt").contains("TidalPlaylistHitRow(playlists, onOpen, onPlay, onDownload)"))
        val card = s.substringAfter("private fun TidalSearchCard(").substringBefore("private fun SearchCardActions(")
        assertFalse(card.contains("RoundedCornerShape"))
        assertFalse(card.contains("PrismAccent"))
        assertTrue(card.contains("SearchCardActions(actions"))
        assertTrue(s.contains("SearchCardStyle.Prism -> PrismSearchCard("))
    }
    @Test fun referenceIconsReachDockHomeSearchLyricsAndMediaWithoutReplacingSharedGlyphs() {
        assertTrue(read("TidalBottomChrome.kt").contains("TidalIcons.Next"))
        assertTrue(read("TidalHome.kt").contains("TidalIcons.Search"))
        assertTrue(read("media/TidalMediaHero.kt").contains("TidalIcons.Shuffle"))
        assertTrue(read("TidalBrowseSurfaces.kt").contains("TidalIcons.Back"))
        assertTrue(read("TidalBrowseSurfaces.kt").contains(".blur(72.dp)"))
        assertTrue(read("AlbumNowPlayingDock.kt").contains("if (isPlaying) TidalIcons.Pause else TidalIcons.Play"))
    }
    @Test fun tidalExpandedLyricsAreDedicatedAndLineSyncedNotAppleKaraoke() {
        val root = read("DerbisApp.kt")
        assertTrue(root.contains("else if (DerbisIsTidal && !isSpicyLyrics) {\n        TidalExpandedLyrics("))
        val s = read("TidalBrowseSurfaces.kt").substringAfter("internal fun TidalExpandedLyrics(").substringBefore("private fun TidalQueueSeekStrip(")
        listOf("rememberLyricsPlaybackClock(", "activeLyricIndex(", "lyricsOffsetPosition(clock.positionMs, offset)", "centerLyricsItem(", "NestedScrollSource.UserInput", "manualScroll = true", "onSeekToMs((line.startMs + lyricsOffsetMs)", "onCalibrateLine(line.startMs)", "showTranslation &&", "showRomanization &&", "showFurigana &&", "toggleLyricsShareSelection(", "onShare(selected)").forEach { assertTrue(it, s.contains(it)) }
        assertFalse(s.contains("KaraokeWordTimedText("))
        assertFalse(s.contains("AppleMusic13LyricsFloatingButton("))
        assertFalse(s.contains("PlayerOutputVolume("))
        assertFalse(s.contains("Slider("))
    }
    @Test fun tidalQueueSeekStripNeverDrawsThumbOrStopDot() {
        val s = read("TidalBrowseSurfaces.kt").substringAfter("private fun TidalQueueSeekStrip(")
        assertTrue(s.contains("thumb = {}"))
        assertTrue(s.contains("drawStopIndicator = null"))
        assertTrue(s.contains("drag?.let(onSeek)"))
    }
    private fun read(name: String): String = generateSequence(File(System.getProperty("user.dir"))) { it.parentFile }
        .map { File(it, "app/src/main/java/com/yasuda/derbis/ui/$name") }.first(File::isFile).readText()
}
