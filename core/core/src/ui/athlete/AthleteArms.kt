package dev.justinsmith.bellcrush.ui.athlete

import androidx.compose.ui.geometry.Offset
import dev.justinsmith.bellcrush.ui.BodyFrame
import dev.justinsmith.bellcrush.ui.BodyPose
import dev.justinsmith.bellcrush.ui.BodyProportions
import dev.justinsmith.bellcrush.ui.RepBandEnd
import dev.justinsmith.bellcrush.ui.RepBench
import dev.justinsmith.bellcrush.ui.RepFacing
import dev.justinsmith.bellcrush.ui.RepHold
import dev.justinsmith.bellcrush.ui.RepImplement
import dev.justinsmith.bellcrush.ui.athlete.AthletePose.Companion.ARM
import dev.justinsmith.bellcrush.ui.athlete.AthletePose.Companion.FOREARM
import dev.justinsmith.bellcrush.ui.athlete.AthletePose.Companion.GRIP_ALONG
import dev.justinsmith.bellcrush.ui.athlete.AthletePose.Companion.GRIP_DEEP
import dev.justinsmith.bellcrush.ui.athlete.AthletePose.Companion.HIP_OUT
import dev.justinsmith.bellcrush.ui.athlete.AthletePose.Companion.LOW
import dev.justinsmith.bellcrush.ui.athlete.AthletePose.Companion.ON_SURFACE
import dev.justinsmith.bellcrush.ui.athlete.AthletePose.Companion.SHOULDER_OUT
import dev.justinsmith.bellcrush.ui.athlete.AthletePose.Companion.SMALL
import dev.justinsmith.bellcrush.ui.athlete.AthletePose.Companion.UPPER_ARM
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The arms, the hands and what they hold, for a [pose] whose trunk and legs are placed: how far out from the body each
 * hand is, so nothing it holds is in it, which way its elbow goes, and how the hand lies or closes.
 */
@Suppress("detekt.TooManyFunctions", "detekt.MagicNumber") // An athlete's proportions and habits, a step each.
internal class AthleteArms(private val pose: AthletePose) {
    val weight = Held()
    val farWeight = Held()

    private val rep = pose.rep
    private val depth = rep.depth
    private val sideOn = pose.sideOn
    private val hips = pose.hips
    private val neck = pose.neck
    private val up = pose.up
    private val front = pose.front
    private val right = pose.right
    private val near = pose.near
    private val far = pose.far
    private val bothSides = arrayOf(near, far)

    private val pullsBand = rep.bands.any { it.from == RepBandEnd.Hand || it.to == RepBandEnd.FarHand }

    /** Two hands on one thing go as one, whatever the pose says of the far one; as do two that never part. */
    private val farCopies = sideOn && (rep.hold == RepHold.BothHands || rep.hold == RepHold.Bar)

    /** One bell in the near hand and nothing said of the far arm: it hangs at the side, or out from it in a hinge. */
    private val farIdles = sideOn && rep.hold == RepHold.NearHand && !rep.oneSided

    private val movesAhead = sideOn && (pose.hikes || farCopies)

    /** How far ahead what is held is moved, so it isn't in the body. */
    private val moved = Vec()

    /** Whether a bell is held by the sides of its handle, and which way that points. */
    private var horned = false
    private val hornsUp = Vec()
    private val drawn = Drawn()

    private val a = Vec()
    private val b = Vec()
    private val c = Vec()
    private val pole = Vec()
    private val eyeSide = Vec()
    private val eye = Vec(0f, 0f, 1f)

