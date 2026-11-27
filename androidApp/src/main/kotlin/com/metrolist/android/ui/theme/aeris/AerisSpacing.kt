/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Spacing tokens for the Aeris design system ("Midnight Slate").
 *
 * Source of truth: `docs/stitch-handoff/DESIGN_SYSTEM.md` §5.
 * The vertical rhythm is a strict 4dp / 8dp baseline; main module separation runs from
 * `space-lg` (24dp) to `space-xl` (32dp), and sections are separated by vertical space
 * rather than solid dividers.
 */

package com.metrolist.android.ui.theme.aeris

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object AerisSpacing {
    /** `space-xs` — smallest baseline step. */
    val xs: Dp = 4.dp

    /** `space-sm` — gap between list items. */
    val sm: Dp = 8.dp

    /** `space-md` — default gap. */
    val md: Dp = 16.dp

    /** `space-lg` — module separator. */
    val lg: Dp = 24.dp

    /** `space-xl` — section separator. */
    val xl: Dp = 32.dp

    /** `space-2xl` — large block. */
    val xxl: Dp = 48.dp

    /** `gutter` — mobile gutter of the 4-column grid. */
    val gutter: Dp = 16.dp

    /** `gutter-tablet` — tablet gutter of the 8-column grid. */
    val gutterTablet: Dp = 24.dp

    /** `gutter-desktop` — desktop gutter. */
    val gutterDesktop: Dp = 32.dp

    /** `margin` — mobile screen margin. */
    val margin: Dp = 20.dp

    /** `margin-tablet` — tablet screen margin. */
    val marginTablet: Dp = 32.dp

    /** `margin-desktop` — desktop screen margin. */
    val marginDesktop: Dp = 48.dp
}

/**
 * The system dock insets documented in DESIGN_SYSTEM.md §5.
 *
 * These are fixed heights of the Aeris shell, not spacings between content, so they live
 * alongside the spacing scale rather than inside it.
 */
object AerisDock {
    /** Height of the Aeris bottom navigation bar. */
    val bottomNavHeight: Dp = 64.dp

    /** Height of the docked mini player. */
    val miniPlayerHeight: Dp = 72.dp

    /** Float distance of the mini player above the bottom navigation bar. */
    val miniPlayerInset: Dp = 8.dp
}

/**
 * Exposes the spacing scale through the composition so components can read
 * `LocalAerisSpacing.current` instead of referencing the object directly.
 */
val LocalAerisSpacing = staticCompositionLocalOf { AerisSpacing }
