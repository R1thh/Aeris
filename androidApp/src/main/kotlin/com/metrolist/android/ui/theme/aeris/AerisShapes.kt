/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Shape tokens for the Aeris design system ("Midnight Slate").
 *
 * Source of truth: `docs/stitch-handoff/DESIGN_SYSTEM.md` §6 and the `roundness = ROUND_FULL`
 * token in §1.
 *
 * Material 3 exposes five shape slots but Aeris defines four radius steps plus the global
 * pill default. The slots are mapped onto the closest documented radius; the default global
 * roundness is `full`, so the larger slots resolve to a pill.
 */

package com.metrolist.android.ui.theme.aeris

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes

/**
 * The Material 3 shape slots, built from [AerisRadius].
 *
 * Aeris has no 4dp step, so `extraSmall` takes `sm` (8dp) — the smallest documented radius —
 * rather than an invented value.
 */
val AerisShapes: Shapes =
    Shapes(
        extraSmall = RoundedCornerShape(AerisRadius.sm),
        small = RoundedCornerShape(AerisRadius.sm),
        medium = RoundedCornerShape(AerisRadius.md),
        large = RoundedCornerShape(AerisRadius.lg),
        extraLarge = RoundedCornerShape(AerisRadius.xl),
    )

/**
 * Named shapes for Aeris components.
 *
 * These are the radius assignments made explicitly by DESIGN_SYSTEM.md, kept separate from the
 * M3 slots so a component can request the shape the design system prescribes for it.
 */
object AerisComponentShapes {
    /** Pills: buttons, chips, the scrubber thumb. `ROUND_FULL`. */
    val Pill = RoundedCornerShape(AerisRadius.full)

    /** Content cards. Token `lg` (32dp), resolved in favour of the token over prose. */
    val Card = RoundedCornerShape(AerisRadius.lg)

    /**
     * Album artwork inside a content card. Stitch `rounded-DEFAULT` (16dp).
     *
     * Deliberately tighter than [Card], matching the reference render where artwork is clipped
     * at 16px inside a 32px card. See [AerisRadius.cardArtwork].
     */
    val CardArtwork = RoundedCornerShape(AerisRadius.cardArtwork)

    /** Mini player and bottom sheet. Token `md` (24dp). */
    val Elevated = RoundedCornerShape(AerisRadius.md)

    /** Track thumbnails and small chips. Token `sm` (8dp). */
    val ThumbnailSmall = RoundedCornerShape(AerisRadius.sm)

    /** Search bar and input fields. Token `md` (24dp). */
    val Input = RoundedCornerShape(AerisRadius.md)

    /** Bottom sheet with only the top corners rounded. */
    val BottomSheet =
        RoundedCornerShape(
            topStart = AerisRadius.md,
            topEnd = AerisRadius.md,
        )
}
