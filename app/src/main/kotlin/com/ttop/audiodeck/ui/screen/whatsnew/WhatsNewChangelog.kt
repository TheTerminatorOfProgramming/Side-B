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
            versionName = "3.5.0",
            subtitle = "Side-B rebrand, subfolder exclusions, external equalizer picker, live nav bar swipe, floating chrome polish, and broad playback, lyrics, equalizer & reliability fixes",
            items = listOf(
                ChangelogItem(
                    title = "Welcome to Side-B",
                    description = "Rebranded from AudioDeck to Side-B with updated adaptive launcher icons, notification icons, app shortcut icons (Resume, Dashboard, and Playlists), and a dedicated Side-B Telegram link while preserving seamless upgrades.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Exclude Subfolders",
                    description = "Exclude specific subfolders inside any selected music folder from Library Folders, folder menus, or during onboarding, and re-include them anytime without removing the parent folder.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "External Equalizer Picker",
                    description = "Choose your preferred installed third-party or system equalizer app from Settings or the Equalizer overflow menu, with automatic fallback to the device's default equalizer.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Dedicated Onboarding Music Folders Step",
                    description = "Manage music folders and subfolder exclusions in a dedicated onboarding step—including the option to remove the auto-added default Music folder before scanning.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Live Navigation Bar Swipe",
                    description = "Drag smoothly across the floating bottom navigation bar or navigation rail to switch screens live as you pass over each tab with haptic feedback.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Stronger Floating Chrome & Home Card Borders",
                    description = "Increased border thickness, rim contrast, and opacity across the floating navigation bar, rail, miniplayer, alphabet index bar, and Home cards for clearer legibility across all UI effects.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Large-Screen Side Queue & Style Previews",
                    description = "Docked the side queue to the Left by default and kept it always visible on tablets and foldables (hiding redundant queue buttons), and updated Now Playing style live previews to mirror real tablet side-queue overlays and info chips.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Local-First Music Videos Default",
                    description = "Music Video Source now defaults to checking local music videos first before falling back to YouTube.",
                    category = ChangeCategory.IMPROVED,
                    isExperimental = true,
                ),
                ChangelogItem(
                    title = "Startup Backup Folder Recovery",
                    description = "Automatically verifies on startup that your backup folder is still accessible and prompts you to pick a new folder if it was deleted, moved, or lost permission.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Equalizer, ReplayGain & Audio Engine Fixes",
                    description = "Fixed built-in equalizer activation, Pro Mode and profile switching band-count races, large profile JSON imports, AutoEQ profile header parsing, special-character URL encoding, atomic database updates, and button height, ReplayGain scan error recovery (plus onboarding EQ support), mono balance bypass, and malformed AIFF/AIFF-C sample handling.",
                    category = ChangeCategory.FIXED,
                ),
                ChangelogItem(
                    title = "Playback, Crossfade, Smart Shuffle & Connected Fixes",
                    description = "Prevented unintended auto-resume across Bluetooth, Android Auto, System UI, Wear OS, and zero-volume routes while restoring idle/ended Bluetooth & Android Auto resume and headset controls while casting; fixed crossfade abort on track errors/end, Repeat One and stop-after-track crossfade guards, fade-in on new tracks, Smart Shuffle recency weighting (Recently Added & Combined), Sleep Timer shake-to-extend during finish-last-track, atomic queue and shuffle-order restoration, and idle widget playback resume.",
                    category = ChangeCategory.FIXED,
                ),
                ChangelogItem(
                    title = "Lyrics, Trivia, Scrobbling & YouTube Captions Fixes",
                    description = "Fixed Skip to First Vocal synced-lyrics fallback, Lyrics Editor empty-tab writes and download edge cases, LRC same-timestamp translation preservation, LRCLIB duration matching, TTML fractional timestamps and plain-text word spacing, Lyrically search URL encoding, fallback resilience, and network timeouts, >4 KB lyrics encoding detection and offset cleanup, MusicBrainz recording & Song Trivia credits lookups, Last.fm error parsing and credential cleanup, and YouTube caption error caching and emoji/Unicode entity decoding.",
                    category = ChangeCategory.FIXED,
                ),
                ChangelogItem(
                    title = "Tag Editor, Search, Playlists, Backup & Scanner Fixes",
                    description = "Fixed case-insensitive Vorbis/FLAC/Opus tag editing and clearing, Batch Tag Editor cover art compression and separated Disc / Total Discs fields, in-artist search with split multi-artist tags and Various Artists, playlist import/edit/delete dialogs, serialized library scanner reindexing and URI cache warming, SAF backup listing null safety, failed backup cleanup, device-local EQ hardware key preservation, custom artist/playlist image cleanup, M3U exports, in-app update cancellation, and Android Auto browsing.",
                    category = ChangeCategory.FIXED,
                ),
                ChangelogItem(
                    title = "Dialogs, Bottom Sheets, Theme Colors & Startup Fixes",
                    description = "Made the Sleep Timer bottom sheet open fully expanded, fixed App Notice and bottom sheet theme colors and badge contrast, improved muted album palette swatch selection, fixed Queue, Web Search, Library Categories, and Now Playing Extra Info dialogs, hardened Compose lifecycle disposal in dialogs, and stabilized startup onboarding redirects.",
                    category = ChangeCategory.FIXED,
                ),
            ),
        ),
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
                    description = "Download, verify, and install GitHub updates directly inside Side-B with live progress, notifications, and retry controls.",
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
