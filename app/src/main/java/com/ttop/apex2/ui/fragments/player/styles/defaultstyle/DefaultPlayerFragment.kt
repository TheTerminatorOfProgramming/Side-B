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

package com.ttop.apex2.ui.fragments.player.styles.defaultstyle

import android.content.SharedPreferences
import android.os.Bundle
import android.view.Menu
import android.view.View
import android.view.ViewTreeObserver.OnGlobalLayoutListener
import androidx.appcompat.widget.Toolbar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsCompat.Type
import androidx.core.view.marginTop
import androidx.core.view.updatePadding
import com.ttop.apex2.R
import com.ttop.apex2.databinding.FragmentDefaultPlayerBinding
import com.ttop.apex2.extensions.dp
import com.ttop.apex2.extensions.whichFragment
import com.ttop.apex2.model.NowPlayingAction
import com.ttop.apex2.model.theme.NowPlayingScreen
import com.ttop.apex2.ui.fragments.player.PlayerColorScheme
import com.ttop.apex2.ui.fragments.player.PlayerColorSchemeMode
import com.ttop.apex2.ui.fragments.player.PlayerTintTarget
import com.ttop.apex2.ui.fragments.player.base.AbsPlayerControlsFragment
import com.ttop.apex2.ui.fragments.player.base.AbsPlayerFragment
import com.ttop.apex2.ui.fragments.player.surfaceTintTarget
import com.ttop.apex2.ui.fragments.player.tintTarget
import com.ttop.apex2.util.COVER_DOUBLE_TAP_ACTION
import com.ttop.apex2.util.COVER_LONG_PRESS_ACTION
import com.ttop.apex2.util.COVER_SINGLE_TAP_ACTION
import com.ttop.apex2.util.Preferences

/**
 * @author Christians M. A. (mardous)
 */
class DefaultPlayerFragment : AbsPlayerFragment(R.layout.fragment_default_player), SharedPreferences.OnSharedPreferenceChangeListener {

    private var _binding: FragmentDefaultPlayerBinding? = null
    private val binding get() = _binding!!

    private lateinit var controlsFragment: DefaultPlayerControlsFragment

    override val playerControlsFragment: AbsPlayerControlsFragment
        get() = controlsFragment

    override val colorSchemeMode: PlayerColorSchemeMode

    get() = Preferences.getNowPlayingColorSchemeMode(NowPlayingScreen.Default)

    override val playerToolbar: Toolbar
        get() = binding.toolbar

    private var primaryControlColor: Int = 0

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentDefaultPlayerBinding.bind(view)
        setupToolbar()
        inflateMenuInView(playerToolbar)
        if (binding.albumCoverFragmentContainer != null) {
            val coverContainer = binding.albumCoverFragmentContainer!!
            coverContainer.viewTreeObserver.addOnGlobalLayoutListener(object : OnGlobalLayoutListener {
                override fun onGlobalLayout() {
                    val availablePanelHeight = view.height - coverContainer.height + coverContainer.marginTop
                    val minPanelHeight = (64 + 56 + 32 + 16 + (48 * 2)).dp(resources)
                    if (availablePanelHeight < minPanelHeight) {
                        coverContainer.layoutParams.height = coverContainer.height - (minPanelHeight - availablePanelHeight)
                        coverContainer.forceSquare(false)
                    }
                    view.viewTreeObserver.removeOnGlobalLayoutListener(this)
                }
            })
        }
        ViewCompat.setOnApplyWindowInsetsListener(view) { v: View, insets: WindowInsetsCompat ->
            val systemBars = insets.getInsets(Type.systemBars())
            v.updatePadding(top = systemBars.top, bottom = systemBars.bottom)
            val displayCutout = insets.getInsets(Type.displayCutout())
            v.updatePadding(left = displayCutout.left, right = displayCutout.right)
            WindowInsetsCompat.CONSUMED
        }

        Preferences.registerOnSharedPreferenceChangeListener(this)
    }

    private fun setupToolbar() {
        playerToolbar.setNavigationOnClickListener {
            onQuickActionEvent(NowPlayingAction.SoundSettings)
        }
    }

    override fun getTintTargets(scheme: PlayerColorScheme): List<PlayerTintTarget> {
        val oldPrimaryControlColor = primaryControlColor
        primaryControlColor = scheme.primaryControlColor
        return mutableListOf(
            binding.root.surfaceTintTarget(scheme.surfaceColor),
            binding.toolbar.tintTarget(oldPrimaryControlColor, scheme.primaryControlColor)
        ).also {
            it.addAll(playerControlsFragment.getTintTargets(scheme))
        }
    }

    override fun onMenuInflated(menu: Menu) {
        super.onMenuInflated(menu)
        menu.removeItem(R.id.action_playing_queue)
        menu.removeItem(R.id.action_sound_settings)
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