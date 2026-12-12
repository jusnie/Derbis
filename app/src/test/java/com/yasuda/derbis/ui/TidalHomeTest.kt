package com.yasuda.derbis.ui

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class TidalHomeTest {
    @Test fun shortcutsAdaptToSmallScreensLargeFontsAndTablets() {
        assertEquals(1, tidalHomeShortcutColumns(320f, 1f))
        assertEquals(2, tidalHomeShortcutColumns(412f, 1f))
        assertEquals(3, tidalHomeShortcutColumns(800f, 1f))
        assertEquals(1, tidalHomeShortcutColumns(800f, 1.8f))
    }
    @Test fun shelfWidthsRemainBoundedAndLargeFontsHaveMoreRoom() {
        assertEquals(164f, tidalHomeCardWidth(412f, 1f, false), 0f)
        assertEquals(188f, tidalHomeCardWidth(412f, 1.8f, false), 0f)
        assertEquals(132f, tidalHomeCardWidth(412f, 1f, true), 0f)
        assertEquals(0f, tidalHomeCardWidth(-10f, 1f, false), 0f)
        assertTrue(tidalHomeCardWidth(120f, 1f, false) < 120f)
    }
    @Test fun onlyTidalUsesItsNewHomeComponents() {
        val prism = read("PrismHome.kt")
        val sections = read("SkinHomeSections.kt")
        listOf("TidalHomeHeader", "TidalHomeCompactShelf", "TidalHomeArtworkShelf", "TidalHomeFeatureCard").forEach {
            val at = prism.indexOf("$it(")
            assertTrue(it, at > 0)
            assertTrue(it, prism.substring((at - 60).coerceAtLeast(0), at).contains("DerbisIsTidal"))
        }
        assertTrue(sections.contains("DerbisIsTidal -> TidalHomeCollectionCard"))
        assertTrue(sections.contains("TidalHomeSectionTitle(title, inset, actions)"))
        assertTrue(sections.contains("SpotifyMixCard(collection, tracks, onOpen)"))
        assertTrue(prism.contains("SpotifyHomeHeader(hero, inset, onSettings, name, onOpenZone)"))
    }
    @Test fun homeRetainsRealDataTapLongPressNavigationAndLocalizedLabels() {
        val source = read("TidalHome.kt")
        listOf("onClick = item.onClick", "onLongClick = item.onLongClick", "onClick = hero.onOpen",
            "onOpen(collection.id)", "onSelect(zone)", "onClick = onSearch", "onClick = onSettings",
            "s.home", "s.search", "s.settings", "s.themeStudio", "s.jamTitle", "heading()",
            "item.artwork(Modifier.fillMaxSize(), item.round)", "hero.isCurrent && hero.isPlaying").forEach {
            assertTrue(it, source.contains(it))
        }
        assertFalse(source.contains("derbisGlass"))
        assertFalse(source.contains("derbisPressable"))
        assertFalse(source.contains("LOSSLESS"))
    }
    @Test fun homeDoesNotBorrowGlassOrFanArtAndUsesSafeTextAndArtworkBounds() {
        val source = read("TidalHome.kt")
        listOf("RoundedCornerShape(6.dp)", "TextOverflow.Ellipsis", "min = 48.dp", "maxLines = 2",
            "tracks.isNotEmpty()", "TidalDesign.surface", "fontScale").forEach { assertTrue(it, source.contains(it)) }
        assertFalse(source.contains(".rotate("))
        assertFalse(source.contains("artistArtworkUrl"))
        assertTrue(read("HomeExperience.kt").contains("TidalHomeGenreChips(zones, contentPadding, onSelect, modifier)"))
        assertTrue(read("HomeStudioStyles.kt").contains("background(TidalDesign.black)"))
    }
    private fun read(name: String): String = generateSequence(File(System.getProperty("user.dir"))) { it.parentFile }
        .map { File(it, "app/src/main/java/com/yasuda/derbis/ui/$name") }.first(File::isFile).readText()
}
