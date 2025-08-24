package com.ttop.audiodeck.ui.screen.lyrics

import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.liveData
import androidx.lifecycle.viewModelScope
import com.ttop.audiodeck.core.model.task.Result
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.local.repository.LyricsRepository
import com.ttop.audiodeck.service.queue.QueueManager
import com.ttop.audiodeck.service.queue.QueueObserver
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * @author Christians M. A. (mardous)
 */
class LyricsViewModel(
    private val preferences: SharedPreferences,
    private val queueManager: QueueManager,
    private val lyricsRepository: LyricsRepository
) : ViewModel(), QueueObserver, OnSharedPreferenceChangeListener {

    private var lyricsJob: Job? = null
    private val _lyricsResult = MutableStateFlow(LyricsResult.Empty)
    val lyricsResult = _lyricsResult.asStateFlow()

    private val _playerLyricsViewSettings = MutableStateFlow(createViewSettings(LyricsViewSettings.Mode.Player))
    val playerLyricsViewSettings = _playerLyricsViewSettings.asStateFlow()

    private val _fullLyricsViewSettings = MutableStateFlow(createViewSettings(LyricsViewSettings.Mode.Full))
    val fullLyricsViewSettings = _fullLyricsViewSettings.asStateFlow()

    private val silentHandler = CoroutineExceptionHandler { _, _ -> }

    init {
        queueManager.addObserver(this)
        preferences.registerOnSharedPreferenceChangeListener(this)
        if (lyricsResult.value == LyricsResult.Empty) {
            updateSong(queueManager.currentSong)
        }
    }

    override fun onCleared() {
        lyricsJob?.cancel()
        queueManager.removeObserver(this)
        preferences.unregisterOnSharedPreferenceChangeListener(this)
        super.onCleared()
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        if (key == LyricsViewSettings.Key.CENTER_CURRENT_LINE ||
            key == LyricsViewSettings.Key.SYNCED_FONT_SIZE_PLAYER ||
            key == LyricsViewSettings.Key.UNSYNCED_FONT_SIZE_PLAYER) {
            _playerLyricsViewSettings.value = createViewSettings(LyricsViewSettings.Mode.Player)
        }
        if (key == LyricsViewSettings.Key.CENTER_CURRENT_LINE ||
            key == LyricsViewSettings.Key.SYNCED_FONT_SIZE_FULL ||
            key == LyricsViewSettings.Key.UNSYNCED_FONT_SIZE_FULL) {
            _fullLyricsViewSettings.value = createViewSettings(LyricsViewSettings.Mode.Full)
        }
    }

    override fun songChanged(currentSong: Song, nextSong: Song) {
        updateSong(currentSong)
    }

    fun getOnlineLyrics(song: Song, title: String, artist: String) = liveData(Dispatchers.IO) {
        emit(Result.Loading)
        emit(lyricsRepository.onlineLyrics(song, title, artist))
    }

    fun getAllLyrics(
        song: Song,
        allowDownload: Boolean = false,
        fromEditor: Boolean = false
    ) = liveData(Dispatchers.IO + silentHandler) {
        emit(LyricsResult(id = song.id, loading = true))
        emit(lyricsRepository.allLyrics(song, allowDownload, fromEditor))
    }

    fun getLyrics(song: Song) = liveData(Dispatchers.IO) {
        emit(lyricsRepository.embeddedLyrics(song, requirePlainText = true))
    }

    fun shareSyncedLyrics(song: Song) = liveData(Dispatchers.IO) {
        emit(lyricsRepository.shareSyncedLyrics(song))
    }

    fun getWritableUris(song: Song) = liveData(Dispatchers.IO) {
        val uris = lyricsRepository.writableUris(song)
        delay(500)
        emit(uris)
    }

    fun saveLyrics(song: Song, plainLyrics: EditableLyrics?, syncedLyrics: EditableLyrics?) =
        liveData(Dispatchers.IO) {
            val saveResult = lyricsRepository.saveLyrics(song, plainLyrics, syncedLyrics)
            if (saveResult.hasChanged && song.id == lyricsResult.value.id) {
                updateSong(song)
            }
            emit(saveResult)
        }

    fun importLyrics(song: Song, uri: Uri) = liveData(Dispatchers.IO) {
        emit(lyricsRepository.importLyrics(song, uri))
    }

    fun deleteLyrics() = viewModelScope.launch(Dispatchers.IO) {
        lyricsRepository.deleteAllLyrics()
    }

    private fun createViewSettings(mode: LyricsViewSettings.Mode): LyricsViewSettings {
        return LyricsViewSettings(
            mode = mode,
            isCenterCurrentLine = mode.isCenterCurrentLine(preferences),
            syncedFontSize = mode.getSyncedFontSize(preferences),
            unsyncedFontSize = mode.getUnsyncedFontSize(preferences)
        )
    }

    private fun updateSong(song: Song) {
        lyricsJob?.cancel()
        lyricsJob = viewModelScope.launch {
            if (song == Song.emptySong) {
                _lyricsResult.value = LyricsResult.Empty
            } else {
                _lyricsResult.value = LyricsResult(id = song.id, loading = true)
                val result = withContext(Dispatchers.IO) {
                    lyricsRepository.allLyrics(song, allowDownload = true, fromEditor = false)
                }
                if (isActive) {
                    _lyricsResult.value = result
                }
            }
        }
    }
}