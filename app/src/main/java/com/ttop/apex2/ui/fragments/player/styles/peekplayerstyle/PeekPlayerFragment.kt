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

package com.ttop.apex2.ui.fragments.player.styles.peekplayerstyle

import android.content.SharedPreferences
import android.os.Bundle
import android.view.Menu
import android.view.View
import androidx.appcompat.widget.Toolbar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsCompat.Type
import androidx.core.view.updatePadding
import com.ttop.apex2.R
import com.ttop.apex2.databinding.FragmentPeekPlayerBinding
import com.ttop.apex2.extensions.getOnBackPressedDispatcher
import com.ttop.apex2.extensions.whichFragment
import com.ttop.apex2.model.NowPlayingAction
import com.ttop.apex2.model.theme.NowPlayingScreen
import com.ttop.apex2.ui.fragments.player.PlayerColorScheme
import com.ttop.apex2.ui.fragments.player.PlayerColorSchemeMode
import com.ttop.apex2.ui.fragments.player.PlayerTintTarget
import com.ttop.apex2.ui.fragments.player.base.AbsPlayerControlsFragment
import com.ttop.apex2.ui.fragments.player.base.AbsPlayerFragment
import com.ttop.apex2.ui.fragments.player.surfaceTintTarget
import com.ttop.apex2.util.COVER_DOUBLE_TAP_ACTION
import com.ttop.apex2.util.COVER_LONG_PRESS_ACTION
import com.ttop.apex2.util.COVER_SINGLE_TAP_ACTION
import com.ttop.apex2.util.Preferences

/**
 * @author Christians M. A. (mardous)
 */
class PeekPlayerFragment : AbsPlayerFragment(R.layout.fragment_peek_player), SharedPreferences.OnSharedPreferenceChangeListener {

    private var _binding: FragmentPeekPlayerBinding? = null
    private val binding get() = _binding!!

    private lateinit var controlsFragment: PeekPlayerControlsFragment

    override val playerControlsFragment: AbsPlayerControlsFragment
        get() = controlsFragment

    override val colorSchemeMode: PlayerColorSchemeMode
    get() = Preferences.getNowPlayingColorSchemeMode(NowPlayingScreen.Peek)

    override val playerToolbar: Toolbar
        get() = binding.playerToolbar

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

        Preferences.registerOnSharedPreferenceChangeListener(this)
    }

    private fun setupToolbar() {
        playerToolbar.setNavigationOnClickListener {
            getOnBackPressedDispatcher().onBackPressed()
        }
    }

    override fun onMenuInflated(menu: Menu) {
        super.onMenuInflated(menu)
        menu.setShowAsAction(R.id.action_playing_queue)
        menu.setShowAsAction(R.id.action_favorite)
        menu.setShowAsAction(R.id.action_show_lyrics)
        if (Preferences.coverSingleTapAction == NowPlayingAction.Lyrics || Preferences.coverDoubleTapAction == NowPlayingAction.Lyrics || Preferences.coverLongPressAction == NowPlayingAction.Lyrics){
            menu.findItem(R.id.action_show_lyrics).isVisible = false
        }
    }

    override fun onCreateChildFragments() {
        super.onCreateChildFragments()
        controlsFragment = whichFragment(R.id.playbackControlsFragment)
    }

    override fun getTintTargets(scheme: PlayerColorScheme): List<PlayerTintTarget> {
        return mutableListOf(
            binding.root.surfaceTintTarget(scheme.surfaceColor),
        ).also {
            it.addAll(playerControlsFragment.getTintTargets(scheme))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        Preferences.unregisterOnSharedPreferenceChangeListener(this)
        _binding = null
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String?) {
        when (key) {
            COVER_SINGLE_TAP_ACTION, COVER_DOUBLE_TAP_ACTION,
            COVER_LONG_PRESS_ACTION -> {
                val menu = playerToolbar.menu
                if (Preferences.coverSingleTapAction == NowPlayingAction.Lyrics || Preferences.coverDoubleTapAction == NowPlayingAction.Lyrics || Preferences.coverLongPressAction == NowPlayingAction.Lyrics){
                    menu.findItem(R.id.action_show_lyrics).isVisible = false
                }else {
                    menu.findItem(R.id.action_show_lyrics).isVisible = true
                    menu.setShowAsAction(R.id.action_show_lyrics)
                }
            }
        }
    }
}