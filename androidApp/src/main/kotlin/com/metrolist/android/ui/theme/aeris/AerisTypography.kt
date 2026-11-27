/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Typography tokens for the Aeris design system ("Midnight Slate").
 *
 * Source of truth: `docs/stitch-handoff/DESIGN_SYSTEM.md` §4 — the 10 documented scales.
 *
 * Every size, weight, line height and tracking value below is taken from that table. Values
 * are not invented. Two documented notes are honoured:
 *
 * 1. `headline-xl-mobile` is not present in `manifest.tokens.type`; it exists only in
 *    `designTheme.typography` and the prose. The design system keeps it at 28sp for mobile.
 * 2. Tabular figures (`tnum`) are required for durations, timestamps and the scrubber so
 *    digits align vertically. [AerisTypography.bodySm] carries it, matching the design
 *    system's ready-to-implement summary.
 */

package com.metrolist.android.ui.theme.aeris

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * The 10 Aeris type scales, named after their Stitch tokens.
 *
 * Two families are used: Plus Jakarta Sans for display and headlines, Inter for everything
 * else. The families are injected by [aerisTypography] so this object stays a pure value
 * holder and never touches the composition.
 */
object AerisTypography {
    // Plus Jakarta Sans — display and headline.

    /** `headline-xl` — large display, tablet and desktop. */
    fun headlineXl(headline: FontFamily) =
        TextStyle(
            fontFamily = headline,
            fontSize = 36.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 44.sp,
            letterSpacing = (-0.02).em,
        )

    /** `headline-xl-mobile` — the documented mobile display scale. */
    fun headlineXlMobile(headline: FontFamily) =
        TextStyle(
            fontFamily = headline,
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 34.sp,
            letterSpacing = (-0.015).em,
        )

    /** `headline-lg` — main section titles. */
    fun headlineLg(headline: FontFamily) =
        TextStyle(
            fontFamily = headline,
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 32.sp,
            letterSpacing = (-0.01).em,
        )

    /** `headline-md` — subheadings. */
    fun headlineMd(headline: FontFamily) =
        TextStyle(
            fontFamily = headline,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 28.sp,
        )

    // Inter — body and label.

    /** `title-md` — track titles and card titles. */
    fun titleMd(body: FontFamily) =
        TextStyle(
            fontFamily = body,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 24.sp,
        )

    /** `body-lg` — large body copy. */
    fun bodyLg(body: FontFamily) =
        TextStyle(
            fontFamily = body,
            fontSize = 16.sp,
            fontWeight = FontWeight.Normal,
            lineHeight = 24.sp,
        )

    /** `body-md` — the default body scale. */
    fun bodyMd(body: FontFamily) =
        TextStyle(
            fontFamily = body,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            lineHeight = 20.sp,
        )

    /** `body-sm` — metadata, artist, duration. Carries tabular figures. */
    fun bodySm(body: FontFamily) =
        TextStyle(
            fontFamily = body,
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
            lineHeight = 16.sp,
            fontFeatureSettings = "tnum",
        )

    /** `label-md` — button and chip labels. */
    fun labelMd(body: FontFamily) =
        TextStyle(
            fontFamily = body,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 18.sp,
            letterSpacing = 0.01.em,
        )

    /** `label-sm` — navigation labels and small badges. */
    fun labelSm(body: FontFamily) =
        TextStyle(
            fontFamily = body,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 14.sp,
            letterSpacing = 0.04.em,
        )
}

/**
 * Builds a Material 3 [Typography] from the Aeris scales.
 *
 * Material 3 exposes 15 slots but Aeris defines 10 scales, so the scales are mapped onto the
 * closest slots and the remaining slots are filled from the nearest documented scale. No
 * size or weight outside DESIGN_SYSTEM.md §4 is introduced; unmapped slots simply reuse an
 * Aeris scale.
 *
 * The Aeris scales themselves stay reachable through [AerisTypography] for components that
 * want to name a scale directly.
 */
fun aerisTypography(
    headline: FontFamily,
    body: FontFamily,
): Typography {
    val headlineXl = AerisTypography.headlineXl(headline)
    val headlineXlMobile = AerisTypography.headlineXlMobile(headline)
    val headlineLg = AerisTypography.headlineLg(headline)
    val headlineMd = AerisTypography.headlineMd(headline)
    val titleMd = AerisTypography.titleMd(body)
    val bodyLg = AerisTypography.bodyLg(body)
    val bodyMd = AerisTypography.bodyMd(body)
    val bodySm = AerisTypography.bodySm(body)
    val labelMd = AerisTypography.labelMd(body)
    val labelSm = AerisTypography.labelSm(body)

    return Typography(
        displayLarge = headlineXl,
        displayMedium = headlineXl,
        displaySmall = headlineXlMobile,
        headlineLarge = headlineXlMobile,
        headlineMedium = headlineLg,
        headlineSmall = headlineMd,
        titleLarge = titleMd,
        titleMedium = titleMd,
        titleSmall = bodyMd,
        bodyLarge = bodyLg,
        bodyMedium = bodyMd,
        bodySmall = bodySm,
        labelLarge = labelMd,
        labelMedium = labelMd,
        labelSmall = labelSm,
    )
}
