package com.ttop.audiodeck.ui.screen.error

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.core.app.ShareCompat
import androidx.core.content.getSystemService
import cat.ereza.customactivityoncrash.CustomActivityOnCrash
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.files.asFormattedFileTime
import com.ttop.audiodeck.extensions.files.getFileProviderUri
import com.ttop.audiodeck.extensions.openUrl
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.extensions.toChooser
import com.ttop.audiodeck.ui.component.base.AbsThemeActivity
import com.ttop.audiodeck.ui.screen.about.ISSUE_TRACKER_LINK
import com.ttop.audiodeck.ui.theme.AudioDeckTheme
import java.io.File

/**
 * @author Christians M. A. (mardous)
 */
class ErrorActivity : AbsThemeActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val config = CustomActivityOnCrash.getConfigFromIntent(intent)
        if (config == null) {
            finish()
            return
        }
        val errorReport = CustomActivityOnCrash.getAllErrorDetailsFromIntent(this, intent)
        val nameFromTime = System.currentTimeMillis().asFormattedFileTime()
        val logsDir = File(filesDir, "logs").apply { if (!exists()) mkdirs() }
        val errorReportFile = File(logsDir, "Crash_$nameFromTime.log")
        if (!errorReportFile.exists() || errorReportFile.delete()) {
            errorReportFile.writeText(errorReport)
        }

        setContent {
            AudioDeckTheme {
                ErrorScreen(
                    errorReport = errorReport,
                    onOpenGithub = { openGithub(errorReport) },
                    onSendReport = { sendFile(errorReportFile) },
                    onRestartApp = { CustomActivityOnCrash.restartApplication(this, config) },
                )
            }
        }
    }

    private fun openGithub(report: String) {
        val clipboardManager = getSystemService<ClipboardManager>()
        val clipData = ClipData.newPlainText(getString(R.string.uncaught_error_report), report)
        clipboardManager?.setPrimaryClip(clipData)
        openUrl(CREATE_ISSUE_URL)
        showToast(R.string.uncaught_error_report_copied)
    }

    private fun sendFile(file: File) {
        val shareIntent = ShareCompat.IntentBuilder(this)
            .setSubject("${getString(R.string.app_name)} - crash log")
            .setText("Please, add a description of the problem")
            .setType("*/*")
            .setStream(file.getFileProviderUri(this))
            .intent
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

        startActivity(shareIntent.toChooser(getString(R.string.uncaught_error_send)))
    }

    companion object {
        private const val CREATE_ISSUE_URL = "${ISSUE_TRACKER_LINK}/new?template=bug_report.yaml"
    }
}