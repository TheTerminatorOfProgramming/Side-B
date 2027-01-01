package com.ttop.audiodeck.ui.screen

import android.app.SearchManager
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ShortcutManager
import android.os.Bundle
import android.provider.MediaStore
import android.view.KeyEvent
import android.widget.EditText
import androidx.annotation.OptIn
import androidx.core.content.getSystemService
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.withResumed
import androidx.preference.PreferenceManager
import com.ttop.audiodeck.data.mapper.toSongEntity
import com.ttop.audiodeck.data.mapper.toSongs
import com.ttop.audiodeck.data.model.Folder
import com.ttop.audiodeck.data.local.room.PlaylistWithSongs
import com.ttop.audiodeck.data.repository.Repository
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.navOptions
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.MediaEventBus
import com.ttop.audiodeck.core.model.CategoryInfo
import com.ttop.audiodeck.core.model.MediaEvent
import com.ttop.audiodeck.extensions.currentFragment
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.navigation.isValidCategory
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.extensions.whichFragment
import com.ttop.audiodeck.playback.Playback
import com.ttop.audiodeck.playback.library.MediaIDs
import com.ttop.audiodeck.core.model.shuffle.OpenShuffleMode
import com.ttop.audiodeck.data.model.ContentType
import com.ttop.audiodeck.data.model.network.NetworkFeature
import com.ttop.audiodeck.extensions.navigation.detailArgs
import com.ttop.audiodeck.extensions.utilities.toEnum
import com.ttop.audiodeck.core.shortcuts.AppShortcutsManager
import com.ttop.audiodeck.extensions.media.durationStr
import com.ttop.audiodeck.playback.library.SearchQueryProvider
import com.ttop.audiodeck.ui.IScrollHelper
import com.ttop.audiodeck.ui.component.KeyboardAction
import com.ttop.audiodeck.ui.component.KeyboardShortcutHandler
import com.ttop.audiodeck.ui.component.base.AbsSlidingMusicPanelActivity
import com.ttop.audiodeck.ui.component.base.promoteDetailToMasterDetailIfNeeded
import com.ttop.audiodeck.data.local.backup.BackupDirectoryHelper
import com.ttop.audiodeck.data.local.backup.BackupDirectoryStatus
import com.ttop.audiodeck.ui.screen.backup.BackupFolderMissingDialog
import com.ttop.audiodeck.ui.screen.dashboard.DashboardActivity
import com.ttop.audiodeck.ui.screen.library.search.SearchFragment
import com.ttop.audiodeck.ui.screen.notice.AppNoticeCheckResult
import com.ttop.audiodeck.ui.screen.notice.AppNoticeDialog
import com.ttop.audiodeck.ui.screen.notice.AppNoticeViewModel
import com.ttop.audiodeck.ui.screen.update.InstallLaunchResult
import com.ttop.audiodeck.ui.screen.update.UpdateDialog
import com.ttop.audiodeck.ui.screen.update.UpdateInstallState
import com.ttop.audiodeck.ui.screen.update.UpdateSearchResult
import com.ttop.audiodeck.ui.screen.update.UpdateViewModel
import com.ttop.audiodeck.ui.screen.update.toMessageRes
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import kotlin.getValue
import kotlin.time.Duration.Companion.seconds

/**
 * @author Christians M. A. (mardous)
 */
class MainActivity : AbsSlidingMusicPanelActivity(), MediaController.Listener {

    private val updateViewModel: UpdateViewModel by viewModel()
    private val appNoticeViewModel: AppNoticeViewModel by viewModel()
    private val mediaEventBus: MediaEventBus by inject()
    private val repository: Repository by inject()

    private var pendingExpandFromIntent = false
    private var pendingOpenUpdateDialogFromIntent = false
    private var pendingExpandJob: Job? = null
    private var lastNotifiedUpdateFailure: UpdateInstallState.Failed? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (isFinishing) return
        title = null

        if (savedInstanceState == null) {
            consumeExpandPlayerExtra(intent)
            consumeOpenUpdateDialogExtra(intent)
        }

        updateTabs()
        setupNavigationController(savedInstanceState)
        autoSyncFolderPlaylists()

