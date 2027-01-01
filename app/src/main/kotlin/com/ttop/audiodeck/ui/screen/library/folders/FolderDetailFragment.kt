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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.shuffle.OpenShuffleMode
import com.ttop.audiodeck.core.model.sort.SortKey
import com.ttop.audiodeck.core.sort.SongSortMode
import com.ttop.audiodeck.data.mapper.searchFilter
import com.ttop.audiodeck.data.model.Folder
import com.ttop.audiodeck.extensions.materialSharedAxis
import com.ttop.audiodeck.extensions.media.songCountStr
import com.ttop.audiodeck.extensions.media.songsDurationStr
import com.ttop.audiodeck.extensions.navigation.searchArgs
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.extensions.utilities.buildInfoString
import com.ttop.audiodeck.ui.component.base.AbsMainActivityFragment
import com.ttop.audiodeck.ui.component.base.EmbeddedDetailMenuProvider
import com.ttop.audiodeck.ui.component.base.MasterDetailHost
import com.ttop.audiodeck.ui.component.compose.DetailSongListScreen
import com.ttop.audiodeck.ui.component.compose.openDetailSong
import com.ttop.audiodeck.ui.component.compose.showDetailOverflowMenu
import com.ttop.audiodeck.ui.component.compose.showDetailSongMenu
import com.ttop.audiodeck.ui.component.compose.showDetailSongsSelectionMenu
import com.ttop.audiodeck.ui.component.menu.onSongsMenu
import com.ttop.audiodeck.ui.dialogs.library.LibraryFolderExcludeConfirmDialog
import com.ttop.audiodeck.ui.theme.SideBTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf

class FolderDetailFragment : AbsMainActivityFragment(), EmbeddedDetailMenuProvider {

    private val arguments by navArgs<FolderDetailFragmentArgs>()
    private val detailViewModel: FolderDetailViewModel by viewModel {
        parametersOf(arguments.extraFolderPath)
    }

    private val isEmbeddedInMasterDetail: Boolean
        get() = parentFragment is MasterDetailHost ||
            getArguments()?.getBoolean(MasterDetailHost.EXTRA_EMBEDDED_DETAIL, false) == true

    private val isDetailMenuHandledByHost: Boolean
        get() = isEmbeddedInMasterDetail &&
            (parentFragment as? MasterDetailHost)?.handlesEmbeddedDetailMenu == true

    override val detailMenuTitle: String
        get() = detailViewModel.getFolder().value?.fileName?.ifBlank { null }
            ?: java.io.File(arguments.extraFolderPath).name.ifBlank {
                getString(R.string.folders_label)
            }

    override val detailMenuRes: Int = R.menu.menu_folder_detail

    override val registerActivityMenuProvider: Boolean = false

    private val sortVersion = mutableIntStateOf(0)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setContent {
                SideBTheme {
                    val context = LocalContext.current
                    val folderState by detailViewModel.getFolder().observeAsState()
                    val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle(
                        initialValue = playerViewModel.queue
                    )
                    val currentSong by playerViewModel.currentSongFlow.collectAsState()
                    val isPlaying by playerViewModel.isPlayingFlow.collectAsState()
                    val currentSortVersion = sortVersion.intValue

                    var navigatedAway by remember { mutableStateOf(false) }
                    LaunchedEffect(folderState) {
                        if (folderState != null && folderState!!.songs.isEmpty() && !navigatedAway) {
                            navigatedAway = true
                            if (isEmbeddedInMasterDetail) {
                                (parentFragment as? MasterDetailHost)?.clearDetailFragment()
                            } else {
                                findNavController().popBackStack()
                            }
                        }
                    }

                    val songs = folderState?.songs.orEmpty()
                    val subtitle = remember(songs, context) {
                        if (songs.isEmpty()) {
                            ""
                        } else {
                            buildInfoString(songs.songCountStr(context), songs.songsDurationStr())
                        }
                    }
                    val miniPlayerBottomDp = if (queue.isNotEmpty()) {
                        dimensionResource(R.dimen.mini_player_height)
                    } else {
                        0.dp
                    }
                    val useFileNameAsTitle = remember(currentSortVersion) {
                        SongSortMode.FolderSongs.selectedKey == SortKey.FileName
                    }

                    DetailSongListScreen(
                        title = folderState?.fileName.orEmpty(),
                        subtitle = subtitle,
                        songs = songs,
                        isLoading = folderState == null,
                        isEmbedded = isEmbeddedInMasterDetail,
                        currentSongId = currentSong.id,
                        isPlaying = isPlaying,
                        useFileNameAsTitle = useFileNameAsTitle,
                        miniPlayerBottomPadding = miniPlayerBottomDp,
                        onNavigateUp = { findNavController().navigateUp() },
                        onPlayAll = {
                            playerViewModel.openQueue(songs, shuffleMode = OpenShuffleMode.Off)
                        },
                        onShuffleAll = {
                            playerViewModel.openAndShuffleQueue(songs)
                        },
                        onSongClick = { index, _ ->
                            openDetailSong(songs, index)
                        },
                        onSongMenuClick = { index, song ->
                            showDetailSongMenu(songs, index, song)
                        },
                        onSelectionMenuClick = { selectedSongs, clearSelection ->
                            showDetailSongsSelectionMenu(selectedSongs, clearSelection)
                        },
                        onOverflowClick = if (isDetailMenuHandledByHost) {
                            null
                        } else {
                            {
                                showDetailOverflowMenu(
                                    menuRes = detailMenuRes,
                                    onPrepareMenu = { host, menu -> host.prepareDetailMenu(menu) },
                                    onMenuItemSelected = { host, item -> host.selectDetailMenuItem(item) }
                                )
                            }
                        }
                    )
                }
            }
        }
    }

    override fun prepareDetailMenu(menu: Menu) {
        menu.findItem(R.id.action_search)?.isVisible = true
        SongSortMode.FolderSongs.createMenu(menu)
    }

    override fun selectDetailMenuItem(item: MenuItem): Boolean {
        val currentFolder = detailViewModel.getFolder().value ?: Folder.empty
        return when {
            item.itemId == R.id.action_search -> {
                findNavController().navigate(
                    R.id.nav_search,
                    searchArgs(currentFolder.searchFilter(requireContext()))
                )
                true
            }

            SongSortMode.FolderSongs.sortItemSelected(item) -> {
                sortVersion.intValue++
                detailViewModel.loadDetail()
                true
            }

            item.itemId == R.id.action_sync_folder_playlist -> {
                lifecycleScope.launch(Dispatchers.IO) {
                    val isCreated = libraryViewModel.syncFolderAsPlaylist(
                        currentFolder.filePath,
                        currentFolder.fileName,
                        currentFolder.songs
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
                true
            }

            item.itemId == R.id.action_exclude_folder -> {
                val targetPath = currentFolder.filePath.ifBlank { arguments.extraFolderPath }
                val targetName = currentFolder.fileName.ifBlank { detailMenuTitle }
                LibraryFolderExcludeConfirmDialog.newInstance(
                    folderPath = targetPath,
                    folderName = targetName
                ).show(childFragmentManager, "EXCLUDE_FOLDER_CONFIRM")
                true
            }

            else -> currentFolder.songs.onSongsMenu(this, item)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (!isEmbeddedInMasterDetail) {
            materialSharedAxis(view)
        }
    }

    override fun onMediaContentChanged() {
        super.onMediaContentChanged()
        detailViewModel.loadDetail()
    }

    override fun onCreateMenu(menu: Menu, inflater: MenuInflater) {}

    override fun onMenuItemSelected(item: MenuItem): Boolean = false
}
