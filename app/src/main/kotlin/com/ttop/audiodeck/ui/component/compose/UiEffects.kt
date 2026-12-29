/*
 * Copyright (c) 2026 Side-B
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

package com.ttop.audiodeck.ui.component.compose

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.core.view.WindowCompat
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.ttop.audiodeck.core.model.theme.UiEffect
import com.ttop.audiodeck.ui.component.base.AbsThemeActivity
import com.ttop.audiodeck.ui.theme.LocalUiEffect
import kotlin.math.min

/**
 * AGSL RuntimeShader implementing subtle curved-edge lens refraction, micro chromatic dispersion,
 * and a directional top-left caustic specular highlight for the [UiEffect.LiquidGlass] effect.
 */
private const val LIQUID_GLASS_AGSL = """
    uniform shader content;
    uniform float2 size;
    uniform float cornerRadius;

    float sdRoundedBox(float2 p, float2 b, float r) {
        float2 q = abs(p) - b + float2(r);
        return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
    }

    half4 main(float2 fragCoord) {
        float2 halfSize = size * 0.5;
        float2 centered = fragCoord - halfSize;
        float r = min(cornerRadius, min(halfSize.x, halfSize.y));
        float dist = sdRoundedBox(centered, halfSize, r);

        float edgeWidth = min(28.0, min(halfSize.x, halfSize.y) * 0.55);
        float edgeFactor = clamp(1.0 + dist / max(edgeWidth, 1.0), 0.0, 1.0);
        float smoothEdge = edgeFactor * edgeFactor * (3.0 - 2.0 * edgeFactor);

        float2 dir = length(centered) > 0.001 ? normalize(centered) : float2(0.0);
        float refraction = smoothEdge * 9.0;
        float chromatic = smoothEdge * 1.6;

        float2 sampleR = clamp(fragCoord - dir * (refraction + chromatic), float2(0.0), size);
        float2 sampleG = clamp(fragCoord - dir * refraction, float2(0.0), size);
        float2 sampleB = clamp(fragCoord - dir * (refraction - chromatic), float2(0.0), size);

        half4 cR = content.eval(sampleR);
        half4 cG = content.eval(sampleG);
        half4 cB = content.eval(sampleB);
        half4 refracted = half4(cR.r, cG.g, cB.b, cG.a);

        float2 lightDir = normalize(float2(-0.6, -0.8));
        float specular = pow(max(dot(dir, lightDir), 0.0), 2.5) * smoothEdge * 0.28;
        return clamp(refracted + half4(specular, specular, specular, 0.0), 0.0, 1.0);
    }
"""

@Stable
class UiEffectBackdropState(
    val sourceLayer: GraphicsLayer,
    val effect: UiEffect
) {
    var sourcePositionInRoot by mutableStateOf(Offset.Zero)
    val isActive: Boolean
        get() = effect.usesBackdropBlur
}

val LocalUiEffectBackdrop = compositionLocalOf<UiEffectBackdropState?> { null }

@Composable
fun rememberUiEffectBackdropState(
    effect: UiEffect = LocalUiEffect.current
): UiEffectBackdropState {
    val layer = rememberGraphicsLayer()
    return remember(layer, effect) {
        UiEffectBackdropState(sourceLayer = layer, effect = effect)
    }
}

/**
 * Records the decorated composable subtree into [state]'s [GraphicsLayer] when a backdrop-blur
 * [UiEffect] is active (or when [forceRecord] is `true`, e.g. for local artwork blur overlays).
 * Zero runtime overhead when disabled and [forceRecord] is `false`.
 */
fun Modifier.uiEffectBackdropSource(
    state: UiEffectBackdropState?,
    forceRecord: Boolean = false
): Modifier {
    if (state == null || (!state.isActive && !forceRecord)) return this
    return this
        .onGloballyPositioned { coords ->
            state.sourcePositionInRoot = coords.positionInRoot()
        }
        .drawWithContent {
            if (size.width > 0f && size.height > 0f && !state.sourceLayer.isReleased) {
                state.sourceLayer.record {
                    this@drawWithContent.drawContent()
                }
                drawLayer(state.sourceLayer)
            } else {
                drawContent()
            }
        }
}

