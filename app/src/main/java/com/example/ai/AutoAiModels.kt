package com.example.ai

import android.graphics.Bitmap

enum class AiLanguage(val code: String, val localeTag: String, val displayName: String) {
    BENGALI("bn", "bn-BD", "বাংলা"),
    ENGLISH("en", "en-US", "English")
}

data class ChartAnalysisResult(
    val subjectName: String,
    val trendDirection: String,
    val buyerStrengthPercent: Int,
    val sellerStrengthPercent: Int,
    val tradeSignal: String = "WAIT",
    val signalConfidencePercent: Int = 50,
    val candlePattern: String,
    val spokenSummary: String,
    val keyPoints: List<String>,
    val riskNote: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class PaperTradeOrder(
    val id: String,
    val pair: String,
    val side: String,
    val amountUsd: Double,
    val confidencePercent: Int,
    val source: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val hasAttachment: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)

sealed interface AnalysisUiState {
    data object Idle : AnalysisUiState
    data class Scanning(val progressPercent: Int, val stageLabel: String) : AnalysisUiState
    data class Success(val result: ChartAnalysisResult, val previewBitmap: Bitmap? = null) : AnalysisUiState
    data class Error(val message: String) : AnalysisUiState
}
