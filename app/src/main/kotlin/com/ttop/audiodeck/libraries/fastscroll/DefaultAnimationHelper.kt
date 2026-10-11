package com.ttop.audiodeck.libraries.fastscroll

import android.view.HapticFeedbackConstants
import android.view.View
import android.view.animation.Interpolator
import androidx.interpolator.view.animation.FastOutLinearInInterpolator
import androidx.interpolator.view.animation.LinearOutSlowInInterpolator

open class DefaultAnimationHelper(private val view: View) : FastScroller.AnimationHelper {

    private var scrollbarAutoHideEnabled = true
    private var showingScrollbar = true
    private var showingPopup = false

    override fun showScrollbar(trackView: View, thumbView: View) {
        if (showingScrollbar) return
        showingScrollbar = true

        trackView.animate()
            .alpha(1f)
            .translationX(0f)
            .setDuration(SHOW_DURATION_MILLIS.toLong())
            .setInterpolator(SHOW_SCROLLBAR_INTERPOLATOR)
            .start()
        thumbView.animate()
            .alpha(1f)
            .translationX(0f)
            .setDuration(SHOW_DURATION_MILLIS.toLong())
            .setInterpolator(SHOW_SCROLLBAR_INTERPOLATOR)
            .start()
    }

    override fun hideScrollbar(trackView: View, thumbView: View) {
        if (!showingScrollbar) return
        showingScrollbar = false

        val isLayoutRtl = view.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val width = maxOf(trackView.width, thumbView.width)
        val translationX = if (isLayoutRtl) {
            if (trackView.left == 0) -width.toFloat() else 0f
        } else {
            if (trackView.right == view.width) width.toFloat() else 0f
        }
        trackView.animate()
            .alpha(0f)
            .translationX(translationX)
            .setDuration(HIDE_DURATION_MILLIS.toLong())
            .setInterpolator(HIDE_SCROLLBAR_INTERPOLATOR)
            .start()
        thumbView.animate()
            .alpha(0f)
            .translationX(translationX)
            .setDuration(HIDE_DURATION_MILLIS.toLong())
            .setInterpolator(HIDE_SCROLLBAR_INTERPOLATOR)
            .start()
    }

    override val isScrollbarAutoHideEnabled: Boolean
        get() = scrollbarAutoHideEnabled

    fun setScrollbarAutoHideEnabled(enabled: Boolean) {
        scrollbarAutoHideEnabled = enabled
    }

    override val scrollbarAutoHideDelayMillis: Int
        get() = AUTO_HIDE_SCROLLBAR_DELAY_MILLIS

    override fun showPopup(popupView: View) {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        if (showingPopup) return
        showingPopup = true

        popupView.animate()
            .alpha(1f)
            .setDuration(SHOW_DURATION_MILLIS.toLong())
            .start()
    }

    override fun hidePopup(popupView: View) {
        if (!showingPopup) return
        showingPopup = false

        popupView.animate()
            .alpha(0f)
            .setDuration(HIDE_DURATION_MILLIS.toLong())
            .start()
    }

    companion object {
        private const val SHOW_DURATION_MILLIS = 150
        private const val HIDE_DURATION_MILLIS = 200
        private val SHOW_SCROLLBAR_INTERPOLATOR: Interpolator = LinearOutSlowInInterpolator()
        private val HIDE_SCROLLBAR_INTERPOLATOR: Interpolator = FastOutLinearInInterpolator()
        private const val AUTO_HIDE_SCROLLBAR_DELAY_MILLIS = 1500
    }
}
