package com.ttop.audiodeck.ui.screen.error

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R

@Composable
fun ErrorScreen(
    errorReport: String,
    onOpenGithub: () -> Unit,
    onSendReport: () -> Unit,
    onRestartApp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface

    Surface(
        modifier = modifier.fillMaxSize(),
        color = surfaceColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.uncaught_error_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = primaryColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
            )

            Text(
                text = stringResource(R.string.uncaught_error_message),
                style = MaterialTheme.typography.titleSmall,
                color = primaryColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            )

            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 16.dp),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = surfaceColor,
                    contentColor = primaryColor
                ),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.25f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    SelectionContainer {
                        Text(
                            text = errorReport,
                            style = MaterialTheme.typography.bodyMedium,
                            color = primaryColor,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledIconButton(
                    onClick = onOpenGithub,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = primaryColor,
                        contentColor = surfaceColor
                    )
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_github_circle_24dp),
                        contentDescription = stringResource(R.string.uncaught_error_github)
                    )
                }

                Button(
                    onClick = onRestartApp,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryColor,
                        contentColor = surfaceColor
                    )
                ) {
                    Text(
                        text = stringResource(R.string.uncaught_error_restart_app),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FilledIconButton(
                    onClick = onSendReport,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = primaryColor,
                        contentColor = surfaceColor
                    )
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_share_24dp),
                        contentDescription = stringResource(R.string.uncaught_error_send)
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ErrorScreenPreview() {
    MaterialTheme {
        ErrorScreen(
            errorReport = "java.lang.IllegalStateException: Sample stack trace\n\tat com.ttop.audiodeck.MainActivity.onCreate(MainActivity.kt:42)",
            onOpenGithub = {},
            onSendReport = {},
            onRestartApp = {}
        )
    }
}
