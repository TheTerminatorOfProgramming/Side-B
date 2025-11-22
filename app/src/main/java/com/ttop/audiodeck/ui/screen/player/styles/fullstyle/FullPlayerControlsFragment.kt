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

package com.ttop.audiodeck.ui.screen.player.styles.fullstyle

import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.drawable.AnimatedVectorDrawable
import android.os.Bundle
import android.view.View
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.widget.PopupMenu
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsCompat.Type
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import com.google.android.material.button.MaterialButton
import com.ttop.audiodeck.R
import com.ttop.audiodeck.databinding.FragmentFullPlayerPlaybackControlsBinding
import com.ttop.audiodeck.core.model.action.NowPlayingAction
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.core.model.player.PlayerTintTarget
import com.ttop.audiodeck.ui.component.base.AbsPlayerControlsFragment
import com.ttop.audiodeck.ui.component.base.SkipButtonTouchHandler.Companion.DIRECTION_NEXT
import com.ttop.audiodeck.ui.component.base.SkipButtonTouchHandler.Companion.DIRECTION_PREVIOUS
import com.ttop.audiodeck.core.model.player.iconButtonTintTarget
import com.ttop.audiodeck.core.model.player.tintTarget

class FullPlayerControlsFragment : AbsPlayerControlsFragment(R.layout.fragment_full_player_playback_controls) {

    private var _binding: FragmentFullPlayerPlaybackControlsBinding? = null
    private val binding get() = _binding!!

    override val seekBar: SeekBar
        get() = binding.progressSlider

    override val repeatButton: MaterialButton
        get() = binding.repeatButton

    override val shuffleButton: MaterialButton
        get() = binding.shuffleButton

    override val songCurrentProgress: TextView
        get() = binding.songCurrentProgress

    override val songTotalTime: TextView
        get() = binding.songTotalTime

    override val songTitleView: TextView?
        get() = binding.title

    override val songArtistView: TextView?
        get() = binding.text

    override val songInfoView: TextView
        get() = binding.songInfo

    private var isFavorite: Boolean = false
    private var popupMenu: PopupMenu? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentFullPlayerPlaybackControlsBinding.bind(view)
        setupListeners()
        setViewAction(binding.favorite, NowPlayingAction.ToggleFavoriteState)
        setViewAction(binding.soundSettings, NowPlayingAction.SoundSettings)
        setViewAction(binding.sleepTimer, NowPlayingAction.SleepTimer)
        setViewAction(binding.queueInfo, NowPlayingAction.OpenPlayQueue)
        popupMenu = playerFragment?.inflateMenuInView(binding.menu)
        ViewCompat.setOnApplyWindowInsetsListener(view) { v: View, insets: WindowInsetsCompat ->
            val displayCutout = insets.getInsets(Type.displayCutout())
            v.updatePadding(left = displayCutout.left, right = displayCutout.right)
            insets
        }

        binding.title.isSelected = true
        binding.text.isSelected = true
        binding.songInfo.isSelected = true
        binding.queueInfo.isSelected = true
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupListeners() {
        binding.playPauseButton.setOnClickListener(this)
        binding.shuffleButton.setOnClickListener(this)
        binding.repeatButton.setOnClickListener(this)
        binding.nextButton.setOnTouchListener(getSkipButtonTouchHandler(DIRECTION_NEXT))
        binding.previousButton.setOnTouchListener(getSkipButtonTouchHandler(DIRECTION_PREVIOUS))
    }

    override fun onClick(view: View) {
        when (view) {
            binding.shuffleButton -> playerViewModel.toggleShuffleMode()
            binding.repeatButton -> playerViewModel.cycleRepeatMode()
            binding.playPauseButton -> playerViewModel.togglePlayPause()
        }
    }

    override fun getTintTargets(scheme: PlayerColorScheme): List<PlayerTintTarget> {
        val desiredState = intArrayOf(android.R.attr.state_pressed)
        val oldControlColor = binding.nextButton.iconTint.defaultColor
        val oldSliderColor = binding.progressSlider.progressTintList!!.getColorForState(desiredState, Color.BLACK)
        val oldPrimaryTextColor = binding.title.currentTextColor
        val oldSecondaryTextColor = binding.text.currentTextColor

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

        return listOfNotNull(
            binding.progressSlider.tintTarget(oldSecondaryTextColor, scheme.secondaryTextColor),
            binding.menu.iconButtonTintTarget(oldControlColor, scheme.primaryControlColor),
            binding.favorite.iconButtonTintTarget(oldControlColor, scheme.primaryControlColor),
            binding.soundSettings.iconButtonTintTarget(oldControlColor, scheme.primaryControlColor),
            binding.sleepTimer.iconButtonTintTarget(oldControlColor, scheme.primaryControlColor),
            binding.playPauseButton.iconButtonTintTarget(oldSecondaryTextColor, scheme.secondaryTextColor),
            binding.nextButton.iconButtonTintTarget(oldSecondaryTextColor, scheme.secondaryTextColor),
            binding.previousButton.iconButtonTintTarget(oldSecondaryTextColor, scheme.secondaryTextColor),
            binding.shuffleButton.iconButtonTintTarget(oldShuffleColor, newShuffleColor),
            binding.repeatButton.iconButtonTintTarget(oldRepeatColor, newRepeatColor),
            binding.title.tintTarget(oldPrimaryTextColor, scheme.primaryTextColor),
            binding.text.tintTarget(oldSecondaryTextColor, scheme.secondaryTextColor),
            binding.songInfo.tintTarget(oldSecondaryTextColor, scheme.secondaryTextColor),
            binding.songCurrentProgress.tintTarget(oldSecondaryTextColor, scheme.secondaryTextColor),
            binding.songTotalTime.tintTarget(oldSecondaryTextColor, scheme.secondaryTextColor),
            binding.queueInfo.tintTarget(oldSecondaryTextColor, scheme.secondaryTextColor),
            binding.soundSettings.iconButtonTintTarget(oldSecondaryTextColor, scheme.secondaryTextColor),
            binding.sleepTimer.iconButtonTintTarget(oldSecondaryTextColor, scheme.secondaryTextColor),
            binding.favorite.iconButtonTintTarget(oldSecondaryTextColor, scheme.secondaryTextColor),
            binding.menu.iconButtonTintTarget(oldSecondaryTextColor, scheme.secondaryTextColor)
        )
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
            _binding?.playPauseButton?.setIconResource(R.drawable.ic_pause_24dp)
        } else {
            _binding?.playPauseButton?.setIconResource(R.drawable.ic_play_24dp)
        }
    }

    internal fun setFavorite(isFavorite: Boolean, withAnimation: Boolean) {
        if (this.isFavorite != isFavorite) {
            this.isFavorite = isFavorite
            val iconRes = if (withAnimation) {
                if (isFavorite) R.drawable.avd_favorite else R.drawable.avd_unfavorite
            } else {
                if (isFavorite) R.drawable.ic_favorite_24dp else R.drawable.ic_favorite_outline_24dp
            }
            binding.favorite.setIconResource(iconRes)
            binding.favorite.icon?.let {
                if (it is AnimatedVectorDrawable) {
                    it.start()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}