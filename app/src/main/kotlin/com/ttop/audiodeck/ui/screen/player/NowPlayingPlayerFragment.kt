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

package com.ttop.audiodeck.ui.screen.player

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.provider.DocumentsContract
import android.util.LruCache
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.unit.Velocity
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.DeviceInfo
import androidx.mediarouter.app.MediaRouteChooserDialog
import androidx.mediarouter.app.MediaRouteControllerDialog
import androidx.mediarouter.media.MediaControlIntent
import androidx.mediarouter.media.MediaRouteSelector
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.google.android.gms.cast.framework.CastContext
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.MediaEventBus
import com.ttop.audiodeck.core.model.MediaEvent
import com.ttop.audiodeck.core.model.PaletteColor
import com.ttop.audiodeck.core.model.action.NowPlayingAction
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.core.model.player.PlayerColorSchemeMode
import com.ttop.audiodeck.core.model.player.SideQueuePosition
import com.ttop.audiodeck.core.model.theme.CustomThemeColorOverlay
import com.ttop.audiodeck.core.model.theme.NowPlayingScreen
import com.ttop.audiodeck.data.local.EditTarget
import com.ttop.audiodeck.data.local.LocalMusicVideoResolver
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.model.lyrics.ParsedLyrics
import com.ttop.audiodeck.data.repository.LyricsRepository
import com.ttop.audiodeck.extensions.currentFragment
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.keepScreenOn
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.media.durationStr
import com.ttop.audiodeck.extensions.navigation.findActivityNavController
import com.ttop.audiodeck.extensions.navigation.songDetailArgs
import com.ttop.audiodeck.extensions.resources.isColorLight
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.core.palette.PaletteProcessor
import com.ttop.audiodeck.playback.MusicVideoPlaybackBridge
import com.ttop.audiodeck.ui.component.base.AbsSlidingMusicPanelActivity
import com.ttop.audiodeck.ui.component.base.AbsTagEditorActivity
import com.ttop.audiodeck.ui.component.base.AbsThemeActivity
import com.ttop.audiodeck.ui.component.base.goToAlbum
import com.ttop.audiodeck.ui.component.base.goToArtist
import com.ttop.audiodeck.ui.component.base.goToDestination
import com.ttop.audiodeck.ui.component.base.goToGenres
import com.ttop.audiodeck.ui.component.compose.player.PlayerActions
import com.ttop.audiodeck.ui.component.compose.player.PlayerUiState
import com.ttop.audiodeck.ui.component.menu.MenuBottomSheetDialog
import com.ttop.audiodeck.ui.component.menu.onSongMenu
import com.ttop.audiodeck.ui.component.preferences.dialog.NowPlayingExtraInfoPreferenceDialog
import com.ttop.audiodeck.ui.component.preferences.dialog.NowPlayingScreenPreferenceDialog
import com.ttop.audiodeck.ui.screen.MainActivity
import com.ttop.audiodeck.ui.screen.dashboard.DashboardActivity
import com.ttop.audiodeck.ui.screen.equalizer.EqualizerFragment
import com.ttop.audiodeck.ui.screen.equalizer.EqualizerFragmentArgs
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.ui.screen.lyrics.LyricsEditorFragmentArgs
import com.ttop.audiodeck.ui.screen.lyrics.LyricsUiState
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
import com.ttop.audiodeck.ui.screen.player.styles.BentoPlayerScreen
import com.ttop.audiodeck.ui.screen.player.styles.CardPlayerScreen
import com.ttop.audiodeck.ui.screen.player.styles.ClassicPlayerScreen
import com.ttop.audiodeck.ui.screen.player.styles.DockPlayerScreen
import com.ttop.audiodeck.ui.screen.player.styles.FadePlayerScreen
import com.ttop.audiodeck.ui.screen.queue.QueueFragmentArgs
import com.ttop.audiodeck.ui.screen.tageditor.SongTagEditorActivity
import com.ttop.audiodeck.ui.screen.trivia.SongTriviaBottomSheet
import com.ttop.audiodeck.ui.screen.trivia.SongTriviaViewModel
import com.ttop.audiodeck.ui.screen.video.MusicVideoViewModel
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.ALWAYS_SHOW_LYRICS
import com.ttop.audiodeck.util.ALWAYS_SHOW_QUEUE_LARGE_SCREEN
import com.ttop.audiodeck.util.CUSTOM_PRIMARY
import com.ttop.audiodeck.util.CUSTOM_SURFACE
import com.ttop.audiodeck.util.DISPLAY_EXTRA_INFO
import com.ttop.audiodeck.util.ENABLE_EXPERIMENTAL
import com.ttop.audiodeck.util.ENABLE_MUSIC_VIDEO
import com.ttop.audiodeck.util.ENABLE_SONG_TRIVIA
import com.ttop.audiodeck.util.ENABLE_SCROLLING_TEXT
import com.ttop.audiodeck.util.EXPERIENCE_MODE
import com.ttop.audiodeck.util.EXTRA_INFO
import com.ttop.audiodeck.util.GENERAL_THEME
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.core.model.player.LocalMusicVideoLocation
import com.ttop.audiodeck.util.LOCAL_MUSIC_VIDEO_FOLDER_URI
import com.ttop.audiodeck.util.LOCAL_MUSIC_VIDEO_LOCATION
import com.ttop.audiodeck.util.LYRICS_GESTURE_DOUBLE_TAP
import com.ttop.audiodeck.util.LYRICS_ON_COVER
import com.ttop.audiodeck.util.LYRICS_OVER_ALBUM_ART
import com.ttop.audiodeck.util.MUSIC_VIDEO_PROVIDER
import com.ttop.audiodeck.util.NOW_PLAYING_SCREEN
import com.ttop.audiodeck.util.NOW_PLAYING_SCREEN_FOLDABLE
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.ROUND_ALBUM_COVER
import com.ttop.audiodeck.util.SHOW_MUSIC_VIDEO
import com.ttop.audiodeck.util.SHOW_TRIVIA_BUTTON
import com.ttop.audiodeck.util.UNIFIED_NPS
import com.ttop.audiodeck.util.oem.SystemMediaControlResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel

/**
 * Unified Jetpack Compose Now Playing host fragment that replaces legacy `AbsPlayerFragment`,
 * `AbsPlayerControlsFragment`, `CoverPagerFragment`, `ImageFragment`, `CoverLyricsFragment`,
 * and all per-style XML fragments.
 */
