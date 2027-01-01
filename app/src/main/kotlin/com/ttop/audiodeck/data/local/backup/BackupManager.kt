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

package com.ttop.audiodeck.data.local.backup

import android.annotation.SuppressLint
import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.util.Log
import androidx.collection.LruCache
import androidx.core.content.edit
import androidx.core.content.pm.PackageInfoCompat
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.documentfile.provider.DocumentFile
import com.ttop.audiodeck.coil.CustomArtistImageManager
import com.ttop.audiodeck.core.appwidgets.config.WidgetConfigStore
import com.ttop.audiodeck.data.local.room.LyricsDao
import com.ttop.audiodeck.data.local.room.LyricsEntity
import com.ttop.audiodeck.data.local.room.PlayCountDao
import com.ttop.audiodeck.data.local.room.PlaylistEntity
import com.ttop.audiodeck.data.mapper.toPlayCount
import com.ttop.audiodeck.data.mapper.toSongEntity
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.repository.RealSongRepository
import com.ttop.audiodeck.data.repository.Repository
import com.ttop.audiodeck.extensions.files.belongsTo
import com.ttop.audiodeck.extensions.files.getFileProviderUri
import com.ttop.audiodeck.extensions.files.getFormattedFileName
import com.ttop.audiodeck.extensions.utilities.sanitize
import com.ttop.audiodeck.playback.PersistentStorage
import com.ttop.audiodeck.playback.equalizer.EqualizerManager
import com.ttop.audiodeck.playback.equalizer.eqDataStore
import com.ttop.audiodeck.util.FileTypeVerifier
import com.ttop.audiodeck.util.FileUtil
import com.ttop.audiodeck.util.m3u.M3UWriter
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.koin.core.component.get
import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlin.collections.iterator

