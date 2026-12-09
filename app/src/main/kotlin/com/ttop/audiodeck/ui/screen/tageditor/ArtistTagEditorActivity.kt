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

import android.net.Uri
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.local.MetadataReader
import com.ttop.audiodeck.extensions.openUrl
import com.ttop.audiodeck.extensions.webSearch
import com.ttop.audiodeck.ui.component.base.AbsTagEditorActivity
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf

/**
 * @author Christians M. A. (mardous)
 */
class ArtistTagEditorActivity : AbsTagEditorActivity() {

    override val viewModel by viewModel<TagEditorViewModel> {
        parametersOf(getEditTarget())
    }

    override val placeholderIconRes: Int = R.drawable.ic_artist_24dp

    private var albumArtistName: String? = null
    private var artistName: String? = null

    private var albumArtist by mutableStateOf("")
    private var genre by mutableStateOf("")
    private var discTotal by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.tagResult.observe(this) {
            artistName = it.artist
            albumArtistName = it.albumArtist
            albumArtist = it.albumArtist.orEmpty()
            genre = it.genre.orEmpty()
            discTotal = it.discTotal.orEmpty()
        }
        viewModel.loadContent()
        loadCurrentArtistImage()
    }

    @Composable
    override fun EditorFields(primaryColor: Color) {
        TagEditorTextField(
            value = albumArtist,
            onValueChange = { albumArtist = it },
            label = stringResource(R.string.artist),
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

    override fun selectImage() {
        TagEditorImageBottomSheet.show(supportFragmentManager, isArtist = true) { which ->
            when (which) {
                0 -> startImagePicker()
                1 -> searchOnlineImage()
                2 -> deleteImage()
            }
        }
    }

    override val hasDiscogsAction: Boolean = true

    override fun onDiscogsAction() {
        val query = albumArtist.ifBlank { artistName.orEmpty() }
        val searchQuery = query.ifBlank { "artist" }
        val url = "https://www.discogs.com/search/?q=${Uri.encode(searchQuery)}&type=artist"
        openUrl(url, forceExternal = true)
    }

    override fun downloadOnlineImage() {}

    override fun searchOnlineImage() {
        webSearch(artistName)
    }

    override fun restoreImage() {}

    override fun deleteImage() {
        viewModel.resetArtistImage().observe(this) { isSuccess ->
            if (isSuccess) {
                loadCurrentArtistImage()
            }
        }
    }

    private fun loadCurrentArtistImage() {
        viewModel.requestArtist().observe(this) { artist ->
            SingletonImageLoader.get(this)
                .enqueue(
                    ImageRequest.Builder(this)
                        .data(artist)
                        .allowHardware(false)
                        .memoryCachePolicy(CachePolicy.DISABLED)
                        .listener(
                            onError = { _, _ ->
                                setImageBitmap(null)
                            },
                            onSuccess = { _, result ->
                                setImageBitmap(result.image.toBitmap())
                            }
                        )
                        .build()
                )
        }
    }

    override fun loadImageFromFile(selectedFileUri: Uri) {
        viewModel.setArtistImage(selectedFileUri).observe(this) {
            loadCurrentArtistImage()
        }
    }

    override val propertyMap: Map<String, String?>
        get() = buildMap {
            val isSingleSong = viewModel.uris.size == 1
            if (albumArtist.isEmpty() && !artistName.equals(albumArtistName, true) && isSingleSong) {
                put(MetadataReader.ARTIST, albumArtist)
            }
            put(MetadataReader.ALBUM_ARTIST, albumArtist)
            put(MetadataReader.GENRE, genre)
            put(MetadataReader.DISC_TOTAL, discTotal)
        }
}
