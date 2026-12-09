package com.ttop.audiodeck.ui.screen.notice

import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.map
import androidx.lifecycle.viewModelScope
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.core.model.task.Event
import com.ttop.audiodeck.data.remote.notice.AppNotice
import com.ttop.audiodeck.data.remote.notice.AppNoticeFilter
import com.ttop.audiodeck.data.remote.notice.AppNoticeService
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class AppNoticeViewModel(
    private val noticeService: AppNoticeService
) : ViewModel() {

    private val _noticeCheck = MutableLiveData(
        AppNoticeCheckResult(executedAtMillis = Preferences.lastAppNoticeCheck)
    )
    val noticeEventObservable = _noticeCheck.map { Event(it) }
    val noticeEvent get() = noticeEventObservable.value

    val activeNotices: List<AppNotice>
        get() = noticeEvent?.peekContent()?.notices.orEmpty()

    fun checkForNotices(fromUser: Boolean) {
        val current = noticeEvent?.peekContent()
            ?: AppNoticeCheckResult(executedAtMillis = Preferences.lastAppNoticeCheck)

        if (current.state == AppNoticeCheckResult.State.Checking) {
            return
        }

        val now = System.currentTimeMillis()
        if (!fromUser) {
            if (current.state == AppNoticeCheckResult.State.Completed) {
                return
            }
            val lastCheck = Preferences.lastAppNoticeCheck
            if (lastCheck > 0L && (now - lastCheck) < AUTO_CHECK_INTERVAL_MILLIS) {
                return
            }
        }

        _noticeCheck.postValue(
            current.copy(
                state = AppNoticeCheckResult.State.Checking,
                wasFromUser = fromUser
            )
        )

        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val payload = noticeService.fetchNotices()
                AppNoticeFilter.selectApplicableNotices(
                    notices = payload.notices,
                    currentVersionCode = BuildConfig.VERSION_CODE,
                    nowEpochMillis = System.currentTimeMillis(),
                    dismissedKeys = Preferences.dismissedAppNotices,
                    includeDismissed = fromUser
                )
            }
            val executedAtMillis = System.currentTimeMillis().also {
                Preferences.lastAppNoticeCheck = it
            }
            if (result.isSuccess) {
                _noticeCheck.postValue(
                    AppNoticeCheckResult(
                        state = AppNoticeCheckResult.State.Completed,
                        notices = result.getOrThrow(),
                        executedAtMillis = executedAtMillis,
                        wasFromUser = fromUser
                    )
                )
            } else {
                Log.w(TAG, "Failed to check for remote app notices", result.exceptionOrNull())
                _noticeCheck.postValue(
                    AppNoticeCheckResult(
                        state = AppNoticeCheckResult.State.Failed,
                        notices = emptyList(),
                        executedAtMillis = executedAtMillis,
                        wasFromUser = fromUser
                    )
                )
            }
        }
    }

    fun markDismissed(notices: List<AppNotice>) {
        val dismissibleKeys = notices
            .filter { it.dismissible }
            .map { it.dismissalKey() }
        if (dismissibleKeys.isNotEmpty()) {
            Preferences.markAppNoticesDismissed(dismissibleKeys)
        }
    }

    companion object {
        private const val TAG = "AppNoticeViewModel"
        private val AUTO_CHECK_INTERVAL_MILLIS = TimeUnit.MINUTES.toMillis(30)
    }
}
