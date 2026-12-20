/*
 * Copyright (c) 2024 Christians Martínez Alvarado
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

package com.ttop.audiodeck.ui.component.base

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.os.postDelayed
import androidx.navigation.findNavController
import androidx.navigation.navOptions
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.model.Genre
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.currentFragment
import com.ttop.audiodeck.extensions.navigation.albumDetailArgs
import com.ttop.audiodeck.extensions.navigation.genreDetailArgs
import com.ttop.audiodeck.extensions.navigation.navigateToArtist
import com.ttop.audiodeck.extensions.navigation.navigateToGenre
import com.ttop.audiodeck.extensions.showToast
import com.ttop.audiodeck.ui.screen.MainActivity

fun goToArtist(activity: Activity, song: Song) {
    navigateToArtist(activity, song) { args ->
        goToDestination(
            activity,
            R.id.nav_artist_detail,
            args,
            removeTransition = true,
            singleTop = false
        )
    }
}

fun goToAlbum(activity: Activity, song: Song) {
    goToDestination(
        activity,
        R.id.nav_album_detail,
        albumDetailArgs(song.albumId),
        removeTransition = true,
        singleTop = false
    )
}

fun goToGenre(activity: Activity, genre: Genre) {
    if (genre.id <= 0L || genre.name.isBlank()) {
        activity.showToast(R.string.no_genre_for_song)
        return
    }
    goToDestination(
        activity,
        R.id.nav_genre_detail,
        genreDetailArgs(genre),
        singleTop = false
    )
}

fun goToGenres(activity: Activity, genres: List<Genre>) {
    navigateToGenre(activity, genres) { selectedGenre ->
        goToGenre(activity, selectedGenre)
    }
}

fun goToDestination(
    activity: Activity,
    destinationId: Int,
    args: Bundle? = null,
    hidePlayer: Boolean = true,
    removeTransition: Boolean = false,
    singleTop: Boolean = true
) {
    if (activity !is MainActivity) return
    activity.apply {
        if (removeTransition) {
            currentFragment(R.id.fragment_container)?.exitTransition = null
        }

        if (hidePlayer) {
            setBottomNavVisibility(false)
            if (panelState == BottomSheetBehavior.STATE_EXPANDED) {
                collapsePanel()
            }
        }

        Handler(Looper.getMainLooper()).postDelayed(250) {
            val navOptions = when {
                singleTop -> navOptions { launchSingleTop = true }
                else -> null
            }
            findNavController(R.id.fragment_container)
                .navigate(destinationId, args, navOptions)
        }
    }
}
