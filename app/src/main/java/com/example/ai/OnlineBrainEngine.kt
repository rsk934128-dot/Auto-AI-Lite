package com.example.ai

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val TAG = "OnlineBrainEngine"
private const val USER_AGENT = "AutoAILiteAndroid/1.0 (https://autoailite.local)"

/**
 * Zero-billing Online Brain powered by real-time public REST endpoints:
 * - Wikipedia (bn & en) for Bengali/English encyclopedia & general knowledge
 * - DuckDuckGo Instant Answer API for definitions, people, tech & facts
 * - Open Exchange Rates API (open.er-api.com) for live FX currency rates
 * - CoinGecko API for live Bitcoin & major cryptocurrency prices
 * - Open-Meteo Geocoding & Forecast APIs for live global weather
 */
object OnlineBrainEngine {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    suspend fun answerOnline(
        rawQuery: String,
        language: AiLanguage
    ): String? = withContext(Dispatchers.IO) {
        val lower = rawQuery.lowercase()

        // 1. Live Cryptocurrency query
        if (containsAny(
                lower,
                "bitcoin", "btc", "ethereum", "eth", "solana", "sol", "crypto", "usdt",
                "বিটকয়েন", "ইথেরিয়াম", "ক্রিপ্টো"
            )
        ) {
            fetchCryptoSummary(lower, language)?.let { return@withContext it }
        }

        // 2. Live Forex / Currency Exchange Rate query
        if (containsAny(
                lower,
                "usd", "eur", "gbp", "brl", "bdt", "inr", "jpy", "cad", "aud",
                "dollar", "euro", "taka", "rate", "exchange", "forex",
                "ডলার", "ইউরো", "টাকা", "রেট", "দাম", "কারেন্সি"
            )
        ) {
            fetchForexSummary(lower, language)?.let { return@withContext it }
        }

        // 3. Live Weather query
        if (containsAny(
                lower,
                "weather", "temperature", "rain", "forecast", "humidity",
                "আবহাওয়া", "আবহাওয়া", "তাপমাত্রা", "বৃষ্টি", "গরম", "ঠান্ডা"
            )
        ) {
            fetchWeatherSummary(rawQuery, language)?.let { return@withContext it }
        }

        // 4. General Knowledge & Encyclopedic Online Brain (Wikipedia BN/EN + DuckDuckGo)
        fetchKnowledgeSummary(rawQuery, language)
    }

    suspend fun fetchLivePairSpotNote(
        pairLabel: String,
        language: AiLanguage
    ): String? = withContext(Dispatchers.IO) {
        val clean = pairLabel.uppercase().replace("OTC", "").replace("(", "").replace(")", "").trim()
        val parts = clean.split("/")
        if (parts.size != 2) return@withContext null
        val base = parts[0].trim()
        val quote = parts[1].trim()
        if (base.length != 3 || quote.length != 3) return@withContext null

        val json = getJson("https://open.er-api.com/v6/latest/${urlEncode(base)}") ?: return@withContext null
        val rates = json.optJSONObject("rates") ?: return@withContext null
        if (!rates.has(quote)) return@withContext null
        val rate = rates.optDouble(quote, -1.0)
        if (rate <= 0.0) return@withContext null
        val formatted = String.format(Locale.US, "%.4f", rate)
        if (language == AiLanguage.BENGALI) {
            "লাইভ অনলাইন স্পট রেট: 1 $base = $formatted $quote।"
        } else {
            "Live online spot rate: 1 $base = $formatted $quote."
        }
    }

