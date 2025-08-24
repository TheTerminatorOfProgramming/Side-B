package com.ttop.audiodeck.data.mapper

import com.ttop.audiodeck.data.model.QueueSong
import com.ttop.audiodeck.data.model.Song


fun Song.toQueueSong(upcoming: Boolean = false) = QueueSong(this, upcoming)

fun List<Song>.toQueueSongs(upcoming: Boolean = false) = map { QueueSong(it, upcoming) }