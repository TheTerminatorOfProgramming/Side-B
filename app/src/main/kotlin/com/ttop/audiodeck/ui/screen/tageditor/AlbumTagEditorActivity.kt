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
import com.ttop.audiodeck.data.remote.discogs.model.DiscogsSearchResult
import com.ttop.audiodeck.extensions.media.appendGenreTag
import com.ttop.audiodeck.extensions.openUrl
import com.ttop.audiodeck.ui.component.preferences.dialog.DiscogsTokenDialogFragment
import com.ttop.audiodeck.util.Preferences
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

    private var showDiscogsSearch by mutableStateOf(false)
    private var discogsSearchResults by mutableStateOf<List<DiscogsSearchResult>?>(null)
    private var hasLoadedInitialTags = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            hasLoadedInitialTags = savedInstanceState.getBoolean(STATE_HAS_LOADED_TAGS, false)
            if (hasLoadedInitialTags) {
                album = savedInstanceState.getString(STATE_ALBUM).orEmpty()
                albumArtist = savedInstanceState.getString(STATE_ALBUM_ARTIST).orEmpty()
                conductor = savedInstanceState.getString(STATE_CONDUCTOR).orEmpty()
                publisher = savedInstanceState.getString(STATE_PUBLISHER).orEmpty()
                genre = savedInstanceState.getString(STATE_GENRE).orEmpty()
                year = savedInstanceState.getString(STATE_YEAR).orEmpty()
                trackTotal = savedInstanceState.getString(STATE_TRACK_TOTAL).orEmpty()
                discNumber = savedInstanceState.getString(STATE_DISC_NUMBER).orEmpty()
                discTotal = savedInstanceState.getString(STATE_DISC_TOTAL).orEmpty()
            }
            showDiscogsSearch = savedInstanceState.getBoolean(STATE_SHOW_DISCOGS_SEARCH, false)
        }
        viewModel.artworkResult.observe(this) { artwork ->
            setImageBitmap(artwork?.toBitmap()?.getResized(1080))
        }
        viewModel.tagResult.observe(this) { tagResult ->
            if (!hasLoadedInitialTags) {
                hasLoadedInitialTags = true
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
        }
        if (savedInstanceState == null || !hasLoadedInitialTags) {
            viewModel.loadContent()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_HAS_LOADED_TAGS, hasLoadedInitialTags)
        outState.putString(STATE_ALBUM, album)
        outState.putString(STATE_ALBUM_ARTIST, albumArtist)
        outState.putString(STATE_CONDUCTOR, conductor)
        outState.putString(STATE_PUBLISHER, publisher)
        outState.putString(STATE_GENRE, genre)
        outState.putString(STATE_YEAR, year)
        outState.putString(STATE_TRACK_TOTAL, trackTotal)
        outState.putString(STATE_DISC_NUMBER, discNumber)
        outState.putString(STATE_DISC_TOTAL, discTotal)
        outState.putBoolean(STATE_SHOW_DISCOGS_SEARCH, showDiscogsSearch)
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
        this.genre = appendGenreTag(this.genre, genre)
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

    override val hasDiscogsAction: Boolean = true

    override fun onDiscogsAction() {
        val query = listOfNotNull(
            albumArtist.takeIf { it.isNotBlank() },
            album.takeIf { it.isNotBlank() }
        ).joinToString(" ")
        val searchQuery = query.ifBlank { album.ifBlank { "album" } }
        val url = "https://www.discogs.com/search/?q=${Uri.encode(searchQuery)}&type=release"
        openUrl(url, forceExternal = true)
    }

    override fun onDiscogsApiAction() {
        if (Preferences.discogsApiKey.isBlank()) {
            DiscogsTokenDialogFragment().show(supportFragmentManager, DiscogsTokenDialogFragment.TAG)
        } else {
            showDiscogsSearch = true
        }
    }

    @Composable
    override fun ExtraDialogs(surfaceColor: Color, primaryColor: Color) {
        if (showDiscogsSearch) {
            val initialQuery = listOfNotNull(
                albumArtist.takeIf { it.isNotBlank() },
                album.takeIf { it.isNotBlank() }
            ).joinToString(" ")
            DiscogsApiSearchDialog(
                initialQuery = initialQuery.ifBlank { album },
                surfaceColor = surfaceColor,
                primaryColor = primaryColor,
                onSearch = { searchQuery ->
                    showDiscogsSearch = false
                    searchDiscogsApi(searchQuery)
                },
                onDismiss = { showDiscogsSearch = false }
            )
        }

        val results = discogsSearchResults
        if (results != null) {
            DiscogsReleaseSelectionDialog(
                results = results,
                surfaceColor = surfaceColor,
                primaryColor = primaryColor,
                onSelect = { release ->
                    discogsSearchResults = null
                    fetchDiscogsReleaseDetails(release)
                },
                onDismiss = { discogsSearchResults = null }
            )
        }
    }

    private fun searchDiscogsApi(query: String) {
        discogsSearchResults = null
        viewModel.searchDiscogsReleases(query).observe(this) { results ->
            discogsSearchResults = results ?: emptyList()
        }
    }

    private fun fetchDiscogsReleaseDetails(release: DiscogsSearchResult) {
        viewModel.getDiscogsReleaseDetails(release.id).observe(this) { details ->
            if (details != null) {
                if (details.title.isNotBlank()) album = details.title
                val artists = details.artists.map { it.name }.filter { it.isNotBlank() }
                if (artists.isNotEmpty()) albumArtist = artists.joinToString("; ")
                if (details.year > 0) year = details.year.toString()
                val genresList = (details.genres + details.styles).distinct().filter { it.isNotBlank() }
                if (genresList.isNotEmpty()) genre = genresList.take(5).joinToString("; ")
                val labelName = details.labels.firstOrNull()?.name.orEmpty()
                if (labelName.isNotBlank()) publisher = labelName
                if (details.tracklist.isNotEmpty()) trackTotal = details.tracklist.size.toString()

                val coverUrl = details.images.firstOrNull()?.uri?.ifBlank { null } ?: release.coverImage.ifBlank { null }
                if (!coverUrl.isNullOrEmpty()) {
                    loadImageFromUrl(coverUrl)
                }
            } else {
                if (release.title.isNotBlank()) album = release.title
                if (release.year.isNotBlank()) year = release.year
                if (release.genre.isNotEmpty()) genre = release.genre.joinToString("; ")
                if (release.label.isNotEmpty()) publisher = release.label.firstOrNull().orEmpty()
                if (release.coverImage.isNotBlank()) loadImageFromUrl(release.coverImage)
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

    companion object {
        private const val STATE_HAS_LOADED_TAGS = "state_has_loaded_tags"
        private const val STATE_ALBUM = "state_album"
        private const val STATE_ALBUM_ARTIST = "state_album_artist"
        private const val STATE_CONDUCTOR = "state_conductor"
        private const val STATE_PUBLISHER = "state_publisher"
        private const val STATE_GENRE = "state_genre"
        private const val STATE_YEAR = "state_year"
        private const val STATE_TRACK_TOTAL = "state_track_total"
        private const val STATE_DISC_NUMBER = "state_disc_number"
        private const val STATE_DISC_TOTAL = "state_disc_total"
        private const val STATE_SHOW_DISCOGS_SEARCH = "state_show_discogs_search"
    }
}
