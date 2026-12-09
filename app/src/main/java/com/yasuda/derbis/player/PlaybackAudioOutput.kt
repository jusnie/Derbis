package com.yasuda.derbis.player

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.AudioOutputProvider
import androidx.media3.exoplayer.audio.AudioTrackAudioOutputProvider
import androidx.media3.exoplayer.audio.DefaultAudioTrackBufferSizeProvider

/**
 * Decoded output reserve, independent of the user's compressed/network buffer settings.
 *
 * Media3 1.11's default PCM reserve is 500ms. Opening another activity can keep the playback
 * thread from feeding the sink longer than that (623ms in the native app-switch audit), even
 * with seconds of media already loaded. Keep a bounded one-second reserve for music playback.
 * Offload and encoded passthrough retain Media3's defaults. This changes neither PCM samples
 * nor the audio processors, audio focus, preferred route or low-latency native output choice.
 */
@UnstableApi
internal object PlaybackAudioOutput {
    const val PCM_RESERVE_US = 1_000_000

    fun bufferSizeProvider(): DefaultAudioTrackBufferSizeProvider =
        DefaultAudioTrackBufferSizeProvider.Builder()
            .setTargetPcmBufferDurationUs(PCM_RESERVE_US)
            .build()

    fun provider(context: Context): AudioOutputProvider =
        AudioTrackAudioOutputProvider.Builder(context)
            .setAudioTrackBufferSizeProvider(bufferSizeProvider())
            .build()
}
