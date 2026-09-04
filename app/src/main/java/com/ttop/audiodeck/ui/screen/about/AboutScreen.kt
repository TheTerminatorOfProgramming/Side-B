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
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.layout.fillMaxWidth
import androidx.lifecycle.asFlow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.extensions.*
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.component.compose.ActionButton
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.extensions.requestContext
import com.ttop.audiodeck.extensions.utilities.dateStr
import com.ttop.audiodeck.ui.component.preferences.ProgressIndicatorPreference
import com.ttop.audiodeck.ui.screen.onboard.OnboardActivity
import com.ttop.audiodeck.ui.screen.update.UpdateSearchResult
import com.ttop.audiodeck.ui.screen.update.UpdateViewModel
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.flow.collect
import org.koin.androidx.compose.koinViewModel
import androidx.core.content.edit

private const val AUTHOR_GITHUB_URL = "https://www.github.com/TheTerminatorOfProgramming"
private const val GITHUB_URL = "$AUTHOR_GITHUB_URL/AudioDeck"
const val ISSUE_TRACKER_LINK = "$GITHUB_URL/issues"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    viewModel: AboutViewModel = koinViewModel(),
    onNavigateToId: (Int) -> Unit

) {
    val context = LocalContext.current
    val composeColor = Color(context.surfaceColor())
    val composeColor1 = Color(context.primaryColor())

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .clip(
                if (context.isTablet()) {
                    RoundedCornerShape(bottomStart = 0.dp, bottomEnd = 0.dp)
                } else {
                    RoundedCornerShape(
                        bottomStart = Preferences.bottomSheetCornerRadius.dp,
                        bottomEnd = Preferences.bottomSheetCornerRadius.dp
                    )
                }
            )
            .border(
                4.dp, composeColor1, if (context.isTablet()) {
                    RoundedCornerShape(bottomStart = 0.dp, bottomEnd = 0.dp)
                } else {
                    RoundedCornerShape(
                        bottomStart = Preferences.bottomSheetCornerRadius.dp,
                        bottomEnd = Preferences.bottomSheetCornerRadius.dp
                    )
                }
            ),
        contentWindowInsets = WindowInsets.safeDrawing
            .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
        containerColor = composeColor,
        contentColor = composeColor1

    ) { contentPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AboutHeader(
                version = viewModel.appVersion,
                installDate = viewModel.getInstallDate(context),
                onGitHubClick = {
                    context.openUrl(AUTHOR_GITHUB_URL)
                },
                onOnboardClick = {
                    context.startActivity(Intent(context, OnboardActivity::class.java))
                },
                onLicensesClick = {
                    onNavigateToId(R.id.nav_licenses)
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
    onOnboardClick: () -> Unit = {},
    onLicensesClick: () -> Unit = {}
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
                tint =  composeColor1,
                contentDescription = null,
                modifier = Modifier.size(80.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.app_name).take(9),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            when (BuildConfig.BUILD_TYPE) {
                "beta" -> {
                    Text(
                        text = stringResource(R.string.unofficial) ,
                        style = MaterialTheme.typography.bodySmall,
                        color = composeColor1,
                        maxLines = 1
                    )
                }
                "release" -> {
                    Text(
                        text = stringResource(R.string.official) ,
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
                context = context,
                enabled = true
            )

            if (BuildConfig.BUILD_TYPE != "release") {
                ActionButton(
                    icon = R.drawable.ic_info_24dp,
                    label = stringResource(R.string.onboard),
                    modifier = Modifier.weight(1f),
                    onClick = onOnboardClick,
                    context = context,
                    enabled = true
                )
            }

            ActionButton(
                icon = R.drawable.ic_description_24dp,
                label = stringResource(R.string.licenses),
                modifier = Modifier.weight(1f),
                onClick = onLicensesClick,
                context = context,
                enabled = true
            )
        }
    }
}
