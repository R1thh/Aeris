/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Playlist-detail chrome for the Aeris shell.
 *
 * These composables are used *only* by `PlaylistContent` when it renders in hero mode, so the
 * collection screens that share `PlaylistHeader`, `SongListItem` and `GroupedListItem` keep their
 * existing look. Nothing here is a general-purpose replacement for those components.
 *
 * The reference is a full-bleed cover: the artwork runs under the status bar, the title and
 * metadata sit bottom-left over it, the primary action is a single bright pill flanked by round
 * glass buttons, and the track list is bare — no card per row — so the cover stays visible behind
 * it.
 */

package com.metrolist.shared.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.add_to_favorites
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.remove_from_favorites
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.model.PlaylistSongSort
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.SortDirection
import com.metrolist.shared.model.allowsReordering
import com.metrolist.shared.model.previewThumbnailUrl
import com.metrolist.shared.ui.components.glass.AerisGlass
import com.metrolist.shared.ui.components.glass.AerisHazeState
import com.metrolist.shared.ui.components.glass.aerisHazeSource
import com.metrolist.shared.ui.components.glass.aerisLiquidGlass
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.menu.ExpressiveSelectionMenu
import com.metrolist.shared.ui.menu.trackPressPosition
import com.metrolist.shared.ui.tv.tvFocusHighlight
import com.metrolist.shared.ui.utils.artworkVerticalProgressiveBlur
import com.metrolist.shared.ui.utils.nativeBlurCompat
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringResource

/**
 * The cover behind the whole page: a square, uncropped copy at the top, then the same artwork
 * diffused into ambient colour underneath the rows.
 *
 * The cover is square, so painting one copy stretched to the full page height crops away ~55% of
 * its width and zooms into the middle of the image. The reference does not do that: it shows the
 * whole square at the top and only then dissolves into colour. Two layers reproduce it:
 *
 * 1. a heavily blurred, slightly over-scaled copy filling the page — the ambient wash, and
 * 2. the sharp square on top, its own bottom edge progressively blurred so it melts into (1).
 *
 * Layer (2) is also the Haze source for the floating controls, so the glass buttons refract this
 * playlist's cover instead of the shell's dark ambience.
 */
@Composable
fun AerisPlaylistBackdrop(
    playlist: PlaylistItem?,
    cover: DrawableResource?,
    previewThumbnail: String?,
    fallbackIcon: ImageVector?,
    hazeState: AerisHazeState?,
    modifier: Modifier = Modifier,
) {
    // Resolved here: `toPx()` needs a Density receiver, which the modifier chain does not provide.
    val density = LocalDensity.current
    val ambientBlurPx = with(density) { 48.dp.toPx() }
    Box(
        modifier
            .fillMaxSize()
            .background(Color.Black)
            .then(if (hazeState == null) Modifier else Modifier.aerisHazeSource(hazeState)),
    ) {
        // Ambient wash. Over-scaled so the blur radius never pulls in transparent edges.
        PlaylistHeaderArtwork(
            playlist = playlist,
            cover = cover,
            previewThumbnail = previewThumbnail,
            fallbackIcon = fallbackIcon,
            modifier =
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.25f
                        scaleY = 1.25f
                    }.nativeBlurCompat(radiusPx = ambientBlurPx, offscreen = true),
        )
        // The sharp square, full-bleed at the top of the page.
        PlaylistHeaderArtwork(
            playlist = playlist,
            cover = cover,
            previewThumbnail = previewThumbnail,
            fallbackIcon = fallbackIcon,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .align(Alignment.TopCenter)
                    .artworkVerticalProgressiveBlur(
                        topStartFraction = 0f,
                        topEndFraction = 0f,
                        bottomStartFraction = 0.74f,
                        bottomEndFraction = 1f,
                        maxRadius = 40.dp,
                    ),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.10f),
                        0.30f to Color.Black.copy(alpha = 0.12f),
                        0.44f to Color.Black.copy(alpha = 0.34f),
                        0.54f to Color.Black.copy(alpha = 0.56f),
                        0.68f to Color.Black.copy(alpha = 0.74f),
                        1f to Color.Black.copy(alpha = 0.84f),
                    ),
                ),
        )
    }
}

/**
 * The title block and playback actions, laid over the lower edge of the page cover.
 *
 * There is no artwork here: [AerisPlaylistBackdrop] already paints the cover behind the whole page,
 * so this node only reserves the height and positions the text and controls on it. Scrolling this
 * away is what reveals the rows underneath.
 */
