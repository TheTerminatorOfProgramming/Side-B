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

package com.ttop.apex2.ui.fragments.home

import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.core.view.isVisible
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.RequestManager
import com.ttop.apex2.R
import com.ttop.apex2.adapters.HomeAdapter
import com.ttop.apex2.adapters.album.AlbumAdapter
import com.ttop.apex2.adapters.artist.ArtistAdapter
import com.ttop.apex2.adapters.extension.isNullOrEmpty
import com.ttop.apex2.adapters.song.SongAdapter
import com.ttop.apex2.databinding.FragmentHomeBinding
import com.ttop.apex2.extensions.dp
import com.ttop.apex2.extensions.getDrawableCompat
import com.ttop.apex2.extensions.navigation.albumDetailArgs
import com.ttop.apex2.extensions.navigation.artistDetailArgs
import com.ttop.apex2.extensions.navigation.asFragmentExtras
import com.ttop.apex2.extensions.navigation.detailArgs
import com.ttop.apex2.extensions.navigation.playlistDetailArgs
import com.ttop.apex2.extensions.resources.accentColor
import com.ttop.apex2.extensions.resources.addPaddingRelative
import com.ttop.apex2.extensions.resources.destroyOnDetach
import com.ttop.apex2.extensions.resources.primaryColor
import com.ttop.apex2.extensions.resources.setupStatusBarForeground
import com.ttop.apex2.extensions.resources.surfaceColor
import com.ttop.apex2.extensions.setSupportActionBar
import com.ttop.apex2.extensions.toHtml
import com.ttop.apex2.extensions.topLevelTransition
import com.ttop.apex2.extensions.utilities.elevatedAccentColor
import com.ttop.apex2.helper.menu.onAlbumMenu
import com.ttop.apex2.helper.menu.onAlbumsMenu
import com.ttop.apex2.helper.menu.onArtistMenu
import com.ttop.apex2.helper.menu.onArtistsMenu
import com.ttop.apex2.helper.menu.onSongMenu
import com.ttop.apex2.helper.menu.onSongsMenu
import com.ttop.apex2.interfaces.IAlbumCallback
import com.ttop.apex2.interfaces.IArtistCallback
import com.ttop.apex2.interfaces.IHomeCallback
import com.ttop.apex2.interfaces.IScrollHelper
import com.ttop.apex2.interfaces.ISongCallback
import com.ttop.apex2.model.Album
import com.ttop.apex2.model.Artist
import com.ttop.apex2.model.ContentType
import com.ttop.apex2.model.Song
import com.ttop.apex2.model.Suggestion
import com.ttop.apex2.mvvm.SuggestedResult
import com.ttop.apex2.ui.fragments.ReloadType
import com.ttop.apex2.ui.fragments.base.AbsMainActivityFragment
import com.ttop.apex2.util.Preferences

/**
 * @author Christians M. A. (mardous)
 */