    /** One arm as the flat figure has it, and what follows from that. */
    private inner class Drawn {
        var nearSide = true
        var shoulder = Offset.Zero
        var elbow = Offset.Zero
        var wrist = Offset.Zero
        var hand = Offset.Zero
        var fingers = Offset.Zero
        var open = false
        var holds = false

        /** From the shoulder to the wrist, across the picture. */
        var long = 0f

        /** The top of what the hand lies on, or NaN. */
        var floor = Float.NaN
        val onSurface get() = !floor.isNaN()

        /** Whether the hand stays where it is, on something or round a rail. */
        var planted = false

        /** Whether it is an open hand with the arm's weight on it. */
        var pressed = false

        fun take(frame: BodyFrame, nearSide: Boolean) {
            this.nearSide = nearSide
            val asNear = nearSide || farCopies
            shoulder = if (asNear) frame.shoulder else frame.farShoulder
            elbow = if (asNear) frame.elbow else frame.farElbow
            wrist = if (asNear) frame.wrist else frame.farWrist
            hand = if (asNear) frame.kettlebellAnchor else frame.farBellAnchor
            // Two arms that never part are one drawn over the other, so what is said of one hand is meant of both.
            val asNearHand = asNear || (sideOn && !rep.oneSided)
            fingers = if (asNearHand) frame.fingers else frame.farFingers
            open = if (asNearHand) frame.hasOpenPalm else frame.hasFarOpenPalm
            holds = rep.hold != RepHold.Free && (nearSide || rep.hold != RepHold.NearHand)
            long = hypot(wrist.x - shoulder.x, wrist.y - shoulder.y).coerceAtMost(ARM)
            rest()
        }

        private fun rest() {
            val free = !holds && !open
            floor = if (free && !pullsBand && !pose.hangs) surfaceUnder(hand) else Float.NaN
            val pushes = open && fingers.y < LOW && rep.facing != RepFacing.Above
            planted = pose.hangs || onSurface || pushes
            pressed = open && planted && sideOn && hand.y - pose.raised < ON_SURFACE
        }
    }

    // An arm ------------------------------------------------------------------------------------------

    /** Places both arms and what they hold, where [frame] and its [angles] have the flat figure's. */
    fun place(frame: BodyFrame, angles: FloatArray) {
        moved.set(0f, 0f, 0f)
        if (movesAhead) moveAhead(frame)
        horned = rep.hold == RepHold.BothHands && byHorns(frame)
        if (horned) {
            hornsUp.set(
                frame.kettlebellAnchor.x - frame.kettlebellCenter.x,
                frame.kettlebellAnchor.y - frame.kettlebellCenter.y,
                0f,
            ).unit(up)
        }
        placeArm(near, frame, angles, nearSide = true)
        placeArm(far, frame, angles, nearSide = false)
        placeWeights(frame)
    }

    private fun placeArm(limb: Limb, frame: BodyFrame, angles: FloatArray, nearSide: Boolean) {
        limb.shoulder.set(neck).add(limb.out, SHOULDER_OUT)
        if (!nearSide && farIdles) {
            hangIdle(limb)
            return
        }
        drawn.take(frame, nearSide)
        limb.wrist.set(drawn.wrist.x, drawn.wrist.y, 0f)
        if (sideOn) aimSide(limb, frame, angles) else aimFront(limb, angles)
        if (drawn.onSurface) layFlat(limb)
        if (drawn.pressed) limb.wrist.y = if (depth.palmsUp) FLAT_WRIST * 0.5f else FLAT_WRIST
        liftShoulder(limb)
        bendElbow(limb)
        if (sideOn && (drawn.holds || !drawn.planted)) clearElbow(limb)
        when {
            drawn.onSurface -> setFlat(limb)
            drawn.open -> openHand(limb)
            else -> closeHand(limb)
        }
        if (drawn.pressed) pressFlat(limb)
    }

    /** Side on, sets how far out from the middle the wrist is, and leaves in [pole] which way the elbow goes. */
    private fun aimSide(limb: Limb, frame: BodyFrame, angles: FloatArray) {
        val sign = if (drawn.nearSide) 1f else -1f
        limb.wrist.z = sign * handOut(frame)
        // An arm drawn short comes out to the side for the rest of its length.
        if (angles[BodyPose.ARM_REACH] < REACHES_OUT) {
            limb.wrist.z = sign * (SHOULDER_OUT + toEye(ARM, drawn.long) * 0.96f)
        }
        if (depth.onSide) {
            limb.wrist.set(drawn.wrist.x, drawn.wrist.y, 0f)
            if (!drawn.nearSide) limb.wrist.add(limb.out, 2f * SHOULDER_OUT)
        }
        limb.wrist.add(moved)
        pole.setFold(drawn.shoulder, drawn.elbow, drawn.wrist, ahead = false, front)
            .add(limb.out, flare(frame) + depth.elbowOut)
    }

