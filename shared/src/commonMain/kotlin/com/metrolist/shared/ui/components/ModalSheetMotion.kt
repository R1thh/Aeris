/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Motion for modal sheets.
 *
 * ## Why this exists
 *
 * The app runs on `MotionScheme.expressive()`, whose default spatial spring is damping ratio 0.8 at
 * stiffness 380. A damping ratio below 1 is under-damped, so the spring deliberately sails past its
 * target and comes back. That is right for small playful moves, but a modal sheet spans the full
 * width of the screen and travels several hundred pixels, so the same spring makes the whole panel
 * bounce.
 *
 * Measured on device at 30fps, the profile rename sheet did exactly that: it reached its resting
 * position, overshot by ~10px, then drifted back over ~267ms. On a full-width surface that reads as
 * wobble, not polish.
 *
 * ## What this does instead
 *
 * A modal sheet should arrive and stay. This spec is critically damped (damping ratio 1.0), so the
 * panel decelerates into place and stops dead instead of sailing past.
 *
 * The numbers were chosen by measuring the real animation engine, not by taste — the spring was
 * driven through [ModalSheetState] and every frame's offset recorded:
 *
 * | spec                  | settle (within 1px) | overshoot |
 * |-----------------------|---------------------|-----------|
 * | expressive 0.8 / 380  | 448ms               | 12px      |
 * | standard   0.9 / 700  | 240ms               | 1.2px     |
 * | noBouncy   1.0 / 400  | 480ms               | 0px       |
 * | noBouncy   1.0 / 900  | 320ms               | 0px       |
 *
 * A critically damped spring at stiffness 400 is *slower* than the bouncy default it replaces, so
 * removing the wobble alone would have traded one flaw for another. Stiffness 900 is both quicker
 * than the expressive spring and completely free of overshoot.
 *
 * ## Why the visibility threshold matters
 *
 * A spring animates until its remaining distance drops below `visibilityThreshold`, which defaults
 * to 0.01 in whatever unit the animated value uses. For a sheet that unit is pixels, so the default
 * keeps the spring running for another ~176ms to cover the last hundredth of a pixel: motion that
 * cannot be drawn, but which still holds `hide()` open — and `hide()` is what reports the dismissal.
 * Setting the threshold to 1px ends the animation when it is visually finished.
 */

package com.metrolist.shared.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring

/**
 * Shared motion for modal sheets.
 *
 * Sheets are a component-level concern, so the spec lives here rather than in any one app's theme:
 * a full-width panel should behave the same wherever it is shown. Screens that want a different
 * feel can still pass their own spec to [rememberModalSheetState].
 */
object ModalSheetMotion {
    /**
     * How long the sheet takes to travel between anchors, measured from the animation engine.
     *
     * Exposed so anything that has to move *with* the sheet — a page recessing behind it, for
     * instance — can use the same duration and stay in step.
     */
    const val SettleMillis = 320

    /** Stiffness chosen by measurement: quick, and critically damped so it never overshoots. */
    private const val Stiffness = 900f

    /**
     * Spring a modal sheet opens and closes with.
     *
     * Critically damped and quick: it decelerates into place and stops, with no overshoot to wobble
     * back from. See the file comment for the measurements behind both numbers.
     */
    fun smooth(): SpringSpec<Float> =
        spring<Float>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Stiffness,
            // The animated value is a pixel offset, so a sub-pixel threshold would only animate
            // motion that cannot be drawn — while keeping `hide()` waiting on it.
            visibilityThreshold = 1f,
        )
}
