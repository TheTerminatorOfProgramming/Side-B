package com.ttop.audiodeck.playback.shuffle

import android.util.Log
import com.ttop.audiodeck.core.model.shuffle.GroupShuffleMode
import com.ttop.audiodeck.core.model.shuffle.SpecialShuffleMode
import com.ttop.audiodeck.core.sort.SongSortMode
import com.ttop.audiodeck.data.SongProvider
import com.ttop.audiodeck.data.repository.Repository
import com.ttop.audiodeck.data.model.ExpandedSong
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.extensions.media.displayArtistName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.math.ln

class ShuffleManager : KoinComponent {

    private val repository: Repository by inject()

    suspend fun applySmartShuffle(songs: List<Song>, mode: SpecialShuffleMode): List<Song> {
        if (songs.isEmpty()) return emptyList()

        val expandedSongs = songs.expandSongsBatch()
        val now = System.currentTimeMillis()
        return try {
            val shuffledExpanded = when (mode) {
                SpecialShuffleMode.PureRandom -> expandedSongs.shuffled()

                SpecialShuffleMode.MostPlayed -> weightedShuffle(expandedSongs) {
                    ln(it.playCount.toDouble() + 1.0) + 1.0
                }

                SpecialShuffleMode.MostPlayedArtists -> {
                    val artistWeights = expandedSongs
                        .groupBy { it.displayArtistName() }
                        .mapValues { entry ->
                            ln(entry.value.sumOf { s -> s.playCount }.toDouble() + 1.0)
                        }

                    weightedShuffle(songs) { song ->
                        1.0 + (artistWeights[song.displayArtistName()] ?: 1.0)
                    }
                }

                SpecialShuffleMode.MostPlayedAlbums -> {
                    val albumWeights = expandedSongs
                        .groupBy { song -> song.albumId }
                        .mapValues { entry ->
                            entry.value.sumOf { it.playCount }.toDouble()
                        }

                    weightedShuffle(expandedSongs) { song ->
                        1.0 + (albumWeights[song.albumId] ?: 0.0)
                    }
                }

                SpecialShuffleMode.FavoriteSongs -> weightedShuffle(expandedSongs) { song ->
                    if (song.isFavorite) 6.0 else 1.0
                }

                SpecialShuffleMode.ForgottenSongs -> weightedShuffle(expandedSongs) { song ->
                    val days = ((now - song.lastPlayedAt).coerceAtLeast(0L)) / MILLIS_IN_DAY
                    ln(days + 1.0).coerceAtLeast(0.1)
                }

                SpecialShuffleMode.RecentlyAdded -> weightedShuffle(expandedSongs) { song ->
                    recentlyAddedWeight(song.dateAdded, now)
                }

                SpecialShuffleMode.ShuffleByAlbum -> shuffleByAlbum(expandedSongs)

                SpecialShuffleMode.Discovery -> weightedShuffle(expandedSongs) { song ->
                    discoveryWeight(song, now)
                }

                SpecialShuffleMode.Combined -> calculateCombinedShuffle(expandedSongs, now)
            }

            shuffledExpanded.map { it }
        } catch (e: Exception) {
            Log.e("ShuffleManager", "applySmartShuffle() failed in mode: $mode", e)
            songs.shuffled()
        }
    }

    internal fun calculateCombinedShuffle(items: List<ExpandedSong>, now: Long): List<ExpandedSong> {
        val maxPlayCount = items.maxOfOrNull { it.playCount }?.coerceAtLeast(1) ?: 1
        val maxDaysSincePlayed = items.maxOfOrNull { (now - it.lastPlayedAt).coerceAtLeast(0L) }?.coerceAtLeast(1L) ?: 1L
        val maxAge = items.maxOfOrNull { (now - dateAddedToMillis(it.dateAdded)).coerceAtLeast(0L) }?.coerceAtLeast(1L) ?: 1L

        return weightedShuffle(items) { song ->
            combinedWeight(song, now, maxPlayCount, maxDaysSincePlayed, maxAge)
        }
    }

    private suspend fun List<Song>.expandSongsBatch(): List<ExpandedSong> {
        val playCountsMap = repository.findSongsInPlayCount(this).associateBy { it.id }
        val favorites = repository.findSongsInFavorites(this).map { it.id }.toSet()
        return this.map { song ->
            val stats = playCountsMap[song.id]
            ExpandedSong(
                song = song,
                playCount = stats?.playCount ?: 0,
                skipCount = stats?.skipCount ?: 0,
                lastPlayedAt = stats?.timePlayed ?: 0L,
                isFavorite = favorites.contains(song.id)
            )
        }
    }

