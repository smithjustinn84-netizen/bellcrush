package dev.justinsmith.bellcrush.history

import dev.justinsmith.bellcrush.fakes.TODAY
import dev.justinsmith.lift.domain.LiftSession
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.ProgramId
import dev.justinsmith.lift.domain.SetLog
import dev.justinsmith.lift.domain.program
import kotlin.test.Test
import kotlin.test.assertEquals

/** The bell a day still to do has on the week and the calendar: the one its day of the program is known by. */
class ProgramBellTest {
    private val day = program(ProgramId.PressLadders).day(1)
    private val lifted = SetLog(1, day.blocks.first().exercise, Load.Bell(28.0), reps = 5, side = null, 0)
    private val lifting = Lifting(
        sessions = listOf(LiftSession("a", 0, 1, "Press", listOf(lifted))),
        programDay = day,
        inProgress = false,
    )

    private fun cell(epochDay: Long, state: DayState = DayState.Rest, bellKg: Double? = null) =
        DayCell(epochDay, weekday = 1, dayOfMonth = 1, state = state, seconds = 0, today = false, bellKg = bellKg)

    private fun lift(epochDay: Long, planId: Long? = null) =
        UpNextItem.Lift(epochDay, HistoryDay.Today, day, planId = planId, minutes = 15)

    @Test
    fun `a day the program falls on has the bell it was last lifted with`() {
        val days = listOf(cell(TODAY), cell(TODAY + 1)).withProgramDay(listOf(lift(TODAY)), lifting)
        assertEquals(listOf(DayState.Planned, DayState.Rest), days.map { it.state })
        assertEquals(listOf(28.0, null), days.map { it.bellKg })
    }

    @Test
    fun `a plan of the program's day has it too and what is done keeps its own`() {
        val week = listOf(cell(TODAY, DayState.Done, bellKg = 16.0), cell(TODAY + 1, DayState.Planned))
        val days = week.withProgramDay(listOf(lift(TODAY, planId = 1), lift(TODAY + 1, planId = 2)), lifting)
        assertEquals(listOf(16.0, 28.0), days.map { it.bellKg })
    }
}
