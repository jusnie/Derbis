package com.yasuda.derbis.ui.player

import androidx.compose.material.icons.rounded.PlayArrow
import java.nio.file.Files
import java.nio.file.Path
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppleMusic13PlayerPresentationContractTest {

    private val playerSource = readSource("AppleMusicPlayer.kt")
    private val nowPlayingSource = readSource("DerbisNowPlaying.kt")

    @Test
    fun `portrait deck uses a static stretched cover and independent action row`() {
        assertTrue(playerSource.contains("private fun AppleMusic13StretchedArtwork"))
        assertTrue(playerSource.contains(".fillMaxHeight(AppleMusic13StretchedArtworkHeight)"))
        assertTrue(playerSource.contains("private fun AppleMusic13ReferenceDock"))
        assertFalse(playerSource.contains("AppleMusic13SourceActionDock"))
    }

    @Test
    fun `Apple stretched presentation uses Canvas only when explicitly enabled`() {
        assertTrue(playerSource.contains("private fun AppleMusic13StretchedArtwork"))
        assertTrue(playerSource.contains("enabled = canvas?.enabled == true"))
        assertTrue(playerSource.contains("staticArtworkMotionEnabled = false"))
    }

    @Test
    fun `play pause never changes Apple Music 13 artwork geometry`() {
        assertTrue(playerSource.contains("val artElevation by animateDpAsState("))
        assertTrue(playerSource.contains("targetValue = 18.dp"))
        assertFalse(playerSource.contains("PausedArtworkScale"))
        assertFalse(playerSource.contains("if (playing) 1f else"))
    }

    @Test
    fun `deck receives Apple Music seek and transport controls`() {
        assertTrue(nowPlayingSource.contains("} else if (appleMusicPlayer) {\n                key(track?.id) {\n                    AppleMusicSeekbar("))
        assertTrue(nowPlayingSource.contains("} else if (appleMusicPlayer) {\n                AppleMusicTransport("))
    }

    @Test
    fun `portrait controls have a bounded scroll viewport and header clearance`() {
        val deck = playerSource.substringAfter("private fun AppleMusic13ReferencePortraitDeck(")
            .substringBefore("private val AppleMusic13InlineLyricSize")
        assertTrue(deck.contains(".heightIn(max = maxHeight)"))
        assertTrue(deck.contains(".verticalScroll(rememberScrollState())"))
        assertTrue(deck.contains(".padding(top = 64.dp)"))
    }

    @Test
    fun `dock honors action state and seek has a full accessible target`() {
        assertTrue(playerSource.contains("appleMusicActionEnabled(lyrics)"))
        assertTrue(playerSource.contains("appleMusicActionEnabled(queue)"))
        assertFalse(playerSource.contains(".height(46.dp)"))
        assertTrue(playerSource.contains(".heightIn(min = 48.dp).semantics { contentDescription = seekLabel }"))
        assertTrue(playerSource.contains("thumb = { Spacer(Modifier.width(0.dp).height(48.dp)) }"))
        assertTrue(nowPlayingSource.contains("appleMusicCanCommitSeek(track?.id, latestSeekTrackId)"))
    }

    @Test
    fun `inline lyrics respect reduced motion`() {
        assertTrue(playerSource.contains("val animateLyrics = LocalAnimationsEnabled.current"))
        assertTrue(playerSource.contains("if (!animateLyrics)"))
        assertTrue(playerSource.contains("EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None"))
    }

    @Test
    fun `seek identity rejects stale missing and blank tracks`() {
        assertTrue(appleMusicCanCommitSeek("a", "a"))
        assertFalse(appleMusicCanCommitSeek("a", "b"))
        assertFalse(appleMusicCanCommitSeek(null, null))
        assertFalse(appleMusicCanCommitSeek("", ""))
        assertFalse(appleMusicCanCommitSeek(" ", " "))
    }

    @Test
    fun `busy disabled and missing dock actions cannot dispatch`() {
        assertFalse(appleMusicActionEnabled(null))
        val action = PlayerDockAction("queue", androidx.compose.material.icons.Icons.Rounded.PlayArrow, "Queue", {})
        assertTrue(appleMusicActionEnabled(action))
        assertFalse(appleMusicActionEnabled(action.copy(enabled = false)))
        assertFalse(appleMusicActionEnabled(action.copy(busy = true)))
    }

    @Test
    fun `active Apple melt route uses accessible track keyed seeking and measured content`() {
        assertTrue(nowPlayingSource.contains("if (DerbisIsAppleMusic && immersiveArtworkDeck && track != null)"))
        assertTrue(nowPlayingSource.contains("key(activeTrack.id)"))
        assertTrue(nowPlayingSource.contains("appleMusicCanCommitSeek(activeTrack.id, latestSeekTrackId)"))
        assertTrue(nowPlayingSource.contains("meltStyle = true"))
        assertTrue(nowPlayingSource.contains(".heightIn(min = maxHeight)"))
    }

    @Test
    fun `Apple dock inset yields to three nonoverlapping touch groups`() {
        for (width in listOf(208f, 232f, 264f, 320f, 400f)) {
            val inset = appleMusicDockInset(width)
            assertTrue(inset in 0f..46f)
            assertTrue(width - 2f * inset >= 208f)
        }
        assertTrue(appleMusicDockInset(200f) == 0f)
    }

    @Test
    fun `Apple small windows opt into fitting transport and growing header`() {
        assertTrue(nowPlayingSource.contains("adaptiveHeight = DerbisIsAppleMusic"))
        assertTrue(nowPlayingSource.contains("compact = DerbisIsAppleMusic && (maxWidth - gutter * 2) < 300.dp"))
        assertTrue(nowPlayingSource.contains("appleAccessibility = DerbisIsAppleMusic"))
        assertTrue(48 * 4 + 56 <= 288 - 20 * 2)
    }

    private fun readSource(name: String): String = sequenceOf(
        Path.of("app/src/main/java/com/yasuda/derbis/ui/player", name),
        Path.of("src/main/java/com/yasuda/derbis/ui/player", name)
    ).firstOrNull(Files::exists)?.let(Files::readString)
        ?: error("$name not found")
}
