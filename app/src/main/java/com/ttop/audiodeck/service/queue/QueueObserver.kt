package com.ttop.audiodeck.service.queue

import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.service.playback.Playback

interface QueueObserver {
    fun queueChanged(queue: List<Song>, reason: QueueChangeReason) {}
    fun queuePositionChanged(position: Int, rePosition: Boolean) {}
    fun repeatModeChanged(repeatMode: Playback.RepeatMode) {}
    fun shuffleModeChanged(shuffleMode: Playback.ShuffleMode) {}
    fun songChanged(currentSong: Song, nextSong: Song) {}
}