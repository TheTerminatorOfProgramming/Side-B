package com.ttop.audiodeck.ui.component.menu

import com.ttop.audiodeck.R
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MenuBottomSheetDialogTest {

    @Test
    fun shouldDismissOnTopLevelClick_dismissesNavigationAndDialogActions() {
        assertTrue(MenuBottomSheetDialog.shouldDismissOnTopLevelClick(R.id.action_search))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnTopLevelClick(R.id.action_equalizer))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnTopLevelClick(R.id.action_tag_editor))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnTopLevelClick(R.id.action_sleep_timer))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnTopLevelClick(R.id.action_style))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnTopLevelClick(R.id.action_use_album_art_colors))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnTopLevelClick(R.id.action_add_to_playlist))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnTopLevelClick(R.id.action_details))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnTopLevelClick(R.id.action_delete_playlist))
    }

    @Test
    fun shouldDismissOnTopLevelClick_keepsInPlaceToggleAndQueueActionsOpen() {
        assertFalse(MenuBottomSheetDialog.shouldDismissOnTopLevelClick(R.id.action_favorite))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnTopLevelClick(R.id.action_ab_loop))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnTopLevelClick(R.id.action_lyrics_over_album_art))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnTopLevelClick(R.id.action_show_trivia_button))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnTopLevelClick(R.id.action_skip_to_first_vocal))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnTopLevelClick(R.id.action_play_next))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnTopLevelClick(R.id.action_add_to_playing_queue))
    }
}
