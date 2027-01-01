package com.ttop.audiodeck.ui.screen.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.net.toUri
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.data.remote.github.model.GitHubRelease
import com.ttop.audiodeck.extensions.packageInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed interface UpdateInstallState {
    data object Idle : UpdateInstallState

    data class Downloading(
        val release: GitHubRelease,
        val assetName: String,
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : UpdateInstallState {
        val progress: Float?
            get() = if (totalBytes > 0L) {
                (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            } else {
                null
            }

        val progressPercent: Int?
            get() = progress?.let { (it * 100f).toInt().coerceIn(0, 100) }
    }

    data class ReadyToInstall(
        val release: GitHubRelease,
        val apkFile: File,
        val installerLaunched: Boolean = false,
        val wasCancelledByUser: Boolean = false,
    ) : UpdateInstallState

    data class Installing(
        val release: GitHubRelease,
        val apkFile: File,
        val awaitingUserConfirmation: Boolean = false,
    ) : UpdateInstallState

    data class Installed(
        val release: GitHubRelease,
    ) : UpdateInstallState

    data class PermissionRequired(
        val release: GitHubRelease,
        val apkFile: File,
    ) : UpdateInstallState

    data class Failed(
        val release: GitHubRelease,
        val reason: UpdateFailureReason,
        val detailMessage: String? = null,
    ) : UpdateInstallState
}

enum class UpdateFailureReason {
    NO_APK_ASSET,
    UNTRUSTED_URL,
    NETWORK_ERROR,
    INSUFFICIENT_STORAGE,
    CHECKSUM_MISMATCH,
    PACKAGE_MISMATCH,
    INVALID_PACKAGE,
    INSTALLER_UNAVAILABLE,
    INSTALL_CONFLICT,
    INSTALL_INCOMPATIBLE,
    INSTALL_BLOCKED,
    INSTALL_FAILED,
    INSTALL_NOT_SUPPORTED
}

enum class InstallLaunchResult {
    LAUNCHED,
    PERMISSION_REQUIRED,
    FAILED,
    NO_PENDING_UPDATE
}

sealed interface ApkVerificationResult {
    data class Valid(
        val packageName: String,
        val versionName: String?,
        val versionCode: Long,
    ) : ApkVerificationResult

    data class ChecksumMismatch(
        val expectedSha256: String,
        val actualSha256: String,
    ) : ApkVerificationResult

    data class PackageMismatch(
        val expectedPackageName: String,
        val actualPackageName: String,
    ) : ApkVerificationResult

    data class InvalidPackage(
        val detail: String? = null,
    ) : ApkVerificationResult
}

interface ApkVerifier {
    fun verify(apkFile: File, expectedSha256: String?): ApkVerificationResult
    fun isOutdatedOrInvalidCachedApk(apkFile: File): Boolean
}

internal fun computeFileSha256(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(16 * 1024)
    FileInputStream(file).use { input ->
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            digest.update(buffer, 0, read)
        }
    }
    return digest.digest().joinToString(separator = "") { byte -> "%02x".format(byte) }
}

class AndroidApkVerifier(
    private val context: Context
) : ApkVerifier {

    override fun verify(apkFile: File, expectedSha256: String?): ApkVerificationResult {
        if (!apkFile.exists() || !apkFile.isFile || apkFile.length() <= 0L) {
            return ApkVerificationResult.InvalidPackage("APK file missing or empty")
        }

        if (!expectedSha256.isNullOrBlank()) {
            val actualSha256 = runCatching { computeFileSha256(apkFile) }.getOrNull()
                ?: return ApkVerificationResult.InvalidPackage("Could not compute APK checksum")
            if (!actualSha256.equals(expectedSha256, ignoreCase = true)) {
                return ApkVerificationResult.ChecksumMismatch(expectedSha256, actualSha256)
            }
        }

        val archiveInfo = context.packageManager.getPackageArchiveInfo(
            apkFile.absolutePath,
            PackageManager.PackageInfoFlags.of(0L)
        ) ?: return ApkVerificationResult.InvalidPackage("Could not parse APK archive")

        val actualPackageName = archiveInfo.packageName
        if (actualPackageName != context.packageName) {
            return ApkVerificationResult.PackageMismatch(
                expectedPackageName = context.packageName,
                actualPackageName = actualPackageName
            )
        }

        return ApkVerificationResult.Valid(
            packageName = actualPackageName,
            versionName = archiveInfo.versionName,
            versionCode = archiveInfo.longVersionCode
        )
    }

    override fun isOutdatedOrInvalidCachedApk(apkFile: File): Boolean {
        if (!apkFile.exists() || !apkFile.isFile || apkFile.length() <= 0L) return true
        val archiveInfo = context.packageManager.getPackageArchiveInfo(
            apkFile.absolutePath,
            PackageManager.PackageInfoFlags.of(0L)
        ) ?: return true

        if (archiveInfo.packageName != context.packageName) return true

        val installedInfo = runCatching { context.packageManager.packageInfo(context) }.getOrNull()
            ?: return false

        val archiveVersionName = archiveInfo.versionName
        val isVersionNewer = if (!archiveVersionName.isNullOrBlank()) {
            GitHubRelease.isVersionNewer(archiveVersionName, installedInfo.versionName)
        } else {
            false
        }
        return archiveInfo.longVersionCode <= installedInfo.longVersionCode && !isVersionNewer
    }
}

class UntrustedUpdateUrlException(val url: String) : IOException("Refusing update download from untrusted URL: $url")

fun interface UpdateDownloader {
    suspend fun download(
        url: String,
        destinationFile: File,
        expectedSize: Long,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    )
}

interface ApkInstaller {
    fun canRequestPackageInstalls(context: Context): Boolean
    fun createUnknownSourcesIntent(context: Context): Intent
    suspend fun commitInstallSession(context: Context, apkFile: File): Result<Unit>
    fun launchConfirmation(context: Context, confirmIntent: Intent): Result<Unit>
}

object AndroidApkInstaller : ApkInstaller {
    private const val SESSION_ENTRY_NAME = "side-b_update.apk"
    private const val COPY_BUFFER_SIZE = 32 * 1024

    override fun canRequestPackageInstalls(context: Context): Boolean {
        return context.packageManager.canRequestPackageInstalls()
    }

    override fun createUnknownSourcesIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            "package:${context.packageName}".toUri()
        )
    }

    override suspend fun commitInstallSession(context: Context, apkFile: File): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val appContext = context.applicationContext
                val packageInstaller = appContext.packageManager.packageInstaller

                // Clean up any stale uncommitted sessions from prior interrupted attempts.
                packageInstaller.mySessions.forEach { info ->
                    if (!info.isCommitted) {
                        runCatching { packageInstaller.abandonSession(info.sessionId) }
                    }
                }

                val apkLength = apkFile.length()
                val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                    setAppPackageName(appContext.packageName)
                    setSize(apkLength)
                    setInstallReason(PackageManager.INSTALL_REASON_USER)
                }

                val sessionId = packageInstaller.createSession(params)
                val session = packageInstaller.openSession(sessionId)
                try {
                    FileInputStream(apkFile).use { input ->
                        session.openWrite(SESSION_ENTRY_NAME, 0L, apkLength).use { output ->
                            val buffer = ByteArray(COPY_BUFFER_SIZE)
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                            }
                            session.fsync(output)
                        }
                    }

                    val callbackIntent = Intent(appContext, UpdateInstallStatusReceiver::class.java)
                    val pendingIntent = PendingIntent.getBroadcast(
                        appContext,
                        sessionId,
                        callbackIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                    )
                    session.commit(pendingIntent.intentSender)
                } catch (throwable: Throwable) {
                    runCatching { session.abandon() }
                    throw throwable
                } finally {
                    runCatching { session.close() }
                }
            }
        }

    override fun launchConfirmation(context: Context, confirmIntent: Intent): Result<Unit> = runCatching {
        val intentToLaunch = Intent(confirmIntent).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intentToLaunch)
    }
}

