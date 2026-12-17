/*
 * Copyright (c) 2024 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ttop.audiodeck.ui.screen.settings

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowLayoutInfo
import com.ttop.audiodeck.R
import com.ttop.audiodeck.ui.component.compose.LocalUiEffectBackdrop
import com.ttop.audiodeck.ui.component.compose.rememberUiEffectBackdropState
import com.ttop.audiodeck.ui.component.compose.uiEffectBackdropSource
import com.ttop.audiodeck.util.GeneralTheme
import kotlin.math.roundToInt

/**
 * Root Jetpack Compose Settings screen supporting both single-pane (phone) and two-pane
 * (tablet/foldable) layouts with live search, foldable hinge alignment, and bottom-nav/mini-player
 * & IME inset handling.
 */
@Composable
fun SettingsScreen(
    categories: List<SettingsCategorySpec>,
    isTwoPane: Boolean,
    hideSearchBar: Boolean,
    rootBottomMargin: Dp,
    windowLayoutInfo: WindowLayoutInfo?,
    callbacks: SettingsCallbacks,
    modifier: Modifier = Modifier,
    initialSelectedCategoryId: String? = null,
    initialSearchQuery: String = ""
) {
    val colors = rememberSettingsThemeColors()
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current

    var selectedCategoryId by rememberSaveable {
        mutableStateOf(initialSelectedCategoryId ?: categories.firstOrNull()?.id)
    }
    var searchQuery by rememberSaveable { mutableStateOf(initialSearchQuery) }
    var activeChoiceKey by rememberSaveable { mutableStateOf<String?>(null) }
    val activeChoiceItem = remember(categories, activeChoiceKey) {
        val key = activeChoiceKey ?: return@remember null
        categories.asSequence()
            .flatMap { it.sections.asSequence() }
            .flatMap { it.items.asSequence() }
            .filterIsInstance<SettingsItem.Choice>()
            .firstOrNull { it.key == key }
    }

    val normalizedQuery = remember(searchQuery) { searchQuery.trim().lowercase() }

    // Keep selectedCategoryId valid across experimental toggle or search auto-switching in two-pane mode
    val effectiveSelectedCategoryId = remember(categories, selectedCategoryId, normalizedQuery, isTwoPane) {
        if (isTwoPane) {
            resolveTwoPaneSelectedCategoryId(categories, selectedCategoryId, normalizedQuery)
        } else {
            categories.firstOrNull { it.id == selectedCategoryId }?.id ?: categories.firstOrNull()?.id
        }
    }
    LaunchedEffect(effectiveSelectedCategoryId, isTwoPane) {
        if (isTwoPane && effectiveSelectedCategoryId != null && effectiveSelectedCategoryId != selectedCategoryId) {
            selectedCategoryId = effectiveSelectedCategoryId
        }
    }

    // Replicate XML window insets: statusBars top, horizontal systemBars|displayCutout (zeroing start on tablet for nav rail)
    val statusBarTopDp = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val navBarBottomDp = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    val horizInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val rawLeftDp = with(density) { horizInsets.getLeft(density, layoutDirection).toDp() }
    val rawRightDp = with(density) { horizInsets.getRight(density, layoutDirection).toDp() }
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val leftPaddingDp = if (isTwoPane && !isRtl) 0.dp else rawLeftDp
    val rightPaddingDp = if (isTwoPane && isRtl) 0.dp else rawRightDp

    val totalBottomClearance = rootBottomMargin + navBarBottomDp
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val totalBottomClearancePx = with(density) { totalBottomClearance.roundToPx() }.coerceAtLeast(0)
    val searchCardBottomPaddingDp = with(density) {
        maxOf(imeBottomPx, totalBottomClearancePx).coerceAtLeast(0).toDp() + 12.dp
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .padding(
                top = statusBarTopDp,
                start = if (isRtl) rightPaddingDp else leftPaddingDp,
                end = if (isRtl) leftPaddingDp else rightPaddingDp
            )
    ) {
        if (isTwoPane) {
            TwoPaneSettingsContent(
                categories = categories,
                selectedCategoryId = effectiveSelectedCategoryId,
                searchQuery = searchQuery,
                normalizedQuery = normalizedQuery,
                hideSearchBar = hideSearchBar,
                totalBottomClearance = totalBottomClearance,
                searchCardBottomPadding = searchCardBottomPaddingDp,
                windowLayoutInfo = windowLayoutInfo,
                colors = colors,
                onSelectCategory = { selectedCategoryId = it },
                onSearchQueryChange = { searchQuery = it },
                onChoiceClick = { activeChoiceKey = it.key },
                callbacks = callbacks
            )
        } else {
            SinglePaneSettingsContent(
                categories = categories,
                selectedCategoryId = effectiveSelectedCategoryId,
                searchQuery = searchQuery,
                normalizedQuery = normalizedQuery,
                hideSearchBar = hideSearchBar,
                totalBottomClearance = totalBottomClearance,
                searchCardBottomPadding = searchCardBottomPaddingDp,
                colors = colors,
                onVisibleCategoryChanged = { selectedCategoryId = it },
                onSearchQueryChange = { searchQuery = it },
                onChoiceClick = { activeChoiceKey = it.key },
                callbacks = callbacks
            )
        }
    }

    activeChoiceItem?.let { choice ->
        SettingsSingleChoiceBottomSheet(
            choice = choice,
            colors = colors,
            onSelect = { selectedValue ->
                activeChoiceKey = null
                callbacks.onChoiceSelected(choice.key, selectedValue)
            },
            onDismiss = { activeChoiceKey = null }
        )
    }
}

