package com.ttop.audiodeck.libraries.fastscroll

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import androidx.annotation.AttrRes
import androidx.recyclerview.widget.RecyclerView
import java.util.ArrayList
import java.util.LinkedHashSet

open class FixOnItemTouchListenerRecyclerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    @AttrRes defStyleAttr: Int = 0
) : RecyclerView(context, attrs, defStyleAttr) {

    private val onItemTouchDispatcher = OnItemTouchDispatcher()

    init {
        super.addOnItemTouchListener(onItemTouchDispatcher)
    }

    override fun addOnItemTouchListener(listener: OnItemTouchListener) {
        onItemTouchDispatcher.addListener(listener)
    }

    override fun removeOnItemTouchListener(listener: OnItemTouchListener) {
        onItemTouchDispatcher.removeListener(listener)
    }

    private class OnItemTouchDispatcher : OnItemTouchListener {
        private val listeners = ArrayList<OnItemTouchListener>()
        private val trackingListeners = LinkedHashSet<OnItemTouchListener>()
        private var interceptingListener: OnItemTouchListener? = null

        fun addListener(listener: OnItemTouchListener) {
            listeners.add(listener)
        }

        fun removeListener(listener: OnItemTouchListener) {
            listeners.remove(listener)
            trackingListeners.remove(listener)
            if (interceptingListener === listener) {
                interceptingListener = null
            }
        }

        override fun onInterceptTouchEvent(recyclerView: RecyclerView, event: MotionEvent): Boolean {
            val action = event.action
            for (listener in listeners) {
                val intercepted = listener.onInterceptTouchEvent(recyclerView, event)
                if (action == MotionEvent.ACTION_CANCEL) {
                    trackingListeners.remove(listener)
                    continue
                }
                if (intercepted) {
                    trackingListeners.remove(listener)
                    event.action = MotionEvent.ACTION_CANCEL
                    for (trackingListener in trackingListeners) {
                        trackingListener.onInterceptTouchEvent(recyclerView, event)
                    }
                    event.action = action
                    trackingListeners.clear()
                    interceptingListener = listener
                    return true
                } else {
                    trackingListeners.add(listener)
                }
            }
            return false
        }

        override fun onTouchEvent(recyclerView: RecyclerView, event: MotionEvent) {
            if (interceptingListener == null) return
            interceptingListener!!.onTouchEvent(recyclerView, event)
            val action = event.action
            if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_UP) {
                interceptingListener = null
            }
        }

        override fun onRequestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {
            for (listener in listeners) {
                listener.onRequestDisallowInterceptTouchEvent(disallowIntercept)
            }
        }
    }
}
