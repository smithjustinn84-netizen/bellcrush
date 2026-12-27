package dev.justinsmith.bellcrush.ui.athlete

import androidx.compose.ui.geometry.Offset
import dev.justinsmith.bellcrush.ui.Angles
import dev.justinsmith.bellcrush.ui.BodyFrame
import dev.justinsmith.bellcrush.ui.BodyPose
import dev.justinsmith.bellcrush.ui.BodyProportions
import dev.justinsmith.bellcrush.ui.ExerciseRep
import dev.justinsmith.bellcrush.ui.RepBench
import dev.justinsmith.bellcrush.ui.RepDepth
import dev.justinsmith.bellcrush.ui.RepFacing
import dev.justinsmith.bellcrush.ui.RepHold
import dev.justinsmith.bellcrush.ui.RepRoot
import dev.justinsmith.bellcrush.ui.looped
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Stands the athlete in the round where a [BodyFrame] has the flat figure's joints. The flat ones are kept as they
 * are across the picture; what is worked out here is how near the eye each is, and which way it faces: from the
 * limbs' own lengths, from what is held, and from the rep's [RepDepth]. Makes nothing as it runs.
 */
@Suppress("detekt.TooManyFunctions", "detekt.MagicNumber") // An athlete's proportions and habits, a step each.
internal class AthletePose(val rep: ExerciseRep, private val rig: AthleteRig) {
    val hips = Vec()
    val neck = Vec()

    /** The trunk: up the spine, out of the chest, and to the figure's right. */
    val up = Vec()
    val front = Vec()
    val right = Vec()

    /** The pelvis's own line and front, which stay nearer level than the trunk's when it bends to a side. */
    val pelvisUp = Vec()
    val pelvisFront = Vec()

    /** The right limbs and the left, whichever of them is drawn near. */
    val rightSide = Limb()
    val leftSide = Limb()

    /** The spine's own bend in degrees: rounded over 0, arched under it. */
    var bow = 0f
        private set

    /** How far the pelvis tucks under after the thighs, and how far the head is lifted to look ahead, in radians. */
    var tuck = 0f
        private set
    var gaze = 0f
        private set

    private val arms: AthleteArms
    val weight: Held get() = arms.weight
    val farWeight: Held get() = arms.farWeight

    private val depth: RepDepth = rep.depth
    val sideOn = rep.facing == RepFacing.Side
    private val nearIsRight = when {
        // On its near side with its front to the eye, which side that is follows from where its head is.
        depth.onSide -> rep.keyframes[0].pose.torsoAngleDeg < 0f

        depth.faceUp -> false

        else -> sideOn || depth.prone
    }
    val near: Limb get() = if (nearIsRight) rightSide else leftSide
    val far: Limb get() = if (nearIsRight) leftSide else rightSide

    /** How far out from its middle each foot stands, side on. */
    val stance: Float
    private val kneesOut: Float
    val swings: Boolean

    /** A bell goes back between the legs, so what is held low is there and not ahead of them. */
    val hikes: Boolean
    val hangs = rep.rails.isNotEmpty()

    private val a = Vec()
    private val b = Vec()
    private val c = Vec()
    private val pole = Vec()

    /** From the front or above, the way across the hips turned to run up the trunk. */
    private val acrossHips = Vec()

    /** Whether it is stood on what is under it here, rather than where the pose says: side on, off its side. */
    private val settles = sideOn && !depth.onSide

    private var planted = false

    /** How far it has all come up from where the pose has it, to be on the floor and not in it. */
    var raised = 0f
        private set
    private val eye = Vec(0f, 0f, 1f)

    init {
        // How wide it stands follows from the rep as a whole, so the feet don't slide as it goes.
        val whole = rep.interrupts ?: rep
        var knees = 0f
        var lean = 0f
        var split = false
        for (key in whole.keyframes) {
            val pose = key.pose
            knees = max(knees, pose.kneeAngleDeg)
            lean = max(lean, pose.torsoAngleDeg)
            if (abs(pose.farHipAngleDeg - pose.hipAngleDeg) > SPLIT ||
                abs(pose.farKneeAngleDeg - pose.kneeAngleDeg) > SPLIT
            ) {
                split = true
            }
        }
        val held = whole.hold == RepHold.BothHands || whole.hold == RepHold.Pair || whole.hold == RepHold.NearHand
        swings = held && (whole.hold == RepHold.BothHands || whole.bellLag > 0f || whole.showsTrail)
        hikes = held && !whole.implement.inFist && (whole.bellLag > 0f || whole.showsTrail)
        val planted = whole.root == RepRoot.Ankle
        stance = depth.stance ?: when {
            split -> 0.062f
            !planted -> 0.052f
            swings && lean > HINGED -> if (hikes || whole.hold == RepHold.Pair) 0.135f else 0.112f
            knees > SQUATTED -> 0.098f
            whole.hold == RepHold.Bar -> 0.070f
            else -> 0.060f
        }
        kneesOut = if (split) 0.04f else ((stance - 0.052f) * 6.5f).coerceIn(0f, 0.42f)
        if (settles) pinFeet()
        arms = AthleteArms(this)
    }

