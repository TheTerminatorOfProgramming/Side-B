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

import android.view.*
import androidx.annotation.LayoutRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isGone
import androidx.recyclerview.widget.RecyclerView
import com.ttop.audiodeck.R
import com.ttop.audiodeck.coil.playlistImage
import com.ttop.audiodeck.data.local.room.PlaylistWithSongs
import com.ttop.audiodeck.extensions.media.asNumberOfSongs
import com.ttop.audiodeck.extensions.media.asSectionName
import com.ttop.audiodeck.extensions.resources.performHapticFeedbackLongPress
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.libraries.fastscroll.PopupTextProvider
import com.ttop.audiodeck.ui.IPlaylistCallback
import com.ttop.audiodeck.ui.component.base.AbsMultiSelectAdapter
import com.ttop.audiodeck.ui.component.base.IMasterDetailSelectable
import com.ttop.audiodeck.ui.component.base.MediaEntryViewHolder
import com.ttop.audiodeck.ui.component.base.applyMasterDetailHighlight
import com.ttop.audiodeck.ui.component.base.notifyMasterDetailSelectionChanged
import com.ttop.audiodeck.ui.component.menu.OnClickMenu
import kotlin.properties.Delegates
import kotlin.reflect.KProperty


/**
 * @author Christians M. A. (mardous)
 */
open class PlaylistAdapter(
    protected val activity: AppCompatActivity,
    dataSet: List<PlaylistWithSongs>,
    recyclerView: RecyclerView?,
    margin: Int,
    @LayoutRes
    private val itemLayoutRes: Int,
    private val callback: IPlaylistCallback? = null
) : AbsMultiSelectAdapter<PlaylistAdapter.ViewHolder, PlaylistWithSongs>(activity, R.menu.menu_playlists_selection, recyclerView, margin),
    PopupTextProvider, IMasterDetailSelectable {

    override fun getPopupText(view: View, position: Int): CharSequence {
        val playlist = dataSet.getOrNull(position) ?: return ""
        return playlist.playlistEntity.playlistName.asSectionName()
    }

    var dataSet by Delegates.observable(dataSet) { _: KProperty<*>, _: List<Any>, _: List<Any> ->
        notifyDataSetChanged()
    }

    private var _selectedDetailKey: String? = null
    override var selectedDetailKey: String?
        get() = _selectedDetailKey
        set(value) {
            if (_selectedDetailKey == value) return
            val oldKey = _selectedDetailKey
            _selectedDetailKey = value
            notifyMasterDetailSelectionChanged(dataSet, oldKey, value) {
                "playlist_${it.playlistEntity.playListId}"
            }
        }

    init {
        setHasStableIds(true)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return LayoutInflater.from(parent.context).inflate(itemLayoutRes, parent, false).let { itemView ->
            createViewHolder(itemView)
        }
    }

    private fun createViewHolder(view: View): ViewHolder {
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val playlist = dataSet[position]
        val isChecked = isChecked(playlist)
        holder.itemView.isActivated = isChecked
        holder.menu?.isGone = isChecked
        holder.title?.text = playlist.playlistEntity.playlistName
        val primaryColor = activity.primaryColor()
        holder.title?.setTextColor(primaryColor)
        holder.text?.setTextColor(primaryColor)

        if (holder.text != null) {
            holder.text.text = playlist.songCount.asNumberOfSongs(holder.itemView.context)
        }
        if (holder.imageContainer != null) {
            holder.imageContainer.transitionName = playlist.playlistEntity.playlistName
        } else {
            holder.image?.transitionName = playlist.playlistEntity.playlistName
        }
        holder.image?.playlistImage(playlist)
        val isMasterSelected = !isChecked && _selectedDetailKey == "playlist_${playlist.playlistEntity.playListId}"
        holder.itemView.applyMasterDetailHighlight(isMasterSelected, primaryColor)
    }

    override fun getItemId(position: Int): Long {
        return dataSet[position].playlistEntity.playListId
    }

    override fun getItemCount(): Int {
        return dataSet.size
    }

    override fun getIdentifier(position: Int): PlaylistWithSongs {
        return dataSet[position]
    }

    override fun getName(item: PlaylistWithSongs): String {
        return item.playlistEntity.playlistName
    }

    override fun onMultipleItemAction(menuItem: MenuItem, selection: List<PlaylistWithSongs>) {
        callback?.playlistsMenuItemClick(selection, menuItem)
    }

    inner class ViewHolder(itemView: View) : MediaEntryViewHolder(itemView) {

        init {
            menu?.setOnClickListener(object : OnClickMenu() {
                override val popupMenuRes: Int
                    get() = R.menu.menu_item_playlist

                override fun onPreparePopup(menu: Menu) {
                    itemView.performHapticFeedbackLongPress()
                }

                override fun onMenuItemClick(item: MenuItem): Boolean =
                    callback?.playlistMenuItemClick(playlist, item) ?: false
            })
        }

        private val playlist: PlaylistWithSongs
            get() = dataSet[bindingAdapterPosition]

        override fun onClick(view: View) {
            if (isInQuickSelectMode) {
                toggleChecked(bindingAdapterPosition)
            } else {
                callback?.playlistClick(playlist)
            }
        }

        override fun onLongClick(view: View): Boolean {
            return toggleChecked(bindingAdapterPosition)
        }
    }
}