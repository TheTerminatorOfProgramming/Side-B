package com.ttop.audiodeck.playback

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.service.quicksettings.TileService
import android.util.Log
import android.view.KeyEvent
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.content.getSystemService
import androidx.core.os.postDelayed
import androidx.media3.cast.CastPlayer
import androidx.media3.cast.RemoteCastPlayer
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.DeviceInfo
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.Tracks
import androidx.media3.common.TrackSelectionParameters.AudioOffloadPreferences
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ShuffleOrder.UnshuffledShuffleOrder
import androidx.media3.session.CacheBitmapLoader
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSession.MediaItemsWithStartPosition
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.ttop.audiodeck.R
import com.ttop.audiodeck.coil.CoilBitmapLoader
import com.ttop.audiodeck.core.appwidgets.WidgetData
import com.ttop.audiodeck.core.appwidgets.WidgetDataSource
import com.ttop.audiodeck.core.appwidgets.WidgetPresenter
import com.ttop.audiodeck.core.appwidgets.state.PlaybackState
import com.ttop.audiodeck.core.audio.AudioOutputObserver
import com.ttop.audiodeck.core.model.audiodevice.AudioDevice
import com.ttop.audiodeck.core.model.equalizer.VolumeState
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.core.model.queue.QueuePosition
import com.ttop.audiodeck.data.local.library.CustomLibraryScanner
import com.ttop.audiodeck.data.local.ReplayGainTagExtractor
import com.ttop.audiodeck.data.repository.Repository
import com.ttop.audiodeck.data.repository.LyricsRepository
import com.ttop.audiodeck.data.repository.findFirstSyncedLyrics
import com.ttop.audiodeck.data.model.QueueSong
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.model.network.NetworkFeature
import com.ttop.audiodeck.data.model.network.ScrobblingService
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.playback.cast.LocalCastMediaItemConverter
import com.ttop.audiodeck.playback.cast.LocalCastMediaServer
import com.ttop.audiodeck.playback.equalizer.EqualizerManager
import com.ttop.audiodeck.playback.extractor.SideBExtractorsFactory
import com.ttop.audiodeck.playback.library.LibraryProvider
import com.ttop.audiodeck.playback.library.MediaIDs
import com.ttop.audiodeck.playback.processor.BalanceAudioProcessor
import com.ttop.audiodeck.playback.processor.ReplayGainAudioProcessor
import com.ttop.audiodeck.playback.renderer.AlacWorkaroundCodecSelector
import com.ttop.audiodeck.playback.renderer.SideBRenderersFactory
import com.ttop.audiodeck.service.PlaybackQuickSettingsTileService
import com.ttop.audiodeck.ui.screen.MainActivity
import com.ttop.audiodeck.ui.screen.dashboard.DashboardMode
import com.ttop.audiodeck.util.CLEAR_QUEUE_ON_COMPLETION
import com.ttop.audiodeck.util.MP3_INDEX_SEEKING
import com.ttop.audiodeck.util.QUEUE_NEXT_MODE
import com.ttop.audiodeck.util.SongPlayCountHelper
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.Dispatchers.Main
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.guava.future
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.coroutines.resume
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalAtomicApi::class)
class PlaybackService :
    MediaLibraryService(),
    MediaLibrarySession.Callback,
    Player.Listener,
    SharedPreferences.OnSharedPreferenceChangeListener {

    private val serviceScope = CoroutineScope(
        SupervisorJob() + Main + CoroutineExceptionHandler { _, throwable ->
            Log.e("PlaybackService", "Uncaught exception in PlaybackService coroutine", throwable)
        }
    )
    private val uiHandler = Handler(Looper.getMainLooper())

    private val preferences: SharedPreferences by inject()
    private val sleepTimer: SleepTimer by inject()
    private val equalizerManager: EqualizerManager by inject()
    private val audioOutputObserver: AudioOutputObserver by inject()
    private val repository: Repository by inject()
    private val lyricsRepository: LyricsRepository by inject()
    private val customLibraryScanner: CustomLibraryScanner by inject()

    private val queueStateHolder: QueueStateHolder by inject()
    private val isInTimelineUpdate = AtomicBoolean(false)
    private var generateQueueJob: Job? = null

    private val libraryProvider = LibraryProvider(repository)
    private val songPlayCountHelper = SongPlayCountHelper()
    private val playCountDispatcher = IO.limitedParallelism(1)

    /** Ignore the transient unset duration a resumed player reports. */
    private val activePlayer: Player
        get() = when {
            ::sessionPlayer.isInitialized -> sessionPlayer
            ::castPlayer.isInitialized -> castPlayer
            else -> player
        }
    private val isCasting: Boolean
        get() = ::castPlayer.isInitialized && castPlayer.deviceInfo.playbackType == DeviceInfo.PLAYBACK_TYPE_REMOTE

    private val currentDurationMs get() = activePlayer.duration.let { if (it == C.TIME_UNSET) 0L else it }
    private val currentPositionMs get() = activePlayer.currentPosition.coerceAtLeast(0L)

    private val widgets = WidgetPresenter(this, serviceScope, object : WidgetPresenter.Playback {
        override val isPlaying get() = activePlayer.isPlaying
        override val positionMs get() = currentPositionMs
        override val durationMs get() = currentDurationMs
        override suspend fun snapshot(needs: Set<WidgetData>) = buildPlaybackState(needs)
    })

    private val playerThread = HandlerThread("Side-B-ExoPlayer", Process.THREAD_PRIORITY_AUDIO)
    private val balanceProcessor: BalanceAudioProcessor by inject()
    private val replayGainProcessor: ReplayGainAudioProcessor by inject()

    private lateinit var nm: NotificationManager
    private lateinit var persistentStorage: PersistentStorage
    private lateinit var customCommands: List<CommandButton>
    private lateinit var player: AdvancedForwardingPlayer
    private lateinit var localCastMediaServer: LocalCastMediaServer
    private lateinit var castMediaItemConverter: LocalCastMediaItemConverter
    private lateinit var castPlayer: CastPlayer
    private lateinit var sessionPlayer: MusicVideoSessionPlayer
    private var sleepTimerShakeDetector: SleepTimerShakeDetector? = null
    private var mediaSession: MediaLibrarySession? = null

    private var eqStateHandler: Handler = Handler(Looper.getMainLooper())

    private var errorRecoveryRetryCount = 0
    private val zeroVolumePauseController = ZeroVolumePauseController()
    private var hasSetUnshuffledOrder = false
    private var stopIndex = -1
    private var stopMediaId: String? = null
    private var sleepTimerFadeStartedInTransition = false
    private var prefetchGainJob: Job? = null
    private var skipToFirstVocalJob: Job? = null
    private var crossfadeManager: CrossfadeManager? = null
    private var fadeManager: FadeManager? = null
    private var musicVideoWakeLock: PowerManager.WakeLock? = null
    private var lastMusicVideoState: MusicVideoPlaybackState = MusicVideoPlaybackState()

    private var headsetClickCount = 0
    private val headsetClickRunnable = Runnable {
        if (!::player.isInitialized) return@Runnable
        val count = headsetClickCount
        headsetClickCount = 0
        if (MusicVideoPlaybackBridge.isActive) {
            when (count) {
                1 -> MusicVideoPlaybackBridge.dispatchCommand(MusicVideoPlaybackBridge.Command.TogglePlayPause)
                2 -> activePlayer.seekToNext()
                3 -> activePlayer.seekToPrevious()
            }
            return@Runnable
        }
        when (count) {
            1 -> if (activePlayer.isPlaying) activePlayer.pause() else resumePlayback()
            2 -> activePlayer.seekToNext()
            3 -> activePlayer.seekToPrevious()
        }
    }

    // ---- Playback ownership arbitration (Bluetooth vs Android Auto) -------------------------------
    private val sourceArbiter = PlaybackSourceArbiter(Process.myUid())
    private val dashboardAutoLauncher by lazy { DashboardAutoLauncher(this) }

    private fun sourceOf(controller: MediaSession.ControllerInfo): PlaybackSourceArbiter.PlaybackSource =
        sourceArbiter.sourceOf(controller.uid, controller.packageName)

    private fun notifyRejected(controller: MediaSession.ControllerInfo) {
        runCatching {
            mediaSession?.sendError(
                controller,
                SessionError(SessionError.ERROR_INVALID_STATE, getString(R.string.playback_owned_by_other))
            )
        }
    }

    override fun onPlayerCommandRequest(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        playerCommand: Int
    ): Int {
        val src = sourceOf(controller)
        val isPlaybackCommand = playerCommand == Player.COMMAND_PLAY_PAUSE ||
            playerCommand == Player.COMMAND_SET_MEDIA_ITEM ||
            playerCommand == Player.COMMAND_PREPARE
        val isStartCommand = playerCommand == Player.COMMAND_SET_MEDIA_ITEM ||
            (playerCommand == Player.COMMAND_PLAY_PAUSE && !player.isPlaying)

        if (!Preferences.showMusicVideo && MusicVideoPlaybackBridge.isActive && isStartCommand) {
            MusicVideoPlaybackBridge.updatePlayback(isActive = false, isPlaying = false)
        }

        if (!sourceArbiter.handleCommand(src, isPlaybackCommand, isStartCommand)) {
            notifyRejected(controller)
            return SessionResult.RESULT_ERROR_PERMISSION_DENIED
        }
        return super.onPlayerCommandRequest(session, controller, playerCommand)
    }

    override fun onPostConnect(session: MediaSession, controller: MediaSession.ControllerInfo) {
        super.onPostConnect(session, controller)
        if (!activePlayer.currentTimeline.isEmpty &&
            sourceArbiter.onControllerConnected(
                source = sourceOf(controller),
                isPlaying = activePlayer.isPlaying,
                autoPlayEnabled = Preferences.playOnBluetoothConnect
            )
        ) {
            resumePlayback()
        }
    }

    override fun onDisconnected(session: MediaSession, controller: MediaSession.ControllerInfo) {
        if (sourceOf(controller) == PlaybackSourceArbiter.PlaybackSource.ANDROID_AUTO) {
            val aaStillConnected = mediaSession?.connectedControllers.orEmpty()
                .any { it != controller && sourceOf(it) == PlaybackSourceArbiter.PlaybackSource.ANDROID_AUTO }
            if (sourceArbiter.onAndroidAutoDisconnected(
                    otherAndroidAutoStillConnected = aaStillConnected,
                    autoPlayEnabled = Preferences.playOnBluetoothConnect
                )
            ) {
                activePlayer.pause()
            }
        }
        super.onDisconnected(session, controller)
    }

    private fun onBluetoothConnected() {
        if (activePlayer.isPlaying || activePlayer.currentTimeline.isEmpty) return
        if (sourceArbiter.onBluetoothConnected(Preferences.playOnBluetoothConnect)) {
            resumePlayback()
        }
    }

    private fun onBluetoothDisconnected() {
        if (sourceArbiter.onBluetoothDisconnected(Preferences.playOnBluetoothConnect)) {
            activePlayer.pause()
        }
    }

    private val bluetoothResumeRunnable = Runnable {
        onBluetoothConnected()
    }

    private fun resumePlayback() {
        val target = activePlayer
        when (target.playbackState) {
            Player.STATE_IDLE -> target.prepare()
            Player.STATE_ENDED -> target.seekTo(target.currentMediaItemIndex, C.TIME_UNSET)
        }
        target.play()
    }

    private var fadeOutAnimator: ValueAnimator? = null

    val isPlaying: Boolean
        get() = player.isPlaying

    private val shuffleCommand: CommandButton
        get() = if (activePlayer.shuffleModeEnabled) {
            customCommands[1]
        } else {
            customCommands[0]
        }

    private val repeatCommand: CommandButton
        get() = when (activePlayer.repeatMode) {
            Player.REPEAT_MODE_ALL -> customCommands[3]
            Player.REPEAT_MODE_ONE -> customCommands[4]
            else -> customCommands[2]
        }


    private val sequentialTimeline: Boolean
        get() = preferences.getString(QUEUE_NEXT_MODE, "1") == "1"
    private val maxSeekToPreviousMs: Long = REWIND_INSTEAD_PREVIOUS_MILLIS
    private val seekInterval = 10 * 1000L

    override fun onCreate() {
        super.onCreate()
        nm = requireNotNull(getSystemService<NotificationManager>())
        createNotificationChannel()

        customCommands = listOf(
            CommandButton.Builder(CommandButton.ICON_SHUFFLE_OFF)
                .setDisplayName(getString(R.string.shuffle_mode))
                .setPlayerCommand(Player.COMMAND_SET_SHUFFLE_MODE, true)
                .build(),
            CommandButton.Builder(CommandButton.ICON_SHUFFLE_ON)
                .setDisplayName(getString(R.string.shuffle_mode))
                .setPlayerCommand(Player.COMMAND_SET_SHUFFLE_MODE, false)
                .build(),
            CommandButton.Builder(CommandButton.ICON_REPEAT_OFF)
                .setDisplayName(getString(R.string.repeat_mode))
                .setPlayerCommand(Player.COMMAND_SET_REPEAT_MODE, Player.REPEAT_MODE_ALL)
                .build(),
            CommandButton.Builder(CommandButton.ICON_REPEAT_ALL)
                .setDisplayName(getString(R.string.repeat_mode))
                .setPlayerCommand(Player.COMMAND_SET_REPEAT_MODE, Player.REPEAT_MODE_ONE)
                .build(),
            CommandButton.Builder(CommandButton.ICON_REPEAT_ONE)
                .setDisplayName(getString(R.string.repeat_mode))
                .setPlayerCommand(Player.COMMAND_SET_REPEAT_MODE, Player.REPEAT_MODE_OFF)
                .build()
        )

        playerThread.start()
        player = AdvancedForwardingPlayer(
            ExoPlayer.Builder(this)
                .setWakeMode(C.WAKE_MODE_LOCAL)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .setUsage(C.USAGE_MEDIA)
                        .build(), true
                )
                .setRenderersFactory(
                    SideBRenderersFactory(this, balanceProcessor, replayGainProcessor)
                        .setEnableAudioFloatOutput(equalizerManager.soundSettings.value.audioFloatOutput)
                        .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
                        .setMediaCodecSelector(AlacWorkaroundCodecSelector())
                        .setEnableDecoderFallback(true)
                )
                .setMediaSourceFactory(
                    DefaultMediaSourceFactory(
                        this,
                        SideBExtractorsFactory(
                            enableMp3IndexSeeking = preferences.getBoolean(MP3_INDEX_SEEKING, false)
                        )
                    )
                )
                .setSkipSilenceEnabled(equalizerManager.soundSettings.value.skipSilence)
                .setHandleAudioBecomingNoisy(true)
                .setMaxSeekToPreviousPositionMs(maxSeekToPreviousMs)
                .setSeekBackIncrementMs(seekInterval)
                .setSeekForwardIncrementMs(seekInterval)
                .setPlaybackLooper(playerThread.looper)
                .build()
        )

        player.exoPlayer.applyShuffleOrder(ImprovedShuffleOrder(0, 0, Random.nextLong()))
        player.setSequentialTimelineEnabled(sequentialTimeline)
        crossfadeManager = CrossfadeManager(this, player, equalizerManager, serviceScope)
        fadeManager = FadeManager(player, equalizerManager, serviceScope)
        player.fadeManager = fadeManager

        localCastMediaServer = LocalCastMediaServer(this)
        castMediaItemConverter = LocalCastMediaItemConverter(this, localCastMediaServer)
        val remoteCastPlayer = RemoteCastPlayer.Builder(this)
            .setMediaItemConverter(castMediaItemConverter)
            .setSeekBackIncrementMs(seekInterval)
            .setSeekForwardIncrementMs(seekInterval)
            .setMaxSeekToPreviousPositionMs(maxSeekToPreviousMs)
            .build()
        castPlayer = CastPlayer.Builder(this)
            .setLocalPlayer(player)
            .setRemotePlayer(remoteCastPlayer)
            .build()
        castPlayer.addListener(this)
        sessionPlayer = MusicVideoSessionPlayer(castPlayer)

        mediaSession = MediaLibrarySession.Builder(this, sessionPlayer, this)
            .setId(packageName)
            .setSessionActivity(createSessionActivityIntent())
            .setBitmapLoader(CacheBitmapLoader(CoilBitmapLoader(this@PlaybackService)))
            // When the user opens the play queue in Android Auto, the scroll
            // position might be lost because the queue is constantly being
            // rebuilt. Disabling this seems to fix the issue without causing
            // any other apparent unexpected behavior (androidx/media#2192)
            .setPeriodicPositionUpdateEnabled(false)
            .build()

        setForegroundServiceTimeoutMs(FOREGROUND_SERVICE_TIMEOUT)
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider(
                this,
                { _ -> NOTIFICATION_ID },
                CHANNEL_ID,
                R.string.playing_notification_description
            ).apply {
                setSmallIcon(R.drawable.icon_web)
            }
        )

        serviceScope.launch {
            customLibraryScanner.libraryChanges.collect {
                uiHandler.post {
                    WidgetDataSource.invalidate()
                    dispatchPlayQueue(player)
                    mediaSession?.broadcastCustomCommand(
                        SessionCommand(Playback.EVENT_MEDIA_CONTENT_CHANGED, Bundle.EMPTY),
                        Bundle.EMPTY
                    )
                }
            }
        }

        persistentStorage = PersistentStorage(this, serviceScope, player)
        persistentStorage.restoreState { items, shuffleOrder ->
            queueStateHolder.submitRepeatMode(player.repeatMode)
            queueStateHolder.submitShuffleMode(player.shuffleModeEnabled)
            player.setMediaItems(items.mediaItems, items.startIndex, items.startPositionMs)
            player.prepare()
            if (player.shuffleModeEnabled && shuffleOrder != null) {
                player.exoPlayer.applyShuffleOrder(shuffleOrder)
            }
        }

        sleepTimer.addFinishListener { sleepParams ->
            if (activePlayer.playWhenReady && activePlayer.isPlaying) {
                if (sleepParams.pendingQuit && !isCasting) {
                    player.exoPlayer.pauseAtEndOfMediaItems = true
                    crossfadeManager?.cancelActiveCrossfade()
                } else {
                    if (sleepParams.fadeOut && !isCasting) {
                        launchMusicFadeOut(sleepParams.fadeDuration)
                    } else {
                        activePlayer.pause()
                    }
                }
            }
        }

        sleepTimerShakeDetector = SleepTimerShakeDetector(this) {
            if (sleepTimer.extend()) {
                player.exoPlayer.pauseAtEndOfMediaItems = false
                showToast(R.string.sleep_timer_extended)
            }
        }
        serviceScope.launch {
            sleepTimer.waitingFor.collect { waiting ->
                if (waiting !is com.ttop.audiodeck.ui.dialogs.compose.sleeptimer.SleepTimerWaitingFor.PendingQuit &&
                    stopIndex != player.currentMediaItemIndex
                ) {
                    player.exoPlayer.pauseAtEndOfMediaItems = false
                }
            }
        }
        serviceScope.launch {
            sleepTimer.shakeToExtendActive.collect { active ->
                if (active) {
                    sleepTimerShakeDetector?.start()
                } else {
                    sleepTimerShakeDetector?.stop()
                }
            }
        }

        preferences.registerOnSharedPreferenceChangeListener(this)
        audioOutputObserver.startObserver()
        audioOutputObserver.onBluetoothA2dpConnected = { device ->
            zeroVolumePauseController.onAudioRouteChanged()
            val preferredDevice = Preferences.preferredBluetoothDevice
            val matches = preferredDevice.isBlank() || try {
                (device?.name?.contains(preferredDevice, ignoreCase = true) == true) ||
                    (device?.address.equals(preferredDevice, ignoreCase = true))
            } catch (_: SecurityException) {
                device?.address.equals(preferredDevice, ignoreCase = true)
            }

            if (Preferences.playOnBluetoothConnect && matches && !player.isPlaying && !player.currentTimeline.isEmpty) {
                uiHandler.removeCallbacks(bluetoothResumeRunnable)
                uiHandler.postDelayed(bluetoothResumeRunnable, 3000)
            }

            if (Preferences.autoLaunchCarMode) {
                val carDevice = Preferences.autoLaunchCarBtDevice
                val matchesCar = carDevice.isBlank() || try {
                    (device?.name?.contains(carDevice, ignoreCase = true) == true) ||
                        (device?.address.equals(carDevice, ignoreCase = true))
                } catch (_: SecurityException) {
                    device?.address.equals(carDevice, ignoreCase = true)
                }
                if (matchesCar) {
                    dashboardAutoLauncher.triggerLaunch(DashboardMode.Car)
                }
            }
        }
        audioOutputObserver.onBluetoothA2dpDisconnected = {
            zeroVolumePauseController.onAudioRouteChanged()
            uiHandler.removeCallbacks(bluetoothResumeRunnable)
            onBluetoothDisconnected()
        }
        audioOutputObserver.onHeadsetPlugged = {
            zeroVolumePauseController.onAudioRouteChanged()
            if (Preferences.playOnHeadsetPlug && !player.isPlaying && !player.currentTimeline.isEmpty) {
                resumePlayback()
            }
        }

        dashboardAutoLauncher.register()
        prepareEqualizerAndSoundSettings()
        widgets.start()

        if (!Preferences.showMusicVideo && MusicVideoPlaybackBridge.isActive) {
            MusicVideoPlaybackBridge.updatePlayback(isActive = false, isPlaying = false)
        }

        serviceScope.launch {
            MusicVideoPlaybackBridge.state.collect { videoState ->
                onMusicVideoStateChanged(videoState)
            }
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (MusicVideoPlaybackBridge.isActive) {
            MusicVideoPlaybackBridge.updatePlayback(isActive = false, isPlaying = false)
            releaseMusicVideoWakeLock()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        updateStopTarget(-1, null)
        if (MusicVideoPlaybackBridge.isActive) {
            MusicVideoPlaybackBridge.updatePlayback(isActive = false, isPlaying = false)
        }
        releaseMusicVideoWakeLock()
        super.onDestroy()
        persistentStorage.saveState(savePlaylist = true, immediate = true)
        widgets.stop()

        dashboardAutoLauncher.unregister()
        cancelSleepTimerFadeOut()
        eqStateHandler.removeCallbacksAndMessages(null)
        uiHandler.removeCallbacks(headsetClickRunnable)
        uiHandler.removeCallbacks(bluetoothResumeRunnable)
        serviceScope.cancel()
        preferences.unregisterOnSharedPreferenceChangeListener(this)
        audioOutputObserver.onBluetoothA2dpConnected = null
        audioOutputObserver.onBluetoothA2dpDisconnected = null
        audioOutputObserver.onHeadsetPlugged = null
        audioOutputObserver.stopObserver()
        sleepTimerShakeDetector?.stop()
        sleepTimerShakeDetector = null
        crossfadeManager?.release()
        fadeManager?.release()
        mediaSession?.release()
        if (::castPlayer.isInitialized) {
            castPlayer.removeListener(this)
        }
        if (::sessionPlayer.isInitialized) {
            sessionPlayer.release()
        } else if (::castPlayer.isInitialized) {
            castPlayer.release()
        } else {
            player.release()
        }
        if (::localCastMediaServer.isInitialized) {
            localCastMediaServer.stop()
        }
        if (::castMediaItemConverter.isInitialized) {
            castMediaItemConverter.clearCache()
        }
        playerThread.quitSafely()
        equalizerManager.release()
        sleepTimer.release()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaSession
    }

    override fun onConnectAsync(
        session: MediaSession,
        controller: MediaSession.ControllerInfo
    ): ListenableFuture<MediaSession.ConnectionResult> {
        val availableSessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS
            .buildUpon()
        if (controller.uid == Process.myUid()) {
            availableSessionCommands.add(SessionCommand(Playback.CYCLE_REPEAT, Bundle.EMPTY))
            availableSessionCommands.add(SessionCommand(Playback.TOGGLE_SHUFFLE, Bundle.EMPTY))
            availableSessionCommands.add(SessionCommand(Playback.TOGGLE_FAVORITE, Bundle.EMPTY))
            availableSessionCommands.add(SessionCommand(Playback.RESTORE_PLAYBACK, Bundle.EMPTY))
            availableSessionCommands.add(SessionCommand(Playback.SET_UNSHUFFLED_ORDER, Bundle.EMPTY))
            availableSessionCommands.add(SessionCommand(Playback.SET_STOP_POSITION, Bundle.EMPTY))
        }
        return Futures.immediateFuture(
            MediaSession.ConnectionResult.accept(
                availableSessionCommands.build(),
                MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS
            )
        )
    }

    override fun onMediaButtonEvent(
        session: MediaSession,
        controllerInfo: MediaSession.ControllerInfo,
        intent: Intent
    ): Boolean {
        val ke = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
        if (ke != null && (ke.keyCode == KeyEvent.KEYCODE_HEADSETHOOK || ke.keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)) {
            if (ke.action == KeyEvent.ACTION_DOWN && ke.repeatCount == 0) {
                headsetClickCount++
                uiHandler.removeCallbacks(headsetClickRunnable)
                if (headsetClickCount >= 3) {
                    uiHandler.post(headsetClickRunnable)
                } else {
                    uiHandler.postDelayed(headsetClickRunnable, 300)
                }
            }
            return true
        }
        return super.onMediaButtonEvent(session, controllerInfo, intent)
    }

    override fun onAudioSessionIdChanged(audioSessionId: Int) {
        equalizerManager.setSessionId(audioSessionId)
    }

    override fun onGetLibraryRoot(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        params: LibraryParams?
    ): ListenableFuture<LibraryResult<MediaItem>> {
        val libraryParams = LibraryParams.Builder()
            .setOffline(true)
            .build()
        val mediaItem = when {
            params?.isRecent == true -> {
                MediaItem.Builder()
                    .setMediaId(MediaIDs.RECENT_SONGS)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                            .setIsBrowsable(true)
                            .setIsPlayable(false)
                            .build()
                    )
                    .build()
            }

            else -> {
                MediaItem.Builder()
                    .setMediaId(MediaIDs.ROOT)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                            .setIsBrowsable(true)
                            .setIsPlayable(false)
                            .build()
                    )
                    .build()
            }
        }
        return Futures.immediateFuture(LibraryResult.ofItem(mediaItem, libraryParams))
    }

    override fun onGetChildren(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        parentId: String,
        page: Int,
        pageSize: Int,
        params: LibraryParams?
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
        return serviceScope.future(IO) {
            val result = runCatching {
                libraryProvider.getChildren(this@PlaybackService, parentId)
            }
            if (result.isSuccess) {
                LibraryResult.ofItemList(result.getOrThrow(), params)
            } else {
                LibraryResult.ofError(SessionError.ERROR_UNKNOWN)
            }
        }
    }

    override fun onGetItem(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        mediaId: String
    ): ListenableFuture<LibraryResult<MediaItem>> {
        return serviceScope.future(IO) {
            val mediaItem = runCatching { libraryProvider.getItem(mediaId) }
                .getOrDefault(MediaItem.EMPTY)
            if (mediaItem != MediaItem.EMPTY) {
                LibraryResult.ofItem(mediaItem, null)
            } else {
                LibraryResult.ofError(SessionError.ERROR_IO)
            }
        }
    }

    override fun onSearch(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        query: String,
        params: LibraryParams?
    ): ListenableFuture<LibraryResult<Void>> {
        session.notifySearchResultChanged(browser, query, 0, params)
        return Futures.immediateFuture(LibraryResult.ofVoid())
    }

    override fun onGetSearchResult(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        query: String,
        page: Int,
        pageSize: Int,
        params: LibraryParams?
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
        return serviceScope.future(IO) {
            val result = runCatching { libraryProvider.getSearchResult(query, page, pageSize) }
            if (result.isSuccess) {
                LibraryResult.ofItemList(result.getOrThrow(), params)
            } else {
                LibraryResult.ofError(SessionError.ERROR_UNKNOWN)
            }
        }
    }

    override fun onAddMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: List<MediaItem>
    ): ListenableFuture<List<MediaItem>> {
        return serviceScope.future(IO) {
            libraryProvider.resolveMediaItems(mediaItems)
        }
    }

    override fun onSetMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: List<MediaItem>,
        startIndex: Int,
        startPositionMs: Long
    ): ListenableFuture<MediaItemsWithStartPosition> {
        player.exoPlayer.let { exoPlayer ->
            if (exoPlayer.shuffleOrder !is ImprovedShuffleOrder && !hasSetUnshuffledOrder) {
                exoPlayer.applyRandomShuffleOrder()
            }

            (exoPlayer.shuffleOrder as? ImprovedShuffleOrder)
                ?.playerIndex = startIndex

            hasSetUnshuffledOrder = false
        }
        return serviceScope.future(IO) {
            var resolvedMediaItems: MediaItemsWithStartPosition? = null
            if (mediaItems.size == 1) {
                resolvedMediaItems = libraryProvider.tryToResolveComplexMediaItems(
                    mediaItems = mediaItems,
                    startIndex = startIndex,
                    startPositionMs = startPositionMs
                )
            }
            resolvedMediaItems ?: MediaItemsWithStartPosition(
                libraryProvider.resolveMediaItems(mediaItems),
                startIndex,
                startPositionMs
            )
        }.also { future ->
            future.addListener({
                val result = runCatching { future.get() }.getOrNull()
                if (result != null && result.mediaItems.isNotEmpty()) {
                    this.mediaSession?.broadcastCustomCommand(
                        SessionCommand(Playback.EVENT_PLAYBACK_STARTED, Bundle.EMPTY),
                        Bundle.EMPTY
                    )
                }
            }, ContextCompat.getMainExecutor(this))
        }
    }

    override fun onCustomCommand(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        customCommand: SessionCommand,
        args: Bundle
    ): ListenableFuture<SessionResult> {
        return when (customCommand.customAction) {
            Playback.TOGGLE_SHUFFLE -> serviceScope.future(Main) {
                awaitRestoration()
                toggleShuffle()
                awaitSavedState()
                SessionResult(SessionResult.RESULT_SUCCESS, modesBundle())
            }

            Playback.CYCLE_REPEAT -> serviceScope.future(Main) {
                awaitRestoration()
                cycleRepeat()
                awaitSavedState()
                SessionResult(SessionResult.RESULT_SUCCESS, modesBundle())
            }

            Playback.TOGGLE_FAVORITE -> serviceScope.future(Main) {
                awaitRestoration()
                toggleFavorite()
                SessionResult(SessionResult.RESULT_SUCCESS)
            }

            Playback.RESTORE_PLAYBACK -> serviceScope.future(Main) {
                awaitRestoration()
                if (!player.currentTimeline.isEmpty) {
                    mediaSession?.broadcastCustomCommand(
                        SessionCommand(
                            Playback.EVENT_PLAYBACK_RESTORED,
                            Bundle.EMPTY
                        ),
                        Bundle.EMPTY
                    )
                    SessionResult(SessionResult.RESULT_SUCCESS)
                } else {
                    SessionResult(SessionError.ERROR_INVALID_STATE)
                }
            }

            Playback.SET_UNSHUFFLED_ORDER -> {
                hasSetUnshuffledOrder = true
                with(player.exoPlayer) { applyShuffleOrder(UnshuffledShuffleOrder(mediaItemCount)) }
                Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }

            Playback.SET_STOP_POSITION -> {
                val newStopIndex = customCommand.customExtras.getInt("index", -1)
                val canceled = newStopIndex > -1 && newStopIndex == stopIndex
                val hasPendingQuit = sleepTimer.waitingFor.value is com.ttop.audiodeck.ui.dialogs.compose.sleeptimer.SleepTimerWaitingFor.PendingQuit
                if (canceled || newStopIndex !in 0 until player.mediaItemCount) {
                    if (!hasPendingQuit) {
                        player.exoPlayer.pauseAtEndOfMediaItems = false
                    }
                    updateStopTarget(-1, null)
                } else if (newStopIndex == player.currentMediaItemIndex) {
                    player.exoPlayer.pauseAtEndOfMediaItems = true
                    crossfadeManager?.cancelActiveCrossfade()
                    updateStopTarget(newStopIndex, player.getMediaItemAt(newStopIndex).mediaId)
                } else {
                    if (!hasPendingQuit) {
                        player.exoPlayer.pauseAtEndOfMediaItems = false
                    }
                    updateStopTarget(newStopIndex, player.getMediaItemAt(newStopIndex).mediaId)
                }
                Futures.immediateFuture(
                    SessionResult(SessionResult.RESULT_SUCCESS, Bundle().apply {
                        putBoolean("canceled", canceled)
                    })
                )
            }

            else -> Futures.immediateFuture(SessionResult(SessionError.ERROR_NOT_SUPPORTED))
        }
    }

    override fun onPlaybackResumption(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        isForPlayback: Boolean
    ): ListenableFuture<MediaItemsWithStartPosition> {
        if (persistentStorage.restorationState.isRestored) {
            val items = player.mediaItems
            return if (items.isNotEmpty()) {
                Futures.immediateFuture(
                    MediaItemsWithStartPosition(
                        items,
                        player.currentMediaItemIndex.coerceIn(0, items.lastIndex),
                        player.currentPosition.coerceAtLeast(0L)
                    )
                )
            } else {
                Futures.immediateFailedFuture(IllegalStateException("No MediaItems saved"))
            }
        } else {
            val settableFuture = SettableFuture.create<MediaItemsWithStartPosition>()
            persistentStorage.waitForMediaItems { items, shuffleOrder ->
                if (items.mediaItems.isNotEmpty()) {
                    if (player.shuffleModeEnabled && shuffleOrder != null) {
                        player.exoPlayer.applyShuffleOrder(shuffleOrder)
                    }
                    settableFuture.set(items)
                } else {
                    settableFuture.setException(IllegalStateException("No MediaItems saved"))
                }
            }
            return settableFuture
        }
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        if (playbackState == Player.STATE_ENDED ||
            (playbackState == Player.STATE_IDLE && !player.playWhenReady)) {
            sourceArbiter.releaseOwnership()
            zeroVolumePauseController.reset()
        }
        if (player.playbackState == Player.STATE_ENDED &&
            preferences.getBoolean(CLEAR_QUEUE_ON_COMPLETION, false)) {
            player.exoPlayer.clearMediaItems()
        }
        refreshMediaButtonCustomLayout()
    }

    override fun onTimelineChanged(timeline: Timeline, reason: Int) {
        if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) {
            reconcileStopPosition()
            buildPlayQueue(player) { songs, position ->
                queueStateHolder.submitQueue(songs, position)
                persistentStorage.saveState(true)
            }
        }
    }

    private fun updateStopTarget(index: Int, mediaId: String?) {
        stopIndex = index
        stopMediaId = mediaId
        queueStateHolder.setStopTimelineIndex(index)
    }

    private fun reconcileStopPosition() {
        val targetMediaId = stopMediaId ?: return
        val mediaIds = List(player.mediaItemCount) { index -> player.getMediaItemAt(index).mediaId }
        val resolvedIndex = resolveStopIndexAfterTimelineChange(
            currentStopIndex = stopIndex,
            targetMediaId = targetMediaId,
            mediaIds = mediaIds
        )
        val hasPendingQuit = sleepTimer.waitingFor.value is com.ttop.audiodeck.ui.dialogs.compose.sleeptimer.SleepTimerWaitingFor.PendingQuit
        if (resolvedIndex == -1) {
            updateStopTarget(-1, null)
            if (!hasPendingQuit) {
                player.exoPlayer.pauseAtEndOfMediaItems = false
            }
        } else if (resolvedIndex == player.currentMediaItemIndex) {
            player.exoPlayer.pauseAtEndOfMediaItems = true
            updateStopTarget(resolvedIndex, targetMediaId)
        } else {
            updateStopTarget(resolvedIndex, targetMediaId)
            if (!hasPendingQuit) {
                player.exoPlayer.pauseAtEndOfMediaItems = false
            }
        }
    }

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        if (!playWhenReady && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY &&
            sourceArbiter.shouldIgnoreBecomingNoisy()
        ) {
            player.play()
            return
        }
        if (!playWhenReady) {
            uiHandler.removeCallbacks(bluetoothResumeRunnable)
        }
        zeroVolumePauseController.onPlayWhenReadyChanged(playWhenReady, reason)
        if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) {
            player.exoPlayer.pauseAtEndOfMediaItems = false
            sleepTimer.consumePendingQuit()
            if (stopIndex == player.currentMediaItemIndex) {
                updateStopTarget(-1, null)
            }
        }
    }

    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int
    ) {
        if (reason == Player.DISCONTINUITY_REASON_SEEK) {
            widgets.refreshPosition()
        }
    }

    override fun onDeviceInfoChanged(deviceInfo: DeviceInfo) {
        if (deviceInfo.playbackType == DeviceInfo.PLAYBACK_TYPE_LOCAL) {
            if (::localCastMediaServer.isInitialized) {
                localCastMediaServer.stop()
            }
            if (::castMediaItemConverter.isInitialized) {
                castMediaItemConverter.clearCache()
            }
        }
        widgets.refresh()
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        if (isPlaying && MusicVideoPlaybackBridge.isActive) {
            MusicVideoPlaybackBridge.dispatchCommand(MusicVideoPlaybackBridge.Command.Pause)
            MusicVideoPlaybackBridge.updatePlayback(
                isActive = false,
                isPlaying = false,
                isBuffering = false
            )
        }
        if (!isPlaying) {
            val currentDurationMs = activePlayer.mediaMetadata.durationMs ?: 0
            if (currentDurationMs > 0) {
                if (!activePlayer.currentTimeline.isEmpty) {
                    persistentStorage.saveState(immediate = true)
                }
            }
        }
        songPlayCountHelper.notifyPlayStateChanged(isPlaying)
        widgets.refresh()
        requestQuickSettingsTileUpdate()
    }

    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
        widgets.refreshModes(shuffleModeEnabled, activePlayer.repeatMode)
        refreshMediaButtonCustomLayout()
        persistentStorage.saveState()
    }

    override fun onRepeatModeChanged(repeatMode: Int) {
        widgets.refreshModes(activePlayer.shuffleModeEnabled, repeatMode)
        refreshMediaButtonCustomLayout()
        persistentStorage.saveState()
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        val isCrossfading = crossfadeManager?.isCrossfading == true
        if (shouldCountSongSleepTimerTransition(reason = reason, isCrossfading = isCrossfading)) {
            val triggered = sleepTimer.onTrackTransition()
            if (triggered && fadeOutAnimator != null) {
                sleepTimerFadeStartedInTransition = true
            }
        }
        requestQuickSettingsTileUpdate()

        if (!Preferences.enableCrossfade &&
            fadeManager?.isFading != true &&
            fadeOutAnimator == null
        ) {
            player.volume = equalizerManager.soundSettings.value.volume.currentVolume
        }

        skipToFirstVocalJob?.cancel()
        if (Preferences.alwaysSkipToFirstVocal) {
            val expectedMediaId = mediaItem?.mediaId
            val currentPos = player.currentPosition
            if (expectedMediaId != null && currentPos < 1000L) {
                skipToFirstVocalJob = serviceScope.launch(IO) {
                    val song = repository.songByMediaItem(mediaItem, ignoreLibrarySettings = true)
                    if (song != Song.emptySong) {
                        val syncedLyrics = lyricsRepository.findFirstSyncedLyrics(song, allowDownload = true)
                        if (syncedLyrics != null) {
                            val firstLineStart = syncedLyrics.lines.firstOrNull { !it.isEmpty }?.start
                                ?: syncedLyrics.lines.firstOrNull()?.start
                            if (firstLineStart != null) {
                                val targetPos = (firstLineStart - syncedLyrics.offset).coerceAtLeast(0L)
                                withContext(Main) {
                                    if (player.currentMediaItem?.mediaId == expectedMediaId &&
                                        player.currentPosition < 1000L
                                    ) {
                                        player.seekTo(targetPos)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val isPlaying = player.isPlaying
        if (replayGainProcessor.mode.isOn) submitReplayGain(mediaItem)

        serviceScope.launch(playCountDispatcher) {
            val newSong = repository.songByMediaItem(mediaItem, ignoreLibrarySettings = true)
            val transition = songPlayCountHelper.transitionTo(newSong, isPlaying)
            val previousSong = transition.previousSong
            val shouldBumpPlayCount = transition.shouldBumpPlayCount

            if (newSong != Song.emptySong && !newSong.resolvedFromFile) {
                repository.upsertSongInHistory(newSong)
                if (NetworkFeature.Lastfm.NowPlaying.isAvailable) {
                    serviceScope.launch(IO) { repository.updateNowPlaying(ScrobblingService.Lastfm, newSong) }
                }
                if (NetworkFeature.ListenBrainz.NowPlaying.isAvailable) {
                    serviceScope.launch(IO) { repository.updateNowPlaying(ScrobblingService.ListenBrainz, newSong) }
                }
            }
            if (previousSong != Song.emptySong && !previousSong.resolvedFromFile) {
                val timestampMillis = System.currentTimeMillis()
                val timestampSeconds = (timestampMillis / 1000)
                if (shouldBumpPlayCount) {
                    repository.insertOrIncrementPlayCount(
                        song = previousSong,
                        timePlayed = timestampMillis
                    )
                    if (NetworkFeature.Lastfm.Scrobbling.isAvailable) {
                        serviceScope.launch(IO) { repository.scrobble(ScrobblingService.Lastfm, previousSong, timestampSeconds) }
                    }
                    if (NetworkFeature.ListenBrainz.Scrobbling.isAvailable) {
                        serviceScope.launch(IO) { repository.scrobble(ScrobblingService.ListenBrainz, previousSong, timestampSeconds) }
                    }
                } else if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK && !isCrossfading) {
                    repository.insertOrIncrementSkipCount(previousSong)
                }
            }
        }

        if (player.currentMediaItemIndex == stopIndex) {
            player.exoPlayer.pauseAtEndOfMediaItems = true
        } else if (sleepTimer.waitingFor.value !is com.ttop.audiodeck.ui.dialogs.compose.sleeptimer.SleepTimerWaitingFor.PendingQuit) {
            player.exoPlayer.pauseAtEndOfMediaItems = false
        }

        persistentStorage.saveState()
        widgets.refresh()
    }

    private fun submitReplayGain(currentItem: MediaItem? = player.currentMediaItem) {
        val uri = currentItem?.contentUri ?: return
        serviceScope.launch(IO) {
            replayGainProcessor.submitGain(uri, ReplayGainTagExtractor.getReplayGain(uri))
        }
    }

    /** Warms the next item's tags so the audio processor can peek instead of reading files. */
    private fun prefetchNextReplayGain() {
        if (!replayGainProcessor.mode.isOn) return
        val nextIndex = player.nextMediaItemIndex
        if (nextIndex == C.INDEX_UNSET) return
        val uri = player.getMediaItemAt(nextIndex).contentUri ?: return
        if (ReplayGainTagExtractor.peek(uri) != null) return

        prefetchGainJob?.cancel()
        prefetchGainJob = serviceScope.launch(IO) { ReplayGainTagExtractor.getReplayGain(uri) }
    }

    override fun onPlayerError(error: PlaybackException) {
        val nextMediaIndex = player.nextMediaItemIndex
        if (nextMediaIndex != C.INDEX_UNSET &&
            errorRecoveryRetryCount < MAX_RETRY_COUNT_AFTER_ERROR) {
            errorRecoveryRetryCount++
            player.seekToNextMediaItem()
            player.prepare()
        }
        showToast(getString(R.string.playback_error_code, error.errorCodeName))
    }

    override fun onEvents(player: Player, events: Player.Events) {
        if (events.contains(Player.EVENT_IS_PLAYING_CHANGED) ||
            events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION) ||
            events.contains(Player.EVENT_TIMELINE_CHANGED)) {
            if (player.isPlaying) errorRecoveryRetryCount = 0
            if (sleepTimerFadeStartedInTransition) {
                sleepTimerFadeStartedInTransition = false
                if (!player.isPlaying) {
                    cancelSleepTimerFadeOut()
                }
            } else {
                cancelSleepTimerFadeOut()
            }
        }
        if (events.contains(Player.EVENT_IS_PLAYING_CHANGED) &&
            (player.isPlaying || !events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION))) {
            updateEqualizerSessionState(player.isPlaying)
        }
        if (events.contains(Player.EVENT_REPEAT_MODE_CHANGED)) {
            queueStateHolder.submitRepeatMode(player.repeatMode)
        }
        if (events.contains(Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED)) {
            queueStateHolder.submitShuffleMode(player.shuffleModeEnabled)
            if (!events.contains(Player.EVENT_TIMELINE_CHANGED)) {
                dispatchPlayQueue(player)
                if (player.shuffleModeEnabled && persistentStorage.restorationState.isRestored) {
                    val exoPlayer = this.player.exoPlayer
                    // Keep the staged start index while the queue is empty.
                    if (exoPlayer.mediaItemCount > 0) {
                        exoPlayer.applyRandomShuffleOrder()
                    }
                }
            }
        }
        if (events.contains(Player.EVENT_POSITION_DISCONTINUITY) ||
            events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) {
            val isStructuralChange = events.contains(Player.EVENT_TIMELINE_CHANGED) &&
                    player.currentTimeline.windowCount != queueStateHolder.queueSize
            if (!isStructuralChange) {
                queueStateHolder.setPlayerIndex(player.currentMediaItemIndex)
            }
        }
        if (events.containsAny(
                Player.EVENT_MEDIA_ITEM_TRANSITION,
                Player.EVENT_TIMELINE_CHANGED,
                Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                Player.EVENT_REPEAT_MODE_CHANGED
            )) {
            prefetchNextReplayGain()
        }
    }

    override fun onTracksChanged(tracks: Tracks) {
        var sampleRate = -1
        var channelCount = -1
        var pcmEncoding = -1
        for (group in tracks.groups) {
            if (group.type == C.TRACK_TYPE_AUDIO) {
                for (i in 0 until group.length) {
                    if (group.isTrackSelected(i)) {
                        val format = group.getTrackFormat(i)
                        sampleRate = format.sampleRate
                        channelCount = format.channelCount
                        pcmEncoding = format.pcmEncoding
                        break
                    }
                }
            }
        }
        audioOutputObserver.updatePlaybackFormat(sampleRate, channelCount, pcmEncoding)
    }

    override fun onSharedPreferenceChanged(preferences: SharedPreferences, key: String?) {
        when (key) {
            QUEUE_NEXT_MODE -> {
                player.setSequentialTimelineEnabled(sequentialTimeline)
            }
        }
    }

    private fun toggleShuffle() {
        activePlayer.shuffleModeEnabled = !activePlayer.shuffleModeEnabled
    }

    private fun cycleRepeat() {
        activePlayer.repeatMode = nextRepeatMode(activePlayer.repeatMode)
    }

    /** A command issued before the saved state lands has nothing to act on */
    private suspend fun awaitRestoration() = suspendCancellableCoroutine { continuation ->
        persistentStorage.waitForRestoration { continuation.resume(Unit) }
    }

    /** The write is debounced */
    private suspend fun awaitSavedState() {
        persistentStorage.saveState()
        persistentStorage.awaitPendingSave()
    }

    private fun modesBundle() = Bundle().apply {
        putBoolean(Playback.EXTRA_SHUFFLE_MODE, activePlayer.shuffleModeEnabled)
        putInt(Playback.EXTRA_REPEAT_MODE, activePlayer.repeatMode)
    }

    private suspend fun toggleFavorite() {
        withContext(IO) {
            val song = queueStateHolder.currentSong.first()
            if (song != Song.emptySong) repository.toggleFavorite(song)
        }

        widgets.refresh()
        refreshMediaButtonCustomLayout()
        mediaSession?.broadcastCustomCommand(
            SessionCommand(Playback.EVENT_FAVORITE_CONTENT_CHANGED, Bundle.EMPTY),
            Bundle.EMPTY
        )
    }

    private fun requestQuickSettingsTileUpdate() {
        runCatching {
            TileService.requestListeningState(
                this,
                ComponentName(this, PlaybackQuickSettingsTileService::class.java)
            )
        }
    }

    /** Only the fields that genuinely come from the player; the rest is [WidgetDataSource]'s. */
    private suspend fun buildPlaybackState(needs: Set<WidgetData>): PlaybackState {
        val id = activePlayer.currentMediaItem?.mediaId?.toLongOrNull()
            ?: return PlaybackState()

        val base = PlaybackState(
            isPlaying = activePlayer.isPlaying,
            songId = id,
            positionMs = currentPositionMs,
            durationMs = currentDurationMs,
            isShuffleMode = activePlayer.shuffleModeEnabled,
            repeatMode = activePlayer.repeatMode
        )
        return withContext(IO) { WidgetDataSource.enrich(this@PlaybackService, base, needs) }
    }

    private fun dispatchPlayQueue(player: Player) {
        buildPlayQueue(player) { songs, position ->
            queueStateHolder.submitQueue(songs, position)
        }
    }

    private fun buildPlayQueue(
        player: Player,
        onCompletion: (List<QueueSong>, QueuePosition) -> Unit
    ) {
        if (isInTimelineUpdate.load()) return

        generateQueueJob?.cancel()
        generateQueueJob = serviceScope.launch {
            delay(QUEUE_DEBOUNCE.milliseconds)

            val timeline = player.currentTimeline
            if (timeline.isEmpty) {
                onCompletion(emptyList(), QueuePosition.Undefined)
                return@launch
            }

            val shuffleModeEnabled = player.shuffleModeEnabled
            val currentMediaItemIndex = player.currentMediaItemIndex

            val snapshot = player.captureQueueSnapshot(
                timeline = timeline,
                currentMediaItemIndex = currentMediaItemIndex,
                shuffleMode = shuffleModeEnabled
            )
            val position = snapshot.createPosition()

            val (songs, missingMediaItems) = withContext(IO) {
                repository.songsByMediaItems(snapshot.mediaItems, ignoreLibrarySettings = true)
                    .let { (songs, mediaItems) -> snapshot.deriveQueueSongs(songs) to mediaItems }
            }

            val missingIds = missingMediaItems.mapTo(mutableSetOf()) { it.mediaId }
            withContext(Main) {
                if (missingIds.isNotEmpty() &&
                    isInTimelineUpdate.compareAndSet(false, newValue = true)) {
                    player.removeMediaItemsById(missingIds)
                }

                if (isInTimelineUpdate.exchange(false)) {
                    // The queue structure changed due to the removal of some elements,
                    // so the last snapshot is no longer valid; what remains now is to
                    // force a new capture to ensure consistency.
                    buildPlayQueue(player, onCompletion)
                    return@withContext
                }

                onCompletion(
                    songs,
                    position.copy(
                        current = position.getPositionForIndex(player.currentMediaItemIndex)
                    )
                )
            }
        }
    }

    private fun createSessionActivityIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_EXPAND_PLAYER, true)
            .setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        return PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun createNotificationChannel() {
        var notificationChannel = nm.getNotificationChannel(CHANNEL_ID)
        if (notificationChannel == null) {
            notificationChannel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.playing_notification_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.playing_notification_description)
            }
            nm.createNotificationChannel(notificationChannel)
        }
    }

    private fun refreshMediaButtonCustomLayout() {
        val hasTimeline = !player.currentTimeline.isEmpty
        mediaSession?.connectedControllers?.forEach { controllerInfo ->
            if (mediaSession?.isRemoteController(controllerInfo) == true) {
                val buttonLayout = if (hasTimeline) {
                    ImmutableList.of(repeatCommand, shuffleCommand)
                } else {
                    emptyList()
                }
                mediaSession?.setMediaButtonPreferences(controllerInfo, buttonLayout)
            }
        }
    }

    private fun launchMusicFadeOut(durationMs: Long = 1000) {
        cancelSleepTimerFadeOut()
        crossfadeManager?.cancelActiveCrossfade(restoreVolume = false)

        var wasCancelled = false
        fadeOutAnimator = ValueAnimator.ofFloat(player.volume, 0f).apply {
            duration = durationMs
            addUpdateListener { animation ->
                if (!wasCancelled) {
                    player.volume = animation.animatedValue as Float
                }
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationCancel(animation: Animator) {
                    wasCancelled = true
                }

                override fun onAnimationEnd(animation: Animator) {
                    if (fadeOutAnimator === animation) {
                        fadeOutAnimator = null
                    }
                    if (!wasCancelled) {
                        player.exoPlayer.pause()
                        restorePlayerVolume()
                    }
                }
            })
        }
        fadeOutAnimator?.start()
    }

    private fun cancelSleepTimerFadeOut() {
        sleepTimerFadeStartedInTransition = false
        val animator = fadeOutAnimator ?: return
        fadeOutAnimator = null
        animator.cancel()

        if (fadeManager?.isFading != true && crossfadeManager?.isCrossfading != true) {
            restorePlayerVolume()
        }
    }

    private fun restorePlayerVolume() {
        player.volume = equalizerManager.soundSettings.value.volume.currentVolume
    }

    private fun prepareEqualizerAndSoundSettings() {
        val currentSessionId = player.exoPlayer.audioSessionId
        if (currentSessionId != C.AUDIO_SESSION_ID_UNSET && currentSessionId > 0) {
            equalizerManager.setSessionId(currentSessionId)
        }
        if (player.isPlaying) {
            equalizerManager.setSessionIsActive(true)
        }
        serviceScope.launch {
            equalizerManager.initializeEqualizer()
        }
        serviceScope.launch {
            equalizerManager.liveSoundSettings
                .map { it.volume.currentVolume }
                .distinctUntilChanged()
                .collect { currentVolume ->
                    cancelSleepTimerFadeOut()
                    if (fadeManager?.isFading != true && crossfadeManager?.isCrossfading != true) {
                        player.volume = currentVolume
                    }
                }
        }
        serviceScope.launch {
            // Turning ReplayGain on must also affect the track already playing.
            equalizerManager.soundSettings.map { it.replayGain.mode }.distinctUntilChanged()
                .collect { mode -> if (mode.isOn) submitReplayGain() }
        }
        serviceScope.launch {
            equalizerManager.soundSettings.map { it.audioOffload }.collect { audioOffloadingEnabled ->
                player.trackSelectionParameters = player.trackSelectionParameters
                    .buildUpon()
                    .setAudioOffloadPreferences(
                        AudioOffloadPreferences.Builder()
                            .setAudioOffloadMode(
                                if (audioOffloadingEnabled)
                                    AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_ENABLED
                                else AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED
                            )
                            .setIsGaplessSupportRequired(true)
                            .setIsSpeedChangeSupportRequired(true)
                            .build()
                    )
                    .build()
            }
        }
        serviceScope.launch {
            combine(
                equalizerManager.soundSettings.map { it.skipSilence },
                audioOutputObserver.bitPerfectState.map { it.isActive }.distinctUntilChanged()
            ) { skipSilence, bitPerfectActive ->
                if (bitPerfectActive) false else skipSilence
            }.collect {
                player.exoPlayer.skipSilenceEnabled = it
            }
        }
        serviceScope.launch {
            combine(
                equalizerManager.liveSoundSettings.map { it.tempo },
                audioOutputObserver.bitPerfectState.map { it.isActive }.distinctUntilChanged()
            ) { tempo, bitPerfectActive ->
                if (bitPerfectActive) PlaybackParameters.DEFAULT
                else PlaybackParameters(tempo.speed, tempo.actualPitch)
            }.collect {
                player.playbackParameters = it
            }
        }
        serviceScope.launch {
            audioOutputObserver.systemVolumeState.collect { systemVolume ->
                val action = zeroVolumePauseController.onVolumeChanged(
                    enabled = Preferences.pauseOnZeroVolume,
                    isCasting = isCasting,
                    isRestored = persistentStorage.restorationState.isRestored,
                    isUnspecifiedOrFixed = systemVolume == VolumeState.Unspecified || systemVolume.isFixed,
                    currentVolume = systemVolume.currentVolume,
                    currentDevice = audioOutputObserver.audioDevice.value,
                    isPlaying = isPlaying,
                    isPlayWhenReady = player.playWhenReady,
                    isFadingOut = fadeManager?.isFadingOut == true,
                    hasMediaItems = !player.currentTimeline.isEmpty,
                    isOtherAudioActive = audioOutputObserver.audioManager?.isMusicActive == true,
                    isMusicVideoActive = MusicVideoPlaybackBridge.isActive
                )
                when (action) {
                    ZeroVolumePauseController.Action.PAUSE -> player.pause()
                    ZeroVolumePauseController.Action.RESUME -> player.play()
                    ZeroVolumePauseController.Action.NONE -> Unit
                }
            }
        }
    }

    private fun updateEqualizerSessionState(isPlaying: Boolean) {
        eqStateHandler.removeCallbacksAndMessages(null)
        if (isPlaying) {
            if (!isCasting) {
                val currentSessionId = player.exoPlayer.audioSessionId
                if (currentSessionId != C.AUDIO_SESSION_ID_UNSET &&
                    currentSessionId > 0 &&
                    equalizerManager.eqSession.id != currentSessionId
                ) {
                    equalizerManager.setSessionId(currentSessionId)
                }
            }
            equalizerManager.setSessionIsActive(true)
        } else {
            eqStateHandler.postDelayed(500) {
                equalizerManager.setSessionIsActive(false)
            }
        }
    }

    private fun onMusicVideoStateChanged(state: MusicVideoPlaybackState) {
        val previous = lastMusicVideoState
        lastMusicVideoState = state
        if (::sessionPlayer.isInitialized) {
            sessionPlayer.updateMusicVideoState(state)
        }
        val statusChanged = previous.isActive != state.isActive ||
            previous.isPlaying != state.isPlaying ||
            previous.videoId != state.videoId
        if (!statusChanged) return

        if (state.isActive) {
            if (::castPlayer.isInitialized && castPlayer.playWhenReady) {
                castPlayer.pause()
            }
            if (state.isPlaying) {
                acquireMusicVideoWakeLock()
            } else {
                releaseMusicVideoWakeLock()
            }
        } else {
            releaseMusicVideoWakeLock()
        }
        widgets.refresh()
        requestQuickSettingsTileUpdate()
    }

    private fun acquireMusicVideoWakeLock() {
        val current = musicVideoWakeLock
        if (current != null && current.isHeld) return
        val pm = getSystemService<PowerManager>() ?: return
        val wakeLock = current ?: pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "Side-B:MusicVideoWakeLock"
        ).apply {
            setReferenceCounted(false)
            musicVideoWakeLock = this
        }
        runCatching {
            // Re-acquired on each playback transition; 6h safety ceiling avoids permanent leaks.
            wakeLock.acquire(6 * 60 * 60 * 1000L)
        }
    }

    private fun releaseMusicVideoWakeLock() {
        musicVideoWakeLock?.let { wl ->
            runCatching {
                if (wl.isHeld) wl.release()
            }
        }
    }

    companion object {
        private const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "playing_notification"
        private const val MAX_RETRY_COUNT_AFTER_ERROR = 3

        internal fun shouldCountSongSleepTimerTransition(
            reason: Int,
            isCrossfading: Boolean
        ): Boolean {
            return reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT ||
                (reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK && isCrossfading)
        }

        internal fun resolveStopIndexAfterTimelineChange(
            currentStopIndex: Int,
            targetMediaId: String?,
            mediaIds: List<String>
        ): Int {
            if (targetMediaId == null) return -1
            if (currentStopIndex in mediaIds.indices && mediaIds[currentStopIndex] == targetMediaId) {
                return currentStopIndex
            }
            return mediaIds.indexOf(targetMediaId)
        }
        private const val REWIND_INSTEAD_PREVIOUS_MILLIS = 5000L
        private const val FOREGROUND_SERVICE_TIMEOUT = (60 * 1000) * 2L
    }
}

