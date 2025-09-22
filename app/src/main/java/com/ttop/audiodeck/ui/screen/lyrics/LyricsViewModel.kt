package com.ttop.audiodeck.ui.screen.lyrics

import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.net.Uri
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.liveData
import androidx.lifecycle.viewModelScope
import com.ttop.audiodeck.data.local.repository.LyricsRepository
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.service.queue.QueueManager
import com.ttop.audiodeck.service.queue.QueueObserver
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.ttop.audiodeck.core.model.task.Result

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

    private val _playerLyricsViewSettings = MutableStateFlow(createViewSettings())
    val playerLyricsViewSettings = _playerLyricsViewSettings.asStateFlow()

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

    private fun updateSong(song: Song) {
        lyricsJob?.cancel()
        lyricsJob = viewModelScope.launch {
            if (song == Song.emptySong) {
                _lyricsResult.value = LyricsResult.Empty
            } else {
                _lyricsResult.value = LyricsResult(id = song.id, loading = true)
                val result = withContext(Dispatchers.IO + silentHandler) {
                    lyricsRepository.allLyrics(song, allowDownload = true, fromEditor = false)
                }
                if (isActive) {
                    _lyricsResult.value = result
                }
            }
        }
    }

    private fun createViewSettings(): LyricsViewSettings {
        val enableSyllableLyrics = preferences.getBoolean(Key.ENABLE_SYLLABLE_LYRICS, false)
        val progressiveColoring = preferences.getBoolean(Key.PROGRESSIVE_COLORING, false)
        val lineSpacing = preferences.getInt(Key.LINE_SPACING, 40)
        val syncedFontSize =  preferences.getInt(Key.SYNCED_FONT_SIZE, 24)
        val unsyncedFontSize =     preferences.getInt(Key.UNSYNCED_FONT_SIZE, 16)
        val syncedStyle = TextStyle(
            fontFamily = FontFamily.Default,
            fontSize = syncedFontSize.sp,
            fontWeight =FontWeight.Normal,
            lineHeight = (1f + (lineSpacing / 100f)).em
        )
        val unsyncedStyle = TextStyle(
            fontFamily = FontFamily.Default,
            fontSize = unsyncedFontSize.sp,
            fontWeight =FontWeight.Normal,
            lineHeight = (1f + (lineSpacing / 100f)).em
        )
        return LyricsViewSettings(
            enableSyllableLyrics = enableSyllableLyrics,
            progressiveColoring = progressiveColoring,
            syncedStyle = syncedStyle,
            unsyncedStyle = unsyncedStyle
        )
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        when (key) {
           Key.ENABLE_SYLLABLE_LYRICS,
            Key.LINE_SPACING,
            Key.PROGRESSIVE_COLORING -> {
                _playerLyricsViewSettings.value = createViewSettings()
            }

            Key.SYNCED_FONT_SIZE,
            Key.UNSYNCED_FONT_SIZE -> {
                _playerLyricsViewSettings.value = createViewSettings()
            }
        }
    }
}