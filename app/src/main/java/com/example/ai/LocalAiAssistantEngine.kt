package com.example.ai

import android.graphics.Bitmap
import com.example.overlay.ServiceStateBus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Hybrid Conversational AI Engine combining instant on-device intelligence
 * with the live zero-billing OnlineBrainEngine (Wikipedia, DuckDuckGo,
 * live FX & Crypto prices, and global weather).
 */
object LocalAiAssistantEngine {

    suspend fun generateReply(
        userMessage: String,
        attachedBitmap: Bitmap?,
        language: AiLanguage,
        enableOnlineBrain: Boolean = true
    ): String {
        val raw = userMessage.trim()
        val lower = raw.lowercase()

        // 1. If a bitmap is attached right now, analyze it and enrich with live FX rate if applicable
        if (attachedBitmap != null) {
            val result = LocalChartVisionEngine.analyze(attachedBitmap, raw, language)
            val spotNote = if (enableOnlineBrain) {
                OnlineBrainEngine.fetchLivePairSpotNote(result.subjectName, language)
            } else {
                null
            }
            val points = if (spotNote != null) result.keyPoints + spotNote else result.keyPoints
            return "${result.spokenSummary}\n\n${points.joinToString("\n• ", prefix = "• ")}\n\n${result.riskNote}"
        }

        // 2. Arithmetic calculator check (e.g. "125 * 4", "50 + 30")
        val mathAnswer = tryEvaluateArithmetic(raw)
        if (mathAnswer != null) {
            return if (language == AiLanguage.BENGALI) {
                "হিসাব অনুযায়ী ফলাফল হলো: $mathAnswer।"
            } else {
                "The calculated result is $mathAnswer."
            }
        }

        // 3. Greetings & conversational check
        if (containsAny(
                lower,
                "হ্যালো", "হাই", "সালাম", "আসসালামু", "নমস্কার", "কেমন আছ", "কি খবর",
                "hello", "hi ", "hey", "salam", "assalamu", "how are you", "kemon acho", "kmn acho", "ki khobor"
            ) || lower == "hi"
        ) {
            return if (language == AiLanguage.BENGALI) {
                "আসসালামু আলাইকুম! আমি Auto AI Lite-এর অনলাইন ও অফলাইন হাইব্রিড ব্রেইন। আমি খুব ভালো আছি—যেকোনো সাধারণ জ্ঞান, লাইভ ডলার/ক্রিপ্টো রেট, আবহাওয়া বা ট্রেডিং চার্ট সম্পর্কে জিজ্ঞাসা করতে পারেন!"
            } else {
                "Hello! I am Auto AI Lite's hybrid online & on-device AI brain. I'm doing great—ask me about live market rates, weather, general knowledge, or scan any chart!"
            }
        }

        // 4. Identity / capabilities
        if (containsAny(
                lower,
                "তুমি কে", "কি করতে পার", "কী করতে পার", "সাহায্য", "হেল্প",
                "who are you", "what can you do", "help", "tumi ke", "ki korte paro"
            )
        ) {
            return if (language == AiLanguage.BENGALI) {
                "আমি Auto AI Lite—আপনার ফ্লোটিং ভয়েস, স্ক্রিন-ভিশন ও অনলাইন এআই অ্যাসিস্ট্যান্ট। আমি স্ক্রিন স্ক্যান করে ক্যান্ডেলস্টিক ও বায়ার/সেলার শক্তি বলতে পারি, বাংলা ও ইংরেজিতে লাইভ অনলাইন তথ্য (উইকিপিডিয়া, ডলার/ক্রিপ্টো রেট, আবহাওয়া) এনে দিতে পারি এবং ভয়েসে উত্তর শোনাতে পারি।"
            } else {
                "I am Auto AI Lite, your floating voice, vision, and online AI assistant. I can scan charts for buyer/seller momentum, fetch live FX/crypto prices, check weather, answer general knowledge via online search, and speak replies aloud."
            }
        }

        // 5. Explicit Screen / Chart scan context request
        if (containsAny(
                lower,
                "স্ক্রিন স্ক্যান", "চার্ট স্ক্যান", "এই চার্ট", "আমার স্ক্রিন", "scan screen", "scan chart", "this chart"
            )
        ) {
            val latestBitmap = ServiceStateBus.lastCapturedBitmap.value
            val latestState = ServiceStateBus.analysisState.value
            if (latestState is AnalysisUiState.Success) {
                val res = latestState.result
                return if (language == AiLanguage.BENGALI) {
                    "সর্বশেষ স্ক্যান (${res.subjectName}) অনুযায়ী ট্রেন্ড এখন ${res.trendDirection}। বায়ার শক্তি ${res.buyerStrengthPercent}% এবং সেলার শক্তি ${res.sellerStrengthPercent}%। ${res.spokenSummary}"
                } else {
                    "Based on your latest scan (${res.subjectName}), the trend is ${res.trendDirection} with ${res.buyerStrengthPercent}% buyers and ${res.sellerStrengthPercent}% sellers. ${res.spokenSummary}"
                }
            }
            if (latestBitmap != null) {
                val res = LocalChartVisionEngine.analyze(latestBitmap, raw, language)
                ServiceStateBus.setAnalysisState(AnalysisUiState.Success(res, latestBitmap))
                return "${res.spokenSummary}\n\n${res.riskNote}"
            }
        }

        // 6. Query Online Brain first for live rates, weather, crypto, general facts, or open-ended topics
        if (enableOnlineBrain) {
            val onlineAnswer = OnlineBrainEngine.answerOnline(raw, language)
            if (!onlineAnswer.isNullOrBlank()) {
                return onlineAnswer
            }
        }

        // 7. Market / Chart guidance fallback
        if (containsAny(
                lower,
                "মার্কেট", "চার্ট", "স্ক্রিন", "স্ক্যান", "বায়ার", "সেলার", "এনালাইসিস", "বিশ্লেষণ", "ট্রেড",
                "market", "chart", "screen", "scan", "analyze", "buyer", "seller", "trade"
            )
        ) {
            val latestState = ServiceStateBus.analysisState.value
            if (latestState is AnalysisUiState.Success) {
                val res = latestState.result
                return if (language == AiLanguage.BENGALI) {
                    "সর্বশেষ চার্ট স্ক্যান (${res.subjectName}): ট্রেন্ড ${res.trendDirection}, বায়ার ${res.buyerStrengthPercent}% বনাম সেলার ${res.sellerStrengthPercent}%। ${res.spokenSummary}"
                } else {
                    "Latest scan (${res.subjectName}): ${res.trendDirection}, Buyers ${res.buyerStrengthPercent}% vs Sellers ${res.sellerStrengthPercent}%. ${res.spokenSummary}"
                }
            }
            return if (language == AiLanguage.BENGALI) {
                "লাইভ চার্ট বিশ্লেষণ করতে হোম স্ক্রিন থেকে TAP TO START চেপে ভাসমান অর্ভ চালু করুন অথবা স্ক্যানার ট্যাবে গিয়ে 'AI স্ক্যান করুন' চাপুন।"
            } else {
                "Tap TAP TO START on Home to launch the floating orb, or open the Scanner tab and tap 'Scan with AI' to analyze a chart."
            }
        }

        // 8. Candlestick patterns & momentum education
        if (containsAny(
                lower,
                "ক্যান্ডেল", "সবুজ", "লাল", "উইক", "ডোজি", "প্যাটার্ন",
                "candle", "candlestick", "wick", "doji", "engulfing", "momentum"
            )
        ) {
            return if (language == AiLanguage.BENGALI) {
                "ক্যান্ডেলস্টিক বিশ্লেষণের মূল নিয়ম ৩টি:\n• সবুজ ক্যান্ডেল বড় ও নিচে লম্বা উইক (Rejection) থাকলে বায়ারদের শক্তিশালী চাপ বোঝায়।\n• লাল ক্যান্ডেল বড় ও উপরে লম্বা উইক থাকলে সেলারদের নিয়ন্ত্রণ ও রেজিস্ট্যান্স রিজেকশন বোঝায়।\n• ডোজি বা ছোট বডি ক্যান্ডেল মার্কেটে সিদ্ধান্তহীনতা বা সম্ভাব্য রিভার্সালের সংকেত দেয়।"
            } else {
                "Three core rules for reading candlestick momentum:\n• Strong green bodies with lower wicks show buyer control and support rejection.\n• Strong red bodies with upper wicks indicate seller pressure near resistance.\n• Small Doji or spinning-top candles signal indecision and possible reversal."
            }
        }

        // 9. Support & Resistance / Trend
        if (containsAny(
                lower,
                "সাপোর্ট", "রেজিস্ট্যান্স", "ট্রেন্ড", "ব্রেকআউট", "বুলিশ", "বেয়ারিশ",
                "support", "resistance", "trend", "breakout", "bullish", "bearish"
            )
        ) {
            return if (language == AiLanguage.BENGALI) {
                "ট্রেন্ড ও সাপোর্ট-রেজিস্ট্যান্স বুঝতে সবসময় Higher High/Higher Low (বুলিশ) অথবা Lower High/Lower Low (বেয়ারিশ) লক্ষ্য করুন। যে লেভেলে দাম বারবার ফিরে যায় সেটি সাপোর্ট, আর যেখান থেকে নিচে নামে সেটি রেজিস্ট্যান্স।"
            } else {
                "Look for Higher Highs & Higher Lows for bullish trends, and Lower Highs & Lower Lows for bearish trends. Repeated bounce floors act as Support, while rejection ceilings act as Resistance."
            }
        }

        // 10. Risk & Money Management
        if (containsAny(
                lower,
                "ঝুঁকি", "মানি ম্যানেজমেন্ট", "লস", "বাজেট", "নিরাপদ",
                "risk", "money management", "loss", "stop loss", "safe"
            )
        ) {
            return if (language == AiLanguage.BENGALI) {
                "ঝুঁকি নিয়ন্ত্রণের সেরা নিয়ম হলো এক ট্রেডে মোট ব্যালেন্সের ১-২ শতাংশের বেশি ঝুঁকি না নেওয়া এবং নির্দিষ্ট দৈনিক স্টপ-লস মেনে চলা।"
            } else {
                "Best risk management practice is risking no more than 1–2% of capital per trade and honoring a strict daily stop-loss limit."
            }
        }

        // 11. Time & Date
        if (containsAny(lower, "সময়", "কটা বাজে", "তারিখ", "আজ কি বার", "time", "date", "today")) {
            val locale = if (language == AiLanguage.BENGALI) Locale.forLanguageTag("bn-BD") else Locale.US
            val formatted = SimpleDateFormat("EEEE, dd MMM yyyy • hh:mm a", locale).format(Date())
            return if (language == AiLanguage.BENGALI) {
                "বর্তমান ডিভাইসের সময় ও তারিখ: $formatted।"
            } else {
                "Current device date and time: $formatted."
            }
        }

        // 12. Thank you / Bye
        if (containsAny(lower, "ধন্যবাদ", "ভালো থেকো", "আল্লাহ হাফেজ", "thanks", "thank you", "bye")) {
            return if (language == AiLanguage.BENGALI) {
                "আপনাকেও অসংখ্য ধন্যবাদ! যেকোনো সময় আমাকে ডাকতে পারেন।"
            } else {
                "You're very welcome! Ask me anytime you need help."
            }
        }

        // 13. Graceful fallback if online search found no direct match or device is offline
        return if (language == AiLanguage.BENGALI) {
            "\"$raw\" বিষয়ে অনলাইনে সরাসরি সংক্ষিপ্ত উত্তর পাওয়া যায়নি অথবা ইন্টারনেট সংযোগ দুর্বল। আপনি আরও নির্দিষ্ট নাম বা বিষয় লিখে জিজ্ঞাসা করতে পারেন (যেমন: 'ডলার রেট', 'বিটকয়েন দাম', 'ঢাকার আবহাওয়া', 'কৃত্রিম বুদ্ধিমত্তা কী?')।"
        } else {
            "I couldn't retrieve a direct online summary for \"$raw\" right now. Try asking a specific topic, live FX/crypto rate (e.g., 'USD to BDT', 'Bitcoin price'), weather ('Weather in Dhaka'), or scan a chart."
        }
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean =
        keywords.any { text.contains(it) }

    private fun tryEvaluateArithmetic(input: String): String? {
        val normalized = input
            .replace("×", "*")
            .replace("x", "*")
            .replace("÷", "/")
            .replace("=", "")
            .trim()
        val match = Regex("""^\s*(-?\d+(?:\.\d+)?)\s*([+\-*/%])\s*(-?\d+(?:\.\d+)?)\s*$""")
            .matchEntire(normalized) ?: return null

        val a = match.groupValues[1].toDoubleOrNull() ?: return null
        val op = match.groupValues[2]
        val b = match.groupValues[3].toDoubleOrNull() ?: return null

        val res = when (op) {
            "+" -> a + b
            "-" -> a - b
            "*" -> a * b
            "/" -> if (b == 0.0) return null else a / b
            "%" -> if (b == 0.0) return null else a % b
            else -> return null
        }

        return if (res % 1.0 == 0.0) {
            res.toLong().toString()
        } else {
            String.format(Locale.US, "%.4f", res).trimEnd('0').trimEnd('.')
        }
    }
}
