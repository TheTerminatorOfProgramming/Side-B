package com.ttop.audiodeck.viewmodels.playlistdetail

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import com.ttop.audiodeck.database.SongEntity
import com.ttop.audiodeck.repository.PlaylistRepository

class PlaylistDetailViewModel(
    private val playlistRepository: PlaylistRepository,
    private var playlistId: Long
) : ViewModel() {
    fun getSongs(): LiveData<List<SongEntity>> =
        playlistRepository.getSongs(playlistId)

    fun playlistExists(): LiveData<Boolean> =
        playlistRepository.checkPlaylistExists(playlistId)

    fun getPlaylist() = playlistRepository.playlistWithSongsObservable(playlistId)
}