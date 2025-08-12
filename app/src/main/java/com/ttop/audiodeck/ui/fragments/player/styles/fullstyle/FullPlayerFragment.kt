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

package com.ttop.audiodeck.ui.fragments.player.styles.fullstyle

import android.animation.AnimatorSet
import android.os.Bundle
import android.view.Menu
import android.view.View
import com.ttop.audiodeck.R
import com.ttop.audiodeck.databinding.FragmentFullPlayerBinding
import com.ttop.audiodeck.extensions.whichFragment
import com.ttop.audiodeck.model.theme.NowPlayingScreen
import com.ttop.audiodeck.ui.fragments.player.PlayerColorScheme
import com.ttop.audiodeck.ui.fragments.player.PlayerColorSchemeMode
import com.ttop.audiodeck.ui.fragments.player.PlayerTintTarget
import com.ttop.audiodeck.ui.fragments.player.base.AbsPlayerControlsFragment
import com.ttop.audiodeck.ui.fragments.player.base.AbsPlayerFragment
import com.ttop.audiodeck.ui.fragments.player.surfaceTintTarget
import com.ttop.audiodeck.util.Preferences

class FullPlayerFragment : AbsPlayerFragment(R.layout.fragment_full_player) {

    private var _binding: FragmentFullPlayerBinding? = null
    private val binding get() = _binding!!

    private lateinit var controlsFragment: FullPlayerControlsFragment

    override val colorSchemeMode: PlayerColorSchemeMode
        get() = Preferences.getNowPlayingColorSchemeMode(NowPlayingScreen.Full)

    override val playerControlsFragment: AbsPlayerControlsFragment
        get() = controlsFragment

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentFullPlayerBinding.bind(view)
    }

    override fun onIsFavoriteChanged(isFavorite: Boolean, withAnimation: Boolean) {
        controlsFragment.setFavorite(isFavorite, withAnimation)
    }

    override fun onMenuInflated(menu: Menu) {
        super.onMenuInflated(menu)
        menu.removeItem(R.id.action_playing_queue)
        menu.removeItem(R.id.action_show_lyrics)
        menu.removeItem(R.id.action_sound_settings)
        menu.removeItem(R.id.action_favorite)
    }

    override fun onCreateChildFragments() {
        super.onCreateChildFragments()
        controlsFragment = whichFragment(R.id.playbackControlsFragment)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun getTintTargets(scheme: PlayerColorScheme): List<PlayerTintTarget> {
        return mutableListOf(
            binding.colorBackground.surfaceTintTarget(scheme.surfaceColor),
        ).also {
            it.addAll(playerControlsFragment.getTintTargets(scheme))
        }
    }

    override fun onLyricsVisibilityChange(animatorSet: AnimatorSet, lyricsVisible: Boolean) {
    }
}