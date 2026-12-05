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

import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.StyleSpan
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.core.view.isGone
import androidx.fragment.app.FragmentActivity
import androidx.recyclerview.widget.RecyclerView
import coil3.load
import com.ttop.audiodeck.R
import com.ttop.audiodeck.coil.DEFAULT_GENRE_IMAGE
import com.ttop.audiodeck.coil.albumImage
import com.ttop.audiodeck.coil.artistImage
import com.ttop.audiodeck.coil.placeholderDrawableRes
import com.ttop.audiodeck.coil.playlistImage
import com.ttop.audiodeck.coil.songImage
import com.ttop.audiodeck.data.local.room.PlaylistWithSongs
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.Genre
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.media.albumInfo
import com.ttop.audiodeck.extensions.media.artistInfo
import com.ttop.audiodeck.extensions.media.asNumberOfSongs
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.media.displayName
import com.ttop.audiodeck.extensions.media.songInfo
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.ui.ISearchCallback
import com.ttop.audiodeck.ui.component.base.AbsMultiSelectAdapter
import com.ttop.audiodeck.ui.component.base.IMasterDetailSelectable
import com.ttop.audiodeck.ui.component.base.applyMasterDetailHighlight
import com.ttop.audiodeck.ui.component.base.notifyMasterDetailSelectionChanged
import com.ttop.audiodeck.ui.component.menu.OnClickMenu
import kotlin.properties.Delegates
import kotlin.reflect.KProperty

data class RecentSearchItem(val query: String)
data object RecentSearchesHeader

