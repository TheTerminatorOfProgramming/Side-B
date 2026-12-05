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

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.LayoutRes
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.imageview.ShapeableImageView
import com.ttop.audiodeck.coil.DEFAULT_GENRE_IMAGE
import com.ttop.audiodeck.data.model.Genre
import com.ttop.audiodeck.extensions.loadPaletteImage
import com.ttop.audiodeck.extensions.media.asNumberOfSongs
import com.ttop.audiodeck.extensions.media.asSectionName
import com.ttop.audiodeck.extensions.resources.hide
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.ui.IGenreCallback
import com.ttop.audiodeck.ui.component.base.IMasterDetailSelectable
import com.ttop.audiodeck.ui.component.base.MediaEntryViewHolder
import com.ttop.audiodeck.ui.component.base.applyMasterDetailHighlight
import com.ttop.audiodeck.ui.component.base.notifyMasterDetailSelectionChanged
import com.ttop.audiodeck.libraries.fastscroll.PopupTextProvider
import com.ttop.audiodeck.util.Preferences
import org.koin.core.component.KoinComponent
import kotlin.properties.Delegates
import kotlin.reflect.KProperty

/**
 * @author Christians M. A. (mardous)
 */
open class GenreAdapter(
    protected val activity: FragmentActivity,
    dataSet: List<Genre>,
    @LayoutRes
    private val itemLayoutRes: Int,
    private val callback: IGenreCallback?,
) : RecyclerView.Adapter<GenreAdapter.ViewHolder>(), PopupTextProvider, KoinComponent, IMasterDetailSelectable {

    var dataSet by Delegates.observable(dataSet) { _: KProperty<*>, _: List<Genre>, _: List<Genre> ->
        notifyDataSetChanged()
    }

    private var _selectedDetailKey: String? = null
    override var selectedDetailKey: String?
        get() = _selectedDetailKey
        set(value) {
            if (_selectedDetailKey == value) return
            val oldKey = _selectedDetailKey
            _selectedDetailKey = value
            notifyMasterDetailSelectionChanged(dataSet, oldKey, value) { "genre_${it.id}_${it.name}" }
        }

    init {
        setHasStableIds(true)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(itemLayoutRes, parent, false)
        return ViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val genre = dataSet[position]
        holder.title?.text = genre.name
        holder.text?.text = genre.songCount.asNumberOfSongs(holder.itemView.context)
        holder.text2?.visibility = View.GONE
        val primaryColor = activity.primaryColor()
        holder.title?.setTextColor(primaryColor)
        holder.text?.setTextColor(primaryColor)

        val image = holder.image as ShapeableImageView
        image.background = if (Preferences.highlightSelectedItem) {
            ContextCompat.getDrawable(activity, com.ttop.audiodeck.R.drawable.rect_selector_strong)
        } else {
            null
        }

        holder.loadPaletteImage(genre, DEFAULT_GENRE_IMAGE, activity)
        val isMasterSelected = _selectedDetailKey == "genre_${genre.id}_${genre.name}"
        holder.itemView.applyMasterDetailHighlight(isMasterSelected, primaryColor)
    }

    override fun getItemCount(): Int {
        return dataSet.size
    }

    override fun getPopupText(view: View, position: Int): CharSequence {
        val genre = dataSet.getOrNull(position) ?: return ""
        return if (genre.id != -1L) genre.name.asSectionName() else ""
    }

    override fun getItemId(position: Int): Long {
        return dataSet[position].id
    }

    inner class ViewHolder(itemView: View) : MediaEntryViewHolder(itemView) {

        private val genre: Genre
            get() = dataSet[bindingAdapterPosition]

        override fun onClick(view: View) {
            callback?.genreClick(genre)
        }

        init {
            menu?.hide()
        }
    }
}