/*
 * Copyright (c) 2025 Christians Martínez Alvarado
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

package com.ttop.audiodeck.ui.screen.library.folders

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.ttop.audiodeck.R
import com.ttop.audiodeck.coil.DEFAULT_SONG_IMAGE
import com.ttop.audiodeck.core.model.GridViewType
import com.ttop.audiodeck.core.model.action.SongClickBehavior
import com.ttop.audiodeck.core.model.filesystem.FileSystemItem
import com.ttop.audiodeck.core.model.filesystem.FileSystemQuery
import com.ttop.audiodeck.core.model.filesystem.StorageDevice
import com.ttop.audiodeck.core.model.sort.SortKey
import com.ttop.audiodeck.core.sort.FileSortMode
import com.ttop.audiodeck.data.model.Folder
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.files.getCanonicalPathSafe
import com.ttop.audiodeck.extensions.getCurrentScreenId
import com.ttop.audiodeck.extensions.isLandscape
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.media.asReadableTrackNumber
import com.ttop.audiodeck.extensions.media.asSectionName
import com.ttop.audiodeck.extensions.media.songInfo
import com.ttop.audiodeck.extensions.navigation.folderDetailArgs
import com.ttop.audiodeck.extensions.plurals
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.extensions.utilities.buildInfoString
import com.ttop.audiodeck.ui.IBackConsumer
import com.ttop.audiodeck.ui.component.base.AbsLibraryTabFragment
import com.ttop.audiodeck.ui.component.compose.LibraryFolderRowItem
import com.ttop.audiodeck.ui.component.compose.LibraryTabScaffold
import com.ttop.audiodeck.ui.component.compose.resolveLibraryItemStyle
import com.ttop.audiodeck.ui.component.compose.resolveMaxGridSize
import com.ttop.audiodeck.ui.component.menu.onSongMenu
import com.ttop.audiodeck.ui.component.menu.onSongsMenu
import com.ttop.audiodeck.ui.screen.library.ReloadType
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class FoldersListFragment : AbsLibraryTabFragment(), IBackConsumer {

    private var hierarchyViewState by mutableStateOf(Preferences.hierarchyFolderView)
    private var sortVersion by mutableIntStateOf(0)

    override val supportsMasterDetail: Boolean
        get() = !hierarchyViewState

    override val masterDetailEmptyTextRes: Int = R.string.master_detail_select_folder
    override val masterDetailGridSizeKey: String = "folders_grid_size_master_detail"
    override val forceListMode: Boolean = true
    override val showViewTypeOption: Boolean = false
    override val gridSizePrefKey: String = FOLDERS_GRID_SIZE_KEY
    override val gridSizeFoldablePrefKey: String = FOLDERS_GRID_SIZE_KEY_FOLDABLE

    override val defaultGridSize: Int
        get() = if (isMasterDetailActive) 1 else resources.getInteger(R.integer.default_list_columns)

    override val maxGridSize: Int
        get() = resolveMaxGridSize(
            isMasterDetailActive = isMasterDetailActive,
            isLandscape = resources.isLandscape,
            defaultMaxColumns = resources.getInteger(R.integer.default_grid_columns),
            masterDetailLandscapeMax = 2,
            masterDetailPortraitMax = 1
        )

    private val fileSystem: FileSystemQuery?
        get() = libraryViewModel.getFileSystem().value

    private val isFlatView: Boolean
        get() = fileSystem?.isFlatView == true

    private val sortMode: FileSortMode
        get() = if (isFlatView) FileSortMode.AllFolders else FileSortMode.AllFiles

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                AudioDeckTheme {
                    val context = LocalContext.current
                    val isTablet = LocalResources.current.isTablet
                    val primaryColor = Color(context.primaryColor())
                    val surfaceColor = Color(context.surfaceColor())

                    val fileSystemState by libraryViewModel.getFileSystem().observeAsState()
                    val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle(
                        initialValue = playerViewModel.queue
                    )

                    val hasObserved = fileSystemState != null
                    val currentSortVersion = sortVersion
                    val activeSortMode = remember(fileSystemState?.isFlatView, currentSortVersion) {
                        if (fileSystemState?.isFlatView == true) {
                            FileSortMode.AllFolders
                        } else {
                            FileSortMode.AllFiles
                        }
                    }

                    val files = remember(fileSystemState, activeSortMode, currentSortVersion) {
                        fileSystemState?.getNavigableChildren(activeSortMode).orEmpty()
                    }

                    val masterDetailActive = isMasterDetailActive
                    val gridColumns = currentGridSize
                    val itemStyle = resolveLibraryItemStyle(
                        isGridMode = false,
                        viewType = GridViewType.Normal,
                        isFolderLayout = true,
                        isMasterDetailActive = masterDetailActive
                    )

                    LaunchedEffect(masterDetailActive) {
                        if (!masterDetailActive) {
                            removeEmbeddedDetailFragment()
                        }
                    }

                    LaunchedEffect(fileSystemState, files, masterDetailActive) {
                        if (masterDetailActive && fileSystemState?.isFlatView == true) {
                            val folders = files.filterIsInstance<Folder>()
                            if (folders.isEmpty()) {
                                clearDetailFragment()
                            } else {
                                val currentSelected = folders.firstOrNull {
                                    folderDetailKey(it) == selectedDetailKeyState
                                }
                                if (currentSelected == null) {
                                    showFolderDetail(folders.first())
                                }
                            }
                        }
                    }

                    val sectionLabels = remember(files) {
                        files.map { file ->
                            if (file is FileSystemQuery.GoUpFileSystemItem) ""
                            else file.fileName.asSectionName()
                        }
                    }

                    val selectableFiles = remember(files) {
                        files.filter { it is Song || it is Folder }
                    }

                    var selectedPaths by remember { mutableStateOf(emptySet<String>()) }
                    LaunchedEffect(clearSelectionTrigger) {
                        if (clearSelectionTrigger > 0) selectedPaths = emptySet()
                    }
                    LaunchedEffect(files) {
                        if (selectedPaths.isNotEmpty()) {
                            val valid = selectableFiles.mapTo(HashSet(selectableFiles.size)) { it.filePath }
                            selectedPaths = selectedPaths.intersect(valid)
                        }
                    }

                    val inSelectionMode = selectedPaths.isNotEmpty()
                    val selectedItems = remember(selectableFiles, selectedPaths) {
                        if (selectedPaths.isEmpty()) emptyList()
                        else selectableFiles.filter { it.filePath in selectedPaths }
                    }
                    val selectionTitle = when (selectedItems.size) {
                        0 -> ""
                        1 -> selectedItems.first().fileName
                        else -> stringResource(R.string.x_selected, selectedItems.size)
                    }

                    LibraryTabScaffold(
                        hasObservedData = hasObserved,
                        itemCount = files.size,
                        sectionLabels = sectionLabels,
                        isYearIndexBar = false,
                        gridColumns = gridColumns,
                        itemStyle = itemStyle,
                        emptyMessage = stringResource(emptyMessageRes),
                        isTablet = isTablet,
                        isMasterDetailActive = masterDetailActive,
                        masterDetailEmptyText = stringResource(masterDetailEmptyTextRes),
                        selectedDetailKey = selectedDetailKeyState,
                        hasQueue = queue.isNotEmpty(),
                        navRailExpanded = navRailExpandedState,
                        selectedCount = selectedItems.size,
                        selectionTitle = selectionTitle,
                        allSelected = selectableFiles.isNotEmpty() && selectedPaths.size == selectableFiles.size,
                        scrollToTopTrigger = scrollToTopTrigger,
                        onClearSelection = { selectedPaths = emptySet() },
                        onToggleSelectAll = {
                            selectedPaths = if (selectedPaths.size == selectableFiles.size) {
                                emptySet()
                            } else {
                                selectableFiles.mapTo(LinkedHashSet(selectableFiles.size)) { it.filePath }
                            }
                        },
                        onSelectionMenuClick = {
                            showSelectionMenu(
                                menuRes = R.menu.menu_media_selection,
                                onMenuItemSelected = { item ->
                                    handleFilesSelectionMenu(selectedItems, item)
                                },
                                onHandled = { selectedPaths = emptySet() }
                            )
                        },
                        onMenuFabClick = { showTabMenu() },
                        onDetailContainerAttached = { onDetailContainerAttached(it) }
                    ) {
                        items(
                            items = files,
                            key = { file -> "${file.javaClass.simpleName}_${file.filePath}_${file.fileId}" }
                        ) { file ->
                            val isSelectable = file is Song || file is Folder
                            val isChecked = isSelectable && file.filePath in selectedPaths
                            val isMasterSelected = masterDetailActive &&
                                file is Folder &&
                                selectedDetailKeyState == folderDetailKey(file)

                            val title = if (file is Song && activeSortMode.selectedKey == SortKey.FileName) {
                                file.fileName
                            } else if (file is Song) {
                                file.title
                            } else {
                                file.fileName
                            }

                            val subtitle = when (file) {
                                is Song -> when (activeSortMode.selectedKey) {
                                    SortKey.Track -> buildInfoString(
                                        file.trackNumber
                                            .asReadableTrackNumber()
                                            .takeIf { it > 0 }?.toString() ?: "-",
                                        file.songInfo()
                                    )
                                    else -> file.songInfo()
                                }
                                is Folder -> context.plurals(R.plurals.x_items, file.musicFiles.size)
                                else -> null
                            }

                            val iconRes = when (file) {
                                is Song -> DEFAULT_SONG_IMAGE
                                is StorageDevice -> file.iconRes
                                is FileSystemQuery.GoUpFileSystemItem -> R.drawable.ic_back_24dp
                                else -> R.drawable.ic_folder_24dp
                            }

                            LibraryFolderRowItem(
                                model = if (file is Song) file else null,
                                iconRes = iconRes,
                                isSongItem = file is Song,
                                title = title,
                                subtitle = subtitle,
                                isMasterDetailRow = masterDetailActive,
                                isChecked = isChecked,
                                isMasterSelected = isMasterSelected,
                                highlightSelectedItem = highlightSelectedItemState,
                                showMenuButton = isSelectable,
                                primaryColor = primaryColor,
                                surfaceColor = surfaceColor,
                                onClick = {
                                    if (inSelectionMode && isSelectable) {
                                        selectedPaths = if (isChecked) {
                                            selectedPaths - file.filePath
                                        } else {
                                            selectedPaths + file.filePath
                                        }
                                    } else {
                                        handleFileClick(file)
                                    }
                                },
                                onLongClick = if (isSelectable) {
                                    {
                                        selectedPaths = if (isChecked) {
                                            selectedPaths - file.filePath
                                        } else {
                                            selectedPaths + file.filePath
                                        }
                                    }
                                } else {
                                    null
                                },
                                onMenuClick = if (isSelectable) {
                                    { showFileItemMenu(file) }
                                } else {
                                    null
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun handleBackPress(): Boolean {
        val current = fileSystem
        return if (current != null && current.canGoUp) {
            libraryViewModel.navigateToPath(current.parentPath)
            true
        } else {
            false
        }
    }

    private fun folderDetailKey(folder: Folder) = "folder_${folder.filePath}"

    private fun showFolderDetail(folder: Folder) {
        val detailFragment = FolderDetailFragment().apply {
            arguments = folderDetailArgs(folder)
        }
        showDetailFragment(detailFragment, folderDetailKey(folder))
    }

    private fun handleFileClick(file: FileSystemItem) {
        when (file) {
            is Song -> {
                libraryViewModel.listSongsFromFiles(
                    song = file,
                    files = fileSystem?.getSortedChildren(FileSortMode.AllFiles)
                ).observe(viewLifecycleOwner) { (songs, position) ->
                    playerViewModel.openSongs(
                        position = position,
                        songs = songs,
                        behavior = SongClickBehavior.PlayWholeList,
                        sourceScreen = mainActivity.getCurrentScreenId()
                    )
                    if (!SongClickBehavior.PlayWholeList.isAbleToPlay) {
                        showToast(R.string.added_title_to_playing_queue)
                    }
                }
            }
            else -> {
                if (Preferences.hierarchyFolderView) {
                    libraryViewModel.navigateToPath(file.filePath)
                } else if (file is Folder) {
                    if (isMasterDetailActive) {
                        view?.performHapticFeedback()
                        showFolderDetail(file)
                    } else {
                        findNavController().navigate(R.id.nav_folder_detail, folderDetailArgs(file))
                    }
                }
            }
        }
    }

    private fun showFileItemMenu(file: FileSystemItem) {
        val menuRes = when (file) {
            is Song -> R.menu.menu_item_song
            is Folder -> R.menu.menu_item_directory
            else -> return
        }
        showItemMenu(
            menuRes = menuRes,
            onPrepareMenu = { menu ->
                menu.findItem(R.id.action_play)?.isVisible = !SongClickBehavior.PlayWholeList.isAbleToPlay
            },
            onMenuItemSelected = { item -> handleFileMenuItem(file, item) }
        )
    }

    private fun handleFileMenuItem(file: FileSystemItem, menuItem: MenuItem): Boolean {
        return when (file) {
            is Folder -> {
                when (menuItem.itemId) {
                    R.id.action_set_as_start_directory -> {
                        val startDirectory = File(file.filePath)
                        Preferences.startDirectory = startDirectory
                        showToast(getString(R.string.start_directory_set, startDirectory.name))
                    }
                    R.id.action_scan -> {
                        libraryViewModel.scanPaths(requireContext(), arrayOf(file.filePath))
                            .observe(viewLifecycleOwner) {
                                showToast(R.string.scan_finished)
                            }
                    }
                    R.id.action_sync_folder_playlist -> {
                        lifecycleScope.launch(Dispatchers.IO) {
                            val isCreated = libraryViewModel.syncFolderAsPlaylist(
                                file.filePath,
                                file.fileName,
                                file.songs
                            )
                            val messageRes = if (isCreated) {
                                R.string.folder_playlist_created
                            } else {
                                R.string.folder_playlist_synced
                            }
                            withContext(Dispatchers.Main) {
                                showToast(messageRes)
                            }
                        }
                    }
                    else -> {
                        if (isFlatView) {
                            file.songs.onSongsMenu(this, menuItem)
                        } else {
                            libraryViewModel.songs(
                                file.musicFiles,
                                includeFolders = true,
                                deepListing = false
                            ).observe(viewLifecycleOwner) { songs ->
                                songs.onSongsMenu(this, menuItem)
                            }
                        }
                    }
                }
                true
            }
            is Song -> {
                when (menuItem.itemId) {
                    R.id.action_play -> {
                        libraryViewModel.listSongsFromFiles(
                            song = file,
                            files = fileSystem?.getSortedChildren(FileSortMode.AllFiles)
                        ).observe(viewLifecycleOwner) { (songs, position) ->
                            playerViewModel.openSongs(
                                position = position,
                                songs = songs,
                                behavior = SongClickBehavior.PlayOnlyThisSong
                            )
                        }
                        true
                    }
                    else -> file.onSongMenu(this, menuItem, false)
                }
            }
            else -> false
        }
    }

    private fun handleFilesSelectionMenu(
        selection: List<FileSystemItem>,
        menuItem: MenuItem
    ): Boolean {
        if (isFlatView) {
            libraryViewModel.songs(selection).observe(viewLifecycleOwner) { songs ->
                songs.onSongsMenu(this, menuItem)
            }
        } else {
            libraryViewModel.songs(
                selection,
                includeFolders = true,
                deepListing = false
            ).observe(viewLifecycleOwner) { songs ->
                songs.onSongsMenu(this, menuItem)
            }
        }
        return true
    }

    override fun onPrepareTabMenu(menu: Menu) {
        MenuInflater(requireContext()).inflate(R.menu.menu_folders, menu)
        menu.removeItem(R.id.action_view_type)
        menu.findItem(R.id.action_hierarchy_view)?.isChecked = Preferences.hierarchyFolderView
        val currentFs = fileSystem
        menu.findItem(R.id.action_set_as_start_directory)?.isVisible =
            currentFs != null && !currentFs.isFlatView && !currentFs.isStorageRoot
        menu.findItem(R.id.action_go_to_start_directory)?.isVisible =
            currentFs != null && !currentFs.isFlatView
        sortMode.createMenu(menu)
    }

    override fun onTabMenuItemSelected(item: MenuItem): Boolean {
        if (sortMode.sortItemSelected(item)) {
            sortVersion++
            libraryViewModel.forceReload(ReloadType.Folders)
            return true
        }
        return when (item.itemId) {
            R.id.action_hierarchy_view -> {
                val isChecked = !item.isChecked
                Preferences.hierarchyFolderView = isChecked
                hierarchyViewState = isChecked
                layoutPrefsVersion++
                libraryViewModel.forceReload(ReloadType.Folders)
                true
            }
            R.id.action_set_as_start_directory -> {
                fileSystem?.let { currentFileSystem ->
                    val currentPath = currentFileSystem.path
                    if (currentPath != null) {
                        val startDirectory = File(currentPath)
                        Preferences.startDirectory = startDirectory
                        showToast(getString(R.string.start_directory_set, currentFileSystem.name))
                    }
                }
                true
            }
            R.id.action_go_to_start_directory -> {
                libraryViewModel.navigateToPath(Preferences.startDirectory.getCanonicalPathSafe())
                true
            }
            else -> false
        }
    }

    override fun onResume() {
        super.onResume()
        hierarchyViewState = Preferences.hierarchyFolderView
        libraryViewModel.forceReload(ReloadType.Folders)
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        libraryViewModel.forceReload(ReloadType.Folders)
    }

    companion object {
        private const val FOLDERS_GRID_SIZE_KEY = "folders_grid_size"
        private const val FOLDERS_GRID_SIZE_KEY_FOLDABLE = "folders_grid_size_foldable"
    }
}
