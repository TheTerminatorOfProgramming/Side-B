package com.ttop.audiodeck.ui.screen.library.albums

import android.app.Application
import androidx.lifecycle.*
import com.ttop.audiodeck.core.model.task.Result
import com.ttop.audiodeck.data.local.repository.Repository
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.network.NetworkFeature
import com.ttop.audiodeck.data.remote.lastfm.model.LastFmAlbum
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlbumDetailViewModel(
    application: Application,
    private val repository: Repository,
    private val albumId: Long
) : AndroidViewModel(application) {

    private val _albumDetail = MutableLiveData<Album>()

    fun getAlbumDetail(): LiveData<Album> = _albumDetail

    fun getAlbum() = getAlbumDetail().value ?: Album.empty

    fun loadAlbumDetail() = viewModelScope.launch(Dispatchers.IO) {
        _albumDetail.postValue(repository.albumById(albumId))
    }

    fun getSimilarAlbums(album: Album): LiveData<List<Album>> = liveData(Dispatchers.IO) {
        repository.similarAlbums(album).let {
            if (it.isNotEmpty()) emit(it)
        }
    }

    fun getAlbumWiki(album: Album, lang: String?) = liveData(Dispatchers.IO) {
        if (NetworkFeature.Lastfm.Biographies.isAvailable(getApplication())) {
            emit(repository.albumInfo(album.albumArtistName ?: album.artistName, album.name, lang))
        }
    }
}