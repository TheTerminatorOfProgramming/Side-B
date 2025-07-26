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

package com.ttop.audiodeck.ui.fragments.artists

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.core.graphics.BlendModeColorFilterCompat
import androidx.core.graphics.BlendModeCompat.SRC_IN
import androidx.core.view.*
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.android.material.transition.MaterialArcMotion
import com.google.android.material.transition.MaterialContainerTransform
import com.ttop.audiodeck.R
import com.ttop.audiodeck.adapters.album.AlbumAdapter
import com.ttop.audiodeck.adapters.album.SimpleAlbumAdapter
import com.ttop.audiodeck.adapters.artist.ArtistAdapter
import com.ttop.audiodeck.adapters.song.SimpleSongAdapter
import com.ttop.audiodeck.databinding.FragmentArtistDetailBinding
import com.ttop.audiodeck.extensions.*
import com.ttop.audiodeck.extensions.glide.artistOptions
import com.ttop.audiodeck.extensions.glide.getArtistGlideModel
import com.ttop.audiodeck.extensions.media.artistInfo
import com.ttop.audiodeck.extensions.media.displayName
import com.ttop.audiodeck.extensions.navigation.*
import com.ttop.audiodeck.extensions.resources.*
import com.ttop.audiodeck.ui.fragments.base.AbsMainActivityFragment
import com.ttop.audiodeck.helper.menu.*
import com.ttop.audiodeck.http.Result
import com.ttop.audiodeck.http.lastfm.LastFmArtist
import com.ttop.audiodeck.interfaces.IAlbumCallback
import com.ttop.audiodeck.interfaces.IArtistCallback
import com.ttop.audiodeck.interfaces.ISongCallback
import com.ttop.audiodeck.model.Album
import com.ttop.audiodeck.model.Artist
import com.ttop.audiodeck.model.Song
import com.ttop.audiodeck.search.searchFilter
import com.ttop.audiodeck.service.playback.Playback
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.sort.SortOrder
import com.ttop.audiodeck.util.sort.prepareSortOrder
import com.ttop.audiodeck.util.sort.selectedSortOrder
import com.ttop.audiodeck.viewmodels.artistdetail.ArtistDetailViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf
import java.util.Locale

/**
 * @author Christians M. A. (mardous)
 */
