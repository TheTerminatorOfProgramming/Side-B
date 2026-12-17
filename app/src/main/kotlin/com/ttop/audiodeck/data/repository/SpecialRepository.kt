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

package com.ttop.audiodeck.data.repository

import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.filesystem.FileSystemItem
import com.ttop.audiodeck.core.model.filesystem.FileSystemQuery
import com.ttop.audiodeck.core.model.filesystem.StorageDevice
import com.ttop.audiodeck.core.sort.SongSortMode
import com.ttop.audiodeck.core.sort.YearSortMode
import com.ttop.audiodeck.core.sort.sortingCollator
import com.ttop.audiodeck.data.local.library.CustomLibraryScanner
import com.ttop.audiodeck.data.model.Folder
import com.ttop.audiodeck.data.model.ReleaseYear
import com.ttop.audiodeck.data.model.Song

interface SpecialRepository {
    suspend fun releaseYears(): List<ReleaseYear>
    suspend fun releaseYear(year: Int): ReleaseYear
    suspend fun songsByYear(year: Int, query: String?): List<Song>
    suspend fun musicFolders(): FileSystemQuery
    suspend fun folderByPath(path: String): Folder
    suspend fun songsByFolder(path: String, includeSubfolders: Boolean): List<Song>
    suspend fun songsByFolder(path: String, query: String): List<Song>
    suspend fun musicFilesInPath(path: String, recursiveSubfolders: Boolean = true): FileSystemQuery
}

