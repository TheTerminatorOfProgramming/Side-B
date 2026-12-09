package com.ttop.audiodeck.ui.screen.notice

import com.ttop.audiodeck.data.remote.notice.AppNotice

data class AppNoticeCheckResult(
    val state: State = State.Idle,
    val notices: List<AppNotice> = emptyList(),
    val executedAtMillis: Long = -1L,
    val wasFromUser: Boolean = false
) {
    enum class State {
        Idle, Checking, Completed, Failed
    }
}
