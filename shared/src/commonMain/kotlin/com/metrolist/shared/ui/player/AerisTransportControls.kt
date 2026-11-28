/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.shared.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.loading
import com.metrolist.shared.generated.resources.menu_repeat_all
import com.metrolist.shared.generated.resources.menu_repeat_off
import com.metrolist.shared.generated.resources.menu_repeat_one
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.generated.resources.repeat
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.model.RepeatMode
import com.metrolist.shared.ui.icons.AerisPlayerIcons
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.tv.tvFocusHighlight
import org.jetbrains.compose.resources.stringResource

private val SideButtonSize = 80.dp
private val PlayButtonSize = 100.dp
private val TransportRowMaxWidth = 480.dp

/**
 * Aeris transport row: three bare white glyphs on the artwork — previous, play/pause, next.
 * Shuffle and repeat stay wired to the queue but are no longer drawn here; the poster reference has no pills.
 */
@Composable
internal fun AerisTransportControls(
    isPlaying: Boolean,
    isLoading: Boolean,
    onTogglePlay: () -> Unit,
    onSkipPrevious: (() -> Unit)?,
    onSkipNext: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isShuffled: Boolean = false,
    onToggleShuffle: (() -> Unit)? = null,
    repeatMode: RepeatMode = RepeatMode.OFF,
    onToggleRepeat: (() -> Unit)? = null,
    showLoadingIndicator: Boolean = true,
    playPauseFocusRequester: FocusRequester? = null,
) {
    val glyph = MaterialTheme.colorScheme.onSurface
    val loadingText = stringResource(Res.string.loading)

    // Staggered entrance: the row settles a beat after the sheet starts expanding, like the reference.
    AnimatedVisibility(
        visibleState = remember { MutableTransitionState(false).apply { targetState = true } },
        enter =
            fadeIn(
                tween(durationMillis = 260, delayMillis = 120),
            ) + scaleIn(initialScale = 0.92f, animationSpec = spring(stiffness = 180f)),
    ) {
        Row(
            modifier =
                modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .widthIn(max = TransportRowMaxWidth),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BareIconButton(onClick = onSkipPrevious, size = SideButtonSize, tint = glyph) {
                Icon(
                    imageVector = AerisPlayerIcons.SkipPrevious,
                    contentDescription = stringResource(Res.string.previous),
                    modifier = Modifier.size(64.dp),
                    tint = glyph,
                )
            }

            val playInteraction = remember { MutableInteractionSource() }
            val playPressed by playInteraction.collectIsPressedAsState()
            val playScale by animateFloatAsState(
                targetValue = if (playPressed) 0.92f else 1f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 800f),
                label = "playPressScale",
            )
            IconButton(
                onClick = onTogglePlay,
                interactionSource = playInteraction,
                modifier =
                    Modifier
                        .size(PlayButtonSize)
                        .scale(playScale)
                        .tvFocusHighlight(CircleShape)
                        .then(
                            if (playPauseFocusRequester != null) Modifier.focusRequester(playPauseFocusRequester) else Modifier,
                        ),
                shapes = IconButtonDefaults.shapes(shape = CircleShape),
            ) {
                if (isLoading && showLoadingIndicator) {
                    LoadingIndicator(
                        modifier =
                            Modifier
                                .size(30.dp)
                                .semantics { contentDescription = loadingText },
                        color = glyph,
                    )
                } else {
                    // Icon cross-fades with a small scale pop instead of snapping between two glyphs.
                    AnimatedContent(
                        targetState = isPlaying,
                        transitionSpec = {
                            (fadeIn(tween(140)) + scaleIn(initialScale = 0.55f, animationSpec = spring(stiffness = 700f))) togetherWith
                                fadeOut(tween(90))
                        },
                        label = "playPauseIcon",
                    ) { playing ->
                        Icon(
                            imageVector = if (playing) MetrolistIcons.Rounded.Pause else AerisPlayerIcons.Play,
                            contentDescription = stringResource(if (playing) Res.string.pause else Res.string.play),
                            modifier = Modifier.size(78.dp),
                            tint = glyph,
                        )
                    }
                }
            }

            BareIconButton(onClick = onSkipNext, size = SideButtonSize, tint = glyph) {
                Icon(
                    imageVector = AerisPlayerIcons.SkipNext,
                    contentDescription = stringResource(Res.string.next),
                    modifier = Modifier.size(64.dp),
                    tint = glyph,
                )
            }
        }
    }
}

@Composable
private fun BareIconButton(
    onClick: (() -> Unit)?,
    size: androidx.compose.ui.unit.Dp,
    tint: Color,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
        label = "skipPressScale",
    )
    IconButton(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        interactionSource = interactionSource,
        colors = IconButtonDefaults.iconButtonColors(contentColor = tint, disabledContentColor = tint.copy(alpha = 0.4f)),
        modifier =
            Modifier
                .size(size)
                .scale(pressScale)
                .tvFocusHighlight(CircleShape),
        shapes = IconButtonDefaults.shapes(shape = CircleShape),
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}
