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

import android.animation.ValueAnimator
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.activity.OnBackPressedCallback
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
import androidx.core.animation.doOnEnd
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.Insets
import androidx.core.graphics.toColorInt
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.commit
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import androidx.media3.session.MediaController
import androidx.navigation.fragment.NavHostFragment
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_COLLAPSED
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_SETTLING
import com.ttop.audiodeck.App
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.MediaControllerOwner
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.CategoryInfo
import com.ttop.audiodeck.core.model.LibraryMargin
import com.ttop.audiodeck.core.model.PaletteColor
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.core.model.player.SideQueuePosition
import com.ttop.audiodeck.core.model.theme.CustomThemeColorOverlay
import com.ttop.audiodeck.core.model.theme.NowPlayingScreen
import com.ttop.audiodeck.data.model.QueueSong
import com.ttop.audiodeck.databinding.SlidingMusicPanelLayoutBinding
import com.ttop.audiodeck.extensions.EXTRA_IS_ONBOARD_RERUN
import com.ttop.audiodeck.extensions.EXTRA_IS_PERMISSION_REQUEST
import com.ttop.audiodeck.extensions.currentFragment
import com.ttop.audiodeck.extensions.dip
import com.ttop.audiodeck.extensions.getBottomInsets
import com.ttop.audiodeck.extensions.hideSoftKeyboard
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.extensions.resources.isColorLight
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.extensions.whichFragment
import com.ttop.audiodeck.extensions.getShareSongIntent
import com.ttop.audiodeck.extensions.toChooser
import com.ttop.audiodeck.ui.IBackConsumer
import com.ttop.audiodeck.ui.component.compose.AudioDeckNavigationRail
import com.ttop.audiodeck.ui.component.compose.FloatingBottomNavigationBar
import com.ttop.audiodeck.ui.component.views.ExpandablePlayerLayout
import com.ttop.audiodeck.ui.dialogs.playlists.AddToPlaylistDialog
import com.ttop.audiodeck.ui.screen.info.SongDetailFragmentArgs
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
import com.ttop.audiodeck.ui.screen.onboard.OnboardActivity
import com.ttop.audiodeck.ui.screen.other.MiniPlayerFragment
import com.ttop.audiodeck.ui.screen.other.resolveMiniPlayerSurfaceColor
import com.ttop.audiodeck.ui.screen.other.shouldHideMiniPlayerUntilColorReady
import com.ttop.audiodeck.ui.screen.player.NowPlayingPlayerFragment
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.screen.player.styles.CARD_SIDE_QUEUE_TINT_ALPHA
import com.ttop.audiodeck.ui.screen.queue.QueueScreen
import com.ttop.audiodeck.ui.screen.whatsnew.WhatsNewActivity
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.ALWAYS_SHOW_QUEUE_LARGE_SCREEN
import com.ttop.audiodeck.util.CUSTOM_HIGHLIGHT
import com.ttop.audiodeck.util.CUSTOM_PRIMARY
import com.ttop.audiodeck.util.CUSTOM_SURFACE
import com.ttop.audiodeck.util.EXPERIENCE_MODE
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.HIDE_NAV_LABELS
import com.ttop.audiodeck.util.LIBRARY_CATEGORIES
import com.ttop.audiodeck.util.MINI_PLAYER_ALBUM_COLORS
import com.ttop.audiodeck.util.NAV_RAIL_EXPANDED
import com.ttop.audiodeck.util.NOW_PLAYING_SCREEN
import com.ttop.audiodeck.util.NOW_PLAYING_SCREEN_FOLDABLE
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.ROTATION_LOCK
import com.ttop.audiodeck.util.ROUND_ALBUM_COVER
import com.ttop.audiodeck.util.SHOW_SIDE_QUEUE
import com.ttop.audiodeck.util.SIDE_QUEUE_ON_LEFT
import com.ttop.audiodeck.util.SIDE_QUEUE_POSITION
import com.ttop.audiodeck.util.UNIFIED_NPS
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

    private lateinit var nowPlayingScreen: NowPlayingScreen

    private var miniPlayerFragment: MiniPlayerFragment? = null
    private var windowInsets: WindowInsetsCompat? = null

    val slidingPanel: ExpandablePlayerLayout
        get() = binding.sheetView

    private var playerFragment: NowPlayingPlayerFragment? = null
    private var paletteColor: Int = 0
    private var isRecreated = false
    private var sideQueueAnimator: ValueAnimator? = null
    private var sideQueueShown: Boolean? = null
    private var sideQueuePositionApplied: SideQueuePosition? = null
    private var sideQueueCardOverlayApplied: Boolean? = null
    private var sideQueuePositionState by mutableStateOf(Preferences.sideQueuePosition)
    private var sideQueueProgressState by mutableFloatStateOf(0f)
    private var isCardSideQueueOverlayState by mutableStateOf(false)
    private var sideQueueProgress: Float = 0f

    val sideQueueOverlayProgress: Float
        get() = if (isCardSideQueueOverlayState) sideQueueProgressState else 0f

    val sideQueueOverlayPosition: SideQueuePosition
        get() = sideQueuePositionState

    // Compose navigation chrome state
    protected var visibleNavTabsState by mutableStateOf<List<CategoryInfo.Category>>(emptyList())
    protected var selectedNavDestinationIdState by mutableIntStateOf(CategoryInfo.Category.Home.id)
    private var navChromeVisibleState by mutableStateOf(true)
    private var navRailExpandedState by mutableStateOf(Preferences.navRailExpanded)
    private var hideNavLabelsState by mutableStateOf(Preferences.hideNavLabels)
    private var playerExpandProgressState by mutableFloatStateOf(0f)
    private var floatingNavBarHeightPx: Int = 0

    var panelState: Int
        get() = binding.sheetView.state
        set(value) {
            binding.sheetView.state = value
        }
    private var panelStateBefore: Int? = null
    private var panelStateCurrent: Int? = null

    val isBottomNavVisible: Boolean
        get() = navChromeVisibleState

    val isBottomSheetHidden: Boolean
        get() = binding.sheetView.isHidden

    /**
     * Set while a destination is holding the floating mini player hidden.
     * Queue changes must not reveal the mini player until the next destination.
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

    protected open fun onNavigationTabSelected(category: CategoryInfo.Category) {}
    protected open fun onNavigationTabReselected(category: CategoryInfo.Category) {}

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
            windowInsets = insets
            val sysAndCutout = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            binding.sheetView.updateSystemInsets(sysAndCutout)
            updateFloatingMiniPlayerOffset(animate = false)
            insets
        }

        chooseFragmentForTheme()
        setupExpandablePanel(savedInstanceState)
        setupSideQueuePanel()
        setupNavigationChrome()

        launchAndRepeatWithViewLifecycle {
            playerViewModel.colorSchemeFlow.collect { scheme ->
                val resolvedScheme = scheme.takeUnless { it == PlayerColorScheme.Unspecified }
                    ?: PlayerColorScheme.themeColorScheme(
                        this@AbsSlidingMusicPanelActivity,
                        playerViewModel.miniPlayerPaletteFlow.value
                    )
                paletteColor = resolvedScheme.surfaceColor
                onPaletteColorChanged()
                binding.playerAndQueueContainer?.setBackgroundColor(paletteColor)
                binding.playerContainer.setBackgroundColor(paletteColor)
                updateSideQueueContainerBackground(paletteColor)
            }
        }

        launchAndRepeatWithViewLifecycle {
            playerViewModel.miniPlayerPaletteFlow.collect { palette ->
                if (Preferences.generalTheme == GeneralTheme.ALBUM_ART) {
                    CustomThemeColorOverlay.applyTo(this@AbsSlidingMusicPanelActivity, palette)
                    val activeSurface = resolveCurrentAppSurfaceColor(palette)
                    binding.fragmentContainer.setBackgroundColor(activeSurface)
                    (binding.fragmentContainer.parent as? View)
                        ?.takeIf { it !== binding.mainContent }
                        ?.setBackgroundColor(activeSurface)
                    if (panelState == STATE_EXPANDED) {
                        val currentScheme = playerViewModel.colorSchemeFlow.value
                        if (currentScheme == PlayerColorScheme.Unspecified ||
                            currentScheme.mode == PlayerColorScheme.Mode.AppTheme
                        ) {
                            paletteColor = activeSurface
                            binding.playerAndQueueContainer?.setBackgroundColor(activeSurface)
                            binding.playerContainer.setBackgroundColor(activeSurface)
                            updateSideQueueContainerBackground(activeSurface)
                        }
                    } else {
                        applyAppThemeSystemBars(activeSurface)
                    }
                }
                if (panelState == STATE_EXPANDED) {
                    onPaletteColorChanged()
                }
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
                    hideBottomSheet(shouldHideBottomSheet(queue, isColorReady), animate = true)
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
            hideBottomSheet(true, animate = false)
        } else if (savedInstanceState.getBoolean(PANEL_EXPANDED)) {
            binding.sheetView.expand(animate = false)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(BOTTOM_SHEET_HIDDEN, isBottomSheetHidden)
        val isPanelExpanded = panelState == STATE_EXPANDED ||
            (panelState == STATE_SETTLING && panelStateBefore != STATE_EXPANDED)
        outState.putBoolean(PANEL_EXPANDED, isPanelExpanded)
    }

    protected open fun shouldOpenPlayerOnResume(): Boolean = true

    override fun onResume() {
        super.onResume()
        Preferences.registerOnSharedPreferenceChangeListener(this)
        navRailExpandedState = Preferences.navRailExpanded
        hideNavLabelsState = Preferences.hideNavLabels
        val shouldOpenOnResume = App.consumeOpenPlayerOnResume()
        if (binding.sheetView.state == STATE_EXPANDED) {
            playerExpandProgressState = 1f
            onPaletteColorChanged()
        } else {
            applyAppThemeSystemBars(resolveCurrentAppSurfaceColor())
            if (
                shouldOpenOnResume &&
                !isRecreated &&
                shouldOpenPlayerOnResume() &&
                Preferences.openPlayerOnLaunch &&
                !isHiddenByDestination &&
                playerViewModel.queue.isNotEmpty()
            ) {
                expandPanel()
            }
        }
        isRecreated = false
    }

    override fun onPause() {
        super.onPause()
        Preferences.unregisterOnSharedPreferenceChangeListener(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        sideQueueAnimator?.cancel()
        sideQueueAnimator = null
        binding.sheetView.setPanelListener(null)
        miniPlayerFragment = null
        playerFragment = null
    }

    private fun setupNavigationChrome() {
        updateTabs()
        binding.navigationComposeView.setViewCompositionStrategy(
            ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
        )
        val isTabletLayout = resources.isTablet
        binding.navigationComposeView.setContent {
            AudioDeckTheme {
                val surface = MaterialTheme.colorScheme.surface
                val primary = MaterialTheme.colorScheme.primary
                if (isTabletLayout) {
                    AudioDeckNavigationRail(
                        tabs = visibleNavTabsState,
                        selectedDestinationId = selectedNavDestinationIdState,
                        visible = navChromeVisibleState,
                        expanded = navRailExpandedState,
                        hideLabels = true,
                        surfaceColor = surface,
                        primaryColor = primary,
                        onToggleExpanded = { expandRail ->
                            navRailExpandedState = expandRail
                            Preferences.navRailExpanded = expandRail
                        },
                        onSelectTab = { category -> onNavigationTabSelected(category) },
                        onReselectTab = { category -> onNavigationTabReselected(category) },
                        onWidthChangedPx = { railWidth ->
                            binding.sheetView.setNavigationRailWidthPx(railWidth)
                        }
                    )
                } else {
                    FloatingBottomNavigationBar(
                        tabs = visibleNavTabsState,
                        selectedDestinationId = selectedNavDestinationIdState,
                        visible = navChromeVisibleState,
                        expandProgress = playerExpandProgressState,
                        hideLabels = hideNavLabelsState,
                        surfaceColor = surface,
                        primaryColor = primary,
                        onSelectTab = { category -> onNavigationTabSelected(category) },
                        onReselectTab = { category -> onNavigationTabReselected(category) },
                        onBarHeightChangedPx = { barHeightPx ->
                            if (floatingNavBarHeightPx != barHeightPx) {
                                floatingNavBarHeightPx = barHeightPx
                                updateFloatingMiniPlayerOffset(animate = false)
                            }
                        }
                    )
                }
            }
        }
    }

    private fun setupExpandablePanel(savedInstanceState: Bundle?) {
        binding.sheetView.setPanelListener(panelListener)
        updateFloatingMiniPlayerOffset(animate = false)
        if (savedInstanceState == null) {
            binding.sheetView.collapse(animate = false)
            Preferences.panelState = STATE_COLLAPSED
        } else if (
            savedInstanceState.getBoolean(PANEL_EXPANDED) &&
            !savedInstanceState.getBoolean(BOTTOM_SHEET_HIDDEN) &&
            playerViewModel.queue.isNotEmpty()
        ) {
            binding.sheetView.expand(animate = false)
        }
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
                    sidePanelPosition = sideQueuePositionState,
                    useTransparentBackdrop = isCardSideQueueOverlayState,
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
        installPlayerContainerInsetsListener()
        updateSideQueueVisibility(playerViewModel.queue.isNotEmpty())
    }

    private fun installPlayerContainerInsetsListener() {
        val playerContainer = binding.playerContainer
        ViewCompat.setOnApplyWindowInsetsListener(playerContainer) { _, insets ->
            val shown = sideQueueShown == true
            val pos = sideQueuePositionApplied ?: Preferences.sideQueuePosition
            if (!shown || pos.isHorizontalSplit) {
                insets
            } else {
                val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                val statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
                val navBars = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
                val cutout = insets.getInsets(WindowInsetsCompat.Type.displayCutout())
                val builder = WindowInsetsCompat.Builder(insets)
                when (pos) {
                    SideQueuePosition.Top -> {
                        builder.setInsets(
                            WindowInsetsCompat.Type.statusBars(),
                            Insets.of(statusBars.left, 0, statusBars.right, statusBars.bottom)
                        )
                        builder.setInsets(
                            WindowInsetsCompat.Type.systemBars(),
                            Insets.of(sysBars.left, 0, sysBars.right, sysBars.bottom)
                        )
                        builder.setInsets(
                            WindowInsetsCompat.Type.displayCutout(),
                            Insets.of(cutout.left, 0, cutout.right, cutout.bottom)
                        )
                    }
                    SideQueuePosition.Bottom -> {
                        builder.setInsets(
                            WindowInsetsCompat.Type.navigationBars(),
                            Insets.of(navBars.left, navBars.top, navBars.right, 0)
                        )
                        builder.setInsets(
                            WindowInsetsCompat.Type.systemBars(),
                            Insets.of(sysBars.left, sysBars.top, sysBars.right, 0)
                        )
                        builder.setInsets(
                            WindowInsetsCompat.Type.displayCutout(),
                            Insets.of(cutout.left, cutout.top, cutout.right, 0)
                        )
                    }
                    else -> Unit
                }
                builder.build()
            }
        }
    }

    private fun updateSideQueueContainerBackground(color: Int = paletteColor) {
        binding.sideQueueContainer?.setBackgroundColor(
            if (isCardSideQueueOverlayState) android.graphics.Color.TRANSPARENT else color
        )
    }

    fun updateSideQueueVisibility(hasQueue: Boolean = playerViewModel.queue.isNotEmpty()) {
        val container = binding.playerAndQueueContainer ?: return
        val sideQueue = binding.sideQueueContainer ?: return

        val show = Preferences.alwaysShowQueueLargeScreen || (Preferences.showSideQueue && hasQueue)
        val position = Preferences.sideQueuePosition
        val isCardOverlay = ::nowPlayingScreen.isInitialized &&
            shouldUseCardFullBleedSideQueueOverlay(nowPlayingScreen, hasSideQueue = true)
        sideQueuePositionState = position
        isCardSideQueueOverlayState = isCardOverlay
        updateSideQueueContainerBackground()

        if (sideQueueShown == show &&
            sideQueuePositionApplied == position &&
            sideQueueCardOverlayApplied == isCardOverlay
        ) {
            return
        }

        val isFirstApply = sideQueueShown == null
        val positionChanged = sideQueuePositionApplied != position
        val cardOverlayChanged = sideQueueCardOverlayApplied != isCardOverlay
        val targetProgress = if (show) 1f else 0f

        sideQueueShown = show
        sideQueuePositionApplied = position
        sideQueueCardOverlayApplied = isCardOverlay
        ViewCompat.requestApplyInsets(binding.playerContainer)
        onPaletteColorChanged()

        sideQueueAnimator?.cancel()
        sideQueueAnimator = null

        if (isFirstApply || positionChanged || cardOverlayChanged) {
            applySideQueueConstraints(container, position, isCardOverlay)
        }

        if (isFirstApply || !container.isLaidOut || positionChanged || cardOverlayChanged) {
            sideQueue.isVisible = show
            applySideQueueProgress(targetProgress, position, isCardOverlay)
            return
        }

        sideQueue.isVisible = true

        val animator = ValueAnimator.ofFloat(sideQueueProgress, targetProgress).apply {
            duration = 280L
            interpolator = FastOutSlowInInterpolator()
            addUpdateListener { anim ->
                applySideQueueProgress(anim.animatedValue as Float, position, isCardOverlay)
            }
            doOnEnd {
                if (sideQueueShown == false) {
                    sideQueue.isVisible = false
                }
                if (sideQueueAnimator === this) {
                    sideQueueAnimator = null
                }
            }
        }
        sideQueueAnimator = animator
        animator.start()
    }

    private fun applySideQueueConstraints(
        container: ConstraintLayout,
        position: SideQueuePosition,
        isCardOverlay: Boolean
    ) {
        val constraintSet = ConstraintSet()
        constraintSet.clone(container)

        for (viewId in intArrayOf(R.id.side_queue_container, R.id.player_container)) {
            constraintSet.clear(viewId, ConstraintSet.START)
            constraintSet.clear(viewId, ConstraintSet.END)
            constraintSet.clear(viewId, ConstraintSet.TOP)
            constraintSet.clear(viewId, ConstraintSet.BOTTOM)
        }

        constraintSet.connect(R.id.side_queue_container, ConstraintSet.START, ConstraintSet.PARENT_ID, ConstraintSet.START)
        constraintSet.connect(R.id.side_queue_container, ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END)
        constraintSet.connect(R.id.side_queue_container, ConstraintSet.TOP, ConstraintSet.PARENT_ID, ConstraintSet.TOP)
        constraintSet.connect(R.id.side_queue_container, ConstraintSet.BOTTOM, ConstraintSet.PARENT_ID, ConstraintSet.BOTTOM)
        constraintSet.constrainWidth(R.id.side_queue_container, ConstraintSet.MATCH_CONSTRAINT)
        constraintSet.constrainHeight(R.id.side_queue_container, ConstraintSet.MATCH_CONSTRAINT)

        constraintSet.constrainWidth(R.id.player_container, ConstraintSet.MATCH_CONSTRAINT)
        constraintSet.constrainHeight(R.id.player_container, ConstraintSet.MATCH_CONSTRAINT)

        when (position) {
            SideQueuePosition.Left,
            SideQueuePosition.Right -> {
                val queueOnLeft = position == SideQueuePosition.Left

                constraintSet.constrainDefaultWidth(R.id.side_queue_container, ConstraintSet.MATCH_CONSTRAINT_PERCENT)
                constraintSet.constrainPercentWidth(R.id.side_queue_container, SIDE_QUEUE_WIDTH_FRACTION)
                constraintSet.setHorizontalBias(R.id.side_queue_container, if (queueOnLeft) 0f else 1f)

                constraintSet.constrainDefaultHeight(R.id.side_queue_container, ConstraintSet.MATCH_CONSTRAINT_SPREAD)
                constraintSet.constrainPercentHeight(R.id.side_queue_container, 1f)
                constraintSet.setVerticalBias(R.id.side_queue_container, 0.5f)

                constraintSet.connect(R.id.player_container, ConstraintSet.TOP, ConstraintSet.PARENT_ID, ConstraintSet.TOP)
                constraintSet.connect(R.id.player_container, ConstraintSet.BOTTOM, ConstraintSet.PARENT_ID, ConstraintSet.BOTTOM)

                if (isCardOverlay) {
                    constraintSet.connect(R.id.player_container, ConstraintSet.START, ConstraintSet.PARENT_ID, ConstraintSet.START)
                    constraintSet.connect(R.id.player_container, ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END)
                    constraintSet.setGuidelinePercent(R.id.side_queue_guideline, 1f)
                    constraintSet.setGuidelinePercent(R.id.side_queue_horizontal_guideline, 1f)
                } else {
                    if (queueOnLeft) {
                        constraintSet.connect(R.id.player_container, ConstraintSet.START, R.id.side_queue_guideline, ConstraintSet.END)
                        constraintSet.connect(R.id.player_container, ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END)
                    } else {
                        constraintSet.connect(R.id.player_container, ConstraintSet.START, ConstraintSet.PARENT_ID, ConstraintSet.START)
                        constraintSet.connect(R.id.player_container, ConstraintSet.END, R.id.side_queue_guideline, ConstraintSet.START)
                    }

                    val verticalPercent = if (queueOnLeft) {
                        SIDE_QUEUE_WIDTH_FRACTION * sideQueueProgress
                    } else {
                        1f - (SIDE_QUEUE_WIDTH_FRACTION * sideQueueProgress)
                    }
                    constraintSet.setGuidelinePercent(R.id.side_queue_guideline, verticalPercent)
                    constraintSet.setGuidelinePercent(R.id.side_queue_horizontal_guideline, 1f)
                }
            }

            SideQueuePosition.Top,
            SideQueuePosition.Bottom -> {
                val queueOnTop = position == SideQueuePosition.Top

                constraintSet.constrainDefaultWidth(R.id.side_queue_container, ConstraintSet.MATCH_CONSTRAINT_SPREAD)
                constraintSet.constrainPercentWidth(R.id.side_queue_container, 1f)
                constraintSet.setHorizontalBias(R.id.side_queue_container, 0.5f)

                constraintSet.constrainDefaultHeight(R.id.side_queue_container, ConstraintSet.MATCH_CONSTRAINT_PERCENT)
                constraintSet.constrainPercentHeight(R.id.side_queue_container, SIDE_QUEUE_HEIGHT_FRACTION)
                constraintSet.setVerticalBias(R.id.side_queue_container, if (queueOnTop) 0f else 1f)

                constraintSet.connect(R.id.player_container, ConstraintSet.START, ConstraintSet.PARENT_ID, ConstraintSet.START)
                constraintSet.connect(R.id.player_container, ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END)

                if (isCardOverlay) {
                    constraintSet.connect(R.id.player_container, ConstraintSet.TOP, ConstraintSet.PARENT_ID, ConstraintSet.TOP)
                    constraintSet.connect(R.id.player_container, ConstraintSet.BOTTOM, ConstraintSet.PARENT_ID, ConstraintSet.BOTTOM)
                    constraintSet.setGuidelinePercent(R.id.side_queue_horizontal_guideline, 1f)
                    constraintSet.setGuidelinePercent(R.id.side_queue_guideline, 1f)
                } else {
                    if (queueOnTop) {
                        constraintSet.connect(R.id.player_container, ConstraintSet.TOP, R.id.side_queue_horizontal_guideline, ConstraintSet.BOTTOM)
                        constraintSet.connect(R.id.player_container, ConstraintSet.BOTTOM, ConstraintSet.PARENT_ID, ConstraintSet.BOTTOM)
                    } else {
                        constraintSet.connect(R.id.player_container, ConstraintSet.TOP, ConstraintSet.PARENT_ID, ConstraintSet.TOP)
                        constraintSet.connect(R.id.player_container, ConstraintSet.BOTTOM, R.id.side_queue_horizontal_guideline, ConstraintSet.TOP)
                    }

                    val horizontalPercent = if (queueOnTop) {
                        SIDE_QUEUE_HEIGHT_FRACTION * sideQueueProgress
                    } else {
                        1f - (SIDE_QUEUE_HEIGHT_FRACTION * sideQueueProgress)
                    }
                    constraintSet.setGuidelinePercent(R.id.side_queue_horizontal_guideline, horizontalPercent)
                    constraintSet.setGuidelinePercent(R.id.side_queue_guideline, 1f)
                }
            }
        }

        constraintSet.applyTo(container)
    }

    private fun applySideQueueProgress(
        progress: Float,
        position: SideQueuePosition,
        isCardOverlay: Boolean
    ) {
        sideQueueProgress = progress
        sideQueueProgressState = progress
        if (isCardOverlay) {
            binding.sideQueueGuideline?.setGuidelinePercent(1f)
            binding.sideQueueHorizontalGuideline?.setGuidelinePercent(1f)
        } else {
            when (position) {
                SideQueuePosition.Left -> {
                    binding.sideQueueGuideline?.setGuidelinePercent(SIDE_QUEUE_WIDTH_FRACTION * progress)
                }
                SideQueuePosition.Right -> {
                    binding.sideQueueGuideline?.setGuidelinePercent(1f - (SIDE_QUEUE_WIDTH_FRACTION * progress))
                }
                SideQueuePosition.Top -> {
                    binding.sideQueueHorizontalGuideline?.setGuidelinePercent(SIDE_QUEUE_HEIGHT_FRACTION * progress)
                }
                SideQueuePosition.Bottom -> {
                    binding.sideQueueHorizontalGuideline?.setGuidelinePercent(1f - (SIDE_QUEUE_HEIGHT_FRACTION * progress))
                }
            }
        }
        binding.sideQueueContainer?.alpha = progress
    }

    private fun updateSlidingPanelHeight() {
        if (binding.playerAndQueueContainer != null) {
            binding.playerAndQueueContainer?.updateLayoutParams<ViewGroup.LayoutParams> {
                height = ViewGroup.LayoutParams.MATCH_PARENT
            }
            binding.playerContainer.updateLayoutParams<ViewGroup.LayoutParams> {
                height = 0
            }
        }
    }

    private fun updateFloatingMiniPlayerOffset(
        animate: Boolean,
        isBottomNavVisibleOverride: Boolean = navChromeVisibleState
    ) {
        val bottomInsets = windowInsets.getBottomInsets(this).toFloat()
        val chromeBottomMargin = resources.getDimension(R.dimen.floating_chrome_margin_bottom)
        val offsetPx = if (resources.isTablet) {
            bottomInsets + (12f * resources.displayMetrics.density)
        } else if (isBottomNavVisibleOverride) {
            val floatingNavHeight = floatingNavBarHeightPx.takeIf { it > 0 }?.toFloat()
                ?: resources.getDimension(R.dimen.floating_nav_bar_height)
            val gap = resources.getDimension(R.dimen.floating_chrome_gap)
            bottomInsets + chromeBottomMargin + floatingNavHeight + gap
        } else {
            bottomInsets + chromeBottomMargin
        }
        binding.sheetView.setBottomOffsetPx(offsetPx, animate = animate)
    }

    /**
     * @param hideBottomSheet `true` hides the floating mini player. `null` lets the queue decide.
     */
    fun setBottomNavVisibility(
        visible: Boolean,
        animate: Boolean = false,
        hideBottomSheet: Boolean? = null,
    ) {
        isHiddenByDestination = (hideBottomSheet == true)
        val hide = hideBottomSheet ?: shouldHideBottomSheet()
        if (navChromeVisibleState != visible) {
            navChromeVisibleState = visible
        }
        updateFloatingMiniPlayerOffset(
            animate = animate,
            isBottomNavVisibleOverride = visible && !resources.isTablet
        )
        hideBottomSheet(
            hide = hide,
            animate = animate,
            isBottomNavVisible = visible && !resources.isTablet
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
        isBottomNavVisible: Boolean = navChromeVisibleState && !resources.isTablet
    ) {
        val miniPlayerHeight = dip(R.dimen.mini_player_height)
        val bottomInsets = windowInsets.getBottomInsets(this)

        updateFloatingMiniPlayerOffset(
            animate = animate,
            isBottomNavVisibleOverride = isBottomNavVisible
        )

        if (hide) {
            binding.sheetView.setMiniPlayerVisible(visible = false, animate = animate)
            if (panelState == STATE_EXPANDED) {
                binding.sheetView.collapse(animate = animate)
            }
        } else if (playerViewModel.queue.isNotEmpty()) {
            binding.sheetView.setMiniPlayerVisible(visible = true, animate = animate)
        }

        libraryViewModel.setLibraryMargins(
            fabBottomMargin = LibraryMargin(
                margin = miniPlayerHeight,
                additionalSpace = dip(R.dimen.fab_margin_top_left_right),
                bottomInsets = bottomInsets
            ),
            bottomSheetMargin = LibraryMargin(
                margin = miniPlayerHeight,
                bottomInsets = bottomInsets
            )
        )
    }

    fun collapsePanel() {
        binding.sheetView.collapse(animate = true)
    }

    fun expandPanel() {
        binding.sheetView.expand(animate = true)
    }

    override fun shouldApplyAppThemeToSystemBars(): Boolean =
        !::binding.isInitialized || panelState != STATE_EXPANDED

    private fun resolveCurrentAppSurfaceColor(
        palette: PaletteColor? = playerViewModel.miniPlayerPaletteFlow.value,
    ): Int = when (Preferences.generalTheme) {
        GeneralTheme.ALBUM_ART -> (palette ?: Preferences.lastCachedPalette)?.backgroundColor ?: surfaceColor()
        GeneralTheme.CUSTOM -> CustomThemeColorOverlay.resolveStoredColor(this, Preferences.customColorSurface)
        else -> surfaceColor()
    }

    protected open fun onPanelCollapsed() {
        Preferences.isFromPlayer = false
        playerExpandProgressState = 0f
        applyAppThemeSystemBars(resolveCurrentAppSurfaceColor())
        playerFragment?.onHide()
        releaseExpandedPanelFocus()
    }

    protected open fun onPanelExpanded() {
        Preferences.isFromPlayer = true
        playerExpandProgressState = 1f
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
        visibleNavTabsState = Preferences.libraryCategories
            .filter { it.visible }
            .map { it.category }
    }

    fun refreshExpandedPlayerSystemBars() {
        onPaletteColorChanged()
    }

    private fun resolveExpandedStatusBarBackgroundColor(): Int {
        val isSideQueueOnTop =
            sideQueueShown == true &&
                (sideQueuePositionApplied ?: Preferences.sideQueuePosition) == SideQueuePosition.Top
        val isFullBleedArtwork =
            (nowPlayingScreen == NowPlayingScreen.Card || nowPlayingScreen == NowPlayingScreen.Fade) &&
                (playerFragment?.isFullBleedArtworkBehindStatusBar() ?: true)
        if (isSideQueueOnTop && isCardSideQueueOverlayState && isFullBleedArtwork) {
            val topEdge = playerViewModel.miniPlayerPaletteFlow.value?.topEdgeColor
            return if (topEdge != null) {
                ColorUtils.blendARGB(topEdge, paletteColor, CARD_SIDE_QUEUE_TINT_ALPHA)
            } else {
                paletteColor
            }
        }
        val showFullBleedArtAtTop = !isSideQueueOnTop && isFullBleedArtwork
        return if (showFullBleedArtAtTop) {
            playerViewModel.miniPlayerPaletteFlow.value?.topEdgeColor ?: paletteColor
        } else {
            paletteColor
        }
    }

    private fun onPaletteColorChanged() {
        if (::nowPlayingScreen.isInitialized && panelState == STATE_EXPANDED) {
            setLightStatusBar(resolveExpandedStatusBarBackgroundColor().isColorLight)
            setLightNavigationBar(paletteColor.isColorLight)
        }
    }

    private fun handleBackPress(): Boolean {
        if (panelState == STATE_EXPANDED || (panelState == STATE_SETTLING && panelStateBefore != STATE_EXPANDED)) {
            collapsePanel()
            return true
        }
        return false
    }

    override fun onSharedPreferenceChanged(preferences: SharedPreferences, key: String?) {
        when (key) {
            LIBRARY_CATEGORIES -> updateTabs()

            NAV_RAIL_EXPANDED -> navRailExpandedState = Preferences.navRailExpanded

            HIDE_NAV_LABELS -> hideNavLabelsState = Preferences.hideNavLabels

            NOW_PLAYING_SCREEN,
            NOW_PLAYING_SCREEN_FOLDABLE,
            UNIFIED_NPS,
            SIDE_QUEUE_ON_LEFT,
            SIDE_QUEUE_POSITION,
            SHOW_SIDE_QUEUE,
            ALWAYS_SHOW_QUEUE_LARGE_SCREEN,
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
            CUSTOM_HIGHLIGHT -> recreateWithFade()

            MINI_PLAYER_ALBUM_COLORS -> {
                updateSlidingPanelBackground()
                if (!isHiddenByDestination) {
                    hideBottomSheet(shouldHideBottomSheet(), animate = true)
                }
            }

            EXPERIENCE_MODE -> {
                binding.root.post {
                    if (!isFinishing && !isDestroyed) {
                        chooseFragmentForTheme()
                        updateSlidingPanelHeight()
                        updateSlidingPanelBackground()
                        updateSideQueueVisibility(playerViewModel.queue.isNotEmpty())
                        if (!isHiddenByDestination) {
                            hideBottomSheet(shouldHideBottomSheet(), animate = true)
                        }
                    }
                }
            }
        }
    }

    private fun updateSlidingPanelBackground(
        palette: PaletteColor? = playerViewModel.miniPlayerPaletteFlow.value,
    ) {
        val bg = resolveMiniPlayerSurfaceColor(
            palette = palette,
            useAlbumColors = Preferences.miniPlayerAlbumColors,
            defaultSurfaceColor = resolveCurrentAppSurfaceColor(palette),
        )
        binding.sheetView.setPlayerSurfaceColor(bg)
    }

    private fun chooseFragmentForTheme() {
        nowPlayingScreen = Preferences.nowPlayingScreen

        val existing = supportFragmentManager.findFragmentById(R.id.player_container) as? NowPlayingPlayerFragment
        if (existing == null) {
            supportFragmentManager.commit {
                replace(R.id.player_container, NowPlayingPlayerFragment())
            }
            supportFragmentManager.executePendingTransactions()
        }
        playerFragment = whichFragment(R.id.player_container)
        miniPlayerFragment = whichFragment(R.id.mini_player_container)

        updateSlidingPanelBackground()
        onPaletteColorChanged()
    }

    fun checkPostUpdateStatus(): Boolean {
        val currentVersion =
            this.packageManager.getPackageInfo(this.packageName, 0).versionName?.filter { it == '.' || it.isDigit() }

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

        if (prefsMajor == -1 && prefsMinor == -1 && prefsPatch == -1) {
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

    private val panelListener = object : ExpandablePlayerLayout.PanelListener {
        override fun onStateChanged(newState: Int) {
            if (panelStateCurrent != null) {
                panelStateBefore = panelStateCurrent
            }
            panelStateCurrent = newState
            when (newState) {
                STATE_EXPANDED -> onPanelExpanded()
                STATE_COLLAPSED -> onPanelCollapsed()
            }
            Preferences.panelState = newState
        }

        override fun onProgressChanged(progress: Float) {
            playerExpandProgressState = progress
        }
    }

    companion object {
        private const val BOTTOM_SHEET_HIDDEN = "is_bottom_sheet_hidden"
        private const val PANEL_EXPANDED = "is_panel_expanded"
        internal const val SIDE_QUEUE_WIDTH_FRACTION = 0.42f
        internal const val SIDE_QUEUE_HEIGHT_FRACTION = 0.44f
    }
}

internal fun shouldUseCardFullBleedSideQueueOverlay(
    screen: NowPlayingScreen,
    hasSideQueue: Boolean
): Boolean = hasSideQueue && screen == NowPlayingScreen.Card
