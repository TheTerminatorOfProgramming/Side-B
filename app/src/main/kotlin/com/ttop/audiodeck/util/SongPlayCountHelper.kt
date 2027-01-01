package com.ttop.audiodeck.util

import com.ttop.audiodeck.data.model.Song

class SongPlayCountHelper(
    private val stopWatch: StopWatch = StopWatch()
) {

    data class TransitionResult(
        val previousSong: Song,
        val shouldBumpPlayCount: Boolean
    )

    @Volatile
    var song = Song.emptySong
        private set

    fun shouldBumpPlayCount(): Boolean = synchronized(this) {
        song != Song.emptySong && song.duration > 0L && song.duration * 0.5 < stopWatch.elapsedTime
    }

    fun transitionTo(newSong: Song, isPlaying: Boolean): TransitionResult = synchronized(this) {
        val previous = this.song
        val shouldBump = previous != Song.emptySong &&
            previous.duration > 0L &&
            previous.duration * 0.5 < stopWatch.elapsedTime
        stopWatch.reset()
        if (isPlaying) {
            stopWatch.start()
        }
        this.song = newSong
        TransitionResult(previousSong = previous, shouldBumpPlayCount = shouldBump)
    }

    fun notifySongChanged(song: Song, isPlaying: Boolean) {
        synchronized(this) {
            stopWatch.reset()
            if (isPlaying) {
                stopWatch.start()
            }
            this.song = song
        }
    }

    fun notifyPlayStateChanged(isPlaying: Boolean) {
        synchronized(this) {
            if (isPlaying) {
                stopWatch.start()
            } else {
                stopWatch.pause()
            }
        }
    }

    companion object {
        val TAG: String = SongPlayCountHelper::class.java.simpleName
    }
}