package com.ttop.audiodeck.util

import com.ttop.audiodeck.core.model.CategoryInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeCategoryPreferencesTest {

    @Test
    fun `default categories include Home first and respect max visible cap`() {
        val defaults = Preferences.defaultCategories
        assertEquals(CategoryInfo.Category.Home, defaults.first().category)
        assertTrue(defaults.first().visible)
        assertTrue(defaults.count { it.visible } <= CategoryInfo.MAX_VISIBLE_CATEGORIES)
    }

    @Test
    fun `normalizeLibraryCategories inserts Home for legacy saved lists`() {
        val legacyWithRoom = listOf(
            CategoryInfo(CategoryInfo.Category.Songs, true),
            CategoryInfo(CategoryInfo.Category.Artists, true),
            CategoryInfo(CategoryInfo.Category.Albums, true),
            CategoryInfo(CategoryInfo.Category.Playlists, true),
            CategoryInfo(CategoryInfo.Category.Genres, false),
            CategoryInfo(CategoryInfo.Category.Years, false),
            CategoryInfo(CategoryInfo.Category.Folders, false),
            CategoryInfo(CategoryInfo.Category.Search, true),
            CategoryInfo(CategoryInfo.Category.Settings, true)
        )

        val normalized = Preferences.normalizeLibraryCategories(legacyWithRoom)
        assertEquals(CategoryInfo.Category.Home, normalized.first().category)
        assertTrue(normalized.first().visible)
        assertEquals(7, normalized.count { it.visible })
    }

    @Test
    fun `normalizeLibraryCategories keeps cap when legacy list already has 7 visible`() {
        val legacyFull = listOf(
            CategoryInfo(CategoryInfo.Category.Songs, true),
            CategoryInfo(CategoryInfo.Category.Artists, true),
            CategoryInfo(CategoryInfo.Category.Albums, true),
            CategoryInfo(CategoryInfo.Category.Playlists, true),
            CategoryInfo(CategoryInfo.Category.Genres, false),
            CategoryInfo(CategoryInfo.Category.Years, false),
            CategoryInfo(CategoryInfo.Category.Folders, true),
            CategoryInfo(CategoryInfo.Category.Search, true),
            CategoryInfo(CategoryInfo.Category.Settings, true)
        )

        val normalized = Preferences.normalizeLibraryCategories(legacyFull)
        assertEquals(CategoryInfo.Category.Home, normalized.first().category)
        assertFalse(normalized.first().visible)
        assertEquals(CategoryInfo.MAX_VISIBLE_CATEGORIES, normalized.count { it.visible })
    }

    @Test
    fun `toggleHomeCategory disables Home without breaking minimum visible count`() {
        val updated = Preferences.toggleHomeCategory(Preferences.defaultCategories, enabled = false)
        assertFalse(updated.first { it.category == CategoryInfo.Category.Home }.visible)
        assertTrue(updated.count { it.visible } >= 2)
    }

    @Test
    fun `toggleHomeCategory enables Home and trims optional category if full`() {
        val legacyFull = listOf(
            CategoryInfo(CategoryInfo.Category.Songs, true),
            CategoryInfo(CategoryInfo.Category.Artists, true),
            CategoryInfo(CategoryInfo.Category.Albums, true),
            CategoryInfo(CategoryInfo.Category.Playlists, true),
            CategoryInfo(CategoryInfo.Category.Genres, false),
            CategoryInfo(CategoryInfo.Category.Years, false),
            CategoryInfo(CategoryInfo.Category.Folders, true),
            CategoryInfo(CategoryInfo.Category.Search, true),
            CategoryInfo(CategoryInfo.Category.Settings, true)
        )

        val updated = Preferences.toggleHomeCategory(legacyFull, enabled = true)
        assertTrue(updated.first { it.category == CategoryInfo.Category.Home }.visible)
        assertEquals(CategoryInfo.MAX_VISIBLE_CATEGORIES, updated.count { it.visible })
        assertTrue(updated.first { it.category == CategoryInfo.Category.Settings }.visible)
        assertFalse(updated.first { it.category == CategoryInfo.Category.Folders }.visible)
    }
}
