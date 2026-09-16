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

import android.Manifest.permission.READ_MEDIA_IMAGES
import android.annotation.SuppressLint
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.GestureDetector
import android.view.GestureDetector.SimpleOnGestureListener
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.widget.TooltipCompat
import androidx.core.animation.doOnEnd
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.forEach
import androidx.core.view.get
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.core.view.size
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.commit
import androidx.media3.session.MediaController
import androidx.navigation.findNavController
import androidx.navigation.fragment.NavHostFragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetBehavior.BottomSheetCallback
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_COLLAPSED
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_HIDDEN
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_SETTLING
import com.google.android.material.bottomsheet.BottomSheetBehavior.from
import com.google.android.material.button.MaterialButton
import com.google.android.material.navigation.NavigationBarView
import com.google.android.material.navigationrail.NavigationRailView
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.MediaControllerOwner
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.CategoryInfo
import com.ttop.audiodeck.core.model.LibraryMargin
import com.ttop.audiodeck.core.model.theme.NowPlayingScreen
import com.ttop.audiodeck.databinding.SlidingMusicPanelLayoutBinding
import com.ttop.audiodeck.extensions.EXTRA_IS_PERMISSION_REQUEST
import com.ttop.audiodeck.extensions.applyWindowInsets
import com.ttop.audiodeck.extensions.currentFragment
import com.ttop.audiodeck.extensions.dip
import com.ttop.audiodeck.extensions.getBottomInsets
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.extensions.resources.hide
import com.ttop.audiodeck.extensions.resources.isColorLight
import com.ttop.audiodeck.extensions.resources.peekHeightAnimate
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.show
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.resources.toColorStateList
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.extensions.whichFragment
import com.ttop.audiodeck.ui.IBackConsumer
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
import com.ttop.audiodeck.ui.screen.onboard.OnboardActivity
import com.ttop.audiodeck.ui.screen.other.MiniPlayerFragment
import com.ttop.audiodeck.ui.screen.other.RailSwipeListener
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.screen.player.styles.classicstyle.ClassicPlayerFragment
import com.ttop.audiodeck.ui.screen.player.styles.fullstyle.FullPlayerFragment
import com.ttop.audiodeck.ui.screen.player.styles.compactstyle.CompactPlayerFragment
import com.ttop.audiodeck.ui.screen.player.styles.simplestyle.SimplePlayerFragment
import com.ttop.audiodeck.util.CAROUSEL_EFFECT
import com.ttop.audiodeck.util.LIBRARY_CATEGORIES
import com.ttop.audiodeck.util.NAV_RAIL_GESTURES
import com.ttop.audiodeck.util.NOW_PLAYING_SCREEN
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.ROTATION_LOCK
import com.ttop.audiodeck.util.ROUND_ARTWORK
import com.ttop.audiodeck.util.USE_FOLDER_ART
import org.koin.androidx.viewmodel.ext.android.viewModel


/**
 * @author Christians M. A. (mardous)
 */
