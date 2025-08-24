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

package com.ttop.audiodeck.ui.adapters.album

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.SectionIndexer
import androidx.annotation.LayoutRes
import androidx.core.view.isGone
import androidx.fragment.app.FragmentActivity
import com.bumptech.glide.Glide
import com.ttop.audiodeck.R
import com.ttop.audiodeck.appContext
import com.ttop.audiodeck.ui.component.base.AbsMultiSelectAdapter
import com.ttop.audiodeck.extensions.isActivated
import com.ttop.audiodeck.extensions.setColors
import com.ttop.audiodeck.extensions.glide.albumOptions
import com.ttop.audiodeck.extensions.glide.asBitmapPalette
import com.ttop.audiodeck.extensions.glide.getAlbumGlideModel
import com.ttop.audiodeck.extensions.glide.getDefaultGlideTransition
import com.ttop.audiodeck.extensions.media.albumInfo
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.media.songCountStr
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.utilities.buildInfoString
import com.ttop.audiodeck.glide.AudioDeckColoredTarget
import com.ttop.audiodeck.util.color.MediaNotificationProcessor
import com.ttop.audiodeck.ui.component.menu.OnClickMenu
import com.ttop.audiodeck.libraries.alphabetindex.Helpers.Companion.sectionsHelper
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.IAlbumCallback
import com.ttop.audiodeck.ui.component.base.MediaEntryViewHolder
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.sort.SortKeys
import com.ttop.audiodeck.util.sort.SortOrder
import com.ttop.audiodeck.util.sort.stripLeadingArticles
import java.util.Locale
import kotlin.properties.Delegates
import kotlin.reflect.KProperty

