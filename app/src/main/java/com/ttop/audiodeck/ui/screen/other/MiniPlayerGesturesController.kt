package com.ttop.audiodeck.ui.screen.other

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Rect
import android.util.Log
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import org.apache.commons.lang3.builder.HashCodeBuilder
import kotlin.math.abs

class MiniPlayerGesturesController(
    context: Context,
    private val acceptedGestures: Set<GestureType>,
    private val listener: Listener
) : View.OnTouchListener {

    private var viewRect: Rect? = null

    private val onGestureListener = object : GestureDetector.SimpleOnGestureListener() {
        override fun onFling(
            e1: MotionEvent?,
            e2: MotionEvent,
            velocityX: Float,
            velocityY: Float
        ): Boolean {
            return try {
                val diffY = e2.y - e1!!.y
                val diffX = e2.x - e1.x

                if (abs(diffX) > abs(diffY)) {
                    // Horizontal swipe
                    if (abs(diffX) > 0 && abs(velocityX) > 0) {
                        if (diffX > 0) {
                            consumeGesture(GestureType.Fling(GestureType.Fling.DIRECTION_RIGHT))
                        } else {
                            consumeGesture(GestureType.Fling(GestureType.Fling.DIRECTION_LEFT))
                        }
                    } else false
                } else false
            } catch (e: Exception) {
                Log.e(TAG, "Failed to detect fling gesture", e)
                false
            }
        }
    }

    private var gestureDetector: GestureDetector? = null

    init {
        gestureDetector = GestureDetector(context, onGestureListener)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouch(v: View, event: MotionEvent?): Boolean {
        if (event == null)
            return false

        viewRect = Rect(0, 0, v.width, v.height)
        return gestureDetector?.onTouchEvent(event) == true
    }

    fun release() {
        gestureDetector = null
        viewRect = null
    }

    private fun consumeGesture(gestureType: GestureType): Boolean {
        if (acceptedGestures.contains(gestureType)) {
            return listener.gestureDetected(gestureType)
        }
        return false
    }

    sealed class GestureType {

        class Fling(val direction: Int) : GestureType() {

            override fun equals(other: Any?): Boolean {
                if (this === other) return true
                if (other == null || javaClass != other.javaClass) return false
                val fling = other as Fling
                return fling.direction == this.direction
            }

            override fun hashCode(): Int {
                return HashCodeBuilder()
                    .append(direction)
                    .toHashCode()
            }

            companion object {
                const val DIRECTION_LEFT = 0
                const val DIRECTION_RIGHT = 1
            }
        }
    }

    interface Listener {
        fun gestureDetected(gestureType: GestureType): Boolean
    }

    companion object {
        private const val TAG = "MiniPlayerGestureController"
    }
}