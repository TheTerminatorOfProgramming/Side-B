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

package com.ttop.audiodeck.ui.screen.player.styles.classicstyle

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.graphics.alpha
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.resources.centerPivot
import com.ttop.audiodeck.core.model.action.NowPlayingAction
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.core.model.player.PlayerColorSchemeMode
import com.ttop.audiodeck.core.model.player.PlayerTintTarget
import com.ttop.audiodeck.ui.component.base.AbsPlayerControlsFragment
import com.ttop.audiodeck.ui.component.base.SkipButtonTouchHandler.Companion.DIRECTION_NEXT
import com.ttop.audiodeck.ui.component.base.SkipButtonTouchHandler.Companion.DIRECTION_PREVIOUS
import com.ttop.audiodeck.core.model.player.iconButtonTintTarget
import com.ttop.audiodeck.core.model.player.tintTarget
import com.ttop.audiodeck.databinding.FragmentClassicPlayerPlaybackControlsBinding
import com.ttop.audiodeck.extensions.resources.iconTint
import com.ttop.audiodeck.extensions.resources.isColorLight
import com.ttop.audiodeck.extensions.resources.withAlpha

/**
 * @author Christians M. A. (mardous)
 */
class ClassicPlayerControlsFragment : AbsPlayerControlsFragment(R.layout.fragment_classic_player_playback_controls) {

    private var _binding: FragmentClassicPlayerPlaybackControlsBinding? = null
    private val binding get() = _binding!!

    override val playPauseFab: FloatingActionButton
        get() = binding.playPauseButton

    override val repeatButton: MaterialButton
        get() = binding.repeatButton

    override val shuffleButton: MaterialButton
        get() = binding.shuffleButton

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

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentClassicPlayerPlaybackControlsBinding.bind(view)
        binding.playPauseButton.doOnLayout { it.centerPivot() }
        binding.text.setOnClickListener(this)
        binding.playPauseButton.setOnClickListener(this)
        binding.shuffleButton.setOnClickListener(this)
        binding.repeatButton.setOnClickListener(this)
        binding.nextButton.setOnTouchListener(getSkipButtonTouchHandler(DIRECTION_NEXT))
        binding.previousButton.setOnTouchListener(getSkipButtonTouchHandler(DIRECTION_PREVIOUS))

        setViewAction(binding.queueInfo, NowPlayingAction.OpenPlayQueue)
    }

    override fun onResume() {
        super.onResume()
    }

    override fun onSongInfoChanged(currentSong: Song, nextSong: Song) {
        _binding?.let { nonNullBinding ->
            nonNullBinding.title.text = currentSong.title
            nonNullBinding.text.text = getSongArtist(currentSong)
            nonNullBinding.queueInfo.text = getNextSongInfo(nextSong)
        }
    }

    override fun onExtraInfoChanged(extraInfo: String?) {
        _binding?.let { nonNullBinding ->
            if (isExtraInfoEnabled()) {
                nonNullBinding.songInfo.text = extraInfo
                nonNullBinding.songInfo.isVisible = true
            } else {
                nonNullBinding.songInfo.isVisible = false
            }
        }
    }

    override fun onUpdatePlayPause(isPlaying: Boolean) {
        if (isPlaying) {
            _binding?.playPauseButton?.setImageResource(R.drawable.ic_pause_24dp)
        } else {
            _binding?.playPauseButton?.setImageResource(R.drawable.ic_play_24dp)
        }

        binding.playPauseButton.setColorFilter(playerViewModel.colorScheme.playButtonColor)
    }

    override fun onClick(view: View) {
        when (view) {
            binding.repeatButton -> {
                playerViewModel.cycleRepeatMode()
            }
            binding.shuffleButton -> {
                playerViewModel.toggleShuffleMode()
            }
            binding.playPauseButton -> {
                view.performHapticFeedback()
                playerViewModel.togglePlayPause()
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
        val oldSliderColor = binding.progressSlider.progressTintList?.defaultColor
        val oldPrimaryTextColor = binding.title.currentTextColor
        val oldSecondaryTextColor = binding.text.currentTextColor
        val oldShuffleColor = getPlaybackControlsColor(isShuffleModeOn)
        val newShuffleColor = getPlaybackControlsColor(
            isShuffleModeOn
        )
        val oldRepeatColor = getPlaybackControlsColor(isRepeatModeOn)
        val newRepeatColor = getPlaybackControlsColor(
            isRepeatModeOn
        )

        binding.playPauseButton.setColorFilter(scheme.playButtonColor)

        return listOfNotNull(
            binding.playPauseButton.iconButtonTintTarget(oldSecondaryTextColor, scheme.toolbarColor),
            oldSliderColor?.let { binding.progressSlider.tintTarget(it, scheme.toolbarColor) },
            binding.nextButton.iconButtonTintTarget(oldControlColor, scheme.toolbarColor),
            binding.previousButton.iconButtonTintTarget(oldControlColor, scheme.toolbarColor),
            binding.shuffleButton.iconButtonTintTarget(oldShuffleColor, newShuffleColor),
            binding.repeatButton.iconButtonTintTarget(oldRepeatColor, newRepeatColor),
            binding.title.tintTarget(oldPrimaryTextColor, scheme.toolbarColor),
            binding.text.tintTarget(oldSecondaryTextColor, scheme.toolbarColor),
            binding.songInfo.tintTarget(oldSecondaryTextColor, scheme.toolbarColor),
            binding.queueInfo.tintTarget(oldPrimaryTextColor, scheme.toolbarColor),
            binding.songCurrentProgress.tintTarget(oldSecondaryTextColor, scheme.toolbarColor),
            binding.songTotalTime.tintTarget(oldSecondaryTextColor, scheme.toolbarColor)
        )
    }
}