    /**
     * A foot that every pose has in one place stays there between them too, where the joints alone would swing it. A
     * rep that breaks into another finds the foot where that one has it.
     */
    private fun pinFeet() {
        val frames = framesOf(rep.interrupts ?: rep)
        fun pinned(ankles: List<Offset>): Offset? {
            val middle = Offset(ankles.map { it.x }.average().toFloat(), ankles.map { it.y }.average().toFloat())
            return middle.takeIf { ankles.all { (it - middle).getDistance() < STAYS } }
        }
        near.pinned = pinned(frames.map { it.ankle })
        far.pinned = pinned(frames.map { it.farAnkle })
        if (rep.interrupts != null) {
            val first = framesOf(rep).first()
            near.leaves = first.ankle
            far.leaves = first.farAnkle
        }
        // On its hands and both feet, it never takes those off the floor, however the pose rocks them.
        planted = rep.root == RepRoot.Hand && !hangs &&
            frames.all { !it.showsFarSide && min(it.heel.y, it.toe.y) - BodyProportions.SOLE < ROCKS }
    }

    private fun framesOf(rep: ExerciseRep): List<BodyFrame> = rep.keyframes.map { key ->
        BodyFrame().apply {
            place(key.pose.angles(), rep.root, rep.anchor, rep.facing, rep.hold, implement = rep.implement)
        }
    }

    /** Where a foot is that the pose has at [ankle]: where it is pinned, if it is, or on its way from there. */
    private fun footAt(limb: Limb, ankle: Offset): Offset {
        val held = limb.pinned ?: return ankle
        val leaves = limb.leaves ?: return held
        return ankle + (held - leaves) * (1f - eased((ankle - leaves).getDistance(), 0f, LETS_GO))
    }

    /**
     * Stands the athlete where it is at [progress] of the rep, a swung bell where it was a moment before. [frame],
     * [angles] and [lagged] are the caller's to use again.
     */
    fun placeAt(progress: Float, frame: BodyFrame, angles: FloatArray, lagged: FloatArray) {
        rep.anglesAt(progress, angles)
        var bell = Float.NaN
        var farBell = Float.NaN
        if (rep.bellLag > 0f && progress >= 0f) {
            rep.anglesAt(looped(progress - rep.bellLag), lagged)
            bell = lagged[BodyPose.SHOULDER] - lagged[BodyPose.TORSO] + lagged[BodyPose.ELBOW] + lagged[BodyPose.BELL]
            farBell = lagged[BodyPose.FAR_SHOULDER] - lagged[BodyPose.TORSO] + lagged[BodyPose.FAR_ELBOW] +
                lagged[BodyPose.FAR_BELL]
        }
        frame.place(angles, rep.root, rep.anchor, rep.facing, rep.hold, bell, farBell, rep.implement)
        place(frame, angles)
    }

    /** Stands the athlete where [frame] and its [angles] (in [BodyPose.angles]' order) have the flat figure. */
    fun place(frame: BodyFrame, angles: FloatArray) {
        bow = angles[BodyPose.SPINE_BOW]
        raised = 0f
        if (sideOn && depth.onSide) {
            // Propped on a forearm, that is what is on the floor.
            val off = frame.elbow.y - FOREARM_DEEP
            if (off > 0f && off < FALLS) frame.raise(-off)
        }
        placeTrunk(frame)
        placeLegs(frame, angles)
        // Its back is deeper than the flat one's, and rolls under it as it curls up: it lies on the floor, not in it.
        val above = rep.facing == RepFacing.Above
        val rise = riseOf(frame, above)
        if (rise != 0f) {
            raised += rise
            if (!above) frame.raise(rise)
            placeTrunk(frame)
            placeLegs(frame, angles)
        }
        arms.place(frame, angles)
    }

