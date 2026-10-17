package com.ttop.audiodeck.ui.component.preferences

import android.content.Context
import android.content.res.TypedArray
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.TextView
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import androidx.preference.R
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import android.os.Handler
import android.os.Looper
import androidx.core.graphics.toColorInt
import androidx.core.graphics.drawable.toDrawable

/**
 * A modern color picker preference implementation with a visual color preview grid dialog.
 */
class ModernColorPreferenceCompat @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = R.attr.preferenceStyle
) : Preference(context, attrs, defStyleAttr) {

    private var colorValue: Int = Color.RED

    private val colorChoices = intArrayOf(
        "#DC143C".toColorInt(), // Crimson Blaze
        "#4B0082".toColorInt(), // Neon Indigo
        "#50C878".toColorInt(), // Emerald Mist
        "#FFBF00".toColorInt(), // Electric Amber
        "#0F52BA".toColorInt(), // Ocean Sapphire
        "#FF6F61".toColorInt(), // Sunset Coral
        "#682860".toColorInt(), // Velvet Plum
        "#008B8B".toColorInt(), // Mystic Teal
        "#FFD700".toColorInt(), // Golden Sunburst
        "#CCFF00".toColorInt(), // Cyber Lime
        "#9966CC".toColorInt(), // Slate Orchid
        "#A5F2F3".toColorInt(), // Arctic Frost
        "#FFDAB9".toColorInt(), // Honeyed Peach
        "#8B008B".toColorInt(), // Lavender Twilight
        "#FFF8E7".toColorInt(), // Cosmic Latte
        "#01796F".toColorInt(), // Pine Needle
        "#FFA500".toColorInt(), // Tangerine Dream
        "#2A52BE".toColorInt(), // Sapphire Glow
        "#E0115F".toColorInt(), // Ruby Mirage
        "#DA70D6".toColorInt()  // Neon Orchid
    )

    private val colorNames = arrayOf(
        "Crimson Blaze",
        "Neon Indigo",
        "Emerald Mist",
        "Electric Amber",
        "Ocean Sapphire",
        "Sunset Coral",
        "Velvet Plum",
        "Mystic Teal",
        "Golden Sunburst",
        "Cyber Lime",
        "Slate Orchid",
        "Arctic Frost",
        "Honeyed Peach",
        "Lavender Twilight",
        "Cosmic Latte",
        "Pine Needle",
        "Tangerine Dream",
        "Sapphire Glow",
        "Ruby Mirage",
        "Neon Orchid"
    )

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
        val context = context
        val gridLayout = GridLayout(context).apply {
            columnCount = 4
            useDefaultMargins = true
            setPadding(16, 16, 16, 16)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val titleView = TextView(context).apply {
            text = title
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleLarge)
            gravity = Gravity.CENTER
            setPadding(32, 40, 32, 16)
        }

        val scrollView = ScrollView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            isFillViewport = true
            addView(gridLayout)
        }

        val dialog = MaterialAlertDialogBuilder(context)
            .setCustomTitle(titleView)
            .setView(scrollView)
            .create()

        dialog.window?.let { window ->
            val staticWidth = (275 * context.resources.displayMetrics.density).toInt()
            window.setLayout(staticWidth, ViewGroup.LayoutParams.WRAP_CONTENT)
            window.setGravity(Gravity.CENTER)
            window.setWindowAnimations(0)
            window.attributes = window.attributes?.apply {
                gravity = Gravity.CENTER
            }
        }

        dialog.setOnShowListener {
            val window = dialog.window
            val typedValue = TypedValue()
            context.theme.resolveAttribute(com.google.android.material.R.attr.colorSurface, typedValue, true)
            window?.setBackgroundDrawable(typedValue.data.toDrawable())
            window?.setGravity(Gravity.CENTER)

            val parentPanel = dialog.findViewById<View>(androidx.appcompat.R.id.parentPanel)
            parentPanel?.setBackgroundColor(typedValue.data)
            parentPanel?.minimumWidth = 0
        }

        for (i in colorChoices.indices) {
            val color = colorChoices[i]
            val colorView = ImageView(context).apply {
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 160
                    height = 160
                    setMargins(20, 20, 20, 20)
                    setGravity(Gravity.CENTER)
                }
                setImageDrawable(GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(color)
                    if (color == colorValue) {
                        setStroke(8, Color.WHITE)
                    }
                })
                setOnClickListener {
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
                    dialog.dismiss()
                }
            }
            gridLayout.addView(colorView)
        }
        dialog.show()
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
