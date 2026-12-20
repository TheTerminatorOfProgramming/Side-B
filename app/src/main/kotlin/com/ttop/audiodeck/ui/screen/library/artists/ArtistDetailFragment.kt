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

package com.ttop.audiodeck.ui.screen.library.artists

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.action.SongClickBehavior
import com.ttop.audiodeck.core.model.shuffle.OpenShuffleMode
import com.ttop.audiodeck.core.sort.AlbumSortMode
import com.ttop.audiodeck.core.sort.SongSortMode
import com.ttop.audiodeck.core.sort.SortMode
import com.ttop.audiodeck.data.mapper.searchFilter
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.remote.lastfm.model.LastFmArtist
import com.ttop.audiodeck.extensions.defaultGridColumns
import com.ttop.audiodeck.extensions.getCurrentScreenId
import com.ttop.audiodeck.extensions.isLandscape
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.materialSharedAxis
import com.ttop.audiodeck.extensions.media.displayName
import com.ttop.audiodeck.extensions.navigation.albumDetailArgs
import com.ttop.audiodeck.extensions.navigation.artistDetailArgs
import com.ttop.audiodeck.extensions.navigation.playInfoArgs
import com.ttop.audiodeck.extensions.navigation.searchArgs
import com.ttop.audiodeck.ui.component.base.AbsMainActivityFragment
import com.ttop.audiodeck.ui.component.base.EmbeddedDetailMenuProvider
import com.ttop.audiodeck.ui.component.base.MasterDetailHost
import com.ttop.audiodeck.ui.component.compose.openDetailSong
import com.ttop.audiodeck.ui.component.compose.resolveArtistAlbumGridColumns
import com.ttop.audiodeck.ui.component.compose.resolveArtistSingleGridColumns
import com.ttop.audiodeck.ui.component.compose.showDetailAlbumMenu
import com.ttop.audiodeck.ui.component.compose.showDetailOverflowMenu
import com.ttop.audiodeck.ui.component.compose.showDetailSongsSelectionMenu
import com.ttop.audiodeck.ui.component.menu.MenuBottomSheetDialog
import com.ttop.audiodeck.ui.component.menu.onArtistMenu
import com.ttop.audiodeck.ui.component.menu.onSongMenu
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.Preferences
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf
import java.util.Locale

/**
 * @author Christians M. A. (mardous)
 */
class ArtistDetailFragment : AbsMainActivityFragment(), EmbeddedDetailMenuProvider {

    private val arguments by navArgs<ArtistDetailFragmentArgs>()
    private val detailViewModel by viewModel<ArtistDetailViewModel> {
        parametersOf(arguments.artistId, arguments.artistName)
    }

    private var horizontalAlbumsState by mutableStateOf(Preferences.horizontalArtistAlbums)
    private var compactSongViewState by mutableStateOf(Preferences.compactArtistSongView)
    private var songSortVersion by mutableIntStateOf(0)
    private var similarArtistsState by mutableStateOf<List<Artist>>(emptyList())
    private var wikiTitleState by mutableStateOf<String?>(null)
    private var wikiContentState by mutableStateOf<String?>(null)

    private var lang: String? = null
    private var biography: String? = null
    private var navigatedAway: Boolean = false

    private val isEmbeddedInMasterDetail: Boolean
        get() = parentFragment is MasterDetailHost ||
            getArguments()?.getBoolean(MasterDetailHost.EXTRA_EMBEDDED_DETAIL, false) == true

    private val isDetailMenuHandledByHost: Boolean
        get() = isEmbeddedInMasterDetail &&
            (parentFragment as? MasterDetailHost)?.handlesEmbeddedDetailMenu == true

    override val detailMenuTitle: String
        get() = getArtist().displayName().ifBlank { getString(R.string.artist) }

    override val detailMenuRes: Int = R.menu.menu_artist_detail

