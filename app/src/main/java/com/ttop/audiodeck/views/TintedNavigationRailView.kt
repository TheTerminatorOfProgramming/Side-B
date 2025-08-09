package com.ttop.audiodeck.views

import android.content.Context
import android.content.res.ColorStateList
import android.util.AttributeSet
import com.google.android.material.navigation.NavigationBarView
import com.google.android.material.navigationrail.NavigationRailView
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.setItemColors
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.util.Preferences

class TintedNavigationRailView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : NavigationRailView(context, attrs, defStyleAttr) {

    init {
        if (!isInEditMode) {
            labelVisibilityMode = NavigationBarView.LABEL_VISIBILITY_SELECTED

            val iconColor = context.primaryColor()

            setItemColors(iconColor, context.surfaceColor())
            itemRippleColor = ColorStateList.valueOf(iconColor)
            itemActiveIndicatorColor = ColorStateList.valueOf(iconColor)
            setBackgroundColor(context.surfaceColor())
        }
    }

    override fun getMaxItemCount(): Int {
        return 7
    }
}