class OkHttpUpdateDownloader(
    baseClient: OkHttpClient,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val urlValidator: (String) -> Boolean = GitHubRelease.ReleaseAsset::isTrustedUrl
) : UpdateDownloader {

    private val client: OkHttpClient = baseClient.newBuilder()
        .cache(null)
        .followRedirects(followRedirects = false)
        .followSslRedirects(followProtocolRedirects = false)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    override suspend fun download(
        url: String,
        destinationFile: File,
        expectedSize: Long,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ) = withContext(ioDispatcher) {
        val parentDir = destinationFile.parentFile
        if ((parentDir != null) && !parentDir.exists() && !parentDir.mkdirs()) {
            throw IOException("Could not create updates directory: ${parentDir.absolutePath}")
        }

        val tempFile = File(parentDir, "${destinationFile.name}$PART_SUFFIX")
        if (tempFile.exists()) {
            tempFile.delete()
        }

        val response = executeFollowingTrustedRedirects(url)
        try {
            val body = response.body
            val contentLength = body.contentLength()
            val totalBytes = when {
                contentLength > 0L -> contentLength
                expectedSize > 0L -> expectedSize
                else -> -1L
            }

            onProgress(0L, totalBytes)

            var downloadedBytes = 0L
            var lastProgressEmitTime = 0L
            val buffer = ByteArray(BUFFER_SIZE)

            body.byteStream().use { input ->
                FileOutputStream(tempFile).use { output ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read

                        val now = System.currentTimeMillis()
                        if ((now - lastProgressEmitTime >= PROGRESS_EMIT_INTERVAL_MS) ||
                            (totalBytes in 1L..downloadedBytes)
                        ) {
                            lastProgressEmitTime = now
                            onProgress(downloadedBytes, totalBytes)
                        }
                    }
                    output.flush()
                }
            }

            if (downloadedBytes <= 0L) {
                throw IOException("Downloaded APK file is empty")
            }
            if (contentLength > 0L && downloadedBytes != contentLength) {
                throw IOException("Incomplete APK download: expected $contentLength bytes, got $downloadedBytes")
            }

            onProgress(downloadedBytes, totalBytes.takeIf { it > 0L } ?: downloadedBytes)

            if (destinationFile.exists() && !destinationFile.delete()) {
                throw IOException("Could not replace existing update file")
            }
            if (!tempFile.renameTo(destinationFile)) {
                tempFile.copyTo(destinationFile, overwrite = true)
                tempFile.delete()
            }
        } catch (throwable: Throwable) {
            tempFile.delete()
            throw throwable
        } finally {
            response.close()
        }
    }

    private suspend fun executeFollowingTrustedRedirects(initialUrl: String): Response {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS + 1) { redirectCount ->
            if (!urlValidator(currentUrl)) {
                throw UntrustedUpdateUrlException(currentUrl)
            }

            val request = Request.Builder()
                .url(currentUrl)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("Accept", "application/octet-stream, ${GitHubRelease.ReleaseAsset.APK_MIME_TYPE}")
                .build()

            val response = client.newCall(request).awaitResponse()
            if (response.code in REDIRECT_CODES) {
                val location = response.header("Location")
                val resolvedUrl = location?.let { response.request.url.resolve(it)?.toString() }
                response.close()
                if (resolvedUrl.isNullOrBlank()) {
                    throw IOException("Redirect response missing valid Location header")
                }
                if (redirectCount >= MAX_REDIRECTS) {
                    throw IOException("Too many redirects while downloading update")
                }
                currentUrl = resolvedUrl
            } else {
                if (!response.isSuccessful) {
                    val code = response.code
                    response.close()
                    throw IOException("Update download failed with HTTP $code")
                }
                return response
            }
        }
        throw IOException("Too many redirects while downloading update")
    }

    private suspend fun Call.awaitResponse(): Response = suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation { cancel() }
        enqueue(
            object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (!continuation.isCancelled) {
                        continuation.resumeWithException(e)
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    if (continuation.isCancelled) {
                        response.close()
                    } else {
                        continuation.resume(response)
                    }
                }
            }
        )
    }

    companion object {
        private const val MAX_REDIRECTS = 5
        private const val BUFFER_SIZE = 16 * 1024
        private const val PROGRESS_EMIT_INTERVAL_MS = 100L
        const val PART_SUFFIX = ".part"
        private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
    }
}

