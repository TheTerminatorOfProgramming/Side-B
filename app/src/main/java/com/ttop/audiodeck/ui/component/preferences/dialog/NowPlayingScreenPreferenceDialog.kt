/*
 * Copyright (c) 2024 Christians Martínez Alvarado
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

package com.ttop.audiodeck.ui.component.preferences.dialog

import android.app.Dialog
import android.os.Bundle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.core.model.player.PlayerColorSchemeMode
import com.ttop.audiodeck.core.model.player.PlayerTransition
import com.ttop.audiodeck.core.model.theme.NowPlayingScreen
import com.ttop.audiodeck.extensions.isLandscape
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.component.compose.BottomSheetDialogSurface
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.Preferences
import org.koin.compose.viewmodel.koinActivityViewModel

class NowPlayingScreenPreferenceDialog : BottomSheetDialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = ComposeView(requireContext()).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setContent {
                val playerViewModel: PlayerViewModel = koinActivityViewModel()
                val playerColorScheme by playerViewModel.colorSchemeFlow.collectAsState(
                    initial = PlayerColorScheme.themeColorScheme(LocalContext.current)
                )
                AudioDeckTheme {
                    BottomSheetDialogSurface(
                        playerColorScheme = playerColorScheme,
                        isFromPlayer = true
                    ) {
                        NowPlayingScreenPreferenceContent(
                            onDismiss = { dismiss() }
                        )
                    }
                }
            }
        }

        return BottomSheetDialog(requireContext(), theme).also {
            it.setContentView(view)
            it.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
    }
}

@Composable
private fun NowPlayingScreenPreferenceContent(
    playerViewModel: PlayerViewModel = koinActivityViewModel(),
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val screens = NowPlayingScreen.entries
    val initialPage = Preferences.nowPlayingScreen.ordinal.coerceIn(0, screens.lastIndex)
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { screens.size }
    )

    val playerColorScheme by playerViewModel.colorSchemeFlow.collectAsState(
        initial = PlayerColorScheme.themeColorScheme(LocalContext.current)
    )

    val customSchemesMap = remember { mutableStateMapOf<NowPlayingScreen, PlayerColorSchemeMode>() }
    val customTransitionsMap = remember { mutableStateMapOf<NowPlayingScreen, PlayerTransition>() }

    LaunchedEffect(pagerState.currentPage) {
        view.performHapticFeedback()
    }

    val currentScreen = screens[pagerState.currentPage]

    val supportedSchemes = currentScreen.supportedColorSchemes
    val supportedTransitions = currentScreen.supportedTransitions

    val selectedSchemeMode = customSchemesMap.getOrPut(currentScreen) {
        Preferences.getNowPlayingColorSchemeMode(currentScreen)
    }
    val selectedTransition = customTransitionsMap.getOrPut(currentScreen) {
        Preferences.getNowPlayingTransition(currentScreen)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(currentScreen.titleRes),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = playerColorScheme.primary,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (!context.resources.isTablet && context.resources.isLandscape) 150.dp else 280.dp),
            contentPadding = PaddingValues(horizontal = 32.dp),
            pageSpacing = 12.dp
        ) { page ->
            val screen = screens[page]
            val isLandscapePhone = !context.resources.isTablet && context.resources.isLandscape
            if (!isLandscapePhone) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = screen.drawableResId),
                        contentDescription = stringResource(screen.titleRes),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        Row(
            modifier = Modifier.align(Alignment.CenterHorizontally),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(screens.size) { index ->
                val isSelected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .size(if (isSelected) 10.dp else 6.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) playerColorScheme.primary
                            else playerColorScheme.primary.copy(alpha = 0.3f)
                        )
                )
            }
        }

        PreferenceScrollableSelector(
            items = supportedTransitions,
            selectedItem = selectedTransition,
            onItemSelected = { transition ->
                customTransitionsMap[currentScreen] = transition
            },
            getItemTitle = { stringResource(it.nameRes) },
            playerColorScheme = playerColorScheme,
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        PreferenceScrollableSelector(
            items = supportedSchemes,
            selectedItem = selectedSchemeMode,
            onItemSelected = { scheme ->
                customSchemesMap[currentScreen] = scheme
            },
            getItemTitle = { stringResource(it.titleRes) },
            getItemDescription = { stringResource(it.descriptionRes) },
            playerColorScheme = playerColorScheme,
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onDismiss,
                colors = ButtonColors(
                    containerColor = playerColorScheme.primary,
                    contentColor = playerColorScheme.surface,
                    disabledContainerColor = playerColorScheme.primary.copy(0.5f),
                    disabledContentColor = playerColorScheme.surface.copy(0.5f),
                )) {
                Text(
                    text = stringResource(android.R.string.cancel),
                    color = playerColorScheme.surface)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    val selectedScreen = screens[pagerState.currentPage]
                    customSchemesMap.forEach { (screen, scheme) ->
                        Preferences.setNowPlayingColorSchemeMode(screen, scheme)
                    }
                    customTransitionsMap.forEach { (screen, transition) ->
                        Preferences.setNowPlayingTransition(screen, transition)
                    }
                    Preferences.nowPlayingScreen = selectedScreen
                    Preferences.showLyricsOnCover = false
                    onDismiss()
                },
                colors = ButtonColors(
                    containerColor = playerColorScheme.primary,
                    contentColor = playerColorScheme.surface,
                    disabledContainerColor = playerColorScheme.primary.copy(0.5f),
                    disabledContentColor = playerColorScheme.surface.copy(0.5f),
                )
            ) {
                Text(
                    text = stringResource(android.R.string.ok),
                    fontWeight = FontWeight.Bold,
                    color = playerColorScheme.surface)
            }
        }
    }
}

@Composable
private fun <T> PreferenceScrollableSelector(
    items: List<T>,
    selectedItem: T,
    onItemSelected: (T) -> Unit,
    getItemTitle: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    playerColorScheme: PlayerColorScheme,
    getItemDescription: (@Composable (T) -> String?)? = null
) {
    val enabled = items.size > 1

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 0.dp)
    ) {
        items(items) { item ->
            val isSelected = item == selectedItem
            OutlinedCard(
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 0.dp,
                    color = if (isSelected) playerColorScheme.surface else Color.Transparent
                ),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) playerColorScheme.primary else playerColorScheme.primary.copy(alpha = 0.2f)
                ),
                onClick = { if (enabled) onItemSelected(item) },
                enabled = enabled
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = getItemTitle(item),
                        color = if (isSelected) playerColorScheme.surface else playerColorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                    getItemDescription?.invoke(item)?.let { desc ->
                        if (desc.isNotEmpty()) {
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelected) playerColorScheme.surface.copy(alpha = 0.8f) else playerColorScheme.primary.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }
    }
}
