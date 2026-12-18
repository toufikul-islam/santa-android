package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.SantaAiRepository
import com.example.ai.SantaMood
import com.example.audio.BanglaVoiceRecorder
import com.example.audio.RecordingResult
import com.example.audio.SantaAudioPlayer
import com.example.data.KidProfile
import com.example.data.KidProfileRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "SantaCallViewModel"

enum class CallPhase {
    HOME,
    RINGING,
    ACTIVE,
    ENDED
}

enum class InteractionPhase {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR
}

data class SantaCallUiState(
    val callPhase: CallPhase = CallPhase.HOME,
    val interactionPhase: InteractionPhase = InteractionPhase.IDLE,
    val kidProfile: KidProfile = KidProfile(),
    val callDurationSeconds: Int = 0,
    val lastKidBengali: String = "",
    val lastSantaBengali: String = "",
    val santaMood: SantaMood = SantaMood.HAPPY,
    val micAmplitude: Float = 0f,
    val isCameraEnabled: Boolean = true,
    val useFrontCamera: Boolean = true,
    val isParentSheetOpen: Boolean = false,
    val isPhraseSheetOpen: Boolean = false,
    val errorMessage: String? = null
)

class SantaCallViewModel(application: Application) : AndroidViewModel(application) {

    private val profileRepository = KidProfileRepository(application)
    private val aiRepository = SantaAiRepository()
    private val voiceRecorder = BanglaVoiceRecorder()
    private val audioPlayer = SantaAudioPlayer(application)

    private val _uiState = MutableStateFlow(SantaCallUiState())
    val uiState: StateFlow<SantaCallUiState> = _uiState.asStateFlow()

    private var activeCallJob: Job? = null
    private var timerJob: Job? = null
    private var interactionJob: Job? = null

    init {
        viewModelScope.launch {
            profileRepository.profileFlow.collect { profile ->
                _uiState.update { it.copy(kidProfile = profile) }
            }
        }
        viewModelScope.launch {
            voiceRecorder.amplitude.collect { amp ->
                _uiState.update { it.copy(micAmplitude = amp) }
            }
        }
        viewModelScope.launch {
            audioPlayer.isSpeaking.collect { speaking ->
                _uiState.update { current ->
                    if (speaking && current.callPhase == CallPhase.ACTIVE &&
                        current.interactionPhase != InteractionPhase.LISTENING &&
                        current.interactionPhase != InteractionPhase.THINKING
                    ) {
                        current.copy(interactionPhase = InteractionPhase.SPEAKING)
                    } else if (!speaking && current.interactionPhase == InteractionPhase.SPEAKING) {
                        current.copy(interactionPhase = InteractionPhase.IDLE)
                    } else {
                        current
                    }
                }
            }
        }
    }

    fun openParentSheet() {
        _uiState.update { it.copy(isParentSheetOpen = true) }
    }

    fun closeParentSheet() {
        _uiState.update { it.copy(isParentSheetOpen = false) }
    }

    fun saveKidProfile(profile: KidProfile) {
        viewModelScope.launch {
            profileRepository.saveProfile(profile)
            _uiState.update { it.copy(isParentSheetOpen = false) }
        }
    }

    fun toggleSubtitles() {
        val next = !_uiState.value.kidProfile.showSubtitles
        viewModelScope.launch {
            profileRepository.setShowSubtitles(next)
        }
    }

    fun toggleCamera() {
        _uiState.update { it.copy(isCameraEnabled = !it.isCameraEnabled) }
    }

    fun flipCamera() {
        _uiState.update { it.copy(useFrontCamera = !it.useFrontCamera) }
    }

    fun openPhraseSheet() {
        _uiState.update { it.copy(isPhraseSheetOpen = true) }
    }

    fun closePhraseSheet() {
        _uiState.update { it.copy(isPhraseSheetOpen = false) }
    }

