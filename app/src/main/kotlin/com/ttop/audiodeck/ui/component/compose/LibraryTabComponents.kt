/*
 * Copyright (c) 2026 AudioDeck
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

package com.ttop.audiodeck.ui.component.compose

import android.util.LruCache
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.FragmentContainerView
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.GridViewType
import com.ttop.audiodeck.core.model.PaletteColor
import com.ttop.audiodeck.core.palette.PaletteProcessor
import com.ttop.audiodeck.extensions.resolveColor
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val ALPHABET_ORDER = listOf(
    "#", "A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M",
    "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y", "Z"
)

private val ColoredCardPaletteCache = LruCache<String, PaletteColor>(200)

enum class LibraryItemStyle {
    ListRow,
    FolderRow,
    FolderMasterDetailRow,
    GridNormal,
    GridCard,
    GridColoredCard,
    PlaylistGrid
}

internal fun toDecadeLabel(year: Int): String {
    if (year <= 0) return "#"
    val decade = (year / 10) * 10
    return when {
        decade in 1900..2099 -> "'${(decade % 100).toString().padStart(2, '0')}s"
        else -> "#"
    }
}

internal fun resolveIndexSectionLabel(rawLabel: String, isYearIndexBar: Boolean): String {
    return if (isYearIndexBar) {
        val yearInt = rawLabel.toIntOrNull() ?: -1
        toDecadeLabel(yearInt)
    } else {
        val trimmed = rawLabel.trim()
        val first = trimmed.firstOrNull()
        if (first != null && first.isLetter()) {
            first.uppercaseChar().toString()
        } else {
            "#"
        }
    }
}

internal fun computeAlphabetIndexItems(
    rawLabels: List<String>,
    isYearIndexBar: Boolean
): List<String> {
    if (rawLabels.isEmpty()) return emptyList()
    return if (isYearIndexBar) {
        val availableDecades = LinkedHashSet<Pair<Int, String>>()
        for (raw in rawLabels) {
            val yearInt = raw.toIntOrNull() ?: -1
            if (yearInt > 0) {
                val decade = (yearInt / 10) * 10
                availableDecades.add(decade to toDecadeLabel(yearInt))
            } else {
                availableDecades.add(-1 to "#")
            }
        }
        availableDecades.sortedWith { a, b ->
            when {
                a.first == -1 && b.first == -1 -> 0
                a.first == -1 -> 1
                b.first == -1 -> -1
                else -> a.first.compareTo(b.first)
            }
        }.map { it.second }
    } else {
        val available = HashSet<String>()
        for (raw in rawLabels) {
            if (raw.isEmpty()) continue
            val first = raw[0]
            if (first.isLetter()) {
                available.add(first.uppercaseChar().toString())
            } else {
                available.add("#")
            }
        }
        ALPHABET_ORDER.filter { it in available }
    }
}

internal fun findFirstIndexForSection(
    rawLabels: List<String>,
    targetSection: String,
    isYearIndexBar: Boolean
): Int {
    if (rawLabels.isEmpty()) return -1
    for (i in rawLabels.indices) {
        val raw = rawLabels[i]
        if (isYearIndexBar) {
            val yearInt = raw.toIntOrNull() ?: -1
            if (toDecadeLabel(yearInt) == targetSection) return i
        } else {
            val firstChar = raw.firstOrNull()
            if (targetSection == "#") {
                if (firstChar == null || !firstChar.isLetter()) return i
            } else {
                if (firstChar != null && firstChar.uppercaseChar().toString() == targetSection) {
                    return i
                }
            }
        }
    }
    return -1
}

internal fun resolveMaxGridSize(
    isMasterDetailActive: Boolean,
    isLandscape: Boolean,
    defaultMaxColumns: Int,
    masterDetailLandscapeMax: Int = 3,
    masterDetailPortraitMax: Int = 2
): Int = if (isMasterDetailActive) {
    if (isLandscape) masterDetailLandscapeMax else masterDetailPortraitMax
} else {
    defaultMaxColumns.coerceAtLeast(1)
}

internal fun resolveEffectiveGridSize(savedGridSize: Int, maxGridSize: Int): Int {
    return savedGridSize.coerceIn(1, maxGridSize.coerceAtLeast(1))
}

internal fun resolveIsGridMode(
    effectiveGridSize: Int,
    maxGridSizeForList: Int,
    isMasterDetailActive: Boolean,
    forceListMode: Boolean = false
): Boolean {
    if (forceListMode || effectiveGridSize <= 1) return false
    return effectiveGridSize > maxGridSizeForList || isMasterDetailActive
}

internal fun shouldPlaceIndexBarAtScreenEnd(
    isTablet: Boolean,
    isMasterDetailActive: Boolean
): Boolean = isTablet && isMasterDetailActive

internal fun shouldShowMasterDetailEmptyState(
    selectedDetailKey: String?,
    hasAttachedDetailView: Boolean
): Boolean = selectedDetailKey == null || !hasAttachedDetailView

internal fun resolveLibraryItemStyle(
    isGridMode: Boolean,
    viewType: GridViewType,
    isPlaylistGrid: Boolean = false,
    isFolderLayout: Boolean = false,
    isMasterDetailActive: Boolean = false
): LibraryItemStyle = when {
    isFolderLayout -> if (isMasterDetailActive) {
        LibraryItemStyle.FolderMasterDetailRow
    } else {
        LibraryItemStyle.FolderRow
    }
    !isGridMode -> LibraryItemStyle.ListRow
    isPlaylistGrid -> LibraryItemStyle.PlaylistGrid
    else -> when (viewType) {
        GridViewType.List -> LibraryItemStyle.ListRow
        GridViewType.Normal -> LibraryItemStyle.GridNormal
        GridViewType.Card -> LibraryItemStyle.GridCard
        GridViewType.ColoredCard -> LibraryItemStyle.GridColoredCard
    }
}

internal fun resolveEffectiveListColumns(
    gridColumns: Int,
    itemStyle: LibraryItemStyle,
    maxGridSizeForList: Int,
    isMasterDetailActive: Boolean
): Int {
    val safeColumns = gridColumns.coerceAtLeast(1)
    if (itemStyle != LibraryItemStyle.ListRow) return safeColumns
    return if (isMasterDetailActive) {
        1
    } else {
        safeColumns.coerceAtMost(maxGridSizeForList.coerceAtLeast(1))
    }
}

@Composable
fun LibraryTabScaffold(
    hasObservedData: Boolean,
    itemCount: Int,
    sectionLabels: List<String>,
    isYearIndexBar: Boolean,
    gridColumns: Int,
    itemStyle: LibraryItemStyle,
    emptyMessage: String,
    isTablet: Boolean,
    isMasterDetailActive: Boolean,
    masterDetailEmptyText: String,
    selectedDetailKey: String?,
    hasQueue: Boolean,
    navRailExpanded: Boolean,
    selectedCount: Int,
    selectionTitle: String,
    allSelected: Boolean,
    scrollToTopTrigger: Int,
    onClearSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
    onSelectionMenuClick: () -> Unit,
    onMenuFabClick: () -> Unit,
    onDetailContainerAttached: (FragmentContainerView) -> Unit,
    gridState: LazyGridState = rememberLazyGridState(),
    content: LazyGridScope.() -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val primaryColor = Color(context.primaryColor())
    val surfaceColor = Color(context.surfaceColor())

    val statusBarTopDp = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val navBarBottomDp = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    val horizInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val rawLeftDp = with(density) { horizInsets.getLeft(density, layoutDirection).toDp() }
    val rawRightDp = with(density) { horizInsets.getRight(density, layoutDirection).toDp() }
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val leftPaddingDp = if (isTablet && !isRtl) 0.dp else rawLeftDp
    val rightPaddingDp = if (isTablet && isRtl) 0.dp else rawRightDp

    val listBottomMargin = if (isTablet) {
        if (hasQueue) dimensionResource(R.dimen.mini_player_height) else 0.dp
    } else {
        if (hasQueue) {
            dimensionResource(R.dimen.bottom_nav_mini_player_height)
        } else {
            dimensionResource(R.dimen.bottom_nav_height)
        }
    }

    val indexItems = remember(sectionLabels, isYearIndexBar) {
        computeAlphabetIndexItems(sectionLabels, isYearIndexBar)
    }
    val showIndexBar = hasObservedData && itemCount > 0 && indexItems.size > 1
    val placeIndexBarAtScreenEnd = shouldPlaceIndexBarAtScreenEnd(
        isTablet = isTablet,
        isMasterDetailActive = isMasterDetailActive
    )
    val onIndexSelected: (String, Int) -> Unit = { section, _ ->
        val targetIndex = findFirstIndexForSection(
            rawLabels = sectionLabels,
            targetSection = section,
            isYearIndexBar = isYearIndexBar
        )
        if (targetIndex >= 0) {
            coroutineScope.launch {
                gridState.scrollToItem(targetIndex)
            }
        }
    }

    val selectedIndexLabel by remember(sectionLabels, isYearIndexBar) {
        derivedStateOf {
            val firstPos = gridState.firstVisibleItemIndex
            val raw = sectionLabels.getOrNull(firstPos).orEmpty()
            resolveIndexSectionLabel(raw, isYearIndexBar)
        }
    }

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            gridState.scrollToItem(0)
        }
    }

    BackHandler(enabled = selectedCount > 0) {
        onClearSelection()
    }

    val isGridStyle = itemStyle == LibraryItemStyle.GridNormal ||
        itemStyle == LibraryItemStyle.GridCard ||
        itemStyle == LibraryItemStyle.GridColoredCard ||
        itemStyle == LibraryItemStyle.PlaylistGrid

    val outerPadding = if (isGridStyle) 4.dp else 0.dp
    val totalBottomClearance = navBarBottomDp + listBottomMargin
    val backdropState = rememberUiEffectBackdropState()

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(surfaceColor)
            .padding(
                start = leftPaddingDp,
                end = rightPaddingDp,
                top = statusBarTopDp
            )
    ) {
        CompositionLocalProvider(LocalUiEffectBackdrop provides backdropState) {
        Box(
            modifier = Modifier
                .then(
                    if (isMasterDetailActive) {
                        Modifier.weight(0.45f)
                    } else {
                        Modifier.fillMaxWidth()
                    }
                )
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .uiEffectBackdropSource(backdropState)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        val gridStartPadding = if (isTablet) {
                            when (itemStyle) {
                                LibraryItemStyle.GridNormal,
                                LibraryItemStyle.GridCard,
                                LibraryItemStyle.GridColoredCard,
                                LibraryItemStyle.PlaylistGrid -> 12.dp
                                LibraryItemStyle.ListRow -> 7.dp
                                LibraryItemStyle.FolderMasterDetailRow -> 8.dp
                                LibraryItemStyle.FolderRow -> 0.dp
                            }
                        } else {
                            outerPadding
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(gridColumns.coerceAtLeast(1)),
                            state = gridState,
                            contentPadding = PaddingValues(
                                start = gridStartPadding,
                                end = outerPadding,
                                top = outerPadding,
                                bottom = outerPadding + totalBottomClearance + if (selectedCount > 0) 88.dp else 72.dp
                            ),
                            modifier = Modifier.fillMaxSize(),
                            content = content
                        )

                        if (hasObservedData && itemCount == 0) {
                            Text(
                                text = emptyMessage,
                                style = MaterialTheme.typography.headlineSmall,
                                color = primaryColor,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 20.dp)
                                    .padding(bottom = totalBottomClearance)
                            )
                        }
                    }

                    if (showIndexBar && !placeIndexBarAtScreenEnd) {
                        ComposeAlphabetIndexBar(
                            items = indexItems,
                            selectedLabel = selectedIndexLabel,
                            isTablet = isTablet,
                            primaryColor = primaryColor,
                            onIndexSelected = onIndexSelected,
                            modifier = Modifier
                                .padding(
                                    top = 8.dp,
                                    end = if (isTablet) 4.dp else 5.dp,
                                    bottom = totalBottomClearance + 80.dp
                                )
                                .width(40.dp)
                                .fillMaxHeight()
                        )
                    }
                }
            }

            DetailFloatingBottomControls(
                isEmbedded = true,
                selectedCount = selectedCount,
                allSelected = allSelected,
                surfaceColor = surfaceColor,
                primaryColor = primaryColor,
                bottomClearance = totalBottomClearance,
                onNavigateUp = {},
                onClearSelection = onClearSelection,
                onToggleSelectAll = onToggleSelectAll,
                onSelectionOverflowClick = onSelectionMenuClick,
                onOverflowClick = onMenuFabClick,
                onTop = false
            )
        }
        }

        if (isMasterDetailActive) {
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(primaryColor.copy(alpha = 0.5f))
            )

            var hasAttachedDetailView by remember { mutableStateOf(false) }
            val emptyDetailText = masterDetailEmptyText.ifBlank {
                stringResource(R.string.master_detail_select_item)
            }

            Box(
                modifier = Modifier
                    .weight(0.55f)
                    .fillMaxHeight()
            ) {
                AndroidView(
                    factory = { ctx ->
                        FragmentContainerView(ctx).apply {
                            id = R.id.detail_fragment_container
                            setOnHierarchyChangeListener(
                                object : ViewGroup.OnHierarchyChangeListener {
                                    override fun onChildViewAdded(parent: View?, child: View?) {
                                        hasAttachedDetailView = childCount > 0
                                    }

                                    override fun onChildViewRemoved(parent: View?, child: View?) {
                                        hasAttachedDetailView = childCount > 0
                                    }
                                }
                            )
                            hasAttachedDetailView = childCount > 0
                            onDetailContainerAttached(this)
                        }
                    },
                    update = { container ->
                        hasAttachedDetailView = container.childCount > 0
                    },
                    modifier = Modifier.fillMaxSize()
                )

                if (shouldShowMasterDetailEmptyState(selectedDetailKey, hasAttachedDetailView)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp)
                            .padding(bottom = totalBottomClearance),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = emptyDetailText,
                            style = MaterialTheme.typography.titleMedium,
                            color = primaryColor.copy(alpha = 0.65f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        if (showIndexBar && placeIndexBarAtScreenEnd) {
            ComposeAlphabetIndexBar(
                items = indexItems,
                selectedLabel = selectedIndexLabel,
                isTablet = isTablet,
                primaryColor = primaryColor,
                onIndexSelected = onIndexSelected,
                modifier = Modifier
                    .padding(
                        top = 8.dp,
                        end = 4.dp,
                        bottom = totalBottomClearance + 8.dp
                    )
                    .width(40.dp)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun LibrarySelectionTopBar(
    title: String,
    allSelected: Boolean,
    primaryColor: Color,
    surfaceColor: Color,
    onClearSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
    onOverflowClick: () -> Unit
) {
    Surface(
        color = surfaceColor,
        contentColor = primaryColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClearSelection) {
                Icon(
                    painter = painterResource(R.drawable.ic_close_24dp),
                    contentDescription = stringResource(android.R.string.cancel),
                    tint = primaryColor
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = primaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            )

            IconButton(onClick = onToggleSelectAll) {
                Icon(
                    painter = painterResource(R.drawable.ic_select_all_24dp),
                    contentDescription = stringResource(R.string.select_all_title),
                    tint = if (allSelected) primaryColor else primaryColor.copy(alpha = 0.72f)
                )
            }

            IconButton(onClick = onOverflowClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_more_vert_24dp),
                    contentDescription = stringResource(R.string.menu_label),
                    tint = primaryColor
                )
            }
        }
    }
}

internal data class AlphabetIndexBarMetrics(
    val barHeightDp: Float,
    val normalFontDp: Float,
    val selectedFontDp: Float,
)

internal fun computeAlphabetIndexBarMetrics(
    availableHeightDp: Float,
    itemCount: Int,
    isTablet: Boolean,
): AlphabetIndexBarMetrics {
    val safeCount = itemCount.coerceAtLeast(1)
    val safeAvailable = availableHeightDp.coerceAtLeast(1f)
    val preferredSlotDp = if (isTablet) 24f else 20f
    val barHeightDp = minOf(safeAvailable, safeCount * preferredSlotDp).coerceAtLeast(1f)
    val slotHeightDp = (barHeightDp / safeCount).coerceAtLeast(1f)
    val maxNormalDp = if (isTablet) 18f else 14f
    val maxSelectedDp = if (isTablet) 22f else 18f
    val normalFontDp = minOf(maxNormalDp, slotHeightDp * 0.78f).coerceAtLeast(7f)
    val selectedFontDp = minOf(maxSelectedDp, slotHeightDp * 0.94f).coerceAtLeast(normalFontDp)
    return AlphabetIndexBarMetrics(
        barHeightDp = barHeightDp,
        normalFontDp = normalFontDp,
        selectedFontDp = selectedFontDp,
    )
}

@Composable
fun ComposeAlphabetIndexBar(
    items: List<String>,
    selectedLabel: String,
    isTablet: Boolean,
    primaryColor: Color,
    onIndexSelected: (String, Int) -> Unit,
    onTouchInteractingChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return

    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val inactiveColor = Color(context.resolveColor(androidx.appcompat.R.attr.colorControlHighlight))
    val baseTextStyle = LocalTextStyle.current.copy(
        platformStyle = PlatformTextStyle(includeFontPadding = false)
    )

    var draggedIndex by remember { mutableStateOf(-1) }
    val currentOnIndexSelected by rememberUpdatedState(onIndexSelected)
    val currentOnTouchChange by rememberUpdatedState(onTouchInteractingChange)

    val activeIndex = if (draggedIndex in items.indices) {
        draggedIndex
    } else {
        items.indexOf(selectedLabel)
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val metrics = computeAlphabetIndexBarMetrics(
            availableHeightDp = maxHeight.value,
            itemCount = items.size,
            isTablet = isTablet
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(metrics.barHeightDp.dp)
                .pointerInput(items) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val heightPx = size.height.toFloat().coerceAtLeast(1f)
                        val singleHeight = heightPx / items.size

                        fun dispatchForY(y: Float) {
                            val idx = (y / singleHeight).toInt().coerceIn(0, items.lastIndex)
                            if (draggedIndex != idx) {
                                draggedIndex = idx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentOnIndexSelected(items[idx], idx)
                            }
                        }

                        currentOnTouchChange(true)
                        dispatchForY(down.position.y)

                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                            if (change != null && change.pressed) {
                                change.consume()
                                dispatchForY(change.position.y)
                            }
                        } while (event.changes.any { it.pressed })

                        draggedIndex = -1
                        currentOnTouchChange(false)
                    }
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items.forEachIndexed { index, text ->
                val isSelected = index == activeIndex
                val baseDp = if (isSelected) metrics.selectedFontDp else metrics.normalFontDp
                val scaledDp = if (text.length > 2) baseDp * 0.7f else baseDp
                val fontSp = with(density) { scaledDp.dp.toSp() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = text,
                        style = baseTextStyle,
                        color = if (isSelected) primaryColor else inactiveColor,
                        fontSize = fontSp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center,
                        lineHeight = fontSp
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberPaletteColorForCard(
    cacheKey: String,
    model: Any?,
    enabled: Boolean
): PaletteColor? {
    val context = LocalContext.current
    var palette by remember(cacheKey, enabled) {
        mutableStateOf(if (enabled) ColoredCardPaletteCache.get(cacheKey) else null)
    }

    LaunchedEffect(cacheKey, model, enabled) {
        if (!enabled || model == null) return@LaunchedEffect
        ColoredCardPaletteCache.get(cacheKey)?.let { cached ->
            palette = cached
            return@LaunchedEffect
        }
        val computed = withContext(Dispatchers.Default) {
            try {
                val request = ImageRequest.Builder(context)
                    .data(model)
                    .allowHardware(false)
                    .size(160)
                    .build()
                val result = SingletonImageLoader.get(context).execute(request)
                val bitmap = (result as? SuccessResult)?.image?.toBitmap()
                if (bitmap != null) {
                    PaletteProcessor.getPaletteColor(context, bitmap)
                } else {
                    PaletteColor.errorColor(context)
                }
            } catch (_: Throwable) {
                PaletteColor.errorColor(context)
            }
        }
        ColoredCardPaletteCache.put(cacheKey, computed)
        palette = computed
    }

    return palette
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryMediaItem(
    cacheKey: String,
    model: Any?,
    @DrawableRes placeholderIcon: Int,
    title: String,
    subtitle: String,
    subtitle2: String? = null,
    style: LibraryItemStyle,
    isTablet: Boolean,
    isChecked: Boolean,
    isMasterSelected: Boolean,
    highlightSelectedItem: Boolean,
    isPlayingIndicatorVisible: Boolean = false,
    showMenuButton: Boolean = true,
    primaryColor: Color,
    surfaceColor: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onMenuClick: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val indication = if (highlightSelectedItem || isChecked) ripple() else null
    val clickModifier = Modifier.combinedClickable(
        interactionSource = interactionSource,
        indication = indication,
        onClick = onClick,
        onLongClick = onLongClick?.let { handler ->
            {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                handler()
            }
        }
    )

    val masterActive = !isChecked && isMasterSelected && highlightSelectedItem
    val highlightFill = when {
        isChecked -> primaryColor.copy(alpha = 0.20f)
        masterActive -> primaryColor.copy(alpha = 0.14f)
        else -> Color.Transparent
    }
    val highlightBorder: BorderStroke? = when {
        isChecked -> BorderStroke(2.dp, primaryColor)
        masterActive -> BorderStroke(2.dp, primaryColor.copy(alpha = 0.78f))
        else -> null
    }

    when (style) {
        LibraryItemStyle.ListRow -> {
            val rowShape = RoundedCornerShape(12.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (isTablet) 5.dp else 0.dp,
                        vertical = 5.dp
                    )
                    .clip(rowShape)
                    .background(highlightFill, rowShape)
                    .then(
                        if (highlightBorder != null) {
                            Modifier.border(highlightBorder, rowShape)
                        } else {
                            Modifier
                        }
                    )
                    .then(clickModifier)
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LibraryArtworkBox(
                    model = model,
                    placeholderIcon = placeholderIcon,
                    shape = CircleShape,
                    showPlayingEq = isPlayingIndicatorVisible,
                    isChecked = isChecked,
                    primaryColor = primaryColor,
                    surfaceColor = surfaceColor,
                    modifier = Modifier.size(73.dp)
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 16.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = primaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = primaryColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!subtitle2.isNullOrEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = subtitle2,
                            style = MaterialTheme.typography.bodyMedium,
                            color = primaryColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (showMenuButton && !isChecked && onMenuClick != null) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onMenuClick()
                        },
                        modifier = Modifier.size(width = 36.dp, height = 48.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_more_vert_24dp),
                            contentDescription = stringResource(R.string.menu_label),
                            tint = primaryColor
                        )
                    }
                }
            }
        }

        LibraryItemStyle.GridNormal -> {
            val shape = RoundedCornerShape(12.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp)
                    .clip(shape)
                    .background(highlightFill, shape)
                    .then(
                        if (highlightBorder != null) {
                            Modifier.border(highlightBorder, shape)
                        } else {
                            Modifier
                        }
                    )
                    .then(clickModifier)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                    ) {
                        LibraryArtworkBox(
                            model = model,
                            placeholderIcon = placeholderIcon,
                            shape = CircleShape,
                            showPlayingEq = isPlayingIndicatorVisible,
                            isChecked = isChecked,
                            primaryColor = primaryColor,
                            surfaceColor = surfaceColor,
                            modifier = Modifier.fillMaxSize()
                        )

                        if (showMenuButton && !isChecked && onMenuClick != null) {
                            GridOverlayMenuButton(
                                containerColor = colorResource(R.color.alpha_surface_container),
                                iconColor = surfaceColor,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onMenuClick()
                                },
                                modifier = Modifier.align(Alignment.BottomEnd)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (subtitle.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = primaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!subtitle2.isNullOrEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = subtitle2,
                                style = MaterialTheme.typography.bodyMedium,
                                color = primaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        LibraryItemStyle.GridCard,
        LibraryItemStyle.GridColoredCard -> {
            val isColored = style == LibraryItemStyle.GridColoredCard
            val palette = rememberPaletteColorForCard(
                cacheKey = cacheKey,
                model = model,
                enabled = isColored
            )
            val cardShape = RoundedCornerShape(18.dp)

            val targetBgColor = if (isColored && palette != null) {
                Color(palette.backgroundColor)
            } else {
                surfaceColor
            }
            val targetTitleColor = if (isColored && palette != null) {
                Color(palette.primaryTextColor)
            } else {
                primaryColor
            }
            val targetSecondaryColor = if (isColored && palette != null) {
                Color(palette.secondaryTextColor)
            } else {
                primaryColor
            }
            val bgColor by animateColorAsState(targetBgColor, label = "cardBg")
            val titleColor by animateColorAsState(targetTitleColor, label = "cardTitle")
            val secondaryColor by animateColorAsState(targetSecondaryColor, label = "cardSub")

            val cardBorder = when {
                isChecked -> BorderStroke(3.dp, primaryColor)
                masterActive -> BorderStroke(3.dp, primaryColor)
                !isColored -> BorderStroke(1.dp, primaryColor)
                else -> null
            }

            UiEffectSurface(
                shape = cardShape,
                baseColor = bgColor,
                accentColor = if (isColored && palette != null) titleColor else primaryColor,
                defaultBorder = cardBorder,
                cornerRadiusHintDp = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp)
                    .clip(cardShape)
                    .then(clickModifier)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                        ) {
                            LibraryArtworkBox(
                                model = model,
                                placeholderIcon = placeholderIcon,
                                shape = CircleShape,
                                showPlayingEq = isPlayingIndicatorVisible,
                                isChecked = isChecked,
                                primaryColor = primaryColor,
                                surfaceColor = surfaceColor,
                                modifier = Modifier.fillMaxSize()
                            )

                            if (showMenuButton && !isChecked && onMenuClick != null) {
                                val menuBg = if (isColored && palette != null) {
                                    Color(palette.primaryTextColor).copy(alpha = 0.85f)
                                } else {
                                    colorResource(R.color.alpha_surface_container)
                                }
                                val menuIconTint = if (isColored && palette != null) {
                                    Color(palette.backgroundColor).copy(alpha = 0.85f)
                                } else {
                                    surfaceColor
                                }
                                GridOverlayMenuButton(
                                    containerColor = menuBg,
                                    iconColor = menuIconTint,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onMenuClick()
                                    },
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(4.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (subtitle.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = secondaryColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!subtitle2.isNullOrEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = subtitle2,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = secondaryColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (isChecked || masterActive) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    primaryColor.copy(alpha = if (isChecked) 0.16f else 0.11f)
                                )
                        )
                    }
                }
            }
        }

        LibraryItemStyle.PlaylistGrid -> {
            val shape = RoundedCornerShape(12.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp)
                    .clip(shape)
                    .background(highlightFill, shape)
                    .then(
                        if (highlightBorder != null) {
                            Modifier.border(highlightBorder, shape)
                        } else {
                            Modifier
                        }
                    )
                    .then(clickModifier)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LibraryArtworkBox(
                        model = model,
                        placeholderIcon = placeholderIcon,
                        shape = CircleShape,
                        showPlayingEq = false,
                        isChecked = isChecked,
                        primaryColor = primaryColor,
                        surfaceColor = surfaceColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = primaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (subtitle.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = primaryColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (showMenuButton && !isChecked && onMenuClick != null) {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onMenuClick()
                                }
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_more_vert_24dp),
                                    contentDescription = stringResource(R.string.menu_label),
                                    tint = primaryColor
                                )
                            }
                        }
                    }
                }
            }
        }

        LibraryItemStyle.FolderRow,
        LibraryItemStyle.FolderMasterDetailRow -> {
            LibraryFolderRowItem(
                model = model,
                iconRes = placeholderIcon,
                isSongItem = true,
                title = title,
                subtitle = subtitle,
                isMasterDetailRow = style == LibraryItemStyle.FolderMasterDetailRow,
                isChecked = isChecked,
                isMasterSelected = isMasterSelected,
                highlightSelectedItem = highlightSelectedItem,
                showMenuButton = showMenuButton,
                primaryColor = primaryColor,
                surfaceColor = surfaceColor,
                onClick = onClick,
                onLongClick = onLongClick,
                onMenuClick = onMenuClick
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryFolderRowItem(
    model: Any?,
    @DrawableRes iconRes: Int,
    isSongItem: Boolean,
    title: String,
    subtitle: String?,
    isMasterDetailRow: Boolean,
    isChecked: Boolean,
    isMasterSelected: Boolean,
    highlightSelectedItem: Boolean,
    showMenuButton: Boolean,
    primaryColor: Color,
    surfaceColor: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onMenuClick: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val indication = if (highlightSelectedItem || isChecked) ripple() else null
    val rowShape = RoundedCornerShape(12.dp)

    val masterActive = !isChecked && isMasterSelected && highlightSelectedItem
    val highlightFill = when {
        isChecked -> primaryColor.copy(alpha = 0.20f)
        masterActive -> primaryColor.copy(alpha = 0.14f)
        else -> Color.Transparent
    }
    val highlightBorder = when {
        isChecked -> BorderStroke(2.dp, primaryColor)
        masterActive -> BorderStroke(2.dp, primaryColor.copy(alpha = 0.78f))
        else -> null
    }

    val imageSize: Dp = if (isMasterDetailRow) 44.dp else 73.dp
    val horizontalMargin: Dp = if (isMasterDetailRow) 4.dp else 12.dp
    val verticalMargin: Dp = if (isMasterDetailRow) 3.dp else 5.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalMargin, vertical = verticalMargin)
            .clip(rowShape)
            .background(highlightFill, rowShape)
            .then(
                if (highlightBorder != null) {
                    Modifier.border(highlightBorder, rowShape)
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = indication,
                onClick = onClick,
                onLongClick = onLongClick?.let { handler ->
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        handler()
                    }
                }
            )
            .padding(
                vertical = if (isMasterDetailRow) 6.dp else 4.dp,
                horizontal = 4.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isSongItem) {
            val artShape = if (isChecked) CircleShape else RoundedCornerShape(6.dp)
            LibraryArtworkBox(
                model = model,
                placeholderIcon = iconRes,
                shape = artShape,
                showPlayingEq = false,
                isChecked = isChecked,
                primaryColor = primaryColor,
                surfaceColor = surfaceColor,
                modifier = Modifier.size(imageSize)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(imageSize)
                    .then(
                        if (isChecked) {
                            Modifier
                                .clip(CircleShape)
                                .background(primaryColor)
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isChecked) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check_24dp),
                        contentDescription = null,
                        tint = surfaceColor,
                        modifier = Modifier.size(if (isMasterDetailRow) 22.dp else 28.dp)
                    )
                } else if (iconRes != 0) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(if (isMasterDetailRow) 24.dp else 32.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = if (isMasterDetailRow) 8.dp else 16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isMasterDetailRow) FontWeight.Bold else FontWeight.Normal,
                color = primaryColor,
                maxLines = if (isMasterDetailRow) 2 else 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrEmpty()) {
                Spacer(Modifier.height(if (isMasterDetailRow) 2.dp else 4.dp))
                Text(
                    text = subtitle,
                    style = if (isMasterDetailRow) {
                        MaterialTheme.typography.bodySmall
                    } else {
                        MaterialTheme.typography.titleSmall
                    },
                    color = primaryColor.copy(alpha = if (isMasterDetailRow) 0.75f else 1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (showMenuButton && !isChecked && onMenuClick != null) {
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onMenuClick()
                },
                modifier = Modifier.size(width = 36.dp, height = 48.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_more_vert_24dp),
                    contentDescription = stringResource(R.string.menu_label),
                    tint = primaryColor
                )
            }
        }
    }
}

@Composable
private fun LibraryArtworkBox(
    model: Any?,
    @DrawableRes placeholderIcon: Int,
    shape: Shape,
    showPlayingEq: Boolean,
    isChecked: Boolean,
    primaryColor: Color,
    surfaceColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.clip(shape),
        contentAlignment = Alignment.Center
    ) {
        if (showPlayingEq) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(primaryColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                AnimatedEqBars(
                    color = surfaceColor,
                    isPlaying = true,
                    modifier = Modifier.size(32.dp, 24.dp)
                )
            }
        } else {
            val placeholder = rememberMediaPlaceholderPainter(placeholderIcon)
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                placeholder = placeholder,
                error = placeholder,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isChecked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(primaryColor.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_check_24dp),
                    contentDescription = null,
                    tint = surfaceColor,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
private fun GridOverlayMenuButton(
    containerColor: Color,
    iconColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        modifier = modifier.size(38.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.ic_more_vert_24dp),
                contentDescription = stringResource(R.string.menu_label),
                tint = iconColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
