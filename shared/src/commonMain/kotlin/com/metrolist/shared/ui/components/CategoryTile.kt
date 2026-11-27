/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Category tile used by the browse grids on the search screen.
 *
 * ## Why this tile carries colour instead of artwork
 *
 * YouTube Music's `FEmusic_moods_and_genres` page is the only source for the "Moods & moments"
 * and "Genres" grids, and it returns no artwork for the entries. The WEB_REMIX payload carries
 * exactly one visual per entry:
 *
 * ```json
 * {"musicNavigationButtonRenderer": {
 *   "buttonText": {"runs": [{"text": "Chill"}]},
 *   "solid": {"leftStripeColor": 4288988671},
 *   "clickCommand": {"browseEndpoint": {"browseId": "FEmusic_moods_and_genres_category", ...}}}}
 * ```
 *
 * The Android and iOS clients send the same packed ARGB value as `accentColor`. There is no
 * `thumbnail` key anywhere in the response, so the tile renders that accent colour as its own
 * material instead of inventing artwork: a colour wash, a top-edge highlight and a hairline rim,
 * which is what the reference design's cover art does visually anyway (a tinted tile behind the
 * label).
 *
 * ## Why this is not a Haze material
 *
 * The search screen puts a `hazeSource` on the scrollable content column so the floating search
 * bar can refract it. These tiles live *inside* that column, and Haze deliberately excludes a
 * source that is an ancestor of the effect: an effect may only sample sources drawn behind it, and
 * an ancestor is not behind itself. A `hazeGlass` modifier here would therefore resolve zero
 * input and paint only its own wash — the same pixels this composable draws, at the cost of a
 * render pass per tile. So the tile paints the material directly.
 */

package com.metrolist.shared.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Corner radius of a category tile, matching the Aeris `sm` step used by chips and thumbnails. */
private val CategoryTileShape = RoundedCornerShape(18.dp)

/** Minimum tile height. The reference grid tiles are roughly 2.4:1 on a phone. */
private val CategoryTileMinHeight = 84.dp

/**
 * A tinted tile for a browse category.
 *
 * @param title Category label, ellipsised to two lines so long genre names still read.
 * @param accentColor Packed ARGB accent supplied by YouTube, or `null` to fall back to the
 *   theme's container tint.
 * @param onClick Invoked when the tile is activated.
 * @param modifier Layout modifier applied to the tile.
 */
@Composable
fun CategoryTile(
    title: String,
    accentColor: Long?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Read the theme fallback outside `remember`: `MaterialTheme.colorScheme` is a composable
    // read, and the fallback still has to change when the theme does.
    val fallbackAccent = MaterialTheme.colorScheme.surfaceContainerHigh
    val accent = remember(accentColor, fallbackAccent) { accentColor?.let { Color(it.toInt()) } ?: fallbackAccent }

    // The accent is a hue, not a surface. Keep it as a low-alpha wash so the label stays readable
    // on light and dark accents alike, and let a lighter band at the top suggest a glass edge.
    val wash =
        remember(accent) {
            Brush.verticalGradient(
                listOf(
                    accent.copy(alpha = 0.42f),
                    accent.copy(alpha = 0.24f),
                ),
            )
        }
    val rim = remember(accent) { accent.copy(alpha = 0.28f) }

    Box(
        modifier =
            modifier
                .heightIn(min = CategoryTileMinHeight)
                .clip(CategoryTileShape)
                .background(wash)
                .border(1.dp, rim, CategoryTileShape)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
