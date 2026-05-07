package com.ttop.audiodeck.core.model.player

import androidx.compose.runtime.Immutable

@Immutable
class ProgressState(val progress: Long, val total: Long) {

    val mayUpdateUI = progress > -1 && total > -1

    companion object {
        val Unspecified = ProgressState(0, 0)
    }
}