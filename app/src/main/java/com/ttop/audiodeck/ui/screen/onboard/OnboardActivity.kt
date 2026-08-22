package com.ttop.audiodeck.ui.screen.onboard

import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import com.ttop.audiodeck.extensions.EXTRA_IS_PERMISSION_REQUEST
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.ui.component.base.AbsBaseActivity
import com.ttop.audiodeck.ui.screen.MainActivity
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import com.ttop.audiodeck.util.GeneralTheme
import com.ttop.audiodeck.util.Preferences

/**
 * @author Christians M. A. (mardous)
 */
class OnboardActivity : AbsBaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val isPermissionRequest = intent.getBooleanExtra(EXTRA_IS_PERMISSION_REQUEST, false)

        val contentContainer = findViewById<ViewGroup>(android.R.id.content)

        setContent {
            AudioDeckTheme(
                darkTheme = isSystemInDarkTheme(),
                dynamicColor = Preferences.generalTheme == GeneralTheme.MD3
            ) {
                OnboardScreen(
                    onFinish = {
                        Preferences.onboardShown = true
                        startActivity(
                            Intent(this, MainActivity::class.java)
                                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        )
                        contentContainer.performHapticFeedback()
                        finish()
                    },
                    onBackToExit = {
                        contentContainer.performHapticFeedback()
                        finishAffinity()
                    },
                    availableSteps = if (isPermissionRequest) {
                        listOf(OnboardStep.PERMISSIONS)
                    } else {
                        OnboardStep.entries
                    }
                )
            }
        }
    }
}