        val shortcutManager = getSystemService<ShortcutManager>()
        shortcutManager?.removeDynamicShortcuts(OLD_SHORTCUT_IDS)
        lifecycleScope.launch {
            AppShortcutsManager.refreshDynamicShortcuts(this@MainActivity, repository)
        }

        prepareUpdateViewModel()
        prepareAppNoticeViewModel()
        if (savedInstanceState == null) {
            checkBackupFolderOnStartup()
        }

        requestedOrientation = when(Preferences.rotationLock) {
            "disabled" -> {
                if (resources.isTablet) {
                    ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                }else {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            }
            "sensor" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR
            "unspecified" -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            else -> {
                if (resources.isTablet) {
                    ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                }else {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (pendingExpandFromIntent) {
            pendingExpandFromIntent = false
            expandPlayerIfQueueReady()
        }
        if (pendingOpenUpdateDialogFromIntent) {
            pendingOpenUpdateDialogFromIntent = false
            openUpdateDialogFromNotification()
        }
        requestedOrientation = when(Preferences.rotationLock) {
            "disabled" -> {
                if (resources.isTablet) {
                    ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                }else {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            }
            "sensor" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR
            "unspecified" -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            else -> {
                if (resources.isTablet) {
                    ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                }else {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            }
        }
    }

    override fun onConnected(controller: MediaController) {
        super.onConnected(controller)
        intent?.let { intentToHandle ->
            setIntent(Intent())
            handlePlaybackIntent(intentToHandle)
        }
    }

    @OptIn(UnstableApi::class)
    override fun onCustomCommand(
        controller: MediaController,
        command: SessionCommand,
        args: Bundle
    ): ListenableFuture<SessionResult> {
        val sessionResult = when (command.customAction) {
            Playback.EVENT_MEDIA_CONTENT_CHANGED -> {
                mediaEventBus.postEvent(MediaEvent.MediaContentChanged)
                lifecycleScope.launch {
                    AppShortcutsManager.refreshDynamicShortcuts(this@MainActivity, repository)
                }
                SessionResult(SessionResult.RESULT_SUCCESS)
            }

            Playback.EVENT_FAVORITE_CONTENT_CHANGED -> {
                mediaEventBus.postEvent(MediaEvent.FavoriteContentChanged)
                SessionResult(SessionResult.RESULT_SUCCESS)
            }

            Playback.EVENT_PLAYBACK_STARTED -> {
                mediaEventBus.postEvent(MediaEvent.PlaybackStarted)
                SessionResult(SessionResult.RESULT_SUCCESS)
            }

            Playback.EVENT_PLAYBACK_RESTORED -> {
                mediaEventBus.postEvent(MediaEvent.PlaybackRestored)
                SessionResult(SessionResult.RESULT_SUCCESS)
            }

            else -> SessionResult(SessionError.ERROR_NOT_SUPPORTED)
        }
        return Futures.immediateFuture(sessionResult)
    }

    override fun onNavigationTabSelected(category: CategoryInfo.Category) {
        navigateToCategory(category)
    }

    override fun onNavigationTabReselected(category: CategoryInfo.Category) {
        currentFragment(R.id.fragment_container).apply {
            if (this is IScrollHelper) {
                scrollToTop()
            }
        }
    }

    fun navigateToCategory(category: CategoryInfo.Category) {
        val navController = runCatching {
            whichFragment<NavHostFragment>(R.id.fragment_container).navController
        }.getOrNull() ?: return

        if (navController.currentDestination?.id == category.id) {
            onNavigationTabReselected(category)
            return
        }

        val options = navOptions {
            launchSingleTop = true
            restoreState = true
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
        }
        runCatching {
            navController.navigate(category.id, null, options)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_SELECTED_NAV_DESTINATION, selectedNavDestinationIdState)
    }

    private fun setupNavigationController(savedInstanceState: Bundle?) {
        val navController = whichFragment<NavHostFragment>(R.id.fragment_container).navController
        val navInflater = navController.navInflater
        val navGraph = navInflater.inflate(R.navigation.graph_main)

        val startDestinationId = resolveStartDestinationId(
            categories = Preferences.libraryCategories,
            startupPage = Preferences.startupPage,
            isValidDestination = { id -> navGraph.isValidCategory(id) }
        )
        navGraph.setStartDestination(startDestinationId)

        navController.graph = navGraph
        if (savedInstanceState != null) {
            navController.promoteDetailToMasterDetailIfNeeded(
                isTablet = resources.isTablet,
                hierarchyFolderView = Preferences.hierarchyFolderView,
                useCompactSearchLayout = Preferences.useCompactSearchLayout
            )
        }
        selectedNavDestinationIdState = navController.currentDestination?.id
            ?: savedInstanceState?.getInt(
                STATE_SELECTED_NAV_DESTINATION,
                startDestinationId
            ) ?: startDestinationId

        navController.addOnDestinationChangedListener { _, destination, _ ->
            if (destination.id == navGraph.startDestinationId) {
                currentFragment(R.id.fragment_container)?.enterTransition = null
            }
            if (destination.navigatorName == "dialog") {
                applyDestinationChrome(selectedNavDestinationIdState, animate = false)
                return@addOnDestinationChangedListener
            }
            selectedNavDestinationIdState = destination.id
            applyDestinationChrome(destination.id, animate = !isThemeFadePending)
        }
    }

    private fun applyDestinationChrome(destinationId: Int, animate: Boolean) {
        when (destinationId) {
            R.id.nav_home,
            R.id.nav_songs,
            R.id.nav_albums,
            R.id.nav_artists,
            R.id.nav_folders,
            R.id.nav_playlists,
            R.id.nav_genres,
            R.id.nav_years,
            R.id.nav_search,
            R.id.nav_settings -> {
                setBottomNavVisibility(visible = true, animate = animate)
            }

            R.id.nav_lyrics_editor,
            R.id.nav_play_info,
            R.id.nav_about,
            R.id.nav_equalizer -> {
                setBottomNavVisibility(visible = false, hideBottomSheet = true)
            }

            else -> setBottomNavVisibility(
                visible = false,
                animate = animate
            )
        }
    }

    private fun autoSyncFolderPlaylists() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val mappings = Preferences.folderPlaylistMappings
                for ((folderPath, playlistId) in mappings) {
                    val folder = repository.folderByPath(folderPath)
                    if (folder != Folder.empty && folder.songs.isNotEmpty()) {
                        val existing = runCatching { repository.playlistWithSongs(playlistId) }.getOrNull()
                        if (existing != null && existing != PlaylistWithSongs.Empty) {
                            val oldSongs = repository.playlistSongs(playlistId)
                            if (oldSongs.isNotEmpty()) {
                                repository.deleteSongsInPlaylist(oldSongs)
                            }
                            repository.insertSongsInPlaylist(folder.songs.map { it.toSongEntity(playlistId) })
                        }
                    }
                }
            } catch (_: Exception) {}
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeExpandPlayerExtra(intent)
        consumeOpenUpdateDialogExtra(intent)
        if (pendingExpandFromIntent && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            pendingExpandFromIntent = false
            expandPlayerIfQueueReady()
        }
        if (pendingOpenUpdateDialogFromIntent && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            pendingOpenUpdateDialogFromIntent = false
            openUpdateDialogFromNotification()
        }
        handlePlaybackIntent(intent)
    }

    private fun consumeExpandPlayerExtra(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_EXPAND_PLAYER, false) == true) {
            intent.removeExtra(EXTRA_EXPAND_PLAYER)
            pendingExpandFromIntent = true
        }
    }

    private fun consumeOpenUpdateDialogExtra(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_UPDATE_DIALOG, false) == true) {
            intent.removeExtra(EXTRA_OPEN_UPDATE_DIALOG)
            pendingOpenUpdateDialogFromIntent = true
        }
    }

    private fun openUpdateDialogFromNotification() {
        if (updateViewModel.latestRelease != null) {
            showUpdateDialogIfNeeded()
        }
        if (updateViewModel.downloadState.value is UpdateInstallState.ReadyToInstall) {
            updateViewModel.installDownloadedUpdate(this)
        }
    }

    private fun expandPlayerIfQueueReady() {
        if (playerViewModel.queue.isNotEmpty()) {
            expandPanel()
            return
        }
        pendingExpandJob?.cancel()
        pendingExpandJob = lifecycleScope.launch {
            val hasQueue = withTimeoutOrNull(2.seconds) {
                playerViewModel.queueFlow.first { it.isNotEmpty() }
            } != null
            if (hasQueue && !isFinishing && !isDestroyed) {
                expandPanel()
            }
        }
    }

    override fun shouldOpenPlayerOnResume(): Boolean {
        return when (intent?.action) {
            ACTION_OPEN_SCREEN,
            ACTION_SHOW_CONTENT,
            AppShortcutsManager.ACTION_DASHBOARD,
            Intent.ACTION_SEARCH,
            MediaStore.INTENT_ACTION_MEDIA_SEARCH -> false
            else -> true
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (event != null) {
            val isTextInputFocused = currentFocus is EditText
            val action = KeyboardShortcutHandler.resolveFromEvent(event, isTextInputFocused)
            if (action != null && handleKeyboardAction(action)) {
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun handleKeyboardAction(action: KeyboardAction): Boolean {
        val navController = runCatching {
            whichFragment<NavHostFragment>(R.id.fragment_container).navController
        }.getOrNull()
        return when (action) {
            KeyboardAction.TogglePlayPause -> {
                playerViewModel.togglePlayPause()
                true
            }
            KeyboardAction.NextTrack -> {
                playerViewModel.seekToNext()
                true
            }
            KeyboardAction.PreviousTrack -> {
                playerViewModel.seekToPrevious()
                true
            }
            KeyboardAction.SeekForward -> {
                val target = (playerViewModel.progress.coerceAtLeast(0L) + 10_000L)
                    .coerceAtMost(playerViewModel.duration.coerceAtLeast(0L))
                playerViewModel.seekTo(target)
                true
            }
            KeyboardAction.SeekBackward -> {
                val target = (playerViewModel.progress.coerceAtLeast(0L) - 10_000L)
                    .coerceAtLeast(0L)
                playerViewModel.seekTo(target)
                true
            }
            KeyboardAction.ToggleMute -> {
                KeyboardShortcutHandler.toggleSystemMute(this)
                true
            }
            KeyboardAction.ToggleShuffle -> {
                playerViewModel.toggleShuffleMode()
                true
            }
            KeyboardAction.CycleRepeat -> {
                playerViewModel.cycleRepeatMode()
                true
            }
            KeyboardAction.OpenSearch -> {
                collapsePanel()
                navController?.navigate(R.id.nav_search)
                true
            }
            KeyboardAction.OpenQueue -> {
                if (playerViewModel.queue.isNotEmpty()) {
                    expandPanel()
                    true
                } else false
            }
            KeyboardAction.OpenEqualizer -> {
                if (Preferences.isLimitedExperience) return false
                collapsePanel()
                navController?.navigate(R.id.nav_equalizer)
                true
            }
            KeyboardAction.OpenDashboard -> {
                if (Preferences.isLimitedExperience) return false
                startActivity(Intent(this, DashboardActivity::class.java))
                true
            }
            KeyboardAction.ToggleAbLoop -> {
                if (Preferences.isLimitedExperience) return false
                val loop = playerViewModel.toggleAbLoopPoint()
                when {
                    loop.isActive -> showToast(
                        getString(R.string.ab_loop_active, loop.startMs!!.durationStr(), loop.endMs!!.durationStr())
                    )
                    loop.hasStart -> showToast(
                        getString(R.string.ab_loop_point_a_set, loop.startMs!!.durationStr())
                    )
                    else -> showToast(R.string.ab_loop_cleared)
                }
                true
            }
            KeyboardAction.CollapseOrBack -> {
                if (panelState == com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED) {
                    collapsePanel()
                    true
                } else {
                    false
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun handlePlaybackIntent(intent: Intent) {
        when (intent.action) {
            ACTION_OPEN_SCREEN -> {
                val navController = whichFragment<NavHostFragment>(R.id.fragment_container).navController
                when (intent.getStringExtra(EXTRA_SCREEN)) {
                    SCREEN_EQUALIZER -> if (!Preferences.isLimitedExperience) {
                        navController.navigate(R.id.nav_equalizer)
                    }
                    SCREEN_SLEEP_TIMER -> navController.navigate(R.id.nav_sleep_timer)
                    SCREEN_HOME -> collapsePanel()
                }
                setIntent(Intent())
            }

            ACTION_SHOW_CONTENT -> {
                intent.getStringExtra(EXTRA_CONTENT_TYPE)?.toEnum<ContentType>()?.let { type ->
                    whichFragment<NavHostFragment>(R.id.fragment_container).navController
                        .navigate(R.id.nav_detail_list, detailArgs(type))
                }
                setIntent(Intent())
            }

            APP_SHORTCUT_LAST_ADDED -> {
                playerViewModel.playMediaId(MediaIDs.LAST_ADDED)
                ShortcutManagerCompat.reportShortcutUsed(this, "last_added")
                setIntent(Intent())
            }
            APP_SHORTCUT_TOP_TRACKS -> {
                playerViewModel.playMediaId(MediaIDs.TOP_TRACKS)
                ShortcutManagerCompat.reportShortcutUsed(this, "top_tracks")
                setIntent(Intent())
            }
            APP_SHORTCUT_SHUFFLE -> {
                playerViewModel.playMediaId(MediaIDs.SONGS)
                ShortcutManagerCompat.reportShortcutUsed(this, "shuffle_all")
                setIntent(Intent())
            }
            APP_SHORTCUT_FAVORITES -> {
                playerViewModel.playMediaId(MediaIDs.FAVORITES)
                ShortcutManagerCompat.reportShortcutUsed(this, AppShortcutsManager.SHORTCUT_ID_FAVORITES)
                setIntent(Intent())
            }
            AppShortcutsManager.ACTION_RESUME -> {
                ShortcutManagerCompat.reportShortcutUsed(this, AppShortcutsManager.SHORTCUT_ID_RESUME)
                if (playerViewModel.queue.isNotEmpty()) {
                    playerViewModel.play()
                    expandPanel()
                } else {
                    playerViewModel.restorePlayback()
                    pendingExpandFromIntent = true
                    expandPlayerIfQueueReady()
                }
                setIntent(Intent())
            }
            AppShortcutsManager.ACTION_DASHBOARD -> {
                if (!Preferences.isLimitedExperience) {
                    ShortcutManagerCompat.reportShortcutUsed(this, AppShortcutsManager.SHORTCUT_ID_DASHBOARD)
                    startActivity(Intent(this, DashboardActivity::class.java))
                }
                setIntent(Intent())
            }
            AppShortcutsManager.ACTION_PLAYLIST -> {
                ShortcutManagerCompat.reportShortcutUsed(this, AppShortcutsManager.SHORTCUT_ID_TOP_PLAYLIST)
                val playlistId = intent.getLongExtra(AppShortcutsManager.EXTRA_PLAYLIST_ID, -1L)
                if (playlistId > 0L) {
                    lifecycleScope.launch(Dispatchers.IO) {
                        val songs = repository.playlistSongs(playlistId).toSongs()
                        if (songs.isNotEmpty()) {
                            kotlinx.coroutines.withContext(Dispatchers.Main) {
                                playerViewModel.openQueue(songs, shuffleMode = OpenShuffleMode.Off)
                            }
                        }
                    }
                }
                setIntent(Intent())
            }

            Intent.ACTION_SEARCH -> {
                val query = intent.getStringExtra(SearchManager.QUERY)
                whichFragment<NavHostFragment>(R.id.fragment_container).navController
                    .navigate(
                        R.id.nav_search,
                        Bundle().apply { putString(SearchFragment.QUERY, query) }
                    )
                setIntent(Intent())
            }

            MediaStore.INTENT_ACTION_MEDIA_SEARCH,
            MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH -> {
                SearchQueryProvider.handleSearchIntent(intent) { mainQuery, subQueries ->
                    if (mainQuery == null) {
                        showToast(R.string.invalid_search_params)
                    } else {
                        if (intent.action == MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH) {
                            playerViewModel.playMediaItem(
                                MediaItem.Builder()
                                    .setRequestMetadata(
                                        MediaItem.RequestMetadata.Builder()
                                            .setSearchQuery(mainQuery)
                                            .setExtras(subQueries)
                                            .build()
                                    )
                                    .build()
                            )
                        } else {
                            whichFragment<NavHostFragment>(R.id.fragment_container).navController
                                .navigate(
                                    R.id.nav_search,
                                    Bundle().apply { putString(SearchFragment.QUERY, mainQuery) }
                                )
                        }
                    }
                }
            }

            else -> {
                libraryViewModel.handleIntent(intent).observe(this) { result ->
                    if (result.handled) {
                        if (result.songs.isNotEmpty()) {
                            playerViewModel.openQueue(
                                queue = result.songs,
                                position = result.position,
                                shuffleMode = OpenShuffleMode.Off
                            )
                        }
                        setIntent(Intent())
                    }
                    if (result.failed) {
                        showToast(R.string.unplayable_file)
                    }
                }
            }
        }
    }

    private fun showUpdateDialogIfNeeded() {
        if (!supportFragmentManager.isStateSaved &&
            supportFragmentManager.findFragmentByTag(UpdateDialog.TAG) == null
        ) {
            UpdateDialog().show(supportFragmentManager, UpdateDialog.TAG)
        }
    }

    private fun prepareUpdateViewModel() {
        updateViewModel.run {
            cleanupOutdatedCachedUpdates()

            updateEventObservable.observe(this@MainActivity) { event ->
                event.getContentIfNotConsumed()?.let { result ->
                    when (result.state) {
                        UpdateSearchResult.State.Completed -> {
                            val release = result.data ?: return@let
                            if (release.isNewer(this@MainActivity)) {
                                if (result.wasFromUser || release.isDownloadable(this@MainActivity)) {
                                    showUpdateDialogIfNeeded()
                                }
                            } else {
                                cleanupCachedUpdates()
                                if (result.wasFromUser) {
                                    showToast(R.string.the_app_is_up_to_date)
                                }
                            }
                        }
                        UpdateSearchResult.State.Failed -> {
                            if (result.wasFromUser) {
                                showToast(R.string.could_not_check_for_updates)
                            }
                        }
                        else -> {}
                    }
                }
            }

            lifecycleScope.launch {
                repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    downloadState.collect { installState ->
                        when (installState) {
                            is UpdateInstallState.ReadyToInstall -> {
                                lastNotifiedUpdateFailure = null
                                if (!installState.installerLaunched && !installState.wasCancelledByUser) {
                                    val launchResult = installDownloadedUpdate(this@MainActivity)
                                    if (launchResult == InstallLaunchResult.PERMISSION_REQUIRED) {
                                        showUpdateDialogIfNeeded()
                                    }
                                }
                            }
                            is UpdateInstallState.PermissionRequired -> {
                                onUnknownSourcesPermissionResult(this@MainActivity)
                            }
                            is UpdateInstallState.Failed -> {
                                if (supportFragmentManager.findFragmentByTag(UpdateDialog.TAG) == null &&
                                    lastNotifiedUpdateFailure !== installState
                                ) {
                                    lastNotifiedUpdateFailure = installState
                                    showToast(installState.reason.toMessageRes())
                                }
                            }
                            is UpdateInstallState.Installed -> {
                                lastNotifiedUpdateFailure = null
                                (supportFragmentManager.findFragmentByTag(UpdateDialog.TAG) as? UpdateDialog)
                                    ?.dismissAllowingStateLoss()
                            }
                            is UpdateInstallState.Idle,
                            is UpdateInstallState.Downloading,
                            is UpdateInstallState.Installing -> {
                                lastNotifiedUpdateFailure = null
                            }
                        }
                    }
                }
            }

            updateEvent?.peekContent().let { updateState ->
                if (updateState == null || updateState.state == UpdateSearchResult.State.Idle) {
                    if (NetworkFeature.Updater.isAvailable) {
                        searchForUpdate(false)
                    }
                }
            }
        }
    }

    private fun prepareAppNoticeViewModel() {
        appNoticeViewModel.run {
            noticeEventObservable.observe(this@MainActivity) { event ->
                event.getContentIfNotConsumed()?.let { result ->
                    when (result.state) {
                        AppNoticeCheckResult.State.Completed -> {
                            if (result.notices.isNotEmpty()) {
                                val existingDialog = supportFragmentManager.findFragmentByTag(AppNoticeDialog.TAG)
                                if (existingDialog == null && !supportFragmentManager.isStateSaved) {
                                    AppNoticeDialog().show(supportFragmentManager, AppNoticeDialog.TAG)
                                }
                            } else if (result.wasFromUser) {
                                showToast(R.string.app_notices_none)
                            }
                        }
                        AppNoticeCheckResult.State.Failed -> {
                            if (result.wasFromUser) {
                                showToast(R.string.app_notices_failed)
                            }
                        }
                        else -> {}
                    }
                }
            }
            noticeEvent?.peekContent().let { noticeState ->
                if (noticeState == null || noticeState.state == AppNoticeCheckResult.State.Idle) {
                    if (NetworkFeature.isOnline()) {
                        checkForNotices(fromUser = false)
                    }
                }
            }
        }
    }

    private fun checkBackupFolderOnStartup() {
        if (isFinishing || isDestroyed || !Preferences.onboardShown) return

        lifecycleScope.launch {
            val status = BackupDirectoryHelper.checkBackupDirectoryStatus(this@MainActivity)
            if (status == BackupDirectoryStatus.Valid) return@launch

            if (status == BackupDirectoryStatus.PermissionLost) {
                BackupDirectoryHelper.clearBackupDirectory(
                    PreferenceManager.getDefaultSharedPreferences(this@MainActivity)
                )
            }

            lifecycle.withResumed {
                if (!isFinishing &&
                    !isDestroyed &&
                    !supportFragmentManager.isStateSaved &&
                    supportFragmentManager.findFragmentByTag(BackupFolderMissingDialog.TAG) == null
                ) {
                    BackupFolderMissingDialog.newInstance(status)
                        .show(supportFragmentManager, BackupFolderMissingDialog.TAG)
                }
            }
        }
    }

    companion object {

        const val ACTION_OPEN_SCREEN = "com.ttop.audiodeck.action.OPEN_SCREEN"
        const val EXTRA_SCREEN = "com.ttop.audiodeck.extra.SCREEN"
        const val SCREEN_HOME = "home"
        const val SCREEN_EQUALIZER = "equalizer"
        const val SCREEN_SLEEP_TIMER = "sleep_timer"

        const val ACTION_SHOW_CONTENT = "com.ttop.audiodeck.action.SHOW_CONTENT"
        const val EXTRA_CONTENT_TYPE = "com.ttop.audiodeck.extra.CONTENT_TYPE"
        const val EXTRA_EXPAND_PLAYER = "com.ttop.audiodeck.extra.EXPAND_PLAYER"
        const val EXTRA_OPEN_UPDATE_DIALOG = "com.ttop.audiodeck.extra.OPEN_UPDATE_DIALOG"
        private const val STATE_SELECTED_NAV_DESTINATION = "state_selected_nav_destination"
        private const val APP_SHORTCUT_LAST_ADDED = "com.ttop.audiodeck.shortcut.LAST_ADDED"
        private const val APP_SHORTCUT_TOP_TRACKS = "com.ttop.audiodeck.shortcut.TOP_TRACKS"
        private const val APP_SHORTCUT_SHUFFLE = "com.ttop.audiodeck.shortcut.SHUFFLE"
        private const val APP_SHORTCUT_FAVORITES = "com.ttop.audiodeck.shortcut.FAVORITES"

        private val OLD_SHORTCUT_IDS = listOf(
            "com.ttop.audiodeck.appshortcuts.id.last_added",
            "com.ttop.audiodeck.appshortcuts.id.top_tracks",
            "com.ttop.audiodeck.appshortcuts.id.shuffle_all",
        )
    }
}

internal fun resolveStartDestinationId(
    categories: List<CategoryInfo>,
    startupPage: String,
    isValidDestination: (Int) -> Boolean
): Int {
    val fallback = categories.firstOrNull { it.visible }?.category?.id
        ?: CategoryInfo.Category.Songs.id
    val chosenCategory = categories.firstOrNull {
        it.category.name.equals(startupPage, ignoreCase = true)
    }?.category ?: CategoryInfo.Category.entries.firstOrNull {
        it.name.equals(startupPage, ignoreCase = true)
    }
    return if (chosenCategory != null && isValidDestination(chosenCategory.id)) {
        chosenCategory.id
    } else {
        fallback
    }
}