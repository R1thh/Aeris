package com.metrolist.shared.youtube.playback

import com.metrolist.shared.api.musicvideo.MusicVideoMatcher
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.isLive
import com.metrolist.shared.model.isPodcast
import com.metrolist.shared.network.bodyAsBytesLimited
import com.metrolist.shared.network.bodyAsTextLimited
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.utils.Logger
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.prepareGet
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import kotlin.math.abs
import kotlin.time.Clock

/**
 * A source of lossless audio, asked before YouTube is touched.
 *
 * This is deliberately an interface and not the concrete implementation: the resolver only needs
 * "given a song, give me a resource or nothing", which makes the behaviour testable without a
 * network and keeps the resolver from knowing how the file was found.
 */
fun interface LosslessAudioSource {
    suspend fun resolve(song: SongItem): PlaybackResource?
}

/**
 * Resolves a track to a lossless (FLAC) stream from a user-configured endpoint.
 *
 * Why this exists: the YouTube source this app is built on tops out at Opus/AAC. There is no itag
 * that carries FLAC, so no quality setting can conjure one. A lossless file has to come from a
 * service that actually serves one. This class is that hop, and nothing else changes: it returns a
 * plain [PlaybackResource], so the player, the cache and the UI never learn where the audio came
 * from.
 *
 * Deliberate properties, each of which matters:
 *
 * - **Never fatal.** Every failure returns `null` and the resolver continues to YouTube. A missing,
 *   slow or broken endpoint must not be able to make a song unplayable. A track the endpoint does not
 *   have is remembered for [MISS_TTL_MS]; a failure that says nothing about the track (a 5xx, a
 *   dropped connection, a timeout) is remembered only for [TRANSIENT_MISS_TTL_MS], and a 429/503
 *   pauses the endpoint briefly rather than blaming the song.
 * - **Verified, not trusted.** The response must actually begin with `fLaC` and its STREAMINFO must
 *   parse. A JSON error page, an HTML login wall or an MP3 served under a `.flac` name is rejected
 *   here rather than handed to Media3 to fail on later.
 * - **No playback reporting.** The returned resource carries no tracking data and sets
 *   [PlaybackResource.allowPlaybackTrackingFallback] to false, so no watchtime is reported to
 *   YouTube for audio YouTube did not serve.
 * - **Audio only.** Callers only reach this when video was not requested; a FLAC stream has no
 *   video counterpart to merge.
 * - **The endpoint is the user's.** Nothing here hardcodes a host. [Settings.losslessStreamEndpoint]
 *   is whatever the user typed, and blank means disabled.
 *
 * ## Endpoint contract
 *
 * The shape implemented here is the one the Monochrome-compatible streamers publish:
 *
 * - `GET {base}/search/tracks?q=…&limit=N` → `{"tracks":[{ "trackId", "title", "artistNames",
 *   "albumTitle", "duration", "playable" }]}`; `duration` is milliseconds, though older answers
 *   gave seconds.
 * - `GET {base}/track/{id}` → the audio bytes. Only the first bytes are requested here, via `Range`,
 *   to verify the `fLaC` magic without downloading the whole file. Playback itself then reads the
 *   file over one sequential connection, because this endpoint was measured answering 429 after
 *   about 31 requests in a burst, while a single connection served the whole 40 MB file.
 *
 * ## Provenance, stated plainly
 *
 * The default endpoint in [Settings] is `tracks.monochrome.st`, which belongs to the Monochrome
 * project, not to this app. This app therefore borrows someone else's infrastructure, exactly as
 * the Mochy Music client does, and can be rate-limited or cut off at any time. That is why every
 * failure here degrades to YouTube instead of failing the song. It is also why the endpoint is a
 * setting: pointing it at your own server is a one-line change, and is the only arrangement that
 * does not depend on a stranger's goodwill.
 */
