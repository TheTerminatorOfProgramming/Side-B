package com.ttop.audiodeck.ui.screen.library.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ttop.audiodeck.core.model.action.SongClickBehavior
import com.ttop.audiodeck.data.SearchFilter
import com.ttop.audiodeck.data.repository.Repository
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.model.search.SearchQuery
import com.ttop.audiodeck.extensions.media.indexOfSong
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class SearchViewModel(private val repository: Repository) : ViewModel() {

    private val searchQuery = MutableStateFlow(SearchQuery())

    private val _searchFilter = MutableStateFlow<SearchFilter?>(null)
    val searchFilter = _searchFilter.asStateFlow()

    private val _searchResult = MutableStateFlow<List<Any>>(emptyList())
    val searchResult = _searchResult.asStateFlow()

    private val _queueFlow = MutableSharedFlow<Triple<List<Song>, Int, SongClickBehavior>>()
    val queueFlow = _queueFlow.asSharedFlow()

    init {
        @OptIn(FlowPreview::class)
        combine(searchQuery, searchFilter) { query, filter -> query to filter }
            .debounce(300.milliseconds)
            .distinctUntilChanged()
            .onEach { (query, filter) ->
                val result = repository.search(query, filter)
                _searchResult.value = result
            }
            .flowOn(Dispatchers.IO)
            .launchIn(viewModelScope)
    }

    fun updateFilter(filter: SearchFilter?) {
        _searchFilter.value = filter
    }

    fun updateQuery(
        mode: SearchQuery.FilterMode? = searchQuery.value.filterMode,
        query: String? = searchQuery.value.searched
    ) {
        searchQuery.value = searchQuery.value.copy(filterMode = mode, searched = query)
    }

    fun songClick(song: Song, results: List<Any>) = viewModelScope.launch(Dispatchers.IO) {
        val songs = if (Preferences.playAllSongsWhenSearching) {
            repository.allSongs()
        } else {
            results.filterIsInstance<Song>()
        }
        val startPos = if (songs.size == 1) {
            if (songs.singleOrNull { it.id == song.id } != null) 0 else -1
        } else {
            songs.indexOfSong(song.id).coerceAtLeast(0)
        }
        if (startPos != -1) {
            _queueFlow.emit(Triple(songs, startPos, SongClickBehavior.PlayWholeList))
        }
    }

    fun refresh() {
        searchQuery.value = searchQuery.value.copy(timestamp = System.currentTimeMillis())
    }
}