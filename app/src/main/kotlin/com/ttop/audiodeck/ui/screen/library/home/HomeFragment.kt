/*
 * Copyright (c) 2026 AudioDeck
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

package com.ttop.audiodeck.ui.screen.library.home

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
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import androidx.preference.PreferenceManager
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.CategoryInfo
import com.ttop.audiodeck.core.model.theme.AppExperienceMode
import com.ttop.audiodeck.data.model.ContentType
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.navigation.albumDetailArgs
import com.ttop.audiodeck.extensions.navigation.artistDetailArgs
import com.ttop.audiodeck.extensions.navigation.detailArgs
import com.ttop.audiodeck.extensions.observeKeyAsState
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.playback.MusicVideoPlaybackBridge
import com.ttop.audiodeck.ui.IScrollHelper
import com.ttop.audiodeck.ui.component.base.AbsMainActivityFragment
import com.ttop.audiodeck.ui.component.compose.openDetailSong
import com.ttop.audiodeck.ui.component.compose.showDetailSongMenu
import com.ttop.audiodeck.ui.screen.library.ReloadType
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.EXPERIENCE_MODE
import com.ttop.audiodeck.util.Preferences

class HomeFragment : AbsMainActivityFragment(), IScrollHelper {

    override val registerActivityMenuProvider: Boolean = false

    private val refreshTrigger = mutableIntStateOf(0)
    private val scrollToTopTrigger = mutableIntStateOf(0)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setContent {
                AudioDeckTheme {
                    val isTablet = LocalResources.current.isTablet
                    val refreshKey = refreshTrigger.intValue
                    val preferences = remember {
                        PreferenceManager.getDefaultSharedPreferences(requireContext().applicationContext)
                    }
                    val experienceModeRaw by preferences.observeKeyAsState(
                        EXPERIENCE_MODE,
                        AppExperienceMode.Full.prefValue
                    )
                    val isLimitedExperience = remember(experienceModeRaw) {
                        AppExperienceMode.fromPrefValue(experienceModeRaw).isLimited
                    }

                    val allSongs by libraryViewModel.getSongs().observeAsState()
                    val historySongs by remember {
                        libraryViewModel.historySongsFlow()
                    }.collectAsState(initial = emptyList())
                    val topTracks by remember {
                        libraryViewModel.playCountSongsFlow()
                    }.collectAsState(initial = emptyList())
                    val favoriteSongs by remember {
                        libraryViewModel.favoriteSongsFlow()
                    }.collectAsState(initial = emptyList())
                    val recentSongs by remember(refreshKey) {
                        libraryViewModel.lastAddedSongs()
                    }.observeAsState(initial = emptyList())
                    val topAlbums by remember(refreshKey) {
                        libraryViewModel.albums(ContentType.TopAlbums)
                    }.observeAsState(initial = emptyList())
                    val recentAlbums by remember(refreshKey) {
                        libraryViewModel.albums(ContentType.RecentAlbums)
                    }.observeAsState(initial = emptyList())
                    val topArtists by remember(refreshKey) {
                        libraryViewModel.artists(ContentType.TopArtists)
                    }.observeAsState(initial = emptyList())
                    val smartCounts by remember(refreshKey) {
                        libraryViewModel.smartPlaylistCounts()
                    }.observeAsState(initial = emptyMap())

                    val currentSong by playerViewModel.currentSongFlow.collectAsState()
                    val isPlaying by playerViewModel.isPlayingFlow.collectAsState()
                    val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle(
                        initialValue = playerViewModel.queue
                    )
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

                    val exploreCategories = remember {
                        listOf(
                            CategoryInfo.Category.Songs,
                            CategoryInfo.Category.Albums,
                            CategoryInfo.Category.Artists,
                            CategoryInfo.Category.Playlists,
                            CategoryInfo.Category.Folders,
                            CategoryInfo.Category.Genres,
                            CategoryInfo.Category.Years
                        )
                    }

                    HomeScreen(
                        allSongs = allSongs,
                        historySongs = historySongs,
                        topTracks = topTracks,
                        favoriteSongs = favoriteSongs,
                        recentSongs = recentSongs,
                        topAlbums = topAlbums,
                        recentAlbums = recentAlbums,
                        topArtists = topArtists,
                        smartCounts = smartCounts,
                        currentSong = currentSong,
                        hasQueue = hasQueue,
                        isPlaying = isPlaying,
                        exploreCategories = exploreCategories,
                        rootBottomMargin = rootBottomMargin,
                        scrollToTopTrigger = scrollToTopTrigger.intValue,
                        onNavigateToCategory = { category ->
                            mainActivity.navigateToCategory(category)
                        },
                        onOpenDetailList = { contentType ->
                            findNavController().navigate(
                                R.id.nav_detail_list,
                                detailArgs(contentType)
                            )
                        },
                        onAlbumClick = { album ->
                            findNavController().navigate(
                                R.id.nav_album_detail,
                                albumDetailArgs(album.id)
                            )
                        },
                        onArtistClick = { artist ->
                            findNavController().navigate(
                                R.id.nav_artist_detail,
                                artistDetailArgs(artist)
                            )
                        },
                        onSongClick = { songs, index ->
                            openDetailSong(songs, index)
                        },
                        onSongMenuClick = { songs, index, song ->
                            showDetailSongMenu(songs, index, song)
                        },
                        onTogglePlayPause = {
                            if (MusicVideoPlaybackBridge.isActive) {
                                MusicVideoPlaybackBridge.dispatchCommand(
                                    MusicVideoPlaybackBridge.Command.TogglePlayPause
                                )
                            } else {
                                playerViewModel.togglePlayPause()
                            }
                        },
                        onOpenPlayer = {
                            if (playerViewModel.queue.isNotEmpty()) {
                                mainActivity.expandPanel()
                            }
                        },
                        onShuffleAll = {
                            val songs = allSongs.orEmpty()
                            if (songs.isNotEmpty()) {
                                playerViewModel.openAndShuffleQueue(songs)
                            }
                        },
                        onSearchClick = {
                            mainActivity.navigateToCategory(CategoryInfo.Category.Search)
                        },
                        onSettingsClick = {
                            mainActivity.navigateToCategory(CategoryInfo.Category.Settings)
                        },
                        showEqualizer = !isLimitedExperience,
                        onEqualizerClick = {
                            if (!Preferences.isLimitedExperience) {
                                findNavController().navigate(R.id.nav_equalizer)
                            }
                        },
                        onScanLibrary = {
                            libraryViewModel.scanAllPaths(requireContext())
                                .observe(viewLifecycleOwner) { scanned ->
                                    if (scanned > 0) {
                                        showToast(R.string.scan_finished)
                                    }
                                    libraryViewModel.forceReload(ReloadType.Songs)
                                    refreshTrigger.intValue++
                                }
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        libraryViewModel.forceReload(ReloadType.Songs)
        refreshTrigger.intValue++
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        libraryViewModel.forceReload(ReloadType.Songs)
        refreshTrigger.intValue++
    }

    override fun onFavoriteContentChanged() {
        super.onFavoriteContentChanged()
        refreshTrigger.intValue++
    }

    override fun scrollToTop() {
        scrollToTopTrigger.intValue++
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {}

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean = false
}
