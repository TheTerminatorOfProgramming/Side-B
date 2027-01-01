package com.ttop.audiodeck.data.local.library

import android.Manifest
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Environment
import android.os.Looper
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.kyant.taglib.TagLib
import com.ttop.audiodeck.core.MediaEventBus
import com.ttop.audiodeck.core.model.MediaEvent
import com.ttop.audiodeck.data.local.MetadataReader
import com.ttop.audiodeck.data.local.room.InclExclDao
import com.ttop.audiodeck.data.local.room.InclExclEntity
import com.ttop.audiodeck.data.local.room.IndexedSongEntity
import com.ttop.audiodeck.data.local.room.LibraryDao
import com.ttop.audiodeck.data.local.room.LibraryFolderEntity
import com.ttop.audiodeck.data.mapper.isSupportedAudioFile
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.Artist
import java.io.File
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import com.ttop.audiodeck.extensions.media.normalizeGenreValues
import com.ttop.audiodeck.extensions.media.splitGenreNames
import kotlinx.coroutines.withContext

data class LibraryScanState(
    val isScanning: Boolean = false,
    val scannedCount: Int = 0,
    val totalDiscovered: Int = 0,
    val currentFolder: String? = null,
    val lastScanCompletedAt: Long = 0L
)

data class LibraryScanResult(
    val totalTracks: Int,
    val addedOrUpdated: Int,
    val removed: Int
)

data class BrowsableSubfolder(
    val displayName: String,
    val displayPath: String,
    val documentId: String? = null
)

/**
 * Custom MediaStore replacement backed by Android Storage Access Framework (SAF),
 * TagLib metadata extraction, and Room persistence ([LibraryDao]).
 */