class RealSpecialRepository(
    private val songRepository: RealSongRepository,
    private val libraryScanner: CustomLibraryScanner
) : SpecialRepository {

    override suspend fun releaseYears(): List<ReleaseYear> {
        val songs = songRepository.songsWithYear()
        val grouped = songs.groupBy { it.year }
        val years = grouped.map { ReleaseYear(it.key, it.value) }
        return with(YearSortMode.AllYears) { years.sorted() }
    }

    override suspend fun releaseYear(year: Int): ReleaseYear {
        val songs = songRepository.songsByYear(year)
        return ReleaseYear(year, with(SongSortMode.YearSongs) { songs.sorted() })
    }

    override suspend fun songsByYear(year: Int, query: String?): List<Song> {
        val songs = songRepository.songsByYear(year)
        if (query.isNullOrEmpty()) return songs
        return songs.filter { song ->
            song.title.contains(query, ignoreCase = true) ||
                song.artistName.contains(query, ignoreCase = true) ||
                song.albumName.contains(query, ignoreCase = true)
        }
    }

    override suspend fun musicFolders(): FileSystemQuery {
        val allSongs = songRepository.songs()
        val songsByFolder = allSongs.groupBy { song ->
            song.folderPath()
        }.filter {
            it.key.isNotEmpty()
        }
        val folders = songsByFolder.map { (folderPath, songs) -> Folder(folderPath, songs) }
        return FileSystemQuery(folders)
    }

    override suspend fun folderByPath(path: String): Folder {
        val songs = songRepository.songsByFolderPath(path)
        return Folder(path, with(SongSortMode.FolderSongs) { songs.sorted() })
    }

    override suspend fun songsByFolder(path: String, includeSubfolders: Boolean): List<Song> {
        val songs = if (includeSubfolders) {
            val dirPath = path.takeIf { it.endsWith("/") } ?: "$path/"
            songRepository.songsInFolderPrefix(dirPath)
        } else {
            songRepository.songsByFolderPath(path)
        }
        return with(SongSortMode.FolderSongs) { songs.sorted() }
    }

    override suspend fun songsByFolder(path: String, query: String): List<Song> {
        return songRepository.songsByFolderPath(path).filter { song ->
            song.title.contains(query, ignoreCase = true) ||
                song.artistName.contains(query, ignoreCase = true) ||
                song.albumName.contains(query, ignoreCase = true)
        }
    }

    override suspend fun musicFilesInPath(path: String, recursiveSubfolders: Boolean): FileSystemQuery {
        val configuredFolders = libraryScanner.getFolders()
        val configuredRoots = configuredFolders.map { folder ->
            val icon = if (folder.displayPath.startsWith("/storage/emulated/0")) {
                R.drawable.ic_phone_android_24dp
            } else {
                R.drawable.ic_sd_card_24dp
            }
            StorageDevice(folder.displayPath, folder.displayName, icon)
        }

        val normalizedPath = path.trimEnd('/')
        val matchingRoot = configuredRoots
            .filter { root ->
                val rootPath = root.filePath.trimEnd('/')
                normalizedPath.equals(rootPath, ignoreCase = true) ||
                    normalizedPath.startsWith("$rootPath/", ignoreCase = true)
            }
            .maxByOrNull { it.filePath.trimEnd('/').length }

        if (normalizedPath.isEmpty() || matchingRoot == null) {
            return FileSystemQuery(null, normalizedPath, null, configuredRoots, isStorageRoot = true)
        }

        val isAtConfiguredRoot = normalizedPath.equals(matchingRoot.filePath.trimEnd('/'), ignoreCase = true)
        val name = if (isAtConfiguredRoot) {
            matchingRoot.fileName
        } else {
            normalizedPath.substringAfterLast("/")
        }

        val allSongs = songRepository.songsInFolderPrefix("$normalizedPath/")
        val parentPath = if (isAtConfiguredRoot) {
            if (configuredRoots.size > 1) "" else null
        } else {
            normalizedPath.substringBeforeLast("/")
        }

        if (allSongs.isEmpty()) {
            return FileSystemQuery(name, normalizedPath, parentPath, emptyList())
        }

        val itemComparator = compareBy<FileSystemItem> { it is Song }
            .thenBy(sortingCollator()) { it.fileName }

        val songsInThisFolder = mutableListOf<Song>()
        val subFolderPathsByKey = LinkedHashMap<String, String>()
        val songsBySubFolderKey = LinkedHashMap<String, MutableList<Song>>()

        for (song in allSongs) {
            val folderPath = song.folderPath()
            if (folderPath.equals(normalizedPath, ignoreCase = true)) {
                songsInThisFolder.add(song)
            } else if (folderPath.startsWith("$normalizedPath/", ignoreCase = true)) {
                val relative = folderPath.substring(normalizedPath.length + 1)
                val firstSegment = relative.substringBefore("/")
                if (firstSegment.isNotEmpty()) {
                    val key = "$normalizedPath/${firstSegment.lowercase()}"
                    subFolderPathsByKey.putIfAbsent(key, "$normalizedPath/$firstSegment")
                    songsBySubFolderKey.getOrPut(key) { mutableListOf() }.add(song)
                }
            }
        }

        val subfolders = subFolderPathsByKey.entries.map { (key, subPath) ->
            val innerMusicFiles = if (recursiveSubfolders) {
                val subSongs = songsBySubFolderKey[key].orEmpty()
                val directSubSongs = mutableListOf<Song>()
                val grandChildFolders = LinkedHashMap<String, String>()
                for (song in subSongs) {
                    val songFolder = song.folderPath()
                    if (songFolder.equals(subPath, ignoreCase = true)) {
                        directSubSongs.add(song)
                    } else if (songFolder.startsWith("$subPath/", ignoreCase = true)) {
                        val rel = songFolder.substring(subPath.length + 1)
                        val seg = rel.substringBefore("/")
                        if (seg.isNotEmpty()) {
                            grandChildFolders.putIfAbsent("$subPath/${seg.lowercase()}", "$subPath/$seg")
                        }
                    }
                }
                buildList<FileSystemItem> {
                    grandChildFolders.values.forEach { add(Folder(it, emptyList())) }
                    addAll(directSubSongs)
                }.sortedWith(itemComparator)
            } else {
                emptyList()
            }

            Folder(subPath, innerMusicFiles)
        }

        val children = buildList {
            addAll(subfolders)
            addAll(songsInThisFolder)
        }.sortedWith(itemComparator)

        return FileSystemQuery(name, normalizedPath, parentPath, children)
    }

    private fun Song.folderPath() = data.substringBeforeLast("/", missingDelimiterValue = "")
}
