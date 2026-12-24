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

import androidx.preference.PreferenceManager
import androidx.room.Room
import com.ttop.audiodeck.coil.CustomArtistImageManager
import com.ttop.audiodeck.coil.CustomPlaylistImageManager
import com.ttop.audiodeck.core.AudioDeckDatabase
import com.ttop.audiodeck.core.MediaEventBus
import com.ttop.audiodeck.core.audio.AudioOutputObserver
import com.ttop.audiodeck.data.local.EditTarget
import com.ttop.audiodeck.data.local.MediaStoreWriter
import com.ttop.audiodeck.data.local.backup.BackupManager
import com.ttop.audiodeck.data.local.library.CustomLibraryScanner
import com.ttop.audiodeck.data.repository.*
import com.ttop.audiodeck.data.model.Genre
import com.ttop.audiodeck.data.remote.deezer.DeezerService
import com.ttop.audiodeck.data.remote.discogs.DiscogsService
import com.ttop.audiodeck.data.remote.github.GitHubService
import com.ttop.audiodeck.data.remote.jsonHttpClient
import com.ttop.audiodeck.data.remote.lastfm.LastFmService
import com.ttop.audiodeck.data.remote.listenbrainz.ListenBrainzService
import com.ttop.audiodeck.data.remote.lyrics.LyricsDownloadService
import com.ttop.audiodeck.data.remote.musicbrainz.MusicBrainzService
import com.ttop.audiodeck.data.remote.about.TelegramLinksService
import com.ttop.audiodeck.data.remote.notice.AppNoticeService
import com.ttop.audiodeck.data.remote.provideOkHttp
import com.ttop.audiodeck.data.remote.trivia.SongTriviaRepository
import com.ttop.audiodeck.data.remote.youtube.InnerTubeService
import com.ttop.audiodeck.data.remote.youtube.YouTubeCaptionsService
import com.ttop.audiodeck.data.remote.youtube.YouTubeService
import com.ttop.audiodeck.playback.QueueStateHolder
import com.ttop.audiodeck.playback.ReplayGainScanManager
import com.ttop.audiodeck.playback.SleepTimer
import com.ttop.audiodeck.playback.equalizer.EqualizerManager
import com.ttop.audiodeck.playback.processor.BalanceAudioProcessor
import com.ttop.audiodeck.playback.processor.ReplayGainAudioProcessor
import com.ttop.audiodeck.ui.screen.about.AboutViewModel
import com.ttop.audiodeck.ui.screen.equalizer.EqualizerViewModel
import com.ttop.audiodeck.ui.screen.info.InfoViewModel
import com.ttop.audiodeck.ui.screen.library.LibraryViewModel
import com.ttop.audiodeck.ui.screen.library.albums.AlbumDetailViewModel
import com.ttop.audiodeck.ui.screen.library.artists.ArtistDetailViewModel
import com.ttop.audiodeck.ui.screen.library.folders.FolderDetailViewModel
import com.ttop.audiodeck.ui.screen.library.genres.GenreDetailViewModel
import com.ttop.audiodeck.ui.screen.library.playlists.PlaylistDetailViewModel
import com.ttop.audiodeck.ui.screen.library.search.SearchViewModel
import com.ttop.audiodeck.ui.screen.library.years.YearDetailViewModel
import com.ttop.audiodeck.ui.screen.lyrics.LyricsViewModel
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel
import com.ttop.audiodeck.ui.dialogs.compose.sleeptimer.SleepTimerViewModel
import com.ttop.audiodeck.ui.screen.backup.BackupViewModel
import com.ttop.audiodeck.ui.screen.notice.AppNoticeViewModel
import com.ttop.audiodeck.ui.screen.onboard.OnboardViewModel
import com.ttop.audiodeck.ui.screen.tageditor.TagEditorViewModel
import com.ttop.audiodeck.ui.screen.trivia.SongTriviaViewModel
import com.ttop.audiodeck.ui.screen.update.AndroidApkVerifier
import com.ttop.audiodeck.ui.screen.update.AndroidUpdateNotifier
import com.ttop.audiodeck.ui.screen.update.OkHttpUpdateDownloader
import com.ttop.audiodeck.ui.screen.update.UpdateManager
import com.ttop.audiodeck.ui.screen.update.UpdateViewModel
import com.ttop.audiodeck.ui.screen.video.MusicVideoViewModel
import java.io.File
import org.koin.android.ext.koin.androidApplication
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module

val networkModule = module {
    factory { jsonHttpClient(okHttpClient = get()) }
    factory { provideOkHttp(context = get()) }
    single { GitHubService(client = get()) }
    single { DeezerService(client = get()) }
    single { LastFmService(client = get()) }
    single { ListenBrainzService(client = get()) }
    single { MusicBrainzService(client = get()) }
    single { DiscogsService(client = get()) }
    single { LyricsDownloadService(client = get()) }
    single { YouTubeService(client = get()) }
    single { InnerTubeService(client = get()) }
    single { YouTubeCaptionsService(client = get()) }
    single { AppNoticeService(client = get()) }
    single { TelegramLinksService(client = get()) }
    single {
        UpdateManager(
            updatesDir = File(androidContext().cacheDir, "updates"),
            downloader = OkHttpUpdateDownloader(baseClient = get()),
            apkVerifier = AndroidApkVerifier(context = androidContext()),
            notifier = AndroidUpdateNotifier(context = androidContext())
        )
    }
    single { QueueStateHolder() }
}

