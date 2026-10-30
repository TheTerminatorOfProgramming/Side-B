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

package com.ttop.audiodeck.ui.screen.player.styles.compactstyle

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
import com.ttop.audiodeck.databinding.FragmentCompactPlayerPlaybackControlsBinding
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.resources.backgroundColor
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.toColorStateList
import com.ttop.audiodeck.extensions.resources.withAlpha

/**
 * @author Christians M. A. (mardous)
 */
class CompactPlayerControlsFragment : AbsPlayerControlsFragment(R.layout.fragment_compact_player_playback_controls) {

    private var _binding: FragmentCompactPlayerPlaybackControlsBinding? = null
    private val binding get() = _binding!!

    override val seekBar: SeekBar?
        get() = _binding?.progressSlider

    override val repeatButton: MaterialButton?
        get() = _binding?.repeatButton

    override val shuffleButton: MaterialButton?
        get() = _binding?.shuffleButton

    override val nextButton: View?
        get() = _binding?.nextButton

    override val previousButton: View?
        get() = _binding?.previousButton

    override val songCurrentProgress: TextView?
        get() = _binding?.songCurrentProgress

    override val songTotalTime: TextView?
        get() = _binding?.songTotalTime

    override val songTitleView: TextView?
        get() = _binding?.title

    override val songArtistView: TextView?
        get() = _binding?.text

    override val songInfoView: TextView?
        get() = _binding?.songInfo

    private var isFavorite: Boolean = false
    private var popupMenu: PopupMenu? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentCompactPlayerPlaybackControlsBinding.bind(view)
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
                if (scheme.mode == Mode.VibrantGradient) {
                    binding.queueInfoContainer.backgroundTintList = scheme.surfaceColor.toColorStateList()
                    binding.queueInfo.setTextColor(scheme.primaryColor)
                }else {
                    binding.queueInfoContainer.backgroundTintList = scheme.primaryColor.toColorStateList()
                    binding.queueInfo.setTextColor(scheme.surfaceColor)
                }

                when (scheme.mode) {
                    Mode.VibrantColor -> {
                        setPlaybackControlsColors(scheme.surfaceColor, scheme.surfaceColor.withAlpha(0.5f))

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
                    }
                    Mode.AppTheme -> {
                        setPlaybackControlsColors(scheme.surfaceColor, scheme.surfaceColor.withAlpha(0.5f))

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
                    }
                    Mode.VibrantGradient -> {
                        setPlaybackControlsColors(scheme.primaryColor, scheme.primaryColor.withAlpha(0.5f))

                        binding.shuffleButton.rippleColor = scheme.primaryColor.toColorStateList()
                        binding.playPauseButton.rippleColor = scheme.primaryColor.toColorStateList()
                        binding.nextButton.rippleColor = scheme.primaryColor.toColorStateList()
                        binding.previousButton.rippleColor = scheme.primaryColor.toColorStateList()
                        binding.repeatButton.rippleColor = scheme.primaryColor.toColorStateList()
                        binding.favorite.rippleColor = scheme.primaryColor.toColorStateList()
                        binding.menu.rippleColor = scheme.primaryColor.toColorStateList()
                        binding.soundSettings.rippleColor = scheme.primaryColor.toColorStateList()
                        binding.styleSettings.rippleColor = scheme.primaryColor.toColorStateList()
                        binding.sleepTimer.rippleColor = scheme.primaryColor.toColorStateList()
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
        val buttonBackground = if (scheme.mode == Mode.VibrantGradient) {
            scheme.surfaceColor
        }else {
            scheme.primaryColor
        }

        val buttonForeground = if (scheme.mode == Mode.VibrantGradient) {
            scheme.primaryColor
        }else {
            scheme.surfaceColor
        }

        val headings = if (scheme.mode == Mode.VibrantGradient) {
            if (resources.isTablet) scheme.primaryColor else scheme.surfaceColor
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

        val oldPlayPauseColor = binding.playPauseButton.backgroundTintList?.defaultColor
            ?: Color.TRANSPARENT

        val oldControlColor = binding.nextButton.iconTint.defaultColor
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
            binding.playPauseButton.iconButtonTintTarget(oldPlayPauseColor, buttonForeground),
            binding.progressSlider.tintTarget(oldSliderColor, buttonBackground),
            binding.menu.iconButtonTintTarget(oldControlColor, headings),
            binding.favorite.iconButtonTintTarget(oldControlColor, headings),
            binding.nextButton.iconButtonTintTarget(oldControlColor, buttonForeground),
            binding.previousButton.iconButtonTintTarget(oldControlColor, buttonForeground),
            binding.shuffleButton.iconButtonTintTarget(oldShuffleColor, newShuffleColor),
            binding.repeatButton.iconButtonTintTarget(oldRepeatColor, newRepeatColor),
            binding.title.tintTarget(oldPrimaryTextColor, headings),
            binding.text.tintTarget(oldSecondaryTextColor, headings),
            binding.songInfo.tintTarget(oldSecondaryTextColor, buttonBackground),
            binding.songCurrentProgress.tintTarget(oldSecondaryTextColor, buttonBackground),
            binding.songTotalTime.tintTarget(oldSecondaryTextColor, buttonBackground),
            binding.sleepTimer.iconButtonTintTarget(oldControlColor, buttonBackground),
            binding.soundSettings.iconButtonTintTarget(oldControlColor, buttonBackground),
            binding.styleSettings.iconButtonTintTarget(oldControlColor, buttonBackground),
            binding.shuffleButton.surfaceTintTarget(buttonBackground),
            binding.playPauseButton.surfaceTintTarget(buttonBackground),
            binding.nextButton.surfaceTintTarget(buttonBackground),
            binding.previousButton.surfaceTintTarget(buttonBackground),
            binding.repeatButton.surfaceTintTarget(buttonBackground)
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