package com.ttop.audiodeck.ui.screen

import com.ttop.audiodeck.core.model.CategoryInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class StartupPageTest {

    private val categories = listOf(
        CategoryInfo(CategoryInfo.Category.Home, false),
        CategoryInfo(CategoryInfo.Category.Songs, true),
        CategoryInfo(CategoryInfo.Category.Albums, true),
        CategoryInfo(CategoryInfo.Category.Artists, false)
    )

    @Test
    fun unsetStartupPage_returnsFirstVisibleCategory() {
        val result = resolveStartDestinationId(
            categories = categories,
            startupPage = "",
            isValidDestination = { true }
        )
        assertEquals(CategoryInfo.Category.Songs.id, result)
    }

    @Test
    fun specificVisibleStartupPage_opensSelectedCategory() {
        val result = resolveStartDestinationId(
            categories = categories,
            startupPage = CategoryInfo.Category.Albums.name,
            isValidDestination = { true }
        )
        assertEquals(CategoryInfo.Category.Albums.id, result)
    }

    @Test
    fun hiddenHomeStartupPage_opensHomeWhenSelected() {
        val result = resolveStartDestinationId(
            categories = categories,
            startupPage = CategoryInfo.Category.Home.name,
            isValidDestination = { true }
        )
        assertEquals(CategoryInfo.Category.Home.id, result)
    }

    @Test
    fun invalidStartupDestination_fallsBackToFirstVisibleCategory() {
        val result = resolveStartDestinationId(
            categories = categories,
            startupPage = CategoryInfo.Category.Songs.name,
            isValidDestination = { false }
        )
        assertEquals(CategoryInfo.Category.Songs.id, result)
    }
}
