package com.ttop.audiodeck.libraries.fastscroll

import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.math.MathUtils
import androidx.core.util.Consumer
import com.ttop.audiodeck.R
import java.util.Objects

class FastScroller(
    private val view: ViewGroup,
    private val viewHelper: ViewHelper,
    private var userPadding: Rect?,
    trackDrawable: Drawable,
    thumbDrawable: Drawable,
    popupStyle: Consumer<TextView>,
    private val animationHelper: AnimationHelper
) {
    private val minTouchTargetSize: Int = view.resources.getDimensionPixelSize(R.dimen.afs_min_touch_target_size)
    private val touchSlop: Int = ViewConfiguration.get(view.context).scaledTouchSlop

    private val trackWidth: Int = requireNonNegative(trackDrawable.intrinsicWidth, "trackDrawable.getIntrinsicWidth() < 0")
    private val thumbWidth: Int = requireNonNegative(thumbDrawable.intrinsicWidth, "thumbDrawable.getIntrinsicWidth() < 0")
    private val thumbHeight: Int = requireNonNegative(thumbDrawable.intrinsicHeight, "thumbDrawable.getIntrinsicHeight() < 0")

    private val trackView: View = View(view.context).apply { background = trackDrawable }
    private val thumbView: View = View(view.context).apply { background = thumbDrawable }
    private val popupView: TextView = AppCompatTextView(view.context).apply {
        layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        popupStyle.accept(this)
    }

    private var scrollbarEnabled: Boolean = false
    private var thumbOffset: Int = 0

    private var downX: Float = 0f
    private var downY: Float = 0f
    private var lastY: Float = 0f
    private var dragStartY: Float = 0f
    private var dragStartThumbOffset: Int = 0
    private var dragging: Boolean = false

    private val autoHideScrollbarRunnable = Runnable { autoHideScrollbar() }
    private val tempRect = Rect()

    init {
        val overlay = view.overlay
        overlay.add(trackView)
        overlay.add(thumbView)
        overlay.add(popupView)

        postAutoHideScrollbar()
        popupView.alpha = 0f

        viewHelper.addOnPreDrawListener { onPreDraw() }
        viewHelper.addOnScrollChangedListener { onScrollChanged() }
        viewHelper.addOnTouchEventListener { event -> onTouchEvent(event) }
    }

    fun setPadding(left: Int, top: Int, right: Int, bottom: Int) {
        if (userPadding != null && userPadding!!.left == left && userPadding!!.top == top
            && userPadding!!.right == right && userPadding!!.bottom == bottom
        ) {
            return
        }
        if (userPadding == null) {
            userPadding = Rect()
        }
        userPadding!!.set(left, top, right, bottom)
        view.invalidate()
    }

    fun setPadding(padding: Rect?) {
        if (Objects.equals(userPadding, padding)) {
            return
        }
        if (padding != null) {
            if (userPadding == null) {
                userPadding = Rect()
            }
            userPadding!!.set(padding)
        } else {
            userPadding = null
        }
        view.invalidate()
    }

    private fun getPadding(): Rect {
        if (userPadding != null) {
            tempRect.set(userPadding!!)
        } else {
            tempRect.set(view.paddingLeft, view.paddingTop, view.paddingRight, view.paddingBottom)
        }
        return tempRect
    }

    private fun onPreDraw() {
        updateScrollbarState()
        trackView.visibility = if (scrollbarEnabled) View.VISIBLE else View.INVISIBLE
        thumbView.visibility = if (scrollbarEnabled) View.VISIBLE else View.INVISIBLE
        if (!scrollbarEnabled) {
            popupView.visibility = View.INVISIBLE
            return
        }

        val layoutDirection = view.layoutDirection
        trackView.layoutDirection = layoutDirection
        thumbView.layoutDirection = layoutDirection
        popupView.layoutDirection = layoutDirection

        val isLayoutRtl = layoutDirection == View.LAYOUT_DIRECTION_RTL
        val viewWidth = view.width
        val viewHeight = view.height

        val padding = getPadding()
        val trackLeft = if (isLayoutRtl) padding.left else viewWidth - padding.right - trackWidth
        layoutView(trackView, trackLeft, padding.top, trackLeft + trackWidth, maxOf(viewHeight - padding.bottom, padding.top))
        val thumbLeft = if (isLayoutRtl) padding.left else viewWidth - padding.right - thumbWidth
        val thumbTop = padding.top + thumbOffset
        layoutView(thumbView, thumbLeft, thumbTop, thumbLeft + thumbWidth, thumbTop + thumbHeight)

        val popupText = viewHelper.popupText
        val hasPopup = !TextUtils.isEmpty(popupText)
        popupView.visibility = if (hasPopup) View.VISIBLE else View.INVISIBLE
        if (hasPopup) {
            val popupLayoutParams = popupView.layoutParams as FrameLayout.LayoutParams
            if (!Objects.equals(popupView.text, popupText)) {
                popupView.text = popupText
                val widthMeasureSpec = ViewGroup.getChildMeasureSpec(
                    View.MeasureSpec.makeMeasureSpec(viewWidth, View.MeasureSpec.EXACTLY),
                    padding.left + padding.right + thumbWidth + popupLayoutParams.leftMargin
                            + popupLayoutParams.rightMargin, popupLayoutParams.width
                )
                val heightMeasureSpec = ViewGroup.getChildMeasureSpec(
                    View.MeasureSpec.makeMeasureSpec(viewHeight, View.MeasureSpec.EXACTLY),
                    padding.top + padding.bottom + popupLayoutParams.topMargin
                            + popupLayoutParams.bottomMargin, popupLayoutParams.height
                )
                popupView.measure(widthMeasureSpec, heightMeasureSpec)
            }
            val popupWidth = popupView.measuredWidth
            val popupHeight = popupView.measuredHeight
            val popupLeft = if (isLayoutRtl) {
                padding.left + thumbWidth + popupLayoutParams.leftMargin
            } else {
                viewWidth - padding.right - thumbWidth - popupLayoutParams.rightMargin - popupWidth
            }
            val popupAnchorY = when (popupLayoutParams.gravity and Gravity.HORIZONTAL_GRAVITY_MASK) {
                Gravity.CENTER_HORIZONTAL -> popupHeight / 2
                Gravity.RIGHT -> popupHeight
                else -> 0
            }
            val thumbAnchorY = when (popupLayoutParams.gravity and Gravity.VERTICAL_GRAVITY_MASK) {
                Gravity.CENTER_VERTICAL -> {
                    val thumbPaddingTop = thumbView.paddingTop
                    thumbPaddingTop + (thumbHeight - thumbPaddingTop - thumbView.paddingBottom) / 2
                }
                Gravity.BOTTOM -> thumbHeight - thumbView.paddingBottom
                else -> thumbView.paddingTop
            }
            val popupTop = MathUtils.clamp(
                thumbTop + thumbAnchorY - popupAnchorY,
                padding.top + popupLayoutParams.topMargin,
                viewHeight - padding.bottom - popupLayoutParams.bottomMargin - popupHeight
            )
            layoutView(popupView, popupLeft, popupTop, popupLeft + popupWidth, popupTop + popupHeight)
        }
    }

    private fun updateScrollbarState() {
        val scrollOffsetRange = getScrollOffsetRange()
        scrollbarEnabled = scrollOffsetRange > 0
        thumbOffset = if (scrollbarEnabled) (getThumbOffsetRange().toLong() * viewHelper.scrollOffset / scrollOffsetRange).toInt() else 0
    }

    private fun layoutView(view: View, left: Int, top: Int, right: Int, bottom: Int) {
        val scrollX = view.scrollX
        val scrollY = view.scrollY
        view.layout(scrollX + left, scrollY + top, scrollX + right, scrollY + bottom)
    }

    private fun onScrollChanged() {
        updateScrollbarState()
        if (!scrollbarEnabled) return

        animationHelper.showScrollbar(trackView, thumbView)
        postAutoHideScrollbar()
    }

    private fun onTouchEvent(event: MotionEvent): Boolean {
        if (!scrollbarEnabled) return false

        val eventX = event.x
        val eventY = event.y
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                downX = eventX
                downY = eventY
                if (thumbView.alpha > 0f && isInViewTouchTarget(thumbView, eventX, eventY)) {
                    dragStartY = eventY
                    dragStartThumbOffset = thumbOffset
                    setDragging(true)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (!dragging && isInViewTouchTarget(thumbView, downX, downY)) {
                    dragStartY = lastY
                    dragStartThumbOffset = thumbOffset
                    setDragging(true)
                }
                if (dragging) {
                    val thumbOffsetVal = dragStartThumbOffset + (eventY - dragStartY).toInt()
                    scrollToThumbOffset(thumbOffsetVal)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                setDragging(false)
            }
        }
        lastY = eventY
        return dragging
    }

    private fun isInViewTouchTarget(view: View, x: Float, y: Float): Boolean {
        val scrollX = this.view.scrollX
        val scrollY = this.view.scrollY
        return isInTouchTarget(x, view.left - scrollX, view.right - scrollX, 0, this.view.width) &&
                isInTouchTarget(y, view.top - scrollY, view.bottom - scrollY, 0, this.view.height)
    }

    private fun isInTouchTarget(position: Float, viewStart: Int, viewEnd: Int, parentStart: Int, parentEnd: Int): Boolean {
        val viewSize = viewEnd - viewStart
        if (viewSize >= minTouchTargetSize) {
            return position >= viewStart && position < viewEnd
        }
        var touchTargetStart = viewStart - (minTouchTargetSize - viewSize) / 2
        if (touchTargetStart < parentStart) {
            touchTargetStart = parentStart
        }
        var touchTargetEnd = touchTargetStart + minTouchTargetSize
        if (touchTargetEnd > parentEnd) {
            touchTargetEnd = parentEnd
            touchTargetStart = touchTargetEnd - minTouchTargetSize
            if (touchTargetStart < parentStart) {
                touchTargetStart = parentStart
            }
        }
        return position >= touchTargetStart && position < touchTargetEnd
    }

    private fun scrollToThumbOffset(thumbOffset: Int) {
        var offset = thumbOffset
        val thumbOffsetRange = getThumbOffsetRange()
        offset = MathUtils.clamp(offset, 0, thumbOffsetRange)
        val scrollOffset = (getScrollOffsetRange().toLong() * offset / thumbOffsetRange).toInt()
        viewHelper.scrollTo(scrollOffset)
    }

    private fun getScrollOffsetRange(): Int = viewHelper.scrollRange - view.height

    private fun getThumbOffsetRange(): Int {
        val padding = getPadding()
        return view.height - padding.top - padding.bottom - thumbHeight
    }

    private fun setDragging(dragging: Boolean) {
        if (this.dragging == dragging) return
        this.dragging = dragging

        if (this.dragging) {
            view.parent?.requestDisallowInterceptTouchEvent(true)
        }

        thumbView.isPressed = this.dragging

        if (this.dragging) {
            cancelAutoHideScrollbar()
            animationHelper.showScrollbar(trackView, thumbView)
            animationHelper.showPopup(popupView)
        } else {
            postAutoHideScrollbar()
            animationHelper.hidePopup(popupView)
        }
    }

    private fun postAutoHideScrollbar() {
        cancelAutoHideScrollbar()
        if (animationHelper.isScrollbarAutoHideEnabled) {
            view.postDelayed(autoHideScrollbarRunnable, animationHelper.scrollbarAutoHideDelayMillis.toLong())
        }
    }

    private fun autoHideScrollbar() {
        if (dragging) return
        animationHelper.hideScrollbar(trackView, thumbView)
    }

    private fun cancelAutoHideScrollbar() {
        view.removeCallbacks(autoHideScrollbarRunnable)
    }

    interface ViewHelper {
        fun addOnPreDrawListener(onPreDraw: Runnable)
        fun addOnScrollChangedListener(onScrollChanged: Runnable)
        fun addOnTouchEventListener(onTouchEvent: Predicate<MotionEvent>)
        val scrollRange: Int
        val scrollOffset: Int
        fun scrollTo(offset: Int)
        val popupText: CharSequence?
            get() = null
    }

    interface AnimationHelper {
        fun showScrollbar(trackView: View, thumbView: View)
        fun hideScrollbar(trackView: View, thumbView: View)
        val isScrollbarAutoHideEnabled: Boolean
        val scrollbarAutoHideDelayMillis: Int
        fun showPopup(popupView: View)
        fun hidePopup(popupView: View)
    }

    companion object {
        private fun requireNonNegative(value: Int, message: String): Int {
            require(value >= 0) { message }
            return value
        }
    }
}
