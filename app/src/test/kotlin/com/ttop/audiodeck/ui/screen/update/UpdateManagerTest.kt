package com.ttop.audiodeck.ui.screen.update

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageInstaller
import com.ttop.audiodeck.data.remote.github.model.GitHubRelease
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files

class UpdateManagerTest {

    private lateinit var tempDir: File
    private lateinit var testScope: CoroutineScope
    private val stubContext: Context = ContextWrapper(null)

    @Before
    fun setUp() {
        tempDir = Files.createTempDirectory("audiodeck-update-test").toFile()
        testScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        testScope.cancel()
        tempDir.deleteRecursively()
    }

    @Test
    fun `getBestApkAsset prefers device abi, skips PLAY variant assets, and falls back to universal`() {
        val playArm64 = apkAsset("AudioDeck-3.4.0 PLAY-arm64-v8a.apk")
        val arm64 = apkAsset("AudioDeck-3.4.0-arm64-v8a.apk")
        val arm32 = apkAsset("AudioDeck-3.4.0-armeabi-v7a.apk")
        val universal = apkAsset("AudioDeck-3.4.0-universal.apk")
        val checksums = GitHubRelease.ReleaseAsset(
            name = "SHA256SUMS.txt",
            contentType = "text/plain",
            state = "uploaded",
            size = 128L,
            downloadUrl = "https://github.com/TheTerminatorOfProgramming/AudioDeckReleases/releases/download/3.4.0/SHA256SUMS.txt"
        )
        val release = sampleRelease(downloads = listOf(checksums, playArm64, arm32, universal, arm64))

        assertTrue(playArm64.isPlayVariantAsset)
        assertFalse(arm64.isPlayVariantAsset)
        assertEquals(arm64, release.getBestApkAsset(arrayOf("arm64-v8a", "armeabi-v7a")))
        assertEquals(universal, release.getBestApkAsset(arrayOf("x86_64")))
    }

    @Test
    fun `isVersionNewer normalizes beta and alpha suffixes cleanly`() {
        assertEquals("3.3.0", GitHubRelease.normalizeVersionString("3.3.0 BETA"))
        assertEquals("3.3.0", GitHubRelease.normalizeVersionString("3.3.0 ALPHA"))
        assertEquals("3.4.0", GitHubRelease.normalizeVersionString("v3.4.0"))

        assertTrue(GitHubRelease.isVersionNewer("3.4.0", "3.3.0 BETA"))
        assertTrue(GitHubRelease.isVersionNewer("v3.4.0", "3.3.0 ALPHA"))
        assertFalse(GitHubRelease.isVersionNewer("3.3.0", "3.3.0 BETA"))
        assertFalse(GitHubRelease.isVersionNewer("3.2.0", "3.3.0"))
    }

    @Test
    fun `release asset parses valid sha256 digest and rejects malformed digests`() {
        val validHex = "A".repeat(64)
        val asset = apkAsset("AudioDeck-3.4.0-arm64-v8a.apk", digest = "sha256:$validHex")
        assertEquals(validHex.lowercase(), asset.sha256Digest)

        val wrongPrefix = apkAsset("AudioDeck-3.4.0-arm64-v8a.apk", digest = "md5:$validHex")
        assertNull(wrongPrefix.sha256Digest)

        val shortDigest = apkAsset("AudioDeck-3.4.0-arm64-v8a.apk", digest = "sha256:1234")
        assertNull(shortDigest.sha256Digest)
    }