    /** From the front or above, sets how near the eye the wrist is, and leaves in [pole] which way the elbow goes. */
    private fun aimFront(limb: Limb, angles: FloatArray) {
        limb.wrist.add(limb.out, 0.015f)
        placeWristDepth(limb, angles)
        pole.setAside(limb.shoulder, drawn.elbow, limb.wrist)
            .add(limb.out, 0.35f).add(front, -0.55f).add(eye, depth.elbowOut)
    }

    private fun bendElbow(limb: Limb) {
        c.set(front).scale(-1f)
        bend(limb.shoulder, limb.wrist, UPPER_ARM, FOREARM, pole, limb.elbow, limb.fold, c)
        // An elbow points away from the way its forearm folds.
        limb.fold.scale(-1f)
    }

    /** The arm that isn't lifting: down from its shoulder, and out for balance as the trunk goes over. */
    private fun hangIdle(limb: Limb) {
        a.set(0f, -0.60f, 0f).add(up, -0.40f).add(limb.out, 0.24f + 0.30f * (1f - up.y)).add(front, 0.05f).unit()
        limb.wrist.set(limb.shoulder).add(a, ARM * 0.975f)
        pole.set(front).scale(-1f).add(limb.out, 0.4f)
        bendElbow(limb)
        limb.along.between(limb.elbow, limb.wrist).unit(up)
        limb.curl = 0.42f
        rollHand(limb, 0.35f)
    }

    /** The top of what is under [hand] if it is on it or all but, or NaN: the floor, or a bench's top. */
    private fun surfaceUnder(hand: Offset): Float {
        if (rep.facing == RepFacing.Above) return Float.NaN
        val height = hand.y - pose.raised
        for (prop in rep.props) {
            if (prop is RepBench && prop.holds(hand.x, height)) return prop.height
        }
        return if (height < ON_SURFACE) 0f else Float.NaN
    }

    /** Sets the heel of the hand down on what is under it, its fingers the way the head is. */
    private fun layFlat(limb: Limb) {
        val hand = drawn.hand
        val floor = drawn.floor
        limb.along.set(up.x, 0f, up.z)
        if (limb.along.length < 0.30f) limb.along.set(front.x, 0f, front.z)
        limb.along.unit(front).add(limb.out, 0.16f)
        limb.along.y = 0f
        limb.along.unit()
        val rise = eased(hand.y - pose.raised - floor, 0.036f, ON_SURFACE)
        limb.wrist.set(hand.x - limb.along.x * 0.02f, mix(floor + FLAT_WRIST, limb.wrist.y, rise), limb.wrist.z)
    }

    /** Levels an open hand on the floor, on its palm or its back. */
    private fun pressFlat(limb: Limb) {
        limb.along.y = 0f
        limb.along.unit(front)
        limb.palm.set(0f, if (depth.palmsUp) 1f else -1f, 0f)
        limb.thumb.cross(limb.along, limb.palm).scale(mirrored(limb))
        turnForearm(limb)
    }

    private fun setFlat(limb: Limb) {
        limb.curl = 0.06f
        limb.palm.set(0f, if (depth.palmsUp) 1f else -1f, 0f)
        a.between(limb.elbow, limb.wrist).unit(up)
        // A forearm along the floor has its hand run on from it.
        if (abs(a.y) < 0.35f) limb.along.set(a.x, 0f, a.z).unit()
        limb.thumb.cross(limb.along, limb.palm).scale(mirrored(limb))
        turnForearm(limb)
    }

    /** Moves an elbow out until it is beside the trunk rather than in it. */
    private fun clearElbow(limb: Limb) {
        a.between(hips, limb.elbow)
        val along = (a dot up) / BodyProportions.TORSO
        if (along < -0.1f || along > 0.95f) return
        val ahead = (a dot front) / 0.080f
        if (abs(ahead) >= 1f) return
        val beside = a dot limb.out
        val wide = mix(0.098f, 0.126f, eased(along, 0.2f, 0.8f)) * sqrt(1f - ahead * ahead)
        if (beside < wide) limb.elbow.add(limb.out, wide - beside)
    }

