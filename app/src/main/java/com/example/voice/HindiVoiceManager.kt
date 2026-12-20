package com.example.voice

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.data.GirlVoicePersona
import com.example.data.VoiceOption
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.Executors

interface VoiceCallbacks {
    fun onTtsReady(
        isHindiAvailable: Boolean,
        voices: List<VoiceOption>,
        activeVoiceLabel: String
    )
    fun onSpeakingStarted(utteranceId: String)
    fun onSpeakingFinished(utteranceId: String)
    fun onSpeakingError(message: String)
    fun onListeningStarted()
    fun onRmsChanged(level: Float)
    fun onPartialResult(text: String)
    fun onFinalResult(text: String)
    fun onListeningError(message: String)
}

class HindiVoiceManager(
    context: Context,
    private val callbacks: VoiceCallbacks
) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioWorker = Executors.newSingleThreadExecutor()

    private var tts: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null
    private var isTtsInitialized = false
    private var speechRecognizer: SpeechRecognizer? = null
    private var installedHindiVoices: List<Voice> = emptyList()
    private var femaleHindiVoices: List<Voice> = emptyList()
    private var activeVoiceName: String? = null
    private var activePersona: GirlVoicePersona = GirlVoicePersona.ANANYA
    private var currentPitch: Float = GirlVoicePersona.ANANYA.basePitch
    private var currentRate: Float = GirlVoicePersona.ANANYA.baseRate

    private var pendingRawFile: File? = null
    private var pendingWarmFile: File? = null
    private var pendingUtteranceId: String? = null
    private var pendingTextFallback: String? = null
    private var pendingGeneration: Long = 0L

    val isSttAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(appContext)

    init {
        val preferredEngine = resolveGoogleTtsEngineIfAvailable()
        tts = if (preferredEngine != null) {
            TextToSpeech(appContext, this, preferredEngine)
        } else {
            TextToSpeech(appContext, this)
        }
    }

    private fun resolveGoogleTtsEngineIfAvailable(): String? {
        return try {
            val googleTtsPkg = "com.google.android.tts"
            appContext.packageManager.getPackageInfo(googleTtsPkg, PackageManager.GET_META_DATA)
            googleTtsPkg
        } catch (_: Exception) {
            null
        }
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            mainHandler.post {
                callbacks.onSpeakingError("Voice engine start nahi ho paaya.")
            }
            return
        }

        val engine = tts ?: return
        isTtsInitialized = true

        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                val id = utteranceId.orEmpty()
                if (!id.startsWith(SYNTH_PREFIX)) {
                    mainHandler.post { callbacks.onSpeakingStarted(id) }
                }
            }

            override fun onDone(utteranceId: String?) {
                val id = utteranceId.orEmpty()
                if (id.startsWith(SYNTH_PREFIX)) {
                    handleSynthesisComplete(id)
                } else {
                    mainHandler.post { callbacks.onSpeakingFinished(id) }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                val id = utteranceId.orEmpty()
                if (id.startsWith(SYNTH_PREFIX)) {
                    fallbackDirectSpeak(id)
                } else {
                    mainHandler.post { callbacks.onSpeakingFinished(id) }
                }
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                val id = utteranceId.orEmpty()
                if (id.startsWith(SYNTH_PREFIX)) {
                    fallbackDirectSpeak(id)
                } else {
                    mainHandler.post { callbacks.onSpeakingFinished(id) }
                }
            }
        })

        val hindiLocale = Locale("hi", "IN")
        val langResult = engine.setLanguage(hindiLocale)
        val isHindiAvailable = langResult != TextToSpeech.LANG_MISSING_DATA &&
            langResult != TextToSpeech.LANG_NOT_SUPPORTED

        val allVoices = engine.voices.orEmpty()
        installedHindiVoices = allVoices
            .filter { voice ->
                voice.locale.language.equals("hi", ignoreCase = true) ||
                    voice.name.contains("hin", ignoreCase = true)
            }
            // Prioritize natural female voices, highest quality, and HD online voices FIRST
            .sortedWith(
                compareByDescending<Voice> { isLikelyFemaleHindiVoice(it.name) }
                    .thenBy { isLikelyMaleHindiVoice(it.name) }
                    .thenByDescending { it.quality }
                    .thenByDescending { it.isNetworkConnectionRequired }
                    .thenBy { it.name }
            )

        femaleHindiVoices = installedHindiVoices.filter { !isLikelyMaleHindiVoice(it.name) }

        val options = installedHindiVoices.mapIndexed { idx, voice ->
            VoiceOption(
                name = voice.name,
                displayLabel = friendlyVoiceLabel(voice, idx),
                isHindi = true
            )
        }

        val selectedVoice = selectPreferredVoice(activeVoiceName, activePersona)
        if (selectedVoice != null) {
            engine.voice = selectedVoice
        }

        engine.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        engine.setPitch(currentPitch)
        engine.setSpeechRate(currentRate)

        val activeLabel = selectedVoice?.let { v ->
            val idx = installedHindiVoices.indexOf(v).coerceAtLeast(0)
            friendlyVoiceLabel(v, idx)
        } ?: if (isHindiAvailable) "Hindi Voice (hi-IN)" else "Default Voice"

        mainHandler.post {
            callbacks.onTtsReady(
                isHindiAvailable = isHindiAvailable,
                voices = options,
                activeVoiceLabel = activeLabel
            )
        }
    }

    fun updateVoiceTuning(
        pitch: Float,
        speechRate: Float,
        preferredVoiceName: String?,
        persona: GirlVoicePersona = activePersona
    ): String {
        // Keep pitch in a natural warm sweet range (never harsh/chipmunk)
        currentPitch = pitch.coerceIn(0.85f, 1.35f)
        currentRate = speechRate.coerceIn(0.75f, 1.20f)
        activeVoiceName = preferredVoiceName
        activePersona = persona

        val engine = tts
        if (engine != null && isTtsInitialized) {
            engine.setPitch(currentPitch)
            engine.setSpeechRate(currentRate)
            val chosen = selectPreferredVoice(preferredVoiceName, persona)
            if (chosen != null) {
                engine.voice = chosen
                val idx = installedHindiVoices.indexOf(chosen).coerceAtLeast(0)
                return friendlyVoiceLabel(chosen, idx)
            }
        }
        return if (installedHindiVoices.isNotEmpty()) {
            friendlyVoiceLabel(installedHindiVoices.first(), 0)
        } else {
            "Hindi Voice (hi-IN)"
        }
    }

    /**
     * Synthesizes the entire Hindi sentence in one smooth, flowing pass (no choppy clause cuts),
     * softens harsh metallic TTS frequencies with WarmVoiceFilter, and plays smoothly via MediaPlayer.
     * Falls back seamlessly to direct TTS playback if file synthesis isn't supported.
     */
    fun speak(
        text: String,
        utteranceId: String = UUID.randomUUID().toString(),
        persona: GirlVoicePersona = activePersona
    ): Boolean {
        val engine = tts
        if (engine == null || !isTtsInitialized) {
            callbacks.onSpeakingError("Awaaz taiyaar ho rahi hai, ek pal ruko.")
            return false
        }

        val smoothText = polishForNaturalHindiDelivery(text)
        if (smoothText.isBlank()) return false

        stopListening()
        stopMediaPlayerOnly()
        activePersona = persona

        selectPreferredVoice(activeVoiceName, persona)?.let { engine.voice = it }
        engine.setPitch(currentPitch)
        engine.setSpeechRate(currentRate)

        val generation = ++pendingGeneration
        val synthId = "${SYNTH_PREFIX}${generation}"
        val rawFile = File(appContext.cacheDir, "pyaari_raw_$generation.wav")
        val warmFile = File(appContext.cacheDir, "pyaari_warm_$generation.wav")

        val oldRaw = pendingRawFile
        val oldWarm = pendingWarmFile
        pendingRawFile = rawFile
        pendingWarmFile = warmFile
        pendingUtteranceId = utteranceId
        pendingTextFallback = smoothText

        // Clean up previous synthesis files asynchronously
        if (oldRaw != null || oldWarm != null) {
            audioWorker.execute {
                oldRaw?.delete()
                oldWarm?.delete()
            }
        }

        // Tell UI we started preparing/speaking immediately so the glowing orb responds right away
        mainHandler.post { callbacks.onSpeakingStarted(utteranceId) }

        val result = try {
            engine.synthesizeToFile(smoothText, null, rawFile, synthId)
        } catch (_: Exception) {
            TextToSpeech.ERROR
        }

        if (result != TextToSpeech.SUCCESS) {
            return engine.speak(smoothText, TextToSpeech.QUEUE_FLUSH, null, utteranceId) ==
                TextToSpeech.SUCCESS
        }
        return true
    }

    private fun handleSynthesisComplete(synthId: String) {
        val gen = synthId.removePrefix(SYNTH_PREFIX).toLongOrNull() ?: return
        if (gen != pendingGeneration) return

        val rawFile = pendingRawFile ?: return
        val warmFile = pendingWarmFile ?: return
        val utteranceId = pendingUtteranceId ?: synthId
        val softness = activePersona.warmthSoftness

        audioWorker.execute {
            val filteredOk = WarmVoiceFilter.applyWarmth(rawFile, warmFile, softness)
            val fileToPlay = when {
                filteredOk && warmFile.exists() && warmFile.length() > 44L -> {
                    rawFile.delete()
                    warmFile
                }
                rawFile.exists() && rawFile.length() > 44L -> rawFile
                else -> null
            }

            mainHandler.post {
                if (gen != pendingGeneration) {
                    fileToPlay?.delete()
                    return@post
                }
                if (fileToPlay != null) {
                    playWavFile(fileToPlay, utteranceId, gen)
                } else {
                    fallbackDirectSpeak(synthId)
                }
            }
        }
    }

    private fun playWavFile(file: File, utteranceId: String, generation: Long) {
        try {
            stopMediaPlayerOnly()
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    if (generation == pendingGeneration) {
                        stopMediaPlayerOnly()
                        callbacks.onSpeakingFinished(utteranceId)
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (generation == pendingGeneration) {
                        stopMediaPlayerOnly()
                        callbacks.onSpeakingFinished(utteranceId)
                    }
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = player
        } catch (_: Exception) {
            fallbackDirectSpeak("${SYNTH_PREFIX}$generation")
        }
    }

    private fun fallbackDirectSpeak(synthId: String) {
        val gen = synthId.removePrefix(SYNTH_PREFIX).toLongOrNull()
        if (gen != null && gen != pendingGeneration) return

        val engine = tts
        val text = pendingTextFallback
        val utteranceId = pendingUtteranceId ?: synthId
        if (engine != null && !text.isNullOrBlank()) {
            mainHandler.post {
                engine.setPitch(currentPitch)
                engine.setSpeechRate(currentRate)
                val ok = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
                if (ok != TextToSpeech.SUCCESS) {
                    callbacks.onSpeakingFinished(utteranceId)
                }
            }
        } else {
            mainHandler.post { callbacks.onSpeakingFinished(utteranceId) }
        }
    }

    fun stopSpeaking() {
        pendingGeneration++
        pendingTextFallback = null
        stopMediaPlayerOnly()
        tts?.stop()
    }

    private fun stopMediaPlayerOnly() {
        try {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        } catch (_: Exception) {
            // Ignore release errors
        } finally {
            mediaPlayer = null
        }
    }

    fun startListening() {
        stopSpeaking()
        if (!isSttAvailable) {
            callbacks.onListeningError("Is device par voice recognition uplabdh nahi hai. Neeche likh kar baat karo.")
            return
        }

        mainHandler.post {
            try {
                if (speechRecognizer == null) {
                    speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                        setRecognitionListener(createRecognitionListener())
                    }
                } else {
                    speechRecognizer?.cancel()
                }

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                speechRecognizer?.startListening(intent)
            } catch (_: SecurityException) {
                callbacks.onListeningError("Mic permission nahi mili. Settings ya prompt se allow karo.")
            } catch (_: Exception) {
                callbacks.onListeningError("Mic start nahi ho paaya. Aap likh kar bhi baat kar sakte ho!")
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
            } catch (_: Exception) {
                // Ignore recognizer teardown exceptions
            }
        }
    }

    fun release() {
        pendingGeneration++
        stopMediaPlayerOnly()
        mainHandler.post {
            try {
                speechRecognizer?.destroy()
            } catch (_: Exception) {
                // Ignore
            }
            speechRecognizer = null
        }
        tts?.stop()
        tts?.shutdown()
        tts = null
        isTtsInitialized = false
        audioWorker.shutdownNow()
    }

    /**
     * Light text cleanup so Hindi TTS flows gently without reading stray symbols/emojis.
     */
    private fun polishForNaturalHindiDelivery(text: String): String {
        return text
            .replace("...", ", ")
            .replace("…", ", ")
            .replace("•", " ")
            .replace(Regex("[\\uD83C-\\uDBFF\\uDC00-\\uDFFF]+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun selectPreferredVoice(preferredName: String?, persona: GirlVoicePersona): Voice? {
        if (!preferredName.isNullOrBlank()) {
            installedHindiVoices.firstOrNull { it.name == preferredName }?.let { return it }
        }
        val pool = if (femaleHindiVoices.isNotEmpty()) femaleHindiVoices else installedHindiVoices
        if (pool.isEmpty()) return null
        return pool[persona.preferredFemaleIndex % pool.size]
    }

    private fun isLikelyFemaleHindiVoice(name: String): Boolean {
        val lower = name.lowercase(Locale.ROOT)
        // Google TTS Hindi female voices are typically hia, hic, hie; hib/hid are often male
        return lower.contains("hie") ||
            lower.contains("hic") ||
            lower.contains("hia") ||
            lower.contains("female") ||
            lower.contains("woman") ||
            lower.contains("sfg")
    }

    private fun isLikelyMaleHindiVoice(name: String): Boolean {
        val lower = name.lowercase(Locale.ROOT)
        return lower.contains("hib") ||
            lower.contains("hid") ||
            (lower.contains("male") && !lower.contains("female")) ||
            lower.contains("man")
    }

    private fun friendlyVoiceLabel(voice: Voice, index: Int): String {
        val quality = when {
            voice.isNetworkConnectionRequired && voice.quality >= Voice.QUALITY_HIGH -> "HD Studio"
            voice.isNetworkConnectionRequired -> "HD Online"
            voice.quality >= Voice.QUALITY_HIGH -> "High Quality"
            else -> "Standard"
        }
        val hint = when {
            isLikelyFemaleHindiVoice(voice.name) -> "Girl Voice"
            isLikelyMaleHindiVoice(voice.name) -> "Voice"
            else -> "Hindi Voice"
        }
        return "$hint ${index + 1} ($quality)"
    }

    private fun createRecognitionListener(): RecognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            callbacks.onListeningStarted()
        }

        override fun onBeginningOfSpeech() = Unit

        override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            callbacks.onRmsChanged(normalized)
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            callbacks.onRmsChanged(0f)
        }

        override fun onError(error: Int) {
            val message = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                    "Kuch sunai nahi diya Sir, ek baar phir se bolo."
                SpeechRecognizer.ERROR_AUDIO ->
                    "Audio record nahi ho paaya. Phir try karo."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                    "Mic permission chahiye baat sunne ke liye."
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                    "Voice recognition ke liye internet chahiye, ya neeche likh kar baat karo."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                    "Mic abhi busy hai, ek pal baad try karo."
                else ->
                    "Voice sunne mein dikkat aayi. Aap likh kar bhi baat kar sakte ho!"
            }
            callbacks.onListeningError(message)
        }

        override fun onResults(results: Bundle?) {
            val spoken = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                callbacks.onFinalResult(spoken)
            } else {
                callbacks.onListeningError("Dobara pyaar se bolo na, suna nahi.")
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (partial.isNotEmpty()) {
                callbacks.onPartialResult(partial)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private companion object {
        const val SYNTH_PREFIX = "warm_synth_"
    }
}
