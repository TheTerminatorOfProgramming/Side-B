package com.ttop.audiodeck.libraries.fastscroll

import android.R
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.MotionEvent
import android.webkit.WebView
import androidx.annotation.AttrRes
import androidx.annotation.StyleRes

@SuppressLint("MissingSuperCall")
class FastScrollWebView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    @AttrRes defStyleAttr: Int = R.attr.webViewStyle,
    @StyleRes defStyleRes: Int = 0
) : WebView(context, attrs, defStyleAttr, defStyleRes), ViewHelperProvider {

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
        override fun superDraw(canvas: Canvas) {
            super@FastScrollWebView.draw(canvas)
        }

        override fun superOnScrollChanged(left: Int, top: Int, oldLeft: Int, oldTop: Int) {
            super@FastScrollWebView.onScrollChanged(left, top, oldLeft, oldTop)
        }

        override fun superOnInterceptTouchEvent(event: MotionEvent): Boolean {
            return super@FastScrollWebView.onInterceptTouchEvent(event)
        }

        override fun superOnTouchEvent(event: MotionEvent): Boolean {
            return super@FastScrollWebView.onTouchEvent(event)
        }

        override fun computeVerticalScrollRange(): Int {
            return super@FastScrollWebView.computeVerticalScrollRange()
        }

        override fun computeVerticalScrollOffset(): Int {
            return super@FastScrollWebView.computeVerticalScrollOffset()
        }

        override fun getScrollX(): Int {
            return super@FastScrollWebView.getScrollX()
        }

        override fun scrollTo(x: Int, y: Int) {
            super@FastScrollWebView.scrollTo(x, y)
        }
    }
}
