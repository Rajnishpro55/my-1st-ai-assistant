@file:OptIn(com.google.firebase.ai.type.PublicPreviewAPI::class)

package com.example.firebase

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import com.example.data.AssistantMood
import com.example.data.GirlVoicePersona
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "GeminiTtsEngine"
private const val TTS_MODEL_NAME = "gemini-3.1-flash-tts-preview"
private const val TTS_TIMEOUT_MS = 30_000L
private const val DEFAULT_SAMPLE_RATE = 24000

data class SynthesizedAudio(
    val pcmBytes: ByteArray,
    val sampleRate: Int
)

/**
 * Generates genuinely natural, sweet young Indian girl voices in Hindi via
 * Firebase AI Logic (gemini-3.1-flash-tts-preview) and plays PCM audio directly
 * through Android AudioTrack for crisp, low-latency warmth.
 */
class GeminiTtsEngine {

    private val modelCache = ConcurrentHashMap<String, GenerativeModel>()

    @Volatile
    private var activeTrack: AudioTrack? = null

    @Volatile
    private var playbackGeneration: Long = 0L

    private fun modelForVoice(voiceName: String): GenerativeModel =
        modelCache.getOrPut(voiceName) {
            Firebase.ai.generativeModel(
                modelName = TTS_MODEL_NAME,
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.AUDIO)
                    speechConfig = SpeechConfig(
                        voice = Voice(voiceName),
                        languageCode = "hi-IN"
                    )
                }
            )
        }

    suspend fun synthesize(
        devanagariText: String,
        persona: GirlVoicePersona,
        mood: AssistantMood
    ): SynthesizedAudio = withContext(Dispatchers.IO) {
        val moodDirection = when (mood) {
            AssistantMood.LOVELY -> "very sweet, loving, warm, gently smiling"
            AssistantMood.CARING -> "tender, comforting, caring, soft"
            AssistantMood.PLAYFUL -> "cheerful, cute, bubbly, playfully smiling"
            AssistantMood.CALM -> "calm, soothing, silky, softly whispered"
        }

        val prompt = buildString {
            append("Say the following Hindi line aloud in a ")
            append(persona.voiceStyleDirection)
            append(", ")
            append(moodDirection)
            append(" young Indian girl's voice with natural affection and soft pacing. ")
            append("Speak ONLY the Hindi line itself, do not read instructions:\n")
            append(devanagariText.trim())
        }

        val model = modelForVoice(persona.geminiVoiceName)
        val audioBuffer = ByteArrayOutputStream()
        var detectedMimeType: String? = null

        try {
            withTimeout(TTS_TIMEOUT_MS) {
                val response = model.generateContent(prompt)
                val parts = response.candidates.firstOrNull()?.content?.parts.orEmpty()
                for (part in parts) {
                    if (part is InlineDataPart && part.mimeType.startsWith("audio/", ignoreCase = true)) {
                        if (detectedMimeType == null) detectedMimeType = part.mimeType
                        audioBuffer.write(part.inlineData)
                    }
                }
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini TTS timed out after ${TTS_TIMEOUT_MS}ms", e)
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini TTS synthesis failed for voice=${persona.geminiVoiceName}", e)
            throw e
        }

        val rawBytes = audioBuffer.toByteArray()
        if (rawBytes.isEmpty()) {
            throw IllegalStateException("AI voice model returned empty audio.")
        }

        val parsedRate = parseSampleRate(detectedMimeType)
        val (pcm, finalRate) = unwrapWavIfNeeded(rawBytes, parsedRate)
        SynthesizedAudio(pcmBytes = pcm, sampleRate = finalRate)
    }

    suspend fun play(
        audio: SynthesizedAudio,
        onStarted: () -> Unit,
        onFinished: () -> Unit
    ) {
        stop()
        val gen = ++playbackGeneration

        withContext(Dispatchers.IO) {
            val rawMinBuffer = AudioTrack.getMinBufferSize(
                audio.sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val minBufferSize = if (rawMinBuffer <= 0) {
                audio.sampleRate * 2
            } else {
                rawMinBuffer.coerceAtLeast(audio.sampleRate / 2)
            }

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(audio.sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBufferSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                Log.e(TAG, "AudioTrack failed to initialize (state=${track.state})")
                try {
                    track.release()
                } catch (_: Exception) {
                    // Ignore release failure
                }
                withContext(Dispatchers.Main) {
                    if (gen == playbackGeneration) onFinished()
                }
                return@withContext
            }

            track.setVolume(AudioTrack.getMaxVolume())
            activeTrack = track

            try {
                if (gen != playbackGeneration) {
                    return@withContext
                }
                track.play()
                withContext(Dispatchers.Main) {
                    if (gen == playbackGeneration) onStarted()
                }

                val chunkSize = 4096
                var offset = 0
                val data = audio.pcmBytes
                while (offset < data.size && gen == playbackGeneration) {
                    val count = minOf(chunkSize, data.size - offset)
                    val written = track.write(data, offset, count)
                    if (written < 0) break
                    offset += written
                }

                // Wait briefly for tail audio frames to flush cleanly
                if (gen == playbackGeneration) {
                    try {
                        track.stop()
                    } catch (_: IllegalStateException) {
                        // Track already stopped
                    }
                    // Give hardware drain ~180ms so last syllable isn't clipped
                    val drainMs = 180L
                    var waited = 0L
                    while (waited < drainMs && gen == playbackGeneration) {
                        Thread.sleep(30L)
                        waited += 30L
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AudioTrack playback failed", e)
            } finally {
                try {
                    track.release()
                } catch (_: Exception) {
                    // Ignore release exceptions
                }
                if (activeTrack === track) {
                    activeTrack = null
                }
                withContext(Dispatchers.Main) {
                    if (gen == playbackGeneration) onFinished()
                }
            }
        }
    }

    fun stop() {
        playbackGeneration++
        val track = activeTrack
        activeTrack = null
        if (track != null) {
            try {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                    track.flush()
                }
                track.stop()
            } catch (_: Exception) {
                // Ignore stop race
            } finally {
                try {
                    track.release()
                } catch (_: Exception) {
                    // Ignore release race
                }
            }
        }
    }

    internal companion object {
        fun parseSampleRate(mimeType: String?): Int {
            if (mimeType.isNullOrBlank()) return DEFAULT_SAMPLE_RATE
            val match = Regex("rate\\s*=\\s*(\\d+)", RegexOption.IGNORE_CASE).find(mimeType)
            return match?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(8000, 48000)
                ?: DEFAULT_SAMPLE_RATE
        }

        /**
         * Strips a standard RIFF/WAVE header if the TTS response arrives wrapped as WAV;
         * otherwise returns raw 16-bit PCM bytes unchanged.
         */
        fun unwrapWavIfNeeded(bytes: ByteArray, defaultRate: Int): Pair<ByteArray, Int> {
            if (bytes.size > 44 &&
                bytes[0] == 'R'.code.toByte() &&
                bytes[1] == 'I'.code.toByte() &&
                bytes[2] == 'F'.code.toByte() &&
                bytes[3] == 'F'.code.toByte() &&
                bytes[8] == 'W'.code.toByte() &&
                bytes[9] == 'A'.code.toByte() &&
                bytes[10] == 'V'.code.toByte() &&
                bytes[11] == 'E'.code.toByte()
            ) {
                var pos = 12
                var sampleRate = defaultRate
                while (pos + 8 <= bytes.size) {
                    val chunkId = String(bytes, pos, 4, Charsets.US_ASCII)
                    val chunkSize = readIntLE(bytes, pos + 4)
                    if (chunkSize < 0) break
                    val start = pos + 8
                    if (chunkId == "fmt " && chunkSize >= 16 && start + 16 <= bytes.size) {
                        sampleRate = readIntLE(bytes, start + 4).coerceIn(8000, 48000)
                    } else if (chunkId == "data" && start < bytes.size) {
                        val end = minOf(start + chunkSize, bytes.size)
                        return bytes.copyOfRange(start, end) to sampleRate
                    }
                    pos = start + chunkSize + (chunkSize and 1)
                }
            }
            return bytes to defaultRate
        }

        private fun readIntLE(data: ByteArray, offset: Int): Int =
            (data[offset].toInt() and 0xFF) or
                ((data[offset + 1].toInt() and 0xFF) shl 8) or
                ((data[offset + 2].toInt() and 0xFF) shl 16) or
                ((data[offset + 3].toInt() and 0xFF) shl 24)
    }
}
