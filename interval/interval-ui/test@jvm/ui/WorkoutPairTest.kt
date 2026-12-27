package dev.justinsmith.bellcrush.ui

import dev.justinsmith.bellcrush.timer.Block
import dev.justinsmith.bellcrush.timer.IntervalConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** An interval workout as its work, its rest and its rounds, where it is one round over and over. */
class WorkoutPairTest {
    private val tabata = IntervalConfig(workSeconds = 20, restSeconds = 10, rounds = 8)

    @Test
    fun `one round over and over is its work and rest and how many times`() =
        assertEquals(WorkRest(work = 20, rest = 10, rounds = 8), tabata.pair)

    @Test
    fun `a shape with more to it than one round is no pair`() {
        assertNull(tabata.copy(restSeconds = 0).pair, "no rest")
        assertNull(tabata.copy(sets = 2, setRestSeconds = 60).pair, "sets")
        assertNull(tabata.copy(then = listOf(Block(workSeconds = 45, restSeconds = 15, rounds = 3))).pair, "blocks")
    }

    @Test
    fun `work and rest are as wide as they are long and never too narrow for their number`() {
        assertEquals(2f / 3f, WorkRest(20, 10, 8).share(least = 0.3f))
        assertEquals(0.3f, WorkRest(5, 300, 8).share(least = 0.3f))
        assertEquals(0.7f, WorkRest(300, 5, 8).share(least = 0.3f))
    }

    @Test
    fun `the bars are the work and the rests in turn with no get-ready`() {
        val bars = artBars(tabata.copy(prepSeconds = 10, rounds = 2))
        assertEquals(listOf(ArtBar(20f, true), ArtBar(10f, false), ArtBar(20f, true)), bars)
    }
}
