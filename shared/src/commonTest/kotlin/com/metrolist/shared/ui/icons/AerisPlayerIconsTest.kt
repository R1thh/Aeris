package com.metrolist.shared.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Guards the hand-built Aeris player glyphs.
 *
 * These three icons are the only paths in the project that use SVG arc commands (`A`). Every
 * Material Symbols file is lines and quadratics only, so an arc that [PathParser] misreads
 * would still compile and would only show up as a malformed triangle at runtime.
 *
 * The radii and proportions were fitted to the reference art by maximising IoU, and the final
 * path strings were re-rendered through an SVG engine and compared back to the reference:
 * IoU 0.980 for play, 0.987 for skip. The bounds asserted here are what that fitting produced,
 * so a regenerated path that drifts from the reference fails instead of shipping.
 *
 * The bounds are computed by reconstructing each arc as a circle and sampling it, because the
 * extremes of a rounded corner bulge past the tangent points — measuring only the endpoints
 * would understate the glyph height by about 2%.
 */
class AerisPlayerIconsTest {
    /** Walks the vector tree; addGroup() nests paths one level down, so a flat filter misses them. */
    private fun collectPaths(
        group: VectorGroup,
        into: MutableList<VectorPath> = mutableListOf(),
    ): List<VectorPath> {
        group.forEach { node ->
            when (node) {
                is VectorPath -> into.add(node)
                is VectorGroup -> collectPaths(node, into)
                else -> Unit
            }
        }
        return into
    }

    private fun pathNodes(icon: ImageVector): List<PathNode> = collectPaths(icon.root).flatMap { it.pathData }

    private fun arcs(icon: ImageVector): List<PathNode.ArcTo> = pathNodes(icon).filterIsInstance<PathNode.ArcTo>()

    /**
     * Every point on the outline, with arcs sampled. The icons use circular arcs only
     * (`rx == ry`, no rotation), so the endpoint-to-centre conversion reduces to circle maths.
     */
    private fun outlinePoints(icon: ImageVector): List<Pair<Float, Float>> {
        val points = mutableListOf<Pair<Float, Float>>()
        var curX = 0f
        var curY = 0f
        pathNodes(icon).forEach { node ->
            when (node) {
                is PathNode.MoveTo -> {
                    points += node.x to node.y
                    curX = node.x
                    curY = node.y
                }

                is PathNode.LineTo -> {
                    points += node.x to node.y
                    curX = node.x
                    curY = node.y
                }

                is PathNode.ArcTo -> {
                    assertEquals(
                        node.horizontalEllipseRadius,
                        node.verticalEllipseRadius,
                        0.01f,
                        "glyph corners are circular; a distorted arc would change the silhouette",
                    )
                    val r = node.horizontalEllipseRadius
                    val x1 = curX
                    val y1 = curY
                    val x2 = node.arcStartX
                    val y2 = node.arcStartY
                    val halfDx = (x1 - x2) / 2f
                    val halfDy = (y1 - y2) / 2f
                    val d2 = halfDx * halfDx + halfDy * halfDy
                    val f = if (d2 > 0f) sqrt(((r * r - d2) / d2).coerceAtLeast(0f)) else 0f
                    val sign = if (node.isMoreThanHalf != node.isPositiveArc) 1f else -1f
                    val cx = f * halfDy * sign + (x1 + x2) / 2f
                    val cy = -f * halfDx * sign + (y1 + y2) / 2f
                    val a1 = atan2(y1 - cy, x1 - cx)
                    var sweep = atan2(y2 - cy, x2 - cx) - a1
                    if (node.isPositiveArc && sweep < 0f) sweep += 2f * PI.toFloat()
                    if (!node.isPositiveArc && sweep > 0f) sweep -= 2f * PI.toFloat()
                    val steps = 64
                    for (k in 0..steps) {
                        val a = a1 + sweep * k / steps
                        points += (cx + r * cos(a)) to (cy + r * sin(a))
                    }
                    curX = x2
                    curY = y2
                }

                // The glyphs use only move/line/arc; anything else would be a parser surprise.
                else -> {}
            }
        }
        return points
    }

    private fun bounds(icon: ImageVector): FloatArray {
        val pts = outlinePoints(icon)
        return floatArrayOf(
            pts.minOf { it.first },
            pts.maxOf { it.first },
            pts.minOf { it.second },
            pts.maxOf { it.second },
        )
    }

    @Test
    fun `play glyph parses its arcs and keeps the fitted proportions`() {
        val icon = AerisPlayerIcons.Play
        assertEquals(960f, icon.viewportWidth)
        assertEquals(960f, icon.viewportHeight)

        // Three corners, three arcs. If PathParser dropped the arc commands this is what breaks.
        assertEquals(3, arcs(icon).size, "play has three rounded corners")

        val b = bounds(icon)
        val width = b[1] - b[0]
        val height = b[3] - b[2]
        assertEquals(0.825f, width / height, 0.01f, "play aspect must stay at the fitted 0.825")
        assertEquals(560f, height, 2f, "play height must match the Material glyph it replaces")
    }

    @Test
    fun `skip glyph parses its arcs and keeps the fitted proportions`() {
        val icon = AerisPlayerIcons.SkipNext

        // Two overlapping triangles, three rounded corners each.
        assertEquals(6, arcs(icon).size, "skip is two triangles")

        val b = bounds(icon)
        val width = b[1] - b[0]
        val height = b[3] - b[2]
        assertEquals(1.4848f, width / height, 0.02f, "skip aspect must stay at the fitted 1.4848")
        assertEquals(480f, height, 2f, "skip height must match the Material glyph it replaces")
    }

    @Test
    fun `previous is an exact mirror of next`() {
        val next = bounds(AerisPlayerIcons.SkipNext)
        val prev = bounds(AerisPlayerIcons.SkipPrevious)
        assertEquals(next[1] - next[0], prev[1] - prev[0], 1f, "mirroring must not change width")
        // Mirroring maps x to 960 - x, so the two bounding boxes must add up to the viewport.
        assertEquals(960f, prev[0] + next[1], 1f)
        assertEquals(960f, prev[1] + next[0], 1f)
        assertTrue(
            abs(prev[2] - next[2]) < 0.5f && abs(prev[3] - next[3]) < 0.5f,
            "mirroring must not move anything vertically",
        )
        assertTrue(hypot(next[1] - next[0], next[3] - next[2]) > 1f, "sanity: glyph must have area")
    }
}