@Composable
private fun SinglePaneSettingsContent(
    categories: List<SettingsCategorySpec>,
    selectedCategoryId: String?,
    searchQuery: String,
    normalizedQuery: String,
    hideSearchBar: Boolean,
    totalBottomClearance: Dp,
    searchCardBottomPadding: Dp,
    colors: SettingsThemeColors,
    onVisibleCategoryChanged: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onChoiceClick: (SettingsItem.Choice) -> Unit,
    callbacks: SettingsCallbacks
) {
    val rows = remember(categories, normalizedQuery) {
        buildSinglePaneItems(categories, normalizedQuery)
    }
    val listState = rememberLazyListState()

    // Scroll to preserved category on first composition (e.g., transitioning from two-pane to single-pane)
    var hasRestoredInitialScroll by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!hasRestoredInitialScroll && normalizedQuery.isEmpty() && selectedCategoryId != null) {
            val targetIndex = rows.indexOfFirst { it.categoryId == selectedCategoryId }
            if (targetIndex > 0) {
                listState.scrollToItem(targetIndex)
            }
        }
        hasRestoredInitialScroll = true
    }

    // Track first visible category so folding/unfolding preserves current section
    val firstVisibleCategoryId by remember(rows) {
        derivedStateOf {
            rows.getOrNull(listState.firstVisibleItemIndex)?.categoryId
        }
    }
    LaunchedEffect(firstVisibleCategoryId, normalizedQuery) {
        if (normalizedQuery.isEmpty() && firstVisibleCategoryId != null) {
            onVisibleCategoryChanged(firstVisibleCategoryId!!)
        }
    }

    val backdropState = rememberUiEffectBackdropState()
    CompositionLocalProvider(LocalUiEffectBackdrop provides backdropState) {
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .uiEffectBackdropSource(backdropState),
                contentPadding = PaddingValues(
                    bottom = totalBottomClearance + if (hideSearchBar) 24.dp else 88.dp
                )
            ) {
                items(
                    items = rows,
                    key = { "${it.categoryId}:${it.item.key}" }
                ) { row ->
                    SettingsItemRow(
                        item = row.item,
                        colors = colors,
                        onChoiceClick = onChoiceClick,
                        callbacks = callbacks
                    )
                }
            }

            if (rows.isEmpty() && normalizedQuery.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.no_matching_settings),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .alpha(0.7f)
                        .padding(horizontal = 32.dp)
                        .padding(bottom = totalBottomClearance + 88.dp)
                )
            }

            if (!hideSearchBar) {
                SettingsBottomSearchBar(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    colors = colors,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = searchCardBottomPadding)
                )
            }
        }
    }
}

