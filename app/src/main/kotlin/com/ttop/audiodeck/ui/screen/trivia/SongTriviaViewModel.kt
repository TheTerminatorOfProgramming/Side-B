package com.ttop.audiodeck.ui.screen.trivia

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.remote.trivia.SongTriviaFact
import com.ttop.audiodeck.data.remote.trivia.SongTriviaRepository
import com.ttop.audiodeck.extensions.media.displayArtistName
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Immutable
data class SongTriviaUiState(
    val songId: Long = -1L,
    val songTitle: String = "",
    val artistName: String = "",
    val isLoading: Boolean = false,
    val facts: List<SongTriviaFact> = emptyList(),
    val currentIndex: Int = 0
) {
    val currentFact: SongTriviaFact?
        get() = facts.getOrNull(currentIndex)
}

class SongTriviaViewModel(
    private val repository: SongTriviaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SongTriviaUiState())
    val uiState: StateFlow<SongTriviaUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    fun loadForSong(song: Song, forceRefresh: Boolean = false) {
        if (song == Song.emptySong) {
            _uiState.value = SongTriviaUiState()
            return
        }

        val current = _uiState.value
        if (!forceRefresh && current.songId == song.id && current.facts.isNotEmpty() && !current.isLoading) {
            // Re-opening trivia for the same track advances to a fresh random fact.
            nextFact()
            return
        }

        loadJob?.cancel()
        _uiState.value = SongTriviaUiState(
            songId = song.id,
            songTitle = song.title,
            artistName = song.displayArtistName(),
            isLoading = true
        )

        loadJob = viewModelScope.launch {
            val facts = repository.getTriviaForSong(song, forceRefresh = forceRefresh)
            _uiState.value = SongTriviaUiState(
                songId = song.id,
                songTitle = song.title,
                artistName = song.displayArtistName(),
                isLoading = false,
                facts = facts,
                currentIndex = 0
            )
        }
    }

    fun nextFact() {
        val current = _uiState.value
        if (current.facts.size <= 1) return
        val nextIndex = (current.currentIndex + 1) % current.facts.size
        _uiState.value = current.copy(currentIndex = nextIndex)
    }
}
