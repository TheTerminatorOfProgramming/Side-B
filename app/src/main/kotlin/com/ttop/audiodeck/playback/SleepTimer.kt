package com.ttop.audiodeck.playback

import android.os.SystemClock
import com.ttop.audiodeck.extensions.media.asReadableDuration
import com.ttop.audiodeck.ui.dialogs.compose.sleeptimer.SleepTimerMode
import com.ttop.audiodeck.ui.dialogs.compose.sleeptimer.SleepTimerWaitingFor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class SleepTimer(
    private val clock: () -> Long = SystemClock::elapsedRealtime,
    dispatcher: CoroutineDispatcher = Dispatchers.Main
) {

    private val lock = Any()
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private var alarmJob: Job? = null
    private var countdownTickerJob: Job? = null

    private var nextElapsedTimeRealTime: Long = -1
    private var songsLeft: Int = 0
    private var currentMode: SleepTimerMode? = null
    private var shouldConsumePendingQuit: Boolean = false

    private var sleepParams = SleepParams()
    private val listeners = LinkedHashSet<(SleepParams) -> Unit>()

    private val _waitingFor = MutableStateFlow<SleepTimerWaitingFor?>(null)
    val waitingFor = _waitingFor.asStateFlow()

    private val _isRunning = MutableStateFlow(false)
    val isRunning get() = _isRunning.asStateFlow()

    private val _shakeToExtendActive = MutableStateFlow(false)
    val shakeToExtendActive = _shakeToExtendActive.asStateFlow()

    val activeMode: SleepTimerMode?
        get() = synchronized(lock) { currentMode }

    val remainingMillis: Long
        get() = synchronized(lock) {
            if (currentMode == SleepTimerMode.Time && nextElapsedTimeRealTime > 0) {
                (nextElapsedTimeRealTime - clock()).coerceAtLeast(0L)
            } else {
                0L
            }
        }

    val remainingSongs: Int
        get() = synchronized(lock) {
            if (currentMode == SleepTimerMode.Songs) songsLeft.coerceAtLeast(0) else 0
        }

    private fun onAlarm() {
        val params: SleepParams
        val currentListeners: List<(SleepParams) -> Unit>
        synchronized(lock) {
            params = sleepParams
            currentListeners = listeners.toList()
            alarmJob?.cancel()
            alarmJob = null
            countdownTickerJob?.cancel()
            countdownTickerJob = null
            nextElapsedTimeRealTime = -1
            songsLeft = 0
            currentMode = null
            shouldConsumePendingQuit = params.pendingQuit
            setRunning(shouldConsumePendingQuit)
            _shakeToExtendActive.value = shouldConsumePendingQuit && params.shakeToExtend
            if (shouldConsumePendingQuit) {
                setWaitingFor(SleepTimerWaitingFor.PendingQuit)
            } else {
                setWaitingFor(null)
            }
        }
        currentListeners.forEach { it(params) }
    }

    fun set(
        millisInFuture: Long,
        allowPendingQuit: Boolean,
        fadeOut: Boolean,
        fadeDuration: Long,
        shakeToExtend: Boolean = false
    ) {
        synchronized(lock) {
            alarmJob?.cancel()
            countdownTickerJob?.cancel()

            this.sleepParams = SleepParams(
                pendingQuit = allowPendingQuit,
                fadeOut = fadeOut,
                fadeDuration = fadeDuration,
                shakeToExtend = shakeToExtend
            )
            this.currentMode = SleepTimerMode.Time
            this.songsLeft = 0
            this.shouldConsumePendingQuit = false
            val clampedMillis = millisInFuture.coerceAtLeast(0L)
            this.nextElapsedTimeRealTime = clock() + clampedMillis
            setRunning(true)
            _shakeToExtendActive.value = shakeToExtend
            setWaitingFor(
                SleepTimerWaitingFor.Countdown(
                    formattedTimeUntilFinish = clampedMillis.asReadableDuration(),
                    remainingMillis = clampedMillis
                )
            )

            startTimeJobsLocked()
        }
    }

    fun setBySongs(
        songCount: Int,
        fadeOut: Boolean,
        fadeDuration: Long,
        shakeToExtend: Boolean = false
    ) {
        val safeCount = songCount.coerceAtLeast(1)
        synchronized(lock) {
            alarmJob?.cancel()
            alarmJob = null
            countdownTickerJob?.cancel()
            countdownTickerJob = null

            this.sleepParams = SleepParams(
                pendingQuit = false,
                fadeOut = fadeOut,
                fadeDuration = fadeDuration,
                shakeToExtend = shakeToExtend
            )
            this.currentMode = SleepTimerMode.Songs
            this.nextElapsedTimeRealTime = -1
            this.shouldConsumePendingQuit = false
            this.songsLeft = safeCount
            setRunning(true)
            _shakeToExtendActive.value = shakeToExtend
            setWaitingFor(SleepTimerWaitingFor.SongsRemaining(safeCount))
        }
    }

    fun extend(extraMillis: Long = DEFAULT_EXTEND_MILLIS): Boolean {
        synchronized(lock) {
            if (!isRunning.value) return false
            return when (currentMode) {
                SleepTimerMode.Time -> {
                    val now = clock()
                    val base = maxOf(nextElapsedTimeRealTime, now)
                    nextElapsedTimeRealTime = base + extraMillis
                    val remaining = (nextElapsedTimeRealTime - now).coerceAtLeast(0)
                    setWaitingFor(SleepTimerWaitingFor.Countdown(remaining.asReadableDuration(), remaining))
                    startTimeJobsLocked()
                    true
                }
                SleepTimerMode.Songs -> {
                    songsLeft += 1
                    setWaitingFor(SleepTimerWaitingFor.SongsRemaining(songsLeft))
                    true
                }
                null -> {
                    if (!shouldConsumePendingQuit) return false
                    val now = clock()
                    val clamped = extraMillis.coerceAtLeast(0L)
                    shouldConsumePendingQuit = false
                    currentMode = SleepTimerMode.Time
                    nextElapsedTimeRealTime = now + clamped
                    _shakeToExtendActive.value = sleepParams.shakeToExtend
                    setWaitingFor(SleepTimerWaitingFor.Countdown(clamped.asReadableDuration(), clamped))
                    startTimeJobsLocked()
                    true
                }
            }
        }
    }

    fun extendSongs(extraSongs: Int = 1): Boolean {
        if (extraSongs <= 0) return false
        synchronized(lock) {
            if (!isRunning.value || currentMode != SleepTimerMode.Songs) return false
            songsLeft += extraSongs
            setWaitingFor(SleepTimerWaitingFor.SongsRemaining(songsLeft))
            return true
        }
    }

    /**
     * Called when the player advances to a new track.
     * In [SleepTimerMode.Songs] mode, decrements the remaining count and fires the alarm on zero.
     */
    fun onTrackTransition(): Boolean {
        val shouldTrigger = synchronized(lock) {
            if (currentMode != SleepTimerMode.Songs || songsLeft <= 0) {
                return false
            }
            songsLeft -= 1
            if (songsLeft <= 0) {
                true
            } else {
                setWaitingFor(SleepTimerWaitingFor.SongsRemaining(songsLeft))
                false
            }
        }
        if (shouldTrigger) {
            onAlarm()
        }
        return shouldTrigger
    }

    private fun startTimeJobsLocked() {
        alarmJob?.cancel()
        alarmJob = scope.launch {
            while (true) {
                val remaining = synchronized(lock) {
                    if (currentMode != SleepTimerMode.Time || nextElapsedTimeRealTime <= 0L) {
                        null
                    } else {
                        nextElapsedTimeRealTime - clock()
                    }
                } ?: break
                if (remaining <= 0L) {
                    onAlarm()
                    break
                }
                delay(remaining.milliseconds)
            }
        }

        // Only run 1-second UI countdown updates while at least one observer collects waitingFor.
        if (countdownTickerJob?.isActive != true) {
            countdownTickerJob = scope.launch {
                _waitingFor.subscriptionCount
                    .map { it > 0 }
                    .distinctUntilChanged()
                    .collectLatest { hasObservers ->
                        if (!hasObservers) return@collectLatest
                        while (true) {
                            val remaining = synchronized(lock) {
                                if (currentMode != SleepTimerMode.Time || nextElapsedTimeRealTime <= 0L) {
                                    null
                                } else {
                                    nextElapsedTimeRealTime - clock()
                                }
                            } ?: break
                            if (remaining <= 0L) break
                            setWaitingFor(
                                SleepTimerWaitingFor.Countdown(
                                    formattedTimeUntilFinish = remaining.asReadableDuration(),
                                    remainingMillis = remaining
                                )
                            )
                            delay(minOf(1000L, remaining).milliseconds)
                        }
                    }
            }
        }
    }

    fun consumePendingQuit() {
        synchronized(lock) {
            if (nextElapsedTimeRealTime == -1L && shouldConsumePendingQuit) {
                sleepParams = sleepParams.copy(pendingQuit = false)
                shouldConsumePendingQuit = false
                currentMode = null
                setWaitingFor(null)
                setRunning(false)
                _shakeToExtendActive.value = false
            }
        }
    }

    fun cancel(): Boolean = synchronized(lock) {
        val active = nextElapsedTimeRealTime > -1 || songsLeft > 0 || sleepParams.pendingQuit
        if (active) {
            nextElapsedTimeRealTime = -1
            songsLeft = 0
            currentMode = null
            sleepParams = sleepParams.copy(pendingQuit = false, shakeToExtend = false)
            shouldConsumePendingQuit = false
            alarmJob?.cancel()
            alarmJob = null
            countdownTickerJob?.cancel()
            countdownTickerJob = null
            setWaitingFor(null)
            setRunning(false)
            _shakeToExtendActive.value = false
        }
        active
    }

    fun release() {
        cancel()
        synchronized(lock) {
            setRunning(false)
            _shakeToExtendActive.value = false
            listeners.clear()
        }
    }

    fun addFinishListener(listener: (SleepParams) -> Unit) {
        synchronized(lock) {
            listeners.add(listener)
        }
    }

    private fun setRunning(isRunning: Boolean) {
        _isRunning.value = isRunning
    }

    private fun setWaitingFor(waitingFor: SleepTimerWaitingFor?) {
        _waitingFor.value = waitingFor
    }

    data class SleepParams(
        val pendingQuit: Boolean = false,
        val fadeOut: Boolean = false,
        val fadeDuration: Long = 5000,
        val shakeToExtend: Boolean = false
    )

    companion object {
        const val DEFAULT_EXTEND_MILLIS = 5 * 60 * 1000L
    }
}
