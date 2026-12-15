package com.ttop.audiodeck.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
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
import com.ttop.audiodeck.ui.component.base.AbsThemeActivity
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

/**
 * Builds a cohesive Material 3 [ColorScheme] for Custom and Album Art themes so surface container
 * tokens (`surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`, etc.) derive from
 * the active surface instead of falling back to Material 3's default light white or dark gray palettes.
 */
internal object ThemedColorSchemeFactory {
    fun build(
        surface: Color,
        primary: Color,
        highlight: Color,
        isLightSurface: Boolean
    ): ColorScheme {
        val surfaceVariant = lerp(surface, primary, 0.08f)
        val onSurfaceVariant = primary.copy(alpha = 0.78f)
        val surfaceContainerLowest = surface
        val surfaceContainerLow = surface
        val surfaceContainer = lerp(surface, primary, 0.05f)
        val surfaceContainerHigh = lerp(surface, primary, 0.09f)
        val surfaceContainerHighest = lerp(surface, primary, 0.13f)

        return if (isLightSurface) {
            lightColorScheme(
                primary = primary,
                onPrimary = surface,
                surface = surface,
                onSurface = primary,
                surfaceVariant = surfaceVariant,
                onSurfaceVariant = onSurfaceVariant,
                surfaceContainerLowest = surfaceContainerLowest,
                surfaceContainerLow = surfaceContainerLow,
                surfaceContainer = surfaceContainer,
                surfaceContainerHigh = surfaceContainerHigh,
                surfaceContainerHighest = surfaceContainerHighest,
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
                surfaceVariant = surfaceVariant,
                onSurfaceVariant = onSurfaceVariant,
                surfaceContainerLowest = surfaceContainerLowest,
                surfaceContainerLow = surfaceContainerLow,
                surfaceContainer = surfaceContainer,
                surfaceContainerHigh = surfaceContainerHigh,
                surfaceContainerHighest = surfaceContainerHighest,
                background = surface,
                onBackground = primary,
                secondaryContainer = highlight,
                onSecondaryContainer = primary
            )
        }
    }
}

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

        ThemedColorSchemeFactory.build(
            surface = Color(surfaceInt),
            primary = Color(primaryInt),
            highlight = Color(highlightInt),
            isLightSurface = surfaceInt.isColorLight
        )
    }

    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val playerViewModel: PlayerViewModel? = remember(activity) {
        activity?.let { fragmentActivity ->
            runCatching {
                ViewModelProvider(fragmentActivity)[PlayerViewModel::class.java]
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

            ThemedColorSchemeFactory.build(
                surface = Color(surfaceInt),
                primary = Color(primaryInt),
                highlight = Color(highlightInt),
                isLightSurface = surfaceInt.isColorLight
            )
        } else {
            if (darkFallback) darkScheme else lightScheme
        }
    }

    val resolvedColorScheme = when (generalTheme) {
        GeneralTheme.MD3 -> {
            if (darkFallback) md3DarkScheme else md3LightScheme
        }
        GeneralTheme.CUSTOM -> customColorScheme
        GeneralTheme.ALBUM_ART -> albumArtColorScheme
        else -> {
            if (darkFallback) darkScheme else lightScheme
        }
    }

    val view = LocalView.current
    val surfaceArgb = resolvedColorScheme.surface.toArgb()
    LaunchedEffect(activity, view, surfaceArgb) {
        val themeActivity = activity as? AbsThemeActivity ?: return@LaunchedEffect
        if (view.rootView === themeActivity.window?.decorView) {
            themeActivity.applyAppThemeSystemBars(surfaceArgb)
        }
    }

    CompositionLocalProvider(LocalUiEffect provides activeUiEffect) {
        MaterialTheme(
            typography = if (!isLimitedExperience && isCustomFont) customTypography else defaultTypography,
            colorScheme = resolvedColorScheme,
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
