package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

data class DemoCandle(
    val open: Float,
    val close: Float,
    val high: Float,
    val low: Float
)

enum class DemoMarketPair(
    val label: String,
    val payout: String,
    val candles: List<DemoCandle>
) {
    USD_BRL(
        label = "USD/BRL (OTC)",
        payout = "92%",
        candles = listOf(
            DemoCandle(0.32f, 0.25f, 0.36f, 0.22f),
            DemoCandle(0.25f, 0.30f, 0.33f, 0.23f),
            DemoCandle(0.30f, 0.24f, 0.32f, 0.20f),
            DemoCandle(0.24f, 0.35f, 0.38f, 0.22f),
            DemoCandle(0.35f, 0.42f, 0.45f, 0.33f),
            DemoCandle(0.42f, 0.39f, 0.46f, 0.36f),
            DemoCandle(0.39f, 0.51f, 0.54f, 0.38f),
            DemoCandle(0.51f, 0.62f, 0.66f, 0.49f),
            DemoCandle(0.62f, 0.58f, 0.65f, 0.55f),
            DemoCandle(0.58f, 0.72f, 0.76f, 0.57f),
            DemoCandle(0.72f, 0.81f, 0.86f, 0.70f),
            DemoCandle(0.81f, 0.88f, 0.92f, 0.78f)
        )
    ),
    EUR_USD(
        label = "EUR/USD",
        payout = "89%",
        candles = listOf(
            DemoCandle(0.78f, 0.71f, 0.82f, 0.68f),
            DemoCandle(0.71f, 0.75f, 0.77f, 0.69f),
            DemoCandle(0.75f, 0.64f, 0.76f, 0.60f),
            DemoCandle(0.64f, 0.56f, 0.67f, 0.53f),
            DemoCandle(0.56f, 0.61f, 0.64f, 0.54f),
            DemoCandle(0.61f, 0.49f, 0.62f, 0.46f),
            DemoCandle(0.49f, 0.42f, 0.52f, 0.39f),
            DemoCandle(0.42f, 0.47f, 0.50f, 0.40f),
            DemoCandle(0.47f, 0.35f, 0.48f, 0.32f),
            DemoCandle(0.35f, 0.29f, 0.38f, 0.25f),
            DemoCandle(0.29f, 0.33f, 0.36f, 0.27f),
            DemoCandle(0.33f, 0.24f, 0.35f, 0.20f)
        )
    ),
    BTC_USD(
        label = "BTC/USD (OTC)",
        payout = "94%",
        candles = listOf(
            DemoCandle(0.40f, 0.48f, 0.52f, 0.37f),
            DemoCandle(0.48f, 0.44f, 0.51f, 0.41f),
            DemoCandle(0.44f, 0.53f, 0.56f, 0.42f),
            DemoCandle(0.53f, 0.49f, 0.56f, 0.46f),
            DemoCandle(0.49f, 0.59f, 0.63f, 0.47f),
            DemoCandle(0.59f, 0.55f, 0.62f, 0.52f),
            DemoCandle(0.55f, 0.67f, 0.71f, 0.54f),
            DemoCandle(0.67f, 0.64f, 0.70f, 0.60f),
            DemoCandle(0.64f, 0.76f, 0.80f, 0.62f),
            DemoCandle(0.76f, 0.71f, 0.79f, 0.68f),
            DemoCandle(0.71f, 0.82f, 0.86f, 0.70f),
            DemoCandle(0.82f, 0.85f, 0.90f, 0.79f)
        )
    )
}

