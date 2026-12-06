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

package com.ttop.audiodeck.ui.screen.library.search

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.view.inputmethod.EditorInfo
import android.widget.TextView
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.os.BundleCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.children
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentTransaction
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.RecyclerView.AdapterDataObserver
import androidx.transition.TransitionManager
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.SearchFilter
import com.ttop.audiodeck.data.local.room.PlaylistWithSongs
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.Genre
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.model.search.SearchQuery
import com.ttop.audiodeck.databinding.FragmentSearchBinding
import com.ttop.audiodeck.extensions.dip
import com.ttop.audiodeck.extensions.dp
import com.ttop.audiodeck.extensions.getCurrentScreenId
import com.ttop.audiodeck.extensions.hideSoftKeyboard
import com.ttop.audiodeck.extensions.isEmpty
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.extensions.materialSharedAxis
import com.ttop.audiodeck.extensions.navigation.albumDetailArgs
import com.ttop.audiodeck.extensions.navigation.artistDetailArgs
import com.ttop.audiodeck.extensions.navigation.asFragmentExtras
import com.ttop.audiodeck.extensions.navigation.genreDetailArgs
import com.ttop.audiodeck.extensions.navigation.playlistDetailArgs
import com.ttop.audiodeck.extensions.resources.focusAndShowKeyboard
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.IScrollHelper
import com.ttop.audiodeck.ui.ISearchCallback
import com.ttop.audiodeck.ui.adapters.RecentSearchItem
import com.ttop.audiodeck.ui.adapters.RecentSearchesHeader
import com.ttop.audiodeck.ui.adapters.SearchAdapter
import com.ttop.audiodeck.ui.component.base.AbsMainActivityFragment
import com.ttop.audiodeck.ui.component.base.AbsRecyclerViewFragment
import com.ttop.audiodeck.ui.component.menu.onAlbumMenu
import com.ttop.audiodeck.ui.component.menu.onArtistMenu
import com.ttop.audiodeck.ui.component.menu.onPlaylistMenu
import com.ttop.audiodeck.ui.component.menu.onSongMenu
import com.ttop.audiodeck.ui.component.menu.onSongsMenu
import com.ttop.audiodeck.ui.screen.library.albums.AlbumDetailFragment
import com.ttop.audiodeck.ui.screen.library.artists.ArtistDetailFragment
import com.ttop.audiodeck.ui.screen.library.genres.GenreDetailFragment
import com.ttop.audiodeck.ui.screen.library.playlists.PlaylistDetailFragment
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import org.koin.androidx.viewmodel.ext.android.viewModel
import java.util.Locale

/**
 * @author Christians M. A. (mardous)
 */
