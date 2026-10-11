package com.ttop.audiodeck.libraries.fastscroll

import android.graphics.Canvas
import android.graphics.Rect
import android.view.MotionEvent
import android.view.View
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

internal class RecyclerViewHelper(
    private val view: RecyclerView,
    private val popupTextProvider: PopupTextProvider?
) : FastScroller.ViewHelper {

    private val tempRect = Rect()

    override fun addOnPreDrawListener(onPreDraw: Runnable) {
        view.addItemDecoration(object : RecyclerView.ItemDecoration() {
            override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
                onPreDraw.run()
            }
        })
    }

    override fun addOnScrollChangedListener(onScrollChanged: Runnable) {
        view.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                onScrollChanged.run()
            }
        })
    }

    override fun addOnTouchEventListener(onTouchEvent: Predicate<MotionEvent>) {
        view.addOnItemTouchListener(object : RecyclerView.SimpleOnItemTouchListener() {
            override fun onInterceptTouchEvent(recyclerView: RecyclerView, event: MotionEvent): Boolean {
                return onTouchEvent.test(event)
            }
            override fun onTouchEvent(recyclerView: RecyclerView, event: MotionEvent) {
                onTouchEvent.test(event)
            }
        })
    }

    override val scrollRange: Int
        get() {
            val itemCount = getItemCount()
            if (itemCount == 0) return 0
            val itemHeight = getItemHeight()
            if (itemHeight == 0) return 0
            return view.paddingTop + itemCount * itemHeight + view.paddingBottom
        }

    override val scrollOffset: Int
        get() {
            val firstItemPosition = getFirstItemPosition()
            if (firstItemPosition == RecyclerView.NO_POSITION) return 0
            val itemHeight = getItemHeight()
            val firstItemTop = getFirstItemOffset()
            return view.paddingTop + firstItemPosition * itemHeight - firstItemTop
        }

    override fun scrollTo(offset: Int) {
        view.stopScroll()
        val targetOffset = offset - view.paddingTop
        val itemHeight = getItemHeight()
        val firstItemPosition = maxOf(0, targetOffset / itemHeight)
        val firstItemTop = firstItemPosition * itemHeight - targetOffset
        scrollToPositionWithOffset(firstItemPosition, firstItemTop)
    }

    override val popupText: CharSequence?
        get() {
            var provider = popupTextProvider
            if (provider == null) {
                val adapter = view.adapter
                if (adapter is PopupTextProvider) {
                    provider = adapter
                }
            }
            if (provider == null) return null
            val position = getFirstItemAdapterPosition()
            if (position == RecyclerView.NO_POSITION) return null
            return provider.getPopupText(view, position)
        }

    private fun getItemCount(): Int {
        val linearLayoutManager = getVerticalLinearLayoutManager() ?: return 0
        var itemCount = linearLayoutManager.itemCount
        if (itemCount == 0) return 0
        if (linearLayoutManager is GridLayoutManager) {
            itemCount = (itemCount - 1) / linearLayoutManager.spanCount + 1
        }
        return itemCount
    }

    private fun getItemHeight(): Int {
        if (view.childCount == 0) return 0
        val itemView = view.getChildAt(0)
        view.getDecoratedBoundsWithMargins(itemView, tempRect)
        return tempRect.height()
    }

    private fun getFirstItemPosition(): Int {
        var position = getFirstItemAdapterPosition()
        val linearLayoutManager = getVerticalLinearLayoutManager() ?: return RecyclerView.NO_POSITION
        if (linearLayoutManager is GridLayoutManager) {
            position /= linearLayoutManager.spanCount
        }
        return position
    }

    private fun getFirstItemAdapterPosition(): Int {
        if (view.childCount == 0) return RecyclerView.NO_POSITION
        val itemView = view.getChildAt(0)
        val linearLayoutManager = getVerticalLinearLayoutManager() ?: return RecyclerView.NO_POSITION
        return linearLayoutManager.getPosition(itemView)
    }

    private fun getFirstItemOffset(): Int {
        if (view.childCount == 0) return RecyclerView.NO_POSITION
        val itemView = view.getChildAt(0)
        view.getDecoratedBoundsWithMargins(itemView, tempRect)
        return tempRect.top
    }

    private fun scrollToPositionWithOffset(position: Int, offset: Int) {
        val linearLayoutManager = getVerticalLinearLayoutManager() ?: return
        var targetPos = position
        if (linearLayoutManager is GridLayoutManager) {
            targetPos *= linearLayoutManager.spanCount
        }
        val targetOffset = offset - view.paddingTop
        linearLayoutManager.scrollToPositionWithOffset(targetPos, targetOffset)
    }

    private fun getVerticalLinearLayoutManager(): LinearLayoutManager? {
        val layoutManager = view.layoutManager
        if (layoutManager !is LinearLayoutManager) return null
        if (layoutManager.orientation != RecyclerView.VERTICAL) return null
        return layoutManager
    }
}
