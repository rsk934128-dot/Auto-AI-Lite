package com.example.overlay

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import androidx.core.content.ContextCompat
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.speech.SpeechRecognizer
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.ai.AiLanguage
import com.example.ai.AnalysisUiState
import com.example.ai.AutoAiRepository
import com.example.ai.ChartAnalysisResult
import com.example.ai.ChatMessage
import com.example.ai.PaperTradeOrder
import com.example.remote.WebRemoteBridge
import com.example.voice.AudioRecorder
import com.example.voice.VoiceEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "FloatingAiService"
private const val CHANNEL_ID = "auto_ai_overlay_channel"
private const val NOTIFICATION_ID = 4101

class FloatingAiService : Service() {

    companion object {
        const val ACTION_START = "com.example.overlay.ACTION_START"
        const val ACTION_STOP = "com.example.overlay.ACTION_STOP"
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"

        fun startService(
            context: Context,
            resultCode: Int? = null,
            resultData: Intent? = null
        ) {
            val intent = Intent(context, FloatingAiService::class.java).apply {
                action = ACTION_START
                if (resultCode != null && resultData != null) {
                    putExtra(EXTRA_RESULT_CODE, resultCode)
                    putExtra(EXTRA_RESULT_DATA, resultData)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, FloatingAiService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private lateinit var aiRepository: AutoAiRepository
    private lateinit var voiceEngine: VoiceEngine
    private lateinit var audioRecorder: AudioRecorder

    private var screenCaptureManager: ScreenCaptureManager? = null
    private var orbView: FloatingOrbView? = null
    private var orbParams: WindowManager.LayoutParams? = null
    private var menuView: View? = null
    private var scanOverlayView: ScanLaserOverlayView? = null
    private var resultCardView: View? = null
    private var currentTaskJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        aiRepository = AutoAiRepository()
        voiceEngine = VoiceEngine(this)
        audioRecorder = AudioRecorder(this)
        createNotificationChannel()
        WebRemoteBridge.ensureStarted(this)
        serviceScope.launch {
            ServiceStateBus.remoteCommands.collect { cmd ->
                when (cmd) {
                    is RemoteServiceCommand.ScanScreen -> triggerScreenScan(cmd.prompt)
                    is RemoteServiceCommand.SetAiActive -> {
                        ServiceStateBus.setAiActive(cmd.active)
                        orbView?.setMode(
                            if (cmd.active) FloatingOrbView.OrbMode.ON else FloatingOrbView.OrbMode.OFF
                        )
                    }
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopEverything()
            return START_NOT_STICKY
        }

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
            ?: Activity.RESULT_CANCELED
        @Suppress("DEPRECATION")
        val resultData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            intent?.getParcelableExtra(EXTRA_RESULT_DATA)
        }

        val hasProjectionExtras = resultCode == Activity.RESULT_OK && resultData != null
        startAsForeground(withMediaProjection = hasProjectionExtras)

        if (hasProjectionExtras && resultData != null) {
            initMediaProjection(resultCode, resultData)
        }

        if (Settings.canDrawOverlays(this)) {
            showFloatingOrb()
        }

        ServiceStateBus.setOverlayRunning(true)
        ServiceStateBus.setAiActive(true)
        return START_NOT_STICKY
    }

    private fun startAsForeground(withMediaProjection: Boolean) {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val hasMicPermission = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED

            var fgsType = 0
            if (withMediaProjection) {
                fgsType = fgsType or ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            }
            if (hasMicPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fgsType = fgsType or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            }
            if (fgsType == 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                fgsType = ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            }

            if (fgsType != 0) {
                startForeground(NOTIFICATION_ID, notification, fgsType)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun initMediaProjection(resultCode: Int, data: Intent) {
        try {
            screenCaptureManager?.release()
            val projectionManager =
                getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val projection = projectionManager.getMediaProjection(resultCode, data)
            if (projection != null) {
                screenCaptureManager = ScreenCaptureManager(
                    context = this,
                    mediaProjection = projection,
                    onProjectionStopped = {
                        ServiceStateBus.setHasScreenProjection(false)
                        screenCaptureManager = null
                    }
                )
                ServiceStateBus.setHasScreenProjection(true)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize MediaProjection", e)
            ServiceStateBus.setHasScreenProjection(false)
        }
    }

    private fun overlayLayoutType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    private fun showFloatingOrb() {
        if (orbView != null) return

        val metrics = resources.displayMetrics
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayLayoutType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (metrics.widthPixels * 0.74f).toInt()
            y = (metrics.heightPixels * 0.45f).toInt()
        }

        val view = FloatingOrbView(
            context = this,
            onOrbTap = {
                when {
                    voiceEngine.isListening.value -> {
                        voiceEngine.stopListening()
                    }
                    audioRecorder.isRecording.value -> {
                        finishOverlayVoiceRecording()
                    }
                    else -> {
                        toggleActionMenu()
                    }
                }
            },
            onCloseTap = { stopEverything() },
            onDragDelta = { dx, dy ->
                val p = orbParams ?: return@FloatingOrbView
                p.x += dx
                p.y += dy
                try {
                    windowManager.updateViewLayout(orbView, p)
                } catch (_: Exception) {
                }
            }
        )

        orbView = view
        orbParams = params
        try {
            windowManager.addView(view, params)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to add floating orb overlay", e)
            orbView = null
        }
    }

    private fun toggleActionMenu() {
        if (menuView != null) {
            removeMenuView()
            return
        }
        removeResultCard()

        val density = resources.displayMetrics.density
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                (14 * density).toInt(),
                (12 * density).toInt(),
                (14 * density).toInt(),
                (12 * density).toInt()
            )
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#EB08141A"))
                cornerRadius = 20 * density
                setStroke((1.5f * density).toInt(), Color.parseColor("#00E5FF"))
            }
        }

        val lang = ServiceStateBus.language.value
        val isActive = ServiceStateBus.isAiActive.value

        val title = TextView(this).apply {
            text = "AUTO AI LITE"
            setTextColor(Color.parseColor("#00E5FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(0, 0, 0, (6 * density).toInt())
        }
        container.addView(title)

        fun addMenuButton(label: String, bgHex: String, onClick: () -> Unit) {
            val btn = Button(this).apply {
                text = label
                isAllCaps = false
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(bgHex))
                    cornerRadius = 12 * density
                }
                setPadding(
                    (12 * density).toInt(),
                    (8 * density).toInt(),
                    (12 * density).toInt(),
                    (8 * density).toInt()
                )
                setOnClickListener {
                    removeMenuView()
                    onClick()
                }
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = (6 * density).toInt()
            }
            container.addView(btn, lp)
        }

        addMenuButton(
            label = if (lang == AiLanguage.BENGALI) "স্ক্রিন স্ক্যান (AI)" else "Scan Screen (AI)",
            bgHex = "#0B5E42"
        ) {
            triggerScreenScan()
        }

        addMenuButton(
            label = if (lang == AiLanguage.BENGALI) "ভয়েসে কথা বলুন" else "Speak to AI",
            bgHex = "#0D47A1"
        ) {
            triggerVoiceInteraction()
        }

        addMenuButton(
            label = if (isActive) {
                if (lang == AiLanguage.BENGALI) "বিরতি (OFF)" else "Pause (OFF)"
            } else {
                if (lang == AiLanguage.BENGALI) "চালু (ON)" else "Resume (ON)"
            },
            bgHex = "#263238"
        ) {
            val next = !ServiceStateBus.isAiActive.value
            ServiceStateBus.setAiActive(next)
            orbView?.setMode(if (next) FloatingOrbView.OrbMode.ON else FloatingOrbView.OrbMode.OFF)
        }

        addMenuButton(
            label = if (lang == AiLanguage.BENGALI) "অ্যাপ খুলুন" else "Open App",
            bgHex = "#1A242B"
        ) {
            val launchIntent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(launchIntent)
        }

        val metrics = resources.displayMetrics
        val orbP = orbParams
        val params = WindowManager.LayoutParams(
            (196 * density).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayLayoutType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = ((orbP?.x ?: (metrics.widthPixels / 2)) - (204 * density).toInt())
                .coerceIn(16, (metrics.widthPixels - (210 * density).toInt()).coerceAtLeast(16))
            y = (orbP?.y ?: (metrics.heightPixels / 3))
                .coerceIn(48, (metrics.heightPixels - (260 * density).toInt()).coerceAtLeast(48))
        }

        menuView = container
        try {
            windowManager.addView(container, params)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to show floating menu", e)
            menuView = null
        }
    }

    private fun triggerScreenScan(customPrompt: String = "") {
        val captureMgr = screenCaptureManager
        val lang = ServiceStateBus.language.value
        if (captureMgr == null) {
            val msg = if (lang == AiLanguage.BENGALI) {
                "স্ক্রিন শেয়ার অনুমতি চালু নেই। অনুগ্রহ করে Auto AI Lite অ্যাপ থেকে TAP TO START চাপুন।"
            } else {
                "Screen capture is not active. Open Auto AI Lite and tap TAP TO START."
            }
            voiceEngine.speak(msg, lang)
            showFloatingMessageCard("Auto AI Lite", msg)
            return
        }

        currentTaskJob?.cancel()
        currentTaskJob = serviceScope.launch {
            orbView?.setMode(FloatingOrbView.OrbMode.SCANNING)
            val bitmap = captureMgr.captureSingleFrame()
            if (bitmap == null) {
                orbView?.setMode(FloatingOrbView.OrbMode.ON)
                val err = if (lang == AiLanguage.BENGALI) {
                    "স্ক্রিন ক্যাপচার করা যায়নি। আবার চেষ্টা করুন।"
                } else {
                    "Could not capture screen frame. Please try again."
                }
                showFloatingMessageCard("Capture Error", err)
                return@launch
            }

            ServiceStateBus.setLastCapturedBitmap(bitmap)
            showScanLaserOverlay()

            val progressJob = launch {
                for (p in listOf(18, 36, 54, 72, 88, 95)) {
                    scanOverlayView?.setProgress(p)
                    ServiceStateBus.setAnalysisState(
                        AnalysisUiState.Scanning(
                            progressPercent = p,
                            stageLabel = if (lang == AiLanguage.BENGALI) "স্ক্রিন বিশ্লেষণ চলছে..." else "Analyzing screen..."
                        )
                    )
                    delay(320)
                }
            }

            try {
                val result = aiRepository.analyzeScreenBitmap(bitmap, customPrompt, lang)
                progressJob.cancel()
                scanOverlayView?.setProgress(100)
                delay(180)
                removeScanLaserOverlay()

                val executedOrder = ServiceStateBus.recordAnalysisAndAutoTrade(
                    result = result,
                    bitmap = bitmap,
                    source = "ORB_SCAN"
                )
                val orderNote = if (executedOrder != null) {
                    if (lang == AiLanguage.BENGALI) {
                        " • অটো পেপার ${executedOrder.side} ($100) সম্পন্ন!"
                    } else {
                        " • Auto Paper ${executedOrder.side} ($100) executed!"
                    }
                } else {
                    ""
                }
                ServiceStateBus.appendMessage(
                    ChatMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = "${result.subjectName} [${result.tradeSignal} ${result.signalConfidencePercent}%]: ${result.spokenSummary}$orderNote",
                        hasAttachment = true
                    )
                )

                orbView?.setMode(FloatingOrbView.OrbMode.SPEAKING)
                showFloatingResultCard(result, executedOrder)
                voiceEngine.speak("${result.spokenSummary}$orderNote ${result.riskNote}", lang)
                delay(3500)
                if (ServiceStateBus.isAiActive.value) {
                    orbView?.setMode(FloatingOrbView.OrbMode.ON)
                }
            } catch (e: CancellationException) {
                progressJob.cancel()
                removeScanLaserOverlay()
                throw e
            } catch (e: Exception) {
                progressJob.cancel()
                removeScanLaserOverlay()
                orbView?.setMode(FloatingOrbView.OrbMode.ON)
                val errMsg = e.localizedMessage ?: "AI analysis failed."
                ServiceStateBus.setAnalysisState(AnalysisUiState.Error(errMsg))
                showFloatingMessageCard("AI Error", errMsg)
            }
        }
    }

    private fun triggerVoiceInteraction() {
        val lang = ServiceStateBus.language.value
        voiceEngine.stopSpeaking()
        if (!audioRecorder.hasMicrophonePermission()) {
            val msg = if (lang == AiLanguage.BENGALI) {
                "ভয়েস ইনপুটের জন্য অ্যাপ থেকে মাইক্রোফোন অনুমতি দিন।"
            } else {
                "Please grant microphone permission in Auto AI Lite for voice input."
            }
            showFloatingMessageCard("Microphone", msg)
            voiceEngine.speak(msg, lang)
            return
        }

        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            orbView?.setMode(FloatingOrbView.OrbMode.SCANNING)
            showFloatingMessageCard(
                if (lang == AiLanguage.BENGALI) "শুনছি..." else "Listening...",
                if (lang == AiLanguage.BENGALI) {
                    "এখন বাংলা বা ইংরেজিতে কথা বলুন..."
                } else {
                    "Speak now in Bengali or English..."
                }
            )
            voiceEngine.startListening(
                language = lang,
                onResult = { spoken ->
                    handleRecognizedOverlaySpeech(spoken, lang)
                },
                onError = { err ->
                    orbView?.setMode(
                        if (ServiceStateBus.isAiActive.value) FloatingOrbView.OrbMode.ON
                        else FloatingOrbView.OrbMode.OFF
                    )
                    showFloatingMessageCard("Voice", err)
                }
            )
            return
        }

        val started = audioRecorder.startRecording(
            onMaxDurationReached = { finishOverlayVoiceRecording() },
            onError = { err ->
                orbView?.setMode(FloatingOrbView.OrbMode.ON)
                showFloatingMessageCard("Voice Error", err)
            }
        )
        if (started) {
            orbView?.setMode(FloatingOrbView.OrbMode.SCANNING)
            showFloatingMessageCard(
                if (lang == AiLanguage.BENGALI) "শুনছি..." else "Listening...",
                if (lang == AiLanguage.BENGALI) {
                    "কথা বলুন, তারপর ভাসমান অর্ভে ট্যাপ করুন।"
                } else {
                    "Speak now, then tap the floating orb to stop."
                }
            )
            currentTaskJob?.cancel()
            currentTaskJob = serviceScope.launch {
                delay(6500)
                if (audioRecorder.isRecording.value) {
                    finishOverlayVoiceRecording()
                }
            }
        }
    }

    private fun handleRecognizedOverlaySpeech(spoken: String, lang: AiLanguage) {
        ServiceStateBus.appendMessage(
            ChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = true,
                text = spoken
            )
        )
        val lower = spoken.lowercase()
        val wantsScreen = listOf(
            "মার্কেট", "চার্ট", "স্ক্রিন", "ট্রেড", "এনালাইসিস", "বিশ্লেষণ", "স্ক্যান",
            "market", "chart", "screen", "trade", "analyze", "scan"
        ).any { lower.contains(it) }

        if (wantsScreen && screenCaptureManager != null) {
            triggerScreenScan(spoken)
        } else {
            replyToVoiceChat(spoken, lang)
        }
    }

