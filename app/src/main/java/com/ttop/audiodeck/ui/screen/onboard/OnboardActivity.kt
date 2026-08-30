package com.ttop.audiodeck.ui.screen.onboard

import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import androidx.activity.compose.setContent
import com.ttop.audiodeck.App
import com.ttop.audiodeck.extensions.EXTRA_IS_PERMISSION_REQUEST
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.ui.component.base.AbsBaseActivity
import com.ttop.audiodeck.ui.screen.MainActivity
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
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
            AudioDeckTheme {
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
                    // A restored backup replaces the preference file on disk, so the stale
                    // in-memory values must never be flushed over it.
                    onRestartRequired = { App.restart(this) },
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