class ArtistDetailFragment : AbsMainActivityFragment(R.layout.fragment_artist_detail),
    IAlbumCallback, IArtistCallback, ISongCallback {

    private val arguments by navArgs<ArtistDetailFragmentArgs>()
    private val detailViewModel by viewModel<ArtistDetailViewModel> {
        parametersOf(arguments.artistId, arguments.artistName)
    }

    private var insets: WindowInsetsCompat? = null
    private var _binding: ArtistDetailBinding? = null
    private val binding get() = _binding!!

    private var lang: String? = null
    private var biography: String? = null

    private lateinit var songAdapter: SimpleSongAdapter
    private lateinit var albumAdapter: AlbumAdapter

    private val isAlbumArtist: Boolean
        get() = !arguments.artistName.isNullOrEmpty()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sharedElementEnterTransition = MaterialContainerTransform().apply {
            drawingViewId = R.id.fragment_container
            scrimColor = Color.TRANSPARENT
            setAllContainerColors(surfaceColor())
            setPathMotion(MaterialArcMotion())
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = ArtistDetailBinding(FragmentArtistDetailBinding.bind(view))
        setSupportActionBar(binding.toolbar, "")

        view.applyScrollableContentInsets(binding.container) { _, insets ->
            this.insets = insets
        }
        materialSharedAxis(view, prepareTransition = false)

        binding.appBarLayout.setupStatusBarForeground()
        binding.appBarLayout.setBackgroundColor(surfaceColor())

        binding.toolbar.setNavigationIconTint(when (Preferences.generalTheme) {
            GeneralTheme.BLACK,
            GeneralTheme.AUTO -> if (requireContext().isNightMode) {
             ContextCompat.getColor(requireContext(), android.R.color.white)
            }else {
              ContextCompat.getColor(requireContext(), android.R.color.black)
            }
            GeneralTheme.MD3 -> accentColor()
            else -> accentColor()
        })

        binding.image.transitionName = if (isAlbumArtist) arguments.artistName
        else arguments.artistId.toString()

        postponeEnterTransition()
        detailViewModel.getArtistDetail().observe(viewLifecycleOwner) { result ->
            view.doOnPreDraw {
                startPostponedEnterTransition()
            }
            showArtist(result)
        }

        libraryViewModel.getMiniPlayerMargin().observe(viewLifecycleOwner) {
            binding.container.updatePadding(bottom = it + insets.getBottomInsets() + 16.dp(resources))
        }

        setupRecyclerView()
        setupSortOrder()

        binding.playAction.setOnClickListener {
            playerViewModel.openQueue(getArtist().sortedSongs, shuffleMode = Playback.ShuffleMode.Off)
        }
        binding.shuffleAction.setOnClickListener {
            playerViewModel.openQueue(getArtist().sortedSongs, shuffleMode = Playback.ShuffleMode.On)
        }
        binding.searchAction?.setOnClickListener {
            goToSearch()
        }

        binding.biography.apply {
            setOnClickListener {
                maxLines = (if (maxLines == 4) Integer.MAX_VALUE else 4)
            }
        }

        binding.playAction.setTextColor(surfaceColor())

        binding.playAction.backgroundTintList = when (Preferences.generalTheme) {
            GeneralTheme.BLACK,
            GeneralTheme.AUTO -> {
                if (requireContext().isNightMode) {
                    ColorStateList.valueOf(ContextCompat.getColor(requireContext(), android.R.color.white))
                }else {
                    ColorStateList.valueOf(ContextCompat.getColor(requireContext(), android.R.color.black))
                }
            }
            GeneralTheme.MD3 -> ColorStateList.valueOf(requireContext().accentColor())
            else -> ColorStateList.valueOf(requireContext().accentColor())
        }

        binding.playAction.iconTint = ColorStateList.valueOf(surfaceColor())

        binding.shuffleAction.backgroundTintList = when (Preferences.generalTheme) {
            GeneralTheme.BLACK,
            GeneralTheme.AUTO -> {
                if (requireContext().isNightMode) {
                    ColorStateList.valueOf(ContextCompat.getColor(requireContext(), android.R.color.white))
                }else {
                    ColorStateList.valueOf(ContextCompat.getColor(requireContext(), android.R.color.black))
                }
            }
            GeneralTheme.MD3 -> ColorStateList.valueOf(requireContext().accentColor())
            else -> ColorStateList.valueOf(requireContext().accentColor())
        }

        binding.shuffleAction.iconTint = ColorStateList.valueOf(surfaceColor())

        binding.searchAction?.iconTint = when (Preferences.generalTheme) {
            GeneralTheme.BLACK,
            GeneralTheme.AUTO -> {
                if (requireContext().isNightMode) {
                    ColorStateList.valueOf(ContextCompat.getColor(requireContext(), android.R.color.white))
                }else {
                    ColorStateList.valueOf(ContextCompat.getColor(requireContext(), android.R.color.black))
                }
            }
            GeneralTheme.MD3 -> ColorStateList.valueOf(requireContext().accentColor())
            else -> ColorStateList.valueOf(requireContext().accentColor())
        }

        detailViewModel.loadArtistDetail()
    }

    override fun onPrepareMenu(menu: Menu) {
        super.onPrepareMenu(menu)
        binding.toolbar.overflowIcon?.colorFilter = BlendModeColorFilterCompat.createBlendModeColorFilterCompat(
            when (Preferences.generalTheme) {
                GeneralTheme.BLACK,
                GeneralTheme.AUTO -> if (requireContext().isNightMode) {
                    ContextCompat.getColor(requireContext(), android.R.color.white)
                }else {
                    ContextCompat.getColor(requireContext(), android.R.color.black)
                }
                GeneralTheme.MD3 -> accentColor()
                else -> accentColor()
            },
            SRC_IN
        )
    }

    private fun getArtist() = detailViewModel.getArtist()

    private fun createSongAdapter() {
        val itemLayoutRes = if (Preferences.compactArtistSongView) {
            R.layout.item_song
        } else {
            R.layout.item_song_detailed
        }
        songAdapter = SimpleSongAdapter(
            requireActivity(),
            getArtist().sortedSongs,
            itemLayoutRes,
            SortOrder.artistSongSortOrder,
            this
        )
        binding.songRecyclerView.safeUpdateWithRetry { adapter = songAdapter }
    }

    private fun setupRecyclerView() {
        setupAlbumGrid()
        binding.albumRecyclerView.apply {
            itemAnimator = DefaultItemAnimator()
            destroyOnDetach()
        }
        binding.songRecyclerView.apply {
            layoutManager = LinearLayoutManager(this.context)
            itemAnimator = DefaultItemAnimator()
            destroyOnDetach()
        }
        createSongAdapter()
    }

    private fun setupSortOrder() {
        binding.songSortOrder.setOnClickListener {
            createSortOrderMenu(it, R.menu.menu_artist_song_sort_order, SortOrder.artistSongSortOrder)
        }
        binding.albumSortOrder.setOnClickListener {
            createSortOrderMenu(it, R.menu.menu_artist_album_sort_order, SortOrder.artistAlbumSortOrder)
        }
    }

    private fun setupAlbumGrid() {
        val horizontalAlbums = Preferences.horizontalArtistAlbums
        val padding = if (horizontalAlbums) {
            dip(R.dimen.grid_item_horizontal_margin)
        } else {
            dip(R.dimen.grid_item_album_margin)
        }
        binding.albumRecyclerView.safeUpdateWithRetry {
            updatePaddingRelative(start = padding, end = padding)
            layoutManager = createAlbumLayout(horizontalAlbums)
            adapter = createAlbumAdapter(horizontalAlbums)
        }
    }

    private fun createAlbumLayout(horizontal: Boolean): RecyclerView.LayoutManager {
        return if (horizontal) {
            LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        } else {
            GridLayoutManager(requireContext(), defaultGridColumns())
        }
    }

    private fun createAlbumAdapter(horizontal: Boolean): AlbumAdapter {
        albumAdapter = SimpleAlbumAdapter(
            requireActivity(),
            getArtist().sortedAlbums,
            if (horizontal) R.layout.item_image else R.layout.item_album,
            callback = this
        )
        return albumAdapter
    }

    private fun createSortOrderMenu(view: View, sortMenuRes: Int, sortOrder: SortOrder) {
        PopupMenu(requireContext(), view).apply {
            inflate(sortMenuRes)
            menu.prepareSortOrder(sortOrder)
            setOnMenuItemClickListener { item ->
                if (item.selectedSortOrder(sortOrder)) {
                    detailViewModel.loadArtistDetail()
                    true
                } else false
            }
            show()
        }
    }

    private fun showArtist(artist: Artist) {
        if (artist.songCount == 0) {
            findNavController().navigateUp()
            return
        }

        loadArtistImage(artist)
        if (requireContext().isAllowedToDownloadMetadata()) {
            loadBiography(artist.name)
        }
        binding.artistTitle.text = artist.displayName()
        binding.artistText.text = artist.artistInfo(requireContext())

        binding.artistTitle.setTextColor(when (Preferences.generalTheme) {
            GeneralTheme.BLACK,
            GeneralTheme.AUTO -> {
                if (requireContext().isNightMode) {
                  ContextCompat.getColor(requireContext(), android.R.color.white)
                }else {
                   ContextCompat.getColor(requireContext(), android.R.color.black)
                }
            }
            GeneralTheme.MD3 -> requireContext().accentColor()
            else -> requireContext().accentColor()
        })
        binding.artistText.setTextColor(when (Preferences.generalTheme) {
            GeneralTheme.BLACK,
            GeneralTheme.AUTO -> {
                if (requireContext().isNightMode) {
                    ContextCompat.getColor(requireContext(), android.R.color.white)
                }else {
                    ContextCompat.getColor(requireContext(), android.R.color.black)
                }
            }
            GeneralTheme.MD3 -> requireContext().accentColor()
            else -> requireContext().accentColor()
        })

        val songText = plurals(R.plurals.songs, artist.songCount)
        val albumText = plurals(R.plurals.albums, artist.albumCount)
        binding.songTitle.text = songText
        binding.albumTitle.text = albumText

        binding.songTitle.setTextColor(when (Preferences.generalTheme) {
            GeneralTheme.BLACK,
            GeneralTheme.AUTO -> {
                if (requireContext().isNightMode) {
                    ContextCompat.getColor(requireContext(), android.R.color.white)
                }else {
                    ContextCompat.getColor(requireContext(), android.R.color.black)
                }
            }
            GeneralTheme.MD3 -> requireContext().accentColor()
            else -> requireContext().accentColor()
        })

        binding.albumTitle.setTextColor(when (Preferences.generalTheme) {
            GeneralTheme.BLACK,
            GeneralTheme.AUTO -> {
                if (requireContext().isNightMode) {
                    ContextCompat.getColor(requireContext(), android.R.color.white)
                }else {
                    ContextCompat.getColor(requireContext(), android.R.color.black)
                }
            }
            GeneralTheme.MD3 -> requireContext().accentColor()
            else -> requireContext().accentColor()
        })

        binding.songSortOrder.iconTint = (when (Preferences.generalTheme) {
            GeneralTheme.BLACK,
            GeneralTheme.AUTO -> {
                if (requireContext().isNightMode) {
                    ColorStateList.valueOf(ContextCompat.getColor(requireContext(), android.R.color.white))
                }else {
                    ColorStateList.valueOf(ContextCompat.getColor(requireContext(), android.R.color.black))
                }
            }
            GeneralTheme.MD3 -> ColorStateList.valueOf(requireContext().accentColor())
            else -> ColorStateList.valueOf(requireContext().accentColor())
        })

        binding.albumSortOrder.iconTint = (when (Preferences.generalTheme) {
            GeneralTheme.BLACK,
            GeneralTheme.AUTO -> {
                if (requireContext().isNightMode) {
                    ColorStateList.valueOf(ContextCompat.getColor(requireContext(), android.R.color.white))
                }else {
                    ColorStateList.valueOf(ContextCompat.getColor(requireContext(), android.R.color.black))
                }
            }
            GeneralTheme.MD3 -> ColorStateList.valueOf(requireContext().accentColor())
            else -> ColorStateList.valueOf(requireContext().accentColor())
        })

        songAdapter.dataSet = artist.sortedSongs

        val albums = artist.sortedAlbums
        albumAdapter.dataSet = artist.sortedAlbums
        binding.albumTitle.isVisible = albums.isNotEmpty()
        binding.albumSortOrder.isVisible = albums.isNotEmpty()
        binding.albumRecyclerView.isVisible = albums.isNotEmpty()

        if (artist.isAlbumArtist) {
            loadSimilarArtists(artist)
        }
    }

    private fun loadBiography(name: String, lang: String? = Locale.getDefault().language) {
        this.biography = null
        this.lang = lang
        detailViewModel.getArtistBio(name, lang, null).observe(viewLifecycleOwner) { result ->
            if (result is Result.Success) {
                artistInfo(result.data)
            }
        }
    }


    private fun artistInfo(lastFmArtist: LastFmArtist?) {
        if (lastFmArtist?.artist?.bio != null) {
            val bioContent = lastFmArtist.artist.bio.content
            if (bioContent != null && bioContent.trim().isNotEmpty()) {
                biography = bioContent
                val biographyView = binding.biography
                biographyView.show()
                biographyView.setMarkdownText(bioContent)
                val biographyTitleView = binding.biographyTitle
                biographyTitleView.text = getString(R.string.about_x_title, getArtist().name)
                biographyTitleView.setTextColor(when (Preferences.generalTheme) {
                    GeneralTheme.BLACK,
                    GeneralTheme.AUTO -> {
                        if (requireContext().isNightMode) {
                            ContextCompat.getColor(requireContext(), android.R.color.white)
                        }else {
                            ContextCompat.getColor(requireContext(), android.R.color.black)
                        }
                    }
                    GeneralTheme.MD3 -> requireContext().accentColor()
                    else -> requireContext().accentColor()
                })
                biographyTitleView.show()
                binding.biography.setTextColor(when (Preferences.generalTheme) {
                    GeneralTheme.BLACK,
                    GeneralTheme.AUTO -> {
                        if (requireContext().isNightMode) {
                            ContextCompat.getColor(requireContext(), android.R.color.white)
                        }else {
                            ContextCompat.getColor(requireContext(), android.R.color.black)
                        }
                    }
                    GeneralTheme.MD3 -> requireContext().accentColor()
                    else -> requireContext().accentColor()
                })
            }
        }

        // If the "lang" parameter is set and no biography is given, retry with default language
        if (biography == null && lang != null) {
            loadBiography(getArtist().name, null)
        }
    }

    private fun loadArtistImage(artist: Artist) {
        Glide.with(this)
            .asBitmap()
            .load(artist.getArtistGlideModel())
            .artistOptions(artist)
            .into(binding.image)
    }

    private fun loadSimilarArtists(artist: Artist) {
        detailViewModel.getSimilarArtists(artist).observe(viewLifecycleOwner) { artists ->
            similarArtists(artists)
        }
    }

    private fun similarArtists(artists: List<Artist>) {
        if (artists.isNotEmpty()) {
            binding.similarArtistTitle.isVisible = true
            binding.similarArtistTitle.setTextColor(when (Preferences.generalTheme) {
                GeneralTheme.BLACK,
                GeneralTheme.AUTO -> {
                    if (requireContext().isNightMode) {
                        ContextCompat.getColor(requireContext(), android.R.color.white)
                    }else {
                        ContextCompat.getColor(requireContext(), android.R.color.black)
                    }
                }
                GeneralTheme.MD3 -> requireContext().accentColor()
                else -> requireContext().accentColor()
            })
            binding.similarArtistRecyclerView.apply {
                isVisible = true
                layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
                adapter = ArtistAdapter(requireActivity(), artists, R.layout.item_artist, this@ArtistDetailFragment)
                destroyOnDetach()
            }
        }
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
    ): Boolean {
        return false
    }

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
    ): Boolean = false

    override fun artistsMenuItemClick(artists: List<Artist>, menuItem: MenuItem) {
        artists.onArtistsMenu(this, menuItem)
    }

    override fun songMenuItemClick(
        song: Song,
        menuItem: MenuItem,
        sharedElements: Array<Pair<View, String>>?
    ): Boolean {
        if (menuItem.itemId == R.id.action_go_to_artist) {
            return true
        }
        return song.onSongMenu(this, menuItem)
    }

    override fun songsMenuItemClick(songs: List<Song>, menuItem: MenuItem) {
        songs.onSongsMenu(this, menuItem)
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_artist_detail, menu)
        if (!isLandscape()) {
            menu.removeItem(R.id.action_search)
        }
        menu.findItem(R.id.action_horizontal_albums)?.isChecked = Preferences.horizontalArtistAlbums
        menu.findItem(R.id.action_ignore_singles)?.isChecked = Preferences.ignoreSingles
        menu.findItem(R.id.action_toggle_compact_song_view)?.isChecked = Preferences.compactArtistSongView
    }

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

            R.id.action_horizontal_albums -> {
                val isChecked = !menuItem.isChecked
                Preferences.horizontalArtistAlbums = isChecked
                menuItem.isChecked = isChecked
                setupAlbumGrid()
                true
            }

            R.id.action_ignore_singles -> {
                val isChecked = !menuItem.isChecked
                Preferences.ignoreSingles = isChecked
                menuItem.isChecked = isChecked
                detailViewModel.loadArtistDetail()
                true
            }

            R.id.action_toggle_compact_song_view -> {
                val isChecked = !menuItem.isChecked
                Preferences.compactArtistSongView = isChecked
                menuItem.isChecked = isChecked
                createSongAdapter()
                true
            }

            else -> getArtist().onArtistMenu(this, menuItem)
        }
    }

    private fun goToSearch() {
        findNavController().navigate(R.id.nav_search, searchArgs(getArtist().searchFilter(requireContext())))
    }

    private fun goToPlayInfo() {
        findNavController().navigate(R.id.nav_play_info, playInfoArgs(getArtist()))
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        detailViewModel.loadArtistDetail()
    }

    override fun onDestroyView() {
        _binding?.albumRecyclerView?.layoutManager = null
        _binding?.albumRecyclerView?.adapter = null
        _binding?.songRecyclerView?.layoutManager = null
        _binding?.songRecyclerView?.adapter = null
        _binding?.similarArtistRecyclerView?.layoutManager = null
        _binding?.similarArtistRecyclerView?.adapter = null
        super.onDestroyView()
        _binding = null
    }
}