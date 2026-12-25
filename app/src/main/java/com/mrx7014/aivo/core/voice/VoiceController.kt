package com.mrx7014.aivo.core.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class VoiceState(
    val isListening: Boolean = false,
    val partialTranscript: String = "",
    val speakingMessageId: String? = null,
    val errorMessage: String? = null
)

/**
 * Manages on-device Android SpeechRecognizer (STT) and TextToSpeech (TTS)
 * for Arabic and English voice input and spoken replies.
 */
class VoiceController(
    private val context: Context,
    private val onFinalTranscript: (String) -> Unit
) {
    private val _state = MutableStateFlow(VoiceState())
    val state: StateFlow<VoiceState> = _state.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false
    private var pendingSpeech: Pair<String, String>? = null

    init {
        textToSpeech = TextToSpeech(context.applicationContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) {
                textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _state.value = _state.value.copy(speakingMessageId = utteranceId)
                    }

                    override fun onDone(utteranceId: String?) {
                        if (_state.value.speakingMessageId == utteranceId) {
                            _state.value = _state.value.copy(speakingMessageId = null)
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (_state.value.speakingMessageId == utteranceId) {
                            _state.value = _state.value.copy(speakingMessageId = null)
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        if (_state.value.speakingMessageId == utteranceId) {
                            _state.value = _state.value.copy(speakingMessageId = null)
                        }
                    }
                })
                pendingSpeech?.let { (id, text) ->
                    pendingSpeech = null
                    speakInternal(id, text, "auto")
                }
            }
        }
    }

    fun isSpeechRecognitionAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun startListening(voiceLanguageSetting: String, appLocale: Locale) {
        if (!isSpeechRecognitionAvailable()) {
            _state.value = _state.value.copy(errorMessage = "UNAVAILABLE")
            return
        }
        stopSpeaking()
        stopListening()

        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        speechRecognizer = recognizer

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _state.value = _state.value.copy(isListening = true, partialTranscript = "", errorMessage = null)
            }

            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                _state.value = _state.value.copy(isListening = false)
            }

            override fun onError(error: Int) {
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> null
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "PERMISSION"
                    else -> "Voice error ($error)"
                }
                _state.value = _state.value.copy(
                    isListening = false,
                    partialTranscript = "",
                    errorMessage = msg
                )
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val best = matches?.firstOrNull().orEmpty().trim()
                _state.value = _state.value.copy(isListening = false, partialTranscript = "")
                if (best.isNotEmpty()) {
                    onFinalTranscript(best)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (partial.isNotBlank()) {
                    _state.value = _state.value.copy(partialTranscript = partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val langTag = VoiceLanguageDetector.resolveRecognitionLanguageTag(voiceLanguageSetting, appLocale)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        _state.value = _state.value.copy(isListening = true, errorMessage = null)
        recognizer.startListening(intent)
    }

    fun stopListening() {
        runCatching {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
        _state.value = _state.value.copy(isListening = false, partialTranscript = "")
    }

    fun speak(messageId: String, markdownText: String, preferredLanguage: String = "auto") {
        val clean = VoiceLanguageDetector.toPlainSpeechText(markdownText)
        if (clean.isBlank()) return
        if (!ttsReady) {
            pendingSpeech = messageId to clean
            return
        }
        speakInternal(messageId, clean, preferredLanguage)
    }

    private fun speakInternal(messageId: String, cleanText: String, preferredLanguage: String) {
        val tts = textToSpeech ?: return
        val locale = VoiceLanguageDetector.detectSpeechLocale(cleanText, preferredLanguage)
        val langResult = tts.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(Locale.US)
        }
        _state.value = _state.value.copy(speakingMessageId = messageId)
        tts.speak(cleanText.take(3800), TextToSpeech.QUEUE_FLUSH, null, messageId)
    }

    fun stopSpeaking() {
        runCatching { textToSpeech?.stop() }
        _state.value = _state.value.copy(speakingMessageId = null)
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun release() {
        stopListening()
        runCatching {
            textToSpeech?.stop()
            textToSpeech?.shutdown()
        }
        textToSpeech = null
    }
}
