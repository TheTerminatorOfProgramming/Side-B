/*
 * Copyright 2019 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.ttop.audiodeck.libraries.fastscroll

import android.graphics.Canvas
import android.graphics.Rect
import android.view.MotionEvent
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.RecyclerView.ItemDecoration
import androidx.recyclerview.widget.RecyclerView.SimpleOnItemTouchListener

internal class RecyclerViewHelper(
    private val mView: RecyclerView,
    private val mPopupTextProvider: PopupTextProvider?
) : FastScroller.ViewHelper {
    private val mTempRect = Rect()

    override fun addOnPreDrawListener(onPreDraw: Runnable) {
        mView.addItemDecoration(object : ItemDecoration() {
            override fun onDraw(
                canvas: Canvas, parent: RecyclerView,
                state: RecyclerView.State
            ) {
                onPreDraw.run()
            }
        })
    }

    override fun addOnScrollChangedListener(onScrollChanged: Runnable) {
        mView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                onScrollChanged.run()
            }
        })
    }

    override fun addOnTouchEventListener(onTouchEvent: Predicate<MotionEvent?>) {
        mView.addOnItemTouchListener(object : SimpleOnItemTouchListener() {
            override fun onInterceptTouchEvent(
                recyclerView: RecyclerView,
                event: MotionEvent
            ): Boolean {
                return onTouchEvent.test(event)
            }

            override fun onTouchEvent(
                recyclerView: RecyclerView,
                event: MotionEvent
            ) {
                onTouchEvent.test(event)
            }
        })
    }

    override val scrollRange: Int
        get() {
            val itemCount = this.itemCount
            if (itemCount == 0) {
                return 0
            }
            val itemHeight = this.itemHeight
            if (itemHeight == 0) {
                return 0
            }
            return mView.getPaddingTop() + itemCount * itemHeight + mView.getPaddingBottom()
        }

    override val scrollOffset: Int
        get() {
            val firstItemPosition = this.firstItemPosition
            if (firstItemPosition == RecyclerView.NO_POSITION) {
                return 0
            }
            val itemHeight = this.itemHeight
            val firstItemTop = this.firstItemOffset
            return mView.getPaddingTop() + firstItemPosition * itemHeight - firstItemTop
        }

    override fun scrollTo(offset: Int) {
        // Stop any scroll in progress for RecyclerView.
        var offset = offset
        mView.stopScroll()
        offset -= mView.getPaddingTop()
        val itemHeight = this.itemHeight
        // firstItemPosition should be non-negative even if paddingTop is greater than item height.
        val firstItemPosition = Math.max(0, offset / itemHeight)
        val firstItemTop = firstItemPosition * itemHeight - offset
        scrollToPositionWithOffset(firstItemPosition, firstItemTop)
    }

    override val popupText: CharSequence?
        get() {
            var popupTextProvider = mPopupTextProvider
            if (popupTextProvider == null) {
                val adapter = mView.getAdapter()
                if (adapter is PopupTextProvider) {
                    popupTextProvider = adapter as PopupTextProvider
                }
            }
            if (popupTextProvider == null) {
                return null
            }
            val position = this.firstItemAdapterPosition
            if (position == RecyclerView.NO_POSITION) {
                return null
            }
            return popupTextProvider.getPopupText(mView, position)
        }

    private val itemCount: Int
        get() {
            val linearLayoutManager = this.verticalLinearLayoutManager
            if (linearLayoutManager == null) {
                return 0
            }
            var itemCount = linearLayoutManager.getItemCount()
            if (itemCount == 0) {
                return 0
            }
            if (linearLayoutManager is GridLayoutManager) {
                itemCount = (itemCount - 1) / linearLayoutManager.getSpanCount() + 1
            }
            return itemCount
        }

    private val itemHeight: Int
        get() {
            if (mView.getChildCount() == 0) {
                return 0
            }
            val itemView = mView.getChildAt(0)
            mView.getDecoratedBoundsWithMargins(itemView, mTempRect)
            return mTempRect.height()
        }

    private val firstItemPosition: Int
        get() {
            var position = this.firstItemAdapterPosition
            val linearLayoutManager = this.verticalLinearLayoutManager
            if (linearLayoutManager == null) {
                return RecyclerView.NO_POSITION
            }
            if (linearLayoutManager is GridLayoutManager) {
                position /= linearLayoutManager.getSpanCount()
            }
            return position
        }

    private val firstItemAdapterPosition: Int
        get() {
            if (mView.getChildCount() == 0) {
                return RecyclerView.NO_POSITION
            }
            val itemView = mView.getChildAt(0)
            val linearLayoutManager = this.verticalLinearLayoutManager
            if (linearLayoutManager == null) {
                return RecyclerView.NO_POSITION
            }
            return linearLayoutManager.getPosition(itemView)
        }

    private val firstItemOffset: Int
        get() {
            if (mView.getChildCount() == 0) {
                return RecyclerView.NO_POSITION
            }
            val itemView = mView.getChildAt(0)
            mView.getDecoratedBoundsWithMargins(itemView, mTempRect)
            return mTempRect.top
        }

    private fun scrollToPositionWithOffset(position: Int, offset: Int) {
        var position = position
        var offset = offset
        val linearLayoutManager = this.verticalLinearLayoutManager
        if (linearLayoutManager == null) {
            return
        }
        if (linearLayoutManager is GridLayoutManager) {
            position *= linearLayoutManager.getSpanCount()
        }
        // LinearLayoutManager actually takes offset from paddingTop instead of top of RecyclerView.
        offset -= mView.getPaddingTop()
        linearLayoutManager.scrollToPositionWithOffset(position, offset)
    }

    private val verticalLinearLayoutManager: LinearLayoutManager?
        get() {
            val layoutManager = mView.getLayoutManager()
            if (layoutManager !is LinearLayoutManager) {
                return null
            }
            if (layoutManager.getOrientation() != RecyclerView.VERTICAL) {
                return null
            }
            return layoutManager
        }
}
