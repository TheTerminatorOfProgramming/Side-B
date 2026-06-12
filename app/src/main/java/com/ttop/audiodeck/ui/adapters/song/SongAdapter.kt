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

package com.ttop.audiodeck.ui.adapters.song

import android.annotation.SuppressLint
import android.view.*
import android.widget.SectionIndexer
import androidx.annotation.CallSuper
import androidx.annotation.LayoutRes
import androidx.annotation.MenuRes
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.fragment.app.FragmentActivity
import androidx.recyclerview.widget.RecyclerView
import com.ttop.audiodeck.R
import com.ttop.audiodeck.coil.DEFAULT_SONG_IMAGE
import com.ttop.audiodeck.core.model.action.SongClickBehavior
import com.ttop.audiodeck.core.model.sort.SortKey
import com.ttop.audiodeck.core.sort.SongSortMode
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.isActivated
import com.ttop.audiodeck.extensions.loadPaletteImage
import com.ttop.audiodeck.extensions.media.asSectionName
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.media.songDurationStr
import com.ttop.audiodeck.extensions.media.songInfo
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.extensions.utilities.buildInfoString
import com.ttop.audiodeck.extensions.utilities.normalize
import com.ttop.audiodeck.libraries.alphabetindex.Helpers.Companion.sectionsHelper
import com.ttop.audiodeck.ui.ISongCallback
import com.ttop.audiodeck.ui.component.base.AbsMultiSelectAdapter
import com.ttop.audiodeck.ui.component.base.MediaEntryViewHolder
import com.ttop.audiodeck.ui.component.menu.OnClickMenu
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.libraries.fastscroll.PopupTextProvider
import org.koin.androidx.viewmodel.ext.android.getViewModel
import java.util.Locale
import kotlin.toString

