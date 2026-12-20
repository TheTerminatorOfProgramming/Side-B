package com.ttop.audiodeck.data.local

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.os.Parcelable
import android.os.Process
import android.provider.MediaStore
import android.util.Log
import com.kyant.taglib.Picture
import com.kyant.taglib.TagLib
import com.ttop.audiodeck.data.local.library.CustomLibraryScanner
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.media.splitGenreNames
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.withContext
import kotlinx.parcelize.Parcelize
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.io.ByteArrayOutputStream

class MetadataWriter : KoinComponent {

    private val contentResolver: ContentResolver by inject()
    private val customLibraryScanner: CustomLibraryScanner by inject()
    private val lock = Any()

    private var properties = mapOf<String, String?>()
    private var pictureBitmap: Bitmap? = null
    private var pictureDeleted = false

    fun picture(pictureBitmap: Bitmap?) = synchronized(lock) {
        this.pictureBitmap = pictureBitmap
        this.pictureDeleted = false
    }

    fun pictureDeleted(pictureDeleted: Boolean) = synchronized(lock) {
        this.pictureDeleted = pictureDeleted
        this.pictureBitmap = if (pictureDeleted) null else pictureBitmap
    }

    fun propertyMap(propertyMap: Map<String, String?>) = synchronized(lock) {
        this.properties = propertyMap
    }

    suspend fun write(context: Context, target: EditTarget) = withContext(IO) {
        val results = mutableListOf<WriteResultInternal>()
        val picture = createPicture(target)
        for (content in target.contents) {
            val writableUri = MediaStoreUriResolver.resolveWritableUri(context, content.uri, content.path)
            val result = runCatching {
                contentResolver.openFileDescriptor(writableUri, "rw")?.use { fd ->
                    WriteResultInternal(
                        content = content,
                        pictureResult = writePicture(picture, fd),
                        propertiesResult = writePropertyMap(fd)
                    )
                } ?: WriteResultInternal(content)
            }
            if (result.isSuccess) {
                results.add(result.getOrThrow())
            } else {
                Log.e("MetadataWriter", "Failed to write metadata for ${content.uri} (resolved: $writableUri)", result.exceptionOrNull())
            }
        }
        val successContents = results.filter { it.isSuccess }.map { it.content }
        if (successContents.isNotEmpty()) {
            val reindexedIds = customLibraryScanner.reindexSongs(successContents.map { it.uri })
            val finalSuccessIds = reindexedIds.ifEmpty { successContents.map { it.id } }
            WriteResult(
                contents = successContents,
                successIds = finalSuccessIds
            )
        } else {
            WriteResult(emptyList())
        }
    }

    private fun createPicture(target: EditTarget): Picture? {
        val pictureBitmap = this.pictureBitmap
        if (target.artworkId == -1L || pictureBitmap == null) {
            return null
        }
        val byteArray = ByteArrayOutputStream(pictureBitmap.byteCount).use {
            pictureBitmap.compress(Bitmap.CompressFormat.JPEG, 100, it)
            it.toByteArray()
        }
        return Picture(
            data = byteArray,
            description = "Embedded Front Cover - AudioDeck",
            pictureType = "Front Cover",
            mimeType = "image/jpeg"
        )
    }

    private fun writePicture(picture: Picture?, fd: ParcelFileDescriptor): Result {
        if (picture == null) {
            if (pictureDeleted) {
                if (TagLib.savePictures(fd.dup().detachFd(), arrayOf())) {
                    return Result.Deleted
                }
            } else {
                return Result.None
            }
        } else {
            if (TagLib.savePictures(fd.dup().detachFd(), arrayOf(picture))) {
                return Result.Wrote
            }
        }
        return Result.Failed
    }

