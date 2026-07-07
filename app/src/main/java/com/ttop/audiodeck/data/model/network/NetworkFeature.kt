package com.ttop.audiodeck.data.model.network

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.core.content.getSystemService
import com.ttop.audiodeck.R
import org.koin.core.component.get
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

sealed class NetworkFeature(
    protected val preferenceKey: String,
    protected val isOnByDefault: Boolean
) : KoinComponent {

    protected val preferences: SharedPreferences by inject()

    open val isEnabled: Boolean
        get() {
            return preferences.getBoolean(NETWORK_FEATURES_KEY, true) &&
                    preferences.getBoolean(preferenceKey, isOnByDefault)
        }

        open val isAvailable: Boolean
        get() = if (isEnabled) isOnline() else false

        protected fun boolResource(id: Int): Boolean {
            return get<Context>().resources.getBoolean(id)
    }

    sealed class Images(preferenceKey: String, isOnByDefault: Boolean) :
        NetworkFeature(preferenceKey, isOnByDefault) {
        object Artists : Images(ALLOW_ONLINE_ARTIST_IMAGES_KEY, true)
        object Albums : Images(ALLOW_ONLINE_ALBUM_COVERS_KEY, false)
    }

    sealed class Lyrics(preferenceKey: String, isOnByDefault: Boolean) :
        NetworkFeature(preferenceKey, isOnByDefault) {
        object LRCLib : Lyrics(LRCLIB_ENABLED_KEY, true)
        object BetterLyrics : Lyrics(BETTERLYRICS_ENABLED_KEY, false)
        object Lyrically : Lyrics(LYRICALLY_ENABLED_KEY, false) {
            override val isEnabled: Boolean
                get() = super.isEnabled
        }
    }

    sealed class Lastfm(preferenceKey: String, isOnByDefault: Boolean) :
        NetworkFeature(preferenceKey, isOnByDefault) {
        object Scrobbling : Lastfm(LASTFM_SCROBBLING_ENABLED_KEY, false)
        object NowPlaying : Lastfm(LASTFM_NOW_PLAYING_ENABLED_KEY, false)
        object Biographies : Lastfm(LASTFM_INFO_ENABLED_KEY, true)

        override val isEnabled: Boolean
            get() = boolResource(R.bool.enable_lastfm_integration) && super.isEnabled
    }

    sealed class ListenBrainz(preferenceKey: String, isOnByDefault: Boolean) :
        NetworkFeature(preferenceKey, isOnByDefault) {
        object Scrobbling : ListenBrainz(LISTENBRAINZ_SCROBBLING_ENABLED_KEY, false)
        object NowPlaying : ListenBrainz(LISTENBRAINZ_NOW_PLAYING_ENABLED_KEY, false)
    }

    companion object : KoinComponent {
        const val NETWORK_FEATURES_KEY = "network_features"
        const val ONLY_WIFI_NETWORK_KEY = "wifi_only_network"
        const val ALLOW_ONLINE_ARTIST_IMAGES_KEY = "allow_online_artist_images"
        const val ALLOW_ONLINE_ALBUM_COVERS_KEY = "allow_online_album_covers"
        const val BETTERLYRICS_ENABLED_KEY = "betterlyrics_enabled"
        const val LYRICALLY_ENABLED_KEY = "lyrically_enabled"
        const val LRCLIB_ENABLED_KEY = "lrclib_enabled"
        const val LASTFM_SCROBBLING_ENABLED_KEY = "lastfm_scrobbling_enabled"
        const val LASTFM_NOW_PLAYING_ENABLED_KEY = "lastfm_now_playing_enabled"
        const val LASTFM_INFO_ENABLED_KEY = "lastfm_info_enabled"
        const val LISTENBRAINZ_SCROBBLING_ENABLED_KEY = "listenbrainz_scrobbling_enabled"
        const val LISTENBRAINZ_NOW_PLAYING_ENABLED_KEY = "listenbrainz_now_playing_enabled"

        fun isOnline(ignoreWifiSetting: Boolean = false): Boolean {
            val context = get<Context>()
            val cm = context.getSystemService<ConnectivityManager>() ?: return false
            val requireWifi = !ignoreWifiSetting && get<SharedPreferences>()
                .getBoolean(ONLY_WIFI_NETWORK_KEY, true)
            val nc = cm.getNetworkCapabilities(cm.activeNetwork)
            if (nc != null) {
                return nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        (nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) && !requireWifi)
            }
            return false
        }
    }
}