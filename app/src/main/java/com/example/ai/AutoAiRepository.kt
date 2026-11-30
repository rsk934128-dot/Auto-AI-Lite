package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AutoAiRepository"
private const val PRIMARY_MODEL_NAME = "gemini-3.8-flash"
private const val LITE_MODEL_NAME = "gemini-3.5-flash-lite"
private const val AI_TIMEOUT_MS = 60_000L

class AutoAiRepository {

    private val analysisSchema = Schema.obj(
        properties = mapOf(
            "subjectName" to Schema.string(
                description = "Detected chart pair, app name, or primary screen subject (e.g. USD/BRL OTC or Screen Overview)"
            ),
            "trendDirection" to Schema.enumeration(
                values = listOf("BULLISH", "BEARISH", "NEUTRAL", "GENERAL_SCREEN"),
                description = "Overall observed trend or screen type"
            ),
            "buyerStrengthPercent" to Schema.integer(
                description = "Estimated buyer/upward momentum percentage from 0 to 100 based on visible candles or chart"
            ),
            "sellerStrengthPercent" to Schema.integer(
                description = "Estimated seller/downward momentum percentage from 0 to 100 based on visible candles or chart"
            ),
            "tradeSignal" to Schema.enumeration(
                values = listOf("BUY", "SELL", "WAIT"),
                description = "Educational directional bias derived from chart momentum (BUY, SELL, or WAIT)"
            ),
            "signalConfidencePercent" to Schema.integer(
                description = "Confidence percentage from 0 to 100 for the derived BUY/SELL/WAIT bias"
            ),
            "candlePattern" to Schema.string(
                description = "Short description of observed candlestick sequence or visual pattern"
            ),
            "spokenSummary" to Schema.string(
                description = "Concise, natural 2-3 sentence spoken voice summary in the requested language explaining what is visible on screen"
            ),
            "keyPoints" to Schema.array(
                items = Schema.string(),
                description = "3 concise technical or informational bullet points observed on the image"
            ),
            "riskNote" to Schema.string(
                description = "Short educational reminder about trading/decision risk if a financial chart is detected, or a helpful next-step tip otherwise"
            )
        )
    )

    private val analysisSystemInstruction = content {
        text(
            "You are Auto AI Lite, a helpful, polite, voice-first screen & chart analysis assistant. " +
                "When analyzing screenshots or trading charts, examine visible candlesticks, colors, momentum, trend structure, " +
                "support/resistance levels, or on-screen UI elements objectively. " +
                "Never guarantee profits or claim certainty in financial outcomes; always include an honest risk note when charts appear. " +
                "Match the requested output language strictly (natural Bengali when Bengali is requested, English when English is requested)."
        )
    }

    private val chatSystemInstruction = content {
        text(
            "You are Auto AI Lite, a friendly, intelligent voice assistant on Android. " +
                "Respond warmly, concisely, and naturally as if speaking aloud (2-4 sentences unless asked for detail). " +
                "When the user greets you in Bengali (e.g. 'হ্যালো কেমন আছো'), reply warmly in Bengali like 'আসসালামু আলাইকুম! আমি খুব ভালো আছি। বলুন, আজ কিভাবে আপনাকে সাহায্য করতে পারি?'. " +
                "If asked about market charts or trading analysis, explain candlestick color, trend, and buyer/seller momentum objectively and remind them that trading always carries risk."
        )
    }

