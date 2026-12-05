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

package com.ttop.audiodeck.ui.screen.library.genres

import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.core.graphics.BlendModeColorFilterCompat
import androidx.core.graphics.BlendModeCompat.SRC_IN
import androidx.core.view.updatePadding
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.sort.SongSortMode
import com.ttop.audiodeck.data.mapper.searchFilter
import com.ttop.audiodeck.data.model.Genre
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.databinding.FragmentDetailListBinding
import com.ttop.audiodeck.extensions.applyHorizontalWindowInsets
import com.ttop.audiodeck.extensions.isNullOrEmpty
import com.ttop.audiodeck.extensions.materialSharedAxis
import com.ttop.audiodeck.extensions.media.songCountStr
import com.ttop.audiodeck.extensions.media.songsDurationStr
import com.ttop.audiodeck.extensions.navigation.searchArgs
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.setSupportActionBar
import com.ttop.audiodeck.extensions.utilities.buildInfoString
import com.ttop.audiodeck.core.model.shuffle.OpenShuffleMode
import com.ttop.audiodeck.ui.ISongCallback
import com.ttop.audiodeck.ui.adapters.song.SongAdapter
import com.ttop.audiodeck.ui.component.base.AbsMainActivityFragment
import com.ttop.audiodeck.ui.component.base.AbsRecyclerViewFragment
import com.ttop.audiodeck.ui.component.menu.onSongMenu
import com.ttop.audiodeck.ui.component.menu.onSongsMenu
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf

class GenreDetailFragment : AbsMainActivityFragment(R.layout.fragment_detail_list), ISongCallback {

    private val arguments by navArgs<GenreDetailFragmentArgs>()
    private val detailViewModel: GenreDetailViewModel by viewModel {
        parametersOf(arguments.extraGenre)
    }
    private lateinit var genre: Genre
    private lateinit var songAdapter: SongAdapter
    private var _binding: FragmentDetailListBinding? = null
    private val binding get() = _binding!!

    private val isEmbeddedInMasterDetail: Boolean
        get() = parentFragment is AbsRecyclerViewFragment<*, *> ||
            getArguments()?.getBoolean(AbsRecyclerViewFragment.EXTRA_EMBEDDED_DETAIL, false) == true

    override val registerActivityMenuProvider: Boolean
        get() = !isEmbeddedInMasterDetail

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentDetailListBinding.bind(view)
        genre = arguments.extraGenre

        if (isEmbeddedInMasterDetail) {
            binding.appBar.fitsSystemWindows = false
            binding.toolbar.navigationIcon = null
            binding.toolbar.menu.clear()
            onCreateMenu(binding.toolbar.menu, requireActivity().menuInflater)
            onPrepareMenu(binding.toolbar.menu)
        } else {
            materialSharedAxis(view)
            setSupportActionBar(binding.toolbar)
            view.applyHorizontalWindowInsets()
        }
        setupToolbarBottomSheet(
            binding.toolbar,
            R.menu.menu_genre_detail,
            onPrepareMenu = { menu ->
                SongSortMode.GenreSongs.createMenu(menu)
                onPrepareMenu(menu)
            }
        ) { item -> onMenuItemSelected(item) }

        binding.collapsingAppBarLayout.title = genre.name
        binding.title.text = genre.name

        setupButtons()
        setupRecyclerView()
        detailViewModel.getSongs().observe(viewLifecycleOwner) {
            songs(it)
        }
        libraryViewModel.getMiniPlayerMargin().observe(viewLifecycleOwner) {
            binding.recyclerView.updatePadding(bottom = it.getWithSpace())
        }
    }

    private fun setupButtons() {
        binding.playAction.setOnClickListener {
            playerViewModel.openQueue(songAdapter.dataSet, shuffleMode = OpenShuffleMode.Off)
        }
        binding.shuffleAction.setOnClickListener {
            playerViewModel.openAndShuffleQueue(songAdapter.dataSet)
        }
    }

    private fun setupRecyclerView() {
        songAdapter = SongAdapter(
            activity = requireActivity(),
            dataSet = ArrayList(),
            recyclerView = binding.recyclerView,
            margin = 0,
            itemLayoutRes = R.layout.item_list,
            sortMode = SongSortMode.GenreSongs,
            callback = this
        )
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

    fun songs(songs: List<Song>) {
        binding.progressIndicator.hide()
        val subtitle = binding.subtitle
        subtitle.text = buildInfoString(
            songs.songCountStr(requireContext()),
            songs.songsDurationStr()
        )
        songAdapter.dataSet = songs
    }

    private fun checkIsEmpty() {
        if (songAdapter.isNullOrEmpty) {
            if (isEmbeddedInMasterDetail) {
                (parentFragment as? AbsRecyclerViewFragment<*, *>)?.clearDetailFragment()
            } else {
                findNavController().navigateUp()
            }
        }
    }

    override fun songMenuItemClick(
        song: Song,
        menuItem: MenuItem,
        sharedElements: Array<Pair<View, String>>?
    ): Boolean = song.onSongMenu(this, menuItem, false)

    override fun songsMenuItemClick(songs: List<Song>, menuItem: MenuItem) {
        songs.onSongsMenu(this, menuItem)
    }

    override fun onCreateMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.menu_genre_detail, menu)
        SongSortMode.GenreSongs.createMenu(menu)
    }

    override fun onPrepareMenu(menu: Menu) {
        binding.toolbar.overflowIcon?.colorFilter = BlendModeColorFilterCompat.createBlendModeColorFilterCompat(
            requireContext().primaryColor(),
            SRC_IN
        )

        menu.findItem(R.id.action_search)?.icon?.let { yourdrawable ->
            yourdrawable.mutate()
            yourdrawable.colorFilter = BlendModeColorFilterCompat.createBlendModeColorFilterCompat(
                requireContext().primaryColor(),
                SRC_IN
            )
        }
    }

    override fun onMenuItemSelected(item: MenuItem): Boolean {
        return if (SongSortMode.GenreSongs.sortItemSelected(item)) {
            detailViewModel.loadGenreSongs()
            true
        } else when (item.itemId) {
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

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        detailViewModel.loadGenreSongs()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
