package com.ttop.audiodeck.data.model.network

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.core.content.getSystemService
import com.ttop.audiodeck.BuildConfig
import com.ttop.audiodeck.util.Preferences
import com.ttop.audiodeck.util.Preferences.requireString
import com.ttop.audiodeck.util.UpdateSearchMode
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit

sealed class NetworkFeature(
    protected val preferenceKey: String,
    protected val isOnByDefault: Boolean
) : KoinComponent {

    protected val preferences: SharedPreferences by inject()

    open val isEnabled: Boolean
        get() {
            return preferences.getBoolean(preferenceKey, isOnByDefault)
        }

    open val isAvailable: Boolean
        get() = isAvailableForCurrentPolicy && isEnabled && isOnline()

    open val isAvailableForCurrentPolicy: Boolean get() = true

    sealed class Images(preferenceKey: String, isOnByDefault: Boolean) :
        NetworkFeature(preferenceKey, isOnByDefault) {
        object Artists : Images(ALLOW_ONLINE_ARTIST_IMAGES_KEY, true)
        object Albums : Images(ALLOW_ONLINE_ALBUM_COVERS_KEY, false)
    }

    sealed class Lyrics(preferenceKey: String, isOnByDefault: Boolean) :
        NetworkFeature(preferenceKey, isOnByDefault) {
        object LRCLib : Lyrics(LRCLIB_ENABLED_KEY, false)
        object BetterLyrics : Lyrics(BETTERLYRICS_ENABLED_KEY, false)
        object Lyrically : Lyrics(LYRICALLY_ENABLED_KEY, false)
    }

    data object Updater : NetworkFeature(UPDATE_SEARCH_MODE_KEY, false) {
        override val isAvailableForCurrentPolicy: Boolean
            get() = !BuildConfig.BUILD_TYPE.equals("playRelease", ignoreCase = true)

        override val isEnabled: Boolean
            get() {
                val updateMode = preferences.requireString(preferenceKey, UpdateSearchMode.NEVER)
                val minElapsedMillis = when (updateMode) {
                    UpdateSearchMode.EVERY_DAY -> TimeUnit.DAYS.toMillis(1)
                    UpdateSearchMode.EVERY_FIFTEEN_DAYS -> TimeUnit.DAYS.toMillis(15)
                    UpdateSearchMode.WEEKLY -> TimeUnit.DAYS.toMillis(7)
                    UpdateSearchMode.MONTHLY -> TimeUnit.DAYS.toMillis(30)
                    else -> -1
                }
                val elapsedMillis = System.currentTimeMillis() - Preferences.lastUpdateSearch
                return ((minElapsedMillis > -1) && elapsedMillis >= minElapsedMillis)
            }
    }

    companion object : KoinComponent {
        const val ALLOW_ONLINE_ARTIST_IMAGES_KEY = "allow_online_artist_images"
        const val ALLOW_ONLINE_ALBUM_COVERS_KEY = "allow_online_album_covers"
        const val BETTERLYRICS_ENABLED_KEY = "betterlyrics_enabled"
        const val LYRICALLY_ENABLED_KEY = "lyrically_enabled"
        const val LRCLIB_ENABLED_KEY = "lrclib_enabled"
        const val UPDATE_SEARCH_MODE_KEY = "update_search_mode"

        fun isOnline(): Boolean {
            val context = get<Context>()
            val cm = context.getSystemService<ConnectivityManager>() ?: return false
            val nc = cm.getNetworkCapabilities(cm.activeNetwork)
            return nc != null && (nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR))
        }
    }
}
