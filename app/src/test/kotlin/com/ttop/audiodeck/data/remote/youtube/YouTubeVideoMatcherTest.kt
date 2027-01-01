package com.ttop.audiodeck.data.remote.youtube

import com.ttop.audiodeck.core.model.player.MusicVideoProvider
import com.ttop.audiodeck.data.remote.youtube.model.MusicVideoCandidate
import io.ktor.client.HttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeVideoMatcherTest {

    @Test
    fun `buildSearchQuery cleans remaster and featuring noise`() {
        val query = YouTubeVideoMatcher.buildSearchQuery(
            songTitle = "Blinding Lights (Remastered 2020) (feat. Someone)",
            songArtist = "The Weeknd"
        )
        assertEquals("The Weeknd Blinding Lights official music video", query)
    }

    @Test
    fun `buildSearchQuery omits unknown artist placeholder`() {
        val query = YouTubeVideoMatcher.buildSearchQuery(
            songTitle = "Bohemian Rhapsody.flac",
            songArtist = "<unknown>"
        )
        assertEquals("Bohemian Rhapsody official music video", query)
    }

    @Test
    fun `parseIso8601DurationMs parses hours minutes and seconds`() {
        assertEquals(225_000L, YouTubeVideoMatcher.parseIso8601DurationMs("PT3M45S"))
        assertEquals(3_661_000L, YouTubeVideoMatcher.parseIso8601DurationMs("PT1H1M1S"))
        assertEquals(180_000L, YouTubeVideoMatcher.parseIso8601DurationMs("PT3M"))
        assertEquals(42_000L, YouTubeVideoMatcher.parseIso8601DurationMs("PT42S"))
        assertNull(YouTubeVideoMatcher.parseIso8601DurationMs("PT0S"))
        assertNull(YouTubeVideoMatcher.parseIso8601DurationMs("invalid"))
        assertNull(YouTubeVideoMatcher.parseIso8601DurationMs(null))
    }

    @Test
    fun `parseClockDurationMs parses mm ss and h mm ss formats`() {
        assertEquals(225_000L, YouTubeVideoMatcher.parseClockDurationMs("3:45"))
        assertEquals(3_661_000L, YouTubeVideoMatcher.parseClockDurationMs("1:01:01"))
        assertEquals(59_000L, YouTubeVideoMatcher.parseClockDurationMs("0:59"))
        assertNull(YouTubeVideoMatcher.parseClockDurationMs("0:00"))
        assertNull(YouTubeVideoMatcher.parseClockDurationMs("LIVE"))
        assertNull(YouTubeVideoMatcher.parseClockDurationMs(null))
    }

    @Test
    fun `parseViewCount parses full numbers and abbreviated suffixes`() {
        assertEquals(123_456L, YouTubeVideoMatcher.parseViewCount("123,456 views"))
        assertEquals(1_400_000L, YouTubeVideoMatcher.parseViewCount("1.4M views"))
        assertEquals(850_000L, YouTubeVideoMatcher.parseViewCount("850K views"))
        assertEquals(2_500_000_000L, YouTubeVideoMatcher.parseViewCount("2.5B views"))
        assertNull(YouTubeVideoMatcher.parseViewCount("No views"))
        assertNull(YouTubeVideoMatcher.parseViewCount(null))
    }

    @Test
    fun `decodeHtmlEntities unescapes common YouTube snippet entities`() {
        assertEquals(
            "Guns N' Roses - Sweet Child O' Mine & \"More\"",
            YouTubeVideoMatcher.decodeHtmlEntities("Guns N&#39; Roses - Sweet Child O&#x27; Mine &amp; &quot;More&quot;")
        )
    }

    @Test
    fun `rankCandidates prefers official music video over cover lyrics and live versions`() {
        val candidates = listOf(
            MusicVideoCandidate(
                videoId = "cover1",
                title = "The Weeknd - Blinding Lights (Acoustic Cover)",
                channelTitle = "Random Covers",
                durationMs = 200_000L,
                viewCount = 500_000L
            ),
            MusicVideoCandidate(
                videoId = "lyrics1",
                title = "The Weeknd - Blinding Lights (Lyrics)",
                channelTitle = "Lyrics Channel",
                durationMs = 200_000L,
                viewCount = 5_000_000L
            ),
            MusicVideoCandidate(
                videoId = "official1",
                title = "The Weeknd - Blinding Lights (Official Music Video)",
                channelTitle = "TheWeekndVEVO",
                durationMs = 263_000L, // Official MV has ~1 min cinematic intro/outro
                viewCount = 800_000_000L
            ),
            MusicVideoCandidate(
                videoId = "blocked1",
                title = "The Weeknd - Blinding Lights (Official Music Video)",
                channelTitle = "TheWeekndVEVO",
                durationMs = 200_000L,
                viewCount = 900_000_000L,
                embeddable = false
            )
        )

        val ranked = YouTubeVideoMatcher.rankCandidates(
            songTitle = "Blinding Lights",
            songArtist = "The Weeknd",
            songDurationMs = 200_000L,
            candidates = candidates
        )

        assertEquals(4, ranked.size) // Restricted official video retained for watch-page fallback
        assertEquals("official1", ranked.first().videoId)
        assertEquals("blocked1", ranked[1].videoId)
        assertTrue(ranked.first().score > ranked[1].score)
        assertTrue(ranked[1].score > ranked[2].score)
    }

    @Test
    fun `rankCandidates does not penalize live when song title itself is live`() {
        val candidates = listOf(
            MusicVideoCandidate(
                videoId = "studio",
                title = "Queen - Radio Ga Ga (Official Video)",
                channelTitle = "Queen Official",
                durationMs = 348_000L,
                viewCount = 100_000_000L
            ),
            MusicVideoCandidate(
                videoId = "liveAid",
                title = "Queen - Radio Ga Ga (Live at Live Aid 1985) Official Video",
                channelTitle = "Queen Official",
                durationMs = 365_000L,
                viewCount = 200_000_000L
            )
        )

        val ranked = YouTubeVideoMatcher.rankCandidates(
            songTitle = "Radio Ga Ga (Live)",
            songArtist = "Queen",
            songDurationMs = 360_000L,
            candidates = candidates
        )

        assertEquals("liveAid", ranked.first().videoId)
    }

    @Test
    fun `parseInnerTubeSearchResponse extracts deduplicated videoRenderers`() {
        val service = InnerTubeService(HttpClient())
        val rawJson = """
            {
              "contents": {
                "twoColumnSearchResultsRenderer": {
                  "primaryContents": {
                    "sectionListRenderer": {
                      "contents": [
                        {
                          "itemSectionRenderer": {
                            "contents": [
                              {
                                "videoRenderer": {
                                  "videoId": "abc123",
                                  "title": { "runs": [ { "text": "The Weeknd - Blinding Lights (Official Video)" } ] },
                                  "ownerText": { "runs": [ { "text": "TheWeekndVEVO" } ] },
                                  "lengthText": { "simpleText": "4:23" },
                                  "viewCountText": { "simpleText": "850,000,000 views" },
                                  "thumbnail": {
                                    "thumbnails": [
                                      { "url": "//i.ytimg.com/vi/abc123/default.jpg" },
                                      { "url": "//i.ytimg.com/vi/abc123/hqdefault.jpg" }
                                    ]
                                  }
                                }
                              },
                              {
                                "videoRenderer": {
                                  "videoId": "abc123",
                                  "title": { "simpleText": "Duplicate entry" }
                                }
                              },
                              {
                                "videoRenderer": {
                                  "videoId": "def456",
                                  "title": { "simpleText": "Blinding Lights (Lyrics)" },
                                  "shortBylineText": { "runs": [ { "text": "Lyrics Hub" } ] },
                                  "lengthText": { "simpleText": "3:20" },
                                  "shortViewCountText": { "simpleText": "1.2M views" },
                                  "thumbnail": {
                                    "thumbnails": [
                                      { "url": "https://i.ytimg.com/vi/def456/hqdefault.jpg" }
                                    ]
                                  }
                                }
                              }
                            ]
                          }
                        }
                      ]
                    }
                  }
                }
              }
            }
        """.trimIndent()

        val candidates = service.parseInnerTubeSearchResponse(rawJson)

        assertEquals(2, candidates.size)
        val first = candidates[0]
        assertEquals("abc123", first.videoId)
        assertEquals("The Weeknd - Blinding Lights (Official Video)", first.title)
        assertEquals("TheWeekndVEVO", first.channelTitle)
        assertEquals(263_000L, first.durationMs)
        assertEquals(850_000_000L, first.viewCount)
        assertEquals("https://i.ytimg.com/vi/abc123/hqdefault.jpg", first.thumbnailUrl)

        val second = candidates[1]
        assertEquals("def456", second.videoId)
        assertEquals("Lyrics Hub", second.channelTitle)
        assertEquals(200_000L, second.durationMs)
        assertEquals(1_200_000L, second.viewCount)
    }

    @Test
    fun `musicVideoProvider maps preference values with fallback`() {
        assertEquals(
            MusicVideoProvider.LocalOnly,
            MusicVideoProvider.fromPrefValue("local_only", default = MusicVideoProvider.InnerTube)
        )
        assertEquals(
            MusicVideoProvider.LocalOrInnerTube,
            MusicVideoProvider.fromPrefValue("local_or_innertube", default = MusicVideoProvider.Official)
        )
        assertEquals(
            MusicVideoProvider.LocalOrOfficial,
            MusicVideoProvider.fromPrefValue("local_or_official", default = MusicVideoProvider.InnerTube)
        )
        assertEquals(
            MusicVideoProvider.Official,
            MusicVideoProvider.fromPrefValue("official", default = MusicVideoProvider.InnerTube)
        )
        assertEquals(
            MusicVideoProvider.InnerTube,
            MusicVideoProvider.fromPrefValue("innertube", default = MusicVideoProvider.Official)
        )
        assertEquals(
            MusicVideoProvider.Official,
            MusicVideoProvider.fromPrefValue("unknown", default = MusicVideoProvider.Official)
        )
        assertEquals(
            MusicVideoProvider.InnerTube,
            MusicVideoProvider.fromPrefValue(null, default = MusicVideoProvider.InnerTube)
        )
    }

    @Test
    fun `musicVideoProvider coerces InnerTube modes and preserves local fallback`() {
        assertEquals(MusicVideoProvider.LocalOnly, MusicVideoProvider.LocalOnly.coerceForBuild(enableInnerTube = false))
        assertEquals(MusicVideoProvider.LocalOrOfficial, MusicVideoProvider.LocalOrInnerTube.coerceForBuild(enableInnerTube = false))
        assertEquals(MusicVideoProvider.Official, MusicVideoProvider.InnerTube.coerceForBuild(enableInnerTube = false))
        assertEquals(MusicVideoProvider.LocalOrInnerTube, MusicVideoProvider.LocalOrOfficial.withInnerTubeFallback())
        assertEquals(MusicVideoProvider.InnerTube, MusicVideoProvider.Official.withInnerTubeFallback())
        assertEquals(
            listOf(
                MusicVideoProvider.LocalOnly,
                MusicVideoProvider.LocalOrOfficial,
                MusicVideoProvider.Official
            ),
            MusicVideoProvider.availableProviders(enableInnerTube = false)
        )
        assertEquals(
            listOf(
                MusicVideoProvider.LocalOnly,
                MusicVideoProvider.LocalOrInnerTube,
                MusicVideoProvider.LocalOrOfficial,
                MusicVideoProvider.InnerTube,
                MusicVideoProvider.Official
            ),
            MusicVideoProvider.availableProviders(enableInnerTube = true)
        )
    }

    @Test
    fun `musicVideoProvider defaults to local with InnerTube fallback when available`() {
        assertEquals(
            MusicVideoProvider.LocalOrInnerTube,
            MusicVideoProvider.defaultForBuild(enableInnerTube = true)
        )
        assertEquals(
            MusicVideoProvider.LocalOrOfficial,
            MusicVideoProvider.defaultForBuild(enableInnerTube = false)
        )
    }

    @Test
    fun `decodeHtmlEntities preserves supplementary Unicode emoji code points`() {
        assertEquals(
            "\uD83C\uDFB5 Official Video \uD83C\uDFB6",
            YouTubeVideoMatcher.decodeHtmlEntities("&#127925; Official Video &#x1F3B6;")
        )
    }
}
