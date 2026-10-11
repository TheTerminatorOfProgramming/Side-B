package com.ttop.audiodeck.libraries.fastscroll

import android.content.Context
import android.graphics.Canvas
import android.graphics.Rect
import android.util.AttributeSet
import android.view.View
import androidx.annotation.AttrRes
import androidx.recyclerview.widget.RecyclerView

open class FixItemDecorationRecyclerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    @AttrRes defStyleAttr: Int = 0
) : RecyclerView(context, attrs, defStyleAttr) {

    override fun dispatchDraw(canvas: Canvas) {
        for (i in 0 until itemDecorationCount) {
            val decor = super.getItemDecorationAt(i) as FixItemDecoration
            decor.itemDecoration.onDraw(canvas, this, decor.state!!)
        }
        super.dispatchDraw(canvas)
        for (i in 0 until itemDecorationCount) {
            val decor = super.getItemDecorationAt(i) as FixItemDecoration
            decor.itemDecoration.onDrawOver(canvas, this, decor.state!!)
        }
    }

    override fun addItemDecoration(decor: ItemDecoration, index: Int) {
        super.addItemDecoration(FixItemDecoration(decor), index)
    }

    override fun getItemDecorationAt(index: Int): ItemDecoration {
        return (super.getItemDecorationAt(index) as FixItemDecoration).itemDecoration
    }

    override fun removeItemDecoration(decor: ItemDecoration) {
        var targetDecor = decor
        if (targetDecor !is FixItemDecoration) {
            for (i in 0 until itemDecorationCount) {
                val fixDecor = super.getItemDecorationAt(i) as FixItemDecoration
                if (fixDecor.itemDecoration === targetDecor) {
                    targetDecor = fixDecor
                    break
                }
            }
        }
        super.removeItemDecoration(targetDecor)
    }

    private class FixItemDecoration(val itemDecoration: ItemDecoration) : ItemDecoration() {
        var state: State? = null
            private set

        override fun onDraw(c: Canvas, parent: RecyclerView, state: State) {
            this.state = state
        }

        override fun onDraw(c: Canvas, parent: RecyclerView) {}

        override fun onDrawOver(c: Canvas, parent: RecyclerView, state: State) {}

        override fun onDrawOver(c: Canvas, parent: RecyclerView) {}

        override fun getItemOffsets(outRect: Rect, itemPosition: Int, parent: RecyclerView) {
            itemDecoration.getItemOffsets(outRect, itemPosition, parent)
        }

        override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: State) {
            itemDecoration.getItemOffsets(outRect, view, parent, state)
        }
    }
}