    private fun <T> weightedShuffle(items: List<T>, weightFunc: (T) -> Double): List<T> {
        if (items.isEmpty()) return emptyList()

        val rng = java.util.Random(System.nanoTime())

        return items
            .map { item ->
                val weight = weightFunc(item)
                val safeWeight = if (weight.isFinite() && weight > 0) weight else 1.0

                val r = rng.nextDouble().coerceAtLeast(Double.MIN_VALUE)
                val score = ln(r) / safeWeight

                Pair(item, score)
            }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    suspend fun <T : SongProvider> shuffleByProvider(
        providers: List<T>?,
        mode: GroupShuffleMode,
        sortMode: SongSortMode
    ): List<Song> = withContext(Dispatchers.IO) {
        if (providers.isNullOrEmpty()) {
            emptyList()
        } else {
            val mutableProviders = providers.toMutableList()
            when (mode) {
                GroupShuffleMode.ByGroup -> {
                    mutableProviders.shuffle()
                    mutableProviders.flatMap { group ->
                        with(sortMode) { group.songs.sorted() }
                    }
                }

                GroupShuffleMode.BySong -> {
                    mutableProviders.flatMap { it.songs.shuffled() }
                }

                GroupShuffleMode.FullRandom -> {
                    mutableProviders.shuffle()
                    mutableProviders.flatMap { it.songs.shuffled() }
                }
            }
        }
    }

    companion object {
        private const val MILLIS_IN_DAY = 86400000.0
        private const val SECONDS_TIMESTAMP_THRESHOLD = 100_000_000_000L
        private const val WEIGHT_PLAY_COUNT = 0.4
        private const val WEIGHT_FORGOTTENNESS = 0.3
        private const val WEIGHT_RECENCY = 0.3
        private const val FAVORITE_MULTIPLIER = 1.2

        internal fun dateAddedToMillis(dateAdded: Long): Long {
            if (dateAdded <= 0L) return 0L
            return if (dateAdded > SECONDS_TIMESTAMP_THRESHOLD) dateAdded else dateAdded * 1000L
        }

        internal fun recentlyAddedWeight(dateAdded: Long, nowMillis: Long): Double {
            val daysOld = ((nowMillis - dateAddedToMillis(dateAdded)).coerceAtLeast(0L)) / MILLIS_IN_DAY
            val weight = 10.0 / (daysOld + 1.0)
            return weight.coerceAtLeast(0.1)
        }

        internal fun combinedWeight(
            song: ExpandedSong,
            nowMillis: Long,
            maxPlayCount: Int,
            maxDaysSincePlayed: Long,
            maxAge: Long
        ): Double {
            val playCountScore = song.playCount.toDouble() / maxPlayCount.toDouble()

            val daysSincePlayed = (nowMillis - song.lastPlayedAt).coerceAtLeast(0L)
            val forgottenScore = daysSincePlayed.toDouble() / maxDaysSincePlayed.toDouble()

            val age = (nowMillis - dateAddedToMillis(song.dateAdded)).coerceAtLeast(0L)
            val recencyScore = 1.0 - (age.toDouble() / maxAge.toDouble())

            val favMultiplier = if (song.isFavorite) FAVORITE_MULTIPLIER else 1.0
            val finalWeight = (
                (WEIGHT_PLAY_COUNT * playCountScore) +
                    (WEIGHT_FORGOTTENNESS * forgottenScore) +
                    (WEIGHT_RECENCY * recencyScore)
                ) * favMultiplier

            return finalWeight.coerceAtLeast(0.01)
        }

        internal fun <T : Song> shuffleByAlbum(
            items: List<T>,
            random: kotlin.random.Random = kotlin.random.Random.Default
        ): List<T> {
            if (items.size <= 1) return items
            val groups = items
                .groupBy { song ->
                    if (song.albumId > 0L) "id:${song.albumId}"
                    else "name:${song.albumName.trim().lowercase()}"
                }
                .values
                .toMutableList()
            groups.shuffle(random)
            return groups.flatMap { albumSongs ->
                albumSongs.sortedWith(
                    compareBy<T>(
                        { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE },
                        { it.title.lowercase() },
                        { it.id }
                    )
                )
            }
        }

        internal fun discoveryWeight(song: ExpandedSong, nowMillis: Long): Double {
            val playCount = song.playCount.coerceAtLeast(0)
            val skipCount = song.skipCount.coerceAtLeast(0)
            val novelty = 6.0 / (playCount.toDouble() + 1.0)
            val staleness = if (song.lastPlayedAt <= 0L) {
                3.0
            } else {
                val daysSincePlayed = ((nowMillis - song.lastPlayedAt).coerceAtLeast(0L)) / MILLIS_IN_DAY
                1.0 + (ln(daysSincePlayed + 1.0) * 0.45)
            }
            val skipPenalty = 1.0 / (1.0 + (skipCount.toDouble() * 0.35))
            return (novelty * staleness * skipPenalty).coerceAtLeast(0.05)
        }
    }
}