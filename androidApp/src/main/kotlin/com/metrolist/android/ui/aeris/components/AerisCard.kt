/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Album / playlist card component for the Aeris design system ("Midnight Slate").
 *
 * Source of truth: `docs/stitch-handoff/DESIGN_SYSTEM.md` §3.1 (surface tokens), §3.3
 * (`secondary` accent), §3.6 (text roles), §4 (typography), §5 (spacing), §6 (radius) and §7
 * (elevation L1 recipe), plus the recovered Stitch reference renders
 * `docs/stitch-handoff/screenshots/aeris_home_1.png` and `aeris_home_2.png` and their source
 * markup `docs/stitch-handoff/stitch_aeris_premium_music_player/aeris_home_1/code.html`.
 *
 * ## What the Stitch source markup actually specifies
 *
 * The recovered `code.html` contains the authoritative Tailwind recipe for the "Made For You"
 * album card, which this component reproduces:
 *
 * ```html
 * <div class="track-card flex flex-col w-44 shrink-0 bg-surface-container rounded-lg
 *             p-space-sm shadow-md ...">
 *   <div class="w-full aspect-square rounded-DEFAULT overflow-hidden bg-surface-container-highest">
 *     <img class="w-full h-full object-cover" .../>
 *     <div class="absolute bottom-2 left-2 px-2 py-0.5 rounded-full bg-surface-dim/80 ...">
 *       <span class="font-label-sm text-label-sm text-secondary">AERIS Mix</span>
 *     </div>
 *   </div>
 *   <div class="flex flex-col mt-space-sm">
 *     <h4 class="font-title-md text-title-md text-on-surface truncate">Daily Focus Chill</h4>
 *     <span class="font-body-sm text-body-sm text-on-surface-variant mt-0.5 truncate">…</span>
 *     <span class="font-label-sm text-label-sm text-secondary mt-space-xs">Curated by AERIS</span>
 *   </div>
 * </div>
 * ```
 *
 * Mapped onto the documented tokens:
 *
 * - Card surface `bg-surface-container` → `surfaceContainer` `#1b2026` (L1), DESIGN_SYSTEM §3.1.
 * - Card radius `rounded-lg` = 2rem = 32px → `AerisComponentShapes.Card` (`AerisRadius.lg`).
 * - Card inset `p-space-sm` = 0.5rem = 8px → [AerisSpacing.sm]. The artwork is **inset**; it
 *   does not bleed to the card edge.
 * - Artwork `aspect-square` → `artworkAspectRatio = 1f`.
 * - Artwork radius `rounded-DEFAULT` = 1rem = 16px → `AerisComponentShapes.CardArtwork`
 *   (`AerisRadius.cardArtwork`). Deliberately tighter than the card's 32px so the artwork corner
 *   reads as nested inside the card rather than concentric with it.
 * - Artwork → text gap `mt-space-sm` = 8px → [AerisSpacing.sm].
 * - Title → subtitle gap `mt-0.5` = 2px → [AerisSpacing.xs] (4dp), the smallest documented step.
 * - Subtitle → trailing gap `mt-space-xs` = 4px → [AerisSpacing.xs].
 * - Title `font-title-md` 16/500 `text-on-surface` → `titleMedium` + `onSurface`.
 * - Subtitle `font-body-sm` `text-on-surface-variant` → `bodySmall` + `onSurfaceVariant`.
 * - Trailing `font-label-sm` `text-secondary` → `labelSmall` + `secondary` `#b8cace`.
 * - Title `truncate` = a single ellipsised line → `titleMaxLines = 1`.
 * - Overlay pill `absolute bottom-2 left-2 rounded-full bg-surface-dim/80` → [badge] slot,
 *   rendered bottom-start over the artwork inside a pill.
 *
 * ## Elevation
 *
 * Stitch draws the card with `shadow-md` and no border. `DESIGN_SYSTEM.md` §7 mandates the
 * opposite: "Aeris builds depth from tonal stepping plus a hairline border, not from drop
 * shadows." The card follows the first half of that rule and drops the second: it paints a tonal
 * `surfaceContainer` fill and adds **no** drop shadow and **no** rim. The fill alone separates the
 * card from the page, which is what the monochrome collection asks for.
 *
 * ## Remaining approximation
 *
 * - **Overlay pill background.** Stitch uses `bg-surface-dim/80` with a backdrop blur. The
 *   nearest documented surface is `surfaceContainerHighest`; blur is not applied, because the
 *   design system's elevation recipe is blur-free and this card must not soften artwork.
 *
 * ## Artwork contract
 *
 * Artwork is rendered by [AerisArtwork], which draws the real image and nothing else. This card
 * does not sample colours out of the artwork, does not blur it as a background, does not lay a
 * gradient or scrim over it, and never derives a surface colour from it. Metrolist does have
 * those behaviours (`PlayerColorExtractor`, `rememberArtworkSeedColor`,
 * `BlurredArtworkBackground`) and they are deliberately not used here.
 *
 * ## Scope boundary
 *
 * This is a presentation component. It owns no player, no repository, no database, no
 * navigation and no menu. Every interaction is a callback.
 *
 * Deliberately not implemented in this phase:
 *
 * - **Album carousel variant** ("Popular Albums"): `w-60` card, inset `w-48 h-48` artwork, a
 *   vinyl disc behind the sleeve, a `96kHz` pill on the artwork and a `body-md` subtitle. That
 *   is a distinct layout and is out of scope here.
 * - **Library list row** (`AerisLibraryRow`): horizontal `w-14 h-14` artwork with text to the
 *   right. Separate component, not built yet.
 * - **"Hi-Res Audio Master" trailing icon.** Stitch pairs the trailing label with a
 *   `graphic_eq` icon; only the text is rendered. Pass it through [badge] as a pill instead if
 *   the icon treatment is needed.
 * - **Like / download badges.** Those read `SongLikeState` and `LocalDownloadedSongIds`; that is
 *   state, not presentation.
 * - **Skeleton / shimmer loading.** No documented loading treatment for cards.
 */

