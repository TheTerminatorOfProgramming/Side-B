package com.ttop.audiodeck.data.repository

import android.util.Log
import com.ttop.audiodeck.data.remote.deezer.DeezerService
import com.ttop.audiodeck.data.remote.deezer.model.DeezerAlbum
import com.ttop.audiodeck.data.remote.deezer.model.DeezerArtist
import com.ttop.audiodeck.data.remote.deezer.model.DeezerTrack
import com.ttop.audiodeck.data.remote.discogs.DiscogsService
import com.ttop.audiodeck.data.remote.discogs.model.DiscogsReleaseDetails
import com.ttop.audiodeck.data.remote.discogs.model.DiscogsSearchResponse
import com.ttop.audiodeck.data.remote.musicbrainz.MusicBrainzService
import com.ttop.audiodeck.data.remote.musicbrainz.model.MusicBrainzRecording
import com.ttop.audiodeck.data.remote.musicbrainz.model.MusicBrainzSearchResponse

interface NetworkRepository {
    suspend fun deezerTrack(artist: String, title: String): DeezerTrack?
    suspend fun deezerArtist(name: String, limit: Int, index: Int): DeezerArtist?
    suspend fun deezerAlbum(artist: String, name: String): DeezerAlbum?
    suspend fun musicBrainzRecording(title: String, artist: String): MusicBrainzSearchResponse?
    suspend fun musicBrainzRecordingDetails(id: String): MusicBrainzRecording?
    suspend fun discogsSearchReleases(query: String): DiscogsSearchResponse?
    suspend fun discogsReleaseDetails(id: Long): DiscogsReleaseDetails?
}

class NetworkRepositoryImpl(
    private val deezerService: DeezerService,
    private val musicBrainzService: MusicBrainzService,
    private val discogsService: DiscogsService
) : NetworkRepository {

    override suspend fun deezerTrack(artist: String, title: String): DeezerTrack? {
        return try {
            deezerService.track(artist, title)
        } catch (e: Exception) {
            Log.e(TAG, "Deezer: track info couldn't be retrieved!", e)
            null
        }
    }

    override suspend fun deezerArtist(name: String, limit: Int, index: Int): DeezerArtist? {
        return try {
            deezerService.artist(name, limit, index)
        } catch (e: Exception) {
            Log.e(TAG, "Deezer: artist info couldn't be retrieved!", e)
            null
        }
    }

    override suspend fun deezerAlbum(artist: String, name: String): DeezerAlbum? {
        return try {
            deezerService.album(artist, name)
        } catch (e: Exception) {
            Log.e(TAG, "Deezer: album info couldn't be retrieved!", e)
            null
        }
    }

    override suspend fun musicBrainzRecording(title: String, artist: String): MusicBrainzSearchResponse? {
        return try {
            musicBrainzService.searchRecording(title, artist)
        } catch (e: Exception) {
            Log.e(TAG, "MusicBrainz: recording info couldn't be retrieved!", e)
            null
        }
    }

    override suspend fun musicBrainzRecordingDetails(id: String): MusicBrainzRecording? {
        return try {
            musicBrainzService.getRecordingDetails(id)
        } catch (e: Exception) {
            Log.e(TAG, "MusicBrainz: recording details couldn't be retrieved!", e)
            null
        }
    }

    override suspend fun discogsSearchReleases(query: String): DiscogsSearchResponse? {
        return try {
            discogsService.searchReleases(query)
        } catch (e: Exception) {
            Log.e(TAG, "Discogs: release search failed", e)
            null
        }
    }

    override suspend fun discogsReleaseDetails(id: Long): DiscogsReleaseDetails? {
        return try {
            discogsService.getReleaseDetails(id)
        } catch (e: Exception) {
            Log.e(TAG, "Discogs: release details failed", e)
            null
        }
    }

    companion object {
        private const val TAG = "NetworkRepository"
    }
}