private val mainModule = module {
    single {
        androidContext().contentResolver
    }
    single {
        PreferenceManager.getDefaultSharedPreferences(androidContext())
    }
    single {
        SleepTimer()
    }
    single {
        BalanceAudioProcessor()
    }
    single {
        ReplayGainAudioProcessor()
    }
    single {
        EqualizerManager(
            context = androidContext(),
            balanceProcessor = get(),
            replayGainProcessor = get(),
            eqRepository = get(),
            audioOutputObserver = get()
        )
    }
    single {
        MediaStoreWriter(contentResolver = get())
    }
    single {
        CustomArtistImageManager(
            context = androidContext(),
            libraryScanner = get()
        )
    }
    single {
        CustomPlaylistImageManager(context = androidContext())
    }
    single {
        AudioOutputObserver(context = androidContext())
    }
    single {
        MediaEventBus()
    }
    single {
        CustomLibraryScanner(
            context = androidContext(),
            libraryDao = get(),
            mediaEventBus = get()
        )
    }
    single {
        ReplayGainScanManager(songRepository = get())
    }
    factory {
        BackupManager(
            context = androidContext(),
            repository = get(),
            playCountDao = get(),
            lyricsDao = get(),
            customArtistImageManager = get()
        )
    }
}

private val roomModule = module {
    single {
        Room.databaseBuilder(androidContext(), AudioDeckDatabase::class.java, "music_database.db")
            .addMigrations(
                AudioDeckDatabase.MIGRATION_1_2,
                AudioDeckDatabase.MIGRATION_2_3,
                AudioDeckDatabase.MIGRATION_3_4,
                AudioDeckDatabase.MIGRATION_4_5,
                AudioDeckDatabase.MIGRATION_5_6,
                AudioDeckDatabase.MIGRATION_6_7
            )
            .build()
    }

    factory {
        get<AudioDeckDatabase>().libraryDao()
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
        get<AudioDeckDatabase>().queueDao()
    }

    factory {
        get<AudioDeckDatabase>().inclExclDao()
    }

    factory {
        get<AudioDeckDatabase>().lyricsDao()
    }
    factory {
        get<AudioDeckDatabase>().autoEqDao()
    }
}

private val dataModule = module {
    single {
        RealRepository(
            context = androidContext(),
            songRepository = get(),
            albumRepository = get(),
            artistRepository = get(),
            genreRepository = get(),
            smartRepository = get(),
            specialRepository = get(),
            playlistRepository = get(),
            searchRepository = get(),
            networkRepository = get(),
            libraryScanner = get()
        )
    } bind Repository::class

    single {
        RealSongRepository(
            context = androidContext(),
            libraryDao = get(),
            libraryScanner = get()
        )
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
        RealGenreRepository(songRepository = get())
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
            playCountDao = get(),
            database = get(),
            libraryScanner = get()
        )
    } bind SmartRepository::class

    single {
        RealSpecialRepository(
            songRepository = get(),
            libraryScanner = get()
        )
    } bind SpecialRepository::class

    single {
        RealLyricsRepository(
            context = androidContext(),
            preferences = get(),
            lyricsDownloadService = get(),
            lyricsDao = get(),
            libraryDao = get()
        )
    } bind LyricsRepository::class

    single {
        NetworkRepositoryImpl(
            context = androidContext(),
            preferences = get(),
            lastFmService = get(),
            listenBrainzService = get(),
            deezerService = get(),
            musicBrainzService = get(),
            discogsService = get()
        )
    } bind NetworkRepository::class

    single {
        RealAutoEqRepository(gitHubService = get(), autoEqDao = get())
    } bind AutoEqRepository::class

    single {
        MusicVideoRepository(
            context = androidContext(),
            youTubeService = get(),
            innerTubeService = get()
        )
    }

    single {
        SongTriviaRepository(
            httpClient = get(),
            lastFmService = get(),
            musicBrainzService = get(),
            playCountDao = get()
        )
    }
}

private val viewModule = module {
    viewModel {
        LibraryViewModel(
            repository = get(),
            customPlaylistImageManager = get(),
            customLibraryScanner = get()
        )
    }

    viewModel {
        PlayerViewModel(queueStateHolder = get())
    }

    viewModel {
        EqualizerViewModel(
            equalizerManager = get(),
            audioOutputObserver = get(),
            mediaStoreWriter = get(),
            replayGainScanManager = get()
        )
    }

    viewModel {
        SleepTimerViewModel(
            application = androidApplication(),
            sleepTimer = get()
        )
    }

    viewModel { (albumId: Long) ->
        AlbumDetailViewModel(
            application = androidApplication(),
            repository = get(),
            albumId = albumId
        )
    }

    viewModel { (artistId: Long, artistName: String?) ->
        ArtistDetailViewModel(
            application = androidApplication(),
            repository = get(),
            artistId = artistId,
            artistName = artistName
        )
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
        TagEditorViewModel(
            repository = get(),
            mediaEventBus = get(),
            customArtistImageManager = get(),
            target = target
        )
    }

    viewModel {
        LyricsViewModel(application = androidApplication(), preferences = get(), repository = get())
    }

    viewModel {
        InfoViewModel(repository = get())
    }

    viewModel {
        AboutViewModel(telegramLinksService = get())
    }

    viewModel {
        UpdateViewModel(updateService = get(), updateManager = get())
    }

    viewModel {
        AppNoticeViewModel(noticeService = get())
    }

    viewModel {
        BackupViewModel(contentResolver = get(), preferences = get(), backupManager = get())
    }

    viewModel {
        OnboardViewModel(
            backupManager = get(),
            replayGainScanManager = get()
        )
    }

    viewModel {
        MusicVideoViewModel(repository = get(), captionsService = get())
    }

    viewModel {
        SongTriviaViewModel(repository = get())
    }
}

val appModules = listOf(networkModule, mainModule, roomModule, dataModule, viewModule)