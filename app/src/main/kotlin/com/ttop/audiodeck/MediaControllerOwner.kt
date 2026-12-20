package com.ttop.audiodeck

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.*
import com.google.common.util.concurrent.ListenableFuture
import com.ttop.audiodeck.core.model.task.Event
import com.ttop.audiodeck.playback.PlaybackService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi

@OptIn(ExperimentalAtomicApi::class)
class MediaControllerOwner(
    private val context: Context,
    private var listener: MediaController.Listener?,
    var isTransient: Boolean = false
) : MediaController.Listener, DefaultLifecycleObserver {

    private val currentState = AtomicReference(State.Idle)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private val playerListenerObservers =
        LinkedHashMap<Pair<Player.Listener, Lifecycle>, DefaultLifecycleObserver>()

    private val _isConnected = MutableStateFlow(Event(false))
    val isConnected = _isConnected.asStateFlow()

    val state: State
        get() = currentState.load()

    enum class State {
        Idle, Connected, Connecting, Disconnected
    }

    fun get(): MediaController? = controller

    fun attachTo(lifecycleOwner: LifecycleOwner) {
        val lifecycle = lifecycleOwner.lifecycle
        if (lifecycle.currentState == Lifecycle.State.DESTROYED)
            return

        lifecycle.addObserver(this)
    }

    private fun getSafeListener() = if (state == State.Disconnected) null else listener

    fun addPlayerListener(listener: Player.Listener, lifecycle: Lifecycle) {
        if (state < State.Disconnected && lifecycle.currentState.isAtLeast(Lifecycle.State.CREATED)) {
            val activeController = controller ?: return
            activeController.removeListener(listener)
            activeController.addListener(listener)
            val key = listener to lifecycle
            if (!playerListenerObservers.containsKey(key)) {
                val observer = object : DefaultLifecycleObserver {
                    override fun onDestroy(owner: LifecycleOwner) {
                        controller?.removeListener(listener)
                        playerListenerObservers.remove(key)
                    }
                }
                playerListenerObservers[key] = observer
                lifecycle.addObserver(observer)
            }
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        val movedToConnectingState = currentState.compareAndSet(State.Idle, State.Connecting) ||
                currentState.compareAndSet(State.Disconnected, State.Connecting)

        if (!movedToConnectingState) return

        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken)
            .setListener(this)
            .buildAsync()
        controllerFuture = future

        future.addListener({
            try {
                val instance = future.get()
                if (controllerFuture === future &&
                    currentState.compareAndSet(State.Connecting, State.Connected)
                ) {
                    controller = instance
                    _isConnected.value = Event(true)
                } else {
                    instance.release()
                }
            } catch (e: Exception) {
                Log.e("MediaControllerOwner", "Error connecting to the MediaSession", e)
                if (controllerFuture === future) {
                    controllerFuture = null
                    currentState.store(State.Disconnected)
                }
            }
        }, ContextCompat.getMainExecutor(context))
    }

    override fun onStop(owner: LifecycleOwner) {
        val oldState = currentState.exchange(State.Disconnected)
        if (oldState < State.Disconnected) {
            val activeController = controller
            if (isTransient) {
                activeController?.stop()
                activeController?.clearMediaItems()
            }
            if (activeController != null) {
                playerListenerObservers.keys.forEach { (playerListener, _) ->
                    activeController.removeListener(playerListener)
                }
            }
            controller = null
            controllerFuture?.let { MediaController.releaseFuture(it) }
            controllerFuture = null
        }
    }

    override fun onDestroy(owner: LifecycleOwner) {
        playerListenerObservers.forEach { (key, observer) ->
            key.second.removeObserver(observer)
        }
        playerListenerObservers.clear()
        listener = null
    }

    override fun onDisconnected(controller: MediaController) {
        val current = this.controller
        if (current != null && current !== controller) {
            return
        }
        if (current === controller) {
            this.controller = null
            controllerFuture = null
            currentState.store(State.Disconnected)
        } else if (state == State.Connecting) {
            return
        }

        _isConnected.value = Event(false)
        listener?.onDisconnected(controller)
    }

    override fun onCustomLayoutChanged(controller: MediaController, layout: List<CommandButton>) {
        getSafeListener()?.onCustomLayoutChanged(controller, layout)
    }

    @UnstableApi
    override fun onMediaButtonPreferencesChanged(
        controller: MediaController,
        mediaButtonPreferences: List<CommandButton>
    ) {
        getSafeListener()?.onMediaButtonPreferencesChanged(controller, mediaButtonPreferences)
    }

    override fun onAvailableSessionCommandsChanged(
        controller: MediaController,
        commands: SessionCommands
    ) {
        getSafeListener()?.onAvailableSessionCommandsChanged(controller, commands)
    }

    override fun onCustomCommand(
        controller: MediaController,
        command: SessionCommand,
        args: Bundle
    ): ListenableFuture<SessionResult> {
        return getSafeListener()?.onCustomCommand(controller, command, args)
            ?: super.onCustomCommand(controller, command, args)
    }

    override fun onExtrasChanged(controller: MediaController, extras: Bundle) {
        getSafeListener()?.onExtrasChanged(controller, extras)
    }

    @UnstableApi
    override fun onSessionActivityChanged(
        controller: MediaController,
        sessionActivity: PendingIntent?
    ) {
        getSafeListener()?.onSessionActivityChanged(controller, sessionActivity)
    }

    @UnstableApi
    override fun onError(controller: MediaController, sessionError: SessionError) {
        getSafeListener()?.onError(controller, sessionError)
    }
}
