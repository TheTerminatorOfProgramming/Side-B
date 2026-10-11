package com.ttop.audiodeck.libraries.fastscroll

import android.R
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.MotionEvent
import android.widget.ScrollView
import androidx.annotation.AttrRes
import androidx.annotation.StyleRes

@SuppressLint("MissingSuperCall")
class FastScrollScrollView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    @AttrRes defStyleAttr: Int = R.attr.scrollViewStyle,
    @StyleRes defStyleRes: Int = 0
) : ScrollView(context, attrs, defStyleAttr, defStyleRes), ViewHelperProvider {

    private val viewHelper = ViewHelper()

    init {
        setVerticalScrollBarEnabled(false)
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
            super@FastScrollScrollView.draw(canvas)
        }

        override fun superOnScrollChanged(left: Int, top: Int, oldLeft: Int, oldTop: Int) {
            super@FastScrollScrollView.onScrollChanged(left, top, oldLeft, oldTop)
        }

        override fun superOnInterceptTouchEvent(event: MotionEvent): Boolean {
            return super@FastScrollScrollView.onInterceptTouchEvent(event)
        }

        override fun superOnTouchEvent(event: MotionEvent): Boolean {
            return super@FastScrollScrollView.onTouchEvent(event)
        }

        override fun computeVerticalScrollRange(): Int {
            return super@FastScrollScrollView.computeVerticalScrollRange()
        }

        override fun computeVerticalScrollOffset(): Int {
            return super@FastScrollScrollView.computeVerticalScrollOffset()
        }

        override fun getScrollX(): Int {
            return super@FastScrollScrollView.getScrollX()
        }

        override fun scrollTo(x: Int, y: Int) {
            super@FastScrollScrollView.scrollTo(x, y)
        }
    }
}
