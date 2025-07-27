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

package com.ttop.audiodeck.ui.fragments.playlists

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.graphics.BlendModeColorFilterCompat
import androidx.core.graphics.BlendModeCompat.SRC_IN
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.android.material.transition.MaterialArcMotion
import com.google.android.material.transition.MaterialContainerTransform
import com.h6ah4i.android.widget.advrecyclerview.animator.RefactoredDefaultItemAnimator
import com.h6ah4i.android.widget.advrecyclerview.draggable.RecyclerViewDragDropManager
import com.h6ah4i.android.widget.advrecyclerview.utils.WrapperAdapterUtils
import com.ttop.audiodeck.R
import com.ttop.audiodeck.adapters.extension.isNullOrEmpty
import com.ttop.audiodeck.adapters.song.PlaylistSongAdapter
import com.ttop.audiodeck.database.PlaylistWithSongs
import com.ttop.audiodeck.database.toSongEntity
import com.ttop.audiodeck.database.toSongs
import com.ttop.audiodeck.database.toSongsEntity
import com.ttop.audiodeck.databinding.FragmentDetailListPlaylistBinding
import com.ttop.audiodeck.dialogs.playlists.RemoveFromPlaylistDialog
import com.ttop.audiodeck.extensions.applyScrollableContentInsets
import com.ttop.audiodeck.extensions.getBottomInsets
import com.ttop.audiodeck.extensions.glide.playlistOptions
import com.ttop.audiodeck.extensions.isNightMode
import com.ttop.audiodeck.extensions.materialSharedAxis
import com.ttop.audiodeck.extensions.media.isFavorites
import com.ttop.audiodeck.extensions.media.playlistInfo
import com.ttop.audiodeck.extensions.navigation.searchArgs
import com.ttop.audiodeck.extensions.resources.accentColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.setSupportActionBar
import com.ttop.audiodeck.glide.playlistPreview.PlaylistPreview
import com.ttop.audiodeck.ui.fragments.base.AbsMainActivityFragment
import com.ttop.audiodeck.helper.menu.onPlaylistMenu
import com.ttop.audiodeck.helper.menu.onSongMenu
import com.ttop.audiodeck.helper.menu.onSongsMenu
import com.ttop.audiodeck.interfaces.ISongCallback
import com.ttop.audiodeck.model.Song
import com.ttop.audiodeck.search.searchFilter
import com.ttop.audiodeck.service.playback.Playback
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.viewmodels.playlistdetail.PlaylistDetailViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf

/**
 * @author Christians M. A. (mardous)
 */
