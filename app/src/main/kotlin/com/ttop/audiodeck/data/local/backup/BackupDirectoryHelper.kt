package com.ttop.audiodeck.data.local.backup

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import androidx.preference.PreferenceManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class BackupDirectoryStatus {
    Valid,
    NotConfigured,
    PermissionLost,
    NotFound,
}

object BackupDirectoryHelper {

    const val BACKUP_DIRECTORY_KEY = "backup_directory"

    internal fun evaluateBackupDirectoryStatus(
        savedUriString: String?,
        hasPersistedReadWritePermission: (String) -> Boolean,
        isDirectoryAccessible: (String) -> Boolean,
    ): BackupDirectoryStatus {
        val normalized = savedUriString?.trim().orEmpty()
        if (normalized.isEmpty()) {
            return BackupDirectoryStatus.NotConfigured
        }
        if (!hasPersistedReadWritePermission(normalized)) {
            return BackupDirectoryStatus.PermissionLost
        }
        if (!isDirectoryAccessible(normalized)) {
            return BackupDirectoryStatus.NotFound
        }
        return BackupDirectoryStatus.Valid
    }

    fun isBackupDirectoryAccessible(context: Context, directoryUri: Uri): Boolean {
        if (directoryUri == Uri.EMPTY) return false
        return runCatching {
            val doc = DocumentFile.fromTreeUri(context, directoryUri)
            doc != null && doc.exists() && doc.isDirectory && doc.canWrite()
        }.getOrDefault(false)
    }

    suspend fun checkBackupDirectoryStatus(
        context: Context,
        preferences: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(context),
    ): BackupDirectoryStatus = withContext(Dispatchers.IO) {
        val savedUriString = preferences.getString(BACKUP_DIRECTORY_KEY, null)
        evaluateBackupDirectoryStatus(
            savedUriString = savedUriString,
            hasPersistedReadWritePermission = { uriString ->
                val uri = uriString.toUri()
                runCatching {
                    context.contentResolver.persistedUriPermissions.any {
                        it.uri == uri && it.isReadPermission && it.isWritePermission
                    }
                }.getOrDefault(false)
            },
            isDirectoryAccessible = { uriString ->
                isBackupDirectoryAccessible(context, uriString.toUri())
            }
        )
    }

    fun saveBackupDirectory(
        context: Context,
        treeUri: Uri,
        preferences: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(context),
    ): Boolean {
        if (!DocumentsContract.isTreeUri(treeUri)) return false
        return runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(treeUri, flags)
            preferences.edit { putString(BACKUP_DIRECTORY_KEY, treeUri.toString()) }
            true
        }.getOrDefault(false)
    }

    fun clearBackupDirectory(preferences: SharedPreferences) {
        preferences.edit { remove(BACKUP_DIRECTORY_KEY) }
    }
}