class LosslessStreamSource(
    private val httpClient: HttpClient,
    private val baseUrl: () -> String = { Settings.shared.losslessStreamEndpoint },
    private val enabled: () -> Boolean = { Settings.shared.losslessStreamEnabled },
    private val nowMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : LosslessAudioSource {
    /** What a FLAC file's STREAMINFO says about it; fields are null when it could not be read. */
    internal data class FlacInfo(
        val bitsPerSample: Int?,
        val sampleRate: Int?,
        val channels: Int?,
    ) {
        val isHiRes: Boolean
            get() = (bitsPerSample ?: 0) > 16 || (sampleRate ?: 0) > 48_000

        /** `Hi-Res FLAC · 24-bit / 96 kHz`, or just `FLAC` when the header was unreadable. */
        val label: String
            get() {
                val short = if (isHiRes) "Hi-Res FLAC" else "FLAC"
                val bits = bitsPerSample ?: return short
                val rate = sampleRate ?: return "$short · $bits-bit"
                return "$short · $bits-bit / ${rateLabel(rate)} kHz"
            }
    }

    internal class Candidate(
        val id: String,
        val title: String,
        val artistNames: List<String>,
        val durationMs: Long?,
    )

    private class Hit(
        val resource: PlaybackResource,
        val expiresAtMs: Long,
    )

    /** The endpoint answered 429/503: back off the whole endpoint, do not record a per-song miss. */
    private class ThrottledException(
        message: String,
    ) : Exception(message)

    /**
     * A failure that says nothing about whether the track exists: a 500, a dropped connection, a
     * timeout. These must not be remembered for long, or a brief network blip would hide a working
     * source for half an hour.
     */
    private class TransientException(
        message: String,
    ) : Exception(message)

    private val lock = Mutex()

    /** song key -> absolute time (ms) at which the remembered miss stops applying. */
    private val misses = LinkedHashMap<String, Long>()
    private val hits = LinkedHashMap<String, Hit>()
    private var backoffUntilMs: Long? = null

    override suspend fun resolve(song: SongItem): PlaybackResource? {
        if (!enabled()) return null
        if (song.isLive || song.isPodcast) return null
        val base = baseUrl().trim().trimEnd('/')
        if (!base.startsWith("https://", ignoreCase = true)) return null
        val cacheKey = "$base|${song.id}"
        val now = nowMs()
        lock.withLock {
            hits[cacheKey]?.let { hit ->
                if (now < hit.expiresAtMs) return hit.resource
                hits.remove(cacheKey)
            }
            misses[cacheKey]?.let { expiresAt ->
                if (now < expiresAt) return null
                misses.remove(cacheKey)
            }
            backoffUntilMs?.let { until ->
                if (now < until) return null
                backoffUntilMs = null
            }
        }
        return try {
            // `withTimeout` (not `withTimeoutOrNull`) so a timeout is distinguishable from "no such
            // track": the former must not be remembered as a 30-minute miss, the latter should.
            val resource = withTimeout(LOOKUP_TIMEOUT_MS) { resolveOrNull(base, song) }
            lock.withLock {
                if (resource == null) {
                    misses[cacheKey] = nowMs() + MISS_TTL_MS
                    prune(misses)
                } else {
                    hits[cacheKey] = Hit(resource, nowMs() + HIT_TTL_MS)
                    prune(hits)
                }
            }
            resource
        } catch (timeout: TimeoutCancellationException) {
            Logger.w(TAG, "lossless lookup timed out after ${LOOKUP_TIMEOUT_MS}ms")
            lock.withLock {
                misses[cacheKey] = nowMs() + TRANSIENT_MISS_TTL_MS
                prune(misses)
            }
            null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (throttled: ThrottledException) {
            // The server is rate-limiting, not missing the track. Remembering this as a per-song
            // miss would hide a working source for half an hour, so the whole endpoint is paused
            // briefly instead and no miss is recorded.
            Logger.w(TAG, "lossless endpoint throttled: ${throttled.message}")
            lock.withLock { backoffUntilMs = nowMs() + THROTTLE_BACKOFF_MS }
            null
        } catch (transient: TransientException) {
            // A server error, a dropped connection or a timeout. That is not evidence the track is
            // missing, so it is remembered only briefly: long enough to stop a broken endpoint being
            // asked again on every track, short enough that a recovered one is used again soon.
            Logger.w(TAG, "lossless lookup unavailable: ${transient.message}")
            lock.withLock {
                misses[cacheKey] = nowMs() + TRANSIENT_MISS_TTL_MS
                prune(misses)
            }
            null
        } catch (network: IOException) {
            // A dropped connection says nothing about the track either. Treated like a 5xx so a
            // network blip does not hide a healthy source for half an hour.
            Logger.w(TAG, "lossless lookup failed: ${network.message}")
            lock.withLock {
                misses[cacheKey] = nowMs() + TRANSIENT_MISS_TTL_MS
                prune(misses)
            }
            null
        } catch (error: Exception) {
            // Anything else is treated as "this track is not there": log and fall through to YouTube.
            Logger.w(TAG, "lossless lookup failed for ${song.id}: ${error.message}")
            lock.withLock {
                misses[cacheKey] = nowMs() + MISS_TTL_MS
                prune(misses)
            }
            null
        }
    }

    private suspend fun resolveOrNull(
        base: String,
        song: SongItem,
    ): PlaybackResource? {
        val candidate = search(base, song) ?: return null
        val streamUrl = "$base/track/${candidate.id}"
        val probe = probeStream(streamUrl) ?: return null
        val info = flacInfo(probe.head) ?: return null
        Logger.d(TAG, "lossless hit for ${song.id}: ${info.label}")
        return PlaybackResource(
            videoId = song.id,
            url = streamUrl,
            headers = STREAM_HEADERS,
            loudnessDb = null,
            expiresAt = null,
            contentLengthBytes = probe.contentLengthBytes,
            mimeType = FLAC_MIME,
            durationSeconds = song.duration,
            clientName = CLIENT_NAME,
            profileId = LOSSLESS_PROFILE,
            // Not the bounded-range path: the endpoint answers 429 after ~31 requests in a burst
            // (measured), so the file is read over one sequential connection instead of dozens of
            // one-megabyte chunks. Seeking reopens the connection, which the endpoint tolerates.
            requireBoundedRange = false,
            singleConnectionStream = true,
            allowPlaybackTrackingFallback = false,
        )
    }

    // ---- endpoint ---------------------------------------------------------------------------

    private suspend fun search(
        base: String,
        song: SongItem,
    ): Candidate? {
        val query = buildQuery(song) ?: return null
        val body =
            httpClient
                .prepareGet("$base/search/tracks") {
                    parameter("q", query)
                    parameter("limit", SEARCH_LIMIT)
                    SEARCH_HEADERS.forEach { (name, value) -> header(name, value) }
                }.execute { response ->
                    checkNotThrottled(response.status)
                    checkNotTransient(response.status)
                    if (!response.status.isSuccess()) return@execute null
                    response.bodyAsTextLimited(MAX_SEARCH_BYTES)
                } ?: return null
        return bestMatch(song, parseTracks(body))
    }

    private fun buildQuery(song: SongItem): String? {
        val title = MusicVideoMatcher.cleanCoreTitle(song.title).ifBlank { song.title.trim() }
        if (title.isBlank()) return null
        val artist =
            song.artists
                .firstOrNull()
                ?.name
                ?.trim()
                .orEmpty()
        return listOf(artist, title).filter(String::isNotBlank).joinToString(" ")
    }

    private class Probe(
        val head: ByteArray,
        val contentLengthBytes: Long?,
    )

    /**
     * Reads only the first bytes: enough for the `fLaC` magic and the STREAMINFO block, plus the
     * total size from `Content-Range` when the server answers the range request properly.
     */
    private suspend fun probeStream(url: String): Probe? =
        httpClient
            .prepareGet(url) {
                header(HttpHeaders.Range, "bytes=0-${PROBE_BYTES - 1}")
                header(HttpHeaders.AcceptEncoding, "identity")
                STREAM_HEADERS.forEach { (name, value) -> header(name, value) }
            }.execute { response ->
                checkNotThrottled(response.status)
                checkNotTransient(response.status)
                if (!response.status.isSuccess()) return@execute null
                val total =
                    response.headers[HttpHeaders.ContentRange]
                        ?.let(CONTENT_RANGE::matchEntire)
                        ?.groupValues
                        ?.getOrNull(1)
                        ?.toLongOrNull()
                        ?: response.headers[HttpHeaders.ContentLength]?.toLongOrNull()
                val head = response.bodyAsBytesLimited(PROBE_BYTES) ?: return@execute null
                Probe(head, total?.takeIf { it > head.size })
            }

    // ---- matching ---------------------------------------------------------------------------

    internal fun parseTracks(body: String): List<Candidate> {
        val root = runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull() ?: return emptyList()
        val tracks = root["tracks"] as? JsonArray ?: return emptyList()
        return tracks.mapNotNull { element ->
            val track = element as? JsonObject ?: return@mapNotNull null
            if ((track["playable"] as? JsonPrimitive)?.booleanOrNull == false) return@mapNotNull null
            val id = track.string("trackId") ?: track.string("id") ?: return@mapNotNull null
            val title = track.string("title") ?: return@mapNotNull null
            val artists =
                (track["artistNames"] as? JsonArray)
                    ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                    ?.filter(String::isNotBlank)
                    .orEmpty()
            Candidate(
                id = id,
                title = title,
                artistNames = artists,
                // The streamer gives milliseconds; older answers gave seconds.
                durationMs = (track["duration"] as? JsonPrimitive)?.longOrNull?.let { if (it > 10_000L) it else it * 1000L },
            )
        }
    }

    /**
     * Picks the recording that actually corresponds to the requested song, using the same matcher
     * the app already uses to pair a track with its music video. Reusing it matters: a second,
     * subtly different title matcher would drift from the first and play the wrong audio in cases
     * the first one already gets right.
     *
     * A live take, a cover or a remix is a different recording, so a mismatch is treated as "not
     * found" and playback falls back to YouTube instead of playing something the user did not ask
     * for.
     */
    internal fun bestMatch(
        song: SongItem,
        candidates: List<Candidate>,
    ): Candidate? {
        if (candidates.isEmpty()) return null
        val artistNames =
            song.artists
                .map { MusicVideoMatcher.normalizeName(it.name) }
                .filter(String::isNotBlank)
                .toSet()
        val wantedDurationMs = song.duration?.takeIf { it > 0L }?.times(1000L)
        return candidates
            .filterNot { candidate ->
                MusicVideoMatcher.isDisqualifiedVariant(song.title, candidate.title) ||
                    !MusicVideoMatcher.titleMatches(song.title, candidate.title, artistNames)
            }.filter { candidate ->
                artistNames.isEmpty() ||
                    MusicVideoMatcher.candidateMatchesTrackArtist(
                        candidate.artistNames.map { ArtistTiny(id = null, name = it) },
                        artistNames,
                    ) ||
                    artistNames.any { artist -> MusicVideoMatcher.normalizeTitle(candidate.title).contains(artist) }
            }.filter { candidate ->
                // A duration that disagrees by more than a few seconds is a different recording.
                wantedDurationMs == null ||
                    candidate.durationMs == null ||
                    abs(candidate.durationMs - wantedDurationMs) <= DURATION_TOLERANCE_MS
            }.maxByOrNull { candidate ->
                MusicVideoMatcher.levenshteinSimilarity(
                    MusicVideoMatcher.cleanCoreTitle(song.title),
                    MusicVideoMatcher.cleanCoreTitle(candidate.title),
                )
            }
    }

    // ---- FLAC header ------------------------------------------------------------------------

    /**
     * Reads a FLAC STREAMINFO block.
     *
     * Layout after the 4-byte `fLaC` magic: a 4-byte metadata block header, then 18 bytes of
     * STREAMINFO beginning with the minimum/maximum block sizes. The packed tail holds 20 bits of
     * sample rate, 3 bits of channel count minus one, 5 bits of bits-per-sample minus one and 36
     * bits of total samples.
     *
     * Returns null when the bytes are not FLAC at all. When the magic is right but the STREAMINFO
     * fields are nonsense the file is still accepted, with the fields left null: refusing to play a
     * real FLAC because one header field was odd would be worse than not knowing its bit depth.
     */
    internal fun flacInfo(bytes: ByteArray): FlacInfo? {
        if (bytes.size < FLAC_MAGIC.size) return null
        if (!bytes.copyOfRange(0, FLAC_MAGIC.size).contentEquals(FLAC_MAGIC)) return null
        if (bytes.size < FLAC_MAGIC.size + 4 + STREAMINFO_BYTES) return FlacInfo(null, null, null)
        if ((bytes[4].toInt() and 0x7F) != STREAMINFO_BLOCK_TYPE) return FlacInfo(null, null, null)
        val b = bytes.copyOfRange(8, 8 + STREAMINFO_BYTES).map { it.toInt() and 0xFF }
        val sampleRate = (b[10] shl 12) or (b[11] shl 4) or (b[12] shr 4)
        val channels = ((b[12] shr 1) and 0x07) + 1
        val bits = (((b[12] and 0x01) shl 4) or (b[13] shr 4)) + 1
        val validRate = sampleRate in VALID_SAMPLE_RATES
        val validBits = bits in VALID_BIT_DEPTHS
        return FlacInfo(
            bitsPerSample = bits.takeIf { validBits },
            sampleRate = sampleRate.takeIf { validRate },
            channels = channels.takeIf { validRate && validBits },
        )
    }

    private fun JsonObject.string(name: String): String? = (this[name] as? JsonPrimitive)?.contentOrNull

    /**
     * `429` and `503` mean "slow down", not "this track is missing". They are the failure actually
     * observed against the default endpoint under repeated probing, so they get their own path.
     */
    private fun checkNotThrottled(status: HttpStatusCode) {
        if (status == HttpStatusCode.TooManyRequests || status == HttpStatusCode.ServiceUnavailable) {
            throw ThrottledException("HTTP ${status.value}")
        }
    }

    /**
     * `5xx` is the server saying it is broken, not that the track is absent. Recorded briefly so a
     * recovered server is used again soon instead of being written off for [MISS_TTL_MS].
     */
    private fun checkNotTransient(status: HttpStatusCode) {
        if (status.value >= 500) throw TransientException("HTTP ${status.value}")
    }

    /**
     * Keeps the oldest-first maps bounded. Expired entries are dropped when they are looked up, so
     * this only has to stop unbounded growth in a long session.
     */
    private fun prune(map: LinkedHashMap<String, *>) {
        while (map.size > MAX_REMEMBERED) {
            map.remove(map.keys.first())
        }
    }

    companion object {
        private const val TAG = "LosslessStream"
        private const val CLIENT_NAME = "lossless"
        private const val LOSSLESS_PROFILE = "lossless-flac"
        private const val FLAC_MIME = "audio/flac"
        private const val SEARCH_LIMIT = 8
        private const val MAX_SEARCH_BYTES = 512 * 1024
        private const val PROBE_BYTES = 64
        private const val STREAMINFO_BYTES = 18
        private const val STREAMINFO_BLOCK_TYPE = 0
        private const val DURATION_TOLERANCE_MS = 5_000L
        private const val MISS_TTL_MS = 30L * 60 * 1000

        /**
         * How long a failure that says nothing about the track is remembered: a 5xx, a dropped
         * connection, a timeout. Short, so a recovered endpoint is used again soon.
         */
        private const val TRANSIENT_MISS_TTL_MS = 2L * 60 * 1000
        private const val HIT_TTL_MS = 20L * 60 * 1000
        private const val MAX_REMEMBERED = 128

        /**
         * Caps the extra wait this source can add to a track. The resolver's own timeout is far
         * longer, so without this a dead endpoint would stall every first play. YouTube is the
         * fallback, so waiting longer than this is never worth it.
         */
        private const val LOOKUP_TIMEOUT_MS = 4_000L

        /** How long a 429/503 pauses the whole endpoint before it is tried again. */
        private const val THROTTLE_BACKOFF_MS = 60_000L
        private const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"
        private val VALID_SAMPLE_RATES = 8_000..768_000
        private val VALID_BIT_DEPTHS = 8..32
        private val FLAC_MAGIC = "fLaC".encodeToByteArray()
        private val CONTENT_RANGE = Regex("""bytes\s+\d+-\d+/(\d+)""")
        private val SEARCH_HEADERS = mapOf(HttpHeaders.Accept to "application/json", HttpHeaders.UserAgent to USER_AGENT)
        private val STREAM_HEADERS = mapOf(HttpHeaders.UserAgent to USER_AGENT)
        private val json = Json { ignoreUnknownKeys = true }

        /** `44.1` for 44100, `96` for 96000 — no locale-dependent formatting in common code. */
        private fun rateLabel(rate: Int): String =
            if (rate % 1000 == 0) {
                "${rate / 1000}"
            } else {
                "${rate / 1000}.${(rate % 1000) / 100}"
            }
    }
}
