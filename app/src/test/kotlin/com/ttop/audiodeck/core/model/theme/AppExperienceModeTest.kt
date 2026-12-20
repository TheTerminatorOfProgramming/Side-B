package com.ttop.audiodeck.core.model.theme

import com.ttop.audiodeck.core.model.player.PlayerColorSchemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppExperienceModeTest {

    @Test
    fun `fromPrefValue parses limited, legacy simple, and full case-insensitively with full default`() {
        assertEquals(AppExperienceMode.Limited, AppExperienceMode.fromPrefValue("limited"))
        assertEquals(AppExperienceMode.Limited, AppExperienceMode.fromPrefValue("LIMITED"))
        assertEquals(AppExperienceMode.Limited, AppExperienceMode.fromPrefValue("simple"))
        assertEquals(AppExperienceMode.Limited, AppExperienceMode.fromPrefValue("SIMPLE"))
        assertEquals(AppExperienceMode.Full, AppExperienceMode.fromPrefValue("full"))
        assertEquals(AppExperienceMode.Full, AppExperienceMode.fromPrefValue(null))
        assertEquals(AppExperienceMode.Full, AppExperienceMode.fromPrefValue("unknown"))
        assertTrue(AppExperienceMode.Limited.isLimited)
        assertFalse(AppExperienceMode.Full.isLimited)
    }

    @Test
    fun `limited mode locks player screen to Classic while full mode preserves stored screen`() {
        for (screen in NowPlayingScreen.entries) {
            assertEquals(
                NowPlayingScreen.Classic,
                AppExperienceMode.Limited.resolveNowPlayingScreen(screen)
            )
            assertEquals(
                screen,
                AppExperienceMode.Full.resolveNowPlayingScreen(screen)
            )
        }
    }

    @Test
    fun `limited mode locks player color scheme to AppTheme while full mode preserves stored mode`() {
        val allSchemes = listOf(
            PlayerColorSchemeMode.AppTheme,
            PlayerColorSchemeMode.VibrantColor,
            PlayerColorSchemeMode.VibrantGradient
        )
        for (scheme in allSchemes) {
            assertEquals(
                PlayerColorSchemeMode.AppTheme,
                AppExperienceMode.Limited.resolvePlayerColorScheme(scheme)
            )
            assertEquals(
                scheme,
                AppExperienceMode.Full.resolvePlayerColorScheme(scheme)
            )
        }
    }
}
