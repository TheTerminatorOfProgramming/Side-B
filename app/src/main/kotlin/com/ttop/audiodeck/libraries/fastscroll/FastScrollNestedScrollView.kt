package com.ttop.audiodeck.libraries.fastscroll

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.MotionEvent
import androidx.annotation.AttrRes
import androidx.core.widget.NestedScrollView

@SuppressLint("MissingSuperCall")
class FastScrollNestedScrollView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    @AttrRes defStyleAttr: Int = 0
) : NestedScrollView(context, attrs, defStyleAttr), ViewHelperProvider {

    private val viewHelper = ViewHelper()

    init {
        setScrollContainer(true)
    }

    override fun getViewHelper(): FastScroller.ViewHelper = viewHelper

    override fun draw(canvas: Canvas) {
        viewHelper.draw(canvas)
    }

    override fun onScrollChanged(left: Int, top: Int, oldLeft: Int, oldTop: Int) {
        viewHelper.onScrollChanged(left, top, oldLeft, oldTop)
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        return viewHelper.onInterceptTouchEvent(event)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        return viewHelper.onTouchEvent(event)
    }

    private inner class ViewHelper : SimpleViewHelper() {
        override val scrollRange: Int
            get() = super.scrollRange + paddingTop + paddingBottom

        override fun superDraw(canvas: Canvas) {
            super@FastScrollNestedScrollView.draw(canvas)
        }

        override fun superOnScrollChanged(left: Int, top: Int, oldLeft: Int, oldTop: Int) {
            super@FastScrollNestedScrollView.onScrollChanged(left, top, oldLeft, oldTop)
        }

        override fun superOnInterceptTouchEvent(event: MotionEvent): Boolean {
            return super@FastScrollNestedScrollView.onInterceptTouchEvent(event)
        }

        override fun superOnTouchEvent(event: MotionEvent): Boolean {
            return super@FastScrollNestedScrollView.onTouchEvent(event)
        }

        @SuppressLint("RestrictedApi")
        override fun computeVerticalScrollRange(): Int {
            return super@FastScrollNestedScrollView.computeVerticalScrollRange()
        }

        @SuppressLint("RestrictedApi")
        override fun computeVerticalScrollOffset(): Int {
            return super@FastScrollNestedScrollView.computeVerticalScrollOffset()
        }

        override fun getScrollX(): Int {
            return super@FastScrollNestedScrollView.getScrollX()
        }

        override fun scrollTo(x: Int, y: Int) {
            super@FastScrollNestedScrollView.scrollTo(x, y)
        }
    }
}
