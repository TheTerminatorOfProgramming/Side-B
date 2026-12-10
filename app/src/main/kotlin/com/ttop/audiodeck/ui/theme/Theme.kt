package com.ttop.audiodeck.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.preference.PreferenceManager
import com.ttop.audiodeck.App
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.core.model.theme.AppExperienceMode
import com.ttop.audiodeck.core.model.theme.CustomThemeColorOverlay
import com.ttop.audiodeck.core.model.theme.UiEffect
import com.ttop.audiodeck.extensions.observeKeyAsState
import com.ttop.audiodeck.extensions.resources.isColorLight
import com.ttop.audiodeck.extensions.resources.resolveHighlightColor
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.util.CUSTOM_HIGHLIGHT
import com.ttop.audiodeck.util.CUSTOM_PRIMARY
import com.ttop.audiodeck.util.CUSTOM_SURFACE
import com.ttop.audiodeck.util.ENABLE_EXPERIMENTAL
import com.ttop.audiodeck.util.EXPERIENCE_MODE
import com.ttop.audiodeck.util.GENERAL_THEME
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.UI_EFFECT
import com.ttop.audiodeck.util.USE_CUSTOM_FONT

val LocalUiEffect = staticCompositionLocalOf { UiEffect.None }

private val lightScheme = lightColorScheme(
    primary = Color(ContextCompat.getColor(App.appContext, android.R.color.black)),
    surface = Color(ContextCompat.getColor(App.appContext, android.R.color.white)),
)

private val darkScheme = darkColorScheme(
    primary = Color(ContextCompat.getColor(App.appContext, android.R.color.white)),
    surface = Color(ContextCompat.getColor(App.appContext, android.R.color.black)),
)

private val md3DarkScheme = darkColorScheme(
    primary = Color(ContextCompat.getColor(App.appContext, android.R.color.system_accent1_200)),
    surface = Color(ContextCompat.getColor(App.appContext, android.R.color.system_accent2_800)),
)

private val md3LightScheme = lightColorScheme(
    primary = Color(ContextCompat.getColor(App.appContext, android.R.color.system_accent1_600)),
    surface = Color(ContextCompat.getColor(App.appContext, android.R.color.system_accent2_50)),
)

private tailrec fun android.content.Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is android.content.ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

