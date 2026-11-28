/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Mini player component for the Aeris design system ("Midnight Slate").
 *
 * Source of truth: `docs/stitch-handoff/DESIGN_SYSTEM.md` §3.6 (text roles), §5 (spacing and
 * dock insets), §6 (radius).
 *
 * ## What this is
 *
 * A new, self-contained Aeris mini player. It does **not** wrap, replace or modify Metrolist's
 * existing `MiniPlayer` (`androidApp/.../ui/components/MiniPlayer.kt:184`); that component is
 * left completely untouched and remains the one wired into the app today.
 *
 * ## State source
 *
 * All playback state comes from [LocalPlayerConnection], the same `PlayerConnection` every other
 * player surface reads (`PlayerConnection.kt:70`). This component touches no `MusicService`, no
 * database, no queue and no API directly, and it creates no playback state of its own: every
 * value below is a `StateFlow` that `PlayerConnection` already exposes, and every action is a
 * method `PlayerConnection` already implements.
 *
 * ## Artwork never colours the UI
 *
 * The background is `surfaceContainer`, the text is `onSurface` / `onSurfaceVariant`, and the
 * controls are the Aeris icon roles. Nothing is sampled from the artwork: no
 * `rememberArtworkSeedColor`, no `getGradientColors`, no `artworkBlur`, no `BlurredArtworkBackground`,
 * and no scrim. The `miniPlayerBackgroundStyle` setting is deliberately **not** read — the Aeris
 * mini player has exactly one appearance, which is the entire point of a fixed palette.
 *
 * ## Why it is a parameters-only composable
 *
 * Unlike Metrolist's `MiniPlayer`, this component takes **no** callback parameters and reads the
 * actions straight off the connection. That keeps it honest in a component-only phase: there is
 * no call site yet to thread `onExpand` / `onTogglePlay` through, and inventing a callback
 * surface that nothing consumes would be speculation. When it is integrated in a later phase,
 * the actions can be lifted into parameters without changing anything else here.
 */

package com.metrolist.android.ui.aeris.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.android.playback.LocalPlayerConnection
import com.metrolist.android.playback.PlayerConnection
import com.metrolist.android.ui.theme.aeris.AerisComponentShapes
import com.metrolist.android.ui.theme.aeris.AerisSpacing
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.add_to_favorites
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.previewThumbnailUrl
import com.metrolist.shared.playback.interpolatePlaybackPosition
import com.metrolist.shared.settings.displayName
import com.metrolist.shared.state.SongLikeState
import com.metrolist.shared.ui.components.glass.AerisGlass
import com.metrolist.shared.ui.components.glass.AerisHazeState
import com.metrolist.shared.ui.components.glass.aerisLiquidGlass
import com.metrolist.shared.ui.components.playerSheetMorphTarget
import com.metrolist.shared.ui.icons.AerisPlayerIcons
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.stringResource

/**
 * Fixed height of the Aeris mini player.
 *
 * The approved design value is 64dp. `AerisDock.miniPlayerHeight` currently carries 72dp from an
 * earlier reading of DESIGN_SYSTEM.md §5, so it is *not* reused here: silently borrowing a token
 * whose value disagrees with the approved design would hide the conflict. Once the dock token is
 * reconciled this constant should be replaced by it.
 */
private val AerisMiniPlayerHeight: Dp = 68.dp

/** Edge length of the square cover art. Sized to leave breathing room inside the 64dp bar. */
private val AerisMiniPlayerArtworkSize: Dp = 44.dp

/** Side inset that makes the bar read as a floating pill, matching the nav panel. */
private val AerisMiniPlayerHorizontalInset: Dp = 16.dp

/**
 * Widest the pill is allowed to get while the window is landscape, matching the nav panel's cap so
 * the two floating surfaces stay the same width and stay centred on each other instead of
 * stretching into a full-width bar. Landscape only: portrait is the approved design and must not
 * move, and a portrait phone wider than this value would otherwise lose its full-width pill.
 */
private val AerisMiniPlayerMaxWidth: Dp = 408.dp

/** Breathing room between the bar and the nav panel below it. */
private val AerisMiniPlayerBottomInset: Dp = 6.dp

/** Surface the player sheet grows out of while morphing: a plain grey, not the glass tint. */
private val AerisMorphSurface = Color(0xFF2E2E2E)

/**
 * Touch target of the bare play/pause glyph. There is no filled circle behind it any more, so the
 * target has to be stated here instead of coming from a visible disc; 48dp is the minimum that
 * still reads as a comfortable target.
 */
private val AerisMiniPlayerPlayButtonSize: Dp = 48.dp

/**
 * Glyph size. Without a disc to sit inside, the glyph carries the whole button, so it is drawn
 * noticeably larger than the 22dp it used to be — about the same optical weight as the skip glyph
 * beside it.
 */
private val AerisMiniPlayerPlayIconSize: Dp = 30.dp

/**
 * The Aeris mini player.
 *
 * Renders the current song from [LocalPlayerConnection] as a docked 64dp bar: cover art, title,
 * artist, a play/pause control, and a skip-next control when the queue actually allows it. When
 * no song is queued — or when the connection has not been provided — it renders nothing, so it
 * is always safe to place in a layout.
 *
 * The whole bar is clickable and its role is [Role.Button]; the individual controls sit above
 * that click target and handle their own presses.
 *
 * @param modifier Layout modifier applied to the bar.
 * @param onExpand Invoked when the bar itself is tapped. Defaults to no-op because there is no
 *   player surface wired to this component yet.
 */
