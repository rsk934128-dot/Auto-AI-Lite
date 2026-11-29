package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.AiLanguage
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.NotoSansBengaliFontFamily
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RainbowBorderColors
import com.example.ui.theme.SapphireElectric
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun RainbowOrbCard(
    isRunning: Boolean,
    language: AiLanguage,
    onTapStartStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orb_card_anim")
    val borderRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rainbow_border_rotation"
    )
    val orbPulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    val cardShape = RoundedCornerShape(26.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 380.dp)
            .drawBehind {
                val strokeWidth = 3.5.dp.toPx()
                rotate(degrees = borderRotation, pivot = center) {
                    drawRoundRect(
                        brush = Brush.sweepGradient(colors = RainbowBorderColors, center = center),
                        cornerRadius = CornerRadius(26.dp.toPx(), 26.dp.toPx()),
                        style = Stroke(width = strokeWidth)
                    )
                }
            }
            .padding(3.5.dp)
            .clip(cardShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF040B10),
                        Color(0xFF071A1E),
                        Color(0xFF06251F)
                    )
                )
            )
            .padding(horizontal = 24.dp, vertical = 26.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(156.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val glowRadius = size.minDimension * 0.48f * orbPulse
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                if (isRunning) EmeraldGlow.copy(alpha = 0.42f) else CyberCyan.copy(alpha = 0.36f),
                                SapphireElectric.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = glowRadius * 1.18f
                        ),
                        radius = glowRadius * 1.18f
                    )
                    rotate(degrees = -borderRotation * 1.2f, pivot = center) {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    CyberCyan.copy(alpha = 0.7f),
                                    Color.Transparent,
                                    EmeraldGlow.copy(alpha = 0.7f),
                                    Color.Transparent
                                )
                            ),
                            radius = size.minDimension * 0.42f,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }

                Image(
                    painter = painterResource(id = R.drawable.img_ai_orb_core_1795970669657),
                    contentDescription = stringResource(id = R.string.cd_ai_orb),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(124.dp)
                        .clip(CircleShape)
                        .border(
                            width = 1.5.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(CyberCyan, EmeraldGlow)
                            ),
                            shape = CircleShape
                        )
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(id = R.string.card_title),
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                letterSpacing = 2.sp,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = if (language == AiLanguage.BENGALI) {
                    stringResource(id = R.string.card_subtitle_bn)
                } else {
                    stringResource(id = R.string.card_subtitle_en)
                },
                fontFamily = if (language == AiLanguage.BENGALI) {
                    NotoSansBengaliFontFamily
                } else {
                    MaterialTheme.typography.bodyMedium.fontFamily
                },
                fontSize = 13.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            val buttonBrush = if (isRunning) {
                Brush.horizontalGradient(
                    colors = listOf(EmeraldGlow.copy(alpha = 0.25f), CyberCyan.copy(alpha = 0.22f))
                )
            } else {
                Brush.horizontalGradient(
                    colors = listOf(EmeraldDeep, Color(0xFF0A4D56))
                )
            }

            Box(
                modifier = Modifier
                    .testTag("tap_to_start_button")
                    .widthIn(min = 196.dp)
                    .height(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(buttonBrush)
                    .border(
                        width = 1.4.dp,
                        color = if (isRunning) EmeraldGlow else CyberCyan.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable(onClick = onTapStartStop)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isRunning) {
                        stringResource(id = R.string.tap_to_stop)
                    } else {
                        stringResource(id = R.string.tap_to_start)
                    },
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    letterSpacing = 1.2.sp,
                    color = if (isRunning) EmeraldGlow else TextPrimary
                )
            }
        }
    }
}
