package com.ttop.audiodeck.core.model.sort

import com.ttop.audiodeck.R

sealed class SortItem(val group: Int, val id: Int, val title: Int)

sealed class KeySortItem(id: Int, title: Int, val key: SortKey)
    : SortItem(group = 0, id = id, title = title) {

    object Name : KeySortItem(
        R.id.action_sort_order_name,
        R.string.sort_order_name,
        SortKey.Name
    )

    object Album : KeySortItem(
        R.id.action_sort_order_album,
        R.string.sort_order_album,
        SortKey.Album
    )

    object Artist : KeySortItem(
        R.id.action_sort_order_artist,
        R.string.sort_order_artist,
        SortKey.Artist
    )

    object Year : KeySortItem(
        R.id.action_sort_order_year,
        R.string.sort_order_year,
        SortKey.Year
    )

    object Track : KeySortItem(
        R.id.action_sort_order_track_list,
        R.string.sort_order_track_list,
        SortKey.Track
    )

    object SongCount : KeySortItem(
        R.id.action_sort_order_number_of_songs,
        R.string.sort_order_number_of_songs,
        SortKey.SongCount
    )

    object AlbumCount : KeySortItem(
        R.id.action_sort_order_number_of_albums,
        R.string.sort_order_number_of_albums,
        SortKey.AlbumCount
    )

    object FileName : KeySortItem(
        R.id.action_sort_order_file_name,
        R.string.sort_order_file_name,
        SortKey.FileName
    )
}

object DescendingItem : SortItem(
    group = 1,
    id = R.id.action_sort_order_descending,
    title = R.string.sort_order_descending
)