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
import android.text.Html
import android.view.*
import androidx.annotation.StringRes
import androidx.appcompat.widget.PopupMenu
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.core.graphics.BlendModeColorFilterCompat
import androidx.core.graphics.BlendModeCompat.SRC_IN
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
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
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
import com.ttop.audiodeck.util.INDEX_PREVIEW
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.ttop.audiodeck.libraries.fastscroll.FastScroller
import org.koin.android.ext.android.inject
import java.util.Locale

abstract class AbsRecyclerViewFragment<A : RecyclerView.Adapter<*>, LM : RecyclerView.LayoutManager> :
    AbsMainActivityFragment(R.layout.fragment_main_recycler), IScrollHelper,
    SharedPreferences.OnSharedPreferenceChangeListener, MenuProvider {

    private var _binding: FragmentMainRecyclerBinding? = null
    private val binding get() = _binding!!

    protected var adapter: A? = null
    protected var layoutManager: LM? = null

    //val toolbar: Toolbar get() = binding.appBarLayout.toolbar

    lateinit var popup: PopupMenu

    abstract val isShuffleVisible: Boolean
    abstract val titleRes: Int

    protected val sharedPreferences: SharedPreferences by inject()

    var isAllFabsVisible: Boolean? = null

    @SuppressLint("ClickableViewAccessibility")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val menuHost: MenuHost = requireActivity()
        menuHost.addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.STARTED)
        applyWindowInsetsFromView(view)

        _binding = FragmentMainRecyclerBinding.bind(view)

        topLevelTransition(view)
        //setSupportActionBar(toolbar)

        initLayoutManager()
        initAdapter()
        checkForMargins()
        setUpRecyclerView()
        setupToolbar()


        libraryViewModel.getFabMargin().observe(viewLifecycleOwner) {
            binding.mainFab.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                bottomMargin = it.totalMargin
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
            playerViewModel.queueFlow.collect {
                checkForMargins()
            }
        }

        setupAlphabetIndexSize()


        binding.scanFab.visibility = View.GONE
        binding.queueFab.visibility = View.GONE
        binding.shuffleFab.visibility = View.GONE
        isAllFabsVisible = false
        binding.mainFab.shrink()


        val gestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                binding.mainFab.performHapticFeedback()

                popup = PopupMenu(view.context, binding.mainFab)

                // Use the MenuProvider to populate the PopupMenu's internal menu
                onCreateMenu(popup.menu, popup.menuInflater)

                // Link the selection logic
                popup.setOnMenuItemClickListener { item ->
                    onMenuItemSelected(item)
                }

                if (Preferences.useFastScroller) {
                    popup.menu.removeItem(R.id.action_toggle_index)
                }

                popup.show()

                return true
            }

            override fun onDoubleTap(e: MotionEvent): Boolean {
                binding.mainFab.performHapticFeedback()
                isAllFabsVisible = if (!isAllFabsVisible!!) {
                    binding.scanFab.show()
                    binding.queueFab.show()
                    binding.shuffleFab.show()
                    binding.mainFab.extend()
                    true
                } else {
                    binding.scanFab.hide()
                    binding.queueFab.hide()
                    binding.shuffleFab.hide()
                    binding.mainFab.shrink()
                    false
                }
                return true
            }
        })

        binding.mainFab.setOnTouchListener { _, event ->
            gestureDetector.onTouchEvent(event)
        }

        binding.mainFab.setOnLongClickListener {
            onShuffleLongClick()
            true
        }

        binding.shuffleFab.setOnClickListener {
            binding.shuffleFab.performHapticFeedback()

            binding.scanFab.hide()
            binding.queueFab.hide()
            binding.shuffleFab.hide()
            binding.mainFab.shrink()

            onShuffleClicked()
        }

        binding.queueFab.setOnClickListener {
            binding.queueFab.performHapticFeedback()

            binding.scanFab.hide()
            binding.queueFab.hide()
            binding.shuffleFab.hide()
            binding.mainFab.shrink()

            findNavController().navigate(R.id.nav_queue)
        }

        binding.scanFab.setOnClickListener{
            binding.scanFab.performHapticFeedback()

            binding.scanFab.hide()
            binding.queueFab.hide()
            binding.shuffleFab.hide()
            binding.mainFab.shrink()

            libraryViewModel.scanAllPaths(requireContext()).observe(requireActivity()) {
                showToast(R.string.scan_finished)
            }
        }

        binding.mainFab.backgroundTintList = ColorStateList.valueOf(requireContext().primaryColor())
        binding.mainFab.iconTint = ColorStateList.valueOf(requireContext().surfaceColor())

        binding.shuffleFab.backgroundTintList = ColorStateList.valueOf(requireContext().primaryColor())
        binding.shuffleFab.iconTint(requireContext().surfaceColor())

        binding.queueFab.backgroundTintList = ColorStateList.valueOf(requireContext().primaryColor())
        binding.queueFab.iconTint(requireContext().surfaceColor())

        binding.scanFab.backgroundTintList = ColorStateList.valueOf(requireContext().primaryColor())
        binding.scanFab.iconTint(requireContext().surfaceColor())

        ViewCompat.setOnApplyWindowInsetsListener(view) { v, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.statusBars())
            // Apply the status bar height as top padding
            v.updatePadding(top = insets.top)
            windowInsets
        }
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        when (key) {
            INDEX_PREVIEW  -> binding.recyclerView.setPreviewVisibility(Preferences.isIndexPreviewShown)
        }
    }

    fun setupAlphabetIndexSize(){
        recyclerView.setIndexTextSize = Preferences.alphabetFontSize(requireContext())
    }

    override fun onStart() {
        super.onStart()
        _binding?.shuffleFab?.doOnLayout {
            viewLifecycleOwner.lifecycleScope.launch {
                delay(1000)
                val balloon = createAudioDeckBalloon("shuffle_button_tip") {
                    setDismissWhenClicked(true)
                    setText(getString(R.string.shuffle_button_tip))
                }
                _binding?.shuffleFab?.let {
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
//        toolbar.setNavigationOnClickListener {
//            mainActivity.finishAndRemoveTask()
//        }
//
//        val appName = resources.getString(titleRes)
//        val title = appName.uppercase(Locale.getDefault())
//        binding.appBarLayout.title = Html.fromHtml("<b>$title</b>", 0)
    }

    private fun setUpRecyclerView() {
        binding.recyclerView.apply {
            layoutManager = this@AbsRecyclerViewFragment.layoutManager
            adapter = this@AbsRecyclerViewFragment.adapter
            setPreviewVisibility(Preferences.isIndexPreviewShown)
            if (Preferences.useFastScroller) {
                createFastScroller(this)
            }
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
    }

//    override fun onPrepareMenu(menu: Menu) {
//        toolbar.overflowIcon?.colorFilter =
//            BlendModeColorFilterCompat.createBlendModeColorFilterCompat(
//                requireContext().primaryColor(),
//                SRC_IN)
//    }

    override fun onCreateMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.menu_library, menu)

        if (Preferences.useFastScroller) {
            menu.removeItem(R.id.action_toggle_index)
        }
    }

    override fun onMenuItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_import_playlist -> ImportPlaylistDialog().show(childFragmentManager, "IMPORT_PLAYLIST")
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
        _binding?.recyclerView?.layoutManager = null
        _binding?.recyclerView?.adapter = null
        _binding = null
        super.onDestroyView()
        layoutManager = null
        adapter = null
    }

    override fun onPause() {
        super.onPause()
        (adapter as? AbsMultiSelectAdapter<*, *>)?.actionMode?.finish()
    }
}