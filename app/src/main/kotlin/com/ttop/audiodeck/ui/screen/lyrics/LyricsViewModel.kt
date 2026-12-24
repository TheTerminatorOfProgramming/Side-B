package com.ttop.audiodeck.ui.screen.lyrics

import android.app.Application
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.net.Uri
import android.util.Log
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ttop.audiodeck.core.model.lyrics.LyricsViewSettings
import com.ttop.audiodeck.core.model.lyrics.LyricsViewSettings.Key
import com.ttop.audiodeck.data.repository.LyricsRepository
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.model.lyrics.LyricsSource
import com.ttop.audiodeck.data.model.lyrics.ParsedLyrics
import com.ttop.audiodeck.data.model.lyrics.RawLyrics
import com.ttop.audiodeck.data.remote.lyrics.LyricsProviderParams
import com.ttop.audiodeck.data.remote.lyrics.api.LyricsProvider
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.media.isArtistNameUnknown
import com.ttop.audiodeck.util.ALWAYS_SHOW_LYRICS
import com.ttop.audiodeck.util.GLOBAL_LYRICS_DELAY
import com.ttop.audiodeck.util.LYRICS_GESTURE_DOUBLE_TAP
import com.ttop.audiodeck.util.LYRICS_OVER_ALBUM_ART
import com.ttop.audiodeck.util.LYRICS_PINCH_TO_ZOOM
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.USE_GLOBAL_LYRICS_DELAY
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.Dispatchers.Main
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * @author Christians M. A. (mardous)
 */
