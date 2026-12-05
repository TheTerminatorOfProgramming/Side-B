package com.ttop.audiodeck.ui.screen.library.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ttop.audiodeck.core.model.action.SongClickBehavior
import com.ttop.audiodeck.data.SearchFilter
import com.ttop.audiodeck.data.local.room.PlaylistWithSongs
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.Genre
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.model.search.SearchQuery
import com.ttop.audiodeck.data.repository.Repository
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

    private val _filterCounts = MutableStateFlow<Map<SearchQuery.FilterMode, Int>>(emptyMap())
    val filterCounts = _filterCounts.asStateFlow()

    private val _recentSearches = MutableStateFlow(Preferences.recentSearches)
    val recentSearches = _recentSearches.asStateFlow()

    private val _queueFlow = MutableSharedFlow<Triple<List<Song>, Int, SongClickBehavior>>()
    val queueFlow = _queueFlow.asSharedFlow()

    private var cachedGlobalKey: Pair<String, Long>? = null
    private var cachedGlobalResults: List<Any> = emptyList()

    private var cachedFilteredKey: Triple<String, SearchFilter, Long>? = null
    private var cachedFilteredResults: Map<SearchQuery.FilterMode, List<Any>> = emptyMap()

    init {
        @OptIn(FlowPreview::class)
        combine(searchQuery, searchFilter) { query, filter -> query to filter }
            .debounce(250.milliseconds)
            .distinctUntilChanged()
            .onEach { (query, filter) ->
                val searched = query.searched?.trim().orEmpty()
                if (searched.isEmpty()) {
                    _searchResult.value = emptyList()
                    _filterCounts.value = emptyMap()
                    return@onEach
                }

                if (filter != null) {
                    val key = Triple(searched, filter, query.timestamp)
                    val perMode = if (cachedFilteredKey == key) {
                        cachedFilteredResults
                    } else {
                        val computed = buildMap {
                            for (mode in filter.getCompatibleModes()) {
                                put(mode, filter.getResults(mode, searched))
                            }
                        }
                        cachedFilteredKey = key
                        cachedFilteredResults = computed
                        computed
                    }
                    _filterCounts.value = perMode.mapValues { it.value.size }
                    val activeMode = query.filterMode
                    _searchResult.value = if (activeMode != null) {
                        perMode[activeMode].orEmpty()
                    } else {
                        emptyList()
                    }
                } else {
                    val key = searched to query.timestamp
                    val allResults = if (cachedGlobalKey == key) {
                        cachedGlobalResults
                    } else {
                        val computed = repository.search(
                            query.copy(filterMode = null, searched = searched),
                            null
                        )
                        cachedGlobalKey = key
                        cachedGlobalResults = computed
                        computed
                    }

                    _filterCounts.value = mapOf(
                        SearchQuery.FilterMode.Songs to allResults.count { it is Song },
                        SearchQuery.FilterMode.Albums to allResults.count { it is Album },
                        SearchQuery.FilterMode.Artists to allResults.count { it is Artist },
                        SearchQuery.FilterMode.Genres to allResults.count { it is Genre },
                        SearchQuery.FilterMode.Playlists to allResults.count { it is PlaylistWithSongs }
                    )

                    _searchResult.value = when (query.filterMode) {
                        SearchQuery.FilterMode.Songs -> allResults.filterIsInstance<Song>()
                        SearchQuery.FilterMode.Albums -> allResults.filterIsInstance<Album>()
                        SearchQuery.FilterMode.Artists -> allResults.filterIsInstance<Artist>()
                        SearchQuery.FilterMode.Genres -> allResults.filterIsInstance<Genre>()
                        SearchQuery.FilterMode.Playlists -> allResults.filterIsInstance<PlaylistWithSongs>()
                        null -> allResults
                    }
                }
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

    fun saveRecentSearch(query: String?) {
        val trimmed = query?.trim().orEmpty()
        if (trimmed.length < 2) return
        Preferences.addRecentSearch(trimmed)
        _recentSearches.value = Preferences.recentSearches
    }

    fun removeRecentSearch(query: String) {
        Preferences.removeRecentSearch(query)
        _recentSearches.value = Preferences.recentSearches
    }

    fun clearRecentSearches() {
        Preferences.clearRecentSearches()
        _recentSearches.value = emptyList()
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
        cachedGlobalKey = null
        cachedFilteredKey = null
        searchQuery.value = searchQuery.value.copy(timestamp = System.currentTimeMillis())
    }
}
