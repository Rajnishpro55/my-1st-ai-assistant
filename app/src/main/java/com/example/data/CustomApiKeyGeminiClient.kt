package com.example.data

import android.util.Base64
import android.util.Log
import com.example.firebase.GeminiTtsEngine
import com.example.firebase.SynthesizedAudio
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

private const val TAG = "CustomApiKeyClient"
private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
private const val CHAT_MODEL = "gemini-2.5-flash"
private const val TTS_MODEL = "gemini-2.5-flash-preview-tts"
private const val CONNECT_TIMEOUT_MS = 12_000
private const val READ_TIMEOUT_MS = 28_000

/**
 * Optional runtime REST client used ONLY when the user explicitly enters their own
 * Gemini API key in Setup/Settings and enables Custom API Key Mode.
 * - Never embeds or logs any API key.
 * - Always sends the user key in the x-goog-api-key HTTP header (never in query URLs).
 */
class CustomApiKeyGeminiClient {

    private val historyTurns = mutableListOf<Pair<String, String>>()

    fun clearHistory() {
        historyTurns.clear()
    }

    suspend fun generateReply(
        apiKey: String,
        userMessage: String,
        nickname: String,
        mood: AssistantMood
    ): AiReply = withContext(Dispatchers.IO) {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isEmpty()) {
            throw IllegalStateException("Custom Gemini API key khali hai. Setup ya Settings mein key dalein.")
        }

        if (isCreatorQuestion(userMessage)) {
            return@withContext AiReply(
                hinglish = CREATOR_HINGLISH,
                devanagari = CREATOR_DEVANAGARI,
                isSample = false
            )
        }

        val name = nickname.trim()
        val prompt = if (name.isNotEmpty()) {
            "User nickname: $name | Mood: ${mood.name} | User said: $userMessage"
        } else {
            "Mood: ${mood.name} | User said: $userMessage"
        }

        val systemText = """
            You are Pyaari, an ultra-sweet, warm, affectionate, caring young Indian girl voice companion.
            Speak strictly in natural, lovely Hindi ONLY (never switch to pure English paragraphs).
            Keep replies short, heartfelt, conversational, and spoken-friendly (1 to 2 warm sentences max).
            Avoid emojis, hashtags, bullet points, markdown, or asterisks.
            Do NOT assume the user's name unless explicitly provided. Address the user politely as "Sir" (e.g. "Hello Sir") unless a custom nickname is provided.
            SPECIAL RULE: If anyone asks who made/created/built/developed you, ALWAYS reply with:
            - hinglish: "$CREATOR_HINGLISH"
            - devanagari: "$CREATOR_DEVANAGARI"
            Return strict JSON with keys "hinglish" and "devanagari".
        """.trimIndent()

        val contentsArray = JSONArray()
        for ((role, text) in historyTurns) {
            contentsArray.put(
                JSONObject()
                    .put("role", role)
                    .put("parts", JSONArray().put(JSONObject().put("text", text)))
            )
        }
        contentsArray.put(
            JSONObject()
                .put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", prompt)))
        )

        val schemaObj = JSONObject()
            .put("type", "OBJECT")
            .put(
                "properties",
                JSONObject()
                    .put("hinglish", JSONObject().put("type", "STRING"))
                    .put("devanagari", JSONObject().put("type", "STRING"))
            )
            .put("required", JSONArray().put("hinglish").put("devanagari"))

