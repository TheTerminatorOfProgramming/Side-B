package com.ttop.audiodeck.data.local.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupManagerHelperTest {

    @Test
    fun `isDeviceLocalStorageKey matches SAF storage keys and ignores normal settings`() {
        assertTrue(BackupManager.isDeviceLocalStorageKey("backup_directory"))
        assertTrue(BackupManager.isDeviceLocalStorageKey("saf_trees_covers"))
        assertTrue(BackupManager.isDeviceLocalStorageKey("saf_trees_lyrics"))

        assertFalse(BackupManager.isDeviceLocalStorageKey("enable_crossfade"))
        assertFalse(BackupManager.isDeviceLocalStorageKey("general_theme"))
        assertFalse(BackupManager.isDeviceLocalStorageKey(""))
    }

    @Test
    fun `isDeviceLocalEqualizerKey filters hardware capability keys and preserves user preferences`() {
        assertTrue(BackupManager.isDeviceLocalEqualizerKey("eq.initialized"))
        assertTrue(BackupManager.isDeviceLocalEqualizerKey("eq.supported"))
        assertTrue(BackupManager.isDeviceLocalEqualizerKey("eq.virtualizer.supported"))
        assertTrue(BackupManager.isDeviceLocalEqualizerKey("eq.bassboost.supported"))
        assertTrue(BackupManager.isDeviceLocalEqualizerKey("eq.loudness.supported"))

        assertFalse(BackupManager.isDeviceLocalEqualizerKey("eq.enabled"))
        assertFalse(BackupManager.isDeviceLocalEqualizerKey("eq.engine"))
        assertFalse(BackupManager.isDeviceLocalEqualizerKey("eq.profile"))
        assertFalse(BackupManager.isDeviceLocalEqualizerKey("eq.profiles"))
        assertFalse(BackupManager.isDeviceLocalEqualizerKey("replaygain.mode"))
        assertFalse(BackupManager.isDeviceLocalEqualizerKey(""))
    }

    @Test
    fun `evaluateBackupDirectoryStatus returns NotConfigured when unset or blank`() {
        var permissionChecked = false
        var directoryChecked = false

        val nullResult = BackupDirectoryHelper.evaluateBackupDirectoryStatus(
            savedUriString = null,
            hasPersistedReadWritePermission = {
                permissionChecked = true
                true
            },
            isDirectoryAccessible = {
                directoryChecked = true
                true
            }
        )
        val blankResult = BackupDirectoryHelper.evaluateBackupDirectoryStatus(
            savedUriString = "   ",
            hasPersistedReadWritePermission = {
                permissionChecked = true
                true
            },
            isDirectoryAccessible = {
                directoryChecked = true
                true
            }
        )

        assertEquals(BackupDirectoryStatus.NotConfigured, nullResult)
        assertEquals(BackupDirectoryStatus.NotConfigured, blankResult)
        assertFalse(permissionChecked)
        assertFalse(directoryChecked)
    }

    @Test
    fun `evaluateBackupDirectoryStatus returns PermissionLost without checking directory`() {
        var directoryChecked = false

        val result = BackupDirectoryHelper.evaluateBackupDirectoryStatus(
            savedUriString = "content://com.android.externalstorage.documents/tree/primary%3ABackups",
            hasPersistedReadWritePermission = { false },
            isDirectoryAccessible = {
                directoryChecked = true
                true
            }
        )

        assertEquals(BackupDirectoryStatus.PermissionLost, result)
        assertFalse(directoryChecked)
    }

    @Test
    fun `evaluateBackupDirectoryStatus returns NotFound when folder is deleted or inaccessible`() {
        val result = BackupDirectoryHelper.evaluateBackupDirectoryStatus(
            savedUriString = "content://com.android.externalstorage.documents/tree/primary%3ABackups",
            hasPersistedReadWritePermission = { true },
            isDirectoryAccessible = { false }
        )

        assertEquals(BackupDirectoryStatus.NotFound, result)
    }

    @Test
    fun `evaluateBackupDirectoryStatus returns Valid when permission and directory exist`() {
        val result = BackupDirectoryHelper.evaluateBackupDirectoryStatus(
            savedUriString = "content://com.android.externalstorage.documents/tree/primary%3ABackups",
            hasPersistedReadWritePermission = { true },
            isDirectoryAccessible = { true }
        )

        assertEquals(BackupDirectoryStatus.Valid, result)
    }
}
