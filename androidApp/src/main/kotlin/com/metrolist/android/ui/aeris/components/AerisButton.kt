/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Filled and outlined action button for the Aeris design system ("Midnight Slate").
 *
 * Source of truth: the recovered Stitch renders and their markup, cross-checked against
 * `docs/stitch-handoff/DESIGN_SYSTEM.md` §9.3 (Buttons), §4 (`label-md`), §5 (spacing),
 * §6 (radius) and §7 (elevation).
 *
 * - `docs/stitch-handoff/screenshots/aeris_account_welcome.png` — `Sign In with Aeris ID`
 *   (filled) above `Create Aeris Account` (tonal).
 * - `docs/stitch-handoff/screenshots/aeris_sign_in.png` — `Sign In`.
 * - `docs/stitch-handoff/screenshots/aeris_create_account.png` — `Create Aeris Account`.
 * - `docs/stitch-handoff/screenshots/aeris_audio_settings.png` — `Reset to Flat` / `Save
 *   Signature`.
 * - `docs/stitch-handoff/stitch_aeris_premium_music_player/<screen>/code.html`.
 *
 * ## The reference recipe
 *
 * Every action button in those four screens is one of exactly two shapes. Verbatim from
 * `aeris_account_welcome/code.html`:
 *
 * ```html
 * <!-- filled -->
 * <button class="w-full h-13 py-3.5 px-6 rounded-lg bg-primary-container text-on-primary-container
 *                font-label-md text-label-md font-semibold tracking-wide
 *                flex items-center justify-center gap-2 ...">
 *   <span class="material-symbols-outlined text-[20px]">fingerprint</span>
 *   <span>Sign In with Aeris ID</span>
 * </button>
 *
 * <!-- tonal -->
 * <button class="w-full h-13 py-3.5 px-6 rounded-lg bg-surface-container text-on-surface
 *                font-label-md text-label-md font-medium tracking-wide
 *                flex items-center justify-center gap-2 ...">
 *   <span class="material-symbols-outlined text-[20px] text-secondary">person_add</span>
 *   <span>Create Aeris Account</span>
 * </button>
 * ```
 *
 * ## Three-way conflict: screenshot vs markup vs DESIGN_SYSTEM.md
 *
 * §9.3 says:
 *
 * | Varian | Spec |
 * |---|---|
 * | Primary | **Pill (`rounded-full`)**, bg **`primary` `#aecbda`**, ikon/teks `on_primary` `#183440`, `label-md` |
 * | Secondary/Ghost | **Transparan**, **border `1px outline_variant`**, teks `on_surface`, pressed bg `surface_container` |
 *
 * Both the markup and the render disagree with that, and they agree with each other:
 *
 * | Property | §9.3 | markup + render | resolved |
 * |---|---|---|---|
 * | Filled fill | `primary` `#AECBDA` | `primary-container` `#8DA9B8` | **`primaryContainer`** |
 * | Filled content | `on_primary` `#183440` | `on-primary-container` `#233E4B` | **`onPrimaryContainer`** |
 * | Radius | pill (`rounded-full`) | `rounded-lg` = 2rem = 32px | **`AerisRadius.lg`** |
 * | Secondary fill | transparent | `surface-container` `#1B2026` | **`surfaceContainer`** |
 * | Secondary border | 1px `outline_variant` | none | **none** |
 *
 * Evidence, not impression:
 *
 * - Sampling the filled button in `aeris_account_welcome.png` at x=300, y=1265..1333 returns a
 *   flat **`#8DA9B8`** — `primaryContainer`, not `primary`. The same value appears on
 *   `aeris_sign_in.png` (y=868..962) and `aeris_create_account.png` (y=1240..1310).
 * - Sampling the tonal button in the same render returns **`#1B2026`** — `surfaceContainer`,
 *   i.e. it is *not* transparent.
 * - Measuring the filled button's corner: at height 99px the left inset decays 36 → 1 over the
 *   first 26px and is flat afterwards, so the radius is ≈32px, not the 49px that `rounded-full`
 *   would produce. 32px is exactly `borderRadius.lg` in the screen's Tailwind config.
 *
 * This follows the same rule already used for `AerisCard` and `AerisChip`: **the rendered
 * reference wins for appearance; the tokens win for values.** §9.3 also appears to describe the
 * *global* accent button (the 64px play control, which genuinely is a `rounded-full` `primary`
 * pill), while these screens use the container-toned auth buttons. Recording the divergence
 * rather than silently picking.
 *
 * ## Shadow
 *
 * The markup adds `shadow-sm` / `shadow-lg`. **No shadow is rendered here.** DESIGN_SYSTEM.md §7
 * is explicit that depth comes from "tonal stepping + border halus, bukan drop shadow"
 * (*tonal stepping and hairline borders, not drop shadows*), and the project has consistently
 * refused shadows on the Aeris path (`AerisCard`, `AerisLibraryRow`, `AerisChip`). The tonal
 * fill still separates the button from the `#0f1419` canvas, which is what the brief asks for.
 *
 * ## Trailing icon: deliberately absent
 *
 * The brief allows a trailing icon "only if there is a real usage basis in the reference". There
 * is none: across all 16 screens every filled/tonal action button places its glyph **before** the
 * label. The only label-then-chevron case (`Manage ›`) is a borderless text link on
 * `aeris_account_dashboard`, not an action button. So no `trailingIcon` parameter exists.
 *
 * ## State ownership
 *
 * No `remember` for visuals, no internal selection: `enabled` and the callback are the caller's.
 * The only retained value is a [MutableInteractionSource], which is interaction plumbing (it
 * lets the ripple and the disabled state share one node) rather than UI state.
 *
 * ## Artwork
 *
 * The component never receives, samples or tints an image, so the "no artwork-derived colour"
 * rule holds by construction.
 */

