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
            subtitle = "Full Jetpack Compose redesign, Bit-Perfect USB DAC audio, floating navigation & alphabet bar chrome, custom multi-format library scanner with auto-added Music folder, Album Art to Custom Theme colors, Discogs API, Limited & Full modes, 4-way dockable queue, and experimental UI effects, song trivia & music videos",
            items = listOf(
                ChangelogItem(
                    title = "Full Jetpack Compose Redesign & New Player Styles",
                    description = "Rebuilt Now Playing, Miniplayer, Library tabs, Search, and Detail screens in Jetpack Compose with new Bento, Dock, and Fade styles alongside Card and Classic, plus unified portrait and landscape layouts.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Bit-Perfect USB DAC Audio",
                    description = "Deliver bit-exact audio straight to compatible USB DACs with automatic per-track sample rate, channel count, and PCM bit-depth matching—toggle globally in Sound Settings or per device in Equalizer, with automatic bypass of EQ, Balance, ReplayGain, Skip Silence, and Tempo while active.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Pause on Zero Volume",
                    description = "Enabled by default (configurable in Settings → Playback) to automatically pause playback when media volume is muted and resume when volume is raised (automatically bypassed while casting).",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Floating Navigation Chrome & Capsule Alphabet Bar",
                    description = "Replaced legacy navigation bars with a floating swipe-to-switch bottom bar on phones featuring adaptive stadium tab pills (and an expanding active-label pill when displaying many tabs), a collapsible floating navigation rail on tablets & foldables, a floating rounded Miniplayer with smooth expandable player panel, a matching capsule Alphabet Index Bar with a sliding selection pill, and a Hide Navigation Labels option.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Custom Library Scanner & Auto-Added Music Folder",
                    description = "Built a fast TagLib- and Room-backed library scanner that automatically adds your internal storage Music folder on first launch, with automatic incremental background rescans on app return and optional extra folder selection during onboarding or in Settings → Choose Library Folders.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Comprehensive Audio Format Support",
                    description = "Added full playback, TagLib metadata indexing, waveform, and ReplayGain support for MP3, FLAC, Opus, Ogg Vorbis, AAC/M4A/ALAC, WAV, AIFF, WMA, Matroska/WebM, AC-3/E-AC-3, DSD, APE, WavPack, Musepack, and MIDI.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Album Art Theme & Copy Colors to Custom Theme",
                    description = "Dynamically extract Surface, Primary, and Highlight colors from the active track's album art with contrast safety, and copy those live colors straight into your Custom Theme with one tap (with color swatch previews) in Settings → Library.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Limited & Full Experience Modes",
                    description = "Choose between Limited Experience—a streamlined Classic player with App Theme colors, viewable lyrics, and essential settings—and Full Experience during onboarding or anytime in Settings → Advanced.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Discogs API Integration & Tag Auto-Fill",
                    description = "Search release metadata and high-resolution cover art directly from Discogs API across Album, Song, and Artist tag editors, with 1-tap auto-fill for album title, artist, year, genre, label, track count, and cover artwork.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Tag Editors & Lyrics Editor Floating Controls",
                    description = "Converted Tag Editors and Lyrics Editor to use floating action controls and unified bottom sheet menus with a centered header, combining Save, MusicBrainz, Discogs, and Lyrics actions.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "4-Way Dockable Queue & Always Show Queue",
                    description = "Dock the playing queue to the Top, Right, Bottom, or Left from the new Queue Settings submenu, or enable Always Show Queue on tablets, foldables, and landscape layouts to keep the queue panel open automatically.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "Move Bottom Buttons to Top Preference",
                    description = "Option in Settings → Library and Onboarding to position detail screen floating navigation and menu buttons at the top or bottom of the screen.",
                    category = ChangeCategory.NEW,
                ),
                ChangelogItem(
                    title = "UI Effects (Frosted & Liquid Glass)",
                    description = "Choose from Frosted Glass, Liquid Glass, Ambient Glow, Soft Depth, and Brushed Metal in Experimental settings—featuring real-time backdrop blur and refraction across players, miniplayer, navigation bars, alphabet bar, floating controls, menus, and bottom sheets.",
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
                    description = "Moved detail screen navigation to floating bottom-left Back and bottom-right Menu buttons styled to match the floating navigation bar chrome, aligned the library quick-menu button to the bottom right so it stays visible while scrolling, and unified bottom-sheet menu colors across the app.",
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
                    title = "Centered Synced Lyrics, Bottom Lyrics Controls & Card Player Polish",
                    description = "Active synced lyrics now auto-scroll to the vertical center of the lyrics area with Editor and Sync Delay controls anchored cleanly near the bottom (adapting automatically to the Card player's floating control card), the Card player always keeps the Favorite button visible when lyrics are open, and Shuffle is enabled by default.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Smooth ReplayGain, Tag Preservation & Internal Music Editing",
                    description = "Added smooth 10 ms ReplayGain ramping, exact 0.0 dB vs. untagged track detection, ReplayGain tag preservation during metadata edits, and direct tag/lyrics writing for tracks in the auto-added internal Music folder via MediaStore.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Faster Library Browsing, Live Dynamic Colors & Backup Security",
                    description = "Eliminated redundant folder queries with batched Room pruning, enabled live Material You dynamic color updates, upgraded credential storage to Android Keystore AES-GCM, and improved backup/restore with path-based lyrics preservation and M3U export path feedback.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Two-Pane Library, Home Header & Persistent Menus",
                    description = "Standardized library tabs to a clean list layout (with up to 3-column Tracks grid on large screens), streamlined the Home screen header to an auto-sizing time-of-day greeting, moved the Alphabet Index Bar to the screen edge on large master-detail layouts, kept split-pane selection highlighting always on with concise empty-pane prompts, and kept top-level menus open when toggling options.",
                    category = ChangeCategory.IMPROVED,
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
                    title = "Search Redesign, Full-Width Large-Screen Bar & Haptic Polish",
                    description = "Refined search experience with a full-width bottom search bar and filter chips spanning across both panes on tablets and foldables, automatic right-pane reset when the selected item leaves the results or active filter, two-pane tablet haptics, bottom-sheet menu haptics, smoother player sheet color transitions, and reduced memory usage.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Unique Settings Icons & Split-Screen Web Search",
                    description = "Assigned distinct vector icons across all settings items and configured external browser links to open side-by-side in split-screen mode on supported devices.",
                    category = ChangeCategory.IMPROVED,
                ),
                ChangelogItem(
                    title = "Audio Engine, Equalizer, Format & Resumption Fixes",
                    description = "Fixed ReplayGain Off mode coercion and equalizer session thread safety, added native AIFF PCM decoding with fallback ReplayGain/waveform decoding and Opus decoder retries, and fixed media resumption & the Resume Playback shortcut without auto-playing on normal app launch.",
                    category = ChangeCategory.FIXED,
                ),
                ChangelogItem(
                    title = "Playback, Crossfade, Sleep Timer, Cast & Startup Stability",
                    description = "Fixed extending the Sleep Timer from Pending Quit and its conflict with Play/Pause Fade, preserved pending queue saves across immediate writes, fixed queue reordering, OpenShuffleMode.Remember, headset multi-click cancellation, Cast CORS preflight and shuffle/repeat controls, hardened Cast server caching and LAN IP selection, and resolved a main-thread startup database crash.",
                    category = ChangeCategory.FIXED,
                ),
                ChangelogItem(
                    title = "Library, Search, Lyrics, Dashboard & UI Fixes",
                    description = "Fixed SQLite LIKE wildcard escaping in search, Room-backed folder playlist auto-sync, folder cover art and synced lyrics lookups, Card player display-cutout bottom lyrics button placement, stale search detail pane clearing, Deezer artist pagination, Car Dock independence from Desk Mode, UpdateDialog lifecycle safety, YouTube captions display, App Theme cache invalidation, saved Queue Position state, alphabet bar centering, and external audio URI playback.",
                    category = ChangeCategory.FIXED,
                ),
                ChangelogItem(
                    title = "Background Music Video & Audio Recovery Fixes",
                    description = "Resolved media session state retention when stopping background music videos, ensuring ExoPlayer audio playback and volume resume with full sound without requiring an app restart.",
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
