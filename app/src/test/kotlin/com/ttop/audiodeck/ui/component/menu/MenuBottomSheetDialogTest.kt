package com.ttop.audiodeck.ui.component.menu

import com.ttop.audiodeck.R
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MenuBottomSheetDialogTest {

    @Test
    fun shouldDismissOnClick_dismissesNavigationAndDialogActions() {
        assertTrue(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_search))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_go_to_album))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_go_to_artist))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_go_to_genre))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_equalizer))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_tag_editor))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_sleep_timer))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_style))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_use_album_art_colors))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_add_to_playlist))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_details))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_delete_playlist))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_shuffle_advanced))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_artist_separators))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_artist_split_whitelist))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_smart_playlists))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_new_playlist))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_import_playlist))
        assertTrue(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_remove_from_playlist))
    }

    @Test
    fun shouldDismissOnClick_keepsInPlaceTopLevelAndSubmenuActionsOpen() {
        assertFalse(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_favorite))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_ignore_articles))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_ab_loop))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_lyrics_over_album_art))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_show_trivia_button))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_skip_to_first_vocal))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_play_next))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_add_to_playing_queue))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_always_show_queue))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_queue_header_at_bottom))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_play_on_queue_selection))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_side_queue_on_top))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_side_queue_on_right))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_side_queue_on_bottom))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_side_queue_on_left))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_grid_size_3))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_sort_order_name))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_sort_order_descending))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_split_multi_artists))
        assertFalse(MenuBottomSheetDialog.shouldDismissOnClick(R.id.action_shuffle))
    }
}
