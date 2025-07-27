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

package com.ttop.audiodeck.adapters.song

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.view.*
import android.widget.SectionIndexer
import androidx.annotation.CallSuper
import androidx.annotation.LayoutRes
import androidx.annotation.MenuRes
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.content.ContextCompat
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.fragment.app.FragmentActivity
import com.bumptech.glide.Glide
import com.ttop.audiodeck.R
import com.ttop.audiodeck.adapters.base.AbsMultiSelectAdapter
import com.ttop.audiodeck.adapters.base.MediaEntryViewHolder
import com.ttop.audiodeck.adapters.extension.isActivated
import com.ttop.audiodeck.adapters.extension.isValidPosition
import com.ttop.audiodeck.adapters.extension.setColors
import com.ttop.audiodeck.extensions.glide.asBitmapPalette
import com.ttop.audiodeck.extensions.glide.getDefaultGlideTransition
import com.ttop.audiodeck.extensions.glide.getSongGlideModel
import com.ttop.audiodeck.extensions.glide.songOptions
import com.ttop.audiodeck.extensions.isNightMode
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.media.sectionName
import com.ttop.audiodeck.extensions.media.songInfo
import com.ttop.audiodeck.extensions.resources.accentColor
import com.ttop.audiodeck.extensions.utilities.buildInfoString
import com.ttop.audiodeck.glide.AudioDeckColoredTarget
import com.ttop.audiodeck.helper.color.MediaNotificationProcessor
import com.ttop.audiodeck.helper.menu.OnClickMenu
import com.ttop.audiodeck.interfaces.ISongCallback
import com.ttop.audiodeck.libraries.alphabetindex.Helpers.Companion.sectionsHelper
import com.ttop.audiodeck.model.Song
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.sort.SortKeys
import com.ttop.audiodeck.util.sort.SortOrder
import com.ttop.audiodeck.viewmodels.player.PlayerViewModel
import org.koin.androidx.viewmodel.ext.android.getViewModel
import java.util.Locale
import kotlin.properties.Delegates
import kotlin.reflect.KProperty

