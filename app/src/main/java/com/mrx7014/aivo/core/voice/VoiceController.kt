package com.mrx7014.aivo.core.voice

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognitionService
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList

enum class VoiceListeningPhase {
    IDLE,
    LISTENING,
    PROCESSING,
    ERROR
}

enum class VoiceErrorType {
    SPEECH_UNAVAILABLE,
    PERMISSION_REQUIRED,
    NO_MATCH,
    AUDIO_ERROR,
    NETWORK_ERROR,
    SERVER_ERROR,
    RECOGNIZER_BUSY,
    TTS_INIT_FAILED,
    TTS_SPEAK_FAILED,
    TTS_ARABIC_VOICE_MISSING,
    TTS_LANGUAGE_MISSING,
    UNKNOWN
}

data class RecognitionEngineOption(
    val componentName: String,
    val label: String,
    val packageName: String,
    val isGoogle: Boolean
)

data class VoiceState(
    val phase: VoiceListeningPhase = VoiceListeningPhase.IDLE,
    val isListening: Boolean = false,
    val isProcessing: Boolean = false,
    val rmsLevel: Float = 0f,
    val partialTranscript: String = "",
    val speakingMessageId: String? = null,
    val missingTtsLanguage: String? = null,
    val errorType: VoiceErrorType? = null
)

private data class QueuedTtsChunk(
    val messageId: String,
    val utteranceId: String,
    val text: String,
    val locale: Locale,
    val isArabic: Boolean
)

/**
 * Manages on-device Android SpeechRecognizer (STT) and TextToSpeech (TTS)
 * for Arabic and English voice input and spoken replies.
 */
