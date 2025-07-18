package com.ttop.audiodeck.viewmodels.library.model

import com.ttop.audiodeck.model.Song

data class HandleIntentResult(
    val handled: Boolean,
    val songs: List<Song> = emptyList(),
    val position: Int = 0,
    val failed: Boolean = false
)