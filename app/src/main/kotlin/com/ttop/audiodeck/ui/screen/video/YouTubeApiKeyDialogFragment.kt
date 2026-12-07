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

package com.ttop.audiodeck.ui.screen.video

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.data.repository.MusicVideoRepository
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.component.compose.BottomSheetDialogSurface
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

class YouTubeApiKeyDialogFragment : BottomSheetDialogFragment() {

    private val musicVideoRepository: MusicVideoRepository by inject()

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
                    val scheme = remember { PlayerColorScheme.themeColorScheme(context) }
                    val primaryColor = Color(context.primaryColor())
                    val surfaceColor = Color(context.surfaceColor())
                    var apiKeyText by rememberSaveable { mutableStateOf(Preferences.youtubeApiKey) }
                    val coroutineScope = rememberCoroutineScope()

                    BottomSheetDialogSurface(
                        playerColorScheme = scheme,
                        isFromPlayer = false,
                        title = {
                            Text(
                                text = stringResource(R.string.youtube_api_key_title),
                                color = primaryColor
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
                                text = if (BuildConfig.YOUTUBE_API_KEY.isNotBlank()) {
                                    stringResource(R.string.youtube_api_key_override_hint)
                                } else {
                                    stringResource(R.string.youtube_api_key_setup_summary)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = primaryColor.copy(alpha = 0.85f)
                            )

                            OutlinedTextField(
                                value = apiKeyText,
                                onValueChange = { apiKeyText = it },
                                label = { Text(stringResource(R.string.youtube_api_key_label)) },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_lock_24dp),
                                        contentDescription = null
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = primaryColor,
                                    unfocusedBorderColor = primaryColor.copy(alpha = 0.7f),
                                    focusedTextColor = primaryColor,
                                    unfocusedTextColor = primaryColor,
                                    focusedLabelColor = primaryColor,
                                    unfocusedLabelColor = primaryColor.copy(alpha = 0.8f),
                                    focusedPrefixColor = primaryColor,
                                    unfocusedPrefixColor = primaryColor,
                                    focusedSuffixColor = primaryColor,
                                    unfocusedSuffixColor = primaryColor,
                                    focusedLeadingIconColor = primaryColor,
                                    unfocusedLeadingIconColor = primaryColor,
                                    focusedTrailingIconColor = primaryColor,
                                    unfocusedTrailingIconColor = primaryColor,
                                    cursorColor = primaryColor,
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent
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
                                        Preferences.youtubeApiKey = apiKeyText.trim()
                                        context.showToast(R.string.youtube_api_key_saved)
                                        dismiss()
                                    },
                                    shape = MaterialTheme.shapes.extraLarge,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = primaryColor,
                                        contentColor = surfaceColor,
                                        disabledContainerColor = primaryColor.copy(alpha = 0.38f),
                                        disabledContentColor = surfaceColor.copy(alpha = 0.6f)
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.save_action),
                                        color = surfaceColor
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        view.performHapticFeedback()
                                        runCatching {
                                            context.startActivity(
                                                Intent(
                                                    Intent.ACTION_VIEW,
                                                    "https://console.cloud.google.com/apis/library/youtube.googleapis.com".toUri()
                                                )
                                            )
                                        }
                                    },
                                    shape = MaterialTheme.shapes.extraLarge,
                                    border = BorderStroke(1.5.dp, primaryColor),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = primaryColor
                                    )
                                ) {
                                    Text(
                                        text = stringResource(R.string.youtube_api_key_get_key),
                                        color = primaryColor
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(
                                    onClick = {
                                        view.performHapticFeedback()
                                        coroutineScope.launch {
                                            musicVideoRepository.clearCache()
                                            context.showToast(R.string.music_video_cache_cleared)
                                        }
                                    },
                                    colors = ButtonDefaults.textButtonColors(
                                        contentColor = primaryColor
                                    )
                                ) {
                                    Text(
                                        text = stringResource(R.string.music_video_clear_cache),
                                        color = primaryColor
                                    )
                                }
                                if (apiKeyText.isNotEmpty()) {
                                    TextButton(
                                        onClick = {
                                            view.performHapticFeedback()
                                            apiKeyText = ""
                                            Preferences.youtubeApiKey = ""
                                            context.showToast(R.string.youtube_api_key_cleared)
                                        },
                                        colors = ButtonDefaults.textButtonColors(
                                            contentColor = primaryColor
                                        )
                                    ) {
                                        Text(
                                            text = stringResource(R.string.clear_action),
                                            color = primaryColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
