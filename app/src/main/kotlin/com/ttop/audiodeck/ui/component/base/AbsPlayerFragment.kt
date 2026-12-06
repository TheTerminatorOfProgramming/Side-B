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

import android.animation.AnimatorSet

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.AnimatedVectorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.*
import android.widget.ImageView
import androidx.annotation.CallSuper
import androidx.annotation.LayoutRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.appcompat.widget.PopupMenu
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.ttop.audiodeck.extensions.media.durationStr
import com.ttop.audiodeck.extensions.showToast
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.toArgb
import androidx.core.os.postDelayed
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.media3.common.DeviceInfo
import androidx.mediarouter.app.MediaRouteChooserDialog
import androidx.mediarouter.app.MediaRouteControllerDialog
import androidx.mediarouter.media.MediaControlIntent
import androidx.mediarouter.media.MediaRouteSelector
import com.google.android.gms.cast.framework.CastContext
import androidx.navigation.findNavController
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import coil3.load
import coil3.request.crossfade
import coil3.request.transformations
import coil3.size.Precision
import coil3.size.Scale
import com.commit451.coiltransformations.BlurTransformation
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.MediaEventBus
import com.ttop.audiodeck.core.model.MediaEvent
import com.ttop.audiodeck.core.model.PaletteColor
import com.ttop.audiodeck.core.model.action.NowPlayingAction
import com.ttop.audiodeck.data.local.EditTarget
import com.ttop.audiodeck.data.model.Genre
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.repository.LyricsRepository
import com.ttop.audiodeck.data.model.lyrics.ParsedLyrics
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
import com.ttop.audiodeck.ui.screen.lyrics.LyricsUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.ttop.audiodeck.extensions.currentFragment
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.media.isArtistNameUnknown
import com.ttop.audiodeck.extensions.navigation.albumDetailArgs
import com.ttop.audiodeck.extensions.navigation.genreDetailArgs
import com.ttop.audiodeck.extensions.navigation.navigateToArtist
import com.ttop.audiodeck.extensions.resources.animateBackgroundColor
import com.ttop.audiodeck.extensions.resources.animateTintColor
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.ui.screen.dashboard.DashboardActivity
import com.ttop.audiodeck.ui.component.menu.MenuBottomSheetDialog
import com.ttop.audiodeck.ui.component.menu.onSongMenu
import com.ttop.audiodeck.ui.screen.MainActivity
import com.ttop.audiodeck.ui.screen.equalizer.EqualizerFragment
import com.ttop.audiodeck.util.oem.SystemMediaControlResolver
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.core.model.player.PlayerColorSchemeMode
import com.ttop.audiodeck.ui.screen.player.PlayerGesturesController
import com.ttop.audiodeck.ui.screen.player.PlayerGesturesController.GestureType
import com.ttop.audiodeck.core.model.player.PlayerTintTarget
import com.ttop.audiodeck.core.model.theme.NowPlayingScreen
import com.ttop.audiodeck.extensions.navigation.findActivityNavController
import com.ttop.audiodeck.extensions.navigation.songDetailArgs
import com.ttop.audiodeck.extensions.whichFragment
import com.ttop.audiodeck.ui.component.preferences.dialog.NowPlayingScreenPreferenceDialog
import com.ttop.audiodeck.ui.screen.equalizer.EqualizerFragmentArgs
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.screen.player.cover.CoverPagerFragment
import com.ttop.audiodeck.ui.screen.queue.QueueFragmentArgs
import com.ttop.audiodeck.ui.screen.tageditor.SongTagEditorActivity
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import kotlin.getValue

/**
 * @author Christians M. A. (mardous)
 */
