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

package com.ttop.audiodeck.ui.screen.tageditor

import android.os.Bundle
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.local.MetadataReader
import com.ttop.audiodeck.data.local.toBitmap
import com.ttop.audiodeck.data.remote.musicbrainz.model.MusicBrainzRecording
import com.ttop.audiodeck.extensions.resources.getResized
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.extensions.webSearch
import com.ttop.audiodeck.ui.component.base.AbsTagEditorActivity
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf

/**
 * @author Christians M. A. (mardous)
 */
class SongTagEditorActivity : AbsTagEditorActivity() {

    override val viewModel by viewModel<TagEditorViewModel> {
        parametersOf(getEditTarget())
    }

    override val placeholderIconRes: Int = R.drawable.ic_music_note_24dp

    private var songTitle by mutableStateOf("")
    private var album by mutableStateOf("")
    private var artist by mutableStateOf("")
    private var albumArtist by mutableStateOf("")
    private var composer by mutableStateOf("")
    private var conductor by mutableStateOf("")
    private var publisher by mutableStateOf("")
    private var genre by mutableStateOf("")
    private var year by mutableStateOf("")
    private var trackNumber by mutableStateOf("")
    private var trackTotal by mutableStateOf("")
    private var discNumber by mutableStateOf("")
    private var discTotal by mutableStateOf("")
    private var lyrics by mutableStateOf("")
    private var lyricist by mutableStateOf("")
    private var arranger by mutableStateOf("")
    private var comment by mutableStateOf("")