internal fun createBackdropRenderEffect(
    effect: UiEffect,
    blurRadiusPx: Float,
    widthPx: Float,
    heightPx: Float,
    cornerRadiusPx: Float
): androidx.compose.ui.graphics.RenderEffect? {
    if (!effect.usesBackdropBlur || blurRadiusPx <= 0.5f) return null
    return runCatching {
        val blur = RenderEffect.createBlurEffect(
            blurRadiusPx,
            blurRadiusPx,
            Shader.TileMode.CLAMP
        )
        if (effect == UiEffect.LiquidGlass && widthPx > 2f && heightPx > 2f) {
            val shader = RuntimeShader(LIQUID_GLASS_AGSL).apply {
                setFloatUniform("size", widthPx, heightPx)
                setFloatUniform("cornerRadius", cornerRadiusPx.coerceAtLeast(1f))
            }
            val refraction = RenderEffect.createRuntimeShaderEffect(shader, "content")
            RenderEffect.createChainEffect(refraction, blur).asComposeRenderEffect()
        } else {
            blur.asComposeRenderEffect()
        }
    }.getOrNull()
}

@Immutable
data class UiEffectVisualSpec(
    val containerColor: Color,
    val borderBrush: Brush?,
    val borderWidth: Dp,
    val contentColorOverride: Color? = null
)