class CustomLibraryScanner(
    private val context: Context,
    private val libraryDao: LibraryDao,
    private val inclExclDao: InclExclDao,
    private val mediaEventBus: MediaEventBus
) {

    private val contentResolver: ContentResolver get() = context.contentResolver
    private val scannerPrefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val scanMutex = Mutex()
    private val defaultFolderInitLock = Any()
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var cachedFolderUris: Set<String>? = null

    private val _scanState = MutableStateFlow(LibraryScanState())
    val scanState: StateFlow<LibraryScanState> = _scanState.asStateFlow()

    private val _libraryChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val libraryChanges: SharedFlow<Unit> = _libraryChanges.asSharedFlow()

    fun getFoldersFlow(): Flow<List<LibraryFolderEntity>> = libraryDao.getFoldersFlow()
        .onEach { folders ->
            updateCachedFolderUris(folders.mapTo(HashSet(folders.size)) { it.treeUri })
        }

    fun getExcludedFoldersFlow(): Flow<List<String>> =
        inclExclDao.getPathsFlow(InclExclDao.BLACKLIST).map { entities ->
            entities.map { normalizeFolderPath(it.path) }.filter { it.isNotEmpty() }
        }

    suspend fun getExcludedFolders(): List<String> = withContext(Dispatchers.IO) {
        inclExclDao.getPaths(InclExclDao.BLACKLIST)
            .map { normalizeFolderPath(it.path) }
            .filter { it.isNotEmpty() }
    }

    suspend fun excludeFolder(folderPath: String): Boolean = withContext(Dispatchers.IO) {
        val normalized = normalizeFolderPath(folderPath)
        if (normalized.isEmpty()) return@withContext false

        var added = false
        scanMutex.withLock {
            val existing = inclExclDao.blackListPaths()
            val alreadyExcluded = existing.any { pathsMatchIgnoreCase(it.path, normalized) }
            if (!alreadyExcluded) {
                inclExclDao.insertPath(InclExclEntity(normalized, InclExclDao.BLACKLIST))
                added = true
            }

            val excludedSet = setOf(normalized.lowercase(Locale.ROOT))
            val removedIds = resolveExcludedSongIds(
                existingSongs = libraryDao.getAllSongsUnfiltered(),
                excludedPathsLowercase = excludedSet
            )
            if (removedIds.isNotEmpty()) {
                removedIds.chunked(UPSERT_CHUNK_SIZE).forEach { chunk ->
                    libraryDao.deleteSongsByIds(chunk)
                }
                LibraryContentUriCache.removeIds(removedIds)
            }
        }
        notifyLibraryChanged()
        added
    }

    suspend fun removeExcludedFolder(folderPath: String) = withContext(Dispatchers.IO) {
        val normalized = normalizeFolderPath(folderPath)
        if (normalized.isEmpty()) return@withContext

        scanMutex.withLock {
            inclExclDao.deletePathByValue(normalized, InclExclDao.BLACKLIST)
        }
        scanLibrary(forceFullRescan = false)
    }

    suspend fun clearExcludedFolders() = withContext(Dispatchers.IO) {
        scanMutex.withLock {
            inclExclDao.clearPaths(InclExclDao.BLACKLIST)
        }
        scanLibrary(forceFullRescan = false)
    }

    suspend fun listChildSubfolders(
        folder: LibraryFolderEntity,
        parentVirtualPath: String = folder.displayPath,
        parentDocId: String? = null
    ): List<BrowsableSubfolder> = withContext(Dispatchers.IO) {
        val normalizedParent = normalizeFolderPath(parentVirtualPath)
        if (normalizedParent.isEmpty()) return@withContext emptyList()

        if (!isDirectFileFolderUri(folder.treeUri)) {
            val treeUri = folder.treeUri.toUri()
            val dirDocId = parentDocId
                ?: runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
                ?: return@withContext emptyList()
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, dirDocId)
            val result = ArrayList<BrowsableSubfolder>()
            try {
                contentResolver.query(childrenUri, SUBFOLDER_PROJECTION, null, null, null)?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)

                    while (cursor.moveToNext()) {
                        val docId = if (idIdx >= 0) cursor.getString(idIdx) else null
                        val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                        val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                        if (docId.isNullOrEmpty() || name.isNullOrEmpty()) continue
                        if (name.startsWith(".")) continue
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            result.add(
                                BrowsableSubfolder(
                                    displayName = name,
                                    displayPath = "$normalizedParent/$name",
                                    documentId = docId
                                )
                            )
                        }
                    }
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to list SAF subfolders under $normalizedParent: ${t.message}")
            }
            return@withContext result.sortedBy { it.displayName.lowercase(Locale.ROOT) }
        }

        // Direct file folder: combine direct filesystem listing, MediaStore paths, and indexed songs.
        val byLowerPath = LinkedHashMap<String, BrowsableSubfolder>()
        fun addChild(childName: String) {
            if (childName.isBlank() || childName.startsWith(".")) return
            val childPath = "$normalizedParent/$childName"
            val key = childPath.lowercase(Locale.ROOT)
            if (key !in byLowerPath) {
                byLowerPath[key] = BrowsableSubfolder(
                    displayName = childName,
                    displayPath = childPath,
                    documentId = null
                )
            }
        }

        runCatching {
            val parentDir = File(normalizedParent)
            if (parentDir.exists() && parentDir.isDirectory) {
                parentDir.listFiles()?.forEach { child ->
                    if (child.isDirectory && !child.name.startsWith(".")) {
                        addChild(child.name)
                    }
                }
            }
        }

        runCatching {
            if (hasReadMediaAudioPermission()) {
                val selection = "${MediaStore.Audio.Media.DATA} LIKE ? ESCAPE '\\'"
                val selectionArgs = arrayOf("${escapeSqlLikePattern(normalizedParent)}/%")
                contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    arrayOf(MediaStore.Audio.Media.DATA),
                    selection,
                    selectionArgs,
                    null
                )?.use { cursor ->
                    val dataIdx = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                    while (cursor.moveToNext()) {
                        val dataPath = if (dataIdx >= 0) cursor.getString(dataIdx) else null
                        if (dataPath.isNullOrBlank()) continue
                        val folderPath = dataPath.substringBeforeLast('/', "")
                        val childName = extractImmediateChildSubfolderName(folderPath, normalizedParent)
                        if (childName != null) addChild(childName)
                    }
                }
            }
        }

        runCatching {
            libraryDao.getAllSongsUnfiltered().forEach { song ->
                val childName = extractImmediateChildSubfolderName(song.folderPath, normalizedParent)
                if (childName != null) addChild(childName)
            }
        }

        byLowerPath.values.sortedBy { it.displayName.lowercase(Locale.ROOT) }
    }

    suspend fun getFolders(): List<LibraryFolderEntity> = withContext(Dispatchers.IO) {
        ensureDefaultMusicFolderSync()
        libraryDao.getFolders().also { folders ->
            updateCachedFolderUris(folders.mapTo(HashSet(folders.size)) { it.treeUri })
        }
    }

    fun hasReadMediaAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_MEDIA_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun ensureDefaultMusicFolder(): Boolean = withContext(Dispatchers.IO) {
        ensureDefaultMusicFolderSync()
    }

    private fun ensureDefaultMusicFolderSync(): Boolean {
        if (scannerPrefs.getBoolean(KEY_DEFAULT_MUSIC_FOLDER_INITIALIZED, false)) {
            return false
        }
        synchronized(defaultFolderInitLock) {
            if (scannerPrefs.getBoolean(KEY_DEFAULT_MUSIC_FOLDER_INITIALIZED, false)) {
                return false
            }
            val musicDir = defaultMusicDirectory()
            val musicPath = musicDir.absolutePath.trimEnd('/')
            val musicUri = Uri.fromFile(musicDir).toString()
            val existingFolders = libraryDao.getFolders()
            val alreadyPresent = existingFolders.any { folder ->
                folder.treeUri == musicUri ||
                    pathsMatchIgnoreCase(folder.displayPath, musicPath)
            }
            if (!alreadyPresent) {
                val entity = LibraryFolderEntity(
                    treeUri = musicUri,
                    displayPath = musicPath,
                    displayName = LibraryIdGenerator.resolveDisplayNameFromVirtualPath(musicPath),
                    addedAt = System.currentTimeMillis()
                )
                libraryDao.upsertFolderSync(entity)
                updateCachedFolderUris((existingFolders.map { it.treeUri } + entity.treeUri).toHashSet())
            } else {
                updateCachedFolderUris(existingFolders.mapTo(HashSet(existingFolders.size)) { it.treeUri })
            }
            markDefaultMusicFolderInitialized()
            return !alreadyPresent
        }
    }

    private fun markDefaultMusicFolderInitialized() {
        scannerPrefs.edit()
            .putBoolean(KEY_DEFAULT_MUSIC_FOLDER_INITIALIZED, true)
            .apply()
    }

    private fun updateCachedFolderUris(uris: Set<String>) {
        val snapshot = HashSet(uris)
        cachedFolderUris = snapshot
        scannerPrefs.edit()
            .putStringSet(KEY_CACHED_FOLDER_URIS, snapshot)
            .apply()
    }

    @Suppress("DEPRECATION")
    private fun defaultMusicDirectory(): File {
        return Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
    }

    fun hasAccessibleFolders(): Boolean {
        val persistedUris = contentResolver.persistedUriPermissions
            .filter { it.isReadPermission }
            .map { it.uri.toString() }
            .toSet()
        val hasReadAudioPermission = hasReadMediaAudioPermission()
        if (persistedUris.isEmpty() && !hasReadAudioPermission) return false

        val inMemory = cachedFolderUris
        val defaultInitialized = scannerPrefs.getBoolean(KEY_DEFAULT_MUSIC_FOLDER_INITIALIZED, false)
        if (inMemory != null && defaultInitialized) {
            return inMemory.any { folderUri ->
                isFolderUriAccessible(
                    folderUri = folderUri,
                    persistedUris = persistedUris,
                    hasReadAudioPermission = hasReadAudioPermission
                )
            }
        }

        val isMainThread = runCatching { Looper.myLooper() == Looper.getMainLooper() }
            .getOrDefault(false)
        if (!isMainThread) {
            val loaded = refreshFolderUriCache()
            return loaded.any { folderUri ->
                isFolderUriAccessible(
                    folderUri = folderUri,
                    persistedUris = persistedUris,
                    hasReadAudioPermission = hasReadAudioPermission
                )
            }
        }

        // Never block the main thread on Room I/O during cold start:
        // use the SharedPreferences folder cache and refresh asynchronously from Room.
        backgroundScope.launch {
            runCatching { refreshFolderUriCache() }
        }
        val persistedKnownUris = if (scannerPrefs.contains(KEY_CACHED_FOLDER_URIS)) {
            scannerPrefs.getStringSet(KEY_CACHED_FOLDER_URIS, emptySet()).orEmpty().toHashSet()
        } else {
            null
        }
        if (persistedKnownUris != null && defaultInitialized) {
            cachedFolderUris = persistedKnownUris
            return persistedKnownUris.any { folderUri ->
                isFolderUriAccessible(
                    folderUri = folderUri,
                    persistedUris = persistedUris,
                    hasReadAudioPermission = hasReadAudioPermission
                )
            }
        }
        // Before first initialization completes, the default Music folder will be auto-added
        // whenever READ_MEDIA_AUDIO is granted, and any persisted SAF tree is already accessible.
        return hasReadAudioPermission || persistedUris.isNotEmpty()
    }

    private fun refreshFolderUriCache(): Set<String> {
        ensureDefaultMusicFolderSync()
        return libraryDao.getFolders()
            .mapTo(HashSet()) { it.treeUri }
            .also { updateCachedFolderUris(it) }
    }

    fun hasAnyPersistedTreePermission(): Boolean {
        return contentResolver.persistedUriPermissions.any { it.isReadPermission }
    }

    suspend fun addFolder(treeUri: Uri): LibraryFolderEntity = withContext(Dispatchers.IO) {
        markDefaultMusicFolderInitialized()
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            contentResolver.takePersistableUriPermission(treeUri, flags)
        }.onFailure {
            // Fallback to read-only if the document provider rejects write permission.
            runCatching {
                contentResolver.takePersistableUriPermission(treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

        val treeDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }
            .getOrDefault(treeUri.lastPathSegment.orEmpty())
        val displayPath = LibraryIdGenerator.resolveVirtualPathFromTreeDocId(treeUri.authority, treeDocId)
        val displayName = LibraryIdGenerator.resolveDisplayNameFromVirtualPath(displayPath)

        val entity = LibraryFolderEntity(
            treeUri = treeUri.toString(),
            displayPath = displayPath,
            displayName = displayName,
            addedAt = System.currentTimeMillis()
        )
        scanMutex.withLock {
            // If the user explicitly picks the same directory via SAF, upgrade the auto-added direct folder entry.
            val existingDirectMatches = libraryDao.getFolders().filter { existing ->
                isDirectFileFolderUri(existing.treeUri) &&
                    pathsMatchIgnoreCase(existing.displayPath, displayPath)
            }
            for (directFolder in existingDirectMatches) {
                val removedSongs = libraryDao.getSongsByTreeUri(directFolder.treeUri)
                libraryDao.deleteSongsByTreeUri(directFolder.treeUri)
                libraryDao.deleteFolderByUri(directFolder.treeUri)
                LibraryContentUriCache.removeIds(removedSongs.map { it.id })
            }
            inclExclDao.deletePathByValue(normalizeFolderPath(displayPath), InclExclDao.BLACKLIST)
            libraryDao.upsertFolder(entity)
            refreshFolderUriCache()
        }
        scanLibrary(forceFullRescan = false)
        entity
    }

    suspend fun removeFolder(treeUriString: String) = withContext(Dispatchers.IO) {
        markDefaultMusicFolderInitialized()
        scanMutex.withLock {
            val removedSongs = libraryDao.getSongsByTreeUri(treeUriString)
            libraryDao.deleteSongsByTreeUri(treeUriString)
            libraryDao.deleteFolderByUri(treeUriString)
            refreshFolderUriCache()
            LibraryContentUriCache.removeIds(removedSongs.map { it.id })

            if (!isDirectFileFolderUri(treeUriString)) {
                runCatching {
                    val uri = treeUriString.toUri()
                    contentResolver.releasePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                }
            }
        }
        notifyLibraryChanged()
    }

    suspend fun clearFolders() = withContext(Dispatchers.IO) {
        markDefaultMusicFolderInitialized()
        scanMutex.withLock {
            val folders = libraryDao.getFolders()
            libraryDao.clearSongs()
            libraryDao.clearFolders()
            updateCachedFolderUris(emptySet())
            LibraryContentUriCache.clear()
            for (folder in folders) {
                if (!isDirectFileFolderUri(folder.treeUri)) {
                    runCatching {
                        contentResolver.releasePersistableUriPermission(
                            folder.treeUri.toUri(),
                            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        )
                    }
                }
            }
        }
        notifyLibraryChanged()
    }

    suspend fun scanLibrary(forceFullRescan: Boolean = false): LibraryScanResult = withContext(Dispatchers.IO) {
        scanMutex.withLock {
            ensureDefaultMusicFolderSync()
            val folders = libraryDao.getFolders()
            updateCachedFolderUris(folders.mapTo(HashSet(folders.size)) { it.treeUri })
            if (folders.isEmpty()) {
                val existing = libraryDao.getAllSongsUnfiltered()
                if (existing.isNotEmpty()) {
                    libraryDao.clearSongs()
                    LibraryContentUriCache.clear()
                    notifyLibraryChanged()
                }
                _scanState.value = LibraryScanState(
                    isScanning = false,
                    lastScanCompletedAt = System.currentTimeMillis()
                )
                return@withLock LibraryScanResult(totalTracks = 0, addedOrUpdated = 0, removed = existing.size)
            }

            _scanState.value = LibraryScanState(isScanning = true)
            var scanCompletedNormally = false

            try {
                val persistedUris = contentResolver.persistedUriPermissions
                    .filter { it.isReadPermission }
                    .map { it.uri.toString() }
                    .toSet()
                val hasReadAudioPermission = hasReadMediaAudioPermission()
                val excludedDirs = loadExcludedDirsLowercase()

                val existingSongs = libraryDao.getAllSongsUnfiltered()
                val existingByUri = existingSongs.associateBy { it.contentUri }
                val discoveredFiles = mutableListOf<DiscoveredAudioFile>()
                val activeTreeUris = folders.mapTo(HashSet(folders.size)) { it.treeUri }
                val scannedTreeUris = HashSet<String>(folders.size)

                // Scan user-picked SAF folders first so they take precedence if overlapping with the default Music folder.
                val (directFolders, safFolders) = folders.partition { isDirectFileFolderUri(it.treeUri) }

                for (folder in safFolders) {
                    if (folder.treeUri !in persistedUris) {
                        Log.w(TAG, "Skipping folder without persisted read permission: ${folder.displayPath}")
                        continue
                    }
                    _scanState.value = _scanState.value.copy(currentFolder = folder.displayName)
                    val treeUri = folder.treeUri.toUri()
                    val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
                        ?: continue
                    traverseDirectory(
                        treeUri = treeUri,
                        treeUriString = folder.treeUri,
                        dirDocId = rootDocId,
                        currentVirtualPath = folder.displayPath,
                        excludedDirsLowercase = excludedDirs,
                        out = discoveredFiles
                    )
                    scannedTreeUris.add(folder.treeUri)
                }

                for (folder in directFolders) {
                    if (!hasReadAudioPermission) {
                        Log.w(TAG, "Skipping default Music folder without READ_MEDIA_AUDIO permission: ${folder.displayPath}")
                        continue
                    }
                    _scanState.value = _scanState.value.copy(currentFolder = folder.displayName)
                    scanDirectFileFolder(
                        folder = folder,
                        excludedDirsLowercase = excludedDirs,
                        out = discoveredFiles
                    )
                    scannedTreeUris.add(folder.treeUri)
                }

                // Deduplicate if overlapping SAF trees or the default Music folder cover the same tracks.
                val uniqueDiscovered = deduplicateDiscoveredFiles(discoveredFiles)
                val totalDiscovered = uniqueDiscovered.size
                _scanState.value = _scanState.value.copy(
                    totalDiscovered = totalDiscovered,
                    scannedCount = 0
                )

                val seenUris = HashSet<String>(uniqueDiscovered.size)
                val toParse = mutableListOf<DiscoveredAudioFile>()
                val unchanged = mutableListOf<IndexedSongEntity>()
                val nowSeconds = System.currentTimeMillis() / 1000L

                for (file in uniqueDiscovered) {
                    seenUris.add(file.contentUri)
                    val existing = existingByUri[file.contentUri]
                    val siblingLyricsUri = if (existing != null) {
                        LibraryIdGenerator.findMatchingLyricsUri(
                            audioFileName = file.displayName,
                            artistName = existing.artistName,
                            title = existing.title,
                            siblingLyricsFiles = file.siblingLyricsFiles
                        )
                    } else null

                    if (!forceFullRescan &&
                        existing != null &&
                        existing.size == file.size &&
                        existing.dateModified == file.lastModifiedSeconds &&
                        existing.folderArtUri == file.folderArtUri &&
                        existing.lyricsFileUri == siblingLyricsUri
                    ) {
                        unchanged.add(existing)
                    } else {
                        toParse.add(file)
                    }
                }

                val parsedEntities = if (toParse.isNotEmpty()) {
                    val semaphore = Semaphore(SCAN_PARALLELISM)
                    var progress = unchanged.size
                    _scanState.value = _scanState.value.copy(scannedCount = progress)

                    coroutineScope {
                        toParse.map { file ->
                            async(Dispatchers.IO) {
                                semaphore.withPermit {
                                    val existing = existingByUri[file.contentUri]
                                    val entity = extractSongEntity(
                                        file = file,
                                        dateAddedSeconds = existing?.dateAdded ?: nowSeconds
                                    )
                                    synchronized(this@CustomLibraryScanner) {
                                        progress++
                                        if (progress % 10 == 0 || progress == totalDiscovered) {
                                            _scanState.value = _scanState.value.copy(scannedCount = progress)
                                        }
                                    }
                                    entity
                                }
                            }
                        }.awaitAll().filterNotNull()
                    }
                } else {
                    emptyList()
                }

                if (parsedEntities.isNotEmpty()) {
                    parsedEntities.chunked(UPSERT_CHUNK_SIZE).forEach { chunk ->
                        libraryDao.upsertSongs(chunk)
                    }
                }

                val removedIds = resolveSongIdsToPrune(
                    existingSongs = existingSongs,
                    seenUris = seenUris,
                    activeTreeUris = activeTreeUris,
                    scannedTreeUris = scannedTreeUris,
                    excludedPathsLowercase = excludedDirs
                )
                val removedIdSet = removedIds.toHashSet()
                val preservedFromSkippedFolders = existingSongs.filter { song ->
                    song.contentUri !in seenUris && song.id !in removedIdSet
                }

                if (removedIds.isNotEmpty()) {
                    removedIds.chunked(UPSERT_CHUNK_SIZE).forEach { chunk ->
                        libraryDao.deleteSongsByIds(chunk)
                    }
                    LibraryContentUriCache.removeIds(removedIds)
                }

                LibraryContentUriCache.putAll(unchanged)
                LibraryContentUriCache.putAll(parsedEntities)
                LibraryContentUriCache.putAll(preservedFromSkippedFolders)

                val totalTracks = unchanged.size + parsedEntities.size + preservedFromSkippedFolders.size
                _scanState.value = LibraryScanState(
                    isScanning = false,
                    scannedCount = totalTracks,
                    totalDiscovered = totalTracks,
                    currentFolder = null,
                    lastScanCompletedAt = System.currentTimeMillis()
                )
                scanCompletedNormally = true

                if (parsedEntities.isNotEmpty() || removedIds.isNotEmpty() || forceFullRescan) {
                    notifyLibraryChanged()
                }

                LibraryScanResult(
                    totalTracks = totalTracks,
                    addedOrUpdated = parsedEntities.size,
                    removed = removedIds.size
                )
            } finally {
                if (!scanCompletedNormally) {
                    _scanState.value = _scanState.value.copy(
                        isScanning = false,
                        currentFolder = null
                    )
                }
            }
        }
    }

    /**
     * Re-reads TagLib metadata for specific edited SAF document URIs and immediately updates
     * the custom Room index without needing [android.media.MediaScannerConnection].
     */
    suspend fun reindexSongs(uris: Collection<Uri>): List<Long> = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext emptyList()
        scanMutex.withLock {
            val updatedIds = mutableListOf<Long>()
            val updatedEntities = mutableListOf<IndexedSongEntity>()

            val nowSeconds = System.currentTimeMillis() / 1000L
            for (uri in uris) {
                val uriStr = uri.toString()
                val existing = libraryDao.getSongByContentUri(uriStr) ?: continue
                val refreshedMeta = querySingleDocument(uri)
                val refreshedModSeconds = maxOf(
                    refreshedMeta?.lastModifiedSeconds ?: nowSeconds,
                    existing.dateModified + 1L
                )
                val displayName = refreshedMeta?.displayName ?: existing.fileName
                val mimeType = refreshedMeta?.mimeType ?: existing.mimeType
                if (!LibraryIdGenerator.isAudioFile(displayName, mimeType)) continue
                val discovered = DiscoveredAudioFile(
                    treeUri = existing.treeUri,
                    contentUri = uriStr,
                    folderPath = existing.folderPath,
                    displayName = displayName,
                    mimeType = mimeType,
                    size = refreshedMeta?.size ?: existing.size,
                    lastModifiedSeconds = refreshedModSeconds,
                    folderArtUri = existing.folderArtUri,
                    siblingLyricsFiles = existing.lyricsFileUri?.let { listOf(existing.fileName to it) }.orEmpty()
                )
                val entity = extractSongEntity(discovered, dateAddedSeconds = existing.dateAdded)
                if (entity != null) {
                    // Preserve existing lyrics URI if we didn't re-walk sibling files
                    val finalEntity = if (entity.lyricsFileUri == null && existing.lyricsFileUri != null) {
                        entity.copy(lyricsFileUri = existing.lyricsFileUri)
                    } else {
                        entity
                    }
                    updatedEntities.add(finalEntity)
                    updatedIds.add(finalEntity.id)
                }
            }

            if (updatedEntities.isNotEmpty()) {
                libraryDao.upsertSongs(updatedEntities)
                LibraryContentUriCache.putAll(updatedEntities)
                notifyLibraryChanged()
            }
            updatedIds
        }
    }

    fun isSafeToPrune(): Boolean {
        if (_scanState.value.isScanning) return false
        return libraryDao.getSongCount() > 0
    }

    fun findPresentSongKeys(
        songIds: Collection<Long>,
        contentUris: Collection<String>
    ): Pair<Set<Long>, Set<String>> {
        val presentIds = HashSet<Long>(songIds.size)
        songIds.filter { it > 0L }
            .distinct()
            .chunked(UPSERT_CHUNK_SIZE)
            .forEach { chunk ->
                presentIds.addAll(libraryDao.getExistingSongIds(chunk))
            }
        val presentUris = HashSet<String>(contentUris.size)
        contentUris.filter { it.isNotBlank() }
            .distinct()
            .chunked(UPSERT_CHUNK_SIZE)
            .forEach { chunk ->
                presentUris.addAll(libraryDao.getExistingContentUris(chunk))
            }
        return presentIds to presentUris
    }

    fun isIndexedSongPresent(songId: Long, contentUri: String?): Boolean {
        if (songId <= 0L) return false
        if (libraryDao.getSongById(songId) != null) return true
        if (!contentUri.isNullOrBlank()) {
            return libraryDao.getSongByContentUri(contentUri) != null
        }
        return false
    }

    suspend fun warmUriCache() = withContext(Dispatchers.IO) {
        scanMutex.withLock {
            runCatching {
                refreshFolderUriCache()
                val excludedDirs = loadExcludedDirsLowercase()
                val songs = libraryDao.getAllSongsUnfiltered()
                val audioSongs = ArrayList<IndexedSongEntity>(songs.size)
                val prunedIds = ArrayList<Long>()
                for (song in songs) {
                    if (song.isSupportedAudioFile() && !isPathExcluded(song.folderPath, excludedDirs)) {
                        audioSongs.add(song)
                    } else {
                        prunedIds.add(song.id)
                    }
                }
                if (prunedIds.isNotEmpty()) {
                    prunedIds.chunked(UPSERT_CHUNK_SIZE).forEach { chunk ->
                        libraryDao.deleteSongsByIdsSync(chunk)
                    }
                    LibraryContentUriCache.removeIds(prunedIds)
                    notifyLibraryChanged()
                }
                LibraryContentUriCache.putAll(audioSongs)
            }
        }
    }

    private fun loadExcludedDirsLowercase(): Set<String> {
        return inclExclDao.blackListPaths()
            .mapNotNull { entity ->
                normalizeFolderPath(entity.path)
                    .takeIf { it.isNotEmpty() }
                    ?.lowercase(Locale.ROOT)
            }
            .toHashSet()
    }

    fun warmCachesAsync() {
        backgroundScope.launch {
            warmUriCache()
        }
    }

    fun triggerDebouncedIncrementalScan(
        minIntervalMs: Long = FOREGROUND_RESCAN_INTERVAL_MS
    ) {
        val state = _scanState.value
        val nowMs = System.currentTimeMillis()
        if (!shouldRunIncrementalScan(state.isScanning, state.lastScanCompletedAt, nowMs, minIntervalMs)) {
            return
        }
        backgroundScope.launch {
            runCatching {
                if (hasAccessibleFolders()) {
                    scanLibrary(forceFullRescan = false)
                }
            }.onFailure { t ->
                Log.w(TAG, "Background incremental library scan failed: ${t.message}")
            }
        }
    }

    fun notifyLibraryChanged() {
        _libraryChanges.tryEmit(Unit)
        mediaEventBus.postEvent(MediaEvent.MediaContentChanged)
    }

    private fun traverseDirectory(
        treeUri: Uri,
        treeUriString: String,
        dirDocId: String,
        currentVirtualPath: String,
        excludedDirsLowercase: Set<String>,
        out: MutableList<DiscoveredAudioFile>
    ) {
        if (isPathExcluded(currentVirtualPath, excludedDirsLowercase)) return

        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, dirDocId)
        val subDirs = mutableListOf<Pair<String, String>>()
        val audioEntries = mutableListOf<RawDocumentEntry>()
        val lyricsEntries = mutableListOf<Pair<String, String>>()
        var bestCoverUri: String? = null
        var bestCoverPriority = Int.MAX_VALUE
        var hasNoMedia = false

        try {
            contentResolver.query(childrenUri, DOCUMENT_PROJECTION, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                while (cursor.moveToNext()) {
                    val docId = if (idIdx >= 0) cursor.getString(idIdx) else null
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                    if (docId.isNullOrEmpty() || name.isNullOrEmpty()) continue

                    if (name.equals(".nomedia", ignoreCase = true)) {
                        hasNoMedia = true
                        break
                    }
                    if (name.startsWith(".")) continue

                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                    val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
                    val modMs = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else 0L

                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        val childPath = "${currentVirtualPath.trimEnd('/')}/$name"
                        if (!isPathExcluded(childPath, excludedDirsLowercase)) {
                            subDirs.add(docId to childPath)
                        }
                    } else {
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId).toString()
                        val coverPriority = LibraryIdGenerator.coverArtPriority(name)
                        if (coverPriority in 0 until bestCoverPriority) {
                            bestCoverPriority = coverPriority
                            bestCoverUri = docUri
                        } else if (LibraryIdGenerator.isLyricsFile(name)) {
                            lyricsEntries.add(name to docUri)
                        } else if (LibraryIdGenerator.isAudioFile(name, mime)) {
                            audioEntries.add(
                                RawDocumentEntry(
                                    contentUri = docUri,
                                    displayName = name,
                                    mimeType = mime,
                                    size = size,
                                    lastModifiedSeconds = modMs / 1000L
                                )
                            )
                        }
                    }
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to list directory $currentVirtualPath ($dirDocId)", t)
            return
        }

        if (hasNoMedia) return

        val normalizedFolder = currentVirtualPath.trimEnd('/')
        for (audio in audioEntries) {
            out.add(
                DiscoveredAudioFile(
                    treeUri = treeUriString,
                    contentUri = audio.contentUri,
                    folderPath = normalizedFolder,
                    displayName = audio.displayName,
                    mimeType = audio.mimeType,
                    size = audio.size,
                    lastModifiedSeconds = audio.lastModifiedSeconds,
                    folderArtUri = bestCoverUri,
                    siblingLyricsFiles = lyricsEntries
                )
            )
        }

        for ((subDocId, subPath) in subDirs) {
            traverseDirectory(
                treeUri = treeUri,
                treeUriString = treeUriString,
                dirDocId = subDocId,
                currentVirtualPath = subPath,
                excludedDirsLowercase = excludedDirsLowercase,
                out = out
            )
        }
    }

    private fun scanDirectFileFolder(
        folder: LibraryFolderEntity,
        excludedDirsLowercase: Set<String>,
        out: MutableList<DiscoveredAudioFile>
    ) {
        val rootPath = folder.displayPath.trimEnd('/')
        if (rootPath.isEmpty()) return
        if (isPathExcluded(rootPath, excludedDirsLowercase)) return

        val noMediaDirs = HashSet<String>()
        val folderCoverArt = HashMap<String, String>()
        val folderLyrics = HashMap<String, MutableList<Pair<String, String>>>()
        val directAudioFiles = mutableListOf<File>()

        runCatching {
            val rootDir = File(rootPath)
            if (rootDir.exists() && rootDir.isDirectory) {
                collectDirectDirectoryInfo(
                    dir = rootDir,
                    excludedDirsLowercase = excludedDirsLowercase,
                    noMediaDirs = noMediaDirs,
                    folderCoverArt = folderCoverArt,
                    folderLyrics = folderLyrics,
                    directAudioFiles = directAudioFiles
                )
            }
        }.onFailure { t ->
            Log.w(TAG, "Direct filesystem walk failed for $rootPath: ${t.message}")
        }

        val mediaStorePaths = HashSet<String>()
        val selection = "${MediaStore.Audio.Media.DATA} LIKE ? ESCAPE '\\'"
        val selectionArgs = arrayOf("${escapeSqlLikePattern(rootPath)}/%")

        try {
            contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                MEDIASTORE_AUDIO_PROJECTION,
                selection,
                selectionArgs,
                null
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
                val dataIdx = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                val nameIdx = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                val sizeIdx = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
                val modIdx = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_MODIFIED)

                while (cursor.moveToNext()) {
                    val id = if (idIdx >= 0 && !cursor.isNull(idIdx)) cursor.getLong(idIdx) else continue
                    val dataPath = if (dataIdx >= 0) cursor.getString(dataIdx) else null
                    if (dataPath.isNullOrBlank()) continue

                    val parentPath = dataPath.substringBeforeLast('/', rootPath).trimEnd('/')
                    val displayName = (if (nameIdx >= 0) cursor.getString(nameIdx) else null)
                        ?.takeIf { it.isNotBlank() }
                        ?: dataPath.substringAfterLast('/')
                    if (displayName.isBlank() || displayName.startsWith(".")) continue
                    if (hasHiddenPathSegment(dataPath, rootPath)) continue
                    if (isPathUnderNoMedia(parentPath, noMediaDirs)) continue
                    if (isPathExcluded(parentPath, excludedDirsLowercase)) continue

                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                    if (!LibraryIdGenerator.isAudioFile(displayName, mime)) continue

                    val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
                    val modSeconds = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else 0L
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    ).toString()

                    val folderKey = parentPath.lowercase(Locale.ROOT)
                    mediaStorePaths.add(normalizedVirtualPath(parentPath, displayName))
                    out.add(
                        DiscoveredAudioFile(
                            treeUri = folder.treeUri,
                            contentUri = contentUri,
                            folderPath = parentPath,
                            displayName = displayName,
                            mimeType = mime,
                            size = size,
                            lastModifiedSeconds = modSeconds,
                            folderArtUri = folderCoverArt[folderKey],
                            siblingLyricsFiles = folderLyrics[folderKey].orEmpty()
                        )
                    )
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to query MediaStore audio under $rootPath", t)
        }

        // Also include any audio files directly readable from disk that MediaStore didn't index
        // (e.g., uncommon container formats such as .dsf, .ape, .wv, .mka, .aiff).
        for (file in directAudioFiles) {
            val parentPath = file.parent?.trimEnd('/') ?: rootPath
            if (isPathExcluded(parentPath, excludedDirsLowercase)) continue
            val displayName = file.name
            val virtualKey = normalizedVirtualPath(parentPath, displayName)
            if (virtualKey in mediaStorePaths) continue
            if (!file.canRead()) continue

            val folderKey = parentPath.lowercase(Locale.ROOT)
            out.add(
                DiscoveredAudioFile(
                    treeUri = folder.treeUri,
                    contentUri = Uri.fromFile(file).toString(),
                    folderPath = parentPath,
                    displayName = displayName,
                    mimeType = null,
                    size = file.length(),
                    lastModifiedSeconds = file.lastModified() / 1000L,
                    folderArtUri = folderCoverArt[folderKey],
                    siblingLyricsFiles = folderLyrics[folderKey].orEmpty()
                )
            )
        }
    }

    private fun collectDirectDirectoryInfo(
        dir: File,
        excludedDirsLowercase: Set<String>,
        noMediaDirs: MutableSet<String>,
        folderCoverArt: MutableMap<String, String>,
        folderLyrics: MutableMap<String, MutableList<Pair<String, String>>>,
        directAudioFiles: MutableList<File>
    ) {
        val dirPath = dir.absolutePath.trimEnd('/')
        if (isPathExcluded(dirPath, excludedDirsLowercase)) return
        val children = dir.listFiles() ?: return
        if (children.any { it.isFile && it.name.equals(".nomedia", ignoreCase = true) }) {
            noMediaDirs.add(dirPath.lowercase(Locale.ROOT))
            return
        }

        val subDirs = mutableListOf<File>()
        val lyrics = mutableListOf<Pair<String, String>>()
        var bestCoverUri: String? = null
        var bestCoverPriority = Int.MAX_VALUE

        for (child in children) {
            val name = child.name
            if (name.startsWith(".")) continue
            if (child.isDirectory) {
                if (!isPathExcluded(child.absolutePath, excludedDirsLowercase)) {
                    subDirs.add(child)
                }
            } else if (child.isFile) {
                val fileUri = Uri.fromFile(child).toString()
                val coverPriority = LibraryIdGenerator.coverArtPriority(name)
                if (coverPriority in 0 until bestCoverPriority) {
                    bestCoverPriority = coverPriority
                    bestCoverUri = fileUri
                } else if (LibraryIdGenerator.isLyricsFile(name)) {
                    lyrics.add(name to fileUri)
                } else if (LibraryIdGenerator.isAudioFile(name, null)) {
                    directAudioFiles.add(child)
                }
            }
        }

        val dirKey = dirPath.lowercase(Locale.ROOT)
        if (bestCoverUri != null) {
            folderCoverArt[dirKey] = bestCoverUri
        }
        if (lyrics.isNotEmpty()) {
            folderLyrics[dirKey] = lyrics
        }

        for (subDir in subDirs) {
            collectDirectDirectoryInfo(
                dir = subDir,
                excludedDirsLowercase = excludedDirsLowercase,
                noMediaDirs = noMediaDirs,
                folderCoverArt = folderCoverArt,
                folderLyrics = folderLyrics,
                directAudioFiles = directAudioFiles
            )
        }
    }

    private fun querySingleDocument(uri: Uri): RawDocumentEntry? {
        if (uri.scheme.equals("file", ignoreCase = true)) {
            val path = uri.path ?: return null
            val file = File(path)
            if (!file.exists()) return null
            return RawDocumentEntry(
                contentUri = uri.toString(),
                displayName = file.name,
                mimeType = null,
                size = file.length(),
                lastModifiedSeconds = file.lastModified() / 1000L
            )
        }
        if (uri.authority == MediaStore.AUTHORITY) {
            return runCatching {
                contentResolver.query(uri, MEDIASTORE_SINGLE_PROJECTION, null, null, null)?.use { cursor ->
                    if (!cursor.moveToFirst()) return@use null
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    val mimeIdx = cursor.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
                    val modIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                    val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                    val modSeconds = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else 0L
                    RawDocumentEntry(
                        contentUri = uri.toString(),
                        displayName = name ?: uri.lastPathSegment.orEmpty(),
                        mimeType = mime,
                        size = size,
                        lastModifiedSeconds = modSeconds
                    )
                }
            }.getOrNull()
        }
        return runCatching {
            contentResolver.query(uri, DOCUMENT_PROJECTION, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
                val modMs = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else 0L
                RawDocumentEntry(
                    contentUri = uri.toString(),
                    displayName = name ?: uri.lastPathSegment.orEmpty(),
                    mimeType = mime,
                    size = size,
                    lastModifiedSeconds = modMs / 1000L
                )
            }
        }.getOrNull()
    }

    private fun extractSongEntity(
        file: DiscoveredAudioFile,
        dateAddedSeconds: Long
    ): IndexedSongEntity? {
        val uri = file.contentUri.toUri()
        var title: String? = null
        var artist: String? = null
        var album: String? = null
        var albumArtist: String? = null
        var genre: String? = null
        var trackTag: String? = null
        var discTag: String? = null
        var yearTag: String? = null
        var durationMs = 0L
        var bitrate = 0
        var sampleRate = 0
        var channels = 0

        try {
            contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                val metadata = TagLib.getMetadata(pfd.dup().detachFd(), readPictures = false)
                val props = TagLib.getAudioProperties(pfd.dup().detachFd())
                val map = metadata?.propertyMap

                if (map != null) {
                    val ciMap = map.entries.associate { (k, v) -> k.uppercase() to v }
                    fun firstValue(vararg keys: String): String? {
                        for (key in keys) {
                            val value = ciMap[key]?.firstOrNull()?.trim()
                            if (!value.isNullOrEmpty()) return value
                        }
                        return null
                    }

                    title = firstValue(MetadataReader.TITLE)
                    artist = ciMap[MetadataReader.ARTIST]?.filter { it.isNotBlank() }?.joinToString("; ")
                        ?.trim()?.takeIf { it.isNotEmpty() }
                    album = firstValue(MetadataReader.ALBUM)
                    albumArtist = firstValue(MetadataReader.ALBUM_ARTIST, "ALBUM ARTIST", "BAND")
                    genre = ciMap[MetadataReader.GENRE]
                        ?.let { normalizeGenreValues(it.asIterable()) }
                        ?.takeIf { it.isNotEmpty() }
                        ?.joinToString("; ")
                    trackTag = firstValue(MetadataReader.TRACK_NUMBER, "TRACK")
                    discTag = firstValue(MetadataReader.DISC_NUMBER, "DISC", "PART_NUMBER")
                    yearTag = firstValue(
                        MetadataReader.YEAR,
                        "YEAR",
                        "ORIGINALDATE",
                        "ORIGINALYEAR",
                        "RELEASEDATE"
                    )
                }
                if (props != null) {
                    durationMs = props.length.toLong().coerceAtLeast(0L)
                    bitrate = props.bitrate.coerceAtLeast(0)
                    sampleRate = props.sampleRate.coerceAtLeast(0)
                    channels = props.channels.coerceAtLeast(0)
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "TagLib failed for ${file.displayName}: ${t.message}")
        }

        // Fallback to MediaMetadataRetriever if TagLib couldn't read duration, audio properties, or basic tags
        if (durationMs <= 0L || sampleRate <= 0 || (title == null && artist == null && album == null)) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                if (durationMs <= 0L) {
                    durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull() ?: 0L
                }
                if (title == null) {
                    title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                        ?.trim()?.takeIf { it.isNotEmpty() }
                }
                if (artist == null) {
                    artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                        ?.trim()?.takeIf { it.isNotEmpty() }
                }
                if (album == null) {
                    album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                        ?.trim()?.takeIf { it.isNotEmpty() }
                }
                if (albumArtist == null) {
                    albumArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
                        ?.trim()?.takeIf { it.isNotEmpty() }
                }
                if (genre == null) {
                    genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                        ?.splitGenreNames()
                        ?.takeIf { it.isNotEmpty() }
                        ?.joinToString("; ")
                }
                if (trackTag == null) {
                    trackTag = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                }
                if (discTag == null) {
                    discTag = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DISC_NUMBER)
                }
                if (yearTag == null) {
                    yearTag = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)
                }
                if (bitrate <= 0) {
                    val bps = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull() ?: 0
                    bitrate = bps / 1000
                }
                if (sampleRate <= 0) {
                    sampleRate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
                        ?.toIntOrNull()?.coerceAtLeast(0) ?: 0
                }
            } catch (t: Throwable) {
                Log.w(TAG, "MediaMetadataRetriever fallback failed for ${file.displayName}: ${t.message}")
            } finally {
                runCatching { retriever.release() }
            }
        }

        val resolvedTitle = title ?: file.displayName.substringBeforeLast('.').ifBlank { file.displayName }
        val resolvedArtist = artist ?: Artist.UNKNOWN
        val resolvedAlbum = album ?: file.folderPath.substringAfterLast('/').ifBlank { Album.UNKNOWN_ALBUM_DISPLAY_NAME }
        val resolvedTrackNumber = LibraryIdGenerator.parseTrackNumber(trackTag, discTag)
        val resolvedYear = LibraryIdGenerator.parseYear(yearTag)
        val resolvedDuration = if (durationMs <= 0L) 1000L else durationMs
        val resolvedMimeType = AudioFormatSupport.inferMimeType(file.displayName, file.mimeType)

        val virtualDataPath = "${file.folderPath}/${file.displayName}"
        val songId = LibraryIdGenerator.songId(file.contentUri)
        val albumDisambiguator = albumArtist?.takeIf { it.isNotBlank() } ?: file.folderPath
        val albumId = LibraryIdGenerator.albumId(resolvedAlbum, albumDisambiguator)
        val artistId = LibraryIdGenerator.artistId(resolvedArtist)
        val primaryGenre = genre?.splitGenreNames()?.firstOrNull()
        val genreId = LibraryIdGenerator.genreId(primaryGenre)
        val lyricsFileUri = LibraryIdGenerator.findMatchingLyricsUri(
            audioFileName = file.displayName,
            artistName = resolvedArtist,
            title = resolvedTitle,
            siblingLyricsFiles = file.siblingLyricsFiles
        )

        return IndexedSongEntity(
            id = songId,
            contentUri = file.contentUri,
            treeUri = file.treeUri,
            folderPath = file.folderPath,
            data = virtualDataPath,
            fileName = file.displayName,
            title = resolvedTitle,
            trackNumber = resolvedTrackNumber,
            year = resolvedYear,
            size = file.size,
            duration = resolvedDuration,
            dateAdded = dateAddedSeconds,
            dateModified = file.lastModifiedSeconds,
            albumId = albumId,
            albumName = resolvedAlbum,
            artistId = artistId,
            artistName = resolvedArtist,
            albumArtistName = albumArtist,
            genreId = genreId,
            genreName = genre,
            folderArtUri = file.folderArtUri,
            lyricsFileUri = lyricsFileUri,
            mimeType = resolvedMimeType,
            bitrate = bitrate,
            sampleRate = sampleRate,
            channels = channels
        )
    }

    private data class RawDocumentEntry(
        val contentUri: String,
        val displayName: String,
        val mimeType: String?,
        val size: Long,
        val lastModifiedSeconds: Long
    )

    internal data class DiscoveredAudioFile(
        val treeUri: String,
        val contentUri: String,
        val folderPath: String,
        val displayName: String,
        val mimeType: String?,
        val size: Long,
        val lastModifiedSeconds: Long,
        val folderArtUri: String?,
        val siblingLyricsFiles: List<Pair<String, String>>
    )

    companion object {
        private const val TAG = "CustomLibraryScanner"
        private const val PREFS_NAME = "custom_library_scanner"
        private const val KEY_DEFAULT_MUSIC_FOLDER_INITIALIZED = "default_music_folder_initialized"
        private const val KEY_CACHED_FOLDER_URIS = "cached_folder_uris"
        private const val SCAN_PARALLELISM = 4
        private const val UPSERT_CHUNK_SIZE = 500
        internal const val FOREGROUND_RESCAN_INTERVAL_MS = 60_000L

        internal fun shouldRunIncrementalScan(
            isScanning: Boolean,
            lastScanCompletedAtMs: Long,
            nowMs: Long,
            minIntervalMs: Long = FOREGROUND_RESCAN_INTERVAL_MS
        ): Boolean {
            if (isScanning) return false
            if (lastScanCompletedAtMs <= 0L) return true
            return (nowMs - lastScanCompletedAtMs) >= minIntervalMs
        }

        private val DOCUMENT_PROJECTION = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )

        private val SUBFOLDER_PROJECTION = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )

        private val MEDIASTORE_AUDIO_PROJECTION = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_MODIFIED
        )

        private val MEDIASTORE_SINGLE_PROJECTION = arrayOf(
            OpenableColumns.DISPLAY_NAME,
            OpenableColumns.SIZE,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.DATE_MODIFIED
        )

        fun isDirectFileFolderUri(uri: String): Boolean {
            return uri.startsWith("file://", ignoreCase = true)
        }

        internal fun isFolderUriAccessible(
            folderUri: String,
            persistedUris: Set<String>,
            hasReadAudioPermission: Boolean
        ): Boolean {
            return if (isDirectFileFolderUri(folderUri)) {
                hasReadAudioPermission
            } else {
                folderUri in persistedUris
            }
        }

        internal fun escapeSqlLikePattern(value: String): String {
            return buildString(value.length) {
                for (ch in value) {
                    if (ch == '\\' || ch == '%' || ch == '_') {
                        append('\\')
                    }
                    append(ch)
                }
            }
        }

        fun normalizeFolderPath(path: String): String {
            val trimmed = path.trim().replace('\\', '/')
            if (trimmed.isEmpty()) return ""
            return if (trimmed == "/") "/" else trimmed.trimEnd('/')
        }

        internal fun pathsMatchIgnoreCase(first: String, second: String): Boolean {
            return normalizeFolderPath(first).equals(normalizeFolderPath(second), ignoreCase = true)
        }

        internal fun normalizedVirtualPath(folderPath: String, displayName: String): String {
            return "${normalizeFolderPath(folderPath)}/$displayName".lowercase(Locale.ROOT)
        }

        internal fun isPathUnderNoMedia(folderPath: String, noMediaDirsLowercase: Set<String>): Boolean {
            if (noMediaDirsLowercase.isEmpty()) return false
            val normalized = normalizeFolderPath(folderPath).lowercase(Locale.ROOT)
            return noMediaDirsLowercase.any { noMediaDir ->
                normalized == noMediaDir || normalized.startsWith("$noMediaDir/")
            }
        }

        fun isPathExcluded(folderPath: String, excludedPathsLowercase: Set<String>): Boolean {
            if (excludedPathsLowercase.isEmpty()) return false
            val normalized = normalizeFolderPath(folderPath).lowercase(Locale.ROOT)
            if (normalized.isEmpty()) return false
            return excludedPathsLowercase.any { excluded ->
                normalized == excluded || normalized.startsWith("$excluded/")
            }
        }

        internal fun isSubfolderOfAny(
            candidatePath: String,
            parentPaths: Collection<String>
        ): Boolean {
            val normalizedCandidate = normalizeFolderPath(candidatePath).lowercase(Locale.ROOT)
            if (normalizedCandidate.isEmpty()) return false
            return parentPaths.any { parent ->
                val normalizedParent = normalizeFolderPath(parent).lowercase(Locale.ROOT)
                normalizedParent.isNotEmpty() && normalizedCandidate.startsWith("$normalizedParent/")
            }
        }

        internal fun extractImmediateChildSubfolderName(
            candidatePath: String,
            parentPath: String
        ): String? {
            val normalizedParent = normalizeFolderPath(parentPath)
            val normalizedCandidate = normalizeFolderPath(candidatePath)
            if (normalizedParent.isEmpty() || normalizedCandidate.isEmpty()) return null
            val prefix = "$normalizedParent/"
            if (!normalizedCandidate.startsWith(prefix, ignoreCase = true)) return null
            val relative = normalizedCandidate.substring(prefix.length)
            if (relative.isEmpty()) return null
            val firstSegment = relative.substringBefore('/')
            if (firstSegment.isEmpty() || firstSegment.startsWith(".")) return null
            return firstSegment
        }

        internal fun resolveExcludedSongIds(
            existingSongs: List<IndexedSongEntity>,
            excludedPathsLowercase: Set<String>
        ): List<Long> {
            if (excludedPathsLowercase.isEmpty()) return emptyList()
            return existingSongs
                .filter { song -> isPathExcluded(song.folderPath, excludedPathsLowercase) }
                .map { it.id }
        }

        internal fun hasHiddenPathSegment(filePath: String, rootPath: String): Boolean {
            val normalizedRoot = rootPath.trimEnd('/')
            val relative = if (filePath.startsWith("$normalizedRoot/", ignoreCase = true)) {
                filePath.substring(normalizedRoot.length + 1)
            } else {
                filePath
            }
            return relative.split('/').any { segment -> segment.startsWith(".") }
        }

        internal fun resolveSongIdsToPrune(
            existingSongs: List<IndexedSongEntity>,
            seenUris: Set<String>,
            activeTreeUris: Set<String>,
            scannedTreeUris: Set<String>,
            excludedPathsLowercase: Set<String> = emptySet()
        ): List<Long> {
            return existingSongs
                .filter { song ->
                    !song.isSupportedAudioFile() ||
                        isPathExcluded(song.folderPath, excludedPathsLowercase) ||
                        (song.contentUri !in seenUris &&
                            (song.treeUri !in activeTreeUris || song.treeUri in scannedTreeUris))
                }
                .map { it.id }
        }

        internal fun deduplicateDiscoveredFiles(
            files: List<DiscoveredAudioFile>
        ): List<DiscoveredAudioFile> {
            val seenUris = HashSet<String>(files.size)
            val seenPaths = HashSet<String>(files.size)
            val result = ArrayList<DiscoveredAudioFile>(files.size)
            for (file in files) {
                val pathKey = normalizedVirtualPath(file.folderPath, file.displayName)
                if (seenUris.add(file.contentUri) && seenPaths.add(pathKey)) {
                    result.add(file)
                }
            }
            return result
        }
    }
}
