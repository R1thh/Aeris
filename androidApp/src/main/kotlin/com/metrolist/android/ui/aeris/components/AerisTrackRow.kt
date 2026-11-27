/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Track row component for the Aeris design system ("Midnight Slate").
 *
 * Source of truth: `docs/stitch-handoff/DESIGN_SYSTEM.md` §3.6 (text roles), §4 (typography)
 * and §5 (spacing).
 *
 * ## What this component is, and what it deliberately is not
 *
 * Metrolist's `SongListItem` (`shared/.../ui/components/YTItemCards.kt:245`) has nineteen
 * parameters and owns a lot of behaviour: current-song colour animation, artwork rotation,
 * numbered leading slots, `SongMetadataState` title resolution, link annotations, download and
 * like badges, and a navigation-popup menu button. Re-implementing all of that here would mean
 * copying roughly 170 lines of `shared/` logic into `androidApp/` and taking ownership of
 * behaviours this phase must not touch.
 *
 * So this component is a *presentation* row. It renders artwork (or a track number), the title,
 * an explicit marker, the artist line and the duration from a `SongItem`, and exposes click,
 * long-click, artist and menu callbacks. It reads no player, no database and no
 * composition-local state of its own, and it resolves no metadata beyond the fields already on
 * the model it was handed.
 *
 * ## Scope boundary — read before using
 *
 * Supported: artwork or numbered leading slot, title with explicit marker, artist line,
 * duration, current-playing highlight, click, long-click, artist tap, menu action, disabled
 * state.
 *
 * Not supported on purpose — each needs a decision, not a guess:
 *
 * - **Custom title/artist overrides.** Metrolist resolves these through `SongMetadataState.apply`
 *   (`state/SongMetadataState.kt:121`), a database-backed singleton. That is a state concern, not
 *   a visual one, and calling it from a presentation component would hide a data dependency. A
 *   caller that wants resolved metadata should pass an already-resolved `SongItem`; `apply` is
 *   idempotent, so this composes cleanly once a call site adopts it.
 * - **Like / saved / download badges.** `ItemStatusBadges` (`components/Badges.kt:62`) reads
 *   `SongLikeState` and `LocalDownloadedSongIds`. Same reasoning: state, not presentation.
 * - **Artist and album link annotations.** `ArtistSubtitle` (`YTItemCards.kt:168`) builds
 *   clickable link spans. Here the artist line is exposed as a single tap target with a plain
 *   callback, so the row stays free of link-span machinery while keeping the interaction.
 * - **Drag/reorder.** In `PlaylistContent.kt:817` reordering is a `Modifier` the caller applies
 *   (`longPressDraggableHandle`). Keeping that outside keeps this a pure row.
 * - **Queue rows.** `QueueScreen` does not use `SongListItem` at all; it has its own private
 *   `TrackItem` (`ui/player/QueueScreen.kt:1299`) with swipe-to-dismiss, selection checkboxes and
 *   movement mode. This component is not a queue row and does not try to become one.
 */

package com.metrolist.android.ui.aeris.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.android.ui.theme.aeris.AerisComponentShapes
import com.metrolist.android.ui.theme.aeris.AerisSpacing
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.view_artist
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.settings.displayName
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.stringResource

/** Edge length of the square artwork slot. */
private val AerisTrackRowArtworkSize: Dp = 48.dp

/** Minimum row height, keeping the row comfortably above the 44dp touch target floor. */
private val AerisTrackRowMinHeight: Dp = 64.dp

/** Width reserved for the track number when the artwork is replaced by an index. */
private val AerisTrackRowIndexSlotWidth: Dp = 24.dp

/**
 * Minimum touch width of the artist tap target.
 *
 * The artist line is a text span, not a button, so it has no natural 44dp box. Reserving the
 * width keeps the target reachable without changing the row's visual density; the row's own
 * 64dp height already supplies the vertical half of the target.
 */
private val AerisTrackRowMinTouchTarget: Dp = 44.dp

/**
 * A single song row.
 *
 * Renders [song] as artwork (or a track number when [showArtwork] is `false`), the song title
 * with an explicit marker, the artist line and the duration. Every interaction is a callback;
 * the component performs no navigation, no playback and no menu building of its own.
 *
 * @param song The song to display. Only fields already present on the model are read: `title`,
 *   `artists`, `duration`, `isExplicit`, `thumbnail` and `isUnavailable`.
 * @param onClick Invoked when the row is tapped. Suppressed while the row is disabled.
 * @param modifier Layout modifier applied to the row.
 * @param index Optional zero-based position. Rendered as a number when [showArtwork] is `false`,
 *   which is the numbered-list form an album or playlist track list uses.
 * @param onLongClick Optional long-press handler. When both this and [onMenuClick] are `null`, no
 *   long-press gesture is installed at all, so the row does not claim one it cannot service.
 * @param onMenuClick Optional menu handler. Also used as the long-press fallback, matching
 *   `SongListItem`'s `onLongClick = onLongClick ?: onShowMenu` rule (`YTItemCards.kt:286`), so a
 *   long-press always has a meaning when a menu exists.
 * @param onArtistClick Optional artist handler, receiving the first navigable artist id. Artists
 *   without a stable id cannot be routed and are not offered as a tap target.
 * @param isCurrent Whether this row is the currently playing track.
 * @param showArtwork Whether to show artwork. `false` renders [index] instead.
 * @param enabled When `false` the row dims and stops accepting input.
 */
