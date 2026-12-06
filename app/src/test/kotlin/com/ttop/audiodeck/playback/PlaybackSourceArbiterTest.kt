package com.ttop.audiodeck.playback

import com.ttop.audiodeck.playback.PlaybackSourceArbiter.PlaybackSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackSourceArbiterTest {

    private val localUid = 10123

    @Test
    fun `sourceOf classifies local, bluetooth, and android auto controllers`() {
        val arbiter = PlaybackSourceArbiter(localUid)

        assertEquals(PlaybackSource.LOCAL, arbiter.sourceOf(localUid, "com.ttop.audiodeck"))
        assertEquals(PlaybackSource.BLUETOOTH, arbiter.sourceOf(1002, PlaybackSourceArbiter.BLUETOOTH_PACKAGE))
        assertEquals(PlaybackSource.ANDROID_AUTO, arbiter.sourceOf(10200, "com.google.android.projection.gearhead"))
        assertEquals(PlaybackSource.ANDROID_AUTO, arbiter.sourceOf(10201, null))
    }

    @Test
    fun `external start command claims ownership and blocks competing external source`() {
        val arbiter = PlaybackSourceArbiter(localUid)

        assertTrue(arbiter.handleCommand(PlaybackSource.BLUETOOTH, isPlaybackCommand = true, isStartCommand = true))
        assertEquals(PlaybackSource.BLUETOOTH, arbiter.currentOwner)

        // Competing external source is rejected for playback commands
        assertFalse(arbiter.handleCommand(PlaybackSource.ANDROID_AUTO, isPlaybackCommand = true, isStartCommand = true))
        assertFalse(arbiter.handleCommand(PlaybackSource.ANDROID_AUTO, isPlaybackCommand = true, isStartCommand = false))

        // Current owner and local controller remain allowed
        assertTrue(arbiter.handleCommand(PlaybackSource.BLUETOOTH, isPlaybackCommand = true, isStartCommand = false))
        assertTrue(arbiter.handleCommand(PlaybackSource.LOCAL, isPlaybackCommand = true, isStartCommand = true))

        // Non-playback commands are always allowed
        assertTrue(arbiter.handleCommand(PlaybackSource.ANDROID_AUTO, isPlaybackCommand = false, isStartCommand = false))
    }

    @Test
    fun `android auto connect auto-resumes once until all AA controllers disconnect`() {
        val arbiter = PlaybackSourceArbiter(localUid)

        assertTrue(arbiter.onControllerConnected(PlaybackSource.ANDROID_AUTO, isPlaying = false, autoPlayEnabled = true))
        assertEquals(PlaybackSource.ANDROID_AUTO, arbiter.currentOwner)
        assertTrue(arbiter.shouldIgnoreBecomingNoisy())

        // Releasing ownership alone does not re-arm AA auto-resume while still connected
        arbiter.releaseOwnership()
        assertFalse(arbiter.onControllerConnected(PlaybackSource.ANDROID_AUTO, isPlaying = false, autoPlayEnabled = true))

        // Partial disconnect (another AA controller still attached) does not re-arm or pause
        assertFalse(arbiter.onAndroidAutoDisconnected(otherAndroidAutoStillConnected = true, autoPlayEnabled = true))

        // Full disconnect re-arms AA auto-resume
        assertFalse(arbiter.onAndroidAutoDisconnected(otherAndroidAutoStillConnected = false, autoPlayEnabled = true))
        assertTrue(arbiter.onControllerConnected(PlaybackSource.ANDROID_AUTO, isPlaying = false, autoPlayEnabled = true))
    }

    @Test
    fun `android auto disconnect pauses and releases ownership when it owns playback`() {
        val arbiter = PlaybackSourceArbiter(localUid)
        arbiter.onControllerConnected(PlaybackSource.ANDROID_AUTO, isPlaying = false, autoPlayEnabled = true)

        assertTrue(arbiter.onAndroidAutoDisconnected(otherAndroidAutoStillConnected = false, autoPlayEnabled = true))
        assertNull(arbiter.currentOwner)
        assertFalse(arbiter.shouldIgnoreBecomingNoisy())
    }

    @Test
    fun `bluetooth connect and disconnect yield to active android auto ownership`() {
        val arbiter = PlaybackSourceArbiter(localUid)
        arbiter.onControllerConnected(PlaybackSource.ANDROID_AUTO, isPlaying = false, autoPlayEnabled = true)

        assertFalse(arbiter.onBluetoothConnected(autoPlayEnabled = true))
        assertFalse(arbiter.onBluetoothDisconnected(autoPlayEnabled = true))
        assertEquals(PlaybackSource.ANDROID_AUTO, arbiter.currentOwner)
    }

    @Test
    fun `bluetooth connect claims ownership and disconnect releases it`() {
        val arbiter = PlaybackSourceArbiter(localUid)

        assertFalse(arbiter.onBluetoothConnected(autoPlayEnabled = false))
        assertNull(arbiter.currentOwner)

        assertTrue(arbiter.onBluetoothConnected(autoPlayEnabled = true))
        assertEquals(PlaybackSource.BLUETOOTH, arbiter.currentOwner)

        assertTrue(arbiter.onBluetoothDisconnected(autoPlayEnabled = true))
        assertNull(arbiter.currentOwner)
    }
}
