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

package com.ttop.audiodeck.ui.component.base

import android.graphics.Color.TRANSPARENT
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewGroupCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.android.material.color.DynamicColors
import com.google.android.material.color.DynamicColorsOptions
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.theme.AppTheme.Companion.createAppTheme
import com.ttop.audiodeck.extensions.resources.isColorLight
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences

/**
 * @author Christians M. A. (mardous)
 */
abstract class AbsThemeActivity : AppCompatActivity() {

    private var windowInsetsController: WindowInsetsControllerCompat? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        updateTheme()
        enableEdgeToEdge(navigationBarStyle = SystemBarStyle.auto(TRANSPARENT, TRANSPARENT))
        super.onCreate(savedInstanceState)
        windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
        window.isNavigationBarContrastEnforced = false
        window.decorView.isForceDarkAllowed = false
        ViewGroupCompat.installCompatInsetsDispatch(window.decorView)
    }

    private fun updateTheme() {
        val appTheme = createAppTheme()
        setTheme(appTheme.themeRes)
        if (appTheme.hasSeedColor) {
            DynamicColors.applyToActivityIfAvailable(this,
                DynamicColorsOptions.Builder()
                    .setContentBasedSource(appTheme.seedColor)
                    .build()
            )
        }
        if (Preferences.isCustomFont) {
            setTheme(R.style.CustomFontThemeOverlay)
        }

        if (Preferences.generalTheme == GeneralTheme.CUSTOM) {
            //PRIMARY COLOR
            val primaryPref = Preferences.customColorPrimary
            val resolvedColorPrimary = if (primaryPref > 0 && (primaryPref ushr 24) == 0) {
                try { ContextCompat.getColor(this, primaryPref) } catch (_: Exception) { primaryPref }
            } else {
                primaryPref
            }

            val selectedPrimary = when (resolvedColorPrimary) {
                ContextCompat.getColor(this, R.color.indian_red) -> R.style.custom_primary_indian_red
                ContextCompat.getColor(this, R.color.ruby_mirage) -> R.style.custom_primary_ruby_mirage
                ContextCompat.getColor(this, R.color.sunset_coral) -> R.style.custom_primary_sunset_coral
                ContextCompat.getColor(this, R.color.coral_reef) -> R.style.custom_primary_coral_reef
                ContextCompat.getColor(this, R.color.orange_red) -> R.style.custom_primary_orange_red
                ContextCompat.getColor(this, R.color.tangerine_dream) -> R.style.custom_primary_tangerine_dream
                ContextCompat.getColor(this, R.color.electric_amber) -> R.style.custom_primary_electric_amber
                ContextCompat.getColor(this, R.color.golden_sunburst) -> R.style.custom_primary_golden_sunburst
                ContextCompat.getColor(this, R.color.cyber_lime) -> R.style.custom_primary_cyber_lime
                ContextCompat.getColor(this, R.color.lime_green) -> R.style.custom_primary_lime_green
                ContextCompat.getColor(this, R.color.spring_green) -> R.style.custom_primary_spring_green
                ContextCompat.getColor(this, R.color.medium_spring_green) -> R.style.custom_primary_medium_spring_green
                ContextCompat.getColor(this, R.color.emerald_mist) -> R.style.custom_primary_emerald_mist
                ContextCompat.getColor(this, R.color.pine_needle) -> R.style.custom_primary_pine_needle
                ContextCompat.getColor(this, R.color.sea_green) -> R.style.custom_primary_sea_green
                ContextCompat.getColor(this, R.color.mystic_teal) -> R.style.custom_primary_mystic_teal
                ContextCompat.getColor(this, R.color.dark_turquoise) -> R.style.custom_primary_dark_turquoise
                ContextCompat.getColor(this, R.color.medium_turquoise) -> R.style.custom_primary_medium_turquoise
                ContextCompat.getColor(this, R.color.aqua_marine) -> R.style.custom_primary_aqua_marine
                ContextCompat.getColor(this, R.color.arctic_frost) -> R.style.custom_primary_arctic_frost
                ContextCompat.getColor(this, R.color.ocean_sapphire) -> R.style.custom_primary_ocean_sapphire
                ContextCompat.getColor(this, R.color.sapphire_glow) -> R.style.custom_primary_sapphire_glow
                ContextCompat.getColor(this, R.color.cornflower_blue) -> R.style.custom_primary_cornflower_blue
                ContextCompat.getColor(this, R.color.dodger_blue) -> R.style.custom_primary_dodger_blue
                ContextCompat.getColor(this, R.color.royal_blue) -> R.style.custom_primary_royal_blue
                ContextCompat.getColor(this, R.color.midnight_blue) -> R.style.custom_primary_midnight_blue
                ContextCompat.getColor(this, R.color.neon_indigo) -> R.style.custom_primary_neon_indigo
                ContextCompat.getColor(this, R.color.electric_violet) -> R.style.custom_primary_electric_violet
                ContextCompat.getColor(this, R.color.medium_slate_blue) -> R.style.custom_primary_medium_slate_blue
                ContextCompat.getColor(this, R.color.slate_orchid) -> R.style.custom_primary_slate_orchid
                ContextCompat.getColor(this, R.color.lavender_twilight) -> R.style.custom_primary_lavender_twilight
                ContextCompat.getColor(this, R.color.neon_orchid) -> R.style.custom_primary_neon_orchid
                ContextCompat.getColor(this, R.color.velvet_plum) -> R.style.custom_primary_velvet_plum
                ContextCompat.getColor(this, R.color.medium_violet_red) -> R.style.custom_primary_medium_violet_red
                ContextCompat.getColor(this, R.color.deep_pink) -> R.style.custom_primary_deep_pink
                ContextCompat.getColor(this, R.color.hot_pink) -> R.style.custom_primary_hot_pink
                ContextCompat.getColor(this, R.color.pale_violet_red) -> R.style.custom_primary_pale_violet_red
                ContextCompat.getColor(this, R.color.honeyed_peach) -> R.style.custom_primary_honeyed_peach
                ContextCompat.getColor(this, R.color.cosmic_latte) -> R.style.custom_primary_cosmic_latte
                ContextCompat.getColor(this, R.color.maroon) -> R.style.custom_primary_maroon
                ContextCompat.getColor(this, R.color.brown) -> R.style.custom_primary_brown
                ContextCompat.getColor(this, R.color.chocolate) -> R.style.custom_primary_chocolate
                ContextCompat.getColor(this, R.color.sandy_brown) -> R.style.custom_primary_sandy_brown
                ContextCompat.getColor(this, R.color.dark_goldenrod) -> R.style.custom_primary_dark_goldenrod
                ContextCompat.getColor(this, R.color.green_yellow) -> R.style.custom_primary_green_yellow
                ContextCompat.getColor(this, R.color.dark_green) -> R.style.custom_primary_dark_green
                ContextCompat.getColor(this, R.color.forest_green) -> R.style.custom_primary_forest_green
                ContextCompat.getColor(this, R.color.medium_aquamarine) -> R.style.custom_primary_medium_aquamarine
                ContextCompat.getColor(this, R.color.light_sea_green) -> R.style.custom_primary_light_sea_green
                ContextCompat.getColor(this, R.color.cadet_blue) -> R.style.custom_primary_cadet_blue
                ContextCompat.getColor(this, R.color.steel_blue) -> R.style.custom_primary_steel_blue
                ContextCompat.getColor(this, R.color.navy) -> R.style.custom_primary_navy
                ContextCompat.getColor(this, R.color.dark_slate_blue) -> R.style.custom_primary_dark_slate_blue
                ContextCompat.getColor(this, R.color.medium_purple) -> R.style.custom_primary_medium_purple
                ContextCompat.getColor(this, R.color.deep_indigo) -> R.style.custom_primary_deep_indigo
                ContextCompat.getColor(this, R.color.medium_orchid) -> R.style.custom_primary_medium_orchid
                ContextCompat.getColor(this, R.color.pink) -> R.style.custom_primary_pink
                ContextCompat.getColor(this, R.color.misty_rose) -> R.style.custom_primary_misty_rose
                ContextCompat.getColor(this, R.color.gainsboro) -> R.style.custom_primary_gainsboro
                else -> R.style.custom_primary_crimson_blaze
            }
            
            theme.applyStyle(selectedPrimary, true)

            //SURFACE COLOR
            val surfacePref = Preferences.customColorSurface
            val resolvedColorSurface = if (surfacePref > 0 && (surfacePref ushr 24) == 0) {
                try { ContextCompat.getColor(this, surfacePref) } catch (_: Exception) { surfacePref }
            } else {
                surfacePref
            }

            val selectedSurface = when (resolvedColorSurface) {
                ContextCompat.getColor(this, R.color.crimson_blaze) -> R.style.custom_surface_crimson_blaze
                ContextCompat.getColor(this, R.color.indian_red) -> R.style.custom_surface_indian_red
                ContextCompat.getColor(this, R.color.ruby_mirage) -> R.style.custom_surface_ruby_mirage
                ContextCompat.getColor(this, R.color.sunset_coral) -> R.style.custom_surface_sunset_coral
                ContextCompat.getColor(this, R.color.coral_reef) -> R.style.custom_surface_coral_reef
                ContextCompat.getColor(this, R.color.orange_red) -> R.style.custom_surface_orange_red
                ContextCompat.getColor(this, R.color.tangerine_dream) -> R.style.custom_surface_tangerine_dream
                ContextCompat.getColor(this, R.color.electric_amber) -> R.style.custom_surface_electric_amber
                ContextCompat.getColor(this, R.color.cyber_lime) -> R.style.custom_surface_cyber_lime
                ContextCompat.getColor(this, R.color.lime_green) -> R.style.custom_surface_lime_green
                ContextCompat.getColor(this, R.color.spring_green) -> R.style.custom_surface_spring_green
                ContextCompat.getColor(this, R.color.medium_spring_green) -> R.style.custom_surface_medium_spring_green
                ContextCompat.getColor(this, R.color.emerald_mist) -> R.style.custom_surface_emerald_mist
                ContextCompat.getColor(this, R.color.pine_needle) -> R.style.custom_surface_pine_needle
                ContextCompat.getColor(this, R.color.sea_green) -> R.style.custom_surface_sea_green
                ContextCompat.getColor(this, R.color.mystic_teal) -> R.style.custom_surface_mystic_teal
                ContextCompat.getColor(this, R.color.dark_turquoise) -> R.style.custom_surface_dark_turquoise
                ContextCompat.getColor(this, R.color.medium_turquoise) -> R.style.custom_surface_medium_turquoise
                ContextCompat.getColor(this, R.color.aqua_marine) -> R.style.custom_surface_aqua_marine
                ContextCompat.getColor(this, R.color.arctic_frost) -> R.style.custom_surface_arctic_frost
                ContextCompat.getColor(this, R.color.ocean_sapphire) -> R.style.custom_surface_ocean_sapphire
                ContextCompat.getColor(this, R.color.sapphire_glow) -> R.style.custom_surface_sapphire_glow
                ContextCompat.getColor(this, R.color.cornflower_blue) -> R.style.custom_surface_cornflower_blue
                ContextCompat.getColor(this, R.color.dodger_blue) -> R.style.custom_surface_dodger_blue
                ContextCompat.getColor(this, R.color.royal_blue) -> R.style.custom_surface_royal_blue
                ContextCompat.getColor(this, R.color.midnight_blue) -> R.style.custom_surface_midnight_blue
                ContextCompat.getColor(this, R.color.neon_indigo) -> R.style.custom_surface_neon_indigo
                ContextCompat.getColor(this, R.color.electric_violet) -> R.style.custom_surface_electric_violet
                ContextCompat.getColor(this, R.color.medium_slate_blue) -> R.style.custom_surface_medium_slate_blue
                ContextCompat.getColor(this, R.color.slate_orchid) -> R.style.custom_surface_slate_orchid
                ContextCompat.getColor(this, R.color.lavender_twilight) -> R.style.custom_surface_lavender_twilight
                ContextCompat.getColor(this, R.color.neon_orchid) -> R.style.custom_surface_neon_orchid
                ContextCompat.getColor(this, R.color.velvet_plum) -> R.style.custom_surface_velvet_plum
                ContextCompat.getColor(this, R.color.medium_violet_red) -> R.style.custom_surface_medium_violet_red
                ContextCompat.getColor(this, R.color.deep_pink) -> R.style.custom_surface_deep_pink
                ContextCompat.getColor(this, R.color.hot_pink) -> R.style.custom_surface_hot_pink
                ContextCompat.getColor(this, R.color.pale_violet_red) -> R.style.custom_surface_pale_violet_red
                ContextCompat.getColor(this, R.color.honeyed_peach) -> R.style.custom_surface_honeyed_peach
                ContextCompat.getColor(this, R.color.cosmic_latte) -> R.style.custom_surface_cosmic_latte
                ContextCompat.getColor(this, R.color.maroon) -> R.style.custom_surface_maroon
                ContextCompat.getColor(this, R.color.brown) -> R.style.custom_surface_brown
                ContextCompat.getColor(this, R.color.chocolate) -> R.style.custom_surface_chocolate
                ContextCompat.getColor(this, R.color.sandy_brown) -> R.style.custom_surface_sandy_brown
                ContextCompat.getColor(this, R.color.dark_goldenrod) -> R.style.custom_surface_dark_goldenrod
                ContextCompat.getColor(this, R.color.green_yellow) -> R.style.custom_surface_green_yellow
                ContextCompat.getColor(this, R.color.dark_green) -> R.style.custom_surface_dark_green
                ContextCompat.getColor(this, R.color.forest_green) -> R.style.custom_surface_forest_green
                ContextCompat.getColor(this, R.color.medium_aquamarine) -> R.style.custom_surface_medium_aquamarine
                ContextCompat.getColor(this, R.color.light_sea_green) -> R.style.custom_surface_light_sea_green
                ContextCompat.getColor(this, R.color.cadet_blue) -> R.style.custom_surface_cadet_blue
                ContextCompat.getColor(this, R.color.steel_blue) -> R.style.custom_surface_steel_blue
                ContextCompat.getColor(this, R.color.navy) -> R.style.custom_surface_navy
                ContextCompat.getColor(this, R.color.dark_slate_blue) -> R.style.custom_surface_dark_slate_blue
                ContextCompat.getColor(this, R.color.medium_purple) -> R.style.custom_surface_medium_purple
                ContextCompat.getColor(this, R.color.deep_indigo) -> R.style.custom_surface_deep_indigo
                ContextCompat.getColor(this, R.color.medium_orchid) -> R.style.custom_surface_medium_orchid
                ContextCompat.getColor(this, R.color.pink) -> R.style.custom_surface_pink
                ContextCompat.getColor(this, R.color.misty_rose) -> R.style.custom_surface_misty_rose
                ContextCompat.getColor(this, R.color.gainsboro) -> R.style.custom_surface_gainsboro
                else -> R.style.custom_surface_golden_sunburst
            }

            theme.applyStyle(selectedSurface, true)

            //HIGHLIGHT COLOR
            val highlightPref = Preferences.customColorHighlight
            val resolvedColorHighlight = if (highlightPref > 0 && (highlightPref ushr 24) == 0) {
                try { ContextCompat.getColor(this, highlightPref) } catch (_: Exception) { highlightPref }
            } else {
                highlightPref
            }

            val selectedHighlight = when (resolvedColorHighlight) {
                ContextCompat.getColor(this, R.color.crimson_blaze) -> R.style.custom_highlight_crimson_blaze
                ContextCompat.getColor(this, R.color.indian_red) -> R.style.custom_highlight_indian_red
                ContextCompat.getColor(this, R.color.ruby_mirage) -> R.style.custom_highlight_ruby_mirage
                ContextCompat.getColor(this, R.color.sunset_coral) -> R.style.custom_highlight_sunset_coral
                ContextCompat.getColor(this, R.color.coral_reef) -> R.style.custom_highlight_coral_reef
                ContextCompat.getColor(this, R.color.orange_red) -> R.style.custom_highlight_orange_red
                ContextCompat.getColor(this, R.color.tangerine_dream) -> R.style.custom_highlight_tangerine_dream
                ContextCompat.getColor(this, R.color.electric_amber) -> R.style.custom_highlight_electric_amber
                ContextCompat.getColor(this, R.color.golden_sunburst) -> R.style.custom_highlight_golden_sunburst
                ContextCompat.getColor(this, R.color.cyber_lime) -> R.style.custom_highlight_cyber_lime
                ContextCompat.getColor(this, R.color.lime_green) -> R.style.custom_highlight_lime_green
                ContextCompat.getColor(this, R.color.spring_green) -> R.style.custom_highlight_spring_green
                ContextCompat.getColor(this, R.color.medium_spring_green) -> R.style.custom_highlight_medium_spring_green
                ContextCompat.getColor(this, R.color.emerald_mist) -> R.style.custom_highlight_emerald_mist
                ContextCompat.getColor(this, R.color.sea_green) -> R.style.custom_highlight_sea_green
                ContextCompat.getColor(this, R.color.mystic_teal) -> R.style.custom_highlight_mystic_teal
                ContextCompat.getColor(this, R.color.dark_turquoise) -> R.style.custom_highlight_dark_turquoise
                ContextCompat.getColor(this, R.color.medium_turquoise) -> R.style.custom_highlight_medium_turquoise
                ContextCompat.getColor(this, R.color.aqua_marine) -> R.style.custom_highlight_aqua_marine
                ContextCompat.getColor(this, R.color.arctic_frost) -> R.style.custom_highlight_arctic_frost
                ContextCompat.getColor(this, R.color.ocean_sapphire) -> R.style.custom_highlight_ocean_sapphire
                ContextCompat.getColor(this, R.color.sapphire_glow) -> R.style.custom_highlight_sapphire_glow
                ContextCompat.getColor(this, R.color.cornflower_blue) -> R.style.custom_highlight_cornflower_blue
                ContextCompat.getColor(this, R.color.dodger_blue) -> R.style.custom_highlight_dodger_blue
                ContextCompat.getColor(this, R.color.royal_blue) -> R.style.custom_highlight_royal_blue
                ContextCompat.getColor(this, R.color.midnight_blue) -> R.style.custom_highlight_midnight_blue
                ContextCompat.getColor(this, R.color.neon_indigo) -> R.style.custom_highlight_neon_indigo
                ContextCompat.getColor(this, R.color.electric_violet) -> R.style.custom_highlight_electric_violet
                ContextCompat.getColor(this, R.color.medium_slate_blue) -> R.style.custom_highlight_medium_slate_blue
                ContextCompat.getColor(this, R.color.slate_orchid) -> R.style.custom_highlight_slate_orchid
                ContextCompat.getColor(this, R.color.lavender_twilight) -> R.style.custom_highlight_lavender_twilight
                ContextCompat.getColor(this, R.color.neon_orchid) -> R.style.custom_highlight_neon_orchid
                ContextCompat.getColor(this, R.color.velvet_plum) -> R.style.custom_highlight_velvet_plum
                ContextCompat.getColor(this, R.color.medium_violet_red) -> R.style.custom_highlight_medium_violet_red
                ContextCompat.getColor(this, R.color.deep_pink) -> R.style.custom_highlight_deep_pink
                ContextCompat.getColor(this, R.color.hot_pink) -> R.style.custom_highlight_hot_pink
                ContextCompat.getColor(this, R.color.pale_violet_red) -> R.style.custom_highlight_pale_violet_red
                ContextCompat.getColor(this, R.color.honeyed_peach) -> R.style.custom_highlight_honeyed_peach
                ContextCompat.getColor(this, R.color.cosmic_latte) -> R.style.custom_highlight_cosmic_latte
                ContextCompat.getColor(this, R.color.maroon) -> R.style.custom_highlight_maroon
                ContextCompat.getColor(this, R.color.brown) -> R.style.custom_highlight_brown
                ContextCompat.getColor(this, R.color.chocolate) -> R.style.custom_highlight_chocolate
                ContextCompat.getColor(this, R.color.sandy_brown) -> R.style.custom_highlight_sandy_brown
                ContextCompat.getColor(this, R.color.dark_goldenrod) -> R.style.custom_highlight_dark_goldenrod
                ContextCompat.getColor(this, R.color.green_yellow) -> R.style.custom_highlight_green_yellow
                ContextCompat.getColor(this, R.color.dark_green) -> R.style.custom_highlight_dark_green
                ContextCompat.getColor(this, R.color.forest_green) -> R.style.custom_highlight_forest_green
                ContextCompat.getColor(this, R.color.medium_aquamarine) -> R.style.custom_highlight_medium_aquamarine
                ContextCompat.getColor(this, R.color.light_sea_green) -> R.style.custom_highlight_light_sea_green
                ContextCompat.getColor(this, R.color.cadet_blue) -> R.style.custom_highlight_cadet_blue
                ContextCompat.getColor(this, R.color.steel_blue) -> R.style.custom_highlight_steel_blue
                ContextCompat.getColor(this, R.color.navy) -> R.style.custom_highlight_navy
                ContextCompat.getColor(this, R.color.dark_slate_blue) -> R.style.custom_highlight_dark_slate_blue
                ContextCompat.getColor(this, R.color.medium_purple) -> R.style.custom_highlight_medium_purple
                ContextCompat.getColor(this, R.color.deep_indigo) -> R.style.custom_highlight_deep_indigo
                ContextCompat.getColor(this, R.color.medium_orchid) -> R.style.custom_highlight_medium_orchid
                ContextCompat.getColor(this, R.color.pink) -> R.style.custom_highlight_pink
                ContextCompat.getColor(this, R.color.misty_rose) -> R.style.custom_highlight_misty_rose
                ContextCompat.getColor(this, R.color.gainsboro) -> R.style.custom_highlight_gainsboro
                else -> R.style.custom_highlight_pine_needle
            }

            theme.applyStyle(selectedHighlight, true)
        }
    }

    fun setLightStatusBar(lightStatusBar: Boolean = surfaceColor().isColorLight) {
        windowInsetsController?.isAppearanceLightStatusBars = lightStatusBar
    }

    fun setLightNavigationBar(lightNavigationBar: Boolean = surfaceColor().isColorLight) {
        windowInsetsController?.isAppearanceLightNavigationBars = lightNavigationBar
    }

    override fun onDestroy() {
        super.onDestroy()
        windowInsetsController = null
    }
}