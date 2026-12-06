package com.ttop.audiodeck.ui.screen.whatsnew

import android.os.Bundle
import androidx.activity.compose.setContent
import com.ttop.audiodeck.ui.component.base.AbsBaseActivity
import com.ttop.audiodeck.ui.theme.AudioDeckTheme

class WhatsNewActivity : AbsBaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            AudioDeckTheme {
                WhatsNewScreen(
                    onContinueClick = { finish() },
                )
            }
        }
    }
}
