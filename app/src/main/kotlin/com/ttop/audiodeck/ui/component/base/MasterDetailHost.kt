/*
 * Copyright (c) 2026 AudioDeck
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

import android.view.Menu
import android.view.MenuItem
import androidx.annotation.MenuRes

/**
 * Contract implemented by tablet master-detail container fragments so embedded
 * detail fragments can detect embedded presentation and ask their host to clear
 * the right-hand detail pane when their underlying item is deleted or emptied.
 */
interface MasterDetailHost {
    /**
     * When true, the host combines the embedded detail pane's overflow actions into
     * its own unified menu button so two-pane screens do not show duplicate menu buttons.
     */
    val handlesEmbeddedDetailMenu: Boolean
        get() = false

    fun clearDetailFragment()

    companion object {
        const val EXTRA_EMBEDDED_DETAIL = "extra_embedded_detail"
    }
}

/**
 * Implemented by right-pane detail fragments so a [MasterDetailHost] with
 * [MasterDetailHost.handlesEmbeddedDetailMenu] enabled can surface the active detail's
 * actions inside the single unified two-pane menu sheet.
 */
interface EmbeddedDetailMenuProvider {
    val detailMenuTitle: String
    @get:MenuRes
    val detailMenuRes: Int
    fun prepareDetailMenu(menu: Menu)
    fun selectDetailMenuItem(item: MenuItem): Boolean
}