open class AlbumAdapter(
    protected val activity: FragmentActivity,
    dataSet: List<Album>,
    @param:LayoutRes
    protected val itemLayoutRes: Int,
    protected val sortOrder: SortOrder? = null,
    protected val callback: IAlbumCallback? = null,
) : AbsMultiSelectAdapter<AlbumAdapter.ViewHolder, Album>(activity, R.menu.menu_media_selection),
    SectionIndexer {

    private var mSectionPositions: ArrayList<Int>? = null
    private var sectionsTranslator = HashMap<Int, Int>()

    var dataSet by Delegates.observable(dataSet) { _: KProperty<*>, _: List<Album>, _: List<Album> ->
        notifyDataSetChanged()
    }

    protected open fun createViewHolder(view: View, viewType: Int): ViewHolder {
        return ViewHolder(view)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view: View = LayoutInflater.from(parent.context).inflate(itemLayoutRes, parent, false)
        return createViewHolder(view, viewType)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val album: Album = dataSet[position]
        val isChecked = isChecked(album)
        holder.isActivated = isChecked
        holder.menu?.isGone = isChecked
        holder.title?.text = getAlbumTitle(album)
        holder.text?.text = getAlbumText(holder, album)

        holder.menu?.iconTint = ColorStateList.valueOf(activity.primaryColor())

        holder.title?.setTextColor(activity.primaryColor())

        holder.text?.setTextColor(activity.primaryColor())

        // Check if imageContainer exists, so we can have a smooth transition without
        // CardView clipping, if it doesn't exist in current layout set transition name to image instead.
        if (holder.imageContainer != null) {
            holder.imageContainer.transitionName = album.id.toString()
        } else {
            holder.image?.transitionName = album.id.toString()
        }
        loadAlbumCover(album, holder)
    }

    protected open fun loadAlbumCover(album: Album, holder: ViewHolder) {
        if (holder.image != null) {
            Glide.with(holder.image)
                .asBitmapPalette()
                .load(album.getAlbumGlideModel())
                .transition(getDefaultGlideTransition())
                .albumOptions(album)
                .into(object : AudioDeckColoredTarget(holder.image) {
                    override fun onColorReady(colors: MediaNotificationProcessor) {
                        holder.setColors(colors)
                    }
                })
        }
    }

    private fun getAlbumTitle(album: Album): String {
        return album.name
    }

    protected open fun getAlbumText(holder: ViewHolder, album: Album): String? {
        if (sortOrder?.value == SortKeys.NUMBER_OF_SONGS) {
            return buildInfoString(album.displayArtistName(), album.songCountStr(holder.itemView.context))
        }
        return album.albumInfo()
    }

    override fun getItemCount(): Int {
        return dataSet.size
    }

    override fun getItemId(position: Int): Long {
        return dataSet[position].id
    }

    override fun getIdentifier(position: Int): Album? {
        return dataSet[position]
    }

    override fun getName(item: Album): String? {
        return item.name
    }

    override fun onMultipleItemAction(menuItem: MenuItem, selection: List<Album>) {
        callback?.albumsMenuItemClick(selection, menuItem)
    }

    override fun getSections(): Array<Any>? {
        val strAlphabets: ArrayList<String> = ArrayList()

        for (i in dataSet.indices) {
            when (sortOrder?.value) {
                SortKeys.AZ -> {
                    val name: String = dataSet[i].name
                    if (name.trim().isEmpty()) continue
                    val word = if (sortOrder.ignoreArticles) {
                        name.stripLeadingArticles().substring(0, 1)
                    }else {
                        name.substring(0, 1)
                    }

                    if (!strAlphabets.contains(word.uppercase())) {
                        strAlphabets.add(word.uppercase())
                    }
                }
                SortKeys.ARTIST -> {
                    val name = if (Preferences.preferAlbumArtistName) {
                        dataSet[i].albumArtistName?.get(0).toString()
                    }else {
                        dataSet[i].artistName[0].toString()
                    }
                    if (name.trim().isEmpty()) continue
                    val word = if (sortOrder.ignoreArticles) {
                        name.stripLeadingArticles().substring(0, 1)
                    }else {
                        name.substring(0, 1)
                    }

                    if (!strAlphabets.contains(word.uppercase())) {
                        strAlphabets.add(word.uppercase())
                    }
                }
                SortKeys.YEAR -> {
                    val name = dataSet[i].year
                    if (!strAlphabets.contains(name.toString())) {
                        strAlphabets.add(name.toString())
                    }
                }
                SortKeys.NUMBER_OF_SONGS -> {
                    val name : String = dataSet[i].songCount.toString()
                    if (!strAlphabets.contains(name.uppercase())) {
                        strAlphabets.add(name.uppercase())
                    }
                }
            }
        }

        val sections: MutableList<String> = ArrayList(strAlphabets.size)

        mSectionPositions = ArrayList()
        run {
            var i = 0
            val size = dataSet.size
            while (i < size) {
                val section = when (sortOrder?.value) {
                    SortKeys.AZ -> dataSet[i].name[0].toString().uppercase(Locale.getDefault())
                    SortKeys.ARTIST -> {
                        if (Preferences.preferAlbumArtistName) {
                            dataSet[i].albumArtistName?.get(0).toString().uppercase(Locale.getDefault())
                        }else {
                            dataSet[i].artistName[0].toString().uppercase(Locale.getDefault())
                        }
                    }
                    SortKeys.YEAR -> dataSet[i].year.toString()
                    SortKeys.NUMBER_OF_SONGS -> dataSet[i].songCount.toString()
                    else -> dataSet[i].name[0].toString().uppercase(Locale.getDefault())
                }

                if (!sections.contains(section)) {
                    sections.add(section)
                    mSectionPositions?.add(i)
                }
                i++
            }
        }

        sectionsTranslator = sectionsHelper(sections, strAlphabets)
        return strAlphabets.toTypedArray()
    }

    override fun getPositionForSection(sectionIndex: Int): Int {
        return mSectionPositions!![sectionsTranslator[sectionIndex]!!]
    }

    override fun getSectionForPosition(position: Int): Int {
        return 0
    }

    open inner class ViewHolder(itemView: View) : MediaEntryViewHolder(itemView) {
        protected open val album: Album
            get() = dataSet[layoutPosition]

        protected val sharedElements: Array<Pair<View, String>>?
            get() = if (imageContainer != null) {
                arrayOf(imageContainer to imageContainer.transitionName)
            } else if (image != null) {
                arrayOf(image to image.transitionName)
            } else {
                null
            }

        override fun onClick(view: View) {
            if (isInQuickSelectMode) {
                toggleChecked(layoutPosition)
            } else {
                callback?.albumClick(album, sharedElements)
            }
        }

        override fun onLongClick(view: View): Boolean {
            toggleChecked(layoutPosition)
            return true
        }

        init {
            menu?.setOnClickListener(object : OnClickMenu() {
                override val popupMenuRes: Int
                    get() = R.menu.menu_item_album

                override fun onMenuItemClick(item: MenuItem): Boolean {
                    return callback?.albumMenuItemClick(album, item, sharedElements) ?: false
                }
            })
        }
    }

    init {
        setHasStableIds(true)
    }
}