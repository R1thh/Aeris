package com.metrolist.shared.ui.icons

import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Guards the traced Aeris navigation glyphs.
 *
 * These paths are machine-traced polylines, not hand-authored curves, so the thing most likely to
 * go wrong is not the shape but the *normalisation*: every glyph must keep the same ink height,
 * must fit inside the square viewport without clipping, and must be centred. A trace that drifted
 * or a rescale that clipped would still compile and would only show up as a tab whose glyph is
 * subtly the wrong size.
 *
 * The expected values below are the measured ones: the reference video's four glyphs are
 * 75/74/78/80 px tall and 82/75/90/92 px wide, so they share a height and differ in width.
 */
class AerisNavIconsTest {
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

    private fun nodes(icon: ImageVector): List<PathNode> = collectPaths(icon.root).flatMap { it.pathData }

    /**
     * Bounds of the polyline in *viewport* space.
     *
     * The paths are authored with y offset by -960 because [materialSymbol] wraps them in
     * `addGroup(translationY = 960f)`; the group translation is read from the tree rather than
     * hard-coded, so this test keeps measuring what actually renders if that wrapper changes.
     */
    private fun bounds(icon: ImageVector): FloatArray {
        val translateY =
            collectGroups(icon.root).sumOf { it.translationY.toDouble() }.toFloat()
        val translateX =
            collectGroups(icon.root).sumOf { it.translationX.toDouble() }.toFloat()
        var minX = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        nodes(icon).forEach { node ->
            val (x, y) =
                when (node) {
                    is PathNode.MoveTo -> node.x to node.y

                    is PathNode.LineTo -> node.x to node.y

                    is PathNode.Close -> return@forEach

                    // The nav glyphs are polylines only; a curve here means a regenerated path
                    // introduced a command this test does not understand.
                    else -> throw AssertionError("unexpected path command: $node")
                }
            val vx = x + translateX
            val vy = y + translateY
            minX = minOf(minX, vx)
            maxX = maxOf(maxX, vx)
            minY = minOf(minY, vy)
            maxY = maxOf(maxY, vy)
        }
        return floatArrayOf(minX, maxX, minY, maxY)
    }

    private fun collectGroups(
        group: VectorGroup,
        into: MutableList<VectorGroup> = mutableListOf(),
    ): List<VectorGroup> {
        group.forEach { node ->
            if (node is VectorGroup) {
                into.add(node)
                collectGroups(node, into)
            }
        }
        return into
    }

    private val glyphs =
        listOf(
            "Home" to AerisNavIcons.Home,
            "Search" to AerisNavIcons.Search,
            "Library" to AerisNavIcons.Library,
            "Profile" to AerisNavIcons.Profile,
        )

    @Test
    fun `every glyph uses the same 960 viewport and an even-odd fill`() {
        glyphs.forEach { (name, icon) ->
            assertEquals(960f, icon.viewportWidth, "$name viewport width")
            assertEquals(960f, icon.viewportHeight, "$name viewport height")
            val paths = collectPaths(icon.root)
            assertEquals(1, paths.size, "$name should be a single path")
            assertEquals(
                PathFillType.EvenOdd,
                paths.first().pathFillType,
                "$name needs even-odd: its holes (lens, card slot, clef) are separate contours",
            )
        }
    }

    @Test
    fun `all four glyphs share one ink height`() {
        // The reference bar keeps a constant optical height and lets the widths differ.
        val heights = glyphs.map { (_, icon) -> bounds(icon).let { it[3] - it[2] } }
        val mean = heights.average().toFloat()
        heights.forEachIndexed { i, h ->
            assertEquals(
                mean,
                h,
                1.5f,
                "${glyphs[i].first} ink height drifted from the shared height ($mean): $h",
            )
        }
        assertTrue(mean in 820f..835f, "shared ink height should be 827 units, was $mean")
    }

    @Test
    fun `every glyph fits inside the square viewport without clipping`() {
        glyphs.forEach { (name, icon) ->
            val b = bounds(icon)
            assertTrue(b[0] >= 0f, "$name clips on the left: ${b[0]}")
            assertTrue(b[1] <= 960f, "$name clips on the right: ${b[1]}")
            assertTrue(b[2] >= 0f, "$name clips at the top: ${b[2]}")
            assertTrue(b[3] <= 960f, "$name clips at the bottom: ${b[3]}")
        }
    }

    @Test
    fun `every glyph is centred in its viewport`() {
        glyphs.forEach { (name, icon) ->
            val b = bounds(icon)
            val cx = (b[0] + b[1]) / 2f
            val cy = (b[2] + b[3]) / 2f
            assertTrue(abs(cx - 480f) < 1.5f, "$name is off-centre horizontally: cx=$cx")
            assertTrue(abs(cy - 480f) < 1.5f, "$name is off-centre vertically: cy=$cy")
        }
    }

    @Test
    fun `glyph aspects match the traced reference art`() {
        // w/h measured from the supplied PNGs; the spiral is the widest, the magnifier the
        // squarest. If a trace is regenerated and its aspect moves, the glyph changed shape.
        val expected =
            mapOf(
                "Home" to 1.1079f,
                "Search" to 1.0056f,
                "Library" to 1.1458f,
                "Profile" to 1.1596f,
            )
        glyphs.forEach { (name, icon) ->
            val b = bounds(icon)
            val aspect = (b[1] - b[0]) / (b[3] - b[2])
            assertEquals(expected.getValue(name), aspect, 0.01f, "$name aspect drifted")
        }
    }

    @Test
    fun `glyphs are polylines so the tracer output is preserved verbatim`() {
        glyphs.forEach { (name, icon) ->
            val commands = nodes(icon)
            assertTrue(commands.isNotEmpty(), "$name has no path data")
            assertTrue(
                commands.all { it is PathNode.MoveTo || it is PathNode.LineTo || it is PathNode.Close },
                "$name should be move/line/close only, found: " +
                    commands.map { it::class.simpleName }.distinct(),
            )
        }
    }
}
