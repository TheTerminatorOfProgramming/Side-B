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

package com.ttop.apex2.adapters.artist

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
import com.ttop.apex2.adapters.extension.isValidPosition
import com.ttop.apex2.adapters.extension.setColors
import com.ttop.apex2.extensions.glide.artistOptions
import com.ttop.apex2.extensions.glide.asBitmapPalette
import com.ttop.apex2.extensions.glide.getArtistGlideModel
import com.ttop.apex2.extensions.glide.getDefaultGlideTransition
import com.ttop.apex2.extensions.media.artistInfo
import com.ttop.apex2.extensions.media.displayName
import com.ttop.apex2.extensions.resources.accentColor
import com.ttop.apex2.glide.ApexColoredTarget
import com.ttop.apex2.helper.color.MediaNotificationProcessor
import com.ttop.apex2.helper.menu.OnClickMenu
import com.ttop.apex2.interfaces.IArtistCallback
import com.ttop.apex2.libraries.alphabetindex.Helpers.Companion.sectionsHelper
import com.ttop.apex2.model.Artist
import com.ttop.apex2.util.GeneralTheme
import com.ttop.apex2.util.Preferences
import java.util.Locale
import kotlin.properties.Delegates
import kotlin.reflect.KProperty

open class ArtistAdapter(
    activity: FragmentActivity,
    protected val requestManager: RequestManager,
    dataSet: List<Artist>,
    @LayoutRes protected val itemLayoutRes: Int,
    protected val callback: IArtistCallback? = null,
    showSectionName: Boolean = true
) : AbsMultiSelectAdapter<ArtistAdapter.ViewHolder, Artist>(activity, R.menu.menu_media_selection),
    SectionIndexer {

    private var albumArtistsOnly = false

    private var showSectionName = true
    private var mSectionPositions: ArrayList<Int>? = null
    private var sectionsTranslator = HashMap<Int, Int>()

    var dataSet by Delegates.observable(dataSet) { _: KProperty<*>, _: List<Artist>, _: List<Artist> ->
        albumArtistsOnly = Preferences.onlyAlbumArtists
        notifyDataSetChanged()
    }

    protected open fun createArtistHolder(view: View, viewType: Int): ViewHolder {
        return ViewHolder(view)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view: View = LayoutInflater.from(parent.context).inflate(itemLayoutRes, parent, false)
        return createArtistHolder(view, viewType)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val artist: Artist = dataSet[position]
        val isChecked = isChecked(artist)
        holder.isActivated = isChecked
        holder.menu?.isGone = isChecked
        holder.title?.text = getArtistTitle(artist)
        holder.text?.text = getArtistText(holder, artist)
        val transitionName = if (albumArtistsOnly) artist.name else artist.id.toString()
        if (holder.imageContainer != null) {
            holder.imageContainer.transitionName = transitionName
        } else {
            holder.image?.transitionName = transitionName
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

        loadArtistImage(artist, holder)
    }

    protected open fun loadArtistImage(artist: Artist, holder: ViewHolder) {
        if (holder.image != null) {
            requestManager.asBitmapPalette()
                .load(artist.getArtistGlideModel())
                .transition(getDefaultGlideTransition())
                .artistOptions(artist)
                .into(object : ApexColoredTarget(holder.image) {
                    override fun onColorReady(colors: MediaNotificationProcessor) {
                        holder.setColors(colors)
                    }
                })
        }
    }

    private fun getArtistTitle(artist: Artist): String {
        return artist.displayName()
    }

    private fun getArtistText(holder: ViewHolder, artist: Artist): String {
        return artist.artistInfo(holder.itemView.context)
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

    open inner class ViewHolder(itemView: View) : com.ttop.apex2.adapters.base.MediaEntryViewHolder(itemView) {

        protected val artist: Artist
            get() = dataSet[layoutPosition]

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
            if (!isValidPosition)
                return

            if (isInQuickSelectMode) {
                toggleChecked(layoutPosition)
            } else {
                callback?.artistClick(artist, sharedElements)
            }
        }

        override fun onLongClick(view: View): Boolean {
            return isValidPosition && toggleChecked(layoutPosition)
        }

        init {
            menu?.setOnClickListener(object : OnClickMenu() {
                override val popupMenuRes: Int
                    get() = R.menu.menu_item_artist

                override fun onMenuItemClick(item: MenuItem): Boolean {
                    return onArtistMenuItemClick(item)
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