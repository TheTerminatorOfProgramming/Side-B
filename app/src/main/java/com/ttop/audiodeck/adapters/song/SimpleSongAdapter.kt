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

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.bumptech.glide.Glide
import com.ttop.audiodeck.extensions.glide.getDefaultGlideTransition
import com.ttop.audiodeck.extensions.glide.getSongGlideModel
import com.ttop.audiodeck.extensions.glide.songOptions
import com.ttop.audiodeck.extensions.isNightMode
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.media.durationStr
import com.ttop.audiodeck.extensions.media.trackNumber
import com.ttop.audiodeck.extensions.resources.accentColor
import com.ttop.audiodeck.extensions.utilities.buildInfoString
import com.ttop.audiodeck.interfaces.ISongCallback
import com.ttop.audiodeck.model.Song
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.sort.SortKeys
import com.ttop.audiodeck.util.sort.SortOrder

class SimpleSongAdapter(
    context: FragmentActivity,
    songs: List<Song>,
    layoutRes: Int,
    sortOrder: SortOrder,
    callback: ISongCallback
) : SongAdapter(context, songs, layoutRes, sortOrder, callback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(LayoutInflater.from(parent.context).inflate(itemLayoutRes, parent, false))
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        super.onBindViewHolder(holder, position)
        val fixedTrackNumber = dataSet[position].trackNumber.trackNumber()

        holder.imageText?.text = if (fixedTrackNumber > 0) fixedTrackNumber.toString() else "-"
        holder.time?.text = dataSet[position].duration.durationStr()

        holder.time?.setTextColor(when (Preferences.generalTheme) {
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
    }

    override fun loadAlbumCover(song: Song, holder: ViewHolder) {
        if (holder.image != null) {
            // actually we don't need color extraction here
            Glide.with(holder.image)
                .asBitmap()
                .load(song.getSongGlideModel())
                .transition(getDefaultGlideTransition())
                .songOptions(song)
                .into(holder.image)
        }
    }

    override fun getSongText(song: Song): String {
        when (sortOrder?.value) {
            SortKeys.TRACK_NUMBER -> {
                return buildInfoString(getTrackNumberString(song), song.displayArtistName())
            }
            SortKeys.YEAR -> {
                if (song.year > 0) {
                    return buildInfoString(song.year.toString(), song.displayArtistName())
                }
            }
            SortKeys.ALBUM -> {
                return buildInfoString(getTrackNumberString(song), song.albumName)
            }
        }
        return song.displayArtistName()
    }

    private fun getTrackNumberString(song: Song) =
        song.trackNumber.takeIf { it > 0 }?.trackNumber()?.toString() ?: "-"

    override fun getItemCount(): Int {
        return dataSet.size
    }
}