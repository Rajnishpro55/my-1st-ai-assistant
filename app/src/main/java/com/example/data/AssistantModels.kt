package com.example.data

enum class AssistantMood(
    val id: String,
    val labelHinglish: String,
    val labelHindi: String,
    val tagline: String,
    val defaultPitch: Float,
    val defaultRate: Float
) {
    LOVELY(
        id = "lovely",
        labelHinglish = "Pyaara",
        labelHindi = "प्यारा",
        tagline = "Ekdam meetha & dil se",
        defaultPitch = 1.06f,
        defaultRate = 0.91f
    ),
    CARING(
        id = "caring",
        labelHinglish = "Careful",
        labelHindi = "देखभाल",
        tagline = "Narm, apnapan & khayal",
        defaultPitch = 1.00f,
        defaultRate = 0.87f
    ),
    PLAYFUL(
        id = "playful",
        labelHinglish = "Chulbula",
        labelHindi = "मज़ेदार",
        tagline = "Khushi, hasi & masti",
        defaultPitch = 1.12f,
        defaultRate = 0.96f
    ),
    CALM(
        id = "calm",
        labelHinglish = "Shant",
        labelHindi = "शांत",
        tagline = "Sukoon bhari dheemi awaaz",
        defaultPitch = 0.96f,
        defaultRate = 0.83f
    );

    companion object {
        fun fromId(id: String?): AssistantMood =
            entries.firstOrNull { it.id == id } ?: LOVELY
    }
}

enum class ScriptMode(
    val id: String,
    val label: String
) {
    BOTH("both", "Dono"),
    HINGLISH("hinglish", "Hinglish"),
    DEVANAGARI("devanagari", "हिन्दी");

    companion object {
        fun fromId(id: String?): ScriptMode =
            entries.firstOrNull { it.id == id } ?: BOTH
    }
}

enum class VoicePhase {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING
}

data class AiReply(
    val hinglish: String,
    val devanagari: String,
    val isSample: Boolean = true
)

data class ChatMessage(
    val id: Long,
    val isUser: Boolean,
    val hinglish: String,
    val devanagari: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val mood: AssistantMood = AssistantMood.LOVELY,
    val isSample: Boolean = false
)

data class VoiceOption(
    val name: String,
    val displayLabel: String,
    val isHindi: Boolean
)

