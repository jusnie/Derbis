package com.yasuda.derbis.ui

import java.nio.file.Files
import java.nio.file.Path
import org.junit.Assert.*
import org.junit.Test

class AppleWholeSkinTest {
    private fun source(name: String): String = sequenceOf(
        Path.of("app/src/main/java/com/yasuda/derbis/ui", name),
        Path.of("src/main/java/com/yasuda/derbis/ui", name)
    ).first(Files::exists).let(Files::readString)

    @Test fun `song rows grow with text rather than forcing a fixed sleeve height`() {
        val body = source("AppleMusicComponents.kt").substringAfter("internal fun AppleMusicSongRow(")
            .substringBefore("internal fun AppleMusicExplicitBadge(")
        assertTrue(body.contains(".heightIn(min = AppleMusicDesign.songRow)"))
        assertFalse(body.contains(".height(AppleMusicDesign.songRow)"))
        assertTrue(body.contains(".padding(vertical = 4.dp)"))
    }

    @Test fun `independent row overflow actions have localized labels and 48dp targets`() {
        val body = source("AppleMusicComponents.kt")
        assertEquals(2, Regex("contentDescription = moreLabel").findAll(body).count())
        assertEquals(2, Regex("Modifier.size\\(48.dp\\).clickable\\(role = Role.Button, onClickLabel = moreLabel").findAll(body).count())
        assertFalse(body.contains("size(width = 38.dp, height = 48.dp)"))
    }

    @Test fun `media action does not dispatch while busy and its label is bounded`() {
        val body = source("media/AppleMusicMediaHero.kt")
        assertTrue(body.contains("enabled = enabled && !loading"))
        assertTrue(body.contains("modifier.heightIn(min = 50.dp)"))
        assertTrue(body.contains("modifier = Modifier.weight(1f, fill = false)"))
        assertTrue(body.contains(".coerceAtLeast(0.dp)"))
    }

    @Test fun `mini text and bottom clearance grow together only for Apple`() {
        assertEquals(48f, appleMiniContentHeightDp(1f), 0f)
        assertEquals(48f, appleMiniContentHeightDp(0.8f), 0f)
        for (scale in listOf(1.3f, 1.8f, 2f, 3f)) {
            assertTrue(appleMiniContentHeightDp(scale) >= 32f * scale + 12f)
        }
        assertTrue(source("MiniPlayerStyles.kt").contains("if (DerbisIsAppleMusic) appleMiniContentHeightDp"))
        assertTrue(source("DerbisChromeLayout.kt").contains("appleMiniContentHeightDp(LocalDensity.current.fontScale).dp + 16.dp"))
    }

    @Test fun `tabs measure scaled content and preserve selected semantics`() {
        val body = source("AppleMusicChrome.kt")
        assertTrue(body.contains(".height(IntrinsicSize.Min).heightIn(min = 80.dp)"))
        assertTrue(body.contains(".selectable(active, role = Role.Tab"))
    }

    @Test fun `home audit uses the same content boundary as the live screen`() {
        val body = source("AppleMusicHome.kt")
        assertTrue(body.contains("AppleMusicHomeBody(data, actions, homeListState"))
        assertTrue(body.contains("internal fun AppleMusicHomeBody("))
        assertTrue(body.contains("val reload = onReload"))
        assertTrue(body.contains("appleMusicItemOpener(actions, onOpenEditorialCollection)"))
    }

    @Test fun `large queue header constraint includes Apple but retains Tidal predicate`() {
        assertTrue(source("DerbisApp.kt").contains("(DerbisIsTidal || DerbisIsAppleMusic) && LocalDensity.current.fontScale > 1.3f"))
    }

    @Test fun `artist hero and header controls meet the shared 48dp target floor`() {
        val body = source("AppleMusicArtist.kt")
        assertTrue(body.contains("private val AppleMusicArtistPlaySize = 48.dp"))
        assertTrue(body.contains("private val AppleMusicArtistChromeHeight = 48.dp"))
    }

    @Test fun `Apple destination inset budgets the measured navigation and outer gap`() {
        assertEquals(80f, appleNavigationContentHeightDp(1f), 0f)
        assertEquals(97f, appleNavigationContentHeightDp(3f), 0f)
        assertTrue(source("DerbisChromeLayout.kt").contains("appleNavigationContentHeightDp(LocalDensity.current.fontScale).dp + 6.dp"))
    }

