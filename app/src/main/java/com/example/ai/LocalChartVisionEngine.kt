package com.example.ai

import android.graphics.Bitmap
import android.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * On-device computer-vision analyzer that inspects captured screens, screenshots,
 * and candlestick charts pixel-by-pixel with zero cloud billing or API keys.
 */
object LocalChartVisionEngine {

    private data class SliceStats(
        var greenPixels: Int = 0,
        var redPixels: Int = 0,
        var brightPixels: Int = 0,
        var ySum: Double = 0.0,
        var yCount: Int = 0
    )

    suspend fun analyze(
        bitmap: Bitmap,
        userPrompt: String,
        language: AiLanguage
    ): ChartAnalysisResult = withContext(Dispatchers.Default) {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 8 || height <= 8) {
            return@withContext fallbackScreenResult(language)
        }

        // Focus inside active content viewport (avoiding status bar / nav bar edges)
        val startX = (width * 0.05f).toInt().coerceAtLeast(0)
        val endX = (width * 0.95f).toInt().coerceAtMost(width)
        val startY = (height * 0.10f).toInt().coerceAtLeast(0)
        val endY = (height * 0.88f).toInt().coerceAtMost(height)

        val roiWidth = (endX - startX).coerceAtLeast(1)
        val roiHeight = (endY - startY).coerceAtLeast(1)
        val stepX = (roiWidth / 220).coerceAtLeast(1)
        val stepY = (roiHeight / 150).coerceAtLeast(1)

        val sliceCount = 16
        val slices = Array(sliceCount) { SliceStats() }
        val rowActivity = IntArray(20)

        var totalSampled = 0
        var totalGreen = 0
        var totalRed = 0
        var totalBlueCyan = 0
        var lumaSum = 0.0
        var darkCount = 0
        var lightCount = 0
        var edgeTransitions = 0

        val pixels = IntArray(width)
        var y = startY
        while (y < endY) {
            bitmap.getPixels(pixels, 0, width, 0, y, width, 1)
            val rowBucket = (((y - startY).toFloat() / roiHeight) * rowActivity.size)
                .toInt()
                .coerceIn(0, rowActivity.lastIndex)

            var prevLuma = -1f
            var x = startX
            while (x < endX) {
                val px = pixels[x]
                val r = Color.red(px)
                val g = Color.green(px)
                val b = Color.blue(px)

                val luma = 0.299f * r + 0.587f * g + 0.114f * b
                lumaSum += luma
                if (luma < 90f) darkCount++ else if (luma > 180f) lightCount++
                if (prevLuma >= 0f && abs(luma - prevLuma) > 34f) {
                    edgeTransitions++
                }
                prevLuma = luma

                val sliceIdx = (((x - startX).toFloat() / roiWidth) * sliceCount)
                    .toInt()
                    .coerceIn(0, sliceCount - 1)
                val slice = slices[sliceIdx]

                val isGreenCandle = g > 72 && g > (r * 1.18f) && g > (b * 1.10f)
                val isRedCandle = r > 78 && r > (g * 1.22f) && r > (b * 1.15f)
                val isCyanAccent = b > 110 && g > 95 && b > (r * 1.25f)

                when {
                    isGreenCandle -> {
                        totalGreen++
                        slice.greenPixels++
                        slice.ySum += (y - startY).toDouble() / roiHeight
                        slice.yCount++
                        rowActivity[rowBucket]++
                    }
                    isRedCandle -> {
                        totalRed++
                        slice.redPixels++
                        slice.ySum += (y - startY).toDouble() / roiHeight
                        slice.yCount++
                        rowActivity[rowBucket]++
                    }
                    isCyanAccent -> {
                        totalBlueCyan++
                        slice.brightPixels++
                    }
                }

                totalSampled++
                x += stepX
            }
            y += stepY
        }

        if (totalSampled == 0) {
            return@withContext fallbackScreenResult(language)
        }

        val candlePixelRatio = (totalGreen + totalRed).toFloat() / totalSampled.toFloat()
        val activeSlices = slices.count { it.greenPixels + it.redPixels >= 3 }
        val isChartDetected = candlePixelRatio >= 0.0035f && activeSlices >= 3

