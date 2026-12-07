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
    val isExperimental: Boolean = false,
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
            subtitle = "Full Jetpack Compose redesign, new player styles, 4-way queue docking, and experimental UI effects & music videos",
            items = listOf(
                ChangelogItem(
                    title = "Full Jetpack Compose Redesign & New Player Styles",
                    description = "Rebuilt Now Playing, Miniplayer, Library tabs, Search, and Detail screens in Jetpack Compose with new Bento, Dock, and Fade styles alongside Card and Classic, plus unified portrait and landscape layouts.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "UI Effects (Frosted & Liquid Glass)",
                    description = "Choose from Frosted Glass, Liquid Glass, Ambient Glow, Soft Depth, and Brushed Metal in Experimental settings—featuring real-time backdrop blur and refraction across players, miniplayer, navigation bars, floating controls, menus, and bottom sheets.",
                    category = ChangeCategory.NEW,
                    isExperimental = true,
                ),
                ChangelogItem(
                    title = "In-App Music Videos",
                    description = "Watch matching YouTube music videos directly inside the Now Playing screen from the player menu, with match switching, video caching, and source options in Experimental settings.",
                    category = ChangeCategory.NEW,
                    isExperimental = true,
                ),
                ChangelogItem(
                    title = "Audio Crossfade",
                    description = "Smoothly fade between consecutive tracks with a configurable 1–10 second duration in Experimental settings.",
                    category = ChangeCategory.NEW,
                    isExperimental = true,
                ),
                ChangelogItem(
                    title = "One-Handed Bottom Controls & Unified Menus",
                    description = "Moved detail screen navigation to floating bottom-left Back and bottom-right Menu buttons, aligned the library quick-menu button to the bottom right so it stays visible while scrolling, and unified bottom-sheet menu colors across the app.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "4-Way Dockable Queue Panel",
                    description = "Dock the playing queue to the Top, Right, Bottom, or Left of the Now Playing screen on tablets and foldables from the new Queue Position submenu, with a compact header when docked top or bottom.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Live Player Style Previews",
                    description = "Browse styles alphabetically with real-time waveform seekbars, interactive cover transitions, and a quick round/rounded album art toggle that also shapes the Miniplayer cover.",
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
                    title = "Instant Palette Colors & Cover Swiping",
                    description = "Prefetched track palettes update Vibrant Color and Vibrant Gradient text and controls immediately, album cover swipes change tracks right on release, and Miniplayer action buttons are larger and easier to tap.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Instant Cached Waveform Seekbar",
                    description = "Waveforms are now prefetched for upcoming and previous tracks with scrubbing playhead highlights and haptic feedback.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Search Redesign & Haptic Polish",
                    description = "Refined search experience, two-pane tablet haptics, bottom-sheet menu haptics, smoother player sheet color transitions, and reduced memory usage.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Player Theme, Layout & URI Fixes",
                    description = "Fixed App Theme color scheme cache invalidation, saved Queue Position selection state, vertical centering of the alphabet index bar, cover lyrics overlay alignment, and external audio file URI playback handling.",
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
