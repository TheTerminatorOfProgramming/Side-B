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
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.extensions.*
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.component.compose.ActionButton
import com.ttop.audiodeck.R
import com.ttop.audiodeck.ui.component.compose.ShuffleBottomSheetDialogSurface
import com.ttop.audiodeck.ui.screen.onboard.OnboardActivity
import com.ttop.audiodeck.util.Preferences
import org.koin.androidx.compose.koinViewModel

private const val AUTHOR_GITHUB_URL = "https://www.github.com/TheTerminatorOfProgramming"
private const val AUTHOR_WEB_ABOUT_URL = "https://theterminatorofprogramming.github.io/about.html"
private const val GITHUB_URL = "$AUTHOR_GITHUB_URL/AudioDeck"
const val ISSUE_TRACKER_LINK = "$GITHUB_URL/issues"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    viewModel: AboutViewModel = koinViewModel()
) {
    val context = LocalContext.current

    ShuffleBottomSheetDialogSurface {
        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {
            AboutHeader(
                version = viewModel.appVersion,
                installDate = viewModel.getInstallDate(LocalContext.current),
                onGitHubClick = {
                    context.openUrl(AUTHOR_GITHUB_URL)
                },
                onAuthorClick = {
                    context.openUrl(AUTHOR_WEB_ABOUT_URL)
                },
                onOnboardClick = {
                    context.startActivity(Intent(context, OnboardActivity::class.java))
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
    onGitHubClick: () -> Unit = {},
    onAuthorClick: () -> Unit = {},
    onOnboardClick: () -> Unit = {},
    onLicensesClick: () -> Unit = {}
) {
    val composeColor1 = Color(LocalContext.current.primaryColor())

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
                text = stringResource(R.string.app_name).take(9),
                color = composeColor1,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            when (BuildConfig.BUILD_TYPE) {
                "beta" -> {
                    Text(
                        text = stringResource(R.string.unofficial),
                        style = MaterialTheme.typography.bodySmall,
                        color = composeColor1,
                        maxLines = 1
                    )
                }

                "release" -> {
                    Text(
                        text = stringResource(R.string.official),
                        style = MaterialTheme.typography.bodySmall,
                        color = composeColor1,
                        maxLines = 1
                    )
                }
            }
            Text(
                text = version,
                style = MaterialTheme.typography.bodySmall,
                color = composeColor1,
                maxLines = 1
            )
            Text(
                text = installDate,
                style = MaterialTheme.typography.bodySmall,
                color = composeColor1,
                maxLines = 1
            )
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            ActionButton(
                icon = R.drawable.ic_github_circle_24dp,
                label = stringResource(R.string.view_profile_on_github),
                modifier = Modifier.weight(1f),
                onClick = onGitHubClick,
                context = LocalContext.current,
                enabled = true
            )

            ActionButton(
                icon = R.drawable.ic_settings_applications_24dp,
                label = stringResource(R.string.onboard),
                modifier = Modifier.weight(1f),
                onClick = onOnboardClick,
                context = LocalContext.current,
                enabled = true
            )

            ActionButton(
                icon = R.drawable.ic_person_24dp,
                label = stringResource(R.string.ttop),
                modifier = Modifier.weight(1f),
                onClick = onAuthorClick,
                context = LocalContext.current,
                enabled = true
            )
        }
    }
}
