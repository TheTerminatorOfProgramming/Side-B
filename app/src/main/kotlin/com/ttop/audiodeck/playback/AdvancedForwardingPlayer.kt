package com.ttop.audiodeck.playback

import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.ttop.audiodeck.util.Preferences
import org.koin.core.component.KoinComponent

@UnstableApi
class AdvancedForwardingPlayer(
    player: Player
) : ForwardingPlayer(player), KoinComponent {

    var fadeManager: FadeManager? = null

    override fun pause() {
        if (isPlaying && Preferences.enablePauseFade) {
            fadeManager?.fadeAndPause {
                super.pause()
            } ?: super.pause()
        } else {
            super.pause()
        }
    }

    override fun play() {
        if ((!isPlaying || fadeManager?.isFadingOut == true) && Preferences.enablePauseFade) {
            fadeManager?.prepareFadeInBeforePlay()
        }
        super.play()
    }

    override fun setPlayWhenReady(playWhenReady: Boolean) {
        if (playWhenReady) {
            if ((!this.playWhenReady || fadeManager?.isFadingOut == true) && Preferences.enablePauseFade) {
                fadeManager?.prepareFadeInBeforePlay()
            }
            super.setPlayWhenReady(true)
        } else {
            if (isPlaying && Preferences.enablePauseFade) {
                fadeManager?.fadeAndPause {
                    super.setPlayWhenReady(false)
                } ?: super.setPlayWhenReady(false)
            } else {
                super.setPlayWhenReady(false)
            }
        }
    }

    override fun seekTo(positionMs: Long) {
        fadeManager?.onSeekRequested()
        super.seekTo(positionMs)
    }

    override fun seekTo(mediaItemIndex: Int, positionMs: Long) {
        fadeManager?.onSeekRequested()
        super.seekTo(mediaItemIndex, positionMs)
    }

    override fun seekBack() {
        fadeManager?.onSeekRequested()
        super.seekBack()
    }

    override fun seekForward() {
        fadeManager?.onSeekRequested()
        super.seekForward()
    }

    private var sequentialTimelineEnabled = false

    private val internalListener = object : Player.Listener {
        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            val lastUpcomingIndex = getLastUpcomingItemIndex()
            if (newPosition.mediaItemIndex > lastUpcomingIndex) {
                onClearUpcomingRange()
                return
            }
            val isUpcomingRange = isIndexInUpcomingRange(
                index = newPosition.mediaItemIndex,
                rangeStart = oldPosition.mediaItemIndex,
                rangeEnd = lastUpcomingIndex
            )
            if (isUpcomingRange) {
                onRealignUpcomingRange(
                    rangeStart = newPosition.mediaItemIndex,
                    rangeEnd = lastUpcomingIndex
                )
            }
        }
    }

    val exoPlayer get() = wrappedPlayer as ExoPlayer

    init {
        wrappedPlayer.addListener(internalListener)
    }

    override fun release() {
        wrappedPlayer.removeListener(internalListener)
        super.release()
    }

    fun setSequentialTimelineEnabled(sequentialTimelineEnabled: Boolean) {
        if (sequentialTimelineEnabled != this.sequentialTimelineEnabled) {
            if (!sequentialTimelineEnabled) {
                onClearUpcomingRange()
            }
        }
        this.sequentialTimelineEnabled = sequentialTimelineEnabled
    }

    override fun addMediaItem(index: Int, mediaItem: MediaItem) {
        if (!sequentialTimelineEnabled) {
            super.addMediaItem(index, mediaItem)
            return
        }

        val nextMediaItemIndex = this.nextMediaItemIndex
        if (index == nextMediaItemIndex) {
            val mediaItemCount = this.mediaItemCount
            if (!hasNextMediaItem()) {
                addMediaItem(mediaItem.getUpcomingMediaItem(true))
            } else for (i in nextMediaItemIndex until mediaItemCount) {
                val item = getMediaItemAt(i)
                if (item.isUpcoming()) {
                    if (i == (mediaItemCount - 1)) {
                        addMediaItem(mediaItem.getUpcomingMediaItem(true))
                        break
                    }
                } else {
                    super.addMediaItem(i, mediaItem.withExtras {
                        putBoolean(IS_UPCOMING, true)
                        putInt(NORMAL_INDEX, i)
                    })
                    break
                }
            }
            return
        } else {
            if (isIndexInUpcomingRange(index)) {
                super.addMediaItem(index, mediaItem.withExtras {
                    putBoolean(IS_UPCOMING, true)
                    putInt(NORMAL_INDEX, index)
                })
                return
            }
        }
        super.addMediaItem(index, mediaItem)
    }

    override fun addMediaItems(index: Int, mediaItems: List<MediaItem>) {
        if (!sequentialTimelineEnabled) {
            super.addMediaItems(index, mediaItems)
            return
        }

        val nextMediaItemIndex = this.nextMediaItemIndex
        if (index == nextMediaItemIndex) {
            val mediaItemCount = this.mediaItemCount
            if (!hasNextMediaItem()) {
                addMediaItems(mediaItems.map {
                    it.getUpcomingMediaItem(true)
                })
            } else for (i in nextMediaItemIndex until mediaItemCount) {
                val item = getMediaItemAt(i)
                if (item.isUpcoming()) {
                    if (i == (mediaItemCount - 1)) {
                        addMediaItems(mediaItems.map {
                            it.getUpcomingMediaItem(true)
                        })
                        break
                    }
                } else {
                    super.addMediaItems(i, mediaItems.mapIndexed { originalIndex, item ->
                        item.withExtras {
                            putBoolean(IS_UPCOMING, true)
                            putInt(NORMAL_INDEX, i + originalIndex)
                        }
                    })
                    break
                }
            }
            return
        } else {
            if (isIndexInUpcomingRange(index)) {
                super.addMediaItems(index, mediaItems.mapIndexed { originalIndex, item ->
                    item.withExtras {
                        putBoolean(IS_UPCOMING, true)
                        putInt(NORMAL_INDEX, index + originalIndex)
                    }
                })
                return
            }
        }
        super.addMediaItems(index, mediaItems)
    }

    override fun moveMediaItem(currentIndex: Int, newIndex: Int) {
        if (!sequentialTimelineEnabled || currentIndex == newIndex) {
            super.moveMediaItem(currentIndex, newIndex)
            return
        }

        val previousCurrentIndex = this.currentMediaItemIndex
        val lastUpcomingIndex = getLastUpcomingItemIndex()
        val hadUpcomingRange = lastUpcomingIndex != C.INDEX_UNSET && lastUpcomingIndex > previousCurrentIndex
        val movingCurrent = currentIndex == previousCurrentIndex
        val movingUpcoming = isIndexInUpcomingRange(currentIndex, previousCurrentIndex, lastUpcomingIndex)

        super.moveMediaItem(currentIndex, newIndex)

        if (!hadUpcomingRange) return

        when {
            movingCurrent -> {
                if (newIndex >= lastUpcomingIndex) {
                    onClearUpcomingRange()
                } else {
                    onRealignUpcomingRange(
                        rangeStart = this.currentMediaItemIndex,
                        rangeEnd = lastUpcomingIndex
                    )
                }
            }

            movingUpcoming -> {
                val updatedCurrent = this.currentMediaItemIndex
                when {
                    newIndex <= previousCurrentIndex -> {
                        onRealignUpcomingRange(
                            rangeStart = updatedCurrent,
                            rangeEnd = lastUpcomingIndex
                        )
                    }

                    newIndex > lastUpcomingIndex -> {
                        val updatedLast = lastUpcomingIndex - 1
                        if (updatedLast <= updatedCurrent) {
                            onClearUpcomingRange()
                        } else {
                            onRealignUpcomingRange(
                                rangeStart = updatedCurrent,
                                rangeEnd = updatedLast
                            )
                        }
                    }
                }
            }

            else -> {
                val updatedCurrent = this.currentMediaItemIndex
                val updatedLast = getLastUpcomingItemIndex()
                if (updatedLast != C.INDEX_UNSET && newIndex in (updatedCurrent + 1)..updatedLast) {
                    onRealignUpcomingRange(
                        rangeStart = updatedCurrent,
                        rangeEnd = updatedLast
                    )
                }
            }
        }
    }

    private fun getLastUpcomingItemIndex(): Int {
        if (mediaItemCount == 0) return C.INDEX_UNSET

        return (0 until mediaItemCount)
            .map { index -> getMediaItemAt(index) }
            .indexOfLast { item -> item.isUpcoming() }
            .takeIf { value -> value > -1 } ?: C.INDEX_UNSET
    }

    private fun isIndexInUpcomingRange(
        index: Int,
        rangeStart: Int = currentMediaItemIndex,
        rangeEnd: Int = getLastUpcomingItemIndex()
    ): Boolean {
        return !(!sequentialTimelineEnabled ||
                rangeStart > rangeEnd ||
                rangeEnd == C.INDEX_UNSET) && index in (rangeStart + 1)..rangeEnd
    }

    private fun onRealignUpcomingRange(
        rangeStart: Int = currentMediaItemIndex,
        rangeEnd: Int = getLastUpcomingItemIndex()
    ) {
        if (!sequentialTimelineEnabled) return

        val mediaItemCount = this.mediaItemCount
        if (mediaItemCount == 0 ||
            rangeStart < 0 ||
            rangeEnd == C.INDEX_UNSET ||
            rangeEnd >= mediaItemCount) return

        if (rangeEnd == rangeStart) {
            replaceMediaItem(rangeStart, getMediaItemAt(rangeStart).getUpcomingMediaItem(false))
            return
        }

        var firstIndex = C.INDEX_UNSET
        var lastIndex = C.INDEX_UNSET

        val updatedMediaItems = (0 until mediaItemCount).map { i ->
            val mediaItem = getMediaItemAt(i)
            val shouldBeUpcoming = (i in (rangeStart + 1)..rangeEnd)
            if (mediaItem.isUpcoming() != shouldBeUpcoming) {
                lastIndex = (i + 1)
                if (firstIndex == C.INDEX_UNSET) {
                    firstIndex = i
                }
                mediaItem.getUpcomingMediaItem(shouldBeUpcoming)
            } else {
                mediaItem
            }
        }

        if (firstIndex != C.INDEX_UNSET && lastIndex != C.INDEX_UNSET) {
            replaceMediaItems(firstIndex, lastIndex, updatedMediaItems.subList(firstIndex, lastIndex))
        }
    }

    private fun onClearUpcomingRange() {
        if (!sequentialTimelineEnabled) return

        var hasChanges = false
        val updatedMediaItems = (0 until mediaItemCount).map { i ->
            val mediaItem = getMediaItemAt(i)
            if (mediaItem.isUpcoming()) {
                hasChanges = true
                mediaItem.getUpcomingMediaItem(false)
            } else {
                mediaItem
            }
        }

        if (hasChanges) {
            replaceMediaItems(0, mediaItemCount, updatedMediaItems)
        }
    }

    private fun MediaItem.isUpcoming() =
        mediaMetadata.extras?.getBoolean(IS_UPCOMING, false) == true

    private fun MediaItem.getUpcomingMediaItem(isUpcoming: Boolean) =
        withExtras { putBoolean(IS_UPCOMING, isUpcoming) }

    companion object {
        private const val NORMAL_INDEX = "__normal_index__"
        private const val IS_UPCOMING = "__is_upcoming__"
    }
}