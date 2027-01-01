package com.ttop.audiodeck.appfunctions

import android.app.PendingIntent
import androidx.appfunctions.AppFunctionSerializable

/** Summary of a local audio track in the Side-B library. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class SideBTrackSummary(
    /** Unique MediaStore identifier of the track. */
    val id: Long,
    /** Title of the track. */
    val title: String,
    /** Primary artist name of the track. */
    val artist: String,
    /** Album name containing the track. */
    val album: String,
    /** Track playback duration in milliseconds. */
    val durationMs: Long,
)

/** Result of searching the local Side-B audio library. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class SearchLibraryResult(
    /** Query string that was searched. */
    val query: String,
    /** Total number of matching tracks found in the library. */
    val totalMatches: Int,
    /** Matching tracks up to the requested limit. */
    val tracks: List<SideBTrackSummary>,
)

/** Summary of local library totals and listening activity. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class ListeningStatsSummary(
    /** Total number of audio tracks indexed in the library. */
    val totalTracks: Int,
    /** Total number of albums in the library. */
    val totalAlbums: Int,
    /** Total number of artists in the library. */
    val totalArtists: Int,
    /** Total number of playlists in the library. */
    val totalPlaylists: Int,
    /** Total number of favorite tracks. */
    val favoriteTrackCount: Int,
    /** Most frequently played tracks ordered by play count. */
    val topPlayedTracks: List<SideBTrackSummary>,
    /** Most recently played tracks ordered by recency. */
    val recentlyPlayedTracks: List<SideBTrackSummary>,
)

/** Summary of a saved or built-in equalizer profile. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class EqProfileSummary(
    /** Display name of the equalizer profile. */
    val name: String,
    /** Whether this profile is currently active. */
    val isActive: Boolean,
    /** Whether this profile is an imported AutoEq profile. */
    val isAutoEq: Boolean,
    /** Whether this profile is the editable custom profile. */
    val isCustom: Boolean,
    /** Hardware keys of specific audio devices bound to this profile. */
    val boundDeviceKeys: List<String>,
)

/** Available equalizer profiles and current audio output device state. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class EqProfilesResult(
    /** Whether the internal equalizer engine is currently enabled. */
    val equalizerEnabled: Boolean,
    /** Name of the active equalizer profile. */
    val activeProfileName: String,
    /** Display name of the currently connected audio output device. */
    val currentDeviceName: String,
    /** Stable key identifying the currently connected audio output device, or null if unavailable. */
    val currentDeviceKey: String?,
    /** All available equalizer profiles. */
    val profiles: List<EqProfileSummary>,
)

/** Current state of the Side-B sleep timer. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class SleepTimerStatusResult(
    /** Whether a sleep timer is currently active. */
    val isRunning: Boolean,
    /** Active timer mode: "time", "songs", "pending_quit", or "none". */
    val mode: String,
    /** Remaining countdown duration in milliseconds when mode is "time", otherwise 0. */
    val remainingMillis: Long,
    /** Remaining songs until playback stops when mode is "songs" or "pending_quit", otherwise 0. */
    val remainingSongs: Int,
    /** Whether accelerometer shake-to-extend is enabled for the active timer. */
    val shakeToExtendEnabled: Boolean,
)

/** Launch intent for opening a specific Side-B screen. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class LaunchScreenResult(
    /** Normalized identifier of the target screen. */
    val screen: String,
    /** Immutable PendingIntent that opens the requested screen in Side-B. */
    val launchIntent: PendingIntent,
)
