package com.ttop.audiodeck.ui.screen.player

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.liveData
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.DeviceInfo
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.ttop.audiodeck.App
import com.ttop.audiodeck.core.model.PaletteColor
import com.ttop.audiodeck.core.model.action.QueueClearingBehavior
import com.ttop.audiodeck.core.model.action.SongClickBehavior
import com.ttop.audiodeck.core.model.player.MetadataField
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.core.model.player.PlayerColorSchemeMode
import com.ttop.audiodeck.core.model.shuffle.GroupShuffleMode
import com.ttop.audiodeck.core.model.shuffle.ShuffleOperationState
import com.ttop.audiodeck.core.model.shuffle.SpecialShuffleMode
import com.ttop.audiodeck.core.sort.SongSortMode
import com.ttop.audiodeck.data.SongProvider
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.playback.AbLoopState
import com.ttop.audiodeck.playback.Playback
import com.ttop.audiodeck.playback.ProgressObserver
import com.ttop.audiodeck.core.model.shuffle.OpenShuffleMode
import com.ttop.audiodeck.playback.QueueStateHolder
import com.ttop.audiodeck.playback.WaveformExtractor
import com.ttop.audiodeck.playback.shuffle.ShuffleManager
import com.ttop.audiodeck.util.EXTRA_INFO
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.Preferences.getExtraInfoContent
import kotlinx.coroutines.*
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.Dispatchers.Main
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.guava.await
import kotlin.random.Random

private fun List<Song>.toMediaItems() = mapNotNull { songs ->
    songs.toMediaItem().takeUnless { item -> item == MediaItem.EMPTY }
}

