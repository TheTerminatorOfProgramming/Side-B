/*
 * Copyright (c) 2024 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ttop.audiodeck.ui.screen.library.search

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.BundleCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentTransaction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.SearchFilter
import com.ttop.audiodeck.data.local.room.PlaylistWithSongs
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.Genre
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.model.search.SearchQuery
import com.ttop.audiodeck.extensions.getCurrentScreenId
import com.ttop.audiodeck.extensions.hideSoftKeyboard
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.extensions.materialSharedAxis
import com.ttop.audiodeck.extensions.navigation.albumDetailArgs
import com.ttop.audiodeck.extensions.navigation.artistDetailArgs
import com.ttop.audiodeck.extensions.navigation.genreDetailArgs
import com.ttop.audiodeck.extensions.navigation.playlistDetailArgs
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.IScrollHelper
import com.ttop.audiodeck.ui.component.base.AbsMainActivityFragment
import com.ttop.audiodeck.ui.component.base.EXTRA_FROM_SEARCH_RESULT
import com.ttop.audiodeck.ui.component.base.MasterDetailHandoff
import com.ttop.audiodeck.ui.component.base.MasterDetailHost
import com.ttop.audiodeck.ui.component.base.clearMasterDetailHandoff
import com.ttop.audiodeck.ui.component.base.matchArtistForDetailArgs
import com.ttop.audiodeck.ui.component.base.peekMasterDetailHandoff
import com.ttop.audiodeck.ui.component.menu.MenuBottomSheetDialog
import com.ttop.audiodeck.ui.component.menu.onAlbumMenu
import com.ttop.audiodeck.ui.component.menu.onArtistMenu
import com.ttop.audiodeck.ui.component.menu.onPlaylistMenu
import com.ttop.audiodeck.ui.component.menu.onSongMenu
import com.ttop.audiodeck.ui.component.menu.onSongsMenu
import com.ttop.audiodeck.ui.screen.library.albums.AlbumDetailFragment
import com.ttop.audiodeck.ui.screen.library.albums.AlbumDetailFragmentArgs
import com.ttop.audiodeck.ui.screen.library.artists.ArtistDetailFragment
import com.ttop.audiodeck.ui.screen.library.artists.ArtistDetailFragmentArgs
import com.ttop.audiodeck.ui.screen.library.genres.GenreDetailFragment
import com.ttop.audiodeck.ui.screen.library.genres.GenreDetailFragmentArgs
import com.ttop.audiodeck.ui.screen.library.playlists.PlaylistDetailFragment
import com.ttop.audiodeck.ui.screen.library.playlists.PlaylistDetailFragmentArgs
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.flow.collectLatest
import org.koin.androidx.viewmodel.ext.android.viewModel
import java.util.Locale

/**
 * @author Christians M. A. (mardous)
 */
class SearchFragment : AbsMainActivityFragment(), IScrollHelper, MasterDetailHost {

    override val registerActivityMenuProvider: Boolean = false

    private val viewModel by viewModel<SearchViewModel>()

    private var queryState by mutableStateOf("")
    private var selectedModeState by mutableStateOf<SearchQuery.FilterMode?>(null)
    private var selectedDetailKeyState by mutableStateOf<String?>(null)
    private var useCompactSearchLayoutState by mutableStateOf(Preferences.useCompactSearchLayout)
    private var windowLayoutInfoState by mutableStateOf<WindowLayoutInfo?>(null)
    private var autoFocusKeyboardState by mutableStateOf(false)
    private var focusAndScrollTopTrigger by mutableIntStateOf(0)
    private var detailContainerVersion by mutableIntStateOf(0)
    private var pendingDetailFragment: Pair<Fragment, String>? = null
    private var activeDetailFragment: Fragment? = null

    private var hasInitializedFromArgs: Boolean = false
    private var hasLaunchedInitialVoiceSearch: Boolean = false

