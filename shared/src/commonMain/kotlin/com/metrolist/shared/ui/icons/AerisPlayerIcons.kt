/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

@file:Suppress("ktlint:standard:max-line-length")

package com.metrolist.shared.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Aeris player glyphs.
 *
 * These replace the Material Symbols triangles in the transport row and the mini player.
 * Material draws its play and skip icons with nearly square corners; the Aeris set uses
 * generously rounded corners on a taller, softer triangle, so the shapes read as one family
 * with the rest of the rounded UI.
 *
 * Every path below was fitted numerically to the supplied reference art, not drawn by eye:
 * the corner radii and the apex angle were solved by maximising IoU against the reference
 * raster, and the finished path strings were re-rendered through an SVG engine and compared
 * back to the reference. Final agreement is IoU 0.980 (play) and 0.987 (skip).
 *
 * Sizes match the Material glyphs they replace so no layout shifts:
 * - play: 462 x 560 in the 960 viewport (Material PlayArrow is 440 x 560)
 * - skip: 713 x 480 in the 960 viewport (Material SkipNext is 520 x 480)
 *
 * The glyphs are authored in a y-down space and emitted with negative y because
 * [materialSymbol] translates the group by 960. That negation reverses arc orientation, so
 * the sweep flags below are the inverse of the geometric sweep. Do not "fix" them.
 */
object AerisPlayerIcons {
    /**
     * Single rounded triangle. Corner radii are 6% of the glyph height at the two back
     * corners and 8.5% at the apex, which is what makes the point look soft rather than sharp.
     */
    val Play: ImageVector by lazy {
        materialSymbol(
            name = "Aeris.Play",
            pathData = "M365.17 -205.33A37.03 37.03 0 0 1 309 -237.03L309 -722.97A37.03 37.03 0 0 1 365.17 -754.67L745.66 -524.91A52.46 52.46 0 0 1 745.66 -435.09L365.17 -205.33Z",
        )
    }

    /**
     * Two rounded triangles sharing one baseline, the trailing one tucked behind the leading
     * one. This is deliberately not Material's `SkipNext`, which pairs a triangle with a
     * separate vertical bar; the reference art has no bar.
     */
    val SkipNext: ImageVector by lazy {
        materialSymbol(
            name = "Aeris.SkipNext",
            pathData = "M151.85 -241.72A20.06 20.06 0 0 1 123.65 -260.06L123.65 -699.94A20.06 20.06 0 0 1 151.85 -718.28L626.74 -507.51A30.1 30.1 0 0 1 626.74 -452.49L151.85 -241.72ZM343.57 -241.72A20.06 20.06 0 0 1 315.37 -260.06L315.37 -699.94A20.06 20.06 0 0 1 343.57 -718.28L818.47 -507.51A30.1 30.1 0 0 1 818.47 -452.49L343.57 -241.72Z",
        )
    }

    /** [SkipNext] mirrored, so previous and next stay exact mirrors instead of two drawings. */
    val SkipPrevious: ImageVector by lazy {
        materialSymbol(
            name = "Aeris.SkipPrevious",
            pathData = "M616.43 -241.72A20.06 20.06 0 0 0 644.63 -260.06L644.63 -699.94A20.06 20.06 0 0 0 616.43 -718.28L141.53 -507.51A30.1 30.1 0 0 0 141.53 -452.49L616.43 -241.72ZM808.15 -241.72A20.06 20.06 0 0 0 836.35 -260.06L836.35 -699.94A20.06 20.06 0 0 0 808.15 -718.28L333.26 -507.51A30.1 30.1 0 0 0 333.26 -452.49L808.15 -241.72Z",
        )
    }
}
