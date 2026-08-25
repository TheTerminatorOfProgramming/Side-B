@file:SuppressLint("LocalContextGetResourceValueCall")

package com.ttop.audiodeck.ui.dialogs.compose.radiustest

import android.annotation.SuppressLint
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.R
import com.ttop.audiodeck.core.model.player.PlayerColorScheme
import com.ttop.audiodeck.ui.component.compose.BottomSheetDialogSurface
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import org.koin.compose.viewmodel.koinActivityViewModel

data class SleepTimerUiState(
    val isRunning: Boolean,
    val waitingFor: SleepTimerWaitingFor?,
    val isFinishMusic: Boolean,
    val isFadeOut: Boolean,
    val fadeOutDuration: Float,
    val timerValue: Float
)

sealed class SleepTimerWaitingFor {
    class Countdown(val formattedTimeUntilFinish: String) : SleepTimerWaitingFor()
    object PendingQuit : SleepTimerWaitingFor()
}

sealed class SleepTimerEvent {
    class Set(val minutes: Long) : SleepTimerEvent()
    object Canceled : SleepTimerEvent()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RadiusTestBottomSheet(
    playerViewModel: PlayerViewModel = koinActivityViewModel()
) {
    val onBackPressedDispatcherOwner = LocalOnBackPressedDispatcherOwner.current

    val hapticFeedback = LocalHapticFeedback.current

    val playerColorScheme by playerViewModel.colorSchemeFlow.collectAsState(
        initial = PlayerColorScheme.themeColorScheme(LocalContext.current)
    )

    val animatedButtonContentColor by animateColorAsState(
        targetValue = playerColorScheme.surface,
        animationSpec = tween(300)
    )
    val animatedButtonColor by animateColorAsState(
        targetValue = playerColorScheme.primary,
        animationSpec = tween(300)
    )

    BottomSheetDialogSurface(playerColorScheme, false) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(
                text = stringResource(R.string.radius_test_title),
                color = playerColorScheme.primary,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = {
                    onBackPressedDispatcherOwner?.onBackPressedDispatcher?.onBackPressed()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = animatedButtonColor,
                    contentColor = animatedButtonContentColor,
                ),
                contentPadding = PaddingValues(
                    horizontal = 32.dp,
                    vertical = 8.dp
                ),
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.close_action),
                )
            }
        }
    }
}