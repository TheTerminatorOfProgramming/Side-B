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

package com.ttop.audiodeck.ui.screen.player.styles.peekstyle

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.AnimatedVectorDrawable
import android.graphics.drawable.RippleDrawable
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
import com.ttop.audiodeck.databinding.FragmentPeekPlayerPlaybackControlsBinding
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.core.model.action.NowPlayingAction
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.core.model.player.PlayerColorScheme.Mode
import com.ttop.audiodeck.core.model.player.PlayerTintTarget
import com.ttop.audiodeck.ui.component.base.AbsPlayerControlsFragment
import com.ttop.audiodeck.ui.component.base.SkipButtonTouchHandler.Companion.DIRECTION_NEXT
import com.ttop.audiodeck.ui.component.base.SkipButtonTouchHandler.Companion.DIRECTION_PREVIOUS
import com.ttop.audiodeck.core.model.player.iconButtonTintTarget
import com.ttop.audiodeck.core.model.player.surfaceTintTarget
import com.ttop.audiodeck.core.model.player.tintTarget
import com.ttop.audiodeck.extensions.resources.applyColor
import com.ttop.audiodeck.extensions.resources.backgroundColor
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.toColorStateList
import com.ttop.audiodeck.extensions.resources.withAlpha

/**
 * @author Christians M. A. (mardous)
 */
class PeekPlayerControlsFragment : AbsPlayerControlsFragment(R.layout.fragment_peek_player_playback_controls) {

    private var _binding: FragmentPeekPlayerPlaybackControlsBinding? = null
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

    override val songTitleView: TextView
        get() = binding.title

    override val songArtistView: TextView
        get() = binding.text

    override val songInfoView: TextView
        get() = binding.songInfo

    private var isFavorite: Boolean = false
    private var popupMenu: PopupMenu? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentPeekPlayerPlaybackControlsBinding.bind(view)
        setupListeners()
        setViewAction(binding.favorite, NowPlayingAction.ToggleFavoriteState)
        setViewAction(binding.soundSettings, NowPlayingAction.SoundSettings)
        setViewAction(binding.sleepTimer, NowPlayingAction.SleepTimer)
        setViewAction(binding.queueInfo, NowPlayingAction.OpenPlayQueue)
        setViewAction(binding.styleSettings, NowPlayingAction.StyleSettings)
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