    private val voiceSearchLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val newQuery = matches?.firstOrNull()
            if (!newQuery.isNullOrBlank()) {
                queryState = newQuery
                viewModel.updateQuery(query = newQuery)
                viewModel.saveRecentSearch(newQuery)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            selectedDetailKeyState = savedInstanceState.getString(STATE_SELECTED_DETAIL_KEY)
            queryState = savedInstanceState.getString(STATE_QUERY).orEmpty()
            selectedModeState = BundleCompat.getSerializable(
                savedInstanceState,
                STATE_MODE,
                SearchQuery.FilterMode::class.java
            )
            hasInitializedFromArgs = true
            hasLaunchedInitialVoiceSearch = true
            val initialFilter = arguments?.let {
                BundleCompat.getParcelable(it, FILTER, SearchFilter::class.java)
            }
            if (initialFilter != null && viewModel.searchFilter.value == null) {
                viewModel.updateFilter(initialFilter)
            }
            if (queryState.isNotBlank() && viewModel.searchResult.value.isEmpty()) {
                viewModel.updateQuery(mode = selectedModeState, query = queryState)
            }
        } else if (!hasInitializedFromArgs) {
            hasInitializedFromArgs = true
            val initialMode = arguments?.let {
                BundleCompat.getSerializable(it, MODE, SearchQuery.FilterMode::class.java)
            }
            val initialQuery = arguments?.getString(QUERY).orEmpty()
            val initialFilter = arguments?.let {
                BundleCompat.getParcelable(it, FILTER, SearchFilter::class.java)
            }
            selectedModeState = initialMode
            queryState = initialQuery
            viewModel.updateQuery(mode = initialMode, query = initialQuery)
            viewModel.updateFilter(initialFilter)
            autoFocusKeyboardState = !Preferences.voiceSearchAsDefault
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                AudioDeckTheme {
                    val isTablet = LocalResources.current.isTablet
                    val searchFilter by viewModel.searchFilter.collectAsStateWithLifecycle()
                    val rawResults by viewModel.searchResult.collectAsStateWithLifecycle()
                    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
                    val filterCounts by viewModel.filterCounts.collectAsStateWithLifecycle()
                    val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle(
                        initialValue = playerViewModel.queue
                    )

                    val visibleModes = searchFilter?.getCompatibleModes()
                        ?: SearchQuery.FilterMode.entries
                    val isModeSelectionRequired = searchFilter != null
                    val isDetailPaneAllowed = searchFilter == null ||
                        visibleModes.any { it != SearchQuery.FilterMode.Songs }
                    val isMasterDetailActive =
                        isTablet && isDetailPaneAllowed && !useCompactSearchLayoutState
                    val searchHint = searchFilter?.getName()?.toString()
                        ?: stringResource(R.string.search_hint)

                    val hasQueue = queue.isNotEmpty()
                    val rootBottomMargin = if (isTablet) {
                        if (hasQueue) dimensionResource(R.dimen.mini_player_height) else 0.dp
                    } else {
                        if (hasQueue) {
                            dimensionResource(R.dimen.bottom_nav_mini_player_height)
                        } else {
                            dimensionResource(R.dimen.bottom_nav_height)
                        }
                    }

                    LaunchedEffect(
                        isMasterDetailActive,
                        selectedDetailKeyState,
                        queryState,
                        selectedModeState,
                        rawResults,
                        detailContainerVersion
                    ) {
                        if (!isMasterDetailActive) {
                            clearDetailFragment()
                            return@LaunchedEffect
                        }
                        val handoff = peekMasterDetailHandoff()
                        if (handoff != null) {
                            if (rawResults.isNotEmpty()) {
                                clearMasterDetailHandoff()
                                showDetailFromHandoff(handoff, rawResults)
                            } else if (queryState.isBlank()) {
                                clearMasterDetailHandoff()
                            }
                            return@LaunchedEffect
                        }
                        val selectedKey = selectedDetailKeyState
                        if (selectedKey != null) {
                            if (
                                !shouldKeepSelectedSearchDetail(
                                    selectedDetailKey = selectedKey,
                                    query = queryState,
                                    selectedMode = selectedModeState,
                                    rawResults = rawResults
                                )
                            ) {
                                clearDetailFragment()
                            } else {
                                showDetailForSelectedKey(selectedKey, rawResults)
                            }
                        }
                    }

                    SearchScreen(
                        query = queryState,
                        searchHint = searchHint,
                        hasActiveSearchFilter = searchFilter != null,
                        visibleModes = visibleModes,
                        selectedMode = selectedModeState,
                        isModeSelectionRequired = isModeSelectionRequired,
                        filterCounts = filterCounts,
                        rawResults = rawResults,
                        recentSearches = recentSearches,
                        isTablet = isTablet,
                        isMasterDetailActive = isMasterDetailActive,
                        selectedDetailKey = selectedDetailKeyState,
                        rootBottomMargin = rootBottomMargin,
                        windowLayoutInfo = windowLayoutInfoState,
                        autoFocusKeyboard = autoFocusKeyboardState,
                        focusAndScrollTopTrigger = focusAndScrollTopTrigger,
                        onQueryChange = { newQuery ->
                            queryState = newQuery
                            viewModel.updateQuery(query = newQuery)
                        },
                        onModeSelect = { newMode ->
                            selectedModeState = newMode
                            viewModel.updateQuery(mode = newMode)
                        },
                        onBackClick = {
                            activity?.hideSoftKeyboard()
                            findNavController().navigateUp()
                        },
                        onVoiceSearchClick = { startVoiceSearch() },
                        onSubmitQuery = { submitted ->
                            viewModel.saveRecentSearch(submitted)
                        },
                        onRecentSearchClick = { recent ->
                            queryState = recent
                            viewModel.updateQuery(query = recent)
                            viewModel.saveRecentSearch(recent)
                        },
                        onRecentSearchRemove = { recent ->
                            viewModel.removeRecentSearch(recent)
                        },
                        onClearRecentSearches = {
                            viewModel.clearRecentSearches()
                        },
                        onSongClick = { song ->
                            viewModel.saveRecentSearch(queryState)
                            viewModel.songClick(song, rawResults)
                        },
                        onSongMenuClick = { song -> showSongMenu(song) },
                        onSongsSelectionAction = { songs, onHandled ->
                            showSongsSelectionMenu(songs, onHandled)
                        },
                        onAlbumClick = { album ->
                            openAlbum(album, isMasterDetailActive)
                        },
                        onAlbumMenuClick = { album -> showAlbumMenu(album) },
                        onArtistClick = { artist ->
                            openArtist(artist, isMasterDetailActive)
                        },
                        onArtistMenuClick = { artist -> showArtistMenu(artist) },
                        onPlaylistClick = { playlist ->
                            openPlaylist(playlist, isMasterDetailActive)
                        },
                        onPlaylistMenuClick = { playlist -> showPlaylistMenu(playlist) },
                        onGenreClick = { genre ->
                            openGenre(genre, isMasterDetailActive)
                        },
                        onDetailContainerAttached = { container ->
                            container.post {
                                if (!isAdded || !container.isAttachedToWindow) return@post
                                if (container.id != R.id.search_detail_fragment_container) return@post
                                if (view?.findViewById<ViewGroup>(R.id.search_detail_fragment_container) !== container) {
                                    return@post
                                }
                                val pending = pendingDetailFragment
                                if (pending != null) {
                                    pendingDetailFragment = null
                                    val (fragment, key) = pending
                                    selectedDetailKeyState = key
                                    commitDetailFragment(container, fragment)
                                    return@post
                                }
                                val existingView = childFragmentManager.findFragmentByTag(DETAIL_FRAGMENT_TAG)?.view
                                if (existingView != null && existingView.parent !== container) {
                                    removeEmbeddedDetailFragment()
                                }
                                detailContainerVersion++
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        removeEmbeddedDetailFragment(immediate = true)
        materialSharedAxis(view)

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            viewModel.searchFilter.collect { searchFilter ->
                if (searchFilter != null) {
                    val compatibleModes = searchFilter.getCompatibleModes()
                    if (selectedModeState !in compatibleModes) {
                        val fallbackMode = compatibleModes.firstOrNull()
                        selectedModeState = fallbackMode
                        viewModel.updateQuery(mode = fallbackMode)
                    }
                }
            }
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            viewModel.queueFlow.collectLatest { (songs, startPos, songClickBehavior) ->
                playerViewModel.openSongs(
                    position = startPos,
                    songs = songs,
                    behavior = songClickBehavior,
                    sourceScreen = requireActivity().getCurrentScreenId()
                )
                if (!songClickBehavior.isAbleToPlay) {
                    showToast(R.string.added_title_to_playing_queue)
                }
            }
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            WindowInfoTracker.getOrCreate(requireActivity())
                .windowLayoutInfo(requireActivity())
                .collect { layoutInfo ->
                    windowLayoutInfoState = layoutInfo
                }
        }

        libraryViewModel.getPlaylists().observe(viewLifecycleOwner) {
            viewModel.refresh()
        }

        if (savedInstanceState == null &&
            Preferences.voiceSearchAsDefault &&
            !hasLaunchedInitialVoiceSearch
        ) {
            hasLaunchedInitialVoiceSearch = true
            startVoiceSearch()
        }
    }

    private fun showAlbumDetail(album: Album) {
        val key = searchDetailKeyFor(SearchListEntry.AlbumEntry(album)) ?: "album_${album.id}"
        val detailFragment = AlbumDetailFragment().apply {
            arguments = albumDetailArgs(album.id)
        }
        showDetailFragment(detailFragment, key)
    }

    private fun showArtistDetail(artist: Artist) {
        val key = searchDetailKeyFor(SearchListEntry.ArtistEntry(artist))
            ?: "artist_${artist.id}_${artist.name}"
        val detailFragment = ArtistDetailFragment().apply {
            arguments = artistDetailArgs(artist)
        }
        showDetailFragment(detailFragment, key)
    }

    private fun showPlaylistDetail(playlist: PlaylistWithSongs) {
        val key = searchDetailKeyFor(SearchListEntry.PlaylistEntry(playlist))
            ?: "playlist_${playlist.playlistEntity.playListId}"
        val detailFragment = PlaylistDetailFragment().apply {
            arguments = playlistDetailArgs(playlist.playlistEntity.playListId)
        }
        showDetailFragment(detailFragment, key)
    }

    private fun showGenreDetail(genre: Genre) {
        val key = searchDetailKeyFor(SearchListEntry.GenreEntry(genre))
            ?: "genre_${genre.id}_${genre.name}"
        val detailFragment = GenreDetailFragment().apply {
            arguments = genreDetailArgs(genre)
        }
        showDetailFragment(detailFragment, key)
    }

    private fun showDetailFromHandoff(handoff: MasterDetailHandoff, rawResults: List<Any>) {
        when (handoff.detailDestinationId) {
            R.id.nav_album_detail -> {
                val albumId = AlbumDetailFragmentArgs.fromBundle(handoff.arguments).albumId
                rawResults.filterIsInstance<Album>()
                    .firstOrNull { it.id == albumId }
                    ?.let(::showAlbumDetail)
            }

            R.id.nav_artist_detail -> {
                val args = ArtistDetailFragmentArgs.fromBundle(handoff.arguments)
                matchArtistForDetailArgs(
                    artists = rawResults.filterIsInstance<Artist>(),
                    artistId = args.artistId,
                    artistName = args.artistName
                )?.let(::showArtistDetail)
            }

            R.id.nav_playlist_detail -> {
                val playlistId = PlaylistDetailFragmentArgs.fromBundle(handoff.arguments).playlistId
                rawResults.filterIsInstance<PlaylistWithSongs>()
                    .firstOrNull { it.playlistEntity.playListId == playlistId }
                    ?.let(::showPlaylistDetail)
            }

            R.id.nav_genre_detail -> {
                val target = GenreDetailFragmentArgs.fromBundle(handoff.arguments).extraGenre
                val genres = rawResults.filterIsInstance<Genre>()
                val matched = genres.firstOrNull {
                    it.id == target.id && it.name.equals(target.name, ignoreCase = true)
                } ?: genres.firstOrNull { it.id == target.id }
                    ?: genres.firstOrNull { it.name.equals(target.name, ignoreCase = true) }
                matched?.let(::showGenreDetail)
            }
        }
    }

    private fun showDetailForSelectedKey(selectedKey: String, rawResults: List<Any>) {
        for (item in rawResults) {
            when (item) {
                is Album -> if (searchDetailKeyFor(SearchListEntry.AlbumEntry(item)) == selectedKey) {
                    showAlbumDetail(item)
                    return
                }

                is Artist -> if (searchDetailKeyFor(SearchListEntry.ArtistEntry(item)) == selectedKey) {
                    showArtistDetail(item)
                    return
                }

                is PlaylistWithSongs -> if (searchDetailKeyFor(SearchListEntry.PlaylistEntry(item)) == selectedKey) {
                    showPlaylistDetail(item)
                    return
                }

                is Genre -> if (searchDetailKeyFor(SearchListEntry.GenreEntry(item)) == selectedKey) {
                    showGenreDetail(item)
                    return
                }
            }
        }
    }

    private fun openAlbum(album: Album, isMasterDetailActive: Boolean) {
        viewModel.saveRecentSearch(queryState)
        if (isMasterDetailActive) {
            view?.performHapticFeedback()
            showAlbumDetail(album)
            return
        }
        findNavController().navigate(
            R.id.nav_album_detail,
            albumDetailArgs(album.id).apply { putBoolean(EXTRA_FROM_SEARCH_RESULT, true) }
        )
    }

    private fun openArtist(artist: Artist, isMasterDetailActive: Boolean) {
        viewModel.saveRecentSearch(queryState)
        if (isMasterDetailActive) {
            view?.performHapticFeedback()
            showArtistDetail(artist)
            return
        }
        findNavController().navigate(
            R.id.nav_artist_detail,
            artistDetailArgs(artist).apply { putBoolean(EXTRA_FROM_SEARCH_RESULT, true) }
        )
    }

    private fun openPlaylist(playlist: PlaylistWithSongs, isMasterDetailActive: Boolean) {
        viewModel.saveRecentSearch(queryState)
        if (isMasterDetailActive) {
            view?.performHapticFeedback()
            showPlaylistDetail(playlist)
            return
        }
        findNavController().navigate(
            R.id.nav_playlist_detail,
            playlistDetailArgs(playlist.playlistEntity.playListId).apply {
                putBoolean(EXTRA_FROM_SEARCH_RESULT, true)
            }
        )
    }

    private fun openGenre(genre: Genre, isMasterDetailActive: Boolean) {
        viewModel.saveRecentSearch(queryState)
        if (isMasterDetailActive) {
            view?.performHapticFeedback()
            showGenreDetail(genre)
            return
        }
        findNavController().navigate(
            R.id.nav_genre_detail,
            genreDetailArgs(genre).apply { putBoolean(EXTRA_FROM_SEARCH_RESULT, true) }
        )
    }

    private fun showSongMenu(song: Song) {
        if (!isAdded) return
        MenuBottomSheetDialog.showForHost(
            host = this,
            menuRes = R.menu.menu_item_song,
            onPrepareMenu = { _, menu -> menu.removeItem(R.id.action_play) },
            onMenuItemSelected = { host, menuItem -> song.onSongMenu(host, menuItem, false) }
        )
    }

    private fun showAlbumMenu(album: Album) {
        if (!isAdded) return
        MenuBottomSheetDialog.showForHost(
            host = this,
            menuRes = R.menu.menu_item_album,
            onMenuItemSelected = { host, menuItem -> album.onAlbumMenu(host, menuItem) }
        )
    }

    private fun showArtistMenu(artist: Artist) {
        if (!isAdded) return
        MenuBottomSheetDialog.showForHost(
            host = this,
            menuRes = R.menu.menu_item_artist,
            onMenuItemSelected = { host, menuItem -> artist.onArtistMenu(host, menuItem) }
        )
    }

    private fun showPlaylistMenu(playlist: PlaylistWithSongs) {
        if (!isAdded) return
        MenuBottomSheetDialog.showForHost(
            host = this,
            menuRes = R.menu.menu_item_playlist,
            onMenuItemSelected = { host, menuItem -> playlist.onPlaylistMenu(host, menuItem) }
        )
    }

    private fun showSongsSelectionMenu(songs: List<Song>, onHandled: () -> Unit) {
        if (!isAdded) return
        MenuBottomSheetDialog.showForHost(
            host = this,
            menuRes = R.menu.menu_media_selection,
            onPrepareMenu = { _, menu ->
                menu.findItem(R.id.action_multi_select_adapter_check_all)?.isVisible = false
            },
            onMenuItemSelected = { host, menuItem ->
                val handled = songs.onSongsMenu(host, menuItem)
                onHandled()
                handled
            }
        )
    }

    private fun showDetailFragment(fragment: Fragment, key: String) {
        if (!isAdded) return
        val container = view?.findViewById<ViewGroup>(R.id.search_detail_fragment_container)
        activity?.hideSoftKeyboard()
        val existing = childFragmentManager.findFragmentByTag(DETAIL_FRAGMENT_TAG)
        val isAttachedToCurrentContainer = existing != null &&
            container != null &&
            existing.view?.parent === container
        if (selectedDetailKeyState == key && isAttachedToCurrentContainer) {
            return
        }
        selectedDetailKeyState = key
        fragment.arguments = (fragment.arguments ?: Bundle()).apply {
            putBoolean(MasterDetailHost.EXTRA_EMBEDDED_DETAIL, true)
        }
        if (container == null || !container.isAttachedToWindow) {
            pendingDetailFragment = fragment to key
            return
        }
        pendingDetailFragment = null
        commitDetailFragment(container, fragment)
    }

    private fun commitDetailFragment(container: ViewGroup, fragment: Fragment) {
        if (!isAdded || childFragmentManager.isDestroyed) return
        val toRemove = linkedSetOf<Fragment>()
        activeDetailFragment?.let { toRemove += it }
        childFragmentManager.findFragmentByTag(DETAIL_FRAGMENT_TAG)?.let { toRemove += it }
        childFragmentManager.findFragmentById(container.id)?.let { toRemove += it }
        activeDetailFragment = fragment
        childFragmentManager.beginTransaction().apply {
            setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
            toRemove.forEach { existing ->
                if (existing !== fragment) {
                    remove(existing)
                }
            }
            add(container, fragment, DETAIL_FRAGMENT_TAG)
        }.commitAllowingStateLoss()
    }

    override fun clearDetailFragment() {
        selectedDetailKeyState = null
        pendingDetailFragment = null
        removeEmbeddedDetailFragment()
    }

    private fun removeEmbeddedDetailFragment(immediate: Boolean = false) {
        pendingDetailFragment = null
        if (!isAdded || childFragmentManager.isDestroyed) {
            activeDetailFragment = null
            return
        }
        val toRemove = linkedSetOf<Fragment>()
        activeDetailFragment?.let { toRemove += it }
        childFragmentManager.findFragmentByTag(DETAIL_FRAGMENT_TAG)?.let { toRemove += it }
        childFragmentManager.findFragmentById(R.id.search_detail_fragment_container)?.let { toRemove += it }
        activeDetailFragment = null
        if (toRemove.isEmpty()) return
        val transaction = childFragmentManager.beginTransaction()
        toRemove.forEach { existing ->
            transaction.remove(existing)
        }
        if (immediate) {
            transaction.commitNowAllowingStateLoss()
        } else {
            transaction.commitAllowingStateLoss()
        }
    }

    private fun startVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.search_hint))
        }
        try {
            voiceSearchLauncher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            e.printStackTrace()
            showToast(R.string.speech_not_supported)
        }
    }

    override fun scrollToTop() {
        focusAndScrollTopTrigger++
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {}

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        return when (menuItem.itemId) {
            android.R.id.home -> {
                findNavController().navigateUp()
                true
            }

            else -> false
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_QUERY, queryState)
        selectedModeState?.let { outState.putSerializable(STATE_MODE, it) }
        selectedDetailKeyState?.let { outState.putString(STATE_SELECTED_DETAIL_KEY, it) }
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        viewModel.refresh()
    }

    override fun onResume() {
        super.onResume()
        useCompactSearchLayoutState = Preferences.useCompactSearchLayout
    }

    override fun onDestroyView() {
        activity?.hideSoftKeyboard()
        removeEmbeddedDetailFragment(immediate = true)
        super.onDestroyView()
    }

    companion object {
        const val MODE = "mode"
        const val QUERY = "query"
        private const val FILTER = "filter"
        private const val DETAIL_FRAGMENT_TAG = "search_detail_pane"
        private const val STATE_SELECTED_DETAIL_KEY = "state_selected_detail_key"
        private const val STATE_QUERY = "state_query"
        private const val STATE_MODE = "state_mode"
    }
}
