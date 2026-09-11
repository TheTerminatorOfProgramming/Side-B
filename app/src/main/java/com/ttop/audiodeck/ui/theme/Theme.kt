package com.ttop.audiodeck.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceManager
import com.ttop.audiodeck.App
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.extensions.observeKeyAsState
import com.ttop.audiodeck.util.GENERAL_THEME
import com.ttop.audiodeck.util.GeneralTheme

private val lightScheme = lightColorScheme(
    primary = Color.Black,
    surface = Color.White
)

private val darkScheme = darkColorScheme(
    primary = Color.White,
    surface = Color.Black
)

private val md3DarkScheme = darkColorScheme(
    primary = Color(ContextCompat.getColor(App.appContext, android.R.color.system_accent1_200)),
    surface = Color(ContextCompat.getColor(App.appContext, android.R.color.system_accent2_800)),
)

private val md3LightScheme = lightColorScheme(
    primary = Color(ContextCompat.getColor(App.appContext, android.R.color.system_accent1_600)),
    surface = Color(ContextCompat.getColor(App.appContext, android.R.color.system_accent2_50)),
)

private val yellowBlueDarkScheme = darkColorScheme(
    primary = Color(0xFFcfbb59),
    surface = Color(0xFF0e326b),
)

private val yellowBlueScheme = lightColorScheme(
    primary = Color(0xFFE4D00A),
    surface = Color(0xFF4287f5),
)

private val greenPurpleDarkScheme = darkColorScheme(
    primary = Color(0xFF96C93C),
    surface = Color(0xFF301934),
)

private val greenPurpleLightScheme = lightColorScheme(
    primary = Color(0xFF7AAE3D),
    surface = Color(0xFF7554A3),
)

private val blueRedDarkScheme = darkColorScheme(
    primary = Color(0xFF4287f5),
    surface = Color(0xFF940000),
)

private val blueRedLightScheme = lightColorScheme(
    primary = Color(0xFF0e326b),
    surface = Color(0xFFE57373),
)

private val redBlackDarkScheme = darkColorScheme(
    primary = Color(0xFFE57373),
    surface = Color(0xFF000000),
)

private val redBlackLightScheme = lightColorScheme(
    primary = Color(0xFF940000),
    surface = Color(0xFFFFFFFF),
)

@Composable
fun AudioDeckTheme(
    content: @Composable () -> Unit
) {
    val preferences = remember { PreferenceManager.getDefaultSharedPreferences(App.appContext) }
    val generalTheme by preferences.observeKeyAsState(GENERAL_THEME, GeneralTheme.MD3)

    MaterialTheme(
        typography = defaultTypography, //if (googleFont) customTypography else defaultTypography,
        colorScheme = when (generalTheme) {
            GeneralTheme.MD3 -> {
                if (isSystemInDarkTheme()) {
                    md3DarkScheme
                }else {
                    md3LightScheme
                }
            }
            GeneralTheme.YELLOWBLUE -> {
                if (isSystemInDarkTheme()) {
                    yellowBlueDarkScheme
                }else {
                    yellowBlueScheme
                }
            }
            GeneralTheme.GREENPURPLE -> {
                if (isSystemInDarkTheme()) {
                    greenPurpleDarkScheme
                }else {
                    greenPurpleLightScheme
                }
            }
            GeneralTheme.BLUERED -> {
                if (isSystemInDarkTheme()) {
                    blueRedDarkScheme
                }else {
                    blueRedLightScheme
                }
            }
            GeneralTheme.REDBLACK -> {
                if (isSystemInDarkTheme()) {
                    redBlackDarkScheme
                }else {
                    redBlackLightScheme
                }
            }
            else -> {
                if (isSystemInDarkTheme()) {
                    darkScheme
                }else {
                    lightScheme
                }
            }
        },
        content = content
    )
}

@Composable
fun PlayerTheme(
    playerColorScheme: PlayerColorScheme,
    content: @Composable () -> Unit
) {
    val base = MaterialTheme.colorScheme

    val scheme = remember(playerColorScheme) {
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