abstract class AbsPlayerFragment(@LayoutRes layoutRes: Int) : Fragment(layoutRes),
    Toolbar.OnMenuItemClickListener,
    PlayerGesturesController.Listener,
    CoverPagerFragment.Callbacks {

    val playerViewModel: PlayerViewModel by activityViewModel()
    val libraryViewModel: LibraryViewModel by activityViewModel()
    val lyricsViewModel: LyricsViewModel by activityViewModel()

    protected val mediaEventBus: MediaEventBus by inject()
    protected val lyricsRepository: LyricsRepository by inject()

    private var gesturesController: PlayerGesturesController? = null
    private var coverFragment: CoverPagerFragment? = null

    protected abstract val colorSchemeMode: PlayerColorSchemeMode
    protected abstract val playerControlsFragment: AbsPlayerControlsFragment

    protected open val playerToolbar: Toolbar?
        get() = null

    protected open val blurView: ImageView?
        get() = null

    protected open val shadowView: ImageView?
        get() = null

    private var colorAnimatorSet: AnimatorSet? = null

    @CallSuper
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        onCreateChildFragments()
        onPrepareViewGestures(view)
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            mediaEventBus.eventFlow.filter { it == MediaEvent.FavoriteContentChanged }
                .collect {
                    updateIsFavorite(withAnim = true)
                }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.currentSongFlow.collect {
                updateIsFavorite(withAnim = false)
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.colorSchemeFlow.collect { scheme ->
                applyColorScheme(scheme)?.start()
                applyShadow(scheme)
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            combine(
                playerViewModel.currentSongFlow,
                playerViewModel.colorSchemeFlow
            ) { song, scheme -> Pair(song, scheme) }
                .filter { (song, scheme) -> song.id != -1L && scheme != PlayerColorScheme.Unspecified }
                .collect { (song, scheme) ->
                    applyBlur(song, scheme)
                }
        }
    }



    @CallSuper
    protected open fun onCreateChildFragments() {
        coverFragment = whichFragment(R.id.playerAlbumCoverFragment)
        coverFragment?.setCallbacks(this)
    }

    protected open fun onPrepareViewGestures(view: View) {
        gesturesController = PlayerGesturesController(
            context = view.context,
            acceptedGestures = setOf(
                GestureType.Fling(GestureType.Fling.DIRECTION_LEFT),
                GestureType.Fling(GestureType.Fling.DIRECTION_RIGHT)
            ),
            listener = this
        )
        view.setOnTouchListener(gesturesController)
    }

    private fun findOverflowButton(view: View): View? {
        if (view.javaClass.simpleName.contains("OverflowMenuButton") ||
            view.contentDescription?.toString()?.contains("More", ignoreCase = true) == true ||
            view.contentDescription?.toString()?.contains("Option", ignoreCase = true) == true
        ) {
            return view
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                val child = findOverflowButton(view.getChildAt(i))
                if (child != null) return child
            }
        }
        return null
    }

    private fun preparePlayerMenu(menu: Menu) {
        when (Preferences.nowPlayingScreen) {
            NowPlayingScreen.Classic,
            NowPlayingScreen.Simple -> {
                menu.removeItem(R.id.action_sleep_timer)
                menu.removeItem(R.id.action_equalizer)
                menu.removeItem(R.id.action_style)
                menu.removeItem(R.id.action_favorite)
                menu.removeItem(R.id.action_details)
                menu.removeItem(R.id.action_sound_settings)
            }
            NowPlayingScreen.Card -> {
                menu.removeItem(R.id.action_favorite)
            }
            NowPlayingScreen.Full,
            NowPlayingScreen.Compact -> {
                menu.removeItem(R.id.action_favorite)
                menu.removeItem(R.id.action_sleep_timer)
                menu.removeItem(R.id.action_style)
                menu.removeItem(R.id.action_sound_settings)
            }
        }

        val isCasting = playerViewModel.deviceInfoFlow.value.playbackType == DeviceInfo.PLAYBACK_TYPE_REMOTE
        menu.findItem(R.id.media_route_menu_item)?.apply {
            isChecked = isCasting
            setIcon(
                if (isCasting) {
                    androidx.media3.cast.R.drawable.media_route_button_connected
                } else {
                    androidx.media3.cast.R.drawable.media_route_button_disconnected
                }
            )
        }

        val hasSynced = lyricsViewModel.lyricsUiState.value is LyricsUiState.Synced && lyricsViewModel.lyricsUiState.value.id == playerViewModel.currentSong.id
        val alwaysSkip = Preferences.alwaysSkipToFirstVocal
        menu.findItem(R.id.action_skip_to_first_vocal)?.isEnabled = hasSynced && !alwaysSkip
        menu.findItem(R.id.action_lyrics_over_album_art)?.isChecked = Preferences.lyricsOverAlbumArt
        val hasSideQueue = (activity as? AbsSlidingMusicPanelActivity)?.hasSideQueuePanel() == true
        menu.findItem(R.id.action_side_queue_on_left)?.apply {
            isVisible = hasSideQueue
            isChecked = Preferences.sideQueueOnLeft
        }

        val currentLoop = playerViewModel.abLoop
        val activeSongId = playerViewModel.currentSong.id
        menu.findItem(R.id.action_ab_loop)?.apply {
            val matches = currentLoop.matchesSong(activeSongId)
            isChecked = matches && currentLoop.hasStart
            setTitle(
                when {
                    matches && currentLoop.isActive -> R.string.action_ab_loop_clear
                    matches && currentLoop.hasStart -> R.string.action_ab_loop_set_b
                    else -> R.string.action_ab_loop_set_a
                }
            )
        }
    }

    internal fun inflateMenuInView(view: View?): PopupMenu? {
        if (view != null) {
            if (view is Toolbar) {
                view.menu.clear()
                view.inflateMenu(R.menu.menu_now_playing)
                onMenuInflated(view.menu)
                view.setOnMenuItemClickListener { menuItem ->
                    onMenuItemClick(menuItem)
                }
                view.post {
                    val overflowButton = findOverflowButton(view)
                    overflowButton?.setOnClickListener { v ->
                        v.performHapticFeedback()
                        val fragmentActivity = activity ?: return@setOnClickListener
                        MenuBottomSheetDialog.show(
                            fragmentActivity.supportFragmentManager,
                            R.menu.menu_now_playing,
                            primaryColor = playerViewModel.colorScheme.primaryColor,
                            surfaceColor = playerViewModel.colorScheme.surfaceColor,
                            onPrepareMenu = { menu -> preparePlayerMenu(menu) },
                            onMenuItemSelected = { onMenuItemClick(it) }
                        )
                    }
                }
            } else {
                view.setOnClickListener { v ->
                    v.performHapticFeedback()
                    val fragmentActivity = activity ?: return@setOnClickListener
                    MenuBottomSheetDialog.show(
                        fragmentActivity.supportFragmentManager,
                        R.menu.menu_now_playing,
                        primaryColor = playerViewModel.colorScheme.primaryColor,
                        surfaceColor = playerViewModel.colorScheme.surfaceColor,
                        onPrepareMenu = { menu -> preparePlayerMenu(menu) },
                        onMenuItemSelected = { onMenuItemClick(it) }
                    )
                }
            }
        }
        return null
    }

    protected open fun onMenuInflated(menu: Menu) {
        val hasSynced = lyricsViewModel.lyricsUiState.value is LyricsUiState.Synced && lyricsViewModel.lyricsUiState.value.id == playerViewModel.currentSong.id
        val alwaysSkip = Preferences.alwaysSkipToFirstVocal
        menu.findItem(R.id.action_skip_to_first_vocal)?.isEnabled = hasSynced && !alwaysSkip
        menu.findItem(R.id.action_lyrics_over_album_art)?.isChecked = Preferences.lyricsOverAlbumArt
        val hasSideQueue = (activity as? AbsSlidingMusicPanelActivity)?.hasSideQueuePanel() == true
        menu.findItem(R.id.action_side_queue_on_left)?.apply {
            isVisible = hasSideQueue
            isChecked = Preferences.sideQueueOnLeft
        }
    }

    protected fun Menu.setShowAsAction(itemId: Int, mode: Int = MenuItem.SHOW_AS_ACTION_IF_ROOM) {
        findItem(itemId)?.setShowAsAction(mode)
    }

    override fun onMenuItemClick(menuItem: MenuItem): Boolean {
        val currentSong = playerViewModel.currentSong
        return when (menuItem.itemId) {
            R.id.media_route_menu_item -> {
                view?.performHapticFeedback()
                val context = requireContext()
                val isCasting = playerViewModel.deviceInfoFlow.value.playbackType == DeviceInfo.PLAYBACK_TYPE_REMOTE
                if (!SystemMediaControlResolver.openMediaOutputSwitcher(context)) {
                    if (isCasting) {
                        MediaRouteControllerDialog(context).show()
                    } else {
                        val selector = runCatching {
                            CastContext.getSharedInstance()?.mergedSelector
                        }.getOrNull() ?: MediaRouteSelector.Builder()
                            .addControlCategory(MediaControlIntent.CATEGORY_REMOTE_PLAYBACK)
                            .build()
                        MediaRouteChooserDialog(context).apply {
                            routeSelector = selector
                        }.show()
                    }
                }
                true
            }

            R.id.action_favorite -> {
                onQuickActionEvent(NowPlayingAction.ToggleFavoriteState)
                true
            }

            R.id.action_dashboard -> {
                onQuickActionEvent(NowPlayingAction.Dashboard)
                true
            }

            R.id.action_sleep_timer -> {
                onQuickActionEvent(NowPlayingAction.SleepTimer)
                true
            }

            R.id.action_tag_editor -> {
                onQuickActionEvent(NowPlayingAction.TagEditor)
                true
            }

            R.id.action_web_search -> {
                onQuickActionEvent(NowPlayingAction.WebSearch)
                true
            }

            R.id.action_go_to_album -> {
                onQuickActionEvent(NowPlayingAction.OpenAlbum)
                true
            }

            R.id.action_go_to_artist -> {
                onQuickActionEvent(NowPlayingAction.OpenArtist)
                true
            }

            R.id.action_go_to_genre -> {
                libraryViewModel.genreBySong(currentSong).observe(viewLifecycleOwner) { genre ->
                    goToGenre(requireActivity(), genre)
                }
                true
            }

            R.id.action_style -> {
                view?.performHapticFeedback()
                val dialog = NowPlayingScreenPreferenceDialog()
                dialog.show(requireActivity().supportFragmentManager, "NowPlayingScreenDialog")
                true
            }

            R.id.action_equalizer -> {
                if (currentFragment(R.id.fragment_container) is EqualizerFragment) {
                    (activity as? MainActivity)?.collapsePanel()
                } else {
                    goToDestination(
                        activity = requireActivity(),
                        destinationId = R.id.nav_equalizer,
                        args = EqualizerFragmentArgs.Builder()
                            .setFromPlayer(true)
                            .build()
                            .toBundle()
                    )
                }
                true
            }

            R.id.action_sound_settings -> {
                onQuickActionEvent(NowPlayingAction.SoundSettings)
                true
            }

            R.id.action_skip_to_first_vocal -> {
                skipToFirstVocal()
                true
            }

            R.id.action_ab_loop -> {
                view?.performHapticFeedback()
                val updatedLoop = playerViewModel.toggleAbLoopPoint()
                when {
                    updatedLoop.isActive -> {
                        showToast(
                            getString(
                                R.string.ab_loop_active,
                                updatedLoop.startMs!!.durationStr(),
                                updatedLoop.endMs!!.durationStr()
                            )
                        )
                    }
                    updatedLoop.hasStart -> {
                        showToast(
                            getString(
                                R.string.ab_loop_point_a_set,
                                updatedLoop.startMs!!.durationStr()
                            )
                        )
                    }
                    else -> {
                        showToast(R.string.ab_loop_cleared)
                    }
                }
                true
            }

            R.id.action_lyrics_over_album_art -> {
                view?.performHapticFeedback()
                val newValue = !Preferences.lyricsOverAlbumArt
                Preferences.lyricsOverAlbumArt = newValue
                menuItem.isChecked = newValue
                true
            }

            R.id.action_side_queue_on_left -> {
                view?.performHapticFeedback()
                val newValue = !Preferences.sideQueueOnLeft
                Preferences.sideQueueOnLeft = newValue
                menuItem.isChecked = newValue
                true
            }

            else -> currentSong.onSongMenu(this, menuItem, true)
        }
    }

    private fun skipToFirstVocal() {
        lifecycleScope.launch(Dispatchers.IO) {
            val song = playerViewModel.currentSong
            if (song == Song.emptySong) return@launch

            val rawLyrics = lyricsRepository.fileLyrics(song)
                ?: lyricsRepository.embeddedLyrics(song)
                ?: lyricsRepository.storedLyrics(song, true)

            if (rawLyrics != null) {
                when (val parsed = lyricsRepository.parseRawLyrics(song, rawLyrics)) {
                    is ParsedLyrics.Synced -> {
                        val firstLineStart = parsed.lyrics.lines.firstOrNull { !it.isEmpty }?.start
                            ?: parsed.lyrics.lines.firstOrNull()?.start
                        if (firstLineStart != null) {
                            val targetPos = (firstLineStart - parsed.lyrics.offset).coerceAtLeast(0L)
                            withContext(Dispatchers.Main) {
                                playerViewModel.seekTo(targetPos)
                                showToast(R.string.skipped_to_first_vocal)
                            }
                        }
                    }
                    else -> {}
                }
            }
        }
    }

    override fun gestureDetected(gestureType: GestureType): Boolean {
        val isDoubleTapLyrics = Preferences.lyricsGestureDoubleTap
        return when (gestureType) {
            is GestureType.Tap -> {
                view?.performHapticFeedback()
                onQuickActionEvent(NowPlayingAction.TogglePlayState)
            }

            is GestureType.LongPress -> {
                view?.performHapticFeedback()
                !isDoubleTapLyrics && onQuickActionEvent(NowPlayingAction.Lyrics)
            }

            is GestureType.DoubleTap -> {
                when (gestureType.type) {
                    GestureType.DoubleTap.TYPE_LEFT_EDGE -> onQuickActionEvent(NowPlayingAction.SeekBackward)
                    GestureType.DoubleTap.TYPE_RIGHT_EDGE -> onQuickActionEvent(NowPlayingAction.SeekForward)
                    GestureType.DoubleTap.TYPE_CENTER -> {
                        view?.performHapticFeedback()
                        isDoubleTapLyrics && onQuickActionEvent(NowPlayingAction.Lyrics)
                    }
                    else -> false
                }
            }

            else -> false
        }
    }

    override fun onColorChanged(color: PaletteColor) {
        playerViewModel.generatePlayerScheme(requireContext(), colorSchemeMode, color)
    }

    protected abstract fun getTintTargets(scheme: PlayerColorScheme): List<PlayerTintTarget>

    protected open fun getExtraColorAnimators(scheme: PlayerColorScheme): List<android.animation.Animator> =
        emptyList()

    private var partialSheetBorderDrawable: GradientDrawable? = null
    private var partialSheetFillDrawable: GradientDrawable? = null
    private var partialSheetFillColor: Int? = null
    private var partialSheetStrokeColor: Int? = null

    private fun applyColorScheme(scheme: PlayerColorScheme): AnimatorSet? {
        cancelColorAnimator()
        colorAnimatorSet = AnimatorSet()
            .setDuration(scheme.mode.preferredAnimDuration)
            .apply {
                val tintTargets = getTintTargets(scheme).mapTo(mutableListOf()) {
                    if (it.isSurface) {
                        it.target.animateBackgroundColor(it.newColor)
                    } else {
                        it.target.animateTintColor(
                            it.oldColor,
                            it.newColor,
                            isForeground = it.isForeground,
                            isIconButton = it.isIcon
                        )
                    }
                }
                tintTargets.addAll(getExtraColorAnimators(scheme))
                blurView?.let {
                    if (scheme.blurToken.isBlur) {
                        tintTargets.add(
                            it.animateTintColor(
                                fromColor = it.foregroundTintList?.defaultColor
                                    ?: Color.TRANSPARENT,
                                toColor = scheme.surfaceColor,
                                isForeground = true
                            )
                        )
                    }
                }
                playTogether(tintTargets)
            }
        return colorAnimatorSet
    }

    private fun cancelColorAnimator() {
        colorAnimatorSet?.cancel()
        colorAnimatorSet = null
    }

    private fun applyBlur(song: Song, scheme: PlayerColorScheme) {
        blurView?.let {
            if (scheme.blurToken.isBlur) {
                it.isVisible = true
                it.load(song) {
                    size(256)
                    precision(Precision.INEXACT)
                    scale(Scale.FILL)
                    memoryCacheKey("nowplaying:song:${song.id}")
                    crossfade(500)
                    transformations(
                        BlurTransformation(
                            context = it.context,
                            radius = scheme.blurToken.blurRadius.coerceIn(0f, 25f)
                        )
                    )
                }
            } else {
                it.isGone = true
                it.setImageDrawable(null)
            }
        }
    }

    private fun applyShadow(scheme: PlayerColorScheme) {
        val drawable =  if (Preferences.nowPlayingScreen == NowPlayingScreen.Simple) {
            GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    scheme.primary.toArgb(),
                    scheme.surface.toArgb()
                )
            )
        }else {
          GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    scheme.surface.toArgb(),
                    scheme.primary.toArgb()
                )
            )
        }

        shadowView?.foreground = drawable

        shadowView?.let {
            if (scheme.shadowToken.isShadow) {
                it.visibility = View.VISIBLE
            } else {
                it.visibility = View.GONE
            }
        }
    }

    /**
     * Clips partial-height player sheets (Compact & Simple) to rounded top corners so
     * gradients, blur layers, and backgrounds match the sheet silhouette cleanly.
     */
    protected fun setupPartialSheetOutline(rootView: View, cornerRadiusDp: Float = 24f) {
        val radiusPx = cornerRadiusDp * rootView.resources.displayMetrics.density
        rootView.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height + radiusPx.toInt(), radiusPx)
            }
        }
        rootView.clipToOutline = true
    }

    /**
     * Applies and smoothly animates a top-rounded surface with a subtle top-edge outline on
     * partial-height player sheets so they stay clearly separated from the underlying song list
     * in App Theme (MD3, light, dark, and custom themes) as well as vibrant color schemes.
     */
    protected fun createPartialSheetColorAnimator(
        rootView: View,
        scheme: PlayerColorScheme,
        cornerRadiusDp: Float = 24f,
        strokeWidthDp: Float = 1.5f
    ): android.animation.Animator {
        val ctx = rootView.context
        val density = ctx.resources.displayMetrics.density
        val radiusPx = cornerRadiusDp * density
        val strokePx = (strokeWidthDp * density).toInt().coerceAtLeast(1)
        val radii = floatArrayOf(radiusPx, radiusPx, radiusPx, radiusPx, 0f, 0f, 0f, 0f)

        val targetFillColor = scheme.surfaceColor
        val strokeAlpha = if (scheme.mode == PlayerColorSchemeMode.AppTheme) 0.28f else 0.16f
        val targetStrokeColor = androidx.core.graphics.ColorUtils.setAlphaComponent(
            scheme.primaryColor,
            (255 * strokeAlpha).toInt().coerceIn(0, 255)
        )

        val borderDrawable = partialSheetBorderDrawable ?: GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = radii
            setColor(targetStrokeColor)
        }.also { partialSheetBorderDrawable = it }

        val fillDrawable = partialSheetFillDrawable ?: GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = radii
            setColor(targetFillColor)
        }.also { partialSheetFillDrawable = it }

        if (rootView.background !is LayerDrawable) {
            rootView.background = LayerDrawable(arrayOf(borderDrawable, fillDrawable)).apply {
                setLayerInset(1, 0, strokePx, 0, 0)
            }
        }

        val startFillColor = partialSheetFillColor ?: targetFillColor
        val startStrokeColor = partialSheetStrokeColor ?: targetStrokeColor

        return android.animation.ValueAnimator.ofFloat(0f, 1f).apply {
            addUpdateListener { animator ->
                val fraction = animator.animatedFraction
                val currentFill = androidx.core.graphics.ColorUtils.blendARGB(
                    startFillColor,
                    targetFillColor,
                    fraction
                )
                val currentStroke = androidx.core.graphics.ColorUtils.blendARGB(
                    startStrokeColor,
                    targetStrokeColor,
                    fraction
                )
                borderDrawable.setColor(currentStroke)
                fillDrawable.setColor(currentFill)
                partialSheetFillColor = currentFill
                partialSheetStrokeColor = currentStroke
            }
        }
    }

    override fun onDestroyView() {
        cancelColorAnimator()
        partialSheetBorderDrawable = null
        partialSheetFillDrawable = null
        partialSheetFillColor = null
        partialSheetStrokeColor = null
        coverFragment = null
        super.onDestroyView()
    }

    internal fun onQuickActionEvent(action: NowPlayingAction): Boolean {
        val currentSong = playerViewModel.currentSong
        return when (action) {
            NowPlayingAction.OpenAlbum -> {
                goToAlbum(requireActivity(), currentSong)
                true
            }

            NowPlayingAction.OpenArtist -> {
                goToArtist(requireActivity(), currentSong)
                true
            }

            NowPlayingAction.OpenPlayQueue -> {
                requireView().performHapticFeedback()
                val panelActivity = activity as? AbsSlidingMusicPanelActivity
                if (panelActivity?.hasSideQueuePanel() == true) {
                    panelActivity.toggleSideQueuePanel()
                } else {
                    goToDestination(
                        activity = requireActivity(),
                        destinationId = R.id.nav_queue,
                        args = QueueFragmentArgs.Builder()
                            .setFromPlayer(true)
                            .build()
                            .toBundle(),
                        hidePlayer = false
                    )
                }
                true
            }

            NowPlayingAction.TogglePlayState -> {
                playerViewModel.togglePlayPause()
                true
            }

            NowPlayingAction.WebSearch -> {
                findNavController() .navigate(R.id.nav_web_search, songDetailArgs(currentSong))
                true
            }

            NowPlayingAction.Lyrics -> {
                if (coverFragment?.isAllowedToLoadLyrics == true) {
                    coverFragment?.toggleLyrics()
                }
                true
            }

            NowPlayingAction.ToggleFavoriteState -> {
                toggleFavorite()
                true
            }

            NowPlayingAction.TagEditor -> {
                val tagEditorIntent = Intent(requireContext(), SongTagEditorActivity::class.java)
                tagEditorIntent.putExtra(AbsTagEditorActivity.EXTRA_TARGET, EditTarget.song(currentSong))
                startActivity(tagEditorIntent)
                true
            }

            NowPlayingAction.SleepTimer -> {
              findActivityNavController(R.id.fragment_container)
                    .navigate(R.id.nav_sleep_timer)
                true
            }

            NowPlayingAction.SoundSettings -> {
                findNavController().navigate(R.id.nav_sound_settings)
                true
            }

            NowPlayingAction.SeekBackward -> {
                playerViewModel.seekBack()
                true
            }

            NowPlayingAction.SeekForward -> {
                playerViewModel.seekForward()
                true
            }

            NowPlayingAction.StyleSettings -> {
                view?.performHapticFeedback()
                val dialog = NowPlayingScreenPreferenceDialog()
                dialog.show(requireActivity().supportFragmentManager, "NowPlayingScreenDialog")
                true
            }

            NowPlayingAction.Dashboard -> {
                view?.performHapticFeedback()
                startActivity(Intent(requireContext(), DashboardActivity::class.java))
                true
            }
        }
    }

    fun onShow() {
        coverFragment?.showLyrics()
        playerControlsFragment.onShow()
    }

    fun onHide() {
        coverFragment?.hideLyrics()
        playerControlsFragment.onHide()
    }

    protected fun getTintedDrawable(
        drawableRes: Int,
        color: Int = playerViewModel.colorScheme.surfaceColor
    ) = AppCompatResources.getDrawable(requireContext(), drawableRes).also {
        it?.setTint(color)
    }

    protected fun Menu.onIsFavoriteChanged(isFavorite: Boolean, withAnimation: Boolean) {
        val iconRes = if (withAnimation) {
            if (isFavorite) R.drawable.avd_favorite else R.drawable.avd_unfavorite
        } else {
            if (isFavorite) R.drawable.ic_favorite_24dp else R.drawable.ic_favorite_outline_24dp
        }
        val titleRes = if (isFavorite) R.string.action_remove_from_favorites else R.string.action_add_to_favorites

        findItem(R.id.action_favorite)?.apply {
            setTitle(titleRes)
            icon = getTintedDrawable(iconRes).also {
                if (it is AnimatedVectorDrawable) {
                    it.start()
                }
            }
        }
    }

    protected open fun onIsFavoriteChanged(isFavorite: Boolean, withAnimation: Boolean) {
        playerToolbar?.menu?.onIsFavoriteChanged(isFavorite, withAnimation)
    }

    private fun updateIsFavorite(song: Song = playerViewModel.currentSong, withAnim: Boolean = false) {
        libraryViewModel.isSongFavorite(song).observe(viewLifecycleOwner) { isFavorite ->
            onIsFavoriteChanged(isFavorite, withAnim)
        }
    }

    private fun toggleFavorite() {
        playerViewModel.toggleFavorite()
    }

    fun setViewAction(view: View, action: NowPlayingAction) {
        view.setOnClickListener { onQuickActionEvent(action) }
    }

    fun getSongArtist(song: Song): CharSequence {
        val artistName = song.displayArtistName()
        return artistName
    }

    fun isExtraInfoEnabled(): Boolean =
        Preferences.displayExtraInfo && Preferences.nowPlayingExtraInfoList.any { it.isEnabled }

    fun getNextSongInfo(nextSong: Song): String {
        return if (nextSong != Song.emptySong) {
            if (!nextSong.isArtistNameUnknown()) {
                getString(R.string.next_song_x_by_artist_x, nextSong.title, nextSong.displayArtistName())
            } else {
                getString(R.string.next_song_x, nextSong.title)
            }
        } else {
            getString(R.string.list_end)
        }
    }

    fun getNextSongInfoSimple(nextSong: Song): String {
        return if (nextSong != Song.emptySong) {
            if (!nextSong.isArtistNameUnknown()) {
                getString(R.string.next_song_x_by_artist_x_simple, nextSong.title, nextSong.displayArtistName())
            } else {
                getString(R.string.next_song_x_simple, nextSong.title)
            }
        } else {
            getString(R.string.list_end)
        }
    }
}

