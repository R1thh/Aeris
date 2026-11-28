package com.metrolist.android.playback

import com.metrolist.shared.youtube.playback.PlaybackResource
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A lossless endpoint was measured rejecting range requests after ~14 in a burst, while a single
 * connection served the same 40 MB file steadily at 0.56 MB/s. These tests pin the consequence: such
 * a resource is read over one sequential connection, not as dozens of range chunks.
 */
class SingleConnectionStreamTest {
    private fun resource(
        singleConnection: Boolean,
        url: String = "https://lossless.example.test/track/1",
        contentLength: Long? = 40_684_388L,
    ) = PlaybackResource(
        videoId = "flac",
        url = url,
        headers = emptyMap(),
        loudnessDb = null,
        expiresAt = null,
        contentLengthBytes = contentLength,
        mimeType = "audio/flac",
        singleConnectionStream = singleConnection,
    )

    @Test
    fun aLosslessResourceUsesOneSequentialConnection() {
        val flac = resource(singleConnection = true)
        assertTrue(useSingleConnectionStream(flac, flac.url, flac.contentLengthBytes))
    }

    @Test
    fun ordinaryYouTubeAudioKeepsTheBoundedRangePath() {
        val youtube =
            PlaybackResource(
                videoId = "yt",
                url = "https://media.example.test/audio",
                headers = emptyMap(),
                loudnessDb = null,
                expiresAt = null,
                contentLengthBytes = 4_000_000L,
                mimeType = "audio/webm",
            )
        assertFalse(useSingleConnectionStream(youtube, youtube.url, youtube.contentLengthBytes))
    }

    @Test
    fun theFlagDefaultsToOff() {
        assertFalse(PlaybackResource("a", "b", emptyMap(), null, null).singleConnectionStream)
    }

    @Test
    fun aStreamOfUnknownLengthCannotUseTheSingleConnectionPath() {
        // Without a length there is nothing to bound the read, so the normal handling stays in charge.
        val flac = resource(singleConnection = true, contentLength = null)
        assertFalse(useSingleConnectionStream(flac, flac.url, flac.contentLengthBytes))
    }

    @Test
    fun onlyHttpsStreamsAreAffected() {
        val local = resource(singleConnection = true, url = "file:///tmp/track.flac")
        assertFalse(useSingleConnectionStream(local, local.url, local.contentLengthBytes))
        val plain = resource(singleConnection = true, url = "http://lossless.example.test/track/1")
        assertFalse(useSingleConnectionStream(plain, plain.url, plain.contentLengthBytes))
    }
}
