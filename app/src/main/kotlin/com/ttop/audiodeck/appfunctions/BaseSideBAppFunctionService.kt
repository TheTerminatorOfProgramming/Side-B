package com.ttop.audiodeck.appfunctions

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionAppUnknownException
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionElementNotFoundException
import androidx.appfunctions.AppFunctionException
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import com.ttop.audiodeck.core.audio.AudioOutputObserver
import com.ttop.audiodeck.core.model.equalizer.EqProfile
import com.ttop.audiodeck.core.model.equalizer.EqualizerSettings
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.repository.Repository
import com.ttop.audiodeck.playback.SleepTimer
import com.ttop.audiodeck.playback.equalizer.EqualizerManager
import com.ttop.audiodeck.ui.dialogs.compose.sleeptimer.SleepTimerMode
import com.ttop.audiodeck.ui.dialogs.compose.sleeptimer.SleepTimerWaitingFor
import com.ttop.audiodeck.ui.screen.MainActivity
import com.ttop.audiodeck.ui.screen.dashboard.DashboardActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.android.ext.android.inject

@RequiresApi(36)
@AppFunctionServiceEntryPoint(
    serviceName = "SideBAppFunctionService",
    appFunctionXmlFileName = "side_b_app_function_service",
)
abstract class BaseSideBAppFunctionService : AppFunctionService() {

    private val repository: Repository by inject()
    private val equalizerManager: EqualizerManager by inject()
    private val audioOutputObserver: AudioOutputObserver by inject()
    private val sleepTimer: SleepTimer by inject()