    fun startVideoCall(hasAudioPermission: Boolean) {
        activeCallJob?.cancel()
        timerJob?.cancel()
        interactionJob?.cancel()
        audioPlayer.stopSpeaking()
        aiRepository.resetConversation()

        _uiState.update {
            it.copy(
                callPhase = CallPhase.RINGING,
                interactionPhase = InteractionPhase.IDLE,
                callDurationSeconds = 0,
                lastKidBengali = "",
                lastSantaBengali = "",
                santaMood = SantaMood.HAPPY,
                errorMessage = null,
                isPhraseSheetOpen = false
            )
        }

        activeCallJob = viewModelScope.launch {
            audioPlayer.startRingingChime()
            val ringStart = System.currentTimeMillis()
            try {
                val profile = _uiState.value.kidProfile
                val greeting = aiRepository.generateGreeting(profile)

                // Keep the magical North Pole ringing for at least 2.2 seconds
                val elapsed = System.currentTimeMillis() - ringStart
                if (elapsed < 2_200L) {
                    delay(2_200L - elapsed)
                }

                audioPlayer.stopRingingChime()
                startCallTimer()

                _uiState.update {
                    it.copy(
                        callPhase = CallPhase.ACTIVE,
                        interactionPhase = InteractionPhase.SPEAKING,
                        lastSantaBengali = greeting.santaReplyBengali,
                        santaMood = greeting.santaMood,
                        errorMessage = null
                    )
                }

                speakSantaReply(greeting.santaReplyBengali)

                _uiState.update {
                    if (it.interactionPhase == InteractionPhase.SPEAKING) {
                        it.copy(interactionPhase = InteractionPhase.IDLE)
                    } else it
                }

                if (hasAudioPermission && _uiState.value.kidProfile.autoListenAfterSanta &&
                    _uiState.value.callPhase == CallPhase.ACTIVE
                ) {
                    delay(350)
                    startListeningForBangla()
                }
            } catch (e: TimeoutCancellationException) {
                audioPlayer.stopRingingChime()
                Log.e(TAG, "Greeting timed out", e)
                startCallTimer()
                _uiState.update {
                    it.copy(
                        callPhase = CallPhase.ACTIVE,
                        interactionPhase = InteractionPhase.ERROR,
                        errorMessage = "Connection to the North Pole timed out. Tap Talk or Quick Phrases to try again."
                    )
                }
            } catch (e: CancellationException) {
                audioPlayer.stopRingingChime()
                throw e
            } catch (e: Exception) {
                audioPlayer.stopRingingChime()
                Log.e(TAG, "Failed to connect greeting", e)
                startCallTimer()
                _uiState.update {
                    it.copy(
                        callPhase = CallPhase.ACTIVE,
                        interactionPhase = InteractionPhase.ERROR,
                        errorMessage = e.localizedMessage ?: "Could not reach Santa right now."
                    )
                }
            }
        }
    }

