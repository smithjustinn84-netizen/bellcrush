package dev.justinsmith.lift.session

import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.lift.domain.BuiltInExercise
import dev.justinsmith.lift.domain.LiftSession
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.SetLog
import kotlin.test.Test
import kotlin.test.assertEquals

/** The sets behind, as the stage has them on the floor. */
class SessionPileTest {

    private val coach = BellBody(16.0)

    private fun session(vararg loads: Load) = LiftSession(
        uid = "s",
        startedAtEpochMillis = 0,
        finishedAtEpochMillis = null,
        title = "Day 1",
        sets = loads.mapIndexed { i, load -> SetLog(i.toLong(), BuiltInExercise.TwoHandSwing, load, 5, null, 0) },
    )

    @Test
    fun `each set is a bar of the bell it was done with and the coach's where it had none`() {
        val pile = session(Load.Bell(24.0), Load.Mat, Load.Bell(12.0)).pile(coach)
        assertEquals(3, pile.done)
        assertEquals(listOf(BellBody(24.0), coach, BellBody(12.0)), pile.bells)
    }

    @Test
    fun `a day of more sets than a pile has room for makes room for all of them from the first`() {
        val short = session(Load.Mat).pile(coach, of = 5)
        val long = session(Load.Mat).pile(coach, of = 30)
        assertEquals(12, short.of)
        assertEquals(30, long.of)
    }

    @Test
    fun `a session not yet begun has none`() {
        assertEquals(0, null.pile(coach).done)
    }
}
