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

package com.ttop.audiodeck.ui.fragments.other

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.os.Bundle
import android.text.style.ForegroundColorSpan
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.Target
import com.ttop.audiodeck.R
import com.ttop.audiodeck.databinding.FragmentMiniPlayerBinding
import com.ttop.audiodeck.extensions.glide.getDefaultGlideTransition
import com.ttop.audiodeck.extensions.glide.getSongGlideModel
import com.ttop.audiodeck.extensions.glide.songOptions
import com.ttop.audiodeck.extensions.isNightMode
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.resources.accentColor
import com.ttop.audiodeck.extensions.resources.show
import com.ttop.audiodeck.extensions.resources.textColorPrimary
import com.ttop.audiodeck.extensions.resources.textColorSecondary
import com.ttop.audiodeck.extensions.resources.toForegroundColorSpan
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.viewmodels.player.PlayerViewModel
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import kotlin.math.abs

class MiniPlayerFragment : Fragment(R.layout.fragment_mini_player),
    View.OnClickListener {

    private val playerViewModel: PlayerViewModel by activityViewModel()

    private var _binding: FragmentMiniPlayerBinding? = null
    private val binding get() = _binding!!

    private var target: Target<Bitmap>? = null

    @SuppressLint("ClickableViewAccessibility")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentMiniPlayerBinding.bind(view)
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.currentSongFlow.collect {
                updateCurrentSong()
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.progressFlow.collect {
                binding.progressBar.max = it.total.toInt()
                binding.progressBar.setProgressCompat(it.progress.toInt(), true)
            }
        }
        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.isPlayingFlow.collect { isPlaying ->
                updatePlayPause(isPlaying)
            }
        }

        setUpButtons()
        view.setOnTouchListener { _, event -> flingPlayBackController.onTouchEvent(event) }
    }

    private fun setUpButtons() {
        setupExtraControls()
        binding.actionNext.setOnClickListener(this)
        binding.actionPrevious.setOnClickListener(this)
        binding.actionPlayPause.setOnClickListener(this)

        binding.songTitle.setTextColor(when (Preferences.generalTheme) {
            GeneralTheme.BLACK,
            GeneralTheme.AUTO -> {
                if (requireContext().isNightMode) {
                    ColorStateList.valueOf(ContextCompat.getColor(requireContext(), android.R.color.white))
                }else {
                    ColorStateList.valueOf(ContextCompat.getColor(requireContext(), android.R.color.black))
                }
            }
            GeneralTheme.MD3 -> ColorStateList.valueOf(requireContext().accentColor())
            else -> ColorStateList.valueOf(requireContext().accentColor())
        })
        binding.songArtist.setTextColor(when (Preferences.generalTheme) {
            GeneralTheme.BLACK,
            GeneralTheme.AUTO -> {
                if (requireContext().isNightMode) {
                    ColorStateList.valueOf(ContextCompat.getColor(requireContext(), android.R.color.white))
                }else {
                    ColorStateList.valueOf(ContextCompat.getColor(requireContext(), android.R.color.black))
                }
            }
            GeneralTheme.MD3 -> ColorStateList.valueOf(requireContext().accentColor())
            else -> ColorStateList.valueOf(requireContext().accentColor())
        })
        binding.actionNext.iconTint = when (Preferences.generalTheme) {
            GeneralTheme.BLACK,
            GeneralTheme.AUTO -> {
                if (requireContext().isNightMode) {
                    ColorStateList.valueOf(ContextCompat.getColor(requireContext(), android.R.color.white))
                }else {
                    ColorStateList.valueOf(ContextCompat.getColor(requireContext(), android.R.color.black))
                }
            }
            GeneralTheme.MD3 -> ColorStateList.valueOf(requireContext().accentColor())
            else -> ColorStateList.valueOf(requireContext().accentColor())
        }
        binding.actionPrevious.iconTint = when (Preferences.generalTheme) {
            GeneralTheme.BLACK,
            GeneralTheme.AUTO -> {
                if (requireContext().isNightMode) {
                    ColorStateList.valueOf(ContextCompat.getColor(requireContext(), android.R.color.white))
                }else {
                    ColorStateList.valueOf(ContextCompat.getColor(requireContext(), android.R.color.black))
                }
            }
            GeneralTheme.MD3 -> ColorStateList.valueOf(requireContext().accentColor())
            else -> ColorStateList.valueOf(requireContext().accentColor())
        }
        binding.actionPlayPause.iconTint = when (Preferences.generalTheme) {
            GeneralTheme.BLACK,
            GeneralTheme.AUTO -> {
                if (requireContext().isNightMode) {
                    ColorStateList.valueOf(ContextCompat.getColor(requireContext(), android.R.color.white))
                }else {
                    ColorStateList.valueOf(ContextCompat.getColor(requireContext(), android.R.color.black))
                }
            }
            GeneralTheme.MD3 -> ColorStateList.valueOf(requireContext().accentColor())
            else -> ColorStateList.valueOf(requireContext().accentColor())
        }
        binding.progressBar.setIndicatorColor(when (Preferences.generalTheme) {
            GeneralTheme.BLACK,
            GeneralTheme.AUTO -> {
                if (requireContext().isNightMode) {
                  ContextCompat.getColor(requireContext(), android.R.color.white)
                }else {
                    ContextCompat.getColor(requireContext(), android.R.color.black)
                }
            }
            GeneralTheme.MD3 -> requireContext().accentColor()
            else -> requireContext().accentColor()
        })
        binding.progressBar.trackColor = ContextCompat.getColor(requireContext(), android.R.color.transparent)
    }

    fun setupExtraControls() {
        if (resources.isTablet) {
            binding.actionNext.show()
            binding.actionPrevious.show()
        } else {
            binding.actionNext.isVisible = Preferences.extraControls
            binding.actionPrevious.isVisible = Preferences.extraControls
        }
    }

    override fun onClick(view: View) {
        when (view) {
            binding.actionPlayPause -> playerViewModel.togglePlayPause()
            binding.actionNext -> playerViewModel.playNext()
            binding.actionPrevious -> playerViewModel.back()
        }
    }

    override fun onDestroyView() {
        Glide.with(this).clear(target)
        super.onDestroyView()
        _binding = null
    }

    private fun updatePlayPause(isPlaying: Boolean) {
        if (isPlaying) {
            binding.actionPlayPause.setIconResource(R.drawable.ic_pause_24dp)
        } else {
            binding.actionPlayPause.setIconResource(R.drawable.ic_play_24dp)
        }
    }

    private fun updateCurrentSong() {
        val song = playerViewModel.currentSong

        binding.songTitle.isSelected = true
        binding.songArtist.isSelected = true

        binding.songTitle.text = song.title
        binding.songArtist.text = song.displayArtistName()

        target = Glide.with(this@MiniPlayerFragment)
            .asBitmap()
            .load(song.getSongGlideModel())
            .transition(getDefaultGlideTransition())
            .songOptions(song)
            .into(binding.image)
    }

    private var flingPlayBackController = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                if (abs(velocityX) > abs(velocityY)) {
                    if (velocityX < 0) {
                        playerViewModel.playNext()
                        return true
                    } else if (velocityX > 0) {
                        playerViewModel.playPrevious()
                        return true
                    }
                }
                return false
            }
        })
}