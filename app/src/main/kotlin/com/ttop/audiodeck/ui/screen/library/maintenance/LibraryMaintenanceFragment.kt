package com.ttop.audiodeck.ui.screen.library.maintenance

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.text.format.Formatter
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.fragment.findNavController
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.local.EditTarget
import com.ttop.audiodeck.data.local.MetadataReader
import com.ttop.audiodeck.data.local.ReplayGainTagExtractor
import com.ttop.audiodeck.data.local.library.DuplicateMatchReason
import com.ttop.audiodeck.data.local.library.DuplicateTrackGroup
import com.ttop.audiodeck.data.local.library.LibraryContentUriCache
import com.ttop.audiodeck.data.local.library.LibraryHealthAnalyzer
import com.ttop.audiodeck.data.local.library.LibraryHealthReport
import com.ttop.audiodeck.data.local.library.LibraryTrackAuditItem
import com.ttop.audiodeck.data.local.library.MissingMetadataField
import com.ttop.audiodeck.data.local.library.MissingMetadataItem
import com.ttop.audiodeck.data.local.room.LibraryDao
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.repository.Repository
import com.ttop.audiodeck.data.repository.SongRepository
import com.ttop.audiodeck.extensions.media.asReadableDuration
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.component.base.AbsMainActivityFragment
import com.ttop.audiodeck.ui.component.base.AbsTagEditorActivity
import com.ttop.audiodeck.ui.screen.tageditor.BatchTagEditorActivity
import com.ttop.audiodeck.ui.screen.tageditor.SongTagEditorActivity
import com.ttop.audiodeck.ui.theme.SideBTheme
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject
import java.io.File

private enum class MaintenanceTab {
    DUPLICATES,
    MISSING_TAGS,
    MISSING_ART,
    MISSING_REPLAYGAIN,
    BATCH_RENAME
}

@Immutable
internal data class MaintenancePalette(
    val primary: Color,
    val surface: Color
) {
    val cardSurface: Color = lerp(surface, primary, 0.06f)
    val bannerSurface: Color = lerp(surface, primary, 0.10f)
    val chipUnselectedSurface: Color = lerp(surface, primary, 0.04f)
    val pillSurface: Color = primary.copy(alpha = 0.14f)
    val secondaryText: Color = primary.copy(alpha = 0.74f)
    val mutedText: Color = primary.copy(alpha = 0.56f)
    val border: Color = primary.copy(alpha = 0.22f)
    val subtleDivider: Color = primary.copy(alpha = 0.14f)
    val progressTrack: Color = primary.copy(alpha = 0.20f)
}

internal val MaintenanceListContentPadding = PaddingValues(
    start = 16.dp,
    top = 12.dp,
    end = 16.dp,
    bottom = 96.dp
)

class LibraryMaintenanceFragment : AbsMainActivityFragment() {