    private fun finishOverlayVoiceRecording() {
        currentTaskJob?.cancel()
        val lang = ServiceStateBus.language.value
        audioRecorder.stopRecordingAndGetWav()
        orbView?.setMode(
            if (ServiceStateBus.isAiActive.value) FloatingOrbView.OrbMode.ON
            else FloatingOrbView.OrbMode.OFF
        )
        showFloatingMessageCard(
            "Voice",
            if (lang == AiLanguage.BENGALI) {
                "এই ডিভাইসে স্পিচ-টু-টেক্সট সার্ভিস নেই। অ্যাপের ভয়েস চ্যাট থেকে টাইপ করে কথা বলুন।"
            } else {
                "Speech-to-text service is unavailable on this device. Use the in-app chat box."
            }
        )
    }

    private fun replyToVoiceChat(spoken: String, lang: AiLanguage) {
        currentTaskJob?.cancel()
        currentTaskJob = serviceScope.launch {
            val replyId = UUID.randomUUID().toString()
            val accumulated = StringBuilder()
            try {
                aiRepository.streamChat(
                    history = ServiceStateBus.messages.value,
                    userMessage = spoken,
                    attachedBitmap = null,
                    language = lang
                ).collect { chunk ->
                    accumulated.append(chunk)
                    ServiceStateBus.updateLastModelMessage(replyId, accumulated.toString())
                }
                val finalReply = accumulated.toString().trim()
                if (finalReply.isNotEmpty()) {
                    orbView?.setMode(FloatingOrbView.OrbMode.SPEAKING)
                    showFloatingMessageCard("Auto AI Lite", finalReply)
                    voiceEngine.speak(finalReply, lang)
                    delay(2500)
                }
                if (ServiceStateBus.isAiActive.value) {
                    orbView?.setMode(FloatingOrbView.OrbMode.ON)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                orbView?.setMode(
                    if (ServiceStateBus.isAiActive.value) FloatingOrbView.OrbMode.ON
                    else FloatingOrbView.OrbMode.OFF
                )
                showFloatingMessageCard("AI Error", e.localizedMessage ?: "Failed to respond.")
            }
        }
    }

    private fun showScanLaserOverlay() {
        if (scanOverlayView != null) return
        val view = ScanLaserOverlayView(this)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayLayoutType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        scanOverlayView = view
        try {
            windowManager.addView(view, params)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to show scan laser overlay", e)
            scanOverlayView = null
        }
    }

    private fun removeScanLaserOverlay() {
        scanOverlayView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        scanOverlayView = null
    }

    private fun showFloatingResultCard(
        result: ChartAnalysisResult,
        executedOrder: PaperTradeOrder? = null
    ) {
        removeResultCard()
        val lang = ServiceStateBus.language.value
        val density = resources.displayMetrics.density
        val signalColorHex = when (result.tradeSignal) {
            "BUY" -> "#00E676"
            "SELL" -> "#FF5252"
            else -> "#00E5FF"
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                (16 * density).toInt(),
                (14 * density).toInt(),
                (16 * density).toInt(),
                (14 * density).toInt()
            )
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F008141B"))
                cornerRadius = 20 * density
                setStroke((1.5f * density).toInt(), Color.parseColor(signalColorHex))
            }
        }

