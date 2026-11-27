/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Radius tokens for the Aeris design system ("Midnight Slate").
 *
 * Source of truth: `docs/stitch-handoff/DESIGN_SYSTEM.md` §6 and the `roundness` token in §1.
 *
 * Radius conflict resolution (DESIGN_SYSTEM.md §6): the `designMd` prose claims a 20px card
 * radius and a 22-24px mini player. The design system resolves this in favour of the tokens,
 * so cards use `lg` (32dp) and the mini player / sheet use `md` (24dp).
 *
 * ## The 16dp `cardArtwork` step
 *
 * DESIGN_SYSTEM.md §6 lists only `sm` (8px), `md` (24px), `lg` (32px), `xl` (48px) and the
 * `full` / `DEFAULT` pill, and so has no 16px step. The Stitch source theme, however, defines a
 * 16px step and the recovered screen markup uses it on every piece of album artwork:
 *
 * ```js
 * // docs/stitch-handoff/stitch_aeris_premium_music_player/midnight_slate/DESIGN.md
 * rounded: { DEFAULT: "1rem" /* 16px */, md: "1.5rem", lg: "2rem", full: "9999px" }
 * ```
 *
 * ```html
 * <!-- docs/stitch-handoff/stitch_aeris_premium_music_player/aeris_home_1/code.html -->
 * <div class="w-full aspect-square rounded-DEFAULT overflow-hidden"> ... </div>
 * ```
 *
 * So the artwork corner in the reference render is 16px, deliberately smaller than the 32px
 * `rounded-lg` card that contains it. [cardArtwork] restores that step.
 *
 * **Naming.** Stitch calls this step `DEFAULT`, but `AerisRadius.default` is already taken by
 * DESIGN_SYSTEM.md §1's global `roundness = ROUND_FULL` (pill), and the two values cannot share
 * a name. The 16dp step is therefore named semantically after the only place the reference
 * design applies it — card artwork — which also keeps the numeric `sm`/`md`/`lg`/`xl` scale
 * untouched and unambiguous.
 */

package com.metrolist.android.ui.theme.aeris

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object AerisRadius {
    /** `sm` — small chips, thumbnails. */
    val sm: Dp = 8.dp

    /**
     * `DEFAULT` in the Stitch theme (1rem = 16px) — album artwork inside a card.
     *
     * The reference render clips artwork at 16px while the containing card is 32px (`lg`), so
     * the artwork corner is deliberately tighter than the card it sits in. Not part of the
     * `sm`/`md`/`lg`/`xl` numeric scale because DESIGN_SYSTEM.md §6 does not list it; see the
     * file header for the provenance and the naming rationale.
     */
    val cardArtwork: Dp = 16.dp

    /** `md` — search bar, input field, mini player, bottom sheet. */
    val md: Dp = 24.dp

    /** `lg` — content cards. */
    val lg: Dp = 32.dp

    /** `xl` — large containers. */
    val xl: Dp = 48.dp

    /**
     * `full` — pill. Touched controls, chips, the scrubber thumb.
     *
     * The Stitch token records this as `9999px`. Compose shapes clamp any radius above half the
     * component's size to a perfect pill, so 9999dp is the faithful representation of
     * `ROUND_FULL` rather than an invented value.
     */
    val full: Dp = 9999.dp

    /**
     * `DEFAULT` — the global default radius, documented as `ROUND_FULL` / pill.
     *
     * DESIGN_SYSTEM.md §1 sets `roundness = ROUND_FULL`, so this is an alias of [full].
     */
    val default: Dp = full
}