    /**
     * Moves a bell in both hands, or a bar, ahead of the trunk and the thighs where the flat pose has it in them. One
     * behind the legs stays: it is on its way between them.
     */
    private fun moveAhead(frame: BodyFrame) {
        repeat(2) {
            b.set(hips).add(up, -0.06f)
            if (pose.hikes) moveOnHike(frame) else moveOffLegs(frame)
        }
    }

    /** On its way back between the legs a bell goes by under the trunk; up in the rack it is beside it. */
    private fun moveOnHike(frame: BodyFrame) {
        val hand = frame.kettlebellAnchor
        val alone = rep.hold != RepHold.BothHands
        val low = if (alone) 1f - eased(hand.y - frame.hip.y, -0.02f, 0.10f) else 1f
        ahead(hand, b, neck, 0.076f, 0.030f * low, wide = 0f, much = low)
    }

    private fun moveOffLegs(frame: BodyFrame) {
        val bar = rep.hold == RepHold.Bar
        val hand = frame.kettlebellAnchor
        val room = if (bar) 0.012f else 0.030f
        val wide = if (bar) 0f else 1f
        ahead(hand, b, neck, 0.076f, room, wide = 0f)
        for (limb in bothSides) {
            ahead(hand, limb.hip, limb.knee, 0.054f, room, wide)
            ahead(hand, limb.knee, limb.ankle, 0.034f, room, wide)
            if (bar || rep.implement.inFist) continue
            ahead(frame.kettlebellCenter, limb.hip, limb.knee, 0.050f, BodyProportions.BELL_RADIUS * 0.85f, wide)
        }
    }

    /**
     * Adds to [moved] what takes [point] to [radius] and [room] ahead of the line [from] [to]. [wide] is how much of
     * how far that line is out to a side counts: all of it for a bell in the middle, none for a bar across both.
     */
    @Suppress("detekt.LongParameterList") // A point, a limb and their sizes.
    private fun ahead(point: Offset, from: Vec, to: Vec, radius: Float, room: Float, wide: Float, much: Float = 1f) {
        val x = to.x - from.x
        val y = to.y - from.y
        val px = point.x + moved.x - from.x
        val py = point.y + moved.y - from.y
        val long = sqrt(x * x + y * y).coerceAtLeast(SMALL)
        val share = (px * x + py * y) / (long * long)
        val within = eased(share, -0.25f, 0f) * (1f - eased(share, 0.88f, 1.05f))
        if (within == 0f) return
        val out = mix(from.z, to.z, share.coerceIn(0f, 1f)) * wide
        val reach = radius + room
        if (abs(out) >= reach) return
        val need = sqrt(reach * reach - out * out)
        // Ahead of a trunk leaning any way is its front's side, and of a leg the way its knee goes.
        var fx = y / long
        var fy = -x / long
        if (fx * front.x + fy * front.y < 0f) {
            fx = -fx
            fy = -fy
        }
        val now = px * fx + py * fy
        if (now >= need) return
        val by = much * (need - now) * within * eased(now, -reach, -reach * 0.15f)
        moved.add(c.set(fx, fy, 0f), by)
    }

    private fun placeWristDepth(limb: Limb, angles: FloatArray) {
        val given = if (drawn.nearSide) depth.hand else depth.farHand
        val flat = hypot(limb.wrist.x - limb.shoulder.x, limb.wrist.y - limb.shoulder.y)
        when {
            depth.handsOnFeet -> limb.wrist.set(limb.ankle).add(front, 0.055f).add(up, 0.03f).add(limb.out, 0.02f)
            depth.aroundHead -> limb.wrist.z = neck.z + mix(0.165f, -0.125f, angles[BodyPose.ARMS_BEHIND])
            given != null -> limb.wrist.z = given
            else -> limb.wrist.z = limb.shoulder.z + toEye(ARM, flat)
        }
    }

