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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.local.MetadataReader
import com.ttop.audiodeck.data.local.toBitmap
import com.ttop.audiodeck.data.remote.discogs.model.DiscogsSearchResult
import com.ttop.audiodeck.data.remote.musicbrainz.model.MusicBrainzRecording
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

    private var showDiscogsSearch by mutableStateOf(false)
    private var discogsSearchResults by mutableStateOf<List<DiscogsSearchResult>?>(null)
    private var hasLoadedInitialTags = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            hasLoadedInitialTags = savedInstanceState.getBoolean(STATE_HAS_LOADED_TAGS, false)
            if (hasLoadedInitialTags) {
                songTitle = savedInstanceState.getString(STATE_TITLE).orEmpty()
                album = savedInstanceState.getString(STATE_ALBUM).orEmpty()
                artist = savedInstanceState.getString(STATE_ARTIST).orEmpty()
                albumArtist = savedInstanceState.getString(STATE_ALBUM_ARTIST).orEmpty()
                composer = savedInstanceState.getString(STATE_COMPOSER).orEmpty()
                conductor = savedInstanceState.getString(STATE_CONDUCTOR).orEmpty()
                publisher = savedInstanceState.getString(STATE_PUBLISHER).orEmpty()
                genre = savedInstanceState.getString(STATE_GENRE).orEmpty()
                year = savedInstanceState.getString(STATE_YEAR).orEmpty()
                trackNumber = savedInstanceState.getString(STATE_TRACK_NUMBER).orEmpty()
                trackTotal = savedInstanceState.getString(STATE_TRACK_TOTAL).orEmpty()
                discNumber = savedInstanceState.getString(STATE_DISC_NUMBER).orEmpty()
                discTotal = savedInstanceState.getString(STATE_DISC_TOTAL).orEmpty()
                lyrics = savedInstanceState.getString(STATE_LYRICS).orEmpty()
                lyricist = savedInstanceState.getString(STATE_LYRICIST).orEmpty()
                arranger = savedInstanceState.getString(STATE_ARRANGER).orEmpty()
                comment = savedInstanceState.getString(STATE_COMMENT).orEmpty()
            }
            showMusicBrainzSearch = savedInstanceState.getBoolean(STATE_SHOW_MB_SEARCH, false)
            showDiscogsSearch = savedInstanceState.getBoolean(STATE_SHOW_DISCOGS_SEARCH, false)
        }
        viewModel.artworkResult.observe(this) { picture ->
            setImageBitmap(picture?.toBitmap()?.getResized(1080))
        }
        viewModel.tagResult.observe(this) { tagResult ->
            if (!hasLoadedInitialTags) {
                hasLoadedInitialTags = true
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
        }
        if (savedInstanceState == null || !hasLoadedInitialTags) {
            viewModel.loadContent()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_HAS_LOADED_TAGS, hasLoadedInitialTags)
        outState.putString(STATE_TITLE, songTitle)
        outState.putString(STATE_ALBUM, album)
        outState.putString(STATE_ARTIST, artist)
        outState.putString(STATE_ALBUM_ARTIST, albumArtist)
        outState.putString(STATE_COMPOSER, composer)
        outState.putString(STATE_CONDUCTOR, conductor)
        outState.putString(STATE_PUBLISHER, publisher)
        outState.putString(STATE_GENRE, genre)
        outState.putString(STATE_YEAR, year)
        outState.putString(STATE_TRACK_NUMBER, trackNumber)
        outState.putString(STATE_TRACK_TOTAL, trackTotal)
        outState.putString(STATE_DISC_NUMBER, discNumber)
        outState.putString(STATE_DISC_TOTAL, discTotal)
        outState.putString(STATE_LYRICS, lyrics)
        outState.putString(STATE_LYRICIST, lyricist)
        outState.putString(STATE_ARRANGER, arranger)
        outState.putString(STATE_COMMENT, comment)
        outState.putBoolean(STATE_SHOW_MB_SEARCH, showMusicBrainzSearch)
        outState.putBoolean(STATE_SHOW_DISCOGS_SEARCH, showDiscogsSearch)
    }

    override val hasMusicBrainzAction: Boolean = true

    override fun onMusicBrainzAction() {
        showMusicBrainzSearch = true
    }

    override val hasDiscogsAction: Boolean = true

    override fun onDiscogsAction() {
        val query = listOfNotNull(
            songTitle.takeIf { it.isNotBlank() },
            artist.takeIf { it.isNotBlank() }
        ).joinToString(" ")
        val searchQuery = query.ifBlank { "song" }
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

        if (showDiscogsSearch) {
            val initialQuery = listOfNotNull(
                songTitle.takeIf { it.isNotBlank() },
                artist.takeIf { it.isNotBlank() }
            ).joinToString(" ")
            DiscogsApiSearchDialog(
                initialQuery = initialQuery.ifBlank { songTitle },
                surfaceColor = surfaceColor,
                primaryColor = primaryColor,
                onSearch = { searchQuery ->
                    showDiscogsSearch = false
                    searchDiscogsApi(searchQuery)
                },
                onDismiss = { showDiscogsSearch = false }
            )
        }

        val discogsResults = discogsSearchResults
        if (discogsResults != null) {
            DiscogsReleaseSelectionDialog(
                results = discogsResults,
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
                val artists = details.artists.map { it.name }.filter { it.isNotBlank() }
                if (artists.isNotEmpty()) artist = artists.joinToString("; ")
                if (details.title.isNotBlank()) album = details.title
                if (details.year > 0) year = details.year.toString()
                val genresList = (details.genres + details.styles).distinct().filter { it.isNotBlank() }
                if (genresList.isNotEmpty()) genre = genresList.take(5).joinToString("; ")

                val coverUrl = details.images.firstOrNull()?.uri?.ifBlank { null } ?: release.coverImage.ifBlank { null }
                if (!coverUrl.isNullOrEmpty()) {
                    loadImageFromUrl(coverUrl)
                }
            } else {
                if (release.title.isNotBlank()) album = release.title
                if (release.year.isNotBlank()) year = release.year
                if (release.genre.isNotEmpty()) genre = release.genre.joinToString("; ")
                if (release.coverImage.isNotBlank()) loadImageFromUrl(release.coverImage)
            }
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
        this.genre = appendGenreTag(this.genre, genre)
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

    companion object {
        private const val STATE_HAS_LOADED_TAGS = "state_has_loaded_tags"
        private const val STATE_TITLE = "state_title"
        private const val STATE_ALBUM = "state_album"
        private const val STATE_ARTIST = "state_artist"
        private const val STATE_ALBUM_ARTIST = "state_album_artist"
        private const val STATE_COMPOSER = "state_composer"
        private const val STATE_CONDUCTOR = "state_conductor"
        private const val STATE_PUBLISHER = "state_publisher"
        private const val STATE_GENRE = "state_genre"
        private const val STATE_YEAR = "state_year"
        private const val STATE_TRACK_NUMBER = "state_track_number"
        private const val STATE_TRACK_TOTAL = "state_track_total"
        private const val STATE_DISC_NUMBER = "state_disc_number"
        private const val STATE_DISC_TOTAL = "state_disc_total"
        private const val STATE_LYRICS = "state_lyrics"
        private const val STATE_LYRICIST = "state_lyricist"
        private const val STATE_ARRANGER = "state_arranger"
        private const val STATE_COMMENT = "state_comment"
        private const val STATE_SHOW_MB_SEARCH = "state_show_mb_search"
        private const val STATE_SHOW_DISCOGS_SEARCH = "state_show_discogs_search"
    }
}