@androidx.annotation.OptIn(UnstableApi::class)
class PlayerViewModel(
    queueStateHolder: QueueStateHolder
) : ViewModel(), Player.Listener {

    private val progressObserver = ProgressObserver()
    private val shuffleManager = ShuffleManager()
    private var mediaController: MediaController? = null

    val queueFlow = queueStateHolder.queue
    val queue get() = queueFlow.value
    val positionFlow = queueStateHolder.position
    val position get() = positionFlow.value
    val shuffleModeFlow = queueStateHolder.shuffleMode
    val shuffleModeEnabled get() = shuffleModeFlow.value
    val repeatModeFlow = queueStateHolder.repeatMode
    val repeatMode get() = repeatModeFlow.value

    val currentSongFlow = queueStateHolder.currentSong.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = Song.emptySong
    )
    val currentSong get() = currentSongFlow.value

    val previousSongFlow = queueStateHolder.previousSong.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = Song.emptySong
    )

    val nextSongFlow = queueStateHolder.nextSong.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = Song.emptySong
    )

    val stopPositionFlow = queueStateHolder.stopPosition.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = -1
    )

    private val _isPlayingFlow = MutableStateFlow(false)
    val isPlayingFlow = _isPlayingFlow.asStateFlow()
    val isPlaying get() = _isPlayingFlow.value

    private val _progressFlow = MutableStateFlow(C.TIME_UNSET)
    val progressFlow = _progressFlow.asStateFlow()
    val progress get() = progressFlow.value

    private val _durationFlow = MutableStateFlow(C.TIME_UNSET)
    val durationFlow = _durationFlow.asStateFlow()
    val duration get() = durationFlow.value

    private val _playbackSpeed = MutableStateFlow(1f)
    val playbackSpeed = _playbackSpeed.asStateFlow()

    private val _deviceInfoFlow = MutableStateFlow(DeviceInfo.UNKNOWN)
    val deviceInfoFlow = _deviceInfoFlow.asStateFlow()

    val isCastingFlow: Flow<Boolean> = _deviceInfoFlow.map {
        it.playbackType == DeviceInfo.PLAYBACK_TYPE_REMOTE
    }

    private val extraInfoRefreshTrigger = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val extraInfoFlow = combine(
        currentSongFlow.distinctUntilChangedBy { it.id },
        extraInfoRefreshTrigger
    ) { song, _ -> song }
        .mapLatest { song ->
            withContext(IO) {
                getExtraInfo(song)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    fun refreshExtraInfo() {
        extraInfoRefreshTrigger.value += 1
    }

    private val _colorScheme = MutableStateFlow(PlayerColorScheme.Unspecified)
    val colorSchemeFlow = _colorScheme.asStateFlow()
    val colorScheme get() = colorSchemeFlow.value

    private val _miniPlayerPaletteFlow = MutableStateFlow<PaletteColor?>(null)
    val miniPlayerPaletteFlow = _miniPlayerPaletteFlow.asStateFlow()

    private var _miniPlayerPaletteSongId: Long = -1L
    val miniPlayerPaletteSongId get() = _miniPlayerPaletteSongId

    private val _isMiniPlayerColorReadyFlow = MutableStateFlow(false)
    val isMiniPlayerColorReadyFlow = _isMiniPlayerColorReadyFlow.asStateFlow()
    val isMiniPlayerColorReady get() = _isMiniPlayerColorReadyFlow.value

    fun setMiniPlayerPalette(songId: Long, palette: PaletteColor?) {
        _miniPlayerPaletteSongId = songId
        _miniPlayerPaletteFlow.value = palette
    }

    fun setMiniPlayerColorReady(ready: Boolean) {
        _isMiniPlayerColorReadyFlow.value = ready
    }

    private val _shuffleOperationState = MutableStateFlow(ShuffleOperationState())
    val shuffleOperationState = _shuffleOperationState.asStateFlow()

    private val _stopAfterPosition = Channel<Pair<String?, Boolean>>(Channel.BUFFERED)
    val stopAfterPosition = _stopAfterPosition.receiveAsFlow()

    sealed interface WaveformState {
        data object Loading : WaveformState
        class Ready(val songId: Long, val amplitudes: FloatArray?) : WaveformState {
            override fun equals(other: Any?): Boolean {
                if (this === other) return true
                if (other !is Ready) return false
                return songId == other.songId && amplitudes.contentEquals(other.amplitudes)
            }

            override fun hashCode(): Int {
                var result = songId.hashCode()
                result = 31 * result + (amplitudes?.contentHashCode() ?: 0)
                return result
            }
        }
    }

    private val _waveformStateFlow = MutableStateFlow<WaveformState>(WaveformState.Loading)
    val waveformStateFlow: StateFlow<WaveformState> = _waveformStateFlow.asStateFlow()

    private val _abLoopFlow = MutableStateFlow(AbLoopState.Empty)
    val abLoopFlow = _abLoopFlow.asStateFlow()
    val abLoop: AbLoopState get() = _abLoopFlow.value

    init {
        viewModelScope.launch {
            currentSongFlow
                .map { it.id }
                .distinctUntilChanged()
                .collect { songId ->
                    val currentLoop = _abLoopFlow.value
                    if (currentLoop.hasStart && currentLoop.songId != songId) {
                        _abLoopFlow.value = AbLoopState.Empty
                    }
                }
        }

        // Only extract and prefetch waveforms while UI observers are actively collecting
        // waveformStateFlow (avoids background PCM decoding when stopped or in preview screens).
        viewModelScope.launch {
            _waveformStateFlow.subscriptionCount
                .map { it > 0 }
                .distinctUntilChanged()
                .collectLatest { hasSubscribers ->
                    if (!hasSubscribers) return@collectLatest
                    coroutineScope {
                        launch {
                            currentSongFlow
                                .distinctUntilChangedBy { it.id to it.dateModified.time }
                                .collectLatest { song ->
                                    if (song == Song.emptySong || song.id <= 0L) {
                                        _waveformStateFlow.value = WaveformState.Ready(song.id, null)
                                        return@collectLatest
                                    }
                                    val dateModified = song.dateModified.time
                                    val cached = WaveformExtractor.getCachedWaveform(song.id, dateModified)
                                    if (cached != null) {
                                        _waveformStateFlow.value = WaveformState.Ready(song.id, cached)
                                        return@collectLatest
                                    }
                                    _waveformStateFlow.value = WaveformState.Loading
                                    val appContext = runCatching { App.appContext }.getOrNull()
                                    val amplitudes = if (appContext != null) {
                                        WaveformExtractor.extractWaveform(
                                            context = appContext,
                                            songId = song.id,
                                            uri = song.uri,
                                            dateModified = dateModified
                                        )
                                    } else {
                                        null
                                    }
                                    _waveformStateFlow.value = WaveformState.Ready(song.id, amplitudes)
                                }
                        }

                        launch {
                            nextSongFlow
                                .distinctUntilChangedBy { it.id to it.dateModified.time }
                                .collectLatest { song -> prefetchWaveform(song) }
                        }

                        launch {
                            previousSongFlow
                                .distinctUntilChangedBy { it.id to it.dateModified.time }
                                .collectLatest { song -> prefetchWaveform(song) }
                        }
                    }
                }
        }
    }

    private suspend fun prefetchWaveform(song: Song) {
        if (song == Song.emptySong || song.id <= 0L) return
        val dateModified = song.dateModified.time
        if (WaveformExtractor.getCachedWaveform(song.id, dateModified) != null) return
        val appContext = runCatching { App.appContext }.getOrNull() ?: return
        WaveformExtractor.extractWaveform(
            context = appContext,
            songId = song.id,
            uri = song.uri,
            dateModified = dateModified
        )
    }

    fun toggleAbLoopPoint(): AbLoopState {
        val song = currentSong
        if (song == Song.emptySong || song.id <= 0L) {
            _abLoopFlow.value = AbLoopState.Empty
            return AbLoopState.Empty
        }
        val currentPos = (mediaController?.contentPosition ?: progress).coerceAtLeast(0L)
        val updated = _abLoopFlow.value.nextState(song.id, currentPos)
        _abLoopFlow.value = updated
        if (updated.isActive) {
            val start = updated.startMs ?: 0L
            val end = updated.endMs ?: 0L
            if (currentPos >= end || currentPos < start) {
                mediaController?.seekTo(start)
            }
        }
        return updated
    }

    fun clearAbLoop() {
        _abLoopFlow.value = AbLoopState.Empty
    }

    override fun onCleared() {
        progressObserver.stop()
    }

    fun setMediaController(mediaController: MediaController?) {
        if (this.mediaController == mediaController) return
        this.mediaController = mediaController
        if (mediaController != null) {
            setIsPlaying(mediaController.isPlaying)
            _deviceInfoFlow.value = mediaController.deviceInfo
            _playbackSpeed.value = mediaController.playbackParameters.speed
            _progressFlow.value = mediaController.contentPosition
            _durationFlow.value = mediaController.contentDuration
        } else {
            setIsPlaying(false)
        }
    }

    private fun setIsPlaying(isPlaying: Boolean) {
        _isPlayingFlow.value = isPlaying
        if (isPlaying) {
            progressObserver.start {
                mediaController?.let { controller ->
                    val pos = controller.contentPosition
                    val dur = controller.contentDuration
                    val loop = _abLoopFlow.value
                    if (loop.shouldLoopBack(currentSong.id, pos)) {
                        val loopStart = loop.startMs ?: 0L
                        controller.seekTo(loopStart)
                        _progressFlow.value = loopStart
                    } else {
                        _progressFlow.value = pos
                    }
                    _durationFlow.value = dur
                }
            }
        } else {
            progressObserver.stop()
        }
    }

    fun getExtraInfo(song: Song): String? {
        return if (Preferences.displayExtraInfo) {
            MetadataField.getMetadataValue(
                song = song,
                fields = getExtraInfoContent(
                    key = EXTRA_INFO,
                    defaultContent = Preferences.getDefaultNowPlayingInfo()
                )
            )
        } else null
    }

    override fun onEvents(player: Player, events: Player.Events) {
        val isPlayStateEvent = events.containsAny(
            Player.EVENT_PLAYBACK_STATE_CHANGED,
            Player.EVENT_IS_PLAYING_CHANGED,
            Player.EVENT_PLAY_WHEN_READY_CHANGED
        )
        if (isPlayStateEvent) {
            setIsPlaying(player.playWhenReady && player.isPlaying)
            if (player.playbackState == Player.STATE_READY) {
                _progressFlow.value = player.contentPosition
                _durationFlow.value = player.contentDuration
            }
        }
        if (events.contains(Player.EVENT_POSITION_DISCONTINUITY)) {
            _progressFlow.value = player.contentPosition
            _durationFlow.value = player.contentDuration
        }
    }

    override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
        _playbackSpeed.value = playbackParameters.speed
    }

    override fun onDeviceInfoChanged(deviceInfo: DeviceInfo) {
        _deviceInfoFlow.value = deviceInfo
    }

    fun toggleFavorite() {
        mediaController?.sendCustomCommand(SessionCommand(Playback.TOGGLE_FAVORITE, Bundle.EMPTY), Bundle.EMPTY)
    }

    fun cycleRepeatMode() {
        mediaController?.sendCustomCommand(SessionCommand(Playback.CYCLE_REPEAT, Bundle.EMPTY), Bundle.EMPTY)
    }

    fun toggleShuffleMode() {
        mediaController?.sendCustomCommand(SessionCommand(Playback.TOGGLE_SHUFFLE, Bundle.EMPTY), Bundle.EMPTY)
    }

    fun togglePlayPause() {
        if (isPlaying) {
            mediaController?.pause()
        } else {
            mediaController?.play()
        }
    }

    fun play() {
        mediaController?.play()
    }

    fun pause() {
        mediaController?.pause()
    }

    fun seekToNext() {
        mediaController?.seekToNext()
    }

    fun seekToPrevious() {
        mediaController?.seekToPrevious()
    }

    fun seekForward() {
        mediaController?.seekForward()
    }

    fun seekBack() {
        mediaController?.seekBack()
    }

    fun seekTo(positionMillis: Long) {
        mediaController?.seekTo(positionMillis)
    }

    fun playSongAt(newPosition: Int, autoPlayWhenPaused: Boolean = false) {
        mediaController?.let { controller ->
            if (!controller.currentTimeline.isEmpty) {
                val timelineIndex = position.getIndexForPosition(newPosition)
                if (timelineIndex != C.INDEX_UNSET) {
                    val shouldStartPlaying = shouldAutoPlayOnQueueSelection(
                        autoPlayWhenPaused = autoPlayWhenPaused,
                        isCurrentMediaItemDifferent = controller.currentMediaItemIndex != timelineIndex,
                        isCurrentlyPlaying = controller.isPlaying || controller.playWhenReady
                    )
                    if (controller.playbackState == Player.STATE_IDLE) {
                        controller.prepare()
                    }
                    controller.seekToDefaultPosition(timelineIndex)
                    if (shouldStartPlaying) {
                        controller.play()
                    }
                }
            }
        }
    }

    fun playMediaItem(mediaItem: MediaItem) {
        mediaController?.let { controller ->
            controller.setMediaItem(mediaItem, true)
            controller.prepare()
            controller.play()
        }
    }

    fun playMediaId(mediaId: String) {
        playMediaItem(
            mediaItem = MediaItem.Builder()
                .setMediaId(mediaId)
                .build()
        )
    }

    fun openQueue(
        queue: List<Song>,
        position: Int = 0,
        startPlaying: Boolean = true,
        shuffleMode: OpenShuffleMode = OpenShuffleMode.Remember
    ) = openQueueAtPosition(
        queue = queue,
        position = position,
        positionMs = C.TIME_UNSET,
        startPlaying = startPlaying,
        shuffleMode = shuffleMode
    )

    fun openQueueAtPosition(
        queue: List<Song>,
        position: Int = 0,
        positionMs: Long = C.TIME_UNSET,
        startPlaying: Boolean = true,
        shuffleMode: OpenShuffleMode = OpenShuffleMode.Off
    ) = viewModelScope.launch {
        mediaController?.let { controller ->
            val mediaItems = withContext(IO) { queue.toMediaItems() }
            val resolvedShuffleMode = when (shuffleMode) {
                OpenShuffleMode.On -> true
                OpenShuffleMode.Off -> false
                OpenShuffleMode.Remember -> controller.shuffleModeEnabled
            }
            if (mediaItems.isNotEmpty()) {
                val safePosition = position.coerceIn(0, mediaItems.lastIndex)
                val safeStartPositionMs = if (positionMs >= 0L) positionMs else C.TIME_UNSET
                controller.shuffleModeEnabled = resolvedShuffleMode
                controller.setMediaItems(mediaItems, safePosition, safeStartPositionMs)
                controller.playWhenReady = startPlaying
                controller.prepare()
            }
        }
    }

    fun currentPlaybackPositionMs(): Long {
        val controllerPos = mediaController?.contentPosition
        if (controllerPos != null && controllerPos != C.TIME_UNSET && controllerPos >= 0L) {
            return controllerPos
        }
        val flowPos = progress
        return if (flowPos != C.TIME_UNSET && flowPos >= 0L) flowPos else 0L
    }

    fun openAndShuffleQueue(queue: List<Song>, startPlaying: Boolean = true) {
        var startPosition = 0
        if (queue.isNotEmpty()) {
            startPosition = Random.nextInt(queue.size)
        }
        openQueue(queue, startPosition, startPlaying, OpenShuffleMode.On)
    }

    fun openShuffle(
        providers: List<SongProvider>,
        mode: GroupShuffleMode,
        sortMode: SongSortMode
    ) = liveData(IO) {
        val mediaItems = shuffleManager.shuffleByProvider(providers, mode, sortMode).toMediaItems()
        if (mediaItems.isNotEmpty()) {
            val started = withContext(Main) {
                mediaController?.let { controller ->
                    val resultFuture = controller.sendCustomCommand(
                        SessionCommand(Playback.SET_UNSHUFFLED_ORDER, Bundle.EMPTY),
                        Bundle.EMPTY
                    )
                    val result = runCatching { resultFuture.await() }
                        .getOrDefault(SessionResult(SessionError.ERROR_UNKNOWN))
                    if (result.resultCode == SessionResult.RESULT_SUCCESS) {
                        controller.setMediaItems(mediaItems)
                        controller.prepare()
                        controller.playWhenReady = true
                        true
                    } else {
                        false
                    }
                } ?: false
            }
            emit(started)
        } else {
            emit(false)
        }
    }

    @androidx.annotation.OptIn(UnstableApi::class)
    fun openSpecialShuffle(songs: List<Song>, mode: SpecialShuffleMode) = viewModelScope.launch {
        if (shuffleOperationState.value.isIdle) {
            _shuffleOperationState.value = ShuffleOperationState(mode, ShuffleOperationState.Status.InProgress)
            val mediaItems = withContext(IO) {
                shuffleManager.applySmartShuffle(songs, mode).toMediaItems()
            }
            if (mediaItems.isNotEmpty()) {
                mediaController?.let { controller ->
                    val resultFuture = controller.sendCustomCommand(
                        SessionCommand(Playback.SET_UNSHUFFLED_ORDER, Bundle.EMPTY),
                        Bundle.EMPTY
                    )
                    val result = runCatching { resultFuture.await() }
                        .getOrDefault(SessionResult(SessionError.ERROR_UNKNOWN))
                    if (result.resultCode == SessionResult.RESULT_SUCCESS) {
                        controller.setMediaItems(mediaItems, 0, C.TIME_UNSET)
                        controller.prepare()
                        controller.playWhenReady = true
                    }
                }
            }
            _shuffleOperationState.value = ShuffleOperationState()
        }
    }

    var currentSourceScreen: String? = null
        private set

    fun openSongs(
        position: Int,
        songs: List<Song>,
        behavior: SongClickBehavior,
        sourceScreen: String? = null
    ) = viewModelScope.launch {
        val selectedSong = songs.getOrNull(position)
        if (selectedSong != null && behavior == SongClickBehavior.PlayWholeList) {
            if (selectedSong.id == currentSong.id && sourceScreen != null && sourceScreen == currentSourceScreen) {
                togglePlayPause()
                return@launch
            }
        }

        if (sourceScreen != null) {
            currentSourceScreen = sourceScreen
        }

        when (behavior) {
            SongClickBehavior.PlayWholeList -> openQueue(songs, position)

            SongClickBehavior.PlayOnlyThisSong -> {
                val selectedSong = songs.getOrNull(position)
                if (selectedSong != null) {
                    openQueue(listOf(selectedSong))
                }
            }

            SongClickBehavior.QueueNext -> {
                val selectedSong = songs.getOrNull(position)
                if (selectedSong != null) {
                    queueNext(selectedSong)
                }
            }

            SongClickBehavior.EnqueueAtEnd -> {
                val selectedSong = songs.getOrNull(position)
                if (selectedSong != null) {
                    enqueue(selectedSong)
                }
            }
        }
    }

    fun queueNext(song: Song) {
        mediaController?.let { controller ->
            val mediaItem = song.toMediaItem()
            if (mediaItem == MediaItem.EMPTY) return
            if (controller.currentTimeline.isEmpty) {
                openQueue(listOf(song), startPlaying = false)
            } else {
                var nextIndex = position.getIndexForPosition(position.next)
                if (nextIndex == C.INDEX_UNSET) {
                    nextIndex = controller.mediaItemCount
                }
                controller.addMediaItem(nextIndex, mediaItem)
            }
        }
    }

    fun queueNext(songs: List<Song>) {
        mediaController?.let { controller ->
            if (controller.currentTimeline.isEmpty) {
                openQueue(songs, startPlaying = false)
            } else {
                val mediaItems = songs.toMediaItems()
                if (mediaItems.isEmpty()) return
                var nextIndex = position.getIndexForPosition(position.next)
                if (nextIndex == C.INDEX_UNSET) {
                    nextIndex = controller.mediaItemCount
                }
                controller.addMediaItems(nextIndex, mediaItems)
            }
        }
    }

    fun enqueue(song: Song, toPosition: Int = -1) {
        mediaController?.let { controller ->
            val mediaItem = song.toMediaItem()
            if (mediaItem == MediaItem.EMPTY) return
            if (controller.currentTimeline.isEmpty) {
                openQueue(listOf(song), startPlaying = false)
            } else {
                val toIndex = position.getIndexForPosition(toPosition)
                if (toPosition >= 0 && toIndex >= 0) {
                    controller.addMediaItem(toIndex, mediaItem)
                } else {
                    controller.addMediaItem(mediaItem)
                }
            }
        }
    }

    fun enqueue(songs: List<Song>) {
        mediaController?.let { controller ->
            if (controller.currentTimeline.isEmpty) {
                openQueue(songs, startPlaying = false)
            } else {
                val mediaItems = songs.toMediaItems()
                if (mediaItems.isEmpty()) return
                controller.addMediaItems(mediaItems)
            }
        }
    }

    fun clearQueue(behavior: QueueClearingBehavior = Preferences.clearQueueAction) {
        when (behavior) {
            QueueClearingBehavior.RemoveAllSongs -> {
                mediaController?.clearMediaItems()
            }

            QueueClearingBehavior.RemoveAllSongsExceptCurrentlyPlaying -> {
                mediaController?.let { controller ->
                    if (controller.mediaItemCount > 1) {
                        val currentItem = controller.currentMediaItemIndex
                        if (currentItem == C.INDEX_UNSET) return
                        if (currentItem == 0) {
                            controller.removeMediaItems(1, controller.mediaItemCount)
                        } else {
                            controller.removeMediaItems(0, currentItem)
                            if (controller.mediaItemCount > 1) {
                                controller.removeMediaItems(1, controller.mediaItemCount)
                            }
                        }
                    }
                }
            }
        }
    }

    @androidx.annotation.OptIn(UnstableApi::class)
    fun stopAt(stopPosition: Int) = viewModelScope.launch {
        mediaController?.let { controller ->
            val stopIndex = position.getIndexForPosition(stopPosition)
            if (stopIndex in 0 until controller.mediaItemCount) {
                val mediaItem = controller.getMediaItemAt(stopIndex)
                val resultFuture = controller.sendCustomCommand(
                    SessionCommand(
                        Playback.SET_STOP_POSITION,
                        Bundle().apply {
                            putInt("index", stopIndex)
                        }
                    ),
                    Bundle.EMPTY
                )
                val result = runCatching { resultFuture.await() }
                    .getOrDefault(SessionResult(SessionError.ERROR_UNKNOWN))
                if (result.resultCode == SessionResult.RESULT_SUCCESS) {
                    val canceled = result.extras.getBoolean("canceled", false)
                    _stopAfterPosition.send(mediaItem.mediaMetadata.title?.toString() to canceled)
                } else {
                    _stopAfterPosition.send(null to false)
                }
            }
        }
    }

    fun moveSong(fromPosition: Int, toPosition: Int) {
        val controller = mediaController ?: return
        val fromIndex = position.getIndexForPosition(fromPosition)
        val toIndex = position.getIndexForPosition(toPosition)
        val itemCount = controller.mediaItemCount
        if (fromIndex in 0 until itemCount && toIndex in 0 until itemCount && fromIndex != toIndex) {
            controller.moveMediaItem(fromIndex, toIndex)
        }
    }

    fun moveToNextPosition(fromPosition: Int) {
        val targetPosition = resolveMoveToNextTargetPosition(
            fromPosition = fromPosition,
            currentPosition = position.current,
            queueSize = queue.size
        )
        if (targetPosition >= 0) {
            moveSong(fromPosition, targetPosition)
        }
    }

    fun removePosition(positionToRemove: Int) {
        val controller = mediaController ?: return
        val removeIndex = position.getIndexForPosition(positionToRemove)
        if (removeIndex in 0 until controller.mediaItemCount) {
            controller.removeMediaItem(removeIndex)
        }
    }

    fun restorePlayback() = viewModelScope.launch {
        mediaController?.let { controller ->
            if (!controller.playWhenReady) {
                val resultFuture = controller.sendCustomCommand(
                    SessionCommand(Playback.RESTORE_PLAYBACK, Bundle.EMPTY),
                    Bundle.EMPTY
                )
                val result = runCatching { resultFuture.await() }
                    .getOrDefault(SessionResult(SessionError.ERROR_UNKNOWN))
                if (result.resultCode == SessionResult.RESULT_SUCCESS) {
                    controller.playWhenReady = true
                }
            }
        }
    }

    fun generatePlayerScheme(
        context: Context,
        mode: PlayerColorScheme.Mode,
        color: PaletteColor?
    ) {
        val currentScheme = colorScheme.mode.takeIf { it == PlayerColorSchemeMode.AppTheme }
        if (currentScheme == mode && colorScheme.appThemeToken.isValid(context, color))
            return

        val result = runCatching {
            PlayerColorScheme.autoColorScheme(context, color, mode)
        }
        if (result.isSuccess) {
            _colorScheme.value = result.getOrThrow()
        } else if (result.isFailure) {
            Log.e(TAG, "Failed to load color scheme", result.exceptionOrNull())
        }
    }

    companion object {
        private const val TAG = "PlayerViewModel"
    }
}

internal fun shouldAutoPlayOnQueueSelection(
    autoPlayWhenPaused: Boolean,
    isCurrentMediaItemDifferent: Boolean,
    isCurrentlyPlaying: Boolean
): Boolean = autoPlayWhenPaused && isCurrentMediaItemDifferent && !isCurrentlyPlaying

internal fun resolveMoveToNextTargetPosition(
    fromPosition: Int,
    currentPosition: Int,
    queueSize: Int
): Int {
    if (queueSize <= 1) return -1
    if (fromPosition !in 0 until queueSize || currentPosition !in 0 until queueSize) return -1
    if (fromPosition == currentPosition) return -1
    val targetPosition = if (fromPosition < currentPosition) {
        currentPosition
    } else {
        (currentPosition + 1).coerceAtMost(queueSize - 1)
    }
    return if (targetPosition == fromPosition) -1 else targetPosition
}