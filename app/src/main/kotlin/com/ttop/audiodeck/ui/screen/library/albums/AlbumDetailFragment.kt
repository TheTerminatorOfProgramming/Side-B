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

package com.ttop.audiodeck.ui.screen.library.albums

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
import com.ttop.audiodeck.core.model.shuffle.OpenShuffleMode
import com.ttop.audiodeck.core.sort.AlbumSortMode
import com.ttop.audiodeck.core.sort.SongSortMode
import com.ttop.audiodeck.core.sort.SortMode
import com.ttop.audiodeck.data.mapper.searchFilter
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.remote.lastfm.model.LastFmAlbum
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.materialSharedAxis
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.media.isArtistNameUnknown
import com.ttop.audiodeck.extensions.navigation.albumDetailArgs
import com.ttop.audiodeck.extensions.navigation.artistDetailArgs
import com.ttop.audiodeck.extensions.navigation.navigateToArtist
import com.ttop.audiodeck.extensions.navigation.playInfoArgs
import com.ttop.audiodeck.extensions.navigation.searchArgs
import com.ttop.audiodeck.ui.component.base.AbsMainActivityFragment
import com.ttop.audiodeck.ui.component.base.EmbeddedDetailMenuProvider
import com.ttop.audiodeck.ui.component.base.MasterDetailHost
import com.ttop.audiodeck.ui.component.compose.openDetailSong
import com.ttop.audiodeck.ui.component.compose.showDetailAlbumMenu
import com.ttop.audiodeck.ui.component.compose.showDetailOverflowMenu
import com.ttop.audiodeck.ui.component.compose.showDetailSongMenu
import com.ttop.audiodeck.ui.component.compose.showDetailSongsSelectionMenu
import com.ttop.audiodeck.ui.component.menu.MenuBottomSheetDialog
import com.ttop.audiodeck.ui.component.menu.onAlbumMenu
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.Preferences
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf
import java.util.Locale

/**
 * @author Christians M. A. (mardous)
 */
class AlbumDetailFragment : AbsMainActivityFragment(), EmbeddedDetailMenuProvider {

    private val arguments by navArgs<AlbumDetailFragmentArgs>()
    private val detailViewModel by viewModel<AlbumDetailViewModel> {
        parametersOf(arguments.albumId)
    }

    private var compactSongViewState by mutableStateOf(Preferences.compactAlbumSongView)
    private var showAlbumDurationState by mutableStateOf(Preferences.showAlbumDuration)
    private var songSortVersion by mutableIntStateOf(0)
    private var similarAlbumsState by mutableStateOf<List<Album>>(emptyList())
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
        get() = getAlbum().name.ifBlank { getString(R.string.album) }

    override val detailMenuRes: Int = R.menu.menu_album_detail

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
                    val isTablet = LocalResources.current.isTablet
                    val albumState by detailViewModel.getAlbumDetail().observeAsState()
                    val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle(
                        initialValue = playerViewModel.queue
                    )
                    val currentSong by playerViewModel.currentSongFlow.collectAsState()
                    val isPlaying by playerViewModel.isPlayingFlow.collectAsState()

                    val album = albumState ?: Album.empty
                    val currentSortVersion = songSortVersion
                    val songSortKey = remember(currentSortVersion) {
                        SongSortMode.AlbumSongs.selectedKey
                    }
                    val miniPlayerBottomDp = if (queue.isNotEmpty()) {
                        dimensionResource(R.dimen.mini_player_height)
                    } else {
                        0.dp
                    }
                    val moreAlbumsTitle = remember(album) {
                        if (album.isArtistNameUnknown()) {
                            getString(R.string.label_more_from_artist)
                        } else {
                            getString(R.string.label_more_from_x, album.displayArtistName())
                        }
                    }

