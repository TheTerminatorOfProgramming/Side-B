package com.ttop.audiodeck.libraries.fastscroll

import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.util.Consumer
import androidx.core.widget.NestedScrollView
import androidx.recyclerview.widget.RecyclerView
import com.ttop.audiodeck.R

class FastScrollerBuilder(private val view: ViewGroup) {

    private var viewHelper: FastScroller.ViewHelper? = null
    private var popupTextProvider: PopupTextProvider? = null
    private var padding: Rect? = null
    private lateinit var trackDrawable: Drawable
    private lateinit var thumbDrawable: Drawable
    private lateinit var popupStyle: Consumer<TextView>
    private var animationHelper: FastScroller.AnimationHelper? = null

    init {
        useDefaultStyle()
    }

    fun setViewHelper(viewHelper: FastScroller.ViewHelper?): FastScrollerBuilder = apply {
        this.viewHelper = viewHelper
    }

    fun setPopupTextProvider(popupTextProvider: PopupTextProvider?): FastScrollerBuilder = apply {
        this.popupTextProvider = popupTextProvider
    }

    fun setPadding(left: Int, top: Int, right: Int, bottom: Int): FastScrollerBuilder = apply {
        if (padding == null) {
            padding = Rect()
        }
        padding!!.set(left, top, right, bottom)
    }

    fun setPadding(padding: Rect?): FastScrollerBuilder = apply {
        if (padding != null) {
            if (this.padding == null) {
                this.padding = Rect()
            }
            this.padding!!.set(padding)
        } else {
            this.padding = null
        }
    }

    fun setTrackDrawable(trackDrawable: Drawable): FastScrollerBuilder = apply {
        this.trackDrawable = trackDrawable
    }

    fun setThumbDrawable(thumbDrawable: Drawable): FastScrollerBuilder = apply {
        this.thumbDrawable = thumbDrawable
    }

    fun setPopupStyle(popupStyle: Consumer<TextView>): FastScrollerBuilder = apply {
        this.popupStyle = popupStyle
    }

    fun useDefaultStyle(): FastScrollerBuilder = apply {
        val context = view.context
        trackDrawable = Utils.getGradientDrawableWithTintAttr(
            R.drawable.afs_track,
            android.R.attr.colorControlNormal, context
        )!!
        thumbDrawable = Utils.getGradientDrawableWithTintAttr(
            R.drawable.afs_thumb,
            android.R.attr.colorControlActivated, context
        )!!
        popupStyle = PopupStyles.DEFAULT
    }

    fun useMd2Style(): FastScrollerBuilder = apply {
        val context = view.context
        trackDrawable = Utils.getGradientDrawableWithTintAttr(
            R.drawable.afs_md2_track,
            android.R.attr.colorControlNormal, context
        )!!
        thumbDrawable = Utils.getGradientDrawableWithTintAttr(
            R.drawable.afs_md2_thumb,
            android.R.attr.colorControlActivated, context
        )!!
        popupStyle = PopupStyles.MD2
    }

    fun setAnimationHelper(animationHelper: FastScroller.AnimationHelper?) {
        this.animationHelper = animationHelper
    }

    fun disableScrollbarAutoHide() {
        val animationHelper = DefaultAnimationHelper(view)
        animationHelper.setScrollbarAutoHideEnabled(false)
        this.animationHelper = animationHelper
    }

    fun build(): FastScroller {
        return FastScroller(
            view,
            getOrCreateViewHelper(),
            padding,
            trackDrawable,
            thumbDrawable,
            popupStyle,
            getOrCreateAnimationHelper()
        )
    }

    private fun getOrCreateViewHelper(): FastScroller.ViewHelper {
        if (viewHelper != null) {
            return viewHelper!!
        }
        return when (view) {
            is ViewHelperProvider -> view.getViewHelper()
            is RecyclerView -> RecyclerViewHelper(view, popupTextProvider)
            is NestedScrollView -> throw UnsupportedOperationException(
                "Please use " + FastScrollNestedScrollView::class.java.simpleName + " instead of " +
                        NestedScrollView::class.java.simpleName + "for fast scroll"
            )
            is ScrollView -> throw UnsupportedOperationException(
                "Please use " + FastScrollScrollView::class.java.simpleName + " instead of " +
                        ScrollView::class.java.simpleName + "for fast scroll"
            )
            is WebView -> throw UnsupportedOperationException(
                "Please use " + FastScrollWebView::class.java.simpleName + " instead of " +
                        WebView::class.java.simpleName + "for fast scroll"
            )
            else -> throw UnsupportedOperationException(
                view.javaClass.simpleName + " is not supported for fast scroll"
            )
        }
    }

    private fun getOrCreateAnimationHelper(): FastScroller.AnimationHelper {
        return animationHelper ?: DefaultAnimationHelper(view)
    }
}
