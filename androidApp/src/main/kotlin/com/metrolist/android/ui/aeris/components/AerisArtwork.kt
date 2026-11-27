/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Artwork component for the Aeris design system ("Midnight Slate").
 *
 * Source of truth: `docs/stitch-handoff/DESIGN_SYSTEM.md` §6 (radius) and §9.
 *
 * Album artwork is displayed as an image and nothing else. This component deliberately does
 * not extract colours from the artwork, does not blur it, does not place a gradient, scrim,
 * play overlay or badge on it, and never feeds a colour back into the theme or the page
 * background. Those behaviours do exist elsewhere in Metrolist (see
 * `PlayerColorExtractor`, `rememberArtworkSeedColor`, `BlurredArtworkBackground`) and are
 * intentionally not used here.
 *
 * ## Image loading
 *
 * The image itself is loaded by Metrolist's existing multiplatform `AsyncImage`
 * (`com.metrolist.shared.ui.components.images.AsyncImage`, an `expect`/`actual` pair backed by
 * Coil 3). There is no new loader, cache or dependency: this component only wraps that call
 * with the Aeris radius and an explicit "artwork is passive" contract.
 *
 * ## Input type
 *
 * Metrolist passes artwork around as a plain `String?` URL, never as a typed artwork object:
 * `YTItem.thumbnail` (`Models.kt:13`) is `String?` for every item subtype, and
 * `SongItem.previewThumbnailUrl` (`Models.kt:445`) resolves a song-specific URL. Every existing
 * artwork composable — `PlaylistCoverImage`, `HomeComponents.SectionTitle`,
 * `YTItemCards.SongListItem` — therefore takes `url: String?`. This component follows that
 * convention instead of inventing a parameter type the API does not produce.
 */

package com.metrolist.android.ui.aeris.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.android.ui.theme.aeris.AerisComponentShapes
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons

/** Edge length of the fallback glyph drawn when no URL is supplied. */
private val AerisArtworkFallbackIconSize: Dp = 20.dp

/**
 * An Aeris artwork image.
 *
 * Renders `url` as a plain image inside [shape], cropped by default. When [url] is `null` or
 * blank the component draws a tonal placeholder of the same size instead of attempting a load,
 * which is the same "empty vs failed" split `PlaylistCoverImage` uses.
 *
 * The artwork is decorative by contract: pass `contentDescription = null` when an adjacent
 * title already names the item, which is what every Metrolist list row does. Supply a real
 * description only when the image is the sole carrier of the meaning.
 *
 * This composable is stateless and side-effect free. It owns no player, no navigation and no
 * menu; [modifier] is the caller's layout, and it must include a size because the component
 * fills its constraints rather than imposing dimensions.
 *
 * @param url Artwork URL, typically `YTItem.thumbnail` (`Models.kt:13`) or
 *   `SongItem.previewThumbnailUrl` (`Models.kt:445`). `null` renders the empty placeholder.
 * @param contentDescription Accessibility label, or `null` for decorative artwork.
 * @param modifier Layout modifier applied to the image container. Should supply a size.
 * @param shape Clip shape. Defaults to [AerisComponentShapes.ThumbnailSmall] (8dp), the token
 *   DESIGN_SYSTEM.md §9.5 assigns to track thumbnails.
 * @param contentScale Scale of the image inside [shape]. Defaults to [ContentScale.Crop],
 *   matching every existing Metrolist artwork call site.
 * @param alignment Alignment used by [contentScale].
 * @param previewUrl Optional low-resolution placeholder URL, forwarded to `AsyncImage` so a
 *   cached preview can stand in while the full image decodes.
 * @param placeholderIcon Glyph of the empty placeholder. Defaults to the library glyph.
 * @param solidPlaceholder When `true` the placeholder is a light `inverseSurface` tile with an
 *   `inverseOnSurface` glyph, the monochrome pairing the profile uses for its primary tile.
 * @param iconSize Glyph size inside the placeholder.
 */
@Composable
fun AerisArtwork(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = AerisComponentShapes.ThumbnailSmall,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
    previewUrl: String? = null,
    placeholderIcon: ImageVector = MetrolistIcons.Outlined.LibraryMusic,
    solidPlaceholder: Boolean = false,
    iconSize: Dp = AerisArtworkFallbackIconSize,
) {
    if (url.isNullOrBlank()) {
        AerisArtworkPlaceholder(
            modifier = modifier,
            shape = shape,
            icon = placeholderIcon,
            solid = solidPlaceholder,
            iconSize = iconSize,
        )
        return
    }

    AsyncImage(
        url = url,
        contentDescription = contentDescription,
        modifier = modifier.clip(shape),
        contentScale = contentScale,
        alignment = alignment,
        previewUrl = previewUrl,
    )
}

/**
 * Convenience overload for a fixed square artwork thumbnail.
 *
 * Artwork in track rows, section headers and the mini player is square, so this overload saves
 * every call site from repeating `Modifier.size(...)`. It sets no colour and no overlay — the
 * image path is identical to [AerisArtwork].
 *
 * @param size Edge length of the square.
 * @see AerisArtwork
 */
@Composable
fun AerisArtwork(
    url: String?,
    contentDescription: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    shape: Shape = AerisComponentShapes.ThumbnailSmall,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
    previewUrl: String? = null,
) {
    AerisArtwork(
        url = url,
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        shape = shape,
        contentScale = contentScale,
        alignment = alignment,
        previewUrl = previewUrl,
    )
}

/**
 * The empty-state artwork slot.
 *
 * Used when no URL is known at all — a local playlist with no cover, an artist with no image.
 * It paints [MaterialTheme.colorScheme] `secondaryContainer` and a muted music-note glyph, so
 * the slot reads as "no artwork yet" rather than as a failed load. A *failed* load is a
 * different state and is left to `AsyncImage`, which keeps Metrolist's own error behaviour
 * (including its cached-preview fallback) rather than duplicating it here.
 *
 * The placeholder carries no semantics: it is decoration behind a title that is already
 * announced by the surrounding row.
 */
@Composable
private fun AerisArtworkPlaceholder(
    modifier: Modifier = Modifier,
    shape: Shape = AerisComponentShapes.ThumbnailSmall,
    icon: ImageVector = MetrolistIcons.Outlined.LibraryMusic,
    solid: Boolean = false,
    iconSize: Dp = AerisArtworkFallbackIconSize,
) {
    Box(
        modifier =
            modifier
                .clip(shape)
                .background(
                    if (solid) {
                        MaterialTheme.colorScheme.inverseSurface
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(iconSize),
            tint =
                if (solid) {
                    MaterialTheme.colorScheme.inverseOnSurface
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                },
        )
    }
}