    /**
     * An arm overhead or reaching carries its shoulder with it. A free hand then goes as far as its arm is drawn
     * bent, from where the shoulder now is; a planted one stays where it is, and the shoulder gives.
     */
    private fun liftShoulder(limb: Limb) {
        a.between(limb.shoulder, limb.wrist).unit(up)
        val raised = eased(a dot up, -0.2f, 0.95f)
        limb.shoulder.add(up, raised * SHRUG).add(limb.out, -raised * 0.012f)
        limb.shoulder.add(front, max(0f, a dot front) * 0.014f)
        if (drawn.planted) {
            // Pushed away from what it is on, an arm is as straight as it is drawn.
            b.between(limb.shoulder, limb.wrist)
            val now = b.length
            b.unit(a)
            val over = if (now > ARM) now - ARM else min(now - min(drawn.long, ARM * STRAIGHT), 0f)
            limb.shoulder.add(b, over.coerceIn(-0.045f, 0.032f))
        } else if (sideOn) {
            limb.wrist.set(limb.shoulder).add(a, drawn.long)
        } else {
            limb.wrist.add(up, raised * SHRUG)
        }
    }

    /**
     * How far out from the middle a hand is, side on. Both on one handle are together on it; a bar's are outside the
     * knees; a free one hangs outside what of the trunk and thigh it would else be in, and swings in between the legs
     * with a bell.
     */
    private fun handOut(frame: BodyFrame): Float = when {
        depth.grip != null -> depth.grip
        rep.hold == RepHold.BothHands -> if (horned) 0.058f else 0.028f
        rep.hold == RepHold.Bar -> max(0.125f, pose.stance + 0.055f)
        pose.hangs -> if (depth.underhand) 0.115f else 0.170f
        else -> hangsOut(frame)
    }

    /** How far out a hand hangs that is by itself, with a weight or without. */
    private fun hangsOut(frame: BodyFrame): Float {
        val hand = drawn.hand
        val fist = clear(frame, hand, if (drawn.holds) 0.026f else 0.040f)
        val head = hypot(hand.x - frame.headCenter.x, hand.y - frame.headCenter.y)
        val byHead = 1f - eased(head, 0.07f, 0.14f)
        if (!drawn.holds) return mix(max(0.092f, fist), 0.070f, byHead)
        val bell = if (drawn.nearSide) frame.kettlebellCenter else frame.farBellCenter
        val beside = max(0.092f, max(fist, clear(frame, bell, if (rep.implement.inFist) 0.045f else 0.066f)))
        // Low and near the legs is between them, for a bell that swings.
        val low = if (pose.swings) 1f - eased(hand.y - frame.hip.y, -0.13f, 0.06f) else 0f
        return mix(beside, if (rep.hold == RepHold.Pair) 0.062f else 0.012f, low)
    }

    /** How far out [point] must be to be [room] clear of the trunk and of the thigh on its side. */
    private fun clear(frame: BodyFrame, point: Offset, room: Float): Float {
        val trunk = beside(point, frame.hip, frame.shoulder, 0.060f + room, 0.098f, room)
        val knee = if (drawn.nearSide) frame.knee else frame.farKnee
        val thigh = beside(point, frame.hip, knee, 0.050f + room, HIP_OUT, 0.050f + room)
        return max(trunk, thigh)
    }

    private fun beside(point: Offset, from: Offset, to: Offset, reach: Float, middle: Float, wide: Float): Float {
        val x = to.x - from.x
        val y = to.y - from.y
        val share = (((point.x - from.x) * x + (point.y - from.y) * y) / (x * x + y * y + SMALL)).coerceIn(0f, 1f)
        val away = hypot(point.x - from.x - x * share, point.y - from.y - y * share) / reach
        if (away >= 1f) return 0f
        return (middle + wide) * sqrt(1f - away * away * away).coerceAtLeast(0f)
    }

    /** How much an elbow points out to its side rather than back: wide under a press, tucked with a bell held close. */
    private fun flare(frame: BodyFrame): Float {
        val head = hypot(drawn.hand.x - frame.headCenter.x, drawn.hand.y - frame.headCenter.y)
        val behindHead = if (drawn.holds) 0f else (1f - eased(head, 0.07f, 0.14f)) * 1.6f
        return behindHead + when {
            rep.hold == RepHold.BothHands -> if (horned) 0.12f else 0.32f
            rep.hold == RepHold.Bar -> 0.60f
            pose.hangs -> 0.45f
            else -> 0.30f
        }
    }

