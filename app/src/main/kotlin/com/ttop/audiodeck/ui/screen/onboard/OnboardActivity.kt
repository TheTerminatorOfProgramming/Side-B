package com.ttop.audiodeck.ui.screen.onboard

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.ViewGroup
import androidx.activity.compose.setContent
import androidx.core.app.ActivityCompat
import com.ttop.audiodeck.App
import com.ttop.audiodeck.data.local.library.CustomLibraryScanner
import com.ttop.audiodeck.extensions.EXTRA_IS_ONBOARD_RERUN
import com.ttop.audiodeck.extensions.EXTRA_IS_PERMISSION_REQUEST
import com.ttop.audiodeck.extensions.getRequiredOnboardPermissions
import com.ttop.audiodeck.extensions.resources.performHapticFeedback
import com.ttop.audiodeck.playback.equalizer.EqualizerManager
import com.ttop.audiodeck.ui.component.base.AbsBaseActivity
import com.ttop.audiodeck.ui.screen.MainActivity
import com.ttop.audiodeck.ui.theme.SideBTheme
import com.ttop.audiodeck.util.Preferences
import org.koin.android.ext.android.inject

/**
 * @author Christians M. A. (mardous)
 */
class OnboardActivity : AbsBaseActivity() {

    private val equalizerManager: EqualizerManager by inject()
    private val customLibraryScanner: CustomLibraryScanner by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val isPermissionRequest = intent.getBooleanExtra(EXTRA_IS_PERMISSION_REQUEST, false)
        val isOnboardRerun =
            intent.getBooleanExtra(EXTRA_IS_ONBOARD_RERUN, false) || Preferences.onboardShown
        val isFirstLaunch = !isOnboardRerun && !isPermissionRequest
        val hasAllRequiredPermissions = getRequiredOnboardPermissions().all { permission ->
            ActivityCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
        }
        val hasAccessibleMusicFolders = customLibraryScanner.hasAccessibleFolders()
        val availableSteps = resolveOnboardSteps(
            isPermissionRequest = isPermissionRequest,
            isRerun = isOnboardRerun,
            hasAllRequiredPermissions = hasAllRequiredPermissions,
            hasAccessibleMusicFolders = hasAccessibleMusicFolders
        )

        val contentContainer = findViewById<ViewGroup>(android.R.id.content)

        if (isFirstLaunch && savedInstanceState == null) {
            // Resolve EqualizerManager on the main thread so AudioOutputObserver initializes
            // MediaRouter on the main looper, then run non-destructive initialization and
            // AutoEq sync in EqualizerManager's application-scoped coroutine scope so activity
            // recreation or completion (e.g., while ReplayGain scan is running) never wipes EQ state.
            val eqManager = equalizerManager
            eqManager.initializeEqualizerInBackground()
            eqManager.syncAutoEqDatabaseInBackground()
        }

        val currentVersion =
            this.packageManager.getPackageInfo(this.packageName, 0).versionName?.filter { it == '.' || it.isDigit() }

        val versionNumbers: List<Int>? = currentVersion?.split(".")?.map { it.toInt() }
        val major = versionNumbers?.get(0) ?: -1
        val minor = versionNumbers?.get(1) ?: -1
        val patch = versionNumbers?.get(2) ?: -1

        setContent {
            SideBTheme {
                OnboardScreen(
                    onFinish = {
                        Preferences.onboardShown = true
                        startActivity(
                            Intent(this, MainActivity::class.java)
                                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        )
                        contentContainer.performHapticFeedback()

                        Preferences.lastAppVersionMajor = major
                        Preferences.lastAppVersionMinor = minor
                        Preferences.lastAppVersionPatch = patch

                        finish()
                    },
                    onBackToExit = {
                        contentContainer.performHapticFeedback()
                        finishAffinity()
                    },
                    onRestartRequired = { App.restart(this) },
                    isFirstLaunch = isFirstLaunch,
                    availableSteps = availableSteps
                )
            }
        }
    }
}
