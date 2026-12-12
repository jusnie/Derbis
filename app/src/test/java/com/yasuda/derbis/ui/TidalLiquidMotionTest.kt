package com.yasuda.derbis.ui

import java.io.File
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class TidalLiquidMotionTest {
    @Test fun waveRestsAtBothEndsAndOutsideTheGesture() {
        for (band in 0..32) for (phase in listOf(-1f, 0f, 1f, 2f)) {
            assertEquals(0f, tidalLiquidDisplacement(band / 32f, phase), 0f)
        }
    }
    @Test fun waveIsFiniteBoundedAndMovesDifferentGlyphParts() {
        for (frame in 0..60) for (band in 0..32) {
            val amount = tidalLiquidDisplacement(band / 32f, frame / 60f)
            assertTrue(amount.isFinite())
            assertTrue(abs(amount) <= 1.00001f)
        }
        assertTrue(abs(tidalLiquidDisplacement(0.25f, 0.4f) - tidalLiquidDisplacement(0.75f, 0.4f)) > 0.3f)
        assertTrue(abs(tidalLiquidDisplacement(0f, 0.2f) - tidalLiquidDisplacement(0f, 0.5f)) > 0.3f)
    }
    @Test fun waveSettlesContinuouslyNotWithAPopOrFade() {
        for (band in 0..32) {
            assertTrue(abs(tidalLiquidDisplacement(band / 32f, 0.0001f)) < 0.001f)
            assertTrue(abs(tidalLiquidDisplacement(band / 32f, 0.9999f)) < 0.001f)
        }
        val source = read("TidalLiquidMotion.kt")
        listOf("scale(", "alpha =", "infiniteRepeatable", "delay(").forEach { assertFalse(it, source.contains(it)) }
        assertTrue(source.contains("clipRect("))
        assertTrue(source.contains("translate(left = tidalLiquidDisplacement"))
    }
    @Test fun motionIsGatedAndSemanticCallbacksAreNotDelayed() {
        val source = read("TidalLiquidMotion.kt")
        assertTrue(source.contains("LocalAnimationsEnabled.current && animationsEnabled && enabled"))
        assertTrue(source.contains("if (allowed) phase.value else 1f"))
        assertTrue(source.contains("is PressInteraction.Cancel"))
        assertTrue(source.contains("if (!pressHandled) start()"))
        assertTrue(source.contains("job?.cancel()"))
        val chrome = read("TidalBottomChrome.kt")
        assertTrue(chrome.contains("onClick = { touch.click(); onAction(entry) }"))
        assertTrue(chrome.contains("playTouch.click()\n                playbackActions.toggle()"))
        assertTrue(chrome.contains("nextTouch.click()\n            playbackActions.next()"))
        assertTrue(chrome.contains("else snap()"))
        assertTrue(chrome.contains("key(entry.key)"))
        assertFalse(chrome.contains("IconButton("))
    }
    private fun read(name: String): String = generateSequence(File(System.getProperty("user.dir"))) { it.parentFile }
        .map { File(it, "app/src/main/java/com/yasuda/derbis/ui/$name") }.first(File::isFile).readText()
}
