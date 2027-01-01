package com.ttop.audiodeck.playback

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.core.content.edit
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.source.ShuffleOrder
import androidx.media3.session.MediaSession.MediaItemsWithStartPosition
import com.ttop.audiodeck.data.repository.Repository
import com.ttop.audiodeck.data.local.room.QueueDao
import com.ttop.audiodeck.data.local.room.QueueEntity
import com.ttop.audiodeck.playback.ImprovedShuffleOrder.SerializedOrder
import kotlinx.coroutines.*
import kotlinx.serialization.SerializationException
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.time.Duration.Companion.milliseconds

typealias RestorationListener = (MediaItemsWithStartPosition, ShuffleOrder?) -> Unit

@OptIn(ExperimentalAtomicApi::class)
@androidx.annotation.OptIn(UnstableApi::class)
class PersistentStorage(
    context: Context,
    private val coroutineScope: CoroutineScope,
    private val player: AdvancedForwardingPlayer
) : KoinComponent {

    // Synchronization lock for listener sets
    private val lock = Any()

    private val queueDao: QueueDao by inject()
    private val repository: Repository by inject()
    private val preferences = context.getSharedPreferences(PREFERENCE_NAME, Context.MODE_PRIVATE)

    // Tracks the latest debounced save operation to prevent overlapping writes
    private var saveJob: Job? = null
    private var pendingPlaylistSave: Boolean = false

    // Serialized IO scope that outlives serviceScope teardown so immediate saves
    // triggered from onDestroy() complete without blocking the main thread.
    private val writeDispatcher = Dispatchers.IO.limitedParallelism(1)
    private val writeScope = CoroutineScope(SupervisorJob() + writeDispatcher)
    private var pendingWriteJob: Job? = null

    private val simpleListeners = LinkedHashSet<Runnable>()
    private val mediaItemsListeners = LinkedHashSet<RestorationListener>()

    // Atomic reference for restoration state management
    private var state = AtomicReference(RestorationState.Awaiting)
    val restorationState get() = state.load()

    /**
     * Represents the internal state of playback restoration.
     */
    enum class RestorationState(val isRestored: Boolean = false) {
        Awaiting(false),   // Not started yet
        Restoring(false),  // Currently restoring
        Restored(true)     // Completed (either failed or successful)
    }

    /**
     * Adds a listener that will run once restoration is completed.
     * If restoration is already done, the listener runs immediately.
     */
    fun waitForRestoration(listener: Runnable) {
        val runImmediately = synchronized(lock) {
            if (restorationState.isRestored) {
                true
            } else {
                simpleListeners.add(listener)
                false
            }
        }
        if (runImmediately) {
            listener.run()
        }
    }

    /**
     * Adds a listener that will receive the restored media items once available.
     * Ignored if restoration has already completed.
     */
    fun waitForMediaItems(listener: RestorationListener) {
        synchronized(lock) {
            if (!restorationState.isRestored) {
                mediaItemsListeners.add(listener)
            }
        }
    }

    /**
     * Restores the last known player state:
     * - Reads saved playlist and playback state from disk.
     * - Reconstructs MediaItems using Repository.
     * - Applies repeat/shuffle modes and playback position.
     * - Notifies all waiting listeners once complete.
     */
    fun restoreState(callback: RestorationListener) = coroutineScope.launch(Dispatchers.IO) {
        try {
            // Ensure player is empty before restoring
            val emptyTimeline = withContext(Dispatchers.Main) { player.currentTimeline.isEmpty }

            // Only one restoration allowed
            val movedToRestoringState = state.compareAndSet(RestorationState.Awaiting, RestorationState.Restoring)
            if (movedToRestoringState && emptyTimeline) {
                val savedStartIndex = preferences.getInt(LAST_INDEX, C.INDEX_UNSET)
                val savedStartPositionMs = preferences.getLong(POSITION_IN_TRACK, C.TIME_UNSET)

                // Load saved queue from database
                val savedQueueEntries = queueDao.savedItems()
                val savedMediaItems = savedQueueEntries.map {
                    MediaItem.Builder()
                        .setMediaId(it.id)
                        .setMediaMetadata(
                            MediaMetadata.Builder()
                                .setExtras(
                                    Bundle().apply {
                                        putInt("original_index", it.order)
                                    }
                                )
                                .build()
                        )
                        .build()
                }

                // Resolve valid items from repository
                val restoredMediaItems = repository.songsByMediaItems(savedMediaItems, ignoreLibrarySettings = false)
                    .let { (songs, _) -> songs.map { buildPlayableMediaItem(it) } }

                // Build session state object
                val items = if (restoredMediaItems.isNotEmpty()) {
                    val (resolvedIndex, resolvedPositionMs) = resolveRestoredStartPosition(
                        savedIdsAndOrders = savedQueueEntries.map { it.id to it.order },
                        restoredIds = restoredMediaItems.map { it.mediaId },
                        savedStartIndex = savedStartIndex,
                        savedStartPositionMs = savedStartPositionMs
                    )

                    MediaItemsWithStartPosition(
                        restoredMediaItems,
                        resolvedIndex,
                        resolvedPositionMs
                    )
                } else {
                    // No items found, return an empty session state
                    MediaItemsWithStartPosition(
                        emptyList(),
                        C.INDEX_UNSET,
                        C.TIME_UNSET
                    )
                }

                val repeatMode = preferences.getInt(REPEAT_MODE, Player.REPEAT_MODE_OFF)
                val shuffleModeEnabled = preferences.getBoolean(SHUFFLE_MODE, true)

                // Load serialized shuffle order
                val serializedOrder = preferences.getString(SHUFFLE_ORDER, null)?.let {
                    try {
                        SerializedOrder.serializedFromJson(it)
                    } catch (e: SerializationException) {
                        Log.e(TAG, "Couldn't deserialize saved shuffle order: $it", e)
                        null
                    }
                }

                val shuffleOrder = if (shuffleModeEnabled) {
                    if (serializedOrder != null) {
                        val data = serializedOrder.data
                        if (data == null || !ImprovedShuffleOrder.isValidPermutation(data, items.mediaItems.size)) {
                            Log.e(TAG, "Previous shuffle order is no longer valid")
                            preferences.edit(commit = true) { putString(SHUFFLE_ORDER, null) }
                            null
                        } else {
                            serializedOrder.toShuffleOrder(
                                firstIndex = items.startIndex,
                                length = items.mediaItems.size
                            )
                        }
                    } else {
                        ShuffleOrder.UnshuffledShuffleOrder(items.mediaItems.size)
                    }
                } else {
                    if (serializedOrder != null) {
                        Log.e(TAG, "Found orphan shuffle order")
                        preferences.edit(commit = true) { putString(SHUFFLE_ORDER, null) }
                    }
                    null
                }

                withContext(Dispatchers.Main) {
                    // Apply repeat/shuffle modes on main thread
                    player.repeatMode = repeatMode
                    player.shuffleModeEnabled = shuffleModeEnabled && shuffleOrder != null

                    dispatchItems(callback, items, shuffleOrder)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.e(TAG, "State restoration failed", t)
            dispatchItems(
                callback = callback,
                items = MediaItemsWithStartPosition(emptyList(), C.INDEX_UNSET, C.TIME_UNSET),
                shuffleOrder = null
            )
        } finally {
            // Always mark as restored to unblock future listeners, and release anyone already
            // waiting
            synchronized(lock) {
                state.store(RestorationState.Restored)
            }
            withContext(NonCancellable + Dispatchers.Main) { runSimpleListeners() }
        }
    }

    /**
     * Saves the current playback state to disk.
     * Optionally persists the playlist order when [savePlaylist] is true.
     *
     * This operation is debounced to avoid writing too frequently.
     */
    fun saveState(savePlaylist: Boolean = false, immediate: Boolean = false) {
        // Avoid writing while restoring
        if (restorationState == RestorationState.Restoring)
            return

        if (savePlaylist) {
            pendingPlaylistSave = true
        }

        // Save playlist requests have higher priority
        if (!savePlaylist && !immediate && saveJob?.isActive == true)
            return

        val effectiveSavePlaylist = savePlaylist || pendingPlaylistSave
        saveJob?.cancel()
        if (immediate) {
            try {
                val repeatMode = player.repeatMode
                val shuffleModeEnabled = player.shuffleModeEnabled
                val position = player.currentMediaItemIndex
                val positionInTrack = player.currentPosition
                val mediaItems = player.mediaItems
                val shuffleOrder = when (val shuffleOrder = player.exoPlayer.shuffleOrder) {
                    is ImprovedShuffleOrder -> SerializedOrder.serializedFromOrder(shuffleOrder)
                    else -> null
                }

                // apply() updates in-memory prefs immediately and flushes asynchronously
                // without blocking the main/service looper.
                preferences.edit {
                    putInt(REPEAT_MODE, repeatMode)
                    putBoolean(SHUFFLE_MODE, shuffleModeEnabled)
                    putString(SHUFFLE_ORDER, shuffleOrder?.toString())
                    putInt(LAST_INDEX, position)
                    putLong(POSITION_IN_TRACK, positionInTrack)
                }

                if (effectiveSavePlaylist) {
                    pendingPlaylistSave = false
                    val queueItems = mediaItems.mapIndexedNotNull { index, item ->
                        if (item.mediaMetadata.extras?.getBoolean(RESOLVED_FROM_FILE) != true)
                            QueueEntity(id = item.mediaId, order = index)
                        else null
                    }
                    pendingWriteJob = writeScope.launch {
                        withContext(NonCancellable) {
                            try {
                                queueDao.replaceQueue(queueItems)
                            } catch (e: Throwable) {
                                Log.e(TAG, "Failed to persist queue immediately", e)
                            }
                        }
                    }
                }
            } catch (e: Throwable) {
                Log.e(TAG, "Failed to capture current state immediately", e)
            }
        } else {
            saveJob = coroutineScope.launch {
                try {
                    // Small delay to prevent race conditions (e.g. fast track changes)
                    delay(500.milliseconds)

                    // Read player state (on main thread)
                    val shouldSavePlaylist = effectiveSavePlaylist || pendingPlaylistSave
                    val repeatMode = player.repeatMode
                    val shuffleModeEnabled = player.shuffleModeEnabled
                    val position = player.currentMediaItemIndex
                    val positionInTrack = player.currentPosition
                    val mediaItems = player.mediaItems
                    val shuffleOrder = when (val shuffleOrder = player.exoPlayer.shuffleOrder) {
                        is ImprovedShuffleOrder -> SerializedOrder.serializedFromOrder(shuffleOrder)
                        else -> null
                    }

                    // Write state asynchronously
                    withContext(Dispatchers.IO) {
                        if (isActive) {
                            preferences.edit(commit = true) {
                                putInt(REPEAT_MODE, repeatMode)
                                putBoolean(SHUFFLE_MODE, shuffleModeEnabled)
                                putString(SHUFFLE_ORDER, shuffleOrder?.toString())
                                putInt(LAST_INDEX, position)
                                putLong(POSITION_IN_TRACK, positionInTrack)
                            }

                            // Optionally save playlist order
                            if (shouldSavePlaylist) {
                                val queueItems = mediaItems.mapIndexedNotNull { index, item ->
                                    if (item.mediaMetadata.extras?.getBoolean(RESOLVED_FROM_FILE) != true)
                                        QueueEntity(id = item.mediaId, order = index)
                                    else null
                                }
                                if (isActive) {
                                    queueDao.replaceQueue(queueItems)
                                    pendingPlaylistSave = false
                                }
                            }
                        }
                    }
                } catch (e: Throwable) {
                    Log.e(TAG, "Failed to write current state to disk", e)
                }
            }
        }
    }

    /** Suspends until nothing is queued for writing */
    suspend fun awaitPendingSave() {
        repeat(MAX_SAVE_WAITS) {
            val debounced = saveJob
            val write = pendingWriteJob
            if (debounced == null && write == null) return
            debounced?.join()
            write?.join()
            if (debounced === saveJob && write === pendingWriteJob) return
        }
    }

    private suspend fun dispatchItems(
        callback: RestorationListener,
        items: MediaItemsWithStartPosition,
        shuffleOrder: ShuffleOrder?
    ) {
        withContext(Dispatchers.Main) {
            val listenersToRun = synchronized(lock) {
                // Before the listeners run, otherwise would be dropped by [saveState]
                state.store(RestorationState.Restored)
                mediaItemsListeners.toList().also { mediaItemsListeners.clear() }
            }
            if (!listenersToRun.contains(callback)) {
                callback(items, shuffleOrder)
            }
            listenersToRun.forEach { it(items, null) }
            runSimpleListeners()
        }
    }

    /** Runs after the queue is back in the player, so a waiter sees the restored state. */
    private fun runSimpleListeners() {
        val pending = synchronized(lock) {
            state.store(RestorationState.Restored)
            simpleListeners.toList().also { simpleListeners.clear() }
        }
        pending.forEach { it.run() }
    }

    companion object {
        private const val TAG = "PersistentStorage"
        const val PREFERENCE_NAME = "playback_state"

        /** Guards [awaitPendingSave] against a player that keeps queueing new writes. */
        private const val MAX_SAVE_WAITS = 5

        private const val REPEAT_MODE = "repeat_mode"
        private const val SHUFFLE_MODE = "shuffle_mode"
        private const val SHUFFLE_ORDER = "shuffle_order"
        private const val POSITION_IN_TRACK = "position_in_track"
        private const val LAST_INDEX = "last_index"

        internal fun resolveRestoredStartPosition(
            savedIdsAndOrders: List<Pair<String, Int>>,
            restoredIds: List<String>,
            savedStartIndex: Int,
            savedStartPositionMs: Long
        ): Pair<Int, Long> {
            if (restoredIds.isEmpty()) return C.INDEX_UNSET to C.TIME_UNSET

            var startIndex = savedStartIndex
            var startPositionMs = savedStartPositionMs

            if (restoredIds.size != savedIdsAndOrders.size) {
                val savedLastMediaId = savedIdsAndOrders.firstOrNull { (_, order) ->
                    order == savedStartIndex
                }?.first
                if (savedLastMediaId == null) {
                    startIndex = 0
                    startPositionMs = C.TIME_UNSET
                } else {
                    val restoredAtSavedIndex = restoredIds.getOrNull(savedStartIndex)
                    if (restoredAtSavedIndex != savedLastMediaId) {
                        val remappedIndex = restoredIds.indexOfFirst { it == savedLastMediaId }
                        if (remappedIndex >= 0) {
                            startIndex = remappedIndex
                        } else {
                            startIndex = 0
                            startPositionMs = C.TIME_UNSET
                        }
                    }
                }
            }

            if (startIndex !in restoredIds.indices) {
                startIndex = startIndex.coerceIn(0, restoredIds.lastIndex)
                startPositionMs = C.TIME_UNSET
            }

            return startIndex to startPositionMs
        }
    }
}
