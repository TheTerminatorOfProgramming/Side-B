package com.ttop.audiodeck.ui.screen.other

import android.view.GestureDetector
import android.view.MotionEvent
import com.google.android.material.navigationrail.NavigationRailView
import com.ttop.audiodeck.util.Preferences
import kotlin.math.abs

class RailSwipeListener(
    private val navRail: NavigationRailView
) : GestureDetector.SimpleOnGestureListener() {

    private val swipeThreshold = 100
    private val swipeVelocityThreshold = 100

    override fun onFling(
        e1: MotionEvent?,
        e2: MotionEvent,
        velocityX: Float,
        velocityY: Float
    ): Boolean {
        if (e1 == null) return false

        val diffX = e2.x - e1.x
        val diffY = e2.y - e1.y

        if (abs(diffX) > abs(diffY)) {
            if (abs(diffX) > swipeThreshold && abs(velocityX) > swipeVelocityThreshold) {
                if (diffX > 0) {
                    Preferences.navRailExpanded = true
                    navRail.labelVisibilityMode =
                        NavigationRailView.LABEL_VISIBILITY_LABELED
                    navRail.expand()
                } else {
                    Preferences.navRailExpanded = false
                    navRail.labelVisibilityMode =
                        NavigationRailView.LABEL_VISIBILITY_SELECTED
                    navRail.collapse()
                }
                return true
            }
        }
        return false
    }

    override fun onDown(e: MotionEvent): Boolean = true
}