    /** Whether both hands have a bell by the sides of its handle: it hangs back down toward the elbows. */
    private fun byHorns(frame: BodyFrame): Boolean {
        if (rep.implement == RepImplement.Dumbbell || rep.implement == RepImplement.DumbbellEndOn) return false
        if (rep.implement == RepImplement.DumbbellUpright) return true
        val x = frame.kettlebellAnchor.x - frame.elbow.x
        val y = frame.kettlebellAnchor.y - frame.elbow.y
        val down = (frame.kettlebellCenter.x - frame.kettlebellAnchor.x) * x +
            (frame.kettlebellCenter.y - frame.kettlebellAnchor.y) * y
        return down < 0f
    }

    /** The hand goes the way its fingers are drawn; the palm is toward what the forearm presses on. */
    private fun openHand(limb: Limb) {
        a.between(limb.elbow, limb.wrist).unit(up)
        limb.curl = 0.04f
        limb.along.set(drawn.fingers.x - drawn.hand.x, drawn.fingers.y - drawn.hand.y, 0f).unit(a)
        limb.palm.set(a).squareTo(limb.along, limb.out)
        if ((a dot limb.along) > 0.9f) limb.palm.set(limb.out).scale(-1f).squareTo(limb.along, front)
        limb.thumb.cross(limb.along, limb.palm).scale(mirrored(limb))
        turnForearm(limb)
    }

    /** A fist on what it holds, or a hand hanging loose. */
    private fun closeHand(limb: Limb) {
        limb.along.between(limb.elbow, limb.wrist).unit(up)
        limb.curl = if (drawn.holds || pose.hangs || pullsBand) 1f else 0.42f
        val held = rep.hold
        when {
            held == RepHold.Bar || pose.hangs || (held == RepHold.BothHands && !horned) -> {
                // Knuckles over a bar that runs side to side, the thumbs toward each other.
                // Or away from each other, held from under it.
                limb.thumb.set(limb.out).scale(if (depth.underhand) 1f else -1f).squareTo(limb.along, front)
                setPalm(limb)
            }

            held == RepHold.BothHands -> {
                // Round the sides of the handle, the thumbs up it and the wrists straight on from the forearms.
                b.set(hornsUp)
                limb.along.add(front, 0.75f).squareTo(b, front)
                limb.thumb.set(b)
                setPalm(limb)
            }

            else -> {
                rollHand(limb, turnedOver(limb))
                if (held == RepHold.Pair && rep.implement.inFist) cant(limb)
            }
        }
    }

    private fun rollHand(limb: Limb, over: Float) {
        limb.thumb.set(limb.fold).squareTo(limb.along, front).turn(limb.along, -mirrored(limb) * over)
        setPalm(limb)
    }

    /** Curled up palms in, two dumbbells tip in to each other rather than lie end to end. */
    private fun cant(limb: Limb) {
        val tip = CANTED * eased(limb.thumb dot limb.out, 0.6f, 0.95f) * eased(limb.along.y, 0.2f, 0.7f)
        if (tip == 0f) return
        a.set(limb.along)
        limb.along.scale(cos(tip)).add(limb.thumb, -sin(tip))
        limb.thumb.scale(cos(tip)).add(a, sin(tip))
        setPalm(limb)
    }

    /** What a palm is multiplied by to be on the left. */
    private fun mirrored(limb: Limb): Float = if (limb === pose.rightSide) 1f else -1f

    private fun setPalm(limb: Limb) {
        limb.palm.cross(limb.along, limb.thumb).scale(-mirrored(limb))
        turnForearm(limb)
    }

    /** Works out how far the forearm is turned to bring the thumb where it is, and where the fist closes. */
    private fun turnForearm(limb: Limb) {
        a.between(limb.elbow, limb.wrist).unit(up)
        eyeSide.set(limb.fold).squareTo(a, front)
        c.cross(a, eyeSide)
        b.set(limb.thumb).squareTo(a, eyeSide)
        limb.turned = atan2(b dot c, b dot eyeSide)
        limb.grip.set(limb.wrist).add(limb.along, GRIP_ALONG).add(limb.palm, GRIP_DEEP)
    }

    /** How far a lone fist is turned from the thumb on the biceps' side, in radians. */
    private fun turnedOver(limb: Limb): Float = when {
        !sideOn -> if (rep.implement == RepImplement.DumbbellEndOn) 0.15f else 1.0f

        !drawn.holds -> 0.25f

        rep.implement == RepImplement.Kettlebell -> {
            val raised = eased(limb.along dot up, -0.3f, 0.6f)
            if (pose.swings) mix(1.35f, 0.30f, raised) else mix(0.1f, 0.35f, raised)
        }

        rep.implement == RepImplement.DumbbellEndOn -> 1.45f

        else -> 0.05f
    }

