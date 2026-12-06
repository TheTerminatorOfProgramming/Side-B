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
import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.View.OnTouchListener
import android.view.ViewConfiguration
import android.widget.TextView
import androidx.annotation.LayoutRes
import androidx.fragment.app.Fragment
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.C
import androidx.media3.common.Player
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.slider.Slider
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.action.NowPlayingAction
import com.ttop.audiodeck.core.model.player.ProgressState
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.extensions.media.durationStr
import com.ttop.audiodeck.extensions.resources.applyColor
import com.ttop.audiodeck.extensions.resources.setMarquee
import com.ttop.audiodeck.ui.component.preferences.dialog.NowPlayingExtraInfoPreferenceDialog
import com.ttop.audiodeck.ui.screen.MainActivity
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.core.model.player.PlayerTintTarget
import com.ttop.audiodeck.extensions.getShapeAppearanceModel
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.util.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import java.lang.ref.WeakReference
import kotlin.math.abs

/**
 * @author Christians M. A. (mardous)
 */
abstract class AbsPlayerControlsFragment(@LayoutRes layoutRes: Int) : Fragment(layoutRes),
    View.OnClickListener,
    View.OnLongClickListener,
    SharedPreferences.OnSharedPreferenceChangeListener,
    SkipButtonTouchHandler.Callback {

    val playerViewModel: PlayerViewModel by activityViewModel()

    protected var playerFragment: AbsPlayerFragment? = null
    protected open val playPauseFab: FloatingActionButton? = null
    protected open val progressSlider: Slider? = null
    protected open val repeatButton: MaterialButton? = null
    protected open val shuffleButton: MaterialButton? = null
    protected open val songTotalTime: TextView? = null
    protected open val songCurrentProgress: TextView? = null
    protected open val songTitleView: TextView? = null
    protected open val songArtistView: TextView? = null
    protected open val songInfoView: TextView? = null

    protected open val nextButton: View? = null
    protected open val previousButton: View? = null

    protected val isShuffleModeOn: Boolean
        get() = playerViewModel.shuffleModeEnabled

    protected val isRepeatModeOn: Boolean
        get() = playerViewModel.repeatMode != Player.REPEAT_MODE_OFF

    private var lastPlaybackControlsColor: Int = 0
    private var lastDisabledPlaybackControlsColor: Int = 0

    private var isShown = false
    private var isTrackingTouch = false
    private var pendingSeekTargetMs: Long? = null
    private var pendingSeekSetAtMs: Long = 0L
    private var lastSongId: Long = -1L

    override fun onAttach(context: Context) {
        super.onAttach(context)
        playerFragment = parentFragment as? AbsPlayerFragment
            ?: error("${javaClass.name} must be a child of ${AbsPlayerFragment::class.java.name}")
    }

    override fun onDetach() {
        super.onDetach()
        playerFragment = null
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.layoutDirection = View.LAYOUT_DIRECTION_LTR
        view.isClickable = true
        view.isFocusable = true
        view.setOnClickListener {
            // Consume background touches so they do not fall through to lyrics/cover behind
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.colorSchemeFlow.collect { _ ->
                getLastPlaybackControlsColors()
                getLastDisabledPlaybackControlsColors()
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            combine(playerViewModel.currentSongFlow, playerViewModel.nextSongFlow)
            { currentSong, nextSong -> Pair(currentSong, nextSong) }.collect { (current, next) ->
                if (current.id != lastSongId) {
                    lastSongId = current.id
                    isTrackingTouch = false
                    pendingSeekTargetMs = null
                }
                onSongInfoChanged(current, next)
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.extraInfoFlow.collect { extraInfo ->
                onExtraInfoChanged(extraInfo)
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.isPlayingFlow.collect { isPlaying ->
                onUpdatePlayPause(isPlaying)
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.repeatModeFlow.collect { repeatMode ->
                onUpdateRepeatMode(repeatMode)
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.shuffleModeFlow.collect { shuffleMode ->
                onUpdateShuffleMode(shuffleMode)
            }
        }
        // Observe queue, position, repeat mode, and progress to disable the next button when playing
        // the last song and the previous button when playing the first song (when repeat mode is off
        // and disabled for the first 5 seconds only, then enabled to allow restarting the current track).
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            combine(
                playerViewModel.queueFlow,
                playerViewModel.positionFlow,
                playerViewModel.repeatModeFlow,
                playerViewModel.progressFlow
            ) { queue, position, repeatMode, progress ->
                val isOff = repeatMode == Player.REPEAT_MODE_OFF
                val isLast = isOff && (queue.isEmpty() || position.current >= queue.size - 1)
                val isFirst = isOff && (queue.isEmpty() || position.current <= 0)

                val currentProgress = if (progress == C.TIME_UNSET) 0L else progress
                val isPreviousDisabled = isFirst && currentProgress <= 5000L

                Pair(isLast, isPreviousDisabled)
            }.collect { (isLast, isPreviousDisabled) ->
                nextButton?.let { button ->
                    button.isEnabled = !isLast
                    button.alpha = if (!isLast) 1.0f else 0.38f
                }
                previousButton?.let { button ->
                    button.isEnabled = !isPreviousDisabled
                    button.alpha = if (!isPreviousDisabled) 1.0f else 0.38f
                }
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            combine(
                playerViewModel.progressFlow,
                playerViewModel.durationFlow
            ) { progress, duration -> ProgressState(progress, duration) }
                .filter { progress -> progress.mayUpdateUI }
                .collectLatest { progress ->
                    onUpdateSlider(progress.progress, progress.total)
                }
        }
        Preferences.registerOnSharedPreferenceChangeListener(this)
    }

    override fun onStart() {
        super.onStart()
        playPauseFab?.shapeAppearanceModel = requireContext().getShapeAppearanceModel(
            com.google.android.material.R.style.ShapeAppearance_Material3_Corner_Large,
            R.style.CircularShapeAppearance
        )

        songTotalTime?.setOnClickListener(this)
        songInfoView?.setOnLongClickListener(this)
        setUpProgressSlider()
    }

    protected fun setupWaveformSeekBar() {
        val waveformSeekBarView =
            view?.findViewById<androidx.compose.ui.platform.ComposeView>(R.id.waveformSeekBarView)
                ?: return

        if (waveformSeekBarView.getTag() != true) {
            waveformSeekBarView.setTag(true)
            waveformSeekBarView.setViewCompositionStrategy(
                androidx.compose.ui.platform.ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            waveformSeekBarView.setContent {
                com.ttop.audiodeck.ui.theme.AudioDeckTheme {
                    val context = LocalContext.current
                    val currentSong by playerViewModel.currentSongFlow.collectAsStateWithLifecycle()
                    val progress by playerViewModel.progressFlow.collectAsStateWithLifecycle()
                    val isPlaying by playerViewModel.isPlayingFlow.collectAsStateWithLifecycle()
                    val abLoop by playerViewModel.abLoopFlow.collectAsStateWithLifecycle()
                    val waveformState by playerViewModel.waveformStateFlow.collectAsStateWithLifecycle()

                    val songDuration = currentSong.duration.takeIf { it > 0L }
                        ?: playerViewModel.duration.coerceAtLeast(0L)
                    val safeProgress = progress.coerceAtLeast(0L)
                    val fraction = if (songDuration > 0L) (safeProgress.toFloat() / songDuration.toFloat()).coerceIn(0f, 1f) else 0f

                    val activeSongId = currentSong.id
                    val cachedAmplitudes = androidx.compose.runtime.remember(
                        activeSongId,
                        currentSong.dateModified.time
                    ) {
                        com.ttop.audiodeck.playback.WaveformExtractor.getCachedWaveform(
                            songId = activeSongId,
                            dateModified = currentSong.dateModified.time
                        )
                    }
                    val readyState = waveformState as? PlayerViewModel.WaveformState.Ready
                    val isWaveformReady = cachedAmplitudes != null ||
                        (readyState != null && readyState.songId == activeSongId)
                    val extractedWaveform = cachedAmplitudes
                        ?: readyState?.takeIf { it.songId == activeSongId }?.amplitudes

                    val loopStartFraction = if (abLoop.matchesSong(activeSongId) && songDuration > 0L) {
                        abLoop.startMs?.let { (it.toFloat() / songDuration.toFloat()).coerceIn(0f, 1f) }
                    } else null
                    val loopEndFraction = if (abLoop.matchesSong(activeSongId) && songDuration > 0L) {
                        abLoop.endMs?.let { (it.toFloat() / songDuration.toFloat()).coerceIn(0f, 1f) }
                    } else null

                    val colorScheme by playerViewModel.colorSchemeFlow.collectAsStateWithLifecycle(
                        initialValue = PlayerColorScheme.themeColorScheme(context)
                    )
                    val primaryColor = colorScheme.primary

                    com.ttop.audiodeck.ui.component.compose.WaveformSeekBar(
                        progress = fraction,
                        isPlaying = isPlaying,
                        songId = activeSongId,
                        amplitudes = extractedWaveform,
                        isWaveformReady = isWaveformReady,
                        loopStartFraction = loopStartFraction,
                        loopEndFraction = loopEndFraction,
                        onStartTrackingTouch = {
                            isTrackingTouch = true
                            pendingSeekTargetMs = null
                        },
                        onProgressChange = { newFraction ->
                            if (songDuration > 0L) {
                                val target = (newFraction * songDuration).toLong().coerceIn(0L, songDuration)
                                updateTimeLabels(target, songDuration)
                            }
                        },
                        onSeek = { newFraction ->
                            if (songDuration > 0L) {
                                val target = (newFraction * songDuration).toLong().coerceIn(0L, songDuration)
                                updateTimeLabels(target, songDuration)
                                pendingSeekTargetMs = target
                                pendingSeekSetAtMs = SystemClock.elapsedRealtime()
                                playerViewModel.seekTo(target)
                            }
                        },
                        onStopTrackingTouch = {
                            isTrackingTouch = false
                        },
                        progressColor = primaryColor,
                        waveColor = primaryColor.copy(alpha = 0.35f)
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val isShown = (activity as? MainActivity)?.panelState == STATE_EXPANDED
        if (isShown) {
            onShow()
        } else {
            onHide()
        }

        setupWaveformSeekBar()
    }

    override fun onLongClick(view: View): Boolean {
        if (view.id == R.id.songInfo) {
            NowPlayingExtraInfoPreferenceDialog().show(childFragmentManager, "NOW_PLAYING_EXTRA_INFO")
            return true
        }
        return false
    }

    override fun onSkipButtonHold(direction: Int) {
        when (direction) {
            SkipButtonTouchHandler.DIRECTION_NEXT -> {
                playerViewModel.seekForward()
                requireView().performHapticFeedback()
            }
            SkipButtonTouchHandler.DIRECTION_PREVIOUS -> {
                playerViewModel.seekBack()
                requireView().performHapticFeedback()
            }
        }
    }

    override fun onSkipButtonTap(direction: Int) {
        when (direction) {
            SkipButtonTouchHandler.DIRECTION_NEXT -> {
                playerViewModel.seekToNext()
                requireView().performHapticFeedback()
            }
            SkipButtonTouchHandler.DIRECTION_PREVIOUS -> {
                playerViewModel.seekToPrevious()
                requireView().performHapticFeedback()
            }
        }
    }

    protected fun getSkipButtonTouchHandler(direction: Int): SkipButtonTouchHandler {
        return SkipButtonTouchHandler(direction, this)
    }

    private fun setUpProgressSlider() {
        progressSlider?.clearOnChangeListeners()
        progressSlider?.clearOnSliderTouchListeners()
        progressSlider?.addOnChangeListener { _, progress: Float, fromUser: Boolean ->
            if (fromUser) {
                updateTimeLabels(progress.toLong(), playerViewModel.duration)
            }
        }
        progressSlider?.addOnSliderTouchListener(object : Slider.OnSliderTouchListener {
            override fun onStartTrackingTouch(slider: Slider) {
                isTrackingTouch = true
                pendingSeekTargetMs = null
            }

            override fun onStopTrackingTouch(slider: Slider) {
                val target = slider.value.toLong().coerceAtLeast(0L)
                updateTimeLabels(target, playerViewModel.duration)
                pendingSeekTargetMs = target
                pendingSeekSetAtMs = SystemClock.elapsedRealtime()
                isTrackingTouch = false
                playerViewModel.seekTo(target)
            }
        })
    }

    private fun onUpdateSlider(progress: Long, total: Long) {
        if (isTrackingTouch) return
        val safeProgress = progress.coerceAtLeast(0L)
        val pendingTarget = pendingSeekTargetMs
        if (pendingTarget != null) {
            val elapsed = SystemClock.elapsedRealtime() - pendingSeekSetAtMs
            if (abs(safeProgress - pendingTarget) <= SEEK_SETTLE_TOLERANCE_MS ||
                elapsed >= SEEK_SETTLE_TIMEOUT_MS
            ) {
                pendingSeekTargetMs = null
            } else {
                return
            }
        }
        updateTimeLabels(safeProgress, total)
    }

    private fun updateTimeLabels(progress: Long, total: Long) {
        val safeProgress = progress.coerceAtLeast(0L)
        val songDuration = (playerViewModel.currentSong.duration).takeIf { it > 0L }
            ?: total.coerceAtLeast(0L)
        songCurrentProgress?.text = safeProgress.durationStr()
        songTotalTime?.text = (songDuration - safeProgress).coerceAtLeast(0L).durationStr()
    }

    protected abstract fun onSongInfoChanged(currentSong: Song, nextSong: Song)

    protected abstract fun onExtraInfoChanged(extraInfo: String?)

    protected abstract fun onUpdatePlayPause(isPlaying: Boolean)

   open fun setPlaybackControlsColors(playbackColor: Int, disabledPlaybackColor: Int) {
       lastPlaybackControlsColor = playbackColor
       lastDisabledPlaybackControlsColor = disabledPlaybackColor
   }

    open fun getLastPlaybackControlsColors(): Int {
        return lastPlaybackControlsColor
    }

    open fun getLastDisabledPlaybackControlsColors(): Int {
        return lastDisabledPlaybackControlsColor
    }

    open fun onUpdateRepeatMode(repeatMode: Int) {
        val iconResource = when (repeatMode) {
            Player.REPEAT_MODE_ONE -> R.drawable.ic_repeat_one_24dp
            else -> R.drawable.ic_repeat_24dp
        }
        repeatButton?.let {
            it.setIconResource(iconResource)
            it.applyColor(
                getPlaybackControlsColor(repeatMode != Player.REPEAT_MODE_OFF),
                isIconButton = true
            )
        }
    }

    open fun onUpdateShuffleMode(shuffleModeEnabled: Boolean) {
        shuffleButton?.applyColor(
            getPlaybackControlsColor(shuffleModeEnabled),
            isIconButton = true
        )
    }

    fun setMarquee(vararg textView: TextView?, marquee: Boolean) {
        if (isShown) {
            val scrollingTextEnabled = Preferences.enableScrollingText
            textView.forEach { it?.setMarquee(marquee && scrollingTextEnabled) }
        }
    }

    /**
     * Called to notify that the player has been expanded.
     */
    internal open fun onShow() {
        isShown = true
        setMarquee(songTitleView, songArtistView, songInfoView, marquee = true)
    }

    /**
     * Called to notify that the player has been collapsed.
     */
    internal open fun onHide() {
        isShown = false
        setMarquee(songTitleView, songArtistView, songInfoView, marquee = false)
    }

    abstract fun getTintTargets(scheme: PlayerColorScheme): List<PlayerTintTarget>

    protected fun setViewAction(view: View, action: NowPlayingAction) =
        playerFragment?.setViewAction(view, action)

    protected fun getSongArtist(song: Song) =
        playerFragment?.getSongArtist(song)

    protected fun getNextSongInfo(nextSong: Song) =
        playerFragment?.getNextSongInfo(nextSong)

    protected fun getNextSongInfoSimple(nextSong: Song) =
        playerFragment?.getNextSongInfoSimple(nextSong)

    protected fun isExtraInfoEnabled() =
        playerFragment?.isExtraInfoEnabled() ?: false

    protected fun getPlaybackControlsColor(
        isEnabled: Boolean,
        controlColor: Int = lastPlaybackControlsColor,
        disabledControlColor: Int = lastDisabledPlaybackControlsColor
    ) = if (isEnabled) controlColor else disabledControlColor

    override fun onSharedPreferenceChanged(preferences: SharedPreferences, key: String?) {
        when (key) {
            ENABLE_SCROLLING_TEXT -> {
                val marquee = preferences.getBoolean(key, false)
                setMarquee(songTitleView, songArtistView, songInfoView, marquee = marquee)
            }
            DISPLAY_EXTRA_INFO,
            EXTRA_INFO -> {
                lifecycleScope.launch {
                    val extraInfo = withContext(Dispatchers.IO) {
                        playerViewModel.getExtraInfo(playerViewModel.currentSong)
                    }
                    onExtraInfoChanged(extraInfo)
                }
            }

        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        isTrackingTouch = false
        pendingSeekTargetMs = null
        Preferences.unregisterOnSharedPreferenceChangeListener(this)
    }

    companion object {
        private const val SEEK_SETTLE_TOLERANCE_MS = 1500L
        private const val SEEK_SETTLE_TIMEOUT_MS = 1500L
    }
}

class SkipButtonTouchHandler(
    private val direction: Int,
    private val callback: Callback
) : OnTouchListener {

    interface Callback {
        fun onSkipButtonHold(direction: Int)
        fun onSkipButtonTap(direction: Int)
    }

    private val handler = Handler(Looper.getMainLooper())
    private var isHolding = false
    private var touchedViewRef: WeakReference<View>? = null
    private var touchSlop: Int = -1

    private val repeatRunnable = object : Runnable {
        override fun run() {
            val view = touchedViewRef?.get()
            if (view != null && view.isEnabled) {
                isHolding = true
                callback.onSkipButtonHold(direction)
                handler.postDelayed(this, SKIP_TRIGGER_NORMAL_INTERVAL_MILLIS)
            } else {
                cancel()
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouch(view: View, event: MotionEvent): Boolean {
        if (!view.isEnabled) return false
        if (touchSlop < 0) {
            touchSlop = ViewConfiguration.get(view.context).scaledTouchSlop
        }

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                touchedViewRef = WeakReference(view)
                isHolding = false
                view.isPressed = true
                handler.postDelayed(repeatRunnable, SKIP_TRIGGER_INITIAL_INTERVAL_MILLIS)
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (!isPointInsideView(event.x, event.y, view)) {
                    cancel()
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(repeatRunnable)
                val wasPressed = view.isPressed
                view.isPressed = false

                if (event.action == MotionEvent.ACTION_UP && !isHolding && wasPressed) {
                    if (isPointInsideView(event.x, event.y, view)) {
                        callback.onSkipButtonTap(direction)
                    }
                }

                touchedViewRef?.clear()
                touchedViewRef = null
                isHolding = false
                return true
            }
        }
        return false
    }

    private fun isPointInsideView(x: Float, y: Float, view: View): Boolean {
        return x >= -touchSlop && x <= view.width + touchSlop &&
                y >= -touchSlop && y <= view.height + touchSlop
    }

    private fun cancel() {
        handler.removeCallbacks(repeatRunnable)
        touchedViewRef?.get()?.isPressed = false
        touchedViewRef = null
        isHolding = false
    }

    companion object {
        private const val SKIP_TRIGGER_INITIAL_INTERVAL_MILLIS = 1000L
        private const val SKIP_TRIGGER_NORMAL_INTERVAL_MILLIS = 250L

        const val DIRECTION_NEXT = 1
        const val DIRECTION_PREVIOUS = 2
    }
}