    /** How far it has to come up to be on what is under it; under 0, down, where the flat figure lies on that. */
    private fun riseOf(frame: BodyFrame, above: Boolean): Float {
        val rise = -rig.lowOf(this, above) - GIVES
        if (rise >= 0f) return rise
        if (above) return 0f
        val off = if (sideOn) eased(frame.trunkLow(), 0.012f, 0.05f) else eased(frame.trunkLow(), 0.06f, FALLS)
        return max(rise, -FALLS) * (1f - off)
    }

    private fun placeLegs(frame: BodyFrame, angles: FloatArray) {
        if (settles) settle(frame, angles)
        placeLeg(near, frame.knee, frame.hip, frame.ankle, frame.heel, frame.toe, nearSide = true, angles)
        placeLeg(
            far,
            frame.farKnee,
            frame.farHip,
            frame.farAnkle,
            frame.farHeel,
            frame.farToe,
            nearSide = false,
            angles,
        )
        tuck = tuckOf()
    }

    // What is under it --------------------------------------------------------------------------------

    /**
     * Sets its feet down on the floor, the mat or the bench they are on. The flat pose has a stiff foot; the athlete's
     * own shoe bends at the ball.
     */
    private fun settle(frame: BodyFrame, angles: FloatArray) {
        stand(near, frame.ankle, frame.heel, frame.toe, angles[BodyPose.FOOT_PITCH])
        stand(far, frame.farAnkle, frame.farHeel, frame.farToe, angles[BodyPose.FAR_FOOT_PITCH])
        val nearGap = gapUnder(near)
        val farGap = gapUnder(far)
        val fall = min(nearGap, farGap)
        // Upright on feet that are both off the floor by more than they are held up, it comes down onto them.
        val upright = eased(up.y, 0.55f, 0.85f)
        if (hips.y < SITS) {
            near.ankle.y -= nearGap
            far.ankle.y -= farGap
            return
        }
        if (fall > 0f && upright > 0f) {
            frame.raise(-fall * upright)
            raised -= fall * upright
            placeTrunk(frame)
        }
        near.ankle.y -= nearGap
        far.ankle.y -= farGap
        if (fall > 0f && upright < 1f) {
            if (nearGap < farGap) sag(frame, frame.ankle, near) else sag(frame, frame.farAnkle, far)
        }
    }

    /** Places a foot as the pose has it, and works out what it is over and how far off that it is held. */
    private fun stand(limb: Limb, ankle: Offset, heel: Offset, toe: Offset, pitch: Float) {
        val at = footAt(limb, ankle)
        limb.ankle.set(at.x, at.y, 0f)
        val high = limb.ankle.y - if (limb.pinned == null) max(raised, 0f) else 0f
        var low = min(heel.y, toe.y) - ankle.y + high - BodyProportions.SOLE
        limb.under = topUnder(limb.ankle.x, low)
        limb.foot.set(toe.x - heel.x, toe.y - heel.y, 0f).unit(front)
        if (pitch == 0f) {
            // One the pose says nothing of, as high as it would stand, stands flat however its shin leans.
            val stood = high - BodyProportions.ANKLE - limb.under
            val flat = (1f - eased(stood, 0.012f, 0.05f)) * (1f - eased(abs(limb.foot.y), 0.60f, 0.85f))
            limb.foot.y *= 1f - flat
            limb.foot.unit(front)
            low = mix(low, stood + limb.under, flat)
        }
        limb.lifted = if (planted) min(low - limb.under, 0f) else low - limb.under
        limb.instep.set(-limb.foot.y, limb.foot.x, 0f)
        layOnLaces(limb)
        // The toes stay on the floor as the heel comes up off it.
        val rises = Angles.radians(pitch)
        val grounded = 1f - eased(limb.lifted, 0.02f, 0.06f)
        limb.toes = if (rises > 0f && rises < TIPPED) rises.coerceAtMost(TOES_BEND) * grounded else 0f
    }

    /** The top of a bench that something at [x] and [height] is on, or the floor at 0. */
    private fun topUnder(x: Float, height: Float): Float {
        for (prop in rep.props) {
            if (prop is RepBench && prop.holds(x, height)) return prop.height
        }
        return 0f
    }

