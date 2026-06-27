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

package com.ttop.audiodeck.ui.screen.queue

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.MenuItem
import android.view.RoundedCorner
import android.view.View
import androidx.appcompat.widget.PopupMenu
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.h6ah4i.android.widget.advrecyclerview.animator.RefactoredDefaultItemAnimator
import com.h6ah4i.android.widget.advrecyclerview.draggable.RecyclerViewDragDropManager
import com.h6ah4i.android.widget.advrecyclerview.utils.WrapperAdapterUtils
import com.ttop.audiodeck.R
import com.ttop.audiodeck.coil.songImage
import com.ttop.audiodeck.data.model.QueuePosition
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.databinding.FragmentQueueBinding
import com.ttop.audiodeck.extensions.applyBottomWindowInsets
import com.ttop.audiodeck.extensions.dip
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.extensions.media.songDurationStr
import com.ttop.audiodeck.extensions.media.songInfo
import com.ttop.audiodeck.extensions.resources.createFastScroller
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.toColorStateList
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.ISongCallback
import com.ttop.audiodeck.ui.adapters.song.PlayingQueueSongAdapter
import com.ttop.audiodeck.ui.component.menu.newPopupMenu
import com.ttop.audiodeck.ui.component.menu.onSongMenu
import com.ttop.audiodeck.ui.dialogs.playlists.AddToPlaylistDialog
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.screen.player.QUEUE_DEBOUNCE
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import kotlin.time.Duration.Companion.milliseconds

/**
 * @author Christians M. A. (mardous)
 */
