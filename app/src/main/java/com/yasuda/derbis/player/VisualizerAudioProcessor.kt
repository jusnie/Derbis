package com.yasuda.derbis.player

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class VisualizerAudioProcessor(
    private val nowNanos: () -> Long = System::nanoTime
) : AudioProcessor {

    companion object {
        private val _waveformState = MutableStateFlow(FloatArray(0))
        val waveformState: StateFlow<FloatArray> = _waveformState.asStateFlow()
        private const val BARS_COUNT = 60
        private const val WAVEFORM_INTERVAL_NS = 33_333_333L // At most 30 UI updates/second.

        fun clearWaveform() {
            _waveformState.value = FloatArray(0)
        }
    }

    private var isActive = false
    private var inputAudioFormat = AudioFormat.NOT_SET
    private var outputAudioFormat = AudioFormat.NOT_SET
    private var buffer: ByteBuffer = AudioProcessor.EMPTY_BUFFER
    private var outputBuffer: ByteBuffer = AudioProcessor.EMPTY_BUFFER
    private var inputEnded = false
    private var lastWaveformAtNs: Long? = null

    override fun configure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT && inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        this.inputAudioFormat = inputAudioFormat
        outputAudioFormat = inputAudioFormat
        isActive = true
        return outputAudioFormat
    }

    override fun isActive(): Boolean = isActive

    override fun queueInput(inputBuffer: ByteBuffer) {
        val position = inputBuffer.position()
        val limit = inputBuffer.limit()
        val size = limit - position

        if (size <= 0) {
            outputBuffer = AudioProcessor.EMPTY_BUFFER
            return
        }

        // Avoid allocating/publishing a UI waveform for every decoder buffer on the audio
        // thread. Keep publishing without collectors: WaveSeek also polls waveformState.value.
        val now = nowNanos()
        val previous = lastWaveformAtNs
        if (previous == null || now - previous >= WAVEFORM_INTERVAL_NS) {
            extractWaveform(inputBuffer.asReadOnlyBuffer())
            lastWaveformAtNs = now
        }

        val output = replaceOutputBuffer(size)
        output.put(inputBuffer)
        output.flip()
        inputBuffer.position(limit)
    }

    private fun replaceOutputBuffer(size: Int): ByteBuffer {
        if (buffer.capacity() < size) {
            buffer = ByteBuffer.allocateDirect(size)
        } else {
            buffer.clear()
        }
        buffer.order(ByteOrder.LITTLE_ENDIAN)
        outputBuffer = buffer
        return buffer
    }

    private fun extractWaveform(buffer: ByteBuffer) {
        buffer.order(ByteOrder.LITTLE_ENDIAN)

        val bytesPerSample = if (inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT) 4 else 2
        val sampleCount = buffer.remaining() / bytesPerSample
        if (sampleCount <= 0) return

        val decimationFactor = maxOf(1, sampleCount / BARS_COUNT)
        val wave = FloatArray(BARS_COUNT)

        var waveIndex = 0
        var sampleIndex = 0

        while (sampleIndex < sampleCount && waveIndex < BARS_COUNT) {
            var sum = 0f
            var count = 0

            repeat(decimationFactor) {
                if (buffer.remaining() >= bytesPerSample) {
                    val sample = if (inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT) {
                        buffer.float
                    } else {
                        buffer.short.toFloat() / Short.MAX_VALUE.toFloat()
                    }
                    sum += abs(sample)
                    count++
                }
            }

            if (count > 0) {
                wave[waveIndex] = sum / count
            }

            waveIndex++
            sampleIndex += decimationFactor
        }

        _waveformState.value = wave
    }

    override fun queueEndOfStream() {
        inputEnded = true
    }

    override fun getOutput(): ByteBuffer {
        val output = outputBuffer
        outputBuffer = AudioProcessor.EMPTY_BUFFER
        return output
    }

    override fun isEnded(): Boolean = inputEnded && !outputBuffer.hasRemaining()

    override fun flush(streamMetadata: AudioProcessor.StreamMetadata) {
        clearBufferedState()
    }

    override fun reset() {
        clearBufferedState()
        isActive = false
        inputAudioFormat = AudioFormat.NOT_SET
        outputAudioFormat = AudioFormat.NOT_SET
        buffer = AudioProcessor.EMPTY_BUFFER
        _waveformState.value = FloatArray(0)
    }

    private fun clearBufferedState() {
        lastWaveformAtNs = null
        outputBuffer = AudioProcessor.EMPTY_BUFFER
        inputEnded = false
    }
}