    /** Laid on its laces, a shoe that is lower at the toe lies on that too. */
    private fun layOnLaces(limb: Limb) {
        val laid = LACES * eased(-limb.instep.y, 0.80f, 0.98f)
        if (laid == 0f) return
        a.set(limb.foot)
        limb.foot.scale(cos(laid)).add(limb.instep, sin(laid))
        limb.instep.scale(cos(laid)).add(a, -sin(laid))
    }

    /** How far down [limb]'s shoe has to come to be as near what is under it as the pose means it. */
    private fun gapUnder(limb: Limb): Float {
        val meant = max(0f, limb.lifted) * eased(limb.lifted, 0.008f, 0.05f)
        val gap = limb.ankle.y + soleUnder(limb) - limb.under - meant
        return gap * (1f - eased(limb.lifted, 0.06f, 0.16f))
    }

    /** How far below the ankle the lowest of the shoe is, below being under 0. */
    private fun soleUnder(limb: Limb): Float {
        var low = Float.MAX_VALUE
        for (i in SHOE.indices step 2) low = min(low, limb.foot.y * SHOE[i] + limb.instep.y * SHOE[i + 1])
        val c = cos(limb.toes)
        val s = sin(limb.toes)
        val along = limb.foot.y * c + limb.instep.y * s
        val rise = limb.instep.y * c - limb.foot.y * s
        val ball = limb.foot.y * BALL_ALONG - limb.instep.y * BALL_UNDER
        for (i in TOE_END.indices step 2) low = min(low, ball + along * TOE_END[i] + rise * TOE_END[i + 1])
        return low
    }

    /** On its hands with its feet lower than the pose has them, its hips come down as far as legs that long let. */
    private fun sag(frame: BodyFrame, drawn: Offset, limb: Limb) {
        val leg = hypot(drawn.x - frame.hip.x, drawn.y - frame.hip.y)
        val trunk = hypot(neck.x - hips.x, neck.y - hips.y)
        val x = limb.ankle.x - neck.x
        val y = limb.ankle.y - neck.y
        val long = hypot(x, y)
        if (long < SMALL || leg < LEG * 0.8f) return
        val reach = min(long, (leg + trunk) * 0.9995f)
        if (long > reach) {
            val slid = x * (1f - reach / long)
            near.ankle.x -= slid
            far.ankle.x -= slid
        }
        val along = (trunk * trunk - leg * leg + reach * reach) / (2f * reach)
        val off = sqrt((trunk * trunk - along * along).coerceAtLeast(0f))
        val side = if ((hips.x - neck.x) * -y + (hips.y - neck.y) * x < 0f) -1f else 1f
        hips.set(neck.x + (x * along - y * off * side) / long, neck.y + (y * along + x * off * side) / long, 0f)
        up.between(hips, neck).unit(up)
        front.set(up.y, -up.x, 0f)
        if (depth.faceUp) front.scale(-1f)
        faceTrunk()
    }

    // The trunk ---------------------------------------------------------------------------------------

    private fun placeTrunk(frame: BodyFrame) {
        if (sideOn) {
            hips.set(frame.hip.x, frame.hip.y, 0f)
            neck.set(frame.shoulder.x, frame.shoulder.y, 0f)
            up.between(hips, neck).unit(eye)
            if (depth.onSide) {
                front.set(eye).squareTo(up)
                // The pose has the lower shoulder and hip, and the spine is over them.
                val lower = if (nearIsRight) -1f else 1f
                right.cross(front, up)
                hips.add(right, lower * HIP_OUT)
                neck.add(right, lower * SHOULDER_OUT)
                up.between(hips, neck).unit(eye)
                front.set(eye).squareTo(up)
            } else {
                front.set(up.y, -up.x, 0f)
                if (depth.faceUp) front.scale(-1f)
            }
        } else {
            hips.set(frame.hips.x, frame.hips.y, depth.hips + raised)
            acrossHips.set(-(frame.hip.y - frame.farHip.y), frame.hip.x - frame.farHip.x, 0f)
            val x = frame.neck.x - frame.hips.x
            val y = frame.neck.y - frame.hips.y
            val drawn = hypot(x, y).coerceAtLeast(SMALL)
            val long = BodyProportions.TORSO
            val rise = depth.neck?.let { it - depth.hips } ?: sqrt((long * long - drawn * drawn).coerceAtLeast(0f))
            val across = sqrt((long * long - rise * rise).coerceAtLeast(0f))
            neck.set(hips.x + x / drawn * across, hips.y + y / drawn * across, hips.z + rise)
            up.between(hips, neck).unit(eye)
            front.set(0f, 0f, if (depth.prone) -1f else 1f).squareTo(up)
        }
        faceTrunk()
    }