    override val registerActivityMenuProvider: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                AudioDeckTheme {
                    val localResources = LocalResources.current
                    val isTablet = localResources.isTablet
                    val isLandscape = localResources.isLandscape
                    val artistState by detailViewModel.getArtistDetail().observeAsState()
                    val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle(
                        initialValue = playerViewModel.queue
                    )
                    val currentSong by playerViewModel.currentSongFlow.collectAsState()
                    val isPlaying by playerViewModel.isPlayingFlow.collectAsState()

                    val artist = artistState ?: Artist.empty
                    val currentSortVersion = songSortVersion
                    val songSortKey = remember(currentSortVersion) {
                        SongSortMode.ArtistSongs.selectedKey
                    }
                    val miniPlayerBottomDp = if (queue.isNotEmpty()) {
                        dimensionResource(R.dimen.mini_player_height)
                    } else {
                        0.dp
                    }
                    val albumGridColumns = resolveArtistAlbumGridColumns(
                        isEmbeddedInMasterDetail = isEmbeddedInMasterDetail,
                        isLandscape = isLandscape,
                        isHorizontalAlbums = horizontalAlbumsState,
                        defaultColumns = defaultGridColumns()
                    )
                    val singleGridColumns = resolveArtistSingleGridColumns(
                        isEmbeddedInMasterDetail = isEmbeddedInMasterDetail,
                        isLandscape = isLandscape,
                        isHorizontalAlbums = horizontalAlbumsState
                    )

                    ArtistDetailScreen(
                        artist = artist,
                        isLoading = artistState == null,
                        horizontalAlbums = horizontalAlbumsState,
                        compactSongView = compactSongViewState,
                        songSortKey = songSortKey,
                        similarArtists = similarArtistsState,
                        wikiTitle = wikiTitleState,
                        wikiContent = wikiContentState,
                        albumGridColumns = albumGridColumns,
                        singleGridColumns = singleGridColumns,
                        currentSongId = currentSong.id,
                        isPlaying = isPlaying,
                        isTablet = isTablet,
                        isEmbedded = isEmbeddedInMasterDetail,
                        miniPlayerBottomPadding = miniPlayerBottomDp,
                        onNavigateUp = { findNavController().navigateUp() },
                        onPlayAll = {
                            playerViewModel.openQueue(
                                artist.sortedSongs,
                                shuffleMode = OpenShuffleMode.Off
                            )
                        },
                        onShuffleAll = {
                            playerViewModel.openAndShuffleQueue(artist.sortedSongs)
                        },
                        onSearchClick = { goToSearch() },
                        onOverflowClick = if (isDetailMenuHandledByHost) {
                            null
                        } else {
                            { showArtistOverflowMenu() }
                        },
                        onAlbumSortClick = {
                            showSortOrderMenu(AlbumSortMode.ArtistAlbums)
                        },
                        onSongSortClick = {
                            showSortOrderMenu(SongSortMode.ArtistSongs)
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
                        onSongClick = { index, _ ->
                            openDetailSong(artist.sortedSongs, index)
                        },
                        onSongMenuClick = { index, song ->
                            showArtistSongMenu(artist.sortedSongs, index, song)
                        },
                        onSongsSelectionMenuClick = { selectedSongs, clearSelection ->
                            showDetailSongsSelectionMenu(selectedSongs, clearSelection)
                        },
                        onSimilarArtistClick = { similar ->
                            openSimilarArtist(similar)
                        }
                    )
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (!isEmbeddedInMasterDetail) {
            materialSharedAxis(view, prepareTransition = false)
        }

        detailViewModel.getArtistDetail().observe(viewLifecycleOwner) { artist ->
            handleArtistLoaded(artist)
        }

        detailViewModel.loadArtistDetail()
    }

    private fun getArtist(): Artist = detailViewModel.getArtist()

    private fun handleArtistLoaded(artist: Artist) {
        if (artist == Artist.empty || artist.songCount == 0) {
            if (!navigatedAway) {
                navigatedAway = true
                if (isEmbeddedInMasterDetail) {
                    (parentFragment as? MasterDetailHost)?.clearDetailFragment()
                } else {
                    findNavController().navigateUp()
                }
            }
            return
        }

        loadBiography(artist.name)
        if (artist.isAlbumArtist) {
            loadSimilarArtists(artist)
        } else {
            similarArtistsState = emptyList()
        }
    }

    private fun loadBiography(name: String, lang: String? = Locale.getDefault().language) {
        this.biography = null
        this.lang = lang
        detailViewModel.getArtistBio(name, lang, null).observe(viewLifecycleOwner) { lastFmArtist ->
            if (lastFmArtist != null) {
                artistInfo(lastFmArtist)
            }
        }
    }

    private fun artistInfo(lastFmArtist: LastFmArtist?) {
        val bioContent = lastFmArtist?.artist?.bio?.content
        if (!bioContent.isNullOrBlank()) {
            biography = bioContent
            wikiTitleState = getString(R.string.about_x_title, getArtist().name)
            wikiContentState = biography
        }

        // If the "lang" parameter is set and no biography is given, retry with default language
        if (biography == null && lang != null) {
            loadBiography(getArtist().name, null)
        }
    }

    private fun loadSimilarArtists(artist: Artist) {
        detailViewModel.getSimilarArtists(artist).observe(viewLifecycleOwner) { artists ->
            similarArtistsState = artists
        }
    }

    private fun openSimilarArtist(artist: Artist) {
        if (isEmbeddedInMasterDetail) {
            val master = parentFragment as? ArtistListFragment
            if (master != null) {
                master.openArtist(artist)
                return
            }
        }
        findNavController().navigate(R.id.nav_artist_detail, artistDetailArgs(artist))
    }

    private fun showArtistSongMenu(songs: List<Song>, index: Int, song: Song) {
        if (!isAdded) return
        MenuBottomSheetDialog.showForHost(
            host = this,
            menuRes = R.menu.menu_item_song,
            onPrepareMenu = { _, menu ->
                menu.findItem(R.id.action_play)?.isVisible = !SongClickBehavior.PlayWholeList.isAbleToPlay
            },
            onMenuItemSelected = { host, item ->
                when (item.itemId) {
                    R.id.action_play -> {
                        host.playerViewModel.openSongs(
                            position = index,
                            songs = songs,
                            behavior = SongClickBehavior.PlayOnlyThisSong,
                            sourceScreen = host.requireActivity().getCurrentScreenId()
                        )
                        true
                    }

                    R.id.action_go_to_artist -> true
                    else -> song.onSongMenu(host, item, false)
                }
            }
        )
    }

    private fun showSortOrderMenu(sortMode: SortMode) {
        if (!isAdded) return
        MenuBottomSheetDialog.showForHost(
            host = this,
            menuRes = 0,
            onPrepareMenu = { _, menu -> sortMode.createMenu(menu, hasSubMenu = false) },
            onMenuItemSelected = { host, item ->
                if (sortMode.sortItemSelected(item)) {
                    host.songSortVersion++
                    host.detailViewModel.loadArtistDetail()
                    true
                } else {
                    false
                }
            }
        )
    }

    override fun prepareDetailMenu(menu: Menu) {
        menu.findItem(R.id.action_search)?.isVisible = false
        menu.findItem(R.id.action_horizontal_albums)?.isChecked =
            Preferences.horizontalArtistAlbums
        menu.findItem(R.id.action_toggle_compact_song_view)?.isChecked =
            Preferences.compactArtistSongView
        menu.findItem(R.id.action_ignore_singles)?.isChecked =
            Preferences.ignoreSingles
    }

    override fun selectDetailMenuItem(item: MenuItem): Boolean = onMenuItemSelected(item)

    private fun showArtistOverflowMenu() {
        showDetailOverflowMenu(
            menuRes = detailMenuRes,
            onPrepareMenu = { host, menu -> host.prepareDetailMenu(menu) },
            onMenuItemSelected = { host, item -> host.selectDetailMenuItem(item) }
        )
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {}

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        return when (menuItem.itemId) {
            android.R.id.home -> {
                findNavController().navigateUp()
                true
            }

            R.id.action_play_info -> {
                goToPlayInfo()
                true
            }

            R.id.action_horizontal_albums -> {
                val isChecked = !Preferences.horizontalArtistAlbums
                Preferences.horizontalArtistAlbums = isChecked
                horizontalAlbumsState = isChecked
                true
            }

            R.id.action_ignore_singles -> {
                val isChecked = !Preferences.ignoreSingles
                Preferences.ignoreSingles = isChecked
                detailViewModel.loadArtistDetail()
                true
            }

            R.id.action_toggle_compact_song_view -> {
                val isChecked = !Preferences.compactArtistSongView
                Preferences.compactArtistSongView = isChecked
                compactSongViewState = isChecked
                true
            }

            else -> getArtist().onArtistMenu(this, menuItem)
        }
    }

    private fun goToSearch() {
        findNavController().navigate(
            R.id.nav_search,
            searchArgs(getArtist().searchFilter(requireContext()))
        )
    }

    private fun goToPlayInfo() {
        findNavController().navigate(R.id.nav_play_info, playInfoArgs(getArtist()))
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        detailViewModel.loadArtistDetail()
    }
}
