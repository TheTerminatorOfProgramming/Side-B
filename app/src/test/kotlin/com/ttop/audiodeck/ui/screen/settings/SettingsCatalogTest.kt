package com.ttop.audiodeck.ui.screen.settings

import com.ttop.audiodeck.data.remote.github.model.GitHubRelease
import com.ttop.audiodeck.ui.screen.update.UpdateFailureReason
import com.ttop.audiodeck.ui.screen.update.UpdateInstallState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SettingsCatalogTest {

    private fun sampleCategories(): List<SettingsCategorySpec> = listOf(
        SettingsCategorySpec(
            id = SettingsCategoryId.LIBRARY,
            title = "Library",
            iconRes = 1,
            sections = listOf(
                SettingsSectionSpec(
                    id = SettingsCategoryId.LIBRARY,
                    title = "Library",
                    isPrimarySection = true,
                    items = listOf(
                        SettingsItem.ThemeSelector(
                            key = "general_theme",
                            selectedTheme = "md3"
                        ),
                        SettingsItem.ColorPicker(
                            key = "custom_primary",
                            iconRes = 2,
                            title = "Primary color",
                            summary = "Blue (#2196F3)",
                            colorInt = 0xFF2196F3.toInt()
                        ),
                        SettingsItem.Switch(
                            key = "use_folder_art",
                            iconRes = 3,
                            title = "Use folder art",
                            summary = "Load album cover from folder",
                            checked = false
                        )
                    )
                )
            )
        ),
        SettingsCategorySpec(
            id = SettingsCategoryId.LYRICS,
            title = "Lyrics",
            iconRes = 4,
            sections = listOf(
                SettingsSectionSpec(
                    id = SettingsCategoryId.LYRICS,
                    title = "Lyrics",
                    isPrimarySection = true,
                    items = listOf(
                        SettingsItem.Switch(
                            key = "auto_download_lyrics",
                            iconRes = 5,
                            title = "Auto download",
                            summary = "Fetch synced lyrics automatically",
                            checked = true
                        )
                    )
                ),
                SettingsSectionSpec(
                    id = "lyrics_providers",
                    title = "Lyrics Providers",
                    isPrimarySection = false,
                    items = listOf(
                        SettingsItem.Switch(
                            key = "provider_lrclib",
                            iconRes = 6,
                            title = "LRCLIB",
                            summary = "Open lyrics database",
                            checked = true
                        ),
                        SettingsItem.Switch(
                            key = "provider_better_lyrics",
                            iconRes = 7,
                            title = "Better Lyrics",
                            summary = "Word-level synced lyrics",
                            checked = false
                        )
                    )
                )
            )
        ),
        SettingsCategorySpec(
            id = SettingsCategoryId.EXPERIMENTAL,
            title = "Experimental",
            iconRes = 8,
            sections = listOf(
                SettingsSectionSpec(
                    id = SettingsCategoryId.EXPERIMENTAL,
                    title = "Experimental",
                    summary = "These features may be unstable.",
                    isPrimarySection = true,
                    items = listOf(
                        SettingsItem.Slider(
                            key = "crossfade_duration",
                            iconRes = 9,
                            title = "Crossfade",
                            summary = "Smooth transitions between tracks",
                            value = 3,
                            min = 1,
                            max = 10,
                            valueSuffix = " s"
                        ),
                        SettingsItem.TwoButton(
                            key = "debug_actions",
                            iconRes = 10,
                            title = "Cache tools",
                            summary = "Manage image cache",
                            primaryButtonLabel = "Clear",
                            secondaryButtonLabel = "Inspect"
                        ),
                        SettingsItem.Choice(
                            key = "screen_mode",
                            iconRes = 11,
                            title = "Display mode",
                            summary = "Compact",
                            dialogTitle = "Display mode",
                            options = listOf(
                                SettingsChoiceOption("Compact", "compact"),
                                SettingsChoiceOption("Full", "full")
                            ),
                            selectedValue = "compact"
                        ),
                        SettingsItem.Action(
                            key = "about",
                            iconRes = 12,
                            title = "About AudioDeck",
                            summary = "Version 1.0"
                        )
                    )
                )
            )
        )
    )

    @Test
    fun `formatColorSummary formats known and unknown colors with 6-digit hex`() {
        val choices = intArrayOf(0xFF2196F3.toInt(), 0xFF000A1B.toInt())
        val names = arrayOf("Blue", "Deep Navy")

        assertEquals("Blue (#2196F3)", formatColorSummary(0xFF2196F3.toInt(), choices, names))
        assertEquals("Deep Navy (#000A1B)", formatColorSummary(0xFF000A1B.toInt(), choices, names))
        assertEquals("#0000FF", formatColorSummary(0x800000FF.toInt(), choices, names))
    }

    @Test
    fun `matchesQuery checks title and summary across interactive item types`() {
        val categories = sampleCategories()
        val libraryItems = categories[0].sections[0].items
        val expItems = categories[2].sections[0].items

        val header = SettingsItem.SectionHeader(key = "h", title = "Library", summary = "Desc")
        assertTrue(header.matchesQuery(""))
        assertFalse(header.matchesQuery("library"))

        // ThemeSelector never matches non-empty queries directly
        assertFalse(libraryItems[0].matchesQuery("theme"))
        assertTrue(libraryItems[0].matchesQuery(""))

        // ColorPicker, Switch, Slider, TwoButton, Choice, Action
        assertTrue(libraryItems[1].matchesQuery("2196f3"))
        assertTrue(libraryItems[2].matchesQuery("album cover"))
        assertTrue(expItems[0].matchesQuery("crossfade"))
        assertTrue(expItems[1].matchesQuery("image cache"))
        assertTrue(expItems[2].matchesQuery("compact"))
        assertTrue(expItems[3].matchesQuery("version 1.0"))
        assertFalse(expItems[3].matchesQuery("nonexistent"))
    }

    @Test
    fun `countCategoryMatches counts matching items, sections, and categories`() {
        val categories = sampleCategories()
        val lyrics = categories[1]

        assertEquals(0, countCategoryMatches(lyrics, ""))
        assertEquals(0, countCategoryMatches(lyrics, "   "))
        // Matches category title -> all 3 items across both sections
        assertEquals(3, countCategoryMatches(lyrics, "lyrics"))
        // Matches secondary section title -> both items in Lyrics Providers
        assertEquals(2, countCategoryMatches(lyrics, "providers"))
        // Matches single item summary
        assertEquals(1, countCategoryMatches(lyrics, "word-level"))
        // No match
        assertEquals(0, countCategoryMatches(lyrics, "bluetooth"))
    }

    @Test
    fun `filterCategoryItems unwraps primary header in two-pane while preserving summary and sub-sections`() {
        val categories = sampleCategories()
        val lyrics = categories[1]
        val experimental = categories[2]

        // Lyrics two-pane (unwrapped): primary header omitted, secondary "Lyrics Providers" header kept
        val lyricsTwoPane = filterCategoryItems(lyrics, query = "", unwrapPrimaryHeader = true)
        assertFalse(lyricsTwoPane.any { it is SettingsItem.SectionHeader && it.title == "Lyrics" })
        assertTrue(lyricsTwoPane.any { it is SettingsItem.SectionHeader && it.title == "Lyrics Providers" })
        assertEquals(4, lyricsTwoPane.size) // 1 primary item + 1 subheader + 2 provider items

        // Lyrics single-pane: both headers kept
        val lyricsSinglePane = filterCategoryItems(lyrics, query = "", unwrapPrimaryHeader = false)
        assertTrue(lyricsSinglePane.any { it is SettingsItem.SectionHeader && it.title == "Lyrics" })
        assertTrue(lyricsSinglePane.any { it is SettingsItem.SectionHeader && it.title == "Lyrics Providers" })
        assertEquals(5, lyricsSinglePane.size)

        // Experimental two-pane: primary title omitted, but warning summary header retained
        val expTwoPane = filterCategoryItems(experimental, query = "", unwrapPrimaryHeader = true)
        val firstRow = expTwoPane.first() as SettingsItem.SectionHeader
        assertNull(firstRow.title)
        assertEquals("These features may be unstable.", firstRow.summary)

        // Filtering hides non-matching sections
        val filteredLyrics = filterCategoryItems(lyrics, query = "lrclib", unwrapPrimaryHeader = false)
        assertEquals(2, filteredLyrics.size)
        assertEquals("Lyrics Providers", (filteredLyrics[0] as SettingsItem.SectionHeader).title)
        assertEquals("provider_lrclib", filteredLyrics[1].key)
    }

    @Test
    fun `buildSinglePaneItems tags rows with categoryId and omits non-matching categories`() {
        val categories = sampleCategories()

        val allRows = buildSinglePaneItems(categories, query = "")
        assertTrue(allRows.any { it.categoryId == SettingsCategoryId.LIBRARY })
        assertTrue(allRows.any { it.categoryId == SettingsCategoryId.LYRICS })
        assertTrue(allRows.any { it.categoryId == SettingsCategoryId.EXPERIMENTAL })

        val filteredRows = buildSinglePaneItems(categories, query = "crossfade")
        assertEquals(2, filteredRows.size) // SectionHeader + Slider
        assertTrue(filteredRows.all { it.categoryId == SettingsCategoryId.EXPERIMENTAL })
    }

    @Test
    fun `resolveTwoPaneSelectedCategoryId auto-switches on search when current has zero matches`() {
        val categories = sampleCategories()

        assertNull(resolveTwoPaneSelectedCategoryId(emptyList(), SettingsCategoryId.LIBRARY, ""))
        assertEquals(
            SettingsCategoryId.LIBRARY,
            resolveTwoPaneSelectedCategoryId(categories, null, "")
        )
        assertEquals(
            SettingsCategoryId.LYRICS,
            resolveTwoPaneSelectedCategoryId(categories, SettingsCategoryId.LYRICS, "")
        )
        // Current category (LIBRARY) has no match for "lrclib" -> switches to LYRICS
        assertEquals(
            SettingsCategoryId.LYRICS,
            resolveTwoPaneSelectedCategoryId(categories, SettingsCategoryId.LIBRARY, "lrclib")
        )
        // Current category (EXPERIMENTAL) already matches "crossfade" -> stays on EXPERIMENTAL
        assertEquals(
            SettingsCategoryId.EXPERIMENTAL,
            resolveTwoPaneSelectedCategoryId(categories, SettingsCategoryId.EXPERIMENTAL, "crossfade")
        )
        // Nothing matches anywhere -> stays on current selection
        assertEquals(
            SettingsCategoryId.LYRICS,
            resolveTwoPaneSelectedCategoryId(categories, SettingsCategoryId.LYRICS, "zzzzzz")
        )
    }

    @Test
    fun `computeTwoPaneGeometry computes flat responsive split and foldable hinge in LTR and RTL`() {
        // Invalid container width falls back to minimum
        assertEquals(
            TwoPaneGeometry(leftPaneWidthPx = 220, dividerWidthPx = 2),
            computeTwoPaneGeometry(
                containerWidthPx = 0,
                containerLeftInWindowPx = 0,
                isRtl = false,
                minLeftPanePx = 220,
                maxFlatLeftPanePx = 360,
                minRightPanePx = 320,
                defaultDividerWidthPx = 2
            )
        )

        // Flat tablet: 30% of 1000px = 300px (within [220, 360])
        assertEquals(
            TwoPaneGeometry(leftPaneWidthPx = 300, dividerWidthPx = 2),
            computeTwoPaneGeometry(
                containerWidthPx = 1000,
                containerLeftInWindowPx = 80,
                isRtl = false,
                minLeftPanePx = 220,
                maxFlatLeftPanePx = 360,
                minRightPanePx = 320,
                defaultDividerWidthPx = 2
            )
        )

        // Wide flat desktop: 30% of 2000px = 600px -> clamped to maxFlatLeftPanePx (360)
        assertEquals(
            TwoPaneGeometry(leftPaneWidthPx = 360, dividerWidthPx = 2),
            computeTwoPaneGeometry(
                containerWidthPx = 2000,
                containerLeftInWindowPx = 0,
                isRtl = false,
                minLeftPanePx = 220,
                maxFlatLeftPanePx = 360,
                minRightPanePx = 320,
                defaultDividerWidthPx = 2
            )
        )

        // Foldable vertical hinge in LTR: container [80..1080], fold [520..540]
        // startPaneToFold = 520 - 80 = 440, foldWidth = 20, remaining = 1000 - 440 - 20 = 540
        assertEquals(
            TwoPaneGeometry(leftPaneWidthPx = 440, dividerWidthPx = 20),
            computeTwoPaneGeometry(
                containerWidthPx = 1000,
                containerLeftInWindowPx = 80,
                isRtl = false,
                minLeftPanePx = 220,
                maxFlatLeftPanePx = 360,
                minRightPanePx = 320,
                defaultDividerWidthPx = 2,
                verticalFoldLeftPx = 520,
                verticalFoldRightPx = 540
            )
        )

        // Foldable vertical hinge in RTL: container [80..1080], fold [520..540]
        // startPaneToFold = (80 + 1000) - 540 = 540, foldWidth = 20, remaining = 1000 - 540 - 20 = 440
        assertEquals(
            TwoPaneGeometry(leftPaneWidthPx = 540, dividerWidthPx = 20),
            computeTwoPaneGeometry(
                containerWidthPx = 1000,
                containerLeftInWindowPx = 80,
                isRtl = true,
                minLeftPanePx = 220,
                maxFlatLeftPanePx = 360,
                minRightPanePx = 320,
                defaultDividerWidthPx = 2,
                verticalFoldLeftPx = 520,
                verticalFoldRightPx = 540
            )
        )

        // Fold too close to start edge (startPaneToFold = 100 < minLeftPanePx 220) -> fallback to flat 30%
        assertEquals(
            TwoPaneGeometry(leftPaneWidthPx = 300, dividerWidthPx = 2),
            computeTwoPaneGeometry(
                containerWidthPx = 1000,
                containerLeftInWindowPx = 0,
                isRtl = false,
                minLeftPanePx = 220,
                maxFlatLeftPanePx = 360,
                minRightPanePx = 320,
                defaultDividerWidthPx = 2,
                verticalFoldLeftPx = 100,
                verticalFoldRightPx = 120
            )
        )
    }

    @Test
    fun `album art to custom theme action carries preview swatches and matches search queries`() {
        val action = SettingsItem.Action(
            key = KEY_USE_ALBUM_ART_COLORS_FOR_CUSTOM_THEME,
            iconRes = 1,
            title = "Use Album Art Theme Colors",
            summary = "Apply the current Album Art theme colors to your Custom Theme",
            enabled = true,
            previewColors = listOf(0xFF102030.toInt(), 0xFFF5F5F5.toInt(), 0xFFF0C040.toInt())
        )

        assertEquals(3, action.previewColors.size)
        assertTrue(action.matchesQuery("album art"))
        assertTrue(action.matchesQuery("custom theme"))
        assertFalse(action.matchesQuery("bluetooth"))
    }

    @Test
    fun `hasActiveUpdateDialogState identifies active download and install states`() {
        val release = GitHubRelease(
            name = "AudioDeck 3.4.0",
            tag = "3.4.0",
            url = "https://github.com/TheTerminatorOfProgramming/AudioDeckReleases/releases/tag/3.4.0",
            date = "2026-12-22T00:00:00Z",
            body = "Notes",
            downloads = emptyList()
        )
        val apk = File("AudioDeck-3.4.0.apk")

        assertFalse(hasActiveUpdateDialogState(UpdateInstallState.Idle))
        assertFalse(hasActiveUpdateDialogState(UpdateInstallState.Installed(release)))

        assertTrue(
            hasActiveUpdateDialogState(
                UpdateInstallState.Downloading(release, apk.name, 512L, 1024L)
            )
        )
        assertTrue(hasActiveUpdateDialogState(UpdateInstallState.ReadyToInstall(release, apk)))
        assertTrue(hasActiveUpdateDialogState(UpdateInstallState.Installing(release, apk)))
        assertTrue(hasActiveUpdateDialogState(UpdateInstallState.PermissionRequired(release, apk)))
        assertTrue(
            hasActiveUpdateDialogState(
                UpdateInstallState.Failed(release, UpdateFailureReason.NETWORK_ERROR)
            )
        )
    }
}