    /** What follows from which way the trunk is [up] and [front]. */
    private fun faceTrunk() {
        right.cross(front, up)
        pelvisUp.set(up)
        if (!sideOn) {
            // Across the hips as the pose has them, and half of the way the trunk leans.
            a.set(acrossHips).unit(up)
            pelvisUp.scale(0.45f).add(a, 0.55f).unit(up)
        }
        pelvisFront.set(front).squareTo(pelvisUp, front)
        rightSide.out.set(right)
        leftSide.out.set(right).scale(-1f)
        // On its feet and leaning over, the head lifts to look ahead of it rather than at the floor.
        val lean = atan2(up.x, up.y)
        gaze = if (sideOn && !depth.onSide) (lean * GAZE).coerceIn(-0.12f, 0.45f) else 0f
    }

    /** The pelvis follows the thighs a little of the way once they are well folded, and arches a little after them. */
    private fun tuckOf(): Float {
        var folded = 0f
        for (limb in arrayOfLimbs) {
            a.between(limb.hip, limb.knee).unit(up)
            val angle = atan2(a dot front, -(a dot up))
            folded += eased(angle, 0.7f, 2.2f) * 0.24f - eased(-angle, 0.1f, 0.7f) * 0.10f
        }
        return folded / 2f
    }

    private val arrayOfLimbs = arrayOf(rightSide, leftSide)

    // A leg -------------------------------------------------------------------------------------------

    @Suppress("detekt.LongParameterList") // A leg's joints as the flat figure has them.
    private fun placeLeg(
        limb: Limb,
        knee: Offset,
        hip: Offset,
        ankle: Offset,
        heel: Offset,
        toe: Offset,
        nearSide: Boolean,
        angles: FloatArray,
    ) {
        a.cross(pelvisFront, pelvisUp)
        limb.hip.set(hips).add(a, if (limb === rightSide) HIP_OUT else -HIP_OUT)
        if (sideOn) aimSide(limb, knee, hip, ankle, nearSide) else aimFront(limb, knee, ankle, nearSide)
        c.set(front)
        bend(limb.hip, limb.ankle, THIGH, SHIN, pole, limb.knee, limb.kneecap, c)
        placeFoot(limb, heel, toe, angles[if (nearSide) BodyPose.FOOT_PITCH else BodyPose.FAR_FOOT_PITCH])
    }

    /** Side on, sets the ankle out from the middle and leaves in [pole] which way the knee goes. */
    private fun aimSide(limb: Limb, knee: Offset, hip: Offset, ankle: Offset, nearSide: Boolean) {
        if (depth.onSide) {
            val rests = if (nearSide && ankle.y < SHOE_LIES * 2.5f) SHOE_LIES else ankle.y
            limb.ankle.set(ankle.x, rests, 0f).add(limb.out, if (nearSide) 0f else 2f * HIP_OUT)
        } else {
            limb.ankle.z = if (nearSide) stance else -stance
        }
        if (nearSide && depth.footAcross != null) {
            // The shin lies across the mat on its outside, the knee down on it and out to its own side.
            limb.ankle.set(ankle.x + depth.footAhead, SHOE_LIES, depth.footAcross)
            pole.set(0.8f, 0f, 0f).add(limb.out, 1f)
        } else {
            pole.setFold(hip, knee, ankle, ahead = true, front).add(limb.out, kneesOut)
        }
    }

    /** From the front or above, sets how near the eye the ankle is and leaves in [pole] which way the knee goes. */
    private fun aimFront(limb: Limb, knee: Offset, ankle: Offset, nearSide: Boolean) {
        val given = if (nearSide) depth.foot else depth.farFoot
        val sign = if (nearSide) 1f else -1f
        limb.ankle.set(ankle.x + sign * 0.013f * across(limb), ankle.y, 0f)
        val flat = hypot(limb.ankle.x - limb.hip.x, limb.ankle.y - limb.hip.y)
        limb.ankle.z = given ?: (hips.z + toEye(LEG, flat))
        pole.setAside(limb.hip, knee, limb.ankle)
            .add(eye, depth.kneeOut * if (depth.prone) -0.2f else 1f).add(front, SMALL)
    }

