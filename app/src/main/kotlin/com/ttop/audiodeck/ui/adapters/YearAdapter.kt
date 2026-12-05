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

package com.ttop.audiodeck.ui.adapters

import android.annotation.SuppressLint
import android.view.*
import androidx.annotation.LayoutRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isGone
import androidx.recyclerview.widget.RecyclerView
import com.ttop.audiodeck.R
import com.ttop.audiodeck.coil.DEFAULT_YEAR_IMAGE
import com.ttop.audiodeck.data.model.ReleaseYear
import com.ttop.audiodeck.extensions.isActivated
import com.ttop.audiodeck.extensions.loadPaletteImage
import com.ttop.audiodeck.extensions.media.asNumberOfSongs
import com.ttop.audiodeck.extensions.resources.performHapticFeedbackLongPress
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.libraries.fastscroll.PopupTextProvider
import com.ttop.audiodeck.ui.IYearCallback
import com.ttop.audiodeck.ui.component.base.AbsMultiSelectAdapter
import com.ttop.audiodeck.ui.component.base.IMasterDetailSelectable
import com.ttop.audiodeck.ui.component.base.MediaEntryViewHolder
import com.ttop.audiodeck.ui.component.base.applyMasterDetailHighlight
import com.ttop.audiodeck.ui.component.base.notifyMasterDetailSelectionChanged
import com.ttop.audiodeck.ui.component.menu.OnClickMenu
import kotlin.properties.Delegates
import kotlin.reflect.KProperty

@SuppressLint("NotifyDataSetChanged")
open class YearAdapter(
    protected val activity: AppCompatActivity,
    dataSet: List<ReleaseYear>,
    recyclerView: RecyclerView?,
    margin: Int,
    @LayoutRes
    private val itemLayoutRes: Int,
    private val callback: IYearCallback?,
) : AbsMultiSelectAdapter<YearAdapter.ViewHolder, ReleaseYear>(activity, R.menu.menu_media_selection, recyclerView, margin),
    PopupTextProvider, IMasterDetailSelectable {

    override fun getPopupText(view: View, position: Int): CharSequence {
        return dataSet.getOrNull(position)?.name ?: ""
    }

    var dataSet: List<ReleaseYear> by Delegates.observable(dataSet) { _: KProperty<*>, _: List<ReleaseYear>, _: List<ReleaseYear> ->
        notifyDataSetChanged()
    }

    private var _selectedDetailKey: String? = null
    override var selectedDetailKey: String?
        get() = _selectedDetailKey
        set(value) {
            if (_selectedDetailKey == value) return
            val oldKey = _selectedDetailKey
            _selectedDetailKey = value
            notifyMasterDetailSelectionChanged(dataSet, oldKey, value) { "year_${it.year}" }
        }

    init {
        setHasStableIds(true)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(itemLayoutRes, parent, false)
        return ViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val year = dataSet[position]
        val isChecked = isChecked(year)
        holder.isActivated = isChecked

        holder.menu?.isGone = isChecked
        holder.title?.text = year.name
        holder.text?.text = year.songCount.asNumberOfSongs(holder.itemView.context)
        holder.text2?.visibility = View.GONE
        val primaryColor = activity.primaryColor()
        holder.title?.setTextColor(primaryColor)
        holder.text?.setTextColor(primaryColor)

        holder.loadPaletteImage(year, DEFAULT_YEAR_IMAGE, activity)
        val isMasterSelected = !isChecked && _selectedDetailKey == "year_${year.year}"
        holder.itemView.applyMasterDetailHighlight(isMasterSelected, primaryColor)
    }

    override fun getItemCount(): Int = dataSet.size

    override fun getItemId(position: Int): Long {
        return dataSet[position].year.toLong()
    }

    override fun getIdentifier(position: Int): ReleaseYear {
        return dataSet[position]
    }

    override fun getName(item: ReleaseYear): String {
        return item.name
    }

    override fun onMultipleItemAction(menuItem: MenuItem, selection: List<ReleaseYear>) {
        callback?.yearsMenuItemClick(selection, menuItem)
    }

    inner class ViewHolder(itemView: View) : MediaEntryViewHolder(itemView) {

        private val currentYear: ReleaseYear
            get() = dataSet[bindingAdapterPosition]

        override fun onClick(view: View) {
            if (isInQuickSelectMode) {
                toggleChecked(bindingAdapterPosition)
            } else {
                callback?.yearClick(currentYear)
            }
        }

        override fun onLongClick(view: View): Boolean {
            toggleChecked(bindingAdapterPosition)
            return true
        }

        init {
            menu?.setOnClickListener(object : OnClickMenu() {
                override val popupMenuRes: Int
                    get() = R.menu.menu_item_artist

                override fun onPreparePopup(menu: Menu) {
                    itemView.performHapticFeedbackLongPress()
                    menu.removeItem(R.id.action_tag_editor)
                }

                override fun onMenuItemClick(item: MenuItem): Boolean {
                    return callback?.yearMenuItemClick(currentYear, item) ?: false
                }
            })
        }
    }
}
