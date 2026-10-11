package com.ttop.audiodeck.ui.component.views

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import androidx.viewpager.widget.ViewPager

class AlbumCoverViewPager @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : ViewPager(context, attrs) {

    private var allowSwiping: Boolean = true

    init {
        setAllowSwiping(true)
    }

    fun setAllowSwiping(allowSwiping: Boolean) {
        this.allowSwiping = allowSwiping
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (allowSwiping) {
            return super.onTouchEvent(ev)
        }
        return true
    }
}
