package com.example.endlessrain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlaybackUiState(
    val isPlaying: Boolean = false,
    val timerOption: TimerOption = TimerOption.Off,
    val timerEndEpochMillis: Long? = null,
    val remainingMillis: Long? = null,
)

enum class TimerOption(val label: String, val durationMillis: Long?) {
    Off("Off", null),
    ThirtyMinutes("30m", 30L * 60L * 1000L),
    OneHour("1h", 60L * 60L * 1000L),
    TwoHours("2h", 2L * 60L * 60L * 1000L),
    EightHours("8h", 8L * 60L * 60L * 1000L),
}

object RainPlayerState {
    private val mutableState = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = mutableState.asStateFlow()

    fun update(transform: (PlaybackUiState) -> PlaybackUiState) {
        mutableState.value = transform(mutableState.value)
    }
}
