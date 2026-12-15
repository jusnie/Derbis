package com.yasuda.derbis.ui.player

import java.nio.file.Files
import java.nio.file.Path
import org.junit.Assert.*
import org.junit.Test

class AppleSkinReferencePlayerTest {
    private fun source(name: String) = sequenceOf(
        Path.of("app/src/main/java/com/yasuda/derbis/ui/player", name),
        Path.of("src/main/java/com/yasuda/derbis/ui/player", name)
    ).first(Files::exists).let(Files::readString)

    @Test fun `reference timeline formats elapsed and remaining without negative times`() {
        assertEquals("0:00", appleSkinPlayerTime(-500))
        assertEquals("0:22", appleSkinPlayerTime(22_000))
        assertEquals("3:30", appleSkinPlayerTime(210_000))
        assertEquals("60:00", appleSkinPlayerTime(3_600_000))
    }

    @Test fun `reference seek fraction clamps invalid and out of bounds input`() {
        assertEquals(0f, appleSkinSeekFraction(-10f, 100f), 0f)
        assertEquals(0.25f, appleSkinSeekFraction(25f, 100f), 0f)
        assertEquals(1f, appleSkinSeekFraction(200f, 100f), 0f)
        assertEquals(0f, appleSkinSeekFraction(10f, 0f), 0f)
        assertEquals(0f, appleSkinSeekFraction(Float.NaN, 100f), 0f)
        assertEquals(0f, appleSkinSeekFraction(10f, Float.POSITIVE_INFINITY), 0f)
    }

    @Test fun `skin player owns reference geometry and controls rather than invoking Apple Music 13`() {
        val player = source("AppleSkinReferencePlayer.kt")
        for (token in listOf("350.dp", "RoundedCornerShape(10.dp)", "height(60.dp)", "size(70.dp)", "fontSize = 18.sp")) assertTrue(token, player.contains(token))
        assertFalse(player.contains("AppleMusicPlayerScene("))
        assertFalse(player.contains("AppleMusic13Reference"))
        assertFalse(player.contains("MeltTransport"))
        assertFalse(player.contains("AppleMusicSeekbar("))
    }

    @Test fun `skin-only scene is routed before generic players without replacing the 13 deck`() {
        val host = source("DerbisNowPlaying.kt")
        val skin = host.indexOf("if (DerbisIsAppleMusic && track != null) {\n            AppleSkinReferencePlayer(")
        assertTrue(skin > 0)
        assertTrue(skin < host.indexOf("SpotifyClassicPlayerScene(", skin))
        assertTrue(host.contains("val sharedMusicSkin = DerbisIsLiquidGlass || DerbisIsAppleMusic"))
        assertTrue(source("PlayerDeck.kt").contains("PlayerVisualMode.AppleMusic13 -> PlayerDeckLayout.AppleMusic13"))
        assertTrue(source("AppleMusicPlayer.kt").contains("private fun AppleMusic13ReferencePortraitDeck("))
    }

    @Test fun `hidden dock actions remain available through More only for the Apple skin`() {
        val host = source("DerbisNowPlaying.kt").substringAfter("if (showActions && track != null)")
        assertTrue(host.contains(") + if (DerbisIsAppleMusic) {"))
        assertTrue(host.contains("dockActionsFor(track).map"))
        assertTrue(host.contains("apple-skin-shuffle"))
        assertTrue(host.contains("apple-skin-repeat"))
        assertTrue(host.contains("else if (DerbisIsSpotify || DerbisIsTidal)"))
    }

    @Test fun `seek has no dot while retaining gesture keyboard and accessibility support`() {
        val seek = source("AppleSkinReferencePlayer.kt").substringAfter("internal fun AppleSkinReferenceSeekbar(")
        assertFalse(seek.contains("drawCircle"))
        assertTrue(seek.contains("5.dp.toPx()"))
        assertTrue(seek.contains("detectHorizontalDragGestures"))
        assertTrue(seek.contains("detectTapGestures"))
        assertTrue(seek.contains("ProgressBarRangeInfo"))
        assertTrue(seek.contains("setProgress"))
        assertTrue(seek.contains("Key.DirectionLeft"))
        assertTrue(seek.contains("remember(trackId)"))
        assertTrue(seek.contains("onDragCancel = { drag = null }"))
    }

    @Test fun `short and wide screens do not clip the new player controls`() {
        val player = source("AppleSkinReferencePlayer.kt")
        assertTrue(player.contains("val landscape = maxWidth > maxHeight"))
        assertTrue(player.contains("verticalScroll(rememberScrollState())"))
        assertTrue(player.contains("navigationBarsPadding()"))
        assertTrue(player.contains("onCollapse()"))
        assertTrue(player.contains("if (video != null) video("))
        assertFalse(player.contains("animate"))
    }
}