    @Test fun `Apple queue radio reports checked state and keeps a 48dp hit area`() {
        val body = source("DerbisApp.kt").substringAfter("private fun QueueEndlessToggle(").substringBefore("private fun QueueSectionHeader(")
        assertTrue(body.contains("Modifier.width(52.dp).heightIn(min = 48.dp)"))
        assertTrue(body.contains(".toggleable(value = checked, role = Role.Switch"))
        assertTrue(body.contains("contentDescription = radioLabel"))
    }

    @Test fun `Apple search preserves utilities without crowding input or using expressive cookie shapes`() {
        val body = source("AppleMusicSearch.kt")
        assertTrue(body.contains("internal fun AppleMusicSearchHeader("))
        assertTrue(body.contains("Modifier.weight(1f).heightIn(min = 50.dp)"))
        assertTrue(body.contains("KeyboardActions(onSearch = { onSearch(query) })"))
        assertTrue(body.contains("Checkbox(lyricsActive, null)"))
        assertFalse(body.contains("MaterialShapes"))
        assertTrue(source("DerbisApp.kt").contains("AppleMusicSearchHeader(query, placeholder"))
        assertTrue(source("DerbisApp.kt").contains("if (DerbisIsAppleMusic) CircleShape else MaterialShapes.Cookie9Sided.toShape()"))
    }

    @Test fun `Apple album artist and playlist docks share Apple type and plain transport`() {
        assertTrue(source("AlbumNowPlayingDock.kt").contains("AppleMusicDetailDock(track, isPlaying, isResolving"))
        assertTrue(source("library/LibraryActions.kt").contains("com.yasuda.derbis.ui.AppleMusicDetailDock(track, isPlaying, false"))
        val body = source("AppleMusicDetailDock.kt")
        assertTrue(body.contains("appleMiniContentHeightDp(LocalDensity.current.fontScale)"))
        assertTrue(body.contains(".background(AppleMusicDesign.chrome)"))
        assertTrue(body.contains("enabled = !isResolving"))
        assertFalse(body.contains("MiniPlayerToggleButton"))
        assertFalse(body.contains("DerbisDockProgress"))
    }

    @Test fun `large Apple queue moves duration into bounded subtitle instead of wrapping a fixed column`() {
        val body = source("DerbisApp.kt")
        assertTrue(body.contains("val largeAppleQueue = DerbisIsAppleMusic && LocalDensity.current.fontScale > 1.3f"))
        assertTrue(body.contains("""if (largeAppleQueue) "${'$'}{track.artist} · ${'$'}{formatQueueDuration(track.durationMs)}" else track.artist"""))
        assertTrue(body.contains("if (!largeAppleQueue) {"))
    }

    @Test fun `Apple Home empty and loading states are visible rather than a blank page`() {
        val body = source("AppleMusicHome.kt")
        assertTrue(body.contains("shelves.isEmpty() && editorial.loading"))
        assertTrue(body.contains("shelves.isEmpty() && plan.leading.isEmpty() && !editorial.failed"))
        assertTrue(body.contains("!(homeRadio.visible && homeRadio.stations.isNotEmpty())"))
        assertTrue(body.contains("item(key = \"apple-home-empty\""))
        assertTrue(body.contains(".testTag(\"apple-home-loading\")"))
    }

    @Test fun `reference skin uses flat tabs with muted inactive labels and no floating capsule`() {
        val body = source("AppleMusicChrome.kt")
        assertFalse(body.contains(".shadow("))
        assertFalse(body.contains(".border("))
        assertTrue(body.contains("AppleMusicSkinDesign.inactiveTab"))
        assertTrue(body.contains("fontSize = 13.sp, lineHeight = 16.sp"))
        for (scale in listOf(1f, 1.8f, 3f)) {
            assertTrue(appleNavigationContentHeightDp(scale) >= 45f + 16f * scale)
        }
    }

    @Test fun `Home recommendations and Browse banners have independent reference layouts`() {
        val body = source("AppleMusicComponents.kt")
        assertTrue(body.contains("if (featured) AppleMusicFeaturedCard"))
        assertTrue(body.contains("else AppleMusicHeroCard"))
        assertTrue(body.contains("aspectRatio(1f).background(AppleMusicDesign.placeholder)"))
        assertTrue(source("AppleMusicHome.kt").contains("featured = true"))
        assertFalse(source("AppleMusicGenre.kt").contains("featured = true"))
    }

