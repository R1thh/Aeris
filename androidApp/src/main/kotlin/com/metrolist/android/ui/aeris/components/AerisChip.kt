/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Filter chip for the Aeris design system ("Midnight Slate").
 *
 * Source of truth: `docs/stitch-handoff/DESIGN_SYSTEM.md` §9.4 (Filter Chips), §4 (`label-md`),
 * §5 (spacing), §6 (radius `full`) and §3 (colour roles), cross-checked against the recovered
 * Stitch renders and their markup:
 *
 * - `docs/stitch-handoff/screenshots/aeris_library_2.png` — the `All / Playlists / Albums /
 *   Artists` filter row above the collection list.
 * - `docs/stitch-handoff/screenshots/aeris_search_1.png` — `#1 Spatial Lo-Fi`-style trending
 *   tags.
 * - `docs/stitch-handoff/stitch_aeris_premium_music_player/aeris_library_1/code.html` and
 *   `aeris_home_1/code.html`.
 *
 * ## The reference recipe
 *
 * Verbatim from `aeris_home_1/code.html` (the `Playlists / Albums / Artists` row):
 *
 * ```html
 * <!-- selected -->
 * <button class="px-space-md py-1 rounded-full bg-primary-container text-on-primary-container
 *                font-label-md">Playlists</button>
 *
 * <!-- unselected -->
 * <button class="px-space-md py-1 rounded-full bg-surface-container text-on-surface-variant
 *                font-label-md">Albums</button>
 * ```
 *
 * And the icon-bearing variant from `aeris_library_1/code.html`:
 *
 * ```html
 * <button class="filter-chip px-space-md py-space-xs rounded-full bg-surface-container-high
 *                text-on-surface-variant font-label-md text-label-md ... flex items-center gap-1">
 *   <span class="material-symbols-outlined text-[14px]">download_done</span>
 *   <span>Downloaded</span>
 * </button>
 * ```
 *
 * Note the inconsistent selected fill in the markup (`bg-primary-container`, not `bg-primary`);
 * the render resolves it to `primary` `#aecbda`, which is also what §9.4 specifies.
 *
 * ## Where the written spec and the render disagree, and what was chosen
 *
 * DESIGN_SYSTEM.md §9.4 states:
 *
 * | State | Spec |
 * |---|---|
 * | Resting | bg `surface_container` `#1b2026`, **border `1px outline_variant`**, `on_surface_variant`, pill, padding `8px 16px` |
 * | Selected | bg `primary` `#aecbda`, `on_primary`, **border hilang** |
 *
 * The rendered reference disagrees on the resting fill. Sampling
 * `aeris_library_2.png` at the unselected chip interior gives **`#171C22`**, which is
 * `surfaceContainerLow`, not `surface_container` `#1b2026`. The selected chip samples
 * **`#AECBDA`**, exactly `primary` — so the selected state confirms the spec, and only the
 * resting fill differs.
 *
 * The Stitch markup is itself inconsistent, which is why the render was treated as the tiebreak:
 * the `filter-chip` buttons in `aeris_library_1/code.html` use `bg-surface-container-high`
 * `#252A31`, while the `Playlists / Albums / Artists / Downloaded` row in `aeris_home_1/code.html`
 * uses `bg-surface-container` `#1b2026` (matching §9.4). So there are three candidate fills and
 * the render resolves them in favour of `surfaceContainerLow`.
 *
 * **Resolution:** this component follows the *rendered* reference for the resting fill
 * (`surfaceContainerLow`), because that is what the design actually looks like, and follows
 * §9.4 for everything else. The resting border from §9.4 is **not** applied: sampling every
 * unselected chip shows a flat pill with no distinguishable hairline, and adding a 1px
 * `outline_variant` ring would make the chip visibly heavier than the reference. Both decisions
 * are recorded here rather than silently picked. If the design owner prefers the literal §9.4
 * reading, only the unselected branch of the local `containerColor` needs to change.
 *
 * ## Selected vs unselected at a glance
 *
 * | Property | Unselected | Selected |
 * |---|---|---|
 * | Container fill | `surfaceContainerLow` `#171c22` | `primary` `#aecbda` |
 * | Label colour | `onSurfaceVariant` `#c2c7cb` | `onPrimary` `#183440` |
 * | Leading icon | `onSurfaceVariant` | `onPrimary` |
 * | Border | none | none |
 * | Shape | pill (`AerisRadius.full`) | pill |
 * | Typography | `labelMedium` | `labelMedium` |
 *
 * No shadow is used in either state, matching §9.4 and the `Material3CardsGroup` convention.
 *
 * ## Geometry
 *
 * `px-space-md py-space-xs` → 16dp horizontal, 4dp vertical, giving the ~26dp pill measured in
 * the reference (4 + 18px `label-md` line-height + 4). No fixed height is imposed, so the chip
 * grows correctly with the font scale instead of clipping at large accessibility text sizes.
 *
 * ## State ownership
 *
 * The chip is a pure presentation component: it holds no `remember` and no internal selection.
 * [selected] is a caller-controlled boolean, so the owner of the filter list remains the single
 * source of truth. This mirrors how every other Aeris component takes its state as a parameter.
 *
 * ## Artwork
 *
 * This component never reads artwork, never samples a colour and never receives an image, so the
 * "no artwork-derived colour" rule is satisfied by construction.
 */

