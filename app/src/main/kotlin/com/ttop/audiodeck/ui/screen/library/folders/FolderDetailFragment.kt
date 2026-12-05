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

package com.ttop.audiodeck.ui.screen.library.folders

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.BlendModeColorFilterCompat
import androidx.core.graphics.BlendModeCompat.SRC_IN
import androidx.core.view.updatePadding
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.sort.SongSortMode
import com.ttop.audiodeck.data.mapper.searchFilter
import com.ttop.audiodeck.data.model.Folder
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.databinding.FragmentDetailListBinding
import com.ttop.audiodeck.extensions.applyHorizontalWindowInsets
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
import androidx.lifecycle.lifecycleScope
import com.ttop.audiodeck.extensions.showToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf

class FolderDetailFragment : AbsMainActivityFragment(R.layout.fragment_detail_list), ISongCallback {

    private val arguments by navArgs<FolderDetailFragmentArgs>()
    private val detailViewModel: FolderDetailViewModel by viewModel {
        parametersOf(arguments.extraFolderPath)
    }

    private var _binding: FragmentDetailListBinding? = null
    private val binding get() = _binding!!

    private lateinit var songAdapter: SongAdapter

    private val folder: Folder
        get() = detailViewModel.getFolder().value ?: Folder.empty

    private val isEmbeddedInMasterDetail: Boolean
        get() = parentFragment is AbsRecyclerViewFragment<*, *> ||
            getArguments()?.getBoolean(AbsRecyclerViewFragment.EXTRA_EMBEDDED_DETAIL, false) == true

    override val registerActivityMenuProvider: Boolean
        get() = !isEmbeddedInMasterDetail

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return if (isEmbeddedInMasterDetail) {
            inflater.inflate(R.layout.fragment_detail_list_embedded, container, false)
        } else {
            super.onCreateView(inflater, container, savedInstanceState)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentDetailListBinding.bind(view)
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
            R.menu.menu_folder_detail,
            onPrepareMenu = { menu ->
                SongSortMode.FolderSongs.createMenu(menu)
                onPrepareMenu(menu)
            }
        ) { item -> onMenuItemSelected(item) }

        libraryViewModel.getMiniPlayerMargin().observe(viewLifecycleOwner) {
            binding.recyclerView.updatePadding(bottom = it.getWithSpace())
        }

        setupButtons()
        setupRecyclerView()
        detailViewModel.getFolder().observe(viewLifecycleOwner) {
            binding.collapsingAppBarLayout.title = it.fileName
            binding.title.text = it.fileName
            songs(it.songs)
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
            sortMode = SongSortMode.FolderSongs,
            callback = this
        )
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = songAdapter
        }
    }

    fun songs(songs: List<Song>) {
        if (songs.isEmpty()) {
            if (isEmbeddedInMasterDetail) {
                (parentFragment as? AbsRecyclerViewFragment<*, *>)?.clearDetailFragment()
            } else {
                findNavController().popBackStack()
            }
            return
        }
        binding.progressIndicator.hide()
        val subtitle = binding.subtitle
        subtitle.text =
            buildInfoString(songs.songCountStr(requireContext()), songs.songsDurationStr())
        songAdapter.dataSet = songs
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
        inflater.inflate(R.menu.menu_folder_detail, menu)
        SongSortMode.FolderSongs.createMenu(menu)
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
        return when {
            SongSortMode.FolderSongs.sortItemSelected(item) -> {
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

            item.itemId == R.id.action_sync_folder_playlist -> {
                lifecycleScope.launch(Dispatchers.IO) {
                    val isCreated = libraryViewModel.syncFolderAsPlaylist(folder.filePath, folder.fileName, folder.songs)
                    val messageRes = if (isCreated) R.string.folder_playlist_created else R.string.folder_playlist_synced
                    withContext(Dispatchers.Main) {
                        showToast(messageRes)
                    }
                }
                true
            }

            else -> songAdapter.dataSet.onSongsMenu(this, item)
        }
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        detailViewModel.loadDetail()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}