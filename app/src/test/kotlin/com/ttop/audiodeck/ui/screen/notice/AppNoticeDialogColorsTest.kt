package com.ttop.audiodeck.ui.screen.notice

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.ttop.audiodeck.data.remote.notice.AppNoticeSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppNoticeDialogColorsTest {

    private fun pillContrast(
        badgeColor: Color,
        primaryColor: Color,
        surfaceColor: Color
    ): Double {
        val cardBg = primaryColor.copy(alpha = 0.08f).compositeOver(surfaceColor.copy(alpha = 1f))
        val pillBg = badgeColor.copy(alpha = 0.12f).compositeOver(cardBg)
        return contrastRatio(badgeColor, pillBg)
    }

    @Test
    fun `info severity always uses opaque primary color`() {
        val primary = Color(0xFFE2F1FF)
        val surface = Color(0xFF1A2B3C)

        assertEquals(
            primary,
            resolveNoticeBadgeColor(AppNoticeSeverity.Info, primary, surface)
        )
    }

    @Test
    fun `all semantic severities meet AA contrast on dark and light surfaces`() {
        val themePairs = listOf(
            Color.White to Color.Black, // FollowSystem Dark
            Color.Black to Color.White, // FollowSystem Light
            Color(0xFFE2F1FF) to Color(0xFF1A2B3C), // Dark Album Art
            Color(0xFF0A2430) to Color(0xFF6ACDEC), // Light Album Art
            Color(0xFFFFFFFF) to Color(0xFF8B1A1A), // Red Custom surface
            Color(0xFF1C1B1F) to Color(0xFFFFD700), // Yellow Custom surface
            Color(0xFFFFFFFF) to Color(0xFF1B5E20)  // Green Custom surface
        )

        val semanticSeverities = listOf(
            AppNoticeSeverity.Critical,
            AppNoticeSeverity.Warning,
            AppNoticeSeverity.Resolved
        )

        for (pair in themePairs) {
            val primary = pair.first
            val surface = pair.second
            for (severity in semanticSeverities) {
                val badge = resolveNoticeBadgeColor(severity, primary, surface)
                val ratio = pillContrast(badge, primary, surface)
                assertTrue(
                    "Expected contrast >= 4.5 for $severity on surface=$surface (got $ratio)",
                    ratio >= 4.5
                )
            }
        }
    }
}