        val detectedPair = extractPairFromPrompt(userPrompt)

        if (!isChartDetected) {
            return@withContext buildGeneralScreenResult(
                language = language,
                avgLuma = (lumaSum / totalSampled).toFloat(),
                darkRatio = darkCount.toFloat() / totalSampled,
                lightRatio = lightCount.toFloat() / totalSampled,
                edgeRatio = edgeTransitions.toFloat() / totalSampled,
                accentRatio = (totalGreen + totalRed + totalBlueCyan).toFloat() / totalSampled
            )
        }

        // Compute temporally weighted buyer vs seller strength (recent right-side slices weighted 2.3x)
        var weightedGreen = 0.0
        var weightedRed = 0.0
        for (i in 0 until sliceCount) {
            val weight = if (i >= 10) 2.3 else if (i >= 6) 1.3 else 0.8
            weightedGreen += slices[i].greenPixels * weight
            weightedRed += slices[i].redPixels * weight
        }

        val totalWeighted = (weightedGreen + weightedRed).coerceAtLeast(1.0)
        val rawBuyerPct = ((weightedGreen / totalWeighted) * 100.0).roundToInt()
        val buyerPct = rawBuyerPct.coerceIn(12, 88)
        val sellerPct = (100 - buyerPct).coerceIn(12, 88)

        // Compare early candle height vs recent candle height (lower Y = higher price)
        val earlyYValues = slices.slice(2..7).filter { it.yCount > 0 }.map { it.ySum / it.yCount }
        val recentYValues = slices.slice(10..15).filter { it.yCount > 0 }.map { it.ySum / it.yCount }
        val earlyY = if (earlyYValues.isNotEmpty()) earlyYValues.average() else 0.5
        val recentY = if (recentYValues.isNotEmpty()) recentYValues.average() else 0.5
        val yDelta = earlyY - recentY // positive => moved higher on screen (bullish)

        // Count consecutive recent candle bias in rightmost slices
        val recentBiases = slices.slice(11..15).mapNotNull { s ->
            when {
                s.greenPixels > s.redPixels * 1.15 -> 1
                s.redPixels > s.greenPixels * 1.15 -> -1
                else -> null
            }
        }
        val recentGreenStreak = recentBiases.takeLastWhile { it == 1 }.size
        val recentRedStreak = recentBiases.takeLastWhile { it == -1 }.size

        val trendDirection = when {
            buyerPct >= 57 || (yDelta > 0.045 && buyerPct >= 52) -> "BULLISH"
            sellerPct >= 57 || (yDelta < -0.045 && sellerPct >= 52) -> "BEARISH"
            else -> "NEUTRAL"
        }

        val tradeSignal = when {
            trendDirection == "BULLISH" && (buyerPct >= 56 || recentGreenStreak >= 2) -> "BUY"
            trendDirection == "BEARISH" && (sellerPct >= 56 || recentRedStreak >= 2) -> "SELL"
            else -> "WAIT"
        }

        val signalConfidencePercent = when (tradeSignal) {
            "BUY" -> (buyerPct + recentGreenStreak * 4).coerceIn(55, 92)
            "SELL" -> (sellerPct + recentRedStreak * 4).coerceIn(55, 92)
            else -> (100 - abs(buyerPct - sellerPct) * 2).coerceIn(35, 65)
        }

        // Find strongest horizontal support/resistance row zone
        val peakRow = rowActivity.indices.maxByOrNull { rowActivity[it] } ?: 10
        val zonePercentFromBottom = (100 - ((peakRow.toFloat() / rowActivity.size) * 100f).roundToInt())
            .coerceIn(10, 90)

        val subject = detectedPair ?: if (language == AiLanguage.BENGALI) {
            "লাইভ মার্কেট চার্ট"
        } else {
            "Live Market Chart"
        }

        val candlePattern = buildCandlePatternLabel(
            language = language,
            trendDirection = trendDirection,
            recentGreenStreak = recentGreenStreak,
            recentRedStreak = recentRedStreak
        )

