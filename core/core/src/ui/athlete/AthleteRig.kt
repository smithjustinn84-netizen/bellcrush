package dev.justinsmith.bellcrush.ui.athlete

import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Turns [body]'s bones, in [bones], to where an [AthletePose] stands the athlete. Makes nothing as it runs. */
@Suppress("detekt.MagicNumber") // Each joint's share of a movement.
internal class AthleteRig(private val body: AthleteBody, val bones: Bones) {
    private val right = Rest(body, left = false)
    private val left = Rest(body, left = true)

    private val hips = body.mark(Mark.Hips)
    private val waist = body.mark(Mark.Waist)
    private val neck = body.mark(Mark.Neck)
    private val head = body.mark(Mark.Head)
    private val shoulders = body.mark(Mark.Shoulder).apply { z = 0f }

    private val rise = Vec(0f, 1f, 0f)
    private val ahead = Vec(1f, 0f, 0f)
    private val along = Vec()
    private val front = Vec()
    private val to = Vec()
    private val other = Vec()

    /** [breath] swells the chest, from 0 to 1. */
    fun turn(pose: AthletePose, breath: Float = 0f) {
        turnTrunk(pose, breath)
        turnArm(pose, pose.rightSide, right, 0, 1f)
        turnArm(pose, pose.leftSide, left, Bone.LEFT, -1f)
        turnLeg(pose.rightSide, right, 0)
        turnLeg(pose.leftSide, left, Bone.LEFT)
    }

    /** The corners of all but the arms, the feet and the shins: what it sits or lies on. */
    private val seat = (0..<body.solid.pointCount).filter { point ->
        val bone = body.solid.bones!![4 * point] % Bone.LEFT
        body.solid.bones[4 * point] <= Bone.HEAD || bone == Bone.HIP_HALF % Bone.LEFT || bone == Bone.THIGH % Bone.LEFT
    }.toIntArray()

    /**
     * How low the lowest of the trunk, the head and the thighs is with the athlete stood as [pose] has it so far: its
     * height off the floor, or with [above] how near the eye, which the floor is then square to.
     */
    fun lowOf(pose: AthletePose, above: Boolean): Float {
        turnTrunk(pose, 0f)
        turnLeg(pose.rightSide, right, 0)
        turnLeg(pose.leftSide, left, Bone.LEFT)
        return lowest(seat, above)
    }

    private val whole by lazy { IntArray(body.solid.pointCount) { it } }

    /** The same of the whole athlete as it was last turned. */
    fun lowest(above: Boolean): Float = lowest(whole, above)

    private fun lowest(of: IntArray, above: Boolean): Float {
        val solid = body.solid
        val row = if (above) 8 else 4
        var low = Float.MAX_VALUE
        for (point in of) {
            val x = solid.points[3 * point]
            val y = solid.points[3 * point + 1]
            val z = solid.points[3 * point + 2]
            var high = 0f
            for (n in 4 * point..<4 * point + 4) {
                val share = solid.shares!![n]
                if (share == 0f) continue
                val at = solid.bones!![n] * 12 + row
                high += share * (bones.at[at] * x + bones.at[at + 1] * y + bones.at[at + 2] * z + bones.at[at + 3])
            }
            low = min(low, high)
        }
        return low
    }

    private fun turnTrunk(pose: AthletePose, breath: Float) {
        val bow = pose.bow * RADIANS
        // Rounding the spine leans the pelvis back and the chest over; tucking leans the pelvis back alone.
        lean(pose.pelvisUp, pose.pelvisFront, -(bow * 0.54f + pose.tuck))
        bones.set(Bone.PELVIS, hips, rise, ahead, pose.hips, along, front)
        lean(pose.up, pose.front, bow * 0.34f)
        bones.set(Bone.CHEST, shoulders, rise, ahead, pose.neck, along, front)
        if (breath != 0f) bones.swell(Bone.CHEST, shoulders, pose.neck, 1f + breath * 0.012f)
        bones.take(Bone.PELVIS, waist, to)
        bones.take(Bone.CHEST, waist, other)
        to.toward(other, 0.5f).add(pose.front, -bow * 0.012f - pose.tuck * 0.03f)
        bones.half(Bone.WAIST, Bone.PELVIS, Bone.CHEST, waist, to)

        lean(pose.up, pose.front, bow * (if (bow < 0f) 0.95f else 0.62f) - pose.gaze)
        bones.set(Bone.HEAD, head, rise, ahead, to, along, front)
        bones.take(Bone.CHEST, neck, to)
        bones.half(Bone.NECK, Bone.CHEST, Bone.HEAD, neck, to)
        bones.take(Bone.NECK, head, to)
        bones.moveTo(Bone.HEAD, head, to)
    }