abstract class AbsSlidingMusicPanelActivity : AbsBaseActivity(),
    MediaController.Listener, SharedPreferences.OnSharedPreferenceChangeListener {

    protected lateinit var binding: SlidingMusicPanelLayoutBinding

    protected val mediaControllerOwner by lazy { MediaControllerOwner(this, this) }

    protected val libraryViewModel: LibraryViewModel by viewModel()
    protected val playerViewModel: PlayerViewModel by viewModel()
    protected val lyricsViewModel: LyricsViewModel by viewModel()

    private lateinit var bottomSheetBehavior: BottomSheetBehavior<FrameLayout>
    private lateinit var nowPlayingScreen: NowPlayingScreen

    private var miniPlayerFragment: MiniPlayerFragment? = null
    private var windowInsets: WindowInsetsCompat? = null

    val navigationView: NavigationBarView
        get() = binding.navigationView
    val slidingPanel: FrameLayout
        get() = binding.sheetView

    private var playerFragment: AbsPlayerFragment? = null
    private var paletteColor: Int = 0

    var panelState: Int
        get() = bottomSheetBehavior.state
        set(value) { bottomSheetBehavior.state = value }
    private var panelStateBefore: Int? = null
    private var panelStateCurrent: Int? = null

    val isBottomNavVisible: Boolean
        get() = navigationView.isVisible

    val isBottomSheetHidden: Boolean
        get() = panelState == STATE_COLLAPSED && bottomSheetBehavior.peekHeight == 0

    /**
     * Set while a destination is holding the sheet down.
     * Queue changes must not slide the mini player back in until the next destination.
     */
    private var isHiddenByDestination = false

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if (handleBackPress()) {
                return
            }
            val navHostFragment = whichFragment<NavHostFragment>(R.id.fragment_container)
            val currentFragment = navHostFragment.currentFragment()
            if (currentFragment is IBackConsumer && currentFragment.handleBackPress()) {
                return
            }
            if (!navHostFragment.navController.navigateUp()) {
                finish()
            }
        }
    }

    private var gestureDetector: GestureDetector? = null

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!hasPermissions()) {
            startActivity(
                Intent(this, OnboardActivity::class.java)
                    .putExtra(EXTRA_IS_PERMISSION_REQUEST, Preferences.onboardShown)
            )
            finish()
        }else {
            if (Preferences.rerunOnboard) {
                if (checkPostUpdateStatus()) {
                    Preferences.onboardShown = false
                    startActivity(
                        Intent(this, OnboardActivity::class.java)
                            .putExtra(EXTRA_IS_PERMISSION_REQUEST, Preferences.onboardShown)
                    )
                    finish()
                }
            }
        }

        binding = SlidingMusicPanelLayoutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.sheetView) { _, insets ->
            insets.also { windowInsets = it }
        }

        chooseFragmentForTheme()
        setupNavigationView()
        setupSlidingUpPanel()
        setupBottomSheet()

        launchAndRepeatWithViewLifecycle {
            playerViewModel.colorSchemeFlow.collect { scheme ->
                paletteColor = scheme.surfaceColor
                onPaletteColorChanged()
                binding.sheetView.backgroundTintList = surfaceColor().toColorStateList()
            }
        }

        launchAndRepeatWithViewLifecycle {
            playerViewModel.queueFlow.collect { queue ->
                if (!isHiddenByDestination) {
                    hideBottomSheet(queue.isEmpty())
                }

                if (queue.isEmpty()) {
                    collapsePanel()
                }
            }
        }

        launchAndRepeatWithViewLifecycle {
            playerViewModel.currentSongFlow.collect { currentSong ->
                lyricsViewModel.updateSong(currentSong)
            }
        }

        launchAndRepeatWithViewLifecycle {
            mediaControllerOwner.isConnected.collect { event ->
                val isConnected = event.getContentIfNotConsumed()
                if (isConnected == true) {
                    mediaControllerOwner.get()?.let { onConnected(it) }
                }
            }
        }

        if (navigationView is NavigationRailView) {
            val navigationRail = findViewById<NavigationRailView>(R.id.navigationView)
            val headerView = navigationRail.headerView
            val toggleButton = headerView?.findViewById<MaterialButton>(R.id.btnToggleRail)

            if (Preferences.navRailExpandGestures) {
                headerView?.visibility = View.GONE

                gestureDetector = GestureDetector(this, RailSwipeListener(navigationRail))

                navigationRail.setOnTouchListener { _, event ->
                    gestureDetector!!.onTouchEvent(event)
                }
            } else {
                toggleButton?.setOnClickListener { view ->
                    view.performHapticFeedback()

                    Preferences.navRailExpanded = !Preferences.navRailExpanded
                    if (Preferences.navRailExpanded) {
                        toggleButton.icon =
                            ContextCompat.getDrawable(this, R.drawable.ic_chevron_left_24dp)
                        navigationRail.labelVisibilityMode =
                            NavigationRailView.LABEL_VISIBILITY_LABELED
                        toggleButton.text = ContextCompat.getString(this, R.string.collapse)
                        navigationRail.expand()
                    } else {
                        toggleButton.icon =
                            ContextCompat.getDrawable(this, R.drawable.ic_chevron_right_24dp)
                        navigationRail.labelVisibilityMode =
                            NavigationRailView.LABEL_VISIBILITY_SELECTED
                        toggleButton.text = ""
                        navigationRail.collapse()
                    }
                }
            }

            if (Preferences.navRailExpanded) {
                navigationRail.expand()
                if (!Preferences.navRailExpandGestures) {
                    toggleButton?.icon =
                        ContextCompat.getDrawable(this, R.drawable.ic_chevron_left_24dp)
                    navigationRail.labelVisibilityMode =
                        NavigationRailView.LABEL_VISIBILITY_LABELED
                    toggleButton?.text = ContextCompat.getString(this, R.string.collapse)
                }
            }else {
                navigationRail.collapse()
                if (!Preferences.navRailExpandGestures) {
                    toggleButton?.icon =
                        ContextCompat.getDrawable(this, R.drawable.ic_chevron_right_24dp)
                    navigationRail.labelVisibilityMode =
                        NavigationRailView.LABEL_VISIBILITY_SELECTED
                }
            }
        }

        mediaControllerOwner.attachTo(this)
        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
    }

    protected open fun onConnected(controller: MediaController) {
        mediaControllerOwner.addPlayerListener(playerViewModel, lifecycle)
        playerViewModel.setMediaController(controller)
    }

    override fun onDisconnected(controller: MediaController) {
        playerViewModel.setMediaController(null)
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        if (playerViewModel.queue.isEmpty() || savedInstanceState.getBoolean(BOTTOM_SHEET_HIDDEN)) {
            hideBottomSheet(true)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(BOTTOM_SHEET_HIDDEN, isBottomSheetHidden)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onResume() {
        super.onResume()
        Preferences.registerOnSharedPreferenceChangeListener(this)
        if (bottomSheetBehavior.state == STATE_EXPANDED) {
            setMiniPlayerAlphaProgress(1f)
        }
        miniPlayerFragment?.setUpProgressStyle()
    }

    override fun onPause() {
        super.onPause()
        Preferences.unregisterOnSharedPreferenceChangeListener(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        clearNavigationViewGestures()
        bottomSheetBehavior.removeBottomSheetCallback(bottomSheetCallback)
        miniPlayerFragment = null
        playerFragment = null
        gestureDetector = null
    }

    private fun setupNavigationView() {
        if (navigationView is NavigationRailView) {
            navigationView.applyWindowInsets(left = true, top = true)
        }
    }

    private fun setupBottomSheet() {
        bottomSheetBehavior = from(binding.sheetView)
        bottomSheetBehavior.addBottomSheetCallback(bottomSheetCallback)
        bottomSheetBehavior.significantVelocityThreshold = 300
        setMiniPlayerAlphaProgress(0F)
    }

    private fun setupSlidingUpPanel() {
        binding.sheetView.viewTreeObserver.addOnGlobalLayoutListener(object :
            ViewTreeObserver.OnGlobalLayoutListener {
            override fun onGlobalLayout() {
                binding.sheetView.viewTreeObserver.removeOnGlobalLayoutListener(this)
                if (nowPlayingScreen == NowPlayingScreen.Compact  ||  nowPlayingScreen == NowPlayingScreen.Simple) {
                    slidingPanel.updateLayoutParams<ViewGroup.LayoutParams> {
                        height = ViewGroup.LayoutParams.WRAP_CONTENT
                    }
                }
                when (panelState) {
                    STATE_EXPANDED -> onPanelExpanded()
                    STATE_COLLAPSED -> onPanelCollapsed()
                }
            }
        })
    }

    /**
     * @param hideBottomSheet `true` hides the sheet. `null` lets the queue decide
     */
    fun setBottomNavVisibility(
        visible: Boolean,
        animate: Boolean = false,
        hideBottomSheet: Boolean? = null,
    ) {
        isHiddenByDestination = (hideBottomSheet == true)
        val hide = hideBottomSheet ?: playerViewModel.queue.isEmpty()
        val isBottomNavView = (navigationView is BottomNavigationView)
        if (visible xor navigationView.isVisible) {
            val mAnimate = animate && isBottomNavView && panelState == STATE_COLLAPSED
            if (mAnimate) {
                if (visible) {
                    navigationView.bringToFront()
                    navigationView.show()
                } else {
                    navigationView.hide()
                }
            } else {
                navigationView.isVisible = visible
                if (visible && isBottomNavView && panelState != STATE_EXPANDED) {
                    navigationView.bringToFront()
                }
            }
        }
        hideBottomSheet(
            hide = hide,
            animate = animate,
            isBottomNavVisible = visible && navigationView is BottomNavigationView
        )
    }

    private fun hideBottomSheet(
        hide: Boolean,
        animate: Boolean = false,
        isBottomNavVisible: Boolean = navigationView.isVisible && navigationView is BottomNavigationView
    ) {
        val miniPlayerHeight = dip(R.dimen.mini_player_height)
        val bottomNavHeight = dip(R.dimen.bottom_nav_height)

        val bottomInsets = windowInsets.getBottomInsets(this)
        val heightOfBar =  bottomInsets + miniPlayerHeight
        val heightOfBarWithTabs = heightOfBar + bottomNavHeight

        if (hide) {
            bottomSheetBehavior.peekHeight = (-bottomInsets).coerceAtLeast(0)
            panelState = STATE_COLLAPSED

            libraryViewModel.setLibraryMargins(
                fabBottomMargin = LibraryMargin(
                    margin = miniPlayerHeight,
                    additionalSpace = dip(R.dimen.fab_margin_top_left_right),
                    bottomInsets = windowInsets.getBottomInsets(this)
                ),
                bottomSheetMargin = LibraryMargin(
                    margin = miniPlayerHeight,
                    bottomInsets = windowInsets.getBottomInsets(this)
                )
            )
        } else {
            if (playerViewModel.queue.isNotEmpty()) {
                slidingPanel.elevation = 0f
                navigationView.elevation = 5f
                if (isBottomNavVisible) {
                    if (animate) {
                        bottomSheetBehavior.peekHeightAnimate(heightOfBarWithTabs)
                    } else {
                        bottomSheetBehavior.peekHeight = heightOfBarWithTabs
                    }
                    libraryViewModel.setLibraryMargins(
                        fabBottomMargin = LibraryMargin(
                            margin = miniPlayerHeight,
                            additionalSpace = dip(R.dimen.fab_margin_top_left_right),
                            bottomInsets = windowInsets.getBottomInsets(this)
                        ),
                        bottomSheetMargin = LibraryMargin(
                            margin = miniPlayerHeight,
                            bottomInsets = windowInsets.getBottomInsets(this)
                        )
                    )
                } else {
                    if (animate) {
                        bottomSheetBehavior.peekHeightAnimate(heightOfBar).doOnEnd {
                            slidingPanel.bringToFront()
                        }
                    } else {
                        bottomSheetBehavior.peekHeight = heightOfBar
                        slidingPanel.bringToFront()
                    }
                    libraryViewModel.setLibraryMargins(
                        fabBottomMargin = LibraryMargin(
                            margin = miniPlayerHeight,
                            additionalSpace = dip(R.dimen.fab_margin_top_left_right),
                            bottomInsets = windowInsets.getBottomInsets(this)
                        ),
                        bottomSheetMargin = LibraryMargin(
                            margin = miniPlayerHeight,
                            bottomInsets = windowInsets.getBottomInsets(this)
                        )
                    )
                }
            }
        }
    }

    fun collapsePanel() {
        panelState = STATE_COLLAPSED
    }

    fun expandPanel() {
        panelState = STATE_EXPANDED
    }

    fun getBottomSheetBehavior() = bottomSheetBehavior

    protected open fun onPanelCollapsed() {
        Preferences.isFromPlayer = false
        setMiniPlayerAlphaProgress(0f)
        setLightStatusBar()
        setLightNavigationBar()
        playerFragment?.onHide()
    }

    protected open fun onPanelExpanded() {
        Preferences.isFromPlayer = true
        setMiniPlayerAlphaProgress(1f)
        onPaletteColorChanged()
        playerFragment?.onShow()
    }

    protected fun updateTabs() {
        clearNavigationViewGestures()
        navigationView.menu.clear()
        val currentTabs: List<CategoryInfo> = Preferences.libraryCategories
        for (tab in currentTabs) {
            if (tab.visible) {
                val menu = tab.category
                navigationView.menu.add(0, menu.id, 0, menu.titleRes)
                    .setIcon(menu.iconRes)
            }
        }
        setupNavigationViewGestures()
        navigationView.selectedItemId = CategoryInfo.Category.Settings.id
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupNavigationViewGestures() {
        val selectedCategories = Preferences.libraryCategories.filter { it.visible }
        for (info in selectedCategories) {
            val gestureDetector = GestureDetector(this, object : SimpleOnGestureListener() {
                override fun onLongPress(e: MotionEvent) {
                    navigationView.menu.forEach { menuItem ->
                        val itemView = navigationView.findViewById<View>(menuItem.itemId)
                        TooltipCompat.setTooltipText(itemView, null)
                    }
                }
            })
            navigationView.setItemOnTouchListener(info.category.id) { _: View, event: MotionEvent ->
                gestureDetector.onTouchEvent(event)
            }
        }
    }

    private fun clearNavigationViewGestures() {
        for (index in 0 until navigationView.menu.size) {
            navigationView.setItemOnTouchListener(navigationView.menu[index].itemId, null)
        }
    }

    private fun setMiniPlayerAlphaProgress(progress: Float) {
        if (progress < 0) return
        val alpha = 1 - progress
        miniPlayerFragment?.view?.alpha = 1 - (progress / 0.2F)
        miniPlayerFragment?.view?.isGone = alpha == 0f
        binding.navigationView.translationY = progress * 500
        binding.navigationView.alpha = alpha
        binding.playerContainer.alpha = (progress - 0.2F) / 0.2F
    }

    private fun onPaletteColorChanged() {
        if (panelState == STATE_EXPANDED) {
            val isColorLight = paletteColor.isColorLight
            when (nowPlayingScreen) {
                NowPlayingScreen.Default -> {
                    setLightStatusBar(isColorLight)
                    setLightNavigationBar(isColorLight)
                }
                NowPlayingScreen.Full -> {
                    setLightNavigationBar(isColorLight)
                    setLightStatusBar(false)
                }
                NowPlayingScreen.Compact,
                NowPlayingScreen.Simple -> setLightNavigationBar(isColorLight)
            }
        }
    }

    private fun handleBackPress(): Boolean {
        if (panelState == STATE_EXPANDED || (panelState == STATE_SETTLING && panelStateBefore != STATE_EXPANDED)) {
            collapsePanel()
            return true
        }
        return false
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onSharedPreferenceChanged(preferences: SharedPreferences, key: String?) {
        when (key) {
            LIBRARY_CATEGORIES -> updateTabs()
            NOW_PLAYING_SCREEN -> {
                chooseFragmentForTheme()
                slidingPanel.updateLayoutParams<ViewGroup.LayoutParams> {
                    height =
                        if (nowPlayingScreen == NowPlayingScreen.Compact || nowPlayingScreen == NowPlayingScreen.Simple) {
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        } else {
                            ViewGroup.LayoutParams.MATCH_PARENT
                        }
                }
                miniPlayerFragment?.setUpProgressStyle()
            }

            CAROUSEL_EFFECT -> chooseFragmentForTheme()

            ROTATION_LOCK -> {
                requestedOrientation = when (Preferences.rotationLock) {
                    "disabled" -> {
                        if (resources.isTablet) {
                            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                        } else {
                            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        }
                    }

                    "sensor" -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    "unspecified" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR
                    else -> {
                        if (resources.isTablet) {
                            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                        } else {
                            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        }
                    }
                }
            }

            USE_FOLDER_ART -> {
                if (preferences.getBoolean(key, false)) {
                    if (checkSelfPermission(READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED) {
                        findNavController(R.id.fragment_container)
                            .navigate(R.id.nav_read_images_permission)
                    }
                }
            }

            ROUND_ARTWORK -> recreate()

            NAV_RAIL_GESTURES -> {
                if (navigationView is NavigationRailView) {
                    val navigationRail = findViewById<NavigationRailView>(R.id.navigationView)
                    val headerView = navigationRail.headerView
                    val toggleButton = headerView?.findViewById<MaterialButton>(R.id.btnToggleRail)

                    if (Preferences.navRailExpandGestures) {
                        headerView?.visibility = View.GONE

                        val gestureDetector =
                            GestureDetector(this, RailSwipeListener(navigationRail))

                        navigationRail.setOnTouchListener { _, event ->
                            gestureDetector.onTouchEvent(event)
                        }
                    }else {
                        headerView?.visibility = View.VISIBLE
                        navigationRail.setOnTouchListener(null)

                        toggleButton?.setOnClickListener { view ->
                            view.performHapticFeedback()

                            Preferences.navRailExpanded = !Preferences.navRailExpanded
                            if (Preferences.navRailExpanded) {
                                toggleButton.icon =
                                    ContextCompat.getDrawable(this, R.drawable.ic_chevron_left_24dp)
                                navigationRail.labelVisibilityMode =
                                    NavigationRailView.LABEL_VISIBILITY_LABELED
                                toggleButton.text = ContextCompat.getString(this, R.string.collapse)
                                navigationRail.expand()
                            } else {
                                toggleButton.icon =
                                    ContextCompat.getDrawable(this, R.drawable.ic_chevron_right_24dp)
                                navigationRail.labelVisibilityMode =
                                    NavigationRailView.LABEL_VISIBILITY_SELECTED
                                toggleButton.text = ""
                                navigationRail.collapse()
                            }
                        }

                        if (Preferences.navRailExpanded) {
                            toggleButton?.icon =
                                ContextCompat.getDrawable(this, R.drawable.ic_chevron_left_24dp)
                            navigationRail.labelVisibilityMode =
                                NavigationRailView.LABEL_VISIBILITY_LABELED
                            toggleButton?.text = ContextCompat.getString(this, R.string.collapse)
                        }else {
                            toggleButton?.icon =
                                ContextCompat.getDrawable(this, R.drawable.ic_chevron_right_24dp)
                            navigationRail.labelVisibilityMode =
                                NavigationRailView.LABEL_VISIBILITY_SELECTED
                            toggleButton?.text = ""
                        }
                    }
                }
            }
            "onboard_shown" -> {
                startActivity(
                    Intent(this, OnboardActivity::class.java)
                        .putExtra(EXTRA_IS_PERMISSION_REQUEST, Preferences.onboardShown)
                )

                finish()
            }
        }
    }

    private fun chooseFragmentForTheme() {
        nowPlayingScreen = Preferences.nowPlayingScreen

        val fragment: AbsPlayerFragment = when (nowPlayingScreen) {
            NowPlayingScreen.Compact -> CompactPlayerFragment()
            NowPlayingScreen.Full -> FullPlayerFragment()
            NowPlayingScreen.Simple -> SimplePlayerFragment()
            else -> ClassicPlayerFragment()
        }

        supportFragmentManager.commit {
            replace(R.id.player_container, fragment)
        }
        supportFragmentManager.executePendingTransactions()
        playerFragment = whichFragment(R.id.player_container)
        miniPlayerFragment = whichFragment(R.id.mini_player_container)
    }

    fun checkPostUpdateStatus(): Boolean {
        val currentVersion =
            this.packageManager.getPackageInfo(this.packageName, 0).versionName?.filter { it == '.' || it.isDigit() }

        // Split by the dot and convert each part to an Int
        val versionNumbers: List<Int>? = currentVersion?.split(".")?.map { it.toInt() }
        val major = versionNumbers?.get(0) ?: -1
        val minor = versionNumbers?.get(1) ?: -1
        val patch = versionNumbers?.get(2) ?: -1
        val prefsMajor = Preferences.lastAppVersionMajor
        val prefsMinor = Preferences.lastAppVersionMinor
        val prefsPatch = Preferences.lastAppVersionPatch


        if (BuildConfig.BUILD_TYPE == "alpha") {
            showToast("$major.$minor.$patch")
            showToast("$prefsMajor.$prefsMinor.$prefsPatch")
        }

        if (Preferences.lastAppVersionMajor == -1 && Preferences.lastAppVersionMinor == -1 && Preferences.lastAppVersionPatch == -1){
            Preferences.lastAppVersionMajor = major
            Preferences.lastAppVersionMinor = minor
            Preferences.lastAppVersionPatch = patch
            return true
        }

        if (major > prefsMajor) {
            versionNumbers?.get(0)?.let {
                if (it > Preferences.lastAppVersionMajor) {
                    Preferences.lastAppVersionMajor = major
                }
            }

            return true
        }else if (major > prefsMinor) {
            versionNumbers?.get(1)?.let {
                if (it > Preferences.lastAppVersionMajor) {
                    Preferences.lastAppVersionMinor = minor
                }
            }

            return true
        } else if (patch > prefsPatch) {
            versionNumbers?.get(2)?.let {
                if (it > Preferences.lastAppVersionMajor) {
                    Preferences.lastAppVersionPatch = patch
                }
            }

            return true
        }

        return false
    }

    private val bottomSheetCallback = object : BottomSheetCallback() {
        @SuppressLint("SwitchIntDef")
        override fun onStateChanged(bottomSheet: View, newState: Int) {
            if (panelStateCurrent != null) {
                panelStateBefore = panelStateCurrent
            }
            panelStateCurrent = newState
            when (newState) {
                STATE_EXPANDED -> onPanelExpanded()
                STATE_COLLAPSED -> onPanelCollapsed()
                STATE_HIDDEN -> {
                    Preferences.isFromPlayer = false
                    playerViewModel.clearQueue()
                }
            }

            Preferences.panelState = newState
        }

        override fun onSlide(bottomSheet: View, slideOffset: Float) {
            setMiniPlayerAlphaProgress(slideOffset)
        }
    }

    companion object {
        private const val BOTTOM_SHEET_HIDDEN = "is_bottom_sheet_hidden"
    }
}