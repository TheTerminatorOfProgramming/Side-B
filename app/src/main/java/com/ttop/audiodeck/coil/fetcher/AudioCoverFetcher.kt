package com.ttop.audiodeck.coil.fetcher

import android.content.SharedPreferences
import android.util.Log
import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import com.kyant.taglib.TagLib
import com.ttop.audiodeck.coil.model.AudioCover
import com.ttop.audiodeck.coil.util.AudioCoverUtils
import com.ttop.audiodeck.data.remote.deezer.DeezerService
import com.ttop.audiodeck.extensions.isAllowedToDownloadMetadata
import com.ttop.audiodeck.extensions.media.asAlbumCoverUri
import com.ttop.audiodeck.extensions.media.isArtistNameUnknown
import com.ttop.audiodeck.util.ALLOW_ONLINE_ALBUM_COVERS
import com.ttop.audiodeck.util.ImageSize
import com.ttop.audiodeck.util.PREFERRED_IMAGE_SIZE
import com.ttop.audiodeck.util.Preferences.requireString
import okio.buffer
import okio.source
import java.io.IOException

class AudioCoverFetcher(
    private val loader: ImageLoader,
    private val options: Options,
    private val deezerService: DeezerService,
    private val cover: AudioCover,
    private val downloadImage: Boolean,
    private val imageSize: String
) : Fetcher {

    private val contentResolver get() = options.context.contentResolver
    private val canDownloadImages get() = downloadImage && options.context.isAllowedToDownloadMetadata()

    override suspend fun fetch(): FetchResult? {
        val audioCover = cover.getComplete(contentResolver)
        val stream = try {
            if (audioCover.isIgnoreMediaStore) {
                AudioCoverUtils.fallback(audioCover.path, audioCover.isUseFolderArt)
                    ?: contentResolver.openFileDescriptor(audioCover.uri, "r")?.use { fd ->
                        TagLib.getFrontCover(fd.dup().detachFd())?.data?.inputStream()
                    }
            } else {
                contentResolver.openInputStream(audioCover.albumId.asAlbumCoverUri())
            }
        } catch (e: IOException) {
            Log.e("AudioCoverFetcher", "Unable to decode cover image for ${audioCover.path}", e)
            null
        }

        if (stream == null && !cover.artistName.isArtistNameUnknown() && canDownloadImages) {
            // Search by album
            var result = deezerService.album(cover.artistName, cover.albumName)
                .getBestImage(cover.albumName, imageSize)
            if (!result.first && !cover.isAlbum) {
                // Search by track
                result = true to deezerService.track(cover.artistName, cover.title)
                    .getBestImage(imageSize)
            }
            val (matched, url) = result
            if (matched && url != null) {
                val data = loader.components.map(url, options)
                val output = loader.components.newFetcher(data, options, loader)
                val (fetcher) = checkNotNull(output) { "no supported fetcher for $url" }
                return fetcher.fetch()
            }
        }

        if (stream == null) return null
        return SourceFetchResult(
            source = ImageSource(
                source = stream.source().buffer(),
                fileSystem = options.fileSystem,
                metadata = null
            ),
            mimeType = null,
            dataSource = DataSource.DISK
        )
    }

    class Factory(
        private val preferences: SharedPreferences,
        private val deezerService: DeezerService
    ) : Fetcher.Factory<AudioCover> {
        override fun create(
            data: AudioCover,
            options: Options,
            imageLoader: ImageLoader
        ): Fetcher? {
            return AudioCoverFetcher(
                loader = imageLoader,
                options = options,
                deezerService = deezerService,
                cover = data,
                downloadImage = preferences.getBoolean(
                    ALLOW_ONLINE_ALBUM_COVERS,
                    true
                ),
                imageSize = preferences.requireString(PREFERRED_IMAGE_SIZE, ImageSize.MEDIUM)
            )
        }
    }
}