internal class ZeroVolumePauseController {
    enum class Action { NONE, PAUSE, RESUME }

    var isPausedByZeroVolume: Boolean = false
        private set

    private var pauseRequestInFlight: Boolean = false
    private var pausedOnDevice: AudioDevice? = null

    fun reset() {
        isPausedByZeroVolume = false
        pauseRequestInFlight = false
        pausedOnDevice = null
    }

    fun onAudioRouteChanged() {
        reset()
    }

    fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        if (playWhenReady) {
            reset()
        } else if (pauseRequestInFlight && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST) {
            pauseRequestInFlight = false
        } else {
            reset()
        }
    }

    fun onVolumeChanged(
        enabled: Boolean,
        isCasting: Boolean,
        isRestored: Boolean,
        isUnspecifiedOrFixed: Boolean,
        currentVolume: Float,
        currentDevice: AudioDevice,
        isPlaying: Boolean,
        isPlayWhenReady: Boolean,
        isFadingOut: Boolean,
        hasMediaItems: Boolean,
        isOtherAudioActive: Boolean,
        isMusicVideoActive: Boolean
    ): Action {
        if (!enabled || isCasting) {
            reset()
            return Action.NONE
        }
        if (!isRestored || isUnspecifiedOrFixed) {
            return Action.NONE
        }
        if (isPlaying && !isFadingOut && currentVolume <= 0f) {
            isPausedByZeroVolume = true
            pauseRequestInFlight = true
            pausedOnDevice = currentDevice
            return Action.PAUSE
        }
        if (isPausedByZeroVolume && currentVolume >= 0.1f) {
            val sameDevice = pausedOnDevice == currentDevice
            reset()
            return if (sameDevice &&
                !isPlaying &&
                !isPlayWhenReady &&
                hasMediaItems &&
                !isOtherAudioActive &&
                !isMusicVideoActive
            ) {
                Action.RESUME
            } else {
                Action.NONE
            }
        }
        return Action.NONE
    }
}