package com.ttop.audiodeck.ui.component.views

import android.content.Context
import android.content.res.ColorStateList
import android.util.AttributeSet
import androidx.core.content.ContextCompat
import com.google.android.material.navigationrail.NavigationRailView
import com.ttop.audiodeck.extensions.resources.colorControlHighlight
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.setItemColors
import com.ttop.audiodeck.extensions.resources.surfaceColor
import dev.chrisbanes.insetter.applyInsetter

class TintedNavigationRailView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : NavigationRailView(context, attrs, defStyleAttr) {

    init {
        if (!isInEditMode) {
            elevation = 0f
            outlineProvider = null
            applyInsetter {
                type(navigationBars = true) {
                    padding(bottom = true)
                    margin(horizontal = true)
                }
            }
            menuGravity = android.view.Gravity.CENTER
            val iconColor = context.colorControlHighlight()
            val iconColor1 = context.primaryColor()

            val states = arrayOf(
                intArrayOf(android.R.attr.state_checked), // Checked
                intArrayOf(-android.R.attr.state_checked)  // Unchecked
            )

            val colors = intArrayOf(
                iconColor1,
                iconColor
            )

            val colorStateList = ColorStateList(states, colors)

            setItemColors(iconColor, iconColor1)
            itemRippleColor = ColorStateList.valueOf(ContextCompat.getColor(context, android.R.color.transparent))
            itemTextColor = colorStateList
            applySurfaceBackground()
        }
    }

    fun updateColors() {
        menuGravity = android.view.Gravity.CENTER
        val iconColor = context.colorControlHighlight()
        val iconColor1 = context.primaryColor()

        val states = arrayOf(
            intArrayOf(android.R.attr.state_checked),
            intArrayOf(-android.R.attr.state_checked)
        )

        val colors = intArrayOf(
            iconColor1,
            iconColor
        )

        val colorStateList = ColorStateList(states, colors)

        setItemColors(iconColor, iconColor1)
        itemTextColor = colorStateList
        applySurfaceBackground()
    }

    private fun applySurfaceBackground() {
        val surface = context.surfaceColor()
        itemActiveIndicatorColor = ColorStateList.valueOf(surface)
        setBackgroundColor(surface)
    }

    override fun getMaxItemCount(): Int {
        return 7
    }
}
