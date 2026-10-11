package com.ttop.audiodeck.ui.component.views

import android.content.Context
import android.util.AttributeSet
import android.widget.FrameLayout

class WidthFitSquareLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    defStyleRes: Int = 0
) : FrameLayout(context, attrs, defStyleAttr, defStyleRes) {

    private var forceSquare = true

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, if (forceSquare) widthMeasureSpec else heightMeasureSpec)
    }

    fun forceSquare(forceSquare: Boolean) {
        this.forceSquare = forceSquare
        requestLayout()
    }
}
