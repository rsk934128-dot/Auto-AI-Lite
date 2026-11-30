package com.example

import com.example.ai.AiLanguage
import com.example.ai.ChartAnalysisResult
import com.example.ai.LocalAiAssistantEngine
import com.example.overlay.ServiceStateBus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalAiEngineTest {

    @Test
    fun bengaliGreetingRespondsNaturallyWithoutBilling() = runTest {
        val reply = LocalAiAssistantEngine.generateReply(
            userMessage = "হ্যালো কেমন আছো",
            attachedBitmap = null,
            language = AiLanguage.BENGALI,
            enableOnlineBrain = false
        )
        assertTrue(reply.contains("আসসালামু আলাইকুম"))
    }

    @Test
    fun arithmeticEvaluationReturnsExactResult() = runTest {
        val reply = LocalAiAssistantEngine.generateReply(
            userMessage = "250 * 4",
            attachedBitmap = null,
            language = AiLanguage.ENGLISH,
            enableOnlineBrain = false
        )
        assertTrue(reply.contains("1000"))
    }

    @Test
    fun candlestickQuestionReturnsEducationalGuidance() = runTest {
        val reply = LocalAiAssistantEngine.generateReply(
            userMessage = "ক্যান্ডেলস্টিক কিভাবে বুঝবো?",
            attachedBitmap = null,
            language = AiLanguage.BENGALI,
            enableOnlineBrain = false
        )
        assertTrue(reply.contains("ক্যান্ডেলস্টিক"))
        assertTrue(reply.contains("বায়ার"))
    }

    @Test
    fun autoPaperTradeExecutesOnBuyAndSellSignalsAndSkipsWait() {
        ServiceStateBus.resetPaperAccount()
        ServiceStateBus.setAutoExecutePaperTrades(true)

        val buyResult = ChartAnalysisResult(
            subjectName = "BTC/USD",
            trendDirection = "BULLISH",
            buyerStrengthPercent = 72,
            sellerStrengthPercent = 28,
            candlePattern = "Bullish Momentum",
            spokenSummary = "Strong buyer momentum detected.",
            keyPoints = listOf("Green candle continuation"),
            riskNote = "Paper signal only.",
            tradeSignal = "BUY",
            signalConfidencePercent = 76
        )
        val buyOrder = ServiceStateBus.recordAnalysisAndAutoTrade(buyResult, null, "TEST_SCAN")
        assertNotNull(buyOrder)
        assertEquals("BUY", buyOrder?.side)
        assertEquals(9_900.0, ServiceStateBus.paperBalanceUsd.value, 0.01)

        val waitResult = ChartAnalysisResult(
            subjectName = "EUR/USD",
            trendDirection = "NEUTRAL",
            buyerStrengthPercent = 50,
            sellerStrengthPercent = 50,
            candlePattern = "Sideways Consolidation",
            spokenSummary = "Market is neutral.",
            keyPoints = listOf("Balanced candles"),
            riskNote = "Wait for confirmation.",
            tradeSignal = "WAIT",
            signalConfidencePercent = 50
        )
        val waitOrder = ServiceStateBus.recordAnalysisAndAutoTrade(waitResult, null, "TEST_SCAN")
        assertNull(waitOrder)
        assertEquals(9_900.0, ServiceStateBus.paperBalanceUsd.value, 0.01)

        val sellResult = ChartAnalysisResult(
            subjectName = "USD/BRL",
            trendDirection = "BEARISH",
            buyerStrengthPercent = 30,
            sellerStrengthPercent = 70,
            candlePattern = "Bearish Pressure",
            spokenSummary = "Strong seller pressure detected.",
            keyPoints = listOf("Red candle streak"),
            riskNote = "Paper signal only.",
            tradeSignal = "SELL",
            signalConfidencePercent = 74
        )
        val sellOrder = ServiceStateBus.recordAnalysisAndAutoTrade(sellResult, null, "TEST_SCAN")
        assertNotNull(sellOrder)
        assertEquals("SELL", sellOrder?.side)
        assertEquals(9_800.0, ServiceStateBus.paperBalanceUsd.value, 0.01)
        assertEquals(2, ServiceStateBus.paperOrders.value.size)

        ServiceStateBus.resetPaperAccount()
        assertEquals(10_000.0, ServiceStateBus.paperBalanceUsd.value, 0.01)
        assertTrue(ServiceStateBus.paperOrders.value.isEmpty())
    }
}