class HomeFragment : AbsMainActivityFragment(R.layout.fragment_home),
    View.OnClickListener,
    ISongCallback,
    IAlbumCallback,
    IArtistCallback,
    IHomeCallback,
    IScrollHelper {

    private var _binding: HomeBinding? = null
    private val binding get() = _binding!!

    private var homeAdapter: HomeAdapter? = null
    private lateinit var requestManager: RequestManager

    private val currentContent: SuggestedResult
        get() = libraryViewModel.getSuggestions().value ?: SuggestedResult.Idle

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        requestManager = Glide.with(this)
        val homeBinding = FragmentHomeBinding.bind(view)
        _binding = HomeBinding(homeBinding)
        binding.appBarLayout.setupStatusBarForeground()
        setSupportActionBar(binding.toolbar)
        topLevelTransition(view)

        setupTitle()
        colorButtons()
        setupListeners()
        checkForMargins()

        homeAdapter = HomeAdapter(arrayListOf(), this).also {
            it.registerAdapterDataObserver(adapterDataObserver)
        }
        /*binding.toolbar.setOnClickListener {
            findNavController().navigate(R.id.nav_search, null, navOptions)
        }*/

        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(activity)
            adapter = homeAdapter
            addPaddingRelative(bottom = 8.dp(resources))
            destroyOnDetach()
        }
        libraryViewModel.getSuggestions().apply {
            observe(viewLifecycleOwner) { result ->
                if (result.isLoading && homeAdapter.isNullOrEmpty) {
                    binding.progressIndicator.show()
                } else {
                    binding.progressIndicator.hide()
                }
                homeAdapter?.dataSet = result.data
            }
        }.also { liveData ->
            if (liveData.value == SuggestedResult.Idle) {
                libraryViewModel.forceReload(ReloadType.Suggestions)
            }
        }

        applyWindowInsetsFromView(view)

        binding.appBarLayout.pinWhenScrolled()

        binding.appBarLayout.setBackgroundColor(surfaceColor())
    }

    private val adapterDataObserver = object : RecyclerView.AdapterDataObserver() {
        override fun onChanged() {
            checkIsEmpty()
        }
    }

    private fun setupTitle() {
        binding.appBarLayout.toolbar.navigationIcon = if (Preferences.replaceWithVoiceSearch) {
            getDrawableCompat(R.drawable.ic_mic_24dp)
        } else {
            getDrawableCompat(R.drawable.ic_search_24dp)
        }

        binding.appBarLayout.toolbar.setNavigationOnClickListener {
            Preferences.isSearchFromNavigation = true
            findNavController().navigate(R.id.nav_search, null, navOptions)
        }
        val hexColor = String.format("#%06X", 0xFFFFFF and primaryColor())
        val appName = "Apex<font color=$hexColor>2</font>".toHtml()
        binding.appBarLayout.title = appName
    }

    private fun setupListeners() {
        binding.myTopTracks.setOnClickListener(this)
        binding.lastAdded.setOnClickListener(this)
        binding.history.setOnClickListener(this)
        binding.shuffleButton.setOnClickListener(this)
    }

    private fun checkIsEmpty() {
        binding.empty.isVisible = !currentContent.isLoading && homeAdapter.isNullOrEmpty
    }

    private fun checkForMargins() {
        checkForMargins(binding.recyclerView)
    }

    fun colorButtons() {
        binding.history.elevatedAccentColor()
        binding.lastAdded.elevatedAccentColor()
        binding.myTopTracks.elevatedAccentColor()
        binding.shuffleButton.elevatedAccentColor()

        binding.history.setTextColor(accentColor())
        binding.lastAdded.setTextColor(accentColor())
        binding.myTopTracks.setTextColor(accentColor())
        binding.shuffleButton.setTextColor(accentColor())
    }

    override fun onClick(view: View) {
        when (view) {
            binding.myTopTracks -> {
                findNavController().navigate(R.id.nav_detail_list, detailArgs(ContentType.TopTracks))
            }

            binding.lastAdded -> {
                findNavController().navigate(R.id.nav_detail_list, detailArgs(ContentType.RecentSongs))
            }

            binding.history -> {
                findNavController().navigate(R.id.nav_detail_list, detailArgs(ContentType.History))
            }

            binding.shuffleButton -> libraryViewModel.shuffleAll()
        }
    }

    override fun onResume() {
        super.onResume()
        checkForMargins()
    }

    override fun onPause() {
        super.onPause()
        binding.recyclerView.stopScroll()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        homeAdapter?.unregisterAdapterDataObserver(adapterDataObserver)
        binding.recyclerView.adapter = null
        binding.recyclerView.layoutManager = null
        homeAdapter = null
        _binding = null
    }

    override fun onMediaStoreChanged() {
        super.onMediaStoreChanged()
        libraryViewModel.forceReload(ReloadType.Suggestions)
    }

    override fun onFavoritesStoreChanged() {
        super.onFavoritesStoreChanged()
        libraryViewModel.forceReload(ReloadType.Suggestions)
    }

    @Suppress("UNCHECKED_CAST")
    override fun createSuggestionAdapter(suggestion: Suggestion): RecyclerView.Adapter<*> {
        return when (suggestion.type) {
            ContentType.TopArtists,
            ContentType.RecentArtists -> ArtistAdapter(
                mainActivity,
                requestManager,
                (suggestion.items as List<Artist>),
                R.layout.item_artist,
                this
            )

            ContentType.TopAlbums,
            ContentType.RecentAlbums -> AlbumAdapter(
                mainActivity,
                requestManager,
                (suggestion.items as List<Album>),
                R.layout.item_album_gradient,
                callback = this
            )

            ContentType.Favorites,
            ContentType.NotRecentlyPlayed -> SongAdapter(
                mainActivity,
                requestManager,
                (suggestion.items as List<Song>),
                R.layout.item_image,
                callback = this
            )

            else -> throw IllegalArgumentException("Unexpected suggestion type: ${suggestion.type}")
        }
    }

    override fun suggestionClick(suggestion: Suggestion) {
        when (suggestion.type) {
            ContentType.Favorites -> {
                libraryViewModel.favoritePlaylistAsync().observe(viewLifecycleOwner) {
                    findNavController().navigate(R.id.nav_playlist_detail, playlistDetailArgs(it.playListId))
                }
            }

            else -> {
                findNavController().navigate(R.id.nav_detail_list, detailArgs(suggestion.type))
            }
        }
    }

    override fun songMenuItemClick(
        song: Song,
        menuItem: MenuItem,
        sharedElements: Array<Pair<View, String>>?
    ): Boolean = song.onSongMenu(this, menuItem)

    override fun songsMenuItemClick(songs: List<Song>, menuItem: MenuItem) {
        songs.onSongsMenu(this, menuItem)
    }

    override fun albumClick(album: Album, sharedElements: Array<Pair<View, String>>?) {
        findNavController().navigate(
            R.id.nav_album_detail,
            albumDetailArgs(album.id),
            null,
            sharedElements.asFragmentExtras()
        )
    }

    override fun albumMenuItemClick(
        album: Album,
        menuItem: MenuItem,
        sharedElements: Array<Pair<View, String>>?
    ): Boolean = album.onAlbumMenu(this, menuItem)

    override fun albumsMenuItemClick(albums: List<Album>, menuItem: MenuItem) {
        albums.onAlbumsMenu(this, menuItem)
    }

    override fun artistClick(artist: Artist, sharedElements: Array<Pair<View, String>>?) {
        findNavController().navigate(
            R.id.nav_artist_detail,
            artistDetailArgs(artist),
            null,
            sharedElements.asFragmentExtras()
        )
    }

    override fun artistMenuItemClick(
        artist: Artist,
        menuItem: MenuItem,
        sharedElements: Array<Pair<View, String>>?
    ): Boolean = artist.onArtistMenu(this, menuItem)

    override fun artistsMenuItemClick(artists: List<Artist>, menuItem: MenuItem) {
        artists.onArtistsMenu(this, menuItem)
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_library, menu)
        menu.removeItem(R.id.action_grid_size)
        menu.removeItem(R.id.action_view_type)
        menu.removeItem(R.id.action_sort_order)
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        return false
    }

    override fun scrollToTop() {
        binding.container.scrollTo(0, 0)
        binding.appBarLayout.setExpanded(true)
    }

    override fun onQueueChanged() {
        super.onQueueChanged()
        checkForMargins()
    }
}