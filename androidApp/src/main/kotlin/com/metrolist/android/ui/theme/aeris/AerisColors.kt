/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Colour tokens for the Aeris design system.
 *
 * ## One palette for the whole app
 *
 * This is the ramp the collection screen ("Koleksi") and the profile screen ("Profil") were
 * originally built on. The app now uses it everywhere: the shell, home, search,
 * album/artist/playlist pages, settings and the dock all resolve their colours from here, so
 * there is a single palette rather than a blue shell plus two neutral screens.
 *
 * The collection and profile screens used to wrap themselves in a second, identical scheme
 * (`AerisMonochromeTheme`). Once this file adopted the same values that wrapper became a no-op
 * and was removed, so `MaterialTheme.colorScheme` is now the single source for every page.
 *
 * Every value is a pure grey: the red, green and blue channels are equal. Depth is carried by
 * tonal steps alone, so a surface separates itself from the page by its fill, never by a hue.
 *
 * ## What happened to "Midnight Slate"
 *
 * The original tokens were the 48 `namedColors` of `docs/stitch-handoff/DESIGN_SYSTEM.md` §3, a
 * blue-grey system: pale blue `primary` `#AECBDA`, slate containers `#30353B`, a teal secondary
 * and a warm tertiary. On a black canvas that blue was the only colour left on screen, so every
 * page read as tinted. Those values are superseded by the neutral ramp below; the *roles* are
 * unchanged, so components that read `MaterialTheme.colorScheme` needed no edits.
 *
 * ## Two deliberate exceptions
 *
 * - The **error** tokens keep their red. An error must stay recognisable as an error, and the
 *   collection and profile screens inherit them for the same reason.
 * - The **translucent films** that used to be `Color.White.copy(alpha = …)` are now opaque
 *   greys. The shell's backdrop is a flat black canvas, not artwork, so a white film had nothing
 *   to sit on; the opaque step is what the collection screen already used.
 *
 * Aeris is dark-only. There is deliberately no light scheme and no dynamic colour.
 */

package com.metrolist.android.ui.theme.aeris

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

/**
 * The 48 `namedColors` tokens of the Midnight Slate design system.
 *
 * Names follow the Stitch token names in lower_snake_case so they can be checked
 * one-to-one against `DESIGN_SYSTEM.md` §3.
 */
object AerisColors {
    // ── Surface & background ────────────────────────────────────────────────────────────────
    //
    // Pure black canvas, matching the collection screen. `surfaceContainerLowest` is the one
    // recessed step; every other container is a tonal lift of the same grey.

    val background = Color(0xFF000000)
    val surface = Color(0xFF000000)
    val surfaceDim = Color(0xFF000000)
    val surfaceBright = Color(0xFF2E2E2E)
    val surfaceContainerLowest = Color(0xFF0A0A0A)

    /**
     * Tonal steps. Opaque, not translucent films: the shell's backdrop is a flat black canvas
     * rather than artwork, so a `Color.White.copy(alpha = …)` film had nothing to sit on.
     * `Lowest` is the recessed canvas, `Highest` the most raised control.
     */
    val surfaceContainerLow = Color(0xFF121212)

    /** Card and row base. */
    val surfaceContainer = Color(0xFF1A1A1A)
    val surfaceContainerHigh = Color(0xFF222222)

    /** Elevated: mini player, sheet, popover. */
    val surfaceContainerHighest = Color(0xFF2E2E2E)

    /** Solid dock colour: navigation stays put while the glass moves with the music. */
    val dock = Color(0xFF000000)
    val surfaceVariant = Color(0xFF222222)
    val surfaceTint = Color(0xFFFFFFFF)

    // ── Primary ─────────────────────────────────────────────────────────────────────────────
    //
    // The one accent: a white fill that carries a black glyph or label. Anything Material paints
    // with the "active" colour — the add FAB, a selected chip, the progress arc — reads as a
    // white highlight on black instead of a pale blue one.

    val primary = Color(0xFFFFFFFF)
    val onPrimary = Color(0xFF000000)
    val primaryContainer = Color(0xFFFFFFFF)
    val onPrimaryContainer = Color(0xFF000000)
    val inversePrimary = Color(0xFF6E6E6E)
    val primaryFixed = Color(0xFFFFFFFF)
    val primaryFixedDim = Color(0xFFEDEDED)
    val onPrimaryFixed = Color(0xFF000000)
    val onPrimaryFixedVariant = Color(0xFF1A1A1A)

    // ── Secondary ───────────────────────────────────────────────────────────────────────────

    /** Secondary text and inactive metadata: the light grey step. */
    val secondary = Color(0xFFEDEDED)
    val onSecondary = Color(0xFF000000)
    val secondaryContainer = Color(0xFF2E2E2E)
    val onSecondaryContainer = Color(0xFFEDEDED)
    val secondaryFixed = Color(0xFFEDEDED)
    val secondaryFixedDim = Color(0xFFA6A6A6)
    val onSecondaryFixed = Color(0xFF000000)
    val onSecondaryFixedVariant = Color(0xFF1A1A1A)

    // ── Tertiary ────────────────────────────────────────────────────────────────────────────
    //
    // Was a warm highlight. Monochrome has no warm step, so tertiary collapses onto the same
    // light-grey / dark-container pair as secondary: a component that uses it still gets a
    // readable pair, it simply no longer introduces a second hue.

    val tertiary = Color(0xFFEDEDED)
    val onTertiary = Color(0xFF000000)
    val tertiaryContainer = Color(0xFF2E2E2E)
    val onTertiaryContainer = Color(0xFFEDEDED)
    val tertiaryFixed = Color(0xFFEDEDED)
    val tertiaryFixedDim = Color(0xFFA6A6A6)
    val onTertiaryFixed = Color(0xFF000000)
    val onTertiaryFixedVariant = Color(0xFF1A1A1A)

