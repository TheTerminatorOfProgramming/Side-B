/*
 * Copyright (c) 2026 AudioDeck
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

package com.ttop.audiodeck.ui.component

import android.content.Context
import android.media.AudioManager
import android.view.KeyEvent
import androidx.core.content.getSystemService

enum class KeyboardAction {
    TogglePlayPause,
    NextTrack,
    PreviousTrack,
    SeekForward,
    SeekBackward,
    ToggleMute,
    ToggleShuffle,
    CycleRepeat,
    OpenSearch,
    OpenQueue,
    OpenEqualizer,
    OpenDashboard,
    ToggleAbLoop,
    CollapseOrBack
}

/**
 * Pure hardware keyboard shortcut resolver for Desktop, Chromebook, and Tablet keyboards.
 * Automatically ignores unmodified letter/space keys while a text input field has focus.
 */
object KeyboardShortcutHandler {

    fun resolve(
        keyCode: Int,
        isCtrlPressed: Boolean,
        isAltPressed: Boolean,
        isShiftPressed: Boolean,
        isTextInputFocused: Boolean
    ): KeyboardAction? {
        if (isAltPressed) return null

        if (keyCode == KeyEvent.KEYCODE_ESCAPE) {
            return KeyboardAction.CollapseOrBack
        }

        if (isCtrlPressed) {
            return when (keyCode) {
                KeyEvent.KEYCODE_F -> KeyboardAction.OpenSearch
                KeyEvent.KEYCODE_DPAD_RIGHT -> if (!isTextInputFocused) KeyboardAction.NextTrack else null
                KeyEvent.KEYCODE_DPAD_LEFT -> if (!isTextInputFocused) KeyboardAction.PreviousTrack else null
                else -> null
            }
        }

        if (isTextInputFocused || isShiftPressed) return null

        return when (keyCode) {
            KeyEvent.KEYCODE_SPACE,
            KeyEvent.KEYCODE_K -> KeyboardAction.TogglePlayPause

            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_L -> KeyboardAction.SeekForward

            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_J -> KeyboardAction.SeekBackward

            KeyEvent.KEYCODE_N -> KeyboardAction.NextTrack
            KeyEvent.KEYCODE_P -> KeyboardAction.PreviousTrack
            KeyEvent.KEYCODE_M -> KeyboardAction.ToggleMute
            KeyEvent.KEYCODE_S -> KeyboardAction.ToggleShuffle
            KeyEvent.KEYCODE_R -> KeyboardAction.CycleRepeat
            KeyEvent.KEYCODE_SLASH -> KeyboardAction.OpenSearch
            KeyEvent.KEYCODE_Q -> KeyboardAction.OpenQueue
            KeyEvent.KEYCODE_E -> KeyboardAction.OpenEqualizer
            KeyEvent.KEYCODE_D -> KeyboardAction.OpenDashboard
            KeyEvent.KEYCODE_A -> KeyboardAction.ToggleAbLoop
            else -> null
        }
    }

    fun resolveFromEvent(event: KeyEvent, isTextInputFocused: Boolean): KeyboardAction? {
        if (event.repeatCount > 0) return null
        return resolve(
            keyCode = event.keyCode,
            isCtrlPressed = event.isCtrlPressed,
            isAltPressed = event.isAltPressed,
            isShiftPressed = event.isShiftPressed,
            isTextInputFocused = isTextInputFocused
        )
    }

    fun toggleSystemMute(context: Context) {
        context.getSystemService<AudioManager>()?.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_TOGGLE_MUTE,
            AudioManager.FLAG_SHOW_UI
        )
    }
}
