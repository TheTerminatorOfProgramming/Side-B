package com.ttop.audiodeck.ui.component.views

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.util.AttributeSet
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.navigationrail.NavigationRailView
import com.ttop.audiodeck.core.model.theme.UiEffect
import com.ttop.audiodeck.extensions.resources.colorControlHighlight
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.setItemColors
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.util.Preferences
import dev.chrisbanes.insetter.applyInsetter

class TintedNavigationRailView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : NavigationRailView(context, attrs, defStyleAttr) {

    private var statusBarTopPx: Int = 0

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
            ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
                val top = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
                if (statusBarTopPx != top) {
                    statusBarTopPx = top
                    if (Preferences.navigationRailGravity) {
                        setPadding(paddingLeft, top, paddingRight, paddingBottom)
                    }
                    applyUiEffect(Preferences.uiEffect)
                }
                insets
            }
            menuGravity = if (Preferences.navigationRailGravity) android.view.Gravity.TOP else android.view.Gravity.CENTER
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
            itemActiveIndicatorColor = ColorStateList.valueOf(Color.TRANSPARENT)
            itemTextColor = colorStateList
            applyUiEffect(Preferences.uiEffect)
        }
    }

    fun updateColors() {
        menuGravity = if (Preferences.navigationRailGravity) android.view.Gravity.TOP else android.view.Gravity.CENTER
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
        applyUiEffect(Preferences.uiEffect)
    }

    fun applyUiEffect(effect: UiEffect) {
        val surface = context.surfaceColor()
        val primary = context.primaryColor()
        if (effect == UiEffect.None) {
            itemActiveIndicatorColor = ColorStateList.valueOf(surface)
            setBackgroundColor(surface)
            return
        }
        itemActiveIndicatorColor = ColorStateList.valueOf(
            ColorUtils.setAlphaComponent(primary, 28)
        )
        background = createNavBarEffectDrawable(
            context = context,
            effect = effect,
            surface = surface,
            primary = primary,
            isRail = true,
            statusBarTopPx = statusBarTopPx
        )
    }

    override fun getMaxItemCount(): Int {
        return 7
    }
}