    private fun fetchCryptoSummary(lower: String, language: AiLanguage): String? {
        val json = getJson(
            "https://api.coingecko.com/api/v3/simple/price?ids=bitcoin,ethereum,solana&vs_currencies=usd,bdt&include_24hr_change=true"
        ) ?: return null

        val btc = json.optJSONObject("bitcoin")
        val eth = json.optJSONObject("ethereum")
        val sol = json.optJSONObject("solana")

        fun formatCoin(name: String, obj: JSONObject?): String? {
            obj ?: return null
            val usd = obj.optDouble("usd", 0.0)
            val bdt = obj.optDouble("bdt", 0.0)
            val chg = obj.optDouble("usd_24h_change", 0.0)
            if (usd <= 0.0) return null
            val sign = if (chg >= 0) "+" else ""
            return String.format(
                Locale.US,
                "%s: $%,.2f (৳%,.0f) [%s%.2f%% 24h]",
                name,
                usd,
                bdt,
                sign,
                chg
            )
        }

        val lines = buildList {
            if (lower.contains("eth") || lower.contains("ইথেরিয়াম") || (!lower.contains("btc") && !lower.contains("bitcoin") && !lower.contains("বিটকয়েন") && !lower.contains("sol"))) {
                formatCoin("Ethereum (ETH)", eth)?.let { add(it) }
            }
            if (lower.contains("btc") || lower.contains("bitcoin") || lower.contains("বিটকয়েন") || (!lower.contains("eth") && !lower.contains("sol"))) {
                formatCoin("Bitcoin (BTC)", btc)?.let { add(it) }
            }
            if (lower.contains("sol") || (!lower.contains("btc") && !lower.contains("bitcoin") && !lower.contains("বিটকয়েন") && !lower.contains("eth"))) {
                formatCoin("Solana (SOL)", sol)?.let { add(it) }
            }
        }
        if (lines.isEmpty()) return null

        return if (language == AiLanguage.BENGALI) {
            "লাইভ অনলাইন ক্রিপ্টো মার্কেট আপডেট:\n• ${lines.joinToString("\n• ")}"
        } else {
            "Live online crypto market prices:\n• ${lines.joinToString("\n• ")}"
        }
    }

    private fun fetchForexSummary(lower: String, language: AiLanguage): String? {
        val pairMatch = Regex("""\b([a-z]{3})\s*/\s*([a-z]{3})\b""").find(lower)
        val base = when {
            pairMatch != null -> pairMatch.groupValues[1].uppercase()
            lower.contains("eur") || lower.contains("ইউরো") -> "EUR"
            lower.contains("gbp") -> "GBP"
            else -> "USD"
        }
        val targets = when {
            pairMatch != null -> listOf(pairMatch.groupValues[2].uppercase())
            base == "USD" -> listOf("BDT", "EUR", "GBP", "BRL", "INR")
            else -> listOf("USD", "BDT")
        }

        val json = getJson("https://open.er-api.com/v6/latest/$base") ?: return null
        val rates = json.optJSONObject("rates") ?: return null

        val items = targets.mapNotNull { code ->
            if (!rates.has(code)) null
            else {
                val value = rates.optDouble(code, -1.0)
                if (value > 0.0) "1 $base = ${String.format(Locale.US, "%.2f", value)} $code" else null
            }
        }
        if (items.isEmpty()) return null

        return if (language == AiLanguage.BENGALI) {
            "লাইভ অনলাইন কারেন্সি এক্সচেঞ্জ রেট ($base):\n• ${items.joinToString("\n• ")}"
        } else {
            "Live online exchange rates ($base):\n• ${items.joinToString("\n• ")}"
        }
    }

