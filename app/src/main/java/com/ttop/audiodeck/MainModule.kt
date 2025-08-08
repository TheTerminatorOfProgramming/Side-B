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

package com.ttop.audiodeck

import android.content.ComponentName
import androidx.preference.PreferenceManager
import androidx.room.Room
import com.ttop.audiodeck.androidauto.AutoMusicProvider
import com.ttop.audiodeck.audio.AudioOutputObserver
import com.ttop.audiodeck.audio.SoundSettings
import com.ttop.audiodeck.database.AudioDeckDatabase
import com.ttop.audiodeck.helper.UriSongResolver
import com.ttop.audiodeck.http.deezer.DeezerService
import com.ttop.audiodeck.http.jsonHttpClient
import com.ttop.audiodeck.http.lastfm.LastFmService
import com.ttop.audiodeck.http.lyrics.LyricsDownloadService
import com.ttop.audiodeck.http.provideDefaultCache
import com.ttop.audiodeck.http.provideOkHttp
import com.ttop.audiodeck.model.Genre
import com.ttop.audiodeck.providers.MediaStoreWriter
import com.ttop.audiodeck.repository.AlbumRepository
import com.ttop.audiodeck.repository.ArtistRepository
import com.ttop.audiodeck.repository.GenreRepository
import com.ttop.audiodeck.repository.LyricsRepository
import com.ttop.audiodeck.repository.PlaylistRepository
import com.ttop.audiodeck.repository.RealAlbumRepository
import com.ttop.audiodeck.repository.RealArtistRepository
import com.ttop.audiodeck.repository.RealGenreRepository
import com.ttop.audiodeck.repository.RealLyricsRepository
import com.ttop.audiodeck.repository.RealPlaylistRepository
import com.ttop.audiodeck.repository.RealRepository
import com.ttop.audiodeck.repository.RealSearchRepository
import com.ttop.audiodeck.repository.RealSmartRepository
import com.ttop.audiodeck.repository.RealSongRepository
import com.ttop.audiodeck.repository.RealSpecialRepository
import com.ttop.audiodeck.repository.Repository
import com.ttop.audiodeck.repository.SearchRepository
import com.ttop.audiodeck.repository.SmartRepository
import com.ttop.audiodeck.repository.SongRepository
import com.ttop.audiodeck.repository.SpecialRepository
import com.ttop.audiodeck.service.MusicService
import com.ttop.audiodeck.service.MusicServiceConnection
import com.ttop.audiodeck.service.equalizer.EqualizerManager
import com.ttop.audiodeck.service.playback.PlaybackManager
import com.ttop.audiodeck.service.queue.QueueManager
import com.ttop.audiodeck.taglib.EditTarget
import com.ttop.audiodeck.viewmodels.about.AboutViewModel
import com.ttop.audiodeck.viewmodels.albumdetail.AlbumDetailViewModel
import com.ttop.audiodeck.viewmodels.artistdetail.ArtistDetailViewModel
import com.ttop.audiodeck.viewmodels.equalizer.EqualizerViewModel
import com.ttop.audiodeck.viewmodels.equalizer.SoundSettingsViewModel
import com.ttop.audiodeck.viewmodels.folderdetail.FolderDetailViewModel
import com.ttop.audiodeck.viewmodels.genredetail.GenreDetailViewModel
import com.ttop.audiodeck.viewmodels.info.InfoViewModel
import com.ttop.audiodeck.viewmodels.library.LibraryViewModel
import com.ttop.audiodeck.viewmodels.lyrics.LyricsViewModel
import com.ttop.audiodeck.viewmodels.player.PlayerViewModel
import com.ttop.audiodeck.viewmodels.playlistdetail.PlaylistDetailViewModel
import com.ttop.audiodeck.viewmodels.search.SearchViewModel
import com.ttop.audiodeck.viewmodels.tageditor.TagEditorViewModel
import com.ttop.audiodeck.viewmodels.yeardetail.YearDetailViewModel
import com.ttop.audiodeck.worker.SaveCoverWorker
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module

val networkModule = module {
    factory {
        jsonHttpClient(okHttpClient = get())
    }
    factory {
        provideDefaultCache()
    }
    factory {
        provideOkHttp(context = get(), cache = get())
    }
    single {
        DeezerService(client = get())
    }
    single {
        LastFmService(client = get())
    }
    single {
        LyricsDownloadService(client = get())
    }
}

private val autoModule = module {
    single {
        AutoMusicProvider(mContext = androidContext(), repository = get(), queueManager = get())
    }
}