        val spokenSummary = buildChartSpokenSummary(
            language = language,
            subject = subject,
            trendDirection = trendDirection,
            tradeSignal = tradeSignal,
            signalConfidencePercent = signalConfidencePercent,
            buyerPct = buyerPct,
            sellerPct = sellerPct,
            yDelta = yDelta,
            recentGreenStreak = recentGreenStreak,
            recentRedStreak = recentRedStreak
        )

        val keyPoints = if (language == AiLanguage.BENGALI) {
            listOf(
                "এআই সিগন্যাল: $tradeSignal ($signalConfidencePercent% কনফিডেন্স)।",
                "বায়ার বনাম সেলার শক্তি: $buyerPct% বায়ার / $sellerPct% সেলার (শেষ ক্যান্ডেলগুলোতে বেশি গুরুত্ব দেওয়া হয়েছে)।",
                "ক্যান্ডেল স্ট্রাকচার: $candlePattern।",
                "প্রাইস জোন ও অ্যাক্টিভিটি: চার্টের নিচ থেকে প্রায় $zonePercentFromBottom% উচ্চতায় সবচেয়ে বেশি ক্যান্ডেল অ্যাক্টিভিটি (সাপোর্ট/রেজিস্ট্যান্স জোন) দেখা যাচ্ছে।"
            )
        } else {
            listOf(
                "AI Trade Signal: $tradeSignal ($signalConfidencePercent% confidence).",
                "Buyer vs Seller Momentum: $buyerPct% Buyers / $sellerPct% Sellers weighted toward recent candles.",
                "Observed Structure: $candlePattern.",
                "Key Price Cluster: Highest candle density sits around $zonePercentFromBottom% height (potential S/R zone)."
            )
        }

        val riskNote = if (language == AiLanguage.BENGALI) {
            "সতর্কতা: এটি স্ক্রিনের ক্যান্ডেল প্যাটার্ন ভিত্তিক প্রযুক্তিগত বিশ্লেষণ ও পেপার ট্রেড সিগন্যাল। রিয়েল ট্রেডিংয়ে সবসময় ঝুঁকি থাকে—চূড়ান্ত সিদ্ধান্ত আপনার।"
        } else {
            "Risk Note: Based on visible candle momentum only (paper signal). Real trading always carries risk."
        }

