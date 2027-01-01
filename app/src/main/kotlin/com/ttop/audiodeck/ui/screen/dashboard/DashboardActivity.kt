/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ttop.audiodeck.ui.screen.dashboard

import android.app.NotificationManager
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.EditText
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.getSystemService
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.session.MediaController
import com.ttop.audiodeck.MediaControllerOwner
import com.ttop.audiodeck.extensions.isDeviceFoldable
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.playback.SleepTimer
import com.ttop.audiodeck.ui.component.KeyboardAction
import com.ttop.audiodeck.ui.component.KeyboardShortcutHandler
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.theme.SideBTheme
import com.ttop.audiodeck.util.Preferences
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel

class DashboardActivity : ComponentActivity(), MediaController.Listener {

    companion object {
        const val EXTRA_DASHBOARD_MODE = "extra_dashboard_mode"
    }

    private val playerViewModel: PlayerViewModel by viewModel()
    private val lyricsViewModel: LyricsViewModel by viewModel()
    private val sleepTimer: SleepTimer by inject()
    private lateinit var mediaControllerOwner: MediaControllerOwner

    private var dashboardMode by mutableStateOf(DashboardMode.Car)
    private var keepScreenAwake by mutableStateOf(true)
    private var deskNightDim by mutableStateOf(false)
    private var deskShowLyrics by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val initialMode = DashboardMode.fromPrefValue(
            intent?.getStringExtra(EXTRA_DASHBOARD_MODE) ?: Preferences.dashboardMode
        )
        dashboardMode = initialMode
        keepScreenAwake = Preferences.dashboardKeepAwake
        deskNightDim = Preferences.dashboardDeskNightDim
        deskShowLyrics = Preferences.dashboardDeskShowLyrics

        applyOrientationForMode(dashboardMode)
        super.onCreate(savedInstanceState)
        getSystemService<NotificationManager>()?.cancel(4100)

        applyKeepScreenAwake(keepScreenAwake)
        applyBrightnessForMode(dashboardMode, deskNightDim)

        hideSystemBars()
        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { _, insets ->
            hideSystemBars()
            insets
        }

        setContent {
            SideBTheme {
                DashboardScreen(
                    playerViewModel = playerViewModel,
                    lyricsViewModel = lyricsViewModel,
                    sleepTimer = sleepTimer,
                    dashboardMode = dashboardMode,
                    onSelectMode = { mode ->
                        if (dashboardMode != mode) {
                            dashboardMode = mode
                            Preferences.dashboardMode = mode.prefValue
                            applyOrientationForMode(mode)
                            applyBrightnessForMode(mode, deskNightDim)
                        }
                    },
                    keepScreenAwake = keepScreenAwake,
                    onToggleKeepScreenAwake = {
                        keepScreenAwake = !keepScreenAwake
                        Preferences.dashboardKeepAwake = keepScreenAwake
                        applyKeepScreenAwake(keepScreenAwake)
                    },
                    deskNightDim = deskNightDim,
                    onToggleDeskNightDim = {
                        deskNightDim = !deskNightDim
                        Preferences.dashboardDeskNightDim = deskNightDim
                        applyBrightnessForMode(dashboardMode, deskNightDim)
                    },
                    deskShowLyrics = deskShowLyrics,
                    onToggleDeskShowLyrics = {
                        deskShowLyrics = !deskShowLyrics
                        Preferences.dashboardDeskShowLyrics = deskShowLyrics
                    },
                    onExit = { finish() }
                )
            }
        }

        mediaControllerOwner = MediaControllerOwner(this, listener = this)
        mediaControllerOwner.attachTo(this)

        launchAndRepeatWithViewLifecycle {
            mediaControllerOwner.isConnected.collect { isConnected ->
                if (isConnected.getContentIfNotConsumed() == true) {
                    mediaControllerOwner.get()?.let { controller ->
                        mediaControllerOwner.addPlayerListener(playerViewModel, lifecycle)
                        playerViewModel.setMediaController(controller)
                    }
                }
            }
        }
    }

    override fun onDisconnected(controller: MediaController) {
        playerViewModel.setMediaController(null)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val requestedMode = intent.getStringExtra(EXTRA_DASHBOARD_MODE)
        if (requestedMode != null) {
            val mode = DashboardMode.fromPrefValue(requestedMode)
            dashboardMode = mode
            Preferences.dashboardMode = mode.prefValue
            applyOrientationForMode(mode)
            applyBrightnessForMode(mode, deskNightDim)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBars()
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (event != null) {
            val action = KeyboardShortcutHandler.resolveFromEvent(event, currentFocus is EditText)
            if (action != null) {
                when (action) {
                    KeyboardAction.TogglePlayPause -> {
                        playerViewModel.togglePlayPause()
                        return true
                    }
                    KeyboardAction.NextTrack -> {
                        playerViewModel.seekToNext()
                        return true
                    }
                    KeyboardAction.PreviousTrack -> {
                        playerViewModel.seekToPrevious()
                        return true
                    }
                    KeyboardAction.SeekForward -> {
                        val target = (playerViewModel.progress.coerceAtLeast(0L) + 10_000L)
                            .coerceAtMost(playerViewModel.duration.coerceAtLeast(0L))
                        playerViewModel.seekTo(target)
                        return true
                    }
                    KeyboardAction.SeekBackward -> {
                        val target = (playerViewModel.progress.coerceAtLeast(0L) - 10_000L)
                            .coerceAtLeast(0L)
                        playerViewModel.seekTo(target)
                        return true
                    }
                    KeyboardAction.ToggleMute -> {
                        KeyboardShortcutHandler.toggleSystemMute(this)
                        return true
                    }
                    KeyboardAction.ToggleShuffle -> {
                        playerViewModel.toggleShuffleMode()
                        return true
                    }
                    KeyboardAction.CycleRepeat -> {
                        playerViewModel.cycleRepeatMode()
                        return true
                    }
                    KeyboardAction.ToggleAbLoop -> {
                        playerViewModel.toggleAbLoopPoint()
                        return true
                    }
                    KeyboardAction.CollapseOrBack -> {
                        finish()
                        return true
                    }
                    else -> Unit
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun applyOrientationForMode(mode: DashboardMode) {
        requestedOrientation = when {
            mode == DashboardMode.Desk || resources.isTablet || isDeviceFoldable() -> {
                ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
            }
            else -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    private fun applyKeepScreenAwake(enabled: Boolean) {
        if (enabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun applyBrightnessForMode(mode: DashboardMode, nightDim: Boolean) {
        val attrs = window.attributes
        val targetBrightness = if (mode == DashboardMode.Desk && nightDim) {
            0.08f
        } else {
            WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
        if (attrs.screenBrightness != targetBrightness) {
            attrs.screenBrightness = targetBrightness
            window.attributes = attrs
        }
    }

    fun hideSystemBars() {
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.systemBars())
    }
}