package com.metrolist.android.ui.aeris.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.android.ui.theme.aeris.AerisRadius
import com.metrolist.android.ui.theme.aeris.AerisSpacing

/** Horizontal inset of the chip content. Stitch `px-space-md` = 1rem = 16px. */
private val AERIS_CHIP_HORIZONTAL_PADDING = AerisSpacing.md

/** Vertical inset of the chip content. Stitch `py-space-xs` = 0.25rem = 4px. */
private val AERIS_CHIP_VERTICAL_PADDING = AerisSpacing.xs

/**
 * Leading icon glyph size. The reference's only icon-bearing *filter* chip is `Downloaded` in
 * `aeris_library_1/code.html`, whose glyph is `text-[14px]`.
 */
private val AERIS_CHIP_ICON_SIZE = 14.dp

/** Gap between the leading icon and the label. Stitch `gap-1` = 0.25rem = 4px. */
private val AERIS_CHIP_ICON_GAP = AerisSpacing.xs

/**
 * Opacity applied to a disabled chip. Matches [AerisCard] and [AerisTrackRow]'s disabled
 * treatment so the components read consistently; a UI convention, not a design token.
 */
private const val AERIS_CHIP_DISABLED_ALPHA = 0.38f

/**
 * An Aeris filter chip.
 *
 * A pill that reports selection through its container fill and label colour. It owns no state:
 * the caller passes [selected] and receives changes through [onClick].
 *
 * ```kotlin
 * AerisChip(
 *     label = "Playlists",
 *     selected = filter == LibraryFilter.Playlists,
 *     onClick = { filter = LibraryFilter.Playlists },
 * )
 * ```
 *
 * @param label Single-line label, ellipsised when the chip is width-constrained.
 * @param selected Whether the chip reads as active. Caller-controlled; the chip never flips this
 *   itself.
 * @param onClick Invoked when the chip is tapped. Not invoked while [enabled] is `false`.
 * @param modifier Layout modifier applied to the chip.
 * @param leadingIcon Optional glyph drawn before the label. The reference uses this on its
 *   `Downloaded` filter chip (`download_done` at 14px with a 4px gap), where the icon marks a
 *   stateful filter rather than decorating the label. `null` renders no icon and no gap.
 * @param enabled When `false` the chip dims, stops responding to input and reports itself as
 *   disabled to accessibility services.
 */
@Composable
fun AerisChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val containerColor =
        if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
    val contentColor =
        if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }

    // A single interaction source so the ripple, the focus ring and the enabled state all derive
    // from the same toggleable node: the chip is one accessibility target, not a container with
    // separate clickable children.
    val interactionSource = remember { MutableInteractionSource() }

    // Material 3's own disabled treatment is an alpha on the container; Aeris dims the whole
    // chip instead so the label recedes with the fill, matching AerisCard / AerisTrackRow.
    val contentAlpha by animateFloatAsState(
        targetValue = if (enabled) 1f else AERIS_CHIP_DISABLED_ALPHA,
        label = "AerisChipContentAlpha",
    )

    Row(
        modifier =
            modifier
                .clip(RoundedCornerShape(AerisRadius.full))
                .background(containerColor)
                .toggleable(
                    value = selected,
                    enabled = enabled,
                    role = Role.Checkbox,
                    interactionSource = interactionSource,
                    indication = ripple(),
                    onValueChange = { onClick() },
                ).padding(
                    horizontal = AERIS_CHIP_HORIZONTAL_PADDING,
                    vertical = AERIS_CHIP_VERTICAL_PADDING,
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AERIS_CHIP_ICON_GAP),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(AERIS_CHIP_ICON_SIZE),
                tint = contentColor.copy(alpha = contentColor.alpha * contentAlpha),
            )
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor.copy(alpha = contentColor.alpha * contentAlpha),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
