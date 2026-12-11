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
            subtitle = "Full Jetpack Compose redesign, Discogs API tag auto-fill, top/bottom floating controls, Limited & Full experience modes, new player styles, 4-way queue docking, and experimental UI effects, song trivia & music videos",
            items = listOf(
                ChangelogItem(
                    title = "Full Jetpack Compose Redesign & New Player Styles",
                    description = "Rebuilt Now Playing, Miniplayer, Library tabs, Search, and Detail screens in Jetpack Compose with new Bento, Dock, and Fade styles alongside Card and Classic, plus unified portrait and landscape layouts.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Limited & Full Experience Modes",
                    description = "Choose between Limited Experience—a streamlined Classic player with App Theme colors, viewable lyrics, and essential settings—and Full Experience during onboarding or anytime in Settings → Advanced.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Tag Editors & Lyrics Editor Floating Controls",
                    description = "Converted Tag Editors and Lyrics Editor to use floating action controls and unified bottom sheet menus with a centered header, combining Save, MusicBrainz, Discogs, and Lyrics actions.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "UI Effects (Frosted & Liquid Glass)",
                    description = "Choose from Frosted Glass, Liquid Glass, Ambient Glow, Soft Depth, and Brushed Metal in Experimental settings—featuring real-time backdrop blur and refraction across players, miniplayer, navigation bars, floating controls, menus, and bottom sheets.",
                    category = ChangeCategory.NEW,
                    isExperimental = true,
                ),
                ChangelogItem(
                    title = "In-App Music Videos & Captions",
                    description = "Watch matching YouTube music videos directly inside the Now Playing screen using the top Song / Video switcher, complete with toggleable YouTube captions, miniplayer & notification playback controls, match switching, and an Experimental toggle to enable or disable music videos.",
                    category = ChangeCategory.NEW,
                    isExperimental = true,
                ),
                ChangelogItem(
                    title = "Song Trivia",
                    description = "Discover track background stories, liner notes, and fun facts from Wikipedia, Last.fm, and MusicBrainz via the Now Playing trivia button, with toggles in the player menu and Experimental settings.",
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
                    title = "Startup Tab Selection",
                    description = "Choose which library tab (including Home) opens on app launch in Settings → Library, replacing Remember Last Tab and automatically enabling the selected tab in Library Categories.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Live App Notices & Issue Updates",
                    description = "Receive important service updates, known-issue alerts, and workaround notices directly inside AudioDeck without waiting for a new app release, or check anytime in Settings → Help & Updates → App Notices & Status.",
                    category = ChangeCategory.NEW,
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
                    title = "Refined Classic Player Layout",
                    description = "Removed the Classic bottom toolbar, moved Sleep Timer, Equalizer, Player Style, and Sound Settings into the overflow menu, and styled the circular Favorite, Menu, and Trivia buttons to match Classic player controls.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Smooth Theme Crossfade & Sheet Polish",
                    description = "Switching App Themes or Experience Mode now crossfades smoothly into the new theme without visual flashing, and single-choice settings bottom sheets include drag handles.",
                    category = ChangeCategory.IMPROVED,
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
                    title = "Player Theme, Captions, Layout & URI Fixes",
                    description = "Fixed YouTube closed captions display when enabled, App Theme color scheme cache invalidation, saved Queue Position selection state, vertical centering of the alphabet index bar, cover lyrics overlay alignment, and external audio file URI playback handling.",
                    category = ChangeCategory.FIXED,
                ),
                ChangelogItem(
                    title = "Background Music Video & Audio Recovery Fixes",
                    description = "Resolved media session state retention when stopping background music videos, ensuring ExoPlayer audio playback and volume resume with full sound without requiring an app restart.",
                    category = ChangeCategory.FIXED,
                ),
                ChangelogItem(
                    title = "Discogs API Integration & Tag Auto-Fill",
                    description = "Search release metadata and high-resolution cover art directly from Discogs API across Album, Song, and Artist tag editors, with 1-tap auto-fill for album title, artist, year, genre, label, track count, and cover artwork.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Album Art Theme",
                    description = "New theme choice in Settings and Onboarding that dynamically extracts Surface background, Primary foreground, and a 3rd Highlight accent color from the active track's album art, with automatic contrast safety and Auto theme fallback.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Move Bottom Buttons to Top Preference",
                    description = "Option in Settings → Library and Onboarding to position detail screen floating navigation and menu buttons at the top or bottom of the screen.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Unique Settings Icons & Split-Screen Web Search",
                    description = "Assigned distinct vector icons across all 88 settings items and configured external browser links to open side-by-side in split-screen mode on supported devices.",
                    category = ChangeCategory.IMPROVED,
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
