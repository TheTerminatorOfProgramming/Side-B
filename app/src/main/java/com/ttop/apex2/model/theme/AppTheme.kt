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

package com.ttop.apex2.model.theme

import android.graphics.Color
import androidx.annotation.ColorInt
import androidx.annotation.StyleRes
import com.ttop.apex2.R
import com.ttop.apex2.util.GeneralTheme
import com.ttop.apex2.util.Preferences

class AppTheme private constructor(
    val id: String,
    @StyleRes
    val themeRes: Int,
    @ColorInt
    val seedColor: Int = EMPTY_PRIMARY_COLOR
) {
    val hasSeedColor: Boolean
        get() = (seedColor != EMPTY_PRIMARY_COLOR)

    enum class Mode(@StyleRes val themeRes: Int) {
        Light(R.style.Theme_Apex2_Light),
        Dark(R.style.Theme_Apex2),
        Black(R.style.Theme_Apex2_Black),
        FollowSystem(R.style.Theme_Apex2_FollowSystem),
        FollowSystemBlack(R.style.Theme_Apex2_Black)
    }

    companion object {
        private const val EMPTY_PRIMARY_COLOR = Color.TRANSPARENT

        fun createAppTheme(): AppTheme {
            val generalTheme = Preferences.generalTheme
            val themeRes = when (generalTheme) {
                GeneralTheme.BLACK -> R.style.Theme_Apex2_DynamicColors_Black
                else -> R.style.Theme_Apex2_DynamicColors
            }
            return AppTheme(generalTheme, themeRes)
        }
    }
}