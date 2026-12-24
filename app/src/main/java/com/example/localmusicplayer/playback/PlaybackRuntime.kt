package com.example.localmusicplayer.playback

import com.example.localmusicplayer.model.AudioTrack
import com.example.localmusicplayer.model.PlaybackMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SleepTimerPreset(val minutes: Int?) {
    OFF(null),
    MIN_15(15),
    MIN_30(30),
    MIN_45(45),
    MIN_60(60),
    END_OF_TRACK(null),
}

data class SleepTimerState(
    val preset: SleepTimerPreset = SleepTimerPreset.OFF,
    val remainingMs: Long = 0L,
) {
    val isActive: Boolean get() = preset != SleepTimerPreset.OFF
}

data class EqualizerBandUi(
    val index: Int,
    val centerFreqHz: Int,
    val levelMb: Int,
)

data class EqualizerUiState(
    val isSupported: Boolean = true,
    val isReady: Boolean = false,
    val enabled: Boolean = false,
    val applyToAll: Boolean = false,
    val minLevelMb: Int = -1500,
    val maxLevelMb: Int = 1500,
    val bands: List<EqualizerBandUi> = emptyList(),
    val activeTrackId: String? = null,
)

object PlaybackRuntime {
    const val ACTION_CYCLE_MODE = "com.example.localmusicplayer.ACTION_CYCLE_MODE"
    const val ACTION_TOGGLE_PLAY_PAUSE = "com.example.localmusicplayer.ACTION_TOGGLE_PLAY_PAUSE"
    const val ACTION_SET_SLEEP_TIMER = "com.example.localmusicplayer.ACTION_SET_SLEEP_TIMER"
    const val ACTION_SET_SPEED = "com.example.localmusicplayer.ACTION_SET_SPEED"
    const val ACTION_EQ_SET_ENABLED = "com.example.localmusicplayer.ACTION_EQ_SET_ENABLED"
    const val ACTION_EQ_SET_APPLY_ALL = "com.example.localmusicplayer.ACTION_EQ_SET_APPLY_ALL"
    const val ACTION_EQ_SET_BAND = "com.example.localmusicplayer.ACTION_EQ_SET_BAND"
    const val ACTION_EQ_APPLY_LEVELS = "com.example.localmusicplayer.ACTION_EQ_APPLY_LEVELS"
    const val ACTION_EQ_RESET = "com.example.localmusicplayer.ACTION_EQ_RESET"
    const val ACTION_EQ_RELOAD = "com.example.localmusicplayer.ACTION_EQ_RELOAD"
    const val EXTRA_SLEEP_PRESET = "sleep_preset"
    const val EXTRA_EQ_BOOL = "eq_bool"
    const val EXTRA_EQ_BAND = "eq_band"
    const val EXTRA_EQ_LEVEL = "eq_level"
    const val EXTRA_EQ_LEVELS = "eq_levels"
    const val EXTRA_SPEED = "speed"
    val SPEED_STEPS = listOf(1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 0.75f)

    private val _playbackMode = MutableStateFlow(PlaybackMode.REPEAT_QUEUE)
    val playbackMode: StateFlow<PlaybackMode> = _playbackMode.asStateFlow()

    private val _sleepTimer = MutableStateFlow(SleepTimerState())
    val sleepTimer: StateFlow<SleepTimerState> = _sleepTimer.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _equalizerState = MutableStateFlow(EqualizerUiState())
    val equalizerState: StateFlow<EqualizerUiState> = _equalizerState.asStateFlow()

    @Volatile
    var hasLoadedMode: Boolean = false

    @Volatile
    var baseQueue: List<AudioTrack> = emptyList()

    fun setMode(mode: PlaybackMode, fromService: Boolean = false) {
        _playbackMode.value = mode
        if (fromService) hasLoadedMode = true
    }

    fun setSleepTimer(state: SleepTimerState) {
        _sleepTimer.value = state
    }

    fun setSpeed(speed: Float) {
        _playbackSpeed.value = speed
    }

    fun setEqualizerState(state: EqualizerUiState) {
        _equalizerState.value = state
    }
}