private val mainModule = module {
    single {
        androidContext().contentResolver
    }
    single {
        PreferenceManager.getDefaultSharedPreferences(androidContext())
    }
    single {
        MusicServiceConnection(
            context = androidContext(),
            serviceComponent = ComponentName(androidContext(), MusicService::class.java)
        )
    }
    single {
        EqualizerManager(context = androidContext())
    }
    single {
        QueueManager()
    }
    single {
        PlaybackManager(context = androidContext(), equalizerManager = get(), soundSettings = get())
    }
    single {
        SoundSettings(context = androidContext())
    }
    single {
        MediaStoreWriter(context = androidContext(), contentResolver = get())
    }
    single {
        SaveCoverWorker(context = androidContext(), mediaStoreWriter = get())
    }
    single {
        UriSongResolver(context = androidContext(), contentResolver = get(), songRepository = get())
    }
    single {
        AudioOutputObserver(context = androidContext(), playbackManager = get())
    }
}

private val roomModule = module {
    single {
        Room.databaseBuilder(androidContext(), AudioDeckDatabase::class.java, "music_database.db")
            .addMigrations(AudioDeckDatabase.MIGRATION_1_2)
            .build()
    }

    factory {
        get<AudioDeckDatabase>().playlistDao()
    }

    factory {
        get<AudioDeckDatabase>().playCountDao()
    }

    factory {
        get<AudioDeckDatabase>().historyDao()
    }

    factory {
        get<AudioDeckDatabase>().inclExclDao()
    }

    factory {
        get<AudioDeckDatabase>().lyricsDao()
    }
}

private val dataModule = module {
    single {
        RealRepository(
            context = androidContext(),
            queueManager = get(),
            deezerService = get(),
            lastFmService = get(),
            songRepository = get(),
            albumRepository = get(),
            artistRepository = get(),
            genreRepository = get(),
            smartRepository = get(),
            specialRepository = get(),
            playlistRepository = get(),
            searchRepository = get()
        )
    } bind Repository::class

    single {
        RealSongRepository(inclExclDao = get())
    } bind SongRepository::class

    single {
        RealAlbumRepository(songRepository = get())
    } bind AlbumRepository::class

    single {
        RealArtistRepository(songRepository = get(), albumRepository = get())
    } bind ArtistRepository::class

    single {
        RealPlaylistRepository(
            context = androidContext(),
            songRepository = get(),
            playlistDao = get()
        )
    } bind PlaylistRepository::class

    single {
        RealGenreRepository(contentResolver = get(), songRepository = get())
    } bind GenreRepository::class

    single {
        RealSearchRepository(
            albumRepository = get(),
            songRepository = get(),
            artistRepository = get(),
            playlistRepository = get(),
            genreRepository = get(),
            specialRepository = get()
        )
    } bind SearchRepository::class

    single {
        RealSmartRepository(
            context = androidContext(),
            songRepository = get(),
            albumRepository = get(),
            artistRepository = get(),
            historyDao = get(),
            playCountDao = get()
        )
    } bind SmartRepository::class

    single {
        RealSpecialRepository(songRepository = get())
    } bind SpecialRepository::class

    single {
        RealLyricsRepository(
            context = androidContext(),
            contentResolver = get(),
            lyricsDownloadService = get(),
            lyricsDao = get()
        )
    } bind LyricsRepository::class
}

private val viewModule = module {
    viewModel {
        LibraryViewModel(repository = get(), inclExclDao = get(), uriSongResolver = get())
    }

    viewModel {
        PlayerViewModel(
            serviceConnection = get(),
            queueManager = get(),
            playbackManager = get(),
            saveCoverWorker = get()
        )
    }

    viewModel { (audioSessionId: Int) ->
        EqualizerViewModel(
            contentResolver = get(),
            equalizerManager = get(),
            mediaStoreWriter = get(),
            audioSessionId = audioSessionId
        )
    }

    viewModel { (albumId: Long) ->
        AlbumDetailViewModel(repository = get(), albumId = albumId)
    }

    viewModel { (artistId: Long, artistName: String?) ->
        ArtistDetailViewModel(repository = get(), artistId = artistId, artistName = artistName)
    }

    viewModel { (playlistId: Long) ->
        PlaylistDetailViewModel(playlistRepository = get(), playlistId = playlistId)
    }

    viewModel { (genre: Genre) ->
        GenreDetailViewModel(repository = get(), genre = genre)
    }

    viewModel { (year: Int) ->
        YearDetailViewModel(repository = get(), year = year)
    }

    viewModel { (path: String) ->
        FolderDetailViewModel(repository = get(), folderPath = path)
    }

    viewModel {
        SearchViewModel(repository = get())
    }

    viewModel { (target: EditTarget) ->
        TagEditorViewModel(repository = get(), queueManager = get(), target = target)
    }

    viewModel {
        LyricsViewModel(queueManager = get(), lyricsRepository = get())
    }

    viewModel {
        InfoViewModel(repository = get())
    }

    viewModel {
        SoundSettingsViewModel(audioOutputObserver = get(), soundSettings = get())
    }

    viewModel {
        AboutViewModel()
    }
}

val appModules = listOf(networkModule, autoModule, mainModule, roomModule, dataModule, viewModule)