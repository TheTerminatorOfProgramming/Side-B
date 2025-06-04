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

import android.content.res.Configuration
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isGone
import com.bumptech.glide.RequestManager
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.signature.MediaStoreSignature
import com.ttop.apex2.R
import com.ttop.apex2.adapters.base.AbsMultiSelectAdapter
import com.ttop.apex2.adapters.base.MediaEntryViewHolder
import com.ttop.apex2.extensions.files.getHumanReadableSize
import com.ttop.apex2.extensions.glide.DEFAULT_SONG_IMAGE
import com.ttop.apex2.extensions.glide.getDefaultGlideTransition
import com.ttop.apex2.extensions.media.sectionName
import com.ttop.apex2.extensions.resources.accentColor
import com.ttop.apex2.glide.audiocover.AudioFileCover
import com.ttop.apex2.interfaces.IFileCallbacks
import com.ttop.apex2.util.GeneralTheme
import com.ttop.apex2.util.Preferences
import me.zhanghai.android.fastscroll.PopupTextProvider
import java.io.File

class SongFileAdapter(
    activity: AppCompatActivity,
    private val requestManager: RequestManager,
    private var dataSet: List<File>,
    private val itemLayoutRes: Int,
    private val callbacks: IFileCallbacks?
) : AbsMultiSelectAdapter<SongFileAdapter.ViewHolder, File>(activity, R.menu.menu_media_selection), PopupTextProvider {

    init {
        this.setHasStableIds(true)
    }

    override fun getItemViewType(position: Int): Int {
        return if (dataSet[position].isDirectory) FOLDER else FILE
    }

    override fun getItemId(position: Int): Long {
        return dataSet[position].hashCode().toLong()
    }

    fun swapDataSet(songFiles: List<File>) {
        this.dataSet = songFiles
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(LayoutInflater.from(parent.context).inflate(itemLayoutRes, parent, false))
    }

    override fun onBindViewHolder(holder: ViewHolder, index: Int) {
        val file = dataSet[index]
        val isChecked = isChecked(file)
        holder.itemView.isActivated = isChecked
        holder.menu?.isGone = isChecked
        holder.title?.text = getFileTitle(file)
        if (holder.text != null) {
            if (holder.itemViewType == FILE) {
                holder.text.text = getFileText(file)
            } else {
                holder.text.visibility = View.GONE
            }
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

        if (holder.image != null) {
            loadFileImage(file, holder)
        }
    }

    private fun getFileTitle(file: File): String {
        return file.name
    }

    private fun getFileText(file: File): String? {
        return if (file.isDirectory) null else file.getHumanReadableSize()
    }

    private fun loadFileImage(file: File, holder: ViewHolder) {
        if (holder.image == null)
            return

        if (file.isDirectory) {
            holder.image.scaleType = ImageView.ScaleType.CENTER
            holder.image.setImageResource(R.drawable.ic_folder_24dp)
        } else {
            requestManager.load(AudioFileCover(file.path, true))
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .error(DEFAULT_SONG_IMAGE)
                .placeholder(DEFAULT_SONG_IMAGE)
                .transition(getDefaultGlideTransition())
                .signature(MediaStoreSignature("", file.lastModified(), 0))
                .into(holder.image)
        }
    }

    override fun getItemCount(): Int {
        return dataSet.size
    }

    override fun getIdentifier(position: Int): File {
        return dataSet[position]
    }

    override fun getName(item: File): String {
        return getFileTitle(item)
    }

    override fun onMultipleItemAction(menuItem: MenuItem, selection: List<File>) {
        callbacks?.filesMenuClick(menuItem, selection)
    }

    override fun getPopupText(view: View, position: Int): CharSequence {
        return dataSet.getOrNull(position)?.name?.sectionName() ?: ""
    }

    inner class ViewHolder(itemView: View) : MediaEntryViewHolder(itemView) {

        init {
            if (menu != null && callbacks != null) {
                menu.setOnClickListener { v ->
                    val position = layoutPosition
                    if (isPositionInRange(position)) {
                        callbacks.fileMenuClick(dataSet[position], v)
                    }
                }
            }
        }

        override fun onClick(v: View?) {
            val position = layoutPosition
            if (isPositionInRange(position)) {
                if (isInQuickSelectMode) {
                    toggleChecked(position)
                } else {
                    callbacks?.fileSelected(dataSet[position])
                }
            }
        }

        override fun onLongClick(v: View?): Boolean {
            val position = layoutPosition
            return isPositionInRange(position) && toggleChecked(position)
        }

        private fun isPositionInRange(position: Int): Boolean {
            return position >= 0 && position < dataSet.size
        }
    }

    companion object {
        private const val FILE = 0
        private const val FOLDER = 1
    }
}