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
import com.ttop.audiodeck.data.remote.lastfm.LastFmService
import com.ttop.audiodeck.data.remote.lyrics.LyricsDownloadService
import com.ttop.audiodeck.core.androidauto.AutoMusicProvider
import com.ttop.audiodeck.core.audio.AudioOutputObserver
import com.ttop.audiodeck.core.audio.SoundSettings
import com.ttop.audiodeck.core.AudioDeckDatabase
import com.ttop.audiodeck.data.remote.deezer.DeezerService
import com.ttop.audiodeck.data.remote.jsonHttpClient
import com.ttop.audiodeck.data.remote.provideDefaultCache
import com.ttop.audiodeck.data.remote.provideOkHttp
import com.ttop.audiodeck.data.model.Genre
import com.ttop.audiodeck.data.local.MediaStoreWriter
import com.ttop.audiodeck.data.local.repository.AlbumRepository
import com.ttop.audiodeck.data.local.repository.ArtistRepository
import com.ttop.audiodeck.data.local.repository.GenreRepository
import com.ttop.audiodeck.data.local.repository.LyricsRepository
import com.ttop.audiodeck.data.local.repository.PlaylistRepository
import com.ttop.audiodeck.data.local.repository.RealAlbumRepository
import com.ttop.audiodeck.data.local.repository.RealArtistRepository
import com.ttop.audiodeck.data.local.repository.RealGenreRepository
import com.ttop.audiodeck.data.local.repository.RealLyricsRepository
import com.ttop.audiodeck.data.local.repository.RealPlaylistRepository
import com.ttop.audiodeck.data.local.repository.RealRepository
import com.ttop.audiodeck.data.local.repository.RealSearchRepository
import com.ttop.audiodeck.data.local.repository.RealSmartRepository
import com.ttop.audiodeck.data.local.repository.RealSongRepository
import com.ttop.audiodeck.data.local.repository.RealSpecialRepository
import com.ttop.audiodeck.data.local.repository.Repository
import com.ttop.audiodeck.data.local.repository.SearchRepository
import com.ttop.audiodeck.data.local.repository.SmartRepository
import com.ttop.audiodeck.data.local.repository.SongRepository
import com.ttop.audiodeck.data.local.repository.SpecialRepository
import com.ttop.audiodeck.service.MusicService
import com.ttop.audiodeck.service.MusicServiceConnection
import com.ttop.audiodeck.service.equalizer.EqualizerManager
import com.ttop.audiodeck.service.playback.PlaybackManager
import com.ttop.audiodeck.service.queue.QueueManager
import com.ttop.audiodeck.data.local.EditTarget
import com.ttop.audiodeck.ui.screen.about.AboutViewModel
import com.ttop.audiodeck.ui.screen.library.albums.AlbumDetailViewModel
import com.ttop.audiodeck.ui.screen.library.artists.ArtistDetailViewModel
import com.ttop.audiodeck.ui.screen.equalizer.EqualizerViewModel
import com.ttop.audiodeck.ui.screen.sound.SoundSettingsViewModel
import com.ttop.audiodeck.ui.screen.library.folders.FolderDetailViewModel
import com.ttop.audiodeck.ui.screen.library.genres.GenreDetailViewModel
import com.ttop.audiodeck.ui.screen.info.InfoViewModel
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.screen.library.playlists.PlaylistDetailViewModel
import com.ttop.audiodeck.ui.screen.library.search.SearchViewModel
import com.ttop.audiodeck.ui.screen.tageditor.TagEditorViewModel
import com.ttop.audiodeck.ui.screen.library.years.YearDetailViewModel
import com.ttop.audiodeck.data.local.AlbumCoverSaver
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
        AlbumCoverSaver(context = androidContext(), mediaStoreWriter = get())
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
        LibraryViewModel(repository = get(), inclExclDao = get())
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
        LyricsViewModel(preferences = get(), queueManager = get(), lyricsRepository = get())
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