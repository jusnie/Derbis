package com.yasuda.derbis.ui.player

import com.yasuda.derbis.domain.PlayerVisualMode
import com.yasuda.derbis.ui.DerbisPlayerPane
import java.nio.file.Files
import java.nio.file.Path
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedMusicPlayerPolicyTest {
    @Test
    fun `shared music skins ignore stale deck preferences without changing the saved mode`() {
        PlayerVisualMode.entries.forEach { saved ->
            assertEquals(
                PlayerVisualMode.AppleMusic13,
                resolvePlayerVisualMode(saved, pixel = false, sharedMusicSkin = true, prism = true, tidal = false)
            )
        }
    }

    @Test
    fun `other skins retain their player selection policy`() {
        PlayerVisualMode.entries.forEach { saved ->
            assertEquals(PlayerVisualMode.Flow, resolvePlayerVisualMode(saved, true, false, false, false))
            assertEquals(PlayerVisualMode.Artwork, resolvePlayerVisualMode(saved, false, false, true, false))
            assertEquals(PlayerVisualMode.TidalMusic, resolvePlayerVisualMode(saved, false, false, true, true))
            assertEquals(saved, resolvePlayerVisualMode(saved, false, false, false, false))
        }
    }

    @Test
    fun `shared player supports video and landscape while keeping radio and empty fallbacks`() {
        DerbisPlayerPane.entries.forEach { pane ->
            listOf(false, true).forEach { video ->
                assertEquals(
                    PlayerDeckLayout.AppleMusic13,
                    resolvePlayerDeckLayout(PlayerVisualMode.AppleMusic13, video, false, pane, true)
                )
                assertEquals(
                    PlayerDeckLayout.Derbis,
                    resolvePlayerDeckLayout(PlayerVisualMode.AppleMusic13, video, true, pane, true)
                )
                assertEquals(
                    PlayerDeckLayout.Derbis,
                    resolvePlayerDeckLayout(PlayerVisualMode.AppleMusic13, video, false, pane, false)
                )
            }
        }
    }

    @Test
    fun `shared artwork follows square cover and early dissolve target`() {
        val source = sequenceOf(
            Path.of("app/src/main/java/com/yasuda/derbis/ui/player/MeltPlayer.kt"),
            Path.of("src/main/java/com/yasuda/derbis/ui/player/MeltPlayer.kt")
        ).first(Files::exists).let(Files::readString)
        assertTrue(source.contains(".aspectRatio(1f)"))
        assertTrue(source.contains("0.58f to Color.Black"))
        assertTrue(source.contains("0.82f to Color.Black.copy(alpha = 0.55f)"))
    }

    @Test
    fun `shared player preserves artwork hues and uses its own frosted header material`() {
        val root = sequenceOf(
            Path.of("app/src/main/java/com/yasuda/derbis/ui"),
            Path.of("src/main/java/com/yasuda/derbis/ui")
        ).first(Files::exists)
        val palette = Files.readString(root.resolve("artwork/MeltBackdropPalette.kt"))
        val player = Files.readString(root.resolve("player/MeltPlayer.kt"))
        assertFalse(palette.contains(".desaturated()"))
        assertTrue(player.contains(".derbisPlayerFrostCircle()"))
        assertTrue(player.contains("val scale = size.minDimension / 24f"))
    }

    @Test
    fun `both skin entry points use the same scoped player policy`() {
        val source = sequenceOf(
            Path.of("app/src/main/java/com/yasuda/derbis/ui/player/DerbisNowPlaying.kt"),
            Path.of("src/main/java/com/yasuda/derbis/ui/player/DerbisNowPlaying.kt")
        ).first(Files::exists).let(Files::readString)
        assertTrue(source.contains("val sharedMusicSkin = DerbisIsLiquidGlass || DerbisIsAppleMusic"))
        assertTrue(source.contains("val selectedVisualMode = resolvePlayerVisualMode("))
        assertTrue(source.contains("AppleMusicPlayerStyleScope(appleMusic13)"))
        assertTrue(source.contains("selectedVisualMode, appleMusic13"))
        assertTrue(source.contains("DerbisSkinManagesLayout && !pixel && !appleMusicDeck"))
        assertTrue(source.contains("enabled = appleMusicDeck && LocalDerbisGlassTier.current != GlassLensTier.Efficient"))
    }
}
