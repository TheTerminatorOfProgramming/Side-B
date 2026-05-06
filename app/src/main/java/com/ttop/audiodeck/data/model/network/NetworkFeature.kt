package com.ttop.audiodeck.data.model.network

import android.content.Context
import android.content.SharedPreferences
import com.ttop.audiodeck.extensions.isOnline
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

sealed class NetworkFeature(
    private val preferenceKey: String,
    private val isOnByDefault: Boolean
) : KoinComponent {

    protected val preferences: SharedPreferences by inject()

    open fun isAvailable(context: Context, requireBeOnline: Boolean = true): Boolean {
        val defaultNetworkFeatures = true
        if (preferences.getBoolean(NETWORK_FEATURES_KEY, defaultNetworkFeatures)) {
            val isOnline = context.isOnline(preferences.getBoolean(ONLY_WIFI_NETWORK_KEY, true))
            if (isOnline || !requireBeOnline) {
                return preferences.getBoolean(preferenceKey, isOnByDefault)
            }
        }
        return false
    }

    object All : NetworkFeature(NETWORK_FEATURES_KEY, false) {
        override fun isAvailable(context: Context, requireBeOnline: Boolean): Boolean {
            return true
        }
    }

    sealed class Images(preferenceKey: String, isOnByDefault: Boolean) :
        NetworkFeature(preferenceKey, isOnByDefault) {
        object Artists : Images(ALLOW_ONLINE_ARTIST_IMAGES, true)
        object Albums : Images(ALLOW_ONLINE_ALBUM_COVERS, false)
    }

    sealed class Lyrics(preferenceKey: String, isOnByDefault: Boolean) :
        NetworkFeature(preferenceKey, isOnByDefault) {
        object BetterLyrics : Lyrics("betterlyrics_enabled", false)
        object Lyrically : Lyrics("lyrically_enabled", false)
        object LRCLib : Lyrics("lrclib_enabled", true)
    }

    sealed class Lastfm(preferenceKey: String, isOnByDefault: Boolean) :
        NetworkFeature(preferenceKey, isOnByDefault) {
        object Scrobbling : Lastfm("lastfm_scrobbling_enabled", false)
        object NowPlaying : Lastfm("lastfm_now_playing_enabled", false)
        object Biographies : Lastfm("lastfm_info_enabled", true)

        override fun isAvailable(context: Context, requireBeOnline: Boolean): Boolean {
            val isIntegrationEnabled = true
            return isIntegrationEnabled && super.isAvailable(context, requireBeOnline)
        }
    }

    sealed class ListenBrainz(preferenceKey: String, isOnByDefault: Boolean) :
        NetworkFeature(preferenceKey, isOnByDefault) {
        object Scrobbling : ListenBrainz("listenbrainz_scrobbling_enabled", false)
        object NowPlaying : ListenBrainz("listenbrainz_now_playing_enabled", false)
    }

    companion object {
        const val NETWORK_FEATURES_KEY = "network_features"
        const val ONLY_WIFI_NETWORK_KEY = "wifi_only_network"
        const val ALLOW_ONLINE_ARTIST_IMAGES = "allow_online_artist_images"
        const val ALLOW_ONLINE_ALBUM_COVERS = "allow_online_album_covers"
    }
}