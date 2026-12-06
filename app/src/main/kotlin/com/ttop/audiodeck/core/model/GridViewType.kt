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
import com.ttop.audiodeck.R

enum class GridViewType(@IdRes val itemId: Int, val marginDp: Int = 4) {
    Normal(R.id.action_view_type_normal),
    Card(R.id.action_view_type_card),
    ColoredCard(R.id.action_view_type_colored_card);
}
