/*
 * Copyright (c) 2025 Christians Martínez Alvarado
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

package com.ttop.audiodeck.ui.screen.about

import android.annotation.SuppressLint
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.remote.about.TelegramLink
import com.ttop.audiodeck.extensions.EXTRA_IS_ONBOARD_RERUN
import com.ttop.audiodeck.extensions.openUrl
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.ui.component.compose.ActionButton
import com.ttop.audiodeck.ui.component.compose.ShuffleBottomSheetDialogSurface
import com.ttop.audiodeck.ui.screen.onboard.OnboardActivity
import org.koin.androidx.compose.koinViewModel

private const val AUTHOR_GITHUB_URL = "https://www.github.com/TheTerminatorOfProgramming"
private const val AUTHOR_WEB_ABOUT_URL = "https://theterminatorofprogramming.github.io/about.html"
private const val GITHUB_URL = "$AUTHOR_GITHUB_URL/AudioDeck"
const val ISSUE_TRACKER_LINK = "$GITHUB_URL/issues"

@Composable
fun AboutScreen(
    viewModel: AboutViewModel = koinViewModel()
) {
    val context = LocalContext.current
    val telegramLinks by viewModel.telegramLinks.collectAsStateWithLifecycle()

    ShuffleBottomSheetDialogSurface {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            AboutHeader(
                version = viewModel.appVersion,
                installDate = viewModel.getInstallDate(context),
                telegramLinks = telegramLinks,
                onGitHubClick = {
                    context.openUrl(AUTHOR_GITHUB_URL)
                },
                onAuthorClick = {
                    context.openUrl(AUTHOR_WEB_ABOUT_URL)
                },
                onOnboardClick = {
                    context.startActivity(
                        Intent(context, OnboardActivity::class.java)
                            .putExtra(EXTRA_IS_ONBOARD_RERUN, true)
                    )
                },
                onTelegramLinkClick = { link ->
                    context.openUrl(link.url, forceExternal = true)
                }
            )
        }
    }
}

@SuppressLint("LocalContextGetResourceValueCall")
@Composable
fun AboutHeader(
    version: String,
    installDate: String,
    telegramLinks: List<TelegramLink> = emptyList(),
    onGitHubClick: () -> Unit = {},
    onAuthorClick: () -> Unit = {},
    onOnboardClick: () -> Unit = {},
    onTelegramLinkClick: (TelegramLink) -> Unit = {}
) {
    val context = LocalContext.current
    val composeColor1 = Color(context.primaryColor())

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 8.dp, start = 16.dp, end = 16.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.icon_web),
                tint = composeColor1,
                contentDescription = null,
                modifier = Modifier.size(80.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.app_name_short),
                color = composeColor1,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            val statusText = when {
                BuildConfig.BUILD_TYPE.equals("beta", ignoreCase = true) -> {
                    stringResource(R.string.unofficial)
                }
                BuildConfig.BUILD_TYPE.equals("release", ignoreCase = true) ||
                    BuildConfig.BUILD_TYPE.equals("githubRelease", ignoreCase = true) ||
                    BuildConfig.BUILD_TYPE.equals("playRelease", ignoreCase = true) -> {
                    stringResource(R.string.official)
                }
                else -> null
            }

            statusText?.let { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = composeColor1,
                    maxLines = 1
                )
            }

            Text(
                text = version,
                style = MaterialTheme.typography.bodyMedium,
                color = composeColor1,
                maxLines = 1
            )
            Text(
                text = installDate,
                style = MaterialTheme.typography.bodyMedium,
                color = composeColor1,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.generative_ai),
                color = composeColor1,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            ActionButton(
                icon = R.drawable.ic_github_circle_24dp,
                label = stringResource(R.string.view_profile_on_github),
                modifier = Modifier.weight(1f),
                onClick = onGitHubClick,
                context = context,
                enabled = true
            )

            ActionButton(
                icon = R.drawable.ic_settings_applications_24dp,
                label = stringResource(R.string.onboard),
                modifier = Modifier.weight(1f),
                onClick = onOnboardClick,
                context = context,
                enabled = true
            )

            ActionButton(
                icon = R.drawable.ic_person_24dp,
                label = stringResource(R.string.ttop),
                modifier = Modifier.weight(1f),
                onClick = onAuthorClick,
                context = context,
                enabled = true
            )
        }

        AnimatedVisibility(
            visible = telegramLinks.isNotEmpty(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            AboutTelegramLinksSection(
                links = telegramLinks,
                accentColor = composeColor1,
                onLinkClick = onTelegramLinkClick
            )
        }
    }
}

@Composable
private fun AboutTelegramLinksSection(
    links: List<TelegramLink>,
    accentColor: Color,
    onLinkClick: (TelegramLink) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp)
    ) {
        HorizontalDivider(
            color = accentColor.copy(alpha = 0.16f),
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Text(
            text = stringResource(R.string.about_telegram_section_title),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = accentColor.copy(alpha = 0.85f),
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        links.forEach { link ->
            Surface(
                onClick = { onLinkClick(link) },
                shape = RoundedCornerShape(14.dp),
                color = accentColor.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.20f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_telegram_24dp),
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = link.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!link.subtitle.isNullOrBlank()) {
                            Text(
                                text = link.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = accentColor.copy(alpha = 0.78f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        painter = painterResource(id = R.drawable.ic_open_in_new_24dp),
                        contentDescription = null,
                        tint = accentColor.copy(alpha = 0.75f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
