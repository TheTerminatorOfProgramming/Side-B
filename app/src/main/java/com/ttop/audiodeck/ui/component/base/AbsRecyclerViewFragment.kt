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

import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.os.Bundle
import android.text.Html
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.core.graphics.BlendModeColorFilterCompat
import androidx.core.graphics.BlendModeCompat.SRC_IN
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.ttop.audiodeck.R
import com.ttop.audiodeck.databinding.FragmentMainRecyclerBinding
import com.ttop.audiodeck.ui.dialogs.playlists.ImportPlaylistDialog
import com.ttop.audiodeck.extensions.createAudioDeckBalloon
import com.ttop.audiodeck.extensions.dp
import com.ttop.audiodeck.extensions.dpToPixel
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.extensions.resources.iconTint
import com.ttop.audiodeck.extensions.resources.onVerticalScroll
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.setSupportActionBar
import com.ttop.audiodeck.extensions.topLevelTransition
import com.ttop.audiodeck.extensions.whichFragment
import com.ttop.audiodeck.ui.screen.other.ShuffleModeFragment
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.core.model.MediaEvent
import com.ttop.audiodeck.ui.IScrollHelper
import com.ttop.audiodeck.util.INDEX_PREVIEW
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import java.util.Locale

abstract class AbsRecyclerViewFragment<A : RecyclerView.Adapter<*>, LM : RecyclerView.LayoutManager> :
    AbsMainActivityFragment(R.layout.fragment_main_recycler), IScrollHelper, SharedPreferences.OnSharedPreferenceChangeListener {

    private var _binding: FragmentMainRecyclerBinding? = null
    private val binding get() = _binding!!

    protected var adapter: A? = null
    protected var layoutManager: LM? = null

    val toolbar: Toolbar get() = binding.appBarLayout.toolbar
    val shuffleButton: FloatingActionButton get() = binding.shuffleButton

    abstract val isShuffleVisible: Boolean
    abstract val titleRes: Int

    protected val sharedPreferences: SharedPreferences by inject()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applyWindowInsetsFromView(view)

        _binding = FragmentMainRecyclerBinding.bind(view)

        topLevelTransition(view)
        setSupportActionBar(toolbar)

        initLayoutManager()
        initAdapter()
//        checkForMargins()
        setUpRecyclerView()
        setupToolbar()

        binding.shuffleButton.backgroundTintList = ColorStateList.valueOf(requireContext().primaryColor())

        binding.shuffleButton.iconTint(requireContext().surfaceColor())
        // Add listeners when shuffle is visible
        if (isShuffleVisible) {
            binding.recyclerView.onVerticalScroll(
                viewLifecycleOwner,
                onScrollDown = {
                    binding.shuffleButton.hide()
                               },
                onScrollUp = {
                    binding.shuffleButton.show()
                }
            )
            binding.shuffleButton.apply {
                setOnClickListener {
                    onShuffleClicked()
                }
                setOnLongClickListener {
                    onShuffleLongClick()
                }
            }
        } else {
            binding.shuffleButton.isVisible = false
        }

        libraryViewModel.getFabMargin().observe(viewLifecycleOwner) {
            binding.shuffleButton.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                bottomMargin = it
            }
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.mediaEvent.collect {
                if (it == MediaEvent.PlaybackStarted) {
                    whichFragment<DialogFragment>("SHUFFLE_MODE")
                        ?.dismissAllowingStateLoss()
                }
            }
        }

        launchAndRepeatWithViewLifecycle {
            playerViewModel.playingQueueFlow.collect {
                checkForMargins()
            }
        }

        binding.appBarLayout.pinWhenScrolled()

        binding.appBarLayout.setBackgroundColor(surfaceColor())
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        when (key) {
            INDEX_PREVIEW -> binding.recyclerView.setPreviewVisibility(Preferences.isIndexPreviewShown)
        }
    }

    override fun onStart() {
        super.onStart()
        _binding?.shuffleButton?.doOnLayout {
            viewLifecycleOwner.lifecycleScope.launch {
                delay(1000)
                val balloon = createAudioDeckBalloon("shuffle_button_tip") {
                    setDismissWhenClicked(true)
                    setText(getString(R.string.shuffle_button_tip))
                }
                _binding?.shuffleButton?.let {
                    if (it.isVisible && balloon?.isShowing == false) {
                        balloon.showAlignTop(it, yOff = (-8).dp(resources))
                    }
                }
            }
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

    private fun setupToolbar() {
        toolbar.setNavigationOnClickListener {
            findNavController().navigate(R.id.nav_search)
        }
        val appName = resources.getString(titleRes)
        val title = appName.uppercase(Locale.getDefault())
        binding.appBarLayout.title = Html.fromHtml("<b>$title</b>", 0)

        binding.appBarLayout.toolbar.setTitleTextColor(requireContext().primaryColor())

        binding.appBarLayout.toolbar.setNavigationIconTint(requireContext().primaryColor())
    }

    private fun setUpRecyclerView() {
        binding.recyclerView.apply {
            layoutManager = this@AbsRecyclerViewFragment.layoutManager
            adapter = this@AbsRecyclerViewFragment.adapter
            setPreviewVisibility(Preferences.isIndexPreviewShown)
        }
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

    private fun getEmojiByUnicode(unicode: Int): String {
        return String(Character.toChars(unicode))
    }

    private fun checkIsEmpty() {
        binding.emptyText.setText(emptyMessageRes)
        binding.empty.isVisible = adapter!!.itemCount == 0
    }

    private fun checkForMargins() {
        checkForMargins(binding.recyclerView)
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
        binding.appBarLayout.setExpanded(true, true)
    }

    override fun onPrepareMenu(menu: Menu) {
        toolbar.overflowIcon?.colorFilter =
            BlendModeColorFilterCompat.createBlendModeColorFilterCompat(
                requireContext().primaryColor(),
                SRC_IN)

        val yourdrawable = menu.findItem(R.id.action_scan).icon
        yourdrawable!!.mutate()
        yourdrawable.colorFilter = BlendModeColorFilterCompat.createBlendModeColorFilterCompat(
            requireContext().primaryColor(),
            SRC_IN
        )
    }

    override fun onCreateMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.menu_library, menu)
    }

    override fun onMenuItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_scan -> mainActivity.scanAllPaths()
            R.id.action_import_playlist -> ImportPlaylistDialog().show(
                childFragmentManager,
                "IMPORT_PLAYLIST"
            )
            R.id.action_toggle_index -> {
                Preferences.isIndexVisible = !Preferences.isIndexVisible
                if (Preferences.isIndexVisible) {
                    if (resources.isTablet) {
                        recyclerView.updatePadding(right = dpToPixel(50f).toInt())
                    }else {
                        recyclerView.updatePadding(right = dpToPixel(30f).toInt())
                    }

                    recyclerView.setIndexBarVisibility(true)
                    item.icon =
                        ContextCompat.getDrawable(requireContext(), R.drawable.ic_toggle_off_24dp)

                    val yourdrawable1 = item.icon
                    yourdrawable1!!.mutate()
                    yourdrawable1.colorFilter =
                        BlendModeColorFilterCompat.createBlendModeColorFilterCompat(
                            requireContext().primaryColor(),
                            SRC_IN
                        )
                } else {
                    recyclerView.updatePadding(right = 0)
                    recyclerView.setIndexBarVisibility(false)
                    item.icon =
                        ContextCompat.getDrawable(requireContext(), R.drawable.ic_toggle_on_24dp)

                    val yourdrawable1 = item.icon
                    yourdrawable1!!.mutate()
                    yourdrawable1.colorFilter =
                        BlendModeColorFilterCompat.createBlendModeColorFilterCompat(
                            requireContext().primaryColor(),
                            SRC_IN
                        )
                }
                view?.performHapticFeedback()
            }
        }
        return false
    }

    override fun onResume() {
        super.onResume()
        checkForMargins()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onPause() {
        super.onPause()
        (adapter as? AbsMultiSelectAdapter<*, *>)?.actionMode?.finish()
    }
}