class UpdateManager(
    private val updatesDir: File,
    private val downloader: UpdateDownloader,
    private val apkVerifier: ApkVerifier,
    private val apkInstaller: ApkInstaller = AndroidApkInstaller,
    private val notifier: UpdateNotifier = NoOpUpdateNotifier,
    private val isSelfUpdateSupported: Boolean = !BuildConfig.BUILD_TYPE.equals("playRelease", ignoreCase = true),
    private val supportedAbisProvider: () -> Array<String> = { Build.SUPPORTED_ABIS },
    private val usableSpaceProvider: (File) -> Long = { dir ->
        if (!dir.exists()) dir.mkdirs()
        dir.usableSpace
    },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + ioDispatcher)
) {

    private val _state = MutableStateFlow<UpdateInstallState>(UpdateInstallState.Idle)
    val state: StateFlow<UpdateInstallState> = _state.asStateFlow()

    @Volatile
    private var activeDownloadJob: Job? = null

    @Volatile
    private var activeInstallJob: Job? = null

    init {
        cleanupOutdatedCachedUpdates()
    }

    private fun setState(newState: UpdateInstallState) {
        _state.value = newState
        notifier.onStateChanged(newState)
    }

    fun startDownload(release: GitHubRelease) {
        if (!isSelfUpdateSupported) {
            setState(UpdateInstallState.Failed(release, UpdateFailureReason.INSTALL_NOT_SUPPORTED))
            return
        }

        val current = _state.value
        if (current is UpdateInstallState.Downloading &&
            current.release.tag == release.tag &&
            activeDownloadJob?.isActive == true
        ) {
            return
        }
        if (current is UpdateInstallState.Installing && current.release.tag == release.tag) {
            return
        }

        val asset = release.getBestApkAsset(supportedAbisProvider())
        if (asset == null) {
            Log.w(TAG, "Cannot download update ${release.tag} with no APK asset")
            setState(UpdateInstallState.Failed(release, UpdateFailureReason.NO_APK_ASSET))
            return
        }

        if (!asset.hasTrustedUrl()) {
            Log.w(TAG, "Refusing update asset from untrusted origin: ${asset.downloadUrl}")
            setState(UpdateInstallState.Failed(release, UpdateFailureReason.UNTRUSTED_URL))
            return
        }

        val fileName = release.resolveApkFileName(asset)
        val destinationFile = File(updatesDir, fileName)
        val expectedSha256 = asset.sha256Digest

        activeDownloadJob?.cancel()
        activeDownloadJob = scope.launch(ioDispatcher) {
            try {
                if (isCachedApkValid(destinationFile, asset.size, expectedSha256)) {
                    cleanupStaleFiles(keepFile = destinationFile)
                    setState(
                        UpdateInstallState.ReadyToInstall(
                            release = release,
                            apkFile = destinationFile,
                            installerLaunched = false,
                            wasCancelledByUser = false
                        )
                    )
                    return@launch
                }

                cleanupStaleFiles(keepFile = null)

                val requiredBytes = requiredStorageBytes(asset.size)
                val availableBytes = usableSpaceProvider(updatesDir)
                if (availableBytes in 0L until requiredBytes) {
                    Log.w(TAG, "Insufficient storage for update: available=$availableBytes required=$requiredBytes")
                    setState(UpdateInstallState.Failed(release, UpdateFailureReason.INSUFFICIENT_STORAGE))
                    return@launch
                }

                setState(
                    UpdateInstallState.Downloading(
                        release = release,
                        assetName = fileName,
                        downloadedBytes = 0L,
                        totalBytes = asset.size
                    )
                )

                downloader.download(
                    url = asset.downloadUrl,
                    destinationFile = destinationFile,
                    expectedSize = asset.size
                ) { downloadedBytes, totalBytes ->
                    setState(
                        UpdateInstallState.Downloading(
                            release = release,
                            assetName = fileName,
                            downloadedBytes = downloadedBytes,
                            totalBytes = totalBytes
                        )
                    )
                }

                when (val verification = apkVerifier.verify(destinationFile, expectedSha256)) {
                    is ApkVerificationResult.Valid -> {
                        setState(
                            UpdateInstallState.ReadyToInstall(
                                release = release,
                                apkFile = destinationFile,
                                installerLaunched = false,
                                wasCancelledByUser = false
                            )
                        )
                    }

                    is ApkVerificationResult.ChecksumMismatch -> {
                        destinationFile.delete()
                        Log.w(TAG, "APK SHA-256 mismatch: expected=${verification.expectedSha256} actual=${verification.actualSha256}")
                        setState(UpdateInstallState.Failed(release, UpdateFailureReason.CHECKSUM_MISMATCH))
                    }

                    is ApkVerificationResult.PackageMismatch -> {
                        destinationFile.delete()
                        Log.w(TAG, "APK package mismatch: expected=${verification.expectedPackageName} actual=${verification.actualPackageName}")
                        setState(UpdateInstallState.Failed(release, UpdateFailureReason.PACKAGE_MISMATCH))
                    }

                    is ApkVerificationResult.InvalidPackage -> {
                        destinationFile.delete()
                        Log.w(TAG, "Invalid APK package: ${verification.detail}")
                        setState(
                            UpdateInstallState.Failed(
                                release = release,
                                reason = UpdateFailureReason.INVALID_PACKAGE,
                                detailMessage = verification.detail
                            )
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                if (activeDownloadJob === coroutineContext[Job]) {
                    cleanupPartFiles()
                    if (_state.value is UpdateInstallState.Downloading) {
                        setState(UpdateInstallState.Idle)
                    }
                } else {
                    val ownPartFile = File(updatesDir, "${destinationFile.name}${OkHttpUpdateDownloader.PART_SUFFIX}")
                    if (ownPartFile.exists() && (_state.value as? UpdateInstallState.Downloading)?.assetName != fileName) {
                        ownPartFile.delete()
                    }
                }
                throw cancelled
            } catch (untrusted: UntrustedUpdateUrlException) {
                Log.w(TAG, "Blocked untrusted redirect during update download", untrusted)
                setState(
                    UpdateInstallState.Failed(
                        release = release,
                        reason = UpdateFailureReason.UNTRUSTED_URL,
                        detailMessage = untrusted.localizedMessage
                    )
                )
            } catch (error: Exception) {
                Log.e(TAG, "Failed to download update ${release.tag}", error)
                setState(
                    UpdateInstallState.Failed(
                        release = release,
                        reason = UpdateFailureReason.NETWORK_ERROR,
                        detailMessage = error.localizedMessage
                    )
                )
            }
        }
    }

    fun cancelDownload() {
        activeDownloadJob?.cancel()
        activeDownloadJob = null
        scope.launch(ioDispatcher) {
            cleanupPartFiles()
        }
        if (_state.value is UpdateInstallState.Downloading) {
            setState(UpdateInstallState.Idle)
        }
    }

    fun installDownloadedUpdate(context: Context): InstallLaunchResult {
        val (release, apkFile) = when (val current = _state.value) {
            is UpdateInstallState.ReadyToInstall -> current.release to current.apkFile
            is UpdateInstallState.PermissionRequired -> current.release to current.apkFile
            is UpdateInstallState.Installing -> {
                if (current.awaitingUserConfirmation) {
                    current.release to current.apkFile
                } else {
                    return InstallLaunchResult.LAUNCHED
                }
            }
            else -> return InstallLaunchResult.NO_PENDING_UPDATE
        }

        if (!isSelfUpdateSupported) {
            setState(UpdateInstallState.Failed(release, UpdateFailureReason.INSTALL_NOT_SUPPORTED))
            return InstallLaunchResult.FAILED
        }

        if (!apkFile.exists() || apkFile.length() <= 0L) {
            setState(UpdateInstallState.Failed(release, UpdateFailureReason.INVALID_PACKAGE))
            return InstallLaunchResult.FAILED
        }

        if (!apkInstaller.canRequestPackageInstalls(context)) {
            setState(UpdateInstallState.PermissionRequired(release, apkFile))
            return InstallLaunchResult.PERMISSION_REQUIRED
        }

        val appContext = context.applicationContext ?: context
        setState(
            UpdateInstallState.Installing(
                release = release,
                apkFile = apkFile,
                awaitingUserConfirmation = false
            )
        )

        activeInstallJob?.cancel()
        activeInstallJob = scope.launch(ioDispatcher) {
            val commitResult = apkInstaller.commitInstallSession(appContext, apkFile)
            if (commitResult.isFailure) {
                val error = commitResult.exceptionOrNull()
                if (error is CancellationException) throw error
                Log.e(TAG, "Failed to commit PackageInstaller session", error)
                setState(
                    UpdateInstallState.Failed(
                        release = release,
                        reason = UpdateFailureReason.INSTALLER_UNAVAILABLE,
                        detailMessage = error?.localizedMessage
                    )
                )
            }
        }
        return InstallLaunchResult.LAUNCHED
    }

    fun onInstallStatusCallback(
        context: Context,
        status: Int,
        statusMessage: String?,
        confirmIntent: Intent?
    ) {
        val current = _state.value
        val release = current.releaseOrNull() ?: return
        val apkFile = current.apkFileOrNull()

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                if (confirmIntent == null) {
                    setState(
                        UpdateInstallState.Failed(
                            release = release,
                            reason = UpdateFailureReason.INSTALLER_UNAVAILABLE,
                            detailMessage = statusMessage
                        )
                    )
                    return
                }
                if (apkFile != null) {
                    setState(
                        UpdateInstallState.Installing(
                            release = release,
                            apkFile = apkFile,
                            awaitingUserConfirmation = true
                        )
                    )
                }
                val launchResult = apkInstaller.launchConfirmation(context, confirmIntent)
                if (launchResult.isFailure) {
                    val error = launchResult.exceptionOrNull()
                    Log.e(TAG, "Failed to launch PackageInstaller confirmation UI", error)
                    setState(
                        UpdateInstallState.Failed(
                            release = release,
                            reason = UpdateFailureReason.INSTALLER_UNAVAILABLE,
                            detailMessage = error?.localizedMessage ?: statusMessage
                        )
                    )
                }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                scope.launch(ioDispatcher) {
                    cleanupStaleFiles(keepFile = null)
                }
                setState(UpdateInstallState.Installed(release))
            }

            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                if (apkFile != null && apkFile.exists()) {
                    setState(
                        UpdateInstallState.ReadyToInstall(
                            release = release,
                            apkFile = apkFile,
                            installerLaunched = false,
                            wasCancelledByUser = true
                        )
                    )
                } else {
                    setState(UpdateInstallState.Idle)
                }
            }

            else -> {
                val reason = mapPackageInstallerStatusToFailure(status)
                Log.e(TAG, "PackageInstaller failed with status=$status reason=$reason message=$statusMessage")
                setState(
                    UpdateInstallState.Failed(
                        release = release,
                        reason = reason,
                        detailMessage = statusMessage
                    )
                )
            }
        }
    }

    fun onPermissionResult(context: Context): InstallLaunchResult {
        if (_state.value !is UpdateInstallState.PermissionRequired) {
            return InstallLaunchResult.NO_PENDING_UPDATE
        }
        return if (apkInstaller.canRequestPackageInstalls(context)) {
            installDownloadedUpdate(context)
        } else {
            InstallLaunchResult.PERMISSION_REQUIRED
        }
    }

    fun createUnknownSourcesSettingsIntent(context: Context): Intent {
        return apkInstaller.createUnknownSourcesIntent(context)
    }

    fun cleanupCachedUpdates() {
        if (activeDownloadJob?.isActive == true || activeInstallJob?.isActive == true) return
        scope.launch(ioDispatcher) {
            cleanupStaleFiles(keepFile = null)
        }
        val current = _state.value
        if (current !is UpdateInstallState.Downloading && current !is UpdateInstallState.Installing) {
            setState(UpdateInstallState.Idle)
        }
    }

    fun cleanupOutdatedCachedUpdates() {
        if (activeDownloadJob?.isActive == true || activeInstallJob?.isActive == true) return
        scope.launch(ioDispatcher) {
            updatesDir.listFiles()?.forEach { file ->
                if (!file.isFile) return@forEach
                val shouldDelete = file.name.endsWith(OkHttpUpdateDownloader.PART_SUFFIX) ||
                    (file.name.endsWith(".apk", ignoreCase = true) && apkVerifier.isOutdatedOrInvalidCachedApk(file))
                if (shouldDelete) {
                    file.delete()
                }
            }
        }
    }

    private fun isCachedApkValid(file: File, expectedSize: Long, expectedSha256: String?): Boolean {
        if (!file.exists() || !file.isFile) return false
        val length = file.length()
        if (length <= 0L) return false
        if (expectedSize > 0L && length != expectedSize) return false
        return apkVerifier.verify(file, expectedSha256) is ApkVerificationResult.Valid
    }

    private fun cleanupPartFiles() {
        updatesDir.listFiles()?.forEach { file ->
            if (file.isFile && file.name.endsWith(OkHttpUpdateDownloader.PART_SUFFIX)) {
                file.delete()
            }
        }
    }

    private fun cleanupStaleFiles(keepFile: File?) {
        val keepPath = keepFile?.absolutePath
        updatesDir.listFiles()?.forEach { file ->
            if (file.isFile && file.absolutePath != keepPath) {
                file.delete()
            }
        }
    }

    companion object {
        private const val TAG = "UpdateManager"
        internal const val STORAGE_BUFFER_BYTES = 16L * 1024 * 1024
        internal const val MIN_FALLBACK_STORAGE_BYTES = 64L * 1024 * 1024

        internal fun requiredStorageBytes(assetSize: Long): Long {
            return if (assetSize > 0L) assetSize + STORAGE_BUFFER_BYTES else MIN_FALLBACK_STORAGE_BYTES
        }

        internal fun mapPackageInstallerStatusToFailure(status: Int): UpdateFailureReason = when (status) {
            PackageInstaller.STATUS_FAILURE_CONFLICT -> UpdateFailureReason.INSTALL_CONFLICT
            PackageInstaller.STATUS_FAILURE_STORAGE -> UpdateFailureReason.INSUFFICIENT_STORAGE
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> UpdateFailureReason.INSTALL_INCOMPATIBLE
            PackageInstaller.STATUS_FAILURE_INVALID -> UpdateFailureReason.INVALID_PACKAGE
            PackageInstaller.STATUS_FAILURE_BLOCKED -> UpdateFailureReason.INSTALL_BLOCKED
            else -> UpdateFailureReason.INSTALL_FAILED
        }
    }
}

internal fun UpdateInstallState.releaseOrNull(): GitHubRelease? = when (this) {
    is UpdateInstallState.Idle -> null
    is UpdateInstallState.Downloading -> release
    is UpdateInstallState.ReadyToInstall -> release
    is UpdateInstallState.Installing -> release
    is UpdateInstallState.Installed -> release
    is UpdateInstallState.PermissionRequired -> release
    is UpdateInstallState.Failed -> release
}

internal fun UpdateInstallState.apkFileOrNull(): File? = when (this) {
    is UpdateInstallState.ReadyToInstall -> apkFile
    is UpdateInstallState.Installing -> apkFile
    is UpdateInstallState.PermissionRequired -> apkFile
    else -> null
}
