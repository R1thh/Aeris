package com.metrolist.shared.playback

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A source that rate-limits per request must not be read in chunks so small that a single track
 * exceeds the endpoint's request budget, nor so large that the first chunk buffers the whole file.
 * These numbers come from measuring the FLAC endpoint: about 31 requests get through before a 429.
 */
class SingleConnectionChunkTest {
    private fun requestsFor(size: Long): Long {
        val chunk = singleConnectionChunkBytes(size).toLong()
        return (size + chunk - 1L) / chunk
    }

    @Test
    fun aTypicalLosslessTrackStaysWellInsideTheRequestBudget() {
        // 40,684,388 bytes is the measured size of one real FLAC track.
        val requests = requestsFor(40_684_388L)
        assertEquals(9L, requests)
        assertTrue(requests < 31L, "must stay under the measured 429 threshold, was $requests")
    }

    @Test
    fun aHiResTrackDoesNotBlowPastTheBudget() {
        // A 24-bit/96 kHz album track can be ~100 MB.
        val requests = requestsFor(100_000_000L)
        assertTrue(requests <= 10L, "was $requests requests")
    }

    @Test
    fun aShortTrackStillGetsAChunkWorthReading() {
        // The floor matters: a 1 MB chunk would mean 40 requests for a 40 MB file.
        assertEquals(4_194_304, singleConnectionChunkBytes(1_000_000L))
    }

    @Test
    fun anEnormousFileIsCappedRatherThanBufferingTensOfMegabytes() {
        assertEquals(16_777_216, singleConnectionChunkBytes(2_000_000_000L))
    }
}