    private fun fetchWeatherSummary(rawQuery: String, language: AiLanguage): String? {
        val city = extractCityName(rawQuery)
        val geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name=${urlEncode(city)}&count=1&language=en&format=json"
        val geoJson = getJson(geoUrl) ?: return null
        val results = geoJson.optJSONArray("results") ?: return null
        if (results.length() == 0) return null
        val loc = results.getJSONObject(0)
        val name = loc.optString("name", city)
        val country = loc.optString("country", "")
        val lat = loc.optDouble("latitude", Double.NaN)
        val lon = loc.optDouble("longitude", Double.NaN)
        if (lat.isNaN() || lon.isNaN()) return null

        val forecastUrl =
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code"
        val weatherJson = getJson(forecastUrl) ?: return null
        val current = weatherJson.optJSONObject("current") ?: return null
        val temp = current.optDouble("temperature_2m", Double.NaN)
        val humidity = current.optInt("relative_humidity_2m", -1)
        val wind = current.optDouble("wind_speed_10m", Double.NaN)
        val code = current.optInt("weather_code", 0)
        if (temp.isNaN()) return null

        val condition = describeWeatherCode(code, language)
        val place = if (country.isNotBlank()) "$name, $country" else name

        return if (language == AiLanguage.BENGALI) {
            "$place-এর বর্তমান লাইভ আবহাওয়া: $condition, তাপমাত্রা ${String.format(Locale.US, "%.1f", temp)}°C, আর্দ্রতা $humidity% এবং বাতাসের গতি ${String.format(Locale.US, "%.1f", wind)} কিমি/ঘণ্টা।"
        } else {
            "Live weather in $place: $condition, temperature ${String.format(Locale.US, "%.1f", temp)}°C, humidity $humidity%, wind ${String.format(Locale.US, "%.1f", wind)} km/h."
        }
    }

    private fun fetchKnowledgeSummary(rawQuery: String, language: AiLanguage): String? {
        val topic = extractSearchTopic(rawQuery)
        if (topic.length < 2) return null

        if (language == AiLanguage.BENGALI) {
            // Try Bengali Wikipedia first for natural Bengali answers
            queryWikipedia(topic, "bn")?.let { (title, summary) ->
                return "$title — ${trimToSentences(summary, 3)}"
            }
        }

        // Try DuckDuckGo Instant Answer for direct definitions/entities
        queryDuckDuckGo(topic)?.let { ddg ->
            return if (language == AiLanguage.BENGALI) {
                "অনলাইন তথ্য ($topic):\n${trimToSentences(ddg, 3)}"
            } else {
                trimToSentences(ddg, 3)
            }
        }

        // Try English Wikipedia
        queryWikipedia(topic, "en")?.let { (title, summary) ->
            return if (language == AiLanguage.BENGALI) {
                "অনলাইন রেফারেন্স ($title):\n${trimToSentences(summary, 3)}"
            } else {
                "$title — ${trimToSentences(summary, 3)}"
            }
        }

        return null
    }

    private fun queryWikipedia(topic: String, wikiLang: String): Pair<String, String>? {
        val searchUrl =
            "https://$wikiLang.wikipedia.org/w/api.php?action=query&list=search&srsearch=${urlEncode(topic)}&srlimit=3&utf8=1&format=json"
        val searchJson = getJson(searchUrl) ?: return null
        val results = searchJson.optJSONObject("query")?.optJSONArray("search") ?: return null
        for (i in 0 until results.length()) {
            val title = results.optJSONObject(i)?.optString("title").orEmpty()
            if (title.isBlank()) continue
            val encodedTitle = urlEncode(title.replace(" ", "_")).replace("+", "%20")
            val summaryUrl = "https://$wikiLang.wikipedia.org/api/rest_v1/page/summary/$encodedTitle"
            val summaryJson = getJson(summaryUrl) ?: continue
            val type = summaryJson.optString("type", "")
            val extract = summaryJson.optString("extract", "").trim()
            if (type != "disambiguation" && extract.length >= 30) {
                return summaryJson.optString("title", title) to extract
            }
        }
        return null
    }

    private fun queryDuckDuckGo(topic: String): String? {
        val url = "https://api.duckduckgo.com/?q=${urlEncode(topic)}&format=json&no_html=1&skip_disambig=1"
        val json = getJson(url) ?: return null
        val abstractText = json.optString("AbstractText", "").trim()
        if (abstractText.length >= 25) return abstractText
        val answer = json.optString("Answer", "").trim()
        if (answer.length >= 10) return answer
        val definition = json.optString("Definition", "").trim()
        if (definition.length >= 20) return definition
        val related = json.optJSONArray("RelatedTopics")
        if (related != null && related.length() > 0) {
            val firstText = related.optJSONObject(0)?.optString("Text", "").orEmpty().trim()
            if (firstText.length >= 25) return firstText
        }
        return null
    }

