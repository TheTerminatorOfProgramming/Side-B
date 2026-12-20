/*
 * Copyright (c) 2026 AudioDeck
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

package com.ttop.audiodeck.core.model.theme

/**
 * Experimental UI surface effects applied across floating controls, bottom sheets,
 * mini player, navigation chrome, and cards when Experimental Settings are enabled.
 */
enum class UiEffect(val prefValue: String) {
    None("none"),
    FrostedGlass("frosted_glass"),
    LiquidGlass("liquid_glass"),
    AmbientGlow("ambient_glow"),
    SoftDepth("soft_depth"),
    BrushedMetal("brushed_metal");

    val isEnabled: Boolean
        get() = this != None

    val usesBackdropBlur: Boolean
        get() = this == FrostedGlass || this == LiquidGlass

    val backdropBlurRadiusDp: Float
        get() = when (this) {
            FrostedGlass -> 18f
            LiquidGlass -> 14f
            else -> 0f
        }

    val windowBlurRadiusDp: Float
        get() = when (this) {
            FrostedGlass -> 24f
            LiquidGlass -> 32f
            else -> 0f
        }

    companion object {
        fun fromPrefValue(raw: String?): UiEffect =
            entries.firstOrNull { it.prefValue == raw } ?: None
    }
}
