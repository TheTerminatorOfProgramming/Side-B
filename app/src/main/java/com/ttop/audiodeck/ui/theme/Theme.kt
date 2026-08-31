package com.ttop.audiodeck.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.fromColorLong
import androidx.compose.ui.res.colorResource
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceManager
import com.ttop.audiodeck.App
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.extensions.observeKeyAsState
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.util.GENERAL_THEME
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.USE_CUSTOM_FONT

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

@Composable
fun AudioDeckTheme(
    content: @Composable () -> Unit
) {
    val preferences = remember { PreferenceManager.getDefaultSharedPreferences(App.appContext) }
    val generalTheme by preferences.observeKeyAsState(GENERAL_THEME, GeneralTheme.MD3)
    val googleFont by preferences.observeKeyAsState(USE_CUSTOM_FONT, false)

    MaterialTheme(
        typography = if (googleFont) customTypography else defaultTypography,
        colorScheme = when (generalTheme) {
            GeneralTheme.MD3 -> {
                if (isSystemInDarkTheme()) {
                    md3DarkScheme
                }else {
                    md3LightScheme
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