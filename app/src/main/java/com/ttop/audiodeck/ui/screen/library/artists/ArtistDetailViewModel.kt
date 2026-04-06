package com.ttop.audiodeck.ui.screen.library.artists

import android.app.Application
import androidx.lifecycle.*
import com.ttop.audiodeck.core.model.task.Result
import com.ttop.audiodeck.data.local.repository.Repository
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.network.NetworkFeature
import com.ttop.audiodeck.data.remote.lastfm.model.LastFmArtist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ArtistDetailViewModel(
    application: Application,
    private val repository: Repository,
    private val artistId: Long,
    private val artistName: String?
) : AndroidViewModel(application) {

    private val _artistDetail = MutableLiveData<Artist>()

    fun getArtist() = getArtistDetail().value ?: Artist.empty

    fun getArtistDetail(): LiveData<Artist> = _artistDetail

    fun loadArtistDetail() = viewModelScope.launch(Dispatchers.IO) {
        val artist = if (!artistName.isNullOrEmpty()) {
            repository.albumArtistByName(artistName)
        } else if (artistId != -1L) {
            repository.artistById(artistId)
        } else {
            Artist.empty
        }

        // Validate artist before posting to UI
        if (artist == Artist.empty || (artist.albums.isEmpty() && artist.songs.isEmpty())) {
            _artistDetail.postValue(Artist.empty)
        } else {
            _artistDetail.postValue(artist)
        }
    }

    fun getSimilarArtists(artist: Artist): LiveData<List<Artist>> = liveData(Dispatchers.IO) {
        emit(repository.similarAlbumArtists(artist).sortedBy { it.name })
    }

    fun getArtistBio(
        name: String,
        lang: String?,
        cache: String?
    ): LiveData<LastFmArtist?> = liveData(Dispatchers.IO) {
        if (NetworkFeature.Lastfm.Biographies.isAvailable(getApplication())) {
            emit(repository.artistInfo(name, lang, cache))
        }
    }
}