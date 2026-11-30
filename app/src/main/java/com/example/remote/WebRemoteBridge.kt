package com.example.remote

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.MainActivity
import com.example.ai.AiLanguage
import com.example.ai.AnalysisUiState
import com.example.ai.AutoAiRepository
import com.example.ai.ChatMessage
import com.example.overlay.FloatingAiService
import com.example.overlay.RemoteServiceCommand
import com.example.overlay.ServiceStateBus
import com.example.voice.VoiceEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.Collections
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.abs

private const val TAG = "WebRemoteBridge"
private const val RELAY_HTTP_BASE = "https://ntfy.sh"
private const val RELAY_WS_BASE = "wss://ntfy.sh"
private const val MAX_PACKET_AGE_MS = 180_000L

private val Context.remoteControlDataStore by preferencesDataStore(name = "auto_ai_remote_control")
private val KEY_PAIRING_CODE = stringPreferencesKey("web_pairing_code")
private val KEY_WEB_ENABLED = booleanPreferencesKey("web_control_enabled")

enum class RemoteConnectionState {
    DISABLED,
    CONNECTING,
    CONNECTED,
    RECONNECTING
}

@OptIn(FlowPreview::class)
object WebRemoteBridge {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .pingInterval(25, TimeUnit.SECONDS)
            .build()
    }

    private val _isEnabled = MutableStateFlow(true)
    val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()

    private val _pairingCode = MutableStateFlow("")
    val pairingCode: StateFlow<String> = _pairingCode.asStateFlow()

    private val _connectionState = MutableStateFlow(RemoteConnectionState.DISABLED)
    val connectionState: StateFlow<RemoteConnectionState> = _connectionState.asStateFlow()

    private val _lastCommandLabel = MutableStateFlow<String?>(null)
    val lastCommandLabel: StateFlow<String?> = _lastCommandLabel.asStateFlow()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var initialized = false

    private var voiceEngine: VoiceEngine? = null
    private val aiRepository = AutoAiRepository()
    private var activeWebSocket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var remoteAiJob: Job? = null
    private var reconnectAttempt = 0
    private val processedCommandIds: MutableSet<String> = Collections.synchronizedSet(
        object : LinkedHashSet<String>() {
            override fun add(element: String): Boolean {
                if (size >= 150) {
                    val first = iterator().next()
                    remove(first)
                }
                return super.add(element)
            }
        }
    )

    @Synchronized
    fun ensureStarted(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
            voiceEngine = VoiceEngine(context.applicationContext)
        }
        if (initialized) return
        initialized = true

        scope.launch {
            loadPrefsAndStart()
        }

        scope.launch {
            combine(
                ServiceStateBus.isOverlayRunning,
                ServiceStateBus.isAiActive,
                ServiceStateBus.hasScreenProjection,
                ServiceStateBus.language,
                ServiceStateBus.autoSpeakReplies,
                ServiceStateBus.analysisState,
                ServiceStateBus.messages,
                ServiceStateBus.autoExecutePaperTrades,
                ServiceStateBus.paperOrders
            ) { values ->
                values.size
            }
                .debounce(350L)
                .collect {
                    if (_isEnabled.value && _pairingCode.value.isNotBlank()) {
                        publishStatusNow()
                    }
                }
        }

        // Stream live Battery & CPU telemetry periodically while connected
        scope.launch {
            while (true) {
                delay(4_000L)
                if (_isEnabled.value &&
                    _connectionState.value == RemoteConnectionState.CONNECTED &&
                    _pairingCode.value.isNotBlank()
                ) {
                    publishStatusNow()
                }
            }
        }
    }

    private suspend fun loadPrefsAndStart() {
        val ctx = appContext ?: return
        try {
            val prefs = ctx.remoteControlDataStore.data.first()
            val savedCode = prefs[KEY_PAIRING_CODE]
            val code = if (!savedCode.isNullOrBlank()) {
                savedCode
            } else {
                WebRemoteCrypto.generatePairingCode().also { generated ->
                    ctx.remoteControlDataStore.edit { it[KEY_PAIRING_CODE] = generated }
                }
            }
            val enabled = prefs[KEY_WEB_ENABLED] ?: true
            _pairingCode.value = code
            _isEnabled.value = enabled
            if (enabled) {
                connectSocket()
            } else {
                _connectionState.value = RemoteConnectionState.DISABLED
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to load remote control preferences", e)
            if (_pairingCode.value.isBlank()) {
                _pairingCode.value = WebRemoteCrypto.generatePairingCode()
            }
            if (_isEnabled.value) {
                connectSocket()
            }
        }
    }

    fun setEnabled(enabled: Boolean) {
        _isEnabled.value = enabled
        val ctx = appContext
        if (ctx != null) {
            scope.launch {
                try {
                    ctx.remoteControlDataStore.edit { it[KEY_WEB_ENABLED] = enabled }
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to save web control enabled state", e)
                }
            }
        }
        if (enabled) {
            reconnectAttempt = 0
            connectSocket()
        } else {
            disconnectSocket()
            _connectionState.value = RemoteConnectionState.DISABLED
        }
    }

    fun regeneratePairingCode() {
        val fresh = WebRemoteCrypto.generatePairingCode()
        _pairingCode.value = fresh
        _lastCommandLabel.value = null
        val ctx = appContext
        if (ctx != null) {
            scope.launch {
                try {
                    ctx.remoteControlDataStore.edit { it[KEY_PAIRING_CODE] = fresh }
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to persist regenerated pairing code", e)
                }
            }
        }
        if (_isEnabled.value) {
            reconnectAttempt = 0
            connectSocket()
        }
    }

    fun publishStatusNow(notice: String? = null) {
        val code = _pairingCode.value
        if (!_isEnabled.value || code.isBlank()) return
        scope.launch {
            try {
                val topic = WebRemoteCrypto.deriveTopic(code)
                val packet = buildStatusPacket(notice).toString()
                val encrypted = WebRemoteCrypto.encryptPacket(code, packet)
                val req = Request.Builder()
                    .url("$RELAY_HTTP_BASE/$topic")
                    .post(encrypted.toRequestBody("text/plain; charset=utf-8".toMediaType()))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        Log.w(TAG, "Status publish HTTP ${resp.code}")
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to publish status packet", e)
            }
        }
    }

    @Synchronized
    private fun connectSocket() {
        reconnectJob?.cancel()
        activeWebSocket?.cancel()
        activeWebSocket = null

        val code = _pairingCode.value
        if (!_isEnabled.value || code.isBlank()) {
            _connectionState.value = RemoteConnectionState.DISABLED
            return
        }

        _connectionState.value = RemoteConnectionState.CONNECTING
        val topic = WebRemoteCrypto.deriveTopic(code)
        val req = Request.Builder()
            .url("$RELAY_WS_BASE/$topic/ws?since=10s")
            .build()

        activeWebSocket = client.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                reconnectAttempt = 0
                _connectionState.value = RemoteConnectionState.CONNECTED
                publishStatusNow()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleRelayFrame(text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (activeWebSocket === webSocket && _isEnabled.value) {
                    scheduleReconnect()
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (activeWebSocket === webSocket && _isEnabled.value) {
                    Log.w(TAG, "WebSocket failure: ${t.message}")
                    scheduleReconnect()
                }
            }
        })
    }

    @Synchronized
    private fun disconnectSocket() {
        reconnectJob?.cancel()
        activeWebSocket?.cancel()
        activeWebSocket = null
    }

    private fun scheduleReconnect() {
        if (!_isEnabled.value) {
            _connectionState.value = RemoteConnectionState.DISABLED
            return
        }
        _connectionState.value = RemoteConnectionState.RECONNECTING
        reconnectJob?.cancel()
        val delayMs = (2000L shl reconnectAttempt.coerceAtMost(3)).coerceAtMost(20_000L)
        reconnectAttempt++
        reconnectJob = scope.launch {
            delay(delayMs)
            if (_isEnabled.value) {
                connectSocket()
            }
        }
    }

    private fun handleRelayFrame(rawFrame: String) {
        val code = _pairingCode.value
        if (code.isBlank()) return
        rawFrame.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEach
            try {
                val frame = JSONObject(trimmed)
                if (frame.optString("event") != "message") return@forEach
                val cipherPayload = frame.optString("message")
                if (cipherPayload.isBlank()) return@forEach
                val decrypted = WebRemoteCrypto.decryptPacket(code, cipherPayload) ?: return@forEach
                val packet = JSONObject(decrypted)
                if (packet.optString("sender") != "web") return@forEach
                val id = packet.optString("id")
                if (id.isBlank() || !processedCommandIds.add(id)) return@forEach
                val ts = packet.optLong("ts", 0L)
                if (ts > 0L && abs(System.currentTimeMillis() - ts) > MAX_PACKET_AGE_MS) {
                    return@forEach
                }
                val cmdType = packet.optString("type")
                val payload = packet.optJSONObject("payload") ?: JSONObject()
                executeWebCommand(cmdType, payload)
            } catch (e: Exception) {
                Log.w(TAG, "Ignored malformed relay frame", e)
            }
        }
    }

    private fun executeWebCommand(cmdType: String, payload: JSONObject) {
        val ctx = appContext ?: return
        val lang = ServiceStateBus.language.value
        Log.d(TAG, "Executing remote command from web: $cmdType")

        when (cmdType) {
            "PING", "SYNC_STATUS" -> {
                _lastCommandLabel.value = if (lang == AiLanguage.BENGALI) {
                    "ওয়েব: স্ট্যাটাস সিঙ্ক"
                } else {
                    "Web: Synced status"
                }
                publishStatusNow()
            }

            "START_OVERLAY" -> {
                if (!Settings.canDrawOverlays(ctx)) {
                    val notice = if (lang == AiLanguage.BENGALI) {
                        "ফোনে Overlay অনুমতি চালু নেই—প্রথমে অ্যাপ থেকে অনুমতি দিন।"
                    } else {
                        "Overlay permission is not granted on the phone yet."
                    }
                    _lastCommandLabel.value = notice
                    publishStatusNow(notice = notice)
                } else {
                    FloatingAiService.startService(ctx)
                    val notice = if (lang == AiLanguage.BENGALI) {
                        "ওয়েব থেকে ফ্লোটিং অর্ভ চালু করা হয়েছে।"
                    } else {
                        "Floating orb started from web dashboard."
                    }
                    _lastCommandLabel.value = notice
                    publishStatusNow(notice = notice)
                }
            }

            "STOP_OVERLAY" -> {
                FloatingAiService.stopService(ctx)
                val notice = if (lang == AiLanguage.BENGALI) {
                    "ওয়েব থেকে ফ্লোটিং অর্ভ বন্ধ করা হয়েছে।"
                } else {
                    "Floating orb stopped from web dashboard."
                }
                _lastCommandLabel.value = notice
                publishStatusNow(notice = notice)
            }

            "SET_AI_ACTIVE" -> {
                val active = payload.optBoolean("active", true)
                ServiceStateBus.setAiActive(active)
                ServiceStateBus.dispatchRemoteServiceCommand(RemoteServiceCommand.SetAiActive(active))
                val notice = if (lang == AiLanguage.BENGALI) {
                    if (active) "ওয়েব থেকে AI চালু করা হয়েছে।" else "ওয়েব থেকে AI বিরতি দেওয়া হয়েছে।"
                } else {
                    if (active) "AI resumed from web." else "AI paused from web."
                }
                _lastCommandLabel.value = notice
                publishStatusNow(notice = notice)
            }

            "SCAN_SCREEN" -> {
                val prompt = payload.optString("prompt", "")
                if (ServiceStateBus.isOverlayRunning.value && ServiceStateBus.hasScreenProjection.value) {
                    ServiceStateBus.dispatchRemoteServiceCommand(RemoteServiceCommand.ScanScreen(prompt))
                    val notice = if (lang == AiLanguage.BENGALI) {
                        "ওয়েব থেকে লাইভ স্ক্রিন স্ক্যান শুরু হয়েছে..."
                    } else {
                        "Remote live screen scan triggered..."
                    }
                    _lastCommandLabel.value = notice
                    publishStatusNow(notice = notice)
                } else {
                    val notice = if (lang == AiLanguage.BENGALI) {
                        "লাইভ স্ক্রিন স্ক্যানের জন্য ফোনে একবার 'TAP TO START' চেপে স্ক্রিন ক্যাপচার অনুমতি দিন।"
                    } else {
                        "Tap 'TAP TO START' on the phone once to grant screen capture permission."
                    }
                    _lastCommandLabel.value = notice
                    publishStatusNow(notice = notice)
                }
            }

            "SPEAK_TEXT" -> {
                val text = payload.optString("text", "").trim()
                if (text.isNotEmpty()) {
                    voiceEngine?.speak(text, ServiceStateBus.language.value)
                    val notice = if (lang == AiLanguage.BENGALI) {
                        "ওয়েব মেসেজ ফোনে স্পিকারে পড়া হয়েছে।"
                    } else {
                        "Spoken remote text aloud on phone."
                    }
                    _lastCommandLabel.value = notice
                    publishStatusNow(notice = notice)
                }
            }

            "ASK_AI" -> {
                val prompt = payload.optString("prompt", "").trim()
                if (prompt.isNotEmpty()) {
                    handleRemoteAiPrompt(prompt)
                }
            }

            "SET_LANGUAGE" -> {
                val targetCode = payload.optString("language", "bn")
                val targetLang = AiLanguage.entries.firstOrNull { it.code == targetCode } ?: AiLanguage.BENGALI
                ServiceStateBus.setLanguage(targetLang)
                val notice = if (targetLang == AiLanguage.BENGALI) {
                    "ওয়েব থেকে ভাষা বাংলা করা হয়েছে।"
                } else {
                    "Language switched to English from web."
                }
                _lastCommandLabel.value = notice
                publishStatusNow(notice = notice)
            }

            "SET_AUTO_SPEAK" -> {
                val enabled = payload.optBoolean("enabled", true)
                ServiceStateBus.setAutoSpeakReplies(enabled)
                if (!enabled) {
                    voiceEngine?.stopSpeaking()
                }
                val notice = if (lang == AiLanguage.BENGALI) {
                    if (enabled) "ওয়েব থেকে অটো-ভয়েস চালু হয়েছে।" else "ওয়েব থেকে অটো-ভয়েস বন্ধ হয়েছে।"
                } else {
                    if (enabled) "Auto-speak enabled from web." else "Auto-speak muted from web."
                }
                _lastCommandLabel.value = notice
                publishStatusNow(notice = notice)
            }

            "OPEN_APP" -> {
                val intent = Intent(ctx, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                ctx.startActivity(intent)
                val notice = if (lang == AiLanguage.BENGALI) {
                    "ওয়েব থেকে ফোনে Auto AI Lite খোলা হয়েছে।"
                } else {
                    "Opened Auto AI Lite on phone."
                }
                _lastCommandLabel.value = notice
                publishStatusNow(notice = notice)
            }

            "SET_AUTO_TRADE" -> {
                val enabled = payload.optBoolean("enabled", true)
                ServiceStateBus.setAutoExecutePaperTrades(enabled)
                val notice = if (lang == AiLanguage.BENGALI) {
                    if (enabled) "ওয়েব থেকে অটো পেপার বাই/সেল চালু হয়েছে।" else "ওয়েব থেকে অটো পেপার বাই/সেল বন্ধ হয়েছে।"
                } else {
                    if (enabled) "Auto paper BUY/SELL enabled from web." else "Auto paper BUY/SELL paused from web."
                }
                _lastCommandLabel.value = notice
                publishStatusNow(notice = notice)
            }

            "EXECUTE_PAPER_TRADE" -> {
                val side = payload.optString("side", "BUY").uppercase()
                val pair = payload.optString("pair", "").ifBlank {
                    (ServiceStateBus.analysisState.value as? AnalysisUiState.Success)
                        ?.result?.subjectName ?: "USD/BRL"
                }
                val confidence = payload.optInt(
                    "confidencePercent",
                    (ServiceStateBus.analysisState.value as? AnalysisUiState.Success)
                        ?.result?.signalConfidencePercent ?: 68
                )
                val order = ServiceStateBus.executePaperTrade(
                    pair = pair,
                    side = side,
                    confidencePercent = confidence,
                    source = "WEB_MANUAL"
                )
                val notice = if (order != null) {
                    val spoken = if (lang == AiLanguage.BENGALI) {
                        "ওয়েব থেকে $pair পেপার $side ১০০ ডলার অর্ডার সম্পন্ন হয়েছে।"
                    } else {
                        "Web Paper $side of 100 dollars executed on $pair."
                    }
                    if (ServiceStateBus.autoSpeakReplies.value) {
                        voiceEngine?.speak(spoken, lang)
                    }
                    spoken
                } else {
                    if (lang == AiLanguage.BENGALI) {
                        "ভার্চুয়াল ব্যালেন্স পর্যাপ্ত নয় অথবা ভুল অর্ডার।"
                    } else {
                        "Insufficient virtual balance or invalid trade side."
                    }
                }
                _lastCommandLabel.value = notice
                publishStatusNow(notice = notice)
            }

            "RESET_PAPER_ACCOUNT" -> {
                ServiceStateBus.resetPaperAccount()
                val notice = if (lang == AiLanguage.BENGALI) {
                    "ওয়েব থেকে পেপার ব্যালেন্স $10,000 রিসেট হয়েছে।"
                } else {
                    "Paper trading account reset to $10,000 from web."
                }
                _lastCommandLabel.value = notice
                publishStatusNow(notice = notice)
            }
        }
    }

    private fun handleRemoteAiPrompt(prompt: String) {
        val lang = ServiceStateBus.language.value
        _lastCommandLabel.value = if (lang == AiLanguage.BENGALI) {
            "ওয়েব প্রশ্ন: ${prompt.take(36)}"
        } else {
            "Web prompt: ${prompt.take(36)}"
        }

        val historySnapshot = ServiceStateBus.messages.value
        ServiceStateBus.appendMessage(
            ChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = true,
                text = prompt
            )
        )

        remoteAiJob?.cancel()
        remoteAiJob = scope.launch {
            val replyId = UUID.randomUUID().toString()
            val accumulated = StringBuilder()
            try {
                aiRepository.streamChat(
                    history = historySnapshot,
                    userMessage = prompt,
                    attachedBitmap = null,
                    language = lang
                ).collect { chunk ->
                    accumulated.append(chunk)
                    ServiceStateBus.updateLastModelMessage(replyId, accumulated.toString())
                }
                val finalReply = accumulated.toString().trim()
                if (finalReply.isNotEmpty() && ServiceStateBus.autoSpeakReplies.value) {
                    voiceEngine?.speak(finalReply, lang)
                }
                publishStatusNow()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Remote ASK_AI failed", e)
                publishStatusNow(notice = e.localizedMessage ?: "AI reply failed.")
            }
        }
    }

    private fun buildStatusPacket(notice: String?): JSONObject {
        val ctx = appContext
        val analysis = ServiceStateBus.analysisState.value
        val analysisObj = when (analysis) {
            is AnalysisUiState.Success -> JSONObject().apply {
                put("status", "SUCCESS")
                put("subjectName", analysis.result.subjectName)
                put("trendDirection", analysis.result.trendDirection)
                put("tradeSignal", analysis.result.tradeSignal)
                put("signalConfidencePercent", analysis.result.signalConfidencePercent)
                put("buyerStrengthPercent", analysis.result.buyerStrengthPercent)
                put("sellerStrengthPercent", analysis.result.sellerStrengthPercent)
                put("candlePattern", analysis.result.candlePattern)
                put("spokenSummary", analysis.result.spokenSummary)
                put("keyPoints", JSONArray(analysis.result.keyPoints))
                put("riskNote", analysis.result.riskNote)
            }
            is AnalysisUiState.Scanning -> JSONObject().apply {
                put("status", "SCANNING")
                put("progressPercent", analysis.progressPercent)
                put("stageLabel", analysis.stageLabel)
            }
            is AnalysisUiState.Error -> JSONObject().apply {
                put("status", "ERROR")
                put("message", analysis.message)
            }
            AnalysisUiState.Idle -> JSONObject().apply {
                put("status", "IDLE")
            }
        }

        val ordersJson = JSONArray()
        ServiceStateBus.paperOrders.value.take(10).forEach { order ->
            ordersJson.put(
                JSONObject().apply {
                    put("id", order.id)
                    put("pair", order.pair)
                    put("side", order.side)
                    put("amountUsd", order.amountUsd)
                    put("confidencePercent", order.confidencePercent)
                    put("source", order.source)
                    put("ts", order.timestampMillis)
                }
            )
        }
        val paperTradingObj = JSONObject().apply {
            put("autoExecute", ServiceStateBus.autoExecutePaperTrades.value)
            put("balanceUsd", ServiceStateBus.paperBalanceUsd.value)
            put("orders", ordersJson)
        }

        val recentMsgs = JSONArray()
        ServiceStateBus.messages.value.takeLast(12).forEach { msg ->
            recentMsgs.put(
                JSONObject().apply {
                    put("id", msg.id)
                    put("isUser", msg.isUser)
                    put("text", msg.text)
                    put("hasAttachment", msg.hasAttachment)
                }
            )
        }

        val telemetryObj = ctx?.let { context ->
            val t = DeviceTelemetryHelper.sample(context)
            JSONObject().apply {
                put("batteryPercent", t.batteryPercent)
                put("isCharging", t.isCharging)
                put("batteryTempC", t.batteryTempC)
                put("cpuPercent", t.cpuPercent)
                put("cpuScope", t.cpuScope)
                put("sampledAt", t.sampledAt)
            }
        }

        val payload = JSONObject().apply {
            put("deviceModel", "${Build.MANUFACTURER} ${Build.MODEL}".trim())
            put("isOverlayRunning", ServiceStateBus.isOverlayRunning.value)
            put("isAiActive", ServiceStateBus.isAiActive.value)
            put("hasScreenProjection", ServiceStateBus.hasScreenProjection.value)
            put("hasOverlayPermission", ctx?.let { Settings.canDrawOverlays(it) } ?: false)
            put("language", ServiceStateBus.language.value.code)
            put("autoSpeakReplies", ServiceStateBus.autoSpeakReplies.value)
            put("analysis", analysisObj)
            put("paperTrading", paperTradingObj)
            put("messages", recentMsgs)
            if (telemetryObj != null) {
                put("telemetry", telemetryObj)
            }
            if (!notice.isNullOrBlank()) {
                put("notice", notice)
            }
        }

        return JSONObject().apply {
            put("v", 1)
            put("id", UUID.randomUUID().toString())
            put("sender", "android")
            put("type", "STATUS_SNAPSHOT")
            put("payload", payload)
            put("ts", System.currentTimeMillis())
        }
    }
}
