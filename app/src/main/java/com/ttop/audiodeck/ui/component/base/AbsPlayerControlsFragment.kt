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

import android.animation.ObjectAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.View.OnTouchListener
import android.widget.SeekBar
import android.widget.TextView
import androidx.annotation.LayoutRes
import androidx.fragment.app.Fragment
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.slider.Slider
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.getShapeAppearanceModel
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.extensions.media.durationStr
import com.ttop.audiodeck.extensions.resources.applyColor
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.core.model.action.NowPlayingAction
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.service.playback.Playback
import com.ttop.audiodeck.ui.screen.player.PlayerColorScheme
import com.ttop.audiodeck.ui.screen.player.PlayerTintTarget
import com.ttop.audiodeck.util.DISPLAY_ALBUM_TITLE
import com.ttop.audiodeck.util.DISPLAY_EXTRA_INFO
import com.ttop.audiodeck.util.EXTRA_INFO
import com.ttop.audiodeck.util.PREFER_ALBUM_ARTIST_NAME
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.core.model.player.ProgressState
import com.ttop.audiodeck.extensions.resources.setMarquee
import com.ttop.audiodeck.ui.component.views.SquigglyProgress
import com.ttop.audiodeck.ui.screen.MainActivity
import com.ttop.audiodeck.util.ENABLE_SCROLLING_TEXT
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import java.lang.ref.WeakReference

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
    protected open val seekBar: SeekBar? = null
    protected open val repeatButton: MaterialButton? = null
    protected open val shuffleButton: MaterialButton? = null
    protected open val songTotalTime: TextView? = null
    protected open val songCurrentProgress: TextView? = null
    protected open val songTitleView: TextView? = null
    protected open val songArtistView: TextView? = null
    protected open val songInfoView: TextView? = null
    protected open val queueInfo: TextView? = null

    protected val isShuffleModeOn: Boolean
        get() = playerViewModel.shuffleMode.isOn

    protected val isRepeatModeOn: Boolean
        get() = playerViewModel.repeatMode.isOn

    private var lastPlaybackControlsColor: Int = 0
    private var lastDisabledPlaybackControlsColor: Int = 0

    private var isSeeking = false
    private var progressAnimator: ObjectAnimator? = null

    private var isShown = false
    private var extraInfoJob: Job? = null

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
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.colorSchemeFlow.collect { scheme ->
                lastPlaybackControlsColor = scheme.primaryControlColor
                lastDisabledPlaybackControlsColor = scheme.secondaryControlColor
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.currentSongFlow.collect {
                onSongInfoChanged(it)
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
                (seekBar?.progressDrawable as? SquigglyProgress)?.animate = isPlaying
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
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            combine(
                playerViewModel.currentProgressFlow,
                playerViewModel.totalDurationFlow
            ) { progress, duration -> ProgressState(progress.toLong(), duration.toLong()) }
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
        setUpProgressSlider()
    }

    override fun onResume() {
        super.onResume()
        if (isShown) {
            onShow()
        } else {
            onHide()
        }
    }

    override fun onLongClick(view: View): Boolean {
        return false
    }

    override fun onSkipButtonHold(direction: Int) {
        when (direction) {
            SkipButtonTouchHandler.DIRECTION_NEXT -> {
                playerViewModel.fastForward()
            }
            SkipButtonTouchHandler.DIRECTION_PREVIOUS -> {
                playerViewModel.rewind()
            }
        }
    }

    override fun onSkipButtonTap(direction: Int) {
        when (direction) {
            SkipButtonTouchHandler.DIRECTION_NEXT -> playerViewModel.playNext()
            SkipButtonTouchHandler.DIRECTION_PREVIOUS -> playerViewModel.back()
        }
    }

    protected fun getSkipButtonTouchHandler(direction: Int): SkipButtonTouchHandler {
        return SkipButtonTouchHandler(direction, this)
    }

    private fun setUpProgressSlider() {
        progressSlider?.addOnChangeListener { _, progress: Float, fromUser: Boolean ->
            if (fromUser) {
                onUpdateSlider(progress.toLong(), playerViewModel.totalDuration.toLong())
            }
        }
        progressSlider?.addOnSliderTouchListener(object : Slider.OnSliderTouchListener {
            override fun onStartTrackingTouch(slider: Slider) {}

            override fun onStopTrackingTouch(slider: Slider) {
                playerViewModel.seekTo(slider.value.toLong())
            }
        })

        seekBar?.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    onUpdateSlider(progress.toLong(), playerViewModel.totalDuration.toLong())
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                playerViewModel.seekTo(seekBar?.progress!!.toLong())
            }
        })
    }

    private fun onUpdateSlider(progress: Long, total: Long) {
        if (seekBar == null) {
            progressSlider?.valueTo = total.toFloat()
            progressSlider?.value = progress.toFloat()
        }else {
            seekBar?.progress = progress.toInt()
            seekBar?.max = total.toInt()
        }
        songCurrentProgress?.text = progress.durationStr()
        songTotalTime?.text = if (Preferences.preferRemainingTime) {
            (total - progress).coerceAtLeast(0L).durationStr()
        } else {
            total.durationStr()
        }
    }

    protected abstract fun onSongInfoChanged(song: Song)

    protected abstract fun onExtraInfoChanged(extraInfo: String?)

    abstract fun onQueueInfoChanged(newInfo: String?)

    protected abstract fun onUpdatePlayPause(isPlaying: Boolean)

    open fun onUpdateRepeatMode(repeatMode: Playback.RepeatMode) {
        val iconResource = when (repeatMode) {
            Playback.RepeatMode.One -> R.drawable.ic_repeat_one_24dp
            else -> R.drawable.ic_repeat_24dp
        }
        repeatButton?.let {
            it.setIconResource(iconResource)
            it.applyColor(
                getPlaybackControlsColor(repeatMode != Playback.RepeatMode.Off),
                isIconButton = true
            )
        }
    }

    open fun onUpdateShuffleMode(shuffleMode: Playback.ShuffleMode) {
        shuffleButton?.applyColor(
            getPlaybackControlsColor(shuffleMode == Playback.ShuffleMode.On),
            isIconButton = true
        )
    }

    fun setMarquee(vararg textView: TextView?, marquee: Boolean) {
        if (isShown) {
            textView.forEach { it?.setMarquee(marquee) }
        }
    }

    /**
     * Called to notify that the player has been expanded.
     */
    internal open fun onShow() {
        isShown = true
        setMarquee(songTitleView, songArtistView, songInfoView,queueInfo, marquee = Preferences.enableScrollingText)
    }

    /**
     * Called to notify that the player has been collapsed.
     */
    internal open fun onHide() {
        isShown = false
        setMarquee(songTitleView, songArtistView, songInfoView,queueInfo, marquee = false)
    }

    abstract fun getTintTargets(scheme: PlayerColorScheme): List<PlayerTintTarget>

    protected fun setViewAction(view: View, action: NowPlayingAction) =
        playerFragment?.setViewAction(view, action)

    protected fun getSongArtist(song: Song) =
        playerFragment?.getSongArtist(song)

    protected fun isExtraInfoEnabled() =
        playerFragment?.isExtraInfoEnabled() ?: false

    protected fun getPlaybackControlsColor(
        isEnabled: Boolean,
        controlColor: Int = lastPlaybackControlsColor,
        disabledControlColor: Int = lastDisabledPlaybackControlsColor
    ) = if (isEnabled) controlColor else disabledControlColor

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String?) {
        when (key) {
            ENABLE_SCROLLING_TEXT -> {
                val marquee = sharedPreferences.getBoolean(key, false)
                setMarquee(songTitleView, songArtistView, songInfoView,queueInfo, marquee = marquee)
            }
            DISPLAY_ALBUM_TITLE,
            PREFER_ALBUM_ARTIST_NAME -> onSongInfoChanged(playerViewModel.currentSong)
            DISPLAY_EXTRA_INFO,
            EXTRA_INFO -> {
                extraInfoJob?.cancel()
                extraInfoJob = playerViewModel.requestExtraInfo()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        Preferences.unregisterOnSharedPreferenceChangeListener(this)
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

    private val repeatRunnable = object : Runnable {
        override fun run() {
            val view = touchedViewRef?.get()
            if (view != null && view.isEnabled) {
                isHolding = true
                view.performHapticFeedback()
                callback.onSkipButtonHold(direction)
                handler.postDelayed(this, SKIP_TRIGGER_NORMAL_INTERVAL_MILLIS)
            } else {
                cancel()
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouch(view: View, event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                touchedViewRef = WeakReference(view)
                isHolding = false
                view.isPressed = true
                handler.postDelayed(repeatRunnable, SKIP_TRIGGER_INITIAL_INTERVAL_MILLIS)
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(repeatRunnable)
                view.isPressed = false

                if (!isHolding) {
                    callback.onSkipButtonTap(direction)
                }

                touchedViewRef?.clear()
                touchedViewRef = null
                isHolding = false
                return true
            }
        }
        return false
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