    /** How much of a limb's way out lies along the picture's own across: all of it standing, none lying on a side. */
    private fun across(limb: Limb): Float = abs(limb.out.x)

    private fun placeFoot(limb: Limb, heel: Offset, toe: Offset, pitch: Float) {
        a.between(limb.knee, limb.ankle).unit(up)
        when {
            depth.footAcross != null && limb === near -> {
                limb.toes = 0f
                limb.foot.set(a).add(front, 0.45f).unit(front)
                limb.instep.set(front).add(limb.out, 0.2f).squareTo(limb.foot, front)
            }

            settles -> {
                // Turned out with its knee, all but level with it when it stands on the floor.
                val low = heel.y - raised < LOW && toe.y - raised < LOW
                limb.foot.add(limb.out, kneesOut * if (low) 0.9f else 0.4f).squareTo(limb.instep)
            }

            sideOn -> {
                limb.toes = if (toe.y < LOW) Angles.radians(pitch).coerceIn(0f, TOES_BEND) else 0f
                footOfShin(limb, 0f)
            }

            else -> placeFrontFoot(limb)
        }
    }

    /** Points a foot where the front of its shin does, whose way down is in [a], and [down] that way. */
    private fun footOfShin(limb: Limb, down: Float) {
        limb.foot.set(limb.kneecap).add(a, down).unit(front)
        limb.instep.set(a).scale(-1f).squareTo(limb.foot, front)
    }

    private fun placeFrontFoot(limb: Limb) {
        limb.toes = 0f
        if (rep.facing == RepFacing.Front && a.y < -0.6f && limb.ankle.y < 0.12f) {
            limb.foot.set(0f, 0f, 1f).add(limb.out, 0.22f).unit()
            limb.instep.set(0f, 1f, 0f)
        } else {
            footOfShin(limb, 0.35f)
        }
        keepAbove(limb)
    }

    /** A shoe that would be through the mat is brought up onto it, its leg bending for that. */
    private fun keepAbove(limb: Limb) {
        val above = rep.facing == RepFacing.Above
        var low = 0f
        for (i in SHOE.indices step 2) {
            val at = if (above) {
                limb.ankle.z + limb.foot.z * SHOE[i] + limb.instep.z * SHOE[i + 1]
            } else {
                limb.ankle.y + limb.foot.y * SHOE[i] + limb.instep.y * SHOE[i + 1]
            }
            low = min(low, at)
        }
        // Lying on one side, the lower foot is on the mat too.
        if (!above && limb.out.y < -0.7f && limb.ankle.y < SHOE_LIES * 5f) low = limb.ankle.y - SHOE_LIES
        if (low == 0f) return
        if (above) limb.ankle.z -= low else limb.ankle.y -= low
        bend(limb.hip, limb.ankle, THIGH, SHIN, pole, limb.knee, limb.kneecap, front)
    }

    // Its reach ---------------------------------------------------------------------------------------

    /** Every place the athlete and what it holds come out to, with the room round it, for fitting a camera to. */
    inline fun forEachReach(each: (x: Float, y: Float, z: Float, room: Float) -> Unit) {
        reachOf(neck, up, 0.115f, 0.082f, each)
        for (side in 0..1) {
            val limb = if (side == 0) rightSide else leftSide
            each(limb.shoulder.x, limb.shoulder.y, limb.shoulder.z, 0.045f)
            each(limb.elbow.x, limb.elbow.y, limb.elbow.z, 0.03f)
            reachOf(limb.wrist, limb.along, if (limb.curl < 0.2f) 0.10f else 0.05f, 0.03f, each)
            each(limb.hip.x, limb.hip.y, limb.hip.z, 0.075f)
            each(limb.knee.x, limb.knee.y, limb.knee.z, 0.045f)
            reachOf(limb.ankle, limb.foot, 0.115f, 0.03f, each)
            reachOf(limb.ankle, limb.foot, -0.04f, 0.035f, each)
        }
        for (hand in 0..1) {
            val held = if (hand == 0) weight else farWeight
            if (!held.shown) continue
            if (rep.hold == RepHold.Bar) {
                reachOf(held.at, held.handle, 0.36f, 0.12f, each)
                reachOf(held.at, held.handle, -0.36f, 0.12f, each)
            } else if (rep.implement.inFist) {
                each(held.at.x, held.at.y, held.at.z, 0.075f)
            } else {
                reachOf(held.at, held.down, 0.12f, 0.07f, each)
            }
        }
    }