@Composable
private fun TwoPaneSettingsContent(
    categories: List<SettingsCategorySpec>,
    selectedCategoryId: String?,
    searchQuery: String,
    normalizedQuery: String,
    hideSearchBar: Boolean,
    totalBottomClearance: Dp,
    searchCardBottomPadding: Dp,
    windowLayoutInfo: WindowLayoutInfo?,
    colors: SettingsThemeColors,
    onSelectCategory: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onChoiceClick: (SettingsItem.Choice) -> Unit,
    callbacks: SettingsCallbacks
) {
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    var containerWidthPx by remember { mutableIntStateOf(0) }
    var containerLeftInWindowPx by remember { mutableIntStateOf(0) }

    val matchCountsByCategoryId = remember(categories, normalizedQuery) {
        if (normalizedQuery.isEmpty()) {
            emptyMap()
        } else {
            categories.associate { it.id to countCategoryMatches(it, normalizedQuery) }
        }
    }

    val selectedCategory = remember(categories, selectedCategoryId) {
        categories.firstOrNull { it.id == selectedCategoryId } ?: categories.firstOrNull()
    }

    val detailItems = remember(selectedCategory, normalizedQuery) {
        if (selectedCategory == null) {
            emptyList()
        } else {
            filterCategoryItems(
                category = selectedCategory,
                query = normalizedQuery,
                unwrapPrimaryHeader = true
            )
        }
    }

    val verticalFold = remember(windowLayoutInfo) {
        windowLayoutInfo?.displayFeatures
            ?.asSequence()
            ?.filterIsInstance<FoldingFeature>()
            ?.firstOrNull {
                it.orientation == FoldingFeature.Orientation.VERTICAL &&
                    (it.isSeparating || it.state == FoldingFeature.State.HALF_OPENED)
            }
    }

    val geometry = remember(containerWidthPx, containerLeftInWindowPx, isRtl, verticalFold, density) {
        val minLeftPx = with(density) { 176.dp.roundToPx() }
        val maxFlatLeftPx = with(density) { 260.dp.roundToPx() }
        val minRightPx = with(density) { 240.dp.roundToPx() }
        val defaultDividerPx = with(density) { 2.dp.roundToPx() }
        computeTwoPaneGeometry(
            containerWidthPx = containerWidthPx,
            containerLeftInWindowPx = containerLeftInWindowPx,
            isRtl = isRtl,
            minLeftPanePx = minLeftPx,
            maxFlatLeftPanePx = maxFlatLeftPx,
            minRightPanePx = minRightPx,
            defaultDividerWidthPx = defaultDividerPx,
            verticalFoldLeftPx = verticalFold?.bounds?.left,
            verticalFoldRightPx = verticalFold?.bounds?.right
        )
    }

    val leftPaneWidthDp = if (containerWidthPx > 0) {
        with(density) { geometry.leftPaneWidthPx.toDp() }
    } else {
        216.dp
    }
    val dividerWidthDp = with(density) { geometry.dividerWidthPx.toDp() }

    val railListState = rememberLazyListState()
    val detailListState = rememberLazyListState()

    LaunchedEffect(selectedCategory?.id) {
        val selectedIndex = categories.indexOfFirst { it.id == selectedCategory?.id }
        if (selectedIndex in categories.indices) {
            val visibleIndices = railListState.layoutInfo.visibleItemsInfo.map { it.index }
            if (visibleIndices.isNotEmpty() && selectedIndex !in visibleIndices) {
                railListState.animateScrollToItem(selectedIndex)
            }
        }
        detailListState.scrollToItem(0)
    }

    val listBottomPadding = totalBottomClearance + if (hideSearchBar) 24.dp else 88.dp
    val backdropState = rememberUiEffectBackdropState()

    CompositionLocalProvider(LocalUiEffectBackdrop provides backdropState) {
        Box(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .uiEffectBackdropSource(backdropState)
                    .onGloballyPositioned { coords ->
                        containerWidthPx = coords.size.width
                        containerLeftInWindowPx = coords.positionInWindow().x.roundToInt()
                    }
            ) {
                LazyColumn(
                    state = railListState,
                    modifier = Modifier
                        .width(leftPaneWidthDp)
                        .fillMaxHeight()
                        .background(colors.surface),
                    contentPadding = PaddingValues(top = 8.dp, bottom = listBottomPadding)
                ) {
                    items(
                        items = categories,
                        key = { it.id }
                    ) { category ->
                        SettingsCategoryRailItem(
                            category = category,
                            isSelected = category.id == selectedCategory?.id,
                            isSearching = normalizedQuery.isNotEmpty(),
                            matchCount = matchCountsByCategoryId[category.id] ?: 0,
                            colors = colors,
                            onClick = { onSelectCategory(category.id) }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .width(dividerWidthDp)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .alpha(0.5f)
                            .background(colors.primary)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(colors.surface)
                ) {
                    LazyColumn(
                        state = detailListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = listBottomPadding)
                    ) {
                        items(
                            items = detailItems,
                            key = { "${selectedCategory?.id}:${it.key}" }
                        ) { item ->
                            SettingsItemRow(
                                item = item,
                                colors = colors,
                                onChoiceClick = onChoiceClick,
                                callbacks = callbacks
                            )
                        }
                    }

                    if (detailItems.isEmpty()) {
                        val emptyText = if (normalizedQuery.isNotEmpty()) {
                            stringResource(R.string.no_matching_settings)
                        } else {
                            stringResource(R.string.master_detail_select_setting)
                        }
                        Text(
                            text = emptyText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .alpha(0.7f)
                                .padding(horizontal = 32.dp)
                                .padding(bottom = listBottomPadding)
                        )
                    }
                }
            }

            if (!hideSearchBar) {
                SettingsBottomSearchBar(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    colors = colors,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = 16.dp,
                            bottom = searchCardBottomPadding
                        )
                )
            }
        }
    }
}

