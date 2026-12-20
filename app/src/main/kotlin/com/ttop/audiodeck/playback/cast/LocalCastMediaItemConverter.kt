package com.ttop.audiodeck.playback.cast

import android.content.Context
import android.net.Uri
import androidx.media3.cast.DefaultMediaItemConverter
import androidx.media3.cast.MediaItemConverter
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaMetadata
import com.google.android.gms.cast.MediaQueueItem
import com.google.android.gms.common.images.WebImage
import com.ttop.audiodeck.data.local.library.AudioFormatSupport
import java.util.concurrent.ConcurrentHashMap

/**
 * [MediaItemConverter] that seamlessly bridges AudioDeck's local `content://` / `file://`
 * [MediaItem]s to HTTP URLs served by [LocalCastMediaServer] so Cast receivers can stream
 * local audio tracks and display album artwork, while preserving the original local [MediaItem]
 * when transferring playback back to the phone.
 */
@UnstableApi
class LocalCastMediaItemConverter(
    private val context: Context,
    private val mediaServer: LocalCastMediaServer
) : MediaItemConverter {

    private val delegate = DefaultMediaItemConverter()
    private val localItemsByContentId = ConcurrentHashMap<String, MediaItem>()

    override fun toMediaQueueItem(mediaItem: MediaItem): MediaQueueItem {
        val localConfig = mediaItem.localConfiguration
        val uri = localConfig?.uri
        val scheme = uri?.scheme?.lowercase()

        if (uri == null || scheme == "http" || scheme == "https") {
            return delegate.toMediaQueueItem(mediaItem)
        }

        val mimeType = AudioFormatSupport.inferMimeType(
            pathOrName = uri.lastPathSegment ?: uri.path,
            contentMimeType = localConfig.mimeType ?: context.contentResolver.getType(uri)
        )

        val itemKey = mediaItem.mediaId.ifBlank { uri.toString().hashCode().toString() }
        val streamUrl = mediaServer.registerAudio(itemKey, uri, mimeType)
            ?: return delegate.toMediaQueueItem(mediaItem)

        localItemsByContentId[streamUrl] = mediaItem

        val metadata = MediaMetadata(MediaMetadata.MEDIA_TYPE_MUSIC_TRACK).apply {
            mediaItem.mediaMetadata.title?.toString()?.let {
                putString(MediaMetadata.KEY_TITLE, it)
            }
            mediaItem.mediaMetadata.artist?.toString()?.let {
                putString(MediaMetadata.KEY_ARTIST, it)
            }
            mediaItem.mediaMetadata.albumTitle?.toString()?.let {
                putString(MediaMetadata.KEY_ALBUM_TITLE, it)
            }
            mediaItem.mediaMetadata.albumArtist?.toString()?.let {
                putString(MediaMetadata.KEY_ALBUM_ARTIST, it)
            }
            mediaItem.mediaMetadata.trackNumber?.let {
                putInt(MediaMetadata.KEY_TRACK_NUMBER, it)
            }

            val artworkUri = mediaItem.mediaMetadata.artworkUri
            if (artworkUri != null) {
                val artScheme = artworkUri.scheme?.lowercase()
                val resolvedArtUrl = if (artScheme == "http" || artScheme == "https") {
                    artworkUri.toString()
                } else {
                    mediaServer.registerArtwork(itemKey, artworkUri)
                }
                resolvedArtUrl?.let { addImage(WebImage(Uri.parse(it))) }
            }
        }

        val mediaInfo = MediaInfo.Builder(streamUrl)
            .setStreamType(MediaInfo.STREAM_TYPE_BUFFERED)
            .setContentType(mimeType)
            .setMetadata(metadata)
            .build()

        return MediaQueueItem.Builder(mediaInfo).build()
    }

    override fun toMediaItem(mediaQueueItem: MediaQueueItem): MediaItem {
        val contentId = mediaQueueItem.media?.contentId
        if (contentId != null) {
            localItemsByContentId[contentId]?.let { return it }
        }
        return delegate.toMediaItem(mediaQueueItem)
    }

    fun clearCache() {
        localItemsByContentId.clear()
    }
}
