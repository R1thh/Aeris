/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Library collection row for the Aeris design system ("Midnight Slate").
 *
 * Source of truth: the recovered Stitch reference render
 * `docs/stitch-handoff/screenshots/aeris_library_1.png` and
 * `docs/stitch-handoff/screenshots/aeris_library_2.png`, plus their source markup
 * `docs/stitch-handoff/stitch_aeris_premium_music_player/aeris_library_1/code.html`, and
 * DESIGN_SYSTEM.md §3.1 (surface), §3.6 (text roles), §4 (typography), §5 (spacing), §6 (radius).
 *
 * ## The reference recipe
 *
 * Every collection row in the Stitch Library screen uses the same markup:
 *
 * ```html
 * <div class="library-item group flex items-center justify-between gap-space-md
 *             p-space-sm rounded-DEFAULT bg-surface-container
 *             hover:bg-surface-container-high/80 active:scale-[0.98] cursor-pointer">
 *   <div class="flex items-center gap-space-md min-w-0 flex-1">
 *     <div class="relative w-14 h-14 rounded-DEFAULT overflow-hidden bg-surface-variant shrink-0">
 *       <img class="w-full h-full object-cover" ... />
 *     </div>
 *     <div class="flex flex-col min-w-0 truncate">
 *       <span class="font-title-md text-title-md text-on-surface truncate">Deep Resonance</span>
 *       <span class="font-body-sm text-body-sm text-on-surface-variant truncate">
 *         Playlist • Curated by You • 38 tracks</span>
 *     </div>
 *   </div>
 *   <button aria-label="Options" class="w-11 h-11 flex items-center justify-center
 *           text-on-surface-variant shrink-0">
 *     <span class="material-symbols-outlined text-[20px]">more_vert</span>
 *   </button>
 * </div>
 * ```
 *
 * Mapped onto the documented tokens:
 *
 * | Reference | Value | Aeris token |
 * |---|---|---|
 * | `w-14 h-14` artwork | 3.5rem = 56px | [AERIS_LIBRARY_ROW_ARTWORK_SIZE] |
 * | `rounded-DEFAULT` artwork | 1rem = 16px | `AerisComponentShapes.CardArtwork` |
 * | `rounded-DEFAULT` row | 1rem = 16px | `AerisComponentShapes.CardArtwork` |
 * | `p-space-sm` row padding | 0.5rem = 8px | `AerisSpacing.sm` |
 * | `gap-space-md` artwork→text | 1rem = 16px | `AerisSpacing.md` |
 * | `w-11 h-11` menu button | 2.75rem = 44px | `AerisIconButton`'s 44dp touch target |
 * | `bg-surface-container` | `#1b2026` | `surfaceContainer` (L1) |
 * | `text-on-surface` title | `#dee3eb` | `onSurface` |
 * | `text-on-surface-variant` subtitle | `#c2c7cb` | `onSurfaceVariant` |
 * | `font-title-md` title | 16/500 | `titleMedium` |
 * | `font-body-sm` subtitle | — | `bodySmall` |
 *
 * ## Why this is a separate component and not `AerisCard`
 *
 * The Library row is a *horizontal* layout: a fixed 56dp thumbnail on the left with a flexible
 * text column beside it. `AerisCard` is a *vertical* layout with full-width artwork above the
 * text. They also differ in radius: a row is 16dp (`rounded-DEFAULT`) while a card is 32dp
 * (`rounded-lg`). Folding both into one component would mean a `layout: Boolean` switch and two
 * disjoint parameter sets, so the row is its own component and `AerisCard` is left untouched.
 *
 * ## Depth
 *
 * The reference row has no drop shadow: depth is carried by the `surfaceContainer` fill alone.
 * DESIGN_SYSTEM.md §7's L1 recipe pairs that fill with a 1dp `outline_variant` border at 40%; the
 * collection screen drops that rim so the row reads through tone alone. No `shadow`, no elevation,
 * no blur.
 *
 * ## Artwork contract
 *
 * Artwork is drawn by [AerisArtwork], which renders the real image and nothing else. This row
 * does not sample colours out of the artwork, does not use it as a background, does not tint any
 * control from it, and does not overlay a gradient or scrim. Metrolist does have those behaviours
 * (`PlayerColorExtractor`, `rememberArtworkSeedColor`, `BlurredArtworkBackground`) and they are
 * deliberately not used.
 *
 * ## Scope boundary
 *
 * Presentation only. No player, repository, database, navigation or menu is owned here;
 * [onMenuClick] is a callback the call site wires to whatever menu it already has. Deliberately
 * not implemented:
 *
 * - **Download badge** on the artwork (`absolute bottom-1 right-1 ... >download<` in the
 *   reference). That reflects download state, which is not presentation; a call site that needs
 *   it can pass its own indicator through [badge].
 * - **`active:scale-[0.98]` press animation.** Material 3's ripple already signals the press;
 *   adding a scale animation would be a behavioural addition this phase was not asked for.
 * - **`hover:` colours.** Touch-first; Compose hover states on Android are not part of the
 *   reference target.
 * - **Pinned / offline pill** shown on the "Liked Songs" special row. That row is a different
 *   treatment and out of scope.
 */

package com.metrolist.android.ui.aeris.components

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.android.ui.theme.aeris.AerisComponentShapes
import com.metrolist.android.ui.theme.aeris.AerisSpacing
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.stringResource

/**
 * Edge length of the row's square artwork. Stitch `w-14 h-14` = 3.5rem = 56px.
 *
 * Stitch's spacing scale has no 56px step, so this is a component dimension rather than a
 * spacing token — the same approach [AerisMiniPlayer] takes for its 64dp container.
 */
