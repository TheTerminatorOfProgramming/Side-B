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

package com.ttop.audiodeck.ui.adapters.artist

import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isGone
import androidx.fragment.app.FragmentActivity
import androidx.recyclerview.widget.RecyclerView
import com.ttop.audiodeck.R
import com.ttop.audiodeck.coil.DEFAULT_ARTIST_IMAGE
import com.ttop.audiodeck.core.sort.ArtistSortMode
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.extensions.isActivated
import com.ttop.audiodeck.extensions.loadPaletteImage
import com.ttop.audiodeck.extensions.media.albumCountStr
import com.ttop.audiodeck.extensions.media.asSectionName
import com.ttop.audiodeck.extensions.media.displayName
import com.ttop.audiodeck.extensions.media.songCountStr
import com.ttop.audiodeck.extensions.resources.performHapticFeedbackLongPress
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.ui.IArtistCallback
import com.ttop.audiodeck.ui.component.base.AbsMultiSelectAdapter
import com.ttop.audiodeck.ui.component.base.IMasterDetailSelectable
import com.ttop.audiodeck.ui.component.base.MediaEntryViewHolder
import com.ttop.audiodeck.ui.component.base.applyMasterDetailHighlight
import com.ttop.audiodeck.ui.component.base.notifyMasterDetailSelectionChanged
import com.ttop.audiodeck.ui.component.menu.OnClickMenu
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.libraries.fastscroll.PopupTextProvider
import kotlin.properties.Delegates
import kotlin.reflect.KProperty

open class ArtistAdapter(
    protected val activity: FragmentActivity,
    val sortMode: ArtistSortMode? = null,
    dataSet: List<Artist>,
    private val itemLayoutRes: Int,
    private val callback: IArtistCallback? = null,
    recyclerView: RecyclerView,
    margin: Int,
) : AbsMultiSelectAdapter<ArtistAdapter.ViewHolder, Artist>(activity, R.menu.menu_media_selection, recyclerView, margin),
    PopupTextProvider, IMasterDetailSelectable {

    private var albumArtistsOnly = false

    var dataSet by Delegates.observable(dataSet) { _: KProperty<*>, _: List<Artist>, _: List<Artist> ->
        albumArtistsOnly = Preferences.onlyAlbumArtists
        notifyDataSetChanged()
    }

    private var _selectedDetailKey: String? = null
    override var selectedDetailKey: String?
        get() = _selectedDetailKey
        set(value) {
            if (_selectedDetailKey == value) return
            val oldKey = _selectedDetailKey
            _selectedDetailKey = value
            notifyMasterDetailSelectionChanged(dataSet, oldKey, value) { "artist_${it.id}_${it.name}" }
        }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view: View = LayoutInflater.from(parent.context).inflate(itemLayoutRes, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val artist: Artist = dataSet[position]
        val isChecked = isChecked(artist)
        holder.isActivated = isChecked
        holder.menu?.isGone = isChecked
        holder.title?.text = getArtistTitle(artist)
        holder.text?.text = artist.albumCountStr(holder.itemView.context)
        holder.text2?.visibility = View.VISIBLE
        holder.text2?.text = artist.songCountStr(holder.itemView.context)
        val primaryColor = activity.primaryColor()
        holder.title?.setTextColor(primaryColor)
        holder.text?.setTextColor(primaryColor)
        holder.text2?.setTextColor(primaryColor)

        val transitionName = if (albumArtistsOnly || artist.customName != null) artist.name else artist.id.toString()
        if (holder.imageContainer != null) {
            holder.imageContainer.transitionName = transitionName
        } else {
            holder.image?.transitionName = transitionName
        }

        holder.loadPaletteImage(artist, DEFAULT_ARTIST_IMAGE, activity)
        val isMasterSelected = !isChecked && _selectedDetailKey == "artist_${artist.id}_${artist.name}"
        holder.itemView.applyMasterDetailHighlight(isMasterSelected, primaryColor)
    }

    private fun getArtistTitle(artist: Artist): String {
        return artist.displayName()
    }

    override fun getItemCount(): Int {
        return dataSet.size
    }

    override fun getItemId(position: Int): Long {
        return dataSet[position].id
    }

    override fun getIdentifier(position: Int): Artist? {
        return dataSet[position]
    }

    override fun getName(item: Artist): String? {
        return item.displayName()
    }

    override fun onMultipleItemAction(menuItem: MenuItem, selection: List<Artist>) {
        callback?.artistsMenuItemClick(selection, menuItem)
    }

    override fun getPopupText(view: View, position: Int): CharSequence {
        return dataSet.getOrNull(position)?.displayName()?.asSectionName(sortMode) ?: ""
    }

    open inner class ViewHolder(itemView: View) : MediaEntryViewHolder(itemView) {

        protected val artist: Artist
            get() = dataSet[bindingAdapterPosition]

        protected val sharedElements: Array<Pair<View, String>>?
            get() = if (imageContainer != null) {
                arrayOf(imageContainer to imageContainer.transitionName)
            } else if (image != null) {
                arrayOf(image to image.transitionName)
            } else {
                null
            }

        protected open fun onArtistMenuItemClick(item: MenuItem): Boolean {
            return callback?.artistMenuItemClick(artist, item, sharedElements) ?: false
        }

        override fun onClick(view: View) {
            if (isInQuickSelectMode) {
                toggleChecked(bindingAdapterPosition)
            } else {
                callback?.artistClick(artist, sharedElements)
            }
        }

        override fun onLongClick(view: View): Boolean {
            return toggleChecked(bindingAdapterPosition)
        }

        init {
            menu?.setOnClickListener(object : OnClickMenu() {
                override val popupMenuRes: Int
                    get() = R.menu.menu_item_artist

                override fun onPreparePopup(menu: Menu) {
                    itemView.performHapticFeedbackLongPress()
                }

                override fun onMenuItemClick(item: MenuItem): Boolean {
                    return onArtistMenuItemClick(item)
                }
            })
        }
    }

    init {
        setHasStableIds(true)
    }
}