@Composable
private fun SettingsItemRow(
    item: SettingsItem,
    colors: SettingsThemeColors,
    onChoiceClick: (SettingsItem.Choice) -> Unit,
    callbacks: SettingsCallbacks
) {
    when (item) {
        is SettingsItem.SectionHeader -> {
            SettingsCategoryHeader(
                title = item.title,
                summary = item.summary,
                colors = colors
            )
        }

        is SettingsItem.ThemeSelector -> {
            SettingsThemeSelectorRow(
                selectedTheme = item.selectedTheme,
                onThemeSelected = callbacks.onThemeSelected,
                colors = colors
            )
        }

        is SettingsItem.ColorPicker -> {
            SettingsColorPickerRow(
                item = item,
                colors = colors,
                onClick = { callbacks.onColorClick(item.key, item.title, item.colorInt) }
            )
        }

        is SettingsItem.Switch -> {
            SettingsSwitchRow(
                iconRes = item.iconRes,
                title = item.title,
                summary = item.summary,
                checked = item.checked,
                enabled = item.enabled,
                onCheckedChange = { callbacks.onSwitchChanged(item.key, it) },
                colors = colors
            )
        }

        is SettingsItem.Slider -> {
            SettingsSliderRow(
                item = item,
                colors = colors,
                onValueCommitted = { callbacks.onSliderChanged(item.key, it) },
                onActionButtonClick = item.actionButtonLabel?.let {
                    { callbacks.onSliderActionClick(item.key) }
                }
            )
        }

        is SettingsItem.TwoButton -> {
            SettingsTwoButtonRow(
                item = item,
                colors = colors,
                onPrimaryClick = { callbacks.onTwoButtonPrimaryClick(item.key) },
                onSecondaryClick = { callbacks.onTwoButtonSecondaryClick(item.key) }
            )
        }

        is SettingsItem.Choice -> {
            SettingsActionRow(
                iconRes = item.iconRes,
                title = item.title,
                summary = item.summary,
                enabled = item.enabled,
                colors = colors,
                onClick = { onChoiceClick(item) }
            )
        }

        is SettingsItem.Action -> {
            SettingsActionRow(
                iconRes = item.iconRes,
                title = item.title,
                summary = item.summary,
                enabled = item.enabled,
                colors = colors,
                onClick = { callbacks.onActionClick(item.key) },
                trailingContent = when {
                    item.isLoading -> {
                        { SettingsLoadingIndicator(colors) }
                    }
                    item.previewColors.isNotEmpty() -> {
                        { SettingsColorSwatches(item.previewColors) }
                    }
                    else -> null
                }
            )
        }
    }
}

