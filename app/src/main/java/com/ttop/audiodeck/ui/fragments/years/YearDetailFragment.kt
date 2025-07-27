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

package com.ttop.audiodeck.ui.fragments.years

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.graphics.BlendModeColorFilterCompat
import androidx.core.graphics.BlendModeCompat.SRC_IN
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.RequestManager
import com.google.android.material.appbar.AppBarLayout.LayoutParams
import com.google.android.material.appbar.AppBarLayout.LayoutParams.SCROLL_FLAG_NO_SCROLL
import com.ttop.audiodeck.R
import com.ttop.audiodeck.adapters.extension.isNullOrEmpty
import com.ttop.audiodeck.adapters.song.SongAdapter
import com.ttop.audiodeck.databinding.FragmentDetailListBinding
import com.ttop.audiodeck.extensions.applyScrollableContentInsets
import com.ttop.audiodeck.extensions.getBottomInsets
import com.ttop.audiodeck.extensions.isNightMode
import com.ttop.audiodeck.extensions.materialSharedAxis
import com.ttop.audiodeck.extensions.media.songCountStr
import com.ttop.audiodeck.extensions.media.songsDurationStr
import com.ttop.audiodeck.extensions.navigation.searchArgs
import com.ttop.audiodeck.extensions.resources.accentColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.setSupportActionBar
import com.ttop.audiodeck.extensions.utilities.buildInfoString
import com.ttop.audiodeck.ui.fragments.base.AbsMainActivityFragment
import com.ttop.audiodeck.helper.menu.onSongMenu
import com.ttop.audiodeck.helper.menu.onSongsMenu
import com.ttop.audiodeck.interfaces.ISongCallback
import com.ttop.audiodeck.model.ReleaseYear
import com.ttop.audiodeck.model.Song
import com.ttop.audiodeck.search.searchFilter
import com.ttop.audiodeck.service.playback.Playback
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.sort.SortOrder
import com.ttop.audiodeck.util.sort.prepareSortOrder
import com.ttop.audiodeck.util.sort.selectedSortOrder
import com.ttop.audiodeck.viewmodels.yeardetail.YearDetailViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf

class YearDetailFragment : AbsMainActivityFragment(R.layout.fragment_detail_list), ISongCallback {

    private val arguments by navArgs<YearDetailFragmentArgs>()
    private val detailViewModel: YearDetailViewModel by viewModel {
        parametersOf(arguments.extraYear)
    }

    private var _binding: FragmentDetailListBinding? = null
    private val binding get() = _binding!!

    private var windowInsets: WindowInsetsCompat? = null

    private lateinit var songAdapter: SongAdapter
    private lateinit var requestManager: RequestManager

    private val year: ReleaseYear
        get() = detailViewModel.getYear().value ?: ReleaseYear.Empty

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentDetailListBinding.bind(view)
        requestManager = Glide.with(this)

        setSupportActionBar(binding.toolbar)
        materialSharedAxis(view)
        view.applyScrollableContentInsets(binding.recyclerView) { _, insets ->
            this.windowInsets = insets
        }

        libraryViewModel.getMiniPlayerMargin().observe(viewLifecycleOwner) {
            binding.recyclerView.updatePadding(bottom = it + windowInsets.getBottomInsets())
        }

        setupButtons()
        setupRecyclerView()
        detailViewModel.getYear().observe(viewLifecycleOwner) { year ->
            binding.collapsingAppBarLayout.title = year.name
            binding.title.text = year.name
            songs(year.songs)
        }

        binding.collapsingAppBarLayout.updateLayoutParams<LayoutParams> {
            scrollFlags = SCROLL_FLAG_NO_SCROLL
        }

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

        binding.title.setTextColor(when (Preferences.generalTheme) {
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
        binding.subtitle.setTextColor(when (Preferences.generalTheme) {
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
    }

    private fun setupButtons() {
        binding.playAction.setOnClickListener {
            playerViewModel.openQueue(songAdapter.dataSet, shuffleMode = Playback.ShuffleMode.Off)
        }
        binding.shuffleAction.setOnClickListener {
            playerViewModel.openQueue(songAdapter.dataSet, shuffleMode = Playback.ShuffleMode.On)
        }
    }

    private fun setupRecyclerView() {
        songAdapter = SongAdapter(requireActivity(), ArrayList(), R.layout.item_list, callback = this)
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
        binding.subtitle.text = buildInfoString(songs.songCountStr(requireContext()), songs.songsDurationStr())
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
        menu.prepareSortOrder(SortOrder.yearSongSortOrder)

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

        val yourdrawable = menu.findItem(R.id.action_search).icon // change 0 with 1,2 ...
        yourdrawable!!.mutate()
        yourdrawable.colorFilter = BlendModeColorFilterCompat.createBlendModeColorFilterCompat(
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

    override fun onMenuItemSelected(item: MenuItem): Boolean {
        return when {
            item.selectedSortOrder(SortOrder.yearSongSortOrder) -> {
                detailViewModel.loadDetail()
                true
            }
            item.itemId == R.id.action_search -> {
                findNavController().navigate(R.id.nav_search, searchArgs(year.searchFilter(requireContext())))
                true
            }
            item.itemId == android.R.id.home -> {
                findNavController().navigateUp()
                true
            }
            else -> songAdapter.dataSet.onSongsMenu(this, item)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
