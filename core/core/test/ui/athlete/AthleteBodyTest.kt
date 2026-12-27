package dev.justinsmith.bellcrush.ui.athlete

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What `tools/athlete3d` packs is a whole athlete once it is unpacked and mirrored. */
class AthleteBodyTest {
    private val body = AthleteBody.shared.solid

    private fun across(pane: Int) = (0..3).map { body.points[3 * body.panes[4 * pane + it] + 2] }

    private fun panesOf(vararg stuff: Stuff) = (0..<body.paneCount).filter { pane ->
        stuff.any { it.ordinal == body.stuff[pane].toInt() }
    }

    @Test
    fun `every corner is turned by bones it has and by no more or less than all of them`() {
        val shares = checkNotNull(body.shares)
        val bones = checkNotNull(body.bones)
        for (v in 0..<body.pointCount) {
            assertEquals(1f, (0..3).map { shares[4 * v + it] }.sum(), absoluteTolerance = 0.001f, "Corner $v")
            assertTrue((0..3).all { bones[4 * v + it] in 0..<Bone.ATHLETE }, "Corner $v has a bone there is none of")
        }
        assertTrue(body.panes.all { it in 0..<body.pointCount })
    }

    @Test
    fun `it stands a height tall on the floor`() {
        val heights = (0..<body.pointCount).map { body.points[3 * it + 1] }
        assertEquals(0f, heights.min(), absoluteTolerance = 0.005f)
        assertEquals(1f, heights.max(), absoluteTolerance = 0.02f)
    }

    @Test
    fun `the watch is on the left wrist alone and all else but the hair is the same both sides`() {
        val watch = panesOf(Stuff.Watch, Stuff.Strap)
        assertTrue(watch.isNotEmpty(), "There is no watch")
        // Its right is toward the eye.
        watch.forEach { pane -> assertTrue(across(pane).all { it < 0f }, "Part of a watch is on the right") }
        listOf(Stuff.Skin, Stuff.Tank, Stuff.Shorts, Stuff.Shoe, Stuff.Eye).forEach { stuff ->
            val sides = panesOf(stuff).map { across(it).average() }.filter { abs(it) > 1e-4 }
            assertEquals(sides.count { it > 0 }, sides.count { it < 0 }, "$stuff")
        }
    }

    @Test
    fun `only the brims of clothes and what lies on the skin have an open edge`() {
        val closed = setOf(Stuff.Hair, Stuff.Midsole, Stuff.Outsole, Stuff.Tongue).map { it.ordinal }
        val open = (body.edges.indices step Solid.EDGE).filter { body.edges[it + 3] < 0 }
            .filter { body.stuff[body.edges[it + 2] / 2].toInt() in closed }
        assertEquals(emptyList(), open.map { Stuff.entries[body.stuff[body.edges[it + 2] / 2].toInt()] })
    }
}
