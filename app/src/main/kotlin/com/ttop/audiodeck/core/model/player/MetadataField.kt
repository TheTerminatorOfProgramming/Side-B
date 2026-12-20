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

package com.ttop.audiodeck.core.model.player

import android.os.Parcelable
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.toUpperCase
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.MetadataField.Content.Bitrate
import com.ttop.audiodeck.core.model.player.MetadataField.Content.Format
import com.ttop.audiodeck.core.model.player.MetadataField.Content.SampleRate
import com.ttop.audiodeck.core.model.player.MetadataField.Content.Extension
import com.ttop.audiodeck.data.local.MetadataReader
import com.ttop.audiodeck.data.local.library.AudioFormatSupport
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.files.toAudioFile
import com.ttop.audiodeck.extensions.utilities.DEFAULT_INFO_DELIMITER
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.io.File

@Parcelize
@Serializable
class MetadataField(
    @SerialName("info")
    val content: Content,
    var isEnabled: Boolean
) : Parcelable {

    @Serializable
    enum class Content(val displayNameRes: Int, val key: String?) {
        Extension(R.string.label_file_extension, null),
        Bitrate(R.string.label_bit_rate, null),
        Album(R.string.album, MetadataReader.ALBUM),
        AlbumArtist(R.string.album_artist, MetadataReader.ALBUM_ARTIST),
        Arranger(R.string.arranger, MetadataReader.ARRANGER),
        Composer(R.string.composer, MetadataReader.COMPOSER),
        Conductor(R.string.conductor, MetadataReader.PRODUCER),
        Format(R.string.label_file_format, null),
        Genre(R.string.genre, MetadataReader.GENRE),
        Lyricist(R.string.lyricist, MetadataReader.LYRICIST),
        Publisher(R.string.publisher, MetadataReader.COPYRIGHT),
        SampleRate(R.string.label_sampling_rate, null),
        Year(R.string.year, MetadataReader.YEAR);
    }

    companion object {
        fun getMetadataValue(song: Song, fields: List<MetadataField>): String? {
            if (song == Song.emptySong || fields.isEmpty())
                return null

            val metadataReader = MetadataReader(song.uri)
            if (metadataReader.hasMetadata || metadataReader.hasAudioProperties || song.data.isNotBlank()) {
                val result = fields.filter { it.isEnabled }
                    .mapNotNull {
                        when (it.content.key) {
                            null -> when (it.content) {
                                Bitrate -> metadataReader.bitrate()
                                SampleRate -> metadataReader.sampleRate()
                                Format -> File(song.data).takeIf { f -> f.canRead() }
                                    ?.toAudioFile()
                                    ?.audioHeader
                                    ?.format
                                    ?.takeIf { fmt -> fmt.isNotBlank() }
                                    ?: AudioFormatSupport.displayFormatName(song.data)
                                Extension -> AudioFormatSupport.extensionOf(song.data)
                                    .toUpperCase(Locale.current)
                                    .takeIf { ext -> ext.isNotEmpty() }
                                else -> null
                            }
                            MetadataReader.GENRE -> metadataReader.mergedGenres()
                            else -> metadataReader.first(it.content.key)
                        }
                    }
                    .joinToString(separator = DEFAULT_INFO_DELIMITER)
                return result.takeIf { it.isNotEmpty() }
            }
            return null
        }
    }
}