/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Pieces of the "Koleksi" screen that only the library uses: the branded title bar, the pinned
 * shortcut tiles, the import card and the trailing sort pill.
 *
 * Source of truth: the Stitch library reference the user supplied. Everything is painted with the
 * Aeris tokens from `AerisSpacing` and `AerisComponentShapes`, so these components follow the same
 * surface and radius rules as the rest of the shell.
 *
 * ## Monochrome, and no glass
 *
 * The collection screen reads black, white and grey only, and liquid glass is reserved for the
 * mini player. These components therefore paint opaque tonal surfaces: the `surfaceContainer`
 * steps resolved by the monochrome scheme the screen publishes, with no rims at all — the fill is
 * what separates a control from the page.
 * Nothing here samples a backdrop, so nothing here needs `LocalAerisHaze`.
 *
 * Presentation only: no repository, no player, no navigation and no menu state lives here.
 */

package com.metrolist.android.ui.aeris.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.android.ui.theme.aeris.AerisComponentShapes
import com.metrolist.android.ui.theme.aeris.AerisRadius
import com.metrolist.android.ui.theme.aeris.AerisSpacing
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.song_count
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.pluralStringResource

/** Edge length of the round controls in the title bar. */
private val AerisLibraryControlSize: Dp = 40.dp

/** Edge length of the square glyph tile that fronts a shortcut. */
private val AerisLibraryMedallionSize: Dp = 48.dp

/** Glyph size inside a shortcut tile. */
private val AerisLibraryTileIconSize: Dp = 26.dp

/** Height of the shortcut grid rows, matching the tall hero tile of the design. */
private val AerisLibraryShortcutRowHeight: Dp = 88.dp

/** Gap between the columns of the shortcut grid. */
private val AerisLibraryShortcutGap: Dp = 12.dp

/** Height of the state pill ("PIN", "OFFLINE", "HI-RES"). */
private val AerisLibraryTagHeight: Dp = 20.dp

/**
 * Title bar of the collection screen: eyebrow, headline and the two round actions.
 *
 * The actions are tonal circles rather than glass on purpose: the bar sits above every scroll
 * position, so a refracted pane would jump as content moves underneath it.
 */
@Composable
fun AerisLibraryTitleBar(
    eyebrow: String,
    title: String,
    addDescription: String,
    settingsDescription: String,
    onAdd: () -> Unit,
    onSettings: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = AerisSpacing.xl, bottom = AerisSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = eyebrow.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AerisLibraryCircleButton(MetrolistIcons.Filled.Add, addDescription, onAdd)
        Spacer(Modifier.width(AerisSpacing.sm))
        AerisLibraryCircleButton(MetrolistIcons.Outlined.Settings, settingsDescription, onSettings)
    }
}

@Composable
private fun AerisLibraryCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .size(AerisLibraryControlSize)
                .clip(AerisComponentShapes.Pill)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Everything one shortcut tile can show. A `null` field renders nothing. */
data class AerisLibraryTile(
    val title: String,
    val subtitle: String?,
    val tag: String?,
    val icon: ImageVector,
    val type: String,
    val count: Int?,
    val showCheck: Boolean,
    val pinned: Boolean,
)

/**
 * The pinned shortcuts as a two-column grid: the first shortcut is the tall hero tile on the left,
 * the other two stack on the right.
 *
 * The tiles are fixed-height rather than intrinsic so the three cards line up exactly as in the
 * reference while their captions differ in length.
 */
@Composable
fun AerisLibraryShortcuts(
    tiles: List<AerisLibraryTile>,
    onOpen: (AerisLibraryTile) -> Unit,
    onMenu: (AerisLibraryTile) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (tiles.isEmpty()) return
    val hero = tiles.first()
    val stacked = tiles.drop(1).take(2)
    // One tile beside the hero would leave half a column empty, so the hero takes the full width
    // instead of sitting next to a lone card.
    val heroOnly = stacked.isEmpty()
    Row(
        modifier = modifier.fillMaxWidth().height(AerisLibraryShortcutRowHeight * 2 + AerisLibraryShortcutGap),
        horizontalArrangement = Arrangement.spacedBy(AerisLibraryShortcutGap),
    ) {
        Box(modifier = Modifier.weight(if (heroOnly) 2f else 1f).fillMaxHeight()) {
            AerisLibraryTileCard(hero, hero = !heroOnly, large = heroOnly, onClick = { onOpen(hero) }, onLongClick = { onMenu(hero) })
        }
        if (stacked.isNotEmpty()) {
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(AerisLibraryShortcutGap),
            ) {
                stacked.forEach { tile ->
                    Box(modifier = Modifier.weight(1f)) {
                        AerisLibraryTileCard(tile, hero = false, onClick = { onOpen(tile) }, onLongClick = { onMenu(tile) })
                    }
                }
            }
        }
    }
}

