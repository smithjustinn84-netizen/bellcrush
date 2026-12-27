package dev.justinsmith.bellcrush.ui.bell

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val TOP = 1.1f

class CrushTest {
    private val weights = listOf(8.0, 16.0, 24.0, 32.0, 48.0)

    private fun work(kg: Double, left: Float, of: Int = 30, still: Boolean = false) =
        crush(BellBody(kg), Press.Down, left, of, TOP, still)

    private fun rest(kg: Double, left: Float, of: Int = 30) = crush(BellBody(kg), Press.Up, left, of, TOP)

    private fun end(kg: Double, gone: Float, still: Boolean = false) =
        crush(BellBody(kg), Press.Dropped, DROP_SECONDS - gone, DROP_SECONDS, TOP, still)

    @Test
    fun `work presses the number down second by second and never lets it back up`() {
        for (kg in weights) {
            val heights = (0..300).map { work(kg, 30f - it / 10f).height }
            assertEquals(TOP, heights.first(), 0.001f)
            for ((before, after) in heights.zipWithNext()) {
                assertTrue(
                    after <= before + 0.0001f,
                    "$kg kg: $before, $after",
                )
            }
            assertTrue(heights.last() < 0.12f, "$kg kg ends on ${heights.last()}")
        }
    }

    @Test
    fun `rest lets the number up from the bar it was pressed to`() {
        for (kg in weights) {
            assertEquals(BAR, rest(kg, 30f).height, 0.001f)
            assertEquals(1f, rest(kg, 30f).shut)
            assertTrue(rest(kg, 15f).height > rest(kg, 28f).height)
            assertTrue(rest(kg, 0.2f).height > TOP * 0.9f)
        }
    }

    @Test
    fun `each of the last three seconds and the end is a landing on the second`() {
        for (kg in listOf(8.0, 16.0, 24.0, 32.0)) {
            for (second in 0..LANDINGS) {
                assertTrue(work(kg, second + 0.2f).lift > 0f, "$kg kg is up before $second")
                assertEquals(0f, work(kg, second + 0.001f).lift, 0.01f, "$kg kg is down at $second")
            }
            assertEquals(0f, work(kg, 12.2f).lift, "$kg kg stays put till then")
        }
    }

    @Test
    fun `the heavier it is the less it leaves the number and a 48 never does`() {
        val highest = weights.map { kg -> (0..40).maxOf { work(kg, 3f + it / 40f).lift } }
        for ((lighter, heavier) in highest.zipWithNext()) assertTrue(heavier < lighter, "$highest")
        assertEquals(0f, highest.last())
        assertTrue((0..40).any { abs(work(48.0, 3f + it / 40f).pose.roll) > 0.05f }, "it tips one edge instead")
    }

    @Test
    fun `at the end a light one comes up off what it landed on and a heavy one is simply there`() {
        fun hops(kg: Double) = (0..190).map { end(kg, DROP_LANDS + it / 100f).lift > 0.005f }
            .zipWithNext().count { (before, after) -> !before && after }
        assertEquals(listOf(2, 1, 0, 0, 0), weights.map(::hops))
        for (kg in weights) {
            assertEquals(0f, end(kg, 0f).lift, "$kg kg starts where the last round left it")
            assertTrue(end(kg, DROP_LANDS / 2).lift in 0.15f..0.35f, "$kg kg is thrown and stays in sight")
            assertEquals(0f, end(kg, DROP_LANDS).lift, 0.02f)
        }
    }

    @Test
    fun `the heavier it is the further it presses what it landed on for good`() {
        val heights = weights.map { end(it, 3f).height }
        for ((lighter, heavier) in heights.zipWithNext()) assertTrue(heavier < lighter, "$heights")
    }

    @Test
    fun `with less motion nothing leaves the number and nothing shakes`() {
        for (kg in weights) {
            for (step in 0..60) {
                val at = work(kg, 6f - step / 10f, still = true)
                assertEquals(0f, at.lift)
                assertEquals(0f, at.jolt)
            }
            assertEquals(0f, end(kg, 0f, still = true).lift)
        }
    }

    @Test
    fun `asleep through a rest it wakes for the last three seconds`() {
        assertEquals(1f, rest(24.0, 20f).pose.lidLeft, 0.01f)
        assertEquals(0f, rest(24.0, 2.5f).pose.lidLeft, 0.01f)
    }

    @Test
    fun `a time over a minute is minutes and seconds and one under it seconds alone`() {
        assertEquals("20:00", stageFigures(1200))
        assertEquals("1:05", stageFigures(65))
        assertEquals("1:00", stageFigures(60))
        assertEquals("59", stageFigures(59))
        assertEquals("5", stageFigures(5))
    }
}
