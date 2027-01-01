package com.ttop.audiodeck.ui.screen.whatsnew

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsNewChangelogTest {

    @Test
    fun `latest release is 3_5_0 with changelog entries`() {
        val latest = WhatsNewChangelog.releases.first()
        assertEquals("3.5.0", latest.versionName)
        assertTrue(latest.items.isNotEmpty())
        assertTrue(latest.items.any { it.category == ChangeCategory.NEW })
        assertTrue(latest.items.any { it.category == ChangeCategory.IMPROVED })
        assertTrue(latest.items.any { it.category == ChangeCategory.FIXED })
        assertTrue(
            "Expected Local-First Music Videos entry to be marked experimental",
            latest.items.any { it.title.contains("Music Videos", ignoreCase = true) && it.isExperimental }
        )
    }

    @Test
    fun `3_4_0 release marks Local & Restricted Music Videos as experimental`() {
        val release340 = WhatsNewChangelog.releases.first { it.versionName == "3.4.0" }
        assertTrue(release340.items.isNotEmpty())
        assertTrue(
            "Expected Local & Restricted Music Videos entry to be marked experimental",
            release340.items.any { it.title.contains("Music Videos", ignoreCase = true) && it.isExperimental }
        )
    }

    @Test
    fun `3_2_0 release marks all experimental settings features as experimental`() {
        val release320 = WhatsNewChangelog.releases.first { it.versionName == "3.2.0" }
        assertTrue(release320.items.isNotEmpty())

        val experimentalItems = release320.items.filter { it.isExperimental }
        val experimentalTitles = experimentalItems.map { it.title }

        assertTrue(
            "Expected UI Effects entry to be marked experimental",
            experimentalTitles.any { it.contains("UI Effects", ignoreCase = true) }
        )
        assertTrue(
            "Expected Music Videos entry to be marked experimental",
            experimentalTitles.any { it.contains("Music Video", ignoreCase = true) }
        )
        assertTrue(
            "Expected Song Trivia entry to be marked experimental",
            experimentalTitles.any { it.contains("Song Trivia", ignoreCase = true) }
        )
        assertFalse(
            "Expected Crossfade entry to no longer be marked experimental",
            experimentalTitles.any { it.contains("Crossfade", ignoreCase = true) }
        )
    }
}
