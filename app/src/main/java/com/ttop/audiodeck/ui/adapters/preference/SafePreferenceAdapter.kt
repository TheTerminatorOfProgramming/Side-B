/*
 * Copyright (c) 2025 Christians Martínez Alvarado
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

package com.ttop.audiodeck.ui.adapters.preference

import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import androidx.preference.Preference
import androidx.preference.PreferenceGroup
import androidx.recyclerview.widget.RecyclerView

/**
 * A wrapper [RecyclerView.Adapter] that defers data change notifications
 * if the [RecyclerView] is currently computing a layout or scrolling.
 *
 * This prevents [IllegalStateException] ("Cannot call this method while RecyclerView
 * is computing a layout or scrolling") when preferences are updated asynchronously or
 * during a layout/scroll pass in [androidx.preference.PreferenceFragmentCompat].
 */
class SafePreferenceAdapter<VH : RecyclerView.ViewHolder>(
    private val innerAdapter: RecyclerView.Adapter<VH>
) : RecyclerView.Adapter<VH>(), PreferenceGroup.PreferencePositionCallback {

    private var recyclerView: RecyclerView? = null
    private val observerMap = HashMap<RecyclerView.AdapterDataObserver, RecyclerView.AdapterDataObserver>()

    init {
        @Suppress("LeakingThis")
        super.setHasStableIds(innerAdapter.hasStableIds())
    }

    override fun onAttachedToRecyclerView(recyclerView: RecyclerView) {
        this.recyclerView = recyclerView
        innerAdapter.onAttachedToRecyclerView(recyclerView)
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        this.recyclerView = null
        innerAdapter.onDetachedFromRecyclerView(recyclerView)
    }

    override fun registerAdapterDataObserver(observer: RecyclerView.AdapterDataObserver) {
        val safeObserver = SafeAdapterDataObserver(
            recyclerViewSupplier = { recyclerView },
            delegate = observer
        )
        observerMap[observer] = safeObserver
        innerAdapter.registerAdapterDataObserver(safeObserver)
    }

    override fun unregisterAdapterDataObserver(observer: RecyclerView.AdapterDataObserver) {
        val safeObserver = observerMap.remove(observer)
        if (safeObserver != null) {
            innerAdapter.unregisterAdapterDataObserver(safeObserver)
        } else {
            innerAdapter.unregisterAdapterDataObserver(observer)
        }
    }

    override fun getItemCount(): Int = innerAdapter.itemCount

    override fun getItemViewType(position: Int): Int = innerAdapter.getItemViewType(position)

    override fun getItemId(position: Int): Long = innerAdapter.getItemId(position)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        innerAdapter.onCreateViewHolder(parent, viewType)

    override fun onBindViewHolder(holder: VH, position: Int) =
        innerAdapter.onBindViewHolder(holder, position)

    override fun onBindViewHolder(holder: VH, position: Int, payloads: List<Any>) =
        innerAdapter.onBindViewHolder(holder, position, payloads)

    override fun onViewRecycled(holder: VH) = innerAdapter.onViewRecycled(holder)

    override fun onFailedToRecycleView(holder: VH): Boolean = innerAdapter.onFailedToRecycleView(holder)

    override fun onViewAttachedToWindow(holder: VH) = innerAdapter.onViewAttachedToWindow(holder)

    override fun onViewDetachedFromWindow(holder: VH) = innerAdapter.onViewDetachedFromWindow(holder)

    override fun getPreferenceAdapterPosition(key: String): Int {
        return (innerAdapter as? PreferenceGroup.PreferencePositionCallback)?.getPreferenceAdapterPosition(key)
            ?: RecyclerView.NO_POSITION
    }

    override fun getPreferenceAdapterPosition(preference: Preference): Int {
        return (innerAdapter as? PreferenceGroup.PreferencePositionCallback)?.getPreferenceAdapterPosition(preference)
            ?: RecyclerView.NO_POSITION
    }

    private class SafeAdapterDataObserver(
        private val recyclerViewSupplier: () -> RecyclerView?,
        private val delegate: RecyclerView.AdapterDataObserver
    ) : RecyclerView.AdapterDataObserver() {

        private fun safeExecute(action: () -> Unit) {
            val rv = recyclerViewSupplier()
            if (rv != null && (rv.isComputingLayout || rv.scrollState != RecyclerView.SCROLL_STATE_IDLE)) {
                if (rv.isAttachedToWindow) {
                    rv.post { action() }
                } else {
                    Handler(Looper.getMainLooper()).post { action() }
                }
            } else {
                action()
            }
        }

        override fun onChanged() {
            safeExecute { delegate.onChanged() }
        }

        override fun onItemRangeChanged(positionStart: Int, itemCount: Int) {
            safeExecute { delegate.onItemRangeChanged(positionStart, itemCount) }
        }

        override fun onItemRangeChanged(positionStart: Int, itemCount: Int, payload: Any?) {
            safeExecute { delegate.onItemRangeChanged(positionStart, itemCount, payload) }
        }

        override fun onItemRangeInserted(positionStart: Int, itemCount: Int) {
            safeExecute { delegate.onItemRangeInserted(positionStart, itemCount) }
        }

        override fun onItemRangeRemoved(positionStart: Int, itemCount: Int) {
            safeExecute { delegate.onItemRangeRemoved(positionStart, itemCount) }
        }

        override fun onItemRangeMoved(fromPosition: Int, toPosition: Int, itemCount: Int) {
            safeExecute { delegate.onItemRangeMoved(fromPosition, toPosition, itemCount) }
        }
    }
}
