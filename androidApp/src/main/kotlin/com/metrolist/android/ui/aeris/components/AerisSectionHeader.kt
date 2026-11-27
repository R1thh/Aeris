/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Section header component for the Aeris design system ("Midnight Slate").
 *
 * Source of truth: `docs/stitch-handoff/DESIGN_SYSTEM.md` §4 (typography), §5 (spacing) and
 * §3.6 (on-surface / on-surface-variant text roles).
 *
 * ## Why this is not Metrolist's `SectionTitle`
 *
 * `SectionTitle` (`shared/.../ui/components/HomeComponents.kt:72`) is a Metrolist component with
 * a twelve-parameter surface — artwork, artist shapes, shuffle and play-all buttons, wide layout
 * switches — and it paints the section title with `MaterialTheme.colorScheme.primary`
 * (`HomeComponents.kt:141`). DESIGN_SYSTEM.md §3.6 assigns headings to `on_surface`, not to an
 * accent, so reusing `SectionTitle` would import the wrong colour role along with a parameter
 * surface this component does not need. `SectionTitle` is left untouched; this is a separate
 * Aeris component.
 *
 * ## Typography
 *
 * The title uses `MaterialTheme.typography.headlineMedium`, which `aerisTypography()`
 * (`AerisTypography.kt:168`) maps to the `headline-lg` scale: 24sp Plus Jakarta Sans SemiBold,
 * line height 32sp. DESIGN_SYSTEM.md §4 documents `headline-lg` as "Judul seksi utama", so the
 * token choice is a direct reading of the design system rather than a judgement call.
 *
 * The subtitle uses `bodyMd` and the trailing label uses `labelLarge` (`label-md`, 13sp Medium),
 * matching the label weight Metrolist already puts on its "see all" action.
 */

package com.metrolist.android.ui.aeris.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.android.ui.theme.aeris.AerisSpacing

/** Minimum touch target for the trailing action, matching the Material 3 / WCAG floor. */
private val AerisSectionHeaderMinTouchTarget: Dp = 48.dp

/** Glyph size of the trailing action icon, per DESIGN_SYSTEM.md §9.3 (`24px`). */
private val AerisSectionHeaderActionIconSize: Dp = 24.dp

/**
 * The most width the trailing action may claim.
 *
 * A single label is short, but the component accepts caller-supplied strings and a translated
 * label can be considerably longer. Capping the action keeps a pathological label from eating
 * the whole row and collapsing the title to a single character; the label ellipsises within the
 * cap instead.
 */
private val AerisSectionHeaderTrailingActionMaxWidth: Dp = 160.dp

/**
 * A section header: a title, an optional subtitle, and an optional trailing action.
 *
 * Used to introduce a group of content — "Recently played", "Made for you", an album's track
 * list. It draws no card, no background, no gradient, no divider and no elevation: §5 of the
 * design system states sections are separated by vertical space rather than by solid dividers,
 * so this component adds none of its own.
 *
 * ### Layout contract
 *
 * The title column takes `Modifier.weight(1f)` and the trailing action is measured first at its
 * intrinsic width. That ordering is what keeps a long title from ever overlapping the action:
 * the action always gets the width it needs, and the title is clamped to whatever remains,
 * wrapping to at most two lines and then ellipsising. A title longer than the available width
 * therefore shrinks its own box rather than pushing the action off-screen.
 *
 * ### Accessibility
 *
 * When [onActionClick] is supplied the trailing action is a real [TextButton]: it keeps the
 * Material 3 ripple, focus ring and 48dp minimum touch target, and reads [actionLabel] as its
 * own accessible name. An optional [actionIcon] is drawn with `contentDescription = null`, so
 * TalkBack announces the label once rather than also reading a glyph description.
 *
 * ### Statelessness
 *
 * The component owns no player, no navigation and no selection state. [onActionClick] is the
 * only side effect, which keeps it safe to place anywhere in the tree.
 *
 * @param title Section title. Required.
 * @param modifier Layout modifier applied to the header row.
 * @param subtitle Optional secondary line under the title, e.g. a count or a description.
 * @param actionLabel Label of the trailing action, e.g. "See all". Ignored when
 *   [onActionClick] is `null`.
 * @param onActionClick Invoked when the trailing action is pressed. When `null`, no action is
 *   rendered at all and the header is a plain title block.
 * @param actionIcon Optional icon drawn after [actionLabel], typically a chevron.
 */
@Composable
fun AerisSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    actionIcon: ImageVector? = null,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = AerisSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (onActionClick != null && actionLabel != null) {
            TextButton(
                onClick = onActionClick,
                modifier =
                    Modifier
                        .sizeIn(
                            minWidth = AerisSectionHeaderMinTouchTarget,
                            minHeight = AerisSectionHeaderMinTouchTarget,
                        ).widthIn(max = AerisSectionHeaderTrailingActionMaxWidth),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (actionIcon != null) {
                    Icon(
                        imageVector = actionIcon,
                        contentDescription = null,
                        modifier =
                            Modifier
                                .padding(start = AerisSpacing.xs)
                                .size(AerisSectionHeaderActionIconSize),
                    )
                }
            }
        }
    }
}
