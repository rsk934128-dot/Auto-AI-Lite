package com.example.voice

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

private const val TAG = "AudioRecorder"
private const val SAMPLE_RATE_HZ = 16000
private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
private const val MAX_RECORDING_MS = 20_000L

class AudioRecorder(private val context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null
    private var pcmBuffer = ByteArrayOutputStream()
    private var startTimestampMs = 0L

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    fun hasMicrophonePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun startRecording(
        onMaxDurationReached: () -> Unit = {},
        onError: (String) -> Unit = {}
    ): Boolean {
        if (!hasMicrophonePermission()) {
            onError("Microphone permission is required for audio recording.")
            return false
        }
        if (_isRecording.value) return true

        val minBufSize = AudioRecord.getMinBufferSize(
            SAMPLE_RATE_HZ,
            CHANNEL_CONFIG,
            AUDIO_FORMAT
        )
        if (minBufSize <= 0) {
            onError("Audio hardware buffer unavailable on this device.")
            return false
        }

        val bufferSize = (minBufSize * 2).coerceAtLeast(4096)
        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE_HZ,
                CHANNEL_CONFIG,
                AUDIO_FORMAT,
                bufferSize
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create AudioRecord", e)
            onError(e.localizedMessage ?: "Failed to initialize microphone.")
            return false
        }

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            onError("Microphone initialization failed.")
            return false
        }

        pcmBuffer = ByteArrayOutputStream()
        audioRecord = recorder
        startTimestampMs = System.currentTimeMillis()
        _durationMs.value = 0L
        _audioLevel.value = 0f

        try {
            recorder.startRecording()
        } catch (e: Exception) {
            recorder.release()
            audioRecord = null
            onError(e.localizedMessage ?: "Failed to start recording.")
            return false
        }

        _isRecording.value = true
        recordingJob = scope.launch {
            val shortChunk = ShortArray(bufferSize / 2)
            val byteChunk = ByteArray(shortChunk.size * 2)
            while (isActive && _isRecording.value) {
                val readCount = recorder.read(shortChunk, 0, shortChunk.size)
                if (readCount > 0) {
                    var sumSquares = 0.0
                    val bb = ByteBuffer.wrap(byteChunk).order(ByteOrder.LITTLE_ENDIAN)
                    for (i in 0 until readCount) {
                        val sample = shortChunk[i]
                        bb.putShort(sample)
                        sumSquares += sample.toDouble() * sample.toDouble()
                    }
                    synchronized(pcmBuffer) {
                        pcmBuffer.write(byteChunk, 0, readCount * 2)
                    }
                    val rms = sqrt(sumSquares / readCount).toFloat()
                    // Normalize RMS (typical speech ~500..8000 on 16-bit PCM)
                    _audioLevel.value = (rms / 6000f).coerceIn(0f, 1f)
                }

                val elapsed = System.currentTimeMillis() - startTimestampMs
                _durationMs.value = elapsed
                if (elapsed >= MAX_RECORDING_MS) {
                    launch(Dispatchers.Main) {
                        onMaxDurationReached()
                    }
                    break
                }
            }
        }
        return true
    }

    fun stopRecordingAndGetWav(): ByteArray? {
        if (!_isRecording.value && audioRecord == null) return null
        _isRecording.value = false
        _audioLevel.value = 0f

        try {
            recordingJob?.cancel()
        } catch (_: Exception) {
        }
        recordingJob = null

        val recorder = audioRecord
        audioRecord = null
        if (recorder != null) {
            try {
                if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    recorder.stop()
                }
            } catch (e: Exception) {
                Log.w(TAG, "AudioRecord.stop failed", e)
            }
            try {
                recorder.release()
            } catch (_: Exception) {
            }
        }

        val pcmBytes = synchronized(pcmBuffer) { pcmBuffer.toByteArray() }
        // Require at least ~0.25s of audio (16000 * 2 * 0.25 = 8000 bytes)
        if (pcmBytes.size < 8000) {
            return null
        }
        return wrapPcmAsWav(pcmBytes)
    }

    private fun wrapPcmAsWav(pcmData: ByteArray): ByteArray {
        val channels = 1
        val bitsPerSample = 16
        val byteRate = SAMPLE_RATE_HZ * channels * bitsPerSample / 8
        val totalAudioLen = pcmData.size
        val totalDataLen = totalAudioLen + 36

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(totalDataLen)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16) // PCM subchunk size
        header.putShort(1.toShort()) // AudioFormat = 1 (PCM)
        header.putShort(channels.toShort())
        header.putInt(SAMPLE_RATE_HZ)
        header.putInt(byteRate)
        header.putShort((channels * bitsPerSample / 8).toShort())
        header.putShort(bitsPerSample.toShort())
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(totalAudioLen)

        return ByteArray(44 + pcmData.size).apply {
            System.arraycopy(header.array(), 0, this, 0, 44)
            System.arraycopy(pcmData, 0, this, 44, pcmData.size)
        }
    }

    fun release() {
        stopRecordingAndGetWav()
        scope.cancel()
    }
}
