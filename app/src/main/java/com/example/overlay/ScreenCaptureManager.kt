package com.example.overlay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.util.Log
import android.view.WindowManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val TAG = "ScreenCaptureManager"

class ScreenCaptureManager(
    context: Context,
    private val mediaProjection: MediaProjection,
    private val onProjectionStopped: () -> Unit
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val captureMutex = Mutex()

    private var width: Int = 720
    private var height: Int = 1280
    private var densityDpi: Int = DisplayMetrics.DENSITY_HIGH

    private var imageReader: ImageReader? = null
    private var virtualDisplay: VirtualDisplay? = null
    @Volatile
    private var isReleased = false

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            Log.d(TAG, "MediaProjection stopped by system or user")
            releaseVirtualDisplay()
            onProjectionStopped()
        }
    }

    private val virtualDisplayCallback = object : VirtualDisplay.Callback() {
        override fun onPaused() {
            Log.d(TAG, "VirtualDisplay paused")
        }

        override fun onResumed() {
            Log.d(TAG, "VirtualDisplay resumed")
        }

        override fun onStopped() {
            Log.d(TAG, "VirtualDisplay stopped")
        }
    }

    init {
        resolveDisplayMetrics()
        mediaProjection.registerCallback(projectionCallback, mainHandler)
        ensureVirtualDisplay()
    }

    private fun resolveDisplayMetrics(): Boolean {
        val prevW = width
        val prevH = height

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            width = bounds.width().coerceAtLeast(360)
            height = bounds.height().coerceAtLeast(640)
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay?.getRealMetrics(metrics)
            densityDpi = metrics.densityDpi.takeIf { it > 0 } ?: DisplayMetrics.DENSITY_XHIGH
        } else {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(metrics)
            width = metrics.widthPixels.coerceAtLeast(360)
            height = metrics.heightPixels.coerceAtLeast(640)
            densityDpi = metrics.densityDpi.takeIf { it > 0 } ?: DisplayMetrics.DENSITY_XHIGH
        }

        // Downscale capture resolution if > 1080px wide to keep captures fast and under payload limits
        if (width > 1080) {
            val scale = 1080f / width.toFloat()
            width = 1080
            height = (height * scale).toInt().coerceAtLeast(1)
        }

        return width != prevW || height != prevH
    }

    private fun ensureVirtualDisplay() {
        if (isReleased) return
        val sizeChanged = resolveDisplayMetrics()
        val existingDisplay = virtualDisplay
        val existingReader = imageReader

        if (existingDisplay != null && existingReader != null) {
            if (sizeChanged) {
                try {
                    val newReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
                    existingDisplay.resize(width, height, densityDpi)
                    existingDisplay.surface = newReader.surface
                    existingReader.close()
                    imageReader = newReader
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to resize VirtualDisplay", e)
                }
            }
            return
        }

        try {
            val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
            imageReader = reader
            virtualDisplay = mediaProjection.createVirtualDisplay(
                "AutoAiScreenCapture",
                width,
                height,
                densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface,
                virtualDisplayCallback,
                mainHandler
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create persistent VirtualDisplay", e)
        }
    }

    suspend fun captureSingleFrame(): Bitmap? = captureMutex.withLock {
        withContext(Dispatchers.Default) {
            if (isReleased) return@withContext null
            ensureVirtualDisplay()
            val reader = imageReader ?: return@withContext null

            try {
                // Drain any stale frame sitting in the buffer before grabbing the latest screen state
                reader.acquireLatestImage()?.close()
                delay(180)

                var image = reader.acquireLatestImage()
                var attempts = 0
                while (image == null && attempts < 10 && !isReleased) {
                    delay(70)
                    image = reader.acquireLatestImage()
                    attempts++
                }

                if (image == null) {
                    Log.w(TAG, "No image frame acquired from VirtualDisplay")
                    return@withContext null
                }

                image.use { img ->
                    val plane = img.planes[0]
                    val buffer = plane.buffer
                    val pixelStride = plane.pixelStride
                    val rowStride = plane.rowStride
                    val rowPadding = rowStride - pixelStride * width
                    val paddedBitmap = Bitmap.createBitmap(
                        width + rowPadding / pixelStride,
                        height,
                        Bitmap.Config.ARGB_8888
                    )
                    paddedBitmap.copyPixelsFromBuffer(buffer)
                    val cropped = Bitmap.createBitmap(paddedBitmap, 0, 0, width, height)
                    if (cropped != paddedBitmap) {
                        paddedBitmap.recycle()
                    }
                    return@withContext cropped
                }
            } catch (e: Exception) {
                Log.e(TAG, "captureSingleFrame failed", e)
                return@withContext null
            }
        }
    }

    private fun releaseVirtualDisplay() {
        try {
            virtualDisplay?.release()
        } catch (_: Exception) {
        }
        virtualDisplay = null
        try {
            imageReader?.close()
        } catch (_: Exception) {
        }
        imageReader = null
    }

    fun release() {
        isReleased = true
        releaseVirtualDisplay()
        try {
            mediaProjection.unregisterCallback(projectionCallback)
        } catch (_: Exception) {
        }
        try {
            mediaProjection.stop()
        } catch (_: Exception) {
        }
    }
}