open class SearchAdapter(
    protected val activity: FragmentActivity,
    dataSet: List<Any>,
    recyclerView: RecyclerView?,
    margin: Int,
    private val callback: ISearchCallback? = null
) : AbsMultiSelectAdapter<SearchAdapter.ViewHolder, Song>(activity, R.menu.menu_media_selection, recyclerView, margin),
    IMasterDetailSelectable {

    var highlightQuery: String = ""

    var dataSet by Delegates.observable(dataSet) { _: KProperty<*>, _: List<Any>, _: List<Any> ->
        _keyboardFocusedPosition = RecyclerView.NO_POSITION
        notifyDataSetChanged()
    }

    private var _selectedDetailKey: String? = null
    override var selectedDetailKey: String?
        get() = _selectedDetailKey
        set(value) {
            if (_selectedDetailKey == value) return
            val oldKey = _selectedDetailKey
            _selectedDetailKey = value
            notifyMasterDetailSelectionChanged(dataSet, oldKey, value) { detailKeyFor(it) }
        }

    private var _keyboardFocusedPosition: Int = RecyclerView.NO_POSITION
    var keyboardFocusedPosition: Int
        get() = _keyboardFocusedPosition
        set(value) {
            if (_keyboardFocusedPosition == value) return
            val oldPos = _keyboardFocusedPosition
            _keyboardFocusedPosition = value
            if (oldPos in dataSet.indices) notifyItemChanged(oldPos)
            if (value in dataSet.indices) notifyItemChanged(value)
        }

    fun updateData(newData: List<Any>, query: String) {
        highlightQuery = query.trim()
        dataSet = newData
    }

    fun isSelectablePosition(position: Int): Boolean {
        val item = dataSet.getOrNull(position) ?: return false
        return item !is String && item !is RecentSearchesHeader
    }

    fun findNextSelectablePosition(fromPosition: Int, direction: Int): Int {
        if (dataSet.isEmpty()) return RecyclerView.NO_POSITION
        var pos = if (fromPosition == RecyclerView.NO_POSITION) {
            if (direction > 0) 0 else return RecyclerView.NO_POSITION
        } else {
            fromPosition + direction
        }
        while (pos in dataSet.indices) {
            if (isSelectablePosition(pos)) return pos
            pos += direction
        }
        return RecyclerView.NO_POSITION
    }

    fun firstSelectablePosition(): Int = findNextSelectablePosition(RecyclerView.NO_POSITION, +1)

    fun activateItemAt(position: Int): Boolean {
        val item = dataSet.getOrNull(position) ?: return false
        when (item) {
            is Song -> callback?.songClick(item, dataSet)
            is Album -> callback?.albumClick(item, emptyArray())
            is Artist -> callback?.artistClick(item, emptyArray())
            is PlaylistWithSongs -> callback?.playlistClick(item)
            is Genre -> callback?.genreClick(item)
            is RecentSearchItem -> callback?.recentSearchClick(item.query)
            else -> return false
        }
        return true
    }

    override fun getIdentifier(position: Int): Song? {
        val item = dataSet[position]
        return item as? Song
    }

    override fun getName(item: Song): String {
        return item.title
    }

    override fun onMultipleItemAction(menuItem: MenuItem, selection: List<Song>) {
        callback?.onMultipleItemAction(menuItem, selection)
    }

    override fun getItemViewType(position: Int): Int {
        return when (dataSet[position]) {
            is Album -> ALBUM
            is Artist -> ARTIST
            is Song -> SONG
            is PlaylistWithSongs -> PLAYLIST
            is Genre -> GENRE
            is RecentSearchItem -> RECENT_SEARCH
            is RecentSearchesHeader -> RECENT_SEARCH_HEADER
            else -> HEADER
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        val layoutRes = when (viewType) {
            HEADER -> R.layout.sub_header
            RECENT_SEARCH -> R.layout.item_recent_search
            RECENT_SEARCH_HEADER -> R.layout.item_recent_search_header
            else -> R.layout.item_list
        }
        return ViewHolder(inflater.inflate(layoutRes, parent, false), viewType)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = dataSet[position]
        val primaryColor = activity.primaryColor()
        val isKeyboardFocused = position == _keyboardFocusedPosition
        val isMasterSelected = _selectedDetailKey != null && detailKeyFor(item) == _selectedDetailKey

        when (getItemViewType(position)) {
            ALBUM -> {
                val album = item as Album
                holder.title?.text = highlightMatch(album.name.displayArtistName(), highlightQuery, primaryColor)
                holder.text?.text = highlightMatch(album.albumInfo(), highlightQuery, primaryColor)
                holder.title?.setTextColor(primaryColor)
                holder.text?.setTextColor(primaryColor)
                holder.text2?.visibility = View.GONE
                holder.image?.let {
                    it.transitionName = album.id.toString()
                    it.albumImage(album)
                }
                applyHighlightBackground(holder.itemView, isMasterSelected, isKeyboardFocused, primaryColor)
            }

            ARTIST -> {
                val artist = item as Artist
                holder.title?.text = highlightMatch(artist.displayName(), highlightQuery, primaryColor)
                holder.text?.text = highlightMatch(artist.artistInfo(holder.itemView.context), highlightQuery, primaryColor)
                holder.title?.setTextColor(primaryColor)
                holder.text?.setTextColor(primaryColor)
                holder.text2?.visibility = View.GONE
                holder.image?.let {
                    it.transitionName = if (artist.isAlbumArtist) artist.name else artist.id.toString()
                    it.artistImage(artist)
                }
                applyHighlightBackground(holder.itemView, isMasterSelected, isKeyboardFocused, primaryColor)
            }

            SONG -> {
                val song = item as Song
                val isChecked = isChecked(song)
                holder.isActivated = isChecked
                holder.menu?.isGone = isChecked
                holder.title?.text = highlightMatch(song.title, highlightQuery, primaryColor)
                holder.text?.text = highlightMatch(song.songInfo(), highlightQuery, primaryColor)
                holder.title?.setTextColor(primaryColor)
                holder.text?.setTextColor(primaryColor)
                holder.text2?.visibility = View.GONE
                holder.image?.songImage(song)
                if (isChecked) {
                    holder.itemView.setBackgroundResource(R.drawable.rect_selector_strong)
                } else {
                    applyHighlightBackground(holder.itemView, false, isKeyboardFocused, primaryColor)
                }
            }

            PLAYLIST -> {
                val playlist = item as PlaylistWithSongs
                holder.title?.text = highlightMatch(playlist.playlistEntity.playlistName, highlightQuery, primaryColor)
                holder.text?.text = playlist.songCount.asNumberOfSongs(holder.itemView.context)
                holder.title?.setTextColor(primaryColor)
                holder.text?.setTextColor(primaryColor)
                holder.text2?.visibility = View.GONE
                holder.image?.playlistImage(playlist)
                applyHighlightBackground(holder.itemView, isMasterSelected, isKeyboardFocused, primaryColor)
            }

            GENRE -> {
                val genre = item as Genre
                holder.title?.text = highlightMatch(genre.name, highlightQuery, primaryColor)
                holder.text?.text = genre.songCount.asNumberOfSongs(holder.itemView.context)
                holder.text2?.visibility = View.GONE
                holder.title?.setTextColor(primaryColor)
                holder.text?.setTextColor(primaryColor)
                holder.image?.load(genre) {
                    placeholderDrawableRes(holder.image.context, DEFAULT_GENRE_IMAGE)
                }
                applyHighlightBackground(holder.itemView, isMasterSelected, isKeyboardFocused, primaryColor)
            }

            RECENT_SEARCH -> {
                val recent = item as RecentSearchItem
                holder.title?.text = recent.query
                holder.title?.setTextColor(primaryColor)
                applyHighlightBackground(holder.itemView, false, isKeyboardFocused, primaryColor)
            }

            RECENT_SEARCH_HEADER -> {
                holder.clearRecent?.setTextColor(primaryColor)
            }

            else -> holder.title?.text = item.toString()
        }
    }

    private fun applyHighlightBackground(
        view: View,
        isMasterSelected: Boolean,
        isKeyboardFocused: Boolean,
        primaryColor: Int
    ) {
        view.applyMasterDetailHighlight(
            isSelected = isMasterSelected,
            primaryColor = primaryColor,
            isKeyboardFocused = isKeyboardFocused
        )
    }

    private fun highlightMatch(text: String, query: String, primaryColor: Int): CharSequence {
        if (query.isBlank() || text.isBlank()) return text
        val lowerText = text.lowercase()
        val lowerQuery = query.lowercase()

        val ranges = mutableListOf<IntRange>()
        var startIndex = lowerText.indexOf(lowerQuery)
        while (startIndex >= 0) {
            ranges.add(startIndex until (startIndex + lowerQuery.length))
            startIndex = lowerText.indexOf(lowerQuery, startIndex + lowerQuery.length)
        }

        if (ranges.isEmpty() && lowerQuery.contains(' ')) {
            val tokens = lowerQuery.split(' ').filter { it.length >= 2 }.distinct()
            for (token in tokens) {
                var idx = lowerText.indexOf(token)
                while (idx >= 0) {
                    ranges.add(idx until (idx + token.length))
                    idx = lowerText.indexOf(token, idx + token.length)
                }
            }
        }

        if (ranges.isEmpty()) return text

        val spannable = SpannableString(text)
        val highlightBg = ColorUtils.setAlphaComponent(primaryColor, 52)
        for (range in ranges) {
            val endExclusive = (range.last + 1).coerceAtMost(text.length)
            if (range.first in 0 until endExclusive) {
                spannable.setSpan(
                    StyleSpan(Typeface.BOLD),
                    range.first,
                    endExclusive,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                spannable.setSpan(
                    BackgroundColorSpan(highlightBg),
                    range.first,
                    endExclusive,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }
        return spannable
    }

    override fun getItemCount(): Int {
        return dataSet.size
    }

    inner class ViewHolder(itemView: View, private val itemViewType: Int) :
        RecyclerView.ViewHolder(itemView), View.OnClickListener, View.OnLongClickListener {

        val image: ImageView? = itemView.findViewById(R.id.image)
        val title: TextView? = itemView.findViewById(R.id.title)
        val text: TextView? = itemView.findViewById(R.id.text)
        val text2: TextView? = itemView.findViewById(R.id.text2)
        val menu: View? = itemView.findViewById(R.id.menu)
        val removeRecent: View? = itemView.findViewById(R.id.remove_recent)
        val clearRecent: TextView? = itemView.findViewById(R.id.clear_recent)

        init {
            if (itemViewType != HEADER && itemViewType != RECENT_SEARCH_HEADER) {
                itemView.setOnClickListener(this)
                if (itemViewType != RECENT_SEARCH) {
                    itemView.setOnLongClickListener(this)
                    itemView.isLongClickable = true
                }
            }
            removeRecent?.setOnClickListener {
                val pos = bindingAdapterPosition
                val recent = dataSet.getOrNull(pos) as? RecentSearchItem ?: return@setOnClickListener
                callback?.recentSearchRemove(recent.query)
            }
            clearRecent?.setOnClickListener {
                callback?.clearRecentSearches()
            }
        }

        var isActivated: Boolean
            get() = itemView.isActivated
            set(activated) {
                itemView.isActivated = activated
            }

        private val sharedElements: Array<Pair<View, String>>
            get() = image?.let { arrayOf(it to (it.transitionName ?: "")) } ?: emptyArray()

        override fun onClick(view: View) {
            val pos = bindingAdapterPosition
            if (pos == RecyclerView.NO_POSITION || pos !in dataSet.indices) return
            val item = dataSet[pos]
            when (itemViewType) {
                ALBUM -> callback?.albumClick(item as Album, sharedElements)
                ARTIST -> callback?.artistClick(item as Artist, sharedElements)
                SONG -> {
                    val song = item as Song
                    if (isInQuickSelectMode) {
                        toggleChecked(pos)
                    } else {
                        callback?.songClick(song, dataSet)
                    }
                }
                GENRE -> callback?.genreClick(item as Genre)
                PLAYLIST -> callback?.playlistClick(item as PlaylistWithSongs)
                RECENT_SEARCH -> callback?.recentSearchClick((item as RecentSearchItem).query)
            }
        }

        override fun onLongClick(view: View): Boolean {
            val pos = bindingAdapterPosition
            if (pos == RecyclerView.NO_POSITION) return false
            return when (itemViewType) {
                SONG -> toggleChecked(pos)
                else -> menu?.let {
                    it.callOnClick()
                    true
                } ?: false
            }
        }

        private val menuRes = when (itemViewType) {
            SONG -> R.menu.menu_item_song
            ALBUM -> R.menu.menu_item_album
            ARTIST -> R.menu.menu_item_artist
            PLAYLIST -> R.menu.menu_item_playlist
            else -> 0
        }

        init {
            menu?.apply {
                visibility = if (menuRes != 0) {
                    setOnClickListener(object : OnClickMenu() {
                        override val popupMenuRes: Int
                            get() = menuRes

                        override fun onPreparePopup(menu: Menu) {
                            menu.removeItem(R.id.action_play)
                        }

                        override fun onMenuItemClick(item: MenuItem): Boolean {
                            val pos = bindingAdapterPosition
                            if (pos !in dataSet.indices) return false
                            when (val data = dataSet[pos]) {
                                is Song -> return callback?.songMenuItemClick(data, item) ?: false
                                is Album -> return callback?.albumMenuItemClick(data, item, sharedElements) ?: false
                                is Artist -> return callback?.artistMenuItemClick(data, item, sharedElements) ?: false
                                is PlaylistWithSongs -> return callback?.playlistMenuItemClick(data, item) ?: false
                            }
                            return false
                        }
                    })
                    View.VISIBLE
                } else {
                    View.GONE
                }
            }
        }
    }

    companion object {
        private const val HEADER = 0
        private const val ALBUM = 1
        private const val ARTIST = 2
        private const val SONG = 3
        private const val PLAYLIST = 4
        private const val GENRE = 5
        private const val RECENT_SEARCH = 6
        private const val RECENT_SEARCH_HEADER = 7

        fun detailKeyFor(item: Any): String? = when (item) {
            is Album -> "album_${item.id}"
            is Artist -> "artist_${item.id}_${item.name}"
            is PlaylistWithSongs -> "playlist_${item.playlistEntity.playListId}"
            is Genre -> "genre_${item.id}_${item.name}"
            else -> null
        }
    }
}
