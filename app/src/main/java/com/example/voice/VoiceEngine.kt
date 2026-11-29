package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.ai.AiLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceEngine"

class VoiceEngine(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechRecognizer: SpeechRecognizer? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                    }
                })
            } else {
                Log.w(TAG, "TTS initialization failed with status: $status")
            }
        }
    }

    fun speak(text: String, language: AiLanguage) {
        if (!ttsReady || text.isBlank()) return
        mainHandler.post {
            val engine = tts ?: return@post
            val targetLocale = Locale.forLanguageTag(language.localeTag)
            val availability = engine.isLanguageAvailable(targetLocale)
            if (availability >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = targetLocale
            } else if (language == AiLanguage.BENGALI) {
                val indiaBn = Locale.forLanguageTag("bn-IN")
                if (engine.isLanguageAvailable(indiaBn) >= TextToSpeech.LANG_AVAILABLE) {
                    engine.language = indiaBn
                } else {
                    engine.language = Locale.US
                }
            } else {
                engine.language = Locale.US
            }
            engine.setPitch(1.04f)
            engine.setSpeechRate(1.0f)
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            tts?.stop()
            _isSpeaking.value = false
        }
    }

    fun startListening(
        language: AiLanguage,
        onResult: (String) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        mainHandler.post {
            _voiceError.value = null
            _partialText.value = ""
            if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                val msg = if (language == AiLanguage.BENGALI) {
                    "এই ডিভাইসে স্পিচ রিকগনিশন সার্ভিস পাওয়া যায়নি।"
                } else {
                    "Speech recognition service is unavailable on this device."
                }
                _voiceError.value = msg
                onError(msg)
                return@post
            }

            stopSpeaking()
            destroyRecognizerInternal()

            val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _isListening.value = true
                    _rmsLevel.value = 0.15f
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.08f, 1f)
                    _rmsLevel.value = normalized
                }
                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    _isListening.value = false
                    _rmsLevel.value = 0f
                }

                override fun onError(error: Int) {
                    _isListening.value = false
                    _rmsLevel.value = 0f
                    val message = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH ->
                            if (language == AiLanguage.BENGALI) "কথা বোঝা যায়নি, আবার বলুন।" else "Didn't catch that. Please try again."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                            if (language == AiLanguage.BENGALI) "কোনো কথা শোনা যায়নি।" else "No speech detected."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                            if (language == AiLanguage.BENGALI) "মাইক্রোফোন অনুমতি প্রয়োজন।" else "Microphone permission required."
                        else ->
                            if (language == AiLanguage.BENGALI) "ভয়েস ইনপুট ত্রুটি ($error)" else "Voice input error ($error)"
                    }
                    _voiceError.value = message
                    onError(message)
                }

                override fun onResults(results: Bundle?) {
                    _isListening.value = false
                    _rmsLevel.value = 0f
                    val spoken = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                        .trim()
                    _partialText.value = spoken
                    if (spoken.isNotBlank()) {
                        onResult(spoken)
                    } else {
                        val msg = if (language == AiLanguage.BENGALI) "কথা বোঝা যায়নি, আবার বলুন।" else "No clear speech detected."
                        _voiceError.value = msg
                        onError(msg)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        _partialText.value = partial
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.localeTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            try {
                recognizer.startListening(intent)
                _isListening.value = true
            } catch (e: Exception) {
                _isListening.value = false
                val msg = e.localizedMessage ?: "Failed to start voice recognition."
                _voiceError.value = msg
                onError(msg)
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            speechRecognizer?.stopListening()
            _isListening.value = false
            _rmsLevel.value = 0f
        }
    }

    private fun destroyRecognizerInternal() {
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
    }

    fun release() {
        mainHandler.post {
            destroyRecognizerInternal()
            tts?.stop()
            tts?.shutdown()
            tts = null
            ttsReady = false
        }
    }
}
