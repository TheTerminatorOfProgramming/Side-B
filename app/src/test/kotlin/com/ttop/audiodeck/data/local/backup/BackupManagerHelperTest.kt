package com.ttop.audiodeck.data.local.backup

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
}