private fun previewCategories(): List<SettingsCategorySpec> = listOf(
    SettingsCategorySpec(
        id = SettingsCategoryId.LIBRARY,
        title = "Library",
        iconRes = R.drawable.ic_library_music_24dp,
        sections = listOf(
            SettingsSectionSpec(
                id = "section_library",
                title = "Library",
                items = listOf(
                    SettingsItem.ThemeSelector("general_theme", GeneralTheme.MD3),
                    SettingsItem.ColorPicker(
                        key = "custom_primary",
                        iconRes = R.drawable.ic_palette_24dp,
                        title = "Primary Color",
                        colorInt = AndroidColor.RED,
                        summary = "Crimson Blaze (#DC143C)"
                    ),
                    SettingsItem.Action(
                        key = "library_categories",
                        iconRes = R.drawable.ic_dashboard_24dp,
                        title = "Library categories",
                        summary = "Configure visibility and order of library tabs"
                    ),
                    SettingsItem.TwoButton(
                        key = "choose_library_folders",
                        iconRes = R.drawable.ic_folder_24dp,
                        title = "Library folders",
                        summary = "Select folders to include and rescan your library",
                        primaryButtonLabel = "Configure",
                        secondaryButtonLabel = "Scan"
                    ),
                    SettingsItem.Switch(
                        key = "ignore_articles_when_sorting",
                        iconRes = R.drawable.ic_sort_by_az_24dp,
                        title = "Ignore articles when sorting",
                        summary = "Ignore leading 'A', 'An', and 'The' when sorting",
                        checked = true
                    ),
                    SettingsItem.Action(
                        key = "bottom_sheet_corner_radius",
                        iconRes = R.drawable.ic_rounded_corner_24dp,
                        title = "Bottom sheet corner radius",
                        summary = "Adjust bottom sheet corner roundness • 16 dp"
                    )
                )
            )
        )
    ),
    SettingsCategorySpec(
        id = SettingsCategoryId.NOW_PLAYING,
        title = "Now Playing",
        iconRes = R.drawable.ic_play_circle_24dp,
        sections = listOf(
            SettingsSectionSpec(
                id = "section_now_playing",
                title = "Now Playing",
                items = listOf(
                    SettingsItem.Switch(
                        key = "open_player_on_launch",
                        iconRes = R.drawable.ic_play_circle_24dp,
                        title = "Open player on launch",
                        summary = "Expand the player automatically when opening the app",
                        checked = false
                    )
                )
            )
        )
    ),
    SettingsCategorySpec(
        id = SettingsCategoryId.PLAYBACK,
        title = "Playback",
        iconRes = R.drawable.ic_music_note_24dp,
        sections = listOf(
            SettingsSectionSpec(
                id = "section_playback",
                title = "Playback",
                items = listOf(
                    SettingsItem.Switch(
                        key = "enable_pause_fade",
                        iconRes = R.drawable.ic_graphic_eq_24dp,
                        title = "Fade on pause/resume",
                        summary = "Smoothly fade volume when pausing or resuming",
                        checked = true
                    )
                )
            )
        )
    ),
    SettingsCategorySpec(
        id = SettingsCategoryId.LYRICS,
        title = "Lyrics",
        iconRes = R.drawable.ic_lyrics_outline_24dp,
        sections = listOf(
            SettingsSectionSpec(
                id = "section_lyrics",
                title = "Lyrics",
                items = listOf(
                    SettingsItem.Switch(
                        key = "always_show_lyrics",
                        iconRes = R.drawable.ic_lyrics_outline_24dp,
                        title = "Always show lyrics",
                        summary = "Keep lyrics visible over album art",
                        checked = false
                    )
                )
            )
        )
    )
)

@Preview(showBackground = true, widthDp = 411, heightDp = 891, name = "Settings Phone")
@Composable
private fun SettingsScreenPhonePreview() {
    MaterialTheme {
        SettingsScreen(
            categories = previewCategories(),
            isTwoPane = false,
            hideSearchBar = false,
            rootBottomMargin = 0.dp,
            windowLayoutInfo = null,
            callbacks = SettingsCallbacks()
        )
    }
}

@Preview(showBackground = true, widthDp = 840, heightDp = 700, name = "Settings Tablet Two-Pane")
@Composable
private fun SettingsScreenTabletPreview() {
    MaterialTheme {
        SettingsScreen(
            categories = previewCategories(),
            isTwoPane = true,
            hideSearchBar = false,
            rootBottomMargin = 0.dp,
            windowLayoutInfo = null,
            callbacks = SettingsCallbacks()
        )
    }
}
