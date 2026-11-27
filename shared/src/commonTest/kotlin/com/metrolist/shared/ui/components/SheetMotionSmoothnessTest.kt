package com.metrolist.shared.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.SheetValue
import androidx.compose.runtime.MonotonicFrameClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The sheet's open/close motion must not overshoot.
 *
 * A modal sheet spans the whole width of the screen, so a spring that sails past its resting
 * position and drifts back reads as a wobble rather than as polish. This was measured on device
 * before the fix: the panel overshot its final position by ~10px and spent ~267ms drifting back.
 *
 * These tests drive the real [ModalSheetMotion.smooth] spec through [ModalSheetState], so a later
 * change to that spec cannot silently reintroduce the bounce.
 */
@OptIn(ExperimentalMaterial3Api::class)
class SheetMotionSmoothnessTest {
    /** Drives the sheet from Expanded to Hidden and returns every offset the animation passed through. */
    private suspend fun offsetsWhileHiding(sheet: ModalSheetState): List<Float> {
        val offsets = mutableListOf<Float>()
        val clock =
            object : MonotonicFrameClock {
                private var timeNanos = 0L

                override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
                    delay(16)
                    timeNanos += 16_000_000
                    return onFrame(timeNanos).also { offsets += sheet.offset }
                }
            }
        withContext(clock) { sheet.hide() }
        return offsets
    }

    private fun sheetWith(
        spec: androidx.compose.animation.core.AnimationSpec<Float>,
    ) = ModalSheetState(
        SheetValue.Expanded,
        setOf(SheetValue.Hidden, SheetValue.Expanded),
        density = 1f,
        spatialSpec = spec,
    ).apply { updateBounds(fullHeight = 1000f, sheetHeight = 800f) }

    /**
     * The hidden anchor sits at y=1000 and the expanded anchor at y=200, so hiding means the offset
     * increases toward 1000. Overshoot is any frame that goes *past* 1000.
     */
    @Test
    fun sheetMotionDoesNotOvershootWhenHiding() =
        runTest {
            val sheet = sheetWith(ModalSheetMotion.smooth())
            val offsets = offsetsWhileHiding(sheet)

            val overshoot = offsets.maxOrNull()!! - 1000f
            assertTrue(
                overshoot <= 0.5f,
                "sheet overshot its hidden anchor by ${overshoot}px; offsets were $offsets",
            )
            assertEquals(1000f, offsets.last(), 0.5f, "sheet must come to rest exactly on the anchor")
        }

    /**
     * Pins the measured travel time.
     *
     * The page that recesses behind a sheet runs a tween of exactly [ModalSheetMotion.SettleMillis]
     * so the two stay in step. If the spring is retuned without updating that constant, the page
     * and the sheet drift apart again — this catches that.
     */
    @Test
    fun sheetMotionSettlesInTheDurationTheRecessAssumes() =
        runTest {
            val offsets = offsetsWhileHiding(sheetWith(ModalSheetMotion.smooth()))

            // The harness advances 16ms per frame; the last frame is when it came to rest.
            val measuredMs = offsets.size * 16
            assertEquals(
                ModalSheetMotion.SettleMillis.toFloat(),
                measuredMs.toFloat(),
                48f,
                "sheet settles in ${measuredMs}ms but the page recess assumes ${ModalSheetMotion.SettleMillis}ms",
            )
        }

    /**
     * Documents the behaviour being replaced: the theme's expressive spring does overshoot, which is
     * what made the panel wobble. If this ever stops being true the sheet could simply use the theme
     * spec, and the dedicated one would no longer be needed.
     */
    @Test
    fun expressiveSheetOvershootsWhichIsWhyTheDedicatedSpecExists() =
        runTest {
            val sheet = sheetWith(MotionScheme.expressive().defaultSpatialSpec())
            val offsets = offsetsWhileHiding(sheet)

            val overshoot = offsets.maxOrNull()!! - 1000f
            assertTrue(
                overshoot > 0f,
                "expected the expressive spring to overshoot, but it did not; " +
                    "the dedicated sheet spec may no longer be necessary",
            )
        }
}