class NowPlayingPlayerFragment : Fragment(),
    SharedPreferences.OnSharedPreferenceChangeListener,
    NavController.OnDestinationChangedListener {

    private val playerViewModel: PlayerViewModel by activityViewModel()
    private val libraryViewModel: LibraryViewModel by activityViewModel()
    private val lyricsViewModel: LyricsViewModel by activityViewModel()
    private val musicVideoViewModel: MusicVideoViewModel by viewModel()
    private val songTriviaViewModel: SongTriviaViewModel by viewModel()
    private val mediaEventBus: MediaEventBus by inject()
    private val lyricsRepository: LyricsRepository by inject()

    private val paletteCache = LruCache<Long, PaletteColor>(48)
    private var paletteJob: Job? = null
    private var prefetchPaletteJob: Job? = null
    private var navController: NavController? = null
    private var isDialogDestination = false

    private var screenState by mutableStateOf(Preferences.nowPlayingScreen)
    private var colorSchemeModeState by mutableStateOf(
        Preferences.getNowPlayingColorSchemeMode(Preferences.nowPlayingScreen)
    )
    private var transitionState by mutableStateOf(
        Preferences.getNowPlayingTransition(Preferences.nowPlayingScreen)
    )
    private var roundAlbumCoverState by mutableStateOf(Preferences.roundAlbumCover)
    private var enableScrollingTextState by mutableStateOf(Preferences.enableScrollingText)
    private var isExtraInfoEnabledState by mutableStateOf(computeExtraInfoEnabled())
    private var isPanelExpandedState by mutableStateOf(false)
    private var isLyricsVisibleState by mutableStateOf(false)
    private var lyricsOverAlbumArtState by mutableStateOf(Preferences.lyricsOverAlbumArt)
    private var lyricsGestureDoubleTapState by mutableStateOf(Preferences.lyricsGestureDoubleTap)
    private var alwaysShowLyricsState by mutableStateOf(Preferences.alwaysShowLyrics)
    private var isExperimentalEnabledState by mutableStateOf(Preferences.enableExperimentalSettings)
    private var isLimitedExperienceState by mutableStateOf(Preferences.isLimitedExperience)
    private var enableMusicVideoState by mutableStateOf(Preferences.enableMusicVideo)
    private var enableSongTriviaState by mutableStateOf(Preferences.enableSongTrivia)
    private var showTriviaButtonState by mutableStateOf(Preferences.showTriviaButton)
    private var alwaysShowQueueLargeScreenState by mutableStateOf(Preferences.alwaysShowQueueLargeScreen)
    private var showMusicVideoState by mutableStateOf(false)
    private var autoPlayMusicVideoState by mutableStateOf(false)
    private var musicVideoProviderState by mutableStateOf(Preferences.musicVideoProvider)
    private var localMusicVideoLocationState by mutableStateOf(Preferences.localMusicVideoLocation)
    private var localMusicVideoFolderUriState by mutableStateOf(Preferences.localMusicVideoFolderUri)
    private var localVideoPermRevision by mutableIntStateOf(0)
    private var lastKnownLocalVideoPerm: Boolean? = null
    private var currentSongHasLocalVideo by mutableStateOf(false)
    private var isFavoriteState by mutableStateOf(false)
    private var showTriviaSheetState by mutableStateOf(false)

    override fun onResume() {
        super.onResume()
        val hasPermNow = LocalMusicVideoResolver.hasVideoReadPermission(requireContext())
        if (lastKnownLocalVideoPerm != null && lastKnownLocalVideoPerm != hasPermNow) {
            localVideoPermRevision++
        }
        lastKnownLocalVideoPerm = hasPermNow
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            val restoredShow = savedInstanceState.getBoolean(STATE_SHOW_MUSIC_VIDEO, false) &&
                Preferences.enableMusicVideo
            showMusicVideoState = restoredShow
            autoPlayMusicVideoState = restoredShow &&
                savedInstanceState.getBoolean(STATE_AUTO_PLAY_MUSIC_VIDEO, false)
            Preferences.showMusicVideo = restoredShow
            showTriviaSheetState = savedInstanceState.getBoolean(STATE_SHOW_TRIVIA_SHEET, false) &&
                Preferences.enableSongTrivia
        } else if (MusicVideoPlaybackBridge.isActive && Preferences.enableMusicVideo) {
            showMusicVideoState = true
            autoPlayMusicVideoState = MusicVideoPlaybackBridge.isPlaying
            Preferences.showMusicVideo = true
        } else {
            // Do not automatically resume or play music videos on a fresh app launch
            Preferences.showMusicVideo = false
            showMusicVideoState = false
            autoPlayMusicVideoState = false
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_SHOW_MUSIC_VIDEO, showMusicVideoState)
        outState.putBoolean(
            STATE_AUTO_PLAY_MUSIC_VIDEO,
            showMusicVideoState && (MusicVideoPlaybackBridge.isPlaying || autoPlayMusicVideoState)
        )
        outState.putBoolean(STATE_SHOW_TRIVIA_SHEET, showTriviaSheetState)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            isClickable = true
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setContent {
                AudioDeckTheme {
                    val context = LocalContext.current
                    val queue by playerViewModel.queueFlow.collectAsStateWithLifecycle()
                    val position by playerViewModel.positionFlow.collectAsStateWithLifecycle()
                    val currentSong by playerViewModel.currentSongFlow.collectAsStateWithLifecycle(
                        minActiveState = Lifecycle.State.CREATED
                    )
                    val nextSong by playerViewModel.nextSongFlow.collectAsStateWithLifecycle()
                    val extraInfo by playerViewModel.extraInfoFlow.collectAsStateWithLifecycle()
                    val isPlaying by playerViewModel.isPlayingFlow.collectAsStateWithLifecycle()
                    val repeatMode by playerViewModel.repeatModeFlow.collectAsStateWithLifecycle()
                    val shuffleModeEnabled by playerViewModel.shuffleModeFlow.collectAsStateWithLifecycle()
                    val progressMsState = playerViewModel.progressFlow.collectAsStateWithLifecycle()
                    val progressMsProvider = remember(progressMsState) { { progressMsState.value } }
                    val durationMs by playerViewModel.durationFlow.collectAsStateWithLifecycle()
                    val abLoop by playerViewModel.abLoopFlow.collectAsStateWithLifecycle()
                    val waveformState by playerViewModel.waveformStateFlow.collectAsStateWithLifecycle()
                    val rawColorScheme by playerViewModel.colorSchemeFlow.collectAsStateWithLifecycle()
                    val deviceInfo by playerViewModel.deviceInfoFlow.collectAsStateWithLifecycle()
                    val musicVideoState by musicVideoViewModel.uiState.collectAsStateWithLifecycle(
                        minActiveState = Lifecycle.State.CREATED
                    )
                    val triviaState by songTriviaViewModel.uiState.collectAsStateWithLifecycle()
                    val miniPlayerPalette by playerViewModel.miniPlayerPaletteFlow.collectAsStateWithLifecycle()

                    val effectiveColorScheme = remember(rawColorScheme, miniPlayerPalette, context) {
                        if (rawColorScheme == PlayerColorScheme.Unspecified) {
                            PlayerColorScheme.themeColorScheme(context, miniPlayerPalette)
                        } else {
                            rawColorScheme
                        }
                    }

                    val isTopArtworkLight = remember(miniPlayerPalette, effectiveColorScheme.surfaceColor) {
                        (miniPlayerPalette?.topEdgeColor ?: effectiveColorScheme.surfaceColor).isColorLight
                    }

                    LaunchedEffect(
                        screenState,
                        isPanelExpandedState,
                        showMusicVideoState,
                        isLyricsVisibleState,
                        lyricsOverAlbumArtState
                    ) {
                        if (isPanelExpandedState) {
                            (activity as? AbsSlidingMusicPanelActivity)?.refreshExpandedPlayerSystemBars()
                        }
                    }

                    var requestedLocalVideoPerm by rememberSaveable { mutableStateOf(false) }
                    val localVideoPermissionLauncher = rememberLauncherForActivityResult(
                        ActivityResultContracts.RequestPermission()
                    ) { granted ->
                        if (granted) {
                            localVideoPermRevision++
                            if (showMusicVideoState) {
                                musicVideoViewModel.refresh()
                            }
                        }
                    }

                    val useLocalVideos = musicVideoProviderState.usesLocalVideos
                    val localVideosOnly = musicVideoProviderState.isLocalOnly

                    // Check local music video availability when "Local files only" is selected
                    var localVideoAvailability by remember { mutableStateOf<Pair<Long, Boolean>?>(null) }
                    LaunchedEffect(
                        enableMusicVideoState,
                        localVideosOnly,
                        localMusicVideoLocationState,
                        localMusicVideoFolderUriState,
                        currentSong.id,
                        currentSong.data,
                        localVideoPermRevision
                    ) {
                        if (!enableMusicVideoState || !localVideosOnly || currentSong == Song.emptySong) {
                            localVideoAvailability = null
                            currentSongHasLocalVideo = false
                            return@LaunchedEffect
                        }
                        val songUri = currentSong.uri.takeIf { it != android.net.Uri.EMPTY }
                        val hasLocal = musicVideoViewModel.hasLocalVideoForSong(
                            songFilePath = currentSong.data,
                            songContentUri = songUri?.toString(),
                            songTitle = currentSong.title
                        )
                        localVideoAvailability = currentSong.id to hasLocal
                        currentSongHasLocalVideo = hasLocal
                        if (!hasLocal && showMusicVideoState) {
                            setMusicVideoVisible(show = false, fromUser = false)
                        }
                    }

                    val hasConfirmedLocalVideo = localVideoAvailability?.first == currentSong.id &&
                        localVideoAvailability?.second == true
                    val isMusicVideoAvailableForSong = enableMusicVideoState &&
                        (!localVideosOnly || hasConfirmedLocalVideo)

                    // Automatically load matching local or YouTube music video when enabled
                    LaunchedEffect(
                        showMusicVideoState,
                        musicVideoProviderState,
                        localMusicVideoLocationState,
                        localMusicVideoFolderUriState,
                        hasConfirmedLocalVideo,
                        currentSong.id
                    ) {
                        if (showMusicVideoState && currentSong != Song.emptySong) {
                            if (localVideosOnly && !hasConfirmedLocalVideo) {
                                return@LaunchedEffect
                            }
                            val songUri = currentSong.uri.takeIf { it != android.net.Uri.EMPTY }
                            val needsVideoPermission = useLocalVideos &&
                                localMusicVideoLocationState == LocalMusicVideoLocation.SameAsSong &&
                                !requestedLocalVideoPerm &&
                                !LocalMusicVideoResolver.hasVideoReadPermission(context) &&
                                (songUri == null || !DocumentsContract.isTreeUri(songUri))
                            if (needsVideoPermission) {
                                requestedLocalVideoPerm = true
                                localVideoPermissionLauncher.launch(Manifest.permission.READ_MEDIA_VIDEO)
                            }
                            musicVideoViewModel.loadForSongIfNeeded(
                                songId = currentSong.id,
                                songTitle = currentSong.title,
                                songArtist = currentSong.artistName,
                                songDurationMs = currentSong.duration,
                                songFilePath = currentSong.data,
                                songContentUri = songUri?.toString()
                            )
                        }
                    }

                    val panelActivity = activity as? AbsSlidingMusicPanelActivity
                    val hasSideQueue = panelActivity?.hasSideQueuePanel() == true
                    val sideQueueOverlayProgress = panelActivity?.sideQueueOverlayProgress ?: 0f
                    val sideQueueOverlayPosition =
                        panelActivity?.sideQueueOverlayPosition ?: SideQueuePosition.Right

                    val uiState = PlayerUiState(
                        screen = screenState,
                        colorScheme = effectiveColorScheme,
                        transition = transitionState,
                        queue = queue,
                        currentPosition = position.current,
                        currentSong = currentSong,
                        nextSong = nextSong,
                        nextSongLabel = formatNextSongInfo(nextSong),
                        artistLabel = currentSong.displayArtistName(),
                        extraInfo = extraInfo,
                        isExtraInfoEnabled = isExtraInfoEnabledState,
                        isPlaying = isPlaying,
                        isFavorite = isFavoriteState,
                        repeatMode = repeatMode,
                        shuffleModeEnabled = shuffleModeEnabled,
                        progressMsProvider = progressMsProvider,
                        durationMs = durationMs,
                        abLoop = abLoop,
                        waveformState = waveformState,
                        roundAlbumCover = roundAlbumCoverState,
                        enableScrollingText = enableScrollingTextState,
                        isPanelExpanded = isPanelExpandedState,
                        isLyricsVisible = isLyricsVisibleState,
                        lyricsOverAlbumArt = lyricsOverAlbumArtState,
                        lyricsGestureDoubleTap = lyricsGestureDoubleTapState,
                        alwaysShowLyrics = alwaysShowLyricsState,
                        isCasting = deviceInfo.playbackType == DeviceInfo.PLAYBACK_TYPE_REMOTE,
                        hasSideQueue = hasSideQueue,
                        hideQueueButton = alwaysShowQueueLargeScreenState && (context.isTablet() || resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE || resources.configuration.smallestScreenWidthDp >= 600),
                        isExperimentalEnabled = isExperimentalEnabledState,
                        isLimitedExperience = isLimitedExperienceState,
                        isMusicVideoEnabled = isMusicVideoAvailableForSong,
                        showTriviaButton = enableSongTriviaState && showTriviaButtonState,
                        showMusicVideo = showMusicVideoState,
                        autoPlayMusicVideo = autoPlayMusicVideoState,
                        musicVideoState = musicVideoState,
                        isTopArtworkLight = isTopArtworkLight,
                        sideQueueOverlayProgress = sideQueueOverlayProgress,
                        sideQueueOverlayPosition = sideQueueOverlayPosition
                    )

                    val actions = remember {
                        PlayerActions(
                            onTogglePlayPause = { playerViewModel.togglePlayPause() },
                            onSeekTo = { target -> playerViewModel.seekTo(target) },
                            onSeekToNext = { playerViewModel.seekToNext() },
                            onSeekToPrevious = { playerViewModel.seekToPrevious() },
                            onSeekForward = { playerViewModel.seekForward() },
                            onSeekBackward = { playerViewModel.seekBack() },
                            onPlaySongAt = { index -> playerViewModel.playSongAt(index) },
                            onCycleRepeatMode = { playerViewModel.cycleRepeatMode() },
                            onToggleShuffleMode = { playerViewModel.toggleShuffleMode() },
                            onToggleFavorite = { playerViewModel.toggleFavorite() },
                            onToggleLyrics = { toggleCoverLyrics() },
                            onOpenQueue = { onQuickActionEvent(NowPlayingAction.OpenPlayQueue) },
                            onOpenTrivia = {
                                if (!enableSongTriviaState) return@PlayerActions
                                val song = playerViewModel.currentSong
                                if (song != Song.emptySong) {
                                    songTriviaViewModel.loadForSong(song)
                                    showTriviaSheetState = true
                                }
                            },
                            onOpenOverflowMenu = { showOverflowMenu() },
                            onOpenExtraInfoDialog = { openExtraInfoDialog() },
                            onCollapsePanel = {
                                (activity as? AbsSlidingMusicPanelActivity)?.collapsePanel()
                            },
                            onQuickAction = { action -> onQuickActionEvent(action) },
                            onOpenEqualizer = { openEqualizer() },
                            onOpenLyricsEditor = { openLyricsEditor() },
                            onOpenTagEditor = { onQuickActionEvent(NowPlayingAction.TagEditor) },
                            onSetShowMusicVideo = { show -> setMusicVideoVisible(show) },
                            onMusicVideoPlaying = {
                                autoPlayMusicVideoState = true
                                val video = musicVideoViewModel.uiState.value.selectedVideo
                                val song = playerViewModel.currentSong
                                MusicVideoPlaybackBridge.updatePlayback(
                                    isActive = true,
                                    isPlaying = true,
                                    isBuffering = false,
                                    title = video?.title?.ifBlank { song.title } ?: song.title,
                                    artist = video?.channelTitle?.ifBlank { song.displayArtistName() }
                                        ?: song.displayArtistName(),
                                    videoId = video?.videoId.orEmpty()
                                )
                                musicVideoViewModel.onEmbedPlayerPlaying()
                            },
                            onMusicVideoBuffering = {
                                val video = musicVideoViewModel.uiState.value.selectedVideo
                                val song = playerViewModel.currentSong
                                if (showMusicVideoState) {
                                    MusicVideoPlaybackBridge.updatePlayback(
                                        isActive = true,
                                        isPlaying = true,
                                        isBuffering = true,
                                        title = video?.title?.ifBlank { song.title } ?: song.title,
                                        artist = video?.channelTitle?.ifBlank { song.displayArtistName() }
                                            ?: song.displayArtistName(),
                                        videoId = video?.videoId.orEmpty()
                                    )
                                }
                                musicVideoViewModel.onEmbedPlayerBuffering()
                            },
                            onMusicVideoPaused = {
                                autoPlayMusicVideoState = false
                                val video = musicVideoViewModel.uiState.value.selectedVideo
                                val song = playerViewModel.currentSong
                                if (showMusicVideoState) {
                                    MusicVideoPlaybackBridge.updatePlayback(
                                        isActive = true,
                                        isPlaying = false,
                                        isBuffering = false,
                                        title = video?.title?.ifBlank { song.title } ?: song.title,
                                        artist = video?.channelTitle?.ifBlank { song.displayArtistName() }
                                            ?: song.displayArtistName(),
                                        videoId = video?.videoId.orEmpty()
                                    )
                                }
                            },
                            onMusicVideoProgress = { positionMs, durationMs ->
                                if (showMusicVideoState) {
                                    MusicVideoPlaybackBridge.updateProgress(positionMs, durationMs)
                                }
                            },
                            onMusicVideoError = { code ->
                                if (showMusicVideoState) {
                                    MusicVideoPlaybackBridge.updatePlayback(
                                        isActive = true,
                                        isPlaying = false,
                                        isBuffering = false
                                    )
                                }
                                musicVideoViewModel.onEmbedPlayerError(code)
                            },
                            onMusicVideoSelectCandidate = { candidate ->
                                musicVideoViewModel.selectCandidate(candidate)
                            },
                            onMusicVideoTryNext = {
                                musicVideoViewModel.tryNextCandidate()
                            },
                            onMusicVideoRefresh = {
                                musicVideoViewModel.refresh()
                            },
                            onMusicVideoSaveApiKey = { key ->
                                musicVideoViewModel.saveApiKeyAndRetry(key)
                            },
                            onMusicVideoSwitchToInnerTube = {
                                musicVideoViewModel.switchToInnerTubeAndRetry()
                                musicVideoProviderState = Preferences.musicVideoProvider
                            },
                            onMusicVideoLoadCaptions = { videoId ->
                                musicVideoViewModel.loadCaptionsForVideo(videoId)
                            },
                            onMusicVideoClose = { setMusicVideoVisible(false) }
                        )
                    }

                    val hostView = LocalView.current
                    val nestedScrollInterop = rememberNestedScrollInteropConnection()
                    val sheetDragScrollState = rememberScrollableState { 0f }
                    val sheetNestedScroll = remember(nestedScrollInterop) {
                        object : NestedScrollConnection {
                            override fun onPreScroll(
                                available: Offset,
                                source: NestedScrollSource
                            ): Offset {
                                return if (source == NestedScrollSource.UserInput) {
                                    nestedScrollInterop.onPreScroll(available, source)
                                } else {
                                    Offset.Zero
                                }
                            }

                            override fun onPostScroll(
                                consumed: Offset,
                                available: Offset,
                                source: NestedScrollSource
                            ): Offset {
                                return if (source == NestedScrollSource.UserInput) {
                                    nestedScrollInterop.onPostScroll(consumed, available, source)
                                } else {
                                    Offset.Zero
                                }
                            }

                            override suspend fun onPreFling(available: Velocity): Velocity {
                                return nestedScrollInterop.onPreFling(available)
                            }

                            override suspend fun onPostFling(
                                consumed: Velocity,
                                available: Velocity
                            ): Velocity {
                                return nestedScrollInterop.onPostFling(consumed, available)
                            }
                        }
                    }

                    LaunchedEffect(hostView) {
                        hostView.requestLayout()
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(sheetNestedScroll)
                            .scrollable(
                                state = sheetDragScrollState,
                                orientation = Orientation.Vertical
                            )
                    ) {
                        when (screenState) {
                            NowPlayingScreen.Card -> CardPlayerScreen(
                                state = uiState,
                                actions = actions,
                                lyricsViewModel = lyricsViewModel
                            )

                            NowPlayingScreen.Classic -> ClassicPlayerScreen(
                                state = uiState,
                                actions = actions,
                                lyricsViewModel = lyricsViewModel
                            )

                            NowPlayingScreen.Fade -> FadePlayerScreen(
                                state = uiState,
                                actions = actions,
                                lyricsViewModel = lyricsViewModel
                            )

                            NowPlayingScreen.Bento -> BentoPlayerScreen(
                                state = uiState,
                                actions = actions,
                                lyricsViewModel = lyricsViewModel
                            )

                            NowPlayingScreen.Dock -> DockPlayerScreen(
                                state = uiState,
                                actions = actions,
                                lyricsViewModel = lyricsViewModel
                            )
                        }

                        if (showTriviaSheetState) {
                            SongTriviaBottomSheet(
                                state = triviaState,
                                playerColorScheme = effectiveColorScheme,
                                onNextFact = { songTriviaViewModel.nextFact() },
                                onDismiss = { showTriviaSheetState = false }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        syncSettingsFromPreferences()

        val panelExpanded =
            (activity as? AbsSlidingMusicPanelActivity)?.panelState == BottomSheetBehavior.STATE_EXPANDED
        isPanelExpandedState = panelExpanded
        isLyricsVisibleState = panelExpanded && shouldShowLyrics()

        navController = runCatching {
            findActivityNavController(R.id.fragment_container)
        }.getOrNull()
        navController?.addOnDestinationChangedListener(this)

        Preferences.registerOnSharedPreferenceChangeListener(this)

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.currentSongFlow.collect { song ->
                observeFavorite(song)
                updateColorSchemeForSong(song)
                prefetchAdjacentPalettes()
            }
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.miniPlayerPaletteFlow.collect { palette ->
                if (colorSchemeModeState == PlayerColorSchemeMode.AppTheme &&
                    Preferences.generalTheme == GeneralTheme.ALBUM_ART
                ) {
                    val activeSong = playerViewModel.currentSong
                    if (palette == null ||
                        activeSong == Song.emptySong ||
                        playerViewModel.miniPlayerPaletteSongId == activeSong.id
                    ) {
                        context?.let { ctx ->
                            playerViewModel.generatePlayerScheme(ctx, colorSchemeModeState, palette)
                        }
                    }
                }
            }
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.queueFlow.collect {
                prefetchAdjacentPalettes()
            }
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            mediaEventBus.eventFlow
                .filter { it == MediaEvent.FavoriteContentChanged }
                .collect {
                    observeFavorite(playerViewModel.currentSong)
                }
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.isPlayingFlow.collect {
                updateKeepScreenOn()
            }
        }
    }

    override fun onDestroyView() {
        paletteJob?.cancel()
        paletteJob = null
        prefetchPaletteJob?.cancel()
        prefetchPaletteJob = null
        navController?.removeOnDestinationChangedListener(this)
        navController = null
        Preferences.unregisterOnSharedPreferenceChangeListener(this)
        activity?.keepScreenOn(false)
        super.onDestroyView()
    }

    fun isFullBleedArtworkBehindStatusBar(): Boolean {
        val isFullBleedScreen =
            screenState == NowPlayingScreen.Card || screenState == NowPlayingScreen.Fade
        if (!isFullBleedScreen) return false
        val isMusicVideoActive = showMusicVideoState && !isLyricsVisibleState
        if (isMusicVideoActive) return false
        if (isLyricsVisibleState && !lyricsOverAlbumArtState) return false
        return true
    }

    fun onShow() {
        isPanelExpandedState = true
        isLyricsVisibleState = shouldShowLyrics()
        updateKeepScreenOn()
    }

    fun onHide() {
        isPanelExpandedState = false
        isLyricsVisibleState = false
        activity?.keepScreenOn(false)
    }

    override fun onDestinationChanged(
        controller: NavController,
        destination: NavDestination,
        arguments: Bundle?
    ) {
        isDialogDestination = destination.navigatorName == "dialog"
        updateKeepScreenOn()
    }

    override fun onSharedPreferenceChanged(preferences: SharedPreferences, key: String?) {
        if (key == null) return
        val activeScreen = Preferences.nowPlayingScreen
        when {
            key == EXPERIENCE_MODE -> {
                syncSettingsFromPreferences()
                if (!showMusicVideoState) {
                    autoPlayMusicVideoState = false
                    MusicVideoPlaybackBridge.updatePlayback(
                        isActive = false,
                        isPlaying = false,
                        isBuffering = false
                    )
                }
                if (!enableSongTriviaState) {
                    showTriviaSheetState = false
                }
                isLyricsVisibleState = isPanelExpandedState && shouldShowLyrics()
                updateColorSchemeForSong(playerViewModel.currentSong)
                prefetchAdjacentPalettes()
                updateKeepScreenOn()
            }

            key == NOW_PLAYING_SCREEN ||
                key == NOW_PLAYING_SCREEN_FOLDABLE ||
                key == UNIFIED_NPS -> {
                syncSettingsFromPreferences()
                isLyricsVisibleState = isPanelExpandedState && shouldShowLyrics()
                updateColorSchemeForSong(playerViewModel.currentSong)
                updateKeepScreenOn()
            }

            key == GENERAL_THEME ||
                key == CUSTOM_PRIMARY ||
                key == CUSTOM_SURFACE -> {
                updateColorSchemeForSong(playerViewModel.currentSong)
                prefetchAdjacentPalettes()
            }

            key == Preferences.getNowPlayingColorSchemeKey(activeScreen) -> {
                colorSchemeModeState = Preferences.getNowPlayingColorSchemeMode(activeScreen)
                updateColorSchemeForSong(playerViewModel.currentSong)
                prefetchAdjacentPalettes()
            }

            key == Preferences.getNowPlayingTransitionKey(activeScreen) -> {
                transitionState = Preferences.getNowPlayingTransition(activeScreen)
            }

            key == ROUND_ALBUM_COVER -> {
                roundAlbumCoverState = Preferences.roundAlbumCover
            }

            key == ENABLE_SCROLLING_TEXT -> {
                enableScrollingTextState = Preferences.enableScrollingText
            }

            key == DISPLAY_EXTRA_INFO || key == EXTRA_INFO -> {
                isExtraInfoEnabledState = computeExtraInfoEnabled()
                playerViewModel.refreshExtraInfo()
            }

            key == LYRICS_ON_COVER -> {
                isLyricsVisibleState = isPanelExpandedState && shouldShowLyrics()
                updateKeepScreenOn()
            }

            key == ALWAYS_SHOW_LYRICS -> {
                alwaysShowLyricsState = Preferences.alwaysShowLyrics
                isLyricsVisibleState = isPanelExpandedState && shouldShowLyrics()
                updateKeepScreenOn()
            }

            key == LYRICS_OVER_ALBUM_ART -> {
                lyricsOverAlbumArtState = Preferences.lyricsOverAlbumArt
            }

            key == LYRICS_GESTURE_DOUBLE_TAP -> {
                lyricsGestureDoubleTapState = Preferences.lyricsGestureDoubleTap
            }

            key == SHOW_MUSIC_VIDEO || key == ENABLE_MUSIC_VIDEO || key == ENABLE_EXPERIMENTAL -> {
                isExperimentalEnabledState = Preferences.enableExperimentalSettings
                enableMusicVideoState = Preferences.enableMusicVideo
                showMusicVideoState = Preferences.showMusicVideo
                musicVideoProviderState = Preferences.musicVideoProvider
                if (!showMusicVideoState) {
                    autoPlayMusicVideoState = false
                    MusicVideoPlaybackBridge.updatePlayback(
                        isActive = false,
                        isPlaying = false,
                        isBuffering = false
                    )
                }
                isLyricsVisibleState = isPanelExpandedState && shouldShowLyrics()
                updateKeepScreenOn()
            }

            key == ENABLE_SONG_TRIVIA || key == SHOW_TRIVIA_BUTTON -> {
                enableSongTriviaState = Preferences.enableSongTrivia
                showTriviaButtonState = Preferences.showTriviaButton
                if (!enableSongTriviaState) {
                    showTriviaSheetState = false
                }
            }

            key == ALWAYS_SHOW_QUEUE_LARGE_SCREEN -> {
                alwaysShowQueueLargeScreenState = Preferences.alwaysShowQueueLargeScreen
            }

            key == MUSIC_VIDEO_PROVIDER ||
                key == LOCAL_MUSIC_VIDEO_LOCATION ||
                key == LOCAL_MUSIC_VIDEO_FOLDER_URI -> {
                musicVideoProviderState = Preferences.musicVideoProvider
                localMusicVideoLocationState = Preferences.localMusicVideoLocation
                localMusicVideoFolderUriState = Preferences.localMusicVideoFolderUri
            }
        }
    }

    private fun syncSettingsFromPreferences() {
        val screen = Preferences.nowPlayingScreen
        screenState = screen
        colorSchemeModeState = Preferences.getNowPlayingColorSchemeMode(screen)
        transitionState = Preferences.getNowPlayingTransition(screen)
        roundAlbumCoverState = Preferences.roundAlbumCover
        enableScrollingTextState = Preferences.enableScrollingText
        isExtraInfoEnabledState = computeExtraInfoEnabled()
        lyricsOverAlbumArtState = Preferences.lyricsOverAlbumArt
        lyricsGestureDoubleTapState = Preferences.lyricsGestureDoubleTap
        alwaysShowLyricsState = Preferences.alwaysShowLyrics
        isExperimentalEnabledState = Preferences.enableExperimentalSettings
        isLimitedExperienceState = Preferences.isLimitedExperience
        enableMusicVideoState = Preferences.enableMusicVideo
        enableSongTriviaState = Preferences.enableSongTrivia
        showTriviaButtonState = Preferences.showTriviaButton
        alwaysShowQueueLargeScreenState = Preferences.alwaysShowQueueLargeScreen
        showMusicVideoState = Preferences.showMusicVideo
        musicVideoProviderState = Preferences.musicVideoProvider
        localMusicVideoLocationState = Preferences.localMusicVideoLocation
        localMusicVideoFolderUriState = Preferences.localMusicVideoFolderUri
    }

    private fun shouldShowLyrics(): Boolean =
        !showMusicVideoState &&
            screenState.supportsCoverLyrics &&
            (alwaysShowLyricsState || Preferences.showLyricsOnCover)

    private fun toggleCoverLyrics() {
        if (!screenState.supportsCoverLyrics || alwaysShowLyricsState) return
        val newValue = !Preferences.showLyricsOnCover
        Preferences.showLyricsOnCover = newValue
        isLyricsVisibleState = isPanelExpandedState && newValue
        updateKeepScreenOn()
    }

    private fun updateKeepScreenOn() {
        val keepOn = isPanelExpandedState &&
            !isDialogDestination &&
            (showMusicVideoState || (isLyricsVisibleState && playerViewModel.isPlaying))
        activity?.keepScreenOn(keepOn)
    }

    private fun observeFavorite(song: Song) {
        if (!isAdded || view == null) return
        libraryViewModel.isSongFavorite(song).observe(viewLifecycleOwner) { favorite ->
            isFavoriteState = favorite
        }
    }

    private fun updateColorSchemeForSong(song: Song) {
        val ctx = context ?: return
        val mode = colorSchemeModeState
        val usesAlbumArtAppTheme =
            mode == PlayerColorSchemeMode.AppTheme && Preferences.generalTheme == GeneralTheme.ALBUM_ART
        paletteJob?.cancel()

        if ((mode == PlayerColorSchemeMode.AppTheme && !usesAlbumArtAppTheme) ||
            song == Song.emptySong ||
            song.id <= 0L
        ) {
            playerViewModel.generatePlayerScheme(ctx, mode, null)
            return
        }

        val cached = paletteCache.get(song.id)
            ?: playerViewModel.miniPlayerPaletteFlow.value
                ?.takeIf { playerViewModel.miniPlayerPaletteSongId == song.id }
            ?: Preferences.getCachedMiniPlayerPalette(song.id)

        if (cached != null) {
            paletteCache.put(song.id, cached)
            playerViewModel.generatePlayerScheme(ctx, mode, cached)
            return
        }

        val appContext = ctx.applicationContext
        paletteJob = viewLifecycleOwner.lifecycleScope.launch(Dispatchers.Default) {
            val palette = extractAndCachePalette(appContext, song)
            if (!isActive) return@launch
            withContext(Dispatchers.Main.immediate) {
                context?.let { activeCtx ->
                    playerViewModel.generatePlayerScheme(activeCtx, colorSchemeModeState, palette)
                }
            }
        }
    }

    private fun prefetchAdjacentPalettes() {
        val ctx = context ?: return
        val usesAlbumArtAppTheme =
            colorSchemeModeState == PlayerColorSchemeMode.AppTheme &&
                Preferences.generalTheme == GeneralTheme.ALBUM_ART
        if (colorSchemeModeState == PlayerColorSchemeMode.AppTheme && !usesAlbumArtAppTheme) {
            prefetchPaletteJob?.cancel()
            prefetchPaletteJob = null
            return
        }
        val queue = playerViewModel.queue
        if (queue.isEmpty()) return
        val currentIndex = playerViewModel.position.current
        if (currentIndex !in queue.indices) return

        val adjacentSongs = buildList {
            val size = queue.size
            if (size > 1) {
                add(queue[(currentIndex + 1) % size])
                add(queue[(currentIndex - 1 + size) % size])
            }
            if (size > 2) {
                add(queue[(currentIndex + 2) % size])
            }
        }.distinctBy { it.id }
            .filter { it != Song.emptySong && it.id > 0L && paletteCache.get(it.id) == null }

        if (adjacentSongs.isEmpty()) return

        val appContext = ctx.applicationContext
        prefetchPaletteJob?.cancel()
        prefetchPaletteJob = viewLifecycleOwner.lifecycleScope.launch(Dispatchers.Default) {
            for (song in adjacentSongs) {
                if (!isActive) return@launch
                if (paletteCache.get(song.id) == null) {
                    extractAndCachePalette(appContext, song)
                }
            }
        }
    }

    private suspend fun extractAndCachePalette(appContext: Context, song: Song): PaletteColor? {
        val request = ImageRequest.Builder(appContext)
            .data(song)
            .size(64)
            .allowHardware(false)
            .build()
        val result = SingletonImageLoader.get(appContext).execute(request)
        if (!kotlinx.coroutines.currentCoroutineContext().isActive) return null
        return if (result is SuccessResult) {
            PaletteProcessor.getPaletteColor(appContext, result.image.toBitmap()).also {
                paletteCache.put(song.id, it)
            }
        } else {
            null
        }
    }

    private fun computeExtraInfoEnabled(): Boolean =
        Preferences.displayExtraInfo && Preferences.nowPlayingExtraInfoList.any { it.isEnabled }

    private fun formatNextSongInfo(nextSong: Song): String {
        if (!isAdded) return ""
        return if (nextSong != Song.emptySong) {
            nextSong.title
        } else {
            getString(R.string.list_end)
        }
    }

    private fun showOverflowMenu() {
        val fragmentActivity = activity ?: return
        val scheme = playerViewModel.colorScheme.takeUnless { it == PlayerColorScheme.Unspecified }
            ?: PlayerColorScheme.themeColorScheme(fragmentActivity)
        MenuBottomSheetDialog.showForHost(
            host = this,
            menuRes = R.menu.menu_now_playing,
            primaryColor = scheme.primaryColor,
            surfaceColor = scheme.surfaceColor,
            onPrepareMenu = { host, menu -> host.preparePlayerMenu(menu) },
            onMenuItemSelected = { host, menuItem -> host.handleMenuItemClick(menuItem) }
        )
    }

    private fun preparePlayerMenu(menu: Menu) {
        when (screenState) {
            NowPlayingScreen.Card -> {
                menu.removeItem(R.id.action_favorite)
            }

            NowPlayingScreen.Classic -> {
                menu.removeItem(R.id.action_favorite)
            }

            NowPlayingScreen.Fade -> {
                menu.removeItem(R.id.action_favorite)
            }

            NowPlayingScreen.Bento -> {
                menu.removeItem(R.id.action_favorite)
            }

            NowPlayingScreen.Dock -> {
                menu.removeItem(R.id.action_favorite)
                menu.removeItem(R.id.action_sound_settings)
            }
        }

        val isCasting =
            playerViewModel.deviceInfoFlow.value.playbackType == DeviceInfo.PLAYBACK_TYPE_REMOTE
        menu.findItem(R.id.media_route_menu_item)?.apply {
            isChecked = isCasting
            setIcon(
                if (isCasting) {
                    androidx.media3.cast.R.drawable.media_route_button_connected
                } else {
                    androidx.media3.cast.R.drawable.media_route_button_disconnected
                }
            )
        }

        val lyricsState = lyricsViewModel.lyricsUiState.value
        val hasSynced =
            lyricsState is LyricsUiState.Synced && lyricsState.id == playerViewModel.currentSong.id
        menu.findItem(R.id.action_skip_to_first_vocal)?.isEnabled =
            hasSynced && !Preferences.alwaysSkipToFirstVocal
        menu.findItem(R.id.action_lyrics_over_album_art)?.isChecked =
            Preferences.lyricsOverAlbumArt
        menu.findItem(R.id.action_show_trivia_button)?.apply {
            isVisible = Preferences.enableSongTrivia
            isChecked = Preferences.showTriviaButton
        }

        val hasSideQueue = (activity as? AbsSlidingMusicPanelActivity)?.hasSideQueuePanel() == true
        menu.findItem(R.id.action_queue_settings)?.apply {
            isVisible = true
        }
        menu.findItem(R.id.action_always_show_queue)?.apply {
            isVisible = hasSideQueue
            isChecked = Preferences.alwaysShowQueueLargeScreen
        }
        menu.findItem(R.id.action_queue_header_at_bottom)?.apply {
            isVisible = true
            isChecked = Preferences.queueHeaderAtBottom
        }
        menu.findItem(R.id.action_play_on_queue_selection)?.apply {
            isVisible = true
            isChecked = Preferences.playOnQueueSelection
        }
        menu.findItem(R.id.action_queue_position)?.apply {
            isVisible = hasSideQueue
            val selectedItemId = when (Preferences.sideQueuePosition) {
                SideQueuePosition.Top -> R.id.action_side_queue_on_top
                SideQueuePosition.Right -> R.id.action_side_queue_on_right
                SideQueuePosition.Bottom -> R.id.action_side_queue_on_bottom
                SideQueuePosition.Left -> R.id.action_side_queue_on_left
            }
            subMenu?.findItem(selectedItemId)?.isChecked = true
        }

        val currentLoop = playerViewModel.abLoop
        val activeSongId = playerViewModel.currentSong.id
        menu.findItem(R.id.action_ab_loop)?.apply {
            val matches = currentLoop.matchesSong(activeSongId)
            isChecked = matches && currentLoop.hasStart
            setTitle(
                when {
                    matches && currentLoop.isActive -> R.string.action_ab_loop_clear
                    matches && currentLoop.hasStart -> R.string.action_ab_loop_set_b
                    else -> R.string.action_ab_loop_set_a
                }
            )
        }

        menu.findItem(R.id.action_use_album_art_colors)?.isEnabled =
            (playerViewModel.miniPlayerPaletteFlow.value ?: Preferences.lastCachedPalette) != null

        if (Preferences.isLimitedExperience) {
            menu.removeItem(R.id.action_dashboard)
            menu.removeItem(R.id.action_style)
            menu.removeItem(R.id.action_use_album_art_colors)
            menu.removeItem(R.id.action_equalizer)
            menu.removeItem(R.id.action_sound_settings)
            menu.removeItem(R.id.action_skip_to_first_vocal)
            menu.removeItem(R.id.action_lyrics_over_album_art)
            menu.removeItem(R.id.action_show_trivia_button)
            menu.removeItem(R.id.action_queue_settings)
            menu.removeItem(R.id.action_queue_position)
            menu.removeItem(R.id.action_ab_loop)
            menu.removeItem(R.id.action_tag_editor)
            menu.removeItem(R.id.action_web_search)
        }
    }

    private fun handleMenuItemClick(menuItem: MenuItem): Boolean {
        val currentSong = playerViewModel.currentSong
        return when (menuItem.itemId) {
            R.id.media_route_menu_item -> {
                view?.performHapticFeedback()
                val ctx = requireContext()
                val isCasting =
                    playerViewModel.deviceInfoFlow.value.playbackType == DeviceInfo.PLAYBACK_TYPE_REMOTE
                if (!SystemMediaControlResolver.openMediaOutputSwitcher(ctx)) {
                    if (isCasting) {
                        MediaRouteControllerDialog(ctx).show()
                    } else {
                        val selector = runCatching {
                            CastContext.getSharedInstance()?.mergedSelector
                        }.getOrNull() ?: MediaRouteSelector.Builder()
                            .addControlCategory(MediaControlIntent.CATEGORY_REMOTE_PLAYBACK)
                            .build()
                        MediaRouteChooserDialog(ctx).apply {
                            routeSelector = selector
                        }.show()
                    }
                }
                true
            }

            R.id.action_favorite -> {
                onQuickActionEvent(NowPlayingAction.ToggleFavoriteState)
                true
            }

            R.id.action_dashboard -> {
                onQuickActionEvent(NowPlayingAction.Dashboard)
                true
            }

            R.id.action_sleep_timer -> {
                onQuickActionEvent(NowPlayingAction.SleepTimer)
                true
            }

            R.id.action_tag_editor -> {
                onQuickActionEvent(NowPlayingAction.TagEditor)
                true
            }

            R.id.action_web_search -> {
                onQuickActionEvent(NowPlayingAction.WebSearch)
                true
            }

            R.id.action_go_to_album -> {
                onQuickActionEvent(NowPlayingAction.OpenAlbum)
                true
            }

            R.id.action_go_to_artist -> {
                onQuickActionEvent(NowPlayingAction.OpenArtist)
                true
            }

            R.id.action_go_to_genre -> {
                libraryViewModel.genresBySong(currentSong).observe(viewLifecycleOwner) { genres ->
                    goToGenres(requireActivity(), genres)
                }
                true
            }

            R.id.action_style -> {
                onQuickActionEvent(NowPlayingAction.StyleSettings)
                true
            }

            R.id.action_use_album_art_colors -> {
                applyActiveAlbumArtColorsToCustomTheme()
                true
            }

            R.id.action_equalizer -> {
                openEqualizer()
                true
            }

            R.id.action_sound_settings -> {
                onQuickActionEvent(NowPlayingAction.SoundSettings)
                true
            }

            R.id.action_skip_to_first_vocal -> {
                skipToFirstVocal()
                true
            }

            R.id.action_ab_loop -> {
                view?.performHapticFeedback()
                val updatedLoop = playerViewModel.toggleAbLoopPoint()
                when {
                    updatedLoop.isActive -> {
                        showToast(
                            getString(
                                R.string.ab_loop_active,
                                updatedLoop.startMs!!.durationStr(),
                                updatedLoop.endMs!!.durationStr()
                            )
                        )
                    }

                    updatedLoop.hasStart -> {
                        showToast(
                            getString(
                                R.string.ab_loop_point_a_set,
                                updatedLoop.startMs!!.durationStr()
                            )
                        )
                    }

                    else -> {
                        showToast(R.string.ab_loop_cleared)
                    }
                }
                true
            }

            R.id.action_lyrics_over_album_art -> {
                view?.performHapticFeedback()
                val newValue = !Preferences.lyricsOverAlbumArt
                Preferences.lyricsOverAlbumArt = newValue
                menuItem.isChecked = newValue
                true
            }

            R.id.action_show_trivia_button -> {
                view?.performHapticFeedback()
                val newValue = !Preferences.showTriviaButton
                Preferences.showTriviaButton = newValue
                menuItem.isChecked = newValue
                true
            }

            R.id.action_always_show_queue -> {
                view?.performHapticFeedback()
                val newValue = !Preferences.alwaysShowQueueLargeScreen
                Preferences.alwaysShowQueueLargeScreen = newValue
                menuItem.isChecked = newValue
                (activity as? AbsSlidingMusicPanelActivity)?.updateSideQueueVisibility(playerViewModel.queue.isNotEmpty())
                true
            }

            R.id.action_queue_header_at_bottom -> {
                view?.performHapticFeedback()
                val newValue = !Preferences.queueHeaderAtBottom
                Preferences.queueHeaderAtBottom = newValue
                menuItem.isChecked = newValue
                true
            }

            R.id.action_play_on_queue_selection -> {
                view?.performHapticFeedback()
                val newValue = !Preferences.playOnQueueSelection
                Preferences.playOnQueueSelection = newValue
                menuItem.isChecked = newValue
                true
            }

            R.id.action_side_queue_on_top -> {
                Preferences.sideQueuePosition = SideQueuePosition.Top
                menuItem.isChecked = true
                true
            }

            R.id.action_side_queue_on_right -> {
                Preferences.sideQueuePosition = SideQueuePosition.Right
                menuItem.isChecked = true
                true
            }

            R.id.action_side_queue_on_bottom -> {
                Preferences.sideQueuePosition = SideQueuePosition.Bottom
                menuItem.isChecked = true
                true
            }

            R.id.action_side_queue_on_left -> {
                Preferences.sideQueuePosition = SideQueuePosition.Left
                menuItem.isChecked = true
                true
            }

            else -> currentSong.onSongMenu(this, menuItem, true)
        }
    }

    private fun applyActiveAlbumArtColorsToCustomTheme() {
        val activePalette = playerViewModel.miniPlayerPaletteFlow.value ?: Preferences.lastCachedPalette
        if (activePalette == null) {
            showToast(R.string.use_album_art_colors_unavailable_summary)
            return
        }
        val colors = CustomThemeColorOverlay.resolveAlbumArtThemeColors(activePalette)
        val applyChange = {
            Preferences.customColorSurface = colors.surfaceColor
            Preferences.customColorPrimary = colors.primaryColor
            Preferences.customColorHighlight = colors.highlightColor
            Preferences.generalTheme = GeneralTheme.CUSTOM
            if (AppCompatDelegate.getDefaultNightMode() != AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
            }
        }
        context?.applicationContext?.showToast(R.string.album_art_colors_applied_to_custom_theme)
        val themeActivity = activity as? AbsThemeActivity
        if (themeActivity != null) {
            themeActivity.recreateWithFade(applyChange)
        } else {
            applyChange()
            activity?.recreate()
        }
    }

    private fun openEqualizer() {
        if (Preferences.isLimitedExperience) return
        if (currentFragment(R.id.fragment_container) is EqualizerFragment) {
            (activity as? MainActivity)?.collapsePanel()
        } else {
            goToDestination(
                activity = requireActivity(),
                destinationId = R.id.nav_equalizer,
                args = EqualizerFragmentArgs.Builder()
                    .setFromPlayer(true)
                    .build()
                    .toBundle()
            )
        }
    }

    private fun openLyricsEditor() {
        if (Preferences.isLimitedExperience) return
        goToDestination(
            activity = requireActivity(),
            destinationId = R.id.nav_lyrics_editor,
            args = LyricsEditorFragmentArgs.Builder(playerViewModel.currentSong)
                .build()
                .toBundle()
        )
    }

    private fun openExtraInfoDialog() {
        if (Preferences.isLimitedExperience) return
        NowPlayingExtraInfoPreferenceDialog()
            .show(requireActivity().supportFragmentManager, "NowPlayingExtraInfoDialog")
    }

    private fun skipToFirstVocal() {
        if (Preferences.isLimitedExperience) return
        lifecycleScope.launch(Dispatchers.IO) {
            val song = playerViewModel.currentSong
            if (song == Song.emptySong) return@launch

            val rawLyrics = lyricsRepository.fileLyrics(song)
                ?: lyricsRepository.embeddedLyrics(song)
                ?: lyricsRepository.storedLyrics(song, true)

            if (rawLyrics != null) {
                when (val parsed = lyricsRepository.parseRawLyrics(song, rawLyrics)) {
                    is ParsedLyrics.Synced -> {
                        val firstLineStart = parsed.lyrics.lines.firstOrNull { !it.isEmpty }?.start
                            ?: parsed.lyrics.lines.firstOrNull()?.start
                        if (firstLineStart != null) {
                            val targetPos = (firstLineStart - parsed.lyrics.offset).coerceAtLeast(0L)
                            withContext(Dispatchers.Main) {
                                playerViewModel.seekTo(targetPos)
                                showToast(R.string.skipped_to_first_vocal)
                            }
                        }
                    }

                    else -> {}
                }
            }
        }
    }

    private fun onQuickActionEvent(action: NowPlayingAction) {
        val currentSong = playerViewModel.currentSong
        when (action) {
            NowPlayingAction.OpenAlbum -> {
                goToAlbum(requireActivity(), currentSong)
            }

            NowPlayingAction.OpenArtist -> {
                goToArtist(requireActivity(), currentSong)
            }

            NowPlayingAction.OpenPlayQueue -> {
                view?.performHapticFeedback()
                val panelActivity = activity as? AbsSlidingMusicPanelActivity
                if (panelActivity?.hasSideQueuePanel() == true) {
                    panelActivity.toggleSideQueuePanel()
                } else {
                    goToDestination(
                        activity = requireActivity(),
                        destinationId = R.id.nav_queue,
                        args = QueueFragmentArgs.Builder()
                            .setFromPlayer(true)
                            .build()
                            .toBundle(),
                        hidePlayer = false
                    )
                }
            }

            NowPlayingAction.TogglePlayState -> {
                playerViewModel.togglePlayPause()
            }

            NowPlayingAction.WebSearch -> {
                if (Preferences.isLimitedExperience) return
                findActivityNavController(R.id.fragment_container)
                    .navigate(R.id.nav_web_search, songDetailArgs(currentSong))
            }

            NowPlayingAction.Lyrics -> {
                toggleCoverLyrics()
            }

            NowPlayingAction.ToggleFavoriteState -> {
                playerViewModel.toggleFavorite()
            }

            NowPlayingAction.TagEditor -> {
                if (Preferences.isLimitedExperience) return
                val tagEditorIntent = Intent(requireContext(), SongTagEditorActivity::class.java)
                tagEditorIntent.putExtra(AbsTagEditorActivity.EXTRA_TARGET, EditTarget.song(currentSong))
                startActivity(tagEditorIntent)
            }

            NowPlayingAction.SleepTimer -> {
                findActivityNavController(R.id.fragment_container)
                    .navigate(R.id.nav_sleep_timer)
            }

            NowPlayingAction.SoundSettings -> {
                if (Preferences.isLimitedExperience) return
                findActivityNavController(R.id.fragment_container)
                    .navigate(R.id.nav_sound_settings)
            }

            NowPlayingAction.SeekBackward -> {
                playerViewModel.seekBack()
            }

            NowPlayingAction.SeekForward -> {
                playerViewModel.seekForward()
            }

            NowPlayingAction.StyleSettings -> {
                if (Preferences.isLimitedExperience) return
                NowPlayingScreenPreferenceDialog()
                    .show(requireActivity().supportFragmentManager, "NowPlayingScreenDialog")
            }

            NowPlayingAction.Dashboard -> {
                if (Preferences.isLimitedExperience) return
                view?.performHapticFeedback()
                startActivity(Intent(requireContext(), DashboardActivity::class.java))
            }

            NowPlayingAction.MusicVideo -> {
                if (Preferences.isLimitedExperience) return
                setMusicVideoVisible(!Preferences.showMusicVideo)
            }
        }
    }

    private fun setMusicVideoVisible(show: Boolean, fromUser: Boolean = true) {
        if (show && !Preferences.enableMusicVideo) return
        if (show && Preferences.localMusicVideosOnly && !currentSongHasLocalVideo) return
        if (show == showMusicVideoState) return
        if (fromUser) {
            view?.performHapticFeedback()
        }

        val isVideoPlaying = MusicVideoPlaybackBridge.isPlaying
        val isAudioPlaying = playerViewModel.isPlaying

        Preferences.showMusicVideo = show
        showMusicVideoState = show

        if (show) {
            val shouldPlay = isAudioPlaying || isVideoPlaying || autoPlayMusicVideoState
            autoPlayMusicVideoState = shouldPlay
            if (isLyricsVisibleState) {
                Preferences.showLyricsOnCover = false
                isLyricsVisibleState = false
            }
            val song = playerViewModel.currentSong
            if (song != Song.emptySong) {
                val mvState = musicVideoViewModel.uiState.value
                val video = mvState.selectedVideo.takeIf { mvState.songId == song.id }
                MusicVideoPlaybackBridge.updatePlayback(
                    isActive = true,
                    isPlaying = shouldPlay,
                    isBuffering = shouldPlay,
                    title = video?.title?.ifBlank { song.title } ?: song.title,
                    artist = video?.channelTitle?.ifBlank { song.displayArtistName() }
                        ?: song.displayArtistName(),
                    videoId = video?.videoId.orEmpty()
                )
            }
        } else {
            autoPlayMusicVideoState = isVideoPlaying
            MusicVideoPlaybackBridge.updatePlayback(
                isActive = false,
                isPlaying = isVideoPlaying,
                isBuffering = false
            )
            if (isVideoPlaying && !isAudioPlaying) {
                playerViewModel.play()
            } else if (fromUser && !isVideoPlaying && isAudioPlaying) {
                playerViewModel.pause()
            }
            isLyricsVisibleState = isPanelExpandedState && shouldShowLyrics()
        }
        updateKeepScreenOn()
    }

    companion object {
        private const val STATE_SHOW_MUSIC_VIDEO = "state_show_music_video"
        private const val STATE_AUTO_PLAY_MUSIC_VIDEO = "state_auto_play_music_video"
        private const val STATE_SHOW_TRIVIA_SHEET = "state_show_trivia_sheet"
    }
}
