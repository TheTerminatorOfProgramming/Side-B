/*
 * Copyright (c) 2025 Christians Martínez Alvarado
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

package com.ttop.audiodeck.ui.fragments.folders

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
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.appbar.AppBarLayout.LayoutParams
import com.google.android.material.appbar.AppBarLayout.LayoutParams.SCROLL_FLAG_NO_SCROLL
import com.ttop.audiodeck.R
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
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.setSupportActionBar
import com.ttop.audiodeck.extensions.utilities.buildInfoString
import com.ttop.audiodeck.ui.fragments.base.AbsMainActivityFragment
import com.ttop.audiodeck.helper.menu.onSongMenu
import com.ttop.audiodeck.helper.menu.onSongsMenu
import com.ttop.audiodeck.interfaces.ISongCallback
import com.ttop.audiodeck.model.Folder
import com.ttop.audiodeck.model.Song
import com.ttop.audiodeck.search.searchFilter
import com.ttop.audiodeck.service.playback.Playback
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.sort.SortOrder
import com.ttop.audiodeck.util.sort.prepareSortOrder
import com.ttop.audiodeck.util.sort.selectedSortOrder
import com.ttop.audiodeck.viewmodels.folderdetail.FolderDetailViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf

class FolderDetailFragment : AbsMainActivityFragment(R.layout.fragment_detail_list), ISongCallback {

    private val arguments by navArgs<FolderDetailFragmentArgs>()
    private val detailViewModel: FolderDetailViewModel by viewModel {
        parametersOf(arguments.extraFolderPath)
    }

    private var windowInsets: WindowInsetsCompat? = null

    private var _binding: FragmentDetailListBinding? = null
    private val binding get() = _binding!!

    private lateinit var songAdapter: SongAdapter

    private val folder: Folder
        get() = detailViewModel.getFolder().value ?: Folder.empty

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentDetailListBinding.bind(view)
        materialSharedAxis(view)
        setSupportActionBar(binding.toolbar)
        view.applyScrollableContentInsets(binding.recyclerView) { _, insets ->
            this.windowInsets = insets
        }

        libraryViewModel.getMiniPlayerMargin().observe(viewLifecycleOwner) {
            binding.recyclerView.updatePadding(bottom = it + windowInsets.getBottomInsets())
        }

        setupButtons()
        setupRecyclerView()
        detailViewModel.getFolder().observe(viewLifecycleOwner) {
            binding.collapsingAppBarLayout.title = it.fileName
            binding.title.text = it.fileName
            songs(it.songs)
        }

        binding.collapsingAppBarLayout.updateLayoutParams<LayoutParams> {
            scrollFlags = SCROLL_FLAG_NO_SCROLL
        }

        binding.toolbar.setNavigationIconTint(requireContext().primaryColor())

        binding.title.setTextColor(requireContext().primaryColor())
        binding.subtitle.setTextColor(requireContext().primaryColor())

        binding.playAction.setTextColor(surfaceColor())

        binding.playAction.backgroundTintList = ColorStateList.valueOf(requireContext().primaryColor())

        binding.playAction.iconTint = ColorStateList.valueOf(surfaceColor())

        binding.shuffleAction.backgroundTintList = ColorStateList.valueOf(requireContext().primaryColor())

        binding.shuffleAction.iconTint = ColorStateList.valueOf(surfaceColor())

        binding.recyclerView.updatePadding(right = 0)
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
        songAdapter = SongAdapter(
            requireActivity(),
            ArrayList(),
            R.layout.item_list,
            SortOrder.folderSongSortOrder,
            callback = this
        )
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = songAdapter
        }
    }

    fun songs(songs: List<Song>) {
        if (songs.isEmpty()) {
            findNavController().popBackStack()
            return
        }
        binding.progressIndicator.hide()
        binding.subtitle.text =
            buildInfoString(songs.songCountStr(requireContext()), songs.songsDurationStr())
        songAdapter.dataSet = songs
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
        inflater.inflate(R.menu.menu_folder_detail, menu)
        menu.removeItem(R.id.action_toggle_index)
    }

    override fun onPrepareMenu(menu: Menu) {
        menu.prepareSortOrder(SortOrder.folderSongSortOrder)

        binding.toolbar.overflowIcon?.colorFilter = BlendModeColorFilterCompat.createBlendModeColorFilterCompat(
            requireContext().primaryColor(),
            SRC_IN
        )

        val yourdrawable = menu.findItem(R.id.action_search).icon // change 0 with 1,2 ...
        yourdrawable!!.mutate()
        yourdrawable.colorFilter = BlendModeColorFilterCompat.createBlendModeColorFilterCompat(
            requireContext().primaryColor(),
            SRC_IN
        )
    }

    override fun onMenuItemSelected(item: MenuItem): Boolean {
        return when {
            item.selectedSortOrder(SortOrder.folderSongSortOrder) -> {
                detailViewModel.loadDetail()
                true
            }

            item.itemId == R.id.action_search -> {
                findNavController().navigate(
                    R.id.nav_search,
                    searchArgs(folder.searchFilter(requireContext()))
                )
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