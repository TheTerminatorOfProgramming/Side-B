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
        "#CD5C5C".toColorInt(), // Indian Red
        "#E0115F".toColorInt(), // Ruby Mirage
        "#FF6F61".toColorInt(), // Sunset Coral
        "#FF7F50".toColorInt(), // Coral Reef
        "#FF4500".toColorInt(), // Orange Red
        "#FFA500".toColorInt(), // Tangerine Dream
        "#FFBF00".toColorInt(), // Electric Amber
        "#FFD700".toColorInt(), // Golden Sunburst
        "#CCFF00".toColorInt(), // Cyber Lime
        "#32CD32".toColorInt(), // Lime Green
        "#00FF7F".toColorInt(), // Spring Green
        "#00FA9A".toColorInt(), // Medium Spring Green
        "#50C878".toColorInt(), // Emerald Mist
        "#01796F".toColorInt(), // Pine Needle
        "#2E8B57".toColorInt(), // Sea Green
        "#008B8B".toColorInt(), // Mystic Teal
        "#00CED1".toColorInt(), // Dark Turquoise
        "#48D1CC".toColorInt(), // Medium Turquoise
        "#7FFFD4".toColorInt(), // Aqua Marine
        "#A5F2F3".toColorInt(), // Arctic Frost
        "#0F52BA".toColorInt(), // Ocean Sapphire
        "#2A52BE".toColorInt(), // Sapphire Glow
        "#6495ED".toColorInt(), // Cornflower Blue
        "#1E90FF".toColorInt(), // Dodger Blue
        "#4169E1".toColorInt(), // Royal Blue
        "#191970".toColorInt(), // Midnight Blue
        "#4B0082".toColorInt(), // Neon Indigo
        "#8A2BE2".toColorInt(), // Electric Violet
        "#7B68EE".toColorInt(), // Medium Slate Blue
        "#9966CC".toColorInt(), // Slate Orchid
        "#8B008B".toColorInt(), // Lavender Twilight
        "#DA70D6".toColorInt(), // Neon Orchid
        "#682860".toColorInt(), // Velvet Plum
        "#C71585".toColorInt(), // Medium Violet Red
        "#FF1493".toColorInt(), // Deep Pink
        "#FF69B4".toColorInt(), // Hot Pink
        "#DB7093".toColorInt(), // Pale Violet Red
        "#FFDAB9".toColorInt(), // Honeyed Peach
        "#FFF8E7".toColorInt()  // Cosmic Latte
    )

    private val colorNames = arrayOf(
        "Crimson Blaze",
        "Indian Red",
        "Ruby Mirage",
        "Sunset Coral",
        "Coral Reef",
        "Orange Red",
        "Tangerine Dream",
        "Electric Amber",
        "Golden Sunburst",
        "Cyber Lime",
        "Lime Green",
        "Spring Green",
        "Medium Spring Green",
        "Emerald Mist",
        "Pine Needle",
        "Sea Green",
        "Mystic Teal",
        "Dark Turquoise",
        "Medium Turquoise",
        "Aqua Marine",
        "Arctic Frost",
        "Ocean Sapphire",
        "Sapphire Glow",
        "Cornflower Blue",
        "Dodger Blue",
        "Royal Blue",
        "Midnight Blue",
        "Neon Indigo",
        "Electric Violet",
        "Medium Slate Blue",
        "Slate Orchid",
        "Lavender Twilight",
        "Neon Orchid",
        "Velvet Plum",
        "Medium Violet Red",
        "Deep Pink",
        "Hot Pink",
        "Pale Violet Red",
        "Honeyed Peach",
        "Cosmic Latte"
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
            columnCount = 5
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
            val staticWidth = (345 * context.resources.displayMetrics.density).toInt()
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
