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
                ContextCompat.getColor(this, R.color.maroon) -> R.style.custom_primary_maroon
                ContextCompat.getColor(this, R.color.brown) -> R.style.custom_primary_brown
                ContextCompat.getColor(this, R.color.dark_red) -> R.style.custom_primary_dark_red
                ContextCompat.getColor(this, R.color.firebrick) -> R.style.custom_primary_firebrick
                ContextCompat.getColor(this, R.color.crimson_blaze) -> R.style.custom_primary_crimson_blaze
                ContextCompat.getColor(this, R.color.indian_red) -> R.style.custom_primary_indian_red
                ContextCompat.getColor(this, R.color.ruby_mirage) -> R.style.custom_primary_ruby_mirage
                ContextCompat.getColor(this, R.color.alizarin_crimson) -> R.style.custom_primary_alizarin_crimson
                ContextCompat.getColor(this, R.color.cardinal_red) -> R.style.custom_primary_cardinal_red
                ContextCompat.getColor(this, R.color.cherry_red) -> R.style.custom_primary_cherry_red
                ContextCompat.getColor(this, R.color.brick_red) -> R.style.custom_primary_brick_red
                ContextCompat.getColor(this, R.color.venetian_red) -> R.style.custom_primary_venetian_red
                ContextCompat.getColor(this, R.color.garnet) -> R.style.custom_primary_garnet
                ContextCompat.getColor(this, R.color.sangria) -> R.style.custom_primary_sangria
                ContextCompat.getColor(this, R.color.burgundy) -> R.style.custom_primary_burgundy
                ContextCompat.getColor(this, R.color.bordeaux) -> R.style.custom_primary_bordeaux
                ContextCompat.getColor(this, R.color.wine) -> R.style.custom_primary_wine
                ContextCompat.getColor(this, R.color.claret) -> R.style.custom_primary_claret
                ContextCompat.getColor(this, R.color.redwood) -> R.style.custom_primary_redwood
                ContextCompat.getColor(this, R.color.rust) -> R.style.custom_primary_rust
                ContextCompat.getColor(this, R.color.bittersweet) -> R.style.custom_primary_bittersweet
                ContextCompat.getColor(this, R.color.coral_red) -> R.style.custom_primary_coral_red
                ContextCompat.getColor(this, R.color.vivid_red) -> R.style.custom_primary_vivid_red
                ContextCompat.getColor(this, R.color.tomato) -> R.style.custom_primary_tomato
                ContextCompat.getColor(this, R.color.vermilion) -> R.style.custom_primary_vermilion
                ContextCompat.getColor(this, R.color.rosewood) -> R.style.custom_primary_rosewood
                ContextCompat.getColor(this, R.color.sunset_coral) -> R.style.custom_primary_sunset_coral
                ContextCompat.getColor(this, R.color.coral_reef) -> R.style.custom_primary_coral_reef
                ContextCompat.getColor(this, R.color.orange_red) -> R.style.custom_primary_orange_red
                ContextCompat.getColor(this, R.color.dark_orange) -> R.style.custom_primary_dark_orange
                ContextCompat.getColor(this, R.color.tangerine_dream) -> R.style.custom_primary_tangerine_dream
                ContextCompat.getColor(this, R.color.deep_orange) -> R.style.custom_primary_deep_orange
                ContextCompat.getColor(this, R.color.electric_amber) -> R.style.custom_primary_electric_amber
                ContextCompat.getColor(this, R.color.amber) -> R.style.custom_primary_amber
                ContextCompat.getColor(this, R.color.amber_deep) -> R.style.custom_primary_amber_deep
                ContextCompat.getColor(this, R.color.vivid_amber) -> R.style.custom_primary_vivid_amber
                ContextCompat.getColor(this, R.color.amber_gold) -> R.style.custom_primary_amber_gold
                ContextCompat.getColor(this, R.color.golden_sunburst) -> R.style.custom_primary_golden_sunburst
                ContextCompat.getColor(this, R.color.mandarin) -> R.style.custom_primary_mandarin
                ContextCompat.getColor(this, R.color.persimmon) -> R.style.custom_primary_persimmon
                ContextCompat.getColor(this, R.color.flame) -> R.style.custom_primary_flame
                ContextCompat.getColor(this, R.color.pumpkin) -> R.style.custom_primary_pumpkin
                ContextCompat.getColor(this, R.color.carrot_orange) -> R.style.custom_primary_carrot_orange
                ContextCompat.getColor(this, R.color.apricot) -> R.style.custom_primary_apricot
                ContextCompat.getColor(this, R.color.peach) -> R.style.custom_primary_peach
                ContextCompat.getColor(this, R.color.honeyed_peach) -> R.style.custom_primary_honeyed_peach
                ContextCompat.getColor(this, R.color.papaya_whip) -> R.style.custom_primary_papaya_whip
                ContextCompat.getColor(this, R.color.cantaloupe) -> R.style.custom_primary_cantaloupe
                ContextCompat.getColor(this, R.color.butterscotch) -> R.style.custom_primary_butterscotch
                ContextCompat.getColor(this, R.color.safety_orange) -> R.style.custom_primary_safety_orange
                ContextCompat.getColor(this, R.color.blaze_orange) -> R.style.custom_primary_blaze_orange
                ContextCompat.getColor(this, R.color.cadmium_orange) -> R.style.custom_primary_cadmium_orange
                ContextCompat.getColor(this, R.color.neon_orange) -> R.style.custom_primary_neon_orange
                ContextCompat.getColor(this, R.color.burnt_orange) -> R.style.custom_primary_burnt_orange
                ContextCompat.getColor(this, R.color.terra_cotta) -> R.style.custom_primary_terra_cotta
                ContextCompat.getColor(this, R.color.copper) -> R.style.custom_primary_copper
                ContextCompat.getColor(this, R.color.goldenrod) -> R.style.custom_primary_goldenrod
                ContextCompat.getColor(this, R.color.dark_goldenrod) -> R.style.custom_primary_dark_goldenrod
                ContextCompat.getColor(this, R.color.pale_goldenrod) -> R.style.custom_primary_pale_goldenrod
                ContextCompat.getColor(this, R.color.khaki) -> R.style.custom_primary_khaki
                ContextCompat.getColor(this, R.color.dark_khaki) -> R.style.custom_primary_dark_khaki
                ContextCompat.getColor(this, R.color.lemon_chiffon) -> R.style.custom_primary_lemon_chiffon
                ContextCompat.getColor(this, R.color.cornsilk) -> R.style.custom_primary_cornsilk
                ContextCompat.getColor(this, R.color.moccasin) -> R.style.custom_primary_moccasin
                ContextCompat.getColor(this, R.color.navajo_white) -> R.style.custom_primary_navajo_white
                ContextCompat.getColor(this, R.color.wheat) -> R.style.custom_primary_wheat
                ContextCompat.getColor(this, R.color.cosmic_latte) -> R.style.custom_primary_cosmic_latte
                ContextCompat.getColor(this, R.color.canary_yellow) -> R.style.custom_primary_canary_yellow
                ContextCompat.getColor(this, R.color.lemon) -> R.style.custom_primary_lemon
                ContextCompat.getColor(this, R.color.process_yellow) -> R.style.custom_primary_process_yellow
                ContextCompat.getColor(this, R.color.metallic_gold) -> R.style.custom_primary_metallic_gold
                ContextCompat.getColor(this, R.color.old_gold) -> R.style.custom_primary_old_gold
                ContextCompat.getColor(this, R.color.flax) -> R.style.custom_primary_flax
                ContextCompat.getColor(this, R.color.cream) -> R.style.custom_primary_cream
                ContextCompat.getColor(this, R.color.champagne) -> R.style.custom_primary_champagne
                ContextCompat.getColor(this, R.color.vanilla) -> R.style.custom_primary_vanilla
                ContextCompat.getColor(this, R.color.ecru) -> R.style.custom_primary_ecru
                ContextCompat.getColor(this, R.color.buff) -> R.style.custom_primary_buff
                ContextCompat.getColor(this, R.color.mustard) -> R.style.custom_primary_mustard
                ContextCompat.getColor(this, R.color.cyber_yellow) -> R.style.custom_primary_cyber_yellow
                ContextCompat.getColor(this, R.color.selective_yellow) -> R.style.custom_primary_selective_yellow
                ContextCompat.getColor(this, R.color.school_bus_yellow) -> R.style.custom_primary_school_bus_yellow
                ContextCompat.getColor(this, R.color.banana_yellow) -> R.style.custom_primary_banana_yellow
                ContextCompat.getColor(this, R.color.maize) -> R.style.custom_primary_maize
                ContextCompat.getColor(this, R.color.citrine) -> R.style.custom_primary_citrine
                ContextCompat.getColor(this, R.color.green_yellow) -> R.style.custom_primary_green_yellow
                ContextCompat.getColor(this, R.color.cyber_lime) -> R.style.custom_primary_cyber_lime
                ContextCompat.getColor(this, R.color.lime_accent) -> R.style.custom_primary_lime_accent
                ContextCompat.getColor(this, R.color.light_green_accent) -> R.style.custom_primary_light_green_accent
                ContextCompat.getColor(this, R.color.lime_green) -> R.style.custom_primary_lime_green
                ContextCompat.getColor(this, R.color.chartreuse) -> R.style.custom_primary_chartreuse
                ContextCompat.getColor(this, R.color.traditional_chartreuse) -> R.style.custom_primary_traditional_chartreuse
                ContextCompat.getColor(this, R.color.lime) -> R.style.custom_primary_lime
                ContextCompat.getColor(this, R.color.electric_lime) -> R.style.custom_primary_electric_lime
                ContextCompat.getColor(this, R.color.pear) -> R.style.custom_primary_pear
                ContextCompat.getColor(this, R.color.spring_bud) -> R.style.custom_primary_spring_bud
                ContextCompat.getColor(this, R.color.apple_green) -> R.style.custom_primary_apple_green
                ContextCompat.getColor(this, R.color.yellow_green) -> R.style.custom_primary_yellow_green
                ContextCompat.getColor(this, R.color.olive_drab) -> R.style.custom_primary_olive_drab
                ContextCompat.getColor(this, R.color.dark_olive_green) -> R.style.custom_primary_dark_olive_green
                ContextCompat.getColor(this, R.color.olive) -> R.style.custom_primary_olive
                ContextCompat.getColor(this, R.color.moss_green) -> R.style.custom_primary_moss_green
                ContextCompat.getColor(this, R.color.sage) -> R.style.custom_primary_sage
                ContextCompat.getColor(this, R.color.asparagus) -> R.style.custom_primary_asparagus
                ContextCompat.getColor(this, R.color.artichoke) -> R.style.custom_primary_artichoke
                ContextCompat.getColor(this, R.color.dark_green) -> R.style.custom_primary_dark_green
                ContextCompat.getColor(this, R.color.forest_green) -> R.style.custom_primary_forest_green
                ContextCompat.getColor(this, R.color.emerald_green) -> R.style.custom_primary_emerald_green
                ContextCompat.getColor(this, R.color.green_700) -> R.style.custom_primary_green_700
                ContextCompat.getColor(this, R.color.material_green) -> R.style.custom_primary_material_green
                ContextCompat.getColor(this, R.color.light_green_300) -> R.style.custom_primary_light_green_300
                ContextCompat.getColor(this, R.color.light_green_200) -> R.style.custom_primary_light_green_200
                ContextCompat.getColor(this, R.color.emerald_mist) -> R.style.custom_primary_emerald_mist
                ContextCompat.getColor(this, R.color.spring_green) -> R.style.custom_primary_spring_green
                ContextCompat.getColor(this, R.color.medium_spring_green) -> R.style.custom_primary_medium_spring_green
                ContextCompat.getColor(this, R.color.sea_green) -> R.style.custom_primary_sea_green
                ContextCompat.getColor(this, R.color.pine_needle) -> R.style.custom_primary_pine_needle
                ContextCompat.getColor(this, R.color.hunter_green) -> R.style.custom_primary_hunter_green
                ContextCompat.getColor(this, R.color.bottle_green) -> R.style.custom_primary_bottle_green
                ContextCompat.getColor(this, R.color.jade) -> R.style.custom_primary_jade
                ContextCompat.getColor(this, R.color.malachite) -> R.style.custom_primary_malachite
                ContextCompat.getColor(this, R.color.mint) -> R.style.custom_primary_mint
                ContextCompat.getColor(this, R.color.spearmint) -> R.style.custom_primary_spearmint
                ContextCompat.getColor(this, R.color.seafoam_green) -> R.style.custom_primary_seafoam_green
                ContextCompat.getColor(this, R.color.pistachio) -> R.style.custom_primary_pistachio
                ContextCompat.getColor(this, R.color.celadon) -> R.style.custom_primary_celadon
                ContextCompat.getColor(this, R.color.viridian) -> R.style.custom_primary_viridian
                ContextCompat.getColor(this, R.color.persian_green) -> R.style.custom_primary_persian_green
                ContextCompat.getColor(this, R.color.verdigris) -> R.style.custom_primary_verdigris
                ContextCompat.getColor(this, R.color.shamrock_green) -> R.style.custom_primary_shamrock_green
                ContextCompat.getColor(this, R.color.jungle_green) -> R.style.custom_primary_jungle_green
                ContextCompat.getColor(this, R.color.erin) -> R.style.custom_primary_erin
                ContextCompat.getColor(this, R.color.hookers_green) -> R.style.custom_primary_hookers_green
                ContextCompat.getColor(this, R.color.laurel_green) -> R.style.custom_primary_laurel_green
                ContextCompat.getColor(this, R.color.cambridge_green) -> R.style.custom_primary_cambridge_green
                ContextCompat.getColor(this, R.color.fern_green) -> R.style.custom_primary_fern_green
                ContextCompat.getColor(this, R.color.pakistan_green) -> R.style.custom_primary_pakistan_green
                ContextCompat.getColor(this, R.color.sacramento_state_green) -> R.style.custom_primary_sacramento_state_green
                ContextCompat.getColor(this, R.color.brunswick_green) -> R.style.custom_primary_brunswick_green
                ContextCompat.getColor(this, R.color.zomp) -> R.style.custom_primary_zomp
                ContextCompat.getColor(this, R.color.medium_aquamarine) -> R.style.custom_primary_medium_aquamarine
                ContextCompat.getColor(this, R.color.light_sea_green) -> R.style.custom_primary_light_sea_green
                ContextCompat.getColor(this, R.color.mystic_teal) -> R.style.custom_primary_mystic_teal
                ContextCompat.getColor(this, R.color.teal) -> R.style.custom_primary_teal
                ContextCompat.getColor(this, R.color.cyan_800) -> R.style.custom_primary_cyan_800
                ContextCompat.getColor(this, R.color.cyan_600) -> R.style.custom_primary_cyan_600
                ContextCompat.getColor(this, R.color.cyan) -> R.style.custom_primary_cyan
                ContextCompat.getColor(this, R.color.dark_turquoise) -> R.style.custom_primary_dark_turquoise
                ContextCompat.getColor(this, R.color.medium_turquoise) -> R.style.custom_primary_medium_turquoise
                ContextCompat.getColor(this, R.color.turquoise) -> R.style.custom_primary_turquoise
                ContextCompat.getColor(this, R.color.pale_turquoise) -> R.style.custom_primary_pale_turquoise
                ContextCompat.getColor(this, R.color.aqua_marine) -> R.style.custom_primary_aqua_marine
                ContextCompat.getColor(this, R.color.arctic_frost) -> R.style.custom_primary_arctic_frost
                ContextCompat.getColor(this, R.color.cyan_100) -> R.style.custom_primary_cyan_100
                ContextCompat.getColor(this, R.color.deep_teal) -> R.style.custom_primary_deep_teal
                ContextCompat.getColor(this, R.color.robin_egg_blue) -> R.style.custom_primary_robin_egg_blue
                ContextCompat.getColor(this, R.color.tiffany_blue) -> R.style.custom_primary_tiffany_blue
                ContextCompat.getColor(this, R.color.electric_blue) -> R.style.custom_primary_electric_blue
                ContextCompat.getColor(this, R.color.aqua) -> R.style.custom_primary_aqua
                ContextCompat.getColor(this, R.color.process_cyan) -> R.style.custom_primary_process_cyan
                ContextCompat.getColor(this, R.color.cerulean) -> R.style.custom_primary_cerulean
                ContextCompat.getColor(this, R.color.bondi_blue) -> R.style.custom_primary_bondi_blue
                ContextCompat.getColor(this, R.color.pacific_blue) -> R.style.custom_primary_pacific_blue
                ContextCompat.getColor(this, R.color.sky_blue) -> R.style.custom_primary_sky_blue
                ContextCompat.getColor(this, R.color.light_sky_blue) -> R.style.custom_primary_light_sky_blue
                ContextCompat.getColor(this, R.color.baby_blue) -> R.style.custom_primary_baby_blue
                ContextCompat.getColor(this, R.color.ice_blue) -> R.style.custom_primary_ice_blue
                ContextCompat.getColor(this, R.color.glacier_blue) -> R.style.custom_primary_glacier_blue
                ContextCompat.getColor(this, R.color.powder_blue) -> R.style.custom_primary_powder_blue
                ContextCompat.getColor(this, R.color.light_cyan) -> R.style.custom_primary_light_cyan
                ContextCompat.getColor(this, R.color.mint_cream) -> R.style.custom_primary_mint_cream
                ContextCompat.getColor(this, R.color.azure) -> R.style.custom_primary_azure
                ContextCompat.getColor(this, R.color.cobalt_blue) -> R.style.custom_primary_cobalt_blue
                ContextCompat.getColor(this, R.color.egyptian_blue) -> R.style.custom_primary_egyptian_blue
                ContextCompat.getColor(this, R.color.international_klein_blue) -> R.style.custom_primary_international_klein_blue
                ContextCompat.getColor(this, R.color.zaffre) -> R.style.custom_primary_zaffre
                ContextCompat.getColor(this, R.color.neon_blue) -> R.style.custom_primary_neon_blue
                ContextCompat.getColor(this, R.color.carolina_blue) -> R.style.custom_primary_carolina_blue
                ContextCompat.getColor(this, R.color.columbia_blue) -> R.style.custom_primary_columbia_blue
                ContextCompat.getColor(this, R.color.steel_blue) -> R.style.custom_primary_steel_blue
                ContextCompat.getColor(this, R.color.cornflower_blue) -> R.style.custom_primary_cornflower_blue
                ContextCompat.getColor(this, R.color.dodger_blue) -> R.style.custom_primary_dodger_blue
                ContextCompat.getColor(this, R.color.light_blue_accent) -> R.style.custom_primary_light_blue_accent
                ContextCompat.getColor(this, R.color.light_blue_400) -> R.style.custom_primary_light_blue_400
                ContextCompat.getColor(this, R.color.light_blue) -> R.style.custom_primary_light_blue
                ContextCompat.getColor(this, R.color.royal_blue) -> R.style.custom_primary_royal_blue
                ContextCompat.getColor(this, R.color.ocean_sapphire) -> R.style.custom_primary_ocean_sapphire
                ContextCompat.getColor(this, R.color.sapphire_glow) -> R.style.custom_primary_sapphire_glow
                ContextCompat.getColor(this, R.color.navy) -> R.style.custom_primary_navy
                ContextCompat.getColor(this, R.color.midnight_blue) -> R.style.custom_primary_midnight_blue
                ContextCompat.getColor(this, R.color.medium_blue) -> R.style.custom_primary_medium_blue
                ContextCompat.getColor(this, R.color.blue_color) -> R.style.custom_primary_blue_color
                ContextCompat.getColor(this, R.color.indigo) -> R.style.custom_primary_indigo
                ContextCompat.getColor(this, R.color.indigo_700) -> R.style.custom_primary_indigo_700
                ContextCompat.getColor(this, R.color.dark_slate_blue) -> R.style.custom_primary_dark_slate_blue
                ContextCompat.getColor(this, R.color.neon_indigo) -> R.style.custom_primary_neon_indigo
                ContextCompat.getColor(this, R.color.imperial_blue) -> R.style.custom_primary_imperial_blue
                ContextCompat.getColor(this, R.color.space_cadet) -> R.style.custom_primary_space_cadet
                ContextCompat.getColor(this, R.color.st_patrick_blue) -> R.style.custom_primary_st_patrick_blue
                ContextCompat.getColor(this, R.color.denim) -> R.style.custom_primary_denim
                ContextCompat.getColor(this, R.color.lapis_lazuli) -> R.style.custom_primary_lapis_lazuli
                ContextCompat.getColor(this, R.color.yale_blue) -> R.style.custom_primary_yale_blue
                ContextCompat.getColor(this, R.color.tufts_blue) -> R.style.custom_primary_tufts_blue
                ContextCompat.getColor(this, R.color.han_blue) -> R.style.custom_primary_han_blue
                ContextCompat.getColor(this, R.color.ucla_blue) -> R.style.custom_primary_ucla_blue
                ContextCompat.getColor(this, R.color.spanish_blue) -> R.style.custom_primary_spanish_blue
                ContextCompat.getColor(this, R.color.periwinkle) -> R.style.custom_primary_periwinkle
                ContextCompat.getColor(this, R.color.lavender) -> R.style.custom_primary_lavender
                ContextCompat.getColor(this, R.color.vista_blue) -> R.style.custom_primary_vista_blue
                ContextCompat.getColor(this, R.color.air_force_blue) -> R.style.custom_primary_air_force_blue
                ContextCompat.getColor(this, R.color.cadet_blue) -> R.style.custom_primary_cadet_blue
                ContextCompat.getColor(this, R.color.teal_blue) -> R.style.custom_primary_teal_blue
                ContextCompat.getColor(this, R.color.blue_lotus) -> R.style.custom_primary_blue_lotus
                ContextCompat.getColor(this, R.color.majorelle_blue) -> R.style.custom_primary_majorelle_blue
                ContextCompat.getColor(this, R.color.persian_blue) -> R.style.custom_primary_persian_blue
                ContextCompat.getColor(this, R.color.dark_sapphire) -> R.style.custom_primary_dark_sapphire
                ContextCompat.getColor(this, R.color.resolution_blue) -> R.style.custom_primary_resolution_blue
                ContextCompat.getColor(this, R.color.absolute_zero) -> R.style.custom_primary_absolute_zero
                ContextCompat.getColor(this, R.color.ocean_blue) -> R.style.custom_primary_ocean_blue
                ContextCompat.getColor(this, R.color.deep_purple) -> R.style.custom_primary_deep_purple
                ContextCompat.getColor(this, R.color.deep_purple_700) -> R.style.custom_primary_deep_purple_700
                ContextCompat.getColor(this, R.color.deep_purple_a200) -> R.style.custom_primary_deep_purple_a200
                ContextCompat.getColor(this, R.color.electric_violet) -> R.style.custom_primary_electric_violet
                ContextCompat.getColor(this, R.color.medium_slate_blue) -> R.style.custom_primary_medium_slate_blue
                ContextCompat.getColor(this, R.color.medium_purple) -> R.style.custom_primary_medium_purple
                ContextCompat.getColor(this, R.color.slate_orchid) -> R.style.custom_primary_slate_orchid
                ContextCompat.getColor(this, R.color.deep_indigo) -> R.style.custom_primary_deep_indigo
                ContextCompat.getColor(this, R.color.lavender_twilight) -> R.style.custom_primary_lavender_twilight
                ContextCompat.getColor(this, R.color.medium_orchid) -> R.style.custom_primary_medium_orchid
                ContextCompat.getColor(this, R.color.neon_orchid) -> R.style.custom_primary_neon_orchid
                ContextCompat.getColor(this, R.color.velvet_plum) -> R.style.custom_primary_velvet_plum
                ContextCompat.getColor(this, R.color.purple) -> R.style.custom_primary_purple
                ContextCompat.getColor(this, R.color.purple_400) -> R.style.custom_primary_purple_400
                ContextCompat.getColor(this, R.color.purple_200) -> R.style.custom_primary_purple_200
                ContextCompat.getColor(this, R.color.purple_100) -> R.style.custom_primary_purple_100
                ContextCompat.getColor(this, R.color.violet) -> R.style.custom_primary_violet
                ContextCompat.getColor(this, R.color.purple_plum) -> R.style.custom_primary_purple_plum
                ContextCompat.getColor(this, R.color.heliotrope) -> R.style.custom_primary_heliotrope
                ContextCompat.getColor(this, R.color.mauve) -> R.style.custom_primary_mauve
                ContextCompat.getColor(this, R.color.wisteria) -> R.style.custom_primary_wisteria
                ContextCompat.getColor(this, R.color.thistle) -> R.style.custom_primary_thistle
                ContextCompat.getColor(this, R.color.plum) -> R.style.custom_primary_plum
                ContextCompat.getColor(this, R.color.royal_orchid) -> R.style.custom_primary_royal_orchid
                ContextCompat.getColor(this, R.color.amethyst) -> R.style.custom_primary_amethyst
                ContextCompat.getColor(this, R.color.byzantium) -> R.style.custom_primary_byzantium
                ContextCompat.getColor(this, R.color.tyrian_purple) -> R.style.custom_primary_tyrian_purple
                ContextCompat.getColor(this, R.color.pansy_purple) -> R.style.custom_primary_pansy_purple
                ContextCompat.getColor(this, R.color.palatinate_purple) -> R.style.custom_primary_palatinate_purple
                ContextCompat.getColor(this, R.color.eggplant) -> R.style.custom_primary_eggplant
                ContextCompat.getColor(this, R.color.mulberry) -> R.style.custom_primary_mulberry
                ContextCompat.getColor(this, R.color.phlox) -> R.style.custom_primary_phlox
                ContextCompat.getColor(this, R.color.persian_indigo) -> R.style.custom_primary_persian_indigo
                ContextCompat.getColor(this, R.color.indigo_dye) -> R.style.custom_primary_indigo_dye
                ContextCompat.getColor(this, R.color.veronica) -> R.style.custom_primary_veronica
                ContextCompat.getColor(this, R.color.medium_violet_red) -> R.style.custom_primary_medium_violet_red
                ContextCompat.getColor(this, R.color.deep_pink) -> R.style.custom_primary_deep_pink
                ContextCompat.getColor(this, R.color.hot_pink) -> R.style.custom_primary_hot_pink
                ContextCompat.getColor(this, R.color.pink_accent) -> R.style.custom_primary_pink_accent
                ContextCompat.getColor(this, R.color.pink) -> R.style.custom_primary_pink
                ContextCompat.getColor(this, R.color.pink_300) -> R.style.custom_primary_pink_300
                ContextCompat.getColor(this, R.color.pink_100) -> R.style.custom_primary_pink_100
                ContextCompat.getColor(this, R.color.pale_violet_red) -> R.style.custom_primary_pale_violet_red
                ContextCompat.getColor(this, R.color.misty_rose) -> R.style.custom_primary_misty_rose
                ContextCompat.getColor(this, R.color.magenta) -> R.style.custom_primary_magenta
                ContextCompat.getColor(this, R.color.fuchsia_rose) -> R.style.custom_primary_fuchsia_rose
                ContextCompat.getColor(this, R.color.rose) -> R.style.custom_primary_rose
                ContextCompat.getColor(this, R.color.rose_madder) -> R.style.custom_primary_rose_madder
                ContextCompat.getColor(this, R.color.blush) -> R.style.custom_primary_blush
                ContextCompat.getColor(this, R.color.carnation_pink) -> R.style.custom_primary_carnation_pink
                ContextCompat.getColor(this, R.color.lavender_rose) -> R.style.custom_primary_lavender_rose
                ContextCompat.getColor(this, R.color.baker_miller_pink) -> R.style.custom_primary_baker_miller_pink
                ContextCompat.getColor(this, R.color.tickle_me_pink) -> R.style.custom_primary_tickle_me_pink
                ContextCompat.getColor(this, R.color.hollywood_cerise) -> R.style.custom_primary_hollywood_cerise
                ContextCompat.getColor(this, R.color.neon_pink) -> R.style.custom_primary_neon_pink
                ContextCompat.getColor(this, R.color.salmon) -> R.style.custom_primary_salmon
                ContextCompat.getColor(this, R.color.light_salmon) -> R.style.custom_primary_light_salmon
                ContextCompat.getColor(this, R.color.dark_salmon) -> R.style.custom_primary_dark_salmon
                ContextCompat.getColor(this, R.color.coral_pink) -> R.style.custom_primary_coral_pink
                ContextCompat.getColor(this, R.color.light_coral) -> R.style.custom_primary_light_coral
                ContextCompat.getColor(this, R.color.gainsboro) -> R.style.custom_primary_gainsboro
                ContextCompat.getColor(this, R.color.silver) -> R.style.custom_primary_silver
                ContextCompat.getColor(this, R.color.gray_shade) -> R.style.custom_primary_gray_shade
                ContextCompat.getColor(this, R.color.blue_grey) -> R.style.custom_primary_blue_grey
                ContextCompat.getColor(this, R.color.blue_grey_700) -> R.style.custom_primary_blue_grey_700
                ContextCompat.getColor(this, R.color.blue_grey_900) -> R.style.custom_primary_blue_grey_900
                ContextCompat.getColor(this, R.color.charcoal) -> R.style.custom_primary_charcoal
                ContextCompat.getColor(this, R.color.slate_gray) -> R.style.custom_primary_slate_gray
                ContextCompat.getColor(this, R.color.dark_slate_gray) -> R.style.custom_primary_dark_slate_gray
                ContextCompat.getColor(this, R.color.dim_gray) -> R.style.custom_primary_dim_gray
                ContextCompat.getColor(this, R.color.light_gray) -> R.style.custom_primary_light_gray
                ContextCompat.getColor(this, R.color.white_smoke) -> R.style.custom_primary_white_smoke
                ContextCompat.getColor(this, R.color.snow) -> R.style.custom_primary_snow
                ContextCompat.getColor(this, R.color.ghost_white) -> R.style.custom_primary_ghost_white
                ContextCompat.getColor(this, R.color.ivory) -> R.style.custom_primary_ivory
                ContextCompat.getColor(this, R.color.beige) -> R.style.custom_primary_beige
                ContextCompat.getColor(this, R.color.platinum) -> R.style.custom_primary_platinum
                ContextCompat.getColor(this, R.color.gunmetal) -> R.style.custom_primary_gunmetal
                ContextCompat.getColor(this, R.color.onyx) -> R.style.custom_primary_onyx
                ContextCompat.getColor(this, R.color.jet) -> R.style.custom_primary_jet
                ContextCompat.getColor(this, R.color.ash_gray) -> R.style.custom_primary_ash_gray
                ContextCompat.getColor(this, R.color.pure_black) -> R.style.custom_primary_pure_black
                ContextCompat.getColor(this, R.color.pure_white) -> R.style.custom_primary_pure_white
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
                ContextCompat.getColor(this, R.color.maroon) -> R.style.custom_surface_maroon
                ContextCompat.getColor(this, R.color.brown) -> R.style.custom_surface_brown
                ContextCompat.getColor(this, R.color.dark_red) -> R.style.custom_surface_dark_red
                ContextCompat.getColor(this, R.color.firebrick) -> R.style.custom_surface_firebrick
                ContextCompat.getColor(this, R.color.crimson_blaze) -> R.style.custom_surface_crimson_blaze
                ContextCompat.getColor(this, R.color.indian_red) -> R.style.custom_surface_indian_red
                ContextCompat.getColor(this, R.color.ruby_mirage) -> R.style.custom_surface_ruby_mirage
                ContextCompat.getColor(this, R.color.alizarin_crimson) -> R.style.custom_surface_alizarin_crimson
                ContextCompat.getColor(this, R.color.cardinal_red) -> R.style.custom_surface_cardinal_red
                ContextCompat.getColor(this, R.color.cherry_red) -> R.style.custom_surface_cherry_red
                ContextCompat.getColor(this, R.color.brick_red) -> R.style.custom_surface_brick_red
                ContextCompat.getColor(this, R.color.venetian_red) -> R.style.custom_surface_venetian_red
                ContextCompat.getColor(this, R.color.garnet) -> R.style.custom_surface_garnet
                ContextCompat.getColor(this, R.color.sangria) -> R.style.custom_surface_sangria
                ContextCompat.getColor(this, R.color.burgundy) -> R.style.custom_surface_burgundy
                ContextCompat.getColor(this, R.color.bordeaux) -> R.style.custom_surface_bordeaux
                ContextCompat.getColor(this, R.color.wine) -> R.style.custom_surface_wine
                ContextCompat.getColor(this, R.color.claret) -> R.style.custom_surface_claret
                ContextCompat.getColor(this, R.color.redwood) -> R.style.custom_surface_redwood
                ContextCompat.getColor(this, R.color.rust) -> R.style.custom_surface_rust
                ContextCompat.getColor(this, R.color.bittersweet) -> R.style.custom_surface_bittersweet
                ContextCompat.getColor(this, R.color.coral_red) -> R.style.custom_surface_coral_red
                ContextCompat.getColor(this, R.color.vivid_red) -> R.style.custom_surface_vivid_red
                ContextCompat.getColor(this, R.color.tomato) -> R.style.custom_surface_tomato
                ContextCompat.getColor(this, R.color.vermilion) -> R.style.custom_surface_vermilion
                ContextCompat.getColor(this, R.color.rosewood) -> R.style.custom_surface_rosewood
                ContextCompat.getColor(this, R.color.sunset_coral) -> R.style.custom_surface_sunset_coral
                ContextCompat.getColor(this, R.color.coral_reef) -> R.style.custom_surface_coral_reef
                ContextCompat.getColor(this, R.color.orange_red) -> R.style.custom_surface_orange_red
                ContextCompat.getColor(this, R.color.dark_orange) -> R.style.custom_surface_dark_orange
                ContextCompat.getColor(this, R.color.tangerine_dream) -> R.style.custom_surface_tangerine_dream
                ContextCompat.getColor(this, R.color.deep_orange) -> R.style.custom_surface_deep_orange
                ContextCompat.getColor(this, R.color.electric_amber) -> R.style.custom_surface_electric_amber
                ContextCompat.getColor(this, R.color.amber) -> R.style.custom_surface_amber
                ContextCompat.getColor(this, R.color.amber_deep) -> R.style.custom_surface_amber_deep
                ContextCompat.getColor(this, R.color.vivid_amber) -> R.style.custom_surface_vivid_amber
                ContextCompat.getColor(this, R.color.amber_gold) -> R.style.custom_surface_amber_gold
                ContextCompat.getColor(this, R.color.golden_sunburst) -> R.style.custom_surface_golden_sunburst
                ContextCompat.getColor(this, R.color.mandarin) -> R.style.custom_surface_mandarin
                ContextCompat.getColor(this, R.color.persimmon) -> R.style.custom_surface_persimmon
                ContextCompat.getColor(this, R.color.flame) -> R.style.custom_surface_flame
                ContextCompat.getColor(this, R.color.pumpkin) -> R.style.custom_surface_pumpkin
                ContextCompat.getColor(this, R.color.carrot_orange) -> R.style.custom_surface_carrot_orange
                ContextCompat.getColor(this, R.color.apricot) -> R.style.custom_surface_apricot
                ContextCompat.getColor(this, R.color.peach) -> R.style.custom_surface_peach
                ContextCompat.getColor(this, R.color.honeyed_peach) -> R.style.custom_surface_honeyed_peach
                ContextCompat.getColor(this, R.color.papaya_whip) -> R.style.custom_surface_papaya_whip
                ContextCompat.getColor(this, R.color.cantaloupe) -> R.style.custom_surface_cantaloupe
                ContextCompat.getColor(this, R.color.butterscotch) -> R.style.custom_surface_butterscotch
                ContextCompat.getColor(this, R.color.safety_orange) -> R.style.custom_surface_safety_orange
                ContextCompat.getColor(this, R.color.blaze_orange) -> R.style.custom_surface_blaze_orange
                ContextCompat.getColor(this, R.color.cadmium_orange) -> R.style.custom_surface_cadmium_orange
                ContextCompat.getColor(this, R.color.neon_orange) -> R.style.custom_surface_neon_orange
                ContextCompat.getColor(this, R.color.burnt_orange) -> R.style.custom_surface_burnt_orange
                ContextCompat.getColor(this, R.color.terra_cotta) -> R.style.custom_surface_terra_cotta
                ContextCompat.getColor(this, R.color.copper) -> R.style.custom_surface_copper
                ContextCompat.getColor(this, R.color.goldenrod) -> R.style.custom_surface_goldenrod
                ContextCompat.getColor(this, R.color.dark_goldenrod) -> R.style.custom_surface_dark_goldenrod
                ContextCompat.getColor(this, R.color.pale_goldenrod) -> R.style.custom_surface_pale_goldenrod
                ContextCompat.getColor(this, R.color.khaki) -> R.style.custom_surface_khaki
                ContextCompat.getColor(this, R.color.dark_khaki) -> R.style.custom_surface_dark_khaki
                ContextCompat.getColor(this, R.color.lemon_chiffon) -> R.style.custom_surface_lemon_chiffon
                ContextCompat.getColor(this, R.color.cornsilk) -> R.style.custom_surface_cornsilk
                ContextCompat.getColor(this, R.color.moccasin) -> R.style.custom_surface_moccasin
                ContextCompat.getColor(this, R.color.navajo_white) -> R.style.custom_surface_navajo_white
                ContextCompat.getColor(this, R.color.wheat) -> R.style.custom_surface_wheat
                ContextCompat.getColor(this, R.color.cosmic_latte) -> R.style.custom_surface_cosmic_latte
                ContextCompat.getColor(this, R.color.canary_yellow) -> R.style.custom_surface_canary_yellow
                ContextCompat.getColor(this, R.color.lemon) -> R.style.custom_surface_lemon
                ContextCompat.getColor(this, R.color.process_yellow) -> R.style.custom_surface_process_yellow
                ContextCompat.getColor(this, R.color.metallic_gold) -> R.style.custom_surface_metallic_gold
                ContextCompat.getColor(this, R.color.old_gold) -> R.style.custom_surface_old_gold
                ContextCompat.getColor(this, R.color.flax) -> R.style.custom_surface_flax
                ContextCompat.getColor(this, R.color.cream) -> R.style.custom_surface_cream
                ContextCompat.getColor(this, R.color.champagne) -> R.style.custom_surface_champagne
                ContextCompat.getColor(this, R.color.vanilla) -> R.style.custom_surface_vanilla
                ContextCompat.getColor(this, R.color.ecru) -> R.style.custom_surface_ecru
                ContextCompat.getColor(this, R.color.buff) -> R.style.custom_surface_buff
                ContextCompat.getColor(this, R.color.mustard) -> R.style.custom_surface_mustard
                ContextCompat.getColor(this, R.color.cyber_yellow) -> R.style.custom_surface_cyber_yellow
                ContextCompat.getColor(this, R.color.selective_yellow) -> R.style.custom_surface_selective_yellow
                ContextCompat.getColor(this, R.color.school_bus_yellow) -> R.style.custom_surface_school_bus_yellow
                ContextCompat.getColor(this, R.color.banana_yellow) -> R.style.custom_surface_banana_yellow
                ContextCompat.getColor(this, R.color.maize) -> R.style.custom_surface_maize
                ContextCompat.getColor(this, R.color.citrine) -> R.style.custom_surface_citrine
                ContextCompat.getColor(this, R.color.green_yellow) -> R.style.custom_surface_green_yellow
                ContextCompat.getColor(this, R.color.cyber_lime) -> R.style.custom_surface_cyber_lime
                ContextCompat.getColor(this, R.color.lime_accent) -> R.style.custom_surface_lime_accent
                ContextCompat.getColor(this, R.color.light_green_accent) -> R.style.custom_surface_light_green_accent
                ContextCompat.getColor(this, R.color.lime_green) -> R.style.custom_surface_lime_green
                ContextCompat.getColor(this, R.color.chartreuse) -> R.style.custom_surface_chartreuse
                ContextCompat.getColor(this, R.color.traditional_chartreuse) -> R.style.custom_surface_traditional_chartreuse
                ContextCompat.getColor(this, R.color.lime) -> R.style.custom_surface_lime
                ContextCompat.getColor(this, R.color.electric_lime) -> R.style.custom_surface_electric_lime
                ContextCompat.getColor(this, R.color.pear) -> R.style.custom_surface_pear
                ContextCompat.getColor(this, R.color.spring_bud) -> R.style.custom_surface_spring_bud
                ContextCompat.getColor(this, R.color.apple_green) -> R.style.custom_surface_apple_green
                ContextCompat.getColor(this, R.color.yellow_green) -> R.style.custom_surface_yellow_green
                ContextCompat.getColor(this, R.color.olive_drab) -> R.style.custom_surface_olive_drab
                ContextCompat.getColor(this, R.color.dark_olive_green) -> R.style.custom_surface_dark_olive_green
                ContextCompat.getColor(this, R.color.olive) -> R.style.custom_surface_olive
                ContextCompat.getColor(this, R.color.moss_green) -> R.style.custom_surface_moss_green
                ContextCompat.getColor(this, R.color.sage) -> R.style.custom_surface_sage
                ContextCompat.getColor(this, R.color.asparagus) -> R.style.custom_surface_asparagus
                ContextCompat.getColor(this, R.color.artichoke) -> R.style.custom_surface_artichoke
                ContextCompat.getColor(this, R.color.dark_green) -> R.style.custom_surface_dark_green
                ContextCompat.getColor(this, R.color.forest_green) -> R.style.custom_surface_forest_green
                ContextCompat.getColor(this, R.color.emerald_green) -> R.style.custom_surface_emerald_green
                ContextCompat.getColor(this, R.color.green_700) -> R.style.custom_surface_green_700
                ContextCompat.getColor(this, R.color.material_green) -> R.style.custom_surface_material_green
                ContextCompat.getColor(this, R.color.light_green_300) -> R.style.custom_surface_light_green_300
                ContextCompat.getColor(this, R.color.light_green_200) -> R.style.custom_surface_light_green_200
                ContextCompat.getColor(this, R.color.emerald_mist) -> R.style.custom_surface_emerald_mist
                ContextCompat.getColor(this, R.color.spring_green) -> R.style.custom_surface_spring_green
                ContextCompat.getColor(this, R.color.medium_spring_green) -> R.style.custom_surface_medium_spring_green
                ContextCompat.getColor(this, R.color.sea_green) -> R.style.custom_surface_sea_green
                ContextCompat.getColor(this, R.color.pine_needle) -> R.style.custom_surface_pine_needle
                ContextCompat.getColor(this, R.color.hunter_green) -> R.style.custom_surface_hunter_green
                ContextCompat.getColor(this, R.color.bottle_green) -> R.style.custom_surface_bottle_green
                ContextCompat.getColor(this, R.color.jade) -> R.style.custom_surface_jade
                ContextCompat.getColor(this, R.color.malachite) -> R.style.custom_surface_malachite
                ContextCompat.getColor(this, R.color.mint) -> R.style.custom_surface_mint
                ContextCompat.getColor(this, R.color.spearmint) -> R.style.custom_surface_spearmint
                ContextCompat.getColor(this, R.color.seafoam_green) -> R.style.custom_surface_seafoam_green
                ContextCompat.getColor(this, R.color.pistachio) -> R.style.custom_surface_pistachio
                ContextCompat.getColor(this, R.color.celadon) -> R.style.custom_surface_celadon
                ContextCompat.getColor(this, R.color.viridian) -> R.style.custom_surface_viridian
                ContextCompat.getColor(this, R.color.persian_green) -> R.style.custom_surface_persian_green
                ContextCompat.getColor(this, R.color.verdigris) -> R.style.custom_surface_verdigris
                ContextCompat.getColor(this, R.color.shamrock_green) -> R.style.custom_surface_shamrock_green
                ContextCompat.getColor(this, R.color.jungle_green) -> R.style.custom_surface_jungle_green
                ContextCompat.getColor(this, R.color.erin) -> R.style.custom_surface_erin
                ContextCompat.getColor(this, R.color.hookers_green) -> R.style.custom_surface_hookers_green
                ContextCompat.getColor(this, R.color.laurel_green) -> R.style.custom_surface_laurel_green
                ContextCompat.getColor(this, R.color.cambridge_green) -> R.style.custom_surface_cambridge_green
                ContextCompat.getColor(this, R.color.fern_green) -> R.style.custom_surface_fern_green
                ContextCompat.getColor(this, R.color.pakistan_green) -> R.style.custom_surface_pakistan_green
                ContextCompat.getColor(this, R.color.sacramento_state_green) -> R.style.custom_surface_sacramento_state_green
                ContextCompat.getColor(this, R.color.brunswick_green) -> R.style.custom_surface_brunswick_green
                ContextCompat.getColor(this, R.color.zomp) -> R.style.custom_surface_zomp
                ContextCompat.getColor(this, R.color.medium_aquamarine) -> R.style.custom_surface_medium_aquamarine
                ContextCompat.getColor(this, R.color.light_sea_green) -> R.style.custom_surface_light_sea_green
                ContextCompat.getColor(this, R.color.mystic_teal) -> R.style.custom_surface_mystic_teal
                ContextCompat.getColor(this, R.color.teal) -> R.style.custom_surface_teal
                ContextCompat.getColor(this, R.color.cyan_800) -> R.style.custom_surface_cyan_800
                ContextCompat.getColor(this, R.color.cyan_600) -> R.style.custom_surface_cyan_600
                ContextCompat.getColor(this, R.color.cyan) -> R.style.custom_surface_cyan
                ContextCompat.getColor(this, R.color.dark_turquoise) -> R.style.custom_surface_dark_turquoise
                ContextCompat.getColor(this, R.color.medium_turquoise) -> R.style.custom_surface_medium_turquoise
                ContextCompat.getColor(this, R.color.turquoise) -> R.style.custom_surface_turquoise
                ContextCompat.getColor(this, R.color.pale_turquoise) -> R.style.custom_surface_pale_turquoise
                ContextCompat.getColor(this, R.color.aqua_marine) -> R.style.custom_surface_aqua_marine
                ContextCompat.getColor(this, R.color.arctic_frost) -> R.style.custom_surface_arctic_frost
                ContextCompat.getColor(this, R.color.cyan_100) -> R.style.custom_surface_cyan_100
                ContextCompat.getColor(this, R.color.deep_teal) -> R.style.custom_surface_deep_teal
                ContextCompat.getColor(this, R.color.robin_egg_blue) -> R.style.custom_surface_robin_egg_blue
                ContextCompat.getColor(this, R.color.tiffany_blue) -> R.style.custom_surface_tiffany_blue
                ContextCompat.getColor(this, R.color.electric_blue) -> R.style.custom_surface_electric_blue
                ContextCompat.getColor(this, R.color.aqua) -> R.style.custom_surface_aqua
                ContextCompat.getColor(this, R.color.process_cyan) -> R.style.custom_surface_process_cyan
                ContextCompat.getColor(this, R.color.cerulean) -> R.style.custom_surface_cerulean
                ContextCompat.getColor(this, R.color.bondi_blue) -> R.style.custom_surface_bondi_blue
                ContextCompat.getColor(this, R.color.pacific_blue) -> R.style.custom_surface_pacific_blue
                ContextCompat.getColor(this, R.color.sky_blue) -> R.style.custom_surface_sky_blue
                ContextCompat.getColor(this, R.color.light_sky_blue) -> R.style.custom_surface_light_sky_blue
                ContextCompat.getColor(this, R.color.baby_blue) -> R.style.custom_surface_baby_blue
                ContextCompat.getColor(this, R.color.ice_blue) -> R.style.custom_surface_ice_blue
                ContextCompat.getColor(this, R.color.glacier_blue) -> R.style.custom_surface_glacier_blue
                ContextCompat.getColor(this, R.color.powder_blue) -> R.style.custom_surface_powder_blue
                ContextCompat.getColor(this, R.color.light_cyan) -> R.style.custom_surface_light_cyan
                ContextCompat.getColor(this, R.color.mint_cream) -> R.style.custom_surface_mint_cream
                ContextCompat.getColor(this, R.color.azure) -> R.style.custom_surface_azure
                ContextCompat.getColor(this, R.color.cobalt_blue) -> R.style.custom_surface_cobalt_blue
                ContextCompat.getColor(this, R.color.egyptian_blue) -> R.style.custom_surface_egyptian_blue
                ContextCompat.getColor(this, R.color.international_klein_blue) -> R.style.custom_surface_international_klein_blue
                ContextCompat.getColor(this, R.color.zaffre) -> R.style.custom_surface_zaffre
                ContextCompat.getColor(this, R.color.neon_blue) -> R.style.custom_surface_neon_blue
                ContextCompat.getColor(this, R.color.carolina_blue) -> R.style.custom_surface_carolina_blue
                ContextCompat.getColor(this, R.color.columbia_blue) -> R.style.custom_surface_columbia_blue
                ContextCompat.getColor(this, R.color.steel_blue) -> R.style.custom_surface_steel_blue
                ContextCompat.getColor(this, R.color.cornflower_blue) -> R.style.custom_surface_cornflower_blue
                ContextCompat.getColor(this, R.color.dodger_blue) -> R.style.custom_surface_dodger_blue
                ContextCompat.getColor(this, R.color.light_blue_accent) -> R.style.custom_surface_light_blue_accent
                ContextCompat.getColor(this, R.color.light_blue_400) -> R.style.custom_surface_light_blue_400
                ContextCompat.getColor(this, R.color.light_blue) -> R.style.custom_surface_light_blue
                ContextCompat.getColor(this, R.color.royal_blue) -> R.style.custom_surface_royal_blue
                ContextCompat.getColor(this, R.color.ocean_sapphire) -> R.style.custom_surface_ocean_sapphire
                ContextCompat.getColor(this, R.color.sapphire_glow) -> R.style.custom_surface_sapphire_glow
                ContextCompat.getColor(this, R.color.navy) -> R.style.custom_surface_navy
                ContextCompat.getColor(this, R.color.midnight_blue) -> R.style.custom_surface_midnight_blue
                ContextCompat.getColor(this, R.color.medium_blue) -> R.style.custom_surface_medium_blue
                ContextCompat.getColor(this, R.color.blue_color) -> R.style.custom_surface_blue_color
                ContextCompat.getColor(this, R.color.indigo) -> R.style.custom_surface_indigo
                ContextCompat.getColor(this, R.color.indigo_700) -> R.style.custom_surface_indigo_700
                ContextCompat.getColor(this, R.color.dark_slate_blue) -> R.style.custom_surface_dark_slate_blue
                ContextCompat.getColor(this, R.color.neon_indigo) -> R.style.custom_surface_neon_indigo
                ContextCompat.getColor(this, R.color.imperial_blue) -> R.style.custom_surface_imperial_blue
                ContextCompat.getColor(this, R.color.space_cadet) -> R.style.custom_surface_space_cadet
                ContextCompat.getColor(this, R.color.st_patrick_blue) -> R.style.custom_surface_st_patrick_blue
                ContextCompat.getColor(this, R.color.denim) -> R.style.custom_surface_denim
                ContextCompat.getColor(this, R.color.lapis_lazuli) -> R.style.custom_surface_lapis_lazuli
                ContextCompat.getColor(this, R.color.yale_blue) -> R.style.custom_surface_yale_blue
                ContextCompat.getColor(this, R.color.tufts_blue) -> R.style.custom_surface_tufts_blue
                ContextCompat.getColor(this, R.color.han_blue) -> R.style.custom_surface_han_blue
                ContextCompat.getColor(this, R.color.ucla_blue) -> R.style.custom_surface_ucla_blue
                ContextCompat.getColor(this, R.color.spanish_blue) -> R.style.custom_surface_spanish_blue
                ContextCompat.getColor(this, R.color.periwinkle) -> R.style.custom_surface_periwinkle
                ContextCompat.getColor(this, R.color.lavender) -> R.style.custom_surface_lavender
                ContextCompat.getColor(this, R.color.vista_blue) -> R.style.custom_surface_vista_blue
                ContextCompat.getColor(this, R.color.air_force_blue) -> R.style.custom_surface_air_force_blue
                ContextCompat.getColor(this, R.color.cadet_blue) -> R.style.custom_surface_cadet_blue
                ContextCompat.getColor(this, R.color.teal_blue) -> R.style.custom_surface_teal_blue
                ContextCompat.getColor(this, R.color.blue_lotus) -> R.style.custom_surface_blue_lotus
                ContextCompat.getColor(this, R.color.majorelle_blue) -> R.style.custom_surface_majorelle_blue
                ContextCompat.getColor(this, R.color.persian_blue) -> R.style.custom_surface_persian_blue
                ContextCompat.getColor(this, R.color.dark_sapphire) -> R.style.custom_surface_dark_sapphire
                ContextCompat.getColor(this, R.color.resolution_blue) -> R.style.custom_surface_resolution_blue
                ContextCompat.getColor(this, R.color.absolute_zero) -> R.style.custom_surface_absolute_zero
                ContextCompat.getColor(this, R.color.ocean_blue) -> R.style.custom_surface_ocean_blue
                ContextCompat.getColor(this, R.color.deep_purple) -> R.style.custom_surface_deep_purple
                ContextCompat.getColor(this, R.color.deep_purple_700) -> R.style.custom_surface_deep_purple_700
                ContextCompat.getColor(this, R.color.deep_purple_a200) -> R.style.custom_surface_deep_purple_a200
                ContextCompat.getColor(this, R.color.electric_violet) -> R.style.custom_surface_electric_violet
                ContextCompat.getColor(this, R.color.medium_slate_blue) -> R.style.custom_surface_medium_slate_blue
                ContextCompat.getColor(this, R.color.medium_purple) -> R.style.custom_surface_medium_purple
                ContextCompat.getColor(this, R.color.slate_orchid) -> R.style.custom_surface_slate_orchid
                ContextCompat.getColor(this, R.color.deep_indigo) -> R.style.custom_surface_deep_indigo
                ContextCompat.getColor(this, R.color.lavender_twilight) -> R.style.custom_surface_lavender_twilight
                ContextCompat.getColor(this, R.color.medium_orchid) -> R.style.custom_surface_medium_orchid
                ContextCompat.getColor(this, R.color.neon_orchid) -> R.style.custom_surface_neon_orchid
                ContextCompat.getColor(this, R.color.velvet_plum) -> R.style.custom_surface_velvet_plum
                ContextCompat.getColor(this, R.color.purple) -> R.style.custom_surface_purple
                ContextCompat.getColor(this, R.color.purple_400) -> R.style.custom_surface_purple_400
                ContextCompat.getColor(this, R.color.purple_200) -> R.style.custom_surface_purple_200
                ContextCompat.getColor(this, R.color.purple_100) -> R.style.custom_surface_purple_100
                ContextCompat.getColor(this, R.color.violet) -> R.style.custom_surface_violet
                ContextCompat.getColor(this, R.color.purple_plum) -> R.style.custom_surface_purple_plum
                ContextCompat.getColor(this, R.color.heliotrope) -> R.style.custom_surface_heliotrope
                ContextCompat.getColor(this, R.color.mauve) -> R.style.custom_surface_mauve
                ContextCompat.getColor(this, R.color.wisteria) -> R.style.custom_surface_wisteria
                ContextCompat.getColor(this, R.color.thistle) -> R.style.custom_surface_thistle
                ContextCompat.getColor(this, R.color.plum) -> R.style.custom_surface_plum
                ContextCompat.getColor(this, R.color.royal_orchid) -> R.style.custom_surface_royal_orchid
                ContextCompat.getColor(this, R.color.amethyst) -> R.style.custom_surface_amethyst
                ContextCompat.getColor(this, R.color.byzantium) -> R.style.custom_surface_byzantium
                ContextCompat.getColor(this, R.color.tyrian_purple) -> R.style.custom_surface_tyrian_purple
                ContextCompat.getColor(this, R.color.pansy_purple) -> R.style.custom_surface_pansy_purple
                ContextCompat.getColor(this, R.color.palatinate_purple) -> R.style.custom_surface_palatinate_purple
                ContextCompat.getColor(this, R.color.eggplant) -> R.style.custom_surface_eggplant
                ContextCompat.getColor(this, R.color.mulberry) -> R.style.custom_surface_mulberry
                ContextCompat.getColor(this, R.color.phlox) -> R.style.custom_surface_phlox
                ContextCompat.getColor(this, R.color.persian_indigo) -> R.style.custom_surface_persian_indigo
                ContextCompat.getColor(this, R.color.indigo_dye) -> R.style.custom_surface_indigo_dye
                ContextCompat.getColor(this, R.color.veronica) -> R.style.custom_surface_veronica
                ContextCompat.getColor(this, R.color.medium_violet_red) -> R.style.custom_surface_medium_violet_red
                ContextCompat.getColor(this, R.color.deep_pink) -> R.style.custom_surface_deep_pink
                ContextCompat.getColor(this, R.color.hot_pink) -> R.style.custom_surface_hot_pink
                ContextCompat.getColor(this, R.color.pink_accent) -> R.style.custom_surface_pink_accent
                ContextCompat.getColor(this, R.color.pink) -> R.style.custom_surface_pink
                ContextCompat.getColor(this, R.color.pink_300) -> R.style.custom_surface_pink_300
                ContextCompat.getColor(this, R.color.pink_100) -> R.style.custom_surface_pink_100
                ContextCompat.getColor(this, R.color.pale_violet_red) -> R.style.custom_surface_pale_violet_red
                ContextCompat.getColor(this, R.color.misty_rose) -> R.style.custom_surface_misty_rose
                ContextCompat.getColor(this, R.color.magenta) -> R.style.custom_surface_magenta
                ContextCompat.getColor(this, R.color.fuchsia_rose) -> R.style.custom_surface_fuchsia_rose
                ContextCompat.getColor(this, R.color.rose) -> R.style.custom_surface_rose
                ContextCompat.getColor(this, R.color.rose_madder) -> R.style.custom_surface_rose_madder
                ContextCompat.getColor(this, R.color.blush) -> R.style.custom_surface_blush
                ContextCompat.getColor(this, R.color.carnation_pink) -> R.style.custom_surface_carnation_pink
                ContextCompat.getColor(this, R.color.lavender_rose) -> R.style.custom_surface_lavender_rose
                ContextCompat.getColor(this, R.color.baker_miller_pink) -> R.style.custom_surface_baker_miller_pink
                ContextCompat.getColor(this, R.color.tickle_me_pink) -> R.style.custom_surface_tickle_me_pink
                ContextCompat.getColor(this, R.color.hollywood_cerise) -> R.style.custom_surface_hollywood_cerise
                ContextCompat.getColor(this, R.color.neon_pink) -> R.style.custom_surface_neon_pink
                ContextCompat.getColor(this, R.color.salmon) -> R.style.custom_surface_salmon
                ContextCompat.getColor(this, R.color.light_salmon) -> R.style.custom_surface_light_salmon
                ContextCompat.getColor(this, R.color.dark_salmon) -> R.style.custom_surface_dark_salmon
                ContextCompat.getColor(this, R.color.coral_pink) -> R.style.custom_surface_coral_pink
                ContextCompat.getColor(this, R.color.light_coral) -> R.style.custom_surface_light_coral
                ContextCompat.getColor(this, R.color.gainsboro) -> R.style.custom_surface_gainsboro
                ContextCompat.getColor(this, R.color.silver) -> R.style.custom_surface_silver
                ContextCompat.getColor(this, R.color.gray_shade) -> R.style.custom_surface_gray_shade
                ContextCompat.getColor(this, R.color.blue_grey) -> R.style.custom_surface_blue_grey
                ContextCompat.getColor(this, R.color.blue_grey_700) -> R.style.custom_surface_blue_grey_700
                ContextCompat.getColor(this, R.color.blue_grey_900) -> R.style.custom_surface_blue_grey_900
                ContextCompat.getColor(this, R.color.charcoal) -> R.style.custom_surface_charcoal
                ContextCompat.getColor(this, R.color.slate_gray) -> R.style.custom_surface_slate_gray
                ContextCompat.getColor(this, R.color.dark_slate_gray) -> R.style.custom_surface_dark_slate_gray
                ContextCompat.getColor(this, R.color.dim_gray) -> R.style.custom_surface_dim_gray
                ContextCompat.getColor(this, R.color.light_gray) -> R.style.custom_surface_light_gray
                ContextCompat.getColor(this, R.color.white_smoke) -> R.style.custom_surface_white_smoke
                ContextCompat.getColor(this, R.color.snow) -> R.style.custom_surface_snow
                ContextCompat.getColor(this, R.color.ghost_white) -> R.style.custom_surface_ghost_white
                ContextCompat.getColor(this, R.color.ivory) -> R.style.custom_surface_ivory
                ContextCompat.getColor(this, R.color.beige) -> R.style.custom_surface_beige
                ContextCompat.getColor(this, R.color.platinum) -> R.style.custom_surface_platinum
                ContextCompat.getColor(this, R.color.gunmetal) -> R.style.custom_surface_gunmetal
                ContextCompat.getColor(this, R.color.onyx) -> R.style.custom_surface_onyx
                ContextCompat.getColor(this, R.color.jet) -> R.style.custom_surface_jet
                ContextCompat.getColor(this, R.color.ash_gray) -> R.style.custom_surface_ash_gray
                ContextCompat.getColor(this, R.color.pure_black) -> R.style.custom_surface_pure_black
                ContextCompat.getColor(this, R.color.pure_white) -> R.style.custom_surface_pure_white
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
                ContextCompat.getColor(this, R.color.maroon) -> R.style.custom_highlight_maroon
                ContextCompat.getColor(this, R.color.brown) -> R.style.custom_highlight_brown
                ContextCompat.getColor(this, R.color.dark_red) -> R.style.custom_highlight_dark_red
                ContextCompat.getColor(this, R.color.firebrick) -> R.style.custom_highlight_firebrick
                ContextCompat.getColor(this, R.color.crimson_blaze) -> R.style.custom_highlight_crimson_blaze
                ContextCompat.getColor(this, R.color.indian_red) -> R.style.custom_highlight_indian_red
                ContextCompat.getColor(this, R.color.ruby_mirage) -> R.style.custom_highlight_ruby_mirage
                ContextCompat.getColor(this, R.color.alizarin_crimson) -> R.style.custom_highlight_alizarin_crimson
                ContextCompat.getColor(this, R.color.cardinal_red) -> R.style.custom_highlight_cardinal_red
                ContextCompat.getColor(this, R.color.cherry_red) -> R.style.custom_highlight_cherry_red
                ContextCompat.getColor(this, R.color.brick_red) -> R.style.custom_highlight_brick_red
                ContextCompat.getColor(this, R.color.venetian_red) -> R.style.custom_highlight_venetian_red
                ContextCompat.getColor(this, R.color.garnet) -> R.style.custom_highlight_garnet
                ContextCompat.getColor(this, R.color.sangria) -> R.style.custom_highlight_sangria
                ContextCompat.getColor(this, R.color.burgundy) -> R.style.custom_highlight_burgundy
                ContextCompat.getColor(this, R.color.bordeaux) -> R.style.custom_highlight_bordeaux
                ContextCompat.getColor(this, R.color.wine) -> R.style.custom_highlight_wine
                ContextCompat.getColor(this, R.color.claret) -> R.style.custom_highlight_claret
                ContextCompat.getColor(this, R.color.redwood) -> R.style.custom_highlight_redwood
                ContextCompat.getColor(this, R.color.rust) -> R.style.custom_highlight_rust
                ContextCompat.getColor(this, R.color.bittersweet) -> R.style.custom_highlight_bittersweet
                ContextCompat.getColor(this, R.color.coral_red) -> R.style.custom_highlight_coral_red
                ContextCompat.getColor(this, R.color.vivid_red) -> R.style.custom_highlight_vivid_red
                ContextCompat.getColor(this, R.color.tomato) -> R.style.custom_highlight_tomato
                ContextCompat.getColor(this, R.color.vermilion) -> R.style.custom_highlight_vermilion
                ContextCompat.getColor(this, R.color.rosewood) -> R.style.custom_highlight_rosewood
                ContextCompat.getColor(this, R.color.sunset_coral) -> R.style.custom_highlight_sunset_coral
                ContextCompat.getColor(this, R.color.coral_reef) -> R.style.custom_highlight_coral_reef
                ContextCompat.getColor(this, R.color.orange_red) -> R.style.custom_highlight_orange_red
                ContextCompat.getColor(this, R.color.dark_orange) -> R.style.custom_highlight_dark_orange
                ContextCompat.getColor(this, R.color.tangerine_dream) -> R.style.custom_highlight_tangerine_dream
                ContextCompat.getColor(this, R.color.deep_orange) -> R.style.custom_highlight_deep_orange
                ContextCompat.getColor(this, R.color.electric_amber) -> R.style.custom_highlight_electric_amber
                ContextCompat.getColor(this, R.color.amber) -> R.style.custom_highlight_amber
                ContextCompat.getColor(this, R.color.amber_deep) -> R.style.custom_highlight_amber_deep
                ContextCompat.getColor(this, R.color.vivid_amber) -> R.style.custom_highlight_vivid_amber
                ContextCompat.getColor(this, R.color.amber_gold) -> R.style.custom_highlight_amber_gold
                ContextCompat.getColor(this, R.color.golden_sunburst) -> R.style.custom_highlight_golden_sunburst
                ContextCompat.getColor(this, R.color.mandarin) -> R.style.custom_highlight_mandarin
                ContextCompat.getColor(this, R.color.persimmon) -> R.style.custom_highlight_persimmon
                ContextCompat.getColor(this, R.color.flame) -> R.style.custom_highlight_flame
                ContextCompat.getColor(this, R.color.pumpkin) -> R.style.custom_highlight_pumpkin
                ContextCompat.getColor(this, R.color.carrot_orange) -> R.style.custom_highlight_carrot_orange
                ContextCompat.getColor(this, R.color.apricot) -> R.style.custom_highlight_apricot
                ContextCompat.getColor(this, R.color.peach) -> R.style.custom_highlight_peach
                ContextCompat.getColor(this, R.color.honeyed_peach) -> R.style.custom_highlight_honeyed_peach
                ContextCompat.getColor(this, R.color.papaya_whip) -> R.style.custom_highlight_papaya_whip
                ContextCompat.getColor(this, R.color.cantaloupe) -> R.style.custom_highlight_cantaloupe
                ContextCompat.getColor(this, R.color.butterscotch) -> R.style.custom_highlight_butterscotch
                ContextCompat.getColor(this, R.color.safety_orange) -> R.style.custom_highlight_safety_orange
                ContextCompat.getColor(this, R.color.blaze_orange) -> R.style.custom_highlight_blaze_orange
                ContextCompat.getColor(this, R.color.cadmium_orange) -> R.style.custom_highlight_cadmium_orange
                ContextCompat.getColor(this, R.color.neon_orange) -> R.style.custom_highlight_neon_orange
                ContextCompat.getColor(this, R.color.burnt_orange) -> R.style.custom_highlight_burnt_orange
                ContextCompat.getColor(this, R.color.terra_cotta) -> R.style.custom_highlight_terra_cotta
                ContextCompat.getColor(this, R.color.copper) -> R.style.custom_highlight_copper
                ContextCompat.getColor(this, R.color.goldenrod) -> R.style.custom_highlight_goldenrod
                ContextCompat.getColor(this, R.color.dark_goldenrod) -> R.style.custom_highlight_dark_goldenrod
                ContextCompat.getColor(this, R.color.pale_goldenrod) -> R.style.custom_highlight_pale_goldenrod
                ContextCompat.getColor(this, R.color.khaki) -> R.style.custom_highlight_khaki
                ContextCompat.getColor(this, R.color.dark_khaki) -> R.style.custom_highlight_dark_khaki
                ContextCompat.getColor(this, R.color.lemon_chiffon) -> R.style.custom_highlight_lemon_chiffon
                ContextCompat.getColor(this, R.color.cornsilk) -> R.style.custom_highlight_cornsilk
                ContextCompat.getColor(this, R.color.moccasin) -> R.style.custom_highlight_moccasin
                ContextCompat.getColor(this, R.color.navajo_white) -> R.style.custom_highlight_navajo_white
                ContextCompat.getColor(this, R.color.wheat) -> R.style.custom_highlight_wheat
                ContextCompat.getColor(this, R.color.cosmic_latte) -> R.style.custom_highlight_cosmic_latte
                ContextCompat.getColor(this, R.color.canary_yellow) -> R.style.custom_highlight_canary_yellow
                ContextCompat.getColor(this, R.color.lemon) -> R.style.custom_highlight_lemon
                ContextCompat.getColor(this, R.color.process_yellow) -> R.style.custom_highlight_process_yellow
                ContextCompat.getColor(this, R.color.metallic_gold) -> R.style.custom_highlight_metallic_gold
                ContextCompat.getColor(this, R.color.old_gold) -> R.style.custom_highlight_old_gold
                ContextCompat.getColor(this, R.color.flax) -> R.style.custom_highlight_flax
                ContextCompat.getColor(this, R.color.cream) -> R.style.custom_highlight_cream
                ContextCompat.getColor(this, R.color.champagne) -> R.style.custom_highlight_champagne
                ContextCompat.getColor(this, R.color.vanilla) -> R.style.custom_highlight_vanilla
                ContextCompat.getColor(this, R.color.ecru) -> R.style.custom_highlight_ecru
                ContextCompat.getColor(this, R.color.buff) -> R.style.custom_highlight_buff
                ContextCompat.getColor(this, R.color.mustard) -> R.style.custom_highlight_mustard
                ContextCompat.getColor(this, R.color.cyber_yellow) -> R.style.custom_highlight_cyber_yellow
                ContextCompat.getColor(this, R.color.selective_yellow) -> R.style.custom_highlight_selective_yellow
                ContextCompat.getColor(this, R.color.school_bus_yellow) -> R.style.custom_highlight_school_bus_yellow
                ContextCompat.getColor(this, R.color.banana_yellow) -> R.style.custom_highlight_banana_yellow
                ContextCompat.getColor(this, R.color.maize) -> R.style.custom_highlight_maize
                ContextCompat.getColor(this, R.color.citrine) -> R.style.custom_highlight_citrine
                ContextCompat.getColor(this, R.color.green_yellow) -> R.style.custom_highlight_green_yellow
                ContextCompat.getColor(this, R.color.cyber_lime) -> R.style.custom_highlight_cyber_lime
                ContextCompat.getColor(this, R.color.lime_accent) -> R.style.custom_highlight_lime_accent
                ContextCompat.getColor(this, R.color.light_green_accent) -> R.style.custom_highlight_light_green_accent
                ContextCompat.getColor(this, R.color.lime_green) -> R.style.custom_highlight_lime_green
                ContextCompat.getColor(this, R.color.chartreuse) -> R.style.custom_highlight_chartreuse
                ContextCompat.getColor(this, R.color.traditional_chartreuse) -> R.style.custom_highlight_traditional_chartreuse
                ContextCompat.getColor(this, R.color.lime) -> R.style.custom_highlight_lime
                ContextCompat.getColor(this, R.color.electric_lime) -> R.style.custom_highlight_electric_lime
                ContextCompat.getColor(this, R.color.pear) -> R.style.custom_highlight_pear
                ContextCompat.getColor(this, R.color.spring_bud) -> R.style.custom_highlight_spring_bud
                ContextCompat.getColor(this, R.color.apple_green) -> R.style.custom_highlight_apple_green
                ContextCompat.getColor(this, R.color.yellow_green) -> R.style.custom_highlight_yellow_green
                ContextCompat.getColor(this, R.color.olive_drab) -> R.style.custom_highlight_olive_drab
                ContextCompat.getColor(this, R.color.dark_olive_green) -> R.style.custom_highlight_dark_olive_green
                ContextCompat.getColor(this, R.color.olive) -> R.style.custom_highlight_olive
                ContextCompat.getColor(this, R.color.moss_green) -> R.style.custom_highlight_moss_green
                ContextCompat.getColor(this, R.color.sage) -> R.style.custom_highlight_sage
                ContextCompat.getColor(this, R.color.asparagus) -> R.style.custom_highlight_asparagus
                ContextCompat.getColor(this, R.color.artichoke) -> R.style.custom_highlight_artichoke
                ContextCompat.getColor(this, R.color.dark_green) -> R.style.custom_highlight_dark_green
                ContextCompat.getColor(this, R.color.forest_green) -> R.style.custom_highlight_forest_green
                ContextCompat.getColor(this, R.color.emerald_green) -> R.style.custom_highlight_emerald_green
                ContextCompat.getColor(this, R.color.green_700) -> R.style.custom_highlight_green_700
                ContextCompat.getColor(this, R.color.material_green) -> R.style.custom_highlight_material_green
                ContextCompat.getColor(this, R.color.light_green_300) -> R.style.custom_highlight_light_green_300
                ContextCompat.getColor(this, R.color.light_green_200) -> R.style.custom_highlight_light_green_200
                ContextCompat.getColor(this, R.color.emerald_mist) -> R.style.custom_highlight_emerald_mist
                ContextCompat.getColor(this, R.color.spring_green) -> R.style.custom_highlight_spring_green
                ContextCompat.getColor(this, R.color.medium_spring_green) -> R.style.custom_highlight_medium_spring_green
                ContextCompat.getColor(this, R.color.sea_green) -> R.style.custom_highlight_sea_green
                ContextCompat.getColor(this, R.color.pine_needle) -> R.style.custom_highlight_pine_needle
                ContextCompat.getColor(this, R.color.hunter_green) -> R.style.custom_highlight_hunter_green
                ContextCompat.getColor(this, R.color.bottle_green) -> R.style.custom_highlight_bottle_green
                ContextCompat.getColor(this, R.color.jade) -> R.style.custom_highlight_jade
                ContextCompat.getColor(this, R.color.malachite) -> R.style.custom_highlight_malachite
                ContextCompat.getColor(this, R.color.mint) -> R.style.custom_highlight_mint
                ContextCompat.getColor(this, R.color.spearmint) -> R.style.custom_highlight_spearmint
                ContextCompat.getColor(this, R.color.seafoam_green) -> R.style.custom_highlight_seafoam_green
                ContextCompat.getColor(this, R.color.pistachio) -> R.style.custom_highlight_pistachio
                ContextCompat.getColor(this, R.color.celadon) -> R.style.custom_highlight_celadon
                ContextCompat.getColor(this, R.color.viridian) -> R.style.custom_highlight_viridian
                ContextCompat.getColor(this, R.color.persian_green) -> R.style.custom_highlight_persian_green
                ContextCompat.getColor(this, R.color.verdigris) -> R.style.custom_highlight_verdigris
                ContextCompat.getColor(this, R.color.shamrock_green) -> R.style.custom_highlight_shamrock_green
                ContextCompat.getColor(this, R.color.jungle_green) -> R.style.custom_highlight_jungle_green
                ContextCompat.getColor(this, R.color.erin) -> R.style.custom_highlight_erin
                ContextCompat.getColor(this, R.color.hookers_green) -> R.style.custom_highlight_hookers_green
                ContextCompat.getColor(this, R.color.laurel_green) -> R.style.custom_highlight_laurel_green
                ContextCompat.getColor(this, R.color.cambridge_green) -> R.style.custom_highlight_cambridge_green
                ContextCompat.getColor(this, R.color.fern_green) -> R.style.custom_highlight_fern_green
                ContextCompat.getColor(this, R.color.pakistan_green) -> R.style.custom_highlight_pakistan_green
                ContextCompat.getColor(this, R.color.sacramento_state_green) -> R.style.custom_highlight_sacramento_state_green
                ContextCompat.getColor(this, R.color.brunswick_green) -> R.style.custom_highlight_brunswick_green
                ContextCompat.getColor(this, R.color.zomp) -> R.style.custom_highlight_zomp
                ContextCompat.getColor(this, R.color.medium_aquamarine) -> R.style.custom_highlight_medium_aquamarine
                ContextCompat.getColor(this, R.color.light_sea_green) -> R.style.custom_highlight_light_sea_green
                ContextCompat.getColor(this, R.color.mystic_teal) -> R.style.custom_highlight_mystic_teal
                ContextCompat.getColor(this, R.color.teal) -> R.style.custom_highlight_teal
                ContextCompat.getColor(this, R.color.cyan_800) -> R.style.custom_highlight_cyan_800
                ContextCompat.getColor(this, R.color.cyan_600) -> R.style.custom_highlight_cyan_600
                ContextCompat.getColor(this, R.color.cyan) -> R.style.custom_highlight_cyan
                ContextCompat.getColor(this, R.color.dark_turquoise) -> R.style.custom_highlight_dark_turquoise
                ContextCompat.getColor(this, R.color.medium_turquoise) -> R.style.custom_highlight_medium_turquoise
                ContextCompat.getColor(this, R.color.turquoise) -> R.style.custom_highlight_turquoise
                ContextCompat.getColor(this, R.color.pale_turquoise) -> R.style.custom_highlight_pale_turquoise
                ContextCompat.getColor(this, R.color.aqua_marine) -> R.style.custom_highlight_aqua_marine
                ContextCompat.getColor(this, R.color.arctic_frost) -> R.style.custom_highlight_arctic_frost
                ContextCompat.getColor(this, R.color.cyan_100) -> R.style.custom_highlight_cyan_100
                ContextCompat.getColor(this, R.color.deep_teal) -> R.style.custom_highlight_deep_teal
                ContextCompat.getColor(this, R.color.robin_egg_blue) -> R.style.custom_highlight_robin_egg_blue
                ContextCompat.getColor(this, R.color.tiffany_blue) -> R.style.custom_highlight_tiffany_blue
                ContextCompat.getColor(this, R.color.electric_blue) -> R.style.custom_highlight_electric_blue
                ContextCompat.getColor(this, R.color.aqua) -> R.style.custom_highlight_aqua
                ContextCompat.getColor(this, R.color.process_cyan) -> R.style.custom_highlight_process_cyan
                ContextCompat.getColor(this, R.color.cerulean) -> R.style.custom_highlight_cerulean
                ContextCompat.getColor(this, R.color.bondi_blue) -> R.style.custom_highlight_bondi_blue
                ContextCompat.getColor(this, R.color.pacific_blue) -> R.style.custom_highlight_pacific_blue
                ContextCompat.getColor(this, R.color.sky_blue) -> R.style.custom_highlight_sky_blue
                ContextCompat.getColor(this, R.color.light_sky_blue) -> R.style.custom_highlight_light_sky_blue
                ContextCompat.getColor(this, R.color.baby_blue) -> R.style.custom_highlight_baby_blue
                ContextCompat.getColor(this, R.color.ice_blue) -> R.style.custom_highlight_ice_blue
                ContextCompat.getColor(this, R.color.glacier_blue) -> R.style.custom_highlight_glacier_blue
                ContextCompat.getColor(this, R.color.powder_blue) -> R.style.custom_highlight_powder_blue
                ContextCompat.getColor(this, R.color.light_cyan) -> R.style.custom_highlight_light_cyan
                ContextCompat.getColor(this, R.color.mint_cream) -> R.style.custom_highlight_mint_cream
                ContextCompat.getColor(this, R.color.azure) -> R.style.custom_highlight_azure
                ContextCompat.getColor(this, R.color.cobalt_blue) -> R.style.custom_highlight_cobalt_blue
                ContextCompat.getColor(this, R.color.egyptian_blue) -> R.style.custom_highlight_egyptian_blue
                ContextCompat.getColor(this, R.color.international_klein_blue) -> R.style.custom_highlight_international_klein_blue
                ContextCompat.getColor(this, R.color.zaffre) -> R.style.custom_highlight_zaffre
                ContextCompat.getColor(this, R.color.neon_blue) -> R.style.custom_highlight_neon_blue
                ContextCompat.getColor(this, R.color.carolina_blue) -> R.style.custom_highlight_carolina_blue
                ContextCompat.getColor(this, R.color.columbia_blue) -> R.style.custom_highlight_columbia_blue
                ContextCompat.getColor(this, R.color.steel_blue) -> R.style.custom_highlight_steel_blue
                ContextCompat.getColor(this, R.color.cornflower_blue) -> R.style.custom_highlight_cornflower_blue
                ContextCompat.getColor(this, R.color.dodger_blue) -> R.style.custom_highlight_dodger_blue
                ContextCompat.getColor(this, R.color.light_blue_accent) -> R.style.custom_highlight_light_blue_accent
                ContextCompat.getColor(this, R.color.light_blue_400) -> R.style.custom_highlight_light_blue_400
                ContextCompat.getColor(this, R.color.light_blue) -> R.style.custom_highlight_light_blue
                ContextCompat.getColor(this, R.color.royal_blue) -> R.style.custom_highlight_royal_blue
                ContextCompat.getColor(this, R.color.ocean_sapphire) -> R.style.custom_highlight_ocean_sapphire
                ContextCompat.getColor(this, R.color.sapphire_glow) -> R.style.custom_highlight_sapphire_glow
                ContextCompat.getColor(this, R.color.navy) -> R.style.custom_highlight_navy
                ContextCompat.getColor(this, R.color.midnight_blue) -> R.style.custom_highlight_midnight_blue
                ContextCompat.getColor(this, R.color.medium_blue) -> R.style.custom_highlight_medium_blue
                ContextCompat.getColor(this, R.color.blue_color) -> R.style.custom_highlight_blue_color
                ContextCompat.getColor(this, R.color.indigo) -> R.style.custom_highlight_indigo
                ContextCompat.getColor(this, R.color.indigo_700) -> R.style.custom_highlight_indigo_700
                ContextCompat.getColor(this, R.color.dark_slate_blue) -> R.style.custom_highlight_dark_slate_blue
                ContextCompat.getColor(this, R.color.neon_indigo) -> R.style.custom_highlight_neon_indigo
                ContextCompat.getColor(this, R.color.imperial_blue) -> R.style.custom_highlight_imperial_blue
                ContextCompat.getColor(this, R.color.space_cadet) -> R.style.custom_highlight_space_cadet
                ContextCompat.getColor(this, R.color.st_patrick_blue) -> R.style.custom_highlight_st_patrick_blue
                ContextCompat.getColor(this, R.color.denim) -> R.style.custom_highlight_denim
                ContextCompat.getColor(this, R.color.lapis_lazuli) -> R.style.custom_highlight_lapis_lazuli
                ContextCompat.getColor(this, R.color.yale_blue) -> R.style.custom_highlight_yale_blue
                ContextCompat.getColor(this, R.color.tufts_blue) -> R.style.custom_highlight_tufts_blue
                ContextCompat.getColor(this, R.color.han_blue) -> R.style.custom_highlight_han_blue
                ContextCompat.getColor(this, R.color.ucla_blue) -> R.style.custom_highlight_ucla_blue
                ContextCompat.getColor(this, R.color.spanish_blue) -> R.style.custom_highlight_spanish_blue
                ContextCompat.getColor(this, R.color.periwinkle) -> R.style.custom_highlight_periwinkle
                ContextCompat.getColor(this, R.color.lavender) -> R.style.custom_highlight_lavender
                ContextCompat.getColor(this, R.color.vista_blue) -> R.style.custom_highlight_vista_blue
                ContextCompat.getColor(this, R.color.air_force_blue) -> R.style.custom_highlight_air_force_blue
                ContextCompat.getColor(this, R.color.cadet_blue) -> R.style.custom_highlight_cadet_blue
                ContextCompat.getColor(this, R.color.teal_blue) -> R.style.custom_highlight_teal_blue
                ContextCompat.getColor(this, R.color.blue_lotus) -> R.style.custom_highlight_blue_lotus
                ContextCompat.getColor(this, R.color.majorelle_blue) -> R.style.custom_highlight_majorelle_blue
                ContextCompat.getColor(this, R.color.persian_blue) -> R.style.custom_highlight_persian_blue
                ContextCompat.getColor(this, R.color.dark_sapphire) -> R.style.custom_highlight_dark_sapphire
                ContextCompat.getColor(this, R.color.resolution_blue) -> R.style.custom_highlight_resolution_blue
                ContextCompat.getColor(this, R.color.absolute_zero) -> R.style.custom_highlight_absolute_zero
                ContextCompat.getColor(this, R.color.ocean_blue) -> R.style.custom_highlight_ocean_blue
                ContextCompat.getColor(this, R.color.deep_purple) -> R.style.custom_highlight_deep_purple
                ContextCompat.getColor(this, R.color.deep_purple_700) -> R.style.custom_highlight_deep_purple_700
                ContextCompat.getColor(this, R.color.deep_purple_a200) -> R.style.custom_highlight_deep_purple_a200
                ContextCompat.getColor(this, R.color.electric_violet) -> R.style.custom_highlight_electric_violet
                ContextCompat.getColor(this, R.color.medium_slate_blue) -> R.style.custom_highlight_medium_slate_blue
                ContextCompat.getColor(this, R.color.medium_purple) -> R.style.custom_highlight_medium_purple
                ContextCompat.getColor(this, R.color.slate_orchid) -> R.style.custom_highlight_slate_orchid
                ContextCompat.getColor(this, R.color.deep_indigo) -> R.style.custom_highlight_deep_indigo
                ContextCompat.getColor(this, R.color.lavender_twilight) -> R.style.custom_highlight_lavender_twilight
                ContextCompat.getColor(this, R.color.medium_orchid) -> R.style.custom_highlight_medium_orchid
                ContextCompat.getColor(this, R.color.neon_orchid) -> R.style.custom_highlight_neon_orchid
                ContextCompat.getColor(this, R.color.velvet_plum) -> R.style.custom_highlight_velvet_plum
                ContextCompat.getColor(this, R.color.purple) -> R.style.custom_highlight_purple
                ContextCompat.getColor(this, R.color.purple_400) -> R.style.custom_highlight_purple_400
                ContextCompat.getColor(this, R.color.purple_200) -> R.style.custom_highlight_purple_200
                ContextCompat.getColor(this, R.color.purple_100) -> R.style.custom_highlight_purple_100
                ContextCompat.getColor(this, R.color.violet) -> R.style.custom_highlight_violet
                ContextCompat.getColor(this, R.color.purple_plum) -> R.style.custom_highlight_purple_plum
                ContextCompat.getColor(this, R.color.heliotrope) -> R.style.custom_highlight_heliotrope
                ContextCompat.getColor(this, R.color.mauve) -> R.style.custom_highlight_mauve
                ContextCompat.getColor(this, R.color.wisteria) -> R.style.custom_highlight_wisteria
                ContextCompat.getColor(this, R.color.thistle) -> R.style.custom_highlight_thistle
                ContextCompat.getColor(this, R.color.plum) -> R.style.custom_highlight_plum
                ContextCompat.getColor(this, R.color.royal_orchid) -> R.style.custom_highlight_royal_orchid
                ContextCompat.getColor(this, R.color.amethyst) -> R.style.custom_highlight_amethyst
                ContextCompat.getColor(this, R.color.byzantium) -> R.style.custom_highlight_byzantium
                ContextCompat.getColor(this, R.color.tyrian_purple) -> R.style.custom_highlight_tyrian_purple
                ContextCompat.getColor(this, R.color.pansy_purple) -> R.style.custom_highlight_pansy_purple
                ContextCompat.getColor(this, R.color.palatinate_purple) -> R.style.custom_highlight_palatinate_purple
                ContextCompat.getColor(this, R.color.eggplant) -> R.style.custom_highlight_eggplant
                ContextCompat.getColor(this, R.color.mulberry) -> R.style.custom_highlight_mulberry
                ContextCompat.getColor(this, R.color.phlox) -> R.style.custom_highlight_phlox
                ContextCompat.getColor(this, R.color.persian_indigo) -> R.style.custom_highlight_persian_indigo
                ContextCompat.getColor(this, R.color.indigo_dye) -> R.style.custom_highlight_indigo_dye
                ContextCompat.getColor(this, R.color.veronica) -> R.style.custom_highlight_veronica
                ContextCompat.getColor(this, R.color.medium_violet_red) -> R.style.custom_highlight_medium_violet_red
                ContextCompat.getColor(this, R.color.deep_pink) -> R.style.custom_highlight_deep_pink
                ContextCompat.getColor(this, R.color.hot_pink) -> R.style.custom_highlight_hot_pink
                ContextCompat.getColor(this, R.color.pink_accent) -> R.style.custom_highlight_pink_accent
                ContextCompat.getColor(this, R.color.pink) -> R.style.custom_highlight_pink
                ContextCompat.getColor(this, R.color.pink_300) -> R.style.custom_highlight_pink_300
                ContextCompat.getColor(this, R.color.pink_100) -> R.style.custom_highlight_pink_100
                ContextCompat.getColor(this, R.color.pale_violet_red) -> R.style.custom_highlight_pale_violet_red
                ContextCompat.getColor(this, R.color.misty_rose) -> R.style.custom_highlight_misty_rose
                ContextCompat.getColor(this, R.color.magenta) -> R.style.custom_highlight_magenta
                ContextCompat.getColor(this, R.color.fuchsia_rose) -> R.style.custom_highlight_fuchsia_rose
                ContextCompat.getColor(this, R.color.rose) -> R.style.custom_highlight_rose
                ContextCompat.getColor(this, R.color.rose_madder) -> R.style.custom_highlight_rose_madder
                ContextCompat.getColor(this, R.color.blush) -> R.style.custom_highlight_blush
                ContextCompat.getColor(this, R.color.carnation_pink) -> R.style.custom_highlight_carnation_pink
                ContextCompat.getColor(this, R.color.lavender_rose) -> R.style.custom_highlight_lavender_rose
                ContextCompat.getColor(this, R.color.baker_miller_pink) -> R.style.custom_highlight_baker_miller_pink
                ContextCompat.getColor(this, R.color.tickle_me_pink) -> R.style.custom_highlight_tickle_me_pink
                ContextCompat.getColor(this, R.color.hollywood_cerise) -> R.style.custom_highlight_hollywood_cerise
                ContextCompat.getColor(this, R.color.neon_pink) -> R.style.custom_highlight_neon_pink
                ContextCompat.getColor(this, R.color.salmon) -> R.style.custom_highlight_salmon
                ContextCompat.getColor(this, R.color.light_salmon) -> R.style.custom_highlight_light_salmon
                ContextCompat.getColor(this, R.color.dark_salmon) -> R.style.custom_highlight_dark_salmon
                ContextCompat.getColor(this, R.color.coral_pink) -> R.style.custom_highlight_coral_pink
                ContextCompat.getColor(this, R.color.light_coral) -> R.style.custom_highlight_light_coral
                ContextCompat.getColor(this, R.color.gainsboro) -> R.style.custom_highlight_gainsboro
                ContextCompat.getColor(this, R.color.silver) -> R.style.custom_highlight_silver
                ContextCompat.getColor(this, R.color.gray_shade) -> R.style.custom_highlight_gray_shade
                ContextCompat.getColor(this, R.color.blue_grey) -> R.style.custom_highlight_blue_grey
                ContextCompat.getColor(this, R.color.blue_grey_700) -> R.style.custom_highlight_blue_grey_700
                ContextCompat.getColor(this, R.color.blue_grey_900) -> R.style.custom_highlight_blue_grey_900
                ContextCompat.getColor(this, R.color.charcoal) -> R.style.custom_highlight_charcoal
                ContextCompat.getColor(this, R.color.slate_gray) -> R.style.custom_highlight_slate_gray
                ContextCompat.getColor(this, R.color.dark_slate_gray) -> R.style.custom_highlight_dark_slate_gray
                ContextCompat.getColor(this, R.color.dim_gray) -> R.style.custom_highlight_dim_gray
                ContextCompat.getColor(this, R.color.light_gray) -> R.style.custom_highlight_light_gray
                ContextCompat.getColor(this, R.color.white_smoke) -> R.style.custom_highlight_white_smoke
                ContextCompat.getColor(this, R.color.snow) -> R.style.custom_highlight_snow
                ContextCompat.getColor(this, R.color.ghost_white) -> R.style.custom_highlight_ghost_white
                ContextCompat.getColor(this, R.color.ivory) -> R.style.custom_highlight_ivory
                ContextCompat.getColor(this, R.color.beige) -> R.style.custom_highlight_beige
                ContextCompat.getColor(this, R.color.platinum) -> R.style.custom_highlight_platinum
                ContextCompat.getColor(this, R.color.gunmetal) -> R.style.custom_highlight_gunmetal
                ContextCompat.getColor(this, R.color.onyx) -> R.style.custom_highlight_onyx
                ContextCompat.getColor(this, R.color.jet) -> R.style.custom_highlight_jet
                ContextCompat.getColor(this, R.color.ash_gray) -> R.style.custom_highlight_ash_gray
                ContextCompat.getColor(this, R.color.pure_black) -> R.style.custom_highlight_pure_black
                ContextCompat.getColor(this, R.color.pure_white) -> R.style.custom_highlight_pure_white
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
