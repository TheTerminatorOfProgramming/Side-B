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

package com.ttop.apex2.ui.fragments.player.styles.defaultstyle

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.TextView
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import com.google.android.material.button.MaterialButton
import com.google.android.material.slider.Slider
import com.ttop.apex2.R
import com.ttop.apex2.databinding.FragmentDefaultPlayerPlaybackControlsBinding
import com.ttop.apex2.extensions.isNightMode
import com.ttop.apex2.extensions.resources.accentColor
import com.ttop.apex2.extensions.resources.adjustSaturationIfTooHigh
import com.ttop.apex2.extensions.resources.centerPivot
import com.ttop.apex2.extensions.resources.desaturateIfTooDarkComparedTo
import com.ttop.apex2.extensions.resources.ensureContrastAgainst
import com.ttop.apex2.extensions.resources.surfaceColor
import com.ttop.apex2.helper.handler.PrevNextButtonOnTouchHandler
import com.ttop.apex2.model.NowPlayingAction
import com.ttop.apex2.model.Song
import com.ttop.apex2.service.MusicPlayer
import com.ttop.apex2.ui.fragments.player.PlayerColorScheme
import com.ttop.apex2.ui.fragments.player.PlayerColorSchemeMode
import com.ttop.apex2.ui.fragments.player.PlayerTintTarget
import com.ttop.apex2.ui.fragments.player.base.AbsPlayerControlsFragment
import com.ttop.apex2.ui.fragments.player.iconButtonTintTarget
import com.ttop.apex2.ui.fragments.player.tintTarget

/**
 * @author Christians M. A. (mardous)
 */
class DefaultPlayerControlsFragment : AbsPlayerControlsFragment(R.layout.fragment_default_player_playback_controls) {

    private var _binding: FragmentDefaultPlayerPlaybackControlsBinding? = null
    private val binding get() = _binding!!

    override val repeatButton: MaterialButton
        get() = binding.repeatButton

    override val shuffleButton: MaterialButton
        get() = binding.shuffleButton

    override val progressSlider: Slider
        get() = binding.progressSlider

    override val songCurrentProgress: TextView
        get() = binding.songCurrentProgress

    override val songTotalTime: TextView
        get() = binding.songTotalTime

    override val songInfoView: TextView?
        get() = binding.songInfo

    @SuppressLint("ClickableViewAccessibility")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentDefaultPlayerPlaybackControlsBinding.bind(view)
        binding.playPauseButton.doOnLayout {
            it.centerPivot()
        }

        binding.title.setTextColor(accentColor())
        binding.playPauseCard.setCardBackgroundColor(accentColor())
        binding.playPauseButton.setColorFilter(surfaceColor())

        binding.text.setOnClickListener(this)
        binding.playPauseButton.setOnClickListener(this)
        binding.nextButton.setOnTouchListener(PrevNextButtonOnTouchHandler(PrevNextButtonOnTouchHandler.DIRECTION_NEXT))
        binding.previousButton.setOnTouchListener(PrevNextButtonOnTouchHandler(PrevNextButtonOnTouchHandler.DIRECTION_PREVIOUS))
        binding.shuffleButton.setOnClickListener(this)
        binding.repeatButton.setOnClickListener(this)

        setViewAction(binding.queueInfo, NowPlayingAction.OpenPlayQueue)
    }

    override fun onSongInfoChanged(song: Song) {
        _binding?.let { nonNullBinding ->
            nonNullBinding.title.text = song.title
            nonNullBinding.text.text = getSongArtist(song)
            if (isExtraInfoEnabled()) {
                nonNullBinding.songInfo?.text = getExtraInfoString(song)
                nonNullBinding.songInfo?.isVisible = true
            } else {
                nonNullBinding.songInfo?.isVisible = false
            }
        }
    }

    override fun onQueueInfoChanged(newInfo: String?) {
        _binding?.queueInfo?.text = newInfo
    }

    override fun onUpdatePlayPause(isPlaying: Boolean) {
        if (isPlaying) {
            _binding?.playPauseButton?.setImageResource(R.drawable.ic_pause_24dp)
        } else {
            _binding?.playPauseButton?.setImageResource(R.drawable.ic_play_24dp)
        }
    }

    override fun onClick(view: View) {
        super.onClick(view)
        when (view) {
            binding.repeatButton -> {
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                MusicPlayer.cycleRepeatMode()
            }
            binding.shuffleButton -> {
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                MusicPlayer.toggleShuffleMode()
            }
            binding.playPauseButton -> {
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                MusicPlayer.togglePlayPause()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun getTintTargets(scheme: PlayerColorScheme): List<PlayerTintTarget> {

        val oldPlayPauseColor = binding.playPauseButton.backgroundTintList?.defaultColor
            ?: Color.TRANSPARENT

        val oldControlColor = binding.nextButton.iconTint.defaultColor
        val oldSliderColor = binding.progressSlider.trackActiveTintList.defaultColor
        val oldPrimaryTextColor = binding.title.currentTextColor
        val oldSecondaryTextColor = binding.text.currentTextColor
        val oldShuffleColor = getPlaybackControlsColor(isShuffleModeOn)
        val newShuffleColor = getPlaybackControlsColor(
            isShuffleModeOn,
            scheme.primaryControlColor,
            scheme.secondaryControlColor
        )
        val oldRepeatColor = getPlaybackControlsColor(isRepeatModeOn)
        val newRepeatColor = getPlaybackControlsColor(
            isRepeatModeOn,
            scheme.primaryControlColor,
            scheme.secondaryControlColor
        )
        val newEmphasisColor = if (scheme.mode == PlayerColorSchemeMode.SimpleColor) {
            scheme.emphasisColor
                .ensureContrastAgainst(scheme.surfaceColor, minContrastRatio = 4.5)
                .adjustSaturationIfTooHigh(scheme.surfaceColor, requireContext().isNightMode)
                .desaturateIfTooDarkComparedTo(scheme.surfaceColor)
        } else {
            scheme.emphasisColor
        }

        return listOfNotNull(
            binding.playPauseButton.tintTarget(oldPlayPauseColor, newEmphasisColor),
            binding.progressSlider.tintTarget(oldSliderColor, newEmphasisColor),
            binding.nextButton.iconButtonTintTarget(oldControlColor, scheme.primaryControlColor),
            binding.previousButton.iconButtonTintTarget(oldControlColor, scheme.primaryControlColor),
            binding.shuffleButton.iconButtonTintTarget(oldShuffleColor, newShuffleColor),
            binding.repeatButton.iconButtonTintTarget(oldRepeatColor, newRepeatColor),
            binding.title.tintTarget(oldPrimaryTextColor, scheme.primaryTextColor),
            binding.text.tintTarget(oldSecondaryTextColor, scheme.secondaryTextColor),
            binding.songInfo?.tintTarget(oldSecondaryTextColor, scheme.secondaryTextColor),
            binding.songCurrentProgress.tintTarget(oldSecondaryTextColor, scheme.secondaryTextColor),
            binding.songTotalTime.tintTarget(oldSecondaryTextColor, scheme.secondaryTextColor)
        )
    }
}
