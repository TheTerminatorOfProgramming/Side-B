/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ttop.audiodeck.ui.component.base

import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.FrameLayout
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.dp

interface IMasterDetailSelectable {
    var selectedDetailKey: String?
}

private data class OriginalCardHighlightState(
    val strokeWidth: Int,
    val strokeColor: ColorStateList?,
    val foreground: Drawable?
)

/**
 * Applies a consistent master-detail selected (or keyboard-focused) highlight across
 * list rows, grid tiles, and MaterialCardView items, restoring the view's original
 * styling cleanly on recycle.
 */
fun View.applyMasterDetailHighlight(
    isSelected: Boolean,
    primaryColor: Int,
    isKeyboardFocused: Boolean = false
) {
    val active = isSelected || isKeyboardFocused

    if (this is MaterialCardView) {
        val original = (getTag(R.id.id_master_detail_card_state) as? OriginalCardHighlightState)
            ?: OriginalCardHighlightState(
                strokeWidth = strokeWidth,
                strokeColor = strokeColorStateList,
                foreground = foreground
            ).also { setTag(R.id.id_master_detail_card_state, it) }

        if (active) {
            strokeWidth = 3.dp(context)
            strokeColor = primaryColor
            foreground = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radius
                setColor(ColorUtils.setAlphaComponent(primaryColor, if (isKeyboardFocused) 44 else 28))
            }
        } else {
            strokeWidth = original.strokeWidth
            if (original.strokeColor != null) {
                setStrokeColor(original.strokeColor)
            }
            foreground = original.foreground
        }
        return
    }

    if (this is FrameLayout) {
        if (active) {
            val corner = 12.dp(context).toFloat()
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = corner
                setColor(ColorUtils.setAlphaComponent(primaryColor, if (isKeyboardFocused) 52 else 36))
            }
            foreground = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = corner
                setStroke(
                    2.dp(context),
                    ColorUtils.setAlphaComponent(primaryColor, if (isKeyboardFocused) 220 else 190)
                )
            }
        } else {
            setBackgroundResource(R.drawable.rect_selector_strong)
            foreground = null
        }
        return
    }

    if (active) {
        val fillAlpha = if (isKeyboardFocused) 52 else 36
        val strokeAlpha = if (isKeyboardFocused) 200 else 120
        val strokeWidthPx = if (isKeyboardFocused) 2.dp(context) else 1.dp(context)
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 12.dp(context).toFloat()
            setColor(ColorUtils.setAlphaComponent(primaryColor, fillAlpha))
            setStroke(strokeWidthPx, ColorUtils.setAlphaComponent(primaryColor, strokeAlpha))
        }
    } else {
        setBackgroundResource(R.drawable.rect_selector_strong)
    }
}

inline fun <T> RecyclerView.Adapter<*>.notifyMasterDetailSelectionChanged(
    items: List<T>,
    oldKey: String?,
    newKey: String?,
    keySelector: (T) -> String?
) {
    if (oldKey != null) {
        items.forEachIndexed { index, item ->
            if (keySelector(item) == oldKey) notifyItemChanged(index)
        }
    }
    if (newKey != null) {
        items.forEachIndexed { index, item ->
            if (keySelector(item) == newKey) notifyItemChanged(index)
        }
    }
}
