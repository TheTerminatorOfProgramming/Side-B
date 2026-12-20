/*
 * Copyright (c) 2024 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ttop.audiodeck.data.local

import android.content.ContentResolver
import android.net.Uri
import java.io.IOException
import java.io.OutputStream

/**
 * Helper for writing binary/text payloads to ContentResolver document URIs (SAF).
 */
class MediaStoreWriter(private val contentResolver: ContentResolver) {

    class Result(val resultCode: Int, val uri: Uri? = null) {
        class Code {
            companion object {
                const val SUCCESS = 0
                const val NO_SCOPED_STORAGE = 1
                const val ERROR = 2
            }
        }
    }

    fun toContentResolver(
        contentUri: Uri?,
        dest: Uri,
        streamConsumer: (OutputStream) -> Boolean
    ): Result {
        try {
            contentResolver.openOutputStream(dest).use { outputStream ->
                if (outputStream != null && streamConsumer(outputStream)) {
                    if (contentUri != null) {
                        contentResolver.notifyChange(contentUri, null)
                    }
                    return Result(Result.Code.SUCCESS, dest)
                }
            }
        } catch (e: IOException) {
            e.printStackTrace()
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
        return Result(Result.Code.ERROR)
    }
}
