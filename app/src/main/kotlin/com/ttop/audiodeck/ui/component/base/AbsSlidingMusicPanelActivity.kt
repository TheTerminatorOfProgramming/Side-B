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
import androidx.core.graphics.toColorInt
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.forEach
import androidx.core.view.get
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.core.view.size
import androidx.core.view.updateLayoutParams
import androidx.transition.AutoTransition
import androidx.transition.TransitionManager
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
import com.google.android.material.navigation.NavigationBarView
import com.google.android.material.shape.CornerFamily
import com.google.android.material.shape.MaterialShapeDrawable
import com.google.android.material.navigationrail.NavigationRailView
import com.ttop.audiodeck.App
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.MediaControllerOwner
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.CategoryInfo
import com.ttop.audiodeck.core.model.LibraryMargin
import com.ttop.audiodeck.core.model.action.QueueClearingBehavior
import com.ttop.audiodeck.core.model.theme.NowPlayingScreen
import com.ttop.audiodeck.databinding.SlidingMusicPanelLayoutBinding
import com.ttop.audiodeck.extensions.EXTRA_IS_ONBOARD_RERUN
import com.ttop.audiodeck.extensions.EXTRA_IS_PERMISSION_REQUEST
import com.ttop.audiodeck.extensions.applyWindowInsets
import com.ttop.audiodeck.extensions.currentFragment
import com.ttop.audiodeck.extensions.dip
import com.ttop.audiodeck.extensions.getBottomInsets
import com.ttop.audiodeck.extensions.hideSoftKeyboard
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.extensions.resources.hide
import com.ttop.audiodeck.extensions.resources.isColorLight
import com.ttop.audiodeck.extensions.resources.peekHeightAnimate
import com.ttop.audiodeck.extensions.resources.show
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.resources.toColorStateList
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.extensions.whichFragment
import com.ttop.audiodeck.ui.IBackConsumer
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.ttop.audiodeck.extensions.getShareSongIntent
import com.ttop.audiodeck.extensions.toChooser
import com.ttop.audiodeck.ui.dialogs.playlists.AddToPlaylistDialog
import com.ttop.audiodeck.ui.screen.info.SongDetailFragmentArgs
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
import com.ttop.audiodeck.ui.screen.onboard.OnboardActivity
import com.ttop.audiodeck.ui.screen.whatsnew.WhatsNewActivity
import com.ttop.audiodeck.core.model.PaletteColor
import com.ttop.audiodeck.data.model.QueueSong
import com.ttop.audiodeck.ui.screen.other.MiniPlayerFragment
import com.ttop.audiodeck.ui.screen.other.RailSwipeListener
import com.ttop.audiodeck.ui.screen.other.resolveMiniPlayerSurfaceColor
import com.ttop.audiodeck.ui.screen.other.shouldHideMiniPlayerUntilColorReady
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.screen.player.styles.classicstyle.ClassicPlayerFragment
import com.ttop.audiodeck.ui.screen.player.styles.fullstyle.FullPlayerFragment
import com.ttop.audiodeck.ui.screen.player.styles.compactstyle.CompactPlayerFragment
import com.ttop.audiodeck.ui.screen.player.styles.cardstyle.CardPlayerFragment
import com.ttop.audiodeck.ui.screen.player.styles.simplestyle.SimplePlayerFragment
import com.ttop.audiodeck.ui.screen.queue.QueueScreen
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import androidx.constraintlayout.widget.ConstraintSet
import com.ttop.audiodeck.util.CUSTOM_HIGHLIGHT
import com.ttop.audiodeck.util.CUSTOM_PRIMARY
import com.ttop.audiodeck.util.CUSTOM_SURFACE
import com.ttop.audiodeck.util.LIBRARY_CATEGORIES
import com.ttop.audiodeck.util.MINI_PLAYER_ALBUM_COLORS
import com.ttop.audiodeck.util.NAVIGATION_RAIL_GRAVITY
import com.ttop.audiodeck.util.NOW_PLAYING_SCREEN
import com.ttop.audiodeck.util.NOW_PLAYING_SCREEN_FOLDABLE
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.ROTATION_LOCK
import com.ttop.audiodeck.util.ROUND_ALBUM_COVER
import com.ttop.audiodeck.util.UNIFIED_NPS
import com.ttop.audiodeck.util.SIDE_QUEUE_ON_LEFT
import com.ttop.audiodeck.util.USE_FOLDER_ART
import kotlinx.coroutines.flow.combine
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
    private var isRecreated = false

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
        isRecreated = savedInstanceState != null

        if (!Preferences.checkForKey(CUSTOM_PRIMARY)) {
            Preferences.customColorPrimary = "#DC143C".toColorInt()
        }

        if (!Preferences.checkForKey(CUSTOM_SURFACE)) {
            Preferences.customColorSurface = "#FFD700".toColorInt()
        }

        if (!Preferences.checkForKey(CUSTOM_HIGHLIGHT)) {
            Preferences.customColorHighlight = "#01796F".toColorInt()
        }

        if (!hasPermissions()) {
            startActivity(
                Intent(this, OnboardActivity::class.java)
                    .putExtra(EXTRA_IS_PERMISSION_REQUEST, Preferences.onboardShown)
            )
            finish()
        } else if (checkPostUpdateStatus()) {
            if (Preferences.rerunOnboard) {
                Preferences.onboardShown = false
                startActivity(
                    Intent(this, OnboardActivity::class.java)
                        .putExtra(EXTRA_IS_PERMISSION_REQUEST, Preferences.onboardShown)
                        .putExtra(EXTRA_IS_ONBOARD_RERUN, true)
                )
                finish()
            } else {
                startActivity(Intent(this, WhatsNewActivity::class.java))
            }
        }

        binding = SlidingMusicPanelLayoutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.sheetView) { _, insets ->
            insets.also { windowInsets = it }
        }

        chooseFragmentForTheme()
        setupSideQueuePanel()
        setupNavigationView()
        setupSlidingUpPanel()
        setupBottomSheet(savedInstanceState)

        launchAndRepeatWithViewLifecycle {
            playerViewModel.colorSchemeFlow.collect { scheme ->
                paletteColor = scheme.surfaceColor
                onPaletteColorChanged()
                binding.sideQueueDivider?.setBackgroundColor(scheme.primaryColor)
            }
        }

        launchAndRepeatWithViewLifecycle {
            playerViewModel.miniPlayerPaletteFlow.collect { palette ->
                updateSlidingPanelBackground(palette)
            }
        }

        launchAndRepeatWithViewLifecycle {
            combine(
                playerViewModel.queueFlow,
                playerViewModel.isMiniPlayerColorReadyFlow,
            ) { queue, isColorReady ->
                queue to isColorReady
            }.collect { (queue, isColorReady) ->
                if (!isHiddenByDestination) {
                    hideBottomSheet(shouldHideBottomSheet(queue, isColorReady))
                }

                if (queue.isEmpty()) {
                    collapsePanel()
                }
                updateSideQueueVisibility(queue.isNotEmpty())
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

            gestureDetector = GestureDetector(this, RailSwipeListener(navigationRail))

            navigationRail.setOnTouchListener { _, event ->
                gestureDetector!!.onTouchEvent(event)
            }

            if (Preferences.navRailExpanded) {
                navigationRail.expand()
            }else {
                navigationRail.collapse()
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

    protected open fun shouldOpenPlayerOnResume(): Boolean = true

    @SuppressLint("ClickableViewAccessibility")
    override fun onResume() {
        super.onResume()
        Preferences.registerOnSharedPreferenceChangeListener(this)
        val shouldOpenOnResume = App.consumeOpenPlayerOnResume()
        if (bottomSheetBehavior.state == STATE_EXPANDED) {
            setMiniPlayerAlphaProgress(1f)
        } else if (
            shouldOpenOnResume &&
            !isRecreated &&
            shouldOpenPlayerOnResume() &&
            Preferences.openPlayerOnLaunch &&
            !isHiddenByDestination &&
            playerViewModel.queue.isNotEmpty()
        ) {
            expandPanel()
        }
        isRecreated = false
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

    private fun setupBottomSheet(savedInstanceState: Bundle?) {
        bottomSheetBehavior = from(binding.sheetView)
        bottomSheetBehavior.addBottomSheetCallback(bottomSheetCallback)
        bottomSheetBehavior.significantVelocityThreshold = 300
        setMiniPlayerAlphaProgress(0F)
        if (savedInstanceState == null) {
            bottomSheetBehavior.state = STATE_COLLAPSED
            Preferences.panelState = STATE_COLLAPSED
        }
    }

    private fun setupSlidingUpPanel() {
        binding.sheetView.viewTreeObserver.addOnGlobalLayoutListener(object :
            ViewTreeObserver.OnGlobalLayoutListener {
            override fun onGlobalLayout() {
                binding.sheetView.viewTreeObserver.removeOnGlobalLayoutListener(this)
                updateSlidingPanelHeight()
                when (panelState) {
                    STATE_EXPANDED -> onPanelExpanded()
                    STATE_COLLAPSED -> onPanelCollapsed()
                }
            }
        })
    }

    fun hasSideQueuePanel(): Boolean = binding.sideQueueContainer != null

    fun toggleSideQueuePanel() {
        if (!hasSideQueuePanel()) return
        Preferences.showSideQueue = !Preferences.showSideQueue
        updateSideQueueVisibility(playerViewModel.queue.isNotEmpty())
        updateSlidingPanelHeight()
    }

    private fun setupSideQueuePanel() {
        val sideQueue = binding.sideQueueContainer ?: return
        sideQueue.setViewCompositionStrategy(
            ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
        )
        sideQueue.setContent {
            AudioDeckTheme {
                QueueScreen(
                    onAddToPlaylistClick = { songs ->
                        AddToPlaylistDialog.create(songs)
                            .show(supportFragmentManager, "ADD_TO_PLAYLIST")
                    },
                    onShareClick = { song ->
                        startActivity(
                            getShareSongIntent(song)
                                .toChooser(getString(R.string.action_share))
                        )
                    },
                    isFromPlayer = true,
                    isSidePanel = true,
                    onDetailsClick = { song ->
                        goToDestination(
                            activity = this@AbsSlidingMusicPanelActivity,
                            destinationId = R.id.nav_song_details,
                            args = SongDetailFragmentArgs.Builder(song)
                                .setFromPlayer(true)
                                .build()
                                .toBundle(),
                            hidePlayer = false
                        )
                    }
                )
            }
        }
        updateSideQueueVisibility(playerViewModel.queue.isNotEmpty())
    }

    private fun updateSideQueueVisibility(hasQueue: Boolean) {
        val show = hasSideQueuePanel() && Preferences.showSideQueue && hasQueue
        val queueOnLeft = Preferences.sideQueueOnLeft

        val container = binding.playerAndQueueContainer
        if (container != null) {
            TransitionManager.beginDelayedTransition(
                container,
                AutoTransition().apply {
                    duration = 250
                }
            )

            val constraintSet = ConstraintSet()
            constraintSet.clone(container)

            if (show) {
                if (queueOnLeft) {
                    constraintSet.setGuidelinePercent(R.id.side_queue_guideline, 0.42f)

                    constraintSet.connect(R.id.side_queue_container, ConstraintSet.START, ConstraintSet.PARENT_ID, ConstraintSet.START)
                    constraintSet.connect(R.id.side_queue_container, ConstraintSet.END, R.id.side_queue_divider, ConstraintSet.START)

                    constraintSet.connect(R.id.side_queue_divider, ConstraintSet.START, R.id.side_queue_container, ConstraintSet.END)
                    constraintSet.connect(R.id.side_queue_divider, ConstraintSet.END, R.id.side_queue_guideline, ConstraintSet.START)

                    constraintSet.connect(R.id.player_container, ConstraintSet.START, R.id.side_queue_guideline, ConstraintSet.END)
                    constraintSet.connect(R.id.player_container, ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END)
                } else {
                    constraintSet.setGuidelinePercent(R.id.side_queue_guideline, 0.58f)

                    constraintSet.connect(R.id.player_container, ConstraintSet.START, ConstraintSet.PARENT_ID, ConstraintSet.START)
                    constraintSet.connect(R.id.player_container, ConstraintSet.END, R.id.side_queue_guideline, ConstraintSet.START)

                    constraintSet.connect(R.id.side_queue_divider, ConstraintSet.START, R.id.side_queue_guideline, ConstraintSet.END)
                    constraintSet.connect(R.id.side_queue_divider, ConstraintSet.END, R.id.side_queue_container, ConstraintSet.START)

                    constraintSet.connect(R.id.side_queue_container, ConstraintSet.START, R.id.side_queue_divider, ConstraintSet.END)
                    constraintSet.connect(R.id.side_queue_container, ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END)
                }
            } else {
                val hiddenGuideline = if (queueOnLeft) 0.0f else 1.0f
                constraintSet.setGuidelinePercent(R.id.side_queue_guideline, hiddenGuideline)
                if (queueOnLeft) {
                    constraintSet.connect(R.id.player_container, ConstraintSet.START, R.id.side_queue_guideline, ConstraintSet.END)
                    constraintSet.connect(R.id.player_container, ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END)
                } else {
                    constraintSet.connect(R.id.player_container, ConstraintSet.START, ConstraintSet.PARENT_ID, ConstraintSet.START)
                    constraintSet.connect(R.id.player_container, ConstraintSet.END, R.id.side_queue_guideline, ConstraintSet.START)
                }
            }

            constraintSet.applyTo(container)
        }

        binding.sideQueueGuideline?.setGuidelinePercent(
            if (show) {
                if (queueOnLeft) 0.42f else 0.58f
            } else {
                if (queueOnLeft) 0.0f else 1.0f
            }
        )

        val sideQueue = binding.sideQueueContainer
        val divider = binding.sideQueueDivider

        if (show) {
            sideQueue?.isVisible = true
            divider?.isVisible = true
            sideQueue?.animate()?.alpha(1f)?.setDuration(250)?.start()
            divider?.animate()?.alpha(1f)?.setDuration(250)?.start()
        } else {
            sideQueue?.animate()?.alpha(0f)?.setDuration(250)?.withEndAction {
                sideQueue.isVisible = false
            }?.start()
            divider?.animate()?.alpha(0f)?.setDuration(250)?.withEndAction {
                divider.isVisible = false
            }?.start()
        }
    }

    private fun updateSlidingPanelHeight() {
        val sideQueueShown = hasSideQueuePanel() && Preferences.showSideQueue && playerViewModel.queue.isNotEmpty()
        val wrapContent = !sideQueueShown &&
            (nowPlayingScreen == NowPlayingScreen.Compact || nowPlayingScreen == NowPlayingScreen.Simple)
        val targetHeight = if (wrapContent) {
            ViewGroup.LayoutParams.WRAP_CONTENT
        } else {
            ViewGroup.LayoutParams.MATCH_PARENT
        }
        slidingPanel.updateLayoutParams<ViewGroup.LayoutParams> {
            height = targetHeight
        }
        if (binding.playerAndQueueContainer != null) {
            binding.playerAndQueueContainer?.updateLayoutParams<ViewGroup.LayoutParams> {
                height = targetHeight
            }
            binding.playerContainer.updateLayoutParams<ViewGroup.LayoutParams> {
                height = if (wrapContent) ViewGroup.LayoutParams.WRAP_CONTENT else 0
            }
        }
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
        val hide = hideBottomSheet ?: shouldHideBottomSheet()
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

    private fun shouldHideBottomSheet(
        queue: List<QueueSong> = playerViewModel.queue,
        isMiniPlayerColorReady: Boolean = playerViewModel.isMiniPlayerColorReady,
    ): Boolean {
        return queue.isEmpty() || shouldHideMiniPlayerUntilColorReady(
            hasQueue = true,
            useAlbumColors = Preferences.miniPlayerAlbumColors,
            isColorReady = isMiniPlayerColorReady,
            isPanelExpanded = panelState == STATE_EXPANDED,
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
        releaseExpandedPanelFocus()
    }

    protected open fun onPanelExpanded() {
        Preferences.isFromPlayer = true
        setMiniPlayerAlphaProgress(1f)
        onPaletteColorChanged()
        playerFragment?.onShow()
        hideSoftKeyboard()
        takeFocusToExpandedPanel()
    }

    private fun takeFocusToExpandedPanel() {
        val player = binding.playerContainer
        player.isFocusable = true
        player.isFocusableInTouchMode = true
        player.requestFocus()
    }

    private fun releaseExpandedPanelFocus() {
        val player = binding.playerContainer
        if (player.hasFocus()) {
            currentFocus?.clearFocus()
        }
        player.isFocusable = false
        player.isFocusableInTouchMode = false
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
        val playerAlpha = (progress - 0.2F) / 0.2F
        val container = binding.playerAndQueueContainer
        if (container != null) {
            container.alpha = playerAlpha
        } else {
            binding.playerContainer.alpha = playerAlpha
        }
    }

    private fun onPaletteColorChanged() {
        if (panelState == STATE_EXPANDED) {
            val isColorLight = paletteColor.isColorLight
            when (nowPlayingScreen) {
                NowPlayingScreen.Classic -> {
                    setLightStatusBar(isColorLight)
                    setLightNavigationBar(isColorLight)
                }
                NowPlayingScreen.Card,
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

            NOW_PLAYING_SCREEN,
            NOW_PLAYING_SCREEN_FOLDABLE,
            UNIFIED_NPS,
            SIDE_QUEUE_ON_LEFT,
            ROUND_ALBUM_COVER -> {
                binding.root.post {
                    if (!isFinishing && !isDestroyed) {
                        chooseFragmentForTheme()
                        updateSlidingPanelHeight()
                        updateSideQueueVisibility(playerViewModel.queue.isNotEmpty())
                    }
                }
            }

            ROTATION_LOCK -> {
                requestedOrientation = when (Preferences.rotationLock) {
                    "disabled" -> {
                        if (resources.isTablet) {
                            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                        } else {
                            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        }
                    }

                    "sensor" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR
                    "unspecified" -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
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

            "onboard_shown" -> {
                startActivity(
                    Intent(this, OnboardActivity::class.java)
                        .putExtra(EXTRA_IS_PERMISSION_REQUEST, Preferences.onboardShown)
                        .putExtra(EXTRA_IS_ONBOARD_RERUN, true)
                )

                finish()
            }

            CUSTOM_PRIMARY,
            CUSTOM_SURFACE,
            CUSTOM_HIGHLIGHT,
            NAVIGATION_RAIL_GRAVITY -> recreate()

            MINI_PLAYER_ALBUM_COLORS -> {
                updateSlidingPanelBackground()
                if (!isHiddenByDestination) {
                    hideBottomSheet(shouldHideBottomSheet())
                }
            }
        }
    }

    private fun updateSlidingPanelBackground(
        palette: PaletteColor? = playerViewModel.miniPlayerPaletteFlow.value,
    ) {
        val isPartialSheet = nowPlayingScreen == NowPlayingScreen.Compact ||
            nowPlayingScreen == NowPlayingScreen.Simple
        val bg = resolveMiniPlayerSurfaceColor(
            palette = palette,
            useAlbumColors = Preferences.miniPlayerAlbumColors,
            defaultSurfaceColor = surfaceColor(),
        )
        binding.sheetView.backgroundTintList = bg.toColorStateList()
        (binding.sheetView.background as? MaterialShapeDrawable)?.let { shapeDrawable ->
            val cornerPx = if (isPartialSheet) 24f * resources.displayMetrics.density else 0f
            shapeDrawable.shapeAppearanceModel = shapeDrawable.shapeAppearanceModel
                .toBuilder()
                .setTopLeftCorner(CornerFamily.ROUNDED, cornerPx)
                .setTopRightCorner(CornerFamily.ROUNDED, cornerPx)
                .setBottomLeftCorner(CornerFamily.ROUNDED, 0f)
                .setBottomRightCorner(CornerFamily.ROUNDED, 0f)
                .build()
        }
    }

    private fun chooseFragmentForTheme() {
        nowPlayingScreen = Preferences.nowPlayingScreen

        val fragment: AbsPlayerFragment = when (nowPlayingScreen) {
            NowPlayingScreen.Compact -> CompactPlayerFragment()
            NowPlayingScreen.Card -> CardPlayerFragment()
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

        updateSlidingPanelBackground()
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


        if (BuildConfig.BUILD_TYPE.equals("alpha", ignoreCase = true)) {
            showToast("$major.$minor.$patch")
            showToast("$prefsMajor.$prefsMinor.$prefsPatch")
        }

        if (prefsMajor == -1 && prefsMinor == -1 && prefsPatch == -1){
            Preferences.lastAppVersionMajor = major
            Preferences.lastAppVersionMinor = minor
            Preferences.lastAppVersionPatch = patch
            return false
        }

        val hasUpdated = when {
            major > prefsMajor -> true
            major == prefsMajor && minor > prefsMinor -> true
            major == prefsMajor && minor == prefsMinor && patch > prefsPatch -> true
            else -> false
        }

        if (hasUpdated) {
            Preferences.lastAppVersionMajor = major
            Preferences.lastAppVersionMinor = minor
            Preferences.lastAppVersionPatch = patch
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
                    releaseExpandedPanelFocus()
                    playerViewModel.clearQueue(QueueClearingBehavior.RemoveAllSongs)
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