class VoiceController(
    private val context: Context,
    private val onFinalTranscript: (String) -> Unit,
    private val onTtsFinished: (messageId: String) -> Unit = {},
    private val onTtsFailed: (messageId: String, error: VoiceErrorType) -> Unit = { _, _ -> },
    private val onRecognitionError: (error: VoiceErrorType) -> Unit = {}
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val _state = MutableStateFlow(VoiceState())
    val state: StateFlow<VoiceState> = _state.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var activeRecognitionTag: String = "en-US"
    private var waitingForFinalAfterStop = false
    private var latestPartialText = ""
    private var stopTimeoutRunnable: Runnable? = null

    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false
    private var ttsInitFailed = false
    private var pendingSpeech: Pair<String, String>? = null

    private val ttsQueue = CopyOnWriteArrayList<QueuedTtsChunk>()
    private var activeTtsMessageId: String? = null
    private var activeTtsIndex: Int = -1

    init {
        initTts()
    }

    private fun initTts() {
        ttsReady = false
        ttsInitFailed = false
        runCatching {
            textToSpeech = TextToSpeech(context.applicationContext) { status ->
                mainHandler.post {
                    if (status == TextToSpeech.SUCCESS) {
                        ttsReady = true
                        ttsInitFailed = false
                        attachUtteranceListener()
                        pendingSpeech?.let { (id, markdown) ->
                            pendingSpeech = null
                            speakInternal(id, markdown)
                        }
                    } else {
                        ttsReady = false
                        ttsInitFailed = true
                        val hadPending = pendingSpeech != null
                        pendingSpeech = null
                        if (hadPending) {
                            _state.update {
                                it.copy(
                                    speakingMessageId = null,
                                    errorType = VoiceErrorType.TTS_INIT_FAILED
                                )
                            }
                        }
                    }
                }
            }
        }.onFailure {
            ttsReady = false
            ttsInitFailed = true
        }
    }

    private fun attachUtteranceListener() {
        textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                val msgId = activeTtsMessageId ?: return
                mainHandler.post {
                    _state.update { it.copy(speakingMessageId = msgId) }
                }
            }

            override fun onDone(utteranceId: String?) {
                mainHandler.post {
                    advanceTtsQueue(expectedUtteranceId = utteranceId)
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                mainHandler.post {
                    handleTtsPlaybackError(expectedUtteranceId = utteranceId)
                }
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                mainHandler.post {
                    handleTtsPlaybackError(expectedUtteranceId = utteranceId)
                }
            }
        })
    }

    fun isSpeechRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(context) || discoverRecognitionEngines(context).isNotEmpty()

    /**
     * Starts voice dictation. Prefers Google's recognition service when installed unless
     * [preferredEngineComponent] specifies an explicit user selection.
     */
    fun startListening(
        voiceLanguageSetting: String,
        appLocale: Locale,
        preferredEngineComponent: String = ""
    ) {
        if (!isSpeechRecognitionAvailable()) {
            _state.update {
                it.copy(
                    phase = VoiceListeningPhase.ERROR,
                    isListening = false,
                    isProcessing = false,
                    errorType = VoiceErrorType.SPEECH_UNAVAILABLE
                )
            }
            return
        }

        stopSpeaking()
        cancelListening()

        val recognizer = createPreferredSpeechRecognizer(context, preferredEngineComponent)
        if (recognizer == null) {
            _state.update {
                it.copy(
                    phase = VoiceListeningPhase.ERROR,
                    isListening = false,
                    isProcessing = false,
                    errorType = VoiceErrorType.SPEECH_UNAVAILABLE
                )
            }
            return
        }

        speechRecognizer = recognizer
        waitingForFinalAfterStop = false
        latestPartialText = ""
        val langTag = VoiceLanguageDetector.resolveRecognitionLanguageTag(voiceLanguageSetting, appLocale)
        activeRecognitionTag = langTag

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _state.update {
                    it.copy(
                        phase = VoiceListeningPhase.LISTENING,
                        isListening = true,
                        isProcessing = false,
                        rmsLevel = 0.08f,
                        partialTranscript = "",
                        errorType = null
                    )
                }
            }

            override fun onBeginningOfSpeech() = Unit

            override fun onRmsChanged(rmsdB: Float) {
                // Android SpeechRecognizer typically reports rmsdB in [-2f, 10f]
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                val smoothed = _state.value.rmsLevel * 0.45f + normalized * 0.55f
                _state.update { it.copy(rmsLevel = smoothed) }
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                if (_state.value.phase == VoiceListeningPhase.LISTENING) {
                    _state.update {
                        it.copy(
                            phase = VoiceListeningPhase.PROCESSING,
                            isListening = false,
                            isProcessing = true,
                            rmsLevel = 0f
                        )
                    }
                }
            }

            override fun onError(error: Int) {
                clearStopTimeout()
                val hadManualStop = waitingForFinalAfterStop
                waitingForFinalAfterStop = false
                val fallbackPartial = latestPartialText.trim()
                latestPartialText = ""
                destroyRecognizerQuietly()

                // If user tapped Done and engine returned NO_MATCH/TIMEOUT despite live partial words,
                // keep the spoken partial transcript instead of dropping what they said!
                if (hadManualStop && fallbackPartial.isNotEmpty() &&
                    (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
                ) {
                    _state.update {
                        it.copy(
                            phase = VoiceListeningPhase.IDLE,
                            isListening = false,
                            isProcessing = false,
                            rmsLevel = 0f,
                            partialTranscript = "",
                            errorType = null
                        )
                    }
                    onFinalTranscript(fallbackPartial)
                    return
                }

                if (error == SpeechRecognizer.ERROR_CLIENT && hadManualStop) {
                    _state.update {
                        it.copy(
                            phase = VoiceListeningPhase.IDLE,
                            isListening = false,
                            isProcessing = false,
                            rmsLevel = 0f,
                            partialTranscript = ""
                        )
                    }
                    return
                }

                val mappedError = mapRecognitionError(error)
                _state.update {
                    it.copy(
                        phase = VoiceListeningPhase.ERROR,
                        isListening = false,
                        isProcessing = false,
                        rmsLevel = 0f,
                        partialTranscript = "",
                        errorType = mappedError
                    )
                }
                onRecognitionError(mappedError)
            }

            override fun onResults(results: Bundle?) {
                clearStopTimeout()
                waitingForFinalAfterStop = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val best = VoiceLanguageDetector.selectBestRecognitionCandidate(matches, activeRecognitionTag)
                    .ifBlank { latestPartialText.trim() }
                latestPartialText = ""
                destroyRecognizerQuietly()

                _state.update {
                    it.copy(
                        phase = VoiceListeningPhase.IDLE,
                        isListening = false,
                        isProcessing = false,
                        rmsLevel = 0f,
                        partialTranscript = "",
                        errorType = null
                    )
                }
                if (best.isNotEmpty()) {
                    onFinalTranscript(best)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val partial = VoiceLanguageDetector.selectBestRecognitionCandidate(matches, activeRecognitionTag)
                if (partial.isNotBlank()) {
                    latestPartialText = partial
                    _state.update { it.copy(partialTranscript = partial) }
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            // Generous silence timeout hints (some engines ignore these, others honor them)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2_500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2_000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 4_000L)
        }

        _state.update {
            it.copy(
                phase = VoiceListeningPhase.LISTENING,
                isListening = true,
                isProcessing = false,
                rmsLevel = 0.05f,
                partialTranscript = "",
                errorType = null
            )
        }
        runCatching {
            recognizer.startListening(intent)
        }.onFailure {
            destroyRecognizerQuietly()
            _state.update {
                it.copy(
                    phase = VoiceListeningPhase.ERROR,
                    isListening = false,
                    isProcessing = false,
                    rmsLevel = 0f,
                    errorType = VoiceErrorType.AUDIO_ERROR
                )
            }
        }
    }

    /**
     * Manual "Done" stop: stops recording and WAITS for `onResults` / `onError` before destroying
     * the recognizer so the final spoken Arabic/English words are never discarded.
     */
    fun finishListening() {
        val recognizer = speechRecognizer
        if (recognizer == null) {
            _state.update {
                it.copy(
                    phase = VoiceListeningPhase.IDLE,
                    isListening = false,
                    isProcessing = false,
                    rmsLevel = 0f
                )
            }
            return
        }
        if (waitingForFinalAfterStop) return

        waitingForFinalAfterStop = true
        _state.update {
            it.copy(
                phase = VoiceListeningPhase.PROCESSING,
                isListening = false,
                isProcessing = true,
                rmsLevel = 0f
            )
        }

        runCatching { recognizer.stopListening() }.onFailure {
            val fallback = latestPartialText.trim()
            latestPartialText = ""
            waitingForFinalAfterStop = false
            destroyRecognizerQuietly()
            _state.update {
                it.copy(
                    phase = VoiceListeningPhase.IDLE,
                    isListening = false,
                    isProcessing = false,
                    partialTranscript = ""
                )
            }
            if (fallback.isNotEmpty()) onFinalTranscript(fallback)
            return
        }

        // Safety fallback in case a vendor recognition engine never delivers onResults/onError
        clearStopTimeout()
        val timeout = Runnable {
            if (waitingForFinalAfterStop) {
                waitingForFinalAfterStop = false
                val fallback = latestPartialText.trim()
                latestPartialText = ""
                destroyRecognizerQuietly()
                _state.update {
                    it.copy(
                        phase = VoiceListeningPhase.IDLE,
                        isListening = false,
                        isProcessing = false,
                        rmsLevel = 0f,
                        partialTranscript = ""
                    )
                }
                if (fallback.isNotEmpty()) {
                    onFinalTranscript(fallback)
                }
            }
        }
        stopTimeoutRunnable = timeout
        mainHandler.postDelayed(timeout, 5_500L)
    }

    /**
     * Explicit "Cancel": immediately cancels and destroys the recognizer, discarding partial input.
     */
    fun cancelListening() {
        clearStopTimeout()
        waitingForFinalAfterStop = false
        latestPartialText = ""
        runCatching { speechRecognizer?.cancel() }
        destroyRecognizerQuietly()
        _state.update {
            it.copy(
                phase = VoiceListeningPhase.IDLE,
                isListening = false,
                isProcessing = false,
                rmsLevel = 0f,
                partialTranscript = "",
                errorType = null
            )
        }
    }

    /** Backward-compatible alias that safely finishes listening without discarding results. */
    fun stopListening() {
        finishListening()
    }

    private fun destroyRecognizerQuietly() {
        val current = speechRecognizer
        speechRecognizer = null
        runCatching { current?.destroy() }
    }

    private fun clearStopTimeout() {
        stopTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        stopTimeoutRunnable = null
    }

    /**
     * Speaks a chat message aloud. Language is ALWAYS detected from the message text itself
     * (never forced by the voice input language setting), with per-segment language switching
     * for mixed Arabic/English replies and automatic chunking within [TextToSpeech.getMaxSpeechInputLength].
     */
    fun speak(messageId: String, markdownText: String) {
        // Never allow microphone to run while TTS speaks so the app cannot hear itself
        if (speechRecognizer != null || _state.value.isListening || _state.value.isProcessing) {
            cancelListening()
        }
        val clean = VoiceLanguageDetector.toPlainSpeechText(markdownText)
        if (clean.isBlank()) {
            onTtsFinished(messageId)
            return
        }

        _state.update { it.copy(errorType = null, missingTtsLanguage = null) }

        if (ttsInitFailed) {
            // Retry init once, then surface error if still failing
            pendingSpeech = messageId to clean
            initTts()
            return
        }
        if (!ttsReady) {
            pendingSpeech = messageId to clean
            return
        }
        speakInternal(messageId, clean)
    }

    private fun speakInternal(messageId: String, cleanText: String) {
        val tts = textToSpeech
        if (tts == null || !ttsReady) {
            _state.update {
                it.copy(
                    speakingMessageId = null,
                    errorType = VoiceErrorType.TTS_INIT_FAILED
                )
            }
            onTtsFailed(messageId, VoiceErrorType.TTS_INIT_FAILED)
            return
        }

        val segments = VoiceLanguageDetector.splitIntoLanguageSegments(cleanText)
        if (segments.isEmpty()) {
            onTtsFinished(messageId)
            return
        }

        // Verify Arabic voice availability BEFORE speaking if the reply contains Arabic text.
        // Never fall back to English for Arabic text!
        val hasArabic = segments.any { it.isArabic }
        val resolvedArabicLocale = if (hasArabic) resolveAvailableArabicLocale(tts) else null
        if (hasArabic && resolvedArabicLocale == null) {
            stopSpeaking()
            _state.update {
                it.copy(
                    speakingMessageId = null,
                    missingTtsLanguage = "ar",
                    errorType = VoiceErrorType.TTS_ARABIC_VOICE_MISSING
                )
            }
            onTtsFailed(messageId, VoiceErrorType.TTS_ARABIC_VOICE_MISSING)
            return
        }

        val hasEnglish = segments.any { !it.isArabic }
        val resolvedEnglishLocale = if (hasEnglish) resolveAvailableEnglishLocale(tts) else null
        if (hasEnglish && resolvedEnglishLocale == null && !hasArabic) {
            stopSpeaking()
            _state.update {
                it.copy(
                    speakingMessageId = null,
                    missingTtsLanguage = "en",
                    errorType = VoiceErrorType.TTS_LANGUAGE_MISSING
                )
            }
            onTtsFailed(messageId, VoiceErrorType.TTS_LANGUAGE_MISSING)
            return
        }

        val maxChunkLen = runCatching { TextToSpeech.getMaxSpeechInputLength() }
            .getOrDefault(3500)
            .coerceIn(500, 3800)

        val chunks = mutableListOf<QueuedTtsChunk>()
        var seq = 0
        for (segment in segments) {
            val targetLocale = if (segment.isArabic) {
                resolvedArabicLocale!!
            } else {
                resolvedEnglishLocale ?: resolvedArabicLocale ?: Locale.US
            }
            val splitParts = VoiceLanguageDetector.chunkTextForTts(segment.text, maxChunkLen)
            for (part in splitParts) {
                chunks.add(
                    QueuedTtsChunk(
                        messageId = messageId,
                        utteranceId = "${messageId}_seg_${seq++}",
                        text = part,
                        locale = targetLocale,
                        isArabic = segment.isArabic
                    )
                )
            }
        }
        if (chunks.isEmpty()) {
            onTtsFinished(messageId)
            return
        }

        runCatching { tts.stop() }
        ttsQueue.clear()
        ttsQueue.addAll(chunks)
        activeTtsMessageId = messageId
        activeTtsIndex = 0
        _state.update {
            it.copy(
                speakingMessageId = messageId,
                missingTtsLanguage = null,
                errorType = null
            )
        }
        speakChunkAt(0)
    }

    private fun speakChunkAt(index: Int) {
        val tts = textToSpeech
        val chunk = ttsQueue.getOrNull(index)
        if (tts == null || chunk == null) {
            finishTtsPlayback(notifyCompleted = true)
            return
        }

        val langRes = runCatching { tts.setLanguage(chunk.locale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        if (langRes == TextToSpeech.LANG_MISSING_DATA || langRes == TextToSpeech.LANG_NOT_SUPPORTED) {
            if (chunk.isArabic) {
                val msgId = chunk.messageId
                finishTtsPlayback(notifyCompleted = false)
                _state.update {
                    it.copy(
                        missingTtsLanguage = "ar",
                        errorType = VoiceErrorType.TTS_ARABIC_VOICE_MISSING
                    )
                }
                onTtsFailed(msgId, VoiceErrorType.TTS_ARABIC_VOICE_MISSING)
                return
            }
        }

        val speakResult = runCatching {
            tts.speak(chunk.text, TextToSpeech.QUEUE_FLUSH, null, chunk.utteranceId)
        }.getOrDefault(TextToSpeech.ERROR)

        if (speakResult == TextToSpeech.ERROR) {
            val msgId = chunk.messageId
            finishTtsPlayback(notifyCompleted = false)
            _state.update { it.copy(errorType = VoiceErrorType.TTS_SPEAK_FAILED) }
            onTtsFailed(msgId, VoiceErrorType.TTS_SPEAK_FAILED)
        }
    }

    private fun advanceTtsQueue(expectedUtteranceId: String?) {
        val current = ttsQueue.getOrNull(activeTtsIndex) ?: return
        if (expectedUtteranceId != null && current.utteranceId != expectedUtteranceId) return
        val next = activeTtsIndex + 1
        if (next < ttsQueue.size) {
            activeTtsIndex = next
            speakChunkAt(next)
        } else {
            finishTtsPlayback(notifyCompleted = true)
        }
    }

    private fun handleTtsPlaybackError(expectedUtteranceId: String?) {
        val current = ttsQueue.getOrNull(activeTtsIndex)
        if (expectedUtteranceId != null && current != null && current.utteranceId != expectedUtteranceId) return
        val failedMsgId = current?.messageId ?: activeTtsMessageId
        finishTtsPlayback(notifyCompleted = false)
        _state.update { it.copy(errorType = VoiceErrorType.TTS_SPEAK_FAILED) }
        if (failedMsgId != null) {
            onTtsFailed(failedMsgId, VoiceErrorType.TTS_SPEAK_FAILED)
        }
    }

    private fun finishTtsPlayback(notifyCompleted: Boolean = false) {
        val completedId = activeTtsMessageId
        ttsQueue.clear()
        activeTtsMessageId = null
        activeTtsIndex = -1
        _state.update { it.copy(speakingMessageId = null) }
        if (notifyCompleted && completedId != null) {
            onTtsFinished(completedId)
        }
    }

    private fun resolveAvailableArabicLocale(tts: TextToSpeech): Locale? {
        val candidates = listOf(
            Locale.forLanguageTag("ar-EG"),
            Locale.forLanguageTag("ar-SA"),
            Locale.forLanguageTag("ar")
        )
        for (loc in candidates) {
            val status = runCatching { tts.isLanguageAvailable(loc) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (status >= TextToSpeech.LANG_AVAILABLE) return loc
        }
        // Check installed voices directly in case device exposes a regional Arabic voice
        val installedVoice = runCatching {
            tts.voices?.firstOrNull { voice ->
                voice.locale.language.equals("ar", ignoreCase = true) &&
                    !voice.isNetworkConnectionRequired
            } ?: tts.voices?.firstOrNull { voice ->
                voice.locale.language.equals("ar", ignoreCase = true)
            }
        }.getOrNull()
        if (installedVoice != null) {
            val status = runCatching { tts.isLanguageAvailable(installedVoice.locale) }
                .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (status >= TextToSpeech.LANG_AVAILABLE) return installedVoice.locale
        }
        return null
    }

    private fun resolveAvailableEnglishLocale(tts: TextToSpeech): Locale? {
        val candidates = listOf(Locale.US, Locale.UK, Locale.ENGLISH)
        for (loc in candidates) {
            val status = runCatching { tts.isLanguageAvailable(loc) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (status >= TextToSpeech.LANG_AVAILABLE) return loc
        }
        return null
    }

    fun stopSpeaking() {
        pendingSpeech = null
        runCatching { textToSpeech?.stop() }
        finishTtsPlayback()
    }

    fun clearError() {
        _state.update {
            it.copy(
                errorType = null,
                missingTtsLanguage = null,
                phase = if (it.phase == VoiceListeningPhase.ERROR) VoiceListeningPhase.IDLE else it.phase
            )
        }
    }

    fun release() {
        cancelListening()
        stopSpeaking()
        runCatching { textToSpeech?.shutdown() }
        textToSpeech = null
        ttsReady = false
    }

    companion object {
        private val GOOGLE_RECOGNITION_PACKAGES = setOf(
            "com.google.android.as",
            "com.google.android.googlequicksearchbox",
            "com.google.android.tts"
        )

        fun discoverRecognitionEngines(context: Context): List<RecognitionEngineOption> {
            val pm = context.packageManager
            val intent = Intent(RecognitionService.SERVICE_INTERFACE)
            val resolved = runCatching {
                @Suppress("DEPRECATION")
                pm.queryIntentServices(intent, 0)
            }.getOrDefault(emptyList())

            return resolved.mapNotNull { info ->
                val svc = info.serviceInfo ?: return@mapNotNull null
                val comp = ComponentName(svc.packageName, svc.name).flattenToShortString()
                val label = runCatching { info.loadLabel(pm).toString() }
                    .getOrDefault(svc.packageName)
                    .ifBlank { svc.packageName }
                val isGoogle = svc.packageName in GOOGLE_RECOGNITION_PACKAGES ||
                    svc.packageName.contains("google", ignoreCase = true)
                RecognitionEngineOption(
                    componentName = comp,
                    label = label,
                    packageName = svc.packageName,
                    isGoogle = isGoogle
                )
            }
                .distinctBy { it.componentName }
                .sortedWith(compareByDescending<RecognitionEngineOption> { it.isGoogle }.thenBy { it.label })
        }

        private fun createPreferredSpeechRecognizer(
            context: Context,
            preferredComponent: String
        ): SpeechRecognizer? {
            if (preferredComponent.isNotBlank()) {
                val explicit = ComponentName.unflattenFromString(preferredComponent)
                if (explicit != null) {
                    val rec = runCatching { SpeechRecognizer.createSpeechRecognizer(context, explicit) }.getOrNull()
                    if (rec != null) return rec
                }
            }
            val engines = discoverRecognitionEngines(context)
            val googleEngine = engines.firstOrNull { it.isGoogle }
            if (googleEngine != null) {
                val comp = ComponentName.unflattenFromString(googleEngine.componentName)
                if (comp != null) {
                    val rec = runCatching { SpeechRecognizer.createSpeechRecognizer(context, comp) }.getOrNull()
                    if (rec != null) return rec
                }
            }
            return runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        }

        fun mapRecognitionError(error: Int): VoiceErrorType = when (error) {
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> VoiceErrorType.PERMISSION_REQUIRED
            SpeechRecognizer.ERROR_NO_MATCH,
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> VoiceErrorType.NO_MATCH
            SpeechRecognizer.ERROR_AUDIO -> VoiceErrorType.AUDIO_ERROR
            SpeechRecognizer.ERROR_NETWORK,
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> VoiceErrorType.NETWORK_ERROR
            SpeechRecognizer.ERROR_SERVER -> VoiceErrorType.SERVER_ERROR
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> VoiceErrorType.RECOGNIZER_BUSY
            else -> VoiceErrorType.UNKNOWN
        }

        fun openInstallTtsDataIntent(): Intent =
            Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        fun openTtsSettingsIntent(): Intent =
            Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
