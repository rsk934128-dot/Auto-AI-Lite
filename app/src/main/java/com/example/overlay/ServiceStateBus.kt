package com.example.overlay

import android.graphics.Bitmap
import com.example.ai.AiLanguage
import com.example.ai.AnalysisUiState
import com.example.ai.ChartAnalysisResult
import com.example.ai.ChatMessage
import com.example.ai.PaperTradeOrder
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

sealed interface RemoteServiceCommand {
    data class ScanScreen(val prompt: String = "") : RemoteServiceCommand
    data class SetAiActive(val active: Boolean) : RemoteServiceCommand
}

object ServiceStateBus {
    private val _isOverlayRunning = MutableStateFlow(false)
    val isOverlayRunning: StateFlow<Boolean> = _isOverlayRunning.asStateFlow()

    private val _isAiActive = MutableStateFlow(true)
    val isAiActive: StateFlow<Boolean> = _isAiActive.asStateFlow()

    private val _hasScreenProjection = MutableStateFlow(false)
    val hasScreenProjection: StateFlow<Boolean> = _hasScreenProjection.asStateFlow()

    private val _language = MutableStateFlow(AiLanguage.BENGALI)
    val language: StateFlow<AiLanguage> = _language.asStateFlow()

    private val _autoSpeakReplies = MutableStateFlow(true)
    val autoSpeakReplies: StateFlow<Boolean> = _autoSpeakReplies.asStateFlow()

    private val _autoExecutePaperTrades = MutableStateFlow(true)
    val autoExecutePaperTrades: StateFlow<Boolean> = _autoExecutePaperTrades.asStateFlow()

    private val _paperBalanceUsd = MutableStateFlow(10_000.0)
    val paperBalanceUsd: StateFlow<Double> = _paperBalanceUsd.asStateFlow()

    private val _paperOrders = MutableStateFlow<List<PaperTradeOrder>>(emptyList())
    val paperOrders: StateFlow<List<PaperTradeOrder>> = _paperOrders.asStateFlow()

    private val _analysisState = MutableStateFlow<AnalysisUiState>(AnalysisUiState.Idle)
    val analysisState: StateFlow<AnalysisUiState> = _analysisState.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _lastCapturedBitmap = MutableStateFlow<Bitmap?>(null)
    val lastCapturedBitmap: StateFlow<Bitmap?> = _lastCapturedBitmap.asStateFlow()

    private val _remoteCommands = MutableSharedFlow<RemoteServiceCommand>(extraBufferCapacity = 16)
    val remoteCommands: SharedFlow<RemoteServiceCommand> = _remoteCommands.asSharedFlow()

    fun setOverlayRunning(running: Boolean) {
        _isOverlayRunning.value = running
    }

    fun setAiActive(active: Boolean) {
        _isAiActive.value = active
    }

    fun setHasScreenProjection(has: Boolean) {
        _hasScreenProjection.value = has
    }

    fun setLanguage(lang: AiLanguage) {
        _language.value = lang
    }

    fun setAutoSpeakReplies(enabled: Boolean) {
        _autoSpeakReplies.value = enabled
    }

    fun setAutoExecutePaperTrades(enabled: Boolean) {
        _autoExecutePaperTrades.value = enabled
    }

    fun setAnalysisState(state: AnalysisUiState) {
        _analysisState.value = state
    }

    fun setLastCapturedBitmap(bitmap: Bitmap?) {
        _lastCapturedBitmap.value = bitmap
    }

    @Synchronized
    fun executePaperTrade(
        pair: String,
        side: String,
        confidencePercent: Int,
        source: String,
        amountUsd: Double = 100.0
    ): PaperTradeOrder? {
        val normalizedSide = side.uppercase()
        if (normalizedSide != "BUY" && normalizedSide != "SELL") return null
        val balance = _paperBalanceUsd.value
        if (balance < amountUsd) return null

        val order = PaperTradeOrder(
            id = UUID.randomUUID().toString(),
            pair = pair.ifBlank { "MARKET" },
            side = normalizedSide,
            amountUsd = amountUsd,
            confidencePercent = confidencePercent.coerceIn(0, 100),
            source = source
        )
        _paperBalanceUsd.value = balance - amountUsd
        _paperOrders.update { list -> (listOf(order) + list).take(25) }
        return order
    }

    fun recordAnalysisAndAutoTrade(
        result: ChartAnalysisResult,
        bitmap: Bitmap?,
        source: String
    ): PaperTradeOrder? {
        _analysisState.value = AnalysisUiState.Success(result, bitmap)
        if (!_autoExecutePaperTrades.value) return null
        if (result.tradeSignal != "BUY" && result.tradeSignal != "SELL") return null
        return executePaperTrade(
            pair = result.subjectName,
            side = result.tradeSignal,
            confidencePercent = result.signalConfidencePercent,
            source = source
        )
    }

    fun resetPaperAccount() {
        _paperBalanceUsd.value = 10_000.0
        _paperOrders.value = emptyList()
    }

    fun appendMessage(message: ChatMessage) {
        _messages.update { current -> current + message }
    }

    fun updateLastModelMessage(id: String, newText: String) {
        _messages.update { current ->
            val idx = current.indexOfFirst { it.id == id }
            if (idx >= 0) {
                current.toMutableList().apply {
                    this[idx] = this[idx].copy(text = newText)
                }
            } else {
                current + ChatMessage(id = id, isUser = false, text = newText)
            }
        }
    }

    fun clearMessages() {
        _messages.value = emptyList()
    }

    fun dispatchRemoteServiceCommand(command: RemoteServiceCommand) {
        _remoteCommands.tryEmit(command)
    }
}