internal fun resolveSurfaceVisualSpec(
    effect: UiEffect,
    baseColor: Color,
    accentColor: Color,
    hasBackdrop: Boolean,
    isBottomSheet: Boolean = false,
    isAccentFilled: Boolean = false,
    isFloatingChrome: Boolean = false
): UiEffectVisualSpec {
    val isLight = baseColor.luminance() > 0.5f
    if (isAccentFilled) {
        return when (effect) {
            UiEffect.FrostedGlass -> UiEffectVisualSpec(
                containerColor = baseColor.copy(alpha = if (hasBackdrop) 0.78f else 0.86f),
                borderBrush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (isLight) 0.82f else 0.52f),
                        baseColor.copy(alpha = 0.35f)
                    )
                ),
                borderWidth = 1.25.dp
            )

            UiEffect.LiquidGlass -> UiEffectVisualSpec(
                containerColor = baseColor.copy(alpha = if (hasBackdrop) 0.68f else 0.78f),
                borderBrush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.92f),
                        lerp(baseColor, Color.White, 0.25f).copy(alpha = 0.55f),
                        Color.White.copy(alpha = 0.42f)
                    )
                ),
                borderWidth = 1.5.dp
            )

            UiEffect.AmbientGlow -> UiEffectVisualSpec(
                containerColor = baseColor,
                borderBrush = Brush.linearGradient(
                    listOf(
                        lerp(baseColor, Color.White, 0.55f),
                        baseColor.copy(alpha = 0.75f),
                        lerp(baseColor, Color.Black, 0.22f)
                    )
                ),
                borderWidth = 1.5.dp
            )

            UiEffect.SoftDepth -> UiEffectVisualSpec(
                containerColor = baseColor,
                borderBrush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (isLight) 0.80f else 0.32f),
                        Color.Black.copy(alpha = if (isLight) 0.18f else 0.46f)
                    )
                ),
                borderWidth = 1.5.dp
            )

            UiEffect.BrushedMetal -> UiEffectVisualSpec(
                containerColor = lerp(
                    baseColor,
                    if (isLight) Color(0xFFD8DEE6) else Color(0xFF23272E),
                    0.14f
                ),
                borderBrush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.78f),
                        baseColor.copy(alpha = 0.48f),
                        Color.Black.copy(alpha = 0.34f)
                    )
                ),
                borderWidth = 1.25.dp
            )

            UiEffect.None -> UiEffectVisualSpec(baseColor, null, 0.dp)
        }
    }
    return when (effect) {
        UiEffect.None -> UiEffectVisualSpec(
            containerColor = baseColor,
            borderBrush = null,
            borderWidth = 0.dp
        )

        UiEffect.FrostedGlass -> {
            val frostBase = lerp(baseColor, if (isLight) Color.White else accentColor, if (isLight) 0.18f else 0.08f)
            val alpha = when {
                isFloatingChrome && hasBackdrop -> if (isLight) 0.86f else 0.82f
                isFloatingChrome -> if (isLight) 0.93f else 0.90f
                isBottomSheet -> if (isLight) 0.80f else 0.76f
                hasBackdrop -> if (isLight) 0.68f else 0.62f
                else -> if (isLight) 0.84f else 0.78f
            }
            val rimTop = when {
                isFloatingChrome -> Color.White.copy(alpha = if (isLight) 0.94f else 0.52f)
                isLight -> Color.White.copy(alpha = 0.85f)
                else -> Color.White.copy(alpha = 0.34f)
            }
            val rimBottom = accentColor.copy(
                alpha = when {
                    isFloatingChrome -> if (isLight) 0.52f else 0.50f
                    isLight -> 0.30f
                    else -> 0.28f
                }
            )
            UiEffectVisualSpec(
                containerColor = frostBase.copy(alpha = alpha),
                borderBrush = Brush.linearGradient(listOf(rimTop, rimBottom)),
                borderWidth = when {
                    isFloatingChrome -> 2.dp
                    isBottomSheet -> 1.5.dp
                    else -> 1.25.dp
                }
            )
        }

        UiEffect.LiquidGlass -> {
            val liquidBase = lerp(baseColor, accentColor, 0.06f)
            val alpha = when {
                isFloatingChrome && hasBackdrop -> if (isLight) 0.78f else 0.74f
                isFloatingChrome -> if (isLight) 0.88f else 0.84f
                isBottomSheet -> if (isLight) 0.72f else 0.66f
                hasBackdrop -> if (isLight) 0.48f else 0.42f
                else -> if (isLight) 0.76f else 0.70f
            }
            val rimStart = when {
                isFloatingChrome -> Color.White.copy(alpha = if (isLight) 0.98f else 0.76f)
                isLight -> Color.White.copy(alpha = 0.96f)
                else -> Color.White.copy(alpha = 0.62f)
            }
            val rimMid = accentColor.copy(
                alpha = when {
                    isFloatingChrome -> if (isLight) 0.62f else 0.64f
                    isLight -> 0.42f
                    else -> 0.46f
                }
            )
            val rimEnd = when {
                isFloatingChrome -> Color.White.copy(alpha = if (isLight) 0.70f else 0.44f)
                isLight -> Color.White.copy(alpha = 0.55f)
                else -> Color.White.copy(alpha = 0.24f)
            }
            UiEffectVisualSpec(
                containerColor = liquidBase.copy(alpha = alpha),
                borderBrush = Brush.linearGradient(listOf(rimStart, rimMid, rimEnd)),
                borderWidth = when {
                    isFloatingChrome -> 2.25.dp
                    isBottomSheet -> 1.75.dp
                    else -> 1.5.dp
                }
            )
        }

        UiEffect.AmbientGlow -> {
            val glowSurface = lerp(baseColor, accentColor, if (isLight) 0.09f else 0.13f)
            val rimBrush = Brush.linearGradient(
                listOf(
                    accentColor.copy(
                        alpha = when {
                            isFloatingChrome -> 0.90f
                            isBottomSheet -> 0.82f
                            else -> 0.70f
                        }
                    ),
                    lerp(accentColor, Color.White, 0.35f).copy(alpha = if (isFloatingChrome) 0.60f else 0.45f),
                    accentColor.copy(alpha = if (isFloatingChrome) 0.45f else 0.28f)
                )
            )
            UiEffectVisualSpec(
                containerColor = glowSurface,
                borderBrush = rimBrush,
                borderWidth = when {
                    isFloatingChrome -> 2.25.dp
                    isBottomSheet -> 2.dp
                    else -> 1.25.dp
                }
            )
        }

        UiEffect.SoftDepth -> {
            val sculptedBase = lerp(
                baseColor,
                if (isLight) Color.White else accentColor,
                if (isLight) 0.06f else 0.05f
            )
            val topLight = when {
                isFloatingChrome -> Color.White.copy(alpha = if (isLight) 0.96f else 0.30f)
                isLight -> Color.White.copy(alpha = 0.92f)
                else -> Color.White.copy(alpha = 0.16f)
            }
            val bottomShadow = when {
                isFloatingChrome -> Color.Black.copy(alpha = if (isLight) 0.28f else 0.75f)
                isLight -> Color.Black.copy(alpha = 0.16f)
                else -> Color.Black.copy(alpha = 0.60f)
            }
            UiEffectVisualSpec(
                containerColor = sculptedBase,
                borderBrush = Brush.linearGradient(listOf(topLight, bottomShadow)),
                borderWidth = when {
                    isFloatingChrome -> 2.25.dp
                    isBottomSheet -> 2.dp
                    else -> 1.5.dp
                }
            )
        }

        UiEffect.BrushedMetal -> {
            val metalBase = lerp(
                baseColor,
                if (isLight) Color(0xFFD8DEE6) else Color(0xFF23272E),
                if (isLight) 0.22f else 0.28f
            )
            val bezelLight = when {
                isFloatingChrome -> Color.White.copy(alpha = if (isLight) 0.94f else 0.48f)
                isLight -> Color.White.copy(alpha = 0.86f)
                else -> Color.White.copy(alpha = 0.32f)
            }
            val bezelMid = accentColor.copy(alpha = if (isFloatingChrome) 0.52f else 0.36f)
            val bezelDark = when {
                isFloatingChrome -> Color.Black.copy(alpha = if (isLight) 0.32f else 0.68f)
                isLight -> Color.Black.copy(alpha = 0.20f)
                else -> Color.Black.copy(alpha = 0.55f)
            }
            UiEffectVisualSpec(
                containerColor = metalBase,
                borderBrush = Brush.linearGradient(listOf(bezelLight, bezelMid, bezelDark)),
                borderWidth = when {
                    isFloatingChrome -> 2.dp
                    isBottomSheet -> 1.75.dp
                    else -> 1.25.dp
                }
            )
        }
    }
}