@Composable
fun AerisPlaylistHero(
    title: String,
    metadata: String,
    playLabel: String,
    shuffleLabel: String,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    showPlayback: Boolean,
    isFavorite: Boolean,
    onFavorite: (() -> Unit)?,
    onSearch: (() -> Unit)?,
    glass: AerisHazeState?,
    height: Dp,
    modifier: Modifier = Modifier,
    titleModifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .height(height)
                .padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.Bottom,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = titleModifier,
        )
        if (metadata.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = metadata,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.74f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (showPlayback) {
                AerisPlayPill(
                    label = playLabel,
                    onClick = onPlayAll,
                    modifier = Modifier.weight(1f, fill = false),
                )
                AerisGlassCircleButton(
                    icon = MetrolistIcons.Rounded.Shuffle,
                    contentDescription = shuffleLabel,
                    onClick = onShuffle,
                    glass = glass,
                )
            }
            if (onSearch != null) {
                AerisGlassCircleButton(
                    icon = MetrolistIcons.Default.Search,
                    contentDescription = null,
                    onClick = onSearch,
                    glass = glass,
                )
            }
            if (onFavorite != null) {
                AerisGlassCircleButton(
                    icon = if (isFavorite) MetrolistIcons.Filled.Favorite else MetrolistIcons.Default.FavoriteBorder,
                    contentDescription =
                        stringResource(
                            if (isFavorite) Res.string.remove_from_favorites else Res.string.add_to_favorites,
                        ),
                    onClick = onFavorite,
                    glass = glass,
                )
            }
        }
    }
}

/**
 * The one bright control in the header: a wide pill with a play glyph and the primary label.
 *
 * It is a solid `primary` fill rather than glass so it reads as the page's call to action, exactly
 * like the selected filter chip on the library tab.
 */
@Composable
private fun AerisPlayPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(46.dp).tvFocusHighlight(CircleShape),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = MetrolistIcons.Default.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Round glass control used for shuffle, search and favourite next to the play pill. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AerisGlassCircleButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    glass: AerisHazeState?,
) {
    val shape = CircleShape
    val glassShape = RoundedCornerShape(percent = 50)
    val glassModifier =
        if (glass == null) {
            Modifier
        } else {
            Modifier.clip(shape).aerisLiquidGlass(
                state = glass,
                glassShape = glassShape,
                blurRadius = AerisGlass.Blur,
                surfaceColor = AerisGlass.PearlTint,
                qualityFraction = 0.5f,
            )
        }
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(46.dp).then(glassModifier).tvFocusHighlight(shape),
        shapes = IconButtonDefaults.shapes(),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            // Frosted pearl: the glyph is dark, like the reference's shuffle and search discs.
            tint = AerisGlass.PearlContent,
            modifier = Modifier.size(22.dp),
        )
    }
}

/**
 * Floating top bar: back and overflow stay pinned over the cover instead of occupying a bar, which
 * is what lets the artwork run under the status bar.
 *
 * @param collapsedTitle Shown in the middle once the hero title has scrolled away.
 */
