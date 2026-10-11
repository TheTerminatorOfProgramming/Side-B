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

package com.ttop.audiodeck.extensions.media

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.toUpperCase
import androidx.core.net.toUri
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.sort.SortMode
import com.ttop.audiodeck.extensions.plurals
import com.ttop.audiodeck.util.FileUtil
import java.io.File

fun createAlbumArtThumbFile(): File =
    File(
        FileUtil.thumbsDirectory(),
        "Thumb_%d".format(System.currentTimeMillis())
    )

fun ContentResolver.insertAlbumArt(albumId: Long, path: String) {
    val artworkUri = "content://media/external/audio/albumart".toUri()
    delete(ContentUris.withAppendedId(artworkUri, albumId), null, null)
    notifyChange(artworkUri, null)
}

fun ContentResolver.deleteAlbumArt(albumId: Long) {
    val localUri = "content://media/external/audio/albumart".toUri()
    delete(ContentUris.withAppendedId(localUri, albumId), null, null)
    notifyChange(localUri, null)
}

fun Long.durationStr(readableFormat: Boolean = false): String {
    val totalSeconds = this / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    return if (hours > 0) {
        if (readableFormat) {
            "%d h %d m %d s".format(hours, minutes, seconds)
        } else {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        }
    } else {
        if (readableFormat) {
            "%d m %d s".format(minutes, seconds)
        } else {
            "%d:%02d".format(minutes, seconds)
        }
    }
}

/**
 * iTunes uses for example 1002 for track 2 CD1 or 3011 for track 11 CD3.
 * this method converts those values to normal track numbers
 */
fun Int.asReadableTrackNumber(): Int = this % 1000

fun Int.asNumberOfSongs(context: Context): String = context.plurals(R.plurals.x_tracks, this)

fun Int.asNumberOfTimes(context: Context): String {
    return if (this <= 0) {
        context.getString(R.string.label_never)
    } else context.plurals(R.plurals.x_times, this)
}

fun Long.asAlbumCoverUri(): Uri =
    ContentUris.withAppendedId("content://media/external/audio/albumart".toUri(), this)

fun Long.asReadableDuration(readableFormat: Boolean = false): String {
    val totalSeconds = this / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    return if (hours > 0) {
        if (readableFormat) {
            "%d h %d m %d s".format(hours, minutes, seconds)
        } else {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        }
    } else {
        if (readableFormat) {
            "%d m %d s".format(minutes, seconds)
        } else {
            "%d:%02d".format(minutes, seconds)
        }
    }
}

fun String?.asSectionName(sortMode: SortMode? = null): String {
    if (this.isNullOrEmpty())
        return ""

    val title = normalizeForSorting(sortMode?.ignoreArticles == true)
    val isAlphabetical = title.firstOrNull()?.isLetter() == true
    return if (title.isEmpty()) ""
    else if (isAlphabetical) {
        title[0].toString().toUpperCase(Locale.current)
    } else {
        "#"
    }
}

fun String.normalizeForSorting(
    ignoreArticles: Boolean,
    language: String = "en"
): String {
    return if (ignoreArticles) {
        val regex = ARTICLES_REGEX_BY_LANGUAGE[language] ?: return this
        return trim().replace(regex, "")
    } else {
        this
    }
}

private val ARTICLES_BY_LANGUAGE = mapOf(
    "en" to listOf("the", "a", "an"),
)

private val ARTICLES_REGEX_BY_LANGUAGE = ARTICLES_BY_LANGUAGE.mapValues { (_, articles) ->
    Regex("^(${articles.joinToString("|")})\\s+", RegexOption.IGNORE_CASE)
}