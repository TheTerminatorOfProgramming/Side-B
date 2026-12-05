package com.ttop.audiodeck.ui.component.views

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.annotation.Keep
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.view.isVisible
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.ttop.audiodeck.R

@Keep
class PlayerBottomSheetBehavior<V : View> @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : BottomSheetBehavior<V>(context, attrs) {

    private var touchStartedInSideQueue = false

    override fun onInterceptTouchEvent(
        parent: CoordinatorLayout,
        child: V,
        event: MotionEvent,
    ): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                touchStartedInSideQueue = isTouchingSideQueue(parent, child, event)
                if (touchStartedInSideQueue) {
                    return false
                }
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL,
            -> {
                if (touchStartedInSideQueue) {
                    touchStartedInSideQueue = false
                    return false
                }
            }

            else -> {
                if (touchStartedInSideQueue) {
                    return false
                }
            }
        }
        return super.onInterceptTouchEvent(parent, child, event)
    }

    override fun onTouchEvent(
        parent: CoordinatorLayout,
        child: V,
        event: MotionEvent,
    ): Boolean {
        if (touchStartedInSideQueue) {
            val action = event.actionMasked
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                touchStartedInSideQueue = false
            }
            return false
        }
        return super.onTouchEvent(parent, child, event)
    }

    override fun onStartNestedScroll(
        coordinatorLayout: CoordinatorLayout,
        child: V,
        directTargetChild: View,
        target: View,
        axes: Int,
        type: Int,
    ): Boolean {
        return !touchStartedInSideQueue && super.onStartNestedScroll(
            coordinatorLayout,
            child,
            directTargetChild,
            target,
            axes,
            type,
        )
    }

    private fun isTouchingSideQueue(
        parent: CoordinatorLayout,
        child: V,
        event: MotionEvent,
    ): Boolean {
        if (state != STATE_EXPANDED) return false
        val sideQueue = child.findViewById<View>(R.id.side_queue_container) ?: return false
        return sideQueue.isVisible &&
            parent.isPointInChildBounds(sideQueue, event.x.toInt(), event.y.toInt())
    }
}
