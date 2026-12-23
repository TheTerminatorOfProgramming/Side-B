/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ttop.audiodeck.ui.screen.onboard

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ttop.audiodeck.data.local.backup.BackupContent
import com.ttop.audiodeck.data.local.backup.BackupManager
import com.ttop.audiodeck.playback.ReplayGainScanManager
import com.ttop.audiodeck.playback.ReplayGainScanState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

enum class RestoreState {
    Idle,
    Restoring,
    Restored
}

class OnboardViewModel(
    private val backupManager: BackupManager,
    private val replayGainScanManager: ReplayGainScanManager
) : ViewModel() {

    private val _restoreState = MutableStateFlow(RestoreState.Idle)
    val restoreState = _restoreState.asStateFlow()

    private val _restoreFailedEvent = Channel<Unit>(Channel.BUFFERED)
    val restoreFailedEvent = _restoreFailedEvent.receiveAsFlow()

    val replayGainScanState: StateFlow<ReplayGainScanState> = replayGainScanManager.scanState

    fun restoreBackup(uri: Uri) {
        if (_restoreState.value == RestoreState.Restoring)
            return

        _restoreState.value = RestoreState.Restoring
        viewModelScope.launch {
            val isSuccess = backupManager.restoreBackup(uri, BackupContent.entries)
            if (isSuccess) {
                _restoreState.value = RestoreState.Restored
            } else {
                _restoreState.value = RestoreState.Idle
                _restoreFailedEvent.trySend(Unit)
            }
        }
    }

    fun prepareReplayGainScan(context: Context) {
        replayGainScanManager.prepareScan(context)
    }

    fun consumeReplayGainPendingWriteUris() {
        replayGainScanManager.consumePendingWriteUris()
    }

    fun onReplayGainWritePermissionResult(context: Context, granted: Boolean) {
        replayGainScanManager.onWritePermissionResult(context, granted)
    }

    fun cancelReplayGainScan(context: Context) {
        replayGainScanManager.cancelScan(context)
    }
}