/**
 * Draws the effect-specific surface sheen, glow, neumorphic bevel, or brushed-metal micro-grain
 * on top of a surface background.
 */
fun Modifier.uiEffectSurfaceOverlay(
    effect: UiEffect,
    baseColor: Color,
    accentColor: Color,
    isBottomSheet: Boolean = false
): Modifier {
    if (effect == UiEffect.None) return this
    val isLight = baseColor.luminance() > 0.5f
    return this.drawWithCache {
        val sheenBrush: Brush? = when (effect) {
            UiEffect.FrostedGlass -> Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isLight) 0.28f else 0.11f),
                    Color.Transparent,
                    accentColor.copy(alpha = if (isLight) 0.05f else 0.08f)
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )

            UiEffect.LiquidGlass -> Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isLight) 0.42f else 0.22f),
                    Color.White.copy(alpha = if (isLight) 0.10f else 0.04f),
                    Color.Transparent,
                    accentColor.copy(alpha = 0.10f)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width * 0.85f, size.height)
            )

            UiEffect.AmbientGlow -> Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = if (isBottomSheet) 0.20f else 0.22f),
                    accentColor.copy(alpha = 0.06f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.2f, size.height * 0.15f),
                radius = (size.maxDimension * 0.95f).coerceAtLeast(1f)
            )

            UiEffect.SoftDepth -> Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isLight) 0.34f else 0.08f),
                    Color.Transparent,
                    Color.Black.copy(alpha = if (isLight) 0.07f else 0.24f)
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )

            UiEffect.BrushedMetal -> Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isLight) 0.34f else 0.14f),
                    Color.Transparent,
                    Color.White.copy(alpha = if (isLight) 0.22f else 0.10f),
                    Color.Black.copy(alpha = if (isLight) 0.06f else 0.22f),
                    Color.White.copy(alpha = if (isLight) 0.18f else 0.08f)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height * 0.7f)
            )

            UiEffect.None -> null
        }

        val grainColorLight = Color.White.copy(alpha = if (isLight) 0.12f else 0.045f)
        val grainColorDark = Color.Black.copy(alpha = if (isLight) 0.045f else 0.09f)

        onDrawBehind {
            if (sheenBrush != null) {
                drawRect(brush = sheenBrush)
            }
            if (effect == UiEffect.BrushedMetal && size.height > 4f) {
                val stepPx = 3.dp.toPx().coerceAtLeast(2f)
                var y = 0f
                var toggle = false
                while (y < size.height) {
                    drawLine(
                        color = if (toggle) grainColorLight else grainColorDark,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    y += stepPx
                    toggle = !toggle
                }
            }
        }
    }
}