    private val songRepository: SongRepository by inject()
    private val libraryDao: LibraryDao by inject()
    private val repository: Repository by inject()

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) = Unit

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SideBTheme {
                    val context = LocalContext.current
                    val resources = LocalResources.current
                    val scope = rememberCoroutineScope()
                    val colorScheme = MaterialTheme.colorScheme
                    val palette = remember(colorScheme.primary, colorScheme.surface) {
                        MaintenancePalette(
                            primary = colorScheme.primary,
                            surface = colorScheme.surface
                        )
                    }

                    var selectedTab by remember { mutableStateOf(MaintenanceTab.DUPLICATES) }
                    var scanTrigger by remember { mutableIntStateOf(0) }
                    var isInitialLoading by remember { mutableStateOf(true) }
                    var isDeepScanning by remember { mutableStateOf(false) }
                    var deepScanProgress by remember { mutableFloatStateOf(0f) }
                    var songsById by remember { mutableStateOf<Map<Long, Song>>(emptyMap()) }
                    var latestAuditItems by remember {
                        mutableStateOf<List<LibraryTrackAuditItem>>(emptyList())
                    }
                    var report by remember {
                        mutableStateOf(
                            LibraryHealthReport(
                                totalTracks = 0,
                                duplicateGroups = emptyList(),
                                missingMetadata = emptyList(),
                                missingArtwork = emptyList(),
                                missingReplayGain = emptyList(),
                                deepScanInspectedCount = 0
                            )
                        )
                    }
                    var songPendingDelete by remember { mutableStateOf<Song?>(null) }
                    var isBatchRenaming by remember { mutableStateOf(false) }
                    var batchRenameDone by remember { mutableIntStateOf(0) }
                    var batchRenameTotal by remember { mutableIntStateOf(0) }

                    fun recomputeReportForCurrentDismissals() {
                        val snapshotItems = latestAuditItems
                        if (snapshotItems.isEmpty()) return
                        val dismissedKeys = Preferences.dismissedDuplicateGroups
                        scope.launch {
                            report = withContext(Dispatchers.Default) {
                                LibraryHealthAnalyzer.analyze(snapshotItems, dismissedKeys)
                            }
                        }
                    }

                    LaunchedEffect(scanTrigger) {
                        isInitialLoading = true
                        isDeepScanning = false
                        deepScanProgress = 0f

                        // Phase 1: Instant index audit (duplicates + missing tags + cached art/RG)
                        val (loadedSongs, indexedMap) = withContext(Dispatchers.IO) {
                            val songs = songRepository.songs()
                            val indexed = libraryDao.getAllSongsUnfiltered().associateBy { it.id }
                            songs to indexed
                        }

                        val songMap = loadedSongs.associateBy { it.id }
                        songsById = songMap

                        val items = loadedSongs.map { song ->
                            val indexed = indexedMap[song.id]
                            val hasFolderArt = !indexed?.folderArtUri.isNullOrBlank()
                            val cachedRg = ReplayGainTagExtractor.peek(song.uri)
                            LibraryTrackAuditItem(
                                id = song.id,
                                title = song.title,
                                artistName = song.artistName,
                                albumName = song.albumName,
                                genreName = song.genreName,
                                year = song.year,
                                trackNumber = song.trackNumber,
                                durationMs = song.duration,
                                sizeBytes = song.size,
                                filePath = song.data,
                                bitrateKbps = indexed?.bitrate ?: 0,
                                sampleRateHz = indexed?.sampleRate ?: 0,
                                hasArtwork = if (hasFolderArt) true else null,
                                hasReplayGain = cachedRg?.let { it.hasTrackGain || it.hasAlbumGain }
                            )
                        }.toMutableList()

                        val initialSnapshot = items.toList()
                        latestAuditItems = initialSnapshot
                        report = withContext(Dispatchers.Default) {
                            LibraryHealthAnalyzer.analyze(
                                initialSnapshot,
                                Preferences.dismissedDuplicateGroups
                            )
                        }
                        isInitialLoading = false

                        // Phase 2: Non-blocking deep scan for embedded artwork & ReplayGain tags
                        val indicesNeedingDeepScan = items.indices.filter {
                            items[it].hasArtwork == null || items[it].hasReplayGain == null
                        }
                        if (indicesNeedingDeepScan.isNotEmpty()) {
                            isDeepScanning = true
                            val totalToScan = indicesNeedingDeepScan.size
                            withContext(Dispatchers.IO) {
                                indicesNeedingDeepScan.forEachIndexed { step, itemIndex ->
                                    if (!isActive) return@withContext
                                    val current = items[itemIndex]
                                    val song = songMap[current.id] ?: return@forEachIndexed
                                    val uri = song.uri
                                    if (uri != Uri.EMPTY) {
                                        val needArt = current.hasArtwork == null
                                        val needRg = current.hasReplayGain == null
                                        val (hasArt, hasRg) = inspectFileArtAndReplayGain(
                                            uri = uri,
                                            checkArt = needArt,
                                            checkReplayGain = needRg
                                        )
                                        items[itemIndex] = current.copy(
                                            hasArtwork = current.hasArtwork ?: hasArt,
                                            hasReplayGain = current.hasReplayGain ?: hasRg
                                        )
                                    } else {
                                        items[itemIndex] = current.copy(
                                            hasArtwork = current.hasArtwork ?: false,
                                            hasReplayGain = current.hasReplayGain ?: false
                                        )
                                    }

                                    if ((step + 1) % 20 == 0 || step + 1 == totalToScan) {
                                        val snapshotItems = items.toList()
                                        val snapshot = LibraryHealthAnalyzer.analyze(
                                            snapshotItems,
                                            Preferences.dismissedDuplicateGroups
                                        )
                                        val progress = (step + 1).toFloat() / totalToScan.toFloat()
                                        withContext(Dispatchers.Main) {
                                            latestAuditItems = snapshotItems
                                            report = snapshot
                                            deepScanProgress = progress
                                        }
                                    }
                                }
                            }
                            isDeepScanning = false
                        }
                    }

                    songPendingDelete?.let { targetSong ->
                        AlertDialog(
                            onDismissRequest = { songPendingDelete = null },
                            containerColor = palette.surface,
                            titleContentColor = palette.primary,
                            textContentColor = palette.secondaryText,
                            title = {
                                Text(
                                    text = stringResource(R.string.library_maintenance_delete_title),
                                    fontWeight = FontWeight.Bold,
                                    color = palette.primary
                                )
                            },
                            text = {
                                Text(
                                    text = stringResource(
                                        R.string.library_maintenance_delete_message,
                                        targetSong.title,
                                        targetSong.data
                                    ),
                                    color = palette.secondaryText
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        val songToDelete = targetSong
                                        songPendingDelete = null
                                        scope.launch {
                                            val deleted = withContext(Dispatchers.IO) {
                                                deleteTrackFileAndIndex(context, songToDelete)
                                            }
                                            if (deleted) {
                                                context.showToast(
                                                    resources.getString(R.string.library_maintenance_deleted_toast)
                                                )
                                                libraryViewModel.forceReload(
                                                    com.ttop.audiodeck.ui.screen.library.ReloadType.Songs
                                                )
                                                scanTrigger++
                                            } else {
                                                context.showToast(
                                                    resources.getString(R.string.library_maintenance_delete_failed_toast)
                                                )
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.primary,
                                        contentColor = palette.surface
                                    )
                                ) {
                                    Text(stringResource(R.string.delete_action))
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = { songPendingDelete = null },
                                    colors = ButtonDefaults.textButtonColors(
                                        contentColor = palette.primary
                                    )
                                ) {
                                    Text(stringResource(android.R.string.cancel))
                                }
                            }
                        )
                    }

                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = palette.surface,
                        contentColor = palette.primary
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                        ) {
                            // Top Bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { findNavController().navigateUp() }) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_back_24dp),
                                        contentDescription = null,
                                        tint = palette.primary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.library_maintenance_title),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.library_maintenance_subtitle,
                                            report.totalTracks,
                                            report.totalDuplicateExtraTracks,
                                            report.missingMetadata.size
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.secondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { scanTrigger++ }) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_refresh_24dp),
                                        contentDescription = null,
                                        tint = palette.primary
                                    )
                                }
                            }

                            if (isDeepScanning) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.library_maintenance_deep_scan_progress,
                                            (deepScanProgress * 100).toInt()
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.primary
                                    )
                                    LinearProgressIndicator(
                                        progress = { deepScanProgress },
                                        modifier = Modifier.fillMaxWidth(),
                                        color = palette.primary,
                                        trackColor = palette.progressTrack
                                    )
                                }
                            }

                            // Category filter chips
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MaintenanceFilterChip(
                                    selected = selectedTab == MaintenanceTab.DUPLICATES,
                                    label = stringResource(
                                        R.string.library_maintenance_tab_duplicates,
                                        report.duplicateGroups.size
                                    ),
                                    palette = palette,
                                    onClick = { selectedTab = MaintenanceTab.DUPLICATES }
                                )
                                MaintenanceFilterChip(
                                    selected = selectedTab == MaintenanceTab.MISSING_TAGS,
                                    label = stringResource(
                                        R.string.library_maintenance_tab_missing_tags,
                                        report.missingMetadata.size
                                    ),
                                    palette = palette,
                                    onClick = { selectedTab = MaintenanceTab.MISSING_TAGS }
                                )
                                MaintenanceFilterChip(
                                    selected = selectedTab == MaintenanceTab.MISSING_ART,
                                    label = stringResource(
                                        R.string.library_maintenance_tab_missing_art,
                                        report.missingArtwork.size
                                    ),
                                    palette = palette,
                                    onClick = { selectedTab = MaintenanceTab.MISSING_ART }
                                )
                                MaintenanceFilterChip(
                                    selected = selectedTab == MaintenanceTab.MISSING_REPLAYGAIN,
                                    label = stringResource(
                                        R.string.library_maintenance_tab_missing_rg,
                                        report.missingReplayGain.size
                                    ),
                                    palette = palette,
                                    onClick = { selectedTab = MaintenanceTab.MISSING_REPLAYGAIN }
                                )
                                MaintenanceFilterChip(
                                    selected = selectedTab == MaintenanceTab.BATCH_RENAME,
                                    label = stringResource(R.string.library_maintenance_tab_batch_rename),
                                    palette = palette,
                                    onClick = { selectedTab = MaintenanceTab.BATCH_RENAME }
                                )
                            }

                            if (isInitialLoading) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = palette.primary,
                                        trackColor = palette.progressTrack
                                    )
                                }
                            } else {
                                when (selectedTab) {
                                    MaintenanceTab.DUPLICATES -> DuplicatesTabContent(
                                        report = report,
                                        songsById = songsById,
                                        palette = palette,
                                        onPlaySong = { song -> playerViewModel.openQueue(listOf(song), 0, true) },
                                        onEditSong = { song -> openTagEditor(context, song) },
                                        onRequestDeleteSong = { song -> songPendingDelete = song },
                                        onDismissGroup = { group ->
                                            Preferences.dismissDuplicateGroups(listOf(group.groupKey))
                                            recomputeReportForCurrentDismissals()
                                            context.showToast(
                                                resources.getString(R.string.library_maintenance_dismissed_toast)
                                            )
                                        },
                                        onDismissAllGroups = {
                                            val keys = report.duplicateGroups.map { it.groupKey }
                                            if (keys.isNotEmpty()) {
                                                Preferences.dismissDuplicateGroups(keys)
                                                recomputeReportForCurrentDismissals()
                                                context.showToast(
                                                    resources.getString(R.string.library_maintenance_dismissed_all_toast)
                                                )
                                            }
                                        },
                                        onRestoreDismissed = {
                                            Preferences.clearDismissedDuplicateGroups()
                                            recomputeReportForCurrentDismissals()
                                            context.showToast(
                                                resources.getString(R.string.library_maintenance_dismissed_restored_toast)
                                            )
                                        }
                                    )

                                    MaintenanceTab.MISSING_TAGS -> MissingTagsTabContent(
                                        items = report.missingMetadata,
                                        songsById = songsById,
                                        palette = palette,
                                        onEditSong = { song -> openTagEditor(context, song) },
                                        onBatchEdit = { songs ->
                                            if (songs.isNotEmpty()) {
                                                context.startActivity(
                                                    BatchTagEditorActivity.createIntent(
                                                        context,
                                                        songs.take(100)
                                                    )
                                                )
                                            }
                                        }
                                    )

                                    MaintenanceTab.MISSING_ART -> MissingArtTabContent(
                                        items = report.missingArtwork,
                                        songsById = songsById,
                                        isDeepScanning = isDeepScanning,
                                        palette = palette,
                                        onEditSong = { song -> openTagEditor(context, song) },
                                        onBatchEdit = { songs ->
                                            if (songs.isNotEmpty()) {
                                                context.startActivity(
                                                    BatchTagEditorActivity.createIntent(
                                                        context,
                                                        songs.take(100)
                                                    )
                                                )
                                            }
                                        }
                                    )

                                    MaintenanceTab.MISSING_REPLAYGAIN -> MissingReplayGainTabContent(
                                        items = report.missingReplayGain,
                                        songsById = songsById,
                                        isDeepScanning = isDeepScanning,
                                        palette = palette,
                                        onPlaySong = { song -> playerViewModel.openQueue(listOf(song), 0, true) },
                                        onOpenEqualizer = {
                                            runCatching { findNavController().navigate(R.id.nav_equalizer) }
                                        }
                                    )

                                    MaintenanceTab.BATCH_RENAME -> BatchFileRenameTabContent(
                                        songs = remember(songsById) {
                                            songsById.values.sortedWith(
                                                compareBy<Song>(
                                                    { it.albumName.lowercase() },
                                                    { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE },
                                                    { it.title.lowercase() }
                                                )
                                            )
                                        },
                                        palette = palette,
                                        isRenaming = isBatchRenaming,
                                        renameCompletedCount = batchRenameDone,
                                        renameTotalCount = batchRenameTotal,
                                        onExecuteRenames = { readyItems ->
                                            if (readyItems.isEmpty() || isBatchRenaming) return@BatchFileRenameTabContent
                                            isBatchRenaming = true
                                            batchRenameDone = 0
                                            batchRenameTotal = readyItems.size
                                            scope.launch {
                                                var succeeded = 0
                                                var failed = 0
                                                withContext(Dispatchers.IO) {
                                                    readyItems.forEachIndexed { index, planItem ->
                                                        val song = songsById[planItem.input.id]
                                                        val ok = if (song != null) {
                                                            renameTrackFileAndIndex(
                                                                context = context,
                                                                song = song,
                                                                newFileName = planItem.proposedFileName
                                                            )
                                                        } else {
                                                            false
                                                        }
                                                        if (ok) succeeded++ else failed++
                                                        withContext(Dispatchers.Main) {
                                                            batchRenameDone = index + 1
                                                        }
                                                    }
                                                }
                                                isBatchRenaming = false
                                                val toastText = if (failed > 0) {
                                                    resources.getString(
                                                        R.string.batch_rename_result_partial_toast,
                                                        succeeded,
                                                        failed
                                                    )
                                                } else {
                                                    resources.getString(
                                                        R.string.batch_rename_result_toast,
                                                        succeeded
                                                    )
                                                }
                                                context.showToast(toastText)
                                                if (succeeded > 0) {
                                                    libraryViewModel.forceReload(
                                                        com.ttop.audiodeck.ui.screen.library.ReloadType.Songs
                                                    )
                                                    scanTrigger++
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun openTagEditor(context: Context, song: Song) {
        val intent = Intent(context, SongTagEditorActivity::class.java).apply {
            putExtra(AbsTagEditorActivity.EXTRA_TARGET, EditTarget.song(song))
        }
        context.startActivity(intent)
    }

    private fun inspectFileArtAndReplayGain(
        uri: Uri,
        checkArt: Boolean,
        checkReplayGain: Boolean
    ): Pair<Boolean, Boolean> {
        return runCatching {
            val reader = MetadataReader(uri, readPictures = checkArt)
            val hasArt = if (checkArt) reader.frontCover() != null else true
            val hasRg = if (checkReplayGain) {
                val parsed = ReplayGainTagExtractor.parseFromTags(reader.all())
                parsed.hasTrackGain || parsed.hasAlbumGain
            } else {
                true
            }
            hasArt to hasRg
        }.getOrElse {
            false to false
        }
    }

    private suspend fun deleteTrackFileAndIndex(context: Context, song: Song): Boolean {
        val fileDeleted = runCatching {
            val uri = song.uri
            when {
                uri != Uri.EMPTY && DocumentsContract.isDocumentUri(context, uri) -> {
                    DocumentsContract.deleteDocument(context.contentResolver, uri)
                }

                uri != Uri.EMPTY && uri.scheme == "content" -> {
                    context.contentResolver.delete(uri, null, null) > 0
                }

                song.data.isNotBlank() -> {
                    val file = File(song.data)
                    !file.exists() || file.delete()
                }

                else -> false
            }
        }.getOrDefault(false)

        if (fileDeleted) {
            libraryDao.deleteSongsByIds(listOf(song.id))
            repository.deleteSongs(listOf(song))
        }
        return fileDeleted
    }

    private suspend fun renameTrackFileAndIndex(
        context: Context,
        song: Song,
        newFileName: String
    ): Boolean {
        val existing = libraryDao.getSongById(song.id)
        val uri = song.uri
        var updatedContentUri: String? = existing?.contentUri ?: song.contentUri
        var updatedData: String = existing?.data ?: song.data

        val renamedOnStorage = runCatching {
            when {
                uri != Uri.EMPTY && DocumentsContract.isDocumentUri(context, uri) -> {
                    val renamedUri = DocumentsContract.renameDocument(
                        context.contentResolver,
                        uri,
                        newFileName
                    )
                    if (renamedUri != null) {
                        updatedContentUri = renamedUri.toString()
                        val folder = existing?.folderPath?.trimEnd('/')
                            ?: song.data.substringBeforeLast('/', "")
                        updatedData = if (folder.isNotBlank()) "$folder/$newFileName" else newFileName
                        true
                    } else {
                        false
                    }
                }

                song.data.isNotBlank() -> {
                    val sourceFile = File(song.data)
                    val parent = sourceFile.parentFile
                    if (sourceFile.exists() && parent != null) {
                        val targetFile = File(parent, newFileName)
                        if (targetFile.exists()) {
                            false
                        } else if (sourceFile.renameTo(targetFile)) {
                            updatedData = targetFile.absolutePath
                            if (updatedContentUri?.startsWith("file://") == true) {
                                updatedContentUri = Uri.fromFile(targetFile).toString()
                            }
                            true
                        } else {
                            false
                        }
                    } else {
                        false
                    }
                }

                else -> false
            }
        }.getOrDefault(false)

        if (renamedOnStorage && existing != null) {
            val updatedEntity = existing.copy(
                contentUri = updatedContentUri ?: existing.contentUri,
                data = updatedData,
                fileName = newFileName
            )
            libraryDao.upsertSong(updatedEntity)
            LibraryContentUriCache.put(updatedEntity)
        }
        return renamedOnStorage
    }
}

@Composable
private fun MaintenanceFilterChip(
    selected: Boolean,
    label: String,
    palette: MaintenancePalette,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                maxLines = 1,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = palette.chipUnselectedSurface,
            labelColor = palette.primary,
            iconColor = palette.primary,
            selectedContainerColor = palette.primary,
            selectedLabelColor = palette.surface,
            selectedLeadingIconColor = palette.surface
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = palette.border,
            selectedBorderColor = palette.primary
        )
    )
}

@Composable
private fun DuplicatesTabContent(
    report: LibraryHealthReport,
    songsById: Map<Long, Song>,
    palette: MaintenancePalette,
    onPlaySong: (Song) -> Unit,
    onEditSong: (Song) -> Unit,
    onRequestDeleteSong: (Song) -> Unit,
    onDismissGroup: (DuplicateTrackGroup) -> Unit,
    onDismissAllGroups: () -> Unit,
    onRestoreDismissed: () -> Unit
) {
    val context = LocalContext.current
    if (report.duplicateGroups.isEmpty()) {
        EmptyHealthState(
            title = stringResource(R.string.library_maintenance_no_duplicates_title),
            subtitle = if (report.dismissedDuplicateGroupCount > 0) {
                stringResource(
                    R.string.library_maintenance_dismissed_banner,
                    report.dismissedDuplicateGroupCount
                )
            } else {
                stringResource(R.string.library_maintenance_no_duplicates_desc)
            },
            palette = palette,
            actionLabel = if (report.dismissedDuplicateGroupCount > 0) {
                stringResource(R.string.library_maintenance_restore_dismissed)
            } else {
                null
            },
            onActionClick = if (report.dismissedDuplicateGroupCount > 0) {
                onRestoreDismissed
            } else {
                null
            }
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = MaintenanceListContentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "reclaimable_banner") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.bannerSurface,
                contentColor = palette.primary,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_info_24dp),
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(
                            R.string.library_maintenance_reclaimable_banner,
                            report.totalDuplicateExtraTracks,
                            Formatter.formatShortFileSize(context, report.totalReclaimableBytes)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = palette.primary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onDismissAllGroups,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = palette.primary
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.library_maintenance_dismiss_all_duplicates),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (report.dismissedDuplicateGroupCount > 0) {
            item(key = "dismissed_banner") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.cardSurface,
                    contentColor = palette.primary,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.library_maintenance_dismissed_banner,
                                report.dismissedDuplicateGroupCount
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryText,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onRestoreDismissed,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = palette.primary
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.library_maintenance_restore_dismissed),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        items(report.duplicateGroups, key = { it.groupKey }) { group ->
            DuplicateGroupCard(
                group = group,
                songsById = songsById,
                palette = palette,
                onPlaySong = onPlaySong,
                onEditSong = onEditSong,
                onRequestDeleteSong = onRequestDeleteSong,
                onDismissGroup = { onDismissGroup(group) }
            )
        }
    }
}

@Composable
private fun DuplicateGroupCard(
    group: DuplicateTrackGroup,
    songsById: Map<Long, Song>,
    palette: MaintenancePalette,
    onPlaySong: (Song) -> Unit,
    onEditSong: (Song) -> Unit,
    onRequestDeleteSong: (Song) -> Unit,
    onDismissGroup: () -> Unit
) {
    val context = LocalContext.current
    val reasonLabel = when (group.reason) {
        DuplicateMatchReason.SAME_TITLE_ARTIST_DURATION ->
            stringResource(R.string.library_maintenance_reason_title_artist)
        DuplicateMatchReason.SAME_FILE_SIZE_DURATION ->
            stringResource(R.string.library_maintenance_reason_file_size)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.cardSurface,
        contentColor = palette.primary,
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.pillSurface,
                    contentColor = palette.primary
                ) {
                    Text(
                        text = reasonLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = Formatter.formatShortFileSize(context, group.reclaimableBytes),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.secondaryText,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.surface.copy(alpha = 0.45f),
                    contentColor = palette.primary,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.clickable(onClick = onDismissGroup)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close_24dp),
                            contentDescription = stringResource(R.string.library_maintenance_dismiss_duplicate),
                            tint = palette.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.library_maintenance_dismiss_duplicate),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            group.tracks.forEachIndexed { idx, track ->
                val song = songsById[track.id]
                if (idx > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = palette.subtleDivider
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (idx == 0) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = palette.primary,
                                    contentColor = palette.surface
                                ) {
                                    Text(
                                        text = stringResource(R.string.library_maintenance_best_copy),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.surface,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val metaSummary = buildString {
                            append(track.artistName.ifBlank { "?" })
                            append(" • ")
                            append(track.durationMs.asReadableDuration())
                            if (track.bitrateKbps > 0) {
                                append(" • ${track.bitrateKbps} kbps")
                            }
                            if (track.sizeBytes > 0L) {
                                append(" • ${Formatter.formatShortFileSize(context, track.sizeBytes)}")
                            }
                        }
                        Text(
                            text = metaSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.filePath,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (song != null) {
                        IconButton(onClick = { onPlaySong(song) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_play_24dp),
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = { onEditSong(song) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_edit_24dp),
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = { onRequestDeleteSong(song) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_delete_24dp),
                                contentDescription = stringResource(R.string.delete_action),
                                tint = palette.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MissingTagsTabContent(
    items: List<MissingMetadataItem>,
    songsById: Map<Long, Song>,
    palette: MaintenancePalette,
    onEditSong: (Song) -> Unit,
    onBatchEdit: (List<Song>) -> Unit
) {
    if (items.isEmpty()) {
        EmptyHealthState(
            title = stringResource(R.string.library_maintenance_no_missing_tags_title),
            subtitle = stringResource(R.string.library_maintenance_no_missing_tags_desc),
            palette = palette
        )
        return
    }

    val batchSongs = remember(items, songsById) {
        items.mapNotNull { songsById[it.track.id] }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = MaintenanceListContentPadding,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (batchSongs.size >= 2) {
            item(key = "batch_edit_cta") {
                Button(
                    onClick = { onBatchEdit(batchSongs) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.surface
                    )
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_edit_24dp),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            R.string.library_maintenance_batch_edit_cta,
                            batchSongs.size.coerceAtMost(100)
                        )
                    )
                }
            }
        }

        items(items, key = { it.track.id }) { item ->
            val song = songsById[item.track.id]
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.cardSurface,
                contentColor = palette.primary,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = song != null) { song?.let(onEditSong) }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.track.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item.missingFields.forEach { field ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = palette.pillSurface,
                                    contentColor = palette.primary,
                                    border = BorderStroke(1.dp, palette.border.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = missingFieldLabel(field),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.primary,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (song != null) {
                        IconButton(onClick = { onEditSong(song) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_edit_24dp),
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MissingArtTabContent(
    items: List<LibraryTrackAuditItem>,
    songsById: Map<Long, Song>,
    isDeepScanning: Boolean,
    palette: MaintenancePalette,
    onEditSong: (Song) -> Unit,
    onBatchEdit: (List<Song>) -> Unit
) {
    if (items.isEmpty()) {
        EmptyHealthState(
            title = if (isDeepScanning) {
                stringResource(R.string.library_maintenance_scanning_files_title)
            } else {
                stringResource(R.string.library_maintenance_no_missing_art_title)
            },
            subtitle = stringResource(R.string.library_maintenance_no_missing_art_desc),
            palette = palette
        )
        return
    }

    val batchSongs = remember(items, songsById) {
        items.mapNotNull { songsById[it.id] }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = MaintenanceListContentPadding,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (batchSongs.size >= 2) {
            item(key = "batch_art_cta") {
                OutlinedButton(
                    onClick = { onBatchEdit(batchSongs) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = palette.primary
                    ),
                    border = BorderStroke(1.dp, palette.primary)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_edit_24dp),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            R.string.library_maintenance_batch_edit_cta,
                            batchSongs.size.coerceAtMost(100)
                        )
                    )
                }
            }
        }

        items(items, key = { it.id }) { track ->
            val song = songsById[track.id]
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.cardSurface,
                contentColor = palette.primary,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = song != null) { song?.let(onEditSong) }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${track.artistName} • ${track.albumName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (song != null) {
                        IconButton(onClick = { onEditSong(song) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_edit_24dp),
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MissingReplayGainTabContent(
    items: List<LibraryTrackAuditItem>,
    songsById: Map<Long, Song>,
    isDeepScanning: Boolean,
    palette: MaintenancePalette,
    onPlaySong: (Song) -> Unit,
    onOpenEqualizer: () -> Unit
) {
    if (items.isEmpty()) {
        EmptyHealthState(
            title = if (isDeepScanning) {
                stringResource(R.string.library_maintenance_scanning_files_title)
            } else {
                stringResource(R.string.library_maintenance_no_missing_rg_title)
            },
            subtitle = stringResource(R.string.library_maintenance_no_missing_rg_desc),
            palette = palette
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = MaintenanceListContentPadding,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "rg_scanner_cta") {
            Button(
                onClick = onOpenEqualizer,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = palette.surface
                )
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_graphic_eq_24dp),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.library_maintenance_open_rg_scanner))
            }
        }

        items(items, key = { it.id }) { track ->
            val song = songsById[track.id]
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.cardSurface,
                contentColor = palette.primary,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = song != null) { song?.let(onPlaySong) }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${track.artistName} • ${track.albumName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (song != null) {
                        IconButton(onClick = { onPlaySong(song) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_play_24dp),
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyHealthState(
    title: String,
    subtitle: String,
    palette: MaintenancePalette,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_check_24dp),
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.primary,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondaryText,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onActionClick,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = palette.primary
                    ),
                    border = BorderStroke(1.dp, palette.primary)
                ) {
                    Text(
                        text = actionLabel,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun missingFieldLabel(field: MissingMetadataField): String = when (field) {
    MissingMetadataField.ARTIST -> stringResource(R.string.library_maintenance_missing_artist)
    MissingMetadataField.ALBUM -> stringResource(R.string.library_maintenance_missing_album)
    MissingMetadataField.GENRE -> stringResource(R.string.library_maintenance_missing_genre)
    MissingMetadataField.YEAR -> stringResource(R.string.library_maintenance_missing_year)
    MissingMetadataField.TRACK_NUMBER -> stringResource(R.string.library_maintenance_missing_track_num)
}