        launchAndRepeatWithViewLifecycle {
            playerViewModel.colorSchemeFlow.collect { scheme ->
                binding.shuffleButton.rippleColor = scheme.surfaceColor.toColorStateList()
                binding.playPauseButton.rippleColor = scheme.surfaceColor.toColorStateList()
                binding.nextButton.rippleColor = scheme.surfaceColor.toColorStateList()
                binding.previousButton.rippleColor = scheme.surfaceColor.toColorStateList()
                binding.repeatButton.rippleColor = scheme.surfaceColor.toColorStateList()
                binding.favorite.rippleColor = scheme.surfaceColor.toColorStateList()
                binding.menu.rippleColor = scheme.surfaceColor.toColorStateList()
                binding.soundSettings.rippleColor = scheme.surfaceColor.toColorStateList()
                binding.styleSettings.rippleColor = scheme.surfaceColor.toColorStateList()
                binding.sleepTimer.rippleColor = scheme.surfaceColor.toColorStateList()

                binding.queueInfoContainer.backgroundTintList = scheme.primaryColor.toColorStateList()
                binding.queueInfo.setTextColor(scheme.surfaceColor)

                val foregroundDrawable = binding.queueInfoContainer.foreground

                if (foregroundDrawable is RippleDrawable) {
                    // Set your ripple color using ColorStateList for dynamic tints
                    val colorStateList = scheme.surfaceColor.toColorStateList()
                    foregroundDrawable.setColor(colorStateList)
                }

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
                    Mode.Blur -> {
                        setPlaybackControlsColors(scheme.toolbarColor, scheme.toolbarColor.withAlpha(0.5f))
                    }
                }
            }
        }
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
            binding.repeatButton -> {
                view.performHapticFeedback()
                playerViewModel.cycleRepeatMode()
            }
            binding.shuffleButton -> {
                view.performHapticFeedback()
                playerViewModel.toggleShuffleMode()
            }
            binding.playPauseButton -> {
                view.performHapticFeedback()
                playerViewModel.togglePlayPause()
            }
        }
    }

    override fun getTintTargets(scheme: PlayerColorScheme): List<PlayerTintTarget> {
        val oldPlayPauseColor = binding.playPauseButton.backgroundTintList?.defaultColor
            ?: Color.TRANSPARENT

        val oldControlColor = binding.nextButton.iconTint.defaultColor
        val oldSliderColor = binding.progressSlider.backgroundColor
        val oldPrimaryTextColor = binding.title.currentTextColor
        val oldSecondaryTextColor = binding.text.currentTextColor

        val oldShuffleColor = getPlaybackControlsColor(isShuffleModeOn)
        val newShuffleColor = getPlaybackControlsColor(
            isShuffleModeOn,
            scheme.surfaceColor,
            scheme.surfaceColor.withAlpha(0.5f)
        )
        val oldRepeatColor = getPlaybackControlsColor(isRepeatModeOn)
        val newRepeatColor = getPlaybackControlsColor(
            isRepeatModeOn,
            scheme.surfaceColor,
            scheme.surfaceColor.withAlpha(0.5f)
        )

        return listOfNotNull(
            binding.playPauseButton.iconButtonTintTarget(oldPlayPauseColor, scheme.surfaceColor),
            binding.progressSlider.tintTarget(oldSliderColor, scheme.toolbarColor),
            binding.menu.iconButtonTintTarget(oldControlColor, scheme.toolbarColor),
            binding.favorite.iconButtonTintTarget(oldControlColor, scheme.toolbarColor),
            binding.nextButton.iconButtonTintTarget(oldControlColor, scheme.surfaceColor),
            binding.previousButton.iconButtonTintTarget(oldControlColor, scheme.surfaceColor),
            binding.shuffleButton.iconButtonTintTarget(oldShuffleColor, newShuffleColor),
            binding.repeatButton.iconButtonTintTarget(oldRepeatColor, newRepeatColor),
            binding.title.tintTarget(oldPrimaryTextColor, scheme.toolbarColor),
            binding.text.tintTarget(oldSecondaryTextColor, scheme.toolbarColor),
            binding.songInfo.tintTarget(oldSecondaryTextColor, scheme.toolbarColor),
            binding.songCurrentProgress.tintTarget(oldSecondaryTextColor, scheme.toolbarColor),
            binding.songTotalTime.tintTarget(oldSecondaryTextColor, scheme.toolbarColor),
            binding.sleepTimer.iconButtonTintTarget(oldControlColor, scheme.toolbarColor),
            binding.soundSettings.iconButtonTintTarget(oldControlColor, scheme.toolbarColor),
            binding.styleSettings.iconButtonTintTarget(oldControlColor, scheme.toolbarColor),
            binding.shuffleButton.surfaceTintTarget(scheme.primaryColor),
            binding.playPauseButton.surfaceTintTarget(scheme.primaryColor),
            binding.nextButton.surfaceTintTarget(scheme.primaryColor),
            binding.previousButton.surfaceTintTarget(scheme.primaryColor),
            binding.repeatButton.surfaceTintTarget(scheme.primaryColor)
        )
    }

    override fun onSongInfoChanged(currentSong: Song, nextSong: Song) {
        _binding?.let { nonNullBinding ->
            nonNullBinding.title.text = currentSong.title
            nonNullBinding.text.text = getSongArtist(currentSong)
            nonNullBinding.queueInfo.text = getNextSongInfoSimple(nextSong)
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