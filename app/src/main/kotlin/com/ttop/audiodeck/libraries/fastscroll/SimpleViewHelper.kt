package com.ttop.audiodeck.libraries.fastscroll

import android.graphics.Canvas
import android.view.MotionEvent

abstract class SimpleViewHelper : FastScroller.ViewHelper {

    private var onPreDrawListener: Runnable? = null
    private var onScrollChangedListener: Runnable? = null
    private var onTouchEventListener: Predicate<MotionEvent>? = null
    private var listenerInterceptingTouchEvent = false

    override fun addOnPreDrawListener(listener: Runnable) {
        onPreDrawListener = listener
    }

    open fun draw(canvas: Canvas) {
        onPreDrawListener?.run()
        superDraw(canvas)
    }

    override fun addOnScrollChangedListener(listener: Runnable) {
        onScrollChangedListener = listener
    }

    open fun onScrollChanged(left: Int, top: Int, oldLeft: Int, oldTop: Int) {
        superOnScrollChanged(left, top, oldLeft, oldTop)
        onScrollChangedListener?.run()
    }

    override fun addOnTouchEventListener(listener: Predicate<MotionEvent>) {
        onTouchEventListener = listener
    }

    open fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        if (onTouchEventListener != null && onTouchEventListener!!.test(event)) {
            val actionMasked = event.actionMasked
            if (actionMasked != MotionEvent.ACTION_UP && actionMasked != MotionEvent.ACTION_CANCEL) {
                listenerInterceptingTouchEvent = true
            }
            if (actionMasked != MotionEvent.ACTION_CANCEL) {
                val cancelEvent = MotionEvent.obtain(event)
                cancelEvent.action = MotionEvent.ACTION_CANCEL
                superOnInterceptTouchEvent(cancelEvent)
                cancelEvent.recycle()
            } else {
                superOnInterceptTouchEvent(event)
            }
            return true
        }
        return superOnInterceptTouchEvent(event)
    }

    open fun onTouchEvent(event: MotionEvent): Boolean {
        if (onTouchEventListener != null) {
            if (listenerInterceptingTouchEvent) {
                onTouchEventListener!!.test(event)
                val actionMasked = event.actionMasked
                if (actionMasked == MotionEvent.ACTION_UP || actionMasked == MotionEvent.ACTION_CANCEL) {
                    listenerInterceptingTouchEvent = false
                }
                return true
            } else {
                val actionMasked = event.actionMasked
                if (actionMasked != MotionEvent.ACTION_DOWN && onTouchEventListener!!.test(event)) {
                    if (actionMasked != MotionEvent.ACTION_UP && actionMasked != MotionEvent.ACTION_CANCEL) {
                        listenerInterceptingTouchEvent = true
                    }
                    if (actionMasked != MotionEvent.ACTION_CANCEL) {
                        val cancelEvent = MotionEvent.obtain(event)
                        cancelEvent.action = MotionEvent.ACTION_CANCEL
                        superOnTouchEvent(cancelEvent)
                        cancelEvent.recycle()
                    } else {
                        superOnTouchEvent(event)
                    }
                    return true
                }
            }
        }
        return superOnTouchEvent(event)
    }

    override val scrollRange: Int
        get() = computeVerticalScrollRange()

    override val scrollOffset: Int
        get() = computeVerticalScrollOffset()

    override fun scrollTo(offset: Int) {
        scrollTo(getScrollX(), offset)
    }

    protected abstract fun superDraw(canvas: Canvas)
    protected abstract fun superOnScrollChanged(left: Int, top: Int, oldLeft: Int, oldTop: Int)
    protected abstract fun superOnInterceptTouchEvent(event: MotionEvent): Boolean
    protected abstract fun superOnTouchEvent(event: MotionEvent): Boolean
    protected abstract fun computeVerticalScrollRange(): Int
    protected abstract fun computeVerticalScrollOffset(): Int
    protected abstract fun getScrollX(): Int
    protected abstract fun scrollTo(x: Int, y: Int)
}
