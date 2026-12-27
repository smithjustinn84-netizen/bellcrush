package dev.justinsmith.bellcrush.ui.athlete

import dev.justinsmith.bellcrush.ui.BodyFrame
import dev.justinsmith.bellcrush.ui.BodyPose
import dev.justinsmith.bellcrush.ui.BodyProportions
import dev.justinsmith.bellcrush.ui.ExerciseKeyframe
import dev.justinsmith.bellcrush.ui.ExerciseRep
import dev.justinsmith.bellcrush.ui.KettlebellReps
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The athlete stands where a rep's own joints are, on the floor, with limbs as long as they are. */
class AthletePoseTest {
    private val reps = mapOf(
        "swing" to KettlebellReps.Swing,
        "clean" to KettlebellReps.Clean,
        "snatch" to KettlebellReps.Snatch,
        "goblet squat" to KettlebellReps.GobletSquat,
        "get-up" to KettlebellReps.GetUp,
        "clean and press" to KettlebellReps.CleanAndPress,
    )

    private class Stood(val rep: ExerciseRep) {
        val rig = AthleteRig(AthleteBody.shared, Bones(Bone.ATHLETE))
        val pose = AthletePose(rep, rig)
        val frame = BodyFrame()
        private val angles = FloatArray(BodyPose.JOINTS)

        fun at(progress: Float) {
            rep.anglesAt(progress, angles)
            frame.place(angles, rep.root, rep.anchor, rep.facing, rep.hold, implement = rep.implement)
            pose.place(frame, angles)
            rig.turn(pose)
        }

        /** How high the lowest corner of the whole athlete is. */
        fun lowest(): Float = rig.lowest(above = false)
    }

    private fun each(check: Stood.(where: String) -> Unit) = reps.forEach { (name, rep) ->
        val stood = Stood(rep)
        for (step in 0..STEPS) {
            stood.at(step / STEPS.toFloat())
            stood.check("$name at $step of $STEPS")
        }
    }

    @Test
    fun `something of it is always on the floor and nothing is in it`() = each { where ->
        assertEquals(0f, lowest(), absoluteTolerance = 0.016f, where)
    }

    @Test
    fun `its limbs are as long as the flat figure's however they are turned`() = each { where ->
        for (limb in listOf(pose.near, pose.far)) {
            fun assertLong(long: Float, from: Vec, to: Vec, give: Float, name: String) =
                assertEquals(long, Vec().between(from, to).length, absoluteTolerance = give, "$where: $name")
            assertLong(BodyProportions.THIGH, limb.hip, limb.knee, give = 0.012f, "thigh")
            assertLong(BodyProportions.SHIN, limb.knee, limb.ankle, give = 0.012f, "shin")
            // A shoulder gives to reach, and an elbow to clear the ribs or the floor.
            assertLong(BodyProportions.UPPER_ARM, limb.shoulder, limb.elbow, give = 0.035f, "upper arm")
            assertLong(BodyProportions.FOREARM, limb.elbow, limb.wrist, give = 0.020f, "forearm")
        }
    }

    @Test
    fun `its hips and shoulders go up and down as the flat figure's do`() = each { where ->
        assertTrue(abs(pose.hips.y - frame.hip.y) < 0.03f, "$where: hips at ${pose.hips.y}, not ${frame.hip.y}")
        assertTrue(abs(pose.neck.y - frame.shoulder.y) < 0.03f, "$where: shoulders at ${pose.neck.y}")
    }

    @Test
    fun `a rounded spine drops the head and an arched one lifts it`() {
        fun head(spine: Float): Float {
            val level = ExerciseKeyframe(BodyPose(torsoAngleDeg = 80f, spineBowDeg = spine))
            val stood =
                Stood(ExerciseRep(listOf(level, level.copy(weight = 1f), level.copy(weight = 1f)), seconds = 1f))
            stood.at(0f)
            return Vec().also { stood.rig.bones.take(Bone.HEAD, AthleteBody.shared.mark(Mark.Head), it) }.y
        }
        assertTrue(head(40f) < head(0f) - 0.02f, "Rounded, it is at ${head(40f)} and not under ${head(0f)}")
        assertTrue(head(-34f) > head(0f) + 0.015f, "Arched, it is at ${head(-34f)} and not over ${head(0f)}")
    }

    private companion object {
        const val STEPS = 24
    }
}