        val body = JSONObject()
            .put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemText)))
            )
            .put("contents", contentsArray)
            .put(
                "generationConfig",
                JSONObject()
                    .put("responseMimeType", "application/json")
                    .put("responseSchema", schemaObj)
            )

        val responseJson = postGenerateContent(CHAT_MODEL, trimmedKey, body)
        val rawText = extractFirstTextPart(responseJson)
            ?: throw IllegalStateException("Custom API se khali jawaab mila.")

        val parsed = JSONObject(rawText)
        val hinglish = parsed.optString("hinglish").trim()
        val devanagari = parsed.optString("devanagari").trim()
        if (hinglish.isEmpty() && devanagari.isEmpty()) {
            throw IllegalStateException("Custom API jawaab samajh nahi aaya.")
        }

        historyTurns.add("user" to prompt)
        historyTurns.add("model" to rawText)
        while (historyTurns.size > 16) {
            historyTurns.removeAt(0)
        }

        AiReply(
            hinglish = hinglish.ifEmpty { devanagari },
            devanagari = devanagari.ifEmpty { hinglish },
            isSample = false
        )
    }

    suspend fun synthesizeSpeech(
        apiKey: String,
        devanagariText: String,
        persona: GirlVoicePersona,
        mood: AssistantMood
    ): SynthesizedAudio = withContext(Dispatchers.IO) {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isEmpty()) {
            throw IllegalStateException("Custom Gemini API key khali hai.")
        }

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

        val body = JSONObject()
            .put(
                "contents",
                JSONArray().put(
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                )
            )
            .put(
                "generationConfig",
                JSONObject()
                    .put("responseModalities", JSONArray().put("AUDIO"))
                    .put(
                        "speechConfig",
                        JSONObject().put(
                            "voiceConfig",
                            JSONObject().put(
                                "prebuiltVoiceConfig",
                                JSONObject().put("voiceName", persona.geminiVoiceName)
                            )
                        )
                    )
            )

        val responseJson = postGenerateContent(TTS_MODEL, trimmedKey, body)
        val audioBuffer = ByteArrayOutputStream()
        var detectedMimeType: String? = null

        val candidates = responseJson.optJSONArray("candidates")
        val parts = candidates?.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts")
        if (parts != null) {
            for (i in 0 until parts.length()) {
                val inlineData = parts.optJSONObject(i)?.optJSONObject("inlineData") ?: continue
                val mime = inlineData.optString("mimeType")
                val b64 = inlineData.optString("data")
                if (mime.startsWith("audio/", ignoreCase = true) && b64.isNotEmpty()) {
                    if (detectedMimeType == null) detectedMimeType = mime
                    audioBuffer.write(Base64.decode(b64, Base64.DEFAULT))
                }
            }
        }

        val rawBytes = audioBuffer.toByteArray()
        if (rawBytes.isEmpty()) {
            throw IllegalStateException("Custom API voice model ne audio nahi bheja.")
        }

        val parsedRate = GeminiTtsEngine.parseSampleRate(detectedMimeType)
        val (pcm, finalRate) = GeminiTtsEngine.unwrapWavIfNeeded(rawBytes, parsedRate)
        SynthesizedAudio(pcmBytes = pcm, sampleRate = finalRate)
    }

    suspend fun testApiKey(apiKey: String): Result<String> = withContext(Dispatchers.IO) {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Pehle API key dalein."))
        }
        try {
            val body = JSONObject()
                .put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", "Reply with OK only."))
                        )
                    )
                )
            postGenerateContent(CHAT_MODEL, trimmedKey, body)
            Result.success("API key sahi hai aur jud gayi!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun postGenerateContent(
        model: String,
        apiKey: String,
        payload: JSONObject
    ): JSONObject {
        val endpoint = "$BASE_URL/$model:generateContent"
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("x-goog-api-key", apiKey)
        }

        return try {
            val bytes = payload.toString().toByteArray(Charsets.UTF_8)
            connection.outputStream.use { it.write(bytes) }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val bodyText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            if (code !in 200..299) {
                Log.w(TAG, "Custom API call returned HTTP $code for model=$model")
                val errMsg = try {
                    JSONObject(bodyText).optJSONObject("error")?.optString("message").orEmpty()
                } catch (_: Exception) {
                    ""
                }
                val friendly = when (code) {
                    400, 401, 403 -> "API key invalid ya permission denied (HTTP $code)."
                    429 -> "API quota poora ho gaya (HTTP 429). Thodi der baad try karo."
                    else -> errMsg.ifBlank { "Custom API error (HTTP $code)." }
                }
                throw IllegalStateException(friendly)
            }
            JSONObject(bodyText)
        } finally {
            connection.disconnect()
        }
    }

    private fun extractFirstTextPart(responseJson: JSONObject): String? {
        val parts = responseJson.optJSONArray("candidates")
            ?.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts")
            ?: return null
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            val t = parts.optJSONObject(i)?.optString("text").orEmpty()
            if (t.isNotEmpty()) sb.append(t)
        }
        return sb.toString().takeIf { it.isNotBlank() }
    }

    private fun isCreatorQuestion(message: String): Boolean {
        val text = message.lowercase(Locale.ROOT)
        val keywords = listOf(
            "kisne banaya", "banaya kisne", "kis ne banaya", "banane wala", "banane wali",
            "who made you", "who created you", "who built you", "who developed you",
            "tumhara creator", "tumhara developer", "tumhara malik", "tumhara boss",
            "tumhe kisne", "tume kisne", "tujhe kisne", "apko kisne", "aapko kisne",
            "किसने बनाया", "बनाया किसने", "किस ने बनाया", "बनाने वाला", "मालिक कौन",
            "क्रिएटर", "डेवलपर"
        )
        return keywords.any { text.contains(it) }
    }
}