class BackupManager(
    private val context: Context,
    private val repository: Repository,
    private val playCountDao: PlayCountDao,
    private val lyricsDao: LyricsDao,
    private val customArtistImageManager: CustomArtistImageManager
) : BackupComponent() {

    companion object {
        private const val TAG = "BackupManager"
        private const val APPEND_EXTENSION = ".$BACKUP_EXTENSION"

        // Storage access grants and SAF tree URIs are device-local; preserve them on restore.
        private const val STORAGE_GRANT_PREFIX = "saf_trees_"

        // Hardware effect availability flags are device-specific; preserve them on restore
        // and re-probe hardware via EqualizerManager.initializeEqualizer().
        private val DEVICE_LOCAL_EQUALIZER_KEYS = setOf(
            EqualizerManager.Keys.EQ_INITIALIZED.name,
            EqualizerManager.Keys.EQ_SUPPORTED.name,
            EqualizerManager.Keys.VIRTUALIZER_SUPPORTED.name,
            EqualizerManager.Keys.BASS_BOOST_SUPPORTED.name,
            EqualizerManager.Keys.LOUDNESS_SUPPORTED.name
        )

        internal fun isDeviceLocalStorageKey(key: String): Boolean {
            return key == BackupDirectoryHelper.BACKUP_DIRECTORY_KEY ||
                key.startsWith(STORAGE_GRANT_PREFIX)
        }

        internal fun isDeviceLocalEqualizerKey(key: String): Boolean {
            return key in DEVICE_LOCAL_EQUALIZER_KEYS
        }
    }

    private val backupFiles = object : LruCache<Uri, File>(10) {
        override fun entryRemoved(evicted: Boolean, key: Uri, oldValue: File, newValue: File?) {
            super.entryRemoved(evicted, key, oldValue, newValue)
            oldValue.takeIf { it.exists() }?.delete()
        }
    }

    private val json = Json {
        ignoreUnknownKeys = true
    }

    suspend fun createBackup(
        backupDirectory: Uri,
        enteredName: String,
        contents: List<BackupContent>
    ) = withContext(IO) {
        if (backupDirectory == Uri.EMPTY || contents.isEmpty())
            return@withContext false

        val directory = DocumentFile.fromTreeUri(context, backupDirectory)
            ?: return@withContext false

        val fileName = enteredName.trim { it.isWhitespace() || it == '.' }
            .sanitize().ifEmpty { getFormattedFileName("Backup", BACKUP_EXTENSION) }
            .let { if (it.endsWith(APPEND_EXTENSION)) it else "$it$APPEND_EXTENSION" }

        val file = try {
            directory.createFile(BACKUP_MIME_TYPE, fileName)
        } catch (e: Exception) {
            Log.e(TAG, "Error creating backup file", e)
            null
        } ?: return@withContext false

        val tempDir = File(context.cacheDir, "/backup_${System.currentTimeMillis()}/")
        var success = false
        try {
            if (tempDir.mkdirs()) {
                val backedUpContents = mutableListOf<BackupContent>()
                val zipItems = mutableListOf<ZipItem>()

                // Preferences
                if (contents.contains(BackupContent.Settings)) {
                    val mainPreferences = setOf(
                        "${context.packageName}_preferences",
                        PersistentStorage.PREFERENCE_NAME,
                        WidgetConfigStore.PREFERENCES_NAME
                    )
                    zipItems.add(
                        createSettingsContent(
                            preferences = mainPreferences,
                            settingsName = MAIN_SETTINGS_NAME
                        )
                    )
                    backedUpContents.add(BackupContent.Settings)
                }

                // Equalizer & Per-Device Audio Profiles
                if (contents.contains(BackupContent.Equalizer)) {
                    if (zipItems.addNotNull(createEqualizerContent())) {
                        backedUpContents.add(BackupContent.Equalizer)
                    }
                }

                // Lyrics
                if (contents.contains(BackupContent.Lyrics)) {
                    if (zipItems.addNotNull(createLyricsContent())) {
                        backedUpContents.add(BackupContent.Lyrics)
                    }
                }

                // Custom Artist Images
                if (contents.contains(BackupContent.ArtistImages)) {
                    if (zipItems.addAll(createCustomArtistImagesContent())) {
                        backedUpContents.add(BackupContent.ArtistImages)
                    }
                }

                // Playlists
                if (contents.contains(BackupContent.Playlists)) {
                    if (zipItems.addAll(createPlaylistsContent(tempDir))) {
                        backedUpContents.add(BackupContent.Playlists)
                    }
                }

                // Play info
                if (contents.contains(BackupContent.PlayInfo)) {
                    if (zipItems.addNotNull(createPlayInfoContent())) {
                        backedUpContents.add(BackupContent.PlayInfo)
                    }
                }

                // Metadata (only the contents actually written to the backup)
                val metadata = createMetadata(backedUpContents.sortedBy { it.ordinal })
                    ?: throw IllegalStateException("Cannot create necessary metadata")
                zipItems.add(0, metadata)

                // Create backup zip file
                if (zipItems.isNotEmpty()) {
                    success = context.contentResolver.openOutputStream(file.uri)
                        ?.use { createZipFile(zipItems, it) } ?: false
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error creating backup", e)
        } finally {
            tempDir.deleteRecursively()
            if (!success) {
                runCatching { file.delete() }
            }
        }
        return@withContext success
    }

    suspend fun restoreBackup(source: Uri, contents: List<BackupContent>) = withContext(IO) {
        context.contentResolver.openBackupZipFile(
            backupUri = source,
            onZipFile = { zipFile ->
                val metadataEntry = zipFile.getEntry("metadata.json")
                if (metadataEntry == null) {
                    restoreLegacyBackup(contents, zipFile, FIRST_BACKUP_VERSION, LEGACY_DB_VERSION)
                } else {
                    val metadata = zipFile.getInputStream(metadataEntry).use { metadataInput ->
                        json.decodeFromString<BackupMetadata>(
                            metadataInput.reader().use { reader -> reader.readText() }
                        )
                    }
                    if (metadata.backupVersion == CURRENT_BACKUP_VERSION) {
                        restoreBackupWithMetadata(metadata, contents, zipFile)
                    } else if (metadata.backupVersion < CURRENT_BACKUP_VERSION) {
                        restoreLegacyBackup(contents, zipFile, metadata.backupVersion, metadata.databaseVersion)
                    } else {
                        throw IllegalStateException("Unsupported backup version")
                    }
                }
            },
            onError = {
                Log.e(TAG, "Error restoring backup", it)
                false
            }
        )
    }

    suspend fun isBackupDirectoryAccessible(directoryUri: Uri): Boolean = withContext(IO) {
        BackupDirectoryHelper.isBackupDirectoryAccessible(context, directoryUri)
    }

    suspend fun getBackupsInDirectory(directoryUri: Uri): List<BackupFile> = withContext(IO) {
        val documentId = DocumentsContract.getTreeDocumentId(directoryUri)
        val childUri = DocumentsContract.buildChildDocumentsUriUsingTree(directoryUri, documentId)
        context.contentResolver.query(
            childUri,
            arrayOf(
                Document.COLUMN_DOCUMENT_ID,
                Document.COLUMN_DISPLAY_NAME,
                Document.COLUMN_LAST_MODIFIED,
                Document.COLUMN_SIZE
            ),
            "${Document.COLUMN_MIME_TYPE} != ?",
            arrayOf(Document.MIME_TYPE_DIR),
            null
        )?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(Document.COLUMN_DISPLAY_NAME)
            val docIdIdx = cursor.getColumnIndex(Document.COLUMN_DOCUMENT_ID)
            val lastModIdx = cursor.getColumnIndex(Document.COLUMN_LAST_MODIFIED)
            val sizeIdx = cursor.getColumnIndex(Document.COLUMN_SIZE)
            if (nameIdx < 0 || docIdIdx < 0) return@use emptyList()

            buildList {
                if (cursor.moveToFirst()) do {
                    val name = if (cursor.isNull(nameIdx)) null else cursor.getString(nameIdx)
                    if (name.isNullOrBlank()) continue
                    val extension = name.substringAfterLast('.', "").lowercase()
                    if (extension == BACKUP_EXTENSION) {
                        val docId = if (cursor.isNull(docIdIdx)) null else cursor.getString(docIdIdx)
                        if (docId.isNullOrBlank()) continue
                        val lastModified = if (lastModIdx < 0 || cursor.isNull(lastModIdx)) 0L else cursor.getLong(lastModIdx)
                        val size = if (sizeIdx < 0 || cursor.isNull(sizeIdx)) 0L else cursor.getLong(sizeIdx)
                        val uri = DocumentsContract.buildDocumentUriUsingTree(directoryUri, docId)
                        add(
                            BackupFile(
                                name = name.substringBeforeLast('.'),
                                uri = uri,
                                size = size,
                                lastModified = lastModified
                            )
                        )
                    }
                } while (cursor.moveToNext())

                sortByDescending { it.lastModified }
            }
        } ?: emptyList()
    }

    suspend fun getBackupFileInfo(backupUri: Uri): BackupFileWithMetadata? {
        return context.contentResolver.openBackupZipFile(
            backupUri = backupUri,
            onZipFile = { zipFile ->
                val metadataEntry = zipFile.getEntry("metadata.json")
                if (metadataEntry == null) {
                    BackupFileWithMetadata(backupUri, BackupMetadata(FIRST_BACKUP_VERSION, LEGACY_DB_VERSION))
                } else {
                    val metadata = zipFile.getInputStream(metadataEntry).use { metadataInput ->
                        json.decodeFromString<BackupMetadata>(
                            metadataInput.reader().use { reader -> reader.readText() }
                        )
                    }
                    BackupFileWithMetadata(backupUri, metadata)
                }
            },
            onError = {
                Log.e(TAG, "Error getting backup file info", it)
                null
            }
        )
    }

    suspend fun createShareUriForBackup(backupUri: Uri): Uri? = withContext(IO) {
        try {
            val documentFile = DocumentFile.fromSingleUri(context, backupUri)
                ?: return@withContext null

            val fileName = documentFile.name?.sanitize() ?: "backup.$BACKUP_EXTENSION"
            val shareDir = File(context.externalCacheDir, "backups")
            if (!shareDir.exists()) shareDir.mkdirs()

            val destFile = File(shareDir, fileName)
            if (destFile.belongsTo(shareDir)) {
                val copied = context.contentResolver.openInputStream(backupUri)?.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                    true
                } ?: false
                if (copied) destFile.getFileProviderUri(context) else null
            } else null
        } catch (e: Exception) {
            Log.e(TAG, "Error creating share Uri for backup", e)
            null
        }
    }

    suspend fun deleteBackup(backupUri: Uri): Boolean = withContext(IO) {
        try {
            DocumentsContract.deleteDocument(context.contentResolver, backupUri)
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting backup", e)
            false
        }
    }

    private suspend fun createZipFile(
        items: List<ZipItem>,
        output: OutputStream
    ) = withContext(IO) {
        try {
            ZipOutputStream(output.buffered()).use { out ->
                for ((zipPath, filePath, fileContent) in items) {
                    if (filePath != null) {
                        val itemFile = File(filePath)
                        if (itemFile.isFile) {
                            val entry = ZipEntry(zipPath)
                            out.putNextEntry(entry)
                            itemFile.inputStream().buffered().use { origin ->
                                origin.copyTo(out)
                            }
                            out.closeEntry()
                        }
                    } else if (!fileContent.isNullOrEmpty()) {
                        val entry = ZipEntry(zipPath)
                        out.putNextEntry(entry)
                        out.write(fileContent.toByteArray(Charsets.UTF_8))
                        out.closeEntry()
                    }
                }
            }
            return@withContext true
        } catch (e: Exception) {
            Log.e(TAG, "Error creating backup", e)
            return@withContext false
        }
    }

    private fun createMetadata(contents: List<BackupContent>): ZipItem? {
        val packageInfo = getPackageInfo()
        if (packageInfo != null) {
            val metadata = BackupMetadata(
                backupVersion = CURRENT_BACKUP_VERSION,
                databaseVersion = CURRENT_DB_VERSION,
                appName = packageInfo.packageName,
                appVersionName = packageInfo.versionName,
                appVersionCode = PackageInfoCompat.getLongVersionCode(packageInfo),
                contents = contents
            )
            return ZipItem(
                zipPath = METADATA_NAME,
                fileContent = json.encodeToString(metadata)
            )
        }
        return null
    }

    private fun createSettingsContent(preferences: Set<String>, settingsName: String): ZipItem {
        val prefs = mutableMapOf<String, List<PreferenceContent>>()
        for (preferenceName in preferences) {
            val sharedPrefs = context.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
            val contents = sharedPrefs.all.mapNotNull {
                val typeWithValue = when (val value = it.value) {
                    is String -> PreferenceContent.Type.String to value
                    is Int -> PreferenceContent.Type.Integer to value.toString()
                    is Long -> PreferenceContent.Type.Long to value.toString()
                    is Float -> PreferenceContent.Type.Float to value.toString()
                    is Boolean -> PreferenceContent.Type.Boolean to value.toString()
                    is Set<*> -> PreferenceContent.Type.Set to json.encodeToString(value.map { elem -> elem.toString() })
                    else -> null
                }
                typeWithValue?.let { (type, value) ->
                    PreferenceContent(
                        key = it.key,
                        value = value,
                        type = type
                    )
                }
            }
            if (contents.isNotEmpty()) {
                prefs[preferenceName] = contents
            }
        }
        val backup = PreferenceBackup(prefs)
        val backupJson = json.encodeToString(backup)
        return ZipItem(
            zipPath = SETTINGS_PATH.child(settingsName),
            fileContent = backupJson,
        )
    }

    private suspend fun createEqualizerContent(): ZipItem? {
        val dataStorePrefs = context.eqDataStore.data.first().asMap()
        val contents = dataStorePrefs.mapNotNull { (key, value) ->
            val typeWithValue = when (value) {
                is String -> PreferenceContent.Type.String to value
                is Int -> PreferenceContent.Type.Integer to value.toString()
                is Long -> PreferenceContent.Type.Long to value.toString()
                is Float -> PreferenceContent.Type.Float to value.toString()
                is Boolean -> PreferenceContent.Type.Boolean to value.toString()
                is Set<*> -> PreferenceContent.Type.Set to json.encodeToString(value.map { elem -> elem.toString() })
                else -> null
            }
            typeWithValue?.let { (type, serialized) ->
                PreferenceContent(
                    key = key.name,
                    value = serialized,
                    type = type
                )
            }
        }
        if (contents.isEmpty()) return null
        val backup = PreferenceBackup(mapOf(EQUALIZER_PATH to contents))
        return ZipItem(
            zipPath = EQUALIZER_PATH.child(EQUALIZER_SETTINGS_NAME),
            fileContent = json.encodeToString(backup)
        )
    }

    private suspend fun createLyricsContent(): ZipItem? {
        val allLyrics = lyricsDao.getAllLyrics()
        if (allLyrics.isNotEmpty()) {
            val songRepository = get<RealSongRepository>()
            val pathBySongId = songRepository.songs(allLyrics.map { it.id })
                .associate { it.id to it.data }
            val entries = allLyrics.map { entity ->
                LyricsBackupEntry(
                    id = entity.id,
                    lyrics = entity.lyrics,
                    provider = entity.provider,
                    instrumental = entity.instrumental,
                    offset = entity.offset,
                    path = pathBySongId[entity.id]
                )
            }
            return ZipItem(
                zipPath = LYRICS_PATH.child("lyrics.json"),
                fileContent = json.encodeToString(entries)
            )
        }
        return null
    }

    private fun createCustomArtistImagesContent(): List<ZipItem> {
        val zipItems = mutableListOf<ZipItem>()
        val customImageFiles = customArtistImageManager.getImageFiles()
        if (customImageFiles.isNotEmpty()) {
            zipItems.add(
                createSettingsContent(
                    preferences = setOf(CustomArtistImageManager.PREFERENCE_NAME),
                    settingsName = ARTIST_IMAGES_SETTINGS_NAME
                )
            )
            zipItems.addAll(
                customImageFiles.map {
                    ZipItem(
                        zipPath = CUSTOM_ARTISTS_PATH.child(it.name),
                        filePath = it.absolutePath
                    )
                }
            )
        }
        return zipItems
    }

    private suspend fun createPlaylistsContent(tempDir: File): List<ZipItem> {
        val zipItems = mutableListOf<ZipItem>()
        // Cache Playlist files in App storage
        val playlistFolder = File(tempDir, PLAYLISTS_PATH)
        if (playlistFolder.mkdirs()) {
            for (playlist in repository.playlistsWithSongs()) {
                runCatching {
                    M3UWriter.writeToDirectory(playlistFolder, playlist)
                }.onSuccess { playlistFile ->
                    if (playlistFile.exists()) {
                        zipItems.add(
                            ZipItem(
                                zipPath = PLAYLISTS_PATH.child(playlistFile.name),
                                filePath = playlistFile.absolutePath
                            )
                        )
                    }
                }
            }
        }
        return zipItems
    }

    private suspend fun createPlayInfoContent(): ZipItem? {
        val playInfos = playCountDao.allPlayCountEntities()
        if (playInfos.isNotEmpty()) {
            val playInfoBackup = PlayInfoBackup(
                playInfos.map {
                    PlayInfoContent(
                        id = it.id,
                        path = it.data,
                        plays = it.playCount,
                        skips = it.skipCount,
                        lastPlayed = it.timePlayed
                    )
                }
            )
            return ZipItem(
                zipPath = PLAY_INFO_PATH.child(DEFAULT_PLAY_INFO_NAME),
                fileContent = json.encodeToString(playInfoBackup)
            )
        }
        return null
    }

    private suspend fun restoreBackupWithMetadata(
        metadata: BackupMetadata,
        contents: List<BackupContent>,
        zipFile: ZipFile
    ): Boolean {
        return try {
            var errors = 0
            for (entry in zipFile.entries()) {
                when {
                    entry.isSettingsEntry(MAIN_SETTINGS_NAME) -> {
                        if (contents.contains(BackupContent.Settings)) {
                            if (!restoreSettings(zipFile, entry, metadata, getPackageInfo())) errors++
                        } else Log.d(TAG, "Skipping settings entry")
                    }

                    entry.isSettingsEntry(ARTIST_IMAGES_SETTINGS_NAME) -> {
                        if (contents.contains(BackupContent.ArtistImages)) {
                            if (!restoreSettings(zipFile, entry, metadata)) errors++
                        } else Log.d(TAG, "Skipping artist images entry")
                    }

                    entry.isPlayInfoEntry(DEFAULT_PLAY_INFO_NAME) -> {
                        if (contents.contains(BackupContent.PlayInfo)) {
                            if (!restorePlayInfo(zipFile, entry, metadata.databaseVersion)) errors++
                        } else Log.d(TAG, "Skipping play info entry")
                    }

                    entry.isLyricsEntry() -> {
                        if (contents.contains(BackupContent.Lyrics)) {
                            if (!restoreLyrics(zipFile, entry, metadata.databaseVersion)) errors++
                        } else Log.d(TAG, "Skipping lyrics entry")
                    }

                    entry.isPlaylistEntry() -> {
                        if (contents.contains(BackupContent.Playlists)) {
                            if (!restorePlaylist(zipFile, entry, metadata.databaseVersion)) errors++
                        } else Log.d(TAG, "Skipping playlist entry")
                    }

                    entry.isCustomArtistImageEntry() -> {
                        if (contents.contains(BackupContent.ArtistImages)) {
                            if (!restoreCustomArtistImages(zipFile, entry)) errors++
                        } else Log.d(TAG, "Skipping custom artist image entry")
                    }

                    entry.isEqualizerEntry() -> {
                        if (contents.contains(BackupContent.Equalizer)) {
                            if (!restoreEqualizer(zipFile, entry)) errors++
                        } else Log.d(TAG, "Skipping equalizer entry")
                    }
                }
            }
            errors == 0
        } catch (e: Exception) {
            Log.e(TAG, "Error restoring backup with metadata", e)
            false
        }
    }

    @SuppressLint("ApplySharedPref")
    private suspend fun restoreSettings(
        zipFile: ZipFile,
        entry: ZipEntry,
        metadata: BackupMetadata,
        packageInfo: PackageInfo? = null
    ) = withContext(IO) {
        try {
            val preferenceBackup = zipFile.getInputStream(entry).use { stream ->
                json.decodeFromString<PreferenceBackup>(stream.bufferedReader().use { it.readText() })
            }
            if (preferenceBackup.prefs.isNotEmpty()) {
                for ((preferenceName, contents) in preferenceBackup.prefs) {
                    val appPackageName = packageInfo?.packageName
                    val resolvedPreferenceName =
                        if (appPackageName != null && metadata.appName != null &&
                            appPackageName != metadata.appName &&
                            preferenceName == "${metadata.appName}_preferences"
                        ) {
                            "${appPackageName}_preferences"
                        } else {
                            preferenceName
                        }

                    val sharedPrefs = context.getSharedPreferences(resolvedPreferenceName, Context.MODE_PRIVATE)
                    val modifiedKeys = mutableSetOf<String>()
                    val currentKeys = sharedPrefs.all.keys
                    sharedPrefs.edit(commit = true) {
                        for ((prefKey, prefValue, prefType) in contents) {
                            if (prefKey.isEmpty() || isDeviceLocalStorageKey(prefKey)) continue
                            when (prefType) {
                                PreferenceContent.Type.String -> putString(prefKey, prefValue)
                                PreferenceContent.Type.Integer -> putInt(prefKey, prefValue.toInt())
                                PreferenceContent.Type.Long -> putLong(prefKey, prefValue.toLong())
                                PreferenceContent.Type.Float -> putFloat(prefKey, prefValue.toFloat())
                                PreferenceContent.Type.Boolean -> putBoolean(prefKey, prefValue.toBoolean())
                                PreferenceContent.Type.Set -> {
                                    val restoredSet = runCatching {
                                        json.decodeFromString<List<String>>(prefValue).toSet()
                                    }.getOrElse {
                                        if (prefValue.isEmpty()) emptySet() else prefValue.split(",").toSet()
                                    }
                                    putStringSet(prefKey, restoredSet)
                                }
                            }
                            modifiedKeys.add(prefKey)
                        }
                        if (currentKeys.isNotEmpty() && modifiedKeys.isNotEmpty()) {
                            for (currentKey in currentKeys) {
                                if (!modifiedKeys.contains(currentKey) &&
                                    !isDeviceLocalStorageKey(currentKey)
                                ) {
                                    remove(currentKey)
                                }
                            }
                        }
                    }
                }
                true
            } else false
        } catch (e: Exception) {
            Log.e(TAG, "Error restoring settings", e)
            false
        }
    }

    private suspend fun restoreEqualizer(
        zipFile: ZipFile,
        entry: ZipEntry
    ) = withContext(IO) {
        try {
            val preferenceBackup = zipFile.getInputStream(entry).use { stream ->
                json.decodeFromString<PreferenceBackup>(stream.bufferedReader().use { it.readText() })
            }
            val eqContents = preferenceBackup.prefs[EQUALIZER_PATH]
                ?: preferenceBackup.prefs.values.firstOrNull()
                ?: return@withContext false
            if (eqContents.isEmpty()) return@withContext false

            context.eqDataStore.edit { prefs ->
                val keysToRemove = prefs.asMap().keys.filterNot { isDeviceLocalEqualizerKey(it.name) }
                keysToRemove.forEach { prefs.remove(it) }
                for ((prefKey, prefValue, prefType) in eqContents) {
                    if (prefKey.isEmpty() || isDeviceLocalEqualizerKey(prefKey)) continue
                    when (prefType) {
                        PreferenceContent.Type.String -> prefs[stringPreferencesKey(prefKey)] = prefValue
                        PreferenceContent.Type.Integer -> prefs[intPreferencesKey(prefKey)] = prefValue.toInt()
                        PreferenceContent.Type.Long -> prefs[longPreferencesKey(prefKey)] = prefValue.toLong()
                        PreferenceContent.Type.Float -> prefs[floatPreferencesKey(prefKey)] = prefValue.toFloat()
                        PreferenceContent.Type.Boolean -> prefs[booleanPreferencesKey(prefKey)] = prefValue.toBoolean()
                        PreferenceContent.Type.Set -> {
                            val restoredSet = runCatching {
                                json.decodeFromString<List<String>>(prefValue).toSet()
                            }.getOrElse {
                                if (prefValue.isEmpty()) emptySet() else prefValue.split(",").toSet()
                            }
                            prefs[stringSetPreferencesKey(prefKey)] = restoredSet
                        }
                    }
                }
            }
            runCatching {
                get<EqualizerManager>().initializeEqualizer()
            }.onFailure {
                Log.w(TAG, "Failed to re-probe equalizer hardware after restore", it)
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error restoring equalizer profiles", e)
            false
        }
    }

    private suspend fun restoreLyrics(
        zipFile: ZipFile,
        entry: ZipEntry,
        databaseVersion: Int
    ) = withContext(IO) {
        try {
            checkDatabaseVersion(databaseVersion, minDatabaseVersion = LEGACY_DB_VERSION)

            val serializedLyrics = zipFile.getInputStream(entry).use { zis ->
                zis.bufferedReader().use { it.readText() }
            }
            val backupEntries = json.decodeFromString<List<LyricsBackupEntry>>(serializedLyrics)
            if (backupEntries.isNotEmpty()) {
                val songRepository = get<RealSongRepository>()
                val paths = backupEntries.mapNotNull { it.path?.takeIf(String::isNotBlank) }.distinct()
                val songIdByPath = HashMap<String, Long>(paths.size)
                paths.chunked(900).forEach { chunk ->
                    songRepository.songsByFilePaths(chunk).forEach { song ->
                        songIdByPath[song.data] = song.id
                    }
                }
                val resolvedLyrics = backupEntries.map { item ->
                    val resolvedId = item.path?.let { songIdByPath[it] } ?: item.id
                    LyricsEntity(
                        id = resolvedId,
                        lyrics = item.lyrics,
                        provider = item.provider,
                        instrumental = item.instrumental,
                        offset = item.offset
                    )
                }
                lyricsDao.insertLyrics(resolvedLyrics)
                true
            } else {
                throw IllegalArgumentException("Lyrics list is empty")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error restoring lyrics", e)
            false
        }
    }

    private suspend fun restorePlaylist(
        zipFile: ZipFile,
        zipEntry: ZipEntry,
        databaseVersion: Int
    ): Boolean = withContext(IO) {
        try {
            checkDatabaseVersion(databaseVersion, minDatabaseVersion = LEGACY_DB_VERSION)

            val playlistName = zipEntry.getFileName().substringBeforeLast(".")
            val songs = mutableListOf<Song>()

            zipFile.getInputStream(zipEntry).bufferedReader().use { reader ->
                reader.lineSequence().forEach { line ->
                    val trimmed = line.trim()
                    if (trimmed.startsWith(File.separator) || trimmed.startsWith("content://")) {
                        val song = repository.songByFilePath(trimmed, ignoreLibrarySettings = true)
                        if (song != Song.emptySong) {
                            songs.add(song)
                        }
                    }
                }
            }

            val playlistEntity = repository.checkPlaylistExists(playlistName).singleOrNull()
            if (playlistEntity != null) {
                val existingSongIds = repository.playlistSongs(playlistEntity.playListId)
                    .mapTo(HashSet()) { it.id }
                val songEntities = songs
                    .filter { existingSongIds.add(it.id) }
                    .map { it.toSongEntity(playlistEntity.playListId) }
                if (songEntities.isNotEmpty()) {
                    repository.insertSongsInPlaylist(songEntities)
                }
            } else {
                val playListId = repository.createPlaylist(PlaylistEntity(playlistName = playlistName))
                val seenSongIds = HashSet<Long>(songs.size)
                val songEntities = songs
                    .filter { seenSongIds.add(it.id) }
                    .map { it.toSongEntity(playListId) }
                if (songEntities.isNotEmpty()) {
                    repository.insertSongsInPlaylist(songEntities)
                }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error restoring playlist", e)
            false
        }
    }

    private suspend fun restorePlayInfo(
        zipFile: ZipFile,
        entry: ZipEntry,
        databaseVersion: Int
    ) = withContext(IO) {
        try {
            checkDatabaseVersion(databaseVersion, minDatabaseVersion = LEGACY_DB_VERSION)

            val playInfoBackup = zipFile.getInputStream(entry).use { stream ->
                json.decodeFromString<PlayInfoBackup>(stream.bufferedReader().use { it.readText() })
            }
            if (playInfoBackup.playInfo.isNotEmpty()) {
                val songRepository = get<RealSongRepository>()

                val backupMap = playInfoBackup.playInfo.associateBy { it.path }
                val paths = backupMap.keys.toList()

                paths.chunked(900).forEach { chunk ->
                    val songs = songRepository.songsByFilePaths(chunk)
                    val entities = songs.mapNotNull { song ->
                        backupMap[song.data]?.let { backup ->
                            song.toPlayCount(
                                timePlayed = backup.lastPlayed,
                                playCount = backup.plays,
                                skipCount = backup.skips
                            )
                        }
                    }
                    if (entities.isNotEmpty()) {
                        playCountDao.upsertSongsInPlayCount(entities)
                    }
                }
                true
            } else false
        } catch (e: Exception) {
            Log.e(TAG, "Error restoring play info", e)
            false
        }
    }

    private fun restoreCustomArtistImages(zipFile: ZipFile, zipEntry: ZipEntry): Boolean {
        try {
            val customArtistImagesDir = FileUtil.customArtistImagesDirectory()
                ?: return false

            zipFile.getInputStream(zipEntry).buffered().use { input ->
                input.mark(3) //limit to 3 bytes to check for JPEG
                val isJpegImage = with(FileTypeVerifier) { input.isJpegImage() }
                if (isJpegImage) {
                    input.reset()
                    val fileName = zipEntry.getFileName().substringAfterLast('/').substringAfterLast('\\')
                    if (fileName.isEmpty() || fileName == "." || fileName == "..") return false
                    val file = File(customArtistImagesDir, fileName)
                    if (!file.belongsTo(customArtistImagesDir)) {
                        Log.w(TAG, "Skipping custom artist image outside target directory: ${zipEntry.name}")
                        return false
                    }
                    val bytesCopied = file.outputStream().buffered().use { bos ->
                        input.copyTo(bos)
                    }
                    // basic check since some ZIP stream headers may have 0 size
                    return bytesCopied == zipEntry.size || zipEntry.size == -1L
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error restoring custom artist images", e)
        }
        return false
    }

    private suspend fun restoreLegacyBackup(
        contents: List<BackupContent>,
        zipFile: ZipFile,
        backupVersion: Int,
        databaseVersion: Int
    ): Boolean {
        return if (backupVersion == FIRST_BACKUP_VERSION) {
            LegacyBackupHelper.restoreLegacyBackupV1(
                context = context,
                zipFile = zipFile,
                contents = contents,
                onRestorePlaylist = { entry -> restorePlaylist(zipFile, entry, databaseVersion) },
                onRestoreLyrics = { entry -> restoreLyrics(zipFile, entry, databaseVersion) },
                onRestoreCustomArtistImages = { entry -> restoreCustomArtistImages(zipFile, entry) }
            )
        } else throw IllegalStateException("Unsupported legacy backup version")
    }

    private fun getBackupFileFromCacheDir(backupUri: Uri): File {
        val backupId = if (DocumentsContract.isDocumentUri(context, backupUri)) {
            DocumentsContract.getDocumentId(backupUri)
                .sanitize().ifEmpty { backupUri.hashCode().toString() }
        } else {
            backupUri.hashCode().toString()
        }
        return File(context.cacheDir, "backup_$backupId.zip")
    }

    private suspend fun <T> ContentResolver.openBackupZipFile(
        backupUri: Uri,
        onZipFile: suspend (ZipFile) -> T,
        onError: (Exception) -> T
    ): T = withContext(IO) {
        try {
            val cachedFile = backupFiles[backupUri]
            if (cachedFile != null && cachedFile.isFile) {
                ZipFile(cachedFile).use { zipFile ->
                    onZipFile(zipFile)
                }
            } else {
                val tempFile = getBackupFileFromCacheDir(backupUri)
                openInputStream(backupUri)?.use { inputStream ->
                    tempFile.outputStream().use { os -> inputStream.copyTo(os) }
                } ?: throw Exception("Error opening backup file")

                backupFiles.put(backupUri, tempFile)

                ZipFile(tempFile).use { zipFile ->
                    onZipFile(zipFile)
                }
            }
        } catch (e: Exception) {
            onError(e)
        }
    }

    private fun checkDatabaseVersion(
        databaseVersion: Int,
        minDatabaseVersion: Int = CURRENT_DB_VERSION
    ) {
        if (databaseVersion !in minDatabaseVersion..CURRENT_DB_VERSION) {
            throw IllegalStateException("Database version mismatch: required=$minDatabaseVersion, actual=$databaseVersion")
        }
    }

    private fun getPackageInfo(): PackageInfo? {
        return try {
            context.packageManager.getPackageInfo(context.packageName, 0)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    private fun MutableList<ZipItem>.addNotNull(zipItem: ZipItem?): Boolean {
        return zipItem != null && this.add(zipItem)
    }

    private fun String.child(child: String) = this + File.separator + child
}