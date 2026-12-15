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

package com.ttop.audiodeck.ui.screen.other

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.shuffle.OpenShuffleMode
import com.ttop.audiodeck.data.mapper.lastAddedSearchFilter
import com.ttop.audiodeck.data.mapper.searchFilter
import com.ttop.audiodeck.data.model.ContentType
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.defaultGridColumns
import com.ttop.audiodeck.extensions.materialSharedAxis
import com.ttop.audiodeck.extensions.media.playlistInfo
import com.ttop.audiodeck.extensions.navigation.albumDetailArgs
import com.ttop.audiodeck.extensions.navigation.artistDetailArgs
import com.ttop.audiodeck.extensions.navigation.searchArgs
import com.ttop.audiodeck.extensions.utilities.buildInfoString
import com.ttop.audiodeck.ui.component.base.AbsMainActivityFragment
import com.ttop.audiodeck.ui.component.compose.DetailAlbumGridScreen
import com.ttop.audiodeck.ui.component.compose.DetailArtistGridScreen
import com.ttop.audiodeck.ui.component.compose.DetailSongListScreen
import com.ttop.audiodeck.ui.component.compose.openDetailSong
import com.ttop.audiodeck.ui.component.compose.showDetailAlbumMenu
import com.ttop.audiodeck.ui.component.compose.showDetailAlbumsSelectionMenu
import com.ttop.audiodeck.ui.component.compose.showDetailArtistsSelectionMenu
import com.ttop.audiodeck.ui.component.compose.showDetailOverflowMenu
import com.ttop.audiodeck.ui.component.compose.showDetailSongMenu
import com.ttop.audiodeck.ui.component.compose.showDetailSongsSelectionMenu
import com.ttop.audiodeck.ui.component.menu.onSongsMenu
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.launch

class DetailListFragment : AbsMainActivityFragment() {

    private val args by navArgs<DetailListFragmentArgs>()
    private val contentType: ContentType
        get() = args.type

    override val registerActivityMenuProvider: Boolean = false