/**
 * Draws an outer halo/shadow behind a surface for [UiEffect.AmbientGlow] and [UiEffect.SoftDepth].
 */
fun Modifier.uiEffectOuterAura(
    effect: UiEffect,
    baseColor: Color,
    accentColor: Color,
    cornerRadius: Dp = 24.dp,
    spread: Dp = 10.dp
): Modifier {
    if (effect != UiEffect.AmbientGlow && effect != UiEffect.SoftDepth) return this
    val isLight = baseColor.luminance() > 0.5f
    return this.drawBehind {
        val spreadPx = spread.toPx()
        when (effect) {
            UiEffect.AmbientGlow -> {
                val glowRadius = (size.maxDimension * 0.65f + spreadPx).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.34f),
                            accentColor.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = Offset(size.width / 2f, size.height / 2f)
                )
            }

            UiEffect.SoftDepth -> {
                val offsetPx = (spreadPx * 0.45f).coerceAtLeast(3f)
                val cr = CornerRadius(
                    min(cornerRadius.toPx(), size.minDimension / 2f)
                )
                drawRoundRect(
                    color = if (isLight) Color.White.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.08f),
                    topLeft = Offset(-offsetPx, -offsetPx),
                    size = size,
                    cornerRadius = cr
                )
                drawRoundRect(
                    color = if (isLight) Color.Black.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.52f),
                    topLeft = Offset(offsetPx, offsetPx),
                    size = size,
                    cornerRadius = cr
                )
            }
        }
    }
}

/**
 * Renders the blurred/refracted backdrop slice from [backdropState] behind the decorated composable.
 */
@Composable
private fun BackdropBlurLayer(
    backdropState: UiEffectBackdropState,
    shape: Shape,
    cornerRadiusHintDp: Dp,
    targetPositionInRoot: Offset,
    targetSize: IntSize,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val blurPx = with(density) { backdropState.effect.backdropBlurRadiusDp.dp.toPx() }
    val cornerPx = with(density) { cornerRadiusHintDp.toPx() }
    val renderEffect = remember(backdropState.effect, blurPx, targetSize, cornerPx) {
        createBackdropRenderEffect(
            effect = backdropState.effect,
            blurRadiusPx = blurPx,
            widthPx = targetSize.width.toFloat(),
            heightPx = targetSize.height.toFloat(),
            cornerRadiusPx = cornerPx
        )
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                this.clip = true
                this.shape = shape
                this.renderEffect = renderEffect
            }
            .drawBehind {
                val layer = backdropState.sourceLayer
                if (!layer.isReleased && layer.size.width > 0 && layer.size.height > 0) {
                    val dx = backdropState.sourcePositionInRoot.x - targetPositionInRoot.x
                    val dy = backdropState.sourcePositionInRoot.y - targetPositionInRoot.y
                    translate(left = dx, top = dy) {
                        drawLayer(layer)
                    }
                }
            }
    )
}

