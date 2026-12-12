package com.yasuda.derbis.ui

import com.yasuda.derbis.domain.HomeSectionId
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class TidalDestinationsTest {
    @Test fun collectionFilterPreservesRealOrderAndOnlySelectsCollectionFeed() {
        val order = listOf(HomeSectionId.Charts, HomeSectionId.EditorialCollections, HomeSectionId.QuickPicks)
        assertEquals(order, tidalHomeSectionOrder(order, false))
        assertEquals(listOf(HomeSectionId.EditorialCollections), tidalHomeSectionOrder(order, true))
        assertTrue(tidalHomeSectionOrder(emptyList(), true).isEmpty())
    }
    @Test fun realLibraryControllerOwnsTidalAndPreservesActions() {
        val source = read("library/DerbisLibraryScreen.kt")
        listOf("DerbisIsTidal", "TidalCollectionOverview(", "entries = librarySections", "switchCategory(it)",
            "openSmartCollectionName = SMART_COLLECTION_FAVORITES", "viewModel.openPlaylist(it.id)",
            "viewModel.openPlaylistStudio(it.id)", "librarySectionRequest", "handledSectionRequestNonce",
            "LibraryToolbar(", "LibraryPlaylistFilterRow(", "LibraryImportPlaylistCard(", "LibraryCategory.Device ->",
            "LibraryCategory.Playlists ->", "libraryOverviewSearch(").forEach { assertTrue(it, source.contains(it)) }
        assertFalse(read("library/TidalCollection.kt").contains("DerbisViewModel"))
    }
    @Test fun realExploreRetainsOverlayAndCatalogRoutes() {
        val app = read("DerbisApp.kt").substringAfter("internal fun ExploreScreen(").substringBefore("private class ExploreFreshSection")
        listOf("TidalExploreContent(", "viewModel::openSearch", "viewModel::openSettings", "viewModel.selectExploreZone(zone)",
            "exploreMoodDestination(zone.id)", "ExploreNewReleasesDestination", "ExploreMoodsDestination", "ExploreOverlays(",
            "freshTrackActions", "ExploreRow.MixTools", "viewModel.consumeExploreOpenRequest()").forEach { assertTrue(it, app.contains(it)) }
        val source = read("TidalExplore.kt")
        listOf("tracks.take(4)", "onNewReleases", "onMoods", "onZone(zone)", "onPlay(track)", "trackActions(track)",
            "mixTools()", "loading", "s.exploreEmpty", "TidalHomeGrid(zones", "testTag(\"tidal-explore\")").forEach { assertTrue(it, source.contains(it)) }
    }
    @Test fun navigationDoesNotPretendExploreIsAnInbox() {
        val source = read("TidalBottomChrome.kt")
        assertFalse(source.contains("NotificationsNone"))
        assertTrue(source.contains("Icons.Outlined.Explore"))
        assertTrue(source.contains("onAction(entry)"))
    }
    @Test fun onlyHonestLocalizedHomeFiltersAndAccessibleTargets() {
        val source = read("TidalHome.kt")
        assertTrue(source.contains("s.tidalForYou"))
        assertTrue(source.contains("s.collectionsTitle"))
        assertFalse(source.contains("Text(\"Uploads"))
        assertFalse(source.contains("Text(\"Staff Picks"))
        val chrome = read("TidalDestinationChrome.kt")
        listOf("min = 48.dp", "Role.Tab", "selected = selected", "heading()", "TextOverflow.Ellipsis").forEach {
            assertTrue(it, chrome.contains(it))
        }
    }
    @Test fun libraryLazyRowChipsNeverNestHorizontalScrolling() {
        val source = read("library/LibraryOverviewComponents.kt")
            .substringAfter("internal fun LibraryCategoryChip").substringBefore("internal fun LibraryToolbar")
        assertTrue(source.contains("TidalFilterPill(label, selected, onClick)"))
        assertFalse(source.contains("TidalFilterPills("))
        val pill = read("TidalDestinationChrome.kt").substringAfter("internal fun TidalFilterPill(")
            .substringBefore("internal fun TidalDestinationRow")
        assertFalse(pill.contains("horizontalScroll"))
    }
    @Test fun detailHeroesAndMixToolsDoNotFallThroughToPrism() {
        val media = read("media/ImmersiveMediaHero.kt")
        assertTrue(media.contains("TidalMediaHero(title, subtitle, metadata"))
        assertTrue(media.contains("TidalMediaActions(primary, shuffleLabel"))
        val hero = read("media/TidalMediaHero.kt")
        listOf("RoundedCornerShape(2.dp)", "actions()", "artwork()", "primary.onClick", "onShuffle",
            "onDownload", "secondary()", "primary.contentDescription").forEach { assertTrue(it, hero.contains(it)) }
        assertFalse(hero.contains("PrismAccent"))
        assertFalse(hero.contains("Brush."))
        assertTrue(read("SkinMixPanel.kt").contains("TidalMixTools(familiarity, loading"))
        assertTrue(read("library/LibraryOverviewComponents.kt").contains("TidalPageHeader(style.title, onBack = onClose)"))
        assertTrue(read("library/LibraryOverviewComponents.kt").contains("LocalDensity.current.fontScale > 1.3f"))
        assertTrue(read("library/LibraryRows.kt").contains("LibraryCardShape get()"))
        assertTrue(read("components/DerbisExpressive.kt").contains("TidalDesign.surface"))
        val genres = read("ExploreDestinationScreens.kt")
        assertTrue(genres.contains("if (DerbisIsTidal) return CircleShape"))
        assertTrue(genres.contains("if (DerbisIsTidal) return RoundedCornerShape(2.dp)"))
    }
    private fun read(name: String): String = generateSequence(File(System.getProperty("user.dir"))) { it.parentFile }
        .map { File(it, "app/src/main/java/com/yasuda/derbis/ui/$name") }.first(File::isFile).readText()
}