@Composable
fun LiveChartSimulator(
    selectedPair: DemoMarketPair,
    onSelectPair: (DemoMarketPair) -> Unit,
    isScanning: Boolean,
    scanProgress: Int,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "chart_scan_anim")
    val scanLineFraction by infiniteTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_beam"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ObsidianCard)
            .border(1.dp, OutlineSubtle, RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = selectedPair.label,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TextPrimary
                )
                Text(
                    text = "DEMO PRACTICE CHART • 30s • ${selectedPair.payout}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = CyberCyan
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DemoMarketPair.entries.forEach { pair ->
                    val selected = pair == selectedPair
                    Box(
                        modifier = Modifier
                            .testTag("pair_chip_${pair.name.lowercase()}")
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (selected) EmeraldGlow.copy(alpha = 0.2f)
                                else Color(0xFF13242C)
                            )
                            .border(
                                1.dp,
                                if (selected) EmeraldGlow else OutlineSubtle,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { onSelectPair(pair) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = pair.label.substringBefore(" "),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = if (selected) EmeraldGlow else TextSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF071117))
                .border(1.dp, Color(0xFF132B33), RoundedCornerShape(14.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val padX = 18.dp.toPx()
                val padY = 18.dp.toPx()
                val plotW = w - padX * 2
                val plotH = h - padY * 2

                // Subtle grid lines
                for (i in 1..4) {
                    val y = padY + plotH * (i / 5f)
                    drawLine(
                        color = Color(0xFF122830),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val candles = selectedPair.candles
                val slotW = plotW / candles.size
                val candleBodyW = (slotW * 0.56f).coerceAtLeast(6.dp.toPx())

                candles.forEachIndexed { index, c ->
                    val cx = padX + slotW * index + slotW / 2f
                    val isBull = c.close >= c.open
                    val color = if (isBull) EmeraldGlow else NeonCrimson

                    val highY = padY + plotH * (1f - c.high)
                    val lowY = padY + plotH * (1f - c.low)
                    val openY = padY + plotH * (1f - c.open)
                    val closeY = padY + plotH * (1f - c.close)

                    drawLine(
                        color = color,
                        start = Offset(cx, highY),
                        end = Offset(cx, lowY),
                        strokeWidth = 2.dp.toPx()
                    )
                    val topY = minOf(openY, closeY)
                    val bodyH = kotlin.math.abs(openY - closeY).coerceAtLeast(3.dp.toPx())
                    drawRect(
                        color = color,
                        topLeft = Offset(cx - candleBodyW / 2f, topY),
                        size = Size(candleBodyW, bodyH)
                    )
                }

                // Current price dashed line
                val lastCloseY = padY + plotH * (1f - candles.last().close)
                drawLine(
                    color = CyberCyan.copy(alpha = 0.7f),
                    start = Offset(0f, lastCloseY),
                    end = Offset(w, lastCloseY),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                )

                // Sweeping AI scanning laser
                if (isScanning) {
                    val beamY = h * scanLineFraction
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                EmeraldGlow.copy(alpha = 0.35f),
                                CyberCyan.copy(alpha = 0.45f),
                                Color.Transparent
                            ),
                            startY = beamY - 28.dp.toPx(),
                            endY = beamY + 28.dp.toPx()
                        ),
                        topLeft = Offset(0f, beamY - 28.dp.toPx()),
                        size = Size(w, 56.dp.toPx())
                    )
                    drawLine(
                        color = Color(0xFF00FF9D),
                        start = Offset(0f, beamY),
                        end = Offset(w, beamY),
                        strokeWidth = 2.5.dp.toPx()
                    )
                }
            }

            if (isScanning) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xCC041B15))
                        .border(1.dp, EmeraldGlow, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "AI SCANNING $scanProgress%",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = EmeraldGlow
                    )
                }
            }
        }
    }
}

fun renderDemoChartBitmap(pair: DemoMarketPair): Bitmap {
    val w = 960
    val h = 540
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    canvas.drawColor(AndroidColor.parseColor("#071117"))

    val gridPaint = Paint().apply {
        color = AndroidColor.parseColor("#122830")
        strokeWidth = 2f
    }
    val padX = 56f
    val padY = 80f
    val plotW = w - padX * 2
    val plotH = h - padY - 50f

    for (i in 1..4) {
        val y = padY + plotH * (i / 5f)
        canvas.drawLine(0f, y, w.toFloat(), y, gridPaint)
    }

    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        textSize = 28f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    canvas.drawText("${pair.label}  •  30s Candles  •  Payout ${pair.payout}", 36f, 44f, headerPaint)

    val bullPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#00E676")
        strokeWidth = 4f
    }
    val bearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#FF4D6D")
        strokeWidth = 4f
    }

    val candles = pair.candles
    val slotW = plotW / candles.size
    val bodyW = slotW * 0.56f

    candles.forEachIndexed { index, c ->
        val cx = padX + slotW * index + slotW / 2f
        val paint = if (c.close >= c.open) bullPaint else bearPaint
        val highY = padY + plotH * (1f - c.high)
        val lowY = padY + plotH * (1f - c.low)
        val openY = padY + plotH * (1f - c.open)
        val closeY = padY + plotH * (1f - c.close)

        canvas.drawLine(cx, highY, cx, lowY, paint)
        val topY = minOf(openY, closeY)
        val bottomY = maxOf(openY, closeY).coerceAtLeast(topY + 6f)
        canvas.drawRect(cx - bodyW / 2f, topY, cx + bodyW / 2f, bottomY, paint)
    }

    return bitmap
}
