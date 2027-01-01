package com.ttop.audiodeck.playback

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Process
import android.provider.MediaStore
import android.util.Log
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.local.ReplayGainTagExtractor
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.model.replaygain.ReplayGain
import com.ttop.audiodeck.data.repository.SongRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Application-scoped coordinator for ReplayGain library scans so scans started
 * in onboarding or the equalizer screen share live state and continue running
 * in the background across screen transitions.
 */
class ReplayGainScanManager(
    private val songRepository: SongRepository,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)

    private val _scanState = MutableStateFlow(ReplayGainScanState())
    val scanState: StateFlow<ReplayGainScanState> = _scanState.asStateFlow()

    @Volatile
    private var scanJob: Job? = null

    @Volatile
    private var pendingSongs: List<Song> = emptyList()

    fun prepareScan(context: Context) {
        val current = _scanState.value
        if (current.isScanning || current.isPreparing) return
        val appContext = context.applicationContext
        scanJob?.cancel()
        scanJob = scope.launch {
            try {
                _scanState.value = ReplayGainScanState(
                    isPreparing = true,
                    statusMessage = appContext.getString(R.string.rg_scan_preparing)
                )
                // Ensure initial library indexing has completed (important during first-launch onboarding).
                songRepository.initializeWhitelist()
                val allSongs = songRepository.songs()
                if (allSongs.isEmpty()) {
                    _scanState.value = ReplayGainScanState(
                        statusMessage = appContext.getString(R.string.rg_scan_no_tracks)
                    )
                    return@launch
                }
                val untagged = allSongs.filter { song ->
                    isUntaggedForReplayGain(ReplayGainTagExtractor.getReplayGain(song))
                }
                if (untagged.isEmpty()) {
                    _scanState.value = ReplayGainScanState(
                        statusMessage = appContext.getString(R.string.rg_scan_all_tagged)
                    )
                    return@launch
                }
                val (needsMediaStorePermission, directlyWritable) = untagged.partition { song ->
                    song.uri.authority == MediaStore.AUTHORITY &&
                        appContext.checkUriPermission(
                            song.uri,
                            Process.myPid(),
                            Process.myUid(),
                            Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        ) != PackageManager.PERMISSION_GRANTED
                }
                if (needsMediaStorePermission.isEmpty()) {
                    // All tracks are already writable (SAF or previously granted MediaStore URIs)
                    pendingSongs = directlyWritable
                    startScanInternal(appContext, directlyWritable)
                } else {
                    // Limit each MediaStore write permission batch to 200 tracks to keep the system dialog responsive
                    val mediaStoreBatch = needsMediaStorePermission.take(MAX_MEDIASTORE_WRITE_BATCH)
                    val batch = directlyWritable + mediaStoreBatch
                    pendingSongs = batch
                    _scanState.value = ReplayGainScanState(
                        isPreparing = false,
                        totalCount = batch.size,
                        pendingWriteUris = mediaStoreBatch.map { it.uri }
                    )
                }
            } catch (e: CancellationException) {
                pendingSongs = emptyList()
                _scanState.value = ReplayGainScanState(
                    statusMessage = appContext.getString(R.string.rg_scan_cancelled)
                )
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to prepare ReplayGain scan", t)
                pendingSongs = emptyList()
                _scanState.value = ReplayGainScanState(
                    isPreparing = false,
                    isScanning = false,
                    statusMessage = appContext.getString(R.string.rg_scan_failed)
                )
            }
        }
    }

    fun consumePendingWriteUris() {
        _scanState.update { state ->
            if (state.pendingWriteUris.isEmpty()) state else state.copy(pendingWriteUris = emptyList())
        }
    }

    fun onWritePermissionResult(context: Context, granted: Boolean) {
        val appContext = context.applicationContext
        val songs = pendingSongs
        if (!granted || songs.isEmpty()) {
            pendingSongs = emptyList()
            _scanState.value = ReplayGainScanState(
                statusMessage = if (!granted) appContext.getString(R.string.rg_scan_permission_required) else null
            )
            return
        }
        scanJob?.cancel()
        scanJob = scope.launch {
            startScanInternal(appContext, songs)
        }
    }

    private suspend fun startScanInternal(appContext: Context, songs: List<Song>) {
        var tagged = 0
        var skipped = 0
        try {
            for ((index, song) in songs.withIndex()) {
                _scanState.value = ReplayGainScanState(
                    isScanning = true,
                    currentIndex = index + 1,
                    totalCount = songs.size,
                    currentTitle = song.title,
                    taggedCount = tagged,
                    skippedCount = skipped
                )
                val gain = ReplayGainScanner.scanSong(appContext, song.uri)
                if (
                    gain != null &&
                    ReplayGainScanner.writeReplayGainTags(
                        context = appContext,
                        uri = song.uri,
                        gain = gain,
                        fileName = song.data
                    )
                ) {
                    tagged++
                } else {
                    skipped++
                }
            }
            pendingSongs = emptyList()
            _scanState.value = ReplayGainScanState(
                isScanning = false,
                currentIndex = songs.size,
                totalCount = songs.size,
                taggedCount = tagged,
                skippedCount = skipped,
                statusMessage = appContext.getString(R.string.rg_scan_complete, tagged, skipped)
            )
        } catch (e: CancellationException) {
            pendingSongs = emptyList()
            _scanState.value = ReplayGainScanState(
                statusMessage = appContext.getString(R.string.rg_scan_cancelled)
            )
            throw e
        } catch (t: Throwable) {
            Log.w(TAG, "ReplayGain scan failed unexpectedly", t)
            pendingSongs = emptyList()
            _scanState.value = ReplayGainScanState(
                isScanning = false,
                isPreparing = false,
                taggedCount = tagged,
                skippedCount = skipped,
                statusMessage = appContext.getString(R.string.rg_scan_failed)
            )
        }
    }

    fun cancelScan(context: Context) {
        val appContext = context.applicationContext
        scanJob?.cancel()
        pendingSongs = emptyList()
        _scanState.value = ReplayGainScanState(
            statusMessage = appContext.getString(R.string.rg_scan_cancelled)
        )
    }

    companion object {
        private const val TAG = "ReplayGainScanManager"
        private const val MAX_MEDIASTORE_WRITE_BATCH = 200

        internal fun isUntaggedForReplayGain(rg: ReplayGain): Boolean =
            !rg.hasTrackGain && !rg.hasAlbumGain
    }
}
