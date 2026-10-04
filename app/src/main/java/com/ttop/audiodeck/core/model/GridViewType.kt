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

package com.ttop.audiodeck.core.model

import androidx.annotation.IdRes
import androidx.annotation.LayoutRes
import androidx.annotation.Px
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.theme.ArtworkShapeTheme
import com.ttop.audiodeck.util.Preferences

enum class GridViewType(@IdRes val itemId: Int, @LayoutRes val layoutRes: Int, val margin: Int = 4) {
    Normal(R.id.action_view_type_normal,  when (Preferences.artworkShape) {
        ArtworkShapeTheme.Hexagon -> R.layout.item_grid_hex
        ArtworkShapeTheme.Octagon -> R.layout.item_grid_oct
        ArtworkShapeTheme.Pentagon -> R.layout.item_grid_pent
        ArtworkShapeTheme.Round -> R.layout.item_grid_round
        ArtworkShapeTheme.Square -> R.layout.item_grid
    }),
    Card(R.id.action_view_type_card, when (Preferences.artworkShape) {
        ArtworkShapeTheme.Hexagon -> R.layout.item_card_hex
        ArtworkShapeTheme.Octagon -> R.layout.item_card_oct
        ArtworkShapeTheme.Pentagon -> R.layout.item_card_pent
        ArtworkShapeTheme.Round -> R.layout.item_card_round
        ArtworkShapeTheme.Square -> R.layout.item_card
    }),
    ColoredCard(R.id.action_view_type_colored_card, when (Preferences.artworkShape) {
        ArtworkShapeTheme.Hexagon -> R.layout.item_card_color_hex
        ArtworkShapeTheme.Octagon -> R.layout.item_card_color_oct
        ArtworkShapeTheme.Pentagon -> R.layout.item_card_color_pent
        ArtworkShapeTheme.Round -> R.layout.item_card_color_round
        ArtworkShapeTheme.Square -> R.layout.item_card_color
    });

    companion object {
        @Px
        fun getMarginForLayout(@LayoutRes layoutRes: Int): Int {
            return entries.firstOrNull { type -> type.layoutRes == layoutRes }?.margin ?: 0
        }
    }
}