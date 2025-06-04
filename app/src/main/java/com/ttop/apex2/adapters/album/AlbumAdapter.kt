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

package com.ttop.apex2.adapters.album

import android.content.res.Configuration
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.SectionIndexer
import androidx.annotation.LayoutRes
import androidx.core.content.ContextCompat
import androidx.core.view.isGone
import androidx.fragment.app.FragmentActivity
import com.bumptech.glide.RequestManager
import com.ttop.apex2.R
import com.ttop.apex2.adapters.base.AbsMultiSelectAdapter
import com.ttop.apex2.adapters.extension.isActivated
import com.ttop.apex2.adapters.extension.setColors
import com.ttop.apex2.extensions.glide.albumOptions
import com.ttop.apex2.extensions.glide.asBitmapPalette
import com.ttop.apex2.extensions.glide.getAlbumGlideModel
import com.ttop.apex2.extensions.glide.getDefaultGlideTransition
import com.ttop.apex2.extensions.media.albumInfo
import com.ttop.apex2.extensions.media.displayArtistName
import com.ttop.apex2.extensions.media.songCountStr
import com.ttop.apex2.extensions.resources.accentColor
import com.ttop.apex2.extensions.utilities.buildInfoString
import com.ttop.apex2.glide.ApexColoredTarget
import com.ttop.apex2.helper.color.MediaNotificationProcessor
import com.ttop.apex2.helper.menu.OnClickMenu
import com.ttop.apex2.interfaces.IAlbumCallback
import com.ttop.apex2.libraries.alphabetindex.Helpers.Companion.sectionsHelper
import com.ttop.apex2.model.Album
import com.ttop.apex2.util.GeneralTheme
import com.ttop.apex2.util.Preferences
import com.ttop.apex2.util.sort.SortKeys
import com.ttop.apex2.util.sort.SortOrder
import java.util.Locale
import kotlin.properties.Delegates
import kotlin.reflect.KProperty

open class AlbumAdapter(
    activity: FragmentActivity,
    protected val requestManager: RequestManager,
    dataSet: List<Album>,
    @LayoutRes
    protected val itemLayoutRes: Int,
    protected val sortOrder: SortOrder? = null,
    protected val callback: IAlbumCallback? = null,
    showSectionName: Boolean = true
) : AbsMultiSelectAdapter<AlbumAdapter.ViewHolder, Album>(activity, R.menu.menu_media_selection),
    SectionIndexer {

    private var showSectionName = true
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
        // Check if imageContainer exists, so we can have a smooth transition without
        // CardView clipping, if it doesn't exist in current layout set transition name to image instead.
        if (holder.imageContainer != null) {
            holder.imageContainer.transitionName = album.id.toString()
        } else {
            holder.image?.transitionName = album.id.toString()
        }

        when (Preferences.generalTheme) {
            GeneralTheme.MD3 -> {
                holder.menu?.setColorFilter(holder.itemView.context.accentColor())
                holder.title?.setTextColor(holder.itemView.context.accentColor())
                holder.text?.setTextColor(holder.itemView.context.accentColor())
            }

            GeneralTheme.AUTO,
            GeneralTheme.BLACK -> {
                when (holder.itemView.context.resources?.configuration?.uiMode?.and(Configuration.UI_MODE_NIGHT_MASK)) {
                    Configuration.UI_MODE_NIGHT_YES -> {
                        holder.menu?.setColorFilter(ContextCompat.getColor(holder.itemView.context, android.R.color.white))
                        holder.title?.setTextColor(ContextCompat.getColor(holder.itemView.context, android.R.color.white))
                        holder.text?.setTextColor(ContextCompat.getColor(holder.itemView.context, android.R.color.white))
                    }
                    Configuration.UI_MODE_NIGHT_NO,
                    Configuration.UI_MODE_NIGHT_UNDEFINED -> {
                        holder.menu?.setColorFilter(ContextCompat.getColor(holder.itemView.context, android.R.color.black))
                        holder.title?.setTextColor(ContextCompat.getColor(holder.itemView.context, android.R.color.black))
                        holder.text?.setTextColor(ContextCompat.getColor(holder.itemView.context, android.R.color.black))
                    }
                    else -> {
                        holder.menu?.setColorFilter(ContextCompat.getColor(holder.itemView.context, android.R.color.white))
                        holder.title?.setTextColor(ContextCompat.getColor(holder.itemView.context, android.R.color.white))
                        holder.text?.setTextColor(ContextCompat.getColor(holder.itemView.context, android.R.color.white))
                    }
                }
            }
        }

        loadAlbumCover(album, holder)
    }

    protected open fun loadAlbumCover(album: Album, holder: ViewHolder) {
        if (holder.image != null) {
            requestManager.asBitmapPalette()
                .load(album.getAlbumGlideModel())
                .transition(getDefaultGlideTransition())
                .albumOptions(album)
                .into(object : ApexColoredTarget(holder.image) {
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

    open inner class ViewHolder(itemView: View) : com.ttop.apex2.adapters.base.MediaEntryViewHolder(itemView) {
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
        this.showSectionName = showSectionName
        setHasStableIds(true)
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
}