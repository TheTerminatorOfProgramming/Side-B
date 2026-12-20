package com.ttop.audiodeck.coil.fetcher

import android.content.ContentResolver
import android.content.SharedPreferences
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.net.toUri
import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import com.kyant.taglib.TagLib
import com.ttop.audiodeck.coil.CustomArtistImageManager
import com.ttop.audiodeck.coil.model.ArtistImage
import com.ttop.audiodeck.data.local.library.LibraryContentUriCache
import com.ttop.audiodeck.data.local.room.LibraryDao
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.network.NetworkFeature
import com.ttop.audiodeck.data.repository.Repository
import com.ttop.audiodeck.util.ImageSize
import com.ttop.audiodeck.util.PREFERRED_IMAGE_SIZE
import com.ttop.audiodeck.util.Preferences.requireString
import okio.Path.Companion.toOkioPath
import okio.buffer
import okio.source
import java.io.InputStream
import kotlin.math.min

class ArtistImageFetcher(
    private val loader: ImageLoader,
    private val options: Options,
    private val customImageManager: CustomArtistImageManager,
    private val repository: Repository,
    private val image: ArtistImage,
    private val imageSize: String,
    private val libraryDao: LibraryDao? = null
) : Fetcher {

    companion object {
        // Maximum 4 queries per artist
        private const val MAX_RESULT_PER_PAGE = 5
        private const val MAX_RESULT_COUNT = 20
    }

    private val contentResolver: ContentResolver
        get() = options.context.contentResolver

    override suspend fun fetch(): FetchResult? {
        if (customImageManager.hasCustomImage(image)) {
            val imageFile = customImageManager.getCustomImageFile(image)
            if (imageFile?.isFile == true) {
                return SourceFetchResult(
                    source = ImageSource(imageFile.toOkioPath(), options.fileSystem),
                    mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(imageFile.extension),
                    dataSource = DataSource.DISK
                )
            }
        }

        if (!image.isNameUnknown && NetworkFeature.Images.Artists.isEnabled) {
            var revisedResults = 0
            var deezerArtist = repository.deezerArtist(image.name, MAX_RESULT_PER_PAGE, 0)
            val total = min(deezerArtist?.total ?: 0, MAX_RESULT_COUNT)
            while (deezerArtist != null && revisedResults < total) {
                val (matched, imageUrl) = deezerArtist.getBestImage(image.name, imageSize)
                if (matched) {
                    if (imageUrl != null) {
                        val data = loader.components.map(imageUrl, options)
                        val output = loader.components.newFetcher(data, options, loader)
                        val (fetcher) = checkNotNull(output) { "no supported fetcher for $imageUrl" }
                        return fetcher.fetch()
                    }
                    break
                }
                if (deezerArtist.result.isEmpty()) break
                revisedResults += deezerArtist.result.size
                if (revisedResults < total) {
                    deezerArtist = repository.deezerArtist(
                        name = image.name,
                        limit = min((total - revisedResults), MAX_RESULT_PER_PAGE),
                        index = revisedResults
                    )
                }
            }
        }

        check(image.id > 0 || image.id == Artist.VARIOUS_ARTISTS_ID) { "invalid artist ID (${image.id})" }
        val stream = openFallbackCoverStream() ?: return null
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

    private fun openFallbackCoverStream(): InputStream? {
        if (image.coverUri != Uri.EMPTY) {
            val embedded = runCatching {
                contentResolver.openFileDescriptor(image.coverUri, "r")?.use { fd ->
                    TagLib.getFrontCover(fd.dup().detachFd())?.data?.inputStream()
                }
            }.getOrNull()
            if (embedded != null) return embedded

            val mmrEmbedded = run {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(options.context, image.coverUri)
                    retriever.embeddedPicture?.takeIf { it.isNotEmpty() }?.inputStream()
                } catch (_: Throwable) {
                    null
                } finally {
                    runCatching { retriever.release() }
                }
            }
            if (mmrEmbedded != null) return mmrEmbedded
        }
        if (image.coverSongId > 0L) {
            val folderArt = LibraryContentUriCache.getFolderArtUri(image.coverSongId)
                ?: libraryDao?.getSongById(image.coverSongId)?.folderArtUri
                    ?.takeIf { it.isNotBlank() }
                    ?.let { runCatching { it.toUri() }.getOrNull() }
            if (folderArt != null) {
                return runCatching { contentResolver.openInputStream(folderArt) }.getOrNull()
            }
        }
        return null
    }

    class Factory(
        private val preferences: SharedPreferences,
        private val customImageManager: CustomArtistImageManager,
        private val repository: Repository,
        private val libraryDao: LibraryDao? = null
    ) : Fetcher.Factory<ArtistImage> {
        override fun create(
            data: ArtistImage,
            options: Options,
            imageLoader: ImageLoader
        ): Fetcher {
            return ArtistImageFetcher(
                loader = imageLoader,
                options = options,
                customImageManager = customImageManager,
                repository = repository,
                image = data,
                imageSize = preferences.requireString(PREFERRED_IMAGE_SIZE, ImageSize.MEDIUM),
                libraryDao = libraryDao
            )
        }
    }
}
