package dev.justinsmith.lift.ui.demo

import androidx.compose.ui.geometry.Offset
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Lying on its hips, this pose with both hands on the mat [ahead] of them and the elbows back, in standing heights. */
internal fun Pose.proppedOn(ahead: Float): Pose {
    // The arms are off the floor while their place is worked out, so it lies on its hips and not up on its hands.
    val joints = armsAt(LIFTED, LIFTED).toBodyPose().joints(root = Root.Hips)
    val upper = (joints.elbow - joints.shoulder).getDistance()
    val fore = (joints.kettlebellAnchor - joints.elbow).getDistance()
    val hand = Offset(joints.hip.x + ahead, HAND_DOWN)
    val way = hand - joints.shoulder
    val long = way.getDistance().coerceIn(upper - fore + SMALL, upper + fore - SMALL)
    val bend = acos(((long * long + upper * upper - fore * fore) / (2f * long * upper)).coerceIn(-1f, 1f))
    val swing = atan2(way.x, -way.y) - bend
    val elbow = joints.shoulder + Offset(sin(swing), -cos(swing)) * upper
    return armsAt(swing.degrees(), atan2(hand.x - elbow.x, elbow.y - hand.y).degrees())
}

/** How high a hand on the mat is held. */
private const val HAND_DOWN = 0.024f

private fun Pose.armsAt(upper: Float, fore: Float) =
    copy(upperArm = upper, forearm = fore, farUpperArm = upper, farForearm = fore)

/** Where the arms are out of the way: straight ahead. */
private const val LIFTED = 90f

/** What keeps an arm from being quite straight, or quite shut. */
private const val SMALL = 0.001f