    @Test fun `reference page actions and search use rectangular rounded shapes`() {
        assertTrue(source("media/AppleMusicMediaHero.kt").contains(".clip(AppleMusicSkinDesign.actionShape)"))
        assertTrue(source("AppleMusicComponents.kt").contains("modifier.heightIn(min = 50.dp).clip(AppleMusicSkinDesign.actionShape)"))
        assertTrue(source("AppleMusicComponents.kt").contains("modifier.aspectRatio(1.6f)"))
        assertTrue(source("AppleMusicSearch.kt").contains(".clip(AppleMusicSkinDesign.searchShape)"))
        assertTrue(source("AppleMusicComponents.kt").contains("modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)"))
    }

    @Test fun `page reference tokens cannot leak into the player or shared theme`() {
        val root = sequenceOf(Path.of("app/src/main/java/com/yasuda/derbis/ui"),
            Path.of("src/main/java/com/yasuda/derbis/ui")).first(Files::exists)
        for (folder in listOf("player", "theme")) {
            Files.walk(root.resolve(folder)).use { paths ->
                paths.filter { Files.isRegularFile(it) && it.toString().endsWith(".kt") }.forEach {
                    assertFalse("Page-only styling leaked into $it", Files.readString(it).contains("AppleMusicSkinDesign"))
                }
            }
        }
    }

    @Test fun `native review collection and Library follow page styling without changing global ink`() {
        val collection = source("AppleMusicCollectionScreen.kt")
        assertTrue(collection.contains("fontSize = 30.sp, lineHeight = 36.sp"))
        assertTrue(collection.contains("widthIn(max = 300.dp)"))
        assertTrue(source("library/DerbisLibraryScreen.kt").contains(
            "else if (com.yasuda.derbis.ui.theme.DerbisIsAppleMusic) com.yasuda.derbis.ui.theme.AppleMusicDesign.background else DerbisInk"))
    }

    @Test fun `reference geometry is fixed by source dimensions rather than approximate viewport fractions`() {
        val design = source("AppleMusicSkinDesign.kt")
        assertTrue(design.contains("250.dp.coerceAtMost"))
        assertTrue(design.contains("170.dp.coerceAtMost"))
        val pages = source("AppleMusicReferencePages.kt")
        assertTrue(pages.contains("heightIn(min = 100.dp)"))
        assertTrue(pages.contains("Modifier.size(40.dp)"))
        assertTrue(pages.contains("fontSize = 35.sp, lineHeight = 42.sp"))
        val cards = source("AppleMusicComponents.kt")
        assertTrue(cards.contains("heightIn(min = 70.dp)"))
        assertTrue(cards.contains("horizontalAlignment = Alignment.CenterHorizontally"))
        assertFalse(cards.contains("setToSaturation(0f)"))
    }

    @Test fun `Apple reference has a fifth Radio slot backed by the existing Explore radio route`() {
        val chrome = source("AppleMusicChrome.kt")
        assertTrue(chrome.contains("listOf(it to false, it to true)"))
        assertTrue(chrome.contains("if (radioSlot) radio.change(true)"))
        assertTrue(chrome.contains("radio.open == radioSlot"))
        val root = source("DerbisApp.kt")
        assertTrue(root.contains("LocalAppleSkinRadio provides AppleSkinRadioNavigation(liveRadioOpen)"))
        assertTrue(root.contains("if (radioVisible) viewModel.selectTab(DerbisTab.Explore)"))
        assertTrue(root.contains("if (liveRadioOpen) {"))
    }

    @Test fun `Apple Browse is its own page and Search begins with the reference category grid`() {
        val root = source("DerbisApp.kt")
        assertTrue(root.contains("AppleMusicReferenceBrowse(listState, state"))
        assertTrue(root.contains("item(key = \"apple-search-categories\")"))
        val pages = source("AppleMusicReferencePages.kt")
        assertTrue(pages.contains("categories.chunked(2)"))
        assertTrue(pages.contains("AppleMusicHeroCarousel(heroes)"))
        val search = source("AppleMusicSearch.kt")
        assertTrue(search.contains("AppleMusicReferenceHeader(strings.search"))
        assertTrue(search.contains("onVoice"))
        assertTrue(search.contains("onToggleLyrics()"))
        assertTrue(search.contains("onRecognize()"))
    }

