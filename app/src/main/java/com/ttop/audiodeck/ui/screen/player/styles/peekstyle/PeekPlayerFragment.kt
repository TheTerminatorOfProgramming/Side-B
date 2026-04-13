/*
 * Copyright (c) 2024 Christians Martínez Alvarado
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

package com.ttop.audiodeck.ui.screen.player.styles.peekstyle

import android.animation.AnimatorSet
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.ImageView
import androidx.appcompat.widget.Toolbar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsCompat.Type
import androidx.core.view.updatePadding
import com.ttop.audiodeck.R
import com.ttop.audiodeck.databinding.FragmentPeekPlayerBinding
import com.ttop.audiodeck.extensions.whichFragment
import com.ttop.audiodeck.core.model.action.NowPlayingAction
import com.ttop.audiodeck.core.model.theme.NowPlayingScreen
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.core.model.player.PlayerColorSchemeMode
import com.ttop.audiodeck.core.model.player.PlayerTintTarget
import com.ttop.audiodeck.ui.component.base.AbsPlayerControlsFragment
import com.ttop.audiodeck.ui.component.base.AbsPlayerFragment
import com.ttop.audiodeck.core.model.player.surfaceTintTarget
import com.ttop.audiodeck.core.model.player.tintTarget
import com.ttop.audiodeck.extensions.launchAndRepeatWithViewLifecycle
import com.ttop.audiodeck.util.Preferences

/**
 * @author Christians M. A. (mardous)
 */
class PeekPlayerFragment : AbsPlayerFragment(R.layout.fragment_peek_player) {

    private var _binding: FragmentPeekPlayerBinding? = null
    private val binding get() = _binding!!

    private lateinit var controlsFragment: PeekPlayerControlsFragment

    override val playerControlsFragment: AbsPlayerControlsFragment
        get() = controlsFragment

    override val colorSchemeMode: PlayerColorSchemeMode
        get() = Preferences.getNowPlayingColorSchemeMode(NowPlayingScreen.Peek)

    override val playerToolbar: Toolbar
        get() = binding.playerToolbar

    override val blurView: ImageView
        get() = binding.blur

    override val shadowView: ImageView
        get() = binding.shadow

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentPeekPlayerBinding.bind(view)
        setupToolbar()
        inflateMenuInView(playerToolbar)
        ViewCompat.setOnApplyWindowInsetsListener(view) { v: View, insets: WindowInsetsCompat ->
            val navigationBar = insets.getInsets(Type.systemBars())
            v.updatePadding(bottom = navigationBar.bottom)
            val displayCutout = insets.getInsets(Type.displayCutout())
            v.updatePadding(left = displayCutout.left, right = displayCutout.right)
            insets
        }

        viewLifecycleOwner.launchAndRepeatWithViewLifecycle {
            playerViewModel.colorSchemeFlow.collect { scheme ->
                playerToolbar.menu.findItem(R.id.action_favorite).iconTintList = ColorStateList.valueOf(scheme.toolbarColor)
            }
        }
    }

    private fun setupToolbar() {
        playerToolbar.setNavigationOnClickListener {
            onQuickActionEvent(NowPlayingAction.SoundSettings)
        }
    }

    override fun onMenuInflated(menu: Menu) {
        super.onMenuInflated(menu)
        menu.setShowAsAction(R.id.action_favorite, MenuItem.SHOW_AS_ACTION_ALWAYS)
        menu.setShowAsAction(R.id.action_sleep_timer, MenuItem.SHOW_AS_ACTION_ALWAYS)
        menu.setShowAsAction(R.id.action_equalizer, MenuItem.SHOW_AS_ACTION_ALWAYS)

        if (Preferences.coverDoubleTapAction == NowPlayingAction.SleepTimer) {
            playerToolbar.menu.findItem(R.id.action_sleep_timer).isVisible = false

            playerToolbar.menu.findItem(R.id.action_favorite).isVisible = true
            playerToolbar.menu.findItem(R.id.action_add_to_playlist).isVisible = true
            playerToolbar.menu.findItem(R.id.action_tag_editor).isVisible = true
            playerToolbar.menu.findItem(R.id.action_web_search).isVisible = true
        }

        if (Preferences.coverDoubleTapAction == NowPlayingAction.ToggleFavoriteState) {
            playerToolbar.menu.findItem(R.id.action_favorite).isVisible = false

            playerToolbar.menu.findItem(R.id.action_sleep_timer).isVisible = true
            playerToolbar.menu.findItem(R.id.action_add_to_playlist).isVisible = true
            playerToolbar.menu.findItem(R.id.action_tag_editor).isVisible = true
            playerToolbar.menu.findItem(R.id.action_web_search).isVisible = true
        }

        if (Preferences.coverDoubleTapAction == NowPlayingAction.AddToPlaylist) {
            playerToolbar.menu.findItem(R.id.action_add_to_playlist).isVisible = false

            playerToolbar.menu.findItem(R.id.action_sleep_timer).isVisible = true
            playerToolbar.menu.findItem(R.id.action_favorite).isVisible = true
            playerToolbar.menu.findItem(R.id.action_tag_editor).isVisible = true
            playerToolbar.menu.findItem(R.id.action_web_search).isVisible = true
        }

        if (Preferences.coverDoubleTapAction == NowPlayingAction.TagEditor) {
            playerToolbar.menu.findItem(R.id.action_tag_editor).isVisible = false

            playerToolbar.menu.findItem(R.id.action_sleep_timer).isVisible = true
            playerToolbar.menu.findItem(R.id.action_add_to_playlist).isVisible = true
            playerToolbar.menu.findItem(R.id.action_favorite).isVisible = true
            playerToolbar.menu.findItem(R.id.action_web_search).isVisible = true
        }

        if (Preferences.coverDoubleTapAction == NowPlayingAction.WebSearch) {
            playerToolbar.menu.findItem(R.id.action_web_search).isVisible = false

            playerToolbar.menu.findItem(R.id.action_sleep_timer).isVisible = true
            playerToolbar.menu.findItem(R.id.action_add_to_playlist).isVisible = true
            playerToolbar.menu.findItem(R.id.action_favorite).isVisible = true
            playerToolbar.menu.findItem(R.id.action_tag_editor).isVisible = true
        }
    }

    override fun onCreateChildFragments() {
        super.onCreateChildFragments()
        controlsFragment = whichFragment(R.id.playbackControlsFragment)
    }

    override fun getTintTargets(scheme: PlayerColorScheme): List<PlayerTintTarget> {
        val oldPrimaryControlColor = scheme.primaryControlColor
        return mutableListOf(
            binding.root.surfaceTintTarget(scheme.surfaceColor),
            binding.playerToolbar.tintTarget(oldPrimaryControlColor, scheme.toolbarColor),
        ).also {
            it.addAll(playerControlsFragment.getTintTargets(scheme))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onLyricsVisibilityChange(animatorSet: AnimatorSet, lyricsVisible: Boolean) {
    }
}