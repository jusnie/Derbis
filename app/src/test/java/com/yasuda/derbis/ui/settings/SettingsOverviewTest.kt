package com.yasuda.derbis.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsOverviewTest {
    @Test
    fun `six overview sections preserve all fourteen destinations exactly once`() {
        val originalIds = setOf(
            "skins", "design", "home", "player", "audio", "lyrics", "jam", "downloads",
            "backup", "youtube_music", "integrations", "system", "network", "app"
        )
        val destinations = SettingsOverview.entries.flatMap { it.categoryIds }
        assertEquals(6, SettingsOverview.entries.size)
        assertEquals(originalIds, destinations.toSet())
        assertEquals(originalIds.size, destinations.size)
        assertTrue(SettingsOverview.entries.all { it.categoryIds.isNotEmpty() })
    }

    @Test
    fun `presentation routes are unique and cannot shadow original search categories`() {
        val routes = SettingsOverview.entries.map { it.route }
        val destinations = SettingsOverview.entries.flatMap { it.categoryIds }
        assertEquals(routes.size, routes.toSet().size)
        assertTrue(routes.none { it in destinations })
        SettingsOverview.entries.forEach { assertEquals(it, SettingsOverview.forRoute(it.route)) }
        destinations.forEach { assertNull(SettingsOverview.forRoute(it)) }
        assertNull(SettingsOverview.forRoute(null))
        assertNull(SettingsOverview.forRoute("unknown"))
    }

    @Test
    fun `downloads and backup skip redundant one-row parent pages`() {
        assertEquals("downloads", SettingsOverview.Downloads.destination)
        assertEquals("backup", SettingsOverview.Backup.destination)
        SettingsOverview.entries.filter { it.categoryIds.size > 1 }.forEach {
            assertEquals(it.route, it.destination)
        }
    }

    @Test
    fun `connections own jam while app keeps language preferences and network tools`() {
        assertTrue("jam" in SettingsOverview.Connections.categoryIds)
        assertFalse("jam" in SettingsOverview.Playback.categoryIds)
        assertEquals(listOf("system", "network", "app"), SettingsOverview.App.categoryIds)
    }
}