                    AlbumDetailScreen(
                        album = album,
                        isLoading = albumState == null,
                        similarAlbums = similarAlbumsState,
                        moreAlbumsTitle = moreAlbumsTitle,
                        wikiTitle = wikiTitleState,
                        wikiContent = wikiContentState,
                        compactSongView = compactSongViewState,
                        showAlbumDuration = showAlbumDurationState,
                        songSortKey = songSortKey,
                        currentSongId = currentSong.id,
                        isPlaying = isPlaying,
                        isTablet = isTablet,
                        isEmbedded = isEmbeddedInMasterDetail,
                        miniPlayerBottomPadding = miniPlayerBottomDp,
                        onNavigateUp = { findNavController().navigateUp() },
                        onSubtitleClick = { goToArtist() },
                        onPlayAll = {
                            playerViewModel.openQueue(album.songs, shuffleMode = OpenShuffleMode.Off)
                        },
                        onShuffleAll = {
                            playerViewModel.openAndShuffleQueue(album.songs)
                        },
                        onSearchClick = { goToSearch() },
                        onOverflowClick = if (isDetailMenuHandledByHost) {
                            null
                        } else {
                            { showAlbumOverflowMenu() }
                        },
                        onSongSortClick = {
                            showSortOrderMenu(SongSortMode.AlbumSongs) { host ->
                                host.songSortVersion++
                                host.detailViewModel.loadAlbumDetail()
                            }
                        },
                        onMoreAlbumsSortClick = {
                            showSortOrderMenu(AlbumSortMode.SimilarAlbums) { host ->
                                host.loadSimilarContent(host.getAlbum())
                            }
                        },
                        onSongClick = { index, _ ->
                            openDetailSong(album.songs, index)
                        },
                        onSongMenuClick = { index, song ->
                            showDetailSongMenu(album.songs, index, song)
                        },
                        onSongsSelectionMenuClick = { selectedSongs, clearSelection ->
                            showDetailSongsSelectionMenu(selectedSongs, clearSelection)
                        },
                        onSimilarAlbumClick = { similar ->
                            openSimilarAlbum(similar)
                        },
                        onSimilarAlbumMenuClick = { similar ->
                            showDetailAlbumMenu(similar)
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

        detailViewModel.getAlbumDetail().observe(viewLifecycleOwner) { album ->
            handleAlbumLoaded(album)
        }

        detailViewModel.loadAlbumDetail()
    }

    private fun getAlbum(): Album = detailViewModel.getAlbum()

    private fun handleAlbumLoaded(album: Album) {
        if (album == Album.empty || album.songs.isEmpty()) {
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

        loadSimilarContent(album)
        loadWiki(album)
    }

    private fun loadSimilarContent(album: Album) {
        detailViewModel.getSimilarAlbums(album).observe(viewLifecycleOwner) { albums ->
            similarAlbumsState = albums
        }
    }

    private fun loadWiki(album: Album, lang: String? = Locale.getDefault().language) {
        this.biography = null
        this.lang = lang
        detailViewModel.getAlbumWiki(album, lang).observe(viewLifecycleOwner) { lastFmAlbum ->
            if (lastFmAlbum != null) {
                aboutAlbum(lastFmAlbum)
            }
        }
    }

    private fun aboutAlbum(lastFmAlbum: LastFmAlbum) {
        val albumValue = lastFmAlbum.album
        if (albumValue != null && !albumValue.wiki?.content.isNullOrEmpty()) {
            biography = albumValue.wiki.content
            wikiTitleState = getString(R.string.about_x_title, getAlbum().name)
            wikiContentState = biography
        }

        // If the "lang" parameter is set and no biography is given, retry with default language
        if (biography == null && lang != null) {
            loadWiki(getAlbum(), null)
        }
    }

    private fun openSimilarAlbum(album: Album) {
        if (isEmbeddedInMasterDetail) {
            val master = parentFragment as? AlbumListFragment
            if (master != null) {
                master.openAlbum(album)
                return
            }
        }
        findNavController().navigate(R.id.nav_album_detail, albumDetailArgs(album.id))
    }

    private fun showSortOrderMenu(sortMode: SortMode, onChanged: (AlbumDetailFragment) -> Unit) {
        if (!isAdded) return
        MenuBottomSheetDialog.showForHost(
            host = this,
            menuRes = 0,
            onPrepareMenu = { _, menu -> sortMode.createMenu(menu, hasSubMenu = false) },
            onMenuItemSelected = { host, item ->
                if (sortMode.sortItemSelected(item)) {
                    onChanged(host)
                    true
                } else {
                    false
                }
            }
        )
    }

    override fun prepareDetailMenu(menu: Menu) {
        menu.findItem(R.id.action_search)?.isVisible = false
        menu.findItem(R.id.action_toggle_compact_song_view)?.isChecked =
            Preferences.compactAlbumSongView
        menu.findItem(R.id.action_show_album_duration)?.isChecked =
            Preferences.showAlbumDuration
    }

    override fun selectDetailMenuItem(item: MenuItem): Boolean = onMenuItemSelected(item)

    private fun showAlbumOverflowMenu() {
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

            R.id.action_search -> {
                goToSearch()
                true
            }

            R.id.action_play_info -> {
                goToPlayInfo()
                true
            }

            R.id.action_toggle_compact_song_view -> {
                val isChecked = !Preferences.compactAlbumSongView
                Preferences.compactAlbumSongView = isChecked
                compactSongViewState = isChecked
                true
            }

            R.id.action_show_album_duration -> {
                val isChecked = !Preferences.showAlbumDuration
                Preferences.showAlbumDuration = isChecked
                showAlbumDurationState = isChecked
                true
            }

            else -> getAlbum().onAlbumMenu(this, menuItem)
        }
    }

    private fun goToArtist() {
        val album = getAlbum()
        val albumArtistExists = !album.albumArtistName.isNullOrEmpty()
        if (Preferences.splitMultiArtists) {
            navigateToArtist(requireContext(), album) { args ->
                findNavController().navigate(R.id.nav_artist_detail, args)
            }
        } else if (albumArtistExists) {
            findNavController().navigate(
                R.id.nav_artist_detail,
                artistDetailArgs(-1, album.albumArtistName)
            )
        } else {
            findNavController().navigate(
                R.id.nav_artist_detail,
                artistDetailArgs(album.artistId, null)
            )
        }
    }

    private fun goToSearch() {
        findNavController().navigate(
            R.id.nav_search,
            searchArgs(getAlbum().searchFilter(requireContext()))
        )
    }

    private fun goToPlayInfo() {
        findNavController().navigate(R.id.nav_play_info, playInfoArgs(getAlbum()))
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        detailViewModel.loadAlbumDetail()
    }
}
