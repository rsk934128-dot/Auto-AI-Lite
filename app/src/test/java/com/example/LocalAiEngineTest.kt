package com.example

import com.example.ai.AiLanguage
import com.example.ai.LocalAiAssistantEngine
import kotlinx.coroutines.test.runTest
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
}