class LyricsViewModel(
    application: Application,
    private val preferences: SharedPreferences,
    private val repository: LyricsRepository
) : AndroidViewModel(application), OnSharedPreferenceChangeListener {

    private val _lyricsUiState = MutableStateFlow<LyricsUiState>(LyricsUiState.Empty(-1))
    val lyricsUiState = _lyricsUiState.asStateFlow()

    private val _lyricsEditorUiState = MutableStateFlow<LyricsEditorUiState>(LyricsEditorUiState.Disposed)
    val lyricsEditorUiState = _lyricsEditorUiState.asStateFlow()

    private val _saveEvent = Channel<LyricsEditorResult>(Channel.BUFFERED)
    val saveEvent = _saveEvent.receiveAsFlow()

    private val _downloadEvent = Channel<RawLyrics.Remote>(Channel.BUFFERED)
    val downloadEvent = _downloadEvent.receiveAsFlow()

    private val _permissionRequestEvent = Channel<List<Uri>>(Channel.BUFFERED)
    val permissionRequestEvent = _permissionRequestEvent.receiveAsFlow()

    private val _playerLyricsViewSettings = MutableStateFlow(createViewSettings())
    val playerLyricsViewSettings = _playerLyricsViewSettings.asStateFlow()

    private val _lyricsGestureDoubleTap = MutableStateFlow(preferences.getBoolean(LYRICS_GESTURE_DOUBLE_TAP, false))
    val lyricsGestureDoubleTap = _lyricsGestureDoubleTap.asStateFlow()

    private val _alwaysShowLyrics = MutableStateFlow(preferences.getBoolean(ALWAYS_SHOW_LYRICS, false))
    val alwaysShowLyrics = _alwaysShowLyrics.asStateFlow()

    private val _lyricsOverAlbumArt = MutableStateFlow(preferences.getBoolean(LYRICS_OVER_ALBUM_ART, false))
    val lyricsOverAlbumArt = _lyricsOverAlbumArt.asStateFlow()

    private val _lyricsPinchToZoom = MutableStateFlow(preferences.getBoolean(LYRICS_PINCH_TO_ZOOM, false))
    val lyricsPinchToZoom = _lyricsPinchToZoom.asStateFlow()

    private var lyricsJob: Job? = null

    init {
        preferences.registerOnSharedPreferenceChangeListener(this)
    }

    override fun onCleared() {
        lyricsJob?.cancel()
        preferences.unregisterOnSharedPreferenceChangeListener(this)
    }

    fun getSearchUrl(song: Song): String {
        val query = if (song.isArtistNameUnknown()) song.title
        else "${song.artistName} ${song.title}"
        return "https://lrclib.net/search/${Uri.encode(query)}"
    }

    fun loadEditorContent(song: Song) = viewModelScope.launch(IO) {
        _lyricsEditorUiState.value = LyricsEditorUiState.Visible(isLoading = true)
        val lyrics = getEditorLyricsBySources(song, LyricsSource.entries)
        _lyricsEditorUiState.value = LyricsEditorUiState.Visible(
            isLoading = false,
            lyrics = lyrics
        )
    }

    fun disposeEditorContent() = viewModelScope.launch(IO) {
        _lyricsEditorUiState.value = LyricsEditorUiState.Disposed
    }

    fun saveLyrics(song: Song, newLyrics: Map<LyricsSource, String>) = viewModelScope.launch(IO) {
        val uiState = _lyricsEditorUiState.updateAndGet {
            if (it is LyricsEditorUiState.Visible) {
                it.copy(isLoading = true)
            } else it
        }
        if (uiState is LyricsEditorUiState.Visible) {
            val event = when (val result = repository.saveLyrics(song, uiState.lyrics, newLyrics)) {
                null -> LyricsEditorResult.NoChanges
                else -> if (result) LyricsEditorResult.Success else LyricsEditorResult.Failed
            }

            _saveEvent.send(event)

            if (event == LyricsEditorResult.Success) {
                val refreshedLyrics = getEditorLyricsBySources(song, newLyrics.keys.toList())
                _lyricsEditorUiState.update { current ->
                    if (current is LyricsEditorUiState.Visible) {
                        current.copy(isLoading = false, lyrics = current.lyrics + refreshedLyrics)
                    } else current
                }

                if (song.id == lyricsUiState.value.id) {
                    withContext(Main.immediate) {
                        updateSong(song)
                    }
                }
            } else {
                _lyricsEditorUiState.update { current ->
                    if (current is LyricsEditorUiState.Visible) {
                        current.copy(isLoading = false)
                    } else current
                }
            }
        }
    }

    fun downloadLyrics(song: Song, title: String, artist: String, providers: List<LyricsProvider>) =
        viewModelScope.launch(IO) {
            val uiState = _lyricsEditorUiState.updateAndGet {
                if (it is LyricsEditorUiState.Visible) {
                    it.copy(isLoading = true)
                } else it
            }
            if (uiState is LyricsEditorUiState.Visible) {
                val providerParams = LyricsProviderParams(
                    providers = providers,
                    ignoreProviderSetting = true
                )
                val onlineLyrics = repository.downloadLyrics(song, title, artist, providerParams)
                if (onlineLyrics != null) {
                    _downloadEvent.send(onlineLyrics)
                } else {
                    _downloadEvent.send(RawLyrics.Remote())
                }
                _lyricsEditorUiState.update { current ->
                    if (current is LyricsEditorUiState.Visible) {
                        current.copy(isLoading = false)
                    } else current
                }
            }
        }

    fun preparePermissionRequest(song: Song) = viewModelScope.launch(IO) {
        _permissionRequestEvent.send(repository.writableUris(song))
    }

    fun deleteLyrics() = viewModelScope.launch(IO) {
        repository.deleteAllLyrics()
    }

    private var currentSong: Song? = null

    /** Sets the per-song individual lyrics offset (delay). */
    fun setUserOffset(song: Song, offset: Long) = viewModelScope.launch {
        withContext(IO) {
            repository.setUserOffset(song, offset)
        }
        updateSong(song, showLoading = false)
    }

    /** Sets the global lyrics offset (delay) across all songs. */
    fun setGlobalOffset(song: Song, offset: Long) = viewModelScope.launch {
        currentSong = song
        if (Preferences.globalLyricsDelay != offset) {
            Preferences.globalLyricsDelay = offset
        } else {
            updateSong(song, showLoading = false)
        }
    }

    /** Toggles or sets whether global lyrics delay or individual track offset is used. */
    fun setUseGlobalOffset(song: Song, useGlobal: Boolean) = viewModelScope.launch {
        currentSong = song
        if (Preferences.useGlobalLyricsDelay != useGlobal) {
            Preferences.useGlobalLyricsDelay = useGlobal
        } else {
            updateSong(song, showLoading = false)
        }
    }

    /** Persists a pinched font size (in sp) for synced or unsynced lyrics on the active layout class. */
    fun setLyricsFontSize(isSynced: Boolean, sizeSp: Int) {
        val clamped = sizeSp.coerceIn(
            LyricsViewSettings.MIN_FONT_SIZE,
            LyricsViewSettings.MAX_FONT_SIZE
        )
        val key = when {
            isSynced && isTablet() -> Key.SYNCED_FONT_SIZE_FOLDABLE
            isSynced -> Key.SYNCED_FONT_SIZE
            isTablet() -> Key.UNSYNCED_FONT_SIZE_FOLDABLE
            else -> Key.UNSYNCED_FONT_SIZE
        }
        if (preferences.getInt(key, -1) != clamped) {
            preferences.edit { putInt(key, clamped) }
        }
    }

    fun updateSong(song: Song, showLoading: Boolean = true) {
        currentSong = song
        lyricsJob?.cancel()
        lyricsJob = viewModelScope.launch {
            if (song == Song.emptySong) {
                _lyricsUiState.value = LyricsUiState.Empty(song.id)
            } else {
                if (showLoading && _lyricsUiState.value.id != song.id) {
                    _lyricsUiState.value = LyricsUiState.Loading(song.id)
                }

                val lyricsState = getBestLyricsFromSources(
                    song = song,
                    sources = listOf(
                        LyricsSource.File,
                        LyricsSource.Embedded,
                        LyricsSource.Downloaded
                    )
                )
                if (isActive) {
                    _lyricsUiState.value = lyricsState
                }
            }
        }
    }

    private suspend fun getEditorLyricsBySources(
        song: Song,
        sources: List<LyricsSource>
    ) = sources.associateWith { source ->
        when (source) {
            LyricsSource.Downloaded -> repository.storedLyrics(song, false)
            LyricsSource.Embedded -> repository.embeddedLyrics(song)
            LyricsSource.File -> repository.fileLyrics(song)
        }
    }

    private suspend fun getBestLyricsFromSources(
        song: Song,
        sources: List<LyricsSource>
    ): LyricsUiState = withContext(IO) {
        var plainLyrics: String? = null
        for (source in sources) {
            val rawLyrics = when (source) {
                LyricsSource.File -> repository.fileLyrics(song)
                LyricsSource.Embedded -> repository.embeddedLyrics(song)
                LyricsSource.Downloaded -> repository.storedLyrics(song, true)
            } ?: continue
            when (val parsed = repository.parseRawLyrics(song, rawLyrics)) {
                is ParsedLyrics.Instrumental -> return@withContext LyricsUiState.Instrumental(song.id)
                is ParsedLyrics.Synced -> return@withContext LyricsUiState.Synced(song.id, parsed.lyrics)
                is ParsedLyrics.Plain -> if (plainLyrics.isNullOrEmpty()) plainLyrics = parsed.lyrics
                is ParsedLyrics.Empty -> {
                    Log.d("LyricsViewModel", "No lyrics found for song ${song.data} in source $source")
                }
            }
        }
        if (!plainLyrics.isNullOrEmpty()) {
            return@withContext LyricsUiState.Plain(song.id, plainLyrics)
        }
        return@withContext LyricsUiState.Empty(song.id)
    }


    private fun createViewSettings(): LyricsViewSettings {
        val syncedFontSize = if (isTablet()) {
            preferences.getInt(Key.SYNCED_FONT_SIZE_FOLDABLE, LyricsViewSettings.DEFAULT_TABLET_FONT_SIZE)
        } else {
            preferences.getInt(Key.SYNCED_FONT_SIZE, LyricsViewSettings.DEFAULT_PHONE_FONT_SIZE)
        }.coerceIn(LyricsViewSettings.MIN_FONT_SIZE, LyricsViewSettings.MAX_FONT_SIZE)
        val unsyncedFontSize = if (isTablet()) {
            preferences.getInt(Key.UNSYNCED_FONT_SIZE_FOLDABLE, LyricsViewSettings.DEFAULT_TABLET_FONT_SIZE)
        } else {
            preferences.getInt(Key.UNSYNCED_FONT_SIZE, LyricsViewSettings.DEFAULT_PHONE_FONT_SIZE)
        }.coerceIn(LyricsViewSettings.MIN_FONT_SIZE, LyricsViewSettings.MAX_FONT_SIZE)
        val syncedStyle = TextStyle(
            fontFamily = FontFamily.Default,
            fontSize = syncedFontSize.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = (1f + (50 / 100f)).em
        )
        val unsyncedStyle = TextStyle(
            fontFamily = FontFamily.Default,
            fontSize = unsyncedFontSize.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = (1f + (50 / 100f)).em
        )
        return LyricsViewSettings(
            syncedStyle = syncedStyle,
            unsyncedStyle = unsyncedStyle
        )
    }

    override fun onSharedPreferenceChanged(preferences: SharedPreferences, key: String?) {
        when (key) {
            Key.SYNCED_FONT_SIZE,
            Key.SYNCED_FONT_SIZE_FOLDABLE,
            Key.UNSYNCED_FONT_SIZE,
            Key.UNSYNCED_FONT_SIZE_FOLDABLE -> {
                _playerLyricsViewSettings.value = createViewSettings()
            }
            GLOBAL_LYRICS_DELAY,
            USE_GLOBAL_LYRICS_DELAY -> {
                currentSong?.let { song ->
                    updateSong(song, showLoading = false)
                }
            }
            LYRICS_GESTURE_DOUBLE_TAP -> {
                _lyricsGestureDoubleTap.value = preferences.getBoolean(LYRICS_GESTURE_DOUBLE_TAP, false)
            }
            ALWAYS_SHOW_LYRICS -> {
                _alwaysShowLyrics.value = preferences.getBoolean(ALWAYS_SHOW_LYRICS, false)
            }
            LYRICS_OVER_ALBUM_ART -> {
                _lyricsOverAlbumArt.value = preferences.getBoolean(LYRICS_OVER_ALBUM_ART, false)
            }
            LYRICS_PINCH_TO_ZOOM -> {
                _lyricsPinchToZoom.value = preferences.getBoolean(LYRICS_PINCH_TO_ZOOM, false)
            }
        }
    }
}