    @Test fun `Library reference shows four category rows and keeps extra functions in its account menu`() {
        val rows = source("library/LibraryBrowse.kt").substringAfter("if (com.yasuda.derbis.ui.theme.DerbisIsAppleMusic)").substringBefore("if (DerbisIsPrism)")
        assertTrue(rows.contains("listOf(LibraryCategory.Playlists, LibraryCategory.Artists, LibraryCategory.Albums, LibraryCategory.Songs)"))
        assertFalse(rows.contains("Text(entry.summary"))
        val menu = source("library/AppleMusicReferenceLibrary.kt")
        for (action in listOf("onCategory(entry.category)", "onFavorites()", "onRecent()", "onInsights()", "onSearch()")) assertTrue(menu.contains(action))
        assertTrue(source("library/DerbisLibraryScreen.kt").contains("apple-library-recent-shelf"))
    }

    @Test fun `Radio reference uses real stations and retains the full directory behind an Apple-only guard`() {
        val host = source("LiveRadioScreen.kt")
        assertTrue(host.contains("if (com.yasuda.derbis.ui.theme.DerbisIsAppleMusic && !appleDirectoryOpen)"))
        assertTrue(host.contains("onDirectory = { appleDirectoryOpen = true }"))
        val radio = source("AppleMusicReferenceRadio.kt")
        assertTrue(radio.contains("state.favorites + state.stations"))
        assertTrue(radio.contains("aspectRatio(380f / 280f)"))
        assertTrue(radio.contains("heightIn(min = 100.dp)"))
        assertTrue(radio.contains("onPlay(station)"))
        assertTrue(radio.contains("onFavorite(station)"))
        assertFalse(radio.contains("9:30"))
    }

    @Test fun `Search category artwork retries unavailable full size images instead of immediately leaving flat tiles`() {
        val cards = source("AppleMusicComponents.kt").substringAfter("internal fun AppleMusicCategoryTile(")
        assertTrue(cards.contains("remember(portrait, fallbackPortrait)"))
        assertTrue(cards.contains("/hqdefault.jpg"))
        assertTrue(cards.contains("!fallbackAttempted"))
        assertTrue(cards.contains("artwork = fallbackPortrait"))
        assertTrue(source("AppleMusicSearch.kt").contains("Artists, Songs, Lyrics and More"))
    }

    @Test fun `reference artist starts with Top Songs rather than the generic Favorites dashboard`() {
        val root = source("DerbisApp.kt")
        assertTrue(root.contains("likedTracks.isNotEmpty() && (!DerbisIsAppleMusic || appleFavoritesVisible)"))
        assertTrue(root.contains("onToggleFavorites = { appleFavoritesVisible = !appleFavoritesVisible }"))
        assertTrue(root.contains("AppleReferenceArtistSongs(rankedTracks"))
    }

    @Test fun `reference artist song list uses full width 50dp sleeves and real album metadata`() {
        val artist = source("AppleReferenceArtistSongs.kt")
        assertTrue(artist.contains("Modifier.size(50.dp)"))
        assertTrue(artist.contains("fontSize = 20.sp"))
        assertTrue(artist.contains("listOf(track.album, track.year)"))
        assertFalse(artist.contains("LazyRow"))
        assertFalse(artist.contains("2022"))
    }

    @Test fun `reference media moves auxiliary controls above the artwork instead of an extra hero row`() {
        val media = source("media/AppleMusicMediaHero.kt")
        val actions = media.substringAfter("internal fun AppleMusicMediaActionRow(").substringBefore("private fun AppleMediaPill(")
        assertFalse(actions.contains("secondary()"))
        assertFalse(actions.contains("onDownload"))
        assertTrue(media.contains("internal fun AppleReferenceMediaTopBar("))
        assertTrue(media.contains("Modifier.size(30.dp)"))
        val album = source("DerbisApp.kt")
        assertTrue(album.contains("description.isNotBlank() && !DerbisIsAppleMusic"))
        assertTrue(album.contains("if (albumSaved) Icons.Rounded.Check else Icons.Rounded.Add"))
        assertTrue(source("PlaylistHitOverlay.kt").contains("enabled = preview.tracks.isNotEmpty(), onClick = onDownload"))
    }

}
