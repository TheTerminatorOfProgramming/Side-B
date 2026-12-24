package com.ttop.audiodeck.ui.screen.update

import android.content.Context
import android.content.Intent
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.map
import androidx.lifecycle.viewModelScope
import com.ttop.audiodeck.core.model.task.Event
import com.ttop.audiodeck.data.remote.github.GitHubService
import com.ttop.audiodeck.data.remote.github.model.GitHubRelease
import com.ttop.audiodeck.util.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.Date

class UpdateViewModel(
    private val updateService: GitHubService,
    private val updateManager: UpdateManager,
) : ViewModel() {

    private val _updateSearch = MutableLiveData(UpdateSearchResult())
    val updateEventObservable = _updateSearch.map { Event(it) }
    val updateEvent get() = updateEventObservable.value

    val latestRelease get() = updateEvent?.peekContent()?.data ?: downloadState.value.releaseOrNull()

    val downloadState: StateFlow<UpdateInstallState> = updateManager.state

    fun searchForUpdate(fromUser: Boolean) =
        viewModelScope.launch(Dispatchers.IO) {
            val current = updateEvent?.peekContent() ?: UpdateSearchResult(executedAtMillis = Preferences.lastUpdateSearch)
            if (current.shouldStartNewSearchFor(fromUser)) {
                _updateSearch.postValue(
                    current.copy(
                        state = UpdateSearchResult.State.Searching,
                        wasFromUser = fromUser
                    )
                )

                val result = runCatching {
                    updateService.latestRelease()
                }
                val executedAtMillis = Date().time.also {
                    Preferences.lastUpdateSearch = it
                }
                val newState = if (result.isSuccess) {
                    UpdateSearchResult(
                        state = UpdateSearchResult.State.Completed,
                        data = result.getOrThrow(),
                        executedAtMillis = executedAtMillis,
                        wasFromUser = fromUser
                    )
                } else {
                    UpdateSearchResult(
                        state = UpdateSearchResult.State.Failed,
                        data = null,
                        executedAtMillis = executedAtMillis,
                        wasFromUser = fromUser
                    )
                }
                _updateSearch.postValue(newState)
            }
        }

    fun downloadUpdate(release: GitHubRelease) {
        updateManager.startDownload(release)
    }

    fun cancelDownload() {
        updateManager.cancelDownload()
    }

    fun installDownloadedUpdate(context: Context): InstallLaunchResult {
        return updateManager.installDownloadedUpdate(context)
    }

    fun onUnknownSourcesPermissionResult(context: Context): InstallLaunchResult {
        return updateManager.onPermissionResult(context)
    }

    fun createUnknownSourcesSettingsIntent(context: Context): Intent {
        return updateManager.createUnknownSourcesSettingsIntent(context)
    }

    fun cleanupCachedUpdates() {
        updateManager.cleanupCachedUpdates()
    }

    fun cleanupOutdatedCachedUpdates() {
        updateManager.cleanupOutdatedCachedUpdates()
    }
}
