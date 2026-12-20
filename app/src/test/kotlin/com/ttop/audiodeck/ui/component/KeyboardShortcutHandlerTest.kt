package com.ttop.audiodeck.ui.component

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KeyboardShortcutHandlerTest {

    @Test
    fun `maps playback and navigation shortcuts when text input is not focused`() {
        assertEquals(
            KeyboardAction.TogglePlayPause,
            KeyboardShortcutHandler.resolve(KeyEvent.KEYCODE_SPACE, false, false, false, false)
        )
        assertEquals(
            KeyboardAction.TogglePlayPause,
            KeyboardShortcutHandler.resolve(KeyEvent.KEYCODE_K, false, false, false, false)
        )
        assertEquals(
            KeyboardAction.SeekForward,
            KeyboardShortcutHandler.resolve(KeyEvent.KEYCODE_DPAD_RIGHT, false, false, false, false)
        )
        assertEquals(
            KeyboardAction.SeekBackward,
            KeyboardShortcutHandler.resolve(KeyEvent.KEYCODE_DPAD_LEFT, false, false, false, false)
        )
        assertEquals(
            KeyboardAction.NextTrack,
            KeyboardShortcutHandler.resolve(KeyEvent.KEYCODE_DPAD_RIGHT, true, false, false, false)
        )
        assertEquals(
            KeyboardAction.PreviousTrack,
            KeyboardShortcutHandler.resolve(KeyEvent.KEYCODE_DPAD_LEFT, true, false, false, false)
        )
        assertEquals(
            KeyboardAction.ToggleMute,
            KeyboardShortcutHandler.resolve(KeyEvent.KEYCODE_M, false, false, false, false)
        )
        assertEquals(
            KeyboardAction.ToggleShuffle,
            KeyboardShortcutHandler.resolve(KeyEvent.KEYCODE_S, false, false, false, false)
        )
        assertEquals(
            KeyboardAction.CycleRepeat,
            KeyboardShortcutHandler.resolve(KeyEvent.KEYCODE_R, false, false, false, false)
        )
        assertEquals(
            KeyboardAction.OpenSearch,
            KeyboardShortcutHandler.resolve(KeyEvent.KEYCODE_F, true, false, false, false)
        )
        assertEquals(
            KeyboardAction.OpenDashboard,
            KeyboardShortcutHandler.resolve(KeyEvent.KEYCODE_D, false, false, false, false)
        )
        assertEquals(
            KeyboardAction.ToggleAbLoop,
            KeyboardShortcutHandler.resolve(KeyEvent.KEYCODE_A, false, false, false, false)
        )
    }

    @Test
    fun `ignores typing keys when text field is focused except Ctrl+F and Escape`() {
        assertNull(KeyboardShortcutHandler.resolve(KeyEvent.KEYCODE_SPACE, false, false, false, true))
        assertNull(KeyboardShortcutHandler.resolve(KeyEvent.KEYCODE_K, false, false, false, true))
        assertNull(KeyboardShortcutHandler.resolve(KeyEvent.KEYCODE_DPAD_LEFT, false, false, false, true))
        assertEquals(
            KeyboardAction.OpenSearch,
            KeyboardShortcutHandler.resolve(KeyEvent.KEYCODE_F, true, false, false, true)
        )
        assertEquals(
            KeyboardAction.CollapseOrBack,
            KeyboardShortcutHandler.resolve(KeyEvent.KEYCODE_ESCAPE, false, false, false, true)
        )
    }
}
