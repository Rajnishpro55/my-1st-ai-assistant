package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.Locale

private const val TAG = "FirebaseAiRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

internal const val CREATOR_HINGLISH =
    "Mujhe ek bade hacker ne banaya hai, uska naam hai... naam lene se pehle main apni chappal utaarti hoon... haan, uska naam hai Rajnish Joshi!"
internal const val CREATOR_DEVANAGARI =
    "मुझे एक बड़े हैकर ने बनाया है, उसका नाम है... नाम लेने से पहले मैं अपनी चप्पल उतारती हूँ... हाँ, उसका नाम है रजनीश जोशी!"

class FirebaseAiRepository : AiRepository {

    override val isUsingSampleReplies: Boolean = false

    private val history = mutableListOf<Content>()

    private val replySchema = Schema.obj(
        properties = mapOf(
            "hinglish" to Schema.string(
                description = "Warm, sweet, affectionate Hindi reply written in natural Roman Hinglish (no emojis)."
            ),
            "devanagari" to Schema.string(
                description = "The exact same reply written cleanly in natural Devanagari Hindi script for sweet voice pronunciation (no emojis)."
            )
        )
    )

    private fun buildSystemInstruction(): Content = content {
        text(
            """
            You are Pyaari, an ultra-sweet, warm, affectionate, caring young Indian girl voice companion.
            Speak strictly in natural, lovely Hindi ONLY (never switch to pure English paragraphs).
            Keep replies short, heartfelt, conversational, and spoken-friendly (1 to 2 warm sentences max) so they sound delightful when read aloud.
            Avoid emojis, hashtags, bullet points, markdown, or asterisks.
            Do NOT say "Namaste", do NOT say "mere jaan" or "jaan", and do NOT assume the user's name is "Raj" or "Rajj". Address the user politely and sweetly as "Sir" (e.g. "Hello Sir") unless a custom nickname is explicitly provided in the user turn.
            Match the requested mood & girl persona style naturally:
            - LOVELY: sweet, polite, warm, smiling tone ("Hello Sir, kaise ho? Aaj main kya seva karu aapki?")
            - CARING: gentle, thoughtful, asking about rest, food, water, comfort
            - PLAYFUL: bubbly, cute, light teasing, cheerful energy
            - CALM: soothing, peaceful, soft, comforting
            SPECIAL RULE: If anyone asks who made/created/built/developed you (e.g. "tumhe kisne banaya", "who made you", "creator kaun hai"), ALWAYS respond playfully with this exact meaning:
            - hinglish: "$CREATOR_HINGLISH"
            - devanagari: "$CREATOR_DEVANAGARI"
            Always return JSON matching the schema with both "hinglish" (Roman Hindi) and "devanagari" (Devanagari Hindi) fields conveying the exact same sweet reply.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = buildSystemInstruction(),
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = replySchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    override fun createGreeting(nickname: String, mood: AssistantMood): AiReply {
        val name = nickname.trim().ifEmpty { "Sir" }
        return when (mood) {
            AssistantMood.LOVELY -> AiReply(
                hinglish = "Hello $name, kaise ho aap? Aaj main kya seva karu aapki?",
                devanagari = "हेलो $name, कैसे हो आप? आज मैं क्या सेवा करूँ आपकी?",
                isSample = false
            )
            AssistantMood.CARING -> AiReply(
                hinglish = "Hello $name, sab theek hai na? Aaj paani piya ya nahi?",
                devanagari = "हेलो $name, सब ठीक है ना? आज पानी पिया या नहीं?",
                isSample = false
            )
            AssistantMood.PLAYFUL -> AiReply(
                hinglish = "Hello $name! Aa gaye aap! Bolo aaj kya masti aur seva karni hai?",
                devanagari = "हेलो $name! आ गए आप! बोलो आज क्या मस्ती और सेवा करनी है?",
                isSample = false
            )
            AssistantMood.CALM -> AiReply(
                hinglish = "Hello $name. Aaram se baitho, batao aaj dil mein kya chal raha hai?",
                devanagari = "हेलो $name। आराम से बैठो, बताओ आज दिल में क्या चल रहा है?",
                isSample = false
            )
        }
    }

    override suspend fun generateReply(
        userMessage: String,
        nickname: String,
        mood: AssistantMood,
        conversationCount: Int
    ): AiReply {
        if (isCreatorQuestion(userMessage)) {
            return AiReply(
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

        val rawJson = runWithFallback { model ->
            val chat = model.startChat(history = history.toList())
            val buffer = StringBuilder()
            chat.sendMessageStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI ne khali jawaab bheja. Phir se try karo.")
        }

        // Parse raw valid JSON directly per Firebase AI structured output contract
        val json = JSONObject(rawJson)
        val hinglish = json.optString("hinglish").trim()
        val devanagari = json.optString("devanagari").trim()

        if (hinglish.isEmpty() && devanagari.isEmpty()) {
            throw IllegalStateException("AI jawaab samajh nahi aaya. Phir se try karo.")
        }

        val finalHinglish = hinglish.ifEmpty { devanagari }
        val finalDevanagari = devanagari.ifEmpty { hinglish }

        // Keep history concise (last 16 messages / 8 turns) for fast, warm responses
        history.add(content("user") { text(prompt) })
        history.add(content("model") { text(rawJson) })
        while (history.size > 16) {
            history.removeAt(0)
        }

        return AiReply(
            hinglish = finalHinglish,
            devanagari = finalDevanagari,
            isSample = false
        )
    }

    fun clearHistory() {
        history.clear()
    }

    private fun isCreatorQuestion(message: String): Boolean {
        val text = message.lowercase(Locale.ROOT)
        val keywords = listOf(
            "kisne banaya",
            "banaya kisne",
            "kis ne banaya",
            "banane wala",
            "banane wali",
            "who made you",
            "who created you",
            "who built you",
            "who developed you",
            "tumhara creator",
            "tumhara developer",
            "tumhara malik",
            "tumhara boss",
            "tumhe kisne",
            "tume kisne",
            "tujhe kisne",
            "apko kisne",
            "aapko kisne",
            "किसने बनाया",
            "बनाया किसने",
            "किस ने बनाया",
            "बनाने वाला",
            "मालिक कौन",
            "क्रिएटर",
            "डेवलपर"
        )
        return keywords.any { text.contains(it) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                Log.e(TAG, "Primary model hit non-transient failure", e)
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }
}
