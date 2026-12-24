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
            versionName = "3.4.0",
            subtitle = "Local & restricted music videos, in-app update installer, queue stop badge, onboarding ReplayGain, and stability fixes",
            items = listOf(
                ChangelogItem(
                    title = "Local & Restricted Music Videos",
                    description = "Play local music videos from your song folder or a separate folder in fullscreen, pick from unified Music Video Source options, and watch embed-restricted or age-restricted YouTube videos via watch-page fallback and in-app sign-in.",
                    category = ChangeCategory.NEW,
                    isExperimental = true,
                ),
                ChangelogItem(
                    title = "In-App Update Installer",
                    description = "Download, verify, and install GitHub updates directly inside AudioDeck with live progress, notifications, and retry controls.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Queue Stop-After Indicator",
                    description = "See a tappable stop badge on the targeted row in the playing queue—working across shuffled queues—to spot or cancel \"Stop after this track\" at a glance.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Onboarding ReplayGain Scanner",
                    description = "Scan your library for ReplayGain loudness tags directly during initial setup with MediaStore write-permission prompts and live scan progress.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Sound, Sleep Timer & Lyrics Controls",
                    description = "Highlighted active Speed & Pitch and Sleep Timer presets, fixed locked pitch visibility, widened the lyrics delay pill with a one-tap Reset chip, and added live scrubbing timestamps in Audio Preview.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Backup & Restore Polish",
                    description = "Added a tappable active folder indicator, clearer Create vs. Open button hierarchy, a Change Folder empty-state action, and themed progress spinners.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Help Changelog & Dynamic Telegram Links",
                    description = "Reopen the What's New changelog anytime from Settings → Help & Updates, and open dynamically updated Telegram links from the About sheet without requiring an app update.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Audio-Only Library, Equalizer & Status Bar Fixes",
                    description = "Excluded video files from the song list so only audio formats are indexed, hardened equalizer audio session attachment across track changes, aligned cover lyrics cleanly, and kept status bar colors consistent when opening menus, dialogs, and bottom sheets.",
                    category = ChangeCategory.FIXED,
                ),
                ChangelogItem(
                    title = "Playback, Crossfade & Stop-After Fixes",
                    description = "Cleanly aborted active crossfades on skips and queue edits, preserved stop-after targets across queue reorders, and synced player progress, speed, and Material 3 sliders.",
                    category = ChangeCategory.FIXED,
                ),
                ChangelogItem(
                    title = "Scanner, Lyrics & Backup Stability",
                    description = "Hardened incremental SAF folder scanning, fixed Lyrics editor and delay offset thread safety, preserved device-local folder grants on restore, and prevented duplicate playlist entries.",
                    category = ChangeCategory.FIXED,
                ),
            ),
        ),
        ChangelogRelease(
            versionName = "3.3.0",
            subtitle = "Large-screen Fade & Classic player polish and haptic fix",
            items = listOf(
                ChangelogItem(
                    title = "Fade Player Full-Bleed Blurred Side Queue",
                    description = "Extended Fade player album artwork edge-to-edge behind the docked side queue on tablets and foldables with the same surface-tinted blur backdrop as Card, plus properly inset cover lyrics.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Classic Player Large-Screen Artwork",
                    description = "Slightly reduced the Classic player's framed album art size on large devices for a more balanced layout without affecting phones, lyrics, or music videos.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Style Menu Haptic Feedback",
                    description = "Fixed the Style option in the Now Playing menu triggering multiple haptic feedbacks when opening the style picker.",
                    category = ChangeCategory.FIXED,
                ),
            ),
        ),
        ChangelogRelease(
            versionName = "3.2.0",
            subtitle = "Full Jetpack Compose redesign, Bit-Perfect USB DAC audio, custom library scanner, Album Art theming, dockable queue, and experimental features",
            items = listOf(
                ChangelogItem(
                    title = "Jetpack Compose Redesign",
                    description = "Rebuilt the player, library, search, settings, and tag editor UI in Jetpack Compose with new Bento, Card, Dock, and Fade player styles.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Bit-Perfect USB DAC Audio",
                    description = "Deliver bit-exact audio to compatible USB DACs with automatic sample-rate and bit-depth matching, bypassing DSP while active.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Custom Multi-Format Library Scanner",
                    description = "Fast Room- and TagLib-backed scanner with automatic internal Music folder indexing and support for FLAC, Opus, ALAC, WAV, AIFF, DSD, APE, and more.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Floating Navigation Chrome",
                    description = "Swipe-to-switch floating bottom bar on phones, collapsible navigation rail on tablets and foldables, and a floating rounded miniplayer.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Capsule Alphabet Index Bar",
                    description = "Top-anchored, color-matched capsule Alphabet Bar with a docked library menu button and drag letter preview bubble.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "4-Way Dockable Queue",
                    description = "Dock the live playback queue to the Top, Right, Bottom, or Left, keep it Always Visible on large screens, and manage queue options from Queue Settings.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Album Art Theme",
                    description = "Dynamically extract Surface, Primary, and Highlight colors from the active track's album art, with one-tap copy to Custom Theme.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Experience Modes",
                    description = "Switch anytime between Full Experience and a streamlined Limited Experience with a clean Classic player and essential settings.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Discogs API Tag Lookup",
                    description = "Search releases and high-resolution cover art from Discogs directly in the tag editors with one-tap auto-fill.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Audio Crossfade",
                    description = "Smoothly fade between consecutive tracks with a configurable 1–10 second duration in Playback settings.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "UI Effects",
                    description = "Try Frosted Glass, Liquid Glass, Ambient Glow, Soft Depth, and Brushed Metal with real-time blur and refraction across the app.",
                    category = ChangeCategory.NEW,
                    isExperimental = true,
                ),
                ChangelogItem(
                    title = "In-App Music Videos",
                    description = "Watch matching YouTube music videos inside Now Playing with toggleable captions and match switching.",
                    category = ChangeCategory.NEW,
                    isExperimental = true,
                ),
                ChangelogItem(
                    title = "Song Trivia",
                    description = "Explore track stories, liner notes, and fun facts from Wikipedia, Last.fm, and MusicBrainz right from Now Playing.",
                    category = ChangeCategory.NEW,
                    isExperimental = true,
                ),
                ChangelogItem(
                    title = "Two-Pane Large-Screen Layout",
                    description = "Unified two-pane menus, foldable unfold handoff into the right pane, outline selection highlights, and a full-bleed blurred side queue backdrop in the Card player.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Synced Lyrics Experience",
                    description = "Vertically centered active lyrics, bottom editor and sync-delay controls, and optional two-finger pinch-to-resize in Now Playing and Desk Mode.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Multi-Genre & Artist Pages",
                    description = "Automatic multi-genre tag parsing with case-insensitive deduplication, plus dedicated Singles sections on artist detail pages.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Persistent Menus",
                    description = "Top-level menus and submenus now stay open until manually closed, updating checkmarks and enabled states in place.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Audio Engine Stability",
                    description = "Fixed ReplayGain and equalizer thread safety, AIFF and Opus decoding, Sleep Timer fade conflicts, Cast playback, and background music video audio recovery.",
                    category = ChangeCategory.FIXED,
                ),
                ChangelogItem(
                    title = "Library & Navigation Stability",
                    description = "Fixed two-pane fragment switching crashes, missing artist albums, search wildcard handling, folder playlist sync, and external audio URI playback.",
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
