package com.ttop.audiodeck.coil.fetcher

import android.content.SharedPreferences
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import androidx.core.net.toUri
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
import com.ttop.audiodeck.data.local.library.LibraryContentUriCache
import com.ttop.audiodeck.data.local.room.LibraryDao
import com.ttop.audiodeck.data.model.network.NetworkFeature
import com.ttop.audiodeck.data.repository.Repository
import com.ttop.audiodeck.extensions.media.isArtistNameUnknown
import com.ttop.audiodeck.util.ImageSize
import com.ttop.audiodeck.util.PREFERRED_IMAGE_SIZE
import com.ttop.audiodeck.util.Preferences.requireString
import okio.buffer
import okio.source
import java.io.InputStream

class AudioCoverFetcher(
    private val loader: ImageLoader,
    private val options: Options,
    private val repository: Repository,
    private val libraryDao: LibraryDao,
    private val cover: AudioCover,
    private val imageSize: String
) : Fetcher {

    private val contentResolver get() = options.context.contentResolver

    override suspend fun fetch(): FetchResult? {
        val stream = try {
            openFolderArtStream() ?: openEmbeddedArtStream()
        } catch (e: Exception) {
            Log.e("AudioCoverFetcher", "Unable to decode cover image for ${cover.path}", e)
            null
        }

        if (stream == null &&
            !cover.artistName.isArtistNameUnknown() &&
            NetworkFeature.Images.Albums.isEnabled
        ) {
            val imageUrl = if (cover.isAlbum) {
                repository.deezerAlbum(cover.artistName, cover.albumName)?.getBestImage(cover.albumName, imageSize)
                    ?: repository.deezerTrack(cover.artistName, cover.title)?.getBestImage(imageSize)
            } else {
                repository.deezerTrack(cover.artistName, cover.title)?.getBestImage(imageSize)
            }
            if (imageUrl != null) {
                val data = loader.components.map(imageUrl, options)
                val output = loader.components.newFetcher(data, options, loader)
                val (fetcher) = checkNotNull(output) { "no supported fetcher for $imageUrl" }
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

    private fun openFolderArtStream(): InputStream? {
        if (!cover.isUseFolderArt) return null
        val safFolderArt = LibraryContentUriCache.getFolderArtUri(cover.songId)
            ?: resolveIndexedEntity()?.folderArtUri
                ?.takeIf { it.isNotBlank() }
                ?.toUri()
        if (safFolderArt != null) {
            runCatching { contentResolver.openInputStream(safFolderArt) }.getOrNull()?.let { return it }
        }
        return runCatching { AudioCoverUtils.fallback(cover.path, true) }.getOrNull()
    }

    private fun openEmbeddedArtStream(): InputStream? {
        val targetUri = cover.uri.takeIf { it != Uri.EMPTY }
            ?: LibraryContentUriCache.getUri(cover.songId)
            ?: resolveIndexedEntity()?.contentUri?.takeIf { it.isNotBlank() }?.toUri()
            ?: return null
        val tagLibArt = runCatching {
            contentResolver.openFileDescriptor(targetUri, "r")?.use { fd ->
                TagLib.getFrontCover(fd.dup().detachFd())?.data?.inputStream()
            }
        }.getOrNull()
        if (tagLibArt != null) return tagLibArt

        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(options.context, targetUri)
            retriever.embeddedPicture?.takeIf { it.isNotEmpty() }?.inputStream()
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun resolveIndexedEntity() = if (cover.songId > 0L) {
        runCatching { libraryDao.getSongById(cover.songId) }
            .getOrNull()
            ?.also { LibraryContentUriCache.put(it) }
    } else {
        null
    }

    class Factory(
        private val preferences: SharedPreferences,
        private val repository: Repository,
        private val libraryDao: LibraryDao
    ) : Fetcher.Factory<AudioCover> {
        override fun create(
            data: AudioCover,
            options: Options,
            imageLoader: ImageLoader
        ): Fetcher {
            return AudioCoverFetcher(
                loader = imageLoader,
                options = options,
                repository = repository,
                libraryDao = libraryDao,
                cover = data,
                imageSize = preferences.requireString(PREFERRED_IMAGE_SIZE, ImageSize.MEDIUM)
            )
        }
    }
}
