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

package com.ttop.audiodeck.ui.fragments.player.styles.defaultstyle

import android.os.Bundle
import android.view.Menu
import android.view.View
import androidx.appcompat.widget.Toolbar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsCompat.Type
import androidx.core.view.updatePadding
import com.ttop.audiodeck.R
import com.ttop.audiodeck.databinding.FragmentDefaultPlayerBinding
import com.ttop.audiodeck.extensions.whichFragment
import com.ttop.audiodeck.model.NowPlayingAction
import com.ttop.audiodeck.model.theme.NowPlayingScreen
import com.ttop.audiodeck.ui.fragments.player.PlayerColorScheme
import com.ttop.audiodeck.ui.fragments.player.PlayerColorSchemeMode
import com.ttop.audiodeck.ui.fragments.player.PlayerTintTarget
import com.ttop.audiodeck.ui.fragments.player.base.AbsPlayerControlsFragment
import com.ttop.audiodeck.ui.fragments.player.base.AbsPlayerFragment
import com.ttop.audiodeck.ui.fragments.player.surfaceTintTarget
import com.ttop.audiodeck.ui.fragments.player.tintTarget
import com.ttop.audiodeck.util.Preferences

/**
 * @author Christians M. A. (mardous)
 */
class DefaultPlayerFragment : AbsPlayerFragment(R.layout.fragment_default_player) {

    private var _binding: FragmentDefaultPlayerBinding? = null
    private val binding get() = _binding!!

    private lateinit var controlsFragment: DefaultPlayerControlsFragment

    override val playerControlsFragment: AbsPlayerControlsFragment
        get() = controlsFragment

    override val colorSchemeMode: PlayerColorSchemeMode
        get() = Preferences.getNowPlayingColorSchemeMode(NowPlayingScreen.Default)

    override val playerToolbar: Toolbar
        get() = binding.toolbar

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentDefaultPlayerBinding.bind(view)
        setupToolbar()
        inflateMenuInView(playerToolbar)
        ViewCompat.setOnApplyWindowInsetsListener(view) { v: View, insets: WindowInsetsCompat ->
            val systemBars = insets.getInsets(Type.systemBars())
            v.updatePadding(top = systemBars.top, bottom = systemBars.bottom)
            val displayCutout = insets.getInsets(Type.displayCutout())
            v.updatePadding(left = displayCutout.left, right = displayCutout.right)
            WindowInsetsCompat.CONSUMED
        }
    }

    private fun setupToolbar() {
        playerToolbar.setNavigationOnClickListener {
            onQuickActionEvent(NowPlayingAction.SoundSettings)
        }
    }

    override fun getTintTargets(scheme: PlayerColorScheme): List<PlayerTintTarget> {
        val oldPrimaryControlColor = scheme.primaryControlColor
        return mutableListOf(
            binding.root.surfaceTintTarget(scheme.surfaceColor),
            binding.toolbar.tintTarget(oldPrimaryControlColor, scheme.primaryControlColor)
        ).also {
            it.addAll(playerControlsFragment.getTintTargets(scheme))
        }
    }

    override fun onMenuInflated(menu: Menu) {
        super.onMenuInflated(menu)
        menu.setShowAsAction(R.id.action_favorite)
        menu.setShowAsAction(R.id.action_show_lyrics)
        menu.setShowAsAction(R.id.action_sleep_timer)

        menu.removeItem(R.id.action_playing_queue)
        menu.removeItem(R.id.action_sound_settings)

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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}