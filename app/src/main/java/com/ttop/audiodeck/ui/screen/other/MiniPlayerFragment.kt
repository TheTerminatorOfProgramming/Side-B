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

package com.ttop.audiodeck.ui.screen.other

import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import coil3.load
import coil3.request.Disposable
import coil3.request.crossfade
import coil3.request.transformations
import coil3.size.Precision
import coil3.size.Scale
import com.commit451.coiltransformations.BlurTransformation
import com.ttop.audiodeck.R
import com.ttop.audiodeck.coil.songImage
import com.ttop.audiodeck.core.model.player.ProgressState
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.databinding.FragmentMiniPlayerBinding
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.media.durationStr
import com.ttop.audiodeck.extensions.resources.installWavyAnimatorCleanup
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.setAnimatedWave
import com.ttop.audiodeck.extensions.resources.setWavy
import com.ttop.audiodeck.extensions.resources.textColorPrimary
import com.ttop.audiodeck.extensions.resources.textColorSecondary
import com.ttop.audiodeck.extensions.resources.toColorStateList
import com.ttop.audiodeck.extensions.resources.toForegroundColorSpan
import com.ttop.audiodeck.extensions.resources.withAlpha
import com.ttop.audiodeck.ui.screen.other.MiniPlayerGesturesController.GestureType
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import org.koin.androidx.viewmodel.ext.android.activityViewModel


class MiniPlayerFragment : Fragment(R.layout.fragment_mini_player), MiniPlayerGesturesController.Listener {

    private val playerViewModel: PlayerViewModel by activityViewModel()

    private var _binding: FragmentMiniPlayerBinding? = null
    private val binding get() = _binding!!

    private lateinit var primaryColorSpan: ForegroundColorSpan
    private lateinit var secondaryColorSpan: ForegroundColorSpan

    private var disposable: Disposable? = null

    private var gesturesController: MiniPlayerGesturesController? = null

    private val handler = Handler(Looper.getMainLooper())
    private val repeatInterval = 500L // 5 seconds

    private val seekForward = object : Runnable {
        override fun run() {
            playerViewModel.seekForward() // Execute the action
            view?.performHapticFeedback()
            handler.postDelayed(this, repeatInterval) // Schedule next execution
        }
    }