@Composable
fun AerisPlaylistTopBar(
    collapsedTitle: String?,
    onBackClick: (() -> Unit)?,
    onMoreOptions: (() -> Unit)?,
    glass: AerisHazeState?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBackClick != null) {
            AerisTopBarButton(
                icon = MetrolistIcons.AutoMirrored.Filled.ArrowBack,
                contentDescription = null,
                onClick = onBackClick,
                glass = glass,
            )
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            if (collapsedTitle != null) {
                Text(
                    text = collapsedTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
        }
        if (onMoreOptions != null) {
            AerisTopBarButton(
                icon = MetrolistIcons.Default.MoreVert,
                contentDescription = stringResource(Res.string.more_options),
                onClick = onMoreOptions,
                glass = glass,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AerisTopBarButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    glass: AerisHazeState?,
) {
    val shape = CircleShape
    val glassShape = RoundedCornerShape(percent = 50)
    val glassModifier =
        if (glass == null) {
            Modifier
        } else {
            Modifier.clip(shape).aerisLiquidGlass(
                state = glass,
                glassShape = glassShape,
                blurRadius = AerisGlass.Blur,
                surfaceColor = AerisGlass.SmokedTint,
                qualityFraction = 0.5f,
            )
        }
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(42.dp).then(glassModifier).tvFocusHighlight(shape),
        shapes = IconButtonDefaults.shapes(),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * The "urutan khusus ⌄" control from the reference: a bare label with a chevron, not a tonal pill.
 *
 * The sort menu keeps the same options as [PlaylistOrderControls]; only the presentation changes,
 * so the ordering behaviour of the playlist screen is untouched.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AerisPlaylistOrderControl(
    text: PlaylistOrderControlsText,
    sort: PlaylistSongSort,
    sortDirection: SortDirection,
    reorderMode: Boolean,
    canReorder: Boolean,
    onSortChange: (PlaylistSongSort) -> Unit,
    onSortDirectionChange: (SortDirection) -> Unit,
    onReorderModeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var sortMenuOffset by remember { mutableStateOf(IntOffset.Zero) }
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.trackPressPosition { sortMenuOffset = it.round() }) {
            Row(
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .tvFocusHighlight(CircleShape)
                        .semantics { contentDescription = text.sortOptions }
                        .clickable(enabled = !reorderMode) { sortMenuExpanded = true }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = text.sortLabels.getValue(sort).lowercase(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = MetrolistIcons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            ExpressiveSelectionMenu(
                expanded = sortMenuExpanded,
                onDismissRequest = { sortMenuExpanded = false },
                anchorOffset = sortMenuOffset,
                options = text.sortLabels.keys.toList(),
                selectedOption = sort,
                optionLabel = { text.sortLabels.getValue(it) },
                onOptionSelected = { option -> onSortChange(option) },
            )
        }
        if (sort != PlaylistSongSort.ORIGINAL && !reorderMode) {
            val rotation by animateFloatAsState(
                targetValue = if (sortDirection == SortDirection.ASCENDING) 180f else 0f,
                label = "Aeris playlist sort direction",
            )
            IconButton(
                onClick = {
                    val next =
                        if (sortDirection == SortDirection.ASCENDING) {
                            SortDirection.DESCENDING
                        } else {
                            SortDirection.ASCENDING
                        }
                    onSortDirectionChange(next)
                },
                modifier = Modifier.size(32.dp).tvFocusHighlight(CircleShape),
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(
                    imageVector = MetrolistIcons.Outlined.KeyboardArrowDown,
                    contentDescription =
                        if (sortDirection == SortDirection.ASCENDING) text.descending else text.ascending,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = rotation },
                )
            }
        }
        Spacer(Modifier.weight(1f))
        if (canReorder) {
            Text(
                text = text.reorder,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (reorderMode) FontWeight.Bold else FontWeight.Medium,
                color =
                    if (reorderMode) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .tvFocusHighlight(CircleShape)
                        .clickable(enabled = reorderMode || sort.allowsReordering()) {
                            onReorderModeChange(!reorderMode)
                        }.padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
}

/**
 * One bare track row: small cover, bold title, `artist • duration`, overflow.
 *
 * There is deliberately no card behind it — the reference lets the dimmed cover show through
 * between rows, so the list reads as a single column instead of a stack of tiles.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AerisPlaylistTrackRow(
    song: SongItem,
    isCurrent: Boolean,
    isDownloaded: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onShowMenu: () -> Unit,
    onLongClick: (() -> Unit)?,
    onArtistClick: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null,
) {
    val titleColor =
        if (isCurrent) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurface
        }
    val subtitleColor =
        if (isCurrent) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.88f)
        }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .then(
                    if (isSelected) {
                        Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                    } else {
                        Modifier
                    },
                ).combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick,
                ).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leadingContent?.let {
            Box(Modifier.width(36.dp), contentAlignment = Alignment.Center) { it() }
            Spacer(Modifier.width(4.dp))
        }
        Box(
            modifier =
                Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
        ) {
            AsyncImage(
                url = song.previewThumbnailUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                ItemStatusBadges(song, isDownloaded, showExplicit = true)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                ArtistSubtitle(
                    artists = song.artists,
                    onArtistClick = onArtistClick,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f, fill = false),
                    clickable = false,
                    color = subtitleColor,
                    linkColor = subtitleColor,
                )
                song.duration?.let { total ->
                    Text(
                        text = " • ${total / 60}:${(total % 60).toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.bodySmall,
                        color = subtitleColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
        if (trailingContent != null) {
            trailingContent()
        } else {
            IconButton(onClick = onShowMenu, shapes = IconButtonDefaults.shapes()) {
                Icon(
                    imageVector = MetrolistIcons.Default.MoreVert,
                    contentDescription = stringResource(Res.string.more_options),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
