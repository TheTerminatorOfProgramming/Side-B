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
import android.os.Bundle
import android.view.View
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.view.isVisible
import com.google.android.material.button.MaterialButton
import com.ttop.audiodeck.R
import com.ttop.audiodeck.databinding.FragmentSimplePlayerPlaybackControlsBinding
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.core.model.player.PlayerColorScheme.Mode
import com.ttop.audiodeck.core.model.player.PlayerTintTarget
import com.ttop.audiodeck.ui.component.base.AbsPlayerControlsFragment
import com.ttop.audiodeck.core.model.player.iconButtonTintTarget
import com.ttop.audiodeck.core.model.player.surfaceTintTarget
import com.ttop.audiodeck.core.model.player.tintTarget
import com.ttop.audiodeck.extensions.resources.backgroundColor
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.toColorStateList
import com.ttop.audiodeck.extensions.resources.withAlpha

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


        launchAndRepeatWithViewLifecycle {
            playerViewModel.colorSchemeFlow.collect { scheme ->
                binding.shuffleButton.rippleColor = scheme.surfaceColor.toColorStateList()
                binding.repeatButton.rippleColor = scheme.surfaceColor.toColorStateList()

                when (scheme.mode) {
                    Mode.VibrantColor -> {
                        setPlaybackControlsColors(scheme.surfaceColor, scheme.surfaceColor.withAlpha(0.5f))
                    }
                    Mode.AppTheme -> {
                        setPlaybackControlsColors(scheme.toolbarColor, scheme.toolbarColor.withAlpha(0.5f))
                    }
                    Mode.VibrantGradient -> {
                        setPlaybackControlsColors(scheme.surfaceColor, scheme.surfaceColor.withAlpha(0.5f))
                    }
                }
            }
        }

        launchAndRepeatWithViewLifecycle {
            playerViewModel.colorSchemeFlow.collect { scheme ->
                when (scheme.mode) {
                    Mode.VibrantColor -> {
                        setPlaybackControlsColors(scheme.surfaceColor, scheme.surfaceColor.withAlpha(0.5f))

                        binding.shuffleButton.rippleColor = scheme.surfaceColor.toColorStateList()
                        binding.repeatButton.rippleColor = scheme.surfaceColor.toColorStateList()
                    }
                    Mode.AppTheme -> {
                        setPlaybackControlsColors(scheme.surfaceColor, scheme.toolbarColor.withAlpha(0.5f))

                        binding.shuffleButton.rippleColor = scheme.surfaceColor.toColorStateList()
                        binding.repeatButton.rippleColor = scheme.surfaceColor.toColorStateList()
                    }
                    Mode.VibrantGradient -> {
                        setPlaybackControlsColors(scheme.primaryColor, scheme.primaryColor.withAlpha(0.5f))

                        binding.shuffleButton.rippleColor = scheme.primaryColor.toColorStateList()
                        binding.repeatButton.rippleColor = scheme.primaryColor.toColorStateList()
                    }
                }
            }
        }
    }

    override fun getTintTargets(scheme: PlayerColorScheme): List<PlayerTintTarget> {
        val buttonBackground = if (scheme.mode == Mode.VibrantGradient) {
            scheme.surfaceColor
        }else {
            scheme.primaryColor
        }

        val playbackColor = when (scheme.mode) {
            Mode.VibrantColor -> {
                scheme.surfaceColor
            }
            Mode.AppTheme -> {
                scheme.surfaceColor
            }
            Mode.VibrantGradient -> {
                scheme.primaryColor
            }
        }

        val playbackDisabledColor = when (scheme.mode) {
            Mode.VibrantColor -> {
                scheme.surfaceColor.withAlpha(0.5f)
            }
            Mode.AppTheme -> {
                scheme.surfaceColor.withAlpha(0.5f)
            }
            Mode.VibrantGradient -> {
                scheme.primaryColor.withAlpha(0.5f)
            }
        }

        val oldSliderColor = binding.progressSlider.backgroundColor
        val oldPrimaryTextColor = binding.title.currentTextColor
        val oldSecondaryTextColor = binding.text.currentTextColor

        val oldShuffleColor = getPlaybackControlsColor(isShuffleModeOn)
        val newShuffleColor = getPlaybackControlsColor(
            isShuffleModeOn,
            playbackColor,
            playbackDisabledColor
        )
        val oldRepeatColor = getPlaybackControlsColor(isRepeatModeOn)
        val newRepeatColor = getPlaybackControlsColor(
            isRepeatModeOn,
            playbackColor,
            playbackDisabledColor
        )

        return listOfNotNull(
            oldSliderColor.let { binding.progressSlider.tintTarget(it, scheme.toolbarColor) },
            binding.songCurrentProgress.tintTarget(oldSecondaryTextColor, scheme.toolbarColor),
            binding.songTotalTime.tintTarget(oldSecondaryTextColor, scheme.toolbarColor),
            binding.shuffleButton.iconButtonTintTarget(oldShuffleColor, newShuffleColor),
            binding.repeatButton.iconButtonTintTarget(oldRepeatColor, newRepeatColor),
            binding.title.tintTarget(oldPrimaryTextColor, scheme.toolbarColor),
            binding.text.tintTarget(oldSecondaryTextColor, scheme.toolbarColor),
            binding.songInfo.tintTarget(oldSecondaryTextColor, scheme.toolbarColor),
            binding.shuffleButton.surfaceTintTarget(buttonBackground),
            binding.repeatButton.surfaceTintTarget(buttonBackground)
        )
    }

    override fun onSongInfoChanged(currentSong: Song, nextSong: Song) {
        _binding?.let { nonNullBinding ->
            nonNullBinding.title.text = currentSong.title
            nonNullBinding.text.text = getSongArtist(currentSong)
        }
    }

    override fun onExtraInfoChanged(extraInfo: String?) {}

    override fun onUpdatePlayPause(isPlaying: Boolean) {
    }

    override fun onClick(view: View) {
        when (view) {
            binding.repeatButton -> {
                view.performHapticFeedback()
                playerViewModel.cycleRepeatMode()
            }
            binding.shuffleButton -> {
                view.performHapticFeedback()
                playerViewModel.toggleShuffleMode()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}