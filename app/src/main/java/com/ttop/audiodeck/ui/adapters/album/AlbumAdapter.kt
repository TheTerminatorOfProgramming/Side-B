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

import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.SectionIndexer
import androidx.annotation.LayoutRes
import androidx.core.view.isGone
import androidx.fragment.app.FragmentActivity
import androidx.recyclerview.widget.RecyclerView
import com.ttop.audiodeck.R
import com.ttop.audiodeck.coil.DEFAULT_ALBUM_IMAGE
import com.ttop.audiodeck.core.model.sort.SortKey
import com.ttop.audiodeck.core.sort.AlbumSortMode
import com.ttop.audiodeck.core.sort.SongSortMode
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.extensions.isActivated
import com.ttop.audiodeck.extensions.loadPaletteImage
import com.ttop.audiodeck.extensions.media.albumInfo
import com.ttop.audiodeck.extensions.media.asSectionName
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.media.songCountStr
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.utilities.buildInfoString
import com.ttop.audiodeck.extensions.utilities.normalize
import com.ttop.audiodeck.libraries.alphabetindex.Helpers.Companion.sectionsHelper
import com.ttop.audiodeck.playback.shuffle.OpenShuffleMode
import com.ttop.audiodeck.ui.IAlbumCallback
import com.ttop.audiodeck.ui.component.base.AbsMultiSelectAdapter
import com.ttop.audiodeck.ui.component.base.MediaEntryViewHolder
import com.ttop.audiodeck.ui.component.menu.OnClickMenu
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.libraries.fastscroll.PopupTextProvider
import java.util.Locale
import kotlin.Int
import kotlin.properties.Delegates
import kotlin.reflect.KProperty
import kotlin.toString

open class AlbumAdapter(
    protected val activity: FragmentActivity,
    dataSet: List<Album>,
    @LayoutRes
    protected val itemLayoutRes: Int,
    protected val sortMode: AlbumSortMode? = null,
    protected val callback: IAlbumCallback? = null,
    recyclerView: RecyclerView?,
    margin: Int,
) : AbsMultiSelectAdapter<AlbumAdapter.ViewHolder, Album>(activity, R.menu.menu_media_selection, recyclerView, margin),
    SectionIndexer, PopupTextProvider {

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
        holder.title?.setTextColor(activity.primaryColor())
        holder.text?.setTextColor(activity.primaryColor())
        // Check if imageContainer exists, so we can have a smooth transition without
        // CardView clipping, if it doesn't exist in current layout set transition name to image instead.
        if (holder.imageContainer != null) {
            holder.imageContainer.transitionName = album.id.toString()
        } else {
            holder.image?.transitionName = album.id.toString()
        }
        holder.loadPaletteImage(album, DEFAULT_ALBUM_IMAGE)
    }

    private fun getAlbumTitle(album: Album): String {
        return album.name
    }

    protected open fun getAlbumText(holder: ViewHolder, album: Album): String? {
        if (sortMode?.selectedKey == SortKey.SongCount) {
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

    override fun getPopupText(view: View, position: Int): CharSequence {
        val album = dataSet.getOrNull(position) ?: return ""
        return when (sortMode?.selectedKey) {
            SortKey.Artist -> album.displayArtistName().asSectionName(sortMode)
            SortKey.AZ -> album.name.asSectionName(sortMode)
            else -> album.name.asSectionName(sortMode)
        }
    }

    override fun getSections(): Array<Any>? {
        val strAlphabets: ArrayList<String> = ArrayList()

        for (i in dataSet.indices) {
            when (sortMode!!.selectedKey) {
                SortKey.AZ -> {
                    val name: String = dataSet[i].name
                    if (name.trim().isEmpty()) continue
                    val word = name.substring(0, 1).normalize()

                    if (!strAlphabets.contains(word.uppercase())) {
                        strAlphabets.add(word.uppercase())
                    }
                }
                SortKey.Artist -> {
                    val name = if (Preferences.preferAlbumArtistName) {
                        dataSet[i].albumArtistName?.get(0).toString()
                    }else {
                        dataSet[i].artistName[0].toString()
                    }
                    if (name.trim().isEmpty()) continue
                    val word = name.substring(0, 1).normalize()

                    if (!strAlphabets.contains(word.uppercase())) {
                        strAlphabets.add(word.uppercase())
                    }
                }
                SortKey.Year -> {
                    val name = dataSet[i].year
                    if (!strAlphabets.contains(name.toString())) {
                        strAlphabets.add(name.toString())
                    }
                }
                SortKey.SongCount -> {
                    val name : String = dataSet[i].songCount.toString()
                    if (!strAlphabets.contains(name.uppercase())) {
                        strAlphabets.add(name.uppercase())
                    }
                }
                else -> {}
            }
        }

        val sections: MutableList<String> = ArrayList(strAlphabets.size)

        mSectionPositions = ArrayList()
        run {
            var i = 0
            val size = dataSet.size
            while (i < size) {
                val section = when (sortMode!!.selectedKey) {
                    SortKey.AZ -> dataSet[i].name[0].toString().uppercase(Locale.getDefault())
                    SortKey.Artist -> {
                        if (Preferences.preferAlbumArtistName) {
                            dataSet[i].albumArtistName?.get(0).toString().uppercase(Locale.getDefault())
                        }else {
                            dataSet[i].artistName[0].toString().uppercase(Locale.getDefault())
                        }
                    }
                    SortKey.Year -> dataSet[i].year.toString()
                    SortKey.SongCount -> dataSet[i].songCount.toString()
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
            get() = dataSet[bindingAdapterPosition]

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
                toggleChecked(bindingAdapterPosition)
            } else {
                callback?.albumClick(album, sharedElements)
            }
        }

        override fun onLongClick(view: View): Boolean {
            toggleChecked(bindingAdapterPosition)
            return true
        }

        init {
            menu?.setOnClickListener(object : OnClickMenu() {
                override val popupMenuRes: Int
                    get() = R.menu.menu_item_album

                override fun onPreparePopup(menu: Menu) {
                    itemView.performHapticFeedback()
                }

                override fun onMenuItemClick(item: MenuItem): Boolean {
                    return callback?.albumMenuItemClick(album, item, sharedElements) ?: false
                }
            })
            play?.setOnClickListener {
                val albumSongs = with(SongSortMode.AlbumSongs) {
                    album.songs.sorted()
                }
                getViewModel<PlayerViewModel>()
                    ?.openQueue(albumSongs, shuffleMode = OpenShuffleMode.Off)
            }
        }
    }

    init {
        setHasStableIds(true)
    }
}