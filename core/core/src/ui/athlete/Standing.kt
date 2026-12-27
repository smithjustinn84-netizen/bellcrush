package dev.justinsmith.bellcrush.ui.athlete

import dev.justinsmith.bellcrush.ui.BodyFrame
import dev.justinsmith.bellcrush.ui.BodyPose
import dev.justinsmith.bellcrush.ui.ExerciseRep
import dev.justinsmith.bellcrush.ui.RepFacing

/**
 * How high off the floor the lowest of the athlete is at each of [moments] of this rep, in shares of its height and
 * under 0 in the floor: what a test of a demonstration's poses asks, as nothing on a screen has the numbers.
 */
fun ExerciseRep.heightsOffFloor(moments: List<Float>): List<Float> {
    val rig = AthleteRig(AthleteBody.shared, Bones(Bone.ATHLETE))
    val pose = AthletePose(this, rig)
    val frame = BodyFrame()
    val angles = FloatArray(BodyPose.JOINTS)
    val lagged = FloatArray(BodyPose.JOINTS)
    return moments.map { moment ->
        pose.placeAt(moment, frame, angles, lagged)
        rig.turn(pose)
        rig.lowest(above = facing == RepFacing.Above)
    }
}

/**
 * Where the athlete's joints are at [moment] of this rep, by name, in shares of its height: ahead, up and to its right.
 * As [heightsOffFloor], for tests.
 */
fun ExerciseRep.jointsInTheRound(moment: Float): Map<String, List<Float>> {
    val pose = AthletePose(this, AthleteRig(AthleteBody.shared, Bones(Bone.ATHLETE)))
    pose.placeAt(moment, BodyFrame(), FloatArray(BodyPose.JOINTS), FloatArray(BodyPose.JOINTS))
    return buildMap {
        for ((side, limb) in listOf("near" to pose.near, "far" to pose.far)) {
            put("$side shoulder", limb.shoulder.numbers())
            put("$side elbow", limb.elbow.numbers())
            put("$side wrist", limb.wrist.numbers())
            put("$side hip", limb.hip.numbers())
            put("$side knee", limb.knee.numbers())
            put("$side ankle", limb.ankle.numbers())
        }
    }
}

private fun Vec.numbers() = listOf(x, y, z)