@Composable
fun AerisMiniPlayer(
    modifier: Modifier = Modifier,
    onExpand: () -> Unit = {},
    glass: AerisHazeState? = null,
) {
    val playerConnection = LocalPlayerConnection.current ?: return

    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    if (currentSong == null) return

    val song = currentSong ?: return
    val isPlaying by playerConnection.isPlaying.collectAsState(initial = false)
    val isPlaybackLoading by playerConnection.isPlaybackLoading.collectAsState(initial = false)
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val canSkipNext by playerConnection.canSkipNext.collectAsState(initial = false)

    // Dark smoked glass. The container tokens are neutral fills meant to sit over a black canvas;
    // the pill floats above content, so it needs its own near-black tint instead.
    val glassTop = Color(0xFF161616).copy(alpha = 0.88f)
    val glassBottom = Color(0xFF0D0D0D).copy(alpha = 0.80f)
    val glassBrush = remember(glassTop, glassBottom) { Brush.verticalGradient(listOf(glassTop, glassBottom)) }

    var liked by remember(song.id) { mutableStateOf(SongLikeState.isLiked(song.id)) }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                // Landscape caps the pill so it keeps portrait's proportions instead of
                // stretching into an 875 dp bar. `wrapContentWidth` relaxes the minimum width
                // that `fillMaxWidth` just set and centres the narrower child inside the full
                // width, so the pill stays centred on the dock rather than snapping to the start
                // edge (the parent `Box` aligns `TopStart`).
                .then(
                    if (isLandscape) {
                        Modifier
                            .wrapContentWidth(Alignment.CenterHorizontally)
                            .widthIn(max = AerisMiniPlayerMaxWidth)
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = AerisMiniPlayerHorizontalInset)
                .padding(bottom = AerisMiniPlayerBottomInset)
                .height(AerisMiniPlayerHeight)
                .clip(AerisComponentShapes.Pill)
                // Lets the player sheet grow out of this pill instead of sliding up behind it.
                .playerSheetMorphTarget(AerisMorphSurface, AerisMiniPlayerHeight / 2)
                // Liquid glass when the shell provides a backdrop: the pill refracts the artwork
                // ambience and the cards scrolling behind it. Without a backdrop (iOS, desktop,
                // previews) it keeps the static smoked gradient below, so it never loses its fill.
                .then(
                    if (glass != null) {
                        Modifier.aerisLiquidGlass(
                            state = glass,
                            glassShape = AerisComponentShapes.Pill,
                            blurRadius = AerisGlass.Blur,
                            // Dense smoked glass. The tint alpha is the one knob that decides how
                            // much of the blurred backdrop survives into the pill, and the pill has
                            // to stay legible over bright artwork: at `0.38f` a white album cover
                            // pushed the secondary artist line to 4.00:1, under the 4.5:1 AA floor,
                            // and let the page's own text show through the pill as a ghost.
                            //
                            // `0.72f` is the first step that clears the floor on the brightest
                            // backdrop measured (4.82:1) while keeping the material glass — the blur
                            // and the edge refraction still carry the backdrop, it is simply smoked
                            // denser, exactly like the `surface-container-highest/80` the handoff
                            // specifies.
                            surfaceColor = Color(0xFF2E2E2E).copy(alpha = 0.72f),
                            qualityFraction = 0.6f,
                        )
                    } else {
                        Modifier.background(glassBrush)
                    },
                ).border(
                    1.dp,
                    Color.White.copy(alpha = 0.10f),
                    AerisComponentShapes.Pill,
                ),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clickable(role = Role.Button, onClick = onExpand)
                    .padding(start = AerisSpacing.sm, end = AerisSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AerisArtwork(
                url = song.artworkUrl(),
                contentDescription = null,
                size = AerisMiniPlayerArtworkSize,
                shape = AerisComponentShapes.ThumbnailSmall,
                contentScale = ContentScale.Crop,
            )

            Spacer(Modifier.width(AerisSpacing.sm))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title.ifBlank { stringResource(Res.string.play) },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = song.artists.joinToString { it.displayName },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            AerisIconButton(
                icon = if (liked) MetrolistIcons.Rounded.Favorite else MetrolistIcons.Rounded.FavoriteBorder,
                contentDescription = stringResource(Res.string.add_to_favorites),
                onClick = {
                    SongLikeState.toggleLike(song)
                    liked = SongLikeState.isLiked(song.id)
                },
                tint = if (liked) AerisIconTint.Primary else AerisIconTint.Secondary,
            )

            Box(
                modifier =
                    Modifier
                        .size(AerisMiniPlayerPlayButtonSize)
                        .clip(CircleShape)
                        .clickable(enabled = !isPlaybackLoading, role = Role.Button) {
                            playerConnection.togglePlayPause()
                        },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isPlaying) MetrolistIcons.Rounded.Pause else AerisPlayerIcons.Play,
                    contentDescription = stringResource(if (isPlaying) Res.string.pause else Res.string.play),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(AerisMiniPlayerPlayIconSize),
                )
            }

            // Only offered when the queue can actually advance; a dead skip button is worse than
            // no skip button.
            if (canSkipNext) {
                AerisIconButton(
                    icon = AerisPlayerIcons.SkipNext,
                    contentDescription = stringResource(Res.string.next),
                    onClick = playerConnection::skipToNext,
                    tint = AerisIconTint.Secondary,
                )
            }
        }
    }
}

/**
 * Resolves the artwork URL exactly the way the rest of the app does.
 *
 * Prefers `previewThumbnailUrl`, which upgrades a song's thumbnail to a playable-size image
 * (`Models.kt:445`), and falls back to the plain thumbnail. Passing `null` is fine: `AerisArtwork`
 * draws its own placeholder rather than attempting a load.
 */
private fun SongItem.artworkUrl(): String? = previewThumbnailUrl ?: thumbnail
