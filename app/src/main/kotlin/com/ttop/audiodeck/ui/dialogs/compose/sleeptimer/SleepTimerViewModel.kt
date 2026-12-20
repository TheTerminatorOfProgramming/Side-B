package com.ttop.audiodeck.ui.dialogs.compose.sleeptimer

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ttop.audiodeck.App
import com.ttop.audiodeck.playback.SleepTimer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val Context.sleepTimerDataStore by preferencesDataStore("sleep_timer")

class SleepTimerViewModel(
    application: Application,
    private val sleepTimer: SleepTimer
) : AndroidViewModel(application) {

    private val _uiState: Flow<SleepTimerUiState> = combine(
        sleepTimer.isRunning,
        sleepTimer.waitingFor,
        application.sleepTimerDataStore.data
    ) { isRunning, waitingFor, prefs ->
        val mode = prefs[Keys.MODE]?.let { raw ->
            SleepTimerMode.entries.firstOrNull { it.name == raw }
        } ?: SleepTimerMode.Time
        SleepTimerUiState(
            isRunning = isRunning,
            waitingFor = waitingFor,
            mode = mode,
            isFinishMusic = prefs[Keys.IS_FINISH_MUSIC] ?: false,
            isFadeOut = prefs[Keys.IS_FADE_OUT] ?: false,
            isShakeToExtend = prefs[Keys.IS_SHAKE_TO_EXTEND] ?: false,
            fadeOutDuration = prefs[Keys.FADE_OUT_DURATION] ?: 5f,
            timerValue = prefs[Keys.TIMER_VALUE] ?: 5f,
            songCountValue = prefs[Keys.SONG_COUNT_VALUE] ?: 3
        )
    }

    val uiState = _uiState.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SleepTimerUiState(
            isRunning = false,
            waitingFor = null,
            mode = SleepTimerMode.Time,
            isFinishMusic = false,
            isFadeOut = false,
            isShakeToExtend = false,
            fadeOutDuration = 5f,
            timerValue = 5f,
            songCountValue = 3
        )
    )

    private val _sleepTimerEvent = Channel<SleepTimerEvent>(Channel.BUFFERED)
    val sleepTimerEvent = _sleepTimerEvent.receiveAsFlow()

    fun setTimerState(
        value: Float = uiState.value.timerValue,
        songCount: Int = uiState.value.songCountValue,
        mode: SleepTimerMode = uiState.value.mode,
        isFinishMusic: Boolean = uiState.value.isFinishMusic,
        isFadeOut: Boolean = uiState.value.isFadeOut,
        isShakeToExtend: Boolean = uiState.value.isShakeToExtend,
        fadeOutDuration: Float = uiState.value.fadeOutDuration
    ) = viewModelScope.launch(Dispatchers.IO) {
        getApplication<App>().sleepTimerDataStore.edit {
            it[Keys.TIMER_VALUE] = value
            it[Keys.SONG_COUNT_VALUE] = songCount
            it[Keys.MODE] = mode.name
            it[Keys.IS_FINISH_MUSIC] = isFinishMusic
            it[Keys.IS_FADE_OUT] = isFadeOut
            it[Keys.IS_SHAKE_TO_EXTEND] = isShakeToExtend
            it[Keys.FADE_OUT_DURATION] = fadeOutDuration
        }
    }

    fun startTimer() = viewModelScope.launch(Dispatchers.IO) {
        val state = uiState.value
        when (state.mode) {
            SleepTimerMode.Time -> {
                sleepTimer.set(
                    millisInFuture = state.timerValue.toLong() * 60 * 1000,
                    allowPendingQuit = state.isFinishMusic,
                    fadeOut = state.isFadeOut,
                    fadeDuration = state.fadeOutDuration.toLong() * 1000,
                    shakeToExtend = state.isShakeToExtend
                )
            }
            SleepTimerMode.Songs -> {
                sleepTimer.setBySongs(
                    songCount = state.songCountValue,
                    fadeOut = state.isFadeOut,
                    fadeDuration = state.fadeOutDuration.toLong() * 1000,
                    shakeToExtend = state.isShakeToExtend
                )
            }
        }
        _sleepTimerEvent.send(SleepTimerEvent.Set)
    }

    fun extendTimer(extraMinutes: Int) = viewModelScope.launch(Dispatchers.IO) {
        if (sleepTimer.extend(extraMinutes * 60L * 1000L)) {
            _sleepTimerEvent.send(SleepTimerEvent.Extended)
        }
    }

    fun extendSongs(extraSongs: Int = 1) = viewModelScope.launch(Dispatchers.IO) {
        if (sleepTimer.extendSongs(extraSongs)) {
            _sleepTimerEvent.send(SleepTimerEvent.Extended)
        }
    }

    fun cancelTimer() = viewModelScope.launch(Dispatchers.IO) {
        if (sleepTimer.cancel()) {
            _sleepTimerEvent.send(SleepTimerEvent.Canceled)
        }
    }

    private interface Keys {
        companion object {
            val MODE = stringPreferencesKey("mode")
            val IS_FINISH_MUSIC = booleanPreferencesKey("finish_music")
            val IS_FADE_OUT = booleanPreferencesKey("fade_out")
            val IS_SHAKE_TO_EXTEND = booleanPreferencesKey("shake_to_extend")
            val FADE_OUT_DURATION = floatPreferencesKey("fade_out_duration")
            val TIMER_VALUE = floatPreferencesKey("timer_value")
            val SONG_COUNT_VALUE = intPreferencesKey("song_count_value")
        }
    }
}
