package com.ttop.audiodeck.ui.component.views

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.util.AttributeSet
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.ttop.audiodeck.core.model.theme.UiEffect
import com.ttop.audiodeck.extensions.resources.colorControlHighlight
import com.ttop.audiodeck.extensions.resources.isColorLight
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.setItemColors
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.util.Preferences
import dev.chrisbanes.insetter.applyInsetter

class TintedBottomNavigationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : BottomNavigationView(context, attrs, defStyleAttr) {

    init {
        if (!isInEditMode) {
            elevation = 0f
            outlineProvider = null
            applyInsetter {
                type(navigationBars = true) {
                    padding(vertical = true)
                    margin(horizontal = true)
                }
            }

            val iconColor = context.colorControlHighlight()
            val iconColor1 = context.primaryColor()

            val states = arrayOf(
                intArrayOf(android.R.attr.state_checked), // Checked
                intArrayOf(-android.R.attr.state_checked)  // Unchecked
            )

            val colors = intArrayOf(
                iconColor1,
                iconColor1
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
        val iconColor = context.colorControlHighlight()
        val iconColor1 = context.primaryColor()

        val states = arrayOf(
            intArrayOf(android.R.attr.state_checked),
            intArrayOf(-android.R.attr.state_checked)
        )

        val colors = intArrayOf(
            iconColor1,
            iconColor1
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
            isRail = false
        )
    }

    override fun getMaxItemCount(): Int {
        return 7
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}

internal fun getStatusBarHeightPx(context: Context): Int {
    val activity = context.findActivity()
    if (activity != null) {
        val windowInsets = ViewCompat.getRootWindowInsets(activity.window.decorView)
        val topInset = windowInsets?.getInsets(WindowInsetsCompat.Type.statusBars())?.top ?: 0
        if (topInset > 0) return topInset
    }
    @Suppress("DiscouragedApi", "InternalInsetResource")
    val resId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
    return if (resId > 0) runCatching { context.resources.getDimensionPixelSize(resId) }.getOrDefault(0) else 0
}

internal fun createNavBarEffectDrawable(
    context: Context,
    effect: UiEffect,
    surface: Int,
    primary: Int,
    isRail: Boolean,
    statusBarTopPx: Int = 0
): Drawable {
    val isLight = surface.isColorLight
    val hairlinePx = (context.resources.displayMetrics.density * 1.25f).toInt().coerceAtLeast(1)

    val (gradientColors, hairlineColor) = when (effect) {
        UiEffect.None -> return surface.toDrawable()

        UiEffect.FrostedGlass -> {
            val top = ColorUtils.setAlphaComponent(
                ColorUtils.blendARGB(surface, if (isLight) Color.WHITE else primary, if (isLight) 0.16f else 0.08f),
                if (isLight) 224 else 214
            )
            val bottom = ColorUtils.setAlphaComponent(surface, if (isLight) 242 else 236)
            val edge = ColorUtils.setAlphaComponent(
                if (isLight) Color.WHITE else primary,
                if (isLight) 190 else 95
            )
            intArrayOf(top, bottom) to edge
        }

        UiEffect.LiquidGlass -> {
            val top = ColorUtils.setAlphaComponent(
                ColorUtils.blendARGB(surface, Color.WHITE, if (isLight) 0.24f else 0.12f),
                if (isLight) 208 else 196
            )
            val bottom = ColorUtils.setAlphaComponent(
                ColorUtils.blendARGB(surface, primary, 0.08f),
                if (isLight) 226 else 218
            )
            val edge = ColorUtils.setAlphaComponent(
                Color.WHITE,
                if (isLight) 220 else 135
            )
            intArrayOf(top, bottom) to edge
        }

        UiEffect.AmbientGlow -> {
            val top = ColorUtils.blendARGB(surface, primary, if (isLight) 0.14f else 0.18f)
            val bottom = ColorUtils.blendARGB(surface, primary, if (isLight) 0.04f else 0.06f)
            val edge = ColorUtils.setAlphaComponent(primary, 170)
            intArrayOf(top, bottom) to edge
        }

        UiEffect.SoftDepth -> {
            val top = ColorUtils.blendARGB(surface, Color.WHITE, if (isLight) 0.14f else 0.06f)
            val bottom = ColorUtils.blendARGB(surface, Color.BLACK, if (isLight) 0.05f else 0.20f)
            val edge = ColorUtils.setAlphaComponent(
                if (isLight) Color.WHITE else Color.WHITE,
                if (isLight) 200 else 42
            )
            intArrayOf(top, bottom) to edge
        }

        UiEffect.BrushedMetal -> {
            val metalTint = if (isLight) 0xFFD8DEE6.toInt() else 0xFF23272E.toInt()
            val start = ColorUtils.blendARGB(surface, metalTint, 0.26f)
            val mid = ColorUtils.blendARGB(start, Color.WHITE, if (isLight) 0.18f else 0.09f)
            val end = ColorUtils.blendARGB(start, Color.BLACK, if (isLight) 0.06f else 0.22f)
            val edge = ColorUtils.setAlphaComponent(
                if (isLight) Color.WHITE else primary,
                if (isLight) 180 else 100
            )
            intArrayOf(start, mid, end) to edge
        }
    }

    val orientation = if (isRail) {
        GradientDrawable.Orientation.LEFT_RIGHT
    } else {
        GradientDrawable.Orientation.TOP_BOTTOM
    }
    val baseDrawable = GradientDrawable(orientation, gradientColors)
    val edgeDrawable = hairlineColor.toDrawable()

    val topInsetPx = if (isRail) {
        if (statusBarTopPx > 0) statusBarTopPx else getStatusBarHeightPx(context)
    } else 0

    return LayerDrawable(arrayOf(baseDrawable, edgeDrawable)).apply {
        if (isRail) {
            setLayerGravity(0, android.view.Gravity.FILL)
            setLayerInset(0, 0, topInsetPx, 0, 0)
            setLayerGravity(1, android.view.Gravity.END or android.view.Gravity.FILL_VERTICAL)
            setLayerWidth(1, hairlinePx)
            setLayerInset(1, 0, topInsetPx, 0, 0)
        } else {
            setLayerGravity(1, android.view.Gravity.TOP or android.view.Gravity.FILL_HORIZONTAL)
            setLayerHeight(1, hairlinePx)
        }
    }
}