    private fun buildAnalysisModel(modelName: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = analysisSchema
                temperature = 0.4f
            },
            systemInstruction = analysisSystemInstruction
        )

    private fun buildChatModel(modelName: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0.7f
            },
            systemInstruction = chatSystemInstruction
        )

    private val primaryAnalysisModel by lazy { buildAnalysisModel(PRIMARY_MODEL_NAME) }
    private val liteAnalysisModel by lazy { buildAnalysisModel(LITE_MODEL_NAME) }
    private val primaryChatModel by lazy { buildChatModel(PRIMARY_MODEL_NAME) }
    private val liteChatModel by lazy { buildChatModel(LITE_MODEL_NAME) }

    suspend fun analyzeScreenBitmap(
        bitmap: Bitmap,
        userPrompt: String,
        language: AiLanguage
    ): ChartAnalysisResult {
        if (!isFirebaseReady()) {
            Log.w(TAG, "FirebaseApp not initialized; using hybrid online+local vision engine directly")
            return runHybridVisionFallback(bitmap, userPrompt, language)
        }

        val scaledBitmap = scaleBitmapForAi(bitmap)
        val langInstruction = when (language) {
            AiLanguage.BENGALI -> "Respond with all human-readable fields (candlePattern, spokenSummary, keyPoints, riskNote) in clear, natural Bengali (বাংলা)."
            AiLanguage.ENGLISH -> "Respond with all human-readable fields in clear, natural English."
        }
        val promptText = buildString {
            append(langInstruction)
            append("\nUser request: ")
            append(userPrompt.ifBlank {
                if (language == AiLanguage.BENGALI) {
                    "এই স্ক্রিন বা চার্টটি প্রফেশনালভাবে বিশ্লেষণ করে সংক্ষেপে বলো।"
                } else {
                    "Analyze this screen or chart professionally and summarize key insights."
                }
            })
        }

        val requestContent = content {
            image(scaledBitmap)
            text(promptText)
        }

        try {
            val response = try {
                withTimeout(AI_TIMEOUT_MS) {
                    primaryAnalysisModel.generateContent(requestContent)
                }
            } catch (e: ServerException) {
                if (isFreeTierOrBillingError(e)) {
                    Log.w(TAG, "Primary model hit tier restriction, trying $LITE_MODEL_NAME")
                    withTimeout(AI_TIMEOUT_MS) {
                        liteAnalysisModel.generateContent(requestContent)
                    }
                } else {
                    throw e
                }
            }

            val jsonText = response.text ?: throw IllegalStateException("Empty response from cloud AI.")
            val json = JSONObject(jsonText)
            val keyPointsArray = json.optJSONArray("keyPoints")
            val points = buildList {
                if (keyPointsArray != null) {
                    for (i in 0 until keyPointsArray.length()) {
                        add(keyPointsArray.optString(i))
                    }
                }
            }.filter { it.isNotBlank() }

            val buyer = json.optInt("buyerStrengthPercent", 50).coerceIn(0, 100)
            val seller = json.optInt("sellerStrengthPercent", 100 - buyer).coerceIn(0, 100)
            val trend = json.optString("trendDirection", "NEUTRAL")
            val derivedSignal = when (trend) {
                "BULLISH" -> if (buyer >= 55) "BUY" else "WAIT"
                "BEARISH" -> if (seller >= 55) "SELL" else "WAIT"
                else -> "WAIT"
            }
            val tradeSignal = json.optString("tradeSignal", derivedSignal)
                .uppercase()
                .takeIf { it in setOf("BUY", "SELL", "WAIT") } ?: derivedSignal
            val confidence = json.optInt(
                "signalConfidencePercent",
                if (tradeSignal == "BUY") buyer else if (tradeSignal == "SELL") seller else 50
            ).coerceIn(0, 100)

            return ChartAnalysisResult(
                subjectName = json.optString("subjectName", "Screen Analysis"),
                trendDirection = trend,
                buyerStrengthPercent = buyer,
                sellerStrengthPercent = seller,
                tradeSignal = tradeSignal,
                signalConfidencePercent = confidence,
                candlePattern = json.optString("candlePattern", ""),
                spokenSummary = json.optString("spokenSummary", ""),
                keyPoints = points,
                riskNote = json.optString("riskNote", "")
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isFallbackEligible(e)) {
                Log.w(TAG, "Firebase AI unavailable (${e.message}), using hybrid local+online vision fallback")
                return runHybridVisionFallback(bitmap, userPrompt, language)
            }
            Log.e(TAG, "analyzeScreenBitmap failed", e)
            throw e
        }
    }

    fun streamChat(
        history: List<ChatMessage>,
        userMessage: String,
        attachedBitmap: Bitmap?,
        language: AiLanguage
    ): Flow<String> = flow {
        if (!isFirebaseReady()) {
            Log.w(TAG, "FirebaseApp not initialized; streaming via Hybrid Online+Local Brain directly")
            val fallbackReply = LocalAiAssistantEngine.generateReply(
                userMessage = userMessage,
                attachedBitmap = attachedBitmap,
                language = language,
                enableOnlineBrain = true
            )
            val tokens = fallbackReply.split(" ")
            tokens.forEachIndexed { index, word ->
                val chunk = if (index == tokens.lastIndex) word else "$word "
                emit(chunk)
                delay(16L)
            }
            return@flow
        }

        val langHint = when (language) {
            AiLanguage.BENGALI -> "[Reply naturally in Bengali (বাংলা) suitable for spoken voice playback.]\n"
            AiLanguage.ENGLISH -> "[Reply naturally in English suitable for spoken voice playback.]\n"
        }

        val chatHistory: List<Content> = sanitizeAlternatingHistory(history)
        val inputContent = content("user") {
            if (attachedBitmap != null) {
                image(scaleBitmapForAi(attachedBitmap))
            }
            text(langHint + userMessage)
        }

        var emittedAny = false
        try {
            try {
                val chat = primaryChatModel.startChat(history = chatHistory)
                withTimeout(AI_TIMEOUT_MS) {
                    chat.sendMessageStream(inputContent).collect { chunk ->
                        val chunkText = chunk.text.orEmpty()
                        if (chunkText.isNotEmpty()) {
                            emittedAny = true
                            emit(chunkText)
                        }
                    }
                }
            } catch (e: ServerException) {
                if (!emittedAny && isFreeTierOrBillingError(e)) {
                    Log.w(TAG, "Primary chat model hit tier restriction, trying $LITE_MODEL_NAME")
                    val fallbackChat = liteChatModel.startChat(history = chatHistory)
                    withTimeout(AI_TIMEOUT_MS) {
                        fallbackChat.sendMessageStream(inputContent).collect { chunk ->
                            val chunkText = chunk.text.orEmpty()
                            if (chunkText.isNotEmpty()) {
                                emittedAny = true
                                emit(chunkText)
                            }
                        }
                    }
                } else {
                    throw e
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!emittedAny && isFallbackEligible(e)) {
                Log.w(TAG, "Firebase AI chat unavailable (${e.message}), using Hybrid Online+Local Brain")
                val fallbackReply = LocalAiAssistantEngine.generateReply(
                    userMessage = userMessage,
                    attachedBitmap = attachedBitmap,
                    language = language,
                    enableOnlineBrain = true
                )
                val tokens = fallbackReply.split(" ")
                tokens.forEachIndexed { index, word ->
                    val chunk = if (index == tokens.lastIndex) word else "$word "
                    emit(chunk)
                    delay(16L)
                }
                return@flow
            }
            Log.e(TAG, "streamChat failed", e)
            throw e
        }
    }.flowOn(Dispatchers.IO)

    private fun sanitizeAlternatingHistory(rawHistory: List<ChatMessage>): List<Content> {
        val pairs = mutableListOf<Content>()
        var expectUser = true
        for (msg in rawHistory.takeLast(12)) {
            if (msg.text.isBlank()) continue
            if (msg.isUser && expectUser) {
                pairs.add(content("user") { text(msg.text) })
                expectUser = false
            } else if (!msg.isUser && !expectUser) {
                pairs.add(content("model") { text(msg.text) })
                expectUser = true
            }
        }
        if (!expectUser && pairs.isNotEmpty()) {
            pairs.removeAt(pairs.lastIndex)
        }
        return pairs
    }

    private fun isFirebaseReady(): Boolean = try {
        FirebaseApp.getInstance()
        true
    } catch (_: Throwable) {
        false
    }

    private suspend fun runHybridVisionFallback(
        bitmap: Bitmap,
        userPrompt: String,
        language: AiLanguage
    ): ChartAnalysisResult {
        val baseResult = LocalChartVisionEngine.analyze(bitmap, userPrompt, language)
        val spotNote = OnlineBrainEngine.fetchLivePairSpotNote(baseResult.subjectName, language)
        return if (spotNote != null) {
            baseResult.copy(keyPoints = baseResult.keyPoints + spotNote)
        } else {
            baseResult
        }
    }

    private fun isFreeTierOrBillingError(e: Throwable): Boolean {
        val msg = e.message.orEmpty().lowercase()
        return msg.contains("free tier is not available") ||
            msg.contains("set up billing") ||
            msg.contains("upgrade to the paid tier")
    }

    private fun isFallbackEligible(e: Throwable): Boolean {
        if (e is CancellationException) return false
        // Any cloud initialization, App Check, billing, quota, server, or network failure
        // should fall back cleanly to our zero-billing Online + On-Device Hybrid Brain.
        return true
    }

    private fun scaleBitmapForAi(source: Bitmap): Bitmap {
        val maxDimension = 1080
        val width = source.width
        val height = source.height
        if (width <= maxDimension && height <= maxDimension) {
            return source
        }
        val ratio = width.toFloat() / height.toFloat()
        val targetWidth: Int
        val targetHeight: Int
        if (width >= height) {
            targetWidth = maxDimension
            targetHeight = (maxDimension / ratio).toInt().coerceAtLeast(1)
        } else {
            targetHeight = maxDimension
            targetWidth = (maxDimension * ratio).toInt().coerceAtLeast(1)
        }
        return Bitmap.createScaledBitmap(source, targetWidth, targetHeight, true)
    }
}