    /**
     * Searches the local audio library for tracks matching the given query.
     *
     * @param query Non-blank search text matched against track titles, artists, and albums.
     * @param limit Maximum number of tracks to return. Pass 0 to use the default limit of 20.
     * @return Matching tracks and the total number of matches.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun searchLibrary(
        query: String,
        limit: Int = 0,
    ): SearchLibraryResult = runAppFunction("search the audio library") {
        val trimmedQuery = query.trim()
        if (trimmedQuery.isEmpty()) {
            throw AppFunctionInvalidArgumentException("Search query must not be blank.")
        }
        if (limit < 0) {
            throw AppFunctionInvalidArgumentException("Limit must be 0 or greater.")
        }
        val effectiveLimit = if (limit == 0) DEFAULT_SEARCH_LIMIT else limit.coerceAtMost(MAX_LIST_LIMIT)
        val matches = repository.searchSongs(trimmedQuery)
        SearchLibraryResult(
            query = trimmedQuery,
            totalMatches = matches.size,
            tracks = matches.take(effectiveLimit).map { it.toTrackSummary() },
        )
    }

    /**
     * Retrieves library totals, top played tracks, and recently played tracks.
     *
     * @param limit Maximum number of tracks to include in each list. Pass 0 to use the default limit of 10.
     * @return Aggregated library counts and listening history lists.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getListeningStats(
        limit: Int = 0,
    ): ListeningStatsSummary = runAppFunction("retrieve listening statistics") {
        if (limit < 0) {
            throw AppFunctionInvalidArgumentException("Limit must be 0 or greater.")
        }
        val effectiveLimit = if (limit == 0) DEFAULT_STATS_LIMIT else limit.coerceAtMost(MAX_LIST_LIMIT)
        val totalTracks = repository.allSongs().size
        val totalAlbums = repository.allAlbums().size
        val totalArtists = repository.allArtists().size
        val totalPlaylists = repository.playlistsWithSongs().size
        val favoriteCount = repository.favoriteSongs().size
        val topPlayed = repository.playCountSongs().take(effectiveLimit).map { it.toTrackSummary() }
        val recentlyPlayed = repository.historySongs().take(effectiveLimit).map { it.toTrackSummary() }

        ListeningStatsSummary(
            totalTracks = totalTracks,
            totalAlbums = totalAlbums,
            totalArtists = totalArtists,
            totalPlaylists = totalPlaylists,
            favoriteTrackCount = favoriteCount,
            topPlayedTracks = topPlayed,
            recentlyPlayedTracks = recentlyPlayed,
        )
    }

    /**
     * Lists available equalizer profiles and the connected audio output device.
     *
     * @return Current equalizer status, active audio output device details, and available profiles.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getEqualizerProfiles(): EqProfilesResult = runAppFunction("list equalizer profiles") {
        val settings = awaitEqualizerSettings()
        val activeProfileName = settings.currentProfile.name
        val currentDevice = audioOutputObserver.audioDevice.value

        val allProfiles = buildList {
            addAll(settings.profiles)
            if (none { it.isCustom }) {
                add(settings.customProfile)
            }
        }

        EqProfilesResult(
            equalizerEnabled = settings.eqState.enabled,
            activeProfileName = activeProfileName,
            currentDeviceName = currentDevice.getDeviceName(applicationContext),
            currentDeviceKey = currentDevice.specificDeviceKey,
            profiles = allProfiles.map { profile ->
                profile.toSummary(isActive = profile.name.equals(activeProfileName, ignoreCase = true))
            },
        )
    }

    /**
     * Activates the equalizer profile matching the given name and enables the equalizer if supported.
     *
     * @param profileName Case-insensitive name of an existing equalizer profile.
     * @return Summary of the activated equalizer profile.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun setEqualizerProfile(
        profileName: String,
    ): EqProfileSummary = runAppFunction("set the equalizer profile") {
        val trimmedName = profileName.trim()
        if (trimmedName.isEmpty()) {
            throw AppFunctionInvalidArgumentException("Profile name must not be blank.")
        }

        val settings = awaitEqualizerSettings()
        val matched = settings.profiles.firstOrNull { it.name.equals(trimmedName, ignoreCase = true) }
            ?: settings.customProfile.takeIf { it.name.equals(trimmedName, ignoreCase = true) }
            ?: throw AppFunctionElementNotFoundException("Equalizer profile '$trimmedName' was not found.")

        val eqState = settings.eqState
        if (!eqState.enabled && eqState.supported) {
            equalizerManager.setEqualizerState(eqState.copy(enabled = true), matched)
        } else {
            equalizerManager.setCurrentProfile(matched)
        }

        matched.toSummary(isActive = true)
    }

    /**
     * Retrieves the current sleep timer state.
     *
     * @return Whether the sleep timer is running, its active mode, and remaining time or songs.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getSleepTimerStatus(): SleepTimerStatusResult = runAppFunction("read sleep timer status") {
        currentSleepTimerStatus()
    }

    /**
     * Starts a sleep timer that stops audio playback after a duration or track count.
     *
     * @param durationMinutes Minutes until playback stops, from 1 to 720. Pass 0 when using songCount.
     * @param songCount Number of songs to play before stopping, from 1 to 100. Pass 0 when using durationMinutes.
     * @param finishCurrentSong Whether to finish the current track when a timed countdown expires.
     * @param fadeOut Whether to gradually fade out playback volume before stopping.
     * @return Updated sleep timer status.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun setSleepTimer(
        durationMinutes: Int = 0,
        songCount: Int = 0,
        finishCurrentSong: Boolean = false,
        fadeOut: Boolean = false,
    ): SleepTimerStatusResult = runAppFunction("start the sleep timer") {
        if (durationMinutes < 0 || songCount < 0) {
            throw AppFunctionInvalidArgumentException("Duration minutes and song count must be non-negative.")
        }
        if (durationMinutes > 0 && songCount > 0) {
            throw AppFunctionInvalidArgumentException("Specify either durationMinutes or songCount, not both.")
        }
        if (durationMinutes == 0 && songCount == 0) {
            throw AppFunctionInvalidArgumentException("Specify a positive durationMinutes or songCount.")
        }
        if (durationMinutes > MAX_SLEEP_TIMER_MINUTES) {
            throw AppFunctionInvalidArgumentException("Duration minutes must not exceed $MAX_SLEEP_TIMER_MINUTES.")
        }
        if (songCount > MAX_SLEEP_TIMER_SONGS) {
            throw AppFunctionInvalidArgumentException("Song count must not exceed $MAX_SLEEP_TIMER_SONGS.")
        }

        if (songCount > 0) {
            sleepTimer.setBySongs(
                songCount = songCount,
                fadeOut = fadeOut,
                fadeDuration = DEFAULT_FADE_DURATION_MS,
            )
        } else {
            sleepTimer.set(
                millisInFuture = durationMinutes * 60_000L,
                allowPendingQuit = finishCurrentSong,
                fadeOut = fadeOut,
                fadeDuration = DEFAULT_FADE_DURATION_MS,
            )
        }
        currentSleepTimerStatus()
    }

    /**
     * Cancels any running sleep timer.
     *
     * @return Sleep timer status after cancellation.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun cancelSleepTimer(): SleepTimerStatusResult = runAppFunction("cancel the sleep timer") {
        sleepTimer.cancel()
        currentSleepTimerStatus()
    }

    /**
     * Creates a launch intent to open a screen in Side-B.
     *
     * @param screen Target screen identifier: "home", "equalizer", "sleep_timer", or "car_mode".
     * @return Normalized screen identifier and an immutable PendingIntent for launching it.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun openAppScreen(
        screen: String,
    ): LaunchScreenResult = runAppFunction("create a screen launch intent") {
        val normalized = screen.trim().lowercase()
        val (intent, requestCode) = when (normalized) {
            SCREEN_HOME -> Intent(applicationContext, MainActivity::class.java).apply {
                action = MainActivity.ACTION_OPEN_SCREEN
                putExtra(MainActivity.EXTRA_SCREEN, MainActivity.SCREEN_HOME)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            } to REQ_CODE_HOME

            SCREEN_EQUALIZER -> Intent(applicationContext, MainActivity::class.java).apply {
                action = MainActivity.ACTION_OPEN_SCREEN
                putExtra(MainActivity.EXTRA_SCREEN, MainActivity.SCREEN_EQUALIZER)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            } to REQ_CODE_EQUALIZER

            SCREEN_SLEEP_TIMER -> Intent(applicationContext, MainActivity::class.java).apply {
                action = MainActivity.ACTION_OPEN_SCREEN
                putExtra(MainActivity.EXTRA_SCREEN, MainActivity.SCREEN_SLEEP_TIMER)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            } to REQ_CODE_SLEEP_TIMER

            SCREEN_CAR_MODE -> Intent(applicationContext, DashboardActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            } to REQ_CODE_CAR_MODE

            else -> throw AppFunctionInvalidArgumentException(
                "Unsupported screen '$screen'. Valid screens are: home, equalizer, sleep_timer, car_mode."
            )
        }

        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        LaunchScreenResult(
            screen = normalized,
            launchIntent = pendingIntent,
        )
    }

    private suspend inline fun <T> runAppFunction(
        actionDescription: String,
        crossinline block: suspend () -> T,
    ): T = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: AppFunctionException) {
            throw e
        } catch (e: Exception) {
            throw AppFunctionAppUnknownException(
                "Unable to $actionDescription: ${e.message ?: "unexpected error"}"
            )
        }
    }

    private suspend fun awaitEqualizerSettings(): EqualizerSettings {
        val loaded = withTimeoutOrNull(EQ_LOAD_TIMEOUT_MS) {
            equalizerManager.equalizerSettings.first { it != EqualizerSettings.Unspecified }
        } ?: equalizerManager.equalizerSettings.value

        if (loaded.profiles.isEmpty()) {
            equalizerManager.initializeEqualizer()
            return withTimeoutOrNull(EQ_LOAD_TIMEOUT_MS) {
                equalizerManager.equalizerSettings.first {
                    it != EqualizerSettings.Unspecified && it.profiles.isNotEmpty()
                }
            } ?: equalizerManager.equalizerSettings.value
        }
        return loaded
    }

    private fun currentSleepTimerStatus(): SleepTimerStatusResult {
        val isRunning = sleepTimer.isRunning.value
        val isPendingQuit = sleepTimer.waitingFor.value is SleepTimerWaitingFor.PendingQuit
        val mode = when {
            !isRunning -> "none"
            sleepTimer.activeMode == SleepTimerMode.Time -> "time"
            sleepTimer.activeMode == SleepTimerMode.Songs -> "songs"
            isPendingQuit -> "pending_quit"
            else -> "none"
        }
        return SleepTimerStatusResult(
            isRunning = isRunning,
            mode = mode,
            remainingMillis = if (isRunning) sleepTimer.remainingMillis else 0L,
            remainingSongs = when {
                !isRunning -> 0
                isPendingQuit -> 1
                else -> sleepTimer.remainingSongs
            },
            shakeToExtendEnabled = sleepTimer.shakeToExtendActive.value,
        )
    }

    private fun Song.toTrackSummary(): SideBTrackSummary = SideBTrackSummary(
        id = id,
        title = title,
        artist = artistName,
        album = albumName,
        durationMs = duration,
    )

    private fun EqProfile.toSummary(isActive: Boolean): EqProfileSummary = EqProfileSummary(
        name = name,
        isActive = isActive,
        isAutoEq = isAutoEq,
        isCustom = isCustom,
        boundDeviceKeys = associatedDeviceKeys.sorted(),
    )

    companion object {
        private const val DEFAULT_SEARCH_LIMIT = 20
        private const val DEFAULT_STATS_LIMIT = 10
        private const val MAX_LIST_LIMIT = 100
        private const val MAX_SLEEP_TIMER_MINUTES = 720
        private const val MAX_SLEEP_TIMER_SONGS = 100
        private const val DEFAULT_FADE_DURATION_MS = 5000L
        private const val EQ_LOAD_TIMEOUT_MS = 3000L

        private const val SCREEN_HOME = "home"
        private const val SCREEN_EQUALIZER = "equalizer"
        private const val SCREEN_SLEEP_TIMER = "sleep_timer"
        private const val SCREEN_CAR_MODE = "car_mode"

        private const val REQ_CODE_HOME = 4101
        private const val REQ_CODE_EQUALIZER = 4102
        private const val REQ_CODE_SLEEP_TIMER = 4103
        private const val REQ_CODE_CAR_MODE = 4104
    }
}