    private fun getJson(url: String): JSONObject? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) null else JSONObject(body)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Online lookup failed for $url: ${e.message}")
            null
        }
    }

    private fun extractSearchTopic(raw: String): String {
        val cleaned = raw
            .replace("?", " ")
            .replace("।", " ")
            .replace("!", " ")
            .trim()
        val fillers = listOf(
            "সম্পর্কে বলো", "সম্পর্কে কিছু বলো", "কাকে বলে", "বলো তো", "জানাও", "ব্যাখ্যা করো",
            "কি জিনিস", "কী জিনিস", "কে ছিলেন", "কে ছিল", "মানে কি", "কিভাবে কাজ করে",
            "what is a", "what is an", "what is", "who is", "who was", "tell me about",
            "explain", "define", "meaning of", "history of", "কি", "কী", "কে", "বলো"
        )
        var result = cleaned
        for (phrase in fillers) {
            result = result.replace(Regex("(?i)\\b${Regex.escape(phrase)}\\b"), " ")
            result = result.replace(phrase, " ")
        }
        return result.replace(Regex("\\s+"), " ").trim().ifBlank { cleaned }
    }

    private fun extractCityName(raw: String): String {
        val lower = raw.lowercase()
        val knownBn = mapOf(
            "ঢাকা" to "Dhaka",
            "চট্টগ্রাম" to "Chattogram",
            "সিলেট" to "Sylhet",
            "রাজশাহী" to "Rajshahi",
            "খুলনা" to "Khulna",
            "বরিশাল" to "Barishal",
            "রংপুর" to "Rangpur",
            "কলকাতা" to "Kolkata",
            "দিল্লি" to "Delhi",
            "লন্ডন" to "London",
            "নিউ ইয়র্ক" to "New York",
            "দুবাই" to "Dubai"
        )
        for ((bn, en) in knownBn) {
            if (lower.contains(bn)) return en
        }
        val inMatch = Regex("""(?i)\b(?:in|at|of)\s+([a-zA-Z\s]{2,25})""").find(raw)
        if (inMatch != null) {
            return inMatch.groupValues[1].trim()
        }
        return "Dhaka"
    }

    private fun describeWeatherCode(code: Int, language: AiLanguage): String {
        return if (language == AiLanguage.BENGALI) {
            when (code) {
                0 -> "পরিষ্কার আকাশ"
                1, 2, 3 -> "আংশিক মেঘলা"
                45, 48 -> "কুয়াশাচ্ছন্ন"
                51, 53, 55, 61, 63, 65, 80, 81, 82 -> "বৃষ্টিপাত"
                95, 96, 99 -> "বজ্রবৃষ্টি"
                else -> "স্বাভাবিক আবহাওয়া"
            }
        } else {
            when (code) {
                0 -> "Clear sky"
                1, 2, 3 -> "Partly cloudy"
                45, 48 -> "Foggy"
                51, 53, 55, 61, 63, 65, 80, 81, 82 -> "Rainy"
                95, 96, 99 -> "Thunderstorm"
                else -> "Moderate conditions"
            }
        }
    }

    private fun trimToSentences(text: String, maxSentences: Int): String {
        val clean = text.replace(Regex("\\s+"), " ").trim()
        val parts = clean.split(Regex("(?<=[.!?।])\\s+"))
        return parts.take(maxSentences).joinToString(" ").ifBlank { clean }
    }

    private fun urlEncode(value: String): String =
        URLEncoder.encode(value, "UTF-8")

    private fun containsAny(text: String, vararg keywords: String): Boolean =
        keywords.any { text.contains(it) }
}
