package com.ttop.audiodeck.coil

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.core.content.edit
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.ttop.audiodeck.coil.model.ArtistImage
import com.ttop.audiodeck.data.local.library.CustomLibraryScanner
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.extensions.resources.toJPG
import com.ttop.audiodeck.extensions.utilities.sanitize
import com.ttop.audiodeck.util.FileUtil
import kotlinx.coroutines.*
import java.io.File
import java.io.IOException
import java.util.Locale

class CustomArtistImageManager(
    private val context: Context,
    private val libraryScanner: CustomLibraryScanner
) {

    private val imagesPreferences by lazy {
        context.getSharedPreferences("custom_artist_images", Context.MODE_PRIVATE)
    }
    private val signaturesPreferences by lazy {
        context.getSharedPreferences("artist_signatures", Context.MODE_PRIVATE)
    }

    // shared prefs saves us many IO operations
    fun hasCustomImage(image: ArtistImage): Boolean {
        return imagesPreferences.getBoolean(image.getFileName(), false) || imagesPreferences.getBoolean(image.getLegacyFileName(), false)
    }

    fun getSignature(image: ArtistImage) =
        signaturesPreferences.getLong(image.name, 0).toString()

    fun getCustomImageFile(image: ArtistImage) =
        FileUtil.customArtistImagesDirectory()?.let { dir ->
            val file = File(dir, image.getFileName())
            if (file.exists()) file else File(dir, image.getLegacyFileName())
        }

    suspend fun setCustomImage(artist: Artist, uri: Uri): Boolean {
        return try {
            val result = SingletonImageLoader.get(context).execute(
                ImageRequest.Builder(context)
                    .data(uri)
                    .allowHardware(false)
                    .memoryCachePolicy(CachePolicy.DISABLED)
                    .size(MAX_BITMAP_SIZE)
                    .build()
            )
            result is SuccessResult && setCustomImage(artist, result.image.toBitmap())
        } catch (t: Throwable) {
            Log.e("CustomArtistImageManager", "Cannot set artist image", t)
            false
        }
    }

    private suspend fun setCustomImage(
        artist: Artist,
        bitmap: android.graphics.Bitmap
    ) = withContext(Dispatchers.IO) {
        val dir = FileUtil.customArtistImagesDirectory() ?: return@withContext false
        val imageFile = File(dir, artist.getFileName())
        val legacyFile = File(dir, artist.getLegacyFileName())
        try {
            imageFile.outputStream()
                .buffered()
                .use { stream -> bitmap.toJPG(100, stream) }
                .also { imageCreated ->
                    artist.updateHasImage(imageCreated)
                    if (imageCreated) {
                        if (legacyFile != imageFile && legacyFile.exists()) {
                            legacyFile.deleteQuietly()
                        }
                    } else {
                        imageFile.deleteQuietly()
                    }
                    libraryScanner.notifyLibraryChanged()
                }
        } catch (t: Throwable) {
            imageFile.deleteQuietly()
            Log.e("CustomArtistImageManager", "Cannot set artist image", t)
            false
        }
    }

    suspend fun removeCustomImage(artist: Artist): Boolean = withContext(Dispatchers.IO) {
        artist.updateHasImage(false)

        // trigger library change to force artist image reload
        libraryScanner.notifyLibraryChanged()

        val dir = FileUtil.customArtistImagesDirectory() ?: return@withContext false
        val primaryDeleted = File(dir, artist.getFileName()).let { it.exists() && it.deleteQuietly() }
        val legacyDeleted = File(dir, artist.getLegacyFileName()).let { it.exists() && it.deleteQuietly() }
        primaryDeleted || legacyDeleted
    }

    fun getImageFiles(): List<File> {
        val imagesDir = FileUtil.customArtistImagesDirectory()
        if (imagesDir != null) {
            return imagesDir.listFiles { it.extension == IMAGE_EXTENSION }
                ?.toList() ?: emptyList()
        }
        return emptyList()
    }

    private fun Artist.updateHasImage(hasImage: Boolean) {
        imagesPreferences.edit(true) {
            putBoolean(getFileName(), hasImage)
            remove(getLegacyFileName())
        }
        signaturesPreferences.edit(true) {
            putLong(name, System.currentTimeMillis())
        }
    }

    private fun Artist.getFileName(): String {
        return "${name}.$IMAGE_EXTENSION".sanitize()
    }

    private fun Artist.getLegacyFileName(): String {
        return String.format(Locale.US, "#%d#%s.$IMAGE_EXTENSION", id, name).sanitize()
    }

    private fun ArtistImage.getFileName(): String {
        return "${name}.$IMAGE_EXTENSION".sanitize()
    }

    private fun ArtistImage.getLegacyFileName(): String {
        return String.format(Locale.US, "#%d#%s.$IMAGE_EXTENSION", id, name).sanitize()
    }

    private fun File.deleteQuietly() = try {
        this.delete()
    } catch (e: IOException) {
        Log.e("CustomArtistImageManager", "Unable to delete file $this", e)
        false
    }

    companion object {
        private const val MAX_BITMAP_SIZE = 2048
        const val PREFERENCE_NAME = "custom_artist_images"
        private const val IMAGE_EXTENSION = "jpeg"
    }
}