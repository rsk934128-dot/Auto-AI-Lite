package com.example.overlay

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.abs
import kotlin.math.hypot

@SuppressLint("ViewConstructor")
class FloatingOrbView(
    context: Context,
    private val onOrbTap: () -> Unit,
    private val onCloseTap: () -> Unit,
    private val onDragDelta: (dx: Int, dy: Int) -> Unit
) : View(context) {

    enum class OrbMode { ON, OFF, SCANNING, SPEAKING }

    private var mode: OrbMode = OrbMode.ON
    private var rotationAngle = 0f
    private var pulseFraction = 0f

    private val density = context.resources.displayMetrics.density
    private val sizePx = (82f * density).toInt()
    private val orbCenterOffset = 38f * density
    private val orbRadius = 29f * density
    private val closeCenterX = 67f * density
    private val closeCenterY = 14f * density
    private val closeRadius = 11f * density

    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4.5f * density
    }
    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textSize = 14f * density
    }
    private val closeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF2E4C")
        style = Paint.Style.FILL
    }
    private val closeStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2f * density
        strokeCap = Paint.Cap.ROUND
    }

    private val ringMatrix = Matrix()
    private val sweepColorsOn = intArrayOf(
        Color.parseColor("#00E676"),
        Color.parseColor("#00E5FF"),
        Color.parseColor("#FFD600"),
        Color.parseColor("#FF2E93"),
        Color.parseColor("#00E676")
    )
    private val sweepColorsOff = intArrayOf(
        Color.parseColor("#546E7A"),
        Color.parseColor("#90A4AE"),
        Color.parseColor("#37474F"),
        Color.parseColor("#546E7A")
    )
    private var sweepShaderOn: SweepGradient? = null
    private var sweepShaderOff: SweepGradient? = null

    private val spinAnimator = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = 2800L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            rotationAngle = it.animatedValue as Float
            invalidate()
        }
    }

    private val pulseAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1400L
        repeatMode = ValueAnimator.REVERSE
        repeatCount = ValueAnimator.INFINITE
        addUpdateListener {
            pulseFraction = it.animatedValue as Float
            invalidate()
        }
    }

    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var isDragging = false

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        sweepShaderOn = SweepGradient(orbCenterOffset, orbCenterOffset + 4f * density, sweepColorsOn, null)
        sweepShaderOff = SweepGradient(orbCenterOffset, orbCenterOffset + 4f * density, sweepColorsOff, null)
        spinAnimator.start()
        pulseAnimator.start()
    }

    override fun onDetachedFromWindow() {
        spinAnimator.cancel()
        pulseAnimator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(sizePx, sizePx)
    }

    fun setMode(newMode: OrbMode) {
        mode = newMode
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = orbCenterOffset
        val cy = orbCenterOffset + 4f * density

        // Outer ambient halo
        val haloColor = when (mode) {
            OrbMode.ON -> Color.argb((75 + 45 * pulseFraction).toInt(), 0, 230, 118)
            OrbMode.SCANNING -> Color.argb((110 + 60 * pulseFraction).toInt(), 0, 229, 255)
            OrbMode.SPEAKING -> Color.argb((100 + 60 * pulseFraction).toInt(), 255, 184, 0)
            OrbMode.OFF -> Color.argb(40, 120, 144, 156)
        }
        haloPaint.color = haloColor
        canvas.drawCircle(cx, cy, orbRadius + (5f + 4f * pulseFraction) * density, haloPaint)

        // Core dark sphere
        corePaint.color = when (mode) {
            OrbMode.ON -> Color.parseColor("#D9042B22")
            OrbMode.SCANNING -> Color.parseColor("#E6042230")
            OrbMode.SPEAKING -> Color.parseColor("#E62B1E04")
            OrbMode.OFF -> Color.parseColor("#CC141B20")
        }
        canvas.drawCircle(cx, cy, orbRadius, corePaint)

        // Rotating neon sweep ring
        val shader = if (mode == OrbMode.OFF) sweepShaderOff else sweepShaderOn
        if (shader != null) {
            ringMatrix.setRotate(rotationAngle, cx, cy)
            shader.setLocalMatrix(ringMatrix)
            ringPaint.shader = shader
        }
        canvas.drawCircle(cx, cy, orbRadius, ringPaint)

        // Center text
        val label = when (mode) {
            OrbMode.ON -> "ON"
            OrbMode.OFF -> "OFF"
            OrbMode.SCANNING -> "AI"
            OrbMode.SPEAKING -> "VOX"
        }
        val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(label, cx, textY, textPaint)

        // Close "X" badge at top-right
        canvas.drawCircle(closeCenterX, closeCenterY, closeRadius, closeBgPaint)
        val xHalf = 4.2f * density
        canvas.drawLine(
            closeCenterX - xHalf,
            closeCenterY - xHalf,
            closeCenterX + xHalf,
            closeCenterY + xHalf,
            closeStrokePaint
        )
        canvas.drawLine(
            closeCenterX + xHalf,
            closeCenterY - xHalf,
            closeCenterX - xHalf,
            closeCenterY + xHalf,
            closeStrokePaint
        )
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = event.rawX
                downRawY = event.rawY
                lastRawX = event.rawX
                lastRawY = event.rawY
                isDragging = false
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val totalMove = hypot(event.rawX - downRawX, event.rawY - downRawY)
                if (totalMove > 10f * density) {
                    isDragging = true
                }
                if (isDragging) {
                    val dx = (event.rawX - lastRawX).toInt()
                    val dy = (event.rawY - lastRawY).toInt()
                    if (abs(dx) > 0 || abs(dy) > 0) {
                        onDragDelta(dx, dy)
                        lastRawX = event.rawX
                        lastRawY = event.rawY
                    }
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                if (!isDragging) {
                    val distToClose = hypot(event.x - closeCenterX, event.y - closeCenterY)
                    if (distToClose <= closeRadius * 1.6f) {
                        onCloseTap()
                    } else {
                        onOrbTap()
                    }
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}

class ScanLaserOverlayView(context: Context) : View(context) {

    private val density = context.resources.displayMetrics.density
    private var scanFraction = 0f
    private var progressPercent = 0

    private val dimPaint = Paint().apply {
        color = Color.argb(48, 0, 20, 14)
    }
    private val beamPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00FF9D")
        strokeWidth = 3f * density
    }
    private val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CC051814")
        style = Paint.Style.FILL
    }
    private val badgeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00E676")
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * density
    }
    private val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00FF9D")
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textSize = 13f * density
    }

    private val scanAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1600L
        repeatMode = ValueAnimator.REVERSE
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            scanFraction = it.animatedValue as Float
            invalidate()
        }
    }

    fun setProgress(percent: Int) {
        progressPercent = percent.coerceIn(0, 100)
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        scanAnimator.start()
    }

    override fun onDetachedFromWindow() {
        scanAnimator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        canvas.drawRect(0f, 0f, w, h, dimPaint)

        val beamY = h * (0.12f + 0.76f * scanFraction)
        val beamHeight = 72f * density
        beamPaint.shader = LinearGradient(
            0f,
            beamY - beamHeight,
            0f,
            beamY + beamHeight,
            intArrayOf(
                Color.TRANSPARENT,
                Color.argb(120, 0, 230, 118),
                Color.argb(165, 0, 229, 255),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.45f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, beamY - beamHeight, w, beamY + beamHeight, beamPaint)
        canvas.drawLine(0f, beamY, w, beamY, linePaint)

        val badgeRect = RectF(16f * density, 52f * density, 210f * density, 88f * density)
        canvas.drawRoundRect(badgeRect, 18f * density, 18f * density, badgeBgPaint)
        canvas.drawRoundRect(badgeRect, 18f * density, 18f * density, badgeBorderPaint)
        canvas.drawText(
            "AI SCANNING $progressPercent%",
            28f * density,
            75f * density,
            badgeTextPaint
        )
    }
}