        val header = TextView(this).apply {
            text = "${result.subjectName} • ${result.trendDirection}"
            setTextColor(Color.parseColor("#00FF9D"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        }
        card.addView(header)

        val signalPill = TextView(this).apply {
            text = "${result.tradeSignal} SIGNAL • ${result.signalConfidencePercent}%"
            setTextColor(Color.parseColor(signalColorHex))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, (4 * density).toInt(), 0, (2 * density).toInt())
        }
        card.addView(signalPill)

        val meterLabel = TextView(this).apply {
            text = "Buyers ${result.buyerStrengthPercent}%  |  Sellers ${result.sellerStrengthPercent}%"
            setTextColor(Color.parseColor("#B2DFDB"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(0, (2 * density).toInt(), 0, (4 * density).toInt())
        }
        card.addView(meterLabel)

        val progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            this.progress = result.buyerStrengthPercent
        }
        card.addView(progress)

        val summary = TextView(this).apply {
            text = result.spokenSummary
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, (8 * density).toInt(), 0, (6 * density).toInt())
        }
        card.addView(summary)

        val orderStatusView = TextView(this).apply {
            setTextColor(Color.parseColor("#00E676"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            if (executedOrder != null) {
                text = if (lang == AiLanguage.BENGALI) {
                    "অটো পেপার ${executedOrder.side} ($100) সম্পন্ন • ব্যালেন্স $${"%.0f".format(ServiceStateBus.paperBalanceUsd.value)}"
                } else {
                    "Auto Paper ${executedOrder.side} ($100) executed • Bal $${"%.0f".format(ServiceStateBus.paperBalanceUsd.value)}"
                }
                visibility = View.VISIBLE
            } else {
                visibility = View.GONE
            }
        }
        card.addView(orderStatusView)

        if (result.riskNote.isNotBlank()) {
            val risk = TextView(this).apply {
                text = result.riskNote
                setTextColor(Color.parseColor("#FFD54F"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                setPadding(0, (4 * density).toInt(), 0, 0)
            }
            card.addView(risk)
        }

        val tradeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, (8 * density).toInt(), 0, 0)
        }

        fun createTradeBtn(label: String, side: String, bgHex: String): Button {
            return Button(this).apply {
                text = label
                isAllCaps = false
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(bgHex))
                    cornerRadius = 10 * density
                }
                setOnClickListener {
                    val order = ServiceStateBus.executePaperTrade(
                        pair = result.subjectName,
                        side = side,
                        confidencePercent = result.signalConfidencePercent,
                        source = "ORB_MANUAL"
                    )
                    if (order != null) {
                        val confirmMsg = if (lang == AiLanguage.BENGALI) {
                            "${result.subjectName} পেপার $side ($100) অর্ডার সম্পন্ন"
                        } else {
                            "Paper $side ($100) executed on ${result.subjectName}"
                        }
                        orderStatusView.text = "$confirmMsg • Bal $${"%.0f".format(ServiceStateBus.paperBalanceUsd.value)}"
                        orderStatusView.visibility = View.VISIBLE
                        voiceEngine.speak(confirmMsg, lang)
                        WebRemoteBridge.publishStatusNow(notice = confirmMsg)
                    } else {
                        orderStatusView.text = if (lang == AiLanguage.BENGALI) {
                            "ভার্চুয়াল ব্যালেন্স শেষ! অ্যাপ থেকে রিসেট করুন।"
                        } else {
                            "Insufficient paper balance. Reset in app."
                        }
                        orderStatusView.visibility = View.VISIBLE
                    }
                }
            }
        }

        val buyBtn = createTradeBtn(
            label = if (lang == AiLanguage.BENGALI) "BUY ($100)" else "BUY $100",
            side = "BUY",
            bgHex = "#00C853"
        )
        val sellBtn = createTradeBtn(
            label = if (lang == AiLanguage.BENGALI) "SELL ($100)" else "SELL $100",
            side = "SELL",
            bgHex = "#D50000"
        )

        tradeRow.addView(
            buyBtn,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = (6 * density).toInt()
            }
        )
        tradeRow.addView(
            sellBtn,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        card.addView(tradeRow)

        val closeBtn = Button(this).apply {
            text = if (lang == AiLanguage.BENGALI) "বন্ধ করুন" else "Close"
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1D333C"))
                cornerRadius = 10 * density
            }
            setOnClickListener { removeResultCard() }
        }
        val btnLp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = (8 * density).toInt()
            gravity = Gravity.END
        }
        card.addView(closeBtn, btnLp)

        attachFloatingCard(card, density)
    }

    private fun showFloatingMessageCard(titleText: String, bodyText: String) {
        removeResultCard()
        val density = resources.displayMetrics.density
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                (16 * density).toInt(),
                (14 * density).toInt(),
                (16 * density).toInt(),
                (14 * density).toInt()
            )
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F008141B"))
                cornerRadius = 20 * density
                setStroke((1.5f * density).toInt(), Color.parseColor("#00E5FF"))
            }
        }

        val header = TextView(this).apply {
            text = titleText
            setTextColor(Color.parseColor("#00E5FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        }
        card.addView(header)

        val body = TextView(this).apply {
            text = bodyText
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, (6 * density).toInt(), 0, (6 * density).toInt())
        }
        card.addView(body)

        val closeBtn = Button(this).apply {
            text = "Dismiss"
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1D333C"))
                cornerRadius = 10 * density
            }
            setOnClickListener { removeResultCard() }
        }
        val btnLp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = (6 * density).toInt()
            gravity = Gravity.END
        }
        card.addView(closeBtn, btnLp)

        attachFloatingCard(card, density)
    }

    private fun attachFloatingCard(card: View, density: Float) {
        val metrics = resources.displayMetrics
        val width = (metrics.widthPixels - (32 * density).toInt()).coerceAtMost((340 * density).toInt())
        val params = WindowManager.LayoutParams(
            width,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayLayoutType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = (76 * density).toInt()
        }
        resultCardView = card
        try {
            windowManager.addView(card, params)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to attach floating card", e)
            resultCardView = null
        }
    }

    private fun removeMenuView() {
        menuView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        menuView = null
    }

    private fun removeResultCard() {
        resultCardView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        resultCardView = null
    }

    private fun stopEverything() {
        currentTaskJob?.cancel()
        removeMenuView()
        removeScanLaserOverlay()
        removeResultCard()
        orbView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        orbView = null
        screenCaptureManager?.release()
        screenCaptureManager = null
        ServiceStateBus.setHasScreenProjection(false)
        ServiceStateBus.setOverlayRunning(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FloatingAiService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setContentIntent(openAppIntent)
            .addAction(0, "Stop", stopIntent)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        stopEverything()
        audioRecorder.release()
        voiceEngine.release()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
