/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Icon button for the Aeris design system ("Midnight Slate").
 *
 * Source of truth: `docs/stitch-handoff/DESIGN_SYSTEM.md` §9.3.
 *
 * §9.3 specifies the icon button as:
 * - touch target minimum 44x44px,
 * - icon 24px,
 * - primary icon colour `on_surface` `#dee3eb`,
 * - secondary icons `on_surface_variant` `#c2c7cb`.
 *
 * The component is a thin, additive wrapper over the Material 3 [IconButton]. It reads no
 * setting, no artwork colour and no dynamic colour: it renders whatever [MaterialTheme] the
 * surrounding [com.metrolist.android.ui.theme.aeris.AerisTheme] provides, so the palette is
 * fixed by construction.
 *
 * Aeris is multiplatform-ready. This file lives in `androidApp` because Phase 2.1 wires the
 * Android presentation layer first, but it depends only on Compose Foundation and Material 3,
 * which are available in `commonMain`. Moving it later means changing the package line only.
 */

package com.metrolist.android.ui.aeris.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The icon colour roles documented for the Aeris icon button.
 *
 * §9.3 defines exactly two roles: primary icons use `on_surface` and secondary, inactive icons
 * use `on_surface_variant`. Nothing else is offered, so a call site cannot drift outside the
 * documented palette.
 */
enum class AerisIconTint {
    /** Primary action icon. `on_surface` `#dee3eb`. */
    Primary,

    /** Secondary or inactive icon. `on_surface_variant` `#c2c7cb`. */
    Secondary,
}

/**
 * Minimum touch target of the Aeris icon button, per DESIGN_SYSTEM.md §9.3 (`44x44px`).
 *
 * Material 3 already sizes an [IconButton] at 48dp, so this floor only matters when a call site
 * shrinks the button through [modifier]; it guarantees the 44dp accessibility minimum is never
 * violated by a layout that squeezes the component.
 */
private val AerisIconButtonMinTouchTarget: Dp = 44.dp

/** Icon glyph size, per DESIGN_SYSTEM.md §9.3 (`24px`). */
private val AerisIconButtonIconSize: Dp = 24.dp

/**
 * An Aeris icon button.
 *
 * This is the Aeris replacement for a bare Material 3 [IconButton]. It keeps the Material 3
 * ripple, focus and accessibility behaviour, and layers the three documented Aeris rules on top:
 * a 44dp minimum touch target, a 24dp glyph, and the `on_surface` / `on_surface_variant` tint
 * roles.
 *
 * The button is stateless: it owns no selection, no playback and no navigation. [onClick] is
 * the only side effect, which keeps it safe to place anywhere in the tree.
 *
 * @param icon Vector glyph to draw. Sized to 24dp regardless of the vector's intrinsic size.
 * @param contentDescription Accessibility label. Pass `null` only when an adjacent element
 *   already exposes the same meaning to a screen reader.
 * @param onClick Invoked on click. Not invoked while [enabled] is `false`.
 * @param modifier Layout modifier applied to the button itself. Defaults to
 *   [Modifier.sizeIn] enforcing the 44dp touch target.
 * @param tint Colour role of the glyph. See [AerisIconTint].
 * @param enabled Whether the button accepts input. When `false` Material 3 dims the glyph and
 *   suppresses [onClick]; Aeris does not override that disabled colour, so the result stays
 *   inside the Material 3 disabled contract rather than inventing a token.
 */
@Composable
fun AerisIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: AerisIconTint = AerisIconTint.Primary,
    enabled: Boolean = true,
) {
    AerisIconButton(
        onClick = onClick,
        modifier = modifier,
        tint = tint,
        enabled = enabled,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(AerisIconButtonIconSize),
        )
    }
}

/**
 * The slot overload of [AerisIconButton].
 *
 * Use this only when the glyph is not a plain [ImageVector] — for example a custom painted
 * indicator or an `AnimatedContent` crossfade between two icons. The slot receives no colour of
 * its own; read [MaterialTheme.colorScheme] or [AerisIconTint]'s colour inside the slot so the
 * tint still resolves from the Aeris theme.
 *
 * The `contentDescription` is supplied by the call site's own content, matching how Material 3
 * leaves the label to the icon itself.
 *
 * @param content Glyph content, already sized and labelled by the caller.
 * @see AerisIconButton for the common case.
 */
@Composable
fun AerisIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: AerisIconTint = AerisIconTint.Primary,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier =
            Modifier
                .sizeIn(
                    minWidth = AerisIconButtonMinTouchTarget,
                    minHeight = AerisIconButtonMinTouchTarget,
                ).then(modifier),
        enabled = enabled,
        colors =
            IconButtonDefaults.iconButtonColors(
                contentColor = tint.contentColor(),
            ),
        shapes = IconButtonDefaults.shapes(),
    ) {
        content()
    }
}

/**
 * Resolves the [AerisIconTint] role onto the current Aeris colour scheme.
 *
 * Reading `MaterialTheme.colorScheme` instead of [com.metrolist.android.ui.theme.aeris.AerisColors]
 * directly keeps the component theme-driven: it follows whichever scheme the enclosing theme
 * publishes, which is how the rest of the Phase 1 token layer already behaves.
 */
@Composable
private fun AerisIconTint.contentColor(): Color =
    when (this) {
        AerisIconTint.Primary -> MaterialTheme.colorScheme.onSurface
        AerisIconTint.Secondary -> MaterialTheme.colorScheme.onSurfaceVariant
    }
