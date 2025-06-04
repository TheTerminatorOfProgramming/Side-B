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

package com.ttop.apex2.ui.fragments.genres

import android.content.res.Configuration
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.updateLayoutParams
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.RequestManager
import com.ttop.apex2.R
import com.ttop.apex2.adapters.extension.isNullOrEmpty
import com.ttop.apex2.adapters.song.SongAdapter
import com.ttop.apex2.databinding.FragmentDetailListBinding
import com.ttop.apex2.extensions.applyScrollableContentInsets
import com.ttop.apex2.extensions.dpToMargin
import com.ttop.apex2.extensions.materialSharedAxis
import com.ttop.apex2.extensions.media.songCountStr
import com.ttop.apex2.extensions.media.songsDurationStr
import com.ttop.apex2.extensions.navigation.searchArgs
import com.ttop.apex2.extensions.resources.accentColor
import com.ttop.apex2.extensions.setSupportActionBar
import com.ttop.apex2.extensions.utilities.buildInfoString
import com.ttop.apex2.helper.menu.onSongMenu
import com.ttop.apex2.helper.menu.onSongsMenu
import com.ttop.apex2.interfaces.ISongCallback
import com.ttop.apex2.model.Genre
import com.ttop.apex2.model.Song
import com.ttop.apex2.search.searchFilter
import com.ttop.apex2.service.MusicPlayer
import com.ttop.apex2.ui.fragments.base.AbsMainActivityFragment
import com.ttop.apex2.util.GeneralTheme
import com.ttop.apex2.util.Preferences
import com.ttop.apex2.util.sort.SortOrder
import com.ttop.apex2.util.sort.prepareSortOrder
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf

class GenreDetailFragment : AbsMainActivityFragment(R.layout.fragment_detail_list), ISongCallback {

    private val arguments by navArgs<GenreDetailFragmentArgs>()
    private val detailViewModel: GenreDetailViewModel by viewModel {
        parametersOf(arguments.extraGenre)
    }
    private lateinit var genre: Genre
    private lateinit var songAdapter: SongAdapter
    private lateinit var requestManager: RequestManager
    private var _binding: FragmentDetailListBinding? = null
    private val binding get() = _binding!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentDetailListBinding.bind(view)
        requestManager = Glide.with(this)
        genre = arguments.extraGenre

        materialSharedAxis(view)
        setSupportActionBar(binding.toolbar)
        view.applyScrollableContentInsets(binding.recyclerView)
        binding.collapsingAppBarLayout.title = genre.name
        binding.title.text = genre.name

        when (Preferences.generalTheme) {
            GeneralTheme.MD3 -> {
                binding.collapsingAppBarLayout.setCollapsedTitleTextColor(requireActivity().accentColor())
                binding.collapsingAppBarLayout.setCollapsedTitleTextColor(requireActivity().accentColor())
                binding.title.setTextColor(requireActivity().accentColor())
                binding.subtitle.setTextColor(requireActivity().accentColor())
            }

            GeneralTheme.AUTO,
            GeneralTheme.BLACK -> {
                when (requireActivity().resources?.configuration?.uiMode?.and(Configuration.UI_MODE_NIGHT_MASK)) {
                    Configuration.UI_MODE_NIGHT_YES -> {
                        binding.collapsingAppBarLayout.setCollapsedTitleTextColor(ContextCompat.getColor(requireActivity(), android.R.color.white))
                        binding.collapsingAppBarLayout.setCollapsedTitleTextColor(ContextCompat.getColor(requireActivity(), android.R.color.white))
                        binding.title.setTextColor(ContextCompat.getColor(requireActivity(), android.R.color.white))
                        binding.subtitle.setTextColor(ContextCompat.getColor(requireActivity(), android.R.color.white))
                    }
                    Configuration.UI_MODE_NIGHT_NO,
                    Configuration.UI_MODE_NIGHT_UNDEFINED -> {
                        binding.collapsingAppBarLayout.setCollapsedTitleTextColor(ContextCompat.getColor(requireActivity(), android.R.color.black))
                        binding.collapsingAppBarLayout.setCollapsedTitleTextColor(ContextCompat.getColor(requireActivity(), android.R.color.black))
                        binding.title.setTextColor(ContextCompat.getColor(requireActivity(), android.R.color.black))
                        binding.subtitle.setTextColor(ContextCompat.getColor(requireActivity(), android.R.color.black))
                    }
                    else -> {
                        binding.collapsingAppBarLayout.setCollapsedTitleTextColor(ContextCompat.getColor(requireActivity(), android.R.color.white))
                        binding.collapsingAppBarLayout.setCollapsedTitleTextColor(ContextCompat.getColor(requireActivity(), android.R.color.white))
                        binding.title.setTextColor(ContextCompat.getColor(requireActivity(), android.R.color.white))
                        binding.subtitle.setTextColor(ContextCompat.getColor(requireActivity(), android.R.color.white))
                    }
                }
            }
        }

        setupButtons()
        setupRecyclerView()
        detailViewModel.getSongs().observe(viewLifecycleOwner) {
            songs(it)
        }

        checkForMargins(binding.recyclerView)
    }

    private fun setupButtons() {
        binding.playAction.setOnClickListener {
            MusicPlayer.openQueue(songAdapter.dataSet, keepShuffleMode = false)
        }
        binding.shuffleAction.setOnClickListener {
            MusicPlayer.openQueueShuffle(songAdapter.dataSet)
        }
    }

    private fun setupRecyclerView() {
        songAdapter = SongAdapter(requireActivity(), requestManager, ArrayList(), R.layout.item_list, callback = this)
        binding.recyclerView.apply {
            itemAnimator = DefaultItemAnimator()
            layoutManager = LinearLayoutManager(requireContext())
            adapter = songAdapter
        }

        songAdapter.registerAdapterDataObserver(object : RecyclerView.AdapterDataObserver() {
            override fun onChanged() {
                super.onChanged()
                checkIsEmpty()
            }
        })
    }

    override fun checkForMargins(view: View) {
        view.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            bottomMargin = if (MusicPlayer.playingQueue.isNotEmpty()) {
                dpToMargin(55)
            } else {
                dpToMargin(0)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        checkForMargins(binding.recyclerView)
    }

    fun songs(songs: List<Song>) {
        binding.progressIndicator.hide()
        binding.subtitle.text = buildInfoString(
            songs.songCountStr(requireContext()),
            songs.songsDurationStr()
        )
        songAdapter.dataSet = songs
    }

    private fun checkIsEmpty() {
        if (songAdapter.isNullOrEmpty) {
            findNavController().navigateUp()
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

    override fun onCreateMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.menu_genre_detail, menu)
    }

    override fun onPrepareMenu(menu: Menu) {
        menu.prepareSortOrder(SortOrder.genreSongSortOrder)
    }

    override fun onMenuItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                findNavController().navigateUp()
                true
            }

            R.id.action_search -> {
                findNavController().navigate(
                    R.id.nav_search,
                    searchArgs(genre.searchFilter(requireContext()))
                )
                true
            }
            else -> songAdapter.dataSet.onSongsMenu(this, item)
        }
    }

    override fun onMediaStoreChanged() {
        super.onMediaStoreChanged()
        detailViewModel.loadGenreSongs()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onQueueChanged() {
        super.onQueueChanged()
        checkForMargins(binding.recyclerView)
    }
}