@Composable
fun AerisTrackRow(
    song: SongItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    index: Int? = null,
    onLongClick: (() -> Unit)? = null,
    onMenuClick: (() -> Unit)? = null,
    onArtistClick: ((String) -> Unit)? = null,
    isCurrent: Boolean = false,
    showArtwork: Boolean = true,
    enabled: Boolean = !song.isUnavailable,
) {
    val resolvedEnabled = enabled && !song.isUnavailable
    val titleColor = currentRowTitleColor(isCurrent)
    val subtitleColor = currentRowSubtitleColor(isCurrent)

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = AerisTrackRowMinHeight)
                .clip(AerisComponentShapes.ThumbnailSmall)
                .then(
                    if (isCurrent) {
                        // The current track is marked with one tinted row container. The colour
                        // is a theme token; it is never derived from the artwork.
                        Modifier.background(MaterialTheme.colorScheme.secondaryContainer)
                    } else {
                        Modifier
                    },
                ).alpha(if (resolvedEnabled) 1f else 0.38f)
                .combinedClickable(
                    enabled = resolvedEnabled,
                    role = Role.Button,
                    onClick = onClick,
                    onLongClick = onLongClick ?: onMenuClick,
                ).padding(horizontal = AerisSpacing.sm, vertical = AerisSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showArtwork) {
            AerisArtwork(
                url = song.thumbnail,
                contentDescription = null,
                size = AerisTrackRowArtworkSize,
            )
            Spacer(Modifier.width(AerisSpacing.sm))
        } else if (index != null) {
            Text(
                text = "${index + 1}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.width(AerisTrackRowIndexSlotWidth),
            )
            Spacer(Modifier.width(AerisSpacing.sm))
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )

                if (song.isExplicit) {
                    Spacer(Modifier.width(AerisSpacing.xs))
                    Text(
                        text = "E",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = subtitleColor,
                        maxLines = 1,
                    )
                }
            }

            val artistNames = artistNames(song)
            val artistId = song.artists.firstOrNull()?.id

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (artistNames.isNotEmpty()) {
                    val artistLabel = stringResource(Res.string.view_artist)
                    Text(
                        text = artistNames,
                        style = MaterialTheme.typography.bodySmall,
                        color = subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier =
                            Modifier
                                .weight(1f, fill = false)
                                .then(
                                    if (onArtistClick != null && artistId != null) {
                                        Modifier
                                            .widthIn(min = AerisTrackRowMinTouchTarget)
                                            .clickable(
                                                role = Role.Button,
                                                onClickLabel = artistLabel,
                                                onClick = { onArtistClick(artistId) },
                                            )
                                    } else {
                                        Modifier
                                    },
                                ),
                    )
                }

                val duration = song.duration?.takeIf { it > 0L }
                if (duration != null) {
                    if (artistNames.isNotEmpty()) {
                        Text(
                            text = " • ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = formatDuration(duration),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        if (onMenuClick != null) {
            Spacer(Modifier.width(AerisSpacing.xs))
            AerisIconButton(
                icon = MetrolistIcons.Default.MoreVert,
                contentDescription = stringResource(Res.string.more_options),
                onClick = onMenuClick,
                enabled = resolvedEnabled,
                tint = AerisIconTint.Secondary,
            )
        }
    }
}

/**
 * Title colour for the current/non-current row state.
 *
 * Pulled out so the two text roles stay symmetric and there is exactly one place that decides
 * which token pair a highlighted row uses.
 */
@Composable
private fun currentRowTitleColor(isCurrent: Boolean): Color =
    if (isCurrent) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

/**
 * Subtitle colour for the current/non-current row state.
 *
 * Non-current rows use `onSurfaceVariant`, the documented secondary-text role
 * (DESIGN_SYSTEM.md §3.6). The current row inherits the container's on-colour.
 */
@Composable
private fun currentRowSubtitleColor(isCurrent: Boolean): Color =
    if (isCurrent) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

/**
 * Joins the song's artists into one display string.
 *
 * `SongItem.artists` is already populated by the API, so this only joins it. It uses the shared
 * `ArtistTiny.displayName` extension (`settings/ArtistNameAliases.kt:104`) so a user's artist
 * alias is honoured the same way it is elsewhere in the app, without this component reading any
 * database state itself.
 */
private fun artistNames(song: SongItem): String = song.artists.joinToString { it.displayName }

/**
 * Formats a duration in seconds as `m:ss`.
 *
 * Mirrors the arithmetic `SongListItem` uses (`YTItemCards.kt:389–392`) so the row formats
 * identically to the rest of the app.
 */
private fun formatDuration(seconds: Long): String {
    val minutes = seconds / 60
    val remainder = seconds % 60
    return "$minutes:${remainder.toString().padStart(2, '0')}"
}
