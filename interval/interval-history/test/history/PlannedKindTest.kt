package dev.justinsmith.interval.history

import dev.justinsmith.interval.fakes.FixedTimestampFormatter
import dev.justinsmith.interval.model.PlanSchedule
import dev.justinsmith.interval.model.PlanWorkout
import dev.justinsmith.interval.model.PlannedWorkout
import dev.justinsmith.interval.model.Sport
import dev.justinsmith.interval.timer.IntervalConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** What a day still to come has on it, which its tile on the week draws. */
class PlannedKindTest {
    private val tabata = PlanWorkout.Interval("Tabata", IntervalConfig(workSeconds = 20, restSeconds = 10, rounds = 8))
    private val bjj = PlanWorkout.SportDay(Sport.Bjj)

    private fun kindOn(vararg plans: Pair<PlanWorkout, PlanState>) = FixedTimestampFormatter.dayCell(
        TrainingDay(
            epochDay = 0,
            isToday = false,
            plans = plans.map { (workout, state) ->
                DayPlan(PlannedWorkout(1, workout, PlanSchedule.Once(0)), state)
            },
            workouts = emptyList(),
            liftWorkouts = emptyList(),
            sports = emptyList(),
        ),
    ).planned

    @Test
    fun `a day is drawn as the training on it before the sport beside it`() {
        assertEquals(WorkoutKind.Conditioning, kindOn(bjj to PlanState.Open, tabata to PlanState.Open))
        assertEquals(WorkoutKind.Strength, kindOn(PlanWorkout.Lift.ProgramDay to PlanState.Open))
    }

    @Test
    fun `a day with only a sport on it or with nothing left to do has no kind of its own`() {
        assertNull(kindOn(bjj to PlanState.Open))
        assertNull(kindOn(tabata to PlanState.Done))
        assertNull(kindOn())
    }
}
