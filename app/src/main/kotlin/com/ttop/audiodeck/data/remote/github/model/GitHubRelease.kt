/*
 * Copyright (c) 2025 Christians Martínez Alvarado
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

package com.ttop.audiodeck.data.remote.github.model

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.Parcelable
import androidx.core.content.edit
import com.ttop.audiodeck.extensions.packageInfo
import com.ttop.audiodeck.extensions.utilities.sanitize
import io.github.g00fy2.versioncompare.Version
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import java.io.File
import java.util.Locale

@Parcelize
@Serializable
class GitHubRelease(
    val name: String,
    @SerialName("tag_name")
    val tag: String,
    @SerialName("html_url")
    val url: String,
    @SerialName("published_at")
    val date: String,
    val body: String,
    @SerialName("assets")
    val downloads: List<ReleaseAsset>,
) : Parcelable, KoinComponent {

    companion object {
        private const val IGNORED_RELEASE = "ignored_release"
        private const val DEFAULT_APK_NAME = "AudioDeck-update.apk"

        fun normalizeVersionString(rawVersion: String?): String? {
            val cleaned = rawVersion
                ?.filterNot { it.isLetter() }
                ?.trim()
                ?.trimStart('.')
                ?.trimEnd('.', '-', '_')
            return cleaned?.takeIf { it.isNotEmpty() }
        }

        fun isVersionNewer(candidateTag: String, installedVersionName: String?): Boolean {
            val normalizedInstalled = normalizeVersionString(installedVersionName) ?: return true
            val normalizedCandidate = normalizeVersionString(candidateTag) ?: candidateTag.trim()
            if (normalizedCandidate.isEmpty()) return false
            return runCatching {
                Version(normalizedCandidate) > Version(normalizedInstalled)
            }.getOrDefault(false)
        }
    }

    val hasApk: Boolean
        get() = downloads.any { it.isApk }

    fun isDownloadable(context: Context): Boolean {
        return hasApk && isNewer(context) && !isIgnored()
    }

    private fun isIgnored(): Boolean {
        return get<SharedPreferences>().getString(IGNORED_RELEASE, null) == tag
    }

    fun setIgnored() {
        get<SharedPreferences>().edit { putString(IGNORED_RELEASE, tag) }
    }

    fun isNewer(context: Context): Boolean {
        return try {
            val packageInfo = context.packageManager.packageInfo(context)
            isVersionNewer(this.tag, packageInfo?.versionName)
        } catch (_: PackageManager.NameNotFoundException) {
            true
        }
    }

    fun getBestApkAsset(supportedAbis: Array<String> = Build.SUPPORTED_ABIS): ReleaseAsset? {
        val apkAssets = downloads.filter { it.isApk }
        if (apkAssets.isEmpty()) return null

        val nonPlayAssets = apkAssets.filterNot { it.isPlayVariantAsset }
        val candidates = nonPlayAssets.ifEmpty { apkAssets }

        for (abi in supportedAbis) {
            candidates.firstOrNull { it.abi == abi }?.let { return it }
        }

        candidates.firstOrNull { it.abi == null }?.let { return it }

        return candidates.firstOrNull()
    }

    fun resolveApkFileName(asset: ReleaseAsset): String {
        val sanitized = File(asset.name).name.sanitize()
        return when {
            sanitized.isEmpty() -> DEFAULT_APK_NAME
            sanitized.endsWith(".apk", ignoreCase = true) -> sanitized
            else -> "$sanitized.apk"
        }
    }

    @Parcelize
    @Serializable
    class ReleaseAsset(
        val name: String,
        @SerialName("content_type")
        val contentType: String,
        val state: String,
        val size: Long,
        @SerialName("browser_download_url")
        val downloadUrl: String,
        val digest: String? = null,
    ) : Parcelable {

        val isApk: Boolean
            get() = (contentType == APK_MIME_TYPE) || name.endsWith(".apk", ignoreCase = true)

        val isPlayVariantAsset: Boolean
            get() = PLAY_VARIANT_REGEX.containsMatchIn(name)

        val abi: String?
            get() {
                return when {
                    name.contains("arm64-v8a") -> "arm64-v8a"
                    name.contains("armeabi-v7a") -> "armeabi-v7a"
                    name.contains("x86_64") -> "x86_64"
                    name.contains("x86") -> "x86"
                    else -> null // Universal APK
                }
            }

        val sha256Digest: String?
            get() {
                val raw = digest?.trim().orEmpty()
                if (!raw.startsWith(SHA256_PREFIX, ignoreCase = true)) return null
                val hex = raw.substring(SHA256_PREFIX.length).trim().lowercase(Locale.US)
                return hex.takeIf { SHA256_HEX_REGEX.matches(it) }
            }

        fun hasTrustedUrl(): Boolean = isTrustedUrl(downloadUrl)

        companion object {
            const val APK_MIME_TYPE = "application/vnd.android.package-archive"
            private const val SHA256_PREFIX = "sha256:"
            private val SHA256_HEX_REGEX = Regex("^[0-9a-f]{64}$")
            private val PLAY_VARIANT_REGEX = Regex("""(?i)(^|[\s._-])play([\s._-]|$)""")
            private val TRUSTED_HOSTS = setOf(
                "github.com",
                "objects.githubusercontent.com",
                "release-assets.githubusercontent.com",
                "github-releases.githubusercontent.com"
            )

            fun isTrustedUrl(url: String): Boolean {
                val parsed = url.toHttpUrlOrNull() ?: return false
                return parsed.isHttps && parsed.host.lowercase(Locale.US) in TRUSTED_HOSTS
            }
        }
    }
}
