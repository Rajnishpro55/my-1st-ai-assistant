package com.example.data

import android.content.Context
import android.content.SharedPreferences

class PreferencesRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): AssistantSettings {
        var rawName = prefs.getString(KEY_NICKNAME, DEFAULT_NICKNAME).orEmpty().trim()
        // One-time cleanup so previously saved default "Rajj" is removed automatically
        if (!prefs.getBoolean(KEY_CLEARED_OLD_DEFAULT_NAME, false)) {
            if (rawName.equals("Rajj", ignoreCase = true) || rawName.equals("Raj", ignoreCase = true)) {
                rawName = ""
                prefs.edit().putString(KEY_NICKNAME, "").apply()
            }
            prefs.edit().putBoolean(KEY_CLEARED_OLD_DEFAULT_NAME, true).apply()
        }

        val mood = AssistantMood.fromId(prefs.getString(KEY_MOOD, AssistantMood.LOVELY.id))
        val scriptMode = ScriptMode.fromId(prefs.getString(KEY_SCRIPT_MODE, ScriptMode.BOTH.id))
        val voicePersona = GirlVoicePersona.fromId(prefs.getString(KEY_VOICE_PERSONA, GirlVoicePersona.ANANYA.id))
        val useAiVoice = prefs.getBoolean(KEY_USE_AI_VOICE, true)
        val pitch = prefs.getFloat(KEY_PITCH, voicePersona.basePitch).coerceIn(0.85f, 1.35f)
        val rate = prefs.getFloat(KEY_RATE, voicePersona.baseRate).coerceIn(0.75f, 1.20f)
        val autoSpeak = prefs.getBoolean(KEY_AUTO_SPEAK, true)
        val darkTheme = prefs.getBoolean(KEY_DARK_THEME, true)
        val preferredVoice = prefs.getString(KEY_PREFERRED_VOICE, null)
            ?.takeIf { it.isNotBlank() }
        val hasCompletedSetup = prefs.getBoolean(KEY_HAS_COMPLETED_SETUP, false)
        val useCustomApiKey = prefs.getBoolean(KEY_USE_CUSTOM_API_KEY, false)
        val customApiKey = prefs.getString(KEY_CUSTOM_API_KEY, "").orEmpty().trim()

        return AssistantSettings(
            nickname = rawName,
            mood = mood,
            scriptMode = scriptMode,
            voicePersona = voicePersona,
            useAiVoice = useAiVoice,
            pitch = pitch,
            speechRate = rate,
            autoSpeak = autoSpeak,
            darkTheme = darkTheme,
            preferredVoiceName = preferredVoice,
            hasCompletedSetup = hasCompletedSetup,
            useCustomApiKey = useCustomApiKey,
            customApiKey = customApiKey
        )
    }

    fun saveSettings(settings: AssistantSettings) {
        prefs.edit()
            .putString(KEY_NICKNAME, settings.nickname.trim())
            .putString(KEY_MOOD, settings.mood.id)
            .putString(KEY_SCRIPT_MODE, settings.scriptMode.id)
            .putString(KEY_VOICE_PERSONA, settings.voicePersona.id)
            .putBoolean(KEY_USE_AI_VOICE, settings.useAiVoice)
            .putFloat(KEY_PITCH, settings.pitch.coerceIn(0.85f, 1.35f))
            .putFloat(KEY_RATE, settings.speechRate.coerceIn(0.75f, 1.20f))
            .putBoolean(KEY_AUTO_SPEAK, settings.autoSpeak)
            .putBoolean(KEY_DARK_THEME, settings.darkTheme)
            .putString(KEY_PREFERRED_VOICE, settings.preferredVoiceName)
            .putBoolean(KEY_HAS_COMPLETED_SETUP, settings.hasCompletedSetup)
            .putBoolean(KEY_USE_CUSTOM_API_KEY, settings.useCustomApiKey)
            .putString(KEY_CUSTOM_API_KEY, settings.customApiKey.trim())
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "pyaari_assistant_prefs"
        const val DEFAULT_NICKNAME = ""
        const val KEY_NICKNAME = "nickname"
        const val KEY_CLEARED_OLD_DEFAULT_NAME = "cleared_old_default_name_v1"
        const val KEY_MOOD = "mood"
        const val KEY_SCRIPT_MODE = "script_mode"
        const val KEY_VOICE_PERSONA = "voice_persona"
        const val KEY_USE_AI_VOICE = "use_ai_voice"
        const val KEY_PITCH = "pitch"
        const val KEY_RATE = "speech_rate"
        const val KEY_AUTO_SPEAK = "auto_speak"
        const val KEY_DARK_THEME = "dark_theme"
        const val KEY_PREFERRED_VOICE = "preferred_voice"
        const val KEY_HAS_COMPLETED_SETUP = "has_completed_setup"
        const val KEY_USE_CUSTOM_API_KEY = "use_custom_api_key"
        const val KEY_CUSTOM_API_KEY = "custom_gemini_api_key"
    }
}
