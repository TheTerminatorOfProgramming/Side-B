package com.ttop.audiodeck.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.ttop.audiodeck.App
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences

private val lightScheme = lightColorScheme(
    primary = Color(App.appContext.primaryColor()),
    onPrimary = Color(App.appContext.surfaceColor()),
    surface = Color(App.appContext.surfaceColor()),
    onBackground = Color.Black
)

private val darkScheme = darkColorScheme(
    primary = Color(App.appContext.primaryColor()),
    onPrimary = Color(App.appContext.surfaceColor()),
    surface = Color(App.appContext.surfaceColor()),
    onBackground = Color.Black
)

private val md3DarkScheme = darkColorScheme(
    primary = Color(App.appContext.primaryColor()),
    onPrimary = Color(App.appContext.surfaceColor()),
    surface = Color(App.appContext.surfaceColor()),
    onBackground = Color.Black
)

private val md3LightScheme = lightColorScheme(
    primary = Color(App.appContext.primaryColor()),
    onPrimary = Color(App.appContext.surfaceColor()),
    surface = Color(App.appContext.surfaceColor()),
    onBackground = Color.Black
)

@Composable
fun AudioDeckTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = Preferences.generalTheme == GeneralTheme.MD3,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor -> if (darkTheme) md3DarkScheme else md3LightScheme
        darkTheme -> darkScheme
        else -> lightScheme
    }

    if (Preferences.isCustomFont) {
        MaterialTheme(
            typography = customTypography,
            colorScheme = colorScheme,
            content = content
        )
    } else {
        MaterialTheme(
            typography = defaultTypography,
            colorScheme = colorScheme,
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