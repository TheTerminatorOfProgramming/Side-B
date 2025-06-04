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

package com.ttop.apex2

import androidx.preference.PreferenceManager
import androidx.room.Room
import com.ttop.apex2.androidauto.AutoMusicProvider
import com.ttop.apex2.audio.SoundSettings
import com.ttop.apex2.database.ApexDatabase
import com.ttop.apex2.helper.UriSongResolver
import com.ttop.apex2.http.deezer.DeezerService
import com.ttop.apex2.http.github.GitHubService
import com.ttop.apex2.http.jsonHttpClient
import com.ttop.apex2.http.lastfm.LastFmService
import com.ttop.apex2.http.lyrics.LyricsService
import com.ttop.apex2.http.provideDefaultCache
import com.ttop.apex2.http.provideOkHttp
import com.ttop.apex2.model.Genre
import com.ttop.apex2.providers.MediaStoreWriter
import com.ttop.apex2.repository.AlbumRepository
import com.ttop.apex2.repository.ArtistRepository
import com.ttop.apex2.repository.GenreRepository
import com.ttop.apex2.repository.PlaylistRepository
import com.ttop.apex2.repository.RealAlbumRepository
import com.ttop.apex2.repository.RealArtistRepository
import com.ttop.apex2.repository.RealGenreRepository
import com.ttop.apex2.repository.RealPlaylistRepository
import com.ttop.apex2.repository.RealRepository
import com.ttop.apex2.repository.RealSearchRepository
import com.ttop.apex2.repository.RealSmartRepository
import com.ttop.apex2.repository.RealSongRepository
import com.ttop.apex2.repository.RealSpecialRepository
import com.ttop.apex2.repository.Repository
import com.ttop.apex2.repository.SearchRepository
import com.ttop.apex2.repository.SmartRepository
import com.ttop.apex2.repository.SongRepository
import com.ttop.apex2.repository.SpecialRepository
import com.ttop.apex2.service.equalizer.EqualizerManager
import com.ttop.apex2.service.queue.ShuffleManager
import com.ttop.apex2.ui.activities.tageditor.TagEditorViewModel
import com.ttop.apex2.ui.fragments.LibraryViewModel
import com.ttop.apex2.ui.fragments.albums.AlbumDetailViewModel
import com.ttop.apex2.ui.fragments.artists.ArtistDetailViewModel
import com.ttop.apex2.ui.fragments.equalizer.EqualizerViewModel
import com.ttop.apex2.ui.fragments.folders.FolderDetailViewModel
import com.ttop.apex2.ui.fragments.genres.GenreDetailViewModel
import com.ttop.apex2.ui.fragments.info.InfoViewModel
import com.ttop.apex2.ui.fragments.lyrics.LyricsViewModel
import com.ttop.apex2.ui.fragments.playlists.PlaylistDetailViewModel
import com.ttop.apex2.ui.fragments.search.SearchViewModel
import com.ttop.apex2.ui.fragments.sound.SoundSettingsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module

val networkModule = module {
    factory {
        jsonHttpClient(get())
    }
    factory {
        provideDefaultCache()
    }
    factory {
        provideOkHttp(get(), get())
    }
    single {
        GitHubService(androidContext(), get())
    }
    single {
        DeezerService(get())
    }
    single {
        LastFmService(get())
    }
    single {
        LyricsService(androidContext(), get())
    }
}

private val autoModule = module {
    single {
        AutoMusicProvider(androidContext(), get())
    }
}

private val mainModule = module {
    single {
        androidContext().contentResolver
    }
    single {
        EqualizerManager(androidContext())
    }
    single {
        SoundSettings(androidContext())
    }
    single {
        MediaStoreWriter(androidContext(), get())
    }
    single {
        PreferenceManager.getDefaultSharedPreferences(androidContext())
    }
}

private val roomModule = module {
    single {
        Room.databaseBuilder(androidContext(), ApexDatabase::class.java, "music_database.db")
            .build()
    }

    factory {
        get<ApexDatabase>().playlistDao()
    }

    factory {
        get<ApexDatabase>().playCountDao()
    }

    factory {
        get<ApexDatabase>().historyDao()
    }

    factory {
        get<ApexDatabase>().inclExclDao()
    }

    factory {
        get<ApexDatabase>().lyricsDao()
    }
}

private val dataModule = module {
    single {
        RealRepository(
            androidContext(),
            get(),
            get(),
            get(),
            get(),
            get(),
            get(),
            get(),
            get(),
            get(),
            get()
        )
    } bind Repository::class

    single {
        RealSongRepository(get())
    } bind SongRepository::class

    single {
        RealAlbumRepository(get())
    } bind AlbumRepository::class

    single {
        RealArtistRepository(get(), get())
    } bind ArtistRepository::class

    single {
        RealPlaylistRepository(androidContext(), get(), get())
    } bind PlaylistRepository::class

    single {
        RealGenreRepository(get(), get())
    } bind GenreRepository::class

    single {
        RealSearchRepository(get(), get(), get(), get(), get(), get())
    } bind SearchRepository::class

    single {
        RealSmartRepository(androidContext(), get(), get(), get(), get(), get())
    } bind SmartRepository::class

    single {
        RealSpecialRepository(get())
    } bind SpecialRepository::class

    single {
        UriSongResolver(androidContext(), get(), get())
    }

    single {
        ShuffleManager(get())
    }
}

private val viewModule = module {
    viewModel {
        LibraryViewModel(get(), get(), get(), get(), get())
    }

    viewModel {
        EqualizerViewModel(get(), get(), get())
    }

    viewModel { (albumId: Long) ->
        AlbumDetailViewModel(get(), albumId)
    }

    viewModel { (artistId: Long, artistName: String?) ->
        ArtistDetailViewModel(get(), artistId, artistName)
    }

    viewModel { (playlistId: Long) ->
        PlaylistDetailViewModel(get(), playlistId)
    }

    viewModel { (genre: Genre) ->
        GenreDetailViewModel(get(), genre)
    }

    viewModel { (path: String) ->
        FolderDetailViewModel(get(), path)
    }

    viewModel {
        SearchViewModel(get())
    }

    viewModel { (id: Long, name: String?) ->
        TagEditorViewModel(get(), id, name)
    }

    viewModel {
        LyricsViewModel(get(), get())
    }

    viewModel {
        InfoViewModel(get())
    }

    viewModel {
        SoundSettingsViewModel(get())
    }
}

val appModules = listOf(networkModule, autoModule, mainModule, roomModule, dataModule, viewModule)