package com.metrolist.android.ui.aeris.components

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.metrolist.android.ui.theme.aeris.AerisComponentShapes
import com.metrolist.android.ui.theme.aeris.AerisSpacing

/**
 * Default number of lines for the card title. Stitch marks the title `truncate`, i.e. exactly
 * one ellipsised line, so an overlong album name never grows the card.
 */
private const val AERIS_CARD_TITLE_MAX_LINES = 1

/** Default number of lines for the card subtitle. Stitch also marks it `truncate`. */
private const val AERIS_CARD_SUBTITLE_MAX_LINES = 1

/**
 * Opacity applied to a disabled card. Matches [AerisTrackRow]'s disabled treatment so the two
 * components read consistently; the value itself is a UI convention, not a design token.
 */
private const val AERIS_CARD_DISABLED_ALPHA = 0.38f

/**
 * Padding between the artwork and the card edge, and between the artwork and the text block.
 * Stitch uses `p-space-sm` on the card and `mt-space-sm` above the text — both 8px.
 */
private val AERIS_CARD_INSET = AerisSpacing.sm

/**
 * Inset of the overlay [badge] from the artwork's bottom-start corner. Stitch uses `bottom-2
 * left-2` = 0.5rem = 8px.
 */
private val AERIS_CARD_BADGE_INSET = AerisSpacing.sm

/**
 * An Aeris content card for an album or playlist, matching the Stitch "Made For You" recipe.
 *
 * Renders [artworkUrl] as a real image inset inside the L1 card surface, with an optional
 * overlay [badge] and an optional [title] / [subtitle] / [trailingText] block below it. Every
 * colour comes from a theme token and every distance from [AerisSpacing]; no literal design
 * value appears in the body.
 *
 * When [onClick] is `null` the card is inert and installs no clickable modifier at all, so an
 * informational card does not claim an interaction it cannot service.
 *
 * @param artworkUrl Artwork URL, typically `YTItem.thumbnail` (`Models.kt:13`) or
 *   `SongItem.previewThumbnailUrl` (`Models.kt:445`). `null` renders the token-based
 *   placeholder from [AerisArtwork].
 * @param contentDescription Accessibility label for the artwork. Pass `null` when [title]
 *   already names the item, which is the decorative-artwork convention every Metrolist row uses.
 * @param onClick Invoked when the card is tapped. `null` makes the card non-interactive.
 * @param modifier Layout modifier applied to the card root. Supply a width here; the card fills
 *   the width it is given and derives its height from [artworkAspectRatio] plus any text.
 * @param title Optional card title, e.g. an album or playlist name. Rendered with the `title-md`
 *   scale per DESIGN_SYSTEM.md §4 ("judul card"). `null` renders no title line.
 * @param subtitle Optional second line, e.g. the artist name. Rendered with `body-sm` in
 *   `onSurfaceVariant` per §3.6. `null` renders no subtitle line.
 * @param trailingText Optional short trailing label, e.g. a year or track count. Rendered with
 *   `label-sm` in the `secondary` accent per §3.3, matching Stitch. `null` renders nothing.
 * @param badge Optional overlay content pinned to the artwork's bottom-start corner, e.g. an
 *   "AERIS Mix" or "96kHz" pill. The slot is only composed when non-null, so a card without a
 *   badge has no extra layout node, no extra draw pass and no space reserved for it.
 *   Rendered inside [AerisComponentShapes.Pill] on a `surfaceContainerHighest` backing, matching
 *   Stitch's `rounded-full bg-surface-dim/80`.
 * @param onLongClick Optional long-press handler. When `null` and [onClick] is non-null, a
 *   long-press is simply not distinguished from a press.
 * @param enabled When `false` the card dims and stops accepting input.
 * @param shape Clip and border shape of the card. Defaults to [AerisComponentShapes.Card]
 *   (token `lg`, 32dp), the radius Stitch assigns via `rounded-lg`.
 * @param artworkShape Clip shape of the artwork inside the card. Defaults to
 *   [AerisComponentShapes.CardArtwork] (`AerisRadius.cardArtwork`, 16dp), tighter than the card
 *   radius as Stitch's `rounded-DEFAULT` requires.
 * @param artworkAspectRatio Width-to-height ratio of the artwork slot. Defaults to `1f`
 *   (square), matching Stitch's `aspect-square`.
 * @param contentPadding Padding between the card edge and its artwork and text. Defaults to
 *   [AerisSpacing.sm] (8dp), matching Stitch's `p-space-sm`; the artwork is inset, not bled.
 * @param titleMaxLines Maximum lines for [title]. Defaults to 1, matching Stitch's `truncate`.
 * @param subtitleMaxLines Maximum lines for [subtitle].
 * @param previewUrl Optional low-resolution placeholder URL forwarded to [AerisArtwork].
 */
