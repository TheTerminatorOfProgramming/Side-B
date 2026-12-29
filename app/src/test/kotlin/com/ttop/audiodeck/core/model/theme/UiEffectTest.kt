package com.ttop.audiodeck.core.model.theme

import androidx.compose.ui.graphics.Color
import com.ttop.audiodeck.ui.component.compose.resolveSurfaceVisualSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UiEffectTest {

    @Test
    fun `fromPrefValue resolves every effect and falls back to None`() {
        assertEquals(UiEffect.None, UiEffect.fromPrefValue(null))
        assertEquals(UiEffect.None, UiEffect.fromPrefValue(""))
        assertEquals(UiEffect.None, UiEffect.fromPrefValue("unknown"))
        assertEquals(UiEffect.None, UiEffect.fromPrefValue("none"))
        assertEquals(UiEffect.FrostedGlass, UiEffect.fromPrefValue("frosted_glass"))
        assertEquals(UiEffect.LiquidGlass, UiEffect.fromPrefValue("liquid_glass"))
        assertEquals(UiEffect.AmbientGlow, UiEffect.fromPrefValue("ambient_glow"))
        assertEquals(UiEffect.SoftDepth, UiEffect.fromPrefValue("soft_depth"))
        assertEquals(UiEffect.BrushedMetal, UiEffect.fromPrefValue("brushed_metal"))
    }

    @Test
    fun `blur flags and radii match effect type`() {
        assertFalse(UiEffect.None.isEnabled)
        assertFalse(UiEffect.None.usesBackdropBlur)
        assertEquals(0f, UiEffect.None.backdropBlurRadiusDp, 0.001f)
        assertEquals(0f, UiEffect.None.windowBlurRadiusDp, 0.001f)

        assertTrue(UiEffect.FrostedGlass.isEnabled)
        assertTrue(UiEffect.FrostedGlass.usesBackdropBlur)
        assertTrue(UiEffect.FrostedGlass.backdropBlurRadiusDp > 0f)
        assertTrue(UiEffect.FrostedGlass.windowBlurRadiusDp > 0f)

        assertTrue(UiEffect.LiquidGlass.isEnabled)
        assertTrue(UiEffect.LiquidGlass.usesBackdropBlur)
        assertTrue(UiEffect.LiquidGlass.backdropBlurRadiusDp > 0f)
        assertTrue(UiEffect.LiquidGlass.windowBlurRadiusDp > 0f)

        listOf(UiEffect.AmbientGlow, UiEffect.SoftDepth, UiEffect.BrushedMetal).forEach { effect ->
            assertTrue(effect.isEnabled)
            assertFalse(effect.usesBackdropBlur)
            assertEquals(0f, effect.backdropBlurRadiusDp, 0.001f)
        }
    }

    @Test
    fun `resolveSurfaceVisualSpec preserves base color for None and applies translucency for glass`() {
        val base = Color(0xFF1A1C20)
        val accent = Color(0xFF8AB4F8)

        val noneSpec = resolveSurfaceVisualSpec(UiEffect.None, base, accent, hasBackdrop = true)
        assertEquals(base, noneSpec.containerColor)
        assertNull(noneSpec.borderBrush)

        val frostedSpec = resolveSurfaceVisualSpec(UiEffect.FrostedGlass, base, accent, hasBackdrop = true)
        assertTrue(frostedSpec.containerColor.alpha < 1f)
        assertNotNull(frostedSpec.borderBrush)

        val liquidSpec = resolveSurfaceVisualSpec(UiEffect.LiquidGlass, base, accent, hasBackdrop = true)
        assertTrue(liquidSpec.containerColor.alpha < frostedSpec.containerColor.alpha)
        assertNotNull(liquidSpec.borderBrush)

        listOf(UiEffect.AmbientGlow, UiEffect.SoftDepth, UiEffect.BrushedMetal).forEach { effect ->
            val spec = resolveSurfaceVisualSpec(effect, base, accent, hasBackdrop = false)
            assertNotNull(spec.borderBrush)
        }
    }

    @Test
    fun `resolveSurfaceVisualSpec preserves accent vibrancy for accent filled controls`() {
        val accent = Color(0xFF4F8FF0)

        val noneSpec = resolveSurfaceVisualSpec(
            effect = UiEffect.None,
            baseColor = accent,
            accentColor = accent,
            hasBackdrop = true,
            isAccentFilled = true
        )
        assertEquals(accent, noneSpec.containerColor)
        assertNull(noneSpec.borderBrush)

        val frostedSpec = resolveSurfaceVisualSpec(
            effect = UiEffect.FrostedGlass,
            baseColor = accent,
            accentColor = accent,
            hasBackdrop = true,
            isAccentFilled = true
        )
        assertTrue(frostedSpec.containerColor.alpha in 0.7f..0.9f)
        assertNotNull(frostedSpec.borderBrush)

        val liquidSpec = resolveSurfaceVisualSpec(
            effect = UiEffect.LiquidGlass,
            baseColor = accent,
            accentColor = accent,
            hasBackdrop = true,
            isAccentFilled = true
        )
        assertTrue(liquidSpec.containerColor.alpha < frostedSpec.containerColor.alpha)
        assertNotNull(liquidSpec.borderBrush)

        listOf(UiEffect.AmbientGlow, UiEffect.SoftDepth, UiEffect.BrushedMetal).forEach { effect ->
            val spec = resolveSurfaceVisualSpec(
                effect = effect,
                baseColor = accent,
                accentColor = accent,
                hasBackdrop = false,
                isAccentFilled = true
            )
            assertEquals(1f, spec.containerColor.alpha, 0.001f)
            assertNotNull(spec.borderBrush)
        }
    }

    @Test
    fun `resolveSurfaceVisualSpec uses thicker borders and less transparency for floating chrome`() {
        val base = Color(0xFF1A1C20)
        val accent = Color(0xFF8AB4F8)

        val defaultFrosted = resolveSurfaceVisualSpec(UiEffect.FrostedGlass, base, accent, hasBackdrop = false)
        val chromeFrosted = resolveSurfaceVisualSpec(
            UiEffect.FrostedGlass,
            base,
            accent,
            hasBackdrop = false,
            isFloatingChrome = true
        )
        assertTrue(chromeFrosted.containerColor.alpha > defaultFrosted.containerColor.alpha)
        assertTrue(chromeFrosted.borderWidth > defaultFrosted.borderWidth)

        val defaultLiquid = resolveSurfaceVisualSpec(UiEffect.LiquidGlass, base, accent, hasBackdrop = false)
        val chromeLiquid = resolveSurfaceVisualSpec(
            UiEffect.LiquidGlass,
            base,
            accent,
            hasBackdrop = false,
            isFloatingChrome = true
        )
        assertTrue(chromeLiquid.containerColor.alpha > defaultLiquid.containerColor.alpha)
        assertTrue(chromeLiquid.containerColor.alpha < chromeFrosted.containerColor.alpha)
        assertTrue(chromeLiquid.borderWidth > defaultLiquid.borderWidth)

        listOf(UiEffect.AmbientGlow, UiEffect.SoftDepth, UiEffect.BrushedMetal).forEach { effect ->
            val defaultSpec = resolveSurfaceVisualSpec(effect, base, accent, hasBackdrop = false)
            val chromeSpec = resolveSurfaceVisualSpec(
                effect,
                base,
                accent,
                hasBackdrop = false,
                isFloatingChrome = true
            )
            assertTrue(chromeSpec.borderWidth > defaultSpec.borderWidth)
        }
    }
}
