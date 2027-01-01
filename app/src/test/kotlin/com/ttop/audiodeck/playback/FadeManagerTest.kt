package com.ttop.audiodeck.playback

import androidx.media3.common.Player
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class FadeManagerTest {

    private class FakePlayerHarness {
        val listeners = mutableListOf<Player.Listener>()
        var isPlayingState: Boolean = false
        var playWhenReadyState: Boolean = false
        var playbackStateValue: Int = Player.STATE_READY
        var currentPositionMs: Long = 0L
        var currentVolume: Float = 1f
        val volumeHistory = mutableListOf<Float>()

        val player: Player = Proxy.newProxyInstance(
            Player::class.java.classLoader,
            arrayOf(Player::class.java)
        ) { _, method, args ->
            when (method.name) {
                "addListener" -> {
                    listeners.add(args[0] as Player.Listener)
                    null
                }
                "removeListener" -> {
                    listeners.remove(args[0] as Player.Listener)
                    null
                }
                "isPlaying" -> isPlayingState
                "getPlayWhenReady" -> playWhenReadyState
                "getPlaybackState" -> playbackStateValue
                "getCurrentPosition" -> currentPositionMs
                "getVolume" -> currentVolume
                "setVolume" -> {
                    currentVolume = args[0] as Float
                    volumeHistory.add(currentVolume)
                    null
                }
                else -> defaultReturn(method.returnType)
            }
        } as Player

        private fun defaultReturn(type: Class<*>): Any? = when (type) {
            Boolean::class.javaPrimitiveType -> false
            Int::class.javaPrimitiveType -> 0
            Long::class.javaPrimitiveType -> 0L
            Float::class.javaPrimitiveType -> 0f
            Double::class.javaPrimitiveType -> 0.0
            else -> null
        }

        fun dispatchSeekDiscontinuity() {
            val pos = Player.PositionInfo(null, 0, null, null, 0, 0L, 0L, -1, -1)
            listeners.forEach {
                it.onPositionDiscontinuity(pos, pos, Player.DISCONTINUITY_REASON_SEEK)
            }
        }

        fun dispatchMediaItemTransition(reason: Int = Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
            listeners.forEach { it.onMediaItemTransition(null, reason) }
        }

        fun dispatchPlayWhenReady(playWhenReady: Boolean, reason: Int) {
            playWhenReadyState = playWhenReady
            listeners.forEach { it.onPlayWhenReadyChanged(playWhenReady, reason) }
        }

        fun dispatchIsPlaying(isPlaying: Boolean) {
            isPlayingState = isPlaying
            listeners.forEach { it.onIsPlayingChanged(isPlaying) }
        }
    }

    private suspend fun awaitFadeComplete(manager: FadeManager) {
        withTimeout(2.seconds) {
            while (manager.isFading) {
                delay(10.milliseconds)
            }
        }
    }

    @Test
    fun seekWhilePlaying_neverFadesEvenWhenBufferingTogglesIsPlaying() {
        runBlocking {
            val harness = FakePlayerHarness().apply {
                isPlayingState = true
                playWhenReadyState = true
                currentPositionMs = 30_000L
                currentVolume = 0.8f
            }
            val manager = FadeManager(
                player = harness.player,
                scope = this,
                isPauseFadeEnabled = { true },
                getTargetVolume = { 0.8f },
                fadeDurationMs = 150L
            )

            // Simulate seek: seek requested -> discontinuity -> brief buffering -> resumes playing
            manager.onSeekRequested()
            harness.dispatchSeekDiscontinuity()
            harness.dispatchIsPlaying(false)
            harness.dispatchIsPlaying(true)
            delay(80.milliseconds)

            assertFalse(manager.isFading)
            assertEquals(0.8f, harness.currentVolume, 0.001f)
            assertTrue(
                "Volume must never drop during seek, history=${harness.volumeHistory}",
                harness.volumeHistory.none { it < 0.79f }
            )

            manager.release()
        }
    }

    @Test
    fun resumeFromPause_fadesInFromZeroToTargetVolume() {
        runBlocking {
            val harness = FakePlayerHarness().apply {
                isPlayingState = false
                playWhenReadyState = false
                currentPositionMs = 45_000L
                currentVolume = 0.9f
            }
            val manager = FadeManager(
                player = harness.player,
                scope = this,
                isPauseFadeEnabled = { true },
                getTargetVolume = { 0.9f },
                fadeDurationMs = 150L
            )

            manager.prepareFadeInBeforePlay()
            assertEquals(0f, harness.currentVolume, 0.001f)
            assertTrue(manager.isFading)

            harness.dispatchPlayWhenReady(true, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            harness.dispatchIsPlaying(true)

            awaitFadeComplete(manager)
            assertFalse(manager.isFading)
            assertEquals(0.9f, harness.currentVolume, 0.001f)
            assertTrue(
                "Expected smooth intermediate volume steps during resume fade-in, history=${harness.volumeHistory}",
                harness.volumeHistory.any { it in 0.05f..0.85f }
            )

            manager.release()
        }
    }

    @Test
    fun resumeViaPlayWhenReadyCallbackOnly_fadesInSmoothly() {
        runBlocking {
            val harness = FakePlayerHarness().apply {
                isPlayingState = false
                playWhenReadyState = false
                currentPositionMs = 20_000L
                currentVolume = 1.0f
            }
            val manager = FadeManager(
                player = harness.player,
                scope = this,
                isPauseFadeEnabled = { true },
                getTargetVolume = { 1.0f },
                fadeDurationMs = 150L
            )

            // Simulates CastPlayer/MediaSession calling setPlayWhenReady(true) directly
            harness.dispatchPlayWhenReady(true, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            assertEquals(0f, harness.currentVolume, 0.001f)

            harness.dispatchIsPlaying(true)
            awaitFadeComplete(manager)

            assertFalse(manager.isFading)
            assertEquals(1.0f, harness.currentVolume, 0.001f)
            assertTrue(
                "Expected smooth intermediate volume steps, history=${harness.volumeHistory}",
                harness.volumeHistory.any { it in 0.05f..0.95f }
            )

            manager.release()
        }
    }

    @Test
    fun startingNewSongFromBeginning_doesNotFadeIn_butSubsequentResumeDoes() {
        runBlocking {
            val harness = FakePlayerHarness().apply {
                isPlayingState = false
                playWhenReadyState = false
                currentPositionMs = 45_000L
                currentVolume = 0.9f
            }
            val manager = FadeManager(
                player = harness.player,
                scope = this,
                isPauseFadeEnabled = { true },
                getTargetVolume = { 0.9f },
                fadeDurationMs = 150L
            )

            // User selects a new song while paused (position resets to 0)
            harness.currentPositionMs = 0L
            harness.dispatchMediaItemTransition(Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED)

            manager.prepareFadeInBeforePlay()
            harness.dispatchPlayWhenReady(true, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            harness.dispatchIsPlaying(true)
            delay(80.milliseconds)

            assertFalse("Starting a new song must not trigger fade-in", manager.isFading)
            assertEquals(0.9f, harness.currentVolume, 0.001f)
            assertTrue(
                "Volume must not drop when starting a new song, history=${harness.volumeHistory}",
                harness.volumeHistory.none { it < 0.89f }
            )

            // Later, user pauses mid-song and resumes: pause fade-in should still work
            harness.currentPositionMs = 12_000L
            harness.dispatchPlayWhenReady(false, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            harness.dispatchIsPlaying(false)
            harness.volumeHistory.clear()

            manager.prepareFadeInBeforePlay()
            assertEquals(0f, harness.currentVolume, 0.001f)
            harness.dispatchPlayWhenReady(true, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            harness.dispatchIsPlaying(true)
            awaitFadeComplete(manager)

            assertEquals(0.9f, harness.currentVolume, 0.001f)
            assertTrue(
                "Expected fade-in after pausing mid-song, history=${harness.volumeHistory}",
                harness.volumeHistory.any { it in 0.05f..0.85f }
            )

            manager.release()
        }
    }

    @Test
    fun skippingToNewSongWhilePaused_evenWithPrePlaySeek_doesNotFadeIn() {
        runBlocking {
            val harness = FakePlayerHarness().apply {
                isPlayingState = false
                playWhenReadyState = false
                currentPositionMs = 30_000L
                currentVolume = 1.0f
            }
            val manager = FadeManager(
                player = harness.player,
                scope = this,
                isPauseFadeEnabled = { true },
                getTargetVolume = { 1.0f },
                fadeDurationMs = 150L
            )

            // User skips to next song while paused; e.g. alwaysSkipToFirstVocal seeks to 15s before play
            harness.currentPositionMs = 0L
            harness.dispatchMediaItemTransition(Player.MEDIA_ITEM_TRANSITION_REASON_SEEK)
            harness.currentPositionMs = 15_000L
            harness.dispatchSeekDiscontinuity()

            manager.prepareFadeInBeforePlay()
            harness.dispatchPlayWhenReady(true, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            harness.dispatchIsPlaying(true)
            delay(80.milliseconds)

            assertFalse(manager.isFading)
            assertEquals(1.0f, harness.currentVolume, 0.001f)
            assertTrue(
                "Volume must stay at target when starting a newly selected track, history=${harness.volumeHistory}",
                harness.volumeHistory.none { it < 0.99f }
            )

            manager.release()
        }
    }

    @Test
    fun playingFromEndedState_doesNotFadeIn() {
        runBlocking {
            val harness = FakePlayerHarness().apply {
                isPlayingState = false
                playWhenReadyState = false
                playbackStateValue = Player.STATE_ENDED
                currentPositionMs = 180_000L
                currentVolume = 1.0f
            }
            val manager = FadeManager(
                player = harness.player,
                scope = this,
                isPauseFadeEnabled = { true },
                getTargetVolume = { 1.0f },
                fadeDurationMs = 150L
            )

            manager.prepareFadeInBeforePlay()
            harness.dispatchPlayWhenReady(true, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            harness.playbackStateValue = Player.STATE_READY
            harness.currentPositionMs = 0L
            harness.dispatchIsPlaying(true)
            delay(80.milliseconds)

            assertFalse(manager.isFading)
            assertEquals(1.0f, harness.currentVolume, 0.001f)
            assertTrue(harness.volumeHistory.none { it < 0.99f })

            manager.release()
        }
    }

    @Test
    fun restoredPausedTrackMidSong_stillFadesInOnResume() {
        runBlocking {
            val harness = FakePlayerHarness().apply {
                isPlayingState = false
                playWhenReadyState = false
                currentPositionMs = 0L
                currentVolume = 0.85f
            }
            val manager = FadeManager(
                player = harness.player,
                scope = this,
                isPauseFadeEnabled = { true },
                getTargetVolume = { 0.85f },
                fadeDurationMs = 150L
            )

            // PersistentStorage restores a previously paused song at 1:30
            harness.currentPositionMs = 90_000L
            harness.dispatchMediaItemTransition(Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED)

            manager.prepareFadeInBeforePlay()
            assertEquals(0f, harness.currentVolume, 0.001f)
            harness.dispatchPlayWhenReady(true, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            harness.dispatchIsPlaying(true)
            awaitFadeComplete(manager)

            assertFalse(manager.isFading)
            assertEquals(0.85f, harness.currentVolume, 0.001f)
            assertTrue(harness.volumeHistory.any { it in 0.05f..0.80f })

            manager.release()
        }
    }

    @Test
    fun seekDuringActiveFadeIn_cancelsFadeAndRestoresFullVolumeImmediately() {
        runBlocking {
            val harness = FakePlayerHarness().apply {
                isPlayingState = false
                playWhenReadyState = false
                currentPositionMs = 45_000L
                currentVolume = 1.0f
            }
            val manager = FadeManager(
                player = harness.player,
                scope = this,
                isPauseFadeEnabled = { true },
                getTargetVolume = { 1.0f },
                fadeDurationMs = 300L
            )

            manager.prepareFadeInBeforePlay()
            harness.dispatchPlayWhenReady(true, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            harness.dispatchIsPlaying(true)
            delay(40.milliseconds)
            assertTrue(manager.isFading)

            // User drags seekbar mid-fade
            manager.onSeekRequested()
            harness.dispatchSeekDiscontinuity()
            harness.dispatchIsPlaying(false)
            harness.dispatchIsPlaying(true)
            delay(80.milliseconds)

            assertFalse(manager.isFading)
            assertEquals(1.0f, harness.currentVolume, 0.001f)

            manager.release()
        }
    }

    @Test
    fun resumeDuringFadeOut_reversesSmoothlyWithoutMuting() {
        runBlocking {
            val harness = FakePlayerHarness().apply {
                isPlayingState = true
                playWhenReadyState = true
                currentPositionMs = 25_000L
                currentVolume = 1.0f
            }
            val manager = FadeManager(
                player = harness.player,
                scope = this,
                isPauseFadeEnabled = { true },
                getTargetVolume = { 1.0f },
                fadeDurationMs = 300L
            )

            var pauseCalled = false
            manager.fadeAndPause { pauseCalled = true }
            delay(60.milliseconds)
            assertTrue(manager.isFadingOut)

            // User hits play again before fade-out finishes
            manager.prepareFadeInBeforePlay()
            awaitFadeComplete(manager)

            assertFalse("Pause must not run after fade-out was cancelled", pauseCalled)
            assertFalse(manager.isFading)
            assertEquals(1.0f, harness.currentVolume, 0.001f)

            manager.release()
        }
    }

    @Test
    fun trackTransitionDuringFadeOut_stillCompletesPendingPauseAndRestoresVolume() {
        runBlocking {
            val harness = FakePlayerHarness().apply {
                isPlayingState = true
                playWhenReadyState = true
                currentPositionMs = 179_500L
                currentVolume = 0.85f
            }
            val manager = FadeManager(
                player = harness.player,
                scope = this,
                isPauseFadeEnabled = { true },
                getTargetVolume = { 0.85f },
                fadeDurationMs = 300L
            )

            var pauseCount = 0
            manager.fadeAndPause {
                pauseCount++
                harness.playWhenReadyState = false
                harness.isPlayingState = false
            }
            delay(50.milliseconds)
            assertTrue(manager.isFadingOut)

            // Song ends and auto-transitions while pause fade-out is still running
            harness.currentPositionMs = 0L
            harness.dispatchMediaItemTransition(Player.MEDIA_ITEM_TRANSITION_REASON_AUTO)
            delay(80.milliseconds)

            assertEquals("Pending pause must still execute once", 1, pauseCount)
            assertFalse(manager.isFading)
            assertEquals(0.85f, harness.currentVolume, 0.001f)

            manager.release()
        }
    }

    @Test
    fun seekDuringFadeOut_stillCompletesPendingPauseAndRestoresVolume() {
        runBlocking {
            val harness = FakePlayerHarness().apply {
                isPlayingState = true
                playWhenReadyState = true
                currentPositionMs = 50_000L
                currentVolume = 1.0f
            }
            val manager = FadeManager(
                player = harness.player,
                scope = this,
                isPauseFadeEnabled = { true },
                getTargetVolume = { 1.0f },
                fadeDurationMs = 300L
            )

            var pauseCount = 0
            manager.fadeAndPause {
                pauseCount++
                harness.playWhenReadyState = false
                harness.isPlayingState = false
            }
            delay(50.milliseconds)
            assertTrue(manager.isFadingOut)

            // User scrubs seekbar during pause fade-out
            manager.onSeekRequested()
            harness.dispatchSeekDiscontinuity()
            delay(80.milliseconds)

            assertEquals("Pending pause must still execute once", 1, pauseCount)
            assertFalse(manager.isFading)
            assertEquals(1.0f, harness.currentVolume, 0.001f)

            manager.release()
        }
    }
}