@SuppressLint("NotifyDataSetChanged")
@Suppress("LeakingThis")
open class SongAdapter(
    protected val activity: FragmentActivity,
    dataSet: List<Song>,
    @param:LayoutRes protected val itemLayoutRes: Int = R.layout.item_list,
    protected val sortOrder: SortOrder? = null,
    protected val callback: ISongCallback? = null,
) : AbsMultiSelectAdapter<SongAdapter.ViewHolder, Song>(activity, R.menu.menu_media_selection), SectionIndexer {

    private var mSectionPositions: ArrayList<Int>? = null
    private var sectionsTranslator = HashMap<Int, Int>()

    var dataSet by Delegates.observable(dataSet) { _: KProperty<*>, _: List<Song>, _: List<Song> ->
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
        holder.text?.text = getSongText(song)

        holder.dragView?.imageTintList = when (Preferences.generalTheme) {
            GeneralTheme.BLACK,
            GeneralTheme.AUTO -> {
                if (activity.isNightMode) {
                    ColorStateList.valueOf(ContextCompat.getColor(activity, android.R.color.white))
                }else {
                    ColorStateList.valueOf(ContextCompat.getColor(activity, android.R.color.black))
                }
            }
            GeneralTheme.MD3 -> ColorStateList.valueOf(activity.accentColor())
            else -> ColorStateList.valueOf(activity.accentColor())
        }

        holder.menu?.iconTint = when (Preferences.generalTheme) {
            GeneralTheme.BLACK,
            GeneralTheme.AUTO -> {
                if (activity.isNightMode) {
                    ColorStateList.valueOf(ContextCompat.getColor(activity, android.R.color.white))
                }else {
                    ColorStateList.valueOf(ContextCompat.getColor(activity, android.R.color.black))
                }
            }
            GeneralTheme.MD3 -> ColorStateList.valueOf(activity.accentColor())
            else -> ColorStateList.valueOf(activity.accentColor())
        }

        holder.title?.setTextColor(when (Preferences.generalTheme) {
            GeneralTheme.BLACK,
            GeneralTheme.AUTO -> {
                if (activity.isNightMode) {
                    ContextCompat.getColor(activity, android.R.color.white)
                }else {
                    ContextCompat.getColor(activity, android.R.color.black)
                }
            }
            GeneralTheme.MD3 -> activity.accentColor()
            else -> activity.accentColor()
        })

        holder.text?.setTextColor(when (Preferences.generalTheme) {
            GeneralTheme.BLACK,
            GeneralTheme.AUTO -> {
                if (activity.isNightMode) {
                    ContextCompat.getColor(activity, android.R.color.white)
                }else {
                    ContextCompat.getColor(activity, android.R.color.black)
                }
            }
            GeneralTheme.MD3 -> activity.accentColor()
            else -> activity.accentColor()
        })

        // Check if imageContainer exists, so we can have a smooth transition without
        // CardView clipping, if it doesn't exist in current layout set transition name to image instead.
        if (holder.imageContainer != null) {
            holder.imageContainer.transitionName = song.id.toString()
        } else {
            holder.image?.transitionName = song.id.toString()
        }
        loadAlbumCover(song, holder)
    }

    protected open fun loadAlbumCover(song: Song, holder: ViewHolder) {
        if (holder.image != null) {
            Glide.with(holder.image)
                .asBitmapPalette()
                .load(song.getSongGlideModel())
                .transition(getDefaultGlideTransition())
                .songOptions(song)
                .into(object : AudioDeckColoredTarget(holder.image) {
                    override fun onColorReady(colors: MediaNotificationProcessor) {
                        holder.setColors(colors)
                    }
                })
        }
    }

    private fun getSongTitle(song: Song): String {
        return song.title
    }

    protected open fun getSongText(song: Song): String? {
        if (sortOrder?.value == SortKeys.YEAR) {
            if (song.year > 0) {
                return buildInfoString(song.displayArtistName(), song.year.toString())
            }
            return song.displayArtistName()
        } else if (sortOrder?.value == SortKeys.ALBUM) {
            return buildInfoString(song.displayArtistName(), song.albumName)
        }
        return song.songInfo()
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

    override fun getSections(): Array<Any>? {
        val mSections = "#ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val sections: MutableList<String> = ArrayList(27)
        val alphabetFull = ArrayList<String>()
        mSectionPositions = ArrayList()
        run {
            var i = 0
            val size = dataSet.size
            while (i < size) {
                val section = dataSet[i].title[0].toString().uppercase(Locale.getDefault())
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

    open inner class ViewHolder(view: View) : MediaEntryViewHolder(view) {
        protected open val song: Song
            get() = dataSet[layoutPosition]

        @get:MenuRes
        protected open val songMenuRes: Int
            get() = R.menu.menu_item_song

        protected val sharedElements: Array<Pair<View, String>>?
            get() = if (image != null && image.isVisible) arrayOf(image to image.transitionName) else null

        @CallSuper
        protected open fun onPrepareSongMenu(menu: Menu) {
        }

        protected open fun onSongMenuItemClick(item: MenuItem): Boolean {
            return callback?.songMenuItemClick(song, item, sharedElements) ?: false
        }

        override fun onClick(view: View) {
            if (!isValidPosition)
                return

            if (isInQuickSelectMode) {
                toggleChecked(layoutPosition)
            } else {
                val playerViewModel = activity.getViewModel<PlayerViewModel>()
                playerViewModel.openQueue(dataSet, layoutPosition)
            }
        }

        override fun onLongClick(view: View): Boolean {
            return isValidPosition && toggleChecked(layoutPosition)
        }

        init {
            menu?.setOnClickListener(object : OnClickMenu() {
                override val popupMenuRes: Int
                    get() = songMenuRes

                override fun onPreparePopup(menu: Menu) {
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