class QueueFragment : BottomSheetDialogFragment(R.layout.fragment_queue),
    PopupMenu.OnMenuItemClickListener, View.OnClickListener, ISongCallback {

    private val playerViewModel: PlayerViewModel by activityViewModel()
    private var _binding: FragmentQueueBinding? = null
    private val binding get() = _binding!!

    private var playingQueueAdapter: PlayingQueueSongAdapter? = null
    private var dragDropManager: RecyclerViewDragDropManager? = null
    private var wrappedAdapter: RecyclerView.Adapter<*>? = null
    private var layoutManager: LinearLayoutManager? = null
    private var popupMenu: PopupMenu? = null

    private val playlist: List<Song>
        get() = playerViewModel.queue

    private val position: QueuePosition
        get() = playerViewModel.position

    override fun getTheme(): Int = R.style.BottomSheetDialogTheme_EdgeToEdge

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState) as BottomSheetDialog
        dialog.setOnShowListener {
            dialog.behavior.apply {
                peekHeight = dip(R.dimen.queue_height)
                maxHeight = peekHeight
            }
        }
        return dialog
    }

    @OptIn(FlowPreview::class)
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentQueueBinding.bind(view)

        binding.recyclerView.applyBottomWindowInsets()

        playingQueueAdapter = PlayingQueueSongAdapter(
            activity = requireActivity(),
            playlist = playlist.toMutableList(),
            current = position.current,
            callback = this,
            playerViewModel = playerViewModel
        ).also { adapter ->
            dragDropManager = RecyclerViewDragDropManager().also { manager ->
                wrappedAdapter = manager.createWrappedAdapter(adapter)
            }
        }

        layoutManager = LinearLayoutManager(requireContext())
        popupMenu = newPopupMenu(binding.currentItem.menu, R.menu.menu_playing_queue)
        popupMenu!!.setOnMenuItemClickListener(this)

        binding.currentItem.dragView.setOnClickListener(this)
        binding.currentItem.menu.setOnClickListener(this)
        binding.currentItem.root.setOnClickListener(this)
        binding.recyclerView.layoutManager = layoutManager
        binding.recyclerView.adapter = wrappedAdapter
        binding.recyclerView.itemAnimator = RefactoredDefaultItemAnimator()
        dragDropManager!!.attachRecyclerView(_binding!!.recyclerView)
        layoutManager!!.scrollToPosition(position.next)

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.isPlayingFlow.collect { isPlaying ->
                binding.currentItem.dragView.setImageResource(
                    if (isPlaying) R.drawable.ic_pause_24dp else R.drawable.ic_play_24dp
                )
            }
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.currentSongFlow.collect { song ->
                binding.currentItem.title.text = song.title
                binding.currentItem.text.text = song.artistName
                binding.currentItem.text2.text = song.songDurationStr()
                binding.currentItem.image.songImage(song)
            }
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.colorSchemeFlow.collect { scheme ->
                binding.currentItem.title.setTextColor(playerViewModel.colorScheme.primaryColor)
                binding.currentItem.text.setTextColor(playerViewModel.colorScheme.primaryColor)
                binding.currentItem.text2.setTextColor(playerViewModel.colorScheme.primaryColor)
                binding.currentItem.dragView.imageTintList = ColorStateList.valueOf(scheme.primaryColor)
                binding.currentItem.menu.iconTint = scheme.primaryColor.toColorStateList()
                binding.divider.dividerColor = scheme.primaryColor

                binding.currentItem.root.setBackgroundColor(scheme.surfaceColor)
                binding.recyclerView.setBackgroundColor(scheme.surfaceColor)

                binding.cardView.strokeColor = scheme.primaryColor
                binding.cardView.backgroundTintList = scheme.surfaceColor.toColorStateList()
            }
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            combine(playerViewModel.queueFlow, playerViewModel.positionFlow) { queue, position ->
                Pair(queue, position)
            }.debounce(QUEUE_DEBOUNCE.milliseconds).collectLatest { (queue, position) ->
                // debounce queue updates to avoid UI flickering
                if (queue.isEmpty()) {
                    findNavController().navigateUp()
                } else {
                    val firstVisibleItemPosition = layoutManager?.findFirstVisibleItemPosition()
                    if (firstVisibleItemPosition == position.current) {
                        syncListPosition()
                    }
                    playingQueueAdapter?.setPlayingQueue(queue.toMutableList(), position.current)
                }
            }
        }
    }

    override fun onClick(view: View) {
        when (view) {
            binding.currentItem.menu -> {
                view.performHapticFeedback()
                popupMenu?.show()
            }
            binding.currentItem.dragView -> playerViewModel.togglePlayPause()
            binding.currentItem.root -> syncListPosition()
        }
    }

    @SuppressLint("NotifyDataSetChanged")
    override fun onMenuItemClick(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_remove_from_playing_queue -> {
                playerViewModel.removePosition(position.current)
                true
            }

            R.id.action_stop_after_track -> {
                playerViewModel.stopAt(position.current).observe(viewLifecycleOwner) { (title, canceled) ->
                    title?.let {
                        if (canceled)
                            showToast(getString(R.string.sleep_timer_stop_after_x_canceled, it))
                        else showToast(getString(R.string.sleep_timer_stop_after_x, it))
                    }
                }
                true
            }

            R.id.action_add_to_playlist -> {
                AddToPlaylistDialog.create(playlist, true)
                    .show(childFragmentManager, "CREATE_PLAYLIST")
                true
            }

            R.id.action_clear_playing_queue -> {
                playerViewModel.clearQueue()
                true
            }

            R.id.action_lock -> {
                Preferences.isQueueLocked = !Preferences.isQueueLocked
                if (Preferences.isQueueLocked) {
                    item.icon = ContextCompat.getDrawable(requireContext(), R.drawable.ic_lock_24dp)
                    showToast(ContextCompat.getString(requireContext(), R.string.queue_locked))
                }else {
                    item.icon = ContextCompat.getDrawable(requireContext(), R.drawable.ic_lock_open_24dp)
                    showToast(ContextCompat.getString(requireContext(), R.string.queue_unlocked))
                }
                playingQueueAdapter?.notifyDataSetChanged()
                true
            }

            else -> false
        }
    }

    override fun songMenuItemClick(
        song: Song,
        menuItem: MenuItem,
        sharedElements: Array<Pair<View, String>>?
    ): Boolean {
        return song.onSongMenu(this, menuItem)
    }

    override fun songsMenuItemClick(songs: List<Song>, menuItem: MenuItem) {}

    private fun syncListPosition() {
        binding.recyclerView.stopScroll()
        layoutManager?.scrollToPositionWithOffset(position.next, -(binding.recyclerView.paddingTop / 2))
    }

    override fun onPause() {
        dragDropManager?.cancelDrag()
        super.onPause()
    }

    override fun onDestroyView() {
        dragDropManager?.release()
        dragDropManager = null

        WrapperAdapterUtils.releaseAll(wrappedAdapter)
        wrappedAdapter = null
        playingQueueAdapter = null

        binding.recyclerView.itemAnimator = null
        binding.recyclerView.adapter = null
        binding.recyclerView.layoutManager = null

        layoutManager = null
        super.onDestroyView()
        _binding = null
    }
}