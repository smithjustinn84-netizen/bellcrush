package dev.justinsmith.lift.ui.demo

import dev.justinsmith.bellcrush.ui.ExerciseRep
import dev.justinsmith.bellcrush.ui.RepBench
import dev.justinsmith.bellcrush.ui.RepFacing
import dev.justinsmith.bellcrush.ui.RepRail
import dev.justinsmith.bellcrush.ui.athlete.heightsOffFloor
import dev.justinsmith.lift.domain.BuiltInExercise
import kotlin.test.Test
import kotlin.test.assertTrue

/** Every exercise's athlete is on what is under it all through the rep, neither over the floor nor in it. */
class GroundedTest {
    private val moments = List(STEPS + 1) { it / STEPS.toFloat() }
    private val reps = BuiltInExercise.entries.mapNotNull { exercise -> exercise.rep?.let { exercise to it } }

    @Test
    fun `seen from the side something of the athlete is always on the floor`() {
        for ((exercise, rep) in reps) {
            if (rep.facing != RepFacing.Side || rep.isOffFloor || exercise == BuiltInExercise.ShoulderRoll) continue
            val highest = rep.heightsOffFloor(moments).max()
            assertTrue(highest < CLOSE, "$exercise floats $highest over the floor")
        }
    }

    @Test
    fun `nothing of an athlete seen level goes into the floor`() {
        for ((exercise, rep) in reps) {
            // Lying on its side the clamshell's lower arm is under the head, and sinks in the mat.
            if (rep.facing == RepFacing.Above || exercise == BuiltInExercise.BandClamshell) continue
            val lowest = rep.heightsOffFloor(moments).min()
            assertTrue(lowest > -CLOSE, "$exercise is ${-lowest} in the floor")
        }
    }

    @Test
    fun `a pull-up hangs clear of the floor and a step-up ends on its box`() {
        val hanging = BuiltInExercise.PullUp.rep!!.heightsOffFloor(moments)
        assertTrue(hanging.min() > CLOSE, "It hangs ${hanging.min()} over the floor")
        val box = StepUpDemo.props.filterIsInstance<RepBench>().single()
        val highest = StepUpDemo.heightsOffFloor(moments).max()
        assertTrue(highest in box.height - CLOSE..box.height + CLOSE, "It stands $highest up on a ${box.height} box")
    }

    /** Hung from a bar, or stepping up on a box. */
    private val ExerciseRep.isOffFloor get() = props.any { it is RepRail || (it is RepBench && it.box) }

    private companion object {
        const val STEPS = 24

        /** As near the floor as looks to be on it, in standing heights: 3 cm. */
        const val CLOSE = 0.0185f
    }
}