    private fun startCallTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1_000L)
                _uiState.update { it.copy(callDurationSeconds = it.callDurationSeconds + 1) }
            }
        }
    }

    fun onMicButtonTapped(hasAudioPermission: Boolean) {
        if (!hasAudioPermission) {
            _uiState.update {
                it.copy(
                    interactionPhase = InteractionPhase.ERROR,
                    errorMessage = "Microphone permission is needed so Santa can hear Bangla. You can also use Quick Phrases below!"
                )
            }
            return
        }

        when (_uiState.value.interactionPhase) {
            InteractionPhase.LISTENING -> {
                // Stop recording early and send immediately
                voiceRecorder.requestStop()
            }
            InteractionPhase.THINKING -> {
                // Wait while Santa is formulating his reply
            }
            InteractionPhase.SPEAKING -> {
                audioPlayer.stopSpeaking()
                startListeningForBangla()
            }
            InteractionPhase.IDLE, InteractionPhase.ERROR -> {
                startListeningForBangla()
            }
        }
    }

    private fun startListeningForBangla() {
        interactionJob?.cancel()
        audioPlayer.stopSpeaking()

        interactionJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    interactionPhase = InteractionPhase.LISTENING,
                    errorMessage = null
                )
            }

            when (val result = voiceRecorder.recordUtterance()) {
                is RecordingResult.Captured -> {
                    _uiState.update { it.copy(interactionPhase = InteractionPhase.THINKING) }
                    processSantaTurn {
                        aiRepository.respondToBanglaAudio(
                            wavBytes = result.wavBytes,
                            profile = _uiState.value.kidProfile
                        )
                    }
                }
                is RecordingResult.TooQuiet -> {
                    val gentlePrompt = "হো হো! তোমার কথাটা একটু আস্তে শোনা গেল সোনা। আরেকটু কাছে এসে বাংলায় বলবে?"
                    _uiState.update {
                        it.copy(
                            interactionPhase = InteractionPhase.SPEAKING,
                            lastSantaBengali = gentlePrompt,
                            santaMood = SantaMood.HAPPY
                        )
                    }
                    speakSantaReply(gentlePrompt)
                    _uiState.update {
                        if (it.interactionPhase == InteractionPhase.SPEAKING) {
                            it.copy(interactionPhase = InteractionPhase.IDLE)
                        } else it
                    }
                }
                is RecordingResult.Failed -> {
                    _uiState.update {
                        it.copy(
                            interactionPhase = InteractionPhase.ERROR,
                            errorMessage = result.reason
                        )
                    }
                }
            }
        }
    }

    fun sendTypedOrQuickBangla(message: String) {
        val trimmed = message.trim()
        if (trimmed.isBlank()) return

        interactionJob?.cancel()
        voiceRecorder.requestStop()
        audioPlayer.stopSpeaking()

        _uiState.update {
            it.copy(
                isPhraseSheetOpen = false,
                interactionPhase = InteractionPhase.THINKING,
                lastKidBengali = trimmed,
                errorMessage = null
            )
        }

        interactionJob = viewModelScope.launch {
            processSantaTurn {
                aiRepository.respondToText(
                    userMessage = trimmed,
                    profile = _uiState.value.kidProfile
                )
            }
        }
    }

    private suspend fun processSantaTurn(
        callAi: suspend () -> com.example.ai.SantaTurnResponse
    ) {
        try {
            val response = callAi()
            _uiState.update {
                it.copy(
                    interactionPhase = InteractionPhase.SPEAKING,
                    lastKidBengali = response.heardBengali.ifBlank { it.lastKidBengali },
                    lastSantaBengali = response.santaReplyBengali,
                    santaMood = response.santaMood,
                    errorMessage = null
                )
            }
            speakSantaReply(response.santaReplyBengali)
            _uiState.update {
                if (it.interactionPhase == InteractionPhase.SPEAKING) {
                    it.copy(interactionPhase = InteractionPhase.IDLE)
                } else it
            }

            if (_uiState.value.kidProfile.autoListenAfterSanta &&
                _uiState.value.callPhase == CallPhase.ACTIVE
            ) {
                delay(350)
                startListeningForBangla()
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Santa AI response timed out", e)
            _uiState.update {
                it.copy(
                    interactionPhase = InteractionPhase.ERROR,
                    errorMessage = "Santa took a little too long to answer. Please try speaking again!"
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Santa AI response failed", e)
            _uiState.update {
                it.copy(
                    interactionPhase = InteractionPhase.ERROR,
                    errorMessage = e.localizedMessage ?: "Failed to get Santa's reply."
                )
            }
        }
    }

    private suspend fun speakSantaReply(text: String) {
        if (_uiState.value.kidProfile.preferAiVoice) {
            val synthesized = aiRepository.synthesizeSantaVoice(text)
            if (synthesized != null && _uiState.value.callPhase == CallPhase.ACTIVE) {
                val played = audioPlayer.playPcmAudio(
                    pcmBytes = synthesized.pcmBytes,
                    sampleRate = synthesized.sampleRate
                )
                if (played) return
            }
        }
        if (_uiState.value.callPhase == CallPhase.ACTIVE) {
            audioPlayer.speakBengali(text)
        }
    }

    fun endCall() {
        val wasActive = _uiState.value.callPhase == CallPhase.ACTIVE
        activeCallJob?.cancel()
        timerJob?.cancel()
        interactionJob?.cancel()
        voiceRecorder.requestStop()
        audioPlayer.stopRingingChime()
        audioPlayer.stopSpeaking()
        aiRepository.resetConversation()

        _uiState.update {
            it.copy(
                callPhase = if (wasActive) CallPhase.ENDED else CallPhase.HOME,
                interactionPhase = InteractionPhase.IDLE,
                isPhraseSheetOpen = false,
                errorMessage = null
            )
        }
    }

    fun returnHome() {
        _uiState.update {
            it.copy(
                callPhase = CallPhase.HOME,
                interactionPhase = InteractionPhase.IDLE,
                callDurationSeconds = 0,
                lastKidBengali = "",
                lastSantaBengali = "",
                errorMessage = null
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeCallJob?.cancel()
        timerJob?.cancel()
        interactionJob?.cancel()
        voiceRecorder.requestStop()
        audioPlayer.release()
    }
}
