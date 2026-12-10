/*
 * Copyright (c) 2026 Christians Martínez Alvarado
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

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.extensions.openUrl
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.component.compose.BottomSheetDialogSurface
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.Preferences

class DiscogsTokenDialogFragment : BottomSheetDialogFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                AudioDeckTheme {
                    val context = LocalContext.current
                    val view = LocalView.current
                    val primaryColor = MaterialTheme.colorScheme.primary
                    val surfaceColor = MaterialTheme.colorScheme.surface
                    val scheme = remember(primaryColor, surfaceColor) {
                        PlayerColorScheme(
                            mode = PlayerColorScheme.Mode.AppTheme,
                            appThemeToken = PlayerColorScheme.AppThemeToken.None,
                            blurToken = PlayerColorScheme.BlurToken.None,
                            shadowToken = PlayerColorScheme.ShadowToken.None,
                            surfaceColor = surfaceColor.toArgb(),
                            primaryColor = primaryColor.toArgb(),
                            toolbarColor = primaryColor.toArgb(),
                            playButtonColor = surfaceColor.toArgb()
                        )
                    }

                    var tokenText by remember { mutableStateOf(Preferences.discogsApiKey) }

                    BottomSheetDialogSurface(
                        playerColorScheme = scheme,
                        isFromPlayer = false,
                        title = {
                            Text(
                                text = stringResource(R.string.discogs_api_key_title),
                                color = primaryColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.discogs_authorize_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = primaryColor.copy(alpha = 0.85f)
                            )

                            Button(
                                onClick = {
                                    view.performHapticFeedback()
                                    context.openUrl(DISCOGS_DEVELOPERS_URL, forceExternal = true)
                                },
                                shape = MaterialTheme.shapes.extraLarge,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = primaryColor,
                                    contentColor = surfaceColor
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_open_in_new_24dp),
                                    contentDescription = null,
                                    tint = surfaceColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.discogs_authorize_button),
                                    color = surfaceColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            OutlinedTextField(
                                value = tokenText,
                                onValueChange = { tokenText = it },
                                label = { Text(stringResource(R.string.discogs_oauth_token_label)) },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_lock_24dp),
                                        contentDescription = null,
                                        tint = primaryColor
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = primaryColor,
                                    unfocusedBorderColor = primaryColor.copy(alpha = 0.7f),
                                    focusedTextColor = primaryColor,
                                    unfocusedTextColor = primaryColor,
                                    focusedLabelColor = primaryColor,
                                    unfocusedLabelColor = primaryColor.copy(alpha = 0.8f),
                                    cursorColor = primaryColor
                                ),
                                singleLine = true,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        view.performHapticFeedback()
                                        Preferences.discogsApiKey = tokenText.trim()
                                        context.showToast(R.string.discogs_api_key_saved)
                                        dismiss()
                                    },
                                    shape = MaterialTheme.shapes.extraLarge,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = primaryColor,
                                        contentColor = surfaceColor
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(text = stringResource(R.string.save_action), color = surfaceColor)
                                }

                                if (Preferences.discogsApiKey.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            view.performHapticFeedback()
                                            Preferences.discogsApiKey = ""
                                            tokenText = ""
                                            context.showToast(R.string.discogs_api_key_cleared)
                                            dismiss()
                                        },
                                        shape = MaterialTheme.shapes.extraLarge,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(text = stringResource(R.string.clear_action))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val TAG = "DiscogsTokenDialogFragment"
        private const val DISCOGS_DEVELOPERS_URL = "https://www.discogs.com/settings/developers"
    }
}
