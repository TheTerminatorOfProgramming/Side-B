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

package com.ttop.audiodeck.ui.screen.player.styles.simplestyle

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.view.isVisible
import com.google.android.material.button.MaterialButton
import com.ttop.audiodeck.R
import com.ttop.audiodeck.databinding.FragmentSimplePlayerPlaybackControlsBinding
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.core.model.action.NowPlayingAction
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.core.model.player.PlayerTintTarget
import com.ttop.audiodeck.ui.component.base.AbsPlayerControlsFragment
import com.ttop.audiodeck.core.model.player.iconButtonTintTarget
import com.ttop.audiodeck.core.model.player.tintTarget

/**
 * @author Christians M. A. (mardous)
 */
class SimplePlayerControlsFragment : AbsPlayerControlsFragment(R.layout.fragment_simple_player_playback_controls) {

    private var _binding: FragmentSimplePlayerPlaybackControlsBinding? = null
    private val binding get() = _binding!!

    override val repeatButton: MaterialButton?
        get() = _binding?.repeatButton

    override val shuffleButton: MaterialButton?
        get() = _binding?.shuffleButton

    override val seekBar: SeekBar
        get() = binding.progressSlider

    override val songCurrentProgress: TextView
        get() = binding.songCurrentProgress

    override val songTotalTime: TextView
        get() = binding.songTotalTime

    override val songTitleView: TextView
        get() = binding.title

    override val songArtistView: TextView
        get() = binding.text

    override val songInfoView: TextView
        get() = binding.songInfo

    @SuppressLint("ClickableViewAccessibility")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentSimplePlayerPlaybackControlsBinding.bind(view)
        binding.shuffleButton.setOnClickListener(this)
        binding.repeatButton.setOnClickListener(this)

//        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
//            playerViewModel.currentSongFlow.collect { song ->
//                _binding?.let { nonNullBinding ->
//                    nonNullBinding.title.text = song.title
//                    nonNullBinding.text.text = getSongArtist(song)
//                }
//            }
//        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.extraInfoFlow.collect {
                _binding?.let { nonNullBinding ->
                    if (isExtraInfoEnabled()) {
                        nonNullBinding.songInfo.text = it
                        nonNullBinding.songInfo.isVisible = true
                    } else {
                        nonNullBinding.songInfo.isVisible = false
                    }
                }
            }
        }
        setViewAction(binding.queueInfo, NowPlayingAction.OpenPlayQueue)
    }

    override fun getTintTargets(scheme: PlayerColorScheme): List<PlayerTintTarget> {
        val desiredState = intArrayOf(android.R.attr.state_pressed)
        val oldPrimaryTextColor = binding.title.currentTextColor
        val oldSecondaryTextColor = binding.songCurrentProgress.currentTextColor
        val oldShuffleColor = getPlaybackControlsColor(isShuffleModeOn)
        val newShuffleColor = getPlaybackControlsColor(
            isShuffleModeOn,
            scheme.secondaryTextColor,
            scheme.secondaryControlColor
        )
        val oldRepeatColor = getPlaybackControlsColor(isRepeatModeOn)
        val newRepeatColor = getPlaybackControlsColor(
            isRepeatModeOn,
            scheme.secondaryTextColor,
            scheme.secondaryControlColor
        )
        return listOf(
            binding.progressSlider.tintTarget(oldSecondaryTextColor, scheme.secondaryTextColor),
            binding.songCurrentProgress.tintTarget(oldSecondaryTextColor, scheme.secondaryTextColor),
            binding.songTotalTime.tintTarget(oldSecondaryTextColor, scheme.secondaryTextColor),
            binding.shuffleButton.iconButtonTintTarget(oldShuffleColor, newShuffleColor),
            binding.repeatButton.iconButtonTintTarget(oldRepeatColor, newRepeatColor),
            binding.title.tintTarget(oldPrimaryTextColor, scheme.primaryTextColor),
            binding.text.tintTarget(oldSecondaryTextColor, scheme.secondaryTextColor),
            binding.songInfo.tintTarget(oldSecondaryTextColor, scheme.secondaryTextColor),
            binding.queueInfo.tintTarget(oldSecondaryTextColor, scheme.secondaryTextColor)
        )
    }

    override fun onSongInfoChanged(currentSong: Song, nextSong: Song) {
        _binding?.let { nonNullBinding ->
            nonNullBinding.title.text = currentSong.title
            nonNullBinding.text.text = getSongArtist(currentSong)
            nonNullBinding.queueInfo.text = getNextSongInfo(nextSong)
        }
    }

    override fun onExtraInfoChanged(extraInfo: String?) {}

    override fun onUpdatePlayPause(isPlaying: Boolean) {
    }

    override fun onClick(view: View) {
        when (view) {
            binding.repeatButton -> playerViewModel.cycleRepeatMode()
            binding.shuffleButton -> playerViewModel.toggleShuffleMode()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}