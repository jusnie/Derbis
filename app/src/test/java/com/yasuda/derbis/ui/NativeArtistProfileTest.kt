package com.yasuda.derbis.ui

import com.yasuda.derbis.domain.ArtistProfile
import com.yasuda.derbis.domain.ArtistRelease
import com.yasuda.derbis.domain.ReleaseType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Data contracts retained by the native carousel and Artistpedia timeline. */
class NativeArtistProfileTest {
    private fun release(id: String, year: String, type: ReleaseType = ReleaseType.Album) = ArtistRelease(
        browseId = id, title = id, subtitle = "", thumbnailUrl = "", year = year, releaseType = type
    )

    private fun profile(
        albums: List<ArtistRelease> = emptyList(),
        singles: List<ArtistRelease> = emptyList()
    ) = ArtistProfile(
        browseId = "artist", name = "Artist", subscribers = "", monthlyListeners = "",
        thumbnailUrl = "", bannerUrl = "", topSongs = emptyList(), albums = albums,
        singles = singles, accentStart = 0, accentEnd = 0
    )

    @Test
    fun `empty catalog does not introduce demo releases`() {
        assertTrue(buildLiquidGlassReleases(profile(), "Album", "Single").isEmpty())
    }

    @Test
    fun `carousel sorts known years and keeps an unknown release undated`() {
        val entries = buildLiquidGlassReleases(
            profile(albums = listOf(release("new", "2024"), release("unknown", ""), release("old", "2010"))),
            "Album", "Single"
        )
        assertEquals(listOf("old", "new", "unknown"), entries.map { it.release.browseId })
        assertNull(artistReleaseYear(entries.last().release))
    }

    @Test
    fun `duplicate browse identities do not create duplicate carousel pages`() {
        val album = release("same", "2020")
        val entries = buildLiquidGlassReleases(profile(albums = listOf(album, album)), "Album", "Single")
        assertEquals(1, entries.size)
        assertEquals("same", entries.single().release.browseId)
    }

    @Test
    fun `single-only artist remains navigable and retains release type`() {
        val entries = buildLiquidGlassReleases(
            profile(singles = listOf(release("single", "2023", ReleaseType.Single))), "Album", "Single"
        )
        assertEquals("Single", entries.single().typeLabel)
        assertEquals("single", entries.single().release.browseId)
    }
}