    private var showMusicBrainzSearch by mutableStateOf(false)
    private var musicBrainzRecordings by mutableStateOf<List<MusicBrainzRecording>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.artworkResult.observe(this) { picture ->
            setImageBitmap(picture?.toBitmap()?.getResized(1080))
        }
        viewModel.tagResult.observe(this) { tagResult ->
            songTitle = tagResult.title.orEmpty()
            album = tagResult.album.orEmpty()
            artist = tagResult.artist.orEmpty()
            albumArtist = tagResult.albumArtist.orEmpty()
            composer = tagResult.composer.orEmpty()
            conductor = tagResult.conductor.orEmpty()
            publisher = tagResult.publisher.orEmpty()
            genre = tagResult.genre.orEmpty()
            year = tagResult.year.orEmpty()
            trackNumber = tagResult.trackNumber.orEmpty()
            trackTotal = tagResult.trackTotal.orEmpty()
            discNumber = tagResult.discNumber.orEmpty()
            discTotal = tagResult.discTotal.orEmpty()
            lyrics = tagResult.lyrics.orEmpty()
            lyricist = tagResult.lyricist.orEmpty()
            arranger = tagResult.arranger.orEmpty()
            comment = tagResult.comment.orEmpty()
        }
        viewModel.loadContent()
    }

    @Composable
    override fun RowScope.TopBarActions(primaryColor: Color) {
        IconButton(
            onClick = { showMusicBrainzSearch = true },
            enabled = !isSaving
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_auto_awesome_24dp),
                contentDescription = stringResource(R.string.action_auto_fill_from_musicbrainz),
                tint = primaryColor
            )
        }
    }

    @Composable
    override fun EditorFields(primaryColor: Color) {
        TagEditorTextField(
            value = songTitle,
            onValueChange = { songTitle = it },
            label = stringResource(R.string.title),
            primaryColor = primaryColor
        )

        TagEditorTextField(
            value = album,
            onValueChange = { album = it },
            label = stringResource(R.string.album),
            primaryColor = primaryColor
        )

        TagEditorTextField(
            value = artist,
            onValueChange = { artist = it },
            label = stringResource(R.string.artist),
            primaryColor = primaryColor
        )

        TagEditorTextField(
            value = albumArtist,
            onValueChange = { albumArtist = it },
            label = stringResource(R.string.album_artist),
            primaryColor = primaryColor
        )

        TagEditorTextField(
            value = composer,
            onValueChange = { composer = it },
            label = stringResource(R.string.composer),
            primaryColor = primaryColor
        )

        TagEditorTextField(
            value = conductor,
            onValueChange = { conductor = it },
            label = stringResource(R.string.conductor),
            primaryColor = primaryColor
        )

        TagEditorTextField(
            value = publisher,
            onValueChange = { publisher = it },
            label = stringResource(R.string.publisher),
            primaryColor = primaryColor
        )

        TagEditorTwoColumnRow(
            startContent = {
                TagEditorGenreField(
                    value = genre,
                    onValueChange = { genre = it },
                    primaryColor = primaryColor,
                    onSelectGenreClick = { selectDefaultGenre() }
                )
            },
            endContent = {
                TagEditorTextField(
                    value = year,
                    onValueChange = { year = it },
                    label = stringResource(R.string.year),
                    primaryColor = primaryColor,
                    keyboardType = KeyboardType.Number
                )
            }
        )

        TagEditorTwoColumnRow(
            startContent = {
                TagEditorTextField(
                    value = trackNumber,
                    onValueChange = { trackNumber = it },
                    label = stringResource(R.string.track),
                    primaryColor = primaryColor,
                    keyboardType = KeyboardType.Number
                )
            },
            endContent = {
                TagEditorTextField(
                    value = trackTotal,
                    onValueChange = { trackTotal = it },
                    label = stringResource(R.string.track_total),
                    primaryColor = primaryColor,
                    keyboardType = KeyboardType.Number
                )
            }
        )

        TagEditorTwoColumnRow(
            startContent = {
                TagEditorTextField(
                    value = discNumber,
                    onValueChange = { discNumber = it },
                    label = stringResource(R.string.disc),
                    primaryColor = primaryColor,
                    keyboardType = KeyboardType.Number
                )
            },
            endContent = {
                TagEditorTextField(
                    value = discTotal,
                    onValueChange = { discTotal = it },
                    label = stringResource(R.string.disc_total),
                    primaryColor = primaryColor,
                    keyboardType = KeyboardType.Number
                )
            }
        )

        TagEditorTextField(
            value = lyrics,
            onValueChange = { lyrics = it },
            label = stringResource(R.string.lyrics),
            primaryColor = primaryColor,
            capitalization = KeyboardCapitalization.Sentences,
            singleLine = false,
            minLines = 4,
            maxLines = 10
        )

        TagEditorTextField(
            value = lyricist,
            onValueChange = { lyricist = it },
            label = stringResource(R.string.lyricist),
            primaryColor = primaryColor
        )

        TagEditorTextField(
            value = arranger,
            onValueChange = { arranger = it },
            label = stringResource(R.string.arranger),
            primaryColor = primaryColor
        )

        TagEditorTextField(
            value = comment,
            onValueChange = { comment = it },
            label = stringResource(R.string.comment),
            primaryColor = primaryColor,
            capitalization = KeyboardCapitalization.Sentences,
            singleLine = false,
            minLines = 3,
            maxLines = 6
        )
    }

    @Composable
    override fun ExtraDialogs(surfaceColor: Color, primaryColor: Color) {
        if (showMusicBrainzSearch) {
            MusicBrainzSearchDialog(
                initialTitle = songTitle,
                initialArtist = artist,
                surfaceColor = surfaceColor,
                primaryColor = primaryColor,
                onSearch = { searchTitle, searchArtist ->
                    showMusicBrainzSearch = false
                    if (searchTitle.isNotBlank() && searchArtist.isNotBlank()) {
                        searchMusicBrainz(searchTitle, searchArtist)
                    } else {
                        showToast(R.string.album_or_artist_empty)
                    }
                },
                onDismiss = { showMusicBrainzSearch = false }
            )
        }

        val recordings = musicBrainzRecordings
        if (!recordings.isNullOrEmpty()) {
            MusicBrainzRecordingSelectionDialog(
                recordings = recordings,
                surfaceColor = surfaceColor,
                primaryColor = primaryColor,
                onSelect = { selectedRecording ->
                    musicBrainzRecordings = null
                    viewModel.fetchMusicBrainzRecordingDetails(selectedRecording).observe(this) { tagResult ->
                        if (tagResult != null) {
                            applyMusicBrainzTags(tagResult)
                        }
                    }
                },
                onDismiss = { musicBrainzRecordings = null }
            )
        }
    }

    private fun searchMusicBrainz(title: String, artist: String) {
        showToast(R.string.searching)
        viewModel.fetchMusicBrainzTags(title, artist).observe(this) { response ->
            if (response == null || response.recordings.isEmpty()) {
                showToast(R.string.musicbrainz_no_results)
                return@observe
            }
            musicBrainzRecordings = response.recordings
        }
    }

    private fun applyMusicBrainzTags(mbContent: Pair<String?, TagEditorResult>) {
        val (imageUrl, tags) = mbContent
        if (imageUrl != null) loadImageFromUrl(imageUrl)
        if (tags.title != null) songTitle = tags.title
        if (tags.artist != null) artist = tags.artist
        if (tags.album != null) album = tags.album
        if (tags.albumArtist != null) albumArtist = tags.albumArtist
        if (tags.composer != null) composer = tags.composer
        if (tags.genre != null) genre = tags.genre
        if (tags.year != null) year = tags.year
        if (tags.trackNumber != null) trackNumber = tags.trackNumber
        if (tags.trackTotal != null) trackTotal = tags.trackTotal
        if (tags.discNumber != null) discNumber = tags.discNumber
        if (tags.discTotal != null) discTotal = tags.discTotal
        if (tags.lyricist != null) lyricist = tags.lyricist
        if (tags.comment != null) comment = tags.comment
    }

    override fun onDefaultGenreSelection(genre: String) {
        this.genre = if (this.genre.isNotBlank()) {
            "${this.genre};$genre"
        } else {
            genre
        }
    }

    override fun downloadOnlineImage() {
        val artistQuery = albumArtist.ifBlank { artist }
        if (songTitle.isBlank() || artistQuery.isBlank()) {
            showToast(resources.getString(R.string.album_or_artist_empty))
            return
        }
        viewModel.getTrackInfo(artistQuery, songTitle).observe(this) { deezerTrack ->
            val url = deezerTrack?.imageUrl
            if (!url.isNullOrEmpty()) {
                loadImageFromUrl(url)
            } else {
                showToast(R.string.could_not_download_album_cover)
            }
        }
    }

    override fun searchOnlineImage() {
        webSearch(songTitle, artist)
    }

    override fun restoreImage() {
        viewModel.loadArtwork()
    }

    override val propertyMap: Map<String, String?>
        get() = hashMapOf(
            MetadataReader.TITLE to songTitle,
            MetadataReader.ALBUM to album,
            MetadataReader.ARTIST to artist,
            MetadataReader.ALBUM_ARTIST to albumArtist,
            MetadataReader.COMPOSER to composer,
            MetadataReader.PRODUCER to conductor,
            MetadataReader.COPYRIGHT to publisher,
            MetadataReader.GENRE to genre,
            MetadataReader.YEAR to year,
            MetadataReader.TRACK_NUMBER to trackNumber,
            MetadataReader.TRACK_TOTAL to trackTotal,
            MetadataReader.DISC_NUMBER to discNumber,
            MetadataReader.DISC_TOTAL to discTotal,
            MetadataReader.LYRICS to lyrics,
            MetadataReader.LYRICIST to lyricist,
            MetadataReader.ARRANGER to arranger,
            MetadataReader.COMMENT to comment
        )
}