/**
 * Circular floating action button styled to match the floating navigation bar chrome
 * (`FloatingBottomNavigationBar` / `FloatingNavigationRail`) across [UiEffect.None] and all
 * experimental [UiEffect] modes.
 */
@Composable
fun UiEffectFloatingButton(
    onClick: () -> Unit,
    primaryColor: Color,
    surfaceColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    shadowElevation: Dp = 3.dp,
    useBackdrop: Boolean = true,
    effect: UiEffect = LocalUiEffect.current,
    content: @Composable () -> Unit
) {
    val containerBase = if (effect.isEnabled) {
        lerp(surfaceColor, primaryColor, 0.10f)
    } else {
        lerp(surfaceColor, primaryColor, 0.14f)
    }

    UiEffectSurface(
        shape = CircleShape,
        baseColor = containerBase,
        accentColor = primaryColor,
        defaultBorder = BorderStroke(1.dp, primaryColor.copy(alpha = 0.20f)),
        shadowElevation = shadowElevation,
        cornerRadiusHintDp = size / 2,
        useBackdrop = useBackdrop,
        effect = effect,
        onClick = onClick,
        modifier = modifier
            .size(size)
            .semantics { role = Role.Button }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            CompositionLocalProvider(LocalContentColor provides primaryColor) {
                content()
            }
        }
    }
}

/**
 * Styled surface container supporting all experimental [UiEffect] modes (including optional
 * real-time Compose backdrop blur when [useBackdrop] is true and a [LocalUiEffectBackdrop] is
 * provided). Falls back to an exact standard Material 3 [Surface] when [UiEffect.None] is active.
 */
@Composable
fun UiEffectSurface(
    shape: Shape,
    baseColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
    defaultBorder: BorderStroke? = null,
    shadowElevation: Dp = 0.dp,
    cornerRadiusHintDp: Dp = 20.dp,
    useBackdrop: Boolean = false,
    isBottomSheet: Boolean = false,
    isAccentFilled: Boolean = false,
    isFloatingChrome: Boolean = false,
    effect: UiEffect = LocalUiEffect.current,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    if (effect == UiEffect.None) {
        if (onClick != null) {
            Surface(
                onClick = onClick,
                shape = shape,
                color = baseColor,
                border = defaultBorder,
                shadowElevation = shadowElevation,
                tonalElevation = 0.dp,
                modifier = modifier
            ) {
                Box(propagateMinConstraints = true, content = content)
            }
        } else {
            Surface(
                shape = shape,
                color = baseColor,
                border = defaultBorder,
                shadowElevation = shadowElevation,
                tonalElevation = 0.dp,
                modifier = modifier
            ) {
                Box(propagateMinConstraints = true, content = content)
            }
        }
        return
    }

    val backdropState = if (useBackdrop) LocalUiEffectBackdrop.current else null
    val hasBackdrop = backdropState != null && backdropState.isActive
    var targetPositionInRoot by remember { mutableStateOf(Offset.Zero) }
    var targetSize by remember { mutableStateOf(IntSize.Zero) }

    val spec = remember(effect, baseColor, accentColor, hasBackdrop, isBottomSheet, isAccentFilled, isFloatingChrome) {
        resolveSurfaceVisualSpec(
            effect = effect,
            baseColor = baseColor,
            accentColor = accentColor,
            hasBackdrop = hasBackdrop,
            isBottomSheet = isBottomSheet,
            isAccentFilled = isAccentFilled,
            isFloatingChrome = isFloatingChrome
        )
    }

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = LocalIndication.current,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        propagateMinConstraints = true,
        modifier = modifier
            .then(
                if (!isBottomSheet && (effect == UiEffect.AmbientGlow || effect == UiEffect.SoftDepth)) {
                    Modifier.uiEffectOuterAura(
                        effect = effect,
                        baseColor = baseColor,
                        accentColor = accentColor,
                        cornerRadius = cornerRadiusHintDp,
                        spread = 6.dp
                    )
                } else {
                    Modifier
                }
            )
            .then(
                if (shadowElevation > 0.dp && effect != UiEffect.SoftDepth) {
                    Modifier.shadow(
                        elevation = shadowElevation,
                        shape = shape,
                        ambientColor = if (effect == UiEffect.AmbientGlow) accentColor else Color.Black,
                        spotColor = if (effect == UiEffect.AmbientGlow) accentColor else Color.Black
                    )
                } else {
                    Modifier
                }
            )
            .onGloballyPositioned { coords ->
                if (hasBackdrop) {
                    targetPositionInRoot = coords.positionInRoot()
                    targetSize = coords.size
                }
            }
            .clip(shape)
            .then(clickModifier)
    ) {
        if (backdropState != null && backdropState.isActive) {
            BackdropBlurLayer(
                backdropState = backdropState,
                shape = shape,
                cornerRadiusHintDp = cornerRadiusHintDp,
                targetPositionInRoot = targetPositionInRoot,
                targetSize = targetSize,
                modifier = Modifier.matchParentSize()
            )
        }

        Box(
            propagateMinConstraints = true,
            modifier = Modifier
                .background(spec.containerColor, shape)
                .uiEffectSurfaceOverlay(
                    effect = effect,
                    baseColor = baseColor,
                    accentColor = accentColor,
                    isBottomSheet = isBottomSheet
                )
                .then(
                    if (spec.borderBrush != null) {
                        Modifier.border(
                            width = spec.borderWidth,
                            brush = spec.borderBrush,
                            shape = shape
                        )
                    } else if (defaultBorder != null) {
                        Modifier.border(defaultBorder, shape)
                    } else {
                        Modifier
                    }
                ),
            content = content
        )
    }
}

