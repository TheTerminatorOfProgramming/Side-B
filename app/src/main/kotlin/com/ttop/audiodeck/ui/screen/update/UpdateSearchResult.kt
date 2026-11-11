package com.ttop.audiodeck.ui.screen.update

import com.ttop.audiodeck.data.remote.github.model.GitHubRelease

data class UpdateSearchResult(
    val state: State = State.Idle,
    val data: GitHubRelease? = null,
    val executedAtMillis: Long = -1,
    val wasFromUser: Boolean = false
) {
    fun shouldStartNewSearchFor(fromUser: Boolean): Boolean {
        return when (state) {
            State.Idle -> true
            State.Completed, State.Failed -> fromUser
            State.Searching -> false
        }
    }

    enum class State {
        Idle, Searching, Completed, Failed
    }
}