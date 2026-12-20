package com.ttop.audiodeck.data.remote.trivia

import androidx.annotation.StringRes
import com.ttop.audiodeck.R
import com.ttop.audiodeck.data.local.room.PlayCountDao
import com.ttop.audiodeck.data.model.Song
import com.ttop.audiodeck.data.remote.lastfm.LastFmService
import com.ttop.audiodeck.data.remote.musicbrainz.MusicBrainzService
import com.ttop.audiodeck.extensions.media.displayArtistName
import com.ttop.audiodeck.extensions.media.durationStr
import com.ttop.audiodeck.extensions.media.isArtistNameUnknown
import com.ttop.audiodeck.util.Constants.USER_AGENT
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

enum class TriviaSource(@param:StringRes val labelRes: Int) {
    Wikipedia(R.string.trivia_source_wikipedia),
    LastFm(R.string.trivia_source_lastfm),
    MusicBrainz(R.string.trivia_source_musicbrainz),
    TrackInsight(R.string.trivia_source_track)
}

data class SongTriviaFact(
    val text: String,
    val source: TriviaSource
)

class SongTriviaRepository(
    private val httpClient: HttpClient,
    private val lastFmService: LastFmService,
    private val musicBrainzService: MusicBrainzService,
    private val playCountDao: PlayCountDao
) {
    private val json = Json {
        isLenient = true
        ignoreUnknownKeys = true
    }

    private val cache = ConcurrentHashMap<Long, List<SongTriviaFact>>()

    suspend fun getTriviaForSong(song: Song, forceRefresh: Boolean = false): List<SongTriviaFact> {
        if (song == Song.emptySong || song.title.isBlank()) return emptyList()
        if (!forceRefresh) {
            cache[song.id]?.takeIf { it.isNotEmpty() }?.let { return it }
        }

        val facts = withContext(Dispatchers.IO) {
            val cleanTitle = cleanQueryTitle(song.title)
            val cleanArtist = if (song.isArtistNameUnknown()) "" else song.displayArtistName().trim()

            val collected = coroutineScope {
                val wikiDeferred = async { fetchWikipediaFacts(cleanTitle, cleanArtist) }
                val lastFmDeferred = async { fetchLastFmFacts(cleanTitle, cleanArtist) }
                val mbDeferred = async { fetchMusicBrainzFacts(cleanTitle, cleanArtist) }
                val localDeferred = async { buildLocalFacts(song) }

                val online = buildList {
                    addAll(wikiDeferred.await())
                    addAll(lastFmDeferred.await())
                    addAll(mbDeferred.await())
                }
                val local = localDeferred.await()

                val seen = HashSet<String>()
                val dedupedOnline = online.filter { fact ->
                    val normalized = fact.text.lowercase(Locale.ROOT).replace(WHITESPACE_REGEX, " ").trim()
                    normalized.length >= 20 && seen.add(normalized)
                }.shuffled()

                val dedupedLocal = local.filter { fact ->
                    val normalized = fact.text.lowercase(Locale.ROOT).replace(WHITESPACE_REGEX, " ").trim()
                    normalized.length >= 16 && seen.add(normalized)
                }.shuffled()

                // Surface rich online song trivia first, followed by shuffled local track insights.
                dedupedOnline + dedupedLocal
            }
            collected
        }

        if (facts.isNotEmpty()) {
            cache[song.id] = facts
        }
        return facts
    }

    private suspend fun fetchWikipediaFacts(title: String, artist: String): List<SongTriviaFact> {
        if (title.isBlank()) return emptyList()
        return try {
            val queries = buildList {
                if (artist.isNotBlank()) add("\"$title\" $artist song")
                add("\"$title\" song")
            }
            var pageId: String? = null
            for (query in queries) {
                val searchRaw = httpClient.get(WIKIPEDIA_API_URL) {
                    parameter("action", "query")
                    parameter("list", "search")
                    parameter("srsearch", query)
                    parameter("srlimit", 5)
                    parameter("format", "json")
                    header("User-Agent", USER_AGENT)
                }.bodyAsText()

                val root = json.parseToJsonElement(searchRaw).jsonObject
                val results = root["query"]?.jsonObject?.get("search")?.jsonArray ?: continue
                pageId = pickBestWikipediaPageId(results, title, artist)
                if (pageId != null) break
            }

            if (pageId == null) return emptyList()

            val extractRaw = httpClient.get(WIKIPEDIA_API_URL) {
                parameter("action", "query")
                parameter("prop", "extracts")
                parameter("exintro", 1)
                parameter("explaintext", 1)
                parameter("pageids", pageId)
                parameter("format", "json")
                header("User-Agent", USER_AGENT)
            }.bodyAsText()

            val pages = json.parseToJsonElement(extractRaw)
                .jsonObject["query"]?.jsonObject
                ?.get("pages")?.jsonObject ?: return emptyList()
            val extract = pages[pageId]?.jsonObject
                ?.get("extract")?.jsonPrimitive?.contentOrNull
                ?.trim()
                .orEmpty()

            splitIntoTriviaSentences(extract)
                .take(8)
                .map { SongTriviaFact(text = it, source = TriviaSource.Wikipedia) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun fetchLastFmFacts(title: String, artist: String): List<SongTriviaFact> {
        if (title.isBlank() || artist.isBlank()) return emptyList()
        return try {
            val response = lastFmService.trackInfo(title, artist)
            val track = response.track ?: return emptyList()
            val facts = mutableListOf<SongTriviaFact>()

            val rawWiki = track.wiki?.content?.takeIf { it.isNotBlank() }
                ?: track.wiki?.summary.orEmpty()
            val cleanedWiki = cleanLastFmWiki(rawWiki)
            if (cleanedWiki.isNotBlank()) {
                splitIntoTriviaSentences(cleanedWiki)
                    .take(5)
                    .forEach { facts.add(SongTriviaFact(it, TriviaSource.LastFm)) }
            }

            val listeners = track.listeners?.toLongOrNull() ?: 0L
            val playcount = track.playcount?.toLongOrNull() ?: 0L
            if (listeners >= 1_000L && playcount >= 1_000L) {
                val fmt = NumberFormat.getIntegerInstance(Locale.getDefault())
                facts.add(
                    SongTriviaFact(
                        text = "\"$title\" has been played ${fmt.format(playcount)} times by ${fmt.format(listeners)} listeners on Last.fm.",
                        source = TriviaSource.LastFm
                    )
                )
            }

            val tags = track.toptags?.tag
                ?.mapNotNull { it.name?.trim()?.takeIf { n -> n.isNotBlank() && n.length <= 28 } }
                ?.distinctBy { it.lowercase(Locale.ROOT) }
                ?.take(4)
                .orEmpty()
            if (tags.size >= 2) {
                facts.add(
                    SongTriviaFact(
                        text = "Listeners on Last.fm most commonly tag \"$title\" with: ${tags.joinToString(", ")}.",
                        source = TriviaSource.LastFm
                    )
                )
            }

            facts
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun fetchMusicBrainzFacts(title: String, artist: String): List<SongTriviaFact> {
        if (title.isBlank() || artist.isBlank()) return emptyList()
        return try {
            val search = musicBrainzService.searchRecording(title, artist)
            val match = search.recordings.firstOrNull { recording ->
                recording.title.equals(title, ignoreCase = true) ||
                    recording.title.contains(title, ignoreCase = true)
            } ?: search.recordings.firstOrNull() ?: return emptyList()

            val details = runCatching {
                musicBrainzService.getRecordingDetails(match.id)
            }.getOrDefault(match)

            val facts = mutableListOf<SongTriviaFact>()

            val firstDate = details.firstReleaseDate?.takeIf { it.isNotBlank() }
                ?: details.releases.mapNotNull { it.date?.takeIf { d -> d.isNotBlank() } }.minOrNull()
            if (!firstDate.isNullOrBlank()) {
                facts.add(
                    SongTriviaFact(
                        text = "According to MusicBrainz, \"$title\" was first released on $firstDate.",
                        source = TriviaSource.MusicBrainz
                    )
                )
            }

            val allRelations = buildList {
                addAll(details.relations)
                details.relations.mapNotNull { it.work }.forEach { work ->
                    addAll(work.relations)
                }
            }

            val roleGroups = mapOf(
                "producer" to "Produced by",
                "composer" to "Composed by",
                "lyricist" to "Lyrics written by",
                "writer" to "Written by",
                "mix" to "Mixed by"
            )
            for ((roleKey, prefix) in roleGroups) {
                val names = allRelations
                    .filter { it.type.equals(roleKey, ignoreCase = true) }
                    .mapNotNull { it.artist?.name?.trim()?.takeIf { n -> n.isNotBlank() } }
                    .distinct()
                    .take(4)
                if (names.isNotEmpty()) {
                    facts.add(
                        SongTriviaFact(
                            text = "$prefix ${names.joinToString(", ")}.",
                            source = TriviaSource.MusicBrainz
                        )
                    )
                }
            }

            val distinctReleases = details.releases
                .map { it.title.trim() }
                .filter { it.isNotBlank() }
                .distinctBy { it.lowercase(Locale.ROOT) }
            if (distinctReleases.size >= 3) {
                facts.add(
                    SongTriviaFact(
                        text = "This recording appears across ${distinctReleases.size} cataloged releases, including \"${distinctReleases.first()}\".",
                        source = TriviaSource.MusicBrainz
                    )
                )
            }

            val disambiguation = details.disambiguation?.trim().orEmpty()
            if (disambiguation.length >= 6) {
                facts.add(
                    SongTriviaFact(
                        text = "Recording note: $disambiguation.",
                        source = TriviaSource.MusicBrainz
                    )
                )
            }

            facts
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun buildLocalFacts(song: Song): List<SongTriviaFact> {
        val facts = mutableListOf<SongTriviaFact>()
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)

        if (song.year in 1900..currentYear) {
            val age = currentYear - song.year
            val ageNote = when {
                age == 0 -> "released this year (${song.year})"
                age == 1 -> "released in ${song.year} (1 year ago)"
                else -> "released in ${song.year} — $age years ago"
            }
            facts.add(
                SongTriviaFact(
                    text = "\"${song.title}\" was $ageNote.",
                    source = TriviaSource.TrackInsight
                )
            )
        }

        if (song.albumName.isNotBlank() && !song.albumName.equals("<unknown>", ignoreCase = true)) {
            val trackNum = song.trackNumber % 1000
            val trackInfo = if (trackNum > 0) {
                "\"${song.title}\" is track #$trackNum on the album \"${song.albumName}\"."
            } else {
                "\"${song.title}\" is featured on the album \"${song.albumName}\"."
            }
            facts.add(SongTriviaFact(trackInfo, TriviaSource.TrackInsight))
        }

        if (song.duration > 0L) {
            val formatted = song.duration.durationStr()
            val comparison = when {
                song.duration < 150_000L -> "short and punchy compared to the ~3:30 pop song average"
                song.duration > 300_000L -> "an extended cut, well above the ~3:30 pop song average"
                else -> "right around the classic ~3:30 radio single length"
            }
            facts.add(
                SongTriviaFact(
                    text = "At $formatted long, this track is $comparison.",
                    source = TriviaSource.TrackInsight
                )
            )
        }

        val playCount = runCatching {
            playCountDao.findSongExistInPlayCount(song.id)
        }.getOrNull()
        if (playCount != null && playCount.playCount > 0) {
            val times = if (playCount.playCount == 1) "once" else "${playCount.playCount} times"
            facts.add(
                SongTriviaFact(
                    text = "You've listened to \"${song.title}\" $times in AudioDeck.",
                    source = TriviaSource.TrackInsight
                )
            )
        }

        return facts
    }

    companion object {
        private const val WIKIPEDIA_API_URL = "https://en.wikipedia.org/w/api.php"
        private val WHITESPACE_REGEX = Regex("\\s+")
        private val FEATURED_REGEX = Regex("\\s*[(\\[](feat\\.?|ft\\.?|featuring|remaster(?:ed)?|live|deluxe|bonus|radio edit|single version|album version)[^)\\]]*[)\\]]", RegexOption.IGNORE_CASE)
        private val HTML_TAG_REGEX = Regex("<[^>]+>")
        private val LASTFM_READ_MORE_REGEX = Regex("Read more on Last\\.fm.*", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        private val SENTENCE_SPLIT_REGEX = Regex("(?<=[.!?])\\s+(?=[A-Z\"'])")

        internal fun cleanQueryTitle(rawTitle: String): String {
            return rawTitle
                .replace(FEATURED_REGEX, "")
                .replace(WHITESPACE_REGEX, " ")
                .trim()
        }

        internal fun cleanLastFmWiki(raw: String): String {
            return raw
                .replace(LASTFM_READ_MORE_REGEX, "")
                .replace(HTML_TAG_REGEX, "")
                .replace("&quot;", "\"")
                .replace("&amp;", "&")
                .replace("&apos;", "'")
                .replace("&#39;", "'")
                .replace(WHITESPACE_REGEX, " ")
                .trim()
        }

        internal fun splitIntoTriviaSentences(text: String): List<String> {
            if (text.isBlank()) return emptyList()
            val cleaned = text
                .replace("\n", " ")
                .replace(WHITESPACE_REGEX, " ")
                .trim()
            return SENTENCE_SPLIT_REGEX.split(cleaned)
                .map { it.trim() }
                .filter { sentence ->
                    sentence.length in 35..340 &&
                        !sentence.startsWith("See also", ignoreCase = true) &&
                        !sentence.contains("may refer to:", ignoreCase = true)
                }
        }

        internal fun pickBestWikipediaPageId(
            results: JsonArray,
            title: String,
            artist: String
        ): String? {
            val titleLower = title.lowercase(Locale.ROOT)
            val artistLower = artist.lowercase(Locale.ROOT)
            var bestId: String? = null
            var bestScore = 0

            for (element in results) {
                val obj = element as? JsonObject ?: continue
                val pageId = obj["pageid"]?.jsonPrimitive?.contentOrNull ?: continue
                val pageTitle = obj["title"]?.jsonPrimitive?.contentOrNull.orEmpty().lowercase(Locale.ROOT)
                val snippet = obj["snippet"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    .replace(HTML_TAG_REGEX, "")
                    .lowercase(Locale.ROOT)

                if (pageTitle.contains("(disambiguation)")) continue

                var score = 0
                if (pageTitle == titleLower || pageTitle == "$titleLower (song)") score += 6
                else if (pageTitle.contains(titleLower)) score += 3

                if (pageTitle.contains("(song)")) score += 4
                if (snippet.contains("song") || snippet.contains("single") || snippet.contains("album") || snippet.contains("track")) {
                    score += 2
                }
                if (artistLower.isNotBlank()) {
                    if (pageTitle.contains(artistLower)) score += 4
                    if (snippet.contains(artistLower)) score += 4
                }

                if (score > bestScore) {
                    bestScore = score
                    bestId = pageId
                }
            }
            return if (bestScore >= 5) bestId else null
        }
    }
}
