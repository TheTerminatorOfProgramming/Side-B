package com.ttop.audiodeck.ui.screen.trivia

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.extensions.isTablet
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.ui.component.compose.SyncDialogSystemBarsEffect
import com.ttop.audiodeck.ui.component.compose.rememberHostModalBottomSheetProperties
import com.ttop.audiodeck.util.Preferences

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongTriviaBottomSheet(
    state: SongTriviaUiState,
    playerColorScheme: PlayerColorScheme,
    onNextFact: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isPreview = LocalInspectionMode.current
    val bottomCorner = if (isPreview || context.isTablet()) 0.dp else Preferences.bottomSheetCornerRadius.dp
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null,
        tonalElevation = 0.dp,
        properties = rememberHostModalBottomSheetProperties()
    ) {
        SyncDialogSystemBarsEffect()

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = playerColorScheme.surface,
            border = BorderStroke(4.dp, playerColorScheme.primary),
            shape = RoundedCornerShape(
                topStart = 28.dp,
                topEnd = 28.dp,
                bottomStart = bottomCorner,
                bottomEnd = bottomCorner
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BottomSheetDefaults.DragHandle(color = playerColorScheme.primary)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_lightbulb_24dp),
                        contentDescription = null,
                        tint = playerColorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = stringResource(R.string.trivia_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = playerColorScheme.primary
                    )
                }

                if (state.songTitle.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (state.artistName.isNotBlank()) {
                            "${state.songTitle} • ${state.artistName}"
                        } else {
                            state.songTitle
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = playerColorScheme.primary.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = playerColorScheme.primary.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, playerColorScheme.primary.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 132.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            state.isLoading -> {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = playerColorScheme.primary,
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.trivia_loading),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = playerColorScheme.primary.copy(alpha = 0.8f)
                                    )
                                }
                            }

                            state.currentFact != null -> {
                                val fact = state.currentFact!!
                                AnimatedContent(
                                    targetState = fact,
                                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                                    label = "song_trivia_fact"
                                ) { activeFact ->
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = playerColorScheme.primary.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = stringResource(activeFact.source.labelRes),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = playerColorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                            if (state.facts.size > 1) {
                                                Text(
                                                    text = stringResource(
                                                        R.string.trivia_fact_counter,
                                                        state.currentIndex + 1,
                                                        state.facts.size
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = playerColorScheme.primary.copy(alpha = 0.72f)
                                                )
                                            }
                                        }

                                        Text(
                                            text = activeFact.text,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = playerColorScheme.primary
                                        )
                                    }
                                }
                            }

                            else -> {
                                Text(
                                    text = stringResource(R.string.trivia_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = playerColorScheme.primary.copy(alpha = 0.78f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                if (!state.isLoading && state.facts.size > 1) {
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            view.performHapticFeedback()
                            onNextFact()
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = playerColorScheme.primary,
                            contentColor = playerColorScheme.surface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_shuffle_24dp),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.trivia_next_fact),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
