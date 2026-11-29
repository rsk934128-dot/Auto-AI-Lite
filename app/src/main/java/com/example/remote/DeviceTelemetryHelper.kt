package com.example.remote

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Process
import android.os.SystemClock
import java.io.File
import kotlin.math.roundToInt

data class DeviceTelemetry(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val batteryTempC: Double,
    val cpuPercent: Double,
    val cpuScope: String,
    val sampledAt: Long
)

object DeviceTelemetryHelper {

    private var lastProcTotal: Long = -1L
    private var lastProcIdle: Long = -1L
    private var lastAppCpuMs: Long = -1L
    private var lastWallMs: Long = -1L
    private var lastCpuPercent: Double = 0.0
    private var lastCpuScope: String = "process"

    @Synchronized
    fun sample(context: Context): DeviceTelemetry {
        val (batteryPct, charging, tempC) = readBattery(context)
        val (cpuPct, scope) = readCpuPercent()
        return DeviceTelemetry(
            batteryPercent = batteryPct,
            isCharging = charging,
            batteryTempC = tempC,
            cpuPercent = cpuPct,
            cpuScope = scope,
            sampledAt = System.currentTimeMillis()
        )
    }

    private fun readBattery(context: Context): Triple<Int, Boolean, Double> {
        val intentFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val batteryIntent = try {
            context.registerReceiver(null, intentFilter)
        } catch (_: Exception) {
            null
        }

        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val pctFromIntent = if (level >= 0 && scale > 0) {
            ((level * 100f) / scale).roundToInt().coerceIn(0, 100)
        } else {
            -1
        }

        val batteryMgr = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val pctFromMgr = batteryMgr?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            ?.takeIf { it in 0..100 }

        val finalPct = when {
            pctFromIntent in 0..100 -> pctFromIntent
            pctFromMgr != null -> pctFromMgr
            else -> 0
        }

        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val rawTemp = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = if (rawTemp > 0) ((rawTemp / 10.0) * 10.0).roundToInt() / 10.0 else 0.0

        return Triple(finalPct, isCharging, tempC)
    }

    private fun readCpuPercent(): Pair<Double, String> {
        // 1. Try system-wide /proc/stat first (works on API 24-25; restricted on Android 8+ SELinux)
        val procStatSample = readProcStatSample()
        if (procStatSample != null) {
            val (total, idle) = procStatSample
            if (lastProcTotal > 0L && total > lastProcTotal) {
                val deltaTotal = total - lastProcTotal
                val deltaIdle = (idle - lastProcIdle).coerceAtLeast(0L)
                lastCpuPercent = computeCpuPercentFromTotals(deltaTotal, deltaIdle)
                lastCpuScope = "system"
            }
            lastProcTotal = total
            lastProcIdle = idle
            return lastCpuPercent to lastCpuScope
        }

        // 2. Fallback for Android 8+: real process CPU usage + scaling frequency signal
        val nowWall = SystemClock.elapsedRealtime()
        val nowAppCpu = Process.getElapsedCpuTime()
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)

        if (lastWallMs > 0L && nowWall > lastWallMs && lastAppCpuMs >= 0L) {
            val deltaWall = nowWall - lastWallMs
            val deltaCpu = (nowAppCpu - lastAppCpuMs).coerceAtLeast(0L)
            val procRatio = computeProcessCpuPercent(deltaCpu, deltaWall, cores)
            val freqPct = readMaxCoreFreqRatioPercent()
            // Combine active app CPU usage with device CPU frequency scaling load when readable
            lastCpuPercent = if (freqPct != null) {
                (((procRatio * 0.6) + (freqPct * 0.4)) * 10.0).roundToInt() / 10.0
            } else {
                procRatio
            }
            lastCpuScope = if (freqPct != null) "device_freq+app" else "app_process"
        } else {
            val freqPct = readMaxCoreFreqRatioPercent()
            if (freqPct != null) {
                lastCpuPercent = freqPct
                lastCpuScope = "device_freq"
            }
        }
        lastWallMs = nowWall
        lastAppCpuMs = nowAppCpu
        return lastCpuPercent to lastCpuScope
    }

    private fun readProcStatSample(): Pair<Long, Long>? {
        return try {
            val firstLine = File("/proc/stat").bufferedReader().use { it.readLine() } ?: return null
            if (!firstLine.startsWith("cpu ")) return null
            val parts = firstLine.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
            if (parts.size < 4) return null
            val total = parts.sum()
            val idle = parts[3] + (parts.getOrNull(4) ?: 0L)
            total to idle
        } catch (_: Exception) {
            null
        }
    }

    private fun readMaxCoreFreqRatioPercent(): Double? {
        return try {
            val cur = File("/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq")
                .takeIf { it.canRead() }?.readText()?.trim()?.toDoubleOrNull() ?: return null
            val max = File("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq")
                .takeIf { it.canRead() }?.readText()?.trim()?.toDoubleOrNull() ?: return null
            if (max <= 0.0) return null
            (((cur / max) * 100.0).coerceIn(0.0, 100.0) * 10.0).roundToInt() / 10.0
        } catch (_: Exception) {
            null
        }
    }

    internal fun computeCpuPercentFromTotals(deltaTotal: Long, deltaIdle: Long): Double {
        if (deltaTotal <= 0L) return 0.0
        val active = (deltaTotal - deltaIdle).coerceAtLeast(0L)
        val raw = (active.toDouble() / deltaTotal.toDouble()) * 100.0
        return ((raw.coerceIn(0.0, 100.0)) * 10.0).roundToInt() / 10.0
    }

    internal fun computeProcessCpuPercent(deltaCpuMs: Long, deltaWallMs: Long, cores: Int): Double {
        if (deltaWallMs <= 0L || cores <= 0) return 0.0
        val raw = (deltaCpuMs.toDouble() / (deltaWallMs.toDouble() * cores.toDouble())) * 100.0
        return ((raw.coerceIn(0.0, 100.0)) * 10.0).roundToInt() / 10.0
    }
}