package com.metrolist.android.ui.aeris.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.android.ui.theme.aeris.AerisRadius
import com.metrolist.android.ui.theme.aeris.AerisSpacing

/**
 * Height of the button. Stitch `h-13` = 3.25rem = 52px; `py-3.5` on a 18px label line plus 32px
 * of padding lands on the same figure. A component dimension, not a spacing token — Stitch's
 * scale has no 52px step (the same approach `AerisMiniPlayer` takes for its 64dp container).
 */
private val AERIS_BUTTON_HEIGHT: Dp = 52.dp

/** Horizontal inset. Stitch `px-6` = 1.5rem = 24px. */
private val AERIS_BUTTON_HORIZONTAL_PADDING = AerisSpacing.lg

/** Leading icon glyph size. Stitch `text-[20px]` on every action button in the reference. */
private val AERIS_BUTTON_ICON_SIZE: Dp = 20.dp

/** Gap between the leading icon and the label. Stitch `gap-2` = 0.5rem = 8px. */
private val AERIS_BUTTON_ICON_GAP = AerisSpacing.sm

/**
 * Opacity applied to a disabled button, matching `AerisCard` / `AerisTrackRow` / `AerisChip`
 * so the components read consistently. A UI convention, not a design token.
 */
private const val AERIS_BUTTON_DISABLED_ALPHA = 0.38f

/**
 * The two action-button treatments defined by the Aeris reference.
 *
 * An enum is used instead of a `Boolean` because the two variants differ in *two* independent
 * dimensions (fill and outline), and because call sites read `AerisButtonVariant.Secondary`
 * better than `secondary = true`.
 */
enum class AerisButtonVariant {
    /** Filled `primaryContainer` pill-toned button. The screen's single primary action. */
    Primary,

    /** Tonal `surfaceContainer` button for secondary actions beside a primary. */
    Secondary,
}

/**
 * An Aeris action button.
 *
 * Renders one of the two reference treatments, with an optional leading icon, a single-line
 * label and a caller-owned enabled state.
 *
 * ```kotlin
 * AerisButton(
 *     label = "Sign In",
 *     onClick = { viewModel.signIn() },
 *     leadingIcon = MetrolistIcons.Filled.Person,
 * )
 * ```
 *
 * @param label Single-line label, ellipsised when the button is width-constrained.
 * @param onClick Invoked when the button is tapped. Not invoked while [enabled] is `false`.
 * @param modifier Layout modifier applied to the button.
 * @param variant Which of the two reference treatments to draw.
 * @param leadingIcon Optional glyph drawn before the label, which is where every button in the
 *   reference places its icon. `null` renders no icon and no gap.
 * @param iconContentDescription Accessibility label for [leadingIcon]. Only needed when the icon
 *   carries meaning the [label] does not; pass `null` (the default) when the label already
 *   describes the action, which is the case for every reference button.
 * @param enabled When `false` the button dims, stops responding to input and reports itself as
 *   disabled to accessibility services.
 */
@Composable
fun AerisButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: AerisButtonVariant = AerisButtonVariant.Primary,
    leadingIcon: ImageVector? = null,
    iconContentDescription: String? = null,
    enabled: Boolean = true,
) {
    val containerColor =
        when (variant) {
            AerisButtonVariant.Primary -> MaterialTheme.colorScheme.primaryContainer
            AerisButtonVariant.Secondary -> MaterialTheme.colorScheme.surfaceContainer
        }
    val contentColor =
        when (variant) {
            AerisButtonVariant.Primary -> MaterialTheme.colorScheme.onPrimaryContainer
            AerisButtonVariant.Secondary -> MaterialTheme.colorScheme.onSurface
        }

    val shape = RoundedCornerShape(AerisRadius.lg)

    // One interaction source so the ripple, the focus ring and the enabled gate all derive from
    // the same clickable node: the button is a single accessibility target.
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier =
            modifier
                .clip(shape)
                .background(containerColor)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(),
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                ).defaultMinSize(minHeight = AERIS_BUTTON_HEIGHT)
                .padding(horizontal = AERIS_BUTTON_HORIZONTAL_PADDING)
                .alpha(if (enabled) 1f else AERIS_BUTTON_DISABLED_ALPHA),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AERIS_BUTTON_ICON_GAP),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = iconContentDescription,
                    modifier = Modifier.size(AERIS_BUTTON_ICON_SIZE),
                    tint = contentColor,
                )
            }

            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
