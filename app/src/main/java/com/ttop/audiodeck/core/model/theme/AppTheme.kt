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

package com.ttop.audiodeck.core.model.theme

import android.graphics.Color
import androidx.annotation.ColorInt
import androidx.annotation.StyleRes
import com.ttop.audiodeck.R
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences

class AppTheme private constructor(
    val id: String,
    @param:StyleRes
    val themeRes: Int,
    @param:ColorInt
    val seedColor: Int = EMPTY_PRIMARY_COLOR
) {
    val hasSeedColor: Boolean
        get() = (seedColor != EMPTY_PRIMARY_COLOR)

    companion object {
        private const val EMPTY_PRIMARY_COLOR = Color.TRANSPARENT

        fun createAppTheme(): AppTheme {
            val generalTheme = Preferences.generalTheme
            val themeRes = when (generalTheme) {
                GeneralTheme.AUTO -> R.style.Theme_AudioDeck_FollowSystem
                GeneralTheme.MD3 -> R.style.Theme_AudioDeck_MD3
                GeneralTheme.WHITEPURPLE -> R.style.Theme_AudioDeck_Custom_WhitePurple
                GeneralTheme.YELLOWBLUE -> R.style.Theme_AudioDeck_Custom_YellowBlue
                GeneralTheme.GREENPURPLE -> R.style.Theme_AudioDeck_Custom_GreenPurple
                GeneralTheme.REDBLUE -> R.style.Theme_AudioDeck_Custom_RedBlue
                GeneralTheme.REDBLACK -> R.style.Theme_AudioDeck_Custom_RedBlack
                else -> R.style.Theme_AudioDeck_FollowSystem
            }
            return AppTheme(generalTheme, themeRes)
        }
    }
}