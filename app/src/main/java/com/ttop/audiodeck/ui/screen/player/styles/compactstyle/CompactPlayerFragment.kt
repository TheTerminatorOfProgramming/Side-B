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

package com.ttop.audiodeck.ui.screen.player.styles.compactstyle

import android.animation.AnimatorSet
import android.content.SharedPreferences
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.widget.ImageView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsCompat.Type
import androidx.core.view.updatePadding
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_DRAGGING
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
import com.h6ah4i.android.widget.advrecyclerview.animator.RefactoredDefaultItemAnimator
import com.h6ah4i.android.widget.advrecyclerview.draggable.RecyclerViewDragDropManager
import com.h6ah4i.android.widget.advrecyclerview.utils.WrapperAdapterUtils
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.whichFragment
import com.ttop.audiodeck.core.model.theme.NowPlayingScreen
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.core.model.player.PlayerColorSchemeMode
import com.ttop.audiodeck.core.model.player.PlayerTintTarget
import com.ttop.audiodeck.ui.component.base.AbsPlayerControlsFragment
import com.ttop.audiodeck.ui.component.base.AbsPlayerFragment
import com.ttop.audiodeck.core.model.player.surfaceTintTarget
import com.ttop.audiodeck.data.model.QueuePosition
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.databinding.FragmentCompactPlayerBinding
import com.ttop.audiodeck.extensions.isLandscape
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.extensions.resources.iconTint
import com.ttop.audiodeck.extensions.resources.toColorStateList
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.ISongCallback
import com.ttop.audiodeck.ui.adapters.song.PlayingQueueSongAdapter
import com.ttop.audiodeck.ui.component.menu.onSongMenu
import com.ttop.audiodeck.ui.screen.MainActivity
import com.ttop.audiodeck.ui.screen.player.QUEUE_DEBOUNCE
import com.ttop.audiodeck.util.PANEL_STATE
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlin.time.Duration.Companion.milliseconds

/**
 * @author Christians M. A. (mardous)
 */
open class CompactPlayerFragment : AbsPlayerFragment(R.layout.fragment_compact_player),
    ISongCallback, SharedPreferences.OnSharedPreferenceChangeListener {

    private var _binding: FragmentCompactPlayerBinding? = null
    private val binding get() = _binding!!

    private lateinit var controlsFragment: CompactPlayerControlsFragment

    override val playerControlsFragment: AbsPlayerControlsFragment
        get() = controlsFragment

    override val colorSchemeMode: PlayerColorSchemeMode
        get() = Preferences.getNowPlayingColorSchemeMode(NowPlayingScreen.Compact)

    override val blurView: ImageView
        get() = binding.blur

    override val shadowView: ImageView
        get() = binding.shadow

    private var primaryControlColor: Int = 0

    private var playingQueueAdapter: PlayingQueueSongAdapter? = null
    private var dragDropManager: RecyclerViewDragDropManager? = null
    private var wrappedAdapter: RecyclerView.Adapter<*>? = null
    private var layoutManager: LinearLayoutManager? = null

    private val playlist: List<Song>
        get() = playerViewModel.queue

    private val position: QueuePosition
        get() = playerViewModel.position

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentCompactPlayerBinding.bind(view)
        inflateMenuInView(playerToolbar)

        Preferences.registerOnSharedPreferenceChangeListener(this)

        if (requireContext().resources.isTablet) {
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

            binding.recyclerView?.layoutManager = layoutManager
            binding.recyclerView?.adapter = wrappedAdapter
            binding.recyclerView?.itemAnimator = RefactoredDefaultItemAnimator()
            dragDropManager!!.attachRecyclerView(binding.recyclerView!!)
            layoutManager!!.scrollToPosition(position.next)
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.colorSchemeFlow.collect { scheme ->
                binding.recyclerView?.setBackgroundColor(scheme.surfaceColor)
                binding.queueContainer?.strokeColor = scheme.primaryColor
                binding.queueContainer?.backgroundTintList = scheme.surfaceColor.toColorStateList()
                binding.goToTop?.backgroundTintList = scheme.primaryColor.toColorStateList()
                binding.goToTop?.iconTint(scheme.surfaceColor)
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
                    syncListPosition()
                    playingQueueAdapter?.setPlayingQueue(queue.toMutableList(), position.current)
                }
            }
        }

        binding.recyclerView?.addOnItemTouchListener(object : RecyclerView.OnItemTouchListener {
            override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
                if (e.action == MotionEvent.ACTION_DOWN) {
                    // Tells the parent layout not to steal this touch gesture
                    rv.parent.requestDisallowInterceptTouchEvent(true)
                }
                return false
            }
            override fun onTouchEvent(rv: RecyclerView, e: MotionEvent) {}
            override fun onRequestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {}
        })

        binding.goToTop?.setOnClickListener {
            syncListPosition()
        }

        ViewCompat.setOnApplyWindowInsetsListener(view) { v: View, insets: WindowInsetsCompat ->
            val navigationBar = insets.getInsets(Type.systemBars())
            v.updatePadding(bottom = navigationBar.bottom)
            val displayCutout = insets.getInsets(Type.displayCutout())
            v.updatePadding(left = displayCutout.left, right = displayCutout.right)
            insets
        }
    }

    override fun onIsFavoriteChanged(isFavorite: Boolean, withAnimation: Boolean) {
        controlsFragment.setFavorite(isFavorite, withAnimation)
    }

    override fun onMenuInflated(menu: Menu) {
        super.onMenuInflated(menu)
        menu.removeItem(R.id.action_favorite)
        menu.removeItem(R.id.action_sleep_timer)
        menu.removeItem(R.id.action_style)
    }

    override fun getTintTargets(scheme: PlayerColorScheme): List<PlayerTintTarget> {
        primaryControlColor = scheme.primaryColor
        return mutableListOf(
            binding.root.surfaceTintTarget(scheme.surfaceColor),
        ).also {
            it.addAll(playerControlsFragment.getTintTargets(scheme))
        }
    }

    override fun onCreateChildFragments() {
        super.onCreateChildFragments()
        controlsFragment = whichFragment(R.id.playbackControlsFragment)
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

        binding.recyclerView?.itemAnimator = null
        binding.recyclerView?.adapter = null
        binding.recyclerView?.layoutManager = null

        layoutManager = null
        Preferences.unregisterOnSharedPreferenceChangeListener(this)
        super.onDestroyView()
        _binding = null
    }

    override fun onLyricsVisibilityChange(animatorSet: AnimatorSet, lyricsVisible: Boolean) {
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
        binding.recyclerView?.stopScroll()
        binding.recyclerView?.paddingTop?.div(
            2
        )?.let { layoutManager?.scrollToPositionWithOffset(position.next, -(it)) }
    }

    override fun onSharedPreferenceChanged(preferences: SharedPreferences, key: String?) {
        when (key) {
            PANEL_STATE -> {
                if (Preferences.panelState == STATE_EXPANDED) {
                    syncListPosition()
                }
            }
        }
    }
}