    @Test
    fun `computeFileSha256 matches expected sha256 hex`() {
        val file = File(tempDir, "sample.apk").apply { writeText("abc") }
        // Standard NIST FIPS 180-4 SHA-256("abc")
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            computeFileSha256(file)
        )
    }

    @Test
    fun `release asset recognizes apk by extension even when content type is octet stream`() {
        val octetApk = GitHubRelease.ReleaseAsset(
            name = "AudioDeck-3.4.0-arm64-v8a.apk",
            contentType = "application/octet-stream",
            state = "uploaded",
            size = 1024L,
            downloadUrl = "https://github.com/TheTerminatorOfProgramming/AudioDeckReleases/releases/download/3.4.0/AudioDeck-3.4.0-arm64-v8a.apk"
        )
        assertTrue(octetApk.isApk)
    }

    @Test
    fun `isTrustedUrl allows only https github release hosts`() {
        assertTrue(GitHubRelease.ReleaseAsset.isTrustedUrl("https://github.com/org/repo/releases/download/v1/app.apk"))
        assertTrue(GitHubRelease.ReleaseAsset.isTrustedUrl("https://objects.githubusercontent.com/github-production-release-asset/app.apk"))
        assertTrue(GitHubRelease.ReleaseAsset.isTrustedUrl("https://release-assets.githubusercontent.com/github-production-release-asset/app.apk"))
        assertTrue(GitHubRelease.ReleaseAsset.isTrustedUrl("https://github-releases.githubusercontent.com/app.apk"))

        assertFalse(GitHubRelease.ReleaseAsset.isTrustedUrl("http://github.com/org/repo/releases/download/v1/app.apk"))
        assertFalse(GitHubRelease.ReleaseAsset.isTrustedUrl("https://evil.example.com/app.apk"))
        assertFalse(GitHubRelease.ReleaseAsset.isTrustedUrl("https://github.com.evil.example/app.apk"))
        assertFalse(GitHubRelease.ReleaseAsset.isTrustedUrl("not a url"))
    }

    @Test
    fun `resolveApkFileName sanitizes traversal and ensures apk suffix`() {
        val release = sampleRelease()
        val traversalAsset = apkAsset("../nested/AudioDeck-3.4.0.apk")
        assertEquals("AudioDeck-3.4.0.apk", release.resolveApkFileName(traversalAsset))

        val noExtensionAsset = apkAsset("AudioDeck-3.4.0")
        assertEquals("AudioDeck-3.4.0.apk", release.resolveApkFileName(noExtensionAsset))
    }

    @Test
    fun `downloading progress computes determinate and indeterminate percentages`() {
        val release = sampleRelease()
        val determinate = UpdateInstallState.Downloading(
            release = release,
            assetName = "update.apk",
            downloadedBytes = 50L,
            totalBytes = 200L
        )
        assertEquals(0.25f, determinate.progress)
        assertEquals(25, determinate.progressPercent)

        val indeterminate = UpdateInstallState.Downloading(
            release = release,
            assetName = "update.apk",
            downloadedBytes = 50L,
            totalBytes = -1L
        )
        assertNull(indeterminate.progress)
        assertNull(indeterminate.progressPercent)
    }

    @Test
    fun `download completes, verifies apk, commits PackageInstaller session, and handles callbacks`() = runBlocking {
        val staleApk = File(tempDir, "AudioDeck-3.2.0-arm64-v8a.apk").apply { writeText("old") }
        val installer = FakeApkInstaller(canInstall = true)
        val notifier = RecordingUpdateNotifier()
        val payload = "fake-apk-bytes".toByteArray()
        val release = sampleRelease(
            downloads = listOf(apkAsset("AudioDeck-3.4.0-arm64-v8a.apk", size = payload.size.toLong()))
        )

        val manager = createManager(
            downloader = { _, destination, expectedSize, onProgress ->
                onProgress(payload.size / 2L, expectedSize)
                destination.writeBytes(payload)
                onProgress(payload.size.toLong(), expectedSize)
            },
            apkInstaller = installer,
            notifier = notifier
        )

        manager.startDownload(release)

        val readyState = manager.state.value as UpdateInstallState.ReadyToInstall
        assertFalse(readyState.installerLaunched)
        assertFalse(readyState.wasCancelledByUser)
        assertTrue(readyState.apkFile.exists())
        assertFalse(staleApk.exists())

        val result = manager.installDownloadedUpdate(stubContext)
        assertEquals(InstallLaunchResult.LAUNCHED, result)
        assertEquals(listOf(readyState.apkFile), installer.committedFiles)

        val installingState = manager.state.value as UpdateInstallState.Installing
        assertFalse(installingState.awaitingUserConfirmation)

        // PackageInstaller requests user confirmation
        val confirmIntent = Intent("com.example.CONFIRM_INSTALL")
        manager.onInstallStatusCallback(
            context = stubContext,
            status = PackageInstaller.STATUS_PENDING_USER_ACTION,
            statusMessage = null,
            confirmIntent = confirmIntent
        )
        assertEquals(1, installer.launchedConfirmations.size)
        assertTrue((manager.state.value as UpdateInstallState.Installing).awaitingUserConfirmation)

        // User cancels confirmation prompt -> keeps APK ready for retry without auto-looping
        manager.onInstallStatusCallback(
            context = stubContext,
            status = PackageInstaller.STATUS_FAILURE_ABORTED,
            statusMessage = "User cancelled",
            confirmIntent = null
        )
        val cancelledReady = manager.state.value as UpdateInstallState.ReadyToInstall
        assertTrue(cancelledReady.wasCancelledByUser)
        assertTrue(cancelledReady.apkFile.exists())

        // Retry install succeeds
        assertEquals(InstallLaunchResult.LAUNCHED, manager.installDownloadedUpdate(stubContext))
        manager.onInstallStatusCallback(
            context = stubContext,
            status = PackageInstaller.STATUS_SUCCESS,
            statusMessage = null,
            confirmIntent = null
        )
        assertTrue(manager.state.value is UpdateInstallState.Installed)
        assertFalse(readyState.apkFile.exists())
        assertTrue(notifier.states.any { it is UpdateInstallState.Downloading })
        assertTrue(notifier.states.any { it is UpdateInstallState.Installed })
    }

    @Test
    fun `package installer failure statuses map to specific UpdateFailureReasons`() {
        assertEquals(
            UpdateFailureReason.INSTALL_CONFLICT,
            UpdateManager.mapPackageInstallerStatusToFailure(PackageInstaller.STATUS_FAILURE_CONFLICT)
        )
        assertEquals(
            UpdateFailureReason.INSUFFICIENT_STORAGE,
            UpdateManager.mapPackageInstallerStatusToFailure(PackageInstaller.STATUS_FAILURE_STORAGE)
        )
        assertEquals(
            UpdateFailureReason.INSTALL_INCOMPATIBLE,
            UpdateManager.mapPackageInstallerStatusToFailure(PackageInstaller.STATUS_FAILURE_INCOMPATIBLE)
        )
        assertEquals(
            UpdateFailureReason.INVALID_PACKAGE,
            UpdateManager.mapPackageInstallerStatusToFailure(PackageInstaller.STATUS_FAILURE_INVALID)
        )
        assertEquals(
            UpdateFailureReason.INSTALL_BLOCKED,
            UpdateManager.mapPackageInstallerStatusToFailure(PackageInstaller.STATUS_FAILURE_BLOCKED)
        )
        assertEquals(
            UpdateFailureReason.INSTALL_FAILED,
            UpdateManager.mapPackageInstallerStatusToFailure(PackageInstaller.STATUS_FAILURE)
        )
    }

    @Test
    fun `apk verification failures delete downloaded file and report exact reason`() {
        val payload = "corrupt".toByteArray()
        val release = sampleRelease(
            downloads = listOf(apkAsset("AudioDeck-3.4.0-arm64-v8a.apk", size = payload.size.toLong()))
        )

        val checksumManager = createManager(
            downloader = { _, destination, _, _ -> destination.writeBytes(payload) },
            apkVerifier = FakeApkVerifier(
                verifyResult = ApkVerificationResult.ChecksumMismatch("expected", "actual")
            )
        )
        checksumManager.startDownload(release)
        assertEquals(
            UpdateFailureReason.CHECKSUM_MISMATCH,
            (checksumManager.state.value as UpdateInstallState.Failed).reason
        )
        assertFalse(File(tempDir, "AudioDeck-3.4.0-arm64-v8a.apk").exists())

        val mismatchManager = createManager(
            downloader = { _, destination, _, _ -> destination.writeBytes(payload) },
            apkVerifier = FakeApkVerifier(
                verifyResult = ApkVerificationResult.PackageMismatch("com.ttop.audiodeck.beta", "com.ttop.audiodeck")
            )
        )
        mismatchManager.startDownload(release)
        assertEquals(
            UpdateFailureReason.PACKAGE_MISMATCH,
            (mismatchManager.state.value as UpdateInstallState.Failed).reason
        )
        assertFalse(File(tempDir, "AudioDeck-3.4.0-arm64-v8a.apk").exists())
    }

    @Test
    fun `insufficient storage prevents download and fails with INSUFFICIENT_STORAGE`() {
        var downloadCalls = 0
        val release = sampleRelease(
            downloads = listOf(apkAsset("AudioDeck-3.4.0-arm64-v8a.apk", size = 30L * 1024 * 1024))
        )
        val manager = createManager(
            downloader = { _, _, _, _ -> downloadCalls++ },
            usableSpaceProvider = { 5L * 1024 * 1024 }
        )

        manager.startDownload(release)

        assertEquals(
            UpdateFailureReason.INSUFFICIENT_STORAGE,
            (manager.state.value as UpdateInstallState.Failed).reason
        )
        assertEquals(0, downloadCalls)
    }

    @Test
    fun `startup cleanup removes outdated apks and part files while preserving newer cached apks`() {
        val outdatedApk = File(tempDir, "AudioDeck-3.3.0-arm64-v8a.apk").apply { writeText("old") }
        val newerApk = File(tempDir, "AudioDeck-3.4.0-arm64-v8a.apk").apply { writeText("new") }
        val partFile = File(tempDir, "AudioDeck-3.4.0-arm64-v8a.apk.part").apply { writeText("partial") }

        createManager(
            apkVerifier = FakeApkVerifier(
                outdatedPredicate = { file -> file.name.contains("3.3.0") }
            )
        )

        assertFalse(outdatedApk.exists())
        assertFalse(partFile.exists())
        assertTrue(newerApk.exists())
    }

    @Test
    fun `download reuses verified cached apk without re-downloading`() = runBlocking {
        val payload = "cached-apk-bytes".toByteArray()
        val cachedFile = File(tempDir, "AudioDeck-3.4.0-arm64-v8a.apk").apply { writeBytes(payload) }
        var downloadCalls = 0
        val release = sampleRelease(
            downloads = listOf(apkAsset("AudioDeck-3.4.0-arm64-v8a.apk", size = payload.size.toLong()))
        )

        val manager = createManager(
            downloader = { _, _, _, _ -> downloadCalls++ }
        )

        manager.startDownload(release)

        val readyState = manager.state.value as UpdateInstallState.ReadyToInstall
        assertEquals(cachedFile.absolutePath, readyState.apkFile.absolutePath)
        assertEquals(0, downloadCalls)
    }

    @Test
    fun `permission required pauses install and auto-installs once granted`() = runBlocking {
        val installer = FakeApkInstaller(canInstall = false)
        val payload = "apk-content".toByteArray()
        val release = sampleRelease(
            downloads = listOf(apkAsset("AudioDeck-3.4.0-arm64-v8a.apk", size = payload.size.toLong()))
        )

        val manager = createManager(
            downloader = { _, destination, _, _ -> destination.writeBytes(payload) },
            apkInstaller = installer
        )

        manager.startDownload(release)
        assertEquals(InstallLaunchResult.PERMISSION_REQUIRED, manager.installDownloadedUpdate(stubContext))
        assertTrue(manager.state.value is UpdateInstallState.PermissionRequired)
        assertTrue(installer.committedFiles.isEmpty())

        // User returns without granting permission
        assertEquals(InstallLaunchResult.PERMISSION_REQUIRED, manager.onPermissionResult(stubContext))
        assertTrue(manager.state.value is UpdateInstallState.PermissionRequired)

        // User grants permission and returns
        installer.canInstall = true
        assertEquals(InstallLaunchResult.LAUNCHED, manager.onPermissionResult(stubContext))
        assertEquals(1, installer.committedFiles.size)
        assertTrue(manager.state.value is UpdateInstallState.Installing)
    }

    @Test
    fun `self update disabled fails with INSTALL_NOT_SUPPORTED without downloading`() {
        var downloadCalls = 0
        val release = sampleRelease()
        val manager = createManager(
            downloader = { _, _, _, _ -> downloadCalls++ },
            isSelfUpdateSupported = false
        )

        manager.startDownload(release)

        val failed = manager.state.value as UpdateInstallState.Failed
        assertEquals(UpdateFailureReason.INSTALL_NOT_SUPPORTED, failed.reason)
        assertEquals(0, downloadCalls)
    }

    @Test
    fun `untrusted url or untrusted redirect fails with UNTRUSTED_URL`() {
        val untrustedRelease = sampleRelease(
            downloads = listOf(
                apkAsset(
                    name = "AudioDeck-3.4.0-arm64-v8a.apk",
                    url = "https://malicious.example.com/AudioDeck.apk"
                )
            )
        )
        val manager = createManager(
            downloader = { _, _, _, _ ->
                throw UntrustedUpdateUrlException("https://malicious.example.com/redirect.apk")
            }
        )

        manager.startDownload(untrustedRelease)
        assertEquals(UpdateFailureReason.UNTRUSTED_URL, (manager.state.value as UpdateInstallState.Failed).reason)

        val redirectRelease = sampleRelease()
        manager.startDownload(redirectRelease)
        assertEquals(UpdateFailureReason.UNTRUSTED_URL, (manager.state.value as UpdateInstallState.Failed).reason)
    }

    @Test
    fun `network error transitions to failed state and installer error transitions to INSTALLER_UNAVAILABLE`() {
        val release = sampleRelease()
        val failingDownloadManager = createManager(
            downloader = { _, _, _, _ -> throw IOException("timeout") }
        )

        failingDownloadManager.startDownload(release)
        assertEquals(
            UpdateFailureReason.NETWORK_ERROR,
            (failingDownloadManager.state.value as UpdateInstallState.Failed).reason
        )

        val failingInstallManager = createManager(
            downloader = { _, destination, _, _ -> destination.writeBytes("apk".toByteArray()) },
            apkInstaller = FakeApkInstaller(
                canInstall = true,
                commitResult = Result.failure(IllegalStateException("No installer"))
            )
        )

        failingInstallManager.startDownload(release)
        failingInstallManager.installDownloadedUpdate(stubContext)
        assertEquals(
            UpdateFailureReason.INSTALLER_UNAVAILABLE,
            (failingInstallManager.state.value as UpdateInstallState.Failed).reason
        )
    }

    @Test
    fun `cancelDownload stops active download and resets state to Idle`() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val asyncScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val manager = UpdateManager(
                updatesDir = tempDir,
                downloader = { _, _, _, _ ->
                    started.complete(Unit)
                    delay(10_000L)
                },
                apkVerifier = FakeApkVerifier(),
                apkInstaller = FakeApkInstaller(canInstall = true),
                isSelfUpdateSupported = true,
                supportedAbisProvider = { arrayOf("arm64-v8a") },
                usableSpaceProvider = { 512L * 1024 * 1024 },
                ioDispatcher = Dispatchers.Default,
                scope = asyncScope
            )

            manager.startDownload(sampleRelease())
            withTimeout(2_000L) { started.await() }
            assertTrue(manager.state.value is UpdateInstallState.Downloading)

            manager.cancelDownload()
            withTimeout(2_000L) {
                manager.state.first { it is UpdateInstallState.Idle }
            }
            assertEquals(UpdateInstallState.Idle, manager.state.value)
        } finally {
            asyncScope.cancel()
        }
    }

    @Test
    fun `cleanupCachedUpdates removes downloaded apks and resets state`() {
        val payload = "apk".toByteArray()
        val release = sampleRelease(
            downloads = listOf(apkAsset("AudioDeck-3.4.0-arm64-v8a.apk", size = payload.size.toLong()))
        )
        val manager = createManager(
            downloader = { _, destination, _, _ -> destination.writeBytes(payload) }
        )

        manager.startDownload(release)
        val apkFile = (manager.state.value as UpdateInstallState.ReadyToInstall).apkFile
        assertTrue(apkFile.exists())

        manager.cleanupCachedUpdates()
        assertFalse(apkFile.exists())
        assertEquals(UpdateInstallState.Idle, manager.state.value)
    }

    private fun createManager(
        downloader: UpdateDownloader = UpdateDownloader { _, _, _, _ -> },
        apkVerifier: ApkVerifier = FakeApkVerifier(),
        apkInstaller: ApkInstaller = FakeApkInstaller(canInstall = true),
        notifier: UpdateNotifier = NoOpUpdateNotifier,
        isSelfUpdateSupported: Boolean = true,
        usableSpaceProvider: (File) -> Long = { 512L * 1024 * 1024 },
    ) = UpdateManager(
        updatesDir = tempDir,
        downloader = downloader,
        apkVerifier = apkVerifier,
        apkInstaller = apkInstaller,
        notifier = notifier,
        isSelfUpdateSupported = isSelfUpdateSupported,
        supportedAbisProvider = { arrayOf("arm64-v8a") },
        usableSpaceProvider = usableSpaceProvider,
        ioDispatcher = Dispatchers.Unconfined,
        scope = testScope
    )

    private fun apkAsset(
        name: String,
        size: Long = 1024L,
        url: String = "https://github.com/TheTerminatorOfProgramming/AudioDeckReleases/releases/download/3.4.0/$name",
        digest: String? = null
    ) = GitHubRelease.ReleaseAsset(
        name = name,
        contentType = GitHubRelease.ReleaseAsset.APK_MIME_TYPE,
        state = "uploaded",
        size = size,
        downloadUrl = url,
        digest = digest
    )

    private fun sampleRelease(
        tag: String = "3.4.0",
        downloads: List<GitHubRelease.ReleaseAsset> = listOf(apkAsset("AudioDeck-3.4.0-arm64-v8a.apk"))
    ) = GitHubRelease(
        name = "AudioDeck $tag",
        tag = tag,
        url = "https://github.com/TheTerminatorOfProgramming/AudioDeckReleases/releases/tag/$tag",
        date = "2026-12-21T00:00:00Z",
        body = "Release notes",
        downloads = downloads
    )

    private class FakeApkVerifier(
        var verifyResult: ApkVerificationResult = ApkVerificationResult.Valid(
            packageName = "com.ttop.audiodeck",
            versionName = "3.4.0",
            versionCode = 2026122200L
        ),
        var outdatedPredicate: (File) -> Boolean = { false }
    ) : ApkVerifier {
        override fun verify(apkFile: File, expectedSha256: String?): ApkVerificationResult = verifyResult
        override fun isOutdatedOrInvalidCachedApk(apkFile: File): Boolean = outdatedPredicate(apkFile)
    }

    private class FakeApkInstaller(
        var canInstall: Boolean,
        var commitResult: Result<Unit> = Result.success(Unit),
        var confirmationResult: Result<Unit> = Result.success(Unit)
    ) : ApkInstaller {
        val committedFiles = mutableListOf<File>()
        val launchedConfirmations = mutableListOf<Intent>()

        override fun canRequestPackageInstalls(context: Context): Boolean = canInstall

        override fun createUnknownSourcesIntent(context: Context): Intent = Intent()

        override suspend fun commitInstallSession(context: Context, apkFile: File): Result<Unit> {
            if (commitResult.isSuccess) {
                committedFiles += apkFile
            }
            return commitResult
        }

        override fun launchConfirmation(context: Context, confirmIntent: Intent): Result<Unit> {
            if (confirmationResult.isSuccess) {
                launchedConfirmations += confirmIntent
            }
            return confirmationResult
        }
    }

    private class RecordingUpdateNotifier : UpdateNotifier {
        val states = mutableListOf<UpdateInstallState>()
        var cleared = 0

        override fun onStateChanged(state: UpdateInstallState) {
            states += state
        }

        override fun clear() {
            cleared++
        }
    }
}
