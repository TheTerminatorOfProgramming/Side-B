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
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentTransaction
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.RecyclerView
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.MediaEvent
import com.ttop.audiodeck.databinding.FragmentMainRecyclerBinding
import com.ttop.audiodeck.extensions.*

import com.ttop.audiodeck.extensions.resources.iconTint
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.IScrollHelper
import com.ttop.audiodeck.ui.dialogs.playlists.ImportPlaylistDialog
import com.ttop.audiodeck.ui.screen.other.ShuffleModeFragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.ttop.audiodeck.libraries.fastscroll.PopupTextProvider
import com.ttop.audiodeck.ui.component.menu.MenuBottomSheetDialog
import com.ttop.audiodeck.util.HIGHLIGHT_SELECTED_ITEM
import com.ttop.audiodeck.util.NAV_RAIL_EXPANDED
import com.ttop.audiodeck.util.Preferences
import org.koin.android.ext.android.inject

abstract class AbsRecyclerViewFragment<A : RecyclerView.Adapter<*>, LM : RecyclerView.LayoutManager> :
    AbsMainActivityFragment(R.layout.fragment_main_recycler), IScrollHelper, MenuProvider
    , SharedPreferences.OnSharedPreferenceChangeListener {

    open val isYearIndexBar: Boolean = false
    open val supportsMasterDetail: Boolean = false
    open val masterDetailEmptyTextRes: Int = 0
    protected var hasObservedData: Boolean = false
    protected var selectedDetailKey: String? = null

    private var _binding: FragmentMainRecyclerBinding? = null
    private val binding get() = _binding!!

    protected val isMasterDetailActive: Boolean
        get() = supportsMasterDetail && _binding?.detailPaneContainer != null

    protected var adapter: A? = null
    protected var layoutManager: LM? = null
    private var adapterDataObserver: RecyclerView.AdapterDataObserver? = null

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
        if (savedInstanceState != null) {
            selectedDetailKey = savedInstanceState.getString(STATE_SELECTED_DETAIL_KEY)
        }
        setupMasterDetailPane()

        topLevelTransition(view)
        initLayoutManager()
        initAdapter()
        Preferences.registerOnSharedPreferenceChangeListener(this)
        setUpRecyclerView()

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            mediaEventBus.eventFlow.collect {
                if (it == MediaEvent.PlaybackStarted) {
                    whichFragment<DialogFragment>("SHUFFLE_MODE")
                        ?.dismissAllowingStateLoss()
                }
            }
        }

        checkForMargins(binding.recyclerView)
        checkForMargins(binding.alphabetIndexBar)

        popup = PopupMenu(view.context, binding.menuFab)
        onCreateMenu(popup.menu, popup.menuInflater)

        popup.setOnMenuItemClickListener { item ->
            onMenuItemSelected(item)
        }

        binding.menuFab.setOnClickListener {
            view.performHapticFeedback()
            val fragmentActivity = activity
            if (fragmentActivity != null) {
                MenuBottomSheetDialog.show(
                    fragmentActivity.supportFragmentManager,
                    0,
                    onPrepareMenu = { menu -> onCreateMenu(menu, popup.menuInflater) },
                    onMenuItemSelected = { item -> onMenuItemSelected(item) }
                )
            } else {
                popup.show()
            }
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.queueFlow.collect { queue ->
                val currentBinding = _binding ?: return@collect
                if (resources.isTablet) {
                    if (queue.isEmpty()) {
                        currentBinding.menuFab.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                            bottomMargin = dip(R.dimen.menu_fab_queue_empty_tab)
                        }
                    } else {
                        currentBinding.menuFab.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                            bottomMargin = dip(R.dimen.menu_fab_queue_not_empty_tab)
                        }
                    }
                } else {
                    if (queue.isEmpty()) {
                        currentBinding.menuFab.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                            bottomMargin = dip(R.dimen.menu_fab_queue_empty)
                        }
                    } else {
                        currentBinding.menuFab.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                            bottomMargin = dip(R.dimen.menu_fab_queue_not_empty)
                        }
                    }
                }
            }
        }

        binding.menuFab.backgroundTintList = ColorStateList.valueOf(requireContext().primaryColor())
        binding.menuFab.iconTint(requireContext().surfaceColor())

        binding.recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                val currentBinding = _binding ?: return

                if (dy > 10 && currentBinding.menuFab.isShown) {
                    currentBinding.menuFab.hide()
                }

                if (dy < -10) {
                    currentBinding.menuFab.hide()
                }
            }

            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                super.onScrollStateChanged(recyclerView, newState)
                val currentBinding = _binding ?: return

                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    currentBinding.menuFab.show()
                }
            }
        })

        ViewCompat.setOnApplyWindowInsetsListener(view) { v, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.statusBars())
            v.updatePadding(top = insets.top)
            windowInsets
        }
    }

    override fun checkForMargins(view: View) {
        super.checkForMargins(view)
        val currentBinding = _binding ?: return
        if (view == currentBinding.recyclerView) {
            super.checkForMargins(currentBinding.alphabetIndexBar)
        }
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
        }

        binding.alphabetIndexBar.isVisible = true
        updateAlphabetIndex()

        binding.recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                updateAlphabetIndexSelection()
            }
        })

        binding.alphabetIndexBar.onTouchInteractionListener = { isInteracting ->
            val currentBinding = _binding
            if (currentBinding != null) {
                if (isInteracting) {
                    currentBinding.menuFab.hide()
                } else {
                    currentBinding.menuFab.show()
                }
            }
        }

        binding.alphabetIndexBar.onIndexChangedListener = { letter, _ ->
            val currentBinding = _binding
            if (currentBinding != null) {
                val adapter = currentBinding.recyclerView.adapter
                val popupProvider = adapter as? PopupTextProvider
                var targetPosition = -1
                if (adapter != null) {
                    for (i in 0 until adapter.itemCount) {
                        val text =
                            popupProvider?.getPopupText(currentBinding.recyclerView, i)?.toString()
                                ?: ""
                        if (isYearIndexBar) {
                            val yearInt = text.toIntOrNull() ?: -1
                            if (yearInt.toDecadeLabel() == letter) {
                                targetPosition = i
                                break
                            }
                        } else {
                            val textUpper = text.uppercase()
                            val firstChar =
                                if (textUpper.isNotEmpty()) textUpper[0].toString() else "#"
                            if (letter == "#") {
                                if (!firstChar[0].isLetter()) {
                                    targetPosition = i
                                    break
                                }
                            } else {
                                if (firstChar.startsWith(letter, ignoreCase = true)) {
                                    targetPosition = i
                                    break
                                }
                            }
                        }
                    }
                }
                if (targetPosition != -1) {
                    (currentBinding.recyclerView.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(
                        targetPosition,
                        0
                    )
                        ?: currentBinding.recyclerView.scrollToPosition(targetPosition)
                }
            }
        }
    }

    private fun updateAlphabetIndexSelection() {
        val currentBinding = _binding ?: return
        val recyclerView = currentBinding.recyclerView
        val layoutManager = recyclerView.layoutManager as? LinearLayoutManager ?: return
        val firstPos = layoutManager.findFirstVisibleItemPosition()
        if (firstPos == RecyclerView.NO_POSITION) return

        val adapter = recyclerView.adapter
        val popupProvider = adapter as? PopupTextProvider
        val text = popupProvider?.getPopupText(recyclerView, firstPos)?.toString() ?: ""

        val label = if (isYearIndexBar) {
            val yearInt = text.toIntOrNull() ?: -1
            yearInt.toDecadeLabel()
        } else {
            val textUpper = text.uppercase()
            val firstChar = if (textUpper.isNotEmpty()) textUpper[0].toString() else "#"
            if (firstChar[0].isLetter()) firstChar[0].uppercaseChar().toString() else "#"
        }

        currentBinding.alphabetIndexBar.setSelectedLetter(label)
    }

    private fun updateAlphabetIndex() {
        val currentBinding = _binding ?: return
        val adapter = currentBinding.recyclerView.adapter
        val popupProvider = adapter as? PopupTextProvider
        if (adapter != null) {
            val totalSections = if (isYearIndexBar) {
                val availableDecades = mutableSetOf<Pair<Int, String>>()
                for (i in 0 until adapter.itemCount) {
                    val text = popupProvider?.getPopupText(currentBinding.recyclerView, i)?.toString() ?: ""
                    val yearInt = text.toIntOrNull() ?: -1
                    if (yearInt > 0) {
                        val decade = (yearInt / 10) * 10
                        availableDecades.add(decade to yearInt.toDecadeLabel())
                    } else {
                        availableDecades.add(-1 to "#")
                    }
                }
                val sortedDecades = availableDecades.toList()
                    .sortedWith(Comparator { a, b ->
                        when {
                            a.first == -1 -> 1
                            b.first == -1 -> -1
                            else -> a.first.compareTo(b.first)
                        }
                    })
                    .map { it.second }
                currentBinding.alphabetIndexBar.setAvailableItems(sortedDecades)
                sortedDecades.size
            } else {
                val availableLetters = mutableSetOf<String>()
                for (i in 0 until adapter.itemCount) {
                    val text = popupProvider?.getPopupText(currentBinding.recyclerView, i)?.toString()?.uppercase() ?: ""
                    if (text.isEmpty()) continue
                    val firstChar = text[0].toString()
                    if (firstChar[0].isLetter()) {
                        availableLetters.add(firstChar[0].uppercaseChar().toString())
                    } else {
                        availableLetters.add("#")
                    }
                }
                currentBinding.alphabetIndexBar.setAvailableLetters(availableLetters)
                availableLetters.size
            }
            currentBinding.alphabetIndexBar.isVisible = hasObservedData && adapter.itemCount > 0 && totalSections > 1
        } else {
            currentBinding.alphabetIndexBar.isVisible = false
        }
    }

    private fun initAdapter() {
        adapterDataObserver?.let { observer ->
            adapter?.unregisterAdapterDataObserver(observer)
        }
        adapter = createAdapter()
        syncAdapterMasterDetailSelection()
        val newObserver = object : RecyclerView.AdapterDataObserver() {
            override fun onChanged() {
                super.onChanged()
                checkIsEmpty()
                updateAlphabetIndex()
            }

            override fun onItemRangeInserted(positionStart: Int, itemCount: Int) {
                super.onItemRangeInserted(positionStart, itemCount)
                checkIsEmpty()
                updateAlphabetIndex()
            }

            override fun onItemRangeRemoved(positionStart: Int, itemCount: Int) {
                super.onItemRangeRemoved(positionStart, itemCount)
                checkIsEmpty()
                updateAlphabetIndex()
            }

            override fun onItemRangeChanged(positionStart: Int, itemCount: Int) {
                super.onItemRangeChanged(positionStart, itemCount)
                checkIsEmpty()
                updateAlphabetIndex()
            }
        }
        adapterDataObserver = newObserver
        adapter?.registerAdapterDataObserver(newObserver)
    }

    protected open val emptyMessageRes: Int
        @StringRes get() = R.string.empty_label

    private fun checkIsEmpty() {
        val currentBinding = _binding ?: return
        val currentAdapter = adapter ?: return
        currentBinding.empty.setText(emptyMessageRes)
        currentBinding.empty.setTextColor(primaryColor())
        val isEmpty = hasObservedData && currentAdapter.itemCount == 0
        currentBinding.empty.isVisible = isEmpty
        updateAlphabetIndex()
    }

    private fun initLayoutManager() {
        layoutManager = createLayoutManager()
    }

    protected abstract fun createLayoutManager(): LM

    protected abstract fun createAdapter(): A

    protected fun invalidateLayoutManager() {
        initLayoutManager()
        _binding?.recyclerView?.layoutManager = layoutManager
    }

    protected fun invalidateAdapter() {
        initAdapter()
        checkIsEmpty()
        _binding?.recyclerView?.adapter = adapter
    }

    val recyclerView get() = binding.recyclerView

    val container get() = binding.root

    override fun scrollToTop() {
        _binding?.recyclerView?.scrollToPosition(0)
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
        adapterDataObserver?.let { observer ->
            adapter?.unregisterAdapterDataObserver(observer)
            adapterDataObserver = null
        }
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

    protected fun setupMasterDetailPane() {
        val currentBinding = _binding ?: return
        val detailPane = currentBinding.detailPaneContainer
        val detailDivider = currentBinding.detailPaneDivider
        val guideline = currentBinding.masterDetailGuideline

        if (supportsMasterDetail && detailPane != null) {
            guideline?.setGuidelinePercent(0.45f)
            detailPane.isVisible = true
            detailDivider?.isVisible = true
            detailDivider?.setBackgroundColor(requireContext().primaryColor())
            currentBinding.menuFab.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                marginEnd = 0
            }
            if (masterDetailEmptyTextRes != 0) {
                currentBinding.detailEmptyText?.setText(masterDetailEmptyTextRes)
            }
            val existingDetail = childFragmentManager.findFragmentByTag(DETAIL_FRAGMENT_TAG)
            currentBinding.detailEmptyText?.isVisible = existingDetail == null
        } else {
            guideline?.setGuidelinePercent(1.0f)
            detailPane?.isVisible = false
            detailDivider?.isVisible = false
            if (!supportsMasterDetail) {
                selectedDetailKey = null
            }
            if (resources.isTablet) {
                currentBinding.menuFab.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                    marginEnd = dip(
                        if (Preferences.navRailExpanded) R.dimen.margin_expanded
                        else R.dimen.margin_collapsed
                    )
                }
            }
            // Clean up any embedded detail fragment when folding back to compact screen
            childFragmentManager.findFragmentByTag(DETAIL_FRAGMENT_TAG)?.let { orphan ->
                childFragmentManager.beginTransaction()
                    .remove(orphan)
                    .commitAllowingStateLoss()
            }
        }
        syncAdapterMasterDetailSelection()
    }

    private fun syncAdapterMasterDetailSelection() {
        (adapter as? IMasterDetailSelectable)?.selectedDetailKey =
            if (isMasterDetailActive && Preferences.highlightSelectedItem) selectedDetailKey else null
    }

    protected fun showDetailFragment(fragment: Fragment, key: String) {
        val currentBinding = _binding ?: return
        if (!isMasterDetailActive || !isAdded) return
        val existing = childFragmentManager.findFragmentByTag(DETAIL_FRAGMENT_TAG)
        if (selectedDetailKey == key && existing != null) {
            currentBinding.detailEmptyText?.isVisible = false
            syncAdapterMasterDetailSelection()
            return
        }
        selectedDetailKey = key
        syncAdapterMasterDetailSelection()
        fragment.arguments = (fragment.arguments ?: Bundle()).apply {
            putBoolean(EXTRA_EMBEDDED_DETAIL, true)
        }
        currentBinding.detailEmptyText?.isVisible = false
        childFragmentManager.beginTransaction()
            .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
            .replace(R.id.detail_fragment_container, fragment, DETAIL_FRAGMENT_TAG)
            .commitAllowingStateLoss()
    }

    fun clearDetailFragment() {
        selectedDetailKey = null
        syncAdapterMasterDetailSelection()
        if (isAdded) {
            childFragmentManager.findFragmentByTag(DETAIL_FRAGMENT_TAG)?.let { existing ->
                childFragmentManager.beginTransaction()
                    .remove(existing)
                    .commitAllowingStateLoss()
            }
        }
        _binding?.detailEmptyText?.isVisible = true
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        selectedDetailKey?.let { outState.putString(STATE_SELECTED_DETAIL_KEY, it) }
    }

    override fun onSharedPreferenceChanged(preferences: SharedPreferences, key: String?) {
        val currentBinding = _binding ?: return
        when (key) {
            NAV_RAIL_EXPANDED -> {
                if (resources.isTablet && !isMasterDetailActive) {
                    currentBinding.menuFab.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                        marginEnd = dip(
                            if (Preferences.navRailExpanded) R.dimen.margin_expanded
                            else R.dimen.margin_collapsed
                        )
                    }
                }
            }
            HIGHLIGHT_SELECTED_ITEM -> {
                syncAdapterMasterDetailSelection()
                adapter?.let {
                    if (it.itemCount > 0) {
                        it.notifyItemRangeChanged(0, it.itemCount)
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_EMBEDDED_DETAIL = "extra_embedded_detail"
        private const val DETAIL_FRAGMENT_TAG = "master_detail_pane"
        private const val STATE_SELECTED_DETAIL_KEY = "state_selected_detail_key"
    }
}

private fun Int.toDecadeLabel(): String {
    if (this <= 0) return "#"
    val decade = (this / 10) * 10
    return when {
        decade in 1900..2099 -> "'${(decade % 100).toString().padStart(2, '0')}s"
        else -> "#"
    }
}