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

package com.ttop.audiodeck.util.m3u

import android.content.Context
import android.os.Environment
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.local.library.CustomLibraryScanner
import com.ttop.audiodeck.data.local.room.PlaylistWithSongs
import com.ttop.audiodeck.data.local.room.SongEntity
import com.ttop.audiodeck.data.mapper.toSongs
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.files.belongsTo
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.extensions.utilities.sanitize
import com.ttop.audiodeck.util.FileUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import java.io.BufferedWriter
import java.io.File
import java.io.IOException

object M3UWriter : KoinComponent {

    suspend fun export(context: Context, playlist: PlaylistWithSongs) {
        val destination = withContext(Dispatchers.IO) {
            runCatching { writeWithLocation(context, playlist) }.getOrNull()
        }
        val message = if (destination != null) {
            context.getString(R.string.saved_playlist_to_x, playlist.playlistEntity.playlistName, destination)
        } else {
            context.getString(R.string.failed_to_save_playlist)
        }
        context.showToast(message)
    }

    suspend fun export(context: Context, playlists: List<PlaylistWithSongs>) {
        var exported = 0
        var failed = 0
        var lastDestination: String? = null

        withContext(Dispatchers.IO) {
            for (playlist in playlists) {
                val destination = runCatching { writeWithLocation(context, playlist) }.getOrNull()
                if (destination != null) {
                    exported++
                    lastDestination = destination
                } else {
                    failed++
                }
            }
        }

        val message = when {
            failed == 0 && lastDestination != null ->
                context.getString(R.string.saved_x_playlists_to_y, exported, lastDestination)
            failed == 0 ->
                context.getString(R.string.saved_x_playlists, exported)
            else ->
                context.getString(R.string.saved_x_playlists_failed_to_save_x, exported, failed)
        }
        context.showToast(message)
    }

    @Throws(IOException::class)
    suspend fun write(context: Context?, playlist: PlaylistWithSongs): Boolean {
        return writeWithLocation(context, playlist) != null
    }

    @Throws(IOException::class)
    suspend fun writeWithLocation(context: Context?, playlist: PlaylistWithSongs): String? {
        if (context == null || playlist.songs.isEmpty()) return null

        val sanitizedName = playlist.playlistEntity.playlistName.sanitize()
            .ifBlank { "playlist-${System.currentTimeMillis()}" }
        val exportedFileName = "$sanitizedName.${M3UConstants.EXTENSION}"

        // 1. Prefer writing into a "Playlists" subfolder inside the first writable SAF music folder
        val scanner = runCatching { get<CustomLibraryScanner>() }.getOrNull()
        val safFolders = scanner?.getFolders()
            .orEmpty()
            .filterNot { CustomLibraryScanner.isDirectFileFolderUri(it.treeUri) }
        for (folder in safFolders) {
            val wroteViaSaf = runCatching {
                val rootDoc = DocumentFile.fromTreeUri(context, folder.treeUri.toUri()) ?: return@runCatching false
                if (!rootDoc.canWrite()) return@runCatching false
                val playlistsDir = rootDoc.findFile(FileUtil.PLAYLISTS_DIRECTORY_NAME)
                    ?.takeIf { it.isDirectory }
                    ?: rootDoc.createDirectory(FileUtil.PLAYLISTS_DIRECTORY_NAME)
                    ?: return@runCatching false
                playlistsDir.findFile(exportedFileName)?.delete()
                val targetFile = playlistsDir.createFile("audio/x-mpegurl", exportedFileName)
                    ?: return@runCatching false
                val written = try {
                    context.contentResolver.openOutputStream(targetFile.uri, "wt")?.bufferedWriter()?.use { writer ->
                        writeImpl(writer, playlist.songs)
                    } ?: false
                } catch (e: Throwable) {
                    runCatching { targetFile.delete() }
                    throw e
                }
                if (!written) {
                    runCatching { targetFile.delete() }
                }
                written
            }.getOrDefault(false)
            if (wroteViaSaf) {
                return "${folder.displayPath.trimEnd('/')}/${FileUtil.PLAYLISTS_DIRECTORY_NAME}"
            }
        }

        // 2. Fallback to app-scoped external Music/Playlists directory (no storage permission needed)
        val fallbackDir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
            ?.let { File(it, FileUtil.PLAYLISTS_DIRECTORY_NAME) }
            ?.apply { if (!exists()) mkdirs() }
        if (fallbackDir != null && fallbackDir.isDirectory) {
            val written = writeToDirectory(fallbackDir, playlist)
            if (written.isFile) {
                return fallbackDir.absolutePath
            }
        }
        return null
    }

    @Throws(IOException::class)
    fun writeToDirectory(dir: File, playlist: PlaylistWithSongs): File {
        val fileName = playlist.playlistEntity.playlistName.sanitize()
            .ifBlank { "playlist-${System.currentTimeMillis()}" }
        val exportFile = File(dir, "$fileName.${M3UConstants.EXTENSION}")
        if (exportFile.belongsTo(dir) && (exportFile.exists() || exportFile.createNewFile())) {
            exportFile.bufferedWriter().use {
                if (!writeImpl(it, playlist.songs)) {
                    exportFile.delete()
                }
            }
        }
        return exportFile
    }

    @Throws(IOException::class)
    private fun writeImpl(bw: BufferedWriter, songs: List<SongEntity>): Boolean {
        val sortedSongs: List<Song> = songs.sortedBy {
            it.songPrimaryKey
        }.toSongs()
        if (sortedSongs.isNotEmpty()) {
            bw.write(M3UConstants.HEADER)
            for (song in sortedSongs) {
                val durationSeconds = formatM3UDurationSeconds(song.duration)
                bw.newLine()
                bw.write("${M3UConstants.ENTRY}$durationSeconds${M3UConstants.DURATION_SEPARATOR}${song.artistName} - ${song.title}")
                bw.newLine()
                bw.write(song.data)
            }
            return true
        }
        return false
    }

    internal fun formatM3UDurationSeconds(durationMillis: Long): Long =
        if (durationMillis > 0L) durationMillis / 1000L else -1L
}