        ChartAnalysisResult(
            subjectName = subject,
            trendDirection = trendDirection,
            buyerStrengthPercent = buyerPct,
            sellerStrengthPercent = sellerPct,
            tradeSignal = tradeSignal,
            signalConfidencePercent = signalConfidencePercent,
            candlePattern = candlePattern,
            spokenSummary = spokenSummary,
            keyPoints = keyPoints,
            riskNote = riskNote
        )
    }

    private fun extractPairFromPrompt(prompt: String): String? {
        val regex = Regex("""\b([A-Z]{3}/[A-Z]{3}(?:\s*\(?OTC\)?)?)\b""")
        return regex.find(prompt.uppercase())?.groupValues?.getOrNull(1)
    }

    private fun buildCandlePatternLabel(
        language: AiLanguage,
        trendDirection: String,
        recentGreenStreak: Int,
        recentRedStreak: Int
    ): String {
        return if (language == AiLanguage.BENGALI) {
            when {
                recentGreenStreak >= 3 -> "পরপর সবুজ বুলিশ ক্যান্ডেল (Strong Upward Push)"
                recentRedStreak >= 3 -> "পরপর লাল বেয়ারিশ ক্যান্ডেল (Strong Downward Push)"
                trendDirection == "BULLISH" -> "উর্ধ্বমুখী সবুজ মোমেন্টাম প্যাটার্ন"
                trendDirection == "BEARISH" -> "নিম্নমুখী লাল চাপ প্যাটার্ন"
                else -> "সবুজ ও লাল মিশ্রিত সাইডওয়েজ কনসলিডেশন"
            }
        } else {
            when {
                recentGreenStreak >= 3 -> "Consecutive Green Bullish Streak"
                recentRedStreak >= 3 -> "Consecutive Red Bearish Streak"
                trendDirection == "BULLISH" -> "Higher Bullish Candle Momentum"
                trendDirection == "BEARISH" -> "Bearish Selling Pressure"
                else -> "Mixed Red & Green Consolidation"
            }
        }
    }

    private fun buildChartSpokenSummary(
        language: AiLanguage,
        subject: String,
        trendDirection: String,
        tradeSignal: String,
        signalConfidencePercent: Int,
        buyerPct: Int,
        sellerPct: Int,
        yDelta: Double,
        recentGreenStreak: Int,
        recentRedStreak: Int
    ): String {
        return if (language == AiLanguage.BENGALI) {
            when (trendDirection) {
                "BULLISH" -> buildString {
                    append("$subject স্ক্যান করে $tradeSignal (বাই) সিগন্যাল এবং $signalConfidencePercent% কনফিডেন্স পাওয়া গেছে। ")
                    if (recentGreenStreak >= 2) {
                        append("শেষ দিকের ক্যান্ডেলগুলো পরপর সবুজ রয়েছে এবং ")
                    }
                    append("বায়ারদের শক্তি প্রায় $buyerPct শতাংশ ও সেলারদের চাপ $sellerPct শতাংশ।")
                    if (yDelta > 0.04) {
                        append(" প্রাইস উপরের দিকে মুভ করছে।")
                    }
                }
                "BEARISH" -> buildString {
                    append("$subject স্ক্যান করে $tradeSignal (সেল) সিগন্যাল এবং $signalConfidencePercent% কনফিডেন্স পাওয়া গেছে। ")
                    if (recentRedStreak >= 2) {
                        append("সাম্প্রতিক ক্যান্ডেলগুলো লাল রঙের এবং ")
                    }
                    append("সেলারদের শক্তি প্রায় $sellerPct শতাংশ ও বায়ারদের শক্তি $buyerPct শতাংশ।")
                    if (yDelta < -0.04) {
                        append(" প্রাইস নিচের সাপোর্টের দিকে নামছে।")
                    }
                }
                else -> "$subject স্ক্যানে মার্কেট এখন সাইডওয়েজ বা নিউট্রাল রেঞ্জে রয়েছে—সিগন্যাল WAIT ($signalConfidencePercent%)। বায়ার $buyerPct% এবং সেলার $sellerPct% প্রায় সমান শক্তি দেখাচ্ছে।"
            }
        } else {
            when (trendDirection) {
                "BULLISH" ->
                    "$subject shows a $tradeSignal signal ($signalConfidencePercent% confidence) with buyers holding $buyerPct% strength versus $sellerPct% sellers."
                "BEARISH" ->
                    "$subject shows a $tradeSignal signal ($signalConfidencePercent% confidence) with sellers holding $sellerPct% strength versus $buyerPct% buyers."
                else ->
                    "$subject is moving sideways with balanced buyer ($buyerPct%) and seller ($sellerPct%) pressure — signal is WAIT ($signalConfidencePercent%)."
            }
        }
    }

    private fun buildGeneralScreenResult(
        language: AiLanguage,
        avgLuma: Float,
        darkRatio: Float,
        lightRatio: Float,
        edgeRatio: Float,
        accentRatio: Float
    ): ChartAnalysisResult {
        val isDarkUi = darkRatio > lightRatio
        val buyerProxy = (50 + ((accentRatio * 200f).roundToInt())).coerceIn(45, 70)
        val sellerProxy = 100 - buyerProxy

        return if (language == AiLanguage.BENGALI) {
            val themeLabel = if (isDarkUi) "ডার্ক থিম ইন্টারফেস" else "লাইট থিম ইন্টারফেস"
            val densityLabel = if (edgeRatio > 0.08f) "প্রচুর টেক্সট বা কার্ড কন্টেন্ট" else "পরিচ্ছন্ন ভিজ্যুয়াল লেআউট"
            ChartAnalysisResult(
                subjectName = "স্ক্রিন ওভারভিউ",
                trendDirection = "GENERAL_SCREEN",
                buyerStrengthPercent = buyerProxy,
                sellerStrengthPercent = sellerProxy,
                tradeSignal = "WAIT",
                signalConfidencePercent = 0,
                candlePattern = "$themeLabel • $densityLabel",
                spokenSummary = "আপনার স্ক্রিনটি স্ক্যান করা হয়েছে। এখানে ট্রেডিং ক্যান্ডেলস্টিক চার্ট দেখা যাচ্ছে না, বরং একটি $themeLabel এবং $densityLabel দৃশ্যমান। আপনি কোনো চার্ট বা স্ক্রিনশট খুলে আবার স্ক্যান করতে পারেন।",
                keyPoints = listOf(
                    "ভিজ্যুয়াল মোড: $themeLabel (গড় উজ্জ্বলতা ${avgLuma.roundToInt()}/255)।",
                    "কন্টেন্ট ঘনত্ব: স্ক্রিনে $densityLabel শনাক্ত হয়েছে।",
                    "টিপস: ট্রেডিং চার্ট বিশ্লেষণের জন্য ব্রাউজার বা ট্রেডিং অ্যাপে চার্ট খুলে অর্ভ থেকে স্ক্যান করুন।"
                ),
                riskNote = "Auto AI অফলাইন ভিশন ইঞ্জিন সক্রিয় — কোনো বিলিং ছাড়াই কাজ করছে।"
            )
        } else {
            val themeLabel = if (isDarkUi) "Dark UI" else "Light UI"
            val densityLabel = if (edgeRatio > 0.08f) "dense text/card content" else "clean minimal layout"
            ChartAnalysisResult(
                subjectName = "Screen Overview",
                trendDirection = "GENERAL_SCREEN",
                buyerStrengthPercent = buyerProxy,
                sellerStrengthPercent = sellerProxy,
                tradeSignal = "WAIT",
                signalConfidencePercent = 0,
                candlePattern = "$themeLabel • $densityLabel",
                spokenSummary = "Screen scan complete. No candlestick chart was detected on this screen; it appears to be a $themeLabel with $densityLabel. Open any market chart and tap scan again for buyer/seller momentum.",
                keyPoints = listOf(
                    "Display Theme: $themeLabel (avg brightness ${avgLuma.roundToInt()}/255).",
                    "Layout Density: Detected $densityLabel on screen.",
                    "Tip: Switch to any chart app or Demo Chart and tap Scan to read candle momentum."
                ),
                riskNote = "Powered by Auto AI on-device vision — zero billing required."
            )
        }
    }

    private fun fallbackScreenResult(language: AiLanguage): ChartAnalysisResult {
        return if (language == AiLanguage.BENGALI) {
            ChartAnalysisResult(
                subjectName = "স্ক্রিন বিশ্লেষণ",
                trendDirection = "NEUTRAL",
                buyerStrengthPercent = 50,
                sellerStrengthPercent = 50,
                candlePattern = "সীমিত ভিজ্যুয়াল তথ্য",
                spokenSummary = "স্ক্রিন ফ্রেমটি পুরোপুরি পড়া যায়নি। অনুগ্রহ করে চার্ট বা স্ক্রিনটি স্পষ্টভাবে খুলে আবার চেষ্টা করুন।",
                keyPoints = listOf("স্ক্রিন ক্যাপচার রিসাইজ করে আবার স্ক্যান করুন।"),
                riskNote = "অফলাইন লোকাল এআই সক্রিয় আছে।"
            )
        } else {
            ChartAnalysisResult(
                subjectName = "Screen Overview",
                trendDirection = "NEUTRAL",
                buyerStrengthPercent = 50,
                sellerStrengthPercent = 50,
                candlePattern = "Limited frame detail",
                spokenSummary = "The captured frame had limited visual detail. Please open a clearer view and scan again.",
                keyPoints = listOf("Ensure the chart is visible on screen and try scanning again."),
                riskNote = "On-device AI active with zero billing."
            )
        }
    }
}
