package dev.justinsmith.bellcrush.workout

import dev.justinsmith.bellcrush.timer.IntervalConfig
import dev.justinsmith.bellcrush.timer.Phase
import dev.justinsmith.bellcrush.timer.WorkoutEngine
import dev.justinsmith.bellcrush.timer.WorkoutState
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.Moment
import dev.justinsmith.bellcrush.ui.bell.Press
import dev.justinsmith.bellcrush.ui.bell.StageLight
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the workout runs on says its phase from across the room, so each has a field of its own. */
class WorkoutFieldTest {
    private val config = IntervalConfig(prepSeconds = 10, workSeconds = 20, restSeconds = 10, rounds = 2, sets = 2)
        .copy(setRestSeconds = 60)

    private val states: List<WorkoutState> = generateSequence(WorkoutEngine.start(config).state) { state ->
        if (state.isDone) null else WorkoutEngine.advance(state).state
    }.toList()

    private val bell = BellBody(16.0)

    private fun field(phase: Phase, running: Boolean = true) =
        states.first { it.phase == phase }.toUiState(running = running).scene.light.field

    @Test
    fun `work is done in the bell's own light and everything else at night`() {
        assertEquals(StageLight.day(bell).field, field(Phase.Work))
        for (dark in listOf(Phase.Prep, Phase.Rest, Phase.SetRest)) {
            assertEquals(StageLight.night(bell).field, field(dark))
        }
    }

    @Test
    fun `a pause leaves the light as it is`() {
        assertEquals(StageLight.day(bell).field, field(Phase.Work, running = false))
    }

    @Test
    fun `the number falls while there is work to do and rises while there is rest`() {
        fun press(phase: Phase) = states.first { it.phase == phase }.toUiState(running = true).scene.press
        assertEquals(Press.Waiting, press(Phase.Prep))
        assertEquals(Press.Down, press(Phase.Work))
        assertEquals(Press.Up, press(Phase.Rest))
        assertEquals(Press.Up, press(Phase.SetRest))
    }

    @Test
    fun `the stage never shows more time than the clock as an interval turns`() {
        val work = states.first { it.phase == Phase.Work }.toUiState(running = true)
        // The interval has just turned, and the share left is still the last one's: next to nothing.
        assertEquals(20f, stageSecondsLeft(work, progress = 0.004f))
        val ending = work.copy(secondsLeft = 1)
        // The share is the next interval's already: all of it.
        assertEquals(0f, stageSecondsLeft(ending, progress = 1f))
        assertEquals(0.5f, stageSecondsLeft(ending, progress = 0.025f))
    }

    @Test
    fun `the bell has a word for each moment and the last round is its own`() {
        val work = states.filter { it.phase == Phase.Work }.map { it.toUiState(running = true).moment.first }
        assertEquals(listOf(Moment.Work, Moment.Work, Moment.Work, Moment.Last), work)
        assertEquals(Moment.Held, states.first().toUiState(running = false).moment.first)
        assertEquals(Moment.LongRest, states.first { it.phase == Phase.SetRest }.toUiState(running = true).moment.first)
    }
}
