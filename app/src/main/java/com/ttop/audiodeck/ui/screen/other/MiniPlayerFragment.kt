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
import android.os.Bundle
import android.text.style.ForegroundColorSpan
import android.view.View
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import coil3.request.Disposable
import com.ttop.audiodeck.R
import com.ttop.audiodeck.coil.songImage
import com.ttop.audiodeck.core.model.player.ProgressState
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
import com.ttop.audiodeck.extensions.resources.toForegroundColorSpan
import com.ttop.audiodeck.extensions.showToast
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
    }

    private fun setUpButtons() {
        setupButtonStyle()
        lockVisibility()
    }

    fun setUpProgressStyle() {
        binding.progressBar.setAnimatedWave(playerViewModel.isPlaying)
        binding.progressBar.setWavy(playerViewModel.isPlaying)
    }

    fun lockVisibility() {
        if (Preferences.isMiniPlayerLockEnabled) {
            binding.miniplayerLock?.visibility = View.VISIBLE
            binding.miniplayerLock?.setOnClickListener {
                binding.miniplayerLock?.performHapticFeedback()
                if (Preferences.miniPlayerLocked) {
                    Preferences.miniPlayerLocked = false
                    binding.miniplayerLock?.icon = ContextCompat.getDrawable(requireContext(), R.drawable.ic_lock_open_24dp)
                }else {
                    Preferences.miniPlayerLocked = true
                    binding.miniplayerLock?.icon = ContextCompat.getDrawable(requireContext(), R.drawable.ic_lock_24dp)
                }
            }
        }else {
            binding.miniplayerLock?.visibility = View.GONE
        }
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