fun goToArtist(activity: Activity, song: Song) {
    navigateToArtist(activity, song) { args ->
        goToDestination(
            activity,
            R.id.nav_artist_detail,
            args,
            removeTransition = true,
            singleTop = false
        )
    }
}

fun goToAlbum(activity: Activity, song: Song) {
    goToDestination(
        activity,
        R.id.nav_album_detail,
        albumDetailArgs(song.albumId),
        removeTransition = true,
        singleTop = false
    )
}

fun goToGenre(activity: Activity, genre: Genre) {
    goToDestination(
        activity,
        R.id.nav_genre_detail,
        genreDetailArgs(genre),
        singleTop = false
    )
}

fun goToDestination(
    activity: Activity,
    destinationId: Int,
    args: Bundle? = null,
    hidePlayer: Boolean = true,
    removeTransition: Boolean = false,
    singleTop: Boolean = true
) {
    if (activity !is MainActivity) return
    activity.apply {
        if (removeTransition) {
            currentFragment(R.id.fragment_container)?.exitTransition = null
        }

        if (hidePlayer) {
            setBottomNavVisibility(false)
            if (getBottomSheetBehavior().state == BottomSheetBehavior.STATE_EXPANDED) {
                collapsePanel()
            }
        }

        Handler(Looper.getMainLooper()).postDelayed(250) {
            val navOptions = when {
                singleTop -> navOptions { launchSingleTop = true }
                else -> null
            }
            findNavController(R.id.fragment_container)
                .navigate(destinationId, args, navOptions)
        }
    }
}