package com.ttop.audiodeck.ui.screen.info

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.liveData
import androidx.lifecycle.viewModelScope
import com.ttop.audiodeck.data.local.MetadataReader
import com.ttop.audiodeck.data.local.library.AudioFormatSupport
import com.ttop.audiodeck.data.repository.Repository
import com.ttop.audiodeck.data.mapper.toPlayCount
import com.ttop.audiodeck.data.model.Album
import com.ttop.audiodeck.data.model.Artist
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.files.asReadableFileSize
import com.ttop.audiodeck.extensions.files.getHumanReadableSize
import com.ttop.audiodeck.extensions.files.getPrettyAbsolutePath
import com.ttop.audiodeck.extensions.files.toAudioFile
import com.ttop.audiodeck.extensions.media.asNumberOfTimes
import com.ttop.audiodeck.extensions.media.replayGainStr
import com.ttop.audiodeck.extensions.media.songDurationStr
import com.ttop.audiodeck.extensions.utilities.dateStr
import com.ttop.audiodeck.extensions.utilities.format
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import org.jaudiotagger.audio.AudioHeader
import java.io.File
import kotlin.text.format

class InfoViewModel(
    private val repository: Repository
) : ViewModel() {

    private val _songInfoUiState = MutableStateFlow(
        SongInfoUiState(
            isLoading = true,
            isSuccess = false
        )
    )
    val songInfoUiState = _songInfoUiState.asStateFlow()

    fun loadAlbum(id: Long): LiveData<Album> = liveData(Dispatchers.IO) {
        if (id != -1L) {
            emit(repository.albumById(id))
        } else {
            emit(Album.empty)
        }
    }

    fun loadArtist(id: Long, name: String?): LiveData<Artist> = liveData(Dispatchers.IO) {
        val artist = when {
            !name.isNullOrEmpty() && id == -1L -> {
                val albumArtist = repository.albumArtistByName(name)
                if (albumArtist != Artist.empty && albumArtist.songs.isNotEmpty()) {
                    albumArtist
                } else {
                    repository.artistByName(name)
                }
            }
            !name.isNullOrEmpty() -> repository.artistByName(name)
            id != -1L -> repository.artistById(id)
            else -> Artist.empty
        }
        emit(artist)
    }

    fun playInfo(songs: List<Song>): LiveData<PlayInfoResult> = liveData(Dispatchers.IO) {
        val playCountEntities = repository.findSongsInPlayCount(songs).sortedByDescending { it.playCount }
        if (playCountEntities.isEmpty()) {
            emit(PlayInfoResult(-1, -1, -1, songs.map { it.toPlayCount() }))
        } else {
            val totalPlayCount = playCountEntities.sumOf { it.playCount }
            val totalSkipCount = playCountEntities.sumOf { it.skipCount }
            val lastPlayDate = playCountEntities.maxOf { it.timePlayed }
            emit(PlayInfoResult(totalPlayCount, totalSkipCount, lastPlayDate, playCountEntities))
        }
    }

    fun refreshSongInfo(context: Context, song: Song) = viewModelScope.launch(Dispatchers.IO) {
        val uiState = SongInfoUiState(isLoading = true, isSuccess = false)
        _songInfoUiState.value = uiState

        val songInfo = runCatching {
            val playCountEntity = repository.findSongInPlayCount(song.id) ?: song.toPlayCount()
            val playCount = playCountEntity.playCount.asNumberOfTimes(context)
            val skipCount = playCountEntity.skipCount.asNumberOfTimes(context)
            val lastPlayed = context.dateStr(playCountEntity.timePlayed)

            val dateModified = song.dateModified.format(context)
            val year = if (song.year > 0) song.year.toString() else null
            val trackLength = song.songDurationStr()
            val replayGain = song.replayGainStr(context)

            val metadataReader = MetadataReader(song.uri)
            val file = File(song.data)
            val filePath = file.getPrettyAbsolutePath()
            val fileSize = if (file.canRead() && file.length() > 0L) {
                file.getHumanReadableSize()
            } else {
                song.size.asReadableFileSize()
            }
            val audioHeaderInfo = getAudioHeader(
                header = file.takeIf { it.canRead() }?.toAudioFile()?.audioHeader,
                metadataReader = metadataReader,
                filePath = song.data
            )

            if (!metadataReader.hasMetadata) {
                SongInfo(
                    playCount = playCount,
                    skipCount = skipCount,
                    lastPlayedDate = lastPlayed,
                    filePath = filePath,
                    fileSize = fileSize,
                    trackLength = trackLength,
                    dateModified = dateModified,
                    audioHeaderInfo = audioHeaderInfo,
                    title = song.title,
                    album = song.albumName,
                    artist = song.artistName,
                    albumArtist = song.albumArtistName,
                    albumYear = year,
                    replayGain = replayGain
                )
            } else {

                val title = metadataReader.first(MetadataReader.TITLE)
                val album = metadataReader.first(MetadataReader.ALBUM)
                val artist = metadataReader.merge(MetadataReader.ARTIST)
                val albumArtist = metadataReader.first(MetadataReader.ALBUM_ARTIST)

                val trackNumber = getNumberAndTotal(
                    metadataReader.value(MetadataReader.TRACK_NUMBER),
                    metadataReader.value(MetadataReader.TRACK_TOTAL)
                )
                val discNumber = getNumberAndTotal(
                    metadataReader.value(MetadataReader.DISC_NUMBER),
                    metadataReader.value(MetadataReader.DISC_TOTAL)
                )

                val composer = metadataReader.merge(MetadataReader.COMPOSER)
                val conductor = metadataReader.merge(MetadataReader.PRODUCER)
                val publisher = metadataReader.merge(MetadataReader.COPYRIGHT)
                val lyricist = metadataReader.merge(MetadataReader.LYRICIST)
                val arranger = metadataReader.merge(MetadataReader.ARRANGER)
                val genre = metadataReader.merge(MetadataReader.GENRE)
                val comment = metadataReader.value(MetadataReader.COMMENT)

                SongInfo(
                    playCount = playCount,
                    skipCount = skipCount,
                    lastPlayedDate = lastPlayed,
                    filePath = filePath,
                    fileSize = fileSize,
                    trackLength = trackLength,
                    dateModified = dateModified,
                    audioHeaderInfo = audioHeaderInfo,
                    title = title ?: song.title,
                    album = album,
                    artist = artist,
                    albumArtist = albumArtist,
                    albumYear = year,
                    trackNumber = trackNumber,
                    discNumber = discNumber,
                    composer = composer,
                    conductor = conductor,
                    publisher = publisher,
                    lyricist = lyricist,
                    arranger = arranger,
                    genre = genre,
                    replayGain = replayGain,
                    comment = comment
                )
            }
        }

        _songInfoUiState.value = uiState.copy(
            isLoading = false,
            isSuccess = songInfo.isSuccess,
            info = songInfo.getOrDefault(SongInfo.Empty)
        )
    }

    fun resetPlaybackStats(context: Context, song: Song) = viewModelScope.launch(Dispatchers.IO) {
        val songInfoState = _songInfoUiState.updateAndGet { it.copy(isLoading = true) }
        if (songInfoState.info != SongInfo.Empty) {
            val playCountEntity = repository.resetPlayCount(song)

            _songInfoUiState.value = songInfoState.copy(
                isLoading = false,
                info = songInfoState.info.copy(
                    playCount = playCountEntity.playCount.asNumberOfTimes(context),
                    skipCount = playCountEntity.skipCount.asNumberOfTimes(context),
                    lastPlayedDate = context.dateStr(playCountEntity.timePlayed)
                )
            )
        }
    }

    private fun getNumberAndTotal(number: String?, total: String?): String? {
        val numberInt = number?.toIntOrNull() ?: return null
        val totalInt = total?.toIntOrNull()
        return if (totalInt == null || totalInt == 0) {
            numberInt.toString().padStart(2, '0')
        } else {
            "%02d/%02d".format(numberInt, totalInt)
        }
    }

    private fun getAudioHeader(
        header: AudioHeader?,
        metadataReader: MetadataReader,
        filePath: String
    ): AudioHeaderInfo {
        val ext = AudioFormatSupport.extensionOf(filePath)
        val format = header?.format?.takeIf { it.isNotBlank() }
            ?: AudioFormatSupport.displayFormatName(filePath)
        val isLossless = header?.isLossless == true || AudioFormatSupport.isLosslessExtension(ext)
        return AudioHeaderInfo(
            format = format,
            bitrate = metadataReader.bitrate(),
            sampleRate = metadataReader.sampleRate(),
            channels = metadataReader.channelName(),
            variableBitrate = header?.isVariableBitRate == true,
            lossless = isLossless
        )
    }
}