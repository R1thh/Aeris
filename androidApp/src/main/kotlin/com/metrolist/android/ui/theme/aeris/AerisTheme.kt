/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Root theme for the Aeris design system ("Midnight Slate").
 *
 * Source of truth: `docs/stitch-handoff/DESIGN_SYSTEM.md` and
 * `docs/stitch-handoff/IMPLEMENTATION_HANDOFF.md` §1.3.
 *
 * Aeris is dark-only. This theme deliberately takes no seed colour, no dynamic-colour flag and
 * no artwork colour: the palette is fixed, so a Metrolist user's appearance settings cannot
 * leak into the Aeris presentation layer.
 *
 * [AerisTheme] is additive. `MetrolistTheme` is untouched and still used by the onboarding flow
 * and by every non-Android target.
 */

package com.metrolist.android.ui.theme.aeris

import android.graphics.drawable.ColorDrawable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.metrolist.android.extensions.findActivity
import com.metrolist.android.utils.isAndroidTv
import com.metrolist.shared.ui.LocalIsTv
import com.metrolist.shared.ui.components.FocusOutlineProvider
import com.metrolist.shared.ui.haptics.MetrolistHapticsProvider

/**
 * Applies the Aeris design system to [content].
 *
 * The Material 3 [androidx.compose.material3.ColorScheme], [androidx.compose.material3.Typography]
 * and [androidx.compose.material3.Shapes] are all derived from the documented Aeris tokens, so
 * any existing Metrolist composable that reads `MaterialTheme` picks up the Aeris palette
 * automatically.
 *
 * The Aeris spacing scale is published through [LocalAerisSpacing]. Radius and elevation are
 * plain value objects ([AerisRadius], [AerisElevation]) because they are consumed as constants
 * rather than as theme state.
 *
 * The status and navigation bars are forced into light-icon appearance, matching the permanent
 * dark surface, and the window background is painted with the Aeris canvas colour so there is
 * no flash of a lighter window during transitions.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AerisTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current

    // Aeris is dark-only, so the system bar icons are always light.
    SideEffect {
        context.findActivity()?.window?.let { window ->
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    val isTv = remember(context) { context.isAndroidTv() }

    val colorScheme = remember { aerisColorScheme() }
    val headlineFamily = AerisFonts.plusJakartaSans()
    val bodyFamily = AerisFonts.inter()
    val typography =
        remember(headlineFamily, bodyFamily) {
            aerisTypography(headline = headlineFamily, body = bodyFamily)
        }
    val motionScheme = remember { MotionScheme.expressive() }

    val windowBackground = AerisColors.background.toArgb()
    DisposableEffect(context, windowBackground) {
        context.findActivity()?.window?.setBackgroundDrawable(ColorDrawable(windowBackground))
        onDispose { }
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = AerisShapes,
        motionScheme = motionScheme,
    ) {
        CompositionLocalProvider(
            LocalIsTv provides isTv,
            LocalAerisSpacing provides AerisSpacing,
        ) {
            MetrolistHapticsProvider {
                FocusOutlineProvider(enabled = isTv, content = content)
            }
        }
    }
}

/**
 * Whether the host system currently prefers a dark appearance.
 *
 * Aeris does not branch on this: it is dark-only, and the function exists only so callers that
 * must still consult system appearance can do so without importing the Metrolist theme.
 */
@Composable
fun aerisSystemDarkTheme(): Boolean = isSystemInDarkTheme()
