package com.example.ui

import android.app.Application
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDestination
import com.example.data.AssistantMood
import com.example.data.AssistantSettings
import com.example.data.AssistantUiState
import com.example.data.ChatMessage
import com.example.data.CustomApiKeyGeminiClient
import com.example.data.FirebaseAiRepository
import com.example.data.GirlVoicePersona
import com.example.data.PreferencesRepository
import com.example.data.ScriptMode
import com.example.data.VoiceOption
import com.example.data.VoicePhase
import com.example.firebase.GeminiTtsEngine
import com.example.firebase.SynthesizedAudio
import com.example.system.CommandExecutionResult
import com.example.system.PhoneControlManager
import com.example.voice.HindiVoiceManager
import com.example.voice.VoiceCallbacks
import android.media.AudioManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

private const val TAG = "AssistantViewModel"

class AssistantViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepository = PreferencesRepository(application)
    private val aiRepository = FirebaseAiRepository()
    private val customApiClient = CustomApiKeyGeminiClient()
    private val geminiTtsEngine = GeminiTtsEngine()
    private val phoneControlManager = PhoneControlManager(application)
    private val messageIdGen = AtomicLong(1L)
    private var hasSpokenInitialGreeting = false
    private var activeVoiceJob: Job? = null
    private val audioCache = LinkedHashMap<String, SynthesizedAudio>()

    private val initialSettings = prefsRepository.loadSettings()
    private val initialGreeting = aiRepository.createGreeting(
        nickname = initialSettings.nickname,
        mood = initialSettings.mood
    )
    private val firstGreetingMsg = ChatMessage(
        id = messageIdGen.getAndIncrement(),
        isUser = false,
        hinglish = initialGreeting.hinglish,
        devanagari = initialGreeting.devanagari,
        mood = initialSettings.mood,
        isSample = false
    )

    private val _uiState = MutableStateFlow(
        AssistantUiState(
            currentDestination = if (initialSettings.hasCompletedSetup) {
                AppDestination.VOICE
            } else {
                AppDestination.SETUP
            },
            settings = initialSettings,
            messages = listOf(firstGreetingMsg),
            isAiLive = true,
            activeVoiceLabel = "${initialSettings.voicePersona.geminiVoiceName} (AI Girl Voice)",
            hasMicPermission = checkMicPermission(),
            isTorchOn = phoneControlManager.currentTorchState(),
            isFlashAvailable = phoneControlManager.isFlashAvailable,
            batteryPercent = phoneControlManager.currentBatteryPercent(),
            isCharging = phoneControlManager.isBatteryCharging()
        )
    )
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    private val voiceManager: HindiVoiceManager = HindiVoiceManager(
        context = application,
        callbacks = object : VoiceCallbacks {
            override fun onTtsReady(
                isHindiAvailable: Boolean,
                voices: List<VoiceOption>,
                activeVoiceLabel: String
            ) {
                val currentSettings = _uiState.value.settings
                val updatedLabel = voiceManager.updateVoiceTuning(
                    pitch = currentSettings.pitch,
                    speechRate = currentSettings.speechRate,
                    preferredVoiceName = currentSettings.preferredVoiceName,
                    persona = currentSettings.voicePersona
                )
                _uiState.update { state ->
                    state.copy(
                        isTtsReady = true,
                        isHindiTtsAvailable = isHindiAvailable,
                        availableVoices = voices,
                        activeVoiceLabel = if (currentSettings.useAiVoice) {
                            "${currentSettings.voicePersona.geminiVoiceName} (AI Girl Voice)"
                        } else {
                            updatedLabel.ifBlank { activeVoiceLabel }
                        }
                    )
                }

                // Auto-speak initial sweet greeting once on launch only after Setup is complete
                if (!hasSpokenInitialGreeting &&
                    currentSettings.hasCompletedSetup &&
                    currentSettings.autoSpeak &&
                    !currentSettings.useAiVoice
                ) {
                    hasSpokenInitialGreeting = true
                    speakMessage(firstGreetingMsg)
                }
            }

            override fun onSpeakingStarted(utteranceId: String) {
                val msgId = utteranceId.removePrefix("msg_").toLongOrNull()
                _uiState.update {
                    it.copy(
                        voicePhase = VoicePhase.SPEAKING,
                        isGeneratingVoice = false,
                        speakingMessageId = msgId
                    )
                }
            }

            override fun onSpeakingFinished(utteranceId: String) {
                _uiState.update { state ->
                    if (state.voicePhase == VoicePhase.SPEAKING) {
                        state.copy(voicePhase = VoicePhase.IDLE, speakingMessageId = null)
                    } else {
                        state.copy(speakingMessageId = null)
                    }
                }
            }

            override fun onSpeakingError(message: String) {
                _uiState.update {
                    it.copy(
                        voicePhase = if (it.voicePhase == VoicePhase.SPEAKING) VoicePhase.IDLE else it.voicePhase,
                        isGeneratingVoice = false,
                        speakingMessageId = null,
                        statusNotice = message
                    )
                }
            }

            override fun onListeningStarted() {
                _uiState.update {
                    it.copy(
                        voicePhase = VoicePhase.LISTENING,
                        isGeneratingVoice = false,
                        partialTranscript = "",
                        statusNotice = null
                    )
                }
            }

            override fun onRmsChanged(level: Float) {
                _uiState.update { it.copy(micLevel = level) }
            }

            override fun onPartialResult(text: String) {
                _uiState.update { it.copy(partialTranscript = text) }
            }

            override fun onFinalResult(text: String) {
                _uiState.update {
                    it.copy(
                        partialTranscript = "",
                        micLevel = 0f,
                        voicePhase = VoicePhase.THINKING
                    )
                }
                sendUserMessage(text)
            }

            override fun onListeningError(message: String) {
                _uiState.update {
                    it.copy(
                        voicePhase = VoicePhase.IDLE,
                        micLevel = 0f,
                        partialTranscript = "",
                        statusNotice = message
                    )
                }
            }
        }
    )

    init {
        _uiState.update { it.copy(isSttAvailable = voiceManager.isSttAvailable) }
        // Only auto-speak greeting once Setup has been completed so first-launch screen stays quiet
        if (initialSettings.hasCompletedSetup && initialSettings.autoSpeak && initialSettings.useAiVoice) {
            hasSpokenInitialGreeting = true
            speakMessage(firstGreetingMsg)
        }
    }

    fun navigateTo(destination: AppDestination) {
        _uiState.update { it.copy(currentDestination = destination) }
    }

    fun updateMicPermission(granted: Boolean) {
        _uiState.update {
            it.copy(
                hasMicPermission = granted,
                statusNotice = if (!granted) {
                    "Mic permission nahi mili. Neeche likh kar pyaar se baat karo."
                } else {
                    null
                }
            )
        }
    }

    fun clearNotice() {
        _uiState.update { it.copy(statusNotice = null) }
    }

    fun dismissSampleBanner() {
        _uiState.update { it.copy(noticeDismissed = true) }
    }

    fun toggleListening() {
        when (_uiState.value.voicePhase) {
            VoicePhase.LISTENING -> {
                voiceManager.stopListening()
                _uiState.update {
                    it.copy(voicePhase = VoicePhase.IDLE, micLevel = 0f, partialTranscript = "")
                }
            }
            VoicePhase.SPEAKING -> {
                stopAllVoice()
            }
            VoicePhase.IDLE -> {
                if (_uiState.value.isGeneratingVoice) {
                    stopAllVoice()
                    return
                }
                if (!checkMicPermission()) {
                    _uiState.update {
                        it.copy(
                            hasMicPermission = false,
                            statusNotice = "Mic allow karo taaki main aapki awaaz sun sakun."
                        )
                    }
                    return
                }
                _uiState.update { it.copy(hasMicPermission = true, statusNotice = null) }
                voiceManager.startListening()
            }
            VoicePhase.THINKING -> {
                stopAllVoice()
            }
        }
    }

    fun startListeningAfterPermission() {
        _uiState.update { it.copy(hasMicPermission = true, statusNotice = null) }
        voiceManager.startListening()
    }

    fun stopAllVoice() {
        activeVoiceJob?.cancel()
        activeVoiceJob = null
        geminiTtsEngine.stop()
        voiceManager.stopListening()
        voiceManager.stopSpeaking()
        _uiState.update {
            it.copy(
                voicePhase = VoicePhase.IDLE,
                isGeneratingVoice = false,
                micLevel = 0f,
                partialTranscript = "",
                speakingMessageId = null
            )
        }
    }

    fun sendUserMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty()) return

        stopAllVoice()

        val settings = _uiState.value.settings
        val userMessage = ChatMessage(
            id = messageIdGen.getAndIncrement(),
            isUser = true,
            hinglish = text,
            devanagari = text,
            mood = settings.mood,
            isSample = false
        )
        val userTurnCount = _uiState.value.messages.count { it.isUser }

        val commandResult = phoneControlManager.tryExecuteVoiceCommand(text)
        if (commandResult.handled) {
            handleCommandResult(
                userText = text,
                result = commandResult
            )
            return
        }

        _uiState.update { state ->
            state.copy(
                messages = state.messages + userMessage,
                voicePhase = VoicePhase.THINKING,
                partialTranscript = "",
                statusNotice = null
            )
        }

        viewModelScope.launch {
            try {
                val reply = if (settings.isCustomApiActive) {
                    customApiClient.generateReply(
                        apiKey = settings.customApiKey,
                        userMessage = text,
                        nickname = settings.nickname,
                        mood = settings.mood
                    )
                } else {
                    aiRepository.generateReply(
                        userMessage = text,
                        nickname = settings.nickname,
                        mood = settings.mood,
                        conversationCount = userTurnCount
                    )
                }
                val assistantMsg = ChatMessage(
                    id = messageIdGen.getAndIncrement(),
                    isUser = false,
                    hinglish = reply.hinglish,
                    devanagari = reply.devanagari,
                    mood = settings.mood,
                    isSample = false
                )

                _uiState.update { state ->
                    state.copy(
                        messages = state.messages + assistantMsg,
                        voicePhase = VoicePhase.IDLE
                    )
                }

                if (_uiState.value.settings.autoSpeak) {
                    speakMessage(assistantMsg)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI reply timed out", e)
                _uiState.update {
                    it.copy(
                        voicePhase = VoicePhase.IDLE,
                        statusNotice = "AI jawaab mein der ho gayi. Ek baar phir se koshish karo."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI reply failed", e)
                val friendly = friendlyAiError(e, settings.isCustomApiActive)
                _uiState.update {
                    it.copy(
                        voicePhase = VoicePhase.IDLE,
                        statusNotice = friendly
                    )
                }
            }
        }
    }

    private fun handleCommandResult(userText: String?, result: CommandExecutionResult) {
        val settings = _uiState.value.settings
        val newMessages = buildList {
            if (!userText.isNullOrBlank()) {
                add(
                    ChatMessage(
                        id = messageIdGen.getAndIncrement(),
                        isUser = true,
                        hinglish = userText,
                        devanagari = userText,
                        mood = settings.mood,
                        isSample = false
                    )
                )
            }
            val assistantMsg = ChatMessage(
                id = messageIdGen.getAndIncrement(),
                isUser = false,
                hinglish = result.hinglishReply,
                devanagari = result.devanagariReply,
                mood = settings.mood,
                isSample = false
            )
            add(assistantMsg)
        }
        val assistantMsg = newMessages.last()
        _uiState.update { state ->
            state.copy(
                messages = state.messages + newMessages,
                voicePhase = VoicePhase.IDLE,
                partialTranscript = "",
                statusNotice = null,
                isTorchOn = result.torchStateChanged ?: phoneControlManager.currentTorchState(),
                batteryPercent = phoneControlManager.currentBatteryPercent(),
                isCharging = phoneControlManager.isBatteryCharging()
            )
        }
        if (settings.autoSpeak) {
            speakMessage(assistantMsg)
        }
    }

    fun toggleTorch() {
        val target = !phoneControlManager.currentTorchState()
        val result = phoneControlManager.setTorch(target)
        handleCommandResult(userText = null, result = result)
    }

    fun volumeUp() {
        val result = phoneControlManager.nudgeVolume(AudioManager.ADJUST_RAISE)
        handleCommandResult(userText = null, result = result)
    }

    fun volumeDown() {
        val result = phoneControlManager.nudgeVolume(AudioManager.ADJUST_LOWER)
        handleCommandResult(userText = null, result = result)
    }

    fun openApp(key: String) {
        val result = phoneControlManager.openAppByKey(key)
        handleCommandResult(userText = null, result = result)
    }

    fun openSettingsPanel(panel: String) {
        val result = phoneControlManager.openSettingsPanel(panel)
        handleCommandResult(userText = null, result = result)
    }

    fun openAlarm() {
        val result = phoneControlManager.setAlarm(hour = null, minute = 0)
        handleCommandResult(userText = null, result = result)
    }

    fun askBatteryStatus() {
        val result = phoneControlManager.tryExecuteVoiceCommand("battery")
        handleCommandResult(userText = null, result = result)
    }

    fun refreshDeviceStatus() {
        _uiState.update {
            it.copy(
                hasMicPermission = checkMicPermission(),
                isTorchOn = phoneControlManager.currentTorchState(),
                isFlashAvailable = phoneControlManager.isFlashAvailable,
                batteryPercent = phoneControlManager.currentBatteryPercent(),
                isCharging = phoneControlManager.isBatteryCharging()
            )
        }
    }

    fun completeSetup() {
        val updated = _uiState.value.settings.copy(hasCompletedSetup = true)
        persistAndApply(updated)
        _uiState.update {
            it.copy(
                currentDestination = AppDestination.VOICE,
                hasMicPermission = checkMicPermission(),
                isFlashAvailable = phoneControlManager.isFlashAvailable,
                batteryPercent = phoneControlManager.currentBatteryPercent(),
                isCharging = phoneControlManager.isBatteryCharging()
            )
        }
        if (!hasSpokenInitialGreeting && updated.autoSpeak) {
            hasSpokenInitialGreeting = true
            speakMessage(firstGreetingMsg)
        }
    }

    fun openSetup() {
        refreshDeviceStatus()
        _uiState.update {
            it.copy(
                currentDestination = AppDestination.SETUP,
                apiKeyTestMessage = null,
                apiKeyTestSuccess = null
            )
        }
    }

    fun toggleUseCustomApiKey(enabled: Boolean) {
        audioCache.clear()
        _uiState.update { it.copy(apiKeyTestMessage = null, apiKeyTestSuccess = null) }
        updateSettings { it.copy(useCustomApiKey = enabled) }
    }

    fun saveCustomApiKey(key: String) {
        audioCache.clear()
        customApiClient.clearHistory()
        updateSettings { it.copy(customApiKey = key.trim()) }
    }

    fun clearCustomApiKey() {
        audioCache.clear()
        customApiClient.clearHistory()
        _uiState.update { it.copy(apiKeyTestMessage = null, apiKeyTestSuccess = null) }
        updateSettings { it.copy(customApiKey = "", useCustomApiKey = false) }
    }

    fun testCustomApiKey(key: String) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) {
            _uiState.update {
                it.copy(
                    isTestingApiKey = false,
                    apiKeyTestMessage = "Pehle API key dalein.",
                    apiKeyTestSuccess = false
                )
            }
            return
        }
        _uiState.update {
            it.copy(isTestingApiKey = true, apiKeyTestMessage = null, apiKeyTestSuccess = null)
        }
        viewModelScope.launch {
            val result = customApiClient.testApiKey(trimmed)
            result.fold(
                onSuccess = { msg ->
                    _uiState.update {
                        it.copy(
                            isTestingApiKey = false,
                            apiKeyTestMessage = msg,
                            apiKeyTestSuccess = true
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isTestingApiKey = false,
                            apiKeyTestMessage = err.localizedMessage ?: "API key test fail ho gaya.",
                            apiKeyTestSuccess = false
                        )
                    }
                }
            )
        }
    }

    fun speakMessage(message: ChatMessage) {
        val settings = _uiState.value.settings
        if (settings.useAiVoice) {
            speakWithGeminiAiVoice(
                cacheKey = "${message.id}_${settings.voicePersona.id}_${message.mood.id}_${settings.isCustomApiActive}",
                devanagariText = message.devanagari,
                hinglishText = message.hinglish,
                messageId = message.id,
                persona = settings.voicePersona,
                mood = message.mood
            )
        } else {
            speakWithDeviceFallback(
                devanagariText = message.devanagari,
                hinglishText = message.hinglish,
                messageId = message.id,
                persona = settings.voicePersona,
                notice = null
            )
        }
    }

    private fun speakWithDeviceFallback(
        devanagariText: String,
        hinglishText: String,
        messageId: Long?,
        persona: GirlVoicePersona,
        notice: String?,
        cancelActiveJob: Boolean = true
    ) {
        if (cancelActiveJob) {
            activeVoiceJob?.cancel()
            activeVoiceJob = null
        }
        geminiTtsEngine.stop()
        val utteranceText = if (_uiState.value.isHindiTtsAvailable) {
            devanagariText
        } else {
            hinglishText
        }
        val started = voiceManager.speak(
            text = utteranceText,
            utteranceId = if (messageId != null) "msg_$messageId" else "preview_${System.currentTimeMillis()}",
            persona = persona
        )
        _uiState.update {
            it.copy(
                voicePhase = if (started) VoicePhase.SPEAKING else VoicePhase.IDLE,
                isGeneratingVoice = false,
                speakingMessageId = if (started) messageId else null,
                statusNotice = notice
            )
        }
    }

    private fun speakWithGeminiAiVoice(
        cacheKey: String,
        devanagariText: String,
        hinglishText: String,
        messageId: Long?,
        persona: GirlVoicePersona,
        mood: AssistantMood
    ) {
        activeVoiceJob?.cancel()
        voiceManager.stopListening()
        voiceManager.stopSpeaking()
        geminiTtsEngine.stop()

        activeVoiceJob = viewModelScope.launch {
            try {
                val cached = audioCache[cacheKey]
                val audio = if (cached != null) {
                    cached
                } else {
                    _uiState.update {
                        it.copy(
                            voicePhase = VoicePhase.THINKING,
                            isGeneratingVoice = true,
                            speakingMessageId = messageId,
                            statusNotice = null
                        )
                    }
                    val activeSettings = _uiState.value.settings
                    val synthesized = if (activeSettings.isCustomApiActive) {
                        customApiClient.synthesizeSpeech(
                            apiKey = activeSettings.customApiKey,
                            devanagariText = devanagariText,
                            persona = persona,
                            mood = mood
                        )
                    } else {
                        geminiTtsEngine.synthesize(
                            devanagariText = devanagariText,
                            persona = persona,
                            mood = mood
                        )
                    }
                    // Keep cache compact (last 12 clips)
                    if (audioCache.size >= 12) {
                        val firstKey = audioCache.keys.firstOrNull()
                        if (firstKey != null) audioCache.remove(firstKey)
                    }
                    audioCache[cacheKey] = synthesized
                    synthesized
                }

                geminiTtsEngine.play(
                    audio = audio,
                    onStarted = {
                        _uiState.update {
                            it.copy(
                                voicePhase = VoicePhase.SPEAKING,
                                isGeneratingVoice = false,
                                speakingMessageId = messageId
                            )
                        }
                    },
                    onFinished = {
                        _uiState.update { state ->
                            state.copy(
                                voicePhase = if (state.voicePhase == VoicePhase.SPEAKING) VoicePhase.IDLE else state.voicePhase,
                                isGeneratingVoice = false,
                                speakingMessageId = null
                            )
                        }
                    }
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI girl voice generation timed out; falling back to device voice", e)
                speakWithDeviceFallback(
                    devanagariText = devanagariText,
                    hinglishText = hinglishText,
                    messageId = messageId,
                    persona = persona,
                    notice = "AI voice timeout hua, isliye phone ki Hindi voice se bol rahi hoon.",
                    cancelActiveJob = false
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI girl voice synthesis failed; falling back to device voice", e)
                val notice = friendlyAiError(
                    error = e,
                    usingCustomKey = _uiState.value.settings.isCustomApiActive,
                    isVoiceFallback = true
                )
                speakWithDeviceFallback(
                    devanagariText = devanagariText,
                    hinglishText = hinglishText,
                    messageId = messageId,
                    persona = persona,
                    notice = notice,
                    cancelActiveJob = false
                )
            }
        }
    }

    private fun friendlyAiError(
        error: Exception,
        usingCustomKey: Boolean,
        isVoiceFallback: Boolean = false
    ): String {
        val raw = error.localizedMessage.orEmpty().lowercase()
        val isAppCheckOrAuth = !usingCustomKey && (
            "app check" in raw ||
                "403" in raw ||
                "401" in raw ||
                "attestation" in raw ||
                "placeholder" in raw ||
                "permission" in raw ||
                "unauthenticated" in raw
            )
        return when {
            isAppCheckOrAuth && isVoiceFallback ->
                "Firebase App Check issue — phone ki Hindi voice se bol rahi hoon. Apni Gemini API Key lagao!"
            isAppCheckOrAuth ->
                "Firebase App Check ne sideloaded APK block kiya. Setup & API Key mein apni Gemini API key dalein."
            isVoiceFallback ->
                "AI voice busy thi — phone ki Hindi voice se bol rahi hoon."
            else ->
                error.localizedMessage ?: "Live AI reply failed. Please try again."
        }
    }

    fun clearConversation() {
        stopAllVoice()
        aiRepository.clearHistory()
        customApiClient.clearHistory()
        audioCache.clear()
        val settings = _uiState.value.settings
        val greeting = aiRepository.createGreeting(settings.nickname, settings.mood)
        val greetingMsg = ChatMessage(
            id = messageIdGen.getAndIncrement(),
            isUser = false,
            hinglish = greeting.hinglish,
            devanagari = greeting.devanagari,
            mood = settings.mood,
            isSample = false
        )
        _uiState.update {
            it.copy(
                messages = listOf(greetingMsg),
                statusNotice = null
            )
        }
        if (settings.autoSpeak) {
            speakMessage(greetingMsg)
        }
    }

    fun updateNickname(name: String) {
        updateSettings { it.copy(nickname = name.take(20)) }
    }

    fun selectMood(mood: AssistantMood, speakPreview: Boolean = true) {
        val updated = _uiState.value.settings.copy(
            mood = mood,
            pitch = mood.defaultPitch,
            speechRate = mood.defaultRate
        )
        persistAndApply(updated)

        if (speakPreview) {
            val preview = aiRepository.createGreeting(updated.nickname, mood)
            val msg = ChatMessage(
                id = messageIdGen.getAndIncrement(),
                isUser = false,
                hinglish = preview.hinglish,
                devanagari = preview.devanagari,
                mood = mood,
                isSample = false
            )
            _uiState.update { it.copy(messages = it.messages + msg) }
            if (updated.autoSpeak) {
                speakMessage(msg)
            }
        }
    }

    fun selectScriptMode(mode: ScriptMode) {
        updateSettings { it.copy(scriptMode = mode) }
    }

    fun selectVoicePersona(persona: GirlVoicePersona, speakIntro: Boolean = true) {
        val updated = _uiState.value.settings.copy(
            voicePersona = persona,
            pitch = persona.basePitch,
            speechRate = persona.baseRate,
            preferredVoiceName = null
        )
        persistAndApply(updated)

        if (speakIntro) {
            val (hinglish, devanagari) = persona.introLine(updated.nickname)
            val msg = ChatMessage(
                id = messageIdGen.getAndIncrement(),
                isUser = false,
                hinglish = hinglish,
                devanagari = devanagari,
                mood = updated.mood,
                isSample = false
            )
            _uiState.update { it.copy(messages = it.messages + msg) }
            speakMessage(msg)
        }
    }

    fun toggleUseAiVoice(enabled: Boolean) {
        updateSettings { it.copy(useAiVoice = enabled) }
    }

    fun updatePitch(pitch: Float) {
        updateSettings { it.copy(pitch = pitch.coerceIn(0.85f, 1.35f)) }
    }

    fun updateSpeechRate(rate: Float) {
        updateSettings { it.copy(speechRate = rate.coerceIn(0.75f, 1.20f)) }
    }

    fun toggleAutoSpeak(enabled: Boolean) {
        updateSettings { it.copy(autoSpeak = enabled) }
    }

    fun toggleDarkTheme(dark: Boolean) {
        updateSettings { it.copy(darkTheme = dark) }
    }

    fun selectVoice(voiceName: String?) {
        updateSettings { it.copy(preferredVoiceName = voiceName) }
    }

    fun previewVoice() {
        val settings = _uiState.value.settings
        val (hinglish, devanagari) = settings.voicePersona.introLine(settings.nickname)
        if (settings.useAiVoice) {
            speakWithGeminiAiVoice(
                cacheKey = "preview_${settings.voicePersona.id}_${settings.mood.id}_${settings.nickname.trim()}_${settings.isCustomApiActive}",
                devanagariText = devanagari,
                hinglishText = hinglish,
                messageId = null,
                persona = settings.voicePersona,
                mood = settings.mood
            )
        } else {
            val textToSpeak = if (_uiState.value.isHindiTtsAvailable) devanagari else hinglish
            val started = voiceManager.speak(
                text = textToSpeak,
                utteranceId = "preview_${System.currentTimeMillis()}",
                persona = settings.voicePersona
            )
            if (started) {
                _uiState.update { it.copy(voicePhase = VoicePhase.SPEAKING, speakingMessageId = null) }
            }
        }
    }

    private fun updateSettings(transform: (AssistantSettings) -> AssistantSettings) {
        val next = transform(_uiState.value.settings)
        persistAndApply(next)
    }

    private fun persistAndApply(settings: AssistantSettings) {
        prefsRepository.saveSettings(settings)
        val deviceLabel = voiceManager.updateVoiceTuning(
            pitch = settings.pitch,
            speechRate = settings.speechRate,
            preferredVoiceName = settings.preferredVoiceName,
            persona = settings.voicePersona
        )
        _uiState.update { state ->
            state.copy(
                settings = settings,
                activeVoiceLabel = if (settings.useAiVoice) {
                    "${settings.voicePersona.geminiVoiceName} (AI Girl Voice)"
                } else {
                    deviceLabel.ifBlank { state.activeVoiceLabel }
                }
            )
        }
    }

    private fun checkMicPermission(): Boolean {
        val granted = ContextCompat.checkSelfPermission(
            getApplication(),
            android.Manifest.permission.RECORD_AUDIO
        )
        return granted == PackageManager.PERMISSION_GRANTED
    }

    override fun onCleared() {
        super.onCleared()
        activeVoiceJob?.cancel()
        geminiTtsEngine.stop()
        voiceManager.release()
    }
}
