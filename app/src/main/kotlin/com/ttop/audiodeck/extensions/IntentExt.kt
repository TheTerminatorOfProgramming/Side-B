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

package com.ttop.audiodeck.extensions

import android.content.Context
import android.content.Intent
import androidx.core.app.ShareCompat
import androidx.core.net.toUri
import com.ttop.audiodeck.data.model.Song

const val MIME_TYPE_AUDIO = "audio/*"
const val MIME_TYPE_PLAIN_TEXT = "text/plain"
const val MIME_TYPE_APPLICATION = "application/*"

const val EXTRA_SONG = "extra_song"
const val EXTRA_SONGS = "extra_songs"
const val EXTRA_PLAYLISTS = "extra_playlists"

fun String.openWeb(): Intent =
    Intent(Intent.ACTION_VIEW, this.toUri())
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

fun Context.getShareSongIntent(song: Song): Intent {
    return try {
        ShareCompat.IntentBuilder(this)
            .setType(MIME_TYPE_AUDIO)
            .setStream(song.uri)
            .intent
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    } catch (e: IllegalArgumentException) {
        e.printStackTrace()
        showToast("Could not share this file.")
        Intent()
    }
}

fun Context.getShareSongsIntent(songs: List<Song>): Intent {
    val validSongs = songs.filterNot { it == Song.emptySong }
    if (validSongs.size == 1) {
        return getShareSongIntent(validSongs.first())
    } else if (validSongs.isNotEmpty()) {
        val builder = ShareCompat.IntentBuilder(this)
            .setType(MIME_TYPE_AUDIO)
        for (song in validSongs) {
            builder.addStream(song.uri)
        }
        return builder.intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return Intent()
}

fun Intent.toChooser(chooserTitle: CharSequence? = null): Intent =
    Intent.createChooser(this, chooserTitle).also { chooser ->
        val uriGrantFlags = flags and (
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        )
        if (uriGrantFlags != 0) {
            chooser.addFlags(uriGrantFlags)
        }
    }