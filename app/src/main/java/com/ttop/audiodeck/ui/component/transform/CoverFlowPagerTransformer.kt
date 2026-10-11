/*
 * Copyright (c) 2019 Hemanth Savarala.
 *
 * Licensed under the GNU General Public License v3
 *
 * This is free software: you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by
 *  the Free Software Foundation either version 3 of the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 */

package com.ttop.audiodeck.ui.component.transform

import android.view.View
import androidx.viewpager.widget.ViewPager
import kotlin.math.abs

class CoverFlowPagerTransformer : ViewPager.PageTransformer {

    override fun transformPage(view: View, position: Float) {
        val absPosition = abs(position)

        // 1. Fix Z-ordering: Ensure the center page is always visually on top
        // This prevents side items from "flickering" over the center during scroll
        view.translationZ = -absPosition

        // 2. Perspective: Adjust camera distance to prevent the 3D effect from looking flat or clipping
        if (view.width > 0) {
            view.cameraDistance = view.width * 15f
        }

        if (position < -1) {
            // [-Infinity,-1): Way off-screen to the left
            view.alpha = MIN_ALPHA
            view.scaleX = MIN_SCALE
            view.scaleY = MIN_SCALE
            view.rotationY = -MAX_ROTATION
            view.translationX = view.width * OVERLAP_FACTOR
        } else if (position <= 1) {
            // [-1,1]: Center, Left-adjacent, and Right-adjacent pages

            // Alpha (Fade out side items)
            view.alpha = MIN_ALPHA + (1 - MIN_ALPHA) * (1 - absPosition)

            // Scale (Shrink side items)
            val scaleFactor = MIN_SCALE + (1 - MIN_SCALE) * (1 - absPosition)
            view.scaleX = scaleFactor
            view.scaleY = scaleFactor

            // Rotation (3D Cover Flow tilt)
            view.rotationY = position * MAX_ROTATION

            // Linear TranslationX (Pull side items closer to center)
            // Linear mapping provides a much smoother feel than quadratic ones
            view.translationX = -position * (view.width * OVERLAP_FACTOR)

        } else {
            // (1,+Infinity]: Way off-screen to the right
            view.alpha = MIN_ALPHA
            view.scaleX = MIN_SCALE
            view.scaleY = MIN_SCALE
            view.rotationY = MAX_ROTATION
            view.translationX = -view.width * OVERLAP_FACTOR
        }
    }

    companion object {
        private const val MAX_ROTATION = 35f     // Max 3D tilt angle
        private const val MIN_SCALE = 0.75f      // Min size of side items
        private const val MIN_ALPHA = 0.6f       // Min opacity of side items
        private const val OVERLAP_FACTOR = 0.35f // How much they overlap (25% of width)
    }
}