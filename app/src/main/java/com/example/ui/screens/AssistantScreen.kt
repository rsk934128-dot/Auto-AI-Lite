package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.AiLanguage
import com.example.ai.ChatMessage
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NotoSansBengaliFontFamily
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AssistantScreen(
    language: AiLanguage,
    hasMicPermission: Boolean,
    messages: List<ChatMessage>,
    isRecording: Boolean,
    isTranscribing: Boolean,
    isSpeaking: Boolean,
    isGenerating: Boolean,
    audioLevel: Float,
    recordingDurationMs: Long,
    autoSpeakReplies: Boolean,
    chatError: String?,
    onRequestMicPermission: () -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onSendMessage: (String) -> Unit,
    onSpeakMessage: (String) -> Unit,
    onToggleAutoSpeak: () -> Unit,
    onClearChat: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onNavigateBack)

    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "voice_pulse")
    val orbScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isRecording || isSpeaking) 1.15f else 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "voice_orb_scale"
    )

    val quickPrompts = if (language == AiLanguage.BENGALI) {
        listOf(
            "হ্যালো, কেমন আছো তুমি?",
            "আজকের ডলার রেট কত?",
            "ঢাকার আবহাওয়া কেমন?",
            "কৃত্রিম বুদ্ধিমত্তা কী?",
            "ক্যান্ডেলস্টিক আর ট্রেন্ড কিভাবে বিশ্লেষণ করবো?"
        )
    } else {
        listOf(
            "Hello, how are you today?",
            "USD to BDT exchange rate",
            "Weather in Dhaka",
            "What is artificial intelligence?",
            "How do I read candlestick momentum?"
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(ObsidianVoid, Color(0xFF06151B), Color(0xFF05241F))
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Voice Orb Status Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianCard)
                    .border(1.dp, OutlineSubtle, RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .scale(if (isRecording) 1f + audioLevel * 0.25f else orbScale)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isRecording -> NeonCrimson
                                    isTranscribing -> CyberCyan
                                    isSpeaking -> NeonAmber
                                    isGenerating -> CyberCyan
                                    else -> EmeraldDeep
                                }
                            )
                            .border(1.5.dp, CyberCyan, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isRecording) "REC" else "AI",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (isRecording || isTranscribing || isSpeaking || isGenerating) ObsidianVoid else TextPrimary
                        )
                    }

                    Column {
                        Text(
                            text = if (language == AiLanguage.BENGALI) "ভয়েস এআই অ্যাসিস্ট্যান্ট" else "Voice AI Assistant",
                            fontFamily = NotoSansBengaliFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = when {
                                isRecording -> if (language == AiLanguage.BENGALI) "শুনছি... কথা বলুন" else "Listening... Speak now"
                                isTranscribing -> if (language == AiLanguage.BENGALI) "ভয়েস থেকে টেক্সট তৈরি হচ্ছে..." else "Transcribing voice to text..."
                                isSpeaking -> if (language == AiLanguage.BENGALI) "উত্তর বলছি..." else "Speaking..."
                                isGenerating -> if (language == AiLanguage.BENGALI) "অনলাইন ও লোকাল ব্রেইন ভাবছে..." else "Hybrid brain thinking..."
                                else -> if (language == AiLanguage.BENGALI) "অনলাইন + লোকাল ব্রেইন প্রস্তুত" else "Online + Local Brain Ready"
                            },
                            fontFamily = NotoSansBengaliFontFamily,
                            fontSize = 11.sp,
                            color = if (isRecording) EmeraldGlow else CyberCyan
                        )
                    }
                }

                Row {
                    IconButton(onClick = onToggleAutoSpeak) {
                        Icon(
                            imageVector = if (autoSpeakReplies) {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            },
                            contentDescription = "Toggle voice playback",
                            tint = if (autoSpeakReplies) EmeraldGlow else TextSecondary
                        )
                    }
                    IconButton(onClick = onClearChat) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Clear conversation",
                            tint = TextSecondary
                        )
                    }
                }
            }

            if (!hasMicPermission) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(NeonAmber.copy(alpha = 0.14f))
                        .border(1.dp, NeonAmber.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MicOff,
                            contentDescription = null,
                            tint = NeonAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (language == AiLanguage.BENGALI) {
                                "ভয়েস-টু-টেক্সটের জন্য মাইক্রোফোন অনুমতি দিন"
                            } else {
                                "Allow microphone access for voice-to-text input"
                            },
                            fontFamily = NotoSansBengaliFontFamily,
                            fontSize = 12.sp,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onRequestMicPermission,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonAmber,
                            contentColor = ObsidianVoid
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .testTag("enable_mic_button")
                            .height(40.dp)
                    ) {
                        Text(
                            text = if (language == AiLanguage.BENGALI) "চালু করুন" else "Allow",
                            fontFamily = NotoSansBengaliFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Live Audio Recording Waveform Bar
            if (isRecording) {
                Spacer(modifier = Modifier.height(10.dp))
                LiveRecordingBar(
                    language = language,
                    audioLevel = audioLevel,
                    durationMs = recordingDurationMs,
                    onStop = onStopListening
                )
            } else if (isTranscribing) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianCard)
                        .border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = CyberCyan,
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                    Text(
                        text = if (language == AiLanguage.BENGALI) {
                            "রেকর্ড করা ভয়েস টেক্সটে রূপান্তর হচ্ছে..."
                        } else {
                            "Converting recorded audio to text..."
                        },
                        fontFamily = NotoSansBengaliFontFamily,
                        fontSize = 12.sp,
                        color = CyberCyan
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Prompt Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickPrompts.forEach { prompt ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianCard)
                            .border(1.dp, CyberCyan.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .clickable { onSendMessage(prompt) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = prompt,
                            fontFamily = NotoSansBengaliFontFamily,
                            fontSize = 12.sp,
                            color = TextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (language == AiLanguage.BENGALI) {
                                    "নিচের মাইক বাটনে ট্যাপ করে বাংলায় কথা বলুন অথবা প্রশ্ন লিখুন।"
                                } else {
                                    "Tap the microphone below to record your voice or type a question."
                                },
                                fontFamily = NotoSansBengaliFontFamily,
                                fontSize = 13.sp,
                                color = TextSecondary
                            )
                        }
                    }
                } else {
                    items(messages, key = { it.id }) { msg ->
                        ChatBubble(
                            message = msg,
                            onSpeak = { onSpeakMessage(msg.text) }
                        )
                    }
                }
            }

            if (!chatError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(NeonCrimson.copy(alpha = 0.14f))
                        .border(1.dp, NeonCrimson.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = chatError,
                        fontFamily = NotoSansBengaliFontFamily,
                        fontSize = 12.sp,
                        color = NeonCrimson
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Input & Voice Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .testTag("voice_mic_button")
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isRecording -> NeonCrimson
                                !hasMicPermission -> NeonAmber
                                else -> EmeraldGlow
                            }
                        )
                        .clickable(enabled = !isTranscribing) {
                            if (isRecording) onStopListening() else onStartListening()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = stringResource(id = R.string.cd_mic_button),
                        tint = ObsidianVoid,
                        modifier = Modifier.size(24.dp)
                    )
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = if (language == AiLanguage.BENGALI) "জিজ্ঞাসা করুন..." else "Ask Auto AI...",
                            fontFamily = NotoSansBengaliFontFamily,
                            fontSize = 13.sp,
                            color = TextSecondary
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = OutlineSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = ObsidianCard,
                        unfocusedContainerColor = ObsidianCard
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .testTag("chat_input_field")
                        .weight(1f)
                )

                Box(
                    modifier = Modifier
                        .testTag("send_chat_button")
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(
                            if (inputText.isNotBlank() && !isGenerating) CyberCyan
                            else ObsidianCard
                        )
                        .border(1.dp, OutlineSubtle, CircleShape)
                        .clickable(enabled = inputText.isNotBlank() && !isGenerating) {
                            val toSend = inputText
                            inputText = ""
                            onSendMessage(toSend)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(id = R.string.cd_send_message),
                        tint = if (inputText.isNotBlank() && !isGenerating) ObsidianVoid else TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveRecordingBar(
    language: AiLanguage,
    audioLevel: Float,
    durationMs: Long,
    onStop: () -> Unit
) {
    val seconds = (durationMs / 1000L).toInt()
    val formatted = "00:${seconds.toString().padStart(2, '0')}"
    val barMultipliers = listOf(0.45f, 0.75f, 1.0f, 0.85f, 0.6f, 0.9f, 0.5f)

    Row(
        modifier = Modifier
            .testTag("live_recording_bar")
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(EmeraldDeep.copy(alpha = 0.75f))
            .border(1.dp, EmeraldGlow, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            barMultipliers.forEach { factor ->
                val barHeight = (8f + 22f * audioLevel * factor).dp
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(barHeight)
                        .clip(RoundedCornerShape(2.dp))
                        .background(EmeraldGlow)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formatted,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = TextPrimary
            )
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(NeonCrimson)
                .clickable(onClick = onStop)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = if (language == AiLanguage.BENGALI) "পাঠান" else "Send Voice",
                fontFamily = NotoSansBengaliFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = Color.White
            )
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    onSpeak: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (message.isUser) 16.dp else 4.dp,
                        bottomEnd = if (message.isUser) 4.dp else 16.dp
                    )
                )
                .background(if (message.isUser) EmeraldDeep else ObsidianCard)
                .border(
                    width = 1.dp,
                    color = if (message.isUser) EmeraldGlow.copy(alpha = 0.45f) else OutlineSubtle,
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            if (message.hasAttachment) {
                Text(
                    text = "SCREEN ANALYSIS",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = CyberCyan
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
            Text(
                text = message.text,
                fontFamily = NotoSansBengaliFontFamily,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = TextPrimary
            )
            if (!message.isUser && message.text.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = stringResource(id = R.string.cd_speak_response),
                        tint = CyberCyan,
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .size(18.dp)
                            .clickable(onClick = onSpeak)
                    )
                }
            }
        }
    }
}
