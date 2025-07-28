package com.ttop.audiodeck.views

import android.content.Context
import android.content.res.ColorStateList
import android.util.AttributeSet
import androidx.core.content.ContextCompat
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.isNightMode
import com.ttop.audiodeck.extensions.resources.accentColor
import com.ttop.audiodeck.extensions.resources.addAlpha
import com.ttop.audiodeck.extensions.resources.lightenColor
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.setItemColors
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences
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

            labelVisibilityMode = Preferences.bottomTitlesMode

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