    private val seekBack = object : Runnable {
        override fun run() {
            playerViewModel.seekBack() // Execute the action
            view?.performHapticFeedback()
            handler.postDelayed(this, repeatInterval) // Schedule next execution
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentMiniPlayerBinding.bind(view)
        binding.progressBar.installWavyAnimatorCleanup()
        onPrepareViewGestures(view)
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.currentSongFlow.collect { currentSong ->
                disposable = binding.image.songImage(currentSong)
                binding.songTitle.isSelected = true
                binding.songTitle.text = currentSong.title
                binding.songArtist.isSelected = true
                binding.songArtist.text = currentSong.displayArtistName()
                binding.songTotalTime.text = currentSong.duration.durationStr()
                applyBlur(currentSong)
            }
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.progressFlow.collect { progress ->
                binding.songCurrentProgress.text = progress.durationStr()
            }
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            combine(
                playerViewModel.progressFlow,
                playerViewModel.durationFlow
            ) { progress, duration -> ProgressState(progress, duration) }
                .filter { progress -> progress.mayUpdateUI }
                .collectLatest {
                    binding.progressBar.max = it.total.toInt()
                    binding.progressBar.setProgressCompat(it.progress.toInt(), true)
                }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.isPlayingFlow.collect { _ ->
                updatePlayPause()
            }
        }
        primaryColorSpan = textColorPrimary().toForegroundColorSpan()
        secondaryColorSpan = textColorSecondary().toForegroundColorSpan()
        setUpButtons()
        setUpProgressStyle()

        binding.songTitle.setTextColor(Color.WHITE)
        binding.songArtist.setTextColor(Color.WHITE)
        binding.songTotalTime.setTextColor(Color.WHITE)
        binding.songCurrentProgress.setTextColor(Color.WHITE)
        binding.progressBar.trackColor = Color.WHITE.withAlpha(0.5f)
        binding.progressBar.setIndicatorColor(Color.WHITE)

        val gestureDetector =
            GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
                private var isOnDoubleTapTriggered = false


                override fun onSingleTapUp(event: MotionEvent): Boolean {
                    Handler(Looper.getMainLooper()).postDelayed({
                        if (!isOnDoubleTapTriggered) {
                            playerViewModel.togglePlayPause()
                            view.performHapticFeedback()
                        }
                        isOnDoubleTapTriggered = false
                    }, 120) // Delay in milliseconds
                    return true
                }

                override fun onDoubleTap(e: MotionEvent): Boolean {
                            isOnDoubleTapTriggered = true
                    // e.x is the horizontal position of the tap
                    // view.width / 2 divides the view in half
                    if (e.x < (view.width / 2)) {
                        // Left side double-tapped!
                        // Trigger your action here
                        playerViewModel.seekToPrevious()
                        view.performHapticFeedback()
                        view.performHapticFeedback()
                        return true
                    }else if (e.x > (view.width / 2)) {
                        // Right side double-tapped!
                        // Trigger your action here
                        playerViewModel.seekToNext()
                        view.performHapticFeedback()
                        view.performHapticFeedback()
                        return true
                    }
                    return false
                }

                override fun onLongPress(e: MotionEvent)  {
                    isOnDoubleTapTriggered = true
                    // e.x is the horizontal position of the tap
                    // view.width / 2 divides the view in half
                    if (e.x < (view.width / 2)) {
                        // Left side double-tapped!
                        // Trigger your action here
                        handler.post(seekBack)
                    }else if (e.x > (view.width / 2)) {
                        // Right side double-tapped!
                        // Trigger your action here
                        handler.post(seekForward)
                    }
                }
            })

        view.setOnTouchListener { _, event ->
            gestureDetector.onTouchEvent(event)
            if (event.action == MotionEvent.ACTION_UP || event.action == MotionEvent.ACTION_CANCEL) {
                handler.removeCallbacks(seekForward)
                handler.removeCallbacks(seekBack)
            }
            true // Consumed
        }
    }

    private fun applyBlur(song: Song) {
        binding.blur.let {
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
                        radius = 0.25f
                    )
                )
            }
        }
    }

    private fun setUpButtons() {
        setupButtonStyle()
    }

    fun setUpProgressStyle() {
        binding.progressBar.setAnimatedWave(playerViewModel.isPlaying)
        binding.progressBar.setWavy(playerViewModel.isPlaying)
    }

    fun setupButtonStyle() {
        updatePlayPause()
    }

    override fun onDestroyView() {
        disposable?.dispose()
        super.onDestroyView()
        _binding = null
    }

    private fun updatePlayPause() {
        setUpProgressStyle()
        if (Preferences.enablePlayStateVisual) {
            binding.playStateText.visibility = View.GONE
            binding.playStateVisual.visibility = View.VISIBLE

            binding.playStateVisual.setImageResource(if (playerViewModel.isPlaying) {
                R.drawable.ic_play_24dp
            }else {
                R.drawable.ic_pause_24dp
            })

            binding.playStateVisual.imageTintList = Color.WHITE.toColorStateList()
        }else {
            binding.playStateVisual.visibility = View.GONE
            binding.playStateText.visibility = View.VISIBLE

            val status = if (playerViewModel.isPlaying) {
                "Playing"
            }else {
                "Paused"
            }

            val spannable = SpannableString("Status:\n${status}")
            spannable.setSpan(
                StyleSpan(Typeface.BOLD),
                0, 7,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )

            binding.playStateText.text = spannable
            binding.playStateText.setTextColor(Color.WHITE)
        }
    }

    override fun onResume() {
        super.onResume()
        setUpButtons()
    }

    override fun gestureDetected(gestureType: GestureType): Boolean {
        return when (gestureType) {
            is GestureType.Fling -> {
                when (gestureType.direction) {
                    GestureType.Fling.DIRECTION_LEFT -> {
                        playerViewModel.seekToNext()
                        true
                    }

                    GestureType.Fling.DIRECTION_RIGHT -> {
                        playerViewModel.seekToPrevious()
                        true
                    }

                    else -> false
                }
            }
        }
    }

    fun onPrepareViewGestures(view: View) {
        gesturesController = MiniPlayerGesturesController(
            context = view.context,
            acceptedGestures = setOf(
                GestureType.Fling(GestureType.Fling.DIRECTION_LEFT),
                GestureType.Fling(GestureType.Fling.DIRECTION_RIGHT)
            ),
            listener = this
        )
        view.setOnTouchListener(gesturesController)
    }
}