package com.metrolist.shared.ui.utils

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.metrolist.shared.ui.navigation.LocalRootContentActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

val LocalScrollRevealEnabled = staticCompositionLocalOf { false }

private data class RevealViewport(
    val enteringForward: Boolean,
    val visibleKeys: Set<Any>,
)

@Composable
fun rememberScrollReveal(state: LazyListState): State<Map<Any, Float>>? =
    rememberScrollReveal(state) {
        val layout = state.layoutInfo
        val bottom = layout.viewportEndOffset - layout.afterContentPadding
        RevealViewport(
            enteringForward = state.isScrollInProgress && state.lastScrolledForward,
            visibleKeys = layout.visibleItemsInfo.filter { it.offset < bottom }.mapTo(mutableSetOf()) { it.key },
        )
    }

@Composable
fun rememberScrollReveal(
    state: LazyGridState,
    enabled: Boolean = true,
): State<Map<Any, Float>>? =
    if (enabled) {
        rememberScrollReveal(state) {
            val layout = state.layoutInfo
            val bottom = layout.viewportEndOffset - layout.afterContentPadding
            RevealViewport(
                enteringForward = state.isScrollInProgress && state.lastScrolledForward,
                visibleKeys = layout.visibleItemsInfo.filter { it.offset.y < bottom }.mapTo(mutableSetOf()) { it.key },
            )
        }
    } else {
        null
    }

@Composable
private fun rememberScrollReveal(
    state: Any,
    viewport: () -> RevealViewport,
): State<Map<Any, Float>>? {
    if (!LocalScrollRevealEnabled.current || !LocalRootContentActive.current) return null
    val scale = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
    if (scale <= 0f) return null
    val progress = remember(state, scale) { mutableStateOf(emptyMap<Any, Float>()) }
    LaunchedEffect(state, scale) {
        var previousKeys: Set<Any>? = null
        var frameJob: Job? = null
        val startTimes = mutableMapOf<Any, Long?>()
        val durationNanos = 220_000_000L * scale
        snapshotFlow { viewport() }.collect { current ->
            startTimes.keys.retainAll(current.visibleKeys)
            val previous = previousKeys
            if (current.enteringForward && previous?.isNotEmpty() == true) {
                current.visibleKeys.forEach { key ->
                    if (key !in previous) startTimes[key] = null
                }
            }
            previousKeys = current.visibleKeys

            progress.value = startTimes.keys.associateWith { progress.value[it] ?: 0f }
            if (startTimes.isNotEmpty() && frameJob?.isActive != true) {
                frameJob =
                    launch {
                        // One frame loop advances the items currently entering this list.
                        while (startTimes.isNotEmpty()) {
                            withFrameNanos { now ->
                                progress.value =
                                    buildMap {
                                        val iterator = startTimes.iterator()
                                        while (iterator.hasNext()) {
                                            val entry = iterator.next()
                                            val start = entry.value ?: now.also(entry::setValue)
                                            val fraction = (now - start) / durationNanos
                                            if (fraction >= 1f) {
                                                iterator.remove()
                                            } else {
                                                put(entry.key, FastOutSlowInEasing.transform(fraction.coerceIn(0f, 1f)))
                                            }
                                        }
                                    }
                            }
                        }
                    }
            }
        }
    }
    return progress
}

fun Modifier.scrollReveal(
    reveal: State<Map<Any, Float>>?,
    key: Any,
): Modifier =
    if (reveal == null) {
        this
    } else {
        graphicsLayer {
            val progress = reveal.value[key] ?: 1f
            alpha = progress
            translationY = 18.dp.toPx() * (1f - progress)
        }
    }
