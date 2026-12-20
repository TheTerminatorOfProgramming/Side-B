/*
 * Copyright (c) 2026 Christians Martínez Alvarado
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

package com.ttop.audiodeck.ui.component.menu

import android.app.Dialog
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.annotation.MenuRes
import androidx.appcompat.widget.PopupMenu
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.ui.component.compose.BottomSheetDialogSurface
import com.ttop.audiodeck.ui.component.compose.LocalBottomSheetBehavior
import com.ttop.audiodeck.ui.component.compose.ShuffleBottomSheetDialogSurface
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.Preferences
import androidx.core.view.get
import java.util.UUID

data class MenuOptionItem(
    val menuItem: MenuItem,
    val title: String,
    val icon: Drawable?,
    val isEnabled: Boolean,
    val hasSubMenu: Boolean,
    val isChecked: Boolean,
    val sectionIndex: Int = 0
)

data class MenuSectionData(
    val title: String?,
    val items: List<MenuOptionItem>
)

data class MenuLevelData(
    val title: String?,
    val sections: List<MenuSectionData>
)

class MenuSectionSpec<T : Fragment>(
    val titleProvider: (T) -> String?,
    val menuResProvider: (T) -> Int,
    val onPrepareMenu: ((T, Menu) -> Unit)? = null,
    val onMenuItemSelected: ((T, MenuItem) -> Boolean)? = null
)

internal class MenuSessionViewModel : ViewModel() {
    data class SectionCallback(
        val titleProvider: (Fragment) -> String?,
        val menuResProvider: (Fragment) -> Int,
        val onPrepareMenu: ((Fragment, Menu) -> Unit)?,
        val onMenuItemSelected: ((Fragment, MenuItem) -> Boolean)?
    )

    data class Session(
        val onPrepareMenu: ((Fragment, Menu) -> Unit)? = null,
        val onMenuItemSelected: ((Fragment, MenuItem) -> Boolean)? = null,
        val sections: List<SectionCallback>? = null
    )

    private val sessions = mutableMapOf<String, Session>()

    fun put(id: String, session: Session) {
        sessions[id] = session
    }

    fun get(id: String): Session? = sessions[id]

    fun remove(id: String) {
        sessions.remove(id)
    }

    override fun onCleared() {
        sessions.clear()
    }
}

class MenuBottomSheetDialog : BottomSheetDialogFragment() {

    var onPrepareMenuListener: ((Menu) -> Unit)? = null
    var onMenuItemSelectedListener: ((MenuItem) -> Boolean)? = null
    private var menuResId: Int = 0
    private val submenuPathIds = mutableListOf<Int>()
    private val submenuPathTitles = mutableListOf<String>()
    private val submenuPathSectionIndices = mutableListOf<Int>()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return BottomSheetDialog(requireContext(), theme).also { dialog ->
            dialog.behavior.apply {
                isFitToContents = true
                skipCollapsed = true
                state = BottomSheetBehavior.STATE_EXPANDED
            }
            dialog.setOnShowListener {
                dialog.behavior.apply {
                    isFitToContents = true
                    skipCollapsed = true
                    state = BottomSheetBehavior.STATE_EXPANDED
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putIntArray(STATE_SUBMENU_PATH_IDS, submenuPathIds.toIntArray())
        outState.putStringArrayList(STATE_SUBMENU_PATH_TITLES, ArrayList(submenuPathTitles))
        outState.putIntArray(STATE_SUBMENU_PATH_SECTIONS, submenuPathSectionIndices.toIntArray())
    }

    override fun onDestroy() {
        super.onDestroy()
        if (activity?.isChangingConfigurations != true) {
            val sessionId = arguments?.getString(ARG_SESSION_ID)
            val host = parentFragment
            if (sessionId != null && host != null) {
                ViewModelProvider(host)[MenuSessionViewModel::class.java].remove(sessionId)
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val sessionId = arguments?.getString(ARG_SESSION_ID)
        val hostFragment = parentFragment
        val session = if (sessionId != null && hostFragment != null) {
            ViewModelProvider(hostFragment)[MenuSessionViewModel::class.java].get(sessionId)
        } else {
            null
        }

        val sectionCallbacks = session?.sections
        val resolvedPrepare: ((Menu) -> Unit)? = when {
            session != null && hostFragment != null -> {
                session.onPrepareMenu?.let { cb -> { menu -> cb(hostFragment, menu) } }
            }
            else -> onPrepareMenuListener
        }
        val resolvedSelected: ((MenuItem, Int) -> Boolean)? = when {
            sectionCallbacks != null && hostFragment != null -> { item, sectionIndex ->
                sectionCallbacks.getOrNull(sectionIndex)?.onMenuItemSelected
                    ?.invoke(hostFragment, item) == true
            }
            session != null && hostFragment != null -> {
                session.onMenuItemSelected?.let { cb -> { item, _ -> cb(hostFragment, item) } }
            }
            else -> onMenuItemSelectedListener?.let { cb -> { item, _ -> cb(item) } }
        }

        if (savedInstanceState != null && resolvedSelected == null && resolvedPrepare == null && sectionCallbacks == null) {
            dismissAllowingStateLoss()
            return View(requireContext())
        }

        val resId = arguments?.getInt(ARG_MENU_RES) ?: menuResId
        val overridePrimaryColor = arguments?.getInt(ARG_PRIMARY_COLOR) ?: 0
        val overrideSurfaceColor = arguments?.getInt(ARG_SURFACE_COLOR) ?: 0

        fun inflateSectionItems(
            ctx: android.content.Context,
            menuRes: Int,
            sectionIndex: Int,
            prepare: ((Menu) -> Unit)?
        ): List<MenuOptionItem> {
            val popupMenu = PopupMenu(ctx, View(ctx))
            if (menuRes != 0) {
                popupMenu.inflate(menuRes)
            }
            val rootMenu = popupMenu.menu
            prepare?.invoke(rootMenu)
            if (Preferences.isLimitedExperience) {
                rootMenu.removeItem(R.id.action_tag_editor)
                rootMenu.removeItem(R.id.action_web_search)
            }
            return extractItems(rootMenu, sectionIndex)
        }

        fun buildRootSections(): List<MenuSectionData> {
            val ctx = context ?: return emptyList()
            if (hostFragment != null && !hostFragment.isAdded) return emptyList()
            if (sectionCallbacks != null && hostFragment != null) {
                val built = sectionCallbacks.mapIndexedNotNull { index, spec ->
                    val sectionMenuRes = spec.menuResProvider(hostFragment)
                    val items = inflateSectionItems(
                        ctx = ctx,
                        menuRes = sectionMenuRes,
                        sectionIndex = index,
                        prepare = spec.onPrepareMenu?.let { cb -> { menu -> cb(hostFragment, menu) } }
                    )
                    if (items.isEmpty()) {
                        null
                    } else {
                        MenuSectionData(
                            title = spec.titleProvider(hostFragment)?.takeIf { it.isNotBlank() },
                            items = items
                        )
                    }
                }
                return if (built.size == 1) {
                    listOf(built[0].copy(title = null))
                } else {
                    built
                }
            }
            val items = inflateSectionItems(ctx, resId, sectionIndex = 0, prepare = resolvedPrepare)
            return listOf(MenuSectionData(title = null, items = items))
        }

        fun buildLevelsForPath(
            rootSections: List<MenuSectionData>,
            pathIds: List<Int>,
            pathTitles: List<String>,
            pathSectionIndices: List<Int>
        ): List<MenuLevelData> {
            val levels = mutableListOf(MenuLevelData(title = null, sections = rootSections))
            val matchedIds = mutableListOf<Int>()
            val matchedTitles = mutableListOf<String>()
            val matchedSections = mutableListOf<Int>()
            var currentItems = rootSections.flatMap { it.items }
            for (index in pathIds.indices) {
                val targetId = pathIds[index]
                val targetTitle = pathTitles.getOrNull(index)
                val targetSection = pathSectionIndices.getOrNull(index)
                val match = currentItems.firstOrNull { option ->
                    option.hasSubMenu && option.menuItem.subMenu != null &&
                        (targetSection == null || option.sectionIndex == targetSection) && (
                        (targetId != 0 && option.menuItem.itemId == targetId) ||
                            (targetTitle != null && option.title == targetTitle)
                        )
                } ?: break
                val subMenu = match.menuItem.subMenu ?: break
                val subItems = extractItems(subMenu, match.sectionIndex)
                matchedIds.add(match.menuItem.itemId)
                matchedTitles.add(match.title)
                matchedSections.add(match.sectionIndex)
                levels.add(
                    MenuLevelData(
                        title = match.title,
                        sections = listOf(MenuSectionData(title = null, items = subItems))
                    )
                )
                currentItems = subItems
            }
            submenuPathIds.clear()
            submenuPathIds.addAll(matchedIds)
            submenuPathTitles.clear()
            submenuPathTitles.addAll(matchedTitles)
            submenuPathSectionIndices.clear()
            submenuPathSectionIndices.addAll(matchedSections)
            return levels
        }

        val rootSections = buildRootSections()
        val initialLevels = buildLevelsForPath(
            rootSections = rootSections,
            pathIds = savedInstanceState?.getIntArray(STATE_SUBMENU_PATH_IDS)?.toList().orEmpty(),
            pathTitles = savedInstanceState?.getStringArrayList(STATE_SUBMENU_PATH_TITLES).orEmpty(),
            pathSectionIndices = savedInstanceState?.getIntArray(STATE_SUBMENU_PATH_SECTIONS)?.toList().orEmpty()
        )

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setContent {
                AudioDeckTheme {
                    val context = LocalContext.current
                    val defaultScheme = remember { PlayerColorScheme.themeColorScheme(context) }
                    val scheme = remember(overridePrimaryColor, overrideSurfaceColor) {
                        if (overridePrimaryColor != 0) {
                            defaultScheme.copy(
                                primaryColor = overridePrimaryColor,
                                surfaceColor = if (overrideSurfaceColor != 0) overrideSurfaceColor else defaultScheme.surfaceColor
                            )
                        } else {
                            defaultScheme
                        }
                    }
                    val primaryColor = scheme.primary
                    val surfaceColor = scheme.surface
                    val isFromPlayer = overridePrimaryColor != 0

                    val menuStack = remember {
                        mutableStateListOf<MenuLevelData>().apply { addAll(initialLevels) }
                    }
                    val currentLevel = menuStack.lastOrNull() ?: MenuLevelData(null, emptyList())
                    val isSubMenu = menuStack.size > 1
                    val headerTitle = if (isSubMenu) {
                        currentLevel.title ?: stringResource(R.string.menu_label)
                    } else {
                        stringResource(R.string.menu_label)
                    }
                    val sheetTitle: @Composable ColumnScope.() -> Unit = {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSubMenu) {
                                val headerView = LocalView.current
                                IconButton(
                                    onClick = {
                                        headerView.performHapticFeedback()
                                        if (menuStack.size > 1) {
                                            menuStack.removeAt(menuStack.lastIndex)
                                            if (submenuPathIds.isNotEmpty()) {
                                                submenuPathIds.removeAt(submenuPathIds.lastIndex)
                                            }
                                            if (submenuPathTitles.isNotEmpty()) {
                                                submenuPathTitles.removeAt(submenuPathTitles.lastIndex)
                                            }
                                            if (submenuPathSectionIndices.isNotEmpty()) {
                                                submenuPathSectionIndices.removeAt(submenuPathSectionIndices.lastIndex)
                                            }
                                        }
                                    },
                                    modifier = Modifier.align(Alignment.CenterStart)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_back_24dp),
                                        contentDescription = stringResource(R.string.back_action),
                                        tint = primaryColor
                                    )
                                }
                            }
                            Text(
                                text = headerTitle,
                                color = primaryColor,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = if (isSubMenu) 48.dp else 0.dp)
                            )
                        }
                    }

                    val refreshMenuStack: () -> Unit = {
                        if (isAdded) {
                            val refreshedSections = runCatching { buildRootSections() }.getOrDefault(emptyList())
                            if (refreshedSections.isNotEmpty()) {
                                val refreshedLevels = buildLevelsForPath(
                                    rootSections = refreshedSections,
                                    pathIds = submenuPathIds.toList(),
                                    pathTitles = submenuPathTitles.toList(),
                                    pathSectionIndices = submenuPathSectionIndices.toList()
                                )
                                if (refreshedLevels.size == menuStack.size) {
                                    for (index in refreshedLevels.indices) {
                                        menuStack[index] = refreshedLevels[index]
                                    }
                                } else {
                                    menuStack.clear()
                                    menuStack.addAll(refreshedLevels)
                                }
                            }
                        }
                    }

                    if (isFromPlayer) {
                        BottomSheetDialogSurface(
                            playerColorScheme = scheme,
                            isFromPlayer = true,
                            columnGap = 0.dp,
                            title = sheetTitle
                        ) {
                            MenuContent(
                                currentLevel = currentLevel,
                                menuStack = menuStack,
                                primaryColor = primaryColor,
                                surfaceColor = surfaceColor,
                                onItemSelected = resolvedSelected,
                                onRefreshMenu = refreshMenuStack
                            )
                        }
                    } else {
                        ShuffleBottomSheetDialogSurface(
                            title = sheetTitle
                        ) {
                            MenuContent(
                                currentLevel = currentLevel,
                                menuStack = menuStack,
                                primaryColor = primaryColor,
                                surfaceColor = surfaceColor,
                                onItemSelected = resolvedSelected,
                                onRefreshMenu = refreshMenuStack
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun MenuContent(
        currentLevel: MenuLevelData,
        menuStack: MutableList<MenuLevelData>,
        primaryColor: Color,
        surfaceColor: Color,
        onItemSelected: ((MenuItem, Int) -> Boolean)?,
        onRefreshMenu: () -> Unit
    ) {
        val view = LocalView.current
        val scrollState = rememberScrollState()
        val bottomSheetBehavior = LocalBottomSheetBehavior.current
        val iconBitmapCache = remember { mutableMapOf<Any, ImageBitmap>() }
        LaunchedEffect(menuStack.size, currentLevel.title) {
            scrollState.scrollTo(0)
            bottomSheetBehavior?.state = BottomSheetBehavior.STATE_EXPANDED
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            currentLevel.sections.forEachIndexed { idx, section ->
                if (idx > 0) {
                    HorizontalDivider(
                        color = primaryColor.copy(alpha = 0.14f),
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
                if (!section.title.isNullOrBlank()) {
                    Text(
                        text = section.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryColor.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                section.items.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { option ->
                            Box(modifier = Modifier.weight(1f)) {
                                MenuGridItem(
                                    option = option,
                                    primaryColor = primaryColor,
                                    surfaceColor = surfaceColor,
                                    iconBitmapCache = iconBitmapCache,
                                    onClick = {
                                        view.performHapticFeedback()
                                        if (option.hasSubMenu && option.menuItem.subMenu != null) {
                                            val subMenu = option.menuItem.subMenu!!
                                            val subItems = extractItems(subMenu, option.sectionIndex)
                                            submenuPathIds.add(option.menuItem.itemId)
                                            submenuPathTitles.add(option.title)
                                            submenuPathSectionIndices.add(option.sectionIndex)
                                            menuStack.add(
                                                MenuLevelData(
                                                    title = option.title,
                                                    sections = listOf(MenuSectionData(title = null, items = subItems))
                                                )
                                            )
                                        } else if (shouldDismissOnClick(option.menuItem.itemId)) {
                                            dismiss()
                                            onItemSelected?.invoke(option.menuItem, option.sectionIndex)
                                        } else {
                                            onItemSelected?.invoke(option.menuItem, option.sectionIndex)
                                            onRefreshMenu()
                                        }
                                    }
                                )
                            }
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun MenuGridItem(
        option: MenuOptionItem,
        primaryColor: Color,
        surfaceColor: Color,
        iconBitmapCache: MutableMap<Any, ImageBitmap>,
        onClick: () -> Unit
    ) {
        val context = LocalContext.current
        val iconRes = resolveFallbackIconRes(option.menuItem.itemId)
        val gridNumberText = when (option.menuItem.itemId) {
            R.id.action_grid_size_1 -> "1"
            R.id.action_grid_size_2 -> "2"
            R.id.action_grid_size_3 -> "3"
            R.id.action_grid_size_4 -> "4"
            R.id.action_grid_size_5 -> "5"
            R.id.action_grid_size_6 -> "6"
            R.id.action_grid_size_7 -> "7"
            R.id.action_grid_size_8 -> "8"
            else -> null
        }

        val itemBgColor = when {
            option.isChecked && option.isEnabled -> primaryColor
            option.isChecked -> primaryColor.copy(alpha = 0.38f)
            else -> primaryColor.copy(alpha = 0.12f)
        }

        val contentTint = when {
            option.isChecked -> surfaceColor
            option.isEnabled -> primaryColor
            else -> primaryColor.copy(alpha = 0.38f)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = itemBgColor,
                onClick = onClick,
                enabled = option.isEnabled,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (gridNumberText != null) {
                        Text(
                            text = gridNumberText,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = contentTint
                        )
                    } else if (option.icon != null) {
                        val cacheKey: Any = option.icon.constantState
                            ?: Triple(option.menuItem.itemId, option.isChecked, option.title)
                        val imageBitmap = remember(cacheKey) {
                            iconBitmapCache.getOrPut(cacheKey) {
                                option.icon.toBitmap().asImageBitmap()
                            }
                        }
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = option.title,
                            colorFilter = ColorFilter.tint(contentTint),
                            modifier = Modifier.size(24.dp)
                        )
                    } else if (iconRes != 0) {
                        val imageBitmap = remember(iconRes, context) {
                            iconBitmapCache[iconRes] ?: runCatching {
                                androidx.core.content.ContextCompat.getDrawable(context, iconRes)
                                    ?.toBitmap()
                                    ?.asImageBitmap()
                            }.getOrNull()?.also { iconBitmapCache[iconRes] = it }
                        }
                        if (imageBitmap != null) {
                            Image(
                                bitmap = imageBitmap,
                                contentDescription = option.title,
                                colorFilter = ColorFilter.tint(contentTint),
                                modifier = Modifier.size(24.dp)
                            )
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.ic_music_note_24dp),
                                contentDescription = option.title,
                                tint = contentTint,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    } else {
                        Icon(
                            painter = painterResource(
                                if (option.hasSubMenu) {
                                    R.drawable.ic_arrow_forward_24dp
                                } else {
                                    R.drawable.ic_music_note_24dp
                                }
                            ),
                            contentDescription = option.title,
                            tint = contentTint,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Text(
                text = option.title,
                style = MaterialTheme.typography.labelMedium,
                color = if (option.isEnabled) primaryColor else primaryColor.copy(alpha = 0.38f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }

    private fun resolveFallbackIconRes(itemId: Int): Int {
        return when (itemId) {
            R.id.action_sort_order_name -> R.drawable.ic_sort_by_az_24dp
            R.id.action_sort_order_artist -> R.drawable.ic_artist_24dp
            R.id.action_sort_order_album -> R.drawable.ic_album_24dp
            R.id.action_sort_order_year -> R.drawable.ic_event_24dp
            R.id.action_sort_order_file_name -> R.drawable.file
            R.id.action_sort_order_descending -> R.drawable.ic_sort_descending_24dp
            R.id.action_shuffle -> R.drawable.ic_shuffle_24dp
            R.id.action_shuffle_advanced -> R.drawable.ic_instant_mix_24dp
            R.id.media_route_menu_item -> androidx.media3.cast.R.drawable.media_route_button_disconnected
            R.id.action_favorite -> R.drawable.ic_favorite_outline_24dp
            R.id.action_dashboard -> R.drawable.ic_dashboard_24dp
            R.id.action_sleep_timer -> R.drawable.ic_timer_24dp
            R.id.action_style -> R.drawable.ic_settings_applications_24dp
            R.id.action_use_album_art_colors -> R.drawable.ic_palette_24dp
            R.id.action_equalizer -> R.drawable.ic_equalizer_24dp
            R.id.action_sound_settings -> R.drawable.ic_equalizer_24dp
            R.id.action_lyrics_over_album_art -> R.drawable.ic_lyrics_outline_24dp
            R.id.action_queue_position -> R.drawable.ic_queue_music_24dp
            R.id.action_side_queue_on_top -> R.drawable.ic_dock_top_24dp
            R.id.action_side_queue_on_right -> R.drawable.ic_dock_right_24dp
            R.id.action_side_queue_on_bottom -> R.drawable.ic_dock_bottom_24dp
            R.id.action_side_queue_on_left -> R.drawable.ic_dock_left_24dp
            R.id.action_always_show_queue -> R.drawable.ic_queue_music_24dp
            R.id.action_queue_header_at_bottom -> R.drawable.ic_dock_bottom_24dp
            R.id.action_play_on_queue_selection -> R.drawable.ic_play_circle_24dp
            R.id.action_ab_loop -> R.drawable.ic_repeat_24dp
            R.id.action_add_to_playlist -> R.drawable.ic_playlist_add_24dp
            R.id.action_play_next -> R.drawable.ic_queue_play_next_24dp
            R.id.action_add_to_playing_queue -> R.drawable.ic_library_add_24dp
            R.id.action_go_to_album -> R.drawable.ic_album_24dp
            R.id.action_go_to_artist -> R.drawable.ic_artist_24dp
            R.id.action_go_to_genre -> R.drawable.ic_library_music_24dp
            R.id.action_tag_editor -> R.drawable.ic_edit_24dp
            R.id.action_web_search -> R.drawable.ic_language_24dp
            R.id.action_details -> R.drawable.ic_info_24dp
            R.id.action_share -> R.drawable.ic_share_24dp
            R.id.action_delete_playlist -> R.drawable.ic_delete_24dp
            else -> 0
        }
    }

    private fun extractItems(menu: Menu, sectionIndex: Int = 0): List<MenuOptionItem> {
        val items = mutableListOf<MenuOptionItem>()
        for (i in 0 until menu.size()) {
            val item = menu[i]
            if (item.isVisible) {
                items.add(
                    MenuOptionItem(
                        menuItem = item,
                        title = item.title?.toString() ?: "",
                        icon = item.icon,
                        isEnabled = item.isEnabled,
                        hasSubMenu = item.hasSubMenu() && List(item.subMenu?.size() ?: 0) { item.subMenu!![it] }.any { it.isVisible },
                        isChecked = item.isChecked,
                        sectionIndex = sectionIndex
                    )
                )
            }
        }
        return items
    }

    companion object {
        private const val TAG = "MENU_BOTTOM_SHEET"
        private const val ARG_MENU_RES = "arg_menu_res"
        private const val ARG_PRIMARY_COLOR = "arg_primary_color"
        private const val ARG_SURFACE_COLOR = "arg_surface_color"
        private const val ARG_SESSION_ID = "arg_session_id"
        private const val STATE_SUBMENU_PATH_IDS = "state_submenu_path_ids"
        private const val STATE_SUBMENU_PATH_TITLES = "state_submenu_path_titles"
        private const val STATE_SUBMENU_PATH_SECTIONS = "state_submenu_path_sections"

        private val DISMISSING_ACTION_IDS: Set<Int> = setOf(
            R.id.action_search,
            R.id.action_go_to_album,
            R.id.action_go_to_artist,
            R.id.action_go_to_genre,
            R.id.action_tag_editor,
            R.id.action_equalizer,
            R.id.action_dashboard,
            R.id.action_web_search,
            R.id.action_share,
            R.id.media_route_menu_item,
            R.id.action_sleep_timer,
            R.id.action_style,
            R.id.action_use_album_art_colors,
            R.id.action_sound_settings,
            R.id.action_add_to_playlist,
            R.id.action_details,
            R.id.action_play_info,
            R.id.action_edit_playlist,
            R.id.action_export_playlist,
            R.id.action_delete_playlist,
            R.id.action_clear_history,
            R.id.action_sync_folder_playlist,
            R.id.action_shuffle_advanced,
            R.id.action_artist_separators,
            R.id.action_artist_split_whitelist,
            R.id.action_smart_playlists,
            R.id.action_new_playlist,
            R.id.action_import_playlist,
            R.id.action_remove_from_playlist
        )

        internal fun shouldDismissOnClick(itemId: Int): Boolean {
            return itemId in DISMISSING_ACTION_IDS
        }

        fun <T : Fragment> showSectionsForHost(
            host: T,
            sections: List<MenuSectionSpec<T>>,
            overridePrimaryColor: Int = 0,
            overrideSurfaceColor: Int = 0,
            primaryColor: Int = overridePrimaryColor,
            surfaceColor: Int = overrideSurfaceColor
        ): MenuBottomSheetDialog {
            val sessionId = UUID.randomUUID().toString()
            val viewModel = ViewModelProvider(host)[MenuSessionViewModel::class.java]
            @Suppress("UNCHECKED_CAST")
            val callbacks = sections.map { spec ->
                MenuSessionViewModel.SectionCallback(
                    titleProvider = { f -> spec.titleProvider(f as T) },
                    menuResProvider = { f -> spec.menuResProvider(f as T) },
                    onPrepareMenu = spec.onPrepareMenu?.let { cb -> { f, menu -> cb(f as T, menu) } },
                    onMenuItemSelected = spec.onMenuItemSelected?.let { cb -> { f, item -> cb(f as T, item) } }
                )
            }
            viewModel.put(sessionId, MenuSessionViewModel.Session(sections = callbacks))
            val resolvedPrimary = if (primaryColor != 0) primaryColor else overridePrimaryColor
            val resolvedSurface = if (surfaceColor != 0) surfaceColor else overrideSurfaceColor
            val dialog = MenuBottomSheetDialog().apply {
                arguments = Bundle().apply {
                    putInt(ARG_MENU_RES, 0)
                    putInt(ARG_PRIMARY_COLOR, resolvedPrimary)
                    putInt(ARG_SURFACE_COLOR, resolvedSurface)
                    putString(ARG_SESSION_ID, sessionId)
                }
            }
            dialog.show(host.childFragmentManager, TAG)
            return dialog
        }

        fun <T : Fragment> showForHost(
            host: T,
            @MenuRes menuRes: Int,
            overridePrimaryColor: Int = 0,
            overrideSurfaceColor: Int = 0,
            primaryColor: Int = overridePrimaryColor,
            surfaceColor: Int = overrideSurfaceColor,
            onPrepareMenu: ((T, Menu) -> Unit)? = null,
            onMenuItemSelected: ((T, MenuItem) -> Boolean)? = null
        ): MenuBottomSheetDialog {
            val sessionId = UUID.randomUUID().toString()
            val viewModel = ViewModelProvider(host)[MenuSessionViewModel::class.java]
            @Suppress("UNCHECKED_CAST")
            viewModel.put(
                sessionId,
                MenuSessionViewModel.Session(
                    onPrepareMenu = onPrepareMenu?.let { cb -> { f, menu -> cb(f as T, menu) } },
                    onMenuItemSelected = onMenuItemSelected?.let { cb -> { f, item -> cb(f as T, item) } }
                )
            )
            val resolvedPrimary = if (primaryColor != 0) primaryColor else overridePrimaryColor
            val resolvedSurface = if (surfaceColor != 0) surfaceColor else overrideSurfaceColor
            val dialog = MenuBottomSheetDialog().apply {
                arguments = Bundle().apply {
                    putInt(ARG_MENU_RES, menuRes)
                    putInt(ARG_PRIMARY_COLOR, resolvedPrimary)
                    putInt(ARG_SURFACE_COLOR, resolvedSurface)
                    putString(ARG_SESSION_ID, sessionId)
                }
            }
            dialog.show(host.childFragmentManager, TAG)
            return dialog
        }

        fun show(
            fragmentManager: FragmentManager,
            @MenuRes menuRes: Int,
            overridePrimaryColor: Int = 0,
            overrideSurfaceColor: Int = 0,
            primaryColor: Int = overridePrimaryColor,
            surfaceColor: Int = overrideSurfaceColor,
            onPrepareMenu: ((Menu) -> Unit)? = null,
            onMenuItemSelected: ((MenuItem) -> Boolean)? = null
        ): MenuBottomSheetDialog {
            val resolvedPrimary = if (primaryColor != 0) primaryColor else overridePrimaryColor
            val resolvedSurface = if (surfaceColor != 0) surfaceColor else overrideSurfaceColor
            val dialog = MenuBottomSheetDialog().apply {
                arguments = Bundle().apply {
                    putInt(ARG_MENU_RES, menuRes)
                    putInt(ARG_PRIMARY_COLOR, resolvedPrimary)
                    putInt(ARG_SURFACE_COLOR, resolvedSurface)
                }
                onPrepareMenuListener = onPrepareMenu
                onMenuItemSelectedListener = onMenuItemSelected
            }
            dialog.show(fragmentManager, TAG)
            return dialog
        }
    }
}