@Composable
private fun AerisLibraryTileCard(
    tile: AerisLibraryTile,
    hero: Boolean,
    large: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val shape = RoundedCornerShape(AerisRadius.md)
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .clip(shape)
                // Opaque tonal step, no rim: the collection screen has no backdrop to refract, its
                // palette is monochrome, and the fill alone separates the tile from the page.
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .combinedClickable(role = Role.Button, onClick = onClick, onLongClick = onLongClick)
                .padding(AerisSpacing.md),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                tile.tag?.let { AerisLibraryTag(it) }
                Spacer(Modifier.weight(1f))
                if (tile.showCheck) {
                    Icon(
                        MetrolistIcons.Filled.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            if (hero) {
                AerisLibraryMedallion(tile.icon, solid = true, large = large)
                Spacer(Modifier.weight(1f))
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AerisLibraryMedallion(tile.icon, solid = false)
                    Spacer(Modifier.width(AerisSpacing.sm + 2.dp))
                    AerisLibraryTileText(tile, Modifier.weight(1f))
                }
            }
            if (hero) AerisLibraryTileText(tile, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun AerisLibraryTileText(
    tile: AerisLibraryTile,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = tile.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        // The subtitle is the playlist's description; the real track count, when known, takes the
        // space the reference gives to "45 Lagu".
        Text(
            text =
                tile.count?.let { pluralStringResource(Res.plurals.song_count, it, it) }
                    ?: tile.subtitle.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The monochrome glyph tile of a shortcut: light square on the hero, outline square elsewhere. */
@Composable
private fun AerisLibraryMedallion(
    icon: ImageVector,
    solid: Boolean,
    large: Boolean = false,
) {
    Box(
        modifier =
            Modifier
                .size(if (large) AerisLibraryMedallionSize * 2 else AerisLibraryMedallionSize)
                .clip(RoundedCornerShape(AerisRadius.md))
                .then(
                    if (solid) {
                        Modifier.background(MaterialTheme.colorScheme.inverseSurface)
                    } else {
                        Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    },
                ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint =
                if (solid) {
                    MaterialTheme.colorScheme.inverseOnSurface
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            modifier = Modifier.size(if (large) AerisLibraryTileIconSize * 2 else AerisLibraryTileIconSize),
        )
    }
}

/** A small state pill drawn over a shortcut ("OFFLINE", "HI-RES"). */
@Composable
private fun AerisLibraryTag(text: String) {
    Box(
        modifier =
            Modifier
                .height(AerisLibraryTagHeight)
                .clip(AerisComponentShapes.Pill)
                // Tonal fill instead of an outline: the collection screen carries no rims, so the
                // pill reads through its fill alone.
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = AerisSpacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

/** The dashed "create playlist or import" card. */
@Composable
fun AerisLibraryImportCard(
    title: String,
    description: String,
    actionLabel: String,
    onAction: () -> Unit,
    createLabel: String,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(AerisRadius.md)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(AerisSpacing.sm + 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(AerisLibraryControlSize + 8.dp)
                    .clip(AerisComponentShapes.Pill)
                    // Tonal fill, no rim: same treatment as the card behind it.
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(role = Role.Button, onClick = onCreate),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                MetrolistIcons.Filled.Add,
                contentDescription = createLabel,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(AerisSpacing.sm + 2.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(AerisSpacing.sm))
        Box(
            modifier =
                Modifier
                    .heightIn(min = 36.dp)
                    .clip(AerisComponentShapes.Pill)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = AerisSpacing.md, vertical = AerisSpacing.sm),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

/** The trailing "Terbaru" sort pill of the collection list header. */
@Composable
fun AerisLibrarySortPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .heightIn(min = 36.dp)
                .clip(AerisComponentShapes.Pill)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = AerisSpacing.md, vertical = AerisSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AerisSpacing.xs),
    ) {
        Icon(
            MetrolistIcons.Outlined.Tune,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