@Composable
fun AudioDeckTheme(
    content: @Composable () -> Unit
) {
    val preferences = remember { PreferenceManager.getDefaultSharedPreferences(App.appContext) }
    val generalTheme by preferences.observeKeyAsState(GENERAL_THEME, GeneralTheme.MD3)
    val experienceModeRaw by preferences.observeKeyAsState(EXPERIENCE_MODE, AppExperienceMode.Full.prefValue)
    val isLimitedExperience = remember(experienceModeRaw) {
        AppExperienceMode.fromPrefValue(experienceModeRaw).isLimited
    }
    val isCustomFont by preferences.observeKeyAsState(USE_CUSTOM_FONT, false)
    val customPrimaryRaw by preferences.observeKeyAsState(CUSTOM_PRIMARY, Preferences.customColorPrimary)
    val customSurfaceRaw by preferences.observeKeyAsState(CUSTOM_SURFACE, Preferences.customColorSurface)
    val customHighlightRaw by preferences.observeKeyAsState(CUSTOM_HIGHLIGHT, Preferences.customColorHighlight)
    val enableExperimental by preferences.observeKeyAsState(ENABLE_EXPERIMENTAL, false)
    val uiEffectRaw by preferences.observeKeyAsState(UI_EFFECT, UiEffect.None.prefValue)

    val activeUiEffect = remember(isLimitedExperience, enableExperimental, uiEffectRaw) {
        if (!isLimitedExperience && enableExperimental) UiEffect.fromPrefValue(uiEffectRaw) else UiEffect.None
    }

    val customColorScheme = remember(customPrimaryRaw, customSurfaceRaw, customHighlightRaw) {
        val primaryInt = CustomThemeColorOverlay.resolveStoredColor(App.appContext, customPrimaryRaw)
        val surfaceInt = CustomThemeColorOverlay.resolveStoredColor(App.appContext, customSurfaceRaw)
        val rawHighlightInt = CustomThemeColorOverlay.resolveStoredColor(App.appContext, customHighlightRaw)
        val highlightInt = resolveHighlightColor(
            surfaceColor = surfaceInt,
            candidateColor = rawHighlightInt,
            primaryTextColor = primaryInt
        )

        val primary = Color(primaryInt)
        val surface = Color(surfaceInt)
        val highlight = Color(highlightInt)

        if (surfaceInt.isColorLight) {
            lightColorScheme(
                primary = primary,
                onPrimary = surface,
                surface = surface,
                onSurface = primary,
                background = surface,
                onBackground = primary,
                secondaryContainer = highlight,
                onSecondaryContainer = primary
            )
        } else {
            darkColorScheme(
                primary = primary,
                onPrimary = surface,
                surface = surface,
                onSurface = primary,
                background = surface,
                onBackground = primary,
                secondaryContainer = highlight,
                onSecondaryContainer = primary
            )
        }
    }

    val context = LocalContext.current
    val playerViewModel: PlayerViewModel? = remember(context) {
        context.findFragmentActivity()?.let { activity ->
            runCatching {
                ViewModelProvider(activity)[PlayerViewModel::class.java]
            }.getOrNull()
        }
    }

    val albumArtPaletteState = playerViewModel?.miniPlayerPaletteFlow?.collectAsStateWithLifecycle()
    val albumArtPalette = albumArtPaletteState?.value ?: Preferences.lastCachedPalette

    val darkFallback = isSystemInDarkTheme()
    val albumArtColorScheme = remember(albumArtPalette, darkFallback) {
        if (albumArtPalette != null) {
            val surfaceInt = albumArtPalette.backgroundColor
            val primaryInt = albumArtPalette.primaryTextColor
            val highlightInt = resolveHighlightColor(
                surfaceColor = albumArtPalette.backgroundColor,
                candidateColor = albumArtPalette.primaryColor,
                primaryTextColor = albumArtPalette.primaryTextColor,
                secondaryTextColor = albumArtPalette.secondaryTextColor
            )

            val primary = Color(primaryInt)
            val surface = Color(surfaceInt)
            val highlight = Color(highlightInt)

            if (surfaceInt.isColorLight) {
                lightColorScheme(
                    primary = primary,
                    onPrimary = surface,
                    surface = surface,
                    onSurface = primary,
                    background = surface,
                    onBackground = primary,
                    secondaryContainer = highlight,
                    onSecondaryContainer = primary
                )
            } else {
                darkColorScheme(
                    primary = primary,
                    onPrimary = surface,
                    surface = surface,
                    onSurface = primary,
                    background = surface,
                    onBackground = primary,
                    secondaryContainer = highlight,
                    onSecondaryContainer = primary
                )
            }
        } else {
            if (darkFallback) darkScheme else lightScheme
        }
    }

    CompositionLocalProvider(LocalUiEffect provides activeUiEffect) {
        MaterialTheme(
            typography = if (!isLimitedExperience && isCustomFont) customTypography else defaultTypography,
            colorScheme = when (generalTheme) {
                GeneralTheme.MD3 -> {
                    if (isSystemInDarkTheme()) {
                        md3DarkScheme
                    } else {
                        md3LightScheme
                    }
                }
                GeneralTheme.CUSTOM -> customColorScheme
                GeneralTheme.ALBUM_ART -> albumArtColorScheme
                else -> {
                    if (isSystemInDarkTheme()) {
                        darkScheme
                    } else {
                        lightScheme
                    }
                }
            },
            content = content
        )
    }
}

@Composable
fun PlayerTheme(
    playerColorScheme: PlayerColorScheme,
    content: @Composable () -> Unit
) {
    val base = MaterialTheme.colorScheme

    val scheme = remember(playerColorScheme, base) {
        if (playerColorScheme.mode == PlayerColorScheme.Mode.AppTheme) {
            base
        } else {
            base.copy(
                surface = playerColorScheme.surface,
                primary = playerColorScheme.primary
            )
        }
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        content = content
    )
}