class PlaylistDetailFragment : AbsMainActivityFragment(R.layout.fragment_detail_list_playlist),
    ISongCallback {

    private val arguments by navArgs<PlaylistDetailFragmentArgs>()
    private val detailViewModel by viewModel<PlaylistDetailViewModel> {
        parametersOf(arguments.playlistId)
    }

    private var windowInsets: WindowInsetsCompat? = null

    private var _binding: FragmentDetailListPlaylistBinding? = null
    private val binding get() = _binding!!

    private var playlist: PlaylistWithSongs = PlaylistWithSongs.Empty

    private var playlistSongAdapter: PlaylistSongAdapter? = null
    private var wrappedAdapter: RecyclerView.Adapter<*>? = null
    private var recyclerViewDragDropManager: RecyclerViewDragDropManager? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sharedElementEnterTransition = MaterialContainerTransform(requireContext(), true).apply {
            drawingViewId = R.id.fragment_container
            scrimColor = Color.TRANSPARENT
            setAllContainerColors(surfaceColor())
            setPathMotion(MaterialArcMotion())
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentDetailListPlaylistBinding.bind(view)

        setupButtons()
        setupRecyclerView()

        materialSharedAxis(view)
        view.applyScrollableContentInsets(binding.recyclerView) { _, insets ->
            this.windowInsets = insets
        }

        setSupportActionBar(binding.toolbar)

        libraryViewModel.getMiniPlayerMargin().observe(viewLifecycleOwner) {
            binding.recyclerView.updatePadding(bottom = it + windowInsets.getBottomInsets())
        }

        detailViewModel.getPlaylist().observe(viewLifecycleOwner) { playlistWithSongs ->
            playlist = playlistWithSongs
            binding.title.text = playlist.playlistEntity.playlistName
            binding.subtitle.text = playlist.songs.toSongs().playlistInfo(requireContext())
            Glide.with(this)
                .load(PlaylistPreview(playlistWithSongs))
                .playlistOptions()
                .into(binding.image!!)
        }
        detailViewModel.getSongs().observe(viewLifecycleOwner) {
            binding.progressIndicator.hide()
            playlistSongAdapter?.dataSet = it.toSongs()
        }
        detailViewModel.playlistExists().observe(viewLifecycleOwner) {
            if (!it) {
                findNavController().navigateUp()
            }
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

    private fun checkIsEmpty() {
        binding.empty.isVisible = playlistSongAdapter?.isNullOrEmpty == true
    }

    private fun setupButtons() {
        binding.playAction.setOnClickListener {
            playlistSongAdapter?.dataSet?.let {
                playerViewModel.openQueue(it, shuffleMode = Playback.ShuffleMode.Off)
            }
        }
        binding.shuffleAction.setOnClickListener {
            playlistSongAdapter?.dataSet?.let {
                playerViewModel.openQueue(it, shuffleMode = Playback.ShuffleMode.On)
            }
        }
    }

    private fun setupRecyclerView() {
        playlistSongAdapter = PlaylistSongAdapter(
            mainActivity,
            emptyList(),
            R.layout.item_list_draggable,
            this
        )
        recyclerViewDragDropManager = RecyclerViewDragDropManager().also { dragDropManager ->
            wrappedAdapter = dragDropManager.createWrappedAdapter(playlistSongAdapter!!)
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = wrappedAdapter
        binding.recyclerView.itemAnimator = RefactoredDefaultItemAnimator()
        recyclerViewDragDropManager?.attachRecyclerView(binding.recyclerView)
        playlistSongAdapter!!.registerAdapterDataObserver(adapterDataObserver)
    }

    private val adapterDataObserver = object : RecyclerView.AdapterDataObserver() {
        override fun onChanged() {
            checkIsEmpty()
        }
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_playlist_detail, menu)
    }

    override fun onPrepareMenu(menu: Menu) {
        playlist.let {
            if (it.playlistEntity.isFavorites(requireContext())) {
                menu.removeItem(R.id.action_rename_playlist)
                menu.removeItem(R.id.action_delete_playlist)
            }
        }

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

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        return when (menuItem.itemId) {
            android.R.id.home -> {
                findNavController().navigateUp()
                true
            }

            R.id.action_search -> {
                findNavController().navigate(
                    R.id.nav_search,
                    searchArgs(playlist.playlistEntity.searchFilter(requireContext()))
                )
                true
            }

            else -> playlist.onPlaylistMenu(this, menuItem)
        }
    }

    override fun songMenuItemClick(
        song: Song,
        menuItem: MenuItem,
        sharedElements: Array<Pair<View, String>>?
    ): Boolean {
        return when (menuItem.itemId) {
            R.id.action_remove_from_playlist -> {
                RemoveFromPlaylistDialog.create(song.toSongEntity(playlist.playlistEntity.playListId))
                    .show(childFragmentManager, "REMOVE_FROM_PLAYLIST")
                true
            }

            else -> song.onSongMenu(this, menuItem)
        }
    }

    override fun songsMenuItemClick(songs: List<Song>, menuItem: MenuItem) {
        when (menuItem.itemId) {
            R.id.action_remove_from_playlist -> {
                RemoveFromPlaylistDialog.create(songs.toSongsEntity(playlist.playlistEntity))
                    .show(childFragmentManager, "REMOVE_FROM_PLAYLIST")
            }

            else -> songs.onSongsMenu(this, menuItem)
        }
    }

    override fun onPause() {
        recyclerViewDragDropManager?.cancelDrag()
        playlistSongAdapter?.saveSongs(playlist.playlistEntity)
        super.onPause()
    }

    override fun onDestroyView() {
        playlistSongAdapter?.unregisterAdapterDataObserver(adapterDataObserver)

        recyclerViewDragDropManager?.release()
        recyclerViewDragDropManager = null

        binding.recyclerView.itemAnimator = null
        binding.recyclerView.adapter = null

        WrapperAdapterUtils.releaseAll(wrappedAdapter)
        wrappedAdapter = null
        super.onDestroyView()
    }

    companion object {
        const val TAG = "PlaylistDetail"
    }
}