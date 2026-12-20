package com.example.voice

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.PI

/**
 * Applies a gentle studio warmth & de-harshing filter to 16-bit PCM WAV output from
 * Android's TextToSpeech engine so synthetic Hindi voices sound softer, silkier,
 * and less metallic/tinny.
 */
object WarmVoiceFilter {

    /**
     * @param inputWav Raw WAV file created by TextToSpeech.synthesizeToFile
     * @param outputWav Destination smoothed WAV file
     * @param softness 0f (bypass) to 1f (extra velvety & intimate)
     * @return true if processed successfully, false if caller should fall back to direct TTS
     */
    fun applyWarmth(
        inputWav: File,
        outputWav: File,
        softness: Float
    ): Boolean {
        if (!inputWav.exists() || inputWav.length() <= 44L) return false
        return try {
            val bytes = inputWav.readBytes()
            if (bytes.size < 44) return false

            // Validate RIFF/WAVE header
            if (bytes[0] != 'R'.code.toByte() || bytes[1] != 'I'.code.toByte() ||
                bytes[2] != 'F'.code.toByte() || bytes[3] != 'F'.code.toByte() ||
                bytes[8] != 'W'.code.toByte() || bytes[9] != 'A'.code.toByte() ||
                bytes[10] != 'V'.code.toByte() || bytes[11] != 'E'.code.toByte()
            ) {
                return false
            }

            var pos = 12
            var sampleRate = 24000
            var channels = 1
            var bitsPerSample = 16
            var audioFormat = 1
            var dataOffset = -1
            var dataSize = 0

            while (pos + 8 <= bytes.size) {
                val chunkId = String(bytes, pos, 4, Charsets.US_ASCII)
                val chunkSize = readIntLE(bytes, pos + 4)
                if (chunkSize < 0) return false
                val chunkDataStart = pos + 8

                when (chunkId) {
                    "fmt " -> {
                        if (chunkSize >= 16 && chunkDataStart + 16 <= bytes.size) {
                            audioFormat = readShortLE(bytes, chunkDataStart)
                            channels = readShortLE(bytes, chunkDataStart + 2).coerceAtLeast(1)
                            sampleRate = readIntLE(bytes, chunkDataStart + 4).coerceAtLeast(8000)
                            bitsPerSample = readShortLE(bytes, chunkDataStart + 14)
                        }
                    }
                    "data" -> {
                        dataOffset = chunkDataStart
                        dataSize = min(chunkSize, bytes.size - chunkDataStart)
                        break
                    }
                }
                pos = chunkDataStart + chunkSize + (chunkSize and 1)
            }

            // Only process uncompressed 16-bit PCM
            if (audioFormat != 1 || bitsPerSample != 16 || dataOffset < 0 || dataSize < 4) {
                return false
            }

            val totalSamples = dataSize / 2
            val outBytes = bytes.copyOf()
            val clampedSoftness = softness.coerceIn(0f, 1f)

            // Low-pass cutoff: rolls off harsh digital TTS buzz above ~4.2kHz..6.8kHz
            val cutoffHz = 6800.0 - clampedSoftness * 2600.0
            val lpAlpha = (1.0 - exp(-2.0 * PI * cutoffHz / sampleRate)).toFloat()

            // Warm low-mid shelf (~320Hz) for cozy vocal body
            val bodyAlpha = (1.0 - exp(-2.0 * PI * 320.0 / sampleRate)).toFloat()
            val bodyGain = 0.08f + clampedSoftness * 0.16f

            val lpState = FloatArray(channels)
            val bodyState = FloatArray(channels)
            val floatBuffer = FloatArray(totalSamples)

            val readBuf = ByteBuffer.wrap(bytes, dataOffset, totalSamples * 2).order(ByteOrder.LITTLE_ENDIAN)
            var peak = 0.001f

            for (i in 0 until totalSamples) {
                val ch = i % channels
                val x = readBuf.short / 32768f

                // Smooth harsh high frequencies
                val yLp = lpState[ch] + lpAlpha * (x - lpState[ch])
                lpState[ch] = yLp

                // Extract subtle warm vocal body
                val yBody = bodyState[ch] + bodyAlpha * (yLp - bodyState[ch])
                bodyState[ch] = yBody

                // Gentle soft warmth blend
                var y = yLp + yBody * bodyGain

                // Soft-saturation knee prevents harsh spikes on loud syllables
                y = softLimit(y)
                floatBuffer[i] = y
                val absY = abs(y)
                if (absY > peak) peak = absY
            }

            // Gentle normalization to cozy comfortable listening level
            val targetPeak = 0.86f
            val gain = (targetPeak / max(peak, 0.25f)).coerceIn(0.65f, 1.35f)

            // Short fade-in / fade-out (18ms) eliminates clicks/pops
            val fadeFrames = (sampleRate * 0.018f).toInt().coerceAtLeast(16)
            val totalFrames = totalSamples / channels

            val writeBuf = ByteBuffer.wrap(outBytes, dataOffset, totalSamples * 2).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until totalSamples) {
                val frame = i / channels
                val fadeIn = (frame.toFloat() / fadeFrames).coerceIn(0f, 1f)
                val fadeOut = ((totalFrames - 1 - frame).toFloat() / fadeFrames).coerceIn(0f, 1f)
                val env = min(fadeIn, fadeOut)
                val sample = (floatBuffer[i] * gain * env).coerceIn(-0.98f, 0.98f)
                writeBuf.putShort((sample * 32767f).toInt().toShort())
            }

            outputWav.writeBytes(outBytes)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun softLimit(x: Float): Float {
        val threshold = 0.72f
        val absX = abs(x)
        if (absX <= threshold) return x
        val excess = (absX - threshold) / (1f - threshold)
        val compressed = threshold + (1f - threshold) * (excess / (1f + excess))
        return if (x < 0f) -compressed else compressed
    }

    private fun readIntLE(data: ByteArray, offset: Int): Int =
        ByteBuffer.wrap(data, offset, 4).order(ByteOrder.LITTLE_ENDIAN).int

    private fun readShortLE(data: ByteArray, offset: Int): Int =
        ByteBuffer.wrap(data, offset, 2).order(ByteOrder.LITTLE_ENDIAN).short.toInt() and 0xFFFF
}
