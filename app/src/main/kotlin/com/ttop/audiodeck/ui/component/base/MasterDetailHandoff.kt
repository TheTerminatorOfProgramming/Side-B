/*
 * Copyright (c) 2026 AudioDeck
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

import android.os.Bundle
import androidx.annotation.IdRes
import androidx.fragment.app.Fragment
import androidx.navigation.NavController
import androidx.navigation.fragment.findNavController
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.model.Artist

internal data class MasterDetailHandoff(
    @IdRes val detailDestinationId: Int,
    val arguments: Bundle
)

internal const val KEY_HANDOFF_DESTINATION_ID = "master_detail_handoff_destination_id"
internal const val KEY_HANDOFF_ARGUMENTS = "master_detail_handoff_arguments"
internal const val EXTRA_FROM_SEARCH_RESULT = "extra_from_search_result"

internal fun canPromoteDetailToMasterDetail(
    @IdRes currentDestinationId: Int,
    @IdRes previousDestinationId: Int?,
    hierarchyFolderView: Boolean,
    useCompactSearchLayout: Boolean,
    fromSearchResult: Boolean
): Boolean {
    if (previousDestinationId == null) return false
    return when (currentDestinationId) {
        R.id.nav_album_detail ->
            previousDestinationId == R.id.nav_albums ||
                (previousDestinationId == R.id.nav_search && !useCompactSearchLayout && fromSearchResult)

        R.id.nav_artist_detail ->
            previousDestinationId == R.id.nav_artists ||
                (previousDestinationId == R.id.nav_search && !useCompactSearchLayout && fromSearchResult)

        R.id.nav_playlist_detail ->
            previousDestinationId == R.id.nav_playlists ||
                (previousDestinationId == R.id.nav_search && !useCompactSearchLayout && fromSearchResult)

        R.id.nav_genre_detail ->
            previousDestinationId == R.id.nav_genres ||
                (previousDestinationId == R.id.nav_search && !useCompactSearchLayout && fromSearchResult)

        R.id.nav_year_detail ->
            previousDestinationId == R.id.nav_years

        R.id.nav_folder_detail ->
            previousDestinationId == R.id.nav_folders && !hierarchyFolderView

        else -> false
    }
}

internal fun matchArtistForDetailArgs(
    artists: List<Artist>,
    artistId: Long,
    artistName: String?
): Artist? {
    if (!artistName.isNullOrBlank()) {
        artists.firstOrNull { it.name.equals(artistName, ignoreCase = true) }?.let { return it }
    }
    if (artistId != -1L && artistId != Artist.MULTI_ARTIST_ID) {
        artists.firstOrNull { it.id == artistId }?.let { return it }
    }
    return null
}

internal fun NavController.promoteDetailToMasterDetailIfNeeded(
    isTablet: Boolean,
    hierarchyFolderView: Boolean,
    useCompactSearchLayout: Boolean
): Boolean {
    if (!isTablet) return false
    val currentEntry = currentBackStackEntry ?: return false
    val previousEntry = previousBackStackEntry ?: return false
    val detailArgs = currentEntry.arguments?.let { Bundle(it) } ?: Bundle()
    val fromSearchResult = detailArgs.getBoolean(EXTRA_FROM_SEARCH_RESULT, false)

    if (
        !canPromoteDetailToMasterDetail(
            currentDestinationId = currentEntry.destination.id,
            previousDestinationId = previousEntry.destination.id,
            hierarchyFolderView = hierarchyFolderView,
            useCompactSearchLayout = useCompactSearchLayout,
            fromSearchResult = fromSearchResult
        )
    ) {
        return false
    }

    previousEntry.savedStateHandle[KEY_HANDOFF_DESTINATION_ID] = currentEntry.destination.id
    previousEntry.savedStateHandle[KEY_HANDOFF_ARGUMENTS] = detailArgs
    return popBackStack()
}

internal fun Fragment.peekMasterDetailHandoff(
    @IdRes expectedDetailDestinationId: Int? = null
): MasterDetailHandoff? {
    val savedStateHandle = runCatching {
        findNavController().currentBackStackEntry?.savedStateHandle
    }.getOrNull() ?: return null
    val detailDestinationId = savedStateHandle.get<Int>(KEY_HANDOFF_DESTINATION_ID) ?: return null
    if (expectedDetailDestinationId != null && detailDestinationId != expectedDetailDestinationId) {
        return null
    }
    val arguments = savedStateHandle.get<Bundle>(KEY_HANDOFF_ARGUMENTS) ?: return null
    return MasterDetailHandoff(
        detailDestinationId = detailDestinationId,
        arguments = Bundle(arguments)
    )
}

internal fun Fragment.clearMasterDetailHandoff() {
    val savedStateHandle = runCatching {
        findNavController().currentBackStackEntry?.savedStateHandle
    }.getOrNull() ?: return
    savedStateHandle.remove<Int>(KEY_HANDOFF_DESTINATION_ID)
    savedStateHandle.remove<Bundle>(KEY_HANDOFF_ARGUMENTS)
}
