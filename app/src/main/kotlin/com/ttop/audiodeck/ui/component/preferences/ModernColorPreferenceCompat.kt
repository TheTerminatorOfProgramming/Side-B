package com.ttop.audiodeck.ui.component.preferences

import android.content.Context
import android.content.res.TypedArray
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.View
import android.widget.TextView
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import androidx.preference.R
import android.os.Handler
import android.os.Looper
import android.widget.ImageView
import androidx.core.graphics.toColorInt
import androidx.fragment.app.FragmentActivity

/**
 * A modern color picker preference implementation opening a BottomSheetDialog with 60 chromatically sorted colors.
 */
class ModernColorPreferenceCompat @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = R.attr.preferenceStyle
) : Preference(context, attrs, defStyleAttr) {

    private var colorValue: Int = Color.RED
    private val colorChoices = ColorPalette.colorChoices
    private val colorNames = ColorPalette.colorNames

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        updateSummaryAndIcon()

        val summaryView = holder.findViewById(android.R.id.summary) as? TextView
        summaryView?.text = summary

        val iconView = holder.findViewById(android.R.id.icon) as? ImageView
        if (iconView != null) {
            val drawable = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(colorValue)
                setStroke(3, Color.GRAY)
            }
            iconView.setImageDrawable(drawable)
            iconView.visibility = View.VISIBLE
        }
    }

    override fun onClick() {
        super.onClick()
        val activity = context as? FragmentActivity ?: return
        val key = key ?: return

        activity.supportFragmentManager.setFragmentResultListener(
            "color_picker_result_$key",
            activity
        ) { _, bundle ->
            val color = bundle.getInt(ColorPickerBottomSheet.RESULT_COLOR)
            if (callChangeListener(color)) {
                colorValue = color
                if (hasKey()) {
                    persistInt(color)
                }
                updateSummaryAndIcon()
                Handler(Looper.getMainLooper()).post {
                    notifyChanged()
                }
            }
        }

        ColorPickerBottomSheet.newInstance(key, colorValue, title?.toString().orEmpty())
            .show(activity.supportFragmentManager, "ColorPickerBottomSheet_$key")
    }

    override fun onGetDefaultValue(a: TypedArray, index: Int): Any {
        return a.getColor(index, "#DC143C".toColorInt())
    }

    @Deprecated("Deprecated in Java")
    override fun onSetInitialValue(restoreValue: Boolean, defaultValue: Any?) {
        val defaultColor = when (defaultValue) {
            is Int -> defaultValue
            else -> "#DC143C".toColorInt()
        }

        colorValue = if (restoreValue && hasKey()) {
            getPersistedInt(defaultColor)
        } else {
            defaultColor
        }
        updateSummaryAndIcon()
    }

    private fun updateSummaryAndIcon() {
        val index = colorChoices.indexOf(colorValue)
        summary = if (index >= 0) {
            "${colorNames[index]} (#${String.format("%06X", (0xFFFFFF and colorValue))})"
        } else {
            String.format("#%06X", (0xFFFFFF and colorValue))
        }
    }
}

private fun IntArray.indexOf(element: Int): Int {
    for (i in indices) {
        if (this[i] == element) return i
    }
    return -1
}