enum class GirlVoicePersona(
    val id: String,
    val displayName: String,
    val hindiName: String,
    val styleLabel: String,
    val geminiVoiceName: String,
    val voiceStyleDirection: String,
    val basePitch: Float,
    val baseRate: Float,
    val warmthSoftness: Float,
    val preferredFemaleIndex: Int
) {
    ANANYA(
        id = "ananya",
        displayName = "Ananya",
        hindiName = "अनन्या",
        styleLabel = "Sweet & Lovely",
        geminiVoiceName = "Aoede",
        voiceStyleDirection = "bright, sweet, warm, melodic",
        basePitch = 1.06f,
        baseRate = 0.91f,
        warmthSoftness = 0.34f,
        preferredFemaleIndex = 0
    ),
    MEERA(
        id = "meera",
        displayName = "Meera",
        hindiName = "मीरा",
        styleLabel = "Tender & Caring",
        geminiVoiceName = "Leda",
        voiceStyleDirection = "youthful, delicate, heartfelt, caring",
        basePitch = 0.99f,
        baseRate = 0.87f,
        warmthSoftness = 0.48f,
        preferredFemaleIndex = 1
    ),
    KAVYA(
        id = "kavya",
        displayName = "Kavya",
        hindiName = "काव्या",
        styleLabel = "Cute & Bubbly",
        geminiVoiceName = "Zephyr",
        voiceStyleDirection = "cute, bubbly, cheerful, playfully smiling",
        basePitch = 1.12f,
        baseRate = 0.95f,
        warmthSoftness = 0.24f,
        preferredFemaleIndex = 2
    ),
    RIYA(
        id = "riya",
        displayName = "Riya",
        hindiName = "रिया",
        styleLabel = "Soft & Calm",
        geminiVoiceName = "Kore",
        voiceStyleDirection = "velvety, soft, calm, soothing",
        basePitch = 0.96f,
        baseRate = 0.83f,
        warmthSoftness = 0.56f,
        preferredFemaleIndex = 3
    );

    fun introLine(nickname: String): Pair<String, String> {
        val name = nickname.trim().ifEmpty { "Sir" }
        return when (this) {
            ANANYA -> "Hello $name, main Ananya hoon! Batao $name, aaj kya seva karu aapki?" to
                "हेलो $name, मैं अनन्या हूँ! बताओ $name, आज क्या सेवा करूँ आपकी?"
            MEERA -> "Hello $name, main Meera hoon. Aaram se baat karo, main pyaar se sun rahi hoon." to
                "हेलो $name, मैं मीरा हूँ। आराम से बात करो, मैं प्यार से सुन रही हूँ।"
            KAVYA -> "Hello $name! Main Kavya aa gayi! Ab bolo kya masti aur baatein karni hain?" to
                "हेलो $name! मैं काव्या आ गई! अब बोलो क्या मस्ती और बातें करनी हैं?"
            RIYA -> "Hello $name, main Riya hoon. Meri awaaz mein thoda sukoon mehsoos karo." to
                "हेलो $name, मैं रिया हूँ। मेरी आवाज़ में थोड़ा सुकून महसूस करो।"
        }
    }

    companion object {
        fun fromId(id: String?): GirlVoicePersona =
            entries.firstOrNull { it.id == id } ?: ANANYA
    }
}

data class AssistantSettings(
    val nickname: String = "",
    val mood: AssistantMood = AssistantMood.LOVELY,
    val scriptMode: ScriptMode = ScriptMode.BOTH,
    val voicePersona: GirlVoicePersona = GirlVoicePersona.ANANYA,
    val useAiVoice: Boolean = true,
    val pitch: Float = 1.06f,
    val speechRate: Float = 0.91f,
    val autoSpeak: Boolean = true,
    val darkTheme: Boolean = true,
    val preferredVoiceName: String? = null,
    val hasCompletedSetup: Boolean = false,
    val useCustomApiKey: Boolean = false,
    val customApiKey: String = ""
) {
    val isCustomApiActive: Boolean
        get() = useCustomApiKey && customApiKey.isNotBlank()
}

data class QuickPrompt(
    val chipLabel: String,
    val spokenText: String
)

enum class AppDestination {
    VOICE,
    CHAT,
    SETTINGS,
    SETUP
}

data class AssistantUiState(
    val currentDestination: AppDestination = AppDestination.VOICE,
    val settings: AssistantSettings = AssistantSettings(),
    val messages: List<ChatMessage> = emptyList(),
    val voicePhase: VoicePhase = VoicePhase.IDLE,
    val isGeneratingVoice: Boolean = false,
    val isAiLive: Boolean = true,
    val partialTranscript: String = "",
    val micLevel: Float = 0f,
    val statusNotice: String? = null,
    val speakingMessageId: Long? = null,
    val availableVoices: List<VoiceOption> = emptyList(),
    val activeVoiceLabel: String = "Aoede (AI Girl Voice)",
    val isTtsReady: Boolean = false,
    val isHindiTtsAvailable: Boolean = true,
    val isSttAvailable: Boolean = true,
    val hasMicPermission: Boolean = false,
    val isTorchOn: Boolean = false,
    val isFlashAvailable: Boolean = false,
    val batteryPercent: Int = -1,
    val isCharging: Boolean = false,
    val isTestingApiKey: Boolean = false,
    val apiKeyTestMessage: String? = null,
    val apiKeyTestSuccess: Boolean? = null,
    val noticeDismissed: Boolean = false
) {
    val latestAssistantMessage: ChatMessage?
        get() = messages.lastOrNull { !it.isUser }
}