    @Suppress("detekt.LongParameterList") // A place, a way from it, and the room there.
    inline fun reachOf(at: Vec, way: Vec, far: Float, room: Float, each: (Float, Float, Float, Float) -> Unit) =
        each(at.x + way.x * far, at.y + way.y * far, at.z + way.z * far, room)

    companion object {
        const val HIP_OUT = 0.052f
        const val SHOULDER_OUT = 0.102f
        const val UPPER_ARM = BodyProportions.UPPER_ARM
        const val FOREARM = BodyProportions.FOREARM
        const val ARM = UPPER_ARM + FOREARM
        const val THIGH = BodyProportions.THIGH
        const val SHIN = BodyProportions.SHIN
        const val LEG = THIGH + SHIN

        /** From the wrist to the middle of a fist, along the hand and out of its palm. */
        const val GRIP_ALONG = 0.049f
        const val GRIP_DEEP = 0.013f

        /** How far a shoe's laces slope down to its toe, in radians. */
        private const val LACES = 0.30f

        /** A hand or a foot this near a floor or a bench is on it. */
        const val ON_SURFACE = 0.075f
        private const val GAZE = 0.30f
        private const val SPLIT = 6f
        private const val HINGED = 35f
        private const val SQUATTED = 60f
        const val LOW = 0.05f
        const val SMALL = 1e-4f

        /** How near one place a foot is in every pose to be planted there, and the most its toes bend back. */
        private const val STAYS = 0.012f

        /** A foot this far from where it was pinned is let go of. */
        private const val LETS_GO = 0.15f
        private const val TOES_BEND = 1.05f
        private const val ROCKS = 0.11f

        /** Hips lower than this are sat on, and a forearm is this deep from its bone. */
        private const val SITS = 0.16f
        private const val FOREARM_DEEP = 0.050f

        /** The most it comes down for what is under it to be on the floor. */
        private const val FALLS = 0.12f

        /** A foot pitched past this, in radians, is on its laces and not its toes. */
        private const val TIPPED = 1.75f

        /** The shoe's outline from the ankle: along the foot and up it, a point, back of the ball and ahead of it. */
        private val SHOE =
            floatArrayOf(-0.045f, -0.0375f, 0.066f, -0.040f, -0.040f, 0.036f, 0.022f, 0.050f, 0.062f, 0.018f)

        /** Half as wide as a shoe is, lying on its side. */
        private const val SHOE_LIES = 0.034f
        private const val BALL_ALONG = 0.074f
        private const val BALL_UNDER = 0.0314f
        private val TOE_END = floatArrayOf(0.036f, 0.003f, 0.0395f, 0.012f, 0.022f, 0.030f)

        /** How far a mat gives under it. */
        private const val GIVES = 0.006f
    }
}

/** Whether something at [x] and [height] is on this bench, or all but. */
internal fun RepBench.holds(x: Float, height: Float): Boolean =
    x in from - OVER_END..to + OVER_END && abs(height - this.height) < AthletePose.ON_SURFACE

/** How far past a bench's end a hand or a foot is still on it. */
private const val OVER_END = 0.03f

/** What is left of [long] toward the eye once [flat] of it is across the picture. */
internal fun toEye(long: Float, flat: Float): Float = sqrt((long * long - flat * flat).coerceAtLeast(0f))

/**
 * Makes this which way the joint [middle] is bent off the straight between [from] and [to], or, all but straight, the
 * way such a joint goes: a knee [ahead], an elbow behind.
 */
internal fun Vec.setFold(from: Offset, middle: Offset, to: Offset, ahead: Boolean, front: Vec): Vec {
    val x = to.x - from.x
    val y = to.y - from.y
    val long = hypot(x, y).coerceAtLeast(AthletePose.SMALL)
    val off = ((middle.x - from.x) * -y + (middle.y - from.y) * x) / long
    val sign = if (ahead) 1f else -1f
    val way = if (off + sign * 0.004f < 0f) -1f else 1f
    return set(-y / long * way, x / long * way, 0f).unit(front)
}

/** From the front or above, makes this which way across the picture [middle] is off between two joints. */
internal fun Vec.setAside(from: Vec, middle: Offset, to: Vec): Vec {
    val x = middle.x - (from.x + to.x) / 2f
    val y = middle.y - (from.y + to.y) / 2f
    val size = hypot(x, y).coerceAtLeast(0.03f)
    return set(x / size, y / size, 0f)
}
