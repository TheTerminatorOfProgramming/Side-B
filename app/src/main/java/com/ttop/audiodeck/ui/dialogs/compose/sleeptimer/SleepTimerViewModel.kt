package com.ttop.audiodeck.ui.dialogs.compose.sleeptimer

import android.content.Context
import androidx.lifecycle.ViewModel
import com.ttop.audiodeck.R
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.playback.SleepTimer
import com.ttop.audiodeck.util.Preferences

class SleepTimerViewModel: ViewModel() {

    fun startTimer(context: Context, sleepTimer: SleepTimer) {
    if (sleepTimer.canScheduleExactAlarm()) {
        val minutes = Preferences.lastSleepTimerValue.toLong()
        sleepTimer.set(
            millisInFuture = minutes * 60 * 1000,
            allowPendingQuit = Preferences.isSleepTimerFinishMusic
        )
        context.showToast(context.resources.getString(R.string.sleep_timer_set, minutes))
    } else {
        sleepTimer.launchExactAlarmPermissionRequest()
    }
}

    fun cancelTimer(context: Context, sleepTimer: SleepTimer) {
        if (sleepTimer.cancel()) {
            context.showToast(R.string.sleep_timer_canceled)
        }
    }
}