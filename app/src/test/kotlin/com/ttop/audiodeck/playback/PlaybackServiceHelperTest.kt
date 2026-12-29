package com.ttop.audiodeck.playback

import android.bluetooth.BluetoothProfile
import androidx.media3.common.Player
import com.ttop.audiodeck.core.audio.AudioOutputObserver
import com.ttop.audiodeck.core.model.audiodevice.AudioDevice
import com.ttop.audiodeck.core.model.audiodevice.AudioDeviceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackServiceHelperTest {

    private val speakerDevice = AudioDevice(AudioDeviceType.Unknown, "Speaker")
    private val bluetoothDevice = AudioDevice(AudioDeviceType.BluetoothA2dp, "Headphones", "AA:BB")

    @Test
    fun `shouldCountSongSleepTimerTransition counts auto, repeat, and crossfade seek transitions`() {
        assertTrue(
            PlaybackService.shouldCountSongSleepTimerTransition(
                reason = Player.MEDIA_ITEM_TRANSITION_REASON_AUTO,
                isCrossfading = false
            )
        )
        assertTrue(
            PlaybackService.shouldCountSongSleepTimerTransition(
                reason = Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT,
                isCrossfading = false
            )
        )
        assertTrue(
            PlaybackService.shouldCountSongSleepTimerTransition(
                reason = Player.MEDIA_ITEM_TRANSITION_REASON_SEEK,
                isCrossfading = true
            )
        )
        assertFalse(
            PlaybackService.shouldCountSongSleepTimerTransition(
                reason = Player.MEDIA_ITEM_TRANSITION_REASON_SEEK,
                isCrossfading = false
            )
        )
        assertFalse(
            PlaybackService.shouldCountSongSleepTimerTransition(
                reason = Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED,
                isCrossfading = false
            )
        )
    }

    @Test
    fun `resolveStopIndexAfterTimelineChange tracks moved items and clears removed items`() {
        assertEquals(
            2,
            PlaybackService.resolveStopIndexAfterTimelineChange(
                currentStopIndex = 2,
                targetMediaId = "song-c",
                mediaIds = listOf("song-a", "song-b", "song-c", "song-d")
            )
        )
        assertEquals(
            1,
            PlaybackService.resolveStopIndexAfterTimelineChange(
                currentStopIndex = 2,
                targetMediaId = "song-c",
                mediaIds = listOf("song-b", "song-c", "song-d")
            )
        )
        assertEquals(
            -1,
            PlaybackService.resolveStopIndexAfterTimelineChange(
                currentStopIndex = 2,
                targetMediaId = "song-c",
                mediaIds = listOf("song-x", "song-y", "song-z")
            )
        )
        assertEquals(
            -1,
            PlaybackService.resolveStopIndexAfterTimelineChange(
                currentStopIndex = 1,
                targetMediaId = null,
                mediaIds = listOf("song-a", "song-b")
            )
        )
    }

    @Test
    fun `zero volume controller pauses on zero volume and resumes once on same device`() {
        val controller = ZeroVolumePauseController()

        val pauseAction = controller.onVolumeChanged(
            enabled = true,
            isCasting = false,
            isRestored = true,
            isUnspecifiedOrFixed = false,
            currentVolume = 0f,
            currentDevice = speakerDevice,
            isPlaying = true,
            isPlayWhenReady = true,
            isFadingOut = false,
            hasMediaItems = true,
            isOtherAudioActive = false,
            isMusicVideoActive = false
        )
        assertEquals(ZeroVolumePauseController.Action.PAUSE, pauseAction)
        assertTrue(controller.isPausedByZeroVolume)

        // Our own pause callback completes without clearing pausedByZeroVolume
        controller.onPlayWhenReadyChanged(false, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
        assertTrue(controller.isPausedByZeroVolume)

        val resumeAction = controller.onVolumeChanged(
            enabled = true,
            isCasting = false,
            isRestored = true,
            isUnspecifiedOrFixed = false,
            currentVolume = 2f,
            currentDevice = speakerDevice,
            isPlaying = false,
            isPlayWhenReady = false,
            isFadingOut = false,
            hasMediaItems = true,
            isOtherAudioActive = false,
            isMusicVideoActive = false
        )
        assertEquals(ZeroVolumePauseController.Action.RESUME, resumeAction)
        assertFalse(controller.isPausedByZeroVolume)
    }

    @Test
    fun `zero volume controller never resumes when device changed, other app plays, or user resumed manually`() {
        // 1. Device switches from speaker to Bluetooth before volume changes
        val deviceSwitchController = ZeroVolumePauseController()
        deviceSwitchController.onVolumeChanged(
            enabled = true,
            isCasting = false,
            isRestored = true,
            isUnspecifiedOrFixed = false,
            currentVolume = 0f,
            currentDevice = speakerDevice,
            isPlaying = true,
            isPlayWhenReady = true,
            isFadingOut = false,
            hasMediaItems = true,
            isOtherAudioActive = false,
            isMusicVideoActive = false
        )
        deviceSwitchController.onPlayWhenReadyChanged(false, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
        val afterSwitch = deviceSwitchController.onVolumeChanged(
            enabled = true,
            isCasting = false,
            isRestored = true,
            isUnspecifiedOrFixed = false,
            currentVolume = 8f,
            currentDevice = bluetoothDevice,
            isPlaying = false,
            isPlayWhenReady = false,
            isFadingOut = false,
            hasMediaItems = true,
            isOtherAudioActive = false,
            isMusicVideoActive = false
        )
        assertEquals(ZeroVolumePauseController.Action.NONE, afterSwitch)
        assertFalse(deviceSwitchController.isPausedByZeroVolume)

        // 2. Another app is actively playing audio when user raises volume
        val otherAppController = ZeroVolumePauseController()
        otherAppController.onVolumeChanged(
            enabled = true,
            isCasting = false,
            isRestored = true,
            isUnspecifiedOrFixed = false,
            currentVolume = 0f,
            currentDevice = speakerDevice,
            isPlaying = true,
            isPlayWhenReady = true,
            isFadingOut = false,
            hasMediaItems = true,
            isOtherAudioActive = false,
            isMusicVideoActive = false
        )
        otherAppController.onPlayWhenReadyChanged(false, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
        val whileOtherPlays = otherAppController.onVolumeChanged(
            enabled = true,
            isCasting = false,
            isRestored = true,
            isUnspecifiedOrFixed = false,
            currentVolume = 5f,
            currentDevice = speakerDevice,
            isPlaying = false,
            isPlayWhenReady = false,
            isFadingOut = false,
            hasMediaItems = true,
            isOtherAudioActive = true,
            isMusicVideoActive = false
        )
        assertEquals(ZeroVolumePauseController.Action.NONE, whileOtherPlays)

        // 3. Manual resume and later manual pause clears zero-volume flag
        val manualController = ZeroVolumePauseController()
        manualController.onVolumeChanged(
            enabled = true,
            isCasting = false,
            isRestored = true,
            isUnspecifiedOrFixed = false,
            currentVolume = 0f,
            currentDevice = speakerDevice,
            isPlaying = true,
            isPlayWhenReady = true,
            isFadingOut = false,
            hasMediaItems = true,
            isOtherAudioActive = false,
            isMusicVideoActive = false
        )
        manualController.onPlayWhenReadyChanged(false, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
        manualController.onPlayWhenReadyChanged(true, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
        manualController.onPlayWhenReadyChanged(false, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
        assertFalse(manualController.isPausedByZeroVolume)

        // 4. Zero volume while already fading out from a manual pause does not arm zero-volume resume
        val fadingController = ZeroVolumePauseController()
        val duringFadeOut = fadingController.onVolumeChanged(
            enabled = true,
            isCasting = false,
            isRestored = true,
            isUnspecifiedOrFixed = false,
            currentVolume = 0f,
            currentDevice = speakerDevice,
            isPlaying = true,
            isPlayWhenReady = true,
            isFadingOut = true,
            hasMediaItems = true,
            isOtherAudioActive = false,
            isMusicVideoActive = false
        )
        assertEquals(ZeroVolumePauseController.Action.NONE, duringFadeOut)
        assertFalse(fadingController.isPausedByZeroVolume)
    }

    @Test
    fun `audio output broadcast guards ignore sticky and redundant state broadcasts`() {
        assertFalse(AudioOutputObserver.shouldTriggerHeadsetPlugged(state = 1, isInitialSticky = true))
        assertTrue(AudioOutputObserver.shouldTriggerHeadsetPlugged(state = 1, isInitialSticky = false))
        assertFalse(AudioOutputObserver.shouldTriggerHeadsetPlugged(state = 0, isInitialSticky = false))

        assertFalse(
            AudioOutputObserver.shouldTriggerBluetoothConnected(
                state = BluetoothProfile.STATE_CONNECTED,
                previousState = BluetoothProfile.STATE_DISCONNECTED,
                isInitialSticky = true
            )
        )
        assertFalse(
            AudioOutputObserver.shouldTriggerBluetoothConnected(
                state = BluetoothProfile.STATE_CONNECTED,
                previousState = BluetoothProfile.STATE_CONNECTED,
                isInitialSticky = false
            )
        )
        assertTrue(
            AudioOutputObserver.shouldTriggerBluetoothConnected(
                state = BluetoothProfile.STATE_CONNECTED,
                previousState = BluetoothProfile.STATE_CONNECTING,
                isInitialSticky = false
            )
        )

        assertFalse(
            AudioOutputObserver.shouldTriggerBluetoothDisconnected(
                state = BluetoothProfile.STATE_DISCONNECTED,
                previousState = BluetoothProfile.STATE_DISCONNECTED,
                isInitialSticky = false
            )
        )
        assertTrue(
            AudioOutputObserver.shouldTriggerBluetoothDisconnected(
                state = BluetoothProfile.STATE_DISCONNECTED,
                previousState = BluetoothProfile.STATE_CONNECTED,
                isInitialSticky = false
            )
        )
    }
}