class SearchFragment : AbsMainActivityFragment(R.layout.fragment_search),
    View.OnClickListener, ChipGroup.OnCheckedStateChangeListener, ISearchCallback, IScrollHelper {

    private var _binding: FragmentSearchBinding? = null
    private val binding get() = _binding!!

    private val viewModel by viewModel<SearchViewModel>()

    private lateinit var searchAdapter: SearchAdapter
    private lateinit var voiceSearchLauncher: ActivityResultLauncher<Intent>

    private var currentRootBottomMargin: Int = 0
    private var latestWindowLayoutInfo: WindowLayoutInfo? = null
    private var selectedDetailKey: String? = null
    private var lastHighlightSelectedItem: Boolean = true
    private var isDetailPaneAllowed: Boolean = true
    private var latestSearchResults: List<Any> = emptyList()
    private var latestRecentSearches: List<String> = emptyList()
    private var hasActiveSearchFilter: Boolean = false

    private val isTwoPaneLayout: Boolean
        get() = _binding?.detailPaneContainer != null

    private val isMasterDetailActive: Boolean
        get() = isTwoPaneLayout && isDetailPaneAllowed && !Preferences.useCompactSearchLayout

    @SuppressLint("ClickableViewAccessibility")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentSearchBinding.bind(view)
        materialSharedAxis(view)

        if (savedInstanceState != null) {
            selectedDetailKey = savedInstanceState.getString(STATE_SELECTED_DETAIL_KEY)
        }

        setupInsets(view)
        setupRecyclerView()
        setupMasterDetail()

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            viewModel.searchFilter.collect { searchFilter ->
                hasActiveSearchFilter = searchFilter != null
                binding.backButton.isVisible = hasActiveSearchFilter
                binding.searchIcon.isGone = hasActiveSearchFilter

                if (searchFilter != null) {
                    val compatibleModes = searchFilter.getCompatibleModes().map { it.chipId }

                    binding.chipGroup.children.map { it as Chip }
                        .filter { !compatibleModes.contains(it.id) }
                        .forEach { it.isVisible = false }
                    binding.chipGroup.isSelectionRequired = true
                    binding.chipGroup.check(compatibleModes.first())

                    binding.searchView.hint = searchFilter.getName()
                    binding.filterScrollView.isVisible = searchFilter.getCompatibleModes().size > 1

                    isDetailPaneAllowed = searchFilter.getCompatibleModes()
                        .any { it != SearchQuery.FilterMode.Songs }
                } else {
                    isDetailPaneAllowed = true
                }
                updateTwoPaneGeometry()
                syncAdapterContent()
            }
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            combine(viewModel.searchResult, viewModel.recentSearches) { results, recents ->
                results to recents
            }.collect { (results, recents) ->
                latestSearchResults = results
                latestRecentSearches = recents
                syncAdapterContent()
            }
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            viewModel.filterCounts.collect { counts ->
                updateFilterChipBadges(counts)
            }
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            viewModel.queueFlow.collectLatest { (songs, startPos, songClickBehavior) ->
                playerViewModel.openSongs(
                    position = startPos,
                    songs = songs,
                    behavior = songClickBehavior,
                    sourceScreen = requireActivity().getCurrentScreenId()
                )
                if (!songClickBehavior.isAbleToPlay) {
                    showToast(R.string.added_title_to_playing_queue)
                }
            }
        }

        // Observe playlists-related changes
        libraryViewModel.getPlaylists().observe(viewLifecycleOwner) {
            viewModel.refresh()
        }

        binding.backButton.setOnClickListener(this)
        binding.voiceSearch.setOnClickListener(this)
        binding.clearText.setOnClickListener(this)
        binding.chipGroup.setOnCheckedStateChangeListener(this)
        setupSearchInput()

        voiceSearchLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (it.resultCode == Activity.RESULT_OK && it.data != null) {
                val result = it.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                val newQuery = result?.get(0)
                if (!newQuery.isNullOrBlank()) {
                    binding.searchView.setText(newQuery, TextView.BufferType.EDITABLE)
                    binding.searchView.setSelection(newQuery.length)
                    viewModel.saveRecentSearch(newQuery)
                }
            }
        }

        if (savedInstanceState == null) {
            val filterMode = arguments?.let {
                BundleCompat.getSerializable(it, MODE, SearchQuery.FilterMode::class.java)
            }
            binding.chipGroup.check(filterMode?.chipId ?: View.NO_ID)
            binding.searchView.setText(arguments?.getString(QUERY))
            viewModel.updateFilter(arguments?.let {
                BundleCompat.getParcelable(it, FILTER, SearchFilter::class.java)
            })
            if (!Preferences.voiceSearchAsDefault) {
                binding.searchView.focusAndShowKeyboard()
            }
        } else {
            val existingText = binding.searchView.text?.toString().orEmpty()
            binding.voiceSearch.isGone = existingText.isNotEmpty()
            binding.clearText.isVisible = existingText.isNotEmpty()
        }

        updateEmptyState()

        if (Preferences.voiceSearchAsDefault && savedInstanceState == null) {
            startVoiceSearch()
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.queueFlow.collect {
                val targetMargin = if (resources.isTablet) {
                    if (playerViewModel.queue.isNotEmpty()) dip(R.dimen.mini_player_height) else 0
                } else {
                    if (playerViewModel.queue.isNotEmpty()) {
                        dip(R.dimen.bottom_nav_mini_player_height)
                    } else {
                        dip(R.dimen.bottom_nav_height)
                    }
                }
                if (currentRootBottomMargin != targetMargin) {
                    currentRootBottomMargin = targetMargin
                    view.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                        bottomMargin = targetMargin
                    }
                    ViewCompat.requestApplyInsets(binding.bottomSearchContainer)
                }
            }
        }
    }

    private fun setupSearchInput() {
        binding.searchView.apply {
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                    viewModel.saveRecentSearch(text?.toString())
                    hideSoftKeyboard()
                    true
                } else {
                    false
                }
            }

            setOnKeyListener { _, keyCode, event ->
                if (event.action != KeyEvent.ACTION_DOWN) return@setOnKeyListener false
                when (keyCode) {
                    KeyEvent.KEYCODE_ESCAPE -> {
                        if (!text.isNullOrEmpty()) {
                            text?.clear()
                            searchAdapter.keyboardFocusedPosition = RecyclerView.NO_POSITION
                        } else {
                            hideSoftKeyboard()
                        }
                        true
                    }

                    KeyEvent.KEYCODE_DPAD_UP -> {
                        val nextPos = searchAdapter.findNextSelectablePosition(
                            searchAdapter.keyboardFocusedPosition,
                            direction = +1
                        )
                        if (nextPos != RecyclerView.NO_POSITION) {
                            searchAdapter.keyboardFocusedPosition = nextPos
                            binding.recyclerView.smoothScrollToPosition(nextPos)
                            true
                        } else {
                            false
                        }
                    }

                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        val currentPos = searchAdapter.keyboardFocusedPosition
                        if (currentPos != RecyclerView.NO_POSITION) {
                            val prevPos = searchAdapter.findNextSelectablePosition(
                                currentPos,
                                direction = -1
                            )
                            searchAdapter.keyboardFocusedPosition = prevPos
                            if (prevPos != RecyclerView.NO_POSITION) {
                                binding.recyclerView.smoothScrollToPosition(prevPos)
                            }
                            true
                        } else {
                            false
                        }
                    }

                    KeyEvent.KEYCODE_ENTER,
                    KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                        val currentQuery = text?.toString()
                        viewModel.saveRecentSearch(currentQuery)
                        val focusedPos = searchAdapter.keyboardFocusedPosition
                        if (focusedPos != RecyclerView.NO_POSITION) {
                            searchAdapter.activateItemAt(focusedPos)
                            true
                        } else if (event.device != null && !event.device.isVirtual && !currentQuery.isNullOrBlank()) {
                            val firstPos = searchAdapter.firstSelectablePosition()
                            if (firstPos != RecyclerView.NO_POSITION) {
                                searchAdapter.activateItemAt(firstPos)
                            }
                            true
                        } else {
                            hideSoftKeyboard()
                            true
                        }
                    }

                    else -> false
                }
            }

            doAfterTextChanged {
                search(it?.toString())
            }
        }
    }

    private fun updateFilterChipBadges(counts: Map<SearchQuery.FilterMode, Int>) {
        val currentBinding = _binding ?: return
        val hasCounts = counts.isNotEmpty()
        updateChipBadge(currentBinding.chipSongs, R.string.songs_label, counts[SearchQuery.FilterMode.Songs], hasCounts)
        updateChipBadge(currentBinding.chipAlbums, R.string.albums_label, counts[SearchQuery.FilterMode.Albums], hasCounts)
        updateChipBadge(currentBinding.chipArtists, R.string.artists_label, counts[SearchQuery.FilterMode.Artists], hasCounts)
        updateChipBadge(currentBinding.chipGenres, R.string.genres_label, counts[SearchQuery.FilterMode.Genres], hasCounts)
        updateChipBadge(currentBinding.chipPlaylists, R.string.playlists_label, counts[SearchQuery.FilterMode.Playlists], hasCounts)
    }

    private fun updateChipBadge(chip: Chip, labelRes: Int, count: Int?, hasCounts: Boolean) {
        val baseLabel = getString(labelRes)
        if (hasCounts && count != null) {
            chip.text = getString(R.string.search_filter_count, baseLabel, count)
            chip.alpha = if (count > 0 || chip.isChecked) 1f else 0.55f
        } else {
            chip.text = baseLabel
            chip.alpha = 1f
        }
    }

    private fun syncAdapterContent() {
        val currentBinding = _binding ?: return
        val query = currentBinding.searchView.text?.toString().orEmpty()
        val displayList: List<Any> = if (query.isBlank()) {
            if (!hasActiveSearchFilter && latestRecentSearches.isNotEmpty()) {
                buildList(latestRecentSearches.size + 1) {
                    latestRecentSearches.forEach { add(RecentSearchItem(it)) }
                    add(RecentSearchesHeader)
                }
            } else {
                emptyList()
            }
        } else {
            formatResultsForBottomUp(latestSearchResults)
        }

        searchAdapter.updateData(displayList, query)
        if (displayList.isNotEmpty()) {
            currentBinding.recyclerView.scrollToPosition(0)
        }
    }

    private fun setupInsets(rootView: View) {
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { v, windowInsets ->
            val statusBars = windowInsets.getInsets(WindowInsetsCompat.Type.statusBars())
            val horiz = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val isRtl = v.layoutDirection == View.LAYOUT_DIRECTION_RTL
            val leftPad = if (resources.isTablet && !isRtl) 0 else horiz.left
            val rightPad = if (resources.isTablet && isRtl) 0 else horiz.right
            v.updatePadding(top = statusBars.top, left = leftPad, right = rightPad)
            windowInsets
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.bottomSearchContainer) { v, windowInsets ->
            val imeInsets = windowInsets.getInsets(WindowInsetsCompat.Type.ime())
            val systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            val appliedRootMargin = currentRootBottomMargin.coerceAtLeast(0)
            val targetBottom = maxOf(imeInsets.bottom - appliedRootMargin, systemBars.bottom)
            v.updatePadding(bottom = targetBottom)
            windowInsets
        }
    }

    private fun syncAdapterMasterDetailSelection() {
        val highlightEnabled = Preferences.highlightSelectedItem
        searchAdapter.selectedDetailKey =
            if (isMasterDetailActive && highlightEnabled) selectedDetailKey else null
        if (lastHighlightSelectedItem != highlightEnabled) {
            lastHighlightSelectedItem = highlightEnabled
            if (searchAdapter.itemCount > 0) {
                searchAdapter.notifyItemRangeChanged(0, searchAdapter.itemCount)
            }
        }
    }

    private fun setupMasterDetail() {
        if (isTwoPaneLayout) {
            val existingDetail = childFragmentManager.findFragmentByTag(DETAIL_FRAGMENT_TAG)
            binding.detailEmptyText?.isVisible = existingDetail == null
            syncAdapterMasterDetailSelection()
            if (!isMasterDetailActive && existingDetail != null) {
                childFragmentManager.beginTransaction()
                    .remove(existingDetail)
                    .commitAllowingStateLoss()
            }
            observeFoldablePosture()
        } else {
            searchAdapter.selectedDetailKey = null
            // Remove any embedded detail fragment when folding back to a compact screen
            childFragmentManager.findFragmentByTag(DETAIL_FRAGMENT_TAG)?.let { orphan ->
                childFragmentManager.beginTransaction()
                    .remove(orphan)
                    .commitAllowingStateLoss()
            }
        }
    }

    private fun observeFoldablePosture() {
        val twoPaneContainer = _binding?.twoPaneContainer ?: return
        twoPaneContainer.addOnLayoutChangeListener { _, left, _, right, _, oldLeft, _, oldRight, _ ->
            if ((right - left) != (oldRight - oldLeft)) {
                updateTwoPaneGeometry()
            }
        }
        twoPaneContainer.post { updateTwoPaneGeometry() }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            WindowInfoTracker.getOrCreate(requireActivity())
                .windowLayoutInfo(requireActivity())
                .collect { layoutInfo ->
                    latestWindowLayoutInfo = layoutInfo
                    updateTwoPaneGeometry()
                }
        }
    }

    private fun updateTwoPaneGeometry() {
        val container = _binding?.twoPaneContainer ?: return
        val masterPane = _binding?.searchMasterPane ?: return
        val dividerContainer = _binding?.paneDividerContainer ?: return
        val detailContainer = _binding?.detailPaneContainer ?: return

        if (!isMasterDetailActive) {
            dividerContainer.isVisible = false
            detailContainer.isVisible = false
            searchAdapter.selectedDetailKey = null
            if (isAdded) {
                childFragmentManager.findFragmentByTag(DETAIL_FRAGMENT_TAG)?.let { existing ->
                    childFragmentManager.beginTransaction()
                        .remove(existing)
                        .commitAllowingStateLoss()
                }
            }
            if (masterPane.layoutParams.width != ViewGroup.LayoutParams.MATCH_PARENT) {
                masterPane.updateLayoutParams { width = ViewGroup.LayoutParams.MATCH_PARENT }
            }
            return
        }

        dividerContainer.isVisible = true
        detailContainer.isVisible = true
        syncAdapterMasterDetailSelection()

        val containerWidth = container.width
        if (containerWidth <= 0) return

        val ctx = context ?: return
        val minLeftPane = 280.dp(ctx)
        val maxFlatLeftPane = 460.dp(ctx)
        val minRightPane = 280.dp(ctx)
        val defaultDividerWidth = 2.dp(ctx)

        val verticalFold = latestWindowLayoutInfo?.displayFeatures
            ?.filterIsInstance<FoldingFeature>()
            ?.firstOrNull { it.orientation == FoldingFeature.Orientation.VERTICAL }

        val targetLeftWidth: Int
        val targetDividerWidth: Int

        if (verticalFold != null &&
            (verticalFold.isSeparating || verticalFold.state == FoldingFeature.State.HALF_OPENED)
        ) {
            val location = IntArray(2)
            container.getLocationInWindow(location)
            val containerLeftInWindow = location[0]
            val isRtl = container.layoutDirection == View.LAYOUT_DIRECTION_RTL
            val startPaneToFold = if (isRtl) {
                (containerLeftInWindow + containerWidth) - verticalFold.bounds.right
            } else {
                verticalFold.bounds.left - containerLeftInWindow
            }
            val foldWidth = verticalFold.bounds.width().coerceAtLeast(defaultDividerWidth)
            val remainingEndPane = containerWidth - startPaneToFold - foldWidth

            if (startPaneToFold >= minLeftPane && remainingEndPane >= minRightPane) {
                targetLeftWidth = startPaneToFold
                targetDividerWidth = foldWidth
            } else {
                targetLeftWidth = computeResponsiveLeftPaneWidth(
                    containerWidth,
                    minLeftPane,
                    maxFlatLeftPane,
                    minRightPane
                )
                targetDividerWidth = defaultDividerWidth
            }
        } else {
            targetLeftWidth = computeResponsiveLeftPaneWidth(
                containerWidth,
                minLeftPane,
                maxFlatLeftPane,
                minRightPane
            )
            targetDividerWidth = defaultDividerWidth
        }

        if (masterPane.layoutParams.width != targetLeftWidth) {
            masterPane.updateLayoutParams { width = targetLeftWidth }
        }
        if (dividerContainer.layoutParams.width != targetDividerWidth) {
            dividerContainer.updateLayoutParams { width = targetDividerWidth }
        }
    }

    private fun computeResponsiveLeftPaneWidth(
        containerWidth: Int,
        minLeftPane: Int,
        maxFlatLeftPane: Int,
        minRightPane: Int
    ): Int {
        val safeMax = minOf(maxFlatLeftPane, (containerWidth - minRightPane).coerceAtLeast(minLeftPane))
        return (containerWidth * 0.45f).toInt().coerceIn(minLeftPane, safeMax)
    }

    private fun showDetailFragment(fragment: Fragment, key: String) {
        val currentBinding = _binding ?: return
        if (!isMasterDetailActive || !isAdded) return
        hideSoftKeyboard()
        val existing = childFragmentManager.findFragmentByTag(DETAIL_FRAGMENT_TAG)
        if (selectedDetailKey == key && existing != null) {
            currentBinding.detailEmptyText?.isVisible = false
            syncAdapterMasterDetailSelection()
            return
        }
        selectedDetailKey = key
        syncAdapterMasterDetailSelection()
        fragment.arguments = (fragment.arguments ?: Bundle()).apply {
            putBoolean(AbsRecyclerViewFragment.EXTRA_EMBEDDED_DETAIL, true)
        }
        currentBinding.detailEmptyText?.isVisible = false
        childFragmentManager.beginTransaction()
            .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
            .replace(R.id.detailFragmentContainer, fragment, DETAIL_FRAGMENT_TAG)
            .commitAllowingStateLoss()
    }

    /**
     * Reorders section headers so that when displayed in a bottom-to-top RecyclerView
     * (`reverseLayout = true`), each section header appears visually above its items while
     * the top-ranked items sit closest to the bottom search bar.
     */
    private fun formatResultsForBottomUp(results: List<Any>): List<Any> {
        if (results.none { it is String }) return results
        val formatted = ArrayList<Any>(results.size)
        var currentHeader: String? = null
        val currentItems = ArrayList<Any>()

        fun flushSection() {
            if (currentItems.isNotEmpty()) {
                formatted.addAll(currentItems)
                currentItems.clear()
            }
            if (currentHeader != null) {
                formatted.add(currentHeader!!)
                currentHeader = null
            }
        }

        for (item in results) {
            if (item is String) {
                flushSection()
                currentHeader = item
            } else {
                currentItems.add(item)
            }
        }
        flushSection()
        return formatted
    }

    private val adapterDataObserver = object : AdapterDataObserver() {
        override fun onChanged() {
            super.onChanged()
            val isEmpty = searchAdapter.isEmpty
            if (!isEmpty) {
                binding.recyclerView.scheduleLayoutAnimation()
            }
            updateEmptyState()
        }
    }

    private fun updateEmptyState() {
        val currentBinding = _binding ?: return
        val isEmpty = searchAdapter.isEmpty
        val hasQuery = !currentBinding.searchView.text.isNullOrBlank()
        currentBinding.empty.isVisible = isEmpty
        if (isEmpty) {
            currentBinding.empty.setText(
                if (hasQuery) R.string.no_results else R.string.search_hint
            )
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupRecyclerView() {
        searchAdapter = SearchAdapter(requireActivity(), emptyList(), binding.recyclerView, 0, this).apply {
            registerAdapterDataObserver(adapterDataObserver)
        }
        binding.recyclerView.apply {
            layoutAnimation = AnimationUtils.loadLayoutAnimation(context, R.anim.layout_animation_rise_up)
                .apply { animation.duration = resources.getInteger(R.integer.short_anim_time).toLong() }
            layoutManager = LinearLayoutManager(activity, LinearLayoutManager.VERTICAL, true).apply {
                stackFromEnd = false
            }
            adapter = searchAdapter
            addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                    if (newState == RecyclerView.SCROLL_STATE_DRAGGING) {
                        hideSoftKeyboard()
                    }
                }
            })
        }
    }

    override fun scrollToTop() {
        _binding?.recyclerView?.scrollToPosition(0)
        _binding?.searchView?.focusAndShowKeyboard()
    }

    override fun onClick(view: View) {
        view.performHapticFeedback()
        when (view) {
            binding.backButton -> {
                hideSoftKeyboard()
                findNavController().navigateUp()
            }
            binding.voiceSearch -> startVoiceSearch()
            binding.clearText -> {
                binding.searchView.text?.clear()
                binding.searchView.focusAndShowKeyboard()
            }
        }
    }

    override fun onCheckedChanged(group: ChipGroup, checkedIds: MutableList<Int>) {
        group.performHapticFeedback()
        val searchMode = when {
            checkedIds.isNotEmpty() -> SearchQuery.FilterMode.entries.firstOrNull { it.chipId == checkedIds.single() }
            else -> null
        }
        updateFilterChipBadges(viewModel.filterCounts.value)
        viewModel.updateQuery(mode = searchMode)
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {}

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        return when (menuItem.itemId) {
            android.R.id.home -> {
                findNavController().navigateUp()
                true
            }

            else -> false
        }
    }

    override fun recentSearchClick(query: String) {
        view?.performHapticFeedback()
        binding.searchView.setText(query, TextView.BufferType.EDITABLE)
        binding.searchView.setSelection(query.length)
        viewModel.saveRecentSearch(query)
    }

    override fun recentSearchRemove(query: String) {
        view?.performHapticFeedback()
        viewModel.removeRecentSearch(query)
    }

    override fun clearRecentSearches() {
        view?.performHapticFeedback()
        viewModel.clearRecentSearches()
    }

    override fun songClick(song: Song, results: List<Any>) {
        viewModel.saveRecentSearch(_binding?.searchView?.text?.toString())
        viewModel.songClick(song, results)
    }

    override fun songMenuItemClick(song: Song, menuItem: MenuItem): Boolean {
        return song.onSongMenu(this, menuItem, false)
    }

    override fun albumClick(album: Album, sharedElements: Array<Pair<View, String>>) {
        viewModel.saveRecentSearch(_binding?.searchView?.text?.toString())
        val key = SearchAdapter.detailKeyFor(album) ?: "album_${album.id}"
        if (isMasterDetailActive) {
            view?.performHapticFeedback()
            val detailFragment = AlbumDetailFragment().apply {
                arguments = albumDetailArgs(album.id)
            }
            showDetailFragment(detailFragment, key)
            return
        }
        findNavController().navigate(
            R.id.nav_album_detail,
            albumDetailArgs(album.id),
            null,
            sharedElements.asFragmentExtras()
        )
    }

    override fun albumMenuItemClick(
        album: Album,
        menuItem: MenuItem,
        sharedElements: Array<Pair<View, String>>
    ): Boolean {
        return album.onAlbumMenu(this, menuItem)
    }

    override fun artistClick(artist: Artist, sharedElements: Array<Pair<View, String>>) {
        viewModel.saveRecentSearch(_binding?.searchView?.text?.toString())
        val key = SearchAdapter.detailKeyFor(artist) ?: "artist_${artist.id}_${artist.name}"
        if (isMasterDetailActive) {
            view?.performHapticFeedback()
            val detailFragment = ArtistDetailFragment().apply {
                arguments = artistDetailArgs(artist)
            }
            showDetailFragment(detailFragment, key)
            return
        }
        findNavController().navigate(
            R.id.nav_artist_detail,
            artistDetailArgs(artist),
            null,
            sharedElements.asFragmentExtras()
        )
    }

    override fun artistMenuItemClick(
        artist: Artist,
        menuItem: MenuItem,
        sharedElements: Array<Pair<View, String>>
    ): Boolean {
        return artist.onArtistMenu(this, menuItem)
    }

    override fun playlistClick(playlist: PlaylistWithSongs) {
        viewModel.saveRecentSearch(_binding?.searchView?.text?.toString())
        val key = SearchAdapter.detailKeyFor(playlist) ?: "playlist_${playlist.playlistEntity.playListId}"
        if (isMasterDetailActive) {
            view?.performHapticFeedback()
            val detailFragment = PlaylistDetailFragment().apply {
                arguments = playlistDetailArgs(playlist.playlistEntity.playListId)
            }
            showDetailFragment(detailFragment, key)
            return
        }
        findNavController().navigate(R.id.nav_playlist_detail, playlistDetailArgs(playlist.playlistEntity.playListId))
    }

    override fun playlistMenuItemClick(playlist: PlaylistWithSongs, menuItem: MenuItem): Boolean {
        return playlist.onPlaylistMenu(this, menuItem)
    }

    override fun onMultipleItemAction(menuItem: MenuItem, selection: List<Song>) {
        selection.onSongsMenu(this, menuItem)
    }

    override fun genreClick(genre: Genre) {
        viewModel.saveRecentSearch(_binding?.searchView?.text?.toString())
        val key = SearchAdapter.detailKeyFor(genre) ?: "genre_${genre.id}_${genre.name}"
        if (isMasterDetailActive) {
            view?.performHapticFeedback()
            val detailFragment = GenreDetailFragment().apply {
                arguments = genreDetailArgs(genre)
            }
            showDetailFragment(detailFragment, key)
            return
        }
        findNavController().navigate(R.id.nav_genre_detail, genreDetailArgs(genre))
    }

    private fun search(query: String?) {
        if (query == null) return
        TransitionManager.beginDelayedTransition(binding.bottomSearchCard)
        binding.voiceSearch.isGone = query.isNotEmpty()
        binding.clearText.isVisible = query.isNotEmpty()
        viewModel.updateQuery(query = query)
        if (query.isBlank()) {
            syncAdapterContent()
        }
        updateEmptyState()
    }

    private fun startVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.search_hint))
        }
        try {
            voiceSearchLauncher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            e.printStackTrace()
            showToast(R.string.speech_not_supported)
        }
    }

    private fun hideSoftKeyboard() {
        activity?.hideSoftKeyboard()
        _binding?.searchView?.clearFocus()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        selectedDetailKey?.let { outState.putString(STATE_SELECTED_DETAIL_KEY, it) }
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        viewModel.refresh()
    }

    override fun onDestroyView() {
        hideSoftKeyboard()
        super.onDestroyView()
        searchAdapter.unregisterAdapterDataObserver(adapterDataObserver)
        binding.searchView.setOnKeyListener(null)
        _binding = null
    }

    override fun onResume() {
        super.onResume()
        syncAdapterMasterDetailSelection()
        updateTwoPaneGeometry()
    }

    override fun onPause() {
        super.onPause()
        searchAdapter.actionMode?.finish()
    }

    companion object {
        const val MODE = "mode"
        const val QUERY = "query"
        private const val FILTER = "filter"
        private const val DETAIL_FRAGMENT_TAG = "search_detail_pane"
        private const val STATE_SELECTED_DETAIL_KEY = "state_selected_detail_key"
    }
}
