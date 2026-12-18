package com.example.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

private const val TAG = "BanglaVoiceRecorder"
private const val SAMPLE_RATE = 16_000
private const val MAX_RECORDING_MS = 15_000L
private const val SILENCE_TIMEOUT_AFTER_SPEECH_MS = 1_800L
private const val INITIAL_SILENCE_TIMEOUT_MS = 8_000L
private const val SPEECH_RMS_THRESHOLD = 420.0

sealed interface RecordingResult {
    data class Captured(val wavBytes: ByteArray) : RecordingResult
    data object TooQuiet : RecordingResult
    data class Failed(val reason: String) : RecordingResult
}

class BanglaVoiceRecorder {

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    @Volatile
    private var stopRequested = false

    fun requestStop() {
        stopRequested = true
    }

    @SuppressLint("MissingPermission")
    suspend fun recordUtterance(): RecordingResult = withContext(Dispatchers.IO) {
        stopRequested = false
        _amplitude.value = 0f

        val minBuffer = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(SAMPLE_RATE / 5 * 2)

        val audioSource = MediaRecorder.AudioSource.VOICE_RECOGNITION
        var recorder: AudioRecord? = null
        try {
            recorder = AudioRecord(
                audioSource,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuffer * 2
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                recorder = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuffer * 2
                )
            }
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                return@withContext RecordingResult.Failed("Microphone could not be initialized.")
            }

            val pcmStream = ByteArrayOutputStream()
            val readBuffer = ShortArray(minBuffer / 2)
            val byteBuffer = ByteArray(readBuffer.size * 2)

            recorder.startRecording()
            val startTime = System.currentTimeMillis()
            var lastSpeechTime = 0L
            var hasDetectedSpeech = false

            while (currentCoroutineContext().isActive && !stopRequested) {
                val readCount = recorder.read(readBuffer, 0, readBuffer.size)
                if (readCount > 0) {
                    var sumSq = 0.0
                    for (i in 0 until readCount) {
                        val s = readBuffer[i].toInt()
                        sumSq += (s * s).toDouble()
                        byteBuffer[i * 2] = (s and 0xFF).toByte()
                        byteBuffer[i * 2 + 1] = ((s shr 8) and 0xFF).toByte()
                    }
                    pcmStream.write(byteBuffer, 0, readCount * 2)

                    val rms = sqrt(sumSq / readCount)
                    val normalized = ((rms - 120.0) / 3000.0).toFloat().coerceIn(0f, 1f)
                    _amplitude.value = normalized

                    val now = System.currentTimeMillis()
                    if (rms > SPEECH_RMS_THRESHOLD) {
                        hasDetectedSpeech = true
                        lastSpeechTime = now
                    }

                    val elapsed = now - startTime
                    if (elapsed >= MAX_RECORDING_MS) {
                        break
                    }
                    if (hasDetectedSpeech && (now - lastSpeechTime) >= SILENCE_TIMEOUT_AFTER_SPEECH_MS) {
                        break
                    }
                    if (!hasDetectedSpeech && elapsed >= INITIAL_SILENCE_TIMEOUT_MS) {
                        break
                    }
                } else if (readCount < 0) {
                    Log.w(TAG, "AudioRecord read error code=$readCount")
                    break
                }
            }

            val pcmBytes = pcmStream.toByteArray()
            if (pcmBytes.size < SAMPLE_RATE / 2 || (!hasDetectedSpeech && !stopRequested)) {
                return@withContext RecordingResult.TooQuiet
            }
            // Even if user tapped Stop manually, verify there is meaningful audio length
            if (pcmBytes.size < 3_200) {
                return@withContext RecordingResult.TooQuiet
            }

            RecordingResult.Captured(wrapPcmAsWav(pcmBytes))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Recording failed", e)
            RecordingResult.Failed(e.localizedMessage ?: "Audio recording failed.")
        } finally {
            _amplitude.value = 0f
            try {
                if (recorder?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    recorder.stop()
                }
            } catch (_: Exception) {
            }
            try {
                recorder?.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun wrapPcmAsWav(pcmData: ByteArray): ByteArray {
        val totalDataLen = pcmData.size + 36
        val byteRate = SAMPLE_RATE * 2 // 16-bit mono
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalDataLen)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1.toShort()) // PCM format
            putShort(1.toShort()) // Mono
            putInt(SAMPLE_RATE)
            putInt(byteRate)
            putShort(2.toShort()) // Block align
            putShort(16.toShort()) // Bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcmData.size)
        }.array()

        return header + pcmData
    }
}
