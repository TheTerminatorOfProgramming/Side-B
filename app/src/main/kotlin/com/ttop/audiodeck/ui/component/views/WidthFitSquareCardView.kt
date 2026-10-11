package com.ttop.audiodeck.ui.component.views

import android.content.Context
import android.util.AttributeSet
import com.google.android.material.R
import com.google.android.material.card.MaterialCardView

class WidthFitSquareCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = R.attr.materialCardViewStyle
) : MaterialCardView(context, attrs, defStyleAttr) {

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, widthMeasureSpec)
    }
}
