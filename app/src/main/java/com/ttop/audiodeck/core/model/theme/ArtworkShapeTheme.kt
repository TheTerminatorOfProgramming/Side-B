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

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.ttop.audiodeck.R

enum class ArtworkShapeTheme(
    @param:StringRes
    val titleRes: Int,
    @param:DrawableRes
    val drawableResId: Int
) {
    Hexagon(
        R.string.hexagon,
        R.drawable.artwork_shape_hexagon
    ),
    Octagon(
        R.string.octagon,
        R.drawable.artwork_shape_octagon
    ),
    Pentagon(
        R.string.pentagon,
        R.drawable.artwork_shape_pentagon
    ),
    Round(
        R.string.round,
        R.drawable.artwork_shape_round
    ),
    Square(
        R.string.square,
        R.drawable.artwork_shape_square
    )
}