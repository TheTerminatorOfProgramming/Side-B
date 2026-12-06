package com.ttop.audiodeck.ui.screen.whatsnew

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.ttop.audiodeck.R

enum class ChangeCategory(
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val iconRes: Int,
) {
    NEW(R.string.whats_new_category_new, R.drawable.ic_auto_awesome_24dp),
    IMPROVED(R.string.whats_new_category_improved, R.drawable.ic_trending_up_24dp),
    FIXED(R.string.whats_new_category_fixed, R.drawable.ic_check_24dp),
}

data class ChangelogItem(
    val title: String,
    val description: String,
    val category: ChangeCategory,
)

data class ChangelogRelease(
    val versionName: String,
    val subtitle: String? = null,
    val items: List<ChangelogItem>,
)

object WhatsNewChangelog {

    val releases: List<ChangelogRelease> = listOf(
        ChangelogRelease(
            versionName = "3.2.0",
            subtitle = "Compose overhaul, live player previews, and smoother playback polish",
            items = listOf(
                ChangelogItem(
                    title = "Live Player Style Previews",
                    description = "Preview every Now Playing style with real-time waveform seekbars, interactive cover transitions, and a quick round/rounded album art toggle.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Custom Theme Colors & Compose Settings",
                    description = "Redesigned Settings, Tag Editors, Play Info, and Error screens in Jetpack Compose with customizable primary, surface, and highlight colors.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Smart Playlists & Batch Tag Editor",
                    description = "Discover Never Played, Most Skipped, Forgotten Favorites, and Lossless tracks, or edit tags and cover art across multiple songs at once.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Instant Cached Waveform Seekbar",
                    description = "Waveforms are now prefetched for upcoming and previous tracks with scrubbing playhead highlights and haptic feedback.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Search Redesign & Two-Pane Polish",
                    description = "Refined search experience, two-pane tablet haptics, smoother player sheet color transitions, and reduced memory usage.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Player Theme & Background Fixes",
                    description = "Fixed App Theme color scheme cache invalidation and improved contrast on Simple and Compact players.",
                    category = ChangeCategory.FIXED,
                ),
            ),
        ),
        ChangelogRelease(
            versionName = "3.1.0",
            subtitle = "Settings stability and polish",
            items = listOf(
                ChangelogItem(
                    title = "Settings Fixes & Refinements",
                    description = "Resolved preference edge cases and improved general app stability across builds.",
                    category = ChangeCategory.FIXED,
                ),
            ),
        ),
        ChangelogRelease(
            versionName = "3.0.0",
            subtitle = "Full Kotlin codebase & redesigned players",
            items = listOf(
                ChangelogItem(
                    title = "100% Kotlin Modernization",
                    description = "Completed migration of remaining legacy Java components to Kotlin with smoother bottom sheet animations.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Open Player On Launch",
                    description = "Added option to open the Now Playing screen automatically on startup alongside Card player refinements.",
                    category = ChangeCategory.NEW,
                ),
            ),
        ),
    )
}
