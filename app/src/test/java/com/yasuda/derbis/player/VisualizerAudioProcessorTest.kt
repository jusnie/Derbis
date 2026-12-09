package com.yasuda.derbis.player

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class VisualizerAudioProcessorTest {
    private fun input(value: Short = 5_000): ByteBuffer = ByteBuffer.allocateDirect(240)
        .order(ByteOrder.LITTLE_ENDIAN).apply { repeat(120) { putShort(value) }; flip() }

    private fun processor(clock: () -> Long): VisualizerAudioProcessor = VisualizerAudioProcessor(clock).apply {
        configure(AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT))
    }

    private fun bytes(buffer: ByteBuffer): ByteArray = ByteArray(buffer.remaining()).also { buffer.get(it) }

    @Test
    fun waveformStillPublishesWithoutCollectorsForWaveSeekPolling() {
        VisualizerAudioProcessor.clearWaveform()
        val processor = processor { 0L }
        processor.queueInput(input())
        assertEquals(60, VisualizerAudioProcessor.waveformState.value.size)
        assertTrue(VisualizerAudioProcessor.waveformState.value.any { it > 0f })
        processor.reset()
    }

    @Test
    fun frequentDecoderBuffersDoNotFloodTheUiWithWaveforms() {
        var now = 0L
        val processor = processor { now }
        processor.queueInput(input())
        processor.output
        val first = VisualizerAudioProcessor.waveformState.value
        repeat(30) {
            now += 1_000_000L
            processor.queueInput(input(10_000))
            processor.output
            assertSame(first, VisualizerAudioProcessor.waveformState.value)
        }
        now = 33_333_333L
        processor.queueInput(input(10_000))
        assertNotSame(first, VisualizerAudioProcessor.waveformState.value)
        processor.reset()
    }

    @Test
    fun everyPcm16BufferPassesThroughBitForBitEvenWhenWaveformIsThrottled() {
        val processor = processor { 0L }
        repeat(10) { index ->
            val input = input((index * 1_000).toShort())
            val expected = bytes(input.asReadOnlyBuffer())
            processor.queueInput(input)
            assertFalse(input.hasRemaining())
            assertArrayEquals(expected, bytes(processor.output))
        }
        processor.reset()
    }

    @Test
    fun floatPcmPassesThroughUnchanged() {
        val processor = VisualizerAudioProcessor { 0L }
        processor.configure(AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_FLOAT))
        val input = ByteBuffer.allocateDirect(480).order(ByteOrder.LITTLE_ENDIAN).apply {
            repeat(120) { putFloat(if (it % 2 == 0) 0.25f else -0.5f) }
            flip()
        }
        val expected = bytes(input.asReadOnlyBuffer())
        processor.queueInput(input)
        assertArrayEquals(expected, bytes(processor.output))
        processor.reset()
    }

    @Test
    fun flushAllowsImmediateWaveformUpdateForTheNextStreamAndDrainsOutput() {
        val processor = processor { 0L }
        processor.queueInput(input())
        val first = VisualizerAudioProcessor.waveformState.value
        processor.queueEndOfStream()
        assertFalse(processor.isEnded)
        processor.output
        assertTrue(processor.isEnded)
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)
        assertFalse(processor.isEnded)
        processor.queueInput(input(12_000))
        assertNotSame(first, VisualizerAudioProcessor.waveformState.value)
        processor.reset()
        assertEquals(0, VisualizerAudioProcessor.waveformState.value.size)
    }
}
