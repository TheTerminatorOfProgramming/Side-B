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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.local.MetadataReader
import com.ttop.audiodeck.data.local.toBitmap
import com.ttop.audiodeck.extensions.resources.getResized
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.extensions.webSearch
import com.ttop.audiodeck.ui.component.base.AbsTagEditorActivity
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf

/**
 * @author Christians M. A. (mardous)
 */
class AlbumTagEditorActivity : AbsTagEditorActivity() {

    override val viewModel by viewModel<TagEditorViewModel> {
        parametersOf(getEditTarget())
    }

    override val placeholderIconRes: Int = R.drawable.ic_album_24dp

    private var album by mutableStateOf("")
    private var albumArtist by mutableStateOf("")
    private var conductor by mutableStateOf("")
    private var publisher by mutableStateOf("")
    private var genre by mutableStateOf("")
    private var year by mutableStateOf("")
    private var trackTotal by mutableStateOf("")
    private var discNumber by mutableStateOf("")
    private var discTotal by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.artworkResult.observe(this) { artwork ->
            setImageBitmap(artwork?.toBitmap()?.getResized(1080))
        }
        viewModel.tagResult.observe(this) { tagResult ->
            album = tagResult.album.orEmpty()
            albumArtist = tagResult.albumArtist.orEmpty()
            conductor = tagResult.conductor.orEmpty()
            publisher = tagResult.publisher.orEmpty()
            genre = tagResult.genre.orEmpty()
            year = tagResult.year.orEmpty()
            trackTotal = tagResult.trackTotal.orEmpty()
            discNumber = tagResult.discNumber.orEmpty()
            discTotal = tagResult.discTotal.orEmpty()
        }
        viewModel.loadContent()
    }

    @Composable
    override fun EditorFields(primaryColor: Color) {
        TagEditorTextField(
            value = album,
            onValueChange = { album = it },
            label = stringResource(R.string.album),
            primaryColor = primaryColor
        )

        TagEditorTextField(
            value = albumArtist,
            onValueChange = { albumArtist = it },
            label = stringResource(R.string.album_artist),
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
                Spacer(modifier = Modifier.fillMaxWidth())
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
    }

    override fun onDefaultGenreSelection(genre: String) {
        this.genre = if (this.genre.isNotBlank()) {
            "${this.genre};$genre"
        } else {
            genre
        }
    }

    override fun downloadOnlineImage() {
        if (albumArtist.isBlank() || album.isBlank()) {
            showToast(resources.getString(R.string.album_or_artist_empty))
            return
        }
        viewModel.getAlbumInfo(albumArtist, album).observe(this) { deezerAlbum ->
            val url = deezerAlbum?.imageUrl
            if (!url.isNullOrEmpty()) {
                loadImageFromUrl(url)
            } else {
                showToast(R.string.could_not_download_album_cover)
            }
        }
    }

    override fun searchOnlineImage() {
        webSearch(album, albumArtist)
    }

    override fun restoreImage() {
        viewModel.loadArtwork()
    }

    override val propertyMap: Map<String, String?>
        get() = hashMapOf(
            MetadataReader.ALBUM to album,
            MetadataReader.ALBUM_ARTIST to albumArtist,
            MetadataReader.PRODUCER to conductor,
            MetadataReader.COPYRIGHT to publisher,
            MetadataReader.GENRE to genre,
            MetadataReader.YEAR to year,
            MetadataReader.TRACK_TOTAL to trackTotal,
            MetadataReader.DISC_NUMBER to discNumber,
            MetadataReader.DISC_TOTAL to discTotal
        )
}
