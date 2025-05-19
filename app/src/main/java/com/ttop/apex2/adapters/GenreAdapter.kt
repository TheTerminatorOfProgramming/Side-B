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

package com.ttop.apex2.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SectionIndexer
import androidx.annotation.LayoutRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.TextViewCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.RequestManager
import com.ttop.apex2.R
import com.ttop.apex2.adapters.base.MediaEntryViewHolder
import com.ttop.apex2.adapters.extension.setColors
import com.ttop.apex2.extensions.glide.asBitmapPalette
import com.ttop.apex2.extensions.glide.getSongGlideModel
import com.ttop.apex2.extensions.glide.songOptions
import com.ttop.apex2.extensions.media.songsStr
import com.ttop.apex2.extensions.resources.hide
import com.ttop.apex2.extensions.resources.toColorStateList
import com.ttop.apex2.extensions.resources.useAsIcon
import com.ttop.apex2.glide.ApexColoredTarget
import com.ttop.apex2.helper.color.MediaNotificationProcessor
import com.ttop.apex2.interfaces.IGenreCallback
import com.ttop.apex2.libraries.alphabetindex.Helpers.Companion.sectionsHelper
import com.ttop.apex2.model.Genre
import com.ttop.apex2.repository.Repository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.Locale
import kotlin.properties.Delegates
import kotlin.reflect.KProperty

/**
 * @author Christians M. A. (mardous)
 */
class GenreAdapter(
    private val activity: AppCompatActivity,
    private val requestManager: RequestManager,
    dataSet: List<Genre>,
    @LayoutRes
    private val itemLayoutRes: Int,
    private val uiScope: CoroutineScope,
    private val callback: IGenreCallback?,
    showSectionName: Boolean = true
) : RecyclerView.Adapter<GenreAdapter.ViewHolder>(), SectionIndexer, KoinComponent {

    private val repository: Repository by inject()

    private var showSectionName = true
    private var mSectionPositions: ArrayList<Int>? = null
    private var sectionsTranslator = HashMap<Int, Int>()

    var dataSet by Delegates.observable(dataSet) { _: KProperty<*>, _: List<Genre>, _: List<Genre> ->
        notifyDataSetChanged()
    }

    init {
        this.showSectionName = showSectionName
        setHasStableIds(true)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(itemLayoutRes, parent, false)
        return ViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val genre = dataSet[position]
        holder.title?.text = genre.name
        if (itemLayoutRes == R.layout.item_grid_gradient) {
            loadGenreImage(holder, genre)
            holder.text?.text = genre.songCount.toString()
        } else {
            holder.image?.setImageResource(R.drawable.ic_radio_24dp)
            holder.text?.text = genre.songCount.songsStr(activity)
        }
    }

    private fun loadGenreImage(holder: ViewHolder, genre: Genre) {
        if (holder.image != null) {
            uiScope.launch {
                val song = withContext(Dispatchers.IO) { repository.songByGenre(genre.id) }
                requestManager.asBitmapPalette()
                    .load(song.getSongGlideModel())
                    .songOptions(song)
                    .into(object : ApexColoredTarget(holder.image) {
                        override fun onColorReady(colors: MediaNotificationProcessor) {
                            holder.setColors(colors)
                            if (holder.text != null) {
                                TextViewCompat.setCompoundDrawableTintList(
                                    holder.text, colors.secondaryTextColor.toColorStateList()
                                )
                            }
                        }
                    })
            }
        }
    }

    override fun getItemCount(): Int {
        return dataSet.size
    }

    override fun getItemId(position: Int): Long {
        return dataSet[position].id
    }

    override fun getSections(): Array<Any>? {
        val mSections = "#ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val sections: MutableList<String> = ArrayList(27)
        val alphabetFull = ArrayList<String>()
        mSectionPositions = ArrayList()
        run {
            var i = 0
            val size = dataSet.size
            while (i < size) {
                val section = dataSet[i].name[0].toString().uppercase(Locale.getDefault())
                if (!sections.contains(section)) {
                    sections.add(section)
                    mSectionPositions?.add(i)
                }
                i++
            }
        }
        for (element in mSections) {
            alphabetFull.add(element.toString())
        }
        sectionsTranslator = sectionsHelper(sections, alphabetFull)
        return alphabetFull.toTypedArray()
    }

    override fun getPositionForSection(sectionIndex: Int): Int {
        return mSectionPositions!![sectionsTranslator[sectionIndex]!!]
    }

    override fun getSectionForPosition(position: Int): Int {
        return 0
    }

    inner class ViewHolder(itemView: View) : MediaEntryViewHolder(itemView) {

        override fun onClick(view: View) {
            callback?.genreClick(dataSet[layoutPosition])
        }

        init {
            if (itemLayoutRes == R.layout.item_list) {
                image?.useAsIcon()
            }
            menu?.hide()
        }
    }
}