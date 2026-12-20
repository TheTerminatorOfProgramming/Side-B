package com.ttop.audiodeck.ui.screen.whatsnew

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsNewChangelogTest {

    @Test
    fun `latest release marks all experimental settings features as experimental`() {
        val latest = WhatsNewChangelog.releases.first()
        assertTrue(latest.items.isNotEmpty())

        val experimentalItems = latest.items.filter { it.isExperimental }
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
