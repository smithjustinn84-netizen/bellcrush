package dev.justinsmith.lift.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The load a program's day is known by, whose colour its poster is in. */
class LeadLoadTest {
    private fun day(vararg blocks: Block) = ProgramDay(
        program = Program(ProgramKey.Custom("p"), days = listOf(blocks.toList()), daysPerWeek = 3, weeks = 4),
        number = 1,
        week = 1,
        blocks = blocks.toList(),
    )

    @Test
    fun `a day is known by its first lift with a weight in it`() {
        val day = day(
            Block(BuiltInExercise.PushUp, rounds = 3, reps = 10),
            Block(BuiltInExercise.GobletSquat, rounds = 3, reps = 10, load = Load.Bell(24.0)),
            Block(BuiltInExercise.TwoHandSwing, rounds = 5, reps = 10, load = Load.Bell(32.0)),
        )
        assertEquals(Load.Bell(24.0), day.leadLoad(history = emptyList(), owned = listOf(16.0, 24.0, 32.0)))
    }

    @Test
    fun `a day the plan gives no weight starts with a bell the user owns`() {
        val day = day(Block(BuiltInExercise.TwoHandSwing, rounds = 5, reps = 10))
        val load = day.leadLoad(history = emptyList(), owned = listOf(20.0))
        assertEquals(Load.Bell(20.0), load)
    }

    @Test
    fun `the bell to begin with is a 16 or the next one up or the heaviest of lighter ones`() {
        assertEquals(16.0, openingBellKg(listOf(12.0, 16.0, 24.0)))
        assertEquals(20.0, openingBellKg(listOf(24.0, 20.0)))
        assertEquals(12.0, openingBellKg(listOf(8.0, 12.0)))
        assertEquals(DEFAULT_BELL_KG, openingBellKg(emptyList()))
    }

    @Test
    fun `a day of bodyweight alone has none`() {
        val day = day(Block(BuiltInExercise.PushUp, rounds = 3, reps = 10))
        assertNull(day.leadLoad(history = emptyList(), owned = listOf(16.0)))
    }
}