@Composable
fun AerisCard(
    artworkUrl: String?,
    contentDescription: String?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    trailingText: String? = null,
    badge: (@Composable () -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    shape: Shape = AerisComponentShapes.Card,
    artworkShape: Shape = AerisComponentShapes.CardArtwork,
    artworkAspectRatio: Float = 1f,
    contentPadding: PaddingValues = PaddingValues(AERIS_CARD_INSET),
    titleMaxLines: Int = AERIS_CARD_TITLE_MAX_LINES,
    subtitleMaxLines: Int = AERIS_CARD_SUBTITLE_MAX_LINES,
    previewUrl: String? = null,
    artwork: (@Composable (Modifier) -> Unit)? = null,
) {
    // The card is only clickable when it has something to do. An inert card stays a plain Column
    // so it never claims a role or a ripple it cannot honour. Capturing the callback in a local
    // keeps the smart cast non-null inside the branch below without a redundant safe call.
    val clickAction = onClick

    Column(
        modifier =
            modifier
                .clip(shape)
                // Opaque tonal step, no rim: the card is separated from the page by its fill
                // alone. Liquid glass is reserved for the mini player, and the fill comes from the
                // scheme so a screen that publishes its own (the monochrome collection) controls
                // the tonal step.
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .alpha(if (enabled) 1f else AERIS_CARD_DISABLED_ALPHA)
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
                ).padding(contentPadding),
    ) {
        // The artwork and the badge share a Box so the badge can be pinned over the image. When
        // `badge` is null nothing extra is emitted: no container, no spacer, no reserved space.
        Box {
            val artworkModifier = Modifier.fillMaxWidth().aspectRatio(artworkAspectRatio)
            if (artwork == null) {
                AerisArtwork(
                    url = artworkUrl,
                    contentDescription = contentDescription,
                    modifier = artworkModifier,
                    shape = artworkShape,
                    previewUrl = previewUrl,
                )
            } else {
                artwork(artworkModifier.clip(artworkShape))
            }

            if (badge != null) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(AERIS_CARD_BADGE_INSET)
                            .clip(AerisComponentShapes.Pill)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .padding(
                                horizontal = AerisSpacing.sm,
                                vertical = AerisSpacing.xs,
                            ),
                ) {
                    badge()
                }
            }
        }

        val hasTitle = !title.isNullOrBlank()
        val hasSubtitle = !subtitle.isNullOrBlank()
        val hasTrailing = !trailingText.isNullOrBlank()

        if (hasTitle || hasSubtitle || hasTrailing) {
            Column(modifier = Modifier.padding(top = AerisSpacing.sm)) {
                if (hasTitle) {
                    Text(
                        text = title.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = titleMaxLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (hasSubtitle) {
                    Spacer(Modifier.height(AerisSpacing.xs))
                    Text(
                        text = subtitle.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = subtitleMaxLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (hasTrailing) {
                    Spacer(Modifier.height(AerisSpacing.xs))
                    Text(
                        text = trailingText.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
