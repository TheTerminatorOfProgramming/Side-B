/*
 * Copyright (c) 2026 Christians Martínez Alvarado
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

package com.ttop.audiodeck.data.local

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.ttop.audiodeck.core.model.player.LocalMusicVideoLocation
import com.ttop.audiodeck.data.local.library.LibraryIdGenerator
import java.io.File
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.text.Normalizer
import java.util.Locale

data class LocalMusicVideoMatch(
    val uri: String,
    val displayName: String,
    val durationMs: Long? = null
)

/**
 * Resolves local music video files named the same as a song (matching the audio file's base name
 * or song title), either in the song's own folder or in a user-selected separate folder.
 *
 * Supports SAF tree URIs, persisted SAF folder permissions, direct filesystem access, and
 * MediaStore video queries.
 */
class LocalMusicVideoResolver(
    private val context: Context
) {

    fun findLocalMusicVideos(
        songFilePath: String,
        songContentUri: String?,
        songTitle: String,
        location: LocalMusicVideoLocation = LocalMusicVideoLocation.SameAsSong,
        customFolderUri: String? = null
    ): List<LocalMusicVideoMatch> {
        val normalizedSongPath = normalizeStoragePath(songFilePath)
        val audioFileName = normalizedSongPath.substringAfterLast('/').ifBlank {
            songContentUri
                ?.let { runCatching { it.toUri().lastPathSegment }.getOrNull() }
                ?.substringAfterLast('/')
                .orEmpty()
        }
        val parentFolderPath = normalizedSongPath
            .takeIf { it.isNotBlank() && it.contains('/') }
            ?.substringBeforeLast('/')
            ?.trimEnd('/')
            .orEmpty()

        if (location == LocalMusicVideoLocation.CustomFolder) {
            val preferredParentFolderName = parentFolderPath
                .substringAfterLast('/')
                .takeIf { it.isNotBlank() }
            return findLocalMusicVideosInCustomFolder(
                customFolderUri = customFolderUri.orEmpty(),
                audioFileName = audioFileName,
                songTitle = songTitle,
                preferredParentFolderName = preferredParentFolderName
            )
        }

        // 1. Direct SAF sibling lookup when the song itself lives in a SAF tree URI.
        if (!songContentUri.isNullOrBlank()) {
            val safMatches = queryFromSongSafUri(
                songContentUri = songContentUri,
                audioFileName = audioFileName,
                songTitle = songTitle
            )
            if (safMatches.isNotEmpty()) {
                Log.d(TAG, "Matched local video via song SAF URI: ${safMatches.first().displayName}")
                return safMatches
            }
        }

        // 2. Persisted SAF tree covering the song's folder (e.g., MediaStore song inside a SAF folder).
        if (parentFolderPath.isNotEmpty()) {
            val persistedSafMatches = queryFromPersistedSafTrees(
                parentFolderPath = parentFolderPath,
                audioFileName = audioFileName,
                songTitle = songTitle
            )
            if (persistedSafMatches.isNotEmpty()) {
                Log.d(TAG, "Matched local video via persisted SAF tree: ${persistedSafMatches.first().displayName}")
                return persistedSafMatches
            }
        }

        // 3. MediaStore Video lookup in the song's exact folder (preferred on Android 10+ with READ_MEDIA_VIDEO).
        if (parentFolderPath.isNotEmpty()) {
            val mediaStoreMatches = queryFromMediaStore(
                parentFolderPath = parentFolderPath,
                audioFileName = audioFileName,
                songTitle = songTitle
            )
            if (mediaStoreMatches.isNotEmpty()) {
                Log.d(TAG, "Matched local video via MediaStore: ${mediaStoreMatches.first().displayName}")
                return mediaStoreMatches
            }
        }

        // 4. Direct filesystem lookup in the song's folder.
        if (parentFolderPath.isNotEmpty()) {
            val fileMatches = queryFromFilesystem(
                parentFolderPath = parentFolderPath,
                audioFileName = audioFileName,
                songTitle = songTitle
            )
            if (fileMatches.isNotEmpty()) {
                Log.d(TAG, "Matched local video via filesystem: ${fileMatches.first().displayName}")
                return fileMatches
            }
        }

        Log.d(
            TAG,
            "No local video found for '$audioFileName' (title='$songTitle', folder='$parentFolderPath', " +
                "hasVideoPerm=${hasVideoReadPermission(context)})"
        )
        return emptyList()
    }

    private fun findLocalMusicVideosInCustomFolder(
        customFolderUri: String,
        audioFileName: String,
        songTitle: String,
        preferredParentFolderName: String?
    ): List<LocalMusicVideoMatch> {
        if (customFolderUri.isBlank()) {
            Log.d(TAG, "Custom local video location selected, but no folder is configured.")
            return emptyList()
        }

        // 1. Direct SAF recursive scan on the user-selected tree URI.
        val safMatches = queryFromCustomSafTree(
            treeUriString = customFolderUri,
            audioFileName = audioFileName,
            songTitle = songTitle,
            preferredParentFolderName = preferredParentFolderName
        )
        if (safMatches.isNotEmpty()) {
            Log.d(TAG, "Matched local video in custom SAF folder: ${safMatches.first().displayName}")
            return safMatches
        }

        // 2. Fallback to MediaStore / filesystem using the resolved virtual folder path.
        val resolvedFolderPath = resolveVirtualPathFromFolderUri(customFolderUri)
        if (!resolvedFolderPath.isNullOrBlank()) {
            val mediaStoreMatches = queryFromMediaStore(
                parentFolderPath = resolvedFolderPath,
                audioFileName = audioFileName,
                songTitle = songTitle,
                includeSubfolders = true,
                preferredParentFolderName = preferredParentFolderName
            )
            if (mediaStoreMatches.isNotEmpty()) {
                Log.d(TAG, "Matched local video in custom folder via MediaStore: ${mediaStoreMatches.first().displayName}")
                return mediaStoreMatches
            }

            val fileMatches = queryFromFilesystemRecursive(
                rootFolderPath = resolvedFolderPath,
                audioFileName = audioFileName,
                songTitle = songTitle,
                preferredParentFolderName = preferredParentFolderName
            )
            if (fileMatches.isNotEmpty()) {
                Log.d(TAG, "Matched local video in custom folder via filesystem: ${fileMatches.first().displayName}")
                return fileMatches
            }
        }

        Log.d(
            TAG,
            "No local video found for '$audioFileName' (title='$songTitle') in custom folder '$customFolderUri'"
        )
        return emptyList()
    }

    private fun queryFromCustomSafTree(
        treeUriString: String,
        audioFileName: String,
        songTitle: String,
        preferredParentFolderName: String?
    ): List<LocalMusicVideoMatch> {
        val treeUri = runCatching { treeUriString.toUri() }.getOrNull() ?: return emptyList()
        if (!DocumentsContract.isTreeUri(treeUri)) return emptyList()
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return emptyList()
        val rootFolderName = rootDocId.substringAfterLast('/').substringAfterLast(':')

        val collectedVideos = mutableListOf<SiblingFile>()
        val visitedDirs = HashSet<String>()
        val queue = ArrayDeque<Triple<String, String?, Int>>()
        queue.add(Triple(rootDocId, rootFolderName.takeIf { it.isNotBlank() }, 0))
        visitedDirs.add(rootDocId)

        var dirsScanned = 0
        while (queue.isNotEmpty() && dirsScanned < MAX_CUSTOM_FOLDER_DIRS) {
            val current = queue.removeFirst()
            val dirDocId = current.first
            val dirName = current.second
            val depth = current.third
            dirsScanned++

            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, dirDocId)
            runCatching {
                context.contentResolver.query(
                    childrenUri,
                    SAF_PROJECTION,
                    null,
                    null,
                    null
                )?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    while (cursor.moveToNext()) {
                        val childDocId = if (idIdx >= 0) cursor.getString(idIdx) else null
                        val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                        val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                        if (childDocId.isNullOrEmpty() || name.isNullOrEmpty()) continue
                        if (name.startsWith(".")) continue
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (depth < MAX_CUSTOM_FOLDER_DEPTH && visitedDirs.add(childDocId)) {
                                queue.add(Triple(childDocId, name, depth + 1))
                            }
                        } else if (isVideoFile(name, mime)) {
                            val childUri = DocumentsContract.buildDocumentUriUsingTree(
                                treeUri,
                                childDocId
                            ).toString()
                            collectedVideos.add(
                                SiblingFile(
                                    displayName = name,
                                    uri = childUri,
                                    mimeType = mime,
                                    parentFolderName = dirName
                                )
                            )
                        }
                    }
                }
            }.onFailure { t ->
                Log.w(TAG, "Failed to query custom SAF folder $dirDocId: ${t.message}")
            }
        }

        return findMatchingVideoEntries(
            audioFileName = audioFileName,
            songTitle = songTitle,
            siblings = collectedVideos,
            preferredParentFolderName = preferredParentFolderName
        )
    }

    private fun queryFromFilesystemRecursive(
        rootFolderPath: String,
        audioFileName: String,
        songTitle: String,
        preferredParentFolderName: String?
    ): List<LocalMusicVideoMatch> {
        val rootDir = File(rootFolderPath)
        if (!rootDir.exists() || !rootDir.isDirectory) return emptyList()

        val collectedVideos = mutableListOf<SiblingFile>()
        val queue = ArrayDeque<Pair<File, Int>>()
        queue.add(rootDir to 0)
        var dirsScanned = 0

        while (queue.isNotEmpty() && dirsScanned < MAX_CUSTOM_FOLDER_DIRS) {
            val current = queue.removeFirst()
            val dir = current.first
            val depth = current.second
            dirsScanned++

            val children = runCatching { dir.listFiles() }.getOrNull() ?: continue
            for (child in children) {
                val name = child.name
                if (name.startsWith(".")) continue
                if (child.isDirectory) {
                    if (depth < MAX_CUSTOM_FOLDER_DEPTH) {
                        queue.add(child to (depth + 1))
                    }
                } else if (child.isFile && child.canRead() && isVideoFile(name)) {
                    collectedVideos.add(
                        SiblingFile(
                            displayName = name,
                            uri = Uri.fromFile(child).toString(),
                            mimeType = null,
                            parentFolderName = dir.name.takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        }

        return findMatchingVideoEntries(
            audioFileName = audioFileName,
            songTitle = songTitle,
            siblings = collectedVideos,
            preferredParentFolderName = preferredParentFolderName
        )
    }

    private fun queryFromSongSafUri(
        songContentUri: String,
        audioFileName: String,
        songTitle: String
    ): List<LocalMusicVideoMatch> {
        val uri = runCatching { songContentUri.toUri() }.getOrNull() ?: return emptyList()
        if (!DocumentsContract.isTreeUri(uri)) return emptyList()
        val authority = uri.authority ?: return emptyList()
        val treeDocId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
            ?: return emptyList()
        val docId = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()
            ?: return emptyList()
        val parentDocId = deriveParentDocumentId(treeDocId, docId) ?: return emptyList()
        val treeUri = DocumentsContract.buildTreeDocumentUri(authority, treeDocId)
        val effectiveAudioName = audioFileName.ifBlank { docId.substringAfterLast('/').substringAfterLast(':') }

        val siblings = querySafChildren(treeUri, parentDocId)
        return findMatchingVideoEntries(
            audioFileName = effectiveAudioName,
            songTitle = songTitle,
            siblings = siblings
        )
    }

    private fun queryFromPersistedSafTrees(
        parentFolderPath: String,
        audioFileName: String,
        songTitle: String
    ): List<LocalMusicVideoMatch> {
        val permissions = runCatching { context.contentResolver.persistedUriPermissions }
            .getOrDefault(emptyList())
        for (perm in permissions) {
            if (!perm.isReadPermission) continue
            val treeUri = perm.uri
            if (!DocumentsContract.isTreeUri(treeUri)) continue
            val treeDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
                ?: continue
            val treeVirtualPath = LibraryIdGenerator.resolveVirtualPathFromTreeDocId(
                authority = treeUri.authority,
                treeDocId = treeDocId
            )
            val targetDocId = deriveSubDocumentId(
                treeDocId = treeDocId,
                treeVirtualPath = treeVirtualPath,
                targetFolderPath = parentFolderPath
            ) ?: continue

            val siblings = querySafChildren(treeUri, targetDocId)
            val matches = findMatchingVideoEntries(
                audioFileName = audioFileName,
                songTitle = songTitle,
                siblings = siblings
            )
            if (matches.isNotEmpty()) return matches
        }
        return emptyList()
    }

    private fun querySafChildren(treeUri: Uri, parentDocId: String): List<SiblingFile> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val results = mutableListOf<SiblingFile>()
        runCatching {
            context.contentResolver.query(
                childrenUri,
                SAF_PROJECTION,
                null,
                null,
                null
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (cursor.moveToNext()) {
                    val childDocId = if (idIdx >= 0) cursor.getString(idIdx) else null
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                    if (childDocId.isNullOrEmpty() || name.isNullOrEmpty()) continue
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue
                    val childUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childDocId).toString()
                    results.add(SiblingFile(displayName = name, uri = childUri, mimeType = mime))
                }
            }
        }.onFailure { t ->
            Log.w(TAG, "Failed to query SAF siblings for $parentDocId: ${t.message}")
        }
        return results
    }

    private fun queryFromFilesystem(
        parentFolderPath: String,
        audioFileName: String,
        songTitle: String
    ): List<LocalMusicVideoMatch> {
        val parentDir = File(parentFolderPath)
        if (!parentDir.exists() || !parentDir.isDirectory) return emptyList()

        val listed = runCatching {
            parentDir.listFiles()
                ?.asSequence()
                ?.filter { it.isFile && it.canRead() }
                ?.map { file ->
                    SiblingFile(
                        displayName = file.name,
                        uri = Uri.fromFile(file).toString(),
                        mimeType = null
                    )
                }
                ?.toList()
                .orEmpty()
        }.getOrDefault(emptyList())

        val listedMatches = findMatchingVideoEntries(
            audioFileName = audioFileName,
            songTitle = songTitle,
            siblings = listed
        )
        if (listedMatches.isNotEmpty()) return listedMatches

        // Fallback direct file probe for stems in case directory listing filters non-audio entries.
        val probed = mutableListOf<SiblingFile>()
        val stems = buildCandidateStems(audioFileName, songTitle)
        for (stem in stems) {
            for (ext in SUPPORTED_VIDEO_EXTENSIONS) {
                val candidate = File(parentDir, "$stem.$ext")
                if (candidate.isFile && candidate.canRead()) {
                    probed.add(
                        SiblingFile(
                            displayName = candidate.name,
                            uri = Uri.fromFile(candidate).toString(),
                            mimeType = null
                        )
                    )
                }
            }
        }
        return findMatchingVideoEntries(
            audioFileName = audioFileName,
            songTitle = songTitle,
            siblings = probed
        )
    }

    private fun queryFromMediaStore(
        parentFolderPath: String,
        audioFileName: String,
        songTitle: String,
        includeSubfolders: Boolean = false,
        preferredParentFolderName: String? = null
    ): List<LocalMusicVideoMatch> {
        val normalizedParent = normalizeStoragePath(parentFolderPath).trimEnd('/')
        val relativePath = deriveMediaStoreRelativePath(normalizedParent)
        val selection: String
        val selectionArgs: Array<String>
        if (relativePath != null) {
            if (includeSubfolders) {
                selection = "(${MediaStore.Video.Media.RELATIVE_PATH} LIKE ? ESCAPE '\\' OR ${MediaStore.Video.Media.DATA} LIKE ? ESCAPE '\\')"
                selectionArgs = arrayOf(
                    "${escapeSqlLikePattern(relativePath)}%",
                    "${escapeSqlLikePattern(normalizedParent)}/%"
                )
            } else {
                selection = "(${MediaStore.Video.Media.RELATIVE_PATH} = ? OR ${MediaStore.Video.Media.DATA} LIKE ? ESCAPE '\\')"
                selectionArgs = arrayOf(relativePath, "${escapeSqlLikePattern(normalizedParent)}/%")
            }
        } else {
            selection = "${MediaStore.Video.Media.DATA} LIKE ? ESCAPE '\\'"
            selectionArgs = arrayOf("${escapeSqlLikePattern(normalizedParent)}/%")
        }

        val siblings = mutableListOf<SiblingFile>()

        runCatching {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                MEDIASTORE_VIDEO_PROJECTION,
                selection,
                selectionArgs,
                null
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(MediaStore.Video.Media._ID)
                val dataIdx = cursor.getColumnIndex(MediaStore.Video.Media.DATA)
                val relPathIdx = cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
                val nameIdx = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)
                val durationIdx = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)

                while (cursor.moveToNext()) {
                    val id = if (idIdx >= 0 && !cursor.isNull(idIdx)) cursor.getLong(idIdx) else continue
                    val dataPath = if (dataIdx >= 0) cursor.getString(dataIdx) else null
                    val rowRelPath = if (relPathIdx >= 0) cursor.getString(relPathIdx) else null

                    val itemParent = dataPath
                        ?.takeIf { it.isNotBlank() }
                        ?.let { normalizeStoragePath(it).substringBeforeLast('/', "").trimEnd('/') }

                    val matchesFolder = when {
                        itemParent != null -> {
                            itemParent.equals(normalizedParent, ignoreCase = true) ||
                                (includeSubfolders && itemParent.startsWith("$normalizedParent/", ignoreCase = true))
                        }

                        relativePath != null && !rowRelPath.isNullOrBlank() -> {
                            val trimmedRowRel = rowRelPath.trim('/')
                            val trimmedTargetRel = relativePath.trim('/')
                            trimmedRowRel.equals(trimmedTargetRel, ignoreCase = true) ||
                                (includeSubfolders &&
                                    (trimmedTargetRel.isEmpty() ||
                                        trimmedRowRel.startsWith("$trimmedTargetRel/", ignoreCase = true)))
                        }

                        else -> false
                    }
                    if (!matchesFolder) continue

                    val displayName = (if (nameIdx >= 0) cursor.getString(nameIdx) else null)
                        ?.takeIf { it.isNotBlank() }
                        ?: dataPath?.substringAfterLast('/').orEmpty()
                    if (displayName.isBlank()) continue

                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                    val durationMs = if (durationIdx >= 0 && !cursor.isNull(durationIdx)) {
                        cursor.getLong(durationIdx).takeIf { it > 0L }
                    } else {
                        null
                    }
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        id
                    ).toString()
                    val rowParentFolderName = itemParent?.substringAfterLast('/')
                        ?: rowRelPath?.trim('/')?.substringAfterLast('/')

                    siblings.add(
                        SiblingFile(
                            displayName = displayName,
                            uri = contentUri,
                            mimeType = mime,
                            durationMs = durationMs,
                            parentFolderName = rowParentFolderName?.takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        }.onFailure { t ->
            Log.w(TAG, "Failed to query MediaStore videos in $normalizedParent: ${t.message}")
        }

        return findMatchingVideoEntries(
            audioFileName = audioFileName,
            songTitle = songTitle,
            siblings = siblings,
            preferredParentFolderName = preferredParentFolderName
        )
    }

    private fun escapeSqlLikePattern(value: String): String {
        return value
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")
    }

    internal data class SiblingFile(
        val displayName: String,
        val uri: String,
        val mimeType: String? = null,
        val durationMs: Long? = null,
        val parentFolderName: String? = null
    )

    companion object {
        private const val TAG = "LocalMusicVideoResolver"
        private const val MAX_CUSTOM_FOLDER_DEPTH = 6
        private const val MAX_CUSTOM_FOLDER_DIRS = 500
        private const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"
        private val ILLEGAL_FILENAME_CHARS = Regex("""[\\/:*?"<>|]""")
        private val MULTIPLE_SPACES = Regex("""\s+""")

        internal val SUPPORTED_VIDEO_EXTENSIONS = listOf(
            "mp4",
            "mkv",
            "webm",
            "m4v",
            "mov",
            "avi",
            "3gp",
            "ts",
            "mpeg",
            "mpg",
            "flv",
            "wmv",
            "ogv"
        )

        private val SAF_PROJECTION = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )

        private val MEDIASTORE_VIDEO_PROJECTION = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.RELATIVE_PATH,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.DURATION
        )

        fun hasVideoReadPermission(context: Context): Boolean {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_VIDEO
            ) == PackageManager.PERMISSION_GRANTED
        }

        fun hasPersistedReadAccess(context: Context, treeUriString: String): Boolean {
            if (treeUriString.isBlank()) return false
            val targetUri = runCatching { treeUriString.toUri() }.getOrNull() ?: return false
            return runCatching {
                context.contentResolver.persistedUriPermissions.any { perm ->
                    perm.isReadPermission && perm.uri == targetUri
                }
            }.getOrDefault(false)
        }

        fun buildInitialVideoTreeUri(currentTreeUriString: String?): Uri? {
            val current = currentTreeUriString
                ?.takeIf { it.isNotBlank() }
                ?.let { runCatching { it.toUri() }.getOrNull() }
            if (current != null) return current
            return runCatching {
                DocumentsContract.buildDocumentUri(EXTERNAL_STORAGE_AUTHORITY, "primary:Movies")
            }.getOrNull()
        }

        fun formatFolderDisplayPath(treeUriString: String): String {
            val trimmed = treeUriString.trim()
            if (trimmed.isEmpty()) return ""
            val virtualPath = resolveVirtualPathFromFolderUri(trimmed)
                ?.trimEnd('/')
                ?: return trimmed
            val primaryPrefix = "/storage/emulated/0/"
            return when {
                virtualPath.equals("/storage/emulated/0", ignoreCase = true) -> "Internal storage"
                virtualPath.startsWith(primaryPrefix, ignoreCase = true) ->
                    virtualPath.substring(primaryPrefix.length)
                virtualPath.startsWith("/storage/", ignoreCase = true) ->
                    virtualPath.substring("/storage/".length)
                else -> virtualPath
            }
        }

        internal fun resolveVirtualPathFromFolderUri(folderUriOrPath: String): String? {
            val trimmed = folderUriOrPath.trim()
            if (trimmed.isEmpty()) return null
            if (trimmed.startsWith("/")) {
                return normalizeStoragePath(trimmed).trimEnd('/')
            }
            if (trimmed.startsWith("file://", ignoreCase = true)) {
                val rawPath = trimmed.substring("file://".length)
                val decoded = decodeUrlSegment(rawPath)
                return normalizeStoragePath(decoded).trimEnd('/')
            }
            if (trimmed.startsWith("content://", ignoreCase = true)) {
                val withoutScheme = trimmed.substring("content://".length)
                val authority = withoutScheme.substringBefore('/', "")
                val treeMarker = "/tree/"
                val treeIdx = withoutScheme.indexOf(treeMarker)
                if (treeIdx >= 0) {
                    val encodedTreeDocId = withoutScheme
                        .substring(treeIdx + treeMarker.length)
                        .substringBefore("/document/")
                        .substringBefore('?')
                        .substringBefore('#')
                    val treeDocId = decodeUrlSegment(encodedTreeDocId)
                    if (treeDocId.isNotBlank()) {
                        return LibraryIdGenerator.resolveVirtualPathFromTreeDocId(
                            authority = authority.takeIf { it.isNotBlank() },
                            treeDocId = treeDocId
                        )
                    }
                }
            }
            return null
        }

        private fun decodeUrlSegment(encoded: String): String {
            return runCatching {
                URLDecoder.decode(encoded.replace("+", "%2B"), StandardCharsets.UTF_8.name())
            }.getOrDefault(encoded)
        }

        @SuppressLint("SdCardPath")
        internal fun normalizeStoragePath(path: String): String {
            val trimmed = path.trim()
            return when {
                trimmed.startsWith("/sdcard/", ignoreCase = true) ->
                    "/storage/emulated/0/" + trimmed.substring("/sdcard/".length)
                trimmed.equals("/sdcard", ignoreCase = true) ->
                    "/storage/emulated/0"
                else -> trimmed
            }
        }

        internal fun deriveMediaStoreRelativePath(folderPath: String): String? {
            val normalized = normalizeStoragePath(folderPath).trimEnd('/')
            val primaryPrefix = "/storage/emulated/0/"
            if (normalized.startsWith(primaryPrefix, ignoreCase = true)) {
                val rel = normalized.substring(primaryPrefix.length).trim('/')
                return if (rel.isEmpty()) "" else "$rel/"
            }
            if (normalized.startsWith("/storage/", ignoreCase = true)) {
                val withoutStorage = normalized.substring("/storage/".length)
                val slashIdx = withoutStorage.indexOf('/')
                if (slashIdx > 0) {
                    val rel = withoutStorage.substring(slashIdx + 1).trim('/')
                    return if (rel.isEmpty()) "" else "$rel/"
                }
            }
            return null
        }

        private fun normalizeStemForComparison(value: String): String {
            val trimmed = value.trim()
            return if (trimmed.isEmpty()) {
                ""
            } else {
                Normalizer.normalize(trimmed, Normalizer.Form.NFC)
            }
        }

        internal fun isVideoFile(displayName: String, mimeType: String? = null): Boolean {
            if (displayName.isBlank() || displayName.startsWith(".")) return false
            val dotIndex = displayName.lastIndexOf('.')
            val ext = if (dotIndex in 1 until displayName.lastIndex) {
                displayName.substring(dotIndex + 1).lowercase(Locale.ROOT)
            } else {
                ""
            }
            if (ext in SUPPORTED_VIDEO_EXTENSIONS) return true
            return mimeType?.startsWith("video/", ignoreCase = true) == true &&
                !LibraryIdGenerator.isAudioFile(displayName, null)
        }

        internal fun buildCandidateStems(audioFileName: String, songTitle: String): List<String> {
            val result = mutableListOf<String>()
            fun addUnique(raw: String) {
                val normalized = normalizeStemForComparison(raw)
                if (normalized.isNotEmpty() && result.none { it.equals(normalized, ignoreCase = true) }) {
                    result.add(normalized)
                }
            }

            addUnique(audioFileName.substringBeforeLast('.'))
            addUnique(songTitle)

            if (ILLEGAL_FILENAME_CHARS.containsMatchIn(songTitle)) {
                addUnique(ILLEGAL_FILENAME_CHARS.replace(songTitle, "").replace(MULTIPLE_SPACES, " "))
                addUnique(ILLEGAL_FILENAME_CHARS.replace(songTitle, "_").replace(MULTIPLE_SPACES, " "))
                addUnique(ILLEGAL_FILENAME_CHARS.replace(songTitle, " ").replace(MULTIPLE_SPACES, " "))
            }
            return result
        }

        private data class RankedVideoMatch(
            val stemPriority: Int,
            val folderPriority: Int,
            val extPriority: Int,
            val match: LocalMusicVideoMatch
        )

        internal fun findMatchingVideoEntries(
            audioFileName: String,
            songTitle: String,
            siblings: List<SiblingFile>,
            preferredParentFolderName: String? = null
        ): List<LocalMusicVideoMatch> {
            if (siblings.isEmpty()) return emptyList()
            val candidateStems = buildCandidateStems(audioFileName, songTitle)
            if (candidateStems.isEmpty()) return emptyList()

            val normalizedAudioName = normalizeStemForComparison(audioFileName)
            val normalizedPreferredFolder = preferredParentFolderName
                ?.let { normalizeStemForComparison(it) }
                ?.takeIf { it.isNotEmpty() }
            val matched = mutableListOf<RankedVideoMatch>()
            val seenUris = HashSet<String>()

            for (sibling in siblings) {
                if (normalizeStemForComparison(sibling.displayName).equals(normalizedAudioName, ignoreCase = true)) {
                    continue
                }
                if (!isVideoFile(sibling.displayName, sibling.mimeType)) continue
                val dotIndex = sibling.displayName.lastIndexOf('.')
                val rawStem = if (dotIndex > 0) {
                    sibling.displayName.substring(0, dotIndex)
                } else {
                    sibling.displayName
                }
                val stem = normalizeStemForComparison(rawStem)
                val stemPriority = candidateStems.indexOfFirst { it.equals(stem, ignoreCase = true) }
                if (stemPriority < 0) continue
                if (!seenUris.add(sibling.uri)) continue

                val ext = if (dotIndex in 1 until sibling.displayName.lastIndex) {
                    sibling.displayName.substring(dotIndex + 1).lowercase(Locale.ROOT)
                } else {
                    ""
                }
                val extPriority = SUPPORTED_VIDEO_EXTENSIONS.indexOf(ext)
                    .let { if (it >= 0) it else Int.MAX_VALUE }
                val siblingParent = sibling.parentFolderName?.let { normalizeStemForComparison(it) }
                val folderPriority = when {
                    normalizedPreferredFolder == null -> 0
                    siblingParent != null && siblingParent.equals(normalizedPreferredFolder, ignoreCase = true) -> 0
                    else -> 1
                }

                matched.add(
                    RankedVideoMatch(
                        stemPriority = stemPriority,
                        folderPriority = folderPriority,
                        extPriority = extPriority,
                        match = LocalMusicVideoMatch(
                            uri = sibling.uri,
                            displayName = sibling.displayName,
                            durationMs = sibling.durationMs
                        )
                    )
                )
            }

            return matched
                .sortedWith(
                    compareBy<RankedVideoMatch>(
                        { it.stemPriority },
                        { it.folderPriority },
                        { it.extPriority },
                        { it.match.displayName.lowercase(Locale.ROOT) }
                    )
                )
                .map { it.match }
        }

        internal fun deriveParentDocumentId(treeDocId: String, documentId: String): String? {
            if (documentId.isBlank()) return null
            if (documentId == treeDocId) return treeDocId
            val colonIdx = documentId.indexOf(':')
            val lastSlash = documentId.lastIndexOf('/')
            val parent = when {
                lastSlash > colonIdx -> documentId.substring(0, lastSlash)
                colonIdx >= 0 -> documentId.substring(0, colonIdx + 1)
                else -> return null
            }
            return if (treeDocId.isNotEmpty() && parent.length < treeDocId.length && treeDocId.startsWith(parent)) {
                treeDocId
            } else {
                parent
            }
        }

        internal fun deriveSubDocumentId(
            treeDocId: String,
            treeVirtualPath: String,
            targetFolderPath: String
        ): String? {
            val normTree = normalizeStoragePath(treeVirtualPath).trimEnd('/')
            val normTarget = normalizeStoragePath(targetFolderPath).trimEnd('/')
            if (normTree.isEmpty() || normTarget.isEmpty()) return null
            if (normTarget.equals(normTree, ignoreCase = true)) return treeDocId
            if (!normTarget.startsWith("$normTree/", ignoreCase = true)) return null
            val relative = normTarget.substring(normTree.length + 1).trim('/')
            if (relative.isEmpty()) return treeDocId
            return if (treeDocId.endsWith(":")) {
                "$treeDocId$relative"
            } else {
                "${treeDocId.trimEnd('/')}/$relative"
            }
        }
    }
}