    private val refreshTrigger = mutableIntStateOf(0)
    private val historyClearedTrigger = mutableIntStateOf(0)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val type = contentType
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setContent {
                AudioDeckTheme {
                    DetailListRoute(
                        contentType = type,
                        refreshKey = refreshTrigger.intValue
                    )
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        materialSharedAxis(view)
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        if (!contentType.isObservableContent) {
            refreshTrigger.intValue++
        }
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {}

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean = false

    @Composable
    private fun DetailListRoute(
        contentType: ContentType,
        refreshKey: Int
    ) {
        val context = LocalContext.current
        val resources = LocalResources.current
        val snackbarHostState = remember { SnackbarHostState() }

        LaunchedEffect(historyClearedTrigger.intValue) {
            if (historyClearedTrigger.intValue > 0) {
                snackbarHostState.showSnackbar(
                    message = resources.getString(R.string.history_cleared),
                    duration = SnackbarDuration.Long
                )
            }
        }

        val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle(
            initialValue = playerViewModel.queue
        )
        val miniPlayerBottomDp = if (queue.isNotEmpty()) {
            dimensionResource(R.dimen.mini_player_height)
        } else {
            0.dp
        }
        val title = stringResource(contentType.titleRes)

        val onSearchClick: ((DetailListFragment) -> Unit)? = if (contentType.isSearchableContent) {
            { host ->
                if (contentType.isFavoriteContent) {
                    host.libraryViewModel.favoritePlaylist().observe(host.viewLifecycleOwner) { playlist ->
                        host.findNavController().navigate(
                            R.id.nav_search,
                            searchArgs(playlist.searchFilter(host.requireContext()))
                        )
                    }
                } else if (contentType.isRecentContent) {
                    host.findNavController().navigate(
                        R.id.nav_search,
                        searchArgs(lastAddedSearchFilter(host.requireContext()))
                    )
                }
            }
        } else {
            null
        }

        val openOverflowMenu: (List<Song>) -> Unit = { allSongs ->
            showDetailOverflowMenu(
                menuRes = R.menu.menu_list_detail,
                onPrepareMenu = { _, menu ->
                    menu.findItem(R.id.action_clear_history)?.isVisible = contentType.isHistoryContent
                },
                onSearchClick = onSearchClick,
                onMenuItemSelected = { host, menuItem ->
                    when (menuItem.itemId) {
                        R.id.action_clear_history -> {
                            host.libraryViewModel.clearHistory()
                            host.historyClearedTrigger.intValue++
                            true
                        }

                        else -> allSongs.onSongsMenu(host, menuItem)
                    }
                }
            )
        }

        when (contentType) {
            ContentType.TopArtists,
            ContentType.RecentArtists -> {
                val artistsState by remember(contentType, refreshKey) {
                    libraryViewModel.artists(contentType)
                }.observeAsState()

                var navigatedAway by remember { mutableStateOf(false) }
                LaunchedEffect(artistsState) {
                    if (artistsState != null && artistsState!!.isEmpty() && !navigatedAway) {
                        navigatedAway = true
                        findNavController().navigateUp()
                    }
                }

                val artists = artistsState.orEmpty()
                val allSongs = remember(artists) { artists.flatMap { it.songs } }
                val subtitle = remember(artists, resources) {
                    if (artistsState == null) {
                        ""
                    } else {
                        resources.getQuantityString(R.plurals.x_artists, artists.size, artists.size)
                    }
                }

                DetailArtistGridScreen(
                    title = title,
                    subtitle = subtitle,
                    artists = artists,
                    isLoading = artistsState == null,
                    gridColumns = defaultGridColumns(),
                    miniPlayerBottomPadding = miniPlayerBottomDp,
                    onNavigateUp = { findNavController().navigateUp() },
                    onPlayAll = {
                        playerViewModel.openQueue(allSongs, shuffleMode = OpenShuffleMode.Off)
                    },
                    onArtistClick = { artist ->
                        findNavController().navigate(
                            R.id.nav_artist_detail,
                            artistDetailArgs(artist)
                        )
                    },
                    onSelectionMenuClick = { selectedArtists, clearSelection ->
                        showDetailArtistsSelectionMenu(selectedArtists, clearSelection)
                    },
                    onOverflowClick = { openOverflowMenu(allSongs) }
                )
            }

            ContentType.TopAlbums,
            ContentType.RecentAlbums -> {
                val albumsState by remember(contentType, refreshKey) {
                    libraryViewModel.albums(contentType)
                }.observeAsState()

                var navigatedAway by remember { mutableStateOf(false) }
                LaunchedEffect(albumsState) {
                    if (albumsState != null && albumsState!!.isEmpty() && !navigatedAway) {
                        navigatedAway = true
                        findNavController().navigateUp()
                    }
                }

                val albums = albumsState.orEmpty()
                val allSongs = remember(albums) { albums.flatMap { it.songs } }
                val subtitle = remember(albums, resources) {
                    if (albumsState == null) {
                        ""
                    } else {
                        resources.getQuantityString(R.plurals.x_albums, albums.size, albums.size)
                    }
                }

                DetailAlbumGridScreen(
                    title = title,
                    subtitle = subtitle,
                    albums = albums,
                    isLoading = albumsState == null,
                    gridColumns = defaultGridColumns(),
                    miniPlayerBottomPadding = miniPlayerBottomDp,
                    onNavigateUp = { findNavController().navigateUp() },
                    onPlayAll = {
                        playerViewModel.openQueue(allSongs, shuffleMode = OpenShuffleMode.Off)
                    },
                    onAlbumClick = { album ->
                        findNavController().navigate(
                            R.id.nav_album_detail,
                            albumDetailArgs(album.id)
                        )
                    },
                    onAlbumMenuClick = { album ->
                        showDetailAlbumMenu(album)
                    },
                    onSelectionMenuClick = { selectedAlbums, clearSelection ->
                        showDetailAlbumsSelectionMenu(selectedAlbums, clearSelection)
                    },
                    onOverflowClick = { openOverflowMenu(allSongs) }
                )
            }

            else -> {
                val songsState: List<Song>? = observeDetailSongs(contentType, refreshKey)
                val currentSong by playerViewModel.currentSongFlow.collectAsState()
                val isPlaying by playerViewModel.isPlayingFlow.collectAsState()

                val navigateUpWhenEmpty = contentType == ContentType.Favorites
                var navigatedAway by remember { mutableStateOf(false) }
                LaunchedEffect(songsState, navigateUpWhenEmpty) {
                    if (navigateUpWhenEmpty && songsState != null && songsState.isEmpty() && !navigatedAway) {
                        navigatedAway = true
                        findNavController().navigateUp()
                    }
                }

                val songs = songsState.orEmpty()
                val subtitle = remember(songs, contentType, context) {
                    if (songsState == null) {
                        ""
                    } else {
                        when (contentType) {
                            ContentType.RecentSongs -> buildInfoString(
                                Preferences.getLastAddedCutoff(context).description,
                                songs.playlistInfo(context)
                            )

                            ContentType.History -> buildInfoString(
                                Preferences.getHistoryCutoff(context).description,
                                songs.playlistInfo(context)
                            )

                            else -> songs.playlistInfo(context)
                        }
                    }
                }

                DetailSongListScreen(
                    title = title,
                    subtitle = subtitle,
                    songs = songs,
                    isLoading = songsState == null,
                    showShuffleButton = true,
                    emptyMessage = if (navigateUpWhenEmpty) null else stringResource(R.string.empty_label),
                    currentSongId = currentSong.id,
                    isPlaying = isPlaying,
                    miniPlayerBottomPadding = miniPlayerBottomDp,
                    snackbarHostState = snackbarHostState,
                    onNavigateUp = { findNavController().navigateUp() },
                    onPlayAll = {
                        playerViewModel.openQueue(songs, shuffleMode = OpenShuffleMode.Off)
                    },
                    onShuffleAll = {
                        playerViewModel.openAndShuffleQueue(songs)
                    },
                    onSongClick = { index, _ ->
                        openDetailSong(songs, index)
                    },
                    onSongMenuClick = { index, song ->
                        showDetailSongMenu(songs, index, song)
                    },
                    onSelectionMenuClick = { selectedSongs, clearSelection ->
                        showDetailSongsSelectionMenu(selectedSongs, clearSelection)
                    },
                    onOverflowClick = { openOverflowMenu(songs) }
                )
            }
        }
    }

    @Composable
    private fun observeDetailSongs(
        contentType: ContentType,
        refreshKey: Int
    ): List<Song>? {
        return when (contentType) {
            ContentType.TopTracks -> {
                remember { libraryViewModel.playCountSongsFlow() }
                    .collectAsState(initial = null).value
            }

            ContentType.History -> {
                remember { libraryViewModel.historySongsFlow() }
                    .collectAsState(initial = null).value
            }

            ContentType.Favorites -> {
                remember { libraryViewModel.favoriteSongsFlow() }
                    .collectAsState(initial = null).value
            }

            ContentType.RecentSongs -> {
                remember(refreshKey) { libraryViewModel.lastAddedSongs() }
                    .observeAsState().value
            }

            ContentType.NotRecentlyPlayed -> {
                remember(refreshKey) { libraryViewModel.notRecentlyPlayedSongs() }
                    .observeAsState().value
            }

            ContentType.NeverPlayed -> {
                remember(refreshKey) { libraryViewModel.neverPlayedSongs() }
                    .observeAsState().value
            }

            ContentType.MostSkipped -> {
                remember(refreshKey) { libraryViewModel.mostSkippedSongs() }
                    .observeAsState().value
            }

            ContentType.ForgottenFavorites -> {
                remember(refreshKey) { libraryViewModel.forgottenFavoriteSongs() }
                    .observeAsState().value
            }

            ContentType.LosslessAudio -> {
                remember(refreshKey) { libraryViewModel.losslessAudioSongs() }
                    .observeAsState().value
            }

            else -> emptyList()
        }
    }
}
