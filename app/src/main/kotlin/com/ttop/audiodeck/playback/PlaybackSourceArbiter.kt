package com.ttop.audiodeck.playback

/**
 * Arbitrates playback ownership across competing external controllers (Bluetooth vs Android Auto)
 * while allowing local in-app controls to operate freely.
 */
internal class PlaybackSourceArbiter(
    private val localUid: Int
) {
    enum class PlaybackSource { BLUETOOTH, ANDROID_AUTO, LOCAL, OTHER }

    @Volatile
    private var playbackOwner: PlaybackSource? = null

    @Volatile
    private var aaAutoResumeArmed: Boolean = true

    val currentOwner: PlaybackSource?
        get() = playbackOwner

    fun sourceOf(uid: Int, packageName: String?): PlaybackSource = when {
        uid == localUid -> PlaybackSource.LOCAL
        packageName in BLUETOOTH_PACKAGES -> PlaybackSource.BLUETOOTH
        packageName in ANDROID_AUTO_PACKAGES -> PlaybackSource.ANDROID_AUTO
        else -> PlaybackSource.OTHER
    }

    fun releaseOwnership() {
        playbackOwner = null
    }

    /**
     * Evaluates whether a controller command is permitted under current ownership rules.
     *
     * @return `true` if allowed, `false` if rejected because another external source owns playback.
     */
    fun handleCommand(
        source: PlaybackSource,
        isPlaybackCommand: Boolean,
        isStartCommand: Boolean
    ): Boolean {
        if (source == PlaybackSource.LOCAL || source == PlaybackSource.OTHER || !isPlaybackCommand) {
            return true
        }
        val owner = playbackOwner
        if (owner != null && owner != source) {
            return false
        }
        if (owner == null && isStartCommand) {
            playbackOwner = source
        }
        return true
    }

    /**
     * Called when a controller connects. Returns `true` if playback should auto-resume.
     */
    fun onControllerConnected(
        source: PlaybackSource,
        isPlaying: Boolean,
        autoPlayEnabled: Boolean
    ): Boolean {
        if (source == PlaybackSource.ANDROID_AUTO &&
            playbackOwner == null &&
            aaAutoResumeArmed &&
            !isPlaying &&
            autoPlayEnabled
        ) {
            aaAutoResumeArmed = false
            playbackOwner = PlaybackSource.ANDROID_AUTO
            return true
        }
        return false
    }

    /**
     * Called when an Android Auto controller disconnects. Returns `true` if playback should pause.
     */
    fun onAndroidAutoDisconnected(
        otherAndroidAutoStillConnected: Boolean,
        autoPlayEnabled: Boolean
    ): Boolean {
        if (otherAndroidAutoStillConnected) return false
        aaAutoResumeArmed = true
        if (playbackOwner == PlaybackSource.ANDROID_AUTO) {
            releaseOwnership()
            return autoPlayEnabled
        }
        return false
    }

    /**
     * Called when Bluetooth A2DP connects. Returns `true` if playback should start.
     */
    fun onBluetoothConnected(autoPlayEnabled: Boolean): Boolean {
        if (playbackOwner == PlaybackSource.ANDROID_AUTO) return false
        if (!autoPlayEnabled) return false
        if (playbackOwner == null) {
            playbackOwner = PlaybackSource.BLUETOOTH
        }
        return true
    }

    /**
     * Called when Bluetooth A2DP disconnects. Returns `true` if playback should pause.
     */
    fun onBluetoothDisconnected(autoPlayEnabled: Boolean): Boolean {
        if (playbackOwner == PlaybackSource.ANDROID_AUTO) return false
        if (!autoPlayEnabled) return false
        if (playbackOwner == PlaybackSource.BLUETOOTH) {
            releaseOwnership()
        }
        return true
    }

    fun shouldIgnoreBecomingNoisy(): Boolean = playbackOwner == PlaybackSource.ANDROID_AUTO

    companion object {
        const val BLUETOOTH_PACKAGE = "com.android.bluetooth"
        val BLUETOOTH_PACKAGES = setOf(
            BLUETOOTH_PACKAGE,
            "com.google.android.bluetooth"
        )
        val ANDROID_AUTO_PACKAGES = setOf(
            "com.google.android.projection.gearhead",
            "com.google.android.gms.car",
            "com.android.car.media"
        )
    }
}
