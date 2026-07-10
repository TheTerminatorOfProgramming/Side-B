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

import android.content.Intent
import android.view.RoundedCorner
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.extensions.*
import com.ttop.audiodeck.extensions.resources.primaryColor
import com.ttop.audiodeck.extensions.resources.surfaceColor
import com.ttop.audiodeck.ui.component.compose.ActionButton
import com.ttop.audiodeck.R
import com.ttop.audiodeck.ui.screen.permissions.PermissionsActivity
import org.koin.androidx.compose.koinViewModel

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

    val view = LocalView.current
    var isScreenRounded by remember { mutableStateOf(false) }

    LaunchedEffect(view) {
        val insets = view.rootWindowInsets
        if (insets != null) {
            val bottomLeft = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)
            val bottomRight = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)
            // If radius > 0, screen is rounded
            isScreenRounded = (bottomLeft?.radius ?: 0) > 0 || (bottomRight?.radius ?: 0) > 0
        }
    }

    val bottomSheetShape = if (isScreenRounded && !context.isTablet()) {
        // Match screen curve
        RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp)
    } else {
        // Square screen
        RoundedCornerShape(0.dp)
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .clip(bottomSheetShape)
            .border(4.dp, composeColor1, bottomSheetShape),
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
                formalVersion = "v2.4.0",
                official = false,
                installDate = viewModel.getInstallDate(context),
                onGitHubClick = {
                    context.openUrl(AUTHOR_GITHUB_URL)
                },
                onIntroClick = {
                    context.startActivity(Intent(context, PermissionsActivity::class.java))
                },
                onLicensesClick = {
                    onNavigateToId(R.id.nav_licenses)
                }
            )
        }
    }
}

@Composable
fun AboutHeader(
    version: String,
    formalVersion: String,
    official: Boolean = false,
    installDate: String,
    onGitHubClick: () -> Unit = {},
    onIntroClick: () -> Unit = {},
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
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formalVersion,
                style = MaterialTheme.typography.bodySmall,
                color = composeColor1,
                maxLines = 1
            )
            if (!BuildConfig.DEBUG) {
                Text(
                    text = if (official) stringResource(R.string.official) else stringResource(R.string.unofficial),
                    style = MaterialTheme.typography.bodySmall,
                    color = composeColor1,

                    maxLines = 1
                )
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

            ActionButton(
                icon = R.drawable.ic_info_24dp,
                label = stringResource(R.string.intro),
                modifier = Modifier.weight(1f),
                onClick = onIntroClick,
                context = context,
                enabled = true
            )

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
