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
package com.ttop.audiodeck.ui.screen.info

import android.app.Dialog
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.annotation.IdRes
import androidx.core.view.isGone
import androidx.navigation.fragment.navArgs
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.databinding.FragmentSongDetailsBinding
import com.ttop.audiodeck.extensions.dip
import com.ttop.audiodeck.extensions.resources.show
import com.ttop.audiodeck.extensions.resources.toColorStateList
import com.ttop.audiodeck.extensions.resources.withAlpha
import com.ttop.audiodeck.extensions.toHtml
import com.ttop.audiodeck.ui.screen.MainActivity
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel
import kotlin.getValue

/**
 * @author Christians M. A. (mardous)
 */
class SongDetailFragment : BottomSheetDialogFragment(R.layout.fragment_song_details) {

    val mainActivity: MainActivity
        get() = requireActivity() as MainActivity

    private val navArgs: SongDetailFragmentArgs by navArgs()
    private val viewModel: InfoViewModel by viewModel()

    private val playerViewModel: PlayerViewModel by activityViewModel()

    private val song: Song
        get() = navArgs.extraSong

    private var _binding: FragmentSongDetailsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState) as BottomSheetDialog
        dialog.setOnShowListener {
            dialog.behavior.apply {
                peekHeight = dip(R.dimen.details_height)
                maxHeight = peekHeight
            }
        }
        return dialog
    }

    override fun getTheme(): Int = R.style.BottomSheetDialogTheme_EdgeToEdge

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        _binding = FragmentSongDetailsBinding.bind(view)

        binding.cardView.setCardBackgroundColor(playerViewModel.colorScheme.surfaceColor.toColorStateList())
        binding.cardView.strokeColor = playerViewModel.colorScheme.secondaryTextColor
        binding.detailsTitle.setTextColor(playerViewModel.colorScheme.secondaryTextColor)

        viewModel.songDetail(requireContext(), song).observe(this) { detail ->
            binding.progressIndicator.hide()
            if (detail == SongInfoResult.Empty) {
                binding.empty.show()
            } else {
                binding.detailsTitle.text = detail.title
                //Fill media info
                fillInfoView(R.id.title, R.string.title, detail.title)
                fillInfoView(R.id.artist, R.string.artist, detail.artist)
                fillInfoView(R.id.album, R.string.album, detail.album)
                fillInfoView(R.id.album_artist, R.string.album_artist, detail.albumArtist)
                fillInfoView(R.id.track_number, R.string.track, detail.trackNumber)
                fillInfoView(R.id.disc_number, R.string.disc, detail.discNumber)
                fillInfoView(R.id.year, R.string.year, detail.albumYear)
                fillInfoView(R.id.genre, R.string.genre, detail.genre)
                fillInfoView(R.id.composer, R.string.composer, detail.composer)
                fillInfoView(R.id.conductor, R.string.conductor, detail.conductor)
                fillInfoView(R.id.publisher, R.string.publisher, detail.publisher)

                //Fill playback stats
                fillInfoView(R.id.played, R.string.played, detail.playCount)
                fillInfoView(R.id.skipped, R.string.skipped, detail.skipCount)
                fillInfoView(R.id.last_played, R.string.last_played, detail.lastPlayedDate)

                //Fill file info
                fillInfoView(R.id.length, R.string.length, detail.trackLength)
                fillInfoView(R.id.replay_gain, R.string.replay_gain, detail.replayGain)
                fillInfoView(R.id.size, R.string.size, detail.fileSize)
                fillInfoView(R.id.path, R.string.label_file_path, detail.filePath)
                fillInfoView(R.id.last_modified, R.string.label_last_modified, detail.dateModified)
                fillInfoView(R.id.comment, R.string.comment, detail.comment)

                // Audio Header Info
                detail.audioHeaderInfo?.let { info ->
                    fillInfoView(R.id.audio_format, R.string.label_file_format, info.format)
                    fillInfoView(R.id.audio_bitrate, R.string.label_bit_rate, info.bitrate)
                    fillInfoView(R.id.audio_sample_rate, R.string.label_sampling_rate, info.sampleRate)
                    fillInfoView(R.id.audio_channels, R.string.label_channels, info.channels)
                    fillInfoView(R.id.audio_vbr, R.string.label_variable_bitrate, info.vbr)
                    fillInfoView(R.id.audio_lossless, R.string.label_lossless, info.lossless)
                }
                binding.container.show()
            }
        }
    }

    private fun fillInfoView(@IdRes idRes: Int, titleRes: Int, info: String?) {
        val textView = binding.container.findViewById<TextView>(idRes)
        if (info.isNullOrEmpty()) {
            textView.isGone = true
        } else {
            val hexColor = String.format("#%06X", 0xFFFFFF and playerViewModel.colorScheme.secondaryTextColor)
            val hexColor1 = String.format("#%06X", 0xFFFFFF and playerViewModel.colorScheme.secondaryTextColor.withAlpha(0.6f))
            val text = "<b><font color=$hexColor>${getString(titleRes)}: </font></b><font color=$hexColor1>$info</font>".toHtml()
            textView.setText(titleRes)
            textView.text = text
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        _binding = null

    }
}