    /** Leaves [up] and [ahead] in [along] and [front], leaned [forward] radians over that front. */
    private fun lean(up: Vec, ahead: Vec, forward: Float) {
        val c = cos(forward)
        val s = sin(forward)
        along.set(up).scale(c).add(ahead, s)
        front.set(ahead).scale(c).add(up, -s)
    }

    private fun turnArm(pose: AthletePose, limb: Limb, rest: Rest, first: Int, mirrored: Float) {
        along.between(limb.shoulder, limb.elbow).unit(pose.up)
        front.set(limb.fold).squareTo(along, pose.front)
        bones.set(first + Bone.UPPER_ARM, rest.shoulder, rest.upperArm, rest.armFront, limb.shoulder, along, front)
        bones.half(first + Bone.SHOULDER_HALF, Bone.CHEST, first + Bone.UPPER_ARM, rest.shoulder, limb.shoulder)

        along.between(limb.elbow, limb.wrist).unit(pose.up)
        other.set(limb.fold).squareTo(along, pose.front)
        front.set(other).turn(along, limb.turned * 0.25f)
        bones.set(first + Bone.FOREARM, rest.elbow, rest.forearm, rest.forearmFront, limb.elbow, along, front)
        bones.half(first + Bone.ELBOW_HALF, first + Bone.UPPER_ARM, first + Bone.FOREARM, rest.elbow, limb.elbow)
        front.set(other).turn(along, limb.turned * 0.70f)
        bones.set(first + Bone.FOREARM_TWIST, rest.wrist, rest.forearm, rest.forearmFront, limb.wrist, along, front)

        bones.set(first + Bone.HAND, rest.wrist, rest.along, rest.thumbward, limb.wrist, limb.along, limb.thumb)
        turnFingers(limb, rest, first, mirrored)
    }

    private fun turnFingers(limb: Limb, rest: Rest, first: Int, mirrored: Float) {
        var from = first + Bone.HAND
        var closed = 0f
        for (joint in rest.fingers.indices) {
            closed += limb.curl * CURLS[joint]
            along.set(limb.along).scale(cos(closed)).add(limb.palm, sin(closed))
            bones.take(from, rest.fingers[joint], to)
            val bone = first + Bone.FINGERS_1 + joint
            bones.set(bone, rest.fingers[joint], rest.along, rest.thumbward, to, along, limb.thumb)
            from = bone
        }
        // The thumb goes over the fingers rather than curling as they do.
        turnThumb(limb, rest, first, joint = 0, from = first + Bone.HAND, mirrored)
        turnThumb(limb, rest, first, joint = 1, from = first + Bone.THUMB_1, mirrored)
    }

    @Suppress("detekt.LongParameterList") // Whose thumb, which joint, and what it hangs from.
    private fun turnThumb(limb: Limb, rest: Rest, first: Int, joint: Int, from: Int, mirrored: Float) {
        val way = rest.thumb
        // In a hand hanging loose it lies along the first finger; as the fist closes it goes over them.
        val beside = eased(limb.curl, 0f, LOOSE)
        val over = 0.9f * eased(limb.curl, LOOSE, 1f)
        fun to(open: Float, loose: Float, shut: Float) = mix(mix(open, loose, beside), shut, over)
        val toAlong = to(way dot rest.along, 0.94f, if (joint == 0) 0.62f else 0.42f)
        val toPalm = to(way dot rest.palmward, if (joint == 0) 0.32f else 0.42f, if (joint == 0) 0.74f else 0.30f)
        val toThumb = to(way dot rest.thumbward, if (joint == 0) 0.24f else -0.12f, if (joint == 0) -0.05f else -0.84f)
        along.set(0f, 0f, 0f).add(limb.along, toAlong).add(limb.palm, toPalm).add(limb.thumb, toThumb).unit(limb.along)
        front.cross(along, limb.thumb).scale(mirrored).unit(limb.palm)
        front.set(limb.palm).squareTo(along, front)
        bones.take(from, rest.thumbs[joint], to)
        bones.set(first + Bone.THUMB_1 + joint, rest.thumbs[joint], way, rest.thumbFront, to, along, front)
    }

