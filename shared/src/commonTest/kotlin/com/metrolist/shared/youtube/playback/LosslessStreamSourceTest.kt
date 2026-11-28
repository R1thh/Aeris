package com.metrolist.shared.youtube.playback

import com.metrolist.shared.model.AlbumTiny
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.SongItem
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LosslessStreamSourceTest {
    private val song =
        SongItem(
            id = "yt-id",
            title = "Sultans of Swing",
            thumbnail = null,
            artists = listOf(ArtistTiny(id = null, name = "Dire Straits")),
            album = AlbumTiny(id = null, name = "Dire Straits"),
            duration = 348L,
        )

    private fun flacHeader(
        sampleRate: Int,
        bitsPerSample: Int,
        channels: Int,
    ): ByteArray {
        val header = ByteArray(8 + 18)
        "fLaC".encodeToByteArray().copyInto(header, 0)
        header[4] = 0x00 // STREAMINFO, not last, 18-byte length follows
        header[7] = 18
        // STREAMINFO starts at offset 8. Bytes 10..12.5 hold rate, channels and bit depth.
        val packed =
            ((sampleRate.toLong() and 0xFFFFF) shl 44) or
                (((channels - 1).toLong() and 0x07) shl 41) or
                (((bitsPerSample - 1).toLong() and 0x1F) shl 36)
        for (i in 0 until 8) {
            header[8 + 10 + i] = ((packed shr (56 - 8 * i)) and 0xFF).toByte()
        }
        return header
    }

    private fun client(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        HttpClient(MockEngine { request -> handler(request) })

    @Test
    fun readsStreamInfoForCdQuality() {
        val source = LosslessStreamSource(client { respond("") }, baseUrl = { "https://x.test" }, enabled = { true })
        val info = assertNotNull(source.flacInfo(flacHeader(44_100, 16, 2)))
        assertEquals(44_100, info.sampleRate)
        assertEquals(16, info.bitsPerSample)
        assertEquals(2, info.channels)
        assertTrue(!info.isHiRes)
        assertEquals("FLAC · 16-bit / 44.1 kHz", info.label)
    }

    @Test
    fun readsStreamInfoForHiRes() {
        val source = LosslessStreamSource(client { respond("") }, baseUrl = { "https://x.test" }, enabled = { true })
        val info = assertNotNull(source.flacInfo(flacHeader(96_000, 24, 2)))
        assertTrue(info.isHiRes)
        assertEquals("Hi-Res FLAC · 24-bit / 96 kHz", info.label)
    }

    @Test
    fun rejectsNonFlacBytes() {
        val source = LosslessStreamSource(client { respond("") }, baseUrl = { "https://x.test" }, enabled = { true })
        assertNull(source.flacInfo("ID3\u0004not a flac".encodeToByteArray()))
        assertNull(source.flacInfo(ByteArray(0)))
    }

    @Test
    fun acceptsFlacWhoseStreamInfoIsTruncated() {
        val source = LosslessStreamSource(client { respond("") }, baseUrl = { "https://x.test" }, enabled = { true })
        val info = assertNotNull(source.flacInfo("fLaC".encodeToByteArray()))
        assertNull(info.bitsPerSample)
        assertEquals("FLAC", info.label)
    }

    @Test
    fun parsesStreamerSearchAnswer() {
        val source = LosslessStreamSource(client { respond("") }, baseUrl = { "https://x.test" }, enabled = { true })
        val body =
            """
            {"tracks":[
              {"trackId":"a1","title":"Sultans of Swing","artistNames":["Dire Straits"],
               "albumTitle":"Dire Straits","duration":348000,"playable":true},
              {"trackId":"a2","title":"Sultans of Swing (Live)","artistNames":["Dire Straits"],
               "duration":420000,"playable":true},
              {"trackId":"a3","title":"Hidden","artistNames":["Dire Straits"],"playable":false}
            ]}
            """.trimIndent()
        val tracks = source.parseTracks(body)
        assertEquals(2, tracks.size)
        assertEquals("a1", tracks.first().id)
        assertEquals(listOf("Dire Straits"), tracks.first().artistNames)
        assertEquals(348_000L, tracks.first().durationMs)
    }

    @Test
    fun secondsAreConvertedToMilliseconds() {
        val source = LosslessStreamSource(client { respond("") }, baseUrl = { "https://x.test" }, enabled = { true })
        val tracks = source.parseTracks("""{"tracks":[{"trackId":"a","title":"T","duration":348}]}""")
        assertEquals(348_000L, tracks.single().durationMs)
    }

    @Test
    fun malformedSearchAnswerYieldsNoTracks() {
        val source = LosslessStreamSource(client { respond("") }, baseUrl = { "https://x.test" }, enabled = { true })
        assertTrue(source.parseTracks("<html>login</html>").isEmpty())
        assertTrue(source.parseTracks("""{"nope":1}""").isEmpty())
    }

    @Test
    fun picksTheStudioRecordingOverALiveTake() {
        val source = LosslessStreamSource(client { respond("") }, baseUrl = { "https://x.test" }, enabled = { true })
        val tracks =
            source.parseTracks(
                """
                {"tracks":[
                  {"trackId":"live","title":"Sultans of Swing (Live)","artistNames":["Dire Straits"],"duration":348000},
                  {"trackId":"studio","title":"Sultans of Swing","artistNames":["Dire Straits"],"duration":348000}
                ]}
                """.trimIndent(),
            )
        assertEquals("studio", assertNotNull(source.bestMatch(song, tracks)).id)
    }

    @Test
    fun rejectsACandidateByAnotherArtist() {
        val source = LosslessStreamSource(client { respond("") }, baseUrl = { "https://x.test" }, enabled = { true })
        val tracks =
            source.parseTracks(
                """{"tracks":[{"trackId":"x","title":"Sultans of Swing","artistNames":["Some Cover Band"],"duration":348000}]}""",
            )
        assertNull(source.bestMatch(song, tracks))
    }

    @Test
    fun rejectsACandidateWhoseLengthDisagrees() {
        val source = LosslessStreamSource(client { respond("") }, baseUrl = { "https://x.test" }, enabled = { true })
        val tracks =
            source.parseTracks(
                """{"tracks":[{"trackId":"x","title":"Sultans of Swing","artistNames":["Dire Straits"],"duration":60000}]}""",
            )
        assertNull(source.bestMatch(song, tracks))
    }

    @Test
    fun resolveReturnsNullWhenDisabled() =
        runBlocking {
            val source = LosslessStreamSource(client { respond("") }, baseUrl = { "https://x.test" }, enabled = { false })
            assertNull(source.resolve(song))
        }

    @Test
    fun resolveReturnsNullForNonHttpsEndpoint() =
        runBlocking {
            val source = LosslessStreamSource(client { respond("") }, baseUrl = { "http://x.test" }, enabled = { true })
            assertNull(source.resolve(song))
        }

    @Test
    fun resolveReturnsNullForLiveSongs() =
        runBlocking {
            val source = LosslessStreamSource(client { respond("") }, baseUrl = { "https://x.test" }, enabled = { true })
            assertNull(source.resolve(song.copy(musicVideoType = "MUSIC_VIDEO_TYPE_LIVE_STREAM")))
        }

    @Test
    fun resolveBuildsAFlacResourceWithNoTracking() =
        runBlocking {
            val header = flacHeader(96_000, 24, 2)
            val client =
                client { request ->
                    when {
                        request.url.encodedPath.endsWith("/search/tracks") -> {
                            respond(
                                """{"tracks":[{"trackId":"t1","title":"Sultans of Swing","artistNames":["Dire Straits"],"duration":348000}]}""",
                                HttpStatusCode.OK,
                                headersOf(HttpHeaders.ContentType, "application/json"),
                            )
                        }

                        else -> {
                            respond(
                                header,
                                HttpStatusCode.PartialContent,
                                headersOf(
                                    HttpHeaders.ContentType to listOf("audio/flac"),
                                    HttpHeaders.ContentRange to listOf("bytes 0-63/12345678"),
                                ),
                            )
                        }
                    }
                }
            val source = LosslessStreamSource(client, baseUrl = { "https://x.test" }, enabled = { true })
            val resource = assertNotNull(source.resolve(song))
            assertEquals("https://x.test/track/t1", resource.url)
            assertEquals("audio/flac", resource.mimeType)
            assertEquals(12_345_678L, resource.contentLengthBytes)
            assertEquals("lossless-flac", resource.profileId)
            assertTrue(!resource.allowPlaybackTrackingFallback)
            assertNull(resource.playbackTracking)
        }

    @Test
    fun aTimedOutLookupIsNotRememberedAsAMissingTrack() =
        runBlocking {
            var calls = 0
            val client =
                client { _ ->
                    calls++
                    delay(10_000L)
                    respond("{}", HttpStatusCode.OK)
                }
            var now = 1_000_000L
            val source =
                LosslessStreamSource(
                    client,
                    baseUrl = { "https://x.test" },
                    enabled = { true },
                    nowMs = { now },
                )
            // The lookup is capped at 4s, so this returns null without waiting 10s.
            assertNull(source.resolve(song))
            assertEquals(1, calls)
            // A timeout is not evidence the track is absent: after the short transient window the
            // endpoint is asked again instead of the song being written off for half an hour.
            now += 3L * 60 * 1000
            assertNull(source.resolve(song))
            assertEquals(2, calls)
        }

    @Test
    fun aServerErrorIsRememberedOnlyBriefly() =
        runBlocking {
            var calls = 0
            val client =
                client { _ ->
                    calls++
                    respond("boom", HttpStatusCode.InternalServerError)
                }
            var now = 1_000_000L
            val source =
                LosslessStreamSource(
                    client,
                    baseUrl = { "https://x.test" },
                    enabled = { true },
                    nowMs = { now },
                )
            assertNull(source.resolve(song))
            assertEquals(1, calls)
            // A 500 says nothing about the track, so the song is retried after a short wait rather
            // than being written off for the full miss TTL.
            assertNull(source.resolve(song))
            assertEquals(1, calls)
            now += 3L * 60 * 1000
            assertNull(source.resolve(song))
            assertEquals(2, calls)
        }

    @Test
    fun aThrottledEndpointPausesTheEndpointInsteadOfBuryingTheSong() =
        runBlocking {
            var calls = 0
            val client =
                client { _ ->
                    calls++
                    respond("""{ "error": "oooooooooooooooooof beep boop" }""", HttpStatusCode.TooManyRequests)
                }
            var now = 1_000_000L
            val source =
                LosslessStreamSource(
                    client,
                    baseUrl = { "https://x.test" },
                    enabled = { true },
                    nowMs = { now },
                )
            assertNull(source.resolve(song))
            assertEquals(1, calls)
            // Still backing off: the endpoint is not asked again.
            assertNull(source.resolve(song))
            assertEquals(1, calls)
            // After the backoff a different song is allowed to try again; this is what proves the
            // throttle was not remembered as a per-song miss.
            now += 61_000L
            assertNull(source.resolve(song.copy(id = "other")))
            assertEquals(2, calls)
        }

    @Test
    fun aRealMissStillLastsHalfAnHour() =
        runBlocking {
            var calls = 0
            val client =
                client { _ ->
                    calls++
                    respond("""{"tracks":[]}""", HttpStatusCode.OK)
                }
            var now = 1_000_000L
            val source =
                LosslessStreamSource(
                    client,
                    baseUrl = { "https://x.test" },
                    enabled = { true },
                    nowMs = { now },
                )
            assertNull(source.resolve(song))
            assertEquals(1, calls)
            // "No such track" is stable knowledge: still remembered well past the transient window.
            now += 10L * 60 * 1000
            assertNull(source.resolve(song))
            assertEquals(1, calls)
            // ...but not forever.
            now += 21L * 60 * 1000
            assertNull(source.resolve(song))
            assertEquals(2, calls)
        }

    @Test
    fun aServerThatIsNotFlacIsTreatedAsAMissAndIsRemembered() =
        runBlocking {
            var searchCalls = 0
            val client =
                client { request ->
                    if (request.url.encodedPath.endsWith("/search/tracks")) {
                        searchCalls++
                        respond(
                            """{"tracks":[{"trackId":"t1","title":"Sultans of Swing","artistNames":["Dire Straits"],"duration":348000}]}""",
                            HttpStatusCode.OK,
                            headersOf(HttpHeaders.ContentType, "application/json"),
                        )
                    } else {
                        respond("<html>not audio</html>", HttpStatusCode.OK)
                    }
                }
            val source = LosslessStreamSource(client, baseUrl = { "https://x.test" }, enabled = { true })
            assertNull(source.resolve(song))
            // Remembered as a miss, so the endpoint is not asked again for this song.
            assertNull(source.resolve(song))
            assertEquals(1, searchCalls)
        }
}
