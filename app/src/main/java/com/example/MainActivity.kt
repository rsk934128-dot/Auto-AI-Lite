package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.AiLanguage
import com.example.ai.configureAppCheck
import com.example.overlay.FloatingAiService
import com.example.ui.AutoAiViewModel
import com.example.ui.screens.AnalyzerScreen
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.AutoAiLiteTheme
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

const val ROUTE_HOME = "home"
const val ROUTE_ANALYZER = "analyzer"
const val ROUTE_ASSISTANT = "assistant"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            AutoAiLiteTheme {
                AutoAiApp()
            }
        }
    }
}

@Composable
fun AutoAiApp(
    viewModel: AutoAiViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME

    val language by viewModel.language.collectAsStateWithLifecycle()
    val isOverlayRunning by viewModel.isOverlayRunning.collectAsStateWithLifecycle()
    val hasScreenProjection by viewModel.hasScreenProjection.collectAsStateWithLifecycle()
    val analysisState by viewModel.analysisState.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val isRecording by viewModel.isRecording.collectAsStateWithLifecycle()
    val isTranscribing by viewModel.isTranscribing.collectAsStateWithLifecycle()
    val audioLevel by viewModel.audioLevel.collectAsStateWithLifecycle()
    val recordingDurationMs by viewModel.recordingDurationMs.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val autoSpeakReplies by viewModel.autoSpeakReplies.collectAsStateWithLifecycle()
    val isChatGenerating by viewModel.isChatGenerating.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val pickedBitmap by viewModel.pickedBitmap.collectAsStateWithLifecycle()
    val isWebControlEnabled by viewModel.isWebControlEnabled.collectAsStateWithLifecycle()
    val webPairingCode by viewModel.webPairingCode.collectAsStateWithLifecycle()
    val webConnectionState by viewModel.webConnectionState.collectAsStateWithLifecycle()
    val lastRemoteCommand by viewModel.lastRemoteCommand.collectAsStateWithLifecycle()
    val autoExecutePaperTrades by viewModel.autoExecutePaperTrades.collectAsStateWithLifecycle()
    val paperBalanceUsd by viewModel.paperBalanceUsd.collectAsStateWithLifecycle()
    val paperOrders by viewModel.paperOrders.collectAsStateWithLifecycle()
    val clipboardManager = LocalClipboardManager.current

    var permissionRefreshKey by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionRefreshKey++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val hasOverlayPermission = remember(permissionRefreshKey) {
        Settings.canDrawOverlays(context)
    }
    val hasMicPermission = remember(permissionRefreshKey) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }
    val hasNotificationPermission = remember(permissionRefreshKey) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    var pendingStartAfterMic by remember { mutableIntStateOf(0) }

    val screenCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            FloatingAiService.startService(
                context = context,
                resultCode = result.resultCode,
                resultData = result.data
            )
            val greeting = if (language == AiLanguage.BENGALI) {
                "আসসালামু আলাইকুম! বলুন আজ কিভাবে আপনাকে সাহায্য করতে পারি?"
            } else {
                "Auto AI Lite is active. Tap the floating orb anytime to scan your screen or speak."
            }
            viewModel.speak(greeting)
        } else if (Settings.canDrawOverlays(context)) {
            FloatingAiService.startService(context = context)
            Toast.makeText(
                context,
                if (language == AiLanguage.BENGALI) "ফ্লোটিং অর্ভ ভয়েস মোডে চালু হয়েছে"
                else "Floating orb started in voice overlay mode",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionRefreshKey++
        if (!granted) {
            Toast.makeText(
                context,
                if (language == AiLanguage.BENGALI) "ভয়েস ফিচারের জন্য মাইক অনুমতি দিন"
                else "Microphone permission is needed for voice input",
                Toast.LENGTH_SHORT
            ).show()
        }
        if (pendingStartAfterMic > 0) {
            pendingStartAfterMic = 0
            if (Settings.canDrawOverlays(context)) {
                val projectionManager =
                    context.getSystemService(MediaProjectionManager::class.java)
                screenCaptureLauncher.launch(projectionManager.createScreenCaptureIntent())
            }
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        permissionRefreshKey++
    }

    val overlaySettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        permissionRefreshKey++
        if (Settings.canDrawOverlays(context)) {
            val projectionManager =
                context.getSystemService(MediaProjectionManager::class.java)
            screenCaptureLauncher.launch(projectionManager.createScreenCaptureIntent())
        }
    }

    val openOverlaySettings: () -> Unit = {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )
        overlaySettingsLauncher.launch(intent)
    }

    val startOrStopFloatingAi: () -> Unit = {
        if (isOverlayRunning) {
            FloatingAiService.stopService(context)
        } else if (!hasOverlayPermission) {
            Toast.makeText(
                context,
                if (language == AiLanguage.BENGALI) {
                    "ফ্লোটিং অর্ভ দেখাতে 'Display over other apps' অনুমতি চালু করুন"
                } else {
                    "Enable 'Display over other apps' to show the floating orb"
                },
                Toast.LENGTH_LONG
            ).show()
            openOverlaySettings()
        } else if (!hasMicPermission) {
            pendingStartAfterMic = 1
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            val projectionManager =
                context.getSystemService(MediaProjectionManager::class.java)
            screenCaptureLauncher.launch(projectionManager.createScreenCaptureIntent())
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = ObsidianVoid,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            NavigationBar(
                containerColor = ObsidianSurface,
                contentColor = TextPrimary
            ) {
                NavigationBarItem(
                    selected = currentRoute == ROUTE_HOME,
                    onClick = {
                        navController.navigate(ROUTE_HOME) {
                            popUpTo(ROUTE_HOME) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    icon = {
                        Icon(
                            imageVector = if (currentRoute == ROUTE_HOME) {
                                Icons.Rounded.AutoAwesome
                            } else {
                                Icons.Outlined.AutoAwesome
                            },
                            contentDescription = stringResource(id = R.string.nav_home)
                        )
                    },
                    label = {
                        Text(
                            text = if (language == AiLanguage.BENGALI) "হোম" else stringResource(id = R.string.nav_home)
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = EmeraldGlow,
                        selectedTextColor = EmeraldGlow,
                        indicatorColor = EmeraldDeep,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )
                NavigationBarItem(
                    selected = currentRoute == ROUTE_ANALYZER,
                    onClick = {
                        navController.navigate(ROUTE_ANALYZER) {
                            popUpTo(ROUTE_HOME) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    icon = {
                        Icon(
                            imageVector = if (currentRoute == ROUTE_ANALYZER) {
                                Icons.Rounded.QueryStats
                            } else {
                                Icons.Outlined.QueryStats
                            },
                            contentDescription = stringResource(id = R.string.nav_analyzer)
                        )
                    },
                    label = {
                        Text(
                            text = if (language == AiLanguage.BENGALI) "স্ক্যানার" else stringResource(id = R.string.nav_analyzer)
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = EmeraldGlow,
                        selectedTextColor = EmeraldGlow,
                        indicatorColor = EmeraldDeep,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )
                NavigationBarItem(
                    selected = currentRoute == ROUTE_ASSISTANT,
                    onClick = {
                        navController.navigate(ROUTE_ASSISTANT) {
                            popUpTo(ROUTE_HOME) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    icon = {
                        Icon(
                            imageVector = if (currentRoute == ROUTE_ASSISTANT) {
                                Icons.Rounded.GraphicEq
                            } else {
                                Icons.Outlined.GraphicEq
                            },
                            contentDescription = stringResource(id = R.string.nav_assistant)
                        )
                    },
                    label = {
                        Text(
                            text = if (language == AiLanguage.BENGALI) "ভয়েস এআই" else stringResource(id = R.string.nav_assistant)
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = CyberCyan,
                        selectedTextColor = CyberCyan,
                        indicatorColor = EmeraldDeep,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = ROUTE_HOME,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(ROUTE_HOME) {
                HomeScreen(
                    language = language,
                    isOverlayRunning = isOverlayRunning,
                    hasScreenProjection = hasScreenProjection,
                    hasOverlayPermission = hasOverlayPermission,
                    hasMicPermission = hasMicPermission,
                    hasNotificationPermission = hasNotificationPermission,
                    isWebControlEnabled = isWebControlEnabled,
                    webPairingCode = webPairingCode,
                    webConnectionState = webConnectionState,
                    lastRemoteCommand = lastRemoteCommand,
                    onLanguageChange = viewModel::setLanguage,
                    onTapStartStop = startOrStopFloatingAi,
                    onToggleWebControl = viewModel::setWebControlEnabled,
                    onCopyPairingCode = { code ->
                        clipboardManager.setText(AnnotatedString(code))
                        Toast.makeText(
                            context,
                            if (language == AiLanguage.BENGALI) "পেয়ারিং কোড কপি হয়েছে: $code"
                            else "Pairing code copied: $code",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onRegeneratePairingCode = {
                        viewModel.regenerateWebPairingCode()
                        Toast.makeText(
                            context,
                            if (language == AiLanguage.BENGALI) "নতুন পেয়ারিং কোড তৈরি হয়েছে"
                            else "Generated new pairing code",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onRequestOverlayPermission = openOverlaySettings,
                    onRequestMicPermission = {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onNavigateToAnalyzer = {
                        navController.navigate(ROUTE_ANALYZER) {
                            popUpTo(ROUTE_HOME) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNavigateToAssistant = {
                        navController.navigate(ROUTE_ASSISTANT) {
                            popUpTo(ROUTE_HOME) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            composable(ROUTE_ANALYZER) {
                AnalyzerScreen(
                    language = language,
                    analysisState = analysisState,
                    pickedBitmap = pickedBitmap,
                    autoExecutePaperTrades = autoExecutePaperTrades,
                    paperBalanceUsd = paperBalanceUsd,
                    paperOrders = paperOrders,
                    onAnalyzeBitmap = viewModel::analyzeBitmap,
                    onSetPickedBitmap = viewModel::setPickedBitmap,
                    onToggleAutoExecutePaperTrades = viewModel::toggleAutoExecutePaperTrades,
                    onExecutePaperTrade = viewModel::executeManualPaperTrade,
                    onResetPaperAccount = viewModel::resetPaperAccount,
                    onSpeakText = viewModel::speak,
                    onNavigateBack = { navController.popBackStack(ROUTE_HOME, inclusive = false) }
                )
            }

            composable(ROUTE_ASSISTANT) {
                AssistantScreen(
                    language = language,
                    hasMicPermission = hasMicPermission,
                    messages = messages,
                    isRecording = isRecording,
                    isTranscribing = isTranscribing,
                    isSpeaking = isSpeaking,
                    isGenerating = isChatGenerating,
                    audioLevel = audioLevel,
                    recordingDurationMs = recordingDurationMs,
                    autoSpeakReplies = autoSpeakReplies,
                    chatError = chatError,
                    onRequestMicPermission = {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onStartListening = {
                        if (!hasMicPermission) {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            viewModel.startVoiceChat()
                        }
                    },
                    onStopListening = viewModel::stopVoiceChat,
                    onSendMessage = { text -> viewModel.sendChatMessage(text) },
                    onSpeakMessage = viewModel::speak,
                    onToggleAutoSpeak = viewModel::toggleAutoSpeak,
                    onClearChat = viewModel::clearChat,
                    onNavigateBack = { navController.popBackStack(ROUTE_HOME, inclusive = false) }
                )
            }
        }
    }
}
