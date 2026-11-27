/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Overview of the collection screen ("Koleksi").
 *
 * The order follows the reference the user supplied: pinned shortcuts, the import card, then one
 * list of every collection with a trailing sort pill. Every number on screen comes from the
 * library the caller already loaded — nothing is estimated, cached or invented:
 *
 * - The shortcut tiles are the auto playlists the library shows (Liked, Downloaded, Cached, ...),
 *   with their real track counts and total duration.
 * - Each collection row states its real track count (playlists, albums, episodes) or its update
 *   date, whichever the item actually carries.
 *
 * Sections the reference shows but this app cannot back with data are not rendered: there is no
 * FLAC / HI-RES column, so the "HI-RES" tile and its FLAC label have no source here.
 */

package com.metrolist.android.ui.aeris.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import com.metrolist.android.ui.aeris.components.AerisLibraryImportCard
import com.metrolist.android.ui.aeris.components.AerisLibraryRow
import com.metrolist.android.ui.aeris.components.AerisLibraryShortcuts
import com.metrolist.android.ui.aeris.components.AerisLibrarySortPill
import com.metrolist.android.ui.aeris.components.AerisLibraryTile
import com.metrolist.android.ui.theme.aeris.AerisComponentShapes
import com.metrolist.android.ui.theme.aeris.AerisSpacing
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.aeris_all_collections
import com.metrolist.shared.generated.resources.aeris_create_or_import
import com.metrolist.shared.generated.resources.aeris_n_collections
import com.metrolist.shared.generated.resources.aeris_quick_access
import com.metrolist.shared.generated.resources.artist
import com.metrolist.shared.generated.resources.create_playlist
import com.metrolist.shared.generated.resources.import_playlist
import com.metrolist.shared.generated.resources.library_import_description
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.settings.HiddenLibraryItem
import com.metrolist.shared.settings.HiddenLibraryItemType
import com.metrolist.shared.ui.components.menuAnchorSemantics
import com.metrolist.shared.ui.menu.ExpressiveSelectionMenu
import com.metrolist.shared.ui.menu.trackPressPosition
import com.metrolist.shared.ui.screens.LibraryAutoPlaylist
import com.metrolist.shared.ui.screens.LibrarySortType
import com.metrolist.shared.ui.screens.toLibraryItemPresentation
import com.metrolist.shared.ui.tv.tvFocusHighlight
import com.metrolist.shared.ui.utils.scrollReveal
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Maximum number of pinned shortcut tiles, matching the hero + two stacked slots of the design. */
private const val AERIS_LIBRARY_MAX_SHORTCUTS = 3

/**
 * The shortcut tile of one auto playlist. The badge marks the count so the hero tile can carry it
 * beside the pin, while [title], [subtitle] and [type] stay available for the menu.
 */
private fun from(playlist: LibraryAutoPlaylist): AerisLibraryTile =
    AerisLibraryTile(
        title = playlist.title,
        subtitle = playlist.subtitle,
        tag = playlist.badge,
        icon = playlist.icon,
        type = playlist.type,
        count = playlist.count,
        showCheck = playlist.type == "downloaded",
        pinned = playlist.type == "liked",
    )

internal fun LazyGridScope.aerisLibraryOverview(
    items: List<YTItem>,
    shortcuts: List<LibraryAutoPlaylist>,
    scrollReveal: State<Map<Any, Float>>?,
    sortType: LibrarySortType,
    sortLabels: Map<LibrarySortType, String>,
    sortOptions: List<LibrarySortType>,
    onSortSelected: (LibrarySortType) -> Unit,
    onImport: () -> Unit,
    onCreatePlaylist: () -> Unit,
    onOpen: (YTItem) -> Unit,
    onOpenShortcut: (String) -> Unit,
    onMenu: (HiddenLibraryItem, YTItem?) -> Unit,
) {
    val tiles = shortcuts.take(AERIS_LIBRARY_MAX_SHORTCUTS)
    if (tiles.isNotEmpty()) {
        item(key = "collection_quick_access", span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = stringResource(Res.string.aeris_quick_access),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
            )
        }
        item(key = "collection_shortcuts", span = { GridItemSpan(maxLineSpan) }) {
            AerisLibraryShortcuts(
                tiles = tiles.map { from(it) },
                onOpen = { onOpenShortcut(it.type) },
                onMenu = { tile ->
                    onMenu(
                        HiddenLibraryItem(HiddenLibraryItemType.AUTO, tile.type, tile.title, subtitle = tile.subtitle),
                        null,
                    )
                },
            )
        }
    }
    item(key = "collection_import", span = { GridItemSpan(maxLineSpan) }) {
        AerisLibraryImportCard(
            title = stringResource(Res.string.aeris_create_or_import),
            description = stringResource(Res.string.library_import_description),
            actionLabel = stringResource(Res.string.import_playlist),
            onAction = onImport,
            createLabel = stringResource(Res.string.create_playlist),
            onCreate = onCreatePlaylist,
        )
    }
    if (items.isNotEmpty()) {
        item(key = "collection_all_header", span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = AerisSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.aeris_all_collections),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = pluralStringResource(Res.plurals.aeris_n_collections, items.size, items.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Spacer(Modifier.width(AerisSpacing.sm))
                var sortMenuOpen by remember { mutableStateOf(false) }
                var sortMenuOffset by remember { mutableStateOf(IntOffset.Zero) }
                Box(Modifier.trackPressPosition { sortMenuOffset = it.round() }) {
                    AerisLibrarySortPill(
                        label = sortLabels.getValue(sortType),
                        onClick = { sortMenuOpen = true },
                        modifier = Modifier.menuAnchorSemantics(sortMenuOpen),
                    )
                    ExpressiveSelectionMenu(
                        expanded = sortMenuOpen,
                        onDismissRequest = { sortMenuOpen = false },
                        anchorOffset = sortMenuOffset,
                        options = sortOptions,
                        selectedOption = sortType,
                        optionLabel = { sortLabels.getValue(it) },
                        onOptionSelected = {
                            sortMenuOpen = false
                            onSortSelected(it)
                        },
                    )
                }
            }
        }
    }
    items(
        items,
        key = ::collectionItemKey,
        span = { GridItemSpan(maxLineSpan) },
    ) { item ->
        val details = item.toLibraryItemPresentation(stringResource(Res.string.artist), isCurrent = false, isPlaying = false)
        val menu = { onMenu(HiddenLibraryItem.from(item), item) }
        AerisLibraryRow(
            artworkUrl = details.thumbnail ?: details.localArtwork?.firstOrNull(),
            title = details.title,
            onClick = { onOpen(item) },
            subtitle = details.subtitle,
            modifier = Modifier.scrollReveal(scrollReveal, collectionItemKey(item)).tvFocusHighlight(AerisComponentShapes.CardArtwork),
            onMenuClick = menu,
            onLongClick = menu,
        )
    }
}

private fun collectionItemKey(item: YTItem): String = "${HiddenLibraryItem.from(item).type}_${item.id}"
