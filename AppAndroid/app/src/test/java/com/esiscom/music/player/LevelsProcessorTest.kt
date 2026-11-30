package com.esiscom.music.player

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class LevelsProcessorTest {

    @Test
    fun queueInput_consumesInputBufferAndPreservesPcmBytes() {
        val processor = LevelsProcessor()
        val format = AudioProcessor.AudioFormat(44_100, 2, C.ENCODING_PCM_16BIT)
        processor.configure(format)
        processor.flush()

        val sampleCount = 256
        val input = ByteBuffer.allocateDirect(sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN)
        val expected = ByteArray(sampleCount * 2)
        for (i in 0 until sampleCount) {
            val s = ((i * 123) % 30000 - 15000).toShort()
            input.putShort(s)
        }
        input.flip()
        input.duplicate().get(expected)

        processor.queueInput(input)

        // Postmortem invariant: inputBuffer MUST be fully consumed so Media3 advances playback.
        assertFalse("inputBuffer must be fully consumed", input.hasRemaining())

        val output = processor.output
        assertEquals(expected.size, output.remaining())
        val actual = ByteArray(output.remaining())
        output.get(actual)
        assertArrayEquals(expected, actual)
    }

    @Test
    fun configure_rejectsUnsupportedEncoding() {
        val processor = LevelsProcessor()
        val unsupported = AudioProcessor.AudioFormat(44_100, 2, C.ENCODING_PCM_8BIT)
        val configured = processor.configure(unsupported)
        assertEquals(AudioProcessor.AudioFormat.NOT_SET, configured)
    }
}