private val AERIS_LIBRARY_ROW_ARTWORK_SIZE: Dp = 56.dp

/**
 * Gap between the artwork and the text column. Stitch `gap-space-md` = 1rem = 16px.
 */
private val AERIS_LIBRARY_ROW_CONTENT_GAP = AerisSpacing.md

/**
 * Vertical gap between the title and the subtitle.
 *
 * The reference stacks the two lines with no explicit margin class, so they sit on the natural
 * line-height. [AerisSpacing.xs] (4dp) approximates the rendered rhythm without inventing a
 * value outside the documented scale.
 */
private val AERIS_LIBRARY_ROW_TEXT_GAP = AerisSpacing.xs

/**
 * A Library collection row: artwork, title, optional subtitle and an optional overflow menu.
 *
 * Renders a horizontal row inside the L1 surface, matching the Stitch Library reference. Every
 * colour comes from a theme token and every distance from [AerisSpacing]; no literal colour
 * appears in the body.
 *
 * The row is only clickable when [onClick] is non-null, so an informational row never claims a
 * role or a ripple it cannot service. The menu button is only composed when [onMenuClick] is
 * non-null, so a row without a menu reserves no trailing space.
 *
 * @param artworkUrl Artwork URL, typically `YTItem.thumbnail`. `null` renders the token-based
 *   placeholder from [AerisArtwork].
 * @param title Primary line, e.g. a playlist or album name. Required; rendered `title-md` in
 *   `onSurface`, single line with ellipsis.
 * @param onClick Invoked when the row is tapped. `null` makes the row non-interactive.
 * @param modifier Layout modifier applied to the row root.
 * @param subtitle Optional secondary line, e.g. `Playlist • Curated by You • 38 tracks`.
 *   Rendered `body-sm` in `onSurfaceVariant`, single line with ellipsis. `null` renders no
 *   subtitle line.
 * @param artworkContentDescription Accessibility label for the artwork. Pass `null` when
 *   [title] already names the item, which is the decorative-artwork convention every Metrolist
 *   row uses.
 * @param onMenuClick Optional overflow-menu callback, invoked by the trailing
 *   [AerisIconButton]. `null` hides the button entirely.
 * @param onLongClick Optional long-press handler. When `null` and [onClick] is non-null, a
 *   long-press is not distinguished from a press.
 * @param menuContentDescription Accessibility label for the overflow button. Defaults to the
 *   existing `more_options` string, which is what every other Metrolist row uses.
 * @param badge Optional overlay pinned to the artwork's bottom-end corner, for a call site that
 *   wants to show a download indicator without this component reading download state itself.
 *   `null` emits nothing.
 * @param enabled When `false` the row stops accepting input and the menu is disabled too.
 * @param shape Clip shape of the row. Defaults to
 *   [AerisComponentShapes.CardArtwork] (16dp), the reference's `rounded-DEFAULT`.
 * @param artworkShape Clip shape of the artwork. Defaults to the same 16dp token, as the
 *   reference uses `rounded-DEFAULT` for both the row and its thumbnail.
 * @param previewUrl Optional low-resolution placeholder URL forwarded to [AerisArtwork].
 */
@Composable
fun AerisLibraryRow(
    artworkUrl: String?,
    title: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    artworkContentDescription: String? = null,
    onMenuClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    menuContentDescription: String? = null,
    badge: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    shape: Shape = AerisComponentShapes.CardArtwork,
    artworkShape: Shape = AerisComponentShapes.CardArtwork,
    previewUrl: String? = null,
) {
    // Capture the callback in a local so the smart cast stays non-null inside the branch below
    // without a redundant safe call, matching AerisCard.
    val clickAction = onClick

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                // Opaque tonal step, no rim: the row is separated from the page by its fill alone.
                // Liquid glass is reserved for the mini player, and the fill comes from the scheme
                // so a screen that publishes its own (the monochrome collection) controls it.
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .then(
                    if (clickAction != null) {
                        Modifier.combinedClickable(
                            enabled = enabled,
                            role = Role.Button,
                            onClick = clickAction,
                            onLongClick = onLongClick,
                        )
                    } else {
                        Modifier
                    },
                ).padding(AerisSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Artwork and its optional badge share a Box so the badge can be pinned over the image
        // without affecting the row's height. A null badge emits nothing at all.
        Box {
            AerisArtwork(
                url = artworkUrl,
                contentDescription = artworkContentDescription,
                size = AERIS_LIBRARY_ROW_ARTWORK_SIZE,
                shape = artworkShape,
                previewUrl = previewUrl,
            )

            if (badge != null) {
                Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                    badge()
                }
            }
        }

        Spacer(Modifier.width(AERIS_LIBRARY_ROW_CONTENT_GAP))

        // `weight(1f)` reproduces the reference's `flex-1 min-w-0`: the text column takes the
        // remaining width and is allowed to shrink so its single-line ellipsis actually trips
        // instead of pushing the menu button off the row.
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(AERIS_LIBRARY_ROW_TEXT_GAP))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (onMenuClick != null) {
            Spacer(Modifier.width(AerisSpacing.xs))
            AerisIconButton(
                icon = MetrolistIcons.Default.MoreVert,
                contentDescription = menuContentDescription ?: stringResource(Res.string.more_options),
                onClick = onMenuClick,
                enabled = enabled,
                tint = AerisIconTint.Secondary,
            )
        }
    }
}
