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

package com.ttop.audiodeck.ui.screen.player.styles.floatstyle

import android.animation.AnimatorSet
import android.os.Bundle
import android.view.Menu
import android.view.View
import androidx.core.view.isVisible
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.whichFragment
import com.ttop.audiodeck.core.model.theme.NowPlayingScreen
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.core.model.player.PlayerColorSchemeMode
import com.ttop.audiodeck.core.model.player.PlayerTintTarget
import com.ttop.audiodeck.ui.component.base.AbsPlayerControlsFragment
import com.ttop.audiodeck.ui.component.base.AbsPlayerFragment
import com.ttop.audiodeck.core.model.player.surfaceTintTarget
import com.ttop.audiodeck.databinding.FragmentFloatPlayerBinding
import com.ttop.audiodeck.util.Preferences

class FloatPlayerFragment : AbsPlayerFragment(R.layout.fragment_float_player) {

    private var _binding: FragmentFloatPlayerBinding? = null
    private val binding get() = _binding!!

    private lateinit var controlsFragment: FloatPlayerControlsFragment

    override val colorSchemeMode: PlayerColorSchemeMode
        get() = Preferences.getNowPlayingColorSchemeMode(NowPlayingScreen.Float)

    override val playerControlsFragment: AbsPlayerControlsFragment
        get() = controlsFragment

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentFloatPlayerBinding.bind(view)
    }

    override fun onIsFavoriteChanged(isFavorite: Boolean, withAnimation: Boolean) {
        controlsFragment.setFavorite(isFavorite, withAnimation)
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

    internal fun toggleControlsVisibility() {
        controlsFragment.view?.let { controlsView ->
            val show = controlsView.alpha == 0f || controlsView.visibility != View.VISIBLE
            controlsView.visibility = View.VISIBLE
            controlsView.animate()
                .alpha(if (show) 1f else 0f)
                .setDuration(300)
                .withEndAction {
                    if (!show) {
                        controlsView.visibility = View.INVISIBLE
                    }
                }
                .start()
        }
    }

    internal fun setControlsVisible(visible: Boolean) {
        controlsFragment.view?.let { controlsView ->
            controlsView.visibility = View.VISIBLE
            controlsView.animate()
                .alpha(if (visible) 1f else 0f)
                .setDuration(300)
                .withEndAction {
                    if (!visible) {
                        controlsView.visibility = View.INVISIBLE
                    }
                }
                .start()
        }
    }
}