    // ── Error ───────────────────────────────────────────────────────────────────────────────
    //
    // Deliberately the only colour left. An error has to read as an error.

    val error = Color(0xFFFFB4AB)
    val onError = Color(0xFF690005)
    val errorContainer = Color(0xFF93000A)
    val onErrorContainer = Color(0xFFFFDAD6)

    // ── On-surface & outline ────────────────────────────────────────────────────────────────

    /** Primary text: track titles, headers. */
    val onSurface = Color(0xFFEDEDED)

    /** Secondary text: artist, duration, inactive icons. */
    val onSurfaceVariant = Color(0xFFA6A6A6)
    val onBackground = Color(0xFFEDEDED)
    val inverseSurface = Color(0xFFEDEDED)
    val inverseOnSurface = Color(0xFF1A1A1A)

    /** Hairline dividers and secondary strokes. */
    val outline = Color(0xFF6E6E6E)
    val outlineVariant = Color(0xFF303030)
    val neutral = Color(0xFF1A1A1A)

    // ── Elevation recipes ───────────────────────────────────────────────────────────────────
    //
    // Depth is tonal: a card separates itself from the page by its fill, so these rims are
    // deliberately absent. `Card` and `Elevated` keep their border slots because callers still
    // pass them, but the value is transparent — the collection screen has no outlines at all.
    val cardBorder = Color.Transparent

    // L2 top highlight: retired for the same reason as the border.
    val elevatedHighlight = Color.Transparent

    // L2 shadow: 0 8px 32px rgba(0, 0, 0, 0.45).
    val elevatedShadow = Color(0xFF000000).copy(alpha = 0.45f)
    val elevatedShadowBlur = AerisElevation.shadowBlur
    val elevatedShadowOffsetY = AerisElevation.shadowOffsetY

    // Modal scrim: a neutral dim layer, rgba(0, 0, 0, 0.72).
    //
    // DESIGN_SYSTEM.md §7 documented this as rgba(20, 24, 28, 0.72), a slate that carried the
    // Midnight Slate blue. Over the shell's pure-black ambience that tint was the only colour left
    // on screen, so every modal read as "the page turned blue". The scrim is depth, not identity:
    // it dims with black so the surface underneath keeps its own colour.
    val scrim = Color(0xFF000000).copy(alpha = 0.72f)
}

/**
 * Maps the Aeris tokens onto a Material 3 [ColorScheme].
 *
 * Aeris is dark-only, so this is a [darkColorScheme] and there is no light counterpart.
 * `surfaceTint` is pinned to the white accent so tonal elevation stays inside the neutral
 * palette instead of drifting to a generated tint.
 */
fun aerisColorScheme(): ColorScheme =
    darkColorScheme(
        primary = AerisColors.primary,
        onPrimary = AerisColors.onPrimary,
        primaryContainer = AerisColors.primaryContainer,
        onPrimaryContainer = AerisColors.onPrimaryContainer,
        inversePrimary = AerisColors.inversePrimary,
        secondary = AerisColors.secondary,
        onSecondary = AerisColors.onSecondary,
        secondaryContainer = AerisColors.secondaryContainer,
        onSecondaryContainer = AerisColors.onSecondaryContainer,
        tertiary = AerisColors.tertiary,
        onTertiary = AerisColors.onTertiary,
        tertiaryContainer = AerisColors.tertiaryContainer,
        onTertiaryContainer = AerisColors.onTertiaryContainer,
        background = AerisColors.background,
        onBackground = AerisColors.onBackground,
        surface = AerisColors.surface,
        onSurface = AerisColors.onSurface,
        surfaceVariant = AerisColors.surfaceVariant,
        onSurfaceVariant = AerisColors.onSurfaceVariant,
        surfaceTint = AerisColors.surfaceTint,
        inverseSurface = AerisColors.inverseSurface,
        inverseOnSurface = AerisColors.inverseOnSurface,
        error = AerisColors.error,
        onError = AerisColors.onError,
        errorContainer = AerisColors.errorContainer,
        onErrorContainer = AerisColors.onErrorContainer,
        outline = AerisColors.outline,
        outlineVariant = AerisColors.outlineVariant,
        scrim = AerisColors.scrim,
        surfaceBright = AerisColors.surfaceBright,
        surfaceDim = AerisColors.surfaceDim,
        surfaceContainer = AerisColors.surfaceContainer,
        surfaceContainerHigh = AerisColors.surfaceContainerHigh,
        surfaceContainerHighest = AerisColors.surfaceContainerHighest,
        surfaceContainerLow = AerisColors.surfaceContainerLow,
        surfaceContainerLowest = AerisColors.surfaceContainerLowest,
        primaryFixed = AerisColors.primaryFixed,
        primaryFixedDim = AerisColors.primaryFixedDim,
        onPrimaryFixed = AerisColors.onPrimaryFixed,
        onPrimaryFixedVariant = AerisColors.onPrimaryFixedVariant,
        secondaryFixed = AerisColors.secondaryFixed,
        secondaryFixedDim = AerisColors.secondaryFixedDim,
        onSecondaryFixed = AerisColors.onSecondaryFixed,
        onSecondaryFixedVariant = AerisColors.onSecondaryFixedVariant,
        tertiaryFixed = AerisColors.tertiaryFixed,
        tertiaryFixedDim = AerisColors.tertiaryFixedDim,
        onTertiaryFixed = AerisColors.onTertiaryFixed,
        onTertiaryFixedVariant = AerisColors.onTertiaryFixedVariant,
    )
