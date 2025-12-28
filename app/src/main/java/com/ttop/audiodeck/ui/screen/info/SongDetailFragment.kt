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
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.annotation.IdRes
import androidx.core.view.isGone
import androidx.navigation.fragment.navArgs
import coil3.request.Disposable
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.coil.songImage
import com.ttop.audiodeck.data.local.EditTarget
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.databinding.FragmentSongDetailsBinding
import com.ttop.audiodeck.extensions.dip
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.resources.show
import com.ttop.audiodeck.extensions.resources.toColorStateList
import com.ttop.audiodeck.extensions.resources.withAlpha
import com.ttop.audiodeck.extensions.toHtml
import com.ttop.audiodeck.ui.component.base.AbsTagEditorActivity
import com.ttop.audiodeck.ui.component.base.goToDestination
import com.ttop.audiodeck.ui.screen.MainActivity
import com.ttop.audiodeck.ui.screen.lyrics.LyricsEditorFragmentArgs
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.screen.tageditor.SongTagEditorActivity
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

    private var disposable: Disposable? = null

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

        binding.editLyrics.setOnClickListener {
            goToDestination(
                requireActivity(),
                R.id.nav_lyrics_editor,
                LyricsEditorFragmentArgs.Builder(song)
                    .build()
                    .toBundle()
            )
        }

        binding.editTags.setOnClickListener {
            val tagEditor =
                Intent(requireContext(), SongTagEditorActivity::class.java)
            tagEditor.putExtra(
                AbsTagEditorActivity.EXTRA_TARGET,
                EditTarget.song(song)
            )
            startActivity(tagEditor)
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.currentSongFlow.collect { currentSong ->
                disposable = binding.image.songImage(currentSong)
            }
        }

        viewModel.songDetail(requireContext(), song).observe(this) { detail ->
            binding.progressIndicator.hide()
            if (detail == SongInfoResult.Empty) {
                binding.empty.show()
            } else {
                binding.detailsTitle.text = detail.title
                //Fill media info
                //fillInfoView(R.id.title, R.string.title, detail.title)
                fillInfoView(R.id.artist, detail.artist)

               fillInfoView(R.id.album, detail.album)
                fillInfoView(R.id.album_artist,detail.albumArtist)
                fillInfoView(R.id.genre, detail.genre)
                fillInfoView(R.id.year, detail.albumYear)
                fillInfoView(R.id.track, detail.trackNumber)
                fillInfoView(R.id.disc, detail.discNumber)

                /* fillInfoView(R.id.composer, R.string.composer, detail.composer)
                fillInfoView(R.id.conductor, R.string.conductor, detail.conductor)
                fillInfoView(R.id.publisher, R.string.publisher, detail.publisher)*/

                //Fill playback stats
                //fillInfoView(R.id.played, detail.playCount)
                //fillInfoView(R.id.skipped, detail.skipCount)
                //fillInfoView(R.id.last_played, detail.lastPlayedDate)

                //Fill file info
               fillInfoView(R.id.length, detail.trackLength)
                fillInfoView(R.id.size, detail.fileSize)
                fillInfoView(R.id.file_path,  detail.filePath)
                /*fillInfoView(R.id.replay_gain, R.string.replay_gain, detail.replayGain)
                fillInfoView(R.id.last_modified, R.string.label_last_modified, detail.dateModified)
                fillInfoView(R.id.comment, R.string.comment, detail.comment)*/

                // Audio Header Info
                detail.audioHeaderInfo?.let { info ->
                    fillInfoView(R.id.audio_format, info.format + " • " + info.lossless)
                    /*fillInfoView(R.id.audio_bitrate, R.string.label_bit_rate, info.bitrate)
                    fillInfoView(R.id.audio_sample_rate, R.string.label_sampling_rate, info.sampleRate)
                    fillInfoView(R.id.audio_channels, R.string.label_channels, info.channels)
                    fillInfoView(R.id.audio_vbr, R.string.label_variable_bitrate, info.vbr)
                    fillInfoView(R.id.audio_lossless, R.string.label_lossless, info.lossless)*/
                }
                binding.container.show()
            }
        }
    }

    private fun fillInfoView(@IdRes idRes: Int, info: String?) {
        val textView = binding.container.findViewById<TextView>(idRes)
        if (info.isNullOrEmpty()) {
            textView.isGone = true
        } else {
            textView.text = info
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        _binding = null

    }
}