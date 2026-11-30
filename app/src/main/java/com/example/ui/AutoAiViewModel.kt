package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiLanguage
import com.example.ai.AnalysisUiState
import com.example.ai.AutoAiRepository
import com.example.ai.ChatMessage
import com.example.ai.PaperTradeOrder
import com.example.overlay.ServiceStateBus
import com.example.remote.RemoteConnectionState
import com.example.remote.WebRemoteBridge
import com.example.voice.AudioRecorder
import com.example.voice.VoiceEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "AutoAiViewModel"
private val Context.settingsDataStore by preferencesDataStore(name = "auto_ai_settings")
private val KEY_LANGUAGE = stringPreferencesKey("ai_language")

class AutoAiViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AutoAiRepository()
    private val voiceEngine = VoiceEngine(application)
    private val audioRecorder = AudioRecorder(application)

    val language: StateFlow<AiLanguage> = ServiceStateBus.language
    val isOverlayRunning: StateFlow<Boolean> = ServiceStateBus.isOverlayRunning
    val isAiActive: StateFlow<Boolean> = ServiceStateBus.isAiActive
    val hasScreenProjection: StateFlow<Boolean> = ServiceStateBus.hasScreenProjection
    val analysisState: StateFlow<AnalysisUiState> = ServiceStateBus.analysisState
    val messages: StateFlow<List<ChatMessage>> = ServiceStateBus.messages
    val autoExecutePaperTrades: StateFlow<Boolean> = ServiceStateBus.autoExecutePaperTrades
    val paperBalanceUsd: StateFlow<Double> = ServiceStateBus.paperBalanceUsd
    val paperOrders: StateFlow<List<PaperTradeOrder>> = ServiceStateBus.paperOrders

    val isRecording: StateFlow<Boolean> = combine(
        audioRecorder.isRecording,
        voiceEngine.isListening
    ) { rec, listen -> rec || listen }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val audioLevel: StateFlow<Float> = combine(
        audioRecorder.audioLevel,
        voiceEngine.rmsLevel
    ) { recLevel, speechLevel -> maxOf(recLevel, speechLevel) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0f)

    val recordingDurationMs: StateFlow<Long> = audioRecorder.durationMs

    val isListening: StateFlow<Boolean> = voiceEngine.isListening
    val isSpeaking: StateFlow<Boolean> = voiceEngine.isSpeaking
    val partialVoiceText: StateFlow<String> = voiceEngine.partialText
    val voiceError: StateFlow<String?> = voiceEngine.voiceError

    private val _isTranscribing = MutableStateFlow(false)
    val isTranscribing: StateFlow<Boolean> = _isTranscribing.asStateFlow()

    val autoSpeakReplies: StateFlow<Boolean> = ServiceStateBus.autoSpeakReplies

    val isWebControlEnabled: StateFlow<Boolean> = WebRemoteBridge.isEnabled
    val webPairingCode: StateFlow<String> = WebRemoteBridge.pairingCode
    val webConnectionState: StateFlow<RemoteConnectionState> = WebRemoteBridge.connectionState
    val lastRemoteCommand: StateFlow<String?> = WebRemoteBridge.lastCommandLabel

    private val _isChatGenerating = MutableStateFlow(false)
    val isChatGenerating: StateFlow<Boolean> = _isChatGenerating.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _pickedBitmap = MutableStateFlow<Bitmap?>(null)
    val pickedBitmap: StateFlow<Bitmap?> = _pickedBitmap.asStateFlow()

    private var scanJob: Job? = null
    private var chatJob: Job? = null

    init {
        WebRemoteBridge.ensureStarted(application)
        viewModelScope.launch {
            try {
                val prefs = getApplication<Application>().settingsDataStore.data.first()
                val saved = prefs[KEY_LANGUAGE]
                if (saved != null) {
                    val lang = AiLanguage.entries.firstOrNull { it.code == saved } ?: AiLanguage.BENGALI
                    ServiceStateBus.setLanguage(lang)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to read saved language preference", e)
            }
        }
    }

    fun setLanguage(lang: AiLanguage) {
        ServiceStateBus.setLanguage(lang)
        viewModelScope.launch {
            try {
                getApplication<Application>().settingsDataStore.edit { prefs ->
                    prefs[KEY_LANGUAGE] = lang.code
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to save language preference", e)
            }
        }
    }

    fun toggleAutoSpeak() {
        val next = !ServiceStateBus.autoSpeakReplies.value
        ServiceStateBus.setAutoSpeakReplies(next)
        if (!next) {
            voiceEngine.stopSpeaking()
        }
    }

    fun setWebControlEnabled(enabled: Boolean) {
        WebRemoteBridge.setEnabled(enabled)
    }

    fun regenerateWebPairingCode() {
        WebRemoteBridge.regeneratePairingCode()
    }

    fun toggleAutoExecutePaperTrades(enabled: Boolean) {
        ServiceStateBus.setAutoExecutePaperTrades(enabled)
    }

    fun executeManualPaperTrade(pair: String, side: String, confidencePercent: Int) {
        val lang = language.value
        val order = ServiceStateBus.executePaperTrade(
            pair = pair,
            side = side,
            confidencePercent = confidencePercent,
            source = "SCANNER_MANUAL"
        )
        if (order != null && ServiceStateBus.autoSpeakReplies.value) {
            val msg = if (lang == AiLanguage.BENGALI) {
                "${order.pair} পেপার ${order.side} ১০০ ডলার অর্ডার সম্পন্ন হয়েছে।"
            } else {
                "Paper ${order.side} of 100 dollars executed on ${order.pair}."
            }
            voiceEngine.speak(msg, lang)
        }
    }

    fun resetPaperAccount() {
        ServiceStateBus.resetPaperAccount()
    }

    fun setPickedBitmap(bitmap: Bitmap?) {
        _pickedBitmap.value = bitmap
    }

    fun speak(text: String) {
        voiceEngine.speak(text, language.value)
    }

    fun stopSpeaking() {
        voiceEngine.stopSpeaking()
    }

    fun analyzeBitmap(bitmap: Bitmap, customPrompt: String = "") {
        scanJob?.cancel()
        val lang = language.value
        scanJob = viewModelScope.launch {
            ServiceStateBus.setLastCapturedBitmap(bitmap)
            val progressJob = launch {
                val stages = if (lang == AiLanguage.BENGALI) {
                    listOf(
                        18 to "চার্ট প্যাটার্ন স্ক্যান হচ্ছে...",
                        44 to "ক্যান্ডেল ও ভলিউম যাচাই...",
                        72 to "বায়ার ও সেলার শক্তি হিসাব...",
                        92 to "Auto AI লোকাল বিশ্লেষণ..."
                    )
                } else {
                    listOf(
                        18 to "Scanning chart geometry...",
                        44 to "Inspecting candles & momentum...",
                        72 to "Estimating buyer/seller strength...",
                        92 to "Running Auto AI local vision..."
                    )
                }
                for ((pct, label) in stages) {
                    ServiceStateBus.setAnalysisState(AnalysisUiState.Scanning(pct, label))
                    delay(260)
                }
            }

            try {
                val result = repository.analyzeScreenBitmap(bitmap, customPrompt, lang)
                progressJob.cancel()
                val executedOrder = ServiceStateBus.recordAnalysisAndAutoTrade(
                    result = result,
                    bitmap = bitmap,
                    source = "SCANNER_TAB"
                )
                val orderNote = if (executedOrder != null) {
                    if (lang == AiLanguage.BENGALI) {
                        " অটো পেপার ${executedOrder.side} ১০০ ডলার সম্পন্ন হয়েছে।"
                    } else {
                        " Auto Paper ${executedOrder.side} 100 dollars executed."
                    }
                } else {
                    ""
                }
                if (ServiceStateBus.autoSpeakReplies.value) {
                    voiceEngine.speak("${result.spokenSummary}$orderNote ${result.riskNote}", lang)
                }
            } catch (e: TimeoutCancellationException) {
                progressJob.cancel()
                Log.e(TAG, "Analysis timed out", e)
                ServiceStateBus.setAnalysisState(
                    AnalysisUiState.Error(
                        if (lang == AiLanguage.BENGALI) {
                            "বিশ্লেষণে সময় বেশি লাগছে। অনুগ্রহ করে আবার চেষ্টা করুন।"
                        } else {
                            "Analysis timed out. Please try again."
                        }
                    )
                )
            } catch (e: CancellationException) {
                progressJob.cancel()
                throw e
            } catch (e: Exception) {
                progressJob.cancel()
                Log.e(TAG, "Analysis failed", e)
                ServiceStateBus.setAnalysisState(
                    AnalysisUiState.Error(e.localizedMessage ?: "Screen analysis failed.")
                )
            }
        }
    }

    fun sendChatMessage(text: String, attachedBitmap: Bitmap? = null) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return

        _chatError.value = null
        val lang = language.value
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = trimmed,
            hasAttachment = attachedBitmap != null
        )
        val historySnapshot = ServiceStateBus.messages.value
        ServiceStateBus.appendMessage(userMsg)

        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            _isChatGenerating.value = true
            val replyId = UUID.randomUUID().toString()
            val accumulated = StringBuilder()
            try {
                repository.streamChat(
                    history = historySnapshot,
                    userMessage = trimmed,
                    attachedBitmap = attachedBitmap,
                    language = lang
                ).collect { chunk ->
                    accumulated.append(chunk)
                    ServiceStateBus.updateLastModelMessage(replyId, accumulated.toString())
                }
                val finalReply = accumulated.toString().trim()
                if (finalReply.isNotEmpty() && ServiceStateBus.autoSpeakReplies.value) {
                    voiceEngine.speak(finalReply, lang)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat stream failed", e)
                _chatError.value = e.localizedMessage ?: "Failed to generate AI response."
            } finally {
                _isChatGenerating.value = false
            }
        }
    }

    fun startVoiceChat() {
        val lang = language.value
        _chatError.value = null
        voiceEngine.stopSpeaking()

        if (!audioRecorder.hasMicrophonePermission()) {
            _chatError.value = if (lang == AiLanguage.BENGALI) {
                "মাইক্রোফোন রেকর্ডিং চালু করতে মাইক অনুমতি দিন।"
            } else {
                "Please grant microphone permission for voice input."
            }
            return
        }

        val app = getApplication<Application>()
        if (SpeechRecognizer.isRecognitionAvailable(app)) {
            voiceEngine.startListening(
                language = lang,
                onResult = { spoken ->
                    sendChatMessage(spoken)
                },
                onError = { err ->
                    _chatError.value = err
                }
            )
        } else {
            val started = audioRecorder.startRecording(
                onMaxDurationReached = { stopVoiceChat() },
                onError = { err -> _chatError.value = err }
            )
            if (!started) {
                _chatError.value = if (lang == AiLanguage.BENGALI) {
                    "এই ডিভাইসে অফলাইন স্পিচ-টু-টেক্সট পাওয়া যায়নি; নিচে টাইপ করে প্রশ্ন করুন।"
                } else {
                    "On-device speech recognition is unavailable here; type your message below."
                }
            }
        }
    }

    fun stopVoiceChat() {
        val lang = language.value
        if (voiceEngine.isListening.value) {
            voiceEngine.stopListening()
            return
        }
        val wavBytes = audioRecorder.stopRecordingAndGetWav()
        if (wavBytes == null) {
            _chatError.value = if (lang == AiLanguage.BENGALI) {
                "কথা শোনা যায়নি বা রেকর্ডিং খুব ছোট ছিল।"
            } else {
                "No speech captured or recording was too short."
            }
            return
        }
        _chatError.value = if (lang == AiLanguage.BENGALI) {
            "অডিও রেকর্ড হয়েছে, তবে এই ডিভাইসে স্পিচ রিকগনিশন সার্ভিস নেই। অনুগ্রহ করে টাইপ করে জিজ্ঞাসা করুন।"
        } else {
            "Audio captured, but Android SpeechRecognizer is unavailable on this device. Please type your prompt below."
        }
    }

    fun clearChat() {
        ServiceStateBus.clearMessages()
        _chatError.value = null
    }

    override fun onCleared() {
        audioRecorder.release()
        voiceEngine.release()
        super.onCleared()
    }
}
