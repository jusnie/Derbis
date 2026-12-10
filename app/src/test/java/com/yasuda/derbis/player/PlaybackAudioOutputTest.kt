@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
package com.yasuda.derbis.player

import androidx.media3.common.C
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.DefaultAudioTrackBufferSizeProvider
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackAudioOutputTest {
    private fun bytes(
        provider: DefaultAudioTrackBufferSizeProvider,
        rate: Int = 48_000,
        channels: Int = 2,
        encoding: Int = C.ENCODING_PCM_16BIT,
        mode: Int = DefaultAudioSink.OUTPUT_MODE_PCM,
        minimum: Int = 4_096,
        speed: Double = 1.0
    ): Int = provider.getBufferSizeInBytes(minimum, encoding, mode, channels * 2, rate, 128_000, speed)

    @Test fun pcmReserveCoversObservedAppSwitchFeedGap() {
        val reserve = bytes(PlaybackAudioOutput.bufferSizeProvider())
        assertEquals(192_000, reserve) // 1s, stereo, 48kHz, PCM16.
        assertTrue(reserve.toLong() * 1_000 / (48_000 * 4) > 623)
    }

    @Test fun monoAndOtherSampleRatesUseTimeNotFixedBytes() {
        val provider = PlaybackAudioOutput.bufferSizeProvider()
        assertEquals(96_000, bytes(provider, channels = 1))
        assertEquals(176_400, bytes(provider, rate = 44_100))
        assertEquals(384_000, bytes(provider, rate = 96_000))
    }

    @Test fun platformMinimumIsNeverReduced() {
        assertEquals(256_000, bytes(PlaybackAudioOutput.bufferSizeProvider(), minimum = 256_000))
    }

    @Test fun speedAllowanceAndFrameAlignmentArePreserved() {
        assertEquals(384_000, bytes(PlaybackAudioOutput.bufferSizeProvider(), speed = 2.0))
        val minimum = 256_001
        val reserve = bytes(PlaybackAudioOutput.bufferSizeProvider(), minimum = minimum)
        assertTrue(reserve >= minimum)
        assertEquals(0, reserve % 4)
    }

    @Test fun offloadAndEncodedPassthroughAreUnchanged() {
        val original = DefaultAudioTrackBufferSizeProvider.Builder().build()
        val configured = PlaybackAudioOutput.bufferSizeProvider()
        for (mode in listOf(DefaultAudioSink.OUTPUT_MODE_OFFLOAD, DefaultAudioSink.OUTPUT_MODE_PASSTHROUGH)) {
            assertEquals(bytes(original, encoding = C.ENCODING_AC3, mode = mode),
                bytes(configured, encoding = C.ENCODING_AC3, mode = mode))
        }
    }

    @Test fun bothDecksAndOutputRebuildsUseTheSameConfiguredProvider() {
        val root = generateSequence(File(System.getProperty("user.dir"))) { it.parentFile }
            .first { File(it, "app/src/main").isDirectory }
        val service = File(root, "app/src/main/java/com/yasuda/derbis/player/PlaybackService.kt").readText()
        assertEquals(2, Regex("\\.withDerbisAudioOutput\\(context\\)").findAll(service).count())
        assertEquals(2, Regex("val provider = derbisAudioOutputProvider\\(this\\)").findAll(service).count())
        assertTrue(service.contains("PlaybackAudioOutput.provider(context)"))
        val upstream = File(root, "app/src/upstream/java/com/yasuda/derbis/player/NativeAudioIntegration.kt").readText()
        assertTrue(upstream.contains("OboeAudioOutputProvider(audioTrackOutput, aaudioOutputRequested)"))
        val fdroid = File(root, "app/src/fdroid/java/com/yasuda/derbis/player/NativeAudioIntegration.kt").readText()
        assertTrue(fdroid.contains("): AudioOutputProvider = audioTrackOutput"))
    }
}
