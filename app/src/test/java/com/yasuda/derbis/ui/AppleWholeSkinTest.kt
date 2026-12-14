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
        assertTrue(body.contains("modifier.heightIn(min = 48.dp)"))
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
        assertTrue(body.contains(".height(IntrinsicSize.Min).heightIn(min = AppleMusicDesign.navHeight)"))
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
}
