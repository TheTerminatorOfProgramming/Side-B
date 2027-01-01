package com.ttop.audiodeck.playback

import com.ttop.audiodeck.ui.dialogs.compose.sleeptimer.SleepTimerMode
import com.ttop.audiodeck.ui.dialogs.compose.sleeptimer.SleepTimerWaitingFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration.Companion.milliseconds

class SleepTimerTest {

    @Test
    fun `time mode fires alarm without UI countdown observers`() = runBlocking {
        val timer = SleepTimer(clock = System::currentTimeMillis, dispatcher = Dispatchers.Default)
        val alarmCount = AtomicInteger(0)
        timer.addFinishListener { alarmCount.incrementAndGet() }

        timer.set(
            millisInFuture = 60L,
            allowPendingQuit = false,
            fadeOut = false,
            fadeDuration = 0L
        )
        assertTrue(timer.isRunning.value)
        assertEquals(SleepTimerMode.Time, timer.activeMode)

        delay(180.milliseconds)

        assertEquals(1, alarmCount.get())
        assertFalse(timer.isRunning.value)
        assertNull(timer.activeMode)
        timer.release()
    }

    @Test
    fun `cancel prevents alarm from firing`() = runBlocking {
        val timer = SleepTimer(clock = System::currentTimeMillis, dispatcher = Dispatchers.Default)
        val alarmCount = AtomicInteger(0)
        timer.addFinishListener { alarmCount.incrementAndGet() }

        timer.set(
            millisInFuture = 60L,
            allowPendingQuit = false,
            fadeOut = false,
            fadeDuration = 0L
        )
        assertTrue(timer.cancel())
        assertFalse(timer.isRunning.value)

        delay(150.milliseconds)

        assertEquals(0, alarmCount.get())
        timer.release()
    }

    @Test
    fun `extend delays alarm deadline`() = runBlocking {
        val timer = SleepTimer(clock = System::currentTimeMillis, dispatcher = Dispatchers.Default)
        val alarmCount = AtomicInteger(0)
        timer.addFinishListener { alarmCount.incrementAndGet() }

        timer.set(
            millisInFuture = 80L,
            allowPendingQuit = false,
            fadeOut = false,
            fadeDuration = 0L
        )
        assertTrue(timer.extend(extraMillis = 160L))

        delay(120.milliseconds)
        assertEquals(0, alarmCount.get())
        assertTrue(timer.isRunning.value)

        delay(220.milliseconds)
        assertEquals(1, alarmCount.get())
        assertFalse(timer.isRunning.value)
        timer.release()
    }

    @Test
    fun `song count mode decrements and triggers on final track`() {
        val timer = SleepTimer(clock = System::currentTimeMillis, dispatcher = Dispatchers.Default)
        val alarmCount = AtomicInteger(0)
        timer.addFinishListener { alarmCount.incrementAndGet() }

        timer.setBySongs(songCount = 2, fadeOut = false, fadeDuration = 0L)
        assertEquals(2, timer.remainingSongs)
        assertEquals(SleepTimerWaitingFor.SongsRemaining(2), timer.waitingFor.value)

        assertFalse(timer.onTrackTransition())
        assertEquals(1, timer.remainingSongs)
        assertEquals(0, alarmCount.get())

        assertTrue(timer.onTrackTransition())
        assertEquals(0, timer.remainingSongs)
        assertEquals(1, alarmCount.get())
        assertFalse(timer.isRunning.value)
        timer.release()
    }

    @Test
    fun `extend from PendingQuit resumes time countdown and fires again`() = runBlocking {
        val timer = SleepTimer(clock = System::currentTimeMillis, dispatcher = Dispatchers.Default)
        val alarmCount = AtomicInteger(0)
        timer.addFinishListener { alarmCount.incrementAndGet() }

        timer.set(
            millisInFuture = 50L,
            allowPendingQuit = true,
            fadeOut = false,
            fadeDuration = 0L,
            shakeToExtend = true
        )

        delay(140.milliseconds)
        assertEquals(1, alarmCount.get())
        assertTrue(timer.isRunning.value)
        assertEquals(SleepTimerWaitingFor.PendingQuit, timer.waitingFor.value)
        assertNull(timer.activeMode)
        assertTrue(timer.shakeToExtendActive.value)

        assertTrue(timer.extend(extraMillis = 120L))
        assertEquals(SleepTimerMode.Time, timer.activeMode)
        assertTrue(timer.waitingFor.value is SleepTimerWaitingFor.Countdown)
        assertTrue(timer.shakeToExtendActive.value)

        delay(220.milliseconds)
        assertEquals(2, alarmCount.get())
        assertEquals(SleepTimerWaitingFor.PendingQuit, timer.waitingFor.value)
        assertTrue(timer.shakeToExtendActive.value)
        timer.release()
    }

    @Test
    fun `shakeToExtendActive disables on alarm when PendingQuit is disabled`() = runBlocking {
        val timer = SleepTimer(clock = System::currentTimeMillis, dispatcher = Dispatchers.Default)

        timer.set(
            millisInFuture = 50L,
            allowPendingQuit = false,
            fadeOut = false,
            fadeDuration = 0L,
            shakeToExtend = true
        )
        assertTrue(timer.shakeToExtendActive.value)

        delay(140.milliseconds)
        assertFalse(timer.isRunning.value)
        assertFalse(timer.shakeToExtendActive.value)
        timer.release()
    }
}
