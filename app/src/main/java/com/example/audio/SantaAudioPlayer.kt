package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val TAG = "SantaAudioPlayer"

class SantaAudioPlayer(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _voiceReady = MutableStateFlow(false)
    val voiceReady: StateFlow<Boolean> = _voiceReady.asStateFlow()

    private var tts: TextToSpeech? = null
    private var ringJob: Job? = null
    private var pendingUtteranceCallback: ((Boolean) -> Unit)? = null
    @Volatile
    private var stopPcmRequested = false

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    configureBengaliSantaVoice()
                } else {
                    Log.w(TAG, "TextToSpeech init failed with status=$status")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create TextToSpeech", e)
        }
    }

    private fun configureBengaliSantaVoice() {
        val engine = tts ?: return
        val candidates = listOf(
            Locale.forLanguageTag("bn-BD"),
            Locale.forLanguageTag("bn-IN"),
            Locale.forLanguageTag("bn")
        )
        var selectedLocale: Locale? = null
        for (loc in candidates) {
            val res = engine.isLanguageAvailable(loc)
            if (res >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = loc
                selectedLocale = loc
                break
            }
        }
        if (selectedLocale == null) {
            Log.w(TAG, "Bengali TTS locale not explicitly reported available; attempting bn-BD anyway.")
            engine.language = Locale.forLanguageTag("bn-BD")
        } else {
            // Prefer a warm male/neutral voice if multiple Bengali voices are installed
            try {
                val voices = engine.voices.orEmpty().filter {
                    it.locale.language.equals("bn", ignoreCase = true)
                }
                val preferred = voices.firstOrNull {
                    it.name.contains("male", ignoreCase = true) ||
                        it.name.contains("bn-bd", ignoreCase = true) ||
                        it.name.contains("x-bng", ignoreCase = true)
                } ?: voices.firstOrNull()
                if (preferred != null) {
                    engine.voice = preferred
                }
            } catch (e: Exception) {
                Log.w(TAG, "Could not inspect TTS voices", e)
            }
        }

        // Warm, jolly, friendly Santa tone in Bengali
        engine.setPitch(0.86f)
        engine.setSpeechRate(0.92f)
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
            }

            override fun onDone(utteranceId: String?) {
                _isSpeaking.value = false
                pendingUtteranceCallback?.invoke(true)
                pendingUtteranceCallback = null
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
                pendingUtteranceCallback?.invoke(false)
                pendingUtteranceCallback = null
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                Log.w(TAG, "TTS error code=$errorCode for utterance=$utteranceId")
                _isSpeaking.value = false
                pendingUtteranceCallback?.invoke(false)
                pendingUtteranceCallback = null
            }
        })
        _voiceReady.value = true
    }

    /**
     * Plays a cheerful North Pole bell ringtone while connecting the call.
     */
    fun startRingingChime() {
        stopRingingChime()
        ringJob = scope.launch(Dispatchers.IO) {
            val sampleRate = 22_050
            // Gentle Jingle Bells motif notes (E5, E5, E5 ... E5, E5, E5 ... E5, G5, C5, D5, E5)
            val notes = listOf(
                659.25 to 170, 0.0 to 50,
                659.25 to 170, 0.0 to 50,
                659.25 to 320, 0.0 to 90,
                659.25 to 170, 0.0 to 50,
                659.25 to 170, 0.0 to 50,
                659.25 to 320, 0.0 to 90,
                659.25 to 170, 0.0 to 40,
                783.99 to 170, 0.0 to 40,
                523.25 to 210, 0.0 to 40,
                587.33 to 150, 0.0 to 40,
                659.25 to 420, 0.0 to 350
            )
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            var track: AudioTrack? = null
            try {
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION_SIGNALLING)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf.coerceAtLeast(4096))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                track.play()

                while (isActive) {
                    for ((freq, ms) in notes) {
                        if (!isActive) break
                        val numSamples = (sampleRate * ms) / 1000
                        val buf = ShortArray(numSamples)
                        if (freq > 0.0) {
                            for (i in 0 until numSamples) {
                                val t = i.toDouble() / sampleRate
                                val env = exp(-4.5 * t) * (1.0 - exp(-90.0 * t))
                                // Fundamental + soft bell shimmer harmonic
                                val wave = sin(2.0 * PI * freq * t) * 0.72 +
                                    sin(2.0 * PI * (freq * 2.0) * t) * 0.22
                                buf[i] = (wave * env * 9000.0).toInt()
                                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                                    .toShort()
                            }
                        }
                        track.write(buf, 0, buf.size)
                    }
                    delay(200)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Ringing chime audio playback skipped", e)
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun stopRingingChime() {
        ringJob?.cancel()
        ringJob = null
    }

    /**
     * Speaks Bengali text using Android TextToSpeech tuned as a warm, friendly Santa voice.
     * Returns true if playback completed normally.
     */
    suspend fun speakBengali(text: String): Boolean {
        val cleanText = text
            .replace("*", "")
            .replace("#", "")
            .trim()
        if (cleanText.isEmpty()) return false

        val engine = tts
        if (engine == null || !_voiceReady.value) {
            // Brief grace wait if TTS engine is still binding
            var waited = 0
            while (!_voiceReady.value && waited < 1200) {
                delay(100)
                waited += 100
            }
        }

        val activeEngine = tts ?: return false
        return suspendCancellableCoroutine { cont ->
            val utteranceId = UUID.randomUUID().toString()
            pendingUtteranceCallback = { success ->
                if (cont.isActive) {
                    cont.resume(success)
                }
            }
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            }
            _isSpeaking.value = true
            val result = activeEngine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
            if (result == TextToSpeech.ERROR) {
                _isSpeaking.value = false
                pendingUtteranceCallback = null
                if (cont.isActive) {
                    cont.resume(false)
                }
            }
            cont.invokeOnCancellation {
                pendingUtteranceCallback = null
                _isSpeaking.value = false
                try {
                    activeEngine.stop()
                } catch (_: Exception) {
                }
            }
        }
    }

    /**
     * Plays 24kHz/16kHz PCM audio bytes returned by Gemini audio synthesis, if available.
     */
    suspend fun playPcmAudio(pcmBytes: ByteArray, sampleRate: Int = 24_000): Boolean =
        withContext(Dispatchers.IO) {
            if (pcmBytes.isEmpty()) return@withContext false
            stopPcmRequested = false
            var track: AudioTrack? = null
            try {
                _isSpeaking.value = true
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf.coerceAtLeast(8192))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()
                var offset = 0
                val chunkSize = 4096
                while (offset < pcmBytes.size && currentCoroutineContext().isActive && !stopPcmRequested) {
                    val toWrite = minOf(chunkSize, pcmBytes.size - offset)
                    val written = track.write(pcmBytes, offset, toWrite)
                    if (written <= 0) break
                    offset += written
                }
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "PCM audio playback failed", e)
                false
            } finally {
                _isSpeaking.value = false
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Exception) {
                }
            }
        }

    fun stopSpeaking() {
        stopPcmRequested = true
        pendingUtteranceCallback = null
        _isSpeaking.value = false
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun release() {
        stopRingingChime()
        stopSpeaking()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        scope.cancel()
    }
}