@SuppressLint("NotifyDataSetChanged")
@Suppress("LeakingThis")
open class SongAdapter(
    protected val activity: FragmentActivity,
    dataSet: List<Song>,
    recyclerView: RecyclerView?,
    margin: Int,
    @LayoutRes protected val itemLayoutRes: Int = R.layout.item_list,
    protected val sortMode: SongSortMode? = null,
    protected val callback: ISongCallback? = null,
) : AbsMultiSelectAdapter<SongAdapter.ViewHolder, Song>(activity, R.menu.menu_media_selection, recyclerView, margin), SectionIndexer, PopupTextProvider {

    private var mSectionPositions: ArrayList<Int>? = null
    private var sectionsTranslator = HashMap<Int, Int>()

    open var dataSet: List<Song> = dataSet
        set(value) {
            field = value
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
        val song: Song = dataSet[position]
        val isChecked = isChecked(song)
        holder.isActivated = isChecked
        holder.menu?.isGone = isChecked
        holder.title?.text = getSongTitle(song)
        holder.text?.text = song.displayArtistName()
        holder.text2?.visibility = View.VISIBLE
        holder.text2?.text = song.songDurationStr()
        holder.title?.setTextColor(activity.primaryColor())
        holder.text?.setTextColor(activity.primaryColor())
        holder.text2?.setTextColor(activity.primaryColor())
        // Check if imageContainer exists, so we can have a smooth transition without
        // CardView clipping, if it doesn't exist in current layout set transition name to image instead.
        if (holder.imageContainer != null) {
            holder.imageContainer.transitionName = song.id.toString()
        } else {
            holder.image?.transitionName = song.id.toString()
        }
        holder.loadPaletteImage(song, DEFAULT_SONG_IMAGE)
    }

    private fun getSongTitle(song: Song): String {
        return when (sortMode?.selectedKey) {
            SortKey.FileName -> song.fileName
            else -> song.title
        }
    }

    protected open fun getSongText(song: Song): String? {
        return when (sortMode?.selectedKey) {
            SortKey.Year -> if (song.year > 0) {
                buildInfoString(song.displayArtistName(), song.year.toString())
            } else {
                song.displayArtistName()
            }

            SortKey.Album -> buildInfoString(song.displayArtistName(), song.albumName)

            else -> song.songInfo()
        }
    }

    override fun getItemCount(): Int {
        return dataSet.size
    }

    override fun getItemId(position: Int): Long {
        return dataSet[position].id
    }

    override fun getIdentifier(position: Int): Song? {
        return dataSet[position]
    }

    override fun getName(item: Song): String? {
        return item.title
    }

    override fun onMultipleItemAction(menuItem: MenuItem, selection: List<Song>) {
        callback?.songsMenuItemClick(selection, menuItem)
    }

    override fun getPopupText(view: View, position: Int): CharSequence {
        val song = dataSet.getOrNull(position) ?: return ""
        return when (sortMode?.selectedKey) {
            SortKey.Album -> song.albumName.asSectionName(sortMode)
            SortKey.Artist -> song.displayArtistName().asSectionName(sortMode)
            SortKey.AZ -> song.title.asSectionName(sortMode)
            SortKey.Year -> ""
            SortKey.FileName -> song.fileName.asSectionName(sortMode)
            else -> song.title.asSectionName(sortMode)
        }
    }

    override fun getSections(): Array<Any>? {
        val strAlphabets: ArrayList<String> = ArrayList()

        for (i in dataSet.indices) {
            when (sortMode!!.selectedKey) {
                SortKey.AZ -> {
                    val name: String = dataSet[i].title
                    if (name.trim().isEmpty()) continue
                    val word =  name.take(1).normalize()

                    if (!strAlphabets.contains(word.uppercase())) {
                        strAlphabets.add(word.uppercase())
                    }
                }
                SortKey.FileName -> {
                    val name: String = dataSet[i].fileName
                    if (name.trim().isEmpty()) continue
                    val word =  name.take(1).normalize()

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
                    val word =  name.take(1).normalize()

                    if (!strAlphabets.contains(word.uppercase())) {
                        strAlphabets.add(word.uppercase())
                    }
                }
                SortKey.Album -> {
                    val name : String = dataSet[i].albumName[0].toString()
                    if (name.trim().isEmpty()) continue
                    val word =  name.take(1).normalize()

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
                else ->{}
            }
        }

        val sections: MutableList<String> = ArrayList(strAlphabets.size)

        mSectionPositions = ArrayList()
        run {
            var i = 0
            val size = dataSet.size
            while (i < size) {
                val section = when (sortMode!!.selectedKey) {
                    SortKey.AZ -> dataSet[i].title[0].toString().uppercase(Locale.getDefault())
                    SortKey.Artist -> {
                        if (Preferences.preferAlbumArtistName) {
                            dataSet[i].albumArtistName?.get(0).toString().uppercase(Locale.getDefault())
                        }else {
                            dataSet[i].artistName[0].toString().uppercase(Locale.getDefault())
                        }
                    }
                    SortKey.Album -> dataSet[i].albumName[0].toString().uppercase(Locale.getDefault())
                    SortKey.Year -> dataSet[i].year.toString()
                    else -> dataSet[i].title[0].toString().uppercase(Locale.getDefault())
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

    open inner class ViewHolder(view: View) : MediaEntryViewHolder(view) {
        protected open val song: Song
            get() = dataSet[bindingAdapterPosition]

        @get:MenuRes
        protected open val songMenuRes: Int
            get() = R.menu.menu_item_song

        protected val sharedElements: Array<Pair<View, String>>?
            get() = if (image != null && image.isVisible) arrayOf(image to image.transitionName) else null

        protected val songClickBehavior: SongClickBehavior
            get() = Preferences.songClickAction

        @CallSuper
        protected open fun onPrepareSongMenu(menu: Menu) {
            menu.findItem(R.id.action_play)
                ?.isVisible = !songClickBehavior.isAbleToPlay || Preferences.playOptionAlwaysVisible
        }

        protected open fun onSongMenuItemClick(item: MenuItem): Boolean {
            if (item.itemId == R.id.action_play) {
                val playerViewModel = activity.getViewModel<PlayerViewModel>()
                val playOptionBehavior = Preferences.playOptionClickBehavior
                playerViewModel.openSongs(bindingAdapterPosition, dataSet, playOptionBehavior)
                return true
            }
            return callback?.songMenuItemClick(song, item, sharedElements) ?: false
        }

        override fun onClick(view: View) {
            if (isInQuickSelectMode) {
                toggleChecked(bindingAdapterPosition)
            } else {
                val songClickBehavior = Preferences.songClickAction
                val playerViewModel = activity.getViewModel<PlayerViewModel>()
                playerViewModel.openSongs(bindingAdapterPosition, dataSet, songClickBehavior)
                if (!songClickBehavior.isAbleToPlay) {
                    activity.showToast(R.string.added_title_to_playing_queue)
                }
            }
        }

        override fun onLongClick(view: View): Boolean {
            return toggleChecked(bindingAdapterPosition)
        }

        init {
            menu?.setOnClickListener(object : OnClickMenu() {
                override val popupMenuRes: Int
                    get() = songMenuRes

                override fun onPreparePopup(menu: Menu) {
                    view.performHapticFeedback()
                    onPrepareSongMenu(menu)
                }

                override fun onMenuItemClick(item: MenuItem): Boolean {
                    return onSongMenuItemClick(item)
                }
            })
        }
    }

    init {
        setHasStableIds(true)
    }

}