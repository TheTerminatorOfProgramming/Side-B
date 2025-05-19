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

package com.ttop.apex2.ui.fragments.other

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.text.toSpannable
import androidx.core.view.isVisible
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.Target
import com.ttop.apex2.R
import com.ttop.apex2.databinding.FragmentMiniPlayerBinding
import com.ttop.apex2.extensions.glide.getDefaultGlideTransition
import com.ttop.apex2.extensions.glide.getSongGlideModel
import com.ttop.apex2.extensions.glide.songOptions
import com.ttop.apex2.extensions.isTablet
import com.ttop.apex2.extensions.resources.accentColor
import com.ttop.apex2.extensions.resources.desaturatedAccentColor
import com.ttop.apex2.extensions.resources.show
import com.ttop.apex2.extensions.resources.toColorStateList
import com.ttop.apex2.extensions.resources.toForegroundColorSpan
import com.ttop.apex2.extensions.utilities.DEFAULT_INFO_DELIMITER
import com.ttop.apex2.helper.MusicProgressViewUpdateHelper
import com.ttop.apex2.service.MusicPlayer
import com.ttop.apex2.ui.fragments.base.AbsMusicServiceFragment
import com.ttop.apex2.util.GeneralTheme
import com.ttop.apex2.util.Preferences
import kotlin.math.abs

class MiniPlayerFragment : AbsMusicServiceFragment(R.layout.fragment_mini_player),
    View.OnClickListener,
    MusicProgressViewUpdateHelper.Callback {

    private var _binding: FragmentMiniPlayerBinding? = null
    private val binding get() = _binding!!

    private lateinit var progressViewUpdateHelper: MusicProgressViewUpdateHelper

    private lateinit var primaryColorSpan: ForegroundColorSpan
    private lateinit var secondaryColorSpan: ForegroundColorSpan

    private var target: Target<Bitmap>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        progressViewUpdateHelper = MusicProgressViewUpdateHelper(this)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentMiniPlayerBinding.bind(view)
        primaryColorSpan = accentColor().toForegroundColorSpan()
        secondaryColorSpan = desaturatedAccentColor().toForegroundColorSpan()
        setUpButtons()
        view.setOnTouchListener(FlingPlayBackController(view.context))

        binding.actionPlayPause.iconTint = desaturatedAccentColor().toColorStateList()
        binding.actionNext.iconTint = desaturatedAccentColor().toColorStateList()
        binding.actionPrevious.iconTint = desaturatedAccentColor().toColorStateList()
    }

    private fun setUpButtons() {
        setupExtraControls()
        binding.actionNext.setOnClickListener(this)
        binding.actionPrevious.setOnClickListener(this)
        binding.actionPlayPause.setOnClickListener(this)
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
            binding.actionPlayPause -> MusicPlayer.togglePlayPause()
            binding.actionNext -> MusicPlayer.playNextSongAuto(MusicPlayer.isPlaying)
            binding.actionPrevious -> MusicPlayer.playPreviousSongAuto(MusicPlayer.isPlaying)
        }
    }

    override fun onResume() {
        super.onResume()
        progressViewUpdateHelper.start()
    }

    override fun onPause() {
        super.onPause()
        progressViewUpdateHelper.stop()
    }

    override fun onDestroyView() {
        Glide.with(this).clear(target)
        super.onDestroyView()
        _binding = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        updateCurrentSong()
        updatePlayPause()
    }

    override fun onPlayingMetaChanged() {
        super.onPlayingMetaChanged()
        updateCurrentSong()
    }

    override fun onPlayStateChanged() {
        super.onPlayStateChanged()
        updatePlayPause()
    }

    override fun onUpdateProgressViews(progress: Long, total: Long) {
        binding.progressBar.max = total.toInt()
        binding.progressBar.setProgressCompat(progress.toInt(), true)
    }

    private fun updateCurrentSong(){
        val indicatorColor = when (Preferences.generalTheme) {
            GeneralTheme.LIGHT -> {
                ContextCompat.getColor(requireContext(), android.R.color.black)
            }

            GeneralTheme.DARK, GeneralTheme.BLACK -> {
                ContextCompat.getColor(requireContext(), android.R.color.white)
            }

            GeneralTheme.AUTO -> {
                when (requireContext().resources?.configuration?.uiMode?.and(Configuration.UI_MODE_NIGHT_MASK)) {
                    Configuration.UI_MODE_NIGHT_YES -> {
                        ContextCompat.getColor(requireContext(), android.R.color.white)
                    }
                    Configuration.UI_MODE_NIGHT_NO,
                    Configuration.UI_MODE_NIGHT_UNDEFINED -> {
                        ContextCompat.getColor(requireContext(), android.R.color.black)
                    }
                    else -> {
                        ContextCompat.getColor(requireContext(), R.color.md_theme_surface)
                    }
                }
            }

            else -> {
                ContextCompat.getColor(requireContext(), android.R.color.black)
            }
        }

        val song = MusicPlayer.currentSong

        val builder = SpannableStringBuilder()

        val title = song.title.toSpannable()
        val text = song.artistName.toSpannable()
        val indicator = DEFAULT_INFO_DELIMITER.toSpannable()

        title.setSpan(
            ForegroundColorSpan(accentColor()),
            0,
            title.length,
            0
        )
        text.setSpan(
            ForegroundColorSpan(desaturatedAccentColor()),
            0,
            text.length,
            0
        )
        indicator.setSpan(
            ForegroundColorSpan(indicatorColor),
            0,
            indicator.length,
            0
        )

        builder.append(title).append(indicator).append(text)

        binding.songInfo.isSelected = true
        binding.songInfo.text = builder

        target = Glide.with(this@MiniPlayerFragment)
            .asBitmap()
            .load(song.getSongGlideModel())
            .transition(getDefaultGlideTransition())
            .songOptions(song)
            .into(binding.image)
    }

    private fun updatePlayPause() {
        if (MusicPlayer.isPlaying) {
            binding.actionPlayPause.setIconResource(R.drawable.ic_pause_24dp)
        } else {
            binding.actionPlayPause.setIconResource(R.drawable.ic_play_24dp)
        }
    }

    class FlingPlayBackController(context: Context) : View.OnTouchListener {
        private var flingPlayBackController =
            GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
                override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                    if (abs(velocityX) > abs(velocityY)) {
                        if (velocityX < 0) {
                            MusicPlayer.playNextSongAuto(MusicPlayer.isPlaying)
                            return true
                        } else if (velocityX > 0) {
                            MusicPlayer.playPreviousSongAuto(MusicPlayer.isPlaying)
                            return true
                        }
                    }
                    return false
                }
            })

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouch(v: View, event: MotionEvent): Boolean {
            return flingPlayBackController.onTouchEvent(event)
        }
    }

}