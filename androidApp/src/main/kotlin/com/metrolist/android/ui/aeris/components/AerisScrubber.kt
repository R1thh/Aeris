/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Caller-controlled playback scrubber for the Aeris design system ("Midnight Slate").
 *
 * Source of truth: `docs/stitch-handoff/DESIGN_SYSTEM.md` §9.2, the recovered Now Playing
 * references, and the repository's existing Material 3 playback slider convention.
 *
 * The API uses milliseconds for both [positionMs] and [durationMs]. Invalid positions are
 * clamped to the valid duration range; a non-positive duration renders zero progress and does
 * not emit a seek callback because there is no meaningful target position.
 *
 * This component owns no playback state. It does not read PlayerConnection, start a timer, animate
 * playback, or invoke a playback service. The caller supplies the current value and receives the
 * requested position through [onPositionChange].
 */

package com.metrolist.android.ui.aeris.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * A caller-controlled Aeris playback scrubber.
 *
 * Material 3 supplies the slider's tap/drag handling and accessibility range semantics. The
 * callback is emitted with a clamped millisecond position for every interaction update.
 *
 * @param positionMs Current playback position in milliseconds.
 * @param durationMs Total duration in milliseconds. Non-positive values render zero progress and
 *   disable seeking callbacks safely.
 * @param onPositionChange Receives the requested position in milliseconds while tapping or
 *   dragging. The caller remains responsible for performing the actual seek.
 * @param modifier Layout modifier applied to the slider. The slider keeps a 48dp minimum touch
 *   target unless the caller overrides it.
 * @param enabled Whether tapping, dragging and keyboard accessibility actions are enabled.
 */
@Composable
fun AerisScrubber(
    positionMs: Long,
    durationMs: Long,
    onPositionChange: (Long) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val safeDurationMs = durationMs.coerceAtLeast(0L)
    val safePositionMs =
        if (safeDurationMs > 0L) {
            positionMs.coerceIn(0L, safeDurationMs)
        } else {
            0L
        }
    val progress =
        if (safeDurationMs > 0L) {
            safePositionMs.toFloat() / safeDurationMs.toFloat()
        } else {
            0f
        }

    Slider(
        value = progress,
        onValueChange = { fraction ->
            if (safeDurationMs > 0L) {
                onPositionChange((fraction.coerceIn(0f, 1f) * safeDurationMs).toLong())
            }
        },
        modifier = modifier,
        enabled = enabled,
        colors =
            SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.inverseSurface,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                disabledThumbColor = MaterialTheme.colorScheme.inverseSurface,
                disabledActiveTrackColor = MaterialTheme.colorScheme.primary,
                disabledInactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
            ),
    )
}
