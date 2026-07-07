package com.ttop.audiodeck.ui.component.views

import android.content.Context
import android.content.res.ColorStateList
import android.util.AttributeSet
import androidx.core.content.ContextCompat
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.ttop.audiodeck.extensions.resources.colorControlHighlight
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.setItemColors
import com.ttop.audiodeck.extensions.resources.surfaceColor
import dev.chrisbanes.insetter.applyInsetter

class TintedBottomNavigationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : BottomNavigationView(context, attrs, defStyleAttr) {

    init {
        if (!isInEditMode) {
            applyInsetter {
                type(navigationBars = true) {
                    padding(vertical = true)
                    margin(horizontal = true)
                }
            }

            labelVisibilityMode = LABEL_VISIBILITY_UNLABELED

            val iconColor = context.colorControlHighlight()
            val iconColor1 = context.primaryColor()

            setItemColors(iconColor, iconColor1)
            itemRippleColor = ColorStateList.valueOf(ContextCompat.getColor(context, android.R.color.transparent))
            itemActiveIndicatorColor = ColorStateList.valueOf(context.surfaceColor())
            setBackgroundColor(context.surfaceColor())
        }
    }

    override fun getMaxItemCount(): Int {
        return 7
    }
}
