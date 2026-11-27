/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Recesses a page while a modal sheet is open.
 *
 * ## Why
 *
 * A modal bottom sheet slides up over the page, but on its own the page behind it is unchanged
 * apart from the dim scrim. That reads as a flat overlay: the sheet looks pasted on rather than
 * lifted off the page. Pulling the page back — a small scale-down with the corners tightening —
 * gives the sheet somewhere to come from, and the dim then has depth to sit in.
 *
 * ## What it does
 *
 * Only the layer transform changes: scale, and a corner radius that grows as the page recedes.
 * Nothing is re-laid-out, so scroll positions, focus and text metrics are untouched, and the
 * animation costs one layer.
 *
 * ## Why it is timed to the sheet
 *
 * The page and the sheet have to read as one object, so the recess uses the same duration in both
 * directions as the sheet's own spring takes to travel between anchors
 * ([ModalSheetMotion.SettleMillis], measured from the animation engine — see [ModalSheetMotion]).
 *
 * Both halves matter. Going in, a page that is still shrinking after the sheet has landed looks
 * like it is being dragged down by something else. Coming out, a page that has already sprung back
 * to full size while the sheet is still sliding over it looks like it jumped ahead. Matching the
 * durations keeps the page pinned behind the sheet for the whole gesture.
 *
 * A [tween] is used rather than a spring because the animated values are a scale and a corner
 * radius, not pixels. A spring finishes when it is within its `visibilityThreshold` of the target,
 * and that threshold is in the animated value's own units — a threshold tuned for a pixel offset is
 * meaningless for a value that only spans 0.07. A tween also has a fixed length, so the motion feels
 * the same every time instead of varying with how far the animation had got.
 *
 * ## What it does not touch
 *
 * The shell's own chrome — the bottom navigation and the mini player — is drawn outside the page
 * subtree, so it stays at its normal size while the page recedes behind it. That is deliberate:
 * chrome is a fixed frame, the page is the thing being pushed back.
 */

package com.metrolist.android.ui.theme.aeris

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.ui.components.ModalSheetMotion

/**
 * Scale the page settles at while a sheet is open.
 *
 * Small on purpose: enough to read as "pushed back", small enough that text stays crisp and the
 * page still fills the viewport rather than floating as a thumbnail.
 */
private const val AerisSheetRecessScale = 0.93f

/** Corner radius the page's own corners take on at full recess. */
private val AerisSheetRecessRadius = 28.dp

/**
 * Curve the recess follows.
 *
 * Material's emphasised-decelerate: it leaves quickly and eases into place, which is the same shape
 * a critically damped spring traces as it settles. Sharing that shape with the sheet's spring is
 * what lets the two look like a single gesture rather than two animations that happen to overlap.
 */
private val AerisSheetRecessEasing: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

/**
 * Spec the page recedes and returns with.
 *
 * One spec for both directions, deliberately: the sheet's own travel is symmetric, so the recess
 * is too. See the file comment for why matching the sheet's duration matters in each direction.
 */
private fun <T> aerisSheetRecessSpec(): TweenSpec<T> =
    tween(
        durationMillis = ModalSheetMotion.SettleMillis,
        easing = AerisSheetRecessEasing,
    )

/**
 * Recesses the calling page while [visible].
 *
 * Drive [visible] from the same state that shows the sheet, so the page starts moving on the same
 * frame the sheet starts sliding up — and, just as importantly, starts returning on the frame the
 * sheet starts sliding *down*, not when its animation has finished.
 *
 * ## Why the animated values are read inside `graphicsLayer`
 *
 * Scale and corner radius both animate every frame. Reading either one in composition would
 * recompose this modifier chain — and, through it, the whole page subtree — on every frame of the
 * animation. Reading them inside the `graphicsLayer` lambda instead makes them *deferred* reads:
 * only the render layer is invalidated, so the page is transformed without being recomposed.
 *
 * The clip is part of that same layer (`shape` + `clip = true`) rather than a separate
 * `Modifier.clip`, because a `clip` modifier would build a new [RoundedCornerShape] for every
 * intermediate radius and invalidate the layout node chain on each frame — the very cost this
 * avoids. Together these two changes are what keep the motion from feeling sluggish.
 *
 * @param visible Whether a modal sheet is currently open over this page.
 */
@Composable
fun Modifier.aerisSheetRecess(visible: Boolean): Modifier {
    // Hoisted so the specs are allocated once rather than on every recomposition.
    val scaleSpec = remember { aerisSheetRecessSpec<Float>() }
    val radiusSpec = remember { aerisSheetRecessSpec<Dp>() }

    // Held as State and read inside the layer lambda: no recomposition per frame.
    val scale = animateFloatAsState(
        targetValue = if (visible) AerisSheetRecessScale else 1f,
        animationSpec = scaleSpec,
        label = "aerisSheetRecessScale",
    )
    val radius = animateDpAsState(
        targetValue = if (visible) AerisSheetRecessRadius else 0.dp,
        animationSpec = radiusSpec,
        label = "aerisSheetRecessRadius",
    )

    return this.graphicsLayer {
        val currentScale = scale.value
        scaleX = currentScale
        scaleY = currentScale
        transformOrigin = TransformOrigin.Center

        val currentRadius = radius.value
        // A zero radius must not clip at all, otherwise the page would keep a layer boundary
        // after the sheet has gone.
        clip = currentRadius > 0.dp
        if (clip) {
            shape = RoundedCornerShape(currentRadius)
        }
    }
}