    // What is held ------------------------------------------------------------------------------------

    private fun placeWeights(frame: BodyFrame) {
        weight.shown = false
        farWeight.shown = false
        when (rep.hold) {
            RepHold.Free -> Unit

            RepHold.Bar -> {
                weight.shown = true
                weight.at.set(near.grip).toward(far.grip, 0.5f)
                weight.at.z = 0f
                weight.handle.set(0f, 0f, 1f)
                weight.down.set(0f, -1f, 0f)
            }

            RepHold.BothHands -> {
                weight.shown = true
                weight.at.set(near.grip).toward(far.grip, 0.5f)
                weight.handle.between(far.grip, near.grip).unit(right)
                hang(weight, frame.kettlebellAnchor, frame.farBellAnchor, frame.kettlebellCenter)
                // Its handle's top is over the fists that have its sides.
                if (horned && !rep.implement.inFist) weight.at.add(weight.down, -HORNS_LOW)
            }

            RepHold.NearHand -> lone(weight, near, frame.kettlebellAnchor, frame.kettlebellCenter)

            RepHold.Pair -> {
                lone(weight, near, frame.kettlebellAnchor, frame.kettlebellCenter)
                lone(farWeight, far, frame.farBellAnchor, frame.farBellCenter)
            }
        }
    }

    private fun hang(held: Held, hand: Offset, other: Offset, center: Offset) {
        if (rep.implement.inFist) {
            held.down.set(a.between(near.elbow, near.wrist)).add(b.between(far.elbow, far.wrist))
            held.down.z = 0f
            held.down.unit(up)
            if (rep.implement == RepImplement.DumbbellUpright) held.down.set(0f, -1f, 0f)
            return
        }
        val x = if (sideOn) hand.x else (hand.x + other.x) / 2f
        val y = if (sideOn) hand.y else (hand.y + other.y) / 2f
        held.down.set(center.x - x, center.y - y, 0f).unit(up)
        if (depth.aroundHead) {
            // Upside down in front of the chin, tipping back over to hang behind the neck.
            held.down.z = (weight.at.z - neck.z) * 1.5f
            held.down.unit(up)
        }
        held.handle.squareTo(held.down, right)
    }

    private fun lone(held: Held, limb: Limb, hand: Offset, center: Offset) {
        held.shown = true
        held.at.set(limb.grip)
        held.handle.set(limb.thumb)
        if (rep.implement.inFist) {
            held.down.set(limb.along)
            return
        }
        held.down.set(center.x - hand.x, center.y - hand.y, 0f).unit(up)
        // Lying back on the forearm it rests on the outside of it, not in it: tipped out until it clears.
        a.between(limb.wrist, limb.elbow).unit(up)
        val near = held.down dot a
        if (near > ON_FOREARM) {
            b.set(limb.out).scale(0.7f).add(limb.fold, -0.7f).squareTo(a, limb.out)
            held.down.squareTo(a, b).add(b, 0.8f).squareTo(a, b)
            held.down.scale(sqrt(1f - ON_FOREARM * ON_FOREARM)).add(a, ON_FOREARM)
        }
        held.handle.squareTo(held.down, limb.out)
    }

    private companion object {
        /** How far a shoulder comes up with its arm. */
        const val SHRUG = 0.026f

        /** How far a curled dumbbell's outer end tips up, in radians. */
        const val CANTED = 0.38f

        /** An arm that is locked out is this much of its length, so its elbow has a way to face. */
        const val STRAIGHT = 0.997f

        /** How far down its handle a bell is held by the horns. */
        const val HORNS_LOW = 0.034f

        /** How high the wrist of a hand lying flat is. */
        const val FLAT_WRIST = 0.026f

        /** An arm drawn shorter than this share of it comes out to the side. */
        const val REACHES_OUT = 0.97f

        /** The cosine of the nearest a bell's line comes to the forearm it lies on, with its body clear of it. */
        const val ON_FOREARM = 0.70f
    }
}
