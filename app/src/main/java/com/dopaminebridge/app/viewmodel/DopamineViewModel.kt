package com.dopaminebridge.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dopaminebridge.app.data.ProgressRepository
import com.dopaminebridge.app.data.UserProgress
import com.dopaminebridge.app.sensory.AudioProfile
import com.dopaminebridge.app.sensory.HapticIntensity
import com.dopaminebridge.app.sensory.HapticPattern
import com.dopaminebridge.app.sensory.SensoryEngine
import com.dopaminebridge.app.sensory.SoundscapeId
import com.dopaminebridge.app.service.FocusTimerService
import com.dopaminebridge.app.service.FocusTimerState
import com.dopaminebridge.app.ui.theme.ThemeId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LoopStage { IDLE, FOG_CLEAR, PULSE_SHIFT, ECHO_GRID, FOCUS_LOCK }

data class DopamineUiState(
    val progress: UserProgress = UserProgress(),
    val timer: FocusTimerState = FocusTimerState(),
    val loopStage: LoopStage = LoopStage.IDLE,
    val loopActive: Boolean = false,
    val primaryTarget: String = ""
)

class DopamineViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ProgressRepository(application)
    val sensoryEngine = SensoryEngine(application)

    private val loopStageFlow = MutableStateFlow(LoopStage.IDLE)
    private val loopActiveFlow = MutableStateFlow(false)
    private val primaryTargetFlow = MutableStateFlow("")

    val uiState: StateFlow<DopamineUiState> = combine(
        repository.observeProgress(),
        FocusTimerService.state,
        loopStageFlow,
        loopActiveFlow,
        primaryTargetFlow
    ) { progress, timer, stage, loopActive, target ->
        DopamineUiState(progress, timer, stage, loopActive, target)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DopamineUiState())

    init {
        viewModelScope.launch { repository.ensureSeeded() }
    }

    fun setPrimaryTarget(text: String) {
        primaryTargetFlow.value = text
        viewModelScope.launch { repository.setLastTarget(text) }
    }

    fun setHapticIntensity(intensity: HapticIntensity) {
        viewModelScope.launch { repository.setHapticIntensity(intensity.name) }
    }

    fun currentHapticIntensity(): HapticIntensity =
        HapticIntensity.values().find { it.name == uiState.value.progress.hapticIntensity } ?: HapticIntensity.CRISP

    fun toggleBrownNoise(enable: Boolean) {
        if (enable) {
            sensoryEngine.startSoundscape(SoundscapeId.DEEP_BROWN_NOISE)
        } else {
            sensoryEngine.stopSoundscape()
        }
    }

    fun startIgniteFocusLoop() {
        loopActiveFlow.value = true
        loopStageFlow.value = LoopStage.FOG_CLEAR
    }

    fun advanceLoop() {
        loopStageFlow.value = when (loopStageFlow.value) {
            LoopStage.FOG_CLEAR -> LoopStage.PULSE_SHIFT
            LoopStage.PULSE_SHIFT -> LoopStage.FOCUS_LOCK
            else -> LoopStage.IDLE
        }
        if (loopStageFlow.value == LoopStage.IDLE) {
            loopActiveFlow.value = false
        }
    }

    fun endLoop() {
        loopActiveFlow.value = false
        loopStageFlow.value = LoopStage.IDLE
    }

    fun startFocusSession(durationMinutes: Int) {
        FocusTimerService.start(
            getApplication(),
            durationMinutes * 60 * 1000L,
            primaryTargetFlow.value
        )
    }

    fun stopFocusSession() {
        FocusTimerService.stop(getApplication())
    }

    fun onFocusSessionAcknowledged(completedMinutes: Int) {
        viewModelScope.launch {
            val coresAwarded = if (completedMinutes >= 45) 2 else 1
            repository.addEnergyCores(coresAwarded)
            repository.addDeepFocusMinutes(completedMinutes)
        }
        FocusTimerService.consumeCompletion()
    }

    fun spendCoreForReactorPulse(onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = repository.spendEnergyCores(1)
            onResult(success)
        }
    }

    fun unlockTheme(themeId: ThemeId, cost: Int, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = repository.spendEnergyCores(cost)
            if (success) repository.unlockTheme(themeId.name)
            onResult(success)
        }
    }

    fun setActiveTheme(themeId: ThemeId) {
        viewModelScope.launch { repository.setActiveTheme(themeId.name) }
    }

    fun setActiveAudioProfile(profile: AudioProfile) {
        viewModelScope.launch { repository.setActiveAudioProfile(profile.name) }
    }

    fun setActiveSoundscape(soundscape: SoundscapeId) {
        viewModelScope.launch { repository.setActiveSoundscape(soundscape.name) }
    }

    fun unlockAudioProfile(profile: AudioProfile, cost: Int, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = repository.spendEnergyCores(cost)
            if (success) repository.unlockAudioProfile(profile.name)
            onResult(success)
        }
    }

    fun unlockSoundscape(soundscape: SoundscapeId, cost: Int, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = repository.spendEnergyCores(cost)
            if (success) repository.unlockSoundscape(soundscape.name)
            onResult(success)
        }
    }

    fun haptic(pattern: HapticPattern) {
        sensoryEngine.haptic(currentHapticIntensity(), pattern)
    }

    override fun onCleared() {
        sensoryEngine.release()
        super.onCleared()
    }
}
