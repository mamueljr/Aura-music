package com.esiscom.music.player

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sqrt

class LevelsProcessor : BaseAudioProcessor() {

    private var lowAlpha = 0f
    private var midAlpha = 0f
    private var lowState = 0f
    private var midState = 0f
    private var bassSum = 0.0
    private var midSum = 0.0
    private var trebleSum = 0.0
    private var frames = 0
    private var bass = 0f
    private var mid = 0f
    private var treble = 0f

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val supported = inputAudioFormat.encoding == C.ENCODING_PCM_16BIT ||
            inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        if (!supported) return AudioProcessor.AudioFormat.NOT_SET
        val sampleRate = inputAudioFormat.sampleRate.toFloat()
        lowAlpha = 1f - exp(-2f * PI.toFloat() * 250f / sampleRate)
        midAlpha = 1f - exp(-2f * PI.toFloat() * 2500f / sampleRate)
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return
        // Snapshot the readable region before touching anything: Media3 may hand
        // back EMPTY_BUFFER or a recycled buffer.
        val source = inputBuffer.duplicate()
        val size = source.remaining()
        if (AudioAnalysis.hasObservers) {
            try {
                analyze(source.asReadOnlyBuffer())
            } catch (e: Exception) {
                // Visuals must never be able to break playback.
                resetState()
            }
        }
        val output = replaceOutputBuffer(size)
        output.put(source)
        output.flip()
        inputBuffer.position(inputBuffer.limit())
    }

    override fun onFlush() {
        resetState()
    }

    override fun onReset() {
        resetState()
        bass = 0f
        mid = 0f
        treble = 0f
    }

    private fun resetState() {
        lowState = 0f
        midState = 0f
        bassSum = 0.0
        midSum = 0.0
        trebleSum = 0.0
        frames = 0
    }

    private fun analyze(buffer: ByteBuffer) {
        val channels = inputAudioFormat.channelCount
        val is16Bit = inputAudioFormat.encoding == C.ENCODING_PCM_16BIT
        val frameBytes = (if (is16Bit) 2 else 4) * channels
        val data = buffer.order(ByteOrder.LITTLE_ENDIAN)

        while (data.remaining() >= frameBytes) {
            var sample = 0f
            repeat(channels) {
                sample += if (is16Bit) data.short / 32768f else data.float
            }
            sample /= channels

            lowState += lowAlpha * (sample - lowState)
            midState += midAlpha * (sample - midState)

            val lowBand = lowState
            val midBand = midState - lowState
            val trebleBand = sample - midState

            bassSum += lowBand * lowBand
            midSum += midBand * midBand
            trebleSum += trebleBand * trebleBand
            frames++
        }

        if (frames >= FRAMES_PER_UPDATE) {
            val count = frames.toDouble()
            bass = maxOf(sqrt(bassSum / count).toFloat(), bass * RELEASE)
            mid = maxOf(sqrt(midSum / count).toFloat(), mid * RELEASE)
            treble = maxOf(sqrt(trebleSum / count).toFloat(), treble * RELEASE)
            AudioAnalysis.publish(Levels(bass, mid, treble))
            bassSum = 0.0
            midSum = 0.0
            trebleSum = 0.0
            frames = 0
        }
    }

    private companion object {
        const val FRAMES_PER_UPDATE = 1024
        const val RELEASE = 0.85f
    }
}
