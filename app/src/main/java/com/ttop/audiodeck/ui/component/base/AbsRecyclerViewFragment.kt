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

package com.ttop.audiodeck.ui.component.base

import android.annotation.SuppressLint
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.*
import androidx.annotation.StringRes
import androidx.appcompat.widget.PopupMenu
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.RecyclerView
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.MediaEvent
import com.ttop.audiodeck.databinding.FragmentMainRecyclerBinding
import com.ttop.audiodeck.extensions.*
import com.ttop.audiodeck.extensions.resources.createFastScroller
import com.ttop.audiodeck.extensions.resources.iconTint
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.IScrollHelper
import com.ttop.audiodeck.ui.dialogs.playlists.ImportPlaylistDialog
import com.ttop.audiodeck.ui.screen.other.ShuffleModeFragment
import com.ttop.audiodeck.libraries.fastscroll.FastScroller
import com.ttop.audiodeck.util.BOTTOM_SHEET_CORNER_RADIUS
import com.ttop.audiodeck.util.BOTTOM_SHEET_CORNER_RADIUS_FOLDABLE
import com.ttop.audiodeck.util.NAV_RAIL_EXPANDED
import com.ttop.audiodeck.util.Preferences
import org.koin.android.ext.android.inject

abstract class AbsRecyclerViewFragment<A : RecyclerView.Adapter<*>, LM : RecyclerView.LayoutManager> :
    AbsMainActivityFragment(R.layout.fragment_main_recycler), IScrollHelper, MenuProvider
    , SharedPreferences.OnSharedPreferenceChangeListener {

    private var _binding: FragmentMainRecyclerBinding? = null
    private val binding get() = _binding!!

    protected var adapter: A? = null
    protected var layoutManager: LM? = null

    lateinit var popup: PopupMenu

    abstract val isShuffleVisible: Boolean
    abstract val titleRes: Int

    protected val sharedPreferences: SharedPreferences by inject()

    @SuppressLint("ClickableViewAccessibility")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val menuHost: MenuHost = requireActivity()
        menuHost.addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.STARTED)
        applyWindowInsetsFromView(view)

        _binding = FragmentMainRecyclerBinding.bind(view)

        topLevelTransition(view)
        initLayoutManager()
        initAdapter()
        Preferences.registerOnSharedPreferenceChangeListener(this)
        setUpRecyclerView()

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.mediaEvent.collect {
                if (it == MediaEvent.PlaybackStarted) {
                    whichFragment<DialogFragment>("SHUFFLE_MODE")
                        ?.dismissAllowingStateLoss()
                }
            }
        }

        checkForMargins(binding.recyclerView)

        popup = PopupMenu(view.context, binding.menuFab)
        onCreateMenu(popup.menu, popup.menuInflater)

        popup.setOnMenuItemClickListener { item ->
            onMenuItemSelected(item)
        }

        binding.menuFab.setOnClickListener {
            view.performHapticFeedback()
            popup.show()
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.queueFlow.collect { queue ->
                if (resources.isTablet) {
                    if (queue.isEmpty()) {
                        binding.menuFab.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                            bottomMargin = dip(R.dimen.menu_fab_queue_empty_tab)
                        }
                    }else {
                        binding.menuFab.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                            bottomMargin = dip(R.dimen.menu_fab_queue_not_empty_tab)
                        }
                    }
                }else {
                    if (queue.isEmpty()) {
                        binding.menuFab.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                            bottomMargin = dip(R.dimen.menu_fab_queue_empty)
                        }
                    }else {
                        binding.menuFab.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                            bottomMargin = dip(R.dimen.menu_fab_queue_not_empty)
                        }
                    }
                }
            }
        }

        binding.menuFab.backgroundTintList = ColorStateList.valueOf(requireContext().primaryColor())
        binding.menuFab.iconTint(requireContext().surfaceColor())

        recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)

                if (dy > 10 && binding.menuFab.isShown) {
                    binding.menuFab.hide()
                }

                if (dy < -10) {
                    binding.menuFab.hide()
                }
            }

            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                super.onScrollStateChanged(recyclerView, newState)

                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    binding.menuFab.show()
                }
            }
        })

        recyclerView.doOnLayout { view ->
            val targetHeight = (view.height * 0.5).toInt()
            if (Preferences.compactScrollbarTopPadding != targetHeight) {
                Preferences.compactScrollbarTopPadding = targetHeight
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(view) { v, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.statusBars())
            v.updatePadding(top = insets.top)
            windowInsets
        }
    }

    override fun onResume() {
        super.onResume()
        checkForMargins(binding.recyclerView)
    }

    open fun onShuffleClicked() {}

    open fun onShuffleLongClick(): Boolean {
        var shuffleModeFragment = whichFragment<ShuffleModeFragment>("SHUFFLE_MODE")
        if (shuffleModeFragment == null) {
            shuffleModeFragment = ShuffleModeFragment()
            shuffleModeFragment.show(childFragmentManager, "SHUFFLE_MODE")
            return true
        }
        return false
    }

    private fun setUpRecyclerView() {
        binding.recyclerView.apply {
            layoutManager = this@AbsRecyclerViewFragment.layoutManager
            adapter = this@AbsRecyclerViewFragment.adapter

            createFastScroller(this)
        }
    }

    protected open fun createFastScroller(recyclerView: RecyclerView): FastScroller {
        return recyclerView.createFastScroller()
    }

    private fun initAdapter() {
        adapter = createAdapter()
        adapter?.registerAdapterDataObserver(object : RecyclerView.AdapterDataObserver() {
            override fun onChanged() {
                super.onChanged()
                checkIsEmpty()
            }
        })
    }

    protected open val emptyMessageRes: Int
        @StringRes get() = R.string.empty_label

    private fun checkIsEmpty() {
        binding.emptyText.setText(emptyMessageRes)
        binding.empty.isVisible = adapter!!.itemCount == 0
    }

    private fun initLayoutManager() {
        layoutManager = createLayoutManager()
    }

    protected abstract fun createLayoutManager(): LM

    protected abstract fun createAdapter(): A

    protected fun invalidateLayoutManager() {
        initLayoutManager()
        binding.recyclerView.layoutManager = layoutManager
    }

    protected fun invalidateAdapter() {
        initAdapter()
        checkIsEmpty()
        binding.recyclerView.adapter = adapter
    }

    val recyclerView get() = binding.recyclerView

    val container get() = binding.root

    override fun scrollToTop() {
        recyclerView.scrollToPosition(0)
    }

    override fun onCreateMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.menu_library, menu)
    }

    override fun onMenuItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_import_playlist -> ImportPlaylistDialog().show(childFragmentManager, "IMPORT_PLAYLIST")
        }
        return false
    }

    override fun onDestroyView() {
        _binding?.recyclerView?.layoutManager = null
        _binding?.recyclerView?.adapter = null
        Preferences.unregisterOnSharedPreferenceChangeListener(this)
        _binding = null
        super.onDestroyView()
        layoutManager = null
        adapter = null
    }

    override fun onPause() {
        super.onPause()
        (adapter as? AbsMultiSelectAdapter<*, *>)?.actionMode?.finish()
    }

    override fun onSharedPreferenceChanged(preferences: SharedPreferences, key: String?) {
        when (key) {
            NAV_RAIL_EXPANDED -> {
                if (resources.isTablet) {
                    if (Preferences.navRailExpanded) {
                        binding.menuFab.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                            rightMargin = dip(R.dimen.margin_expanded)
                        }
                    } else {
                        binding.menuFab.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                            rightMargin = dip(R.dimen.margin_collapsed)
                        }
                    }
                }
            }
        }
    }
}