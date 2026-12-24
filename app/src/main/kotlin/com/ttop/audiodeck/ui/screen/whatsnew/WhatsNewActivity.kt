package com.ttop.audiodeck.ui.screen.whatsnew

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import com.ttop.audiodeck.ui.component.base.AbsBaseActivity
import com.ttop.audiodeck.ui.theme.AudioDeckTheme

class WhatsNewActivity : AbsBaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val isFromSettings = intent.getBooleanExtra(EXTRA_FROM_SETTINGS, false)

        setContent {
            AudioDeckTheme {
                WhatsNewScreen(
                    onContinueClick = { finish() },
                    isFromSettings = isFromSettings,
                )
            }
        }
    }

    companion object {
        private const val EXTRA_FROM_SETTINGS = "extra_from_settings"

        fun createIntent(context: Context, fromSettings: Boolean = false): Intent {
            return Intent(context, WhatsNewActivity::class.java)
                .putExtra(EXTRA_FROM_SETTINGS, fromSettings)
        }
    }
}