/**
 * Builds [ModalBottomSheetProperties] whose status bar and navigation bar icon appearance matches
 * the host Activity's current system bar appearance so opening a Compose `ModalBottomSheet`
 * never flips status bar colors.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberHostModalBottomSheetProperties(
    securePolicy: SecureFlagPolicy = SecureFlagPolicy.Inherit,
    shouldDismissOnBackPress: Boolean = true,
    shouldDismissOnClickOutside: Boolean = true
): ModalBottomSheetProperties {
    if (LocalInspectionMode.current) {
        return remember(securePolicy, shouldDismissOnBackPress, shouldDismissOnClickOutside) {
            ModalBottomSheetProperties(
                securePolicy = securePolicy,
                shouldDismissOnBackPress = shouldDismissOnBackPress,
                shouldDismissOnClickOutside = shouldDismissOnClickOutside
            )
        }
    }

    val context = LocalContext.current
    val fallbackLight = !isSystemInDarkTheme()
    val hostActivity = remember(context) { context.findActivity() }
    val hostBarAppearance = resolveHostSystemBarAppearance(
        hostActivity = hostActivity,
        fallbackLight = fallbackLight
    )
    val isLightStatusBars = hostBarAppearance.first
    val isLightNavigationBars = hostBarAppearance.second

    return remember(
        isLightStatusBars,
        isLightNavigationBars,
        securePolicy,
        shouldDismissOnBackPress,
        shouldDismissOnClickOutside
    ) {
        ModalBottomSheetProperties(
            isAppearanceLightStatusBars = isLightStatusBars,
            isAppearanceLightNavigationBars = isLightNavigationBars,
            securePolicy = securePolicy,
            shouldDismissOnBackPress = shouldDismissOnBackPress,
            shouldDismissOnClickOutside = shouldDismissOnClickOutside
        )
    }
}

/**
 * Syncs a dialog / bottom sheet window's status and navigation bar appearance with the host
 * Activity so opening a dialog or bottom sheet never alters the system bar colors.
 */
@Composable
fun SyncDialogSystemBarsEffect() {
    if (LocalInspectionMode.current) return
    val view = LocalView.current
    val context = LocalContext.current
    val hostActivity = remember(context) { context.findActivity() }

    SideEffect {
        val dialogWindow = findDialogWindow(view) ?: return@SideEffect
        syncDialogWindowWithHostActivity(dialogWindow, hostActivity)
    }
}

/**
 * Applies hardware window behind-blur on dialog / bottom sheet windows (both Compose
 * `ModalBottomSheet` via [DialogWindowProvider] and Fragment `BottomSheetDialogFragment`
 * via [FragmentManager.findFragment]) when a blur [UiEffect] is active.
 */
@Composable
fun ApplyDialogWindowUiEffect(effect: UiEffect = LocalUiEffect.current) {
    if (LocalInspectionMode.current) return
    SyncDialogSystemBarsEffect()
    val view = LocalView.current
    val density = LocalDensity.current
    val blurRadiusPx = with(density) { effect.windowBlurRadiusDp.dp.toPx() }.toInt()

    DisposableEffect(view, effect, blurRadiusPx) {
        val window = findDialogWindow(view)
        if (window != null) {
            applyWindowBlurEffect(window, effect, blurRadiusPx)
        }
        onDispose {
            if (window != null && effect.usesBackdropBlur) {
                applyWindowBlurEffect(window, UiEffect.None, 0)
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun resolveHostSystemBarAppearance(
    hostActivity: Activity?,
    fallbackLight: Boolean
): Pair<Boolean, Boolean> {
    if (hostActivity is AbsThemeActivity) {
        return hostActivity.isLightStatusBarAppearance to hostActivity.isLightNavigationBarAppearance
    }
    val hostWindow = hostActivity?.window ?: return fallbackLight to fallbackLight
    val hostController = WindowCompat.getInsetsController(hostWindow, hostWindow.decorView)
    return hostController.isAppearanceLightStatusBars to hostController.isAppearanceLightNavigationBars
}

private fun syncDialogWindowWithHostActivity(dialogWindow: Window, hostActivity: Activity?) {
    if (hostActivity is AbsThemeActivity) {
        hostActivity.syncDialogWindowSystemBars(dialogWindow)
        return
    }
    val hostWindow = hostActivity?.window ?: return
    val hostController = WindowCompat.getInsetsController(hostWindow, hostWindow.decorView)
    val dialogController = WindowCompat.getInsetsController(dialogWindow, dialogWindow.decorView)
    val lightStatus = hostController.isAppearanceLightStatusBars
    val lightNav = hostController.isAppearanceLightNavigationBars
    if (dialogController.isAppearanceLightStatusBars != lightStatus) {
        dialogController.isAppearanceLightStatusBars = lightStatus
    }
    if (dialogController.isAppearanceLightNavigationBars != lightNav) {
        dialogController.isAppearanceLightNavigationBars = lightNav
    }
    if (dialogWindow.isNavigationBarContrastEnforced) {
        dialogWindow.isNavigationBarContrastEnforced = false
    }
}

private fun findDialogWindow(view: View): Window? {
    var parent = view.parent
    while (parent != null) {
        if (parent is DialogWindowProvider) {
            return parent.window
        }
        parent = (parent as? View)?.parent
    }
    return runCatching {
        (FragmentManager.findFragment<Fragment>(view) as? DialogFragment)?.dialog?.window
    }.getOrNull()
}

private fun applyWindowBlurEffect(window: Window, effect: UiEffect, blurRadiusPx: Int) {
    runCatching {
        if (effect.usesBackdropBlur && blurRadiusPx > 0) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.apply {
                blurBehindRadius = blurRadiusPx
                dimAmount = if (effect == UiEffect.LiquidGlass) 0.22f else 0.30f
            }
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.apply {
                blurBehindRadius = 0
                dimAmount = 0.5f
            }
        }
    }
}
