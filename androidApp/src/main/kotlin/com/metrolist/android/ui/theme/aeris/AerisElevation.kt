/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Elevation tokens for the Aeris design system ("Midnight Slate").
 *
 * Source of truth: `docs/stitch-handoff/DESIGN_SYSTEM.md` §7.
 *
 * Aeris builds depth from tonal stepping plus a hairline border, not from drop shadows.
 * Material 3's tonal elevation would tint surfaces with a generated colour and break that
 * rule, so every level pins its shadow to 0dp and the depth is carried by the surface
 * container tokens plus the border and highlight alphas below.
 */

package com.metrolist.android.ui.theme.aeris

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The three documented depth levels.
 *
 * L0 is the canvas, L1 is cards and rows, L2 is the docked and elevated layer. Each level
 * carries the surface colour it must use, so a component picks a level rather than guessing a
 * container token.
 */
enum class AerisElevation(
    /** Material 3 tonal elevation. Always 0dp: Aeris depth is tonal, never shadowed. */
    val level: Dp,
    /** Surface colour this level sits on. */
    val surface: Color,
    /** Hairline border colour, or `null` when the level has no border. */
    val border: Color?,
) {
    /** L0 — canvas: the page background. */
    Canvas(
        level = 0.dp,
        surface = AerisColors.background,
        border = null,
    ),

    /**
     * L1 — cards and rows: `surface_container` with a 1px `outline_variant` border at 40%.
     */
    Card(
        level = 0.dp,
        surface = AerisColors.surfaceContainer,
        border = AerisColors.cardBorder,
    ),

    /**
     * L2 — docked and elevated: `surface_container_highest` with a solid 1px
     * `outline_variant` border, an 8px-offset 32px shadow and a 1px inset top highlight.
     */
    Elevated(
        level = 0.dp,
        surface = AerisColors.surfaceContainerHighest,
        border = AerisColors.outlineVariant,
    ),
    ;

    companion object {
        /** The 1dp hairline used by [Card] and [Elevated]. */
        val borderWidth: Dp = 1.dp

        /** Inset top highlight thickness of [Elevated]. */
        val highlightWidth: Dp = 1.dp

        /** Vertical offset of the [Elevated] shadow. `0 8px 32px`. */
        val shadowOffsetY: Dp = 8.dp

        /** Blur radius of the [Elevated] shadow. `0 8px 32px`. */
        val shadowBlur: Dp = 32.dp

        /** Backdrop blur radius of the modal scrim. */
        val scrimBlur: Dp = 16.dp
    }
}