    private fun turnLeg(limb: Limb, rest: Rest, first: Int) {
        along.between(limb.hip, limb.knee).unit()
        front.set(limb.kneecap).squareTo(along)
        bones.set(first + Bone.THIGH, rest.hip, rest.thigh, rest.thighFront, limb.hip, along, front)
        bones.half(first + Bone.HIP_HALF, Bone.PELVIS, first + Bone.THIGH, rest.hip, limb.hip)
        along.between(limb.knee, limb.ankle).unit()
        front.set(limb.kneecap).squareTo(along)
        bones.set(first + Bone.SHIN, rest.knee, rest.shin, rest.shinFront, limb.knee, along, front)
        bones.half(first + Bone.KNEE_HALF, first + Bone.THIGH, first + Bone.SHIN, rest.knee, limb.knee)
        bones.set(first + Bone.FOOT, rest.ankle, ahead, rise, limb.ankle, limb.foot, limb.instep)
        along.set(limb.foot).scale(cos(limb.toes)).add(limb.instep, sin(limb.toes))
        front.set(limb.instep).scale(cos(limb.toes)).add(limb.foot, -sin(limb.toes))
        bones.take(first + Bone.FOOT, rest.ball, to)
        bones.set(first + Bone.TOES, rest.ball, ahead, rise, to, along, front)
    }

    /** One side's joints at rest, and the frames its bones are turned from. */
    private class Rest(body: AthleteBody, left: Boolean) {
        private val ahead = Vec(1f, 0f, 0f)
        val shoulder = body.mark(Mark.Shoulder, left)
        val elbow = body.mark(Mark.Elbow, left)
        val wrist = body.mark(Mark.Wrist, left)
        val hip = body.mark(Mark.Hip, left)
        val knee = body.mark(Mark.Knee, left)
        val ankle = body.mark(Mark.Ankle, left)
        val ball = body.mark(Mark.Ball, left)
        val along = body.mark(Mark.Along, left).unit()
        val thumbward = body.mark(Mark.Thumbward, left).squareTo(along)
        val palmward = body.mark(Mark.Palmward, left).unit()
        val upperArm = Vec().between(shoulder, elbow).unit()
        val armFront = Vec().set(ahead).squareTo(upperArm)
        val forearm = Vec().between(elbow, wrist).unit()
        val forearmFront = Vec().set(ahead).squareTo(forearm)
        val fingers = arrayOf(
            body.mark(Mark.Knuckle, left),
            body.mark(Mark.Finger2, left),
            body.mark(Mark.Finger3, left),
        )
        val thumbs = arrayOf(body.mark(Mark.Thumb1, left), body.mark(Mark.Thumb2, left))
        val thumb = Vec().between(thumbs[0], thumbs[1]).unit()
        val thumbFront = Vec().set(palmward).squareTo(thumb)
        val thigh = Vec().between(hip, knee).unit()
        val thighFront = Vec().set(ahead).squareTo(thigh)
        val shin = Vec().between(knee, ankle).unit()
        val shinFront = Vec().set(ahead).squareTo(shin)
    }

    private companion object {
        /** How far closed a hand hanging loose is, as [Limb.curl]. */
        private const val LOOSE = 0.42f

        const val RADIANS = 0.017453292f

        /** How far each of a finger's joints closes in a fist, in radians. */
        val CURLS = floatArrayOf(1.20f, 1.55f, 0.95f)
    }
}