    private fun writePropertyMap(fd: ParcelFileDescriptor): Result {
        val currentProperties = TagLib.getMetadata(fd.dup().detachFd(), false)
            ?.propertyMap ?: hashMapOf()

        for ((key, newValueRaw) in properties) {
            val newValue = if (newValueRaw.isNullOrBlank()) {
                emptyArray()
            } else if (key.equals(MetadataReader.GENRE, ignoreCase = true)) {
                val genres = newValueRaw.splitGenreNames()
                if (genres.isEmpty()) emptyArray() else genres.toTypedArray()
            } else {
                arrayOf(newValueRaw.trim())
            }
            currentProperties[key] = newValue
        }

        // Preserve existing REPLAYGAIN_* tags while deduplicating case-variant duplicates
        // (e.g., replaygain_track_gain vs REPLAYGAIN_TRACK_GAIN) that TagLib can otherwise emit twice.
        val seenReplayGainKeys = HashSet<String>()
        val newProperties = hashMapOf<String, Array<String>>()
        for ((key, value) in currentProperties) {
            if (value.isEmpty()) continue
            if (key.startsWith("REPLAYGAIN_", ignoreCase = true)) {
                val canonicalKey = key.uppercase()
                if (seenReplayGainKeys.add(canonicalKey)) {
                    newProperties[canonicalKey] = value
                }
            } else {
                newProperties[key] = value
            }
        }

        return if (TagLib.savePropertyMap(fd.dup().detachFd(), newProperties)) {
            Result.Wrote
        } else {
            Result.Failed
        }
    }

    class WriteResult(
        val contents: List<EditTarget.Content>,
        val successIds: List<Long> = emptyList()
    ) {
        val isSuccess: Boolean
            get() = contents.isNotEmpty() && successIds.size == contents.size
    }

    private class WriteResultInternal(
        val content: EditTarget.Content,
        val pictureResult: Result = Result.Failed,
        val propertiesResult: Result = Result.Failed
    ) {
        val isSuccess: Boolean
            get() = pictureResult != Result.Failed && propertiesResult != Result.Failed
    }

    private enum class Result {
        None, Wrote, Deleted, Failed
    }
}

@Parcelize
data class EditTarget(
    val type: Type,
    val name: String,
    val id: Long,
    val artworkId: Long,
    val contents: List<Content>
) : Parcelable {

    val hasContent get() = contents.isNotEmpty()

    val hasArtwork get() = artworkId > -1

    val first get() = contents.first()

    @Parcelize
    data class Content(val id: Long, val uri: Uri, val path: String) : Parcelable

    enum class Type {
        Song, Artist, AlbumArtist, Album
    }

    companion object {
        val Empty = EditTarget(Type.Song, "", -1, -1, emptyList())

        fun song(song: Song) = EditTarget(
            type = Type.Song,
            name = song.title,
            id = song.id,
            artworkId = song.albumId,
            contents = listOf(Content(song.id, song.uri, song.data))
        )

        fun album(album: Album) = EditTarget(
            type = Type.Album,
            name = album.name,
            id = album.id,
            artworkId = album.id,
            contents = album.songs.map { Content(it.id, it.uri, it.data) }
        )

        fun artist(artist: Artist) = EditTarget(
            type = if (artist.isAlbumArtist) Type.AlbumArtist else Type.Artist,
            name = artist.name,
            id = artist.id,
            artworkId = -1,
            contents = artist.songs.map { Content(it.id, it.uri, it.data) }
        )
    }
}

object MediaStoreUriResolver {

    fun resolveWritableUri(context: Context, uri: Uri, path: String? = null): Uri {
        if (uri.scheme != ContentResolver.SCHEME_FILE) return uri
        val filePath = path?.takeIf { it.isNotBlank() } ?: uri.path ?: return uri
        return findMediaStoreAudioUri(context, filePath) ?: uri
    }

    fun collectUrisNeedingWritePermission(
        context: Context,
        contents: List<EditTarget.Content>
    ): List<Uri> = contents.mapNotNull { content ->
        val resolved = resolveWritableUri(context, content.uri, content.path)
        if (resolved.authority == MediaStore.AUTHORITY &&
            context.checkUriPermission(
                resolved,
                Process.myPid(),
                Process.myUid(),
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            resolved
        } else {
            null
        }
    }.distinct()

    @Suppress("DEPRECATION")
    private fun findMediaStoreAudioUri(context: Context, filePath: String): Uri? {
        return runCatching {
            val projection = arrayOf(MediaStore.Audio.Media._ID)
            val selection = "${MediaStore.Audio.Media.DATA} = ?"
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                arrayOf(filePath),
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val id = cursor.getLong(0)
                    ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                } else {
                    null
                }
            }
        }.getOrNull()
    }
}
