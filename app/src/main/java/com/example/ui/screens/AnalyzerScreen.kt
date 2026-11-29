package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingFlat
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.AiLanguage
import com.example.ai.AnalysisUiState
import com.example.ai.ChartAnalysisResult
import com.example.ui.components.DemoMarketPair
import com.example.ui.components.LiveChartSimulator
import com.example.ui.components.renderDemoChartBitmap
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
fun AnalyzerScreen(
    language: AiLanguage,
    analysisState: AnalysisUiState,
    pickedBitmap: Bitmap?,
    onAnalyzeBitmap: (Bitmap, String) -> Unit,
    onSetPickedBitmap: (Bitmap?) -> Unit,
    onSpeakText: (String) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onNavigateBack)

    val context = LocalContext.current
    var selectedPair by remember { mutableStateOf(DemoMarketPair.USD_BRL) }
    var usePickedImageMode by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val bitmap = decodeUriToBitmap(context, uri)
            if (bitmap != null) {
                usePickedImageMode = true
                onSetPickedBitmap(bitmap)
                val prompt = if (language == AiLanguage.BENGALI) {
                    "এই স্ক্রিনশট বা চার্টটি প্রফেশনালভাবে স্ক্যান ও বিশ্লেষণ করে বায়ার/সেলার শক্তি এবং ট্রেন্ড বলো।"
                } else {
                    "Scan and analyze this screenshot or chart, explaining buyer/seller momentum and trend."
                }
                onAnalyzeBitmap(bitmap, prompt)
            }
        }
    }

    val isScanning = analysisState is AnalysisUiState.Scanning
    val scanProgress = (analysisState as? AnalysisUiState.Scanning)?.progressPercent ?: 0

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(ObsidianVoid, Color(0xFF06161C), Color(0xFF062922))
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Text(
                text = if (language == AiLanguage.BENGALI) "এআই চার্ট ও স্ক্রিন স্ক্যানার" else "AI Chart & Screen Scanner",
                fontFamily = if (language == AiLanguage.BENGALI) NotoSansBengaliFontFamily else SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = TextPrimary
            )
            Text(
                text = if (language == AiLanguage.BENGALI) {
                    "লাইভ ডেমো চার্ট অথবা আপনার ফোনের যেকোনো স্ক্রিনশট Auto AI ইঞ্জিন দিয়ে বিনামূল্যে বিশ্লেষণ করুন"
                } else {
                    "Analyze the interactive demo chart or any screenshot on-device with zero billing"
                },
                fontFamily = NotoSansBengaliFontFamily,
                fontSize = 12.sp,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Mode selector tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianCard)
                    .border(1.dp, OutlineSubtle, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ModeChip(
                    label = if (language == AiLanguage.BENGALI) "লাইভ ডেমো চার্ট" else "Live Demo Chart",
                    selected = !usePickedImageMode,
                    onClick = { usePickedImageMode = false },
                    modifier = Modifier.weight(1f)
                )
                ModeChip(
                    label = if (language == AiLanguage.BENGALI) "স্ক্রিনশট পিকার" else "Screenshot Picker",
                    selected = usePickedImageMode,
                    onClick = { usePickedImageMode = true },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (!usePickedImageMode) {
                LiveChartSimulator(
                    selectedPair = selectedPair,
                    onSelectPair = { selectedPair = it },
                    isScanning = isScanning,
                    scanProgress = scanProgress
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(ObsidianCard)
                        .border(1.dp, OutlineSubtle, RoundedCornerShape(18.dp))
                        .clickable {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (pickedBitmap != null) {
                        Image(
                            bitmap = pickedBitmap.asImageBitmap(),
                            contentDescription = "Selected screenshot preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = stringResource(id = R.string.cd_pick_image),
                                tint = CyberCyan,
                                modifier = Modifier.size(38.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (language == AiLanguage.BENGALI) {
                                    "গ্যালারি থেকে চার্ট বা স্ক্রিনশট বেছে নিন"
                                } else {
                                    "Tap to pick a chart or screenshot"
                                },
                                fontFamily = NotoSansBengaliFontFamily,
                                fontSize = 13.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        val bmp = if (usePickedImageMode && pickedBitmap != null) {
                            pickedBitmap
                        } else {
                            renderDemoChartBitmap(selectedPair)
                        }
                        val prompt = if (language == AiLanguage.BENGALI) {
                            "${selectedPair.label} চার্টটি স্ক্যান করো। শেষ ক্যান্ডেলগুলোর কালার, ট্রেন্ড এবং বায়ার-সেলারের শক্তি কত শতাংশ তা বলো।"
                        } else {
                            "Analyze this ${selectedPair.label} chart. Describe recent candle colors, trend direction, and buyer vs seller momentum."
                        }
                        onAnalyzeBitmap(bmp, prompt)
                    },
                    enabled = !isScanning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldGlow,
                        contentColor = ObsidianVoid
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .testTag("scan_chart_button")
                        .weight(1f)
                        .height(50.dp)
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = ObsidianVoid,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "SCANNING $scanProgress%",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Radar,
                            contentDescription = stringResource(id = R.string.cd_scan_button),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (language == AiLanguage.BENGALI) "AI স্ক্যান করুন" else "Scan with AI",
                            fontFamily = NotoSansBengaliFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .testTag("pick_screenshot_button")
                        .height(50.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = stringResource(id = R.string.cd_pick_image),
                        tint = CyberCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (language == AiLanguage.BENGALI) "গ্যালারি" else "Gallery",
                        fontFamily = NotoSansBengaliFontFamily,
                        color = CyberCyan,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (analysisState) {
                is AnalysisUiState.Idle -> {
                    EmptyAnalyzerHint(language = language)
                }

                is AnalysisUiState.Scanning -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ObsidianCard)
                            .border(1.dp, EmeraldGlow.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = EmeraldGlow,
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp
                            )
                            Column {
                                Text(
                                    text = analysisState.stageLabel,
                                    fontFamily = NotoSansBengaliFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Auto AI Hybrid Vision • ${analysisState.progressPercent}%",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = CyberCyan
                                )
                            }
                        }
                    }
                }

                is AnalysisUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(NeonCrimson.copy(alpha = 0.14f))
                            .border(1.dp, NeonCrimson.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = analysisState.message,
                            fontFamily = NotoSansBengaliFontFamily,
                            fontSize = 13.sp,
                            color = NeonCrimson
                        )
                    }
                }

                is AnalysisUiState.Success -> {
                    AnalysisResultCard(
                        result = analysisState.result,
                        previewBitmap = analysisState.previewBitmap,
                        language = language,
                        onSpeak = {
                            onSpeakText("${analysisState.result.spokenSummary} ${analysisState.result.riskNote}")
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) EmeraldDeep else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) EmeraldGlow.copy(alpha = 0.6f) else Color.Transparent,
                shape = RoundedCornerShape(9.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = NotoSansBengaliFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = if (selected) EmeraldGlow else TextSecondary
        )
    }
}

@Composable
private fun AnalysisResultCard(
    result: ChartAnalysisResult,
    previewBitmap: Bitmap?,
    language: AiLanguage,
    onSpeak: () -> Unit
) {
    val trendColor = when (result.trendDirection) {
        "BULLISH" -> EmeraldGlow
        "BEARISH" -> NeonCrimson
        else -> CyberCyan
    }
    val trendIcon = when (result.trendDirection) {
        "BULLISH" -> Icons.Rounded.TrendingUp
        "BEARISH" -> Icons.Rounded.TrendingDown
        else -> Icons.Rounded.TrendingFlat
    }

    Column(
        modifier = Modifier
            .testTag("analysis_result_card")
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ObsidianCard)
            .border(1.dp, trendColor.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = result.subjectName,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextPrimary
                )
                if (result.candlePattern.isNotBlank()) {
                    Text(
                        text = result.candlePattern,
                        fontFamily = NotoSansBengaliFontFamily,
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(trendColor.copy(alpha = 0.18f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = trendIcon,
                        contentDescription = result.trendDirection,
                        tint = trendColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = result.trendDirection,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = trendColor
                    )
                }

                IconButton(onClick = onSpeak) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = stringResource(id = R.string.cd_speak_response),
                        tint = CyberCyan
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Buyer vs Seller strength dual bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (language == AiLanguage.BENGALI) {
                    "বায়ার শক্তি ${result.buyerStrengthPercent}%"
                } else {
                    "Buyers ${result.buyerStrengthPercent}%"
                },
                fontFamily = NotoSansBengaliFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = EmeraldGlow
            )
            Text(
                text = if (language == AiLanguage.BENGALI) {
                    "সেলার শক্তি ${result.sellerStrengthPercent}%"
                } else {
                    "Sellers ${result.sellerStrengthPercent}%"
                },
                fontFamily = NotoSansBengaliFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = NeonCrimson
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(NeonCrimson.copy(alpha = 0.7f))
        ) {
            val buyerFraction = (result.buyerStrengthPercent / 100f).coerceIn(0.05f, 0.95f)
            Box(
                modifier = Modifier
                    .fillMaxWidth(buyerFraction)
                    .height(10.dp)
                    .background(EmeraldGlow)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = result.spokenSummary,
            fontFamily = NotoSansBengaliFontFamily,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = TextPrimary
        )

        if (previewBitmap != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Image(
                bitmap = previewBitmap.asImageBitmap(),
                contentDescription = "Analyzed screen capture preview",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, OutlineSubtle, RoundedCornerShape(12.dp))
            )
        }

        if (result.keyPoints.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            result.keyPoints.forEach { point ->
                Row(
                    modifier = Modifier.padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "•", color = CyberCyan, fontWeight = FontWeight.Bold)
                    Text(
                        text = point,
                        fontFamily = NotoSansBengaliFontFamily,
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }
        }

        if (result.riskNote.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(NeonAmber.copy(alpha = 0.12f))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = NeonAmber,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = result.riskNote,
                    fontFamily = NotoSansBengaliFontFamily,
                    fontSize = 11.sp,
                    color = NeonAmber
                )
            }
        }
    }
}

@Composable
private fun EmptyAnalyzerHint(language: AiLanguage) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianCard.copy(alpha = 0.75f))
            .border(1.dp, OutlineSubtle, RoundedCornerShape(16.dp))
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.Radar,
            contentDescription = null,
            tint = CyberCyan,
            modifier = Modifier.size(30.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (language == AiLanguage.BENGALI) {
                "উপরে \"AI স্ক্যান করুন\" চাপুন বা ফোনের যেকোনো চার্ট স্ক্রিনশট সিলেক্ট করুন"
            } else {
                "Tap \"Scan with AI\" above or pick any chart screenshot to analyze"
            },
            fontFamily = NotoSansBengaliFontFamily,
            fontSize = 13.sp,
            color = TextSecondary
        )
    }
}

private fun decodeUriToBitmap(context: android.content.Context, uri: Uri): Bitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.isMutableRequired = true
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    } catch (_: Exception) {
        null
    }
}
