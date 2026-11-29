package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.AiLanguage
import com.example.remote.RemoteConnectionState
import com.example.ui.components.RainbowOrbCard
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NotoSansBengaliFontFamily
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    language: AiLanguage,
    isOverlayRunning: Boolean,
    hasScreenProjection: Boolean,
    hasOverlayPermission: Boolean,
    hasMicPermission: Boolean,
    hasNotificationPermission: Boolean,
    isWebControlEnabled: Boolean,
    webPairingCode: String,
    webConnectionState: RemoteConnectionState,
    lastRemoteCommand: String?,
    onLanguageChange: (AiLanguage) -> Unit,
    onTapStartStop: () -> Unit,
    onToggleWebControl: (Boolean) -> Unit,
    onCopyPairingCode: (String) -> Unit,
    onRegeneratePairingCode: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onNavigateToAnalyzer: () -> Unit,
    onNavigateToAssistant: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        ObsidianVoid,
                        Color(0xFF061519),
                        Color(0xFF063025),
                        Color(0xFF044634)
                    )
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(id = R.string.brand_header),
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        letterSpacing = 1.5.sp,
                        color = TextPrimary
                    )
                    Text(
                        text = if (language == AiLanguage.BENGALI) {
                            "ভয়েস ও স্ক্রিন অ্যাসিস্ট্যান্ট"
                        } else {
                            stringResource(id = R.string.brand_subtitle)
                        },
                        fontFamily = if (language == AiLanguage.BENGALI) {
                            NotoSansBengaliFontFamily
                        } else {
                            JetBrainsMonoFontFamily
                        },
                        fontSize = 12.sp,
                        color = CyberCyan
                    )
                }

                // Language Toggle Pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianCard)
                        .border(1.dp, OutlineSubtle, RoundedCornerShape(12.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AiLanguage.entries.forEach { lang ->
                        val selected = lang == language
                        Box(
                            modifier = Modifier
                                .testTag("lang_toggle_${lang.code}")
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (selected) EmeraldGlow.copy(alpha = 0.22f)
                                    else Color.Transparent
                                )
                                .clickable { onLanguageChange(lang) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (lang == AiLanguage.BENGALI) "বাংলা" else "EN",
                                fontFamily = NotoSansBengaliFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (selected) EmeraldGlow else TextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Signature Rainbow Orb Card
            RainbowOrbCard(
                isRunning = isOverlayRunning,
                language = language,
                onTapStartStop = onTapStartStop
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Status banner when overlay + projection active
            if (isOverlayRunning) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(EmeraldDeep.copy(alpha = 0.7f))
                        .border(1.dp, EmeraldGlow.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CastConnected,
                        contentDescription = null,
                        tint = EmeraldGlow,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (language == AiLanguage.BENGALI) {
                            if (hasScreenProjection) {
                                "ফ্লোটিং অর্ভ ও স্ক্রিন ক্যাপচার চালু আছে! যেকোনো অ্যাপে গিয়ে অর্ভে ট্যাপ করুন।"
                            } else {
                                "ফ্লোটিং অর্ভ চালু আছে (ভয়েস মোড)।"
                            }
                        } else {
                            if (hasScreenProjection) {
                                "Floating orb & screen capture active! Switch to any app and tap the orb."
                            } else {
                                "Floating orb active in voice mode."
                            }
                        },
                        fontFamily = NotoSansBengaliFontFamily,
                        fontSize = 12.sp,
                        color = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Permissions & System Readiness
            Text(
                text = if (language == AiLanguage.BENGALI) "অ্যাক্সেস ও পারমিশন" else "PERMISSIONS & READINESS",
                fontFamily = if (language == AiLanguage.BENGALI) NotoSansBengaliFontFamily else JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = TextSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PermissionPillCard(
                    icon = Icons.Rounded.Layers,
                    title = if (language == AiLanguage.BENGALI) "ওভারলে" else "Overlay",
                    granted = hasOverlayPermission,
                    onClick = onRequestOverlayPermission,
                    testTag = "perm_overlay_card",
                    modifier = Modifier.weight(1f)
                )
                PermissionPillCard(
                    icon = Icons.Rounded.Mic,
                    title = if (language == AiLanguage.BENGALI) "মাইক" else "Mic",
                    granted = hasMicPermission,
                    onClick = onRequestMicPermission,
                    testTag = "perm_mic_card",
                    modifier = Modifier.weight(1f)
                )
                PermissionPillCard(
                    icon = Icons.Rounded.NotificationsActive,
                    title = if (language == AiLanguage.BENGALI) "নোটিফাই" else "Alerts",
                    granted = hasNotificationPermission,
                    onClick = onRequestNotificationPermission,
                    testTag = "perm_notif_card",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Quick Feature Shortcuts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickFeatureCard(
                    icon = Icons.Rounded.QueryStats,
                    title = if (language == AiLanguage.BENGALI) "চার্ট স্ক্যানার" else "Chart Scanner",
                    subtitle = if (language == AiLanguage.BENGALI) "ডেমো ও স্ক্রিনশট" else "Demo & Screenshot",
                    accentColor = EmeraldGlow,
                    onClick = onNavigateToAnalyzer,
                    testTag = "quick_analyzer_card",
                    modifier = Modifier.weight(1f)
                )
                QuickFeatureCard(
                    icon = Icons.Rounded.GraphicEq,
                    title = if (language == AiLanguage.BENGALI) "ভয়েস এআই চ্যাট" else "Voice AI Chat",
                    subtitle = if (language == AiLanguage.BENGALI) "বাংলায় কথা বলুন" else "Talk Hands-Free",
                    accentColor = CyberCyan,
                    onClick = onNavigateToAssistant,
                    testTag = "quick_assistant_card",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Web Remote Control Card (Vercel Dashboard Pairing)
            WebRemoteControlCard(
                language = language,
                isEnabled = isWebControlEnabled,
                pairingCode = webPairingCode,
                connectionState = webConnectionState,
                lastCommand = lastRemoteCommand,
                onToggleEnabled = onToggleWebControl,
                onCopyCode = onCopyPairingCode,
                onRegenerateCode = onRegeneratePairingCode
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Educational & Risk Notice
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianCard.copy(alpha = 0.85f))
                    .border(1.dp, OutlineSubtle, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = NeonAmber,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (language == AiLanguage.BENGALI) {
                        "শিক্ষামূলক ও বিশ্লেষণমূলক এআই অ্যাসিস্ট্যান্ট। আর্থিক ট্রেডিংয়ে সবসময় ঝুঁকি থাকে — চূড়ান্ত সিদ্ধান্ত আপনার।"
                    } else {
                        "Educational AI screen & chart assistant. Financial markets always carry risk — decisions remain yours."
                    },
                    fontFamily = NotoSansBengaliFontFamily,
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PermissionPillCard(
    icon: ImageVector,
    title: String,
    granted: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianCard.copy(alpha = 0.9f))
            .border(
                width = 1.dp,
                color = if (granted) EmeraldGlow.copy(alpha = 0.6f) else OutlineSubtle,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
            contentDescription = title,
            tint = if (granted) EmeraldGlow else NeonAmber,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            fontFamily = NotoSansBengaliFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = TextPrimary
        )
        Text(
            text = if (granted) "Ready" else "Enable",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            color = if (granted) EmeraldGlow else NeonAmber
        )
    }
}

@Composable
private fun QuickFeatureCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianCard.copy(alpha = 0.92f))
            .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accentColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = title,
                fontFamily = NotoSansBengaliFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                fontFamily = NotoSansBengaliFontFamily,
                fontSize = 11.sp,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun WebRemoteControlCard(
    language: AiLanguage,
    isEnabled: Boolean,
    pairingCode: String,
    connectionState: RemoteConnectionState,
    lastCommand: String?,
    onToggleEnabled: (Boolean) -> Unit,
    onCopyCode: (String) -> Unit,
    onRegenerateCode: () -> Unit
) {
    val statusColor = when (connectionState) {
        RemoteConnectionState.CONNECTED -> EmeraldGlow
        RemoteConnectionState.CONNECTING, RemoteConnectionState.RECONNECTING -> NeonAmber
        RemoteConnectionState.DISABLED -> TextSecondary
    }
    val statusLabel = if (language == AiLanguage.BENGALI) {
        when (connectionState) {
            RemoteConnectionState.CONNECTED -> "ওয়েব কন্ট্রোল লাইভ"
            RemoteConnectionState.CONNECTING -> "সংযুক্ত হচ্ছে..."
            RemoteConnectionState.RECONNECTING -> "পুনঃসংযোগ হচ্ছে..."
            RemoteConnectionState.DISABLED -> "বন্ধ আছে"
        }
    } else {
        when (connectionState) {
            RemoteConnectionState.CONNECTED -> "Web Control Live"
            RemoteConnectionState.CONNECTING -> "Connecting..."
            RemoteConnectionState.RECONNECTING -> "Reconnecting..."
            RemoteConnectionState.DISABLED -> "Disabled"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianCard.copy(alpha = 0.94f))
            .border(1.dp, CyberCyan.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CyberCyan.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = CyberCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = if (language == AiLanguage.BENGALI) "ওয়েবসাইট রিমোট কন্ট্রোল" else "Web Remote Control",
                        fontFamily = NotoSansBengaliFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = TextPrimary
                    )
                    Text(
                        text = statusLabel,
                        fontFamily = NotoSansBengaliFontFamily,
                        fontSize = 11.sp,
                        color = statusColor
                    )
                }
            }

            Switch(
                checked = isEnabled,
                onCheckedChange = onToggleEnabled,
                modifier = Modifier.testTag("web_control_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianVoid,
                    checkedTrackColor = CyberCyan,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = ObsidianVoid
                )
            )
        }

        if (isEnabled && pairingCode.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianVoid.copy(alpha = 0.78f))
                    .border(1.dp, OutlineSubtle, RoundedCornerShape(12.dp))
                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (language == AiLanguage.BENGALI) "ওয়েব পেয়ারিং কোড (E2EE)" else "Web Pairing Code (E2EE)",
                        fontFamily = NotoSansBengaliFontFamily,
                        fontSize = 10.sp,
                        color = TextSecondary
                    )
                    Text(
                        text = pairingCode,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = CyberCyan
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onCopyCode(pairingCode) },
                        modifier = Modifier.testTag("copy_pairing_code_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy pairing code",
                            tint = EmeraldGlow,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onRegenerateCode,
                        modifier = Modifier.testTag("regen_pairing_code_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Generate new pairing code",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (!lastCommand.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = lastCommand,
                fontFamily = NotoSansBengaliFontFamily,
                fontSize = 11.sp,
                color = EmeraldGlow
            )
        }
    }
}

