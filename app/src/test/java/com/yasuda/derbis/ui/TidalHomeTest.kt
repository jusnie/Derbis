package com.yasuda.derbis.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import com.yasuda.derbis.domain.DerbisDockActions
import com.yasuda.derbis.domain.DerbisTab
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class TidalHomeTest {
    @Test fun gridsAdaptToSmallScreensLargeFontsAndTablets() {
        assertEquals(1, tidalHomeShortcutColumns(320f, 1f))
        assertEquals(2, tidalHomeShortcutColumns(412f, 1f))
        assertEquals(3, tidalHomeShortcutColumns(800f, 1f))
        assertEquals(1, tidalHomeShortcutColumns(800f, 1.8f))
    }
    @Test fun dockHasRoomForScaledMetadata() {
        assertEquals(80f, tidalDockMiniHeight(1f), 0f)
        assertEquals(96f, tidalDockMiniHeight(1.8f), 0f)
        assertEquals(144f, tidalDockMiniHeight(3f), 0f)
    }
    @Test fun referenceOrderOnlyAppliesToUncustomizedTabs() {
        val entries = listOf(DerbisDockActions.Home, DerbisDockActions.Search, DerbisDockActions.Explore, DerbisDockActions.Library)
            .map { DerbisDockEntry(it, it, DerbisTab.Home, it, Icons.Rounded.Home) }
        assertEquals(listOf(DerbisDockActions.Home, DerbisDockActions.Explore, DerbisDockActions.Search, DerbisDockActions.Library),
            tidalDockEntries(entries, true).map { it.action })
        assertSame(entries, tidalDockEntries(entries, false))
        assertEquals(entries.reversed(), tidalDockEntries(entries.reversed(), false))
    }
    @Test fun onlyTidalUsesItsHomeAndChromeComponents() {
        val prism = read("PrismHome.kt")
        val sections = read("SkinHomeSections.kt")
        listOf("TidalHomeHeader", "TidalHomeCompactShelf", "TidalHomeArtworkShelf", "TidalHomeFeatureCard").forEach {
            val at = prism.indexOf("$it(")
            assertTrue(it, at > 0)
            assertTrue(it, prism.substring((at - 60).coerceAtLeast(0), at).contains("DerbisIsTidal"))
        }
        assertTrue(sections.contains("TidalHomeCollectionsShelf(title, collections, covers, inset, onOpen)"))
        assertTrue(sections.contains("TidalHomeSectionTitle(title, inset, actions = actions)"))
        assertTrue(sections.contains("SpotifyMixCard(collection, tracks, onOpen)"))
        assertTrue(prism.contains("SpotifyHomeHeader(hero, inset, onSettings, name, onOpenZone)"))
        val app = read("DerbisApp.kt")
        assertTrue(app.contains("if (DerbisIsTidal) {\n                                        TidalMiniPlayer("))
        assertTrue(app.contains("if (DerbisIsTidal) {\n                        TidalBottomChrome("))
        assertTrue(app.contains("TidalBottomTabs(tabBarEditor.config, backgroundTab, dispatchDockAction)"))
    }
    @Test fun homeRetainsRealDataLongPressNavigationAndLocalizedLabelsWithoutInventedHero() {
        val source = read("TidalHome.kt")
        listOf("onClick = item.onClick", "onLongClick = item.onLongClick", "onOpen(collection.id)",
            "onSelect(zone)", "menuOpen = false; onSearch()", "menuOpen = false; onSettings()", "s.home", "s.search", "s.settings",
            "s.themeStudio", "s.jamTitle", "heading()", "item.artwork(Modifier.fillMaxSize(), item.round)").forEach {
            assertTrue(it, source.contains(it))
        }
        assertFalse(source.contains("TidalHomeHero"))
        assertFalse(source.contains("StudioHero"))
        assertFalse(source.contains("derbisGlass"))
        assertFalse(source.contains("derbisPressable"))
        assertFalse(source.contains("LOSSLESS"))
    }
    @Test fun artworkIsTwoColumnVerticalNotOldHorizontalCarousel() {
        val source = read("TidalHome.kt")
        val gridAndShelf = source.substring(source.indexOf("internal fun <T> TidalHomeGrid"), source.indexOf("internal fun TidalHomeShelfSection"))
        assertFalse(gridAndShelf.contains("LazyRow"))
        assertFalse(gridAndShelf.contains(".take("))
        listOf("items.chunked(columns)", "Arrangement.spacedBy(16.dp)", "RoundedCornerShape(2.dp)",
            "TextOverflow.Ellipsis", "maxLines = 2", "fontScale").forEach { assertTrue(it, gridAndShelf.contains(it)) }
        assertTrue(source.contains("TidalHomeArtworkShelf(items.take(4), isPlaying, inset, Modifier)"))
        assertTrue(source.contains("itemsIndexed(items.chunked(columns)"))
        assertTrue(read("HomeStudioStyles.kt").contains("TidalHomeShelfSection(title, items, isPlaying, spec.inset"))
        assertFalse(source.contains(".rotate("))
        assertFalse(source.contains("artistArtworkUrl"))
        assertTrue(read("HomeExperience.kt").contains("TidalHomeGenreChips(zones, contentPadding, onSelect, modifier)"))
        assertTrue(read("HomeStudioStyles.kt").contains("background(TidalDesign.black)"))
        assertTrue(read("HomeStudioStyles.kt").contains("TidalHomeSectionTitle(title, 0.dp, modifier = headerModifier)"))
    }
    @Test fun collectionShowAllIsARealLazyBrowserNotALostDestination() {
        val source = read("TidalHome.kt")
        listOf("Text(s.showAll", "showAll = true", "Dialog(onDismissRequest", "collections.take(4)",
            "itemsIndexed(collections.chunked(columns)", "showAll = false; onOpen(id)", "Icon(Icons.Rounded.Close, s.close").forEach {
            assertTrue(it, source.contains(it))
        }
    }
    @Test fun chromeKeepsPlaybackGesturesAccessibilityCustomizationAndRadioPolicy() {
        val source = read("TidalBottomChrome.kt")
        listOf("playbackActions.toggle", "playbackActions.next", "playbackActions.open", "handleMiniPlayerDragEvent(",
            "enabled = !liveRadio", "model.liveNowPlaying", "entry.spoken", "Role.Tab", "onAction(entry)",
            "DerbisTabBarConfig.defaultItems()", "entry.iconId == DerbisDockIcons.defaultFor(entry.action)",
            "testTag(\"tidal-bottom-chrome\")", "playerMorphAnchor", "horizontalScroll").forEach { assertTrue(it, source.contains(it)) }
        assertFalse(source.contains("Brush."))
        assertFalse(source.contains("derbisGlass"))
        assertFalse(source.contains("LinearProgressIndicator"))
        assertTrue(read("DerbisChromeLayout.kt").contains("tidalDockMiniHeight(LocalDensity.current.fontScale)"))
    }
    private fun read(name: String): String = generateSequence(File(System.getProperty("user.dir"))) { it.parentFile }
        .map { File(it, "app/src/main/java/com/yasuda/derbis/ui/$name") }.first(File::isFile).readText()
}
