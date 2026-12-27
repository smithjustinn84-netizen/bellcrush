package dev.justinsmith.bellcrush.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import dev.justinsmith.bellcrush.ui.athlete.AthleteBody
import dev.justinsmith.bellcrush.ui.athlete.AthletePose
import dev.justinsmith.bellcrush.ui.athlete.AthleteRig
import dev.justinsmith.bellcrush.ui.athlete.Bone
import dev.justinsmith.bellcrush.ui.athlete.Bones
import dev.justinsmith.bellcrush.ui.athlete.Camera
import dev.justinsmith.bellcrush.ui.athlete.Gear
import dev.justinsmith.bellcrush.ui.athlete.Ground
import dev.justinsmith.bellcrush.ui.athlete.Held
import dev.justinsmith.bellcrush.ui.athlete.Palette
import dev.justinsmith.bellcrush.ui.athlete.Solid
import dev.justinsmith.bellcrush.ui.athlete.Vec
import dev.justinsmith.bellcrush.ui.athlete.eased
import dev.justinsmith.bellcrush.ui.athlete.newPrint
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * [rep]'s athlete stood on a canvas of [size] for [mode]: the camera and how close it is, the body and what it is done
 * with, and in [DemoDisplayMode.Detail] the weight's dashed path. Built once per `(rep, size, mode, colors)` inside
 * `drawWithCache`; what changes a frame changes in place, and nothing is made.
 */
@Suppress("detekt.TooManyFunctions") // Stage geometry & sampling helpers grouped in one cached holder.
internal class DemoStage(
    private val rep: ExerciseRep,
    private val size: Size,
    private val mode: DemoDisplayMode,
    colors: ExerciseDemoColors,
    density: Density,
) {
    private val above = rep.facing == RepFacing.Above

    /** One hand lifts and the other is on a bench, which is then under that one alone. */
    private val lonely = rep.hold == RepHold.NearHand && rep.oneSided

    /** The flat figure, and the athlete standing where it has its joints. */
    private val angles = FloatArray(BodyPose.JOINTS)
    private val laggedAngles = FloatArray(BodyPose.JOINTS)
    private val frame = BodyFrame()

    val camera = Camera(above)

    /** The middle of what the rep reaches, which the camera looks at. */
    private val middle = Vec()

    /** For a rep that breaks into another, that one's stage: the camera sets out from where it was there. */
    private val before = rep.interrupts?.let { DemoStage(it, size, mode, colors, density) }
    private val around: Float
    private val over: Float

    /** Whether a finger has turned the camera, in radians from where it starts. */
    var orbit = 0f
        set(value) {
            if (value == field) return
            field = value
            look()
        }

    /**
     * Everything the figure reaches as the rep goes, as x, y, z and the room round it: what the camera is fitted to
     * from wherever it looks. With a point's step of the rep, for a figure the picture follows.
     */
    private val cloud: FloatArray
    private val cloudPerStep: Int
    private val pad: Float = size.minDimension * FRAME_PAD
    private var left = 0f
    private var right = 0f
    private var low = 0f
    private var high = 0f

    /** Optional clip rect in screen coordinates when [ExerciseRep.crop] is active. */
    var clipRect: Rect? = null
        private set

    val palette = Palette(dark = colors.onDark, iron = colors.bell)

    val body = AthleteBody.shared
    val rig = AthleteRig(body, Bones(Bone.ATHLETE))
    val pose = AthletePose(rep, rig)
    val print = newPrint()

    /** What the lift is done on, against or from; a weight for each hand that holds one. */
    val furniture: List<Solid>
    val weight: Solid?
    val mat: Solid?

    val ground = Ground(above, cell = if (mode == DemoDisplayMode.Thumb) THUMB_CELL else CELL)

    /** The middle of the pool of light on the floor, how wide it is, and how high the floor is: under a mat's top. */
    val poolAt: Offset
    val poolRadius: Float
    val floor: Float

    /** Dashed bell trajectory & keyframe rings (only populated in [DemoDisplayMode.Detail]). */
    private val path: FloatArray?
    private val marks: List<Int>
    val trajectory = Path()
    val keyMarks = FloatArray(MOST_MARKS * 2)
    var keyMarkCount = 0
        private set

    val hairline = with(density) { Sizes.hairline.toPx() }
    val halo = with(density) { Sizes.demoPath.toPx() }
    private val dashes: PathEffect =
        with(density) { PathEffect.dashPathEffect(floatArrayOf(Sizes.demoDash.toPx(), Sizes.demoDashGap.toPx())) }
    val pathStyle = Stroke(with(density) { Sizes.demoPath.toPx() }, cap = StrokeCap.Round, pathEffect = dashes)
    val trailStyle = Stroke(with(density) { Sizes.demoTrail.toPx() }, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val markStyle = Stroke(hairline)

    private val activeTrail = Path()
    private val whole = Path()
    private val measure = PathMeasure()
    private val travelled = FloatArray(SAMPLES + 1)

    /** The ribbon behind a moving weight: x and y on the canvas a point, oldest first. */
    val ribbon = FloatArray(RIBBON_STEPS * 2)
    var ribbonCount = 0
        private set
    val scratch = Path()

    /** Smoothed per-step tops of the picture for [ExerciseRep.follows] in Compact mode. */
    private val followTops: FloatArray?

    init {
        val steps = if (mode == DemoDisplayMode.Thumb && rep.crop == null) 1 else SAMPLES
        val reach = ArrayList<Float>()
        val route = if (mode == DemoDisplayMode.Detail && rep.showsTrajectory) FloatArray((SAMPLES + 1) * 3) else null
        var next = 0
        var tallest = 0f
        var lowest = Float.MAX_VALUE
        for (step in 0..steps) {
            poseAt(if (steps == 1) rep.still else step.toFloat() / steps)
            tallest = max(tallest, pose.neck.y)
            lowest = min(lowest, pose.neck.y)
            pose.forEachReach { x, y, z, room ->
                reach += x
                reach += y
                reach += z
                reach += room
            }
            if (route != null && steps == SAMPLES) {
                val at = pose.weight.middle(rep)
                route[next++] = at.x
                route[next++] = at.y
                route[next++] = at.z
            }
        }
        cloudPerStep = reach.size / (steps + 1)
        path = route
        marks = rep.keyframes.indices.filterNot { rep.keyframes[it].passing }
            .map { (rep.timeOf(it) * SAMPLES).toInt().coerceIn(0, SAMPLES) }
            .distinct()
            .take(MOST_MARKS)

        var highest = 0f
        for (i in reach.indices step POINT) highest = max(highest, reach[i + (if (above) 2 else 1)] + reach[i + ROOM])
        val onFloor = rep.props.none { it !is RepBand } && rep.crop?.let { it.top < FLOOR_SHOWS } != false
        // Done low throughout, or begun lying down with a weight.
        val low = if (rep.hold == RepHold.Free) tallest < MAT_BELOW else lowest < LIES
        val matted = onFloor && (above || low)
        mat = if (matted) Gear.mat(reach, above).also { if (rep.crop == null) reachOfMat(reach, it) } else null
        floor = if (mat == null) 0f else -Gear.MAT_THICK
        reachOfProps(reach, highest)
        if (rep.facing == RepFacing.Side && rep.root == RepRoot.Ankle && mode == DemoDisplayMode.Detail) {
            // A lift done standing shows how tall the athlete stands, whatever part of it is on screen.
            reach.addAll(listOf(0f, 1f, 0f, 0f))
        }
        cloud = reach.toFloatArray()

        poolAt = middleOf(cloud)
        poolRadius = poolOf(cloud)
        furniture = rep.props.mapNotNull {
            when (it) {
                is RepBench -> Gear.bench(it, beside = lonely)
                is RepRail -> Gear.rail(it)
                is RepBand, is RepWall -> null
            }
        } + rep.bands.flatMap { listOf(it.from, it.to) }.filterIsInstance<RepBandEnd.Post>()
            .map { Gear.post(it.at.x, it.at.y) }
        weight = when {
            rep.hold == RepHold.Free -> null
            rep.hold == RepHold.Bar -> Gear.barbell
            rep.implement == RepImplement.Kettlebell -> Gear.kettlebell
            rep.implement == RepImplement.DumbbellUpright -> Gear.uprightDumbbell
            else -> Gear.dumbbell
        }

        val wallAhead = rep.props.any { it is RepWall && it.x > poolAt.x }
        around = when (rep.facing) {
            RepFacing.Side -> when {
                wallAhead -> -SIDE_AROUND

                // Its other foot is on the floor behind the box.
                rep.props.any { it is RepBench && it.box } -> BOX_AROUND

                highest < LYING -> LYING_AROUND + rep.depth.turned

                else -> SIDE_AROUND + rep.depth.turned
            }

            RepFacing.Front -> FRONT_AROUND

            RepFacing.Above -> ABOVE_AROUND
        } * RADIANS
        over = when {
            above -> ABOVE_OVER
            rep.facing == RepFacing.Front -> FRONT_OVER
            highest < LYING -> LYING_OVER
            else -> SIDE_OVER
        } * RADIANS
        var minX = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (i in cloud.indices step POINT) {
            minX = min(minX, cloud[i])
            maxX = max(maxX, cloud[i])
            minY = min(minY, cloud[i + 1])
            maxY = max(maxY, cloud[i + 1])
        }
        middle.set((minX + maxX) * HALF, (minY + maxY) * HALF, 0f)
        look()
        followTops = if (rep.follows && mode == DemoDisplayMode.Compact && rep.crop == null) followed() else null
    }

    /** Turns the camera to [orbit] and comes as near as shows all the rep reaches. */
    private fun look() {
        camera.look(around + orbit, over)
        camera.target.set(middle)
        camera.scale = 1f
        camera.x = 0f
        camera.y = 0f
        left = Float.MAX_VALUE
        right = -Float.MAX_VALUE
        low = Float.MAX_VALUE
        high = -Float.MAX_VALUE
        val crop = rep.crop
        if (crop != null) {
            for (corner in listOf(crop.topLeft, crop.topRight, crop.bottomLeft, crop.bottomRight)) {
                hold(camera.place(corner.x, corner.y, 0f), 0f)
            }
        } else {
            for (i in cloud.indices step POINT) {
                val x = cloud[i]
                val y = cloud[i + 1]
                val z = cloud[i + 2]
                hold(camera.place(x, y, z), cloud[i + ROOM] * camera.nearness(camera.depthOf(x, y, z)))
            }
        }
        fit(low)
        if (crop != null) {
            val scale = camera.scale
            clipRect = Rect(
                camera.x + left * scale,
                camera.y + low * scale,
                camera.x + right * scale,
                camera.y + high * scale,
            )
        }
        layPath()
    }

    private fun hold(at: Offset, room: Float) {
        left = min(left, at.x - room)
        right = max(right, at.x + room)
        low = min(low, at.y - room)
        high = max(high, at.y + room)
    }

    /** Comes as near as fits what is between [left] and [right], down from [top]: y runs down the canvas. */
    private fun fit(top: Float) {
        val wide = (right - left).coerceAtLeast(MIN_SPAN)
        val tall = (high - top).coerceAtLeast(MIN_SPAN)
        val scale = min((size.width - pad * 2f) / wide, (size.height - pad * 2f) / tall)
        camera.scale = scale
        camera.x = size.width * HALF - (left + right) * HALF * scale
        camera.y = size.height * HALF - (top + high) * HALF * scale
    }

    /**
     * Moves the camera for [progress]: after a figure it follows ([ExerciseRep.follows]), or, for a rep that breaks
     * into another, off from where that one is seen and back to it, so nothing jumps as it starts or ends.
     */
    fun frameFor(progress: Float) {
        if (before == null) return follow(progress)
        before.orbit = orbit
        camera.target.set(middle)
        fit(low)
        val near = min(progress, 1f - progress)
        camera.mixWith(before.camera, 1f - eased(near, 0f, PULLS_BACK))
    }

    private fun follow(progress: Float) {
        val table = followTops ?: return
        val at = looped(progress.coerceAtLeast(0f)) * FOLLOW_STEPS
        val step = at.toInt().coerceIn(0, FOLLOW_STEPS - 1)
        val next = (step + 1) % FOLLOW_STEPS
        fit(table[step] + (table[next] - table[step]) * (at - step))
    }

    /** Stands the athlete where it is at [progress], in place. */
    fun poseAt(progress: Float): AthletePose {
        pose.placeAt(progress, frame, angles, laggedAngles)
        return pose
    }

    /** Where a celebration's shockwave sets out from: what the figure raises, or the hips of one that bows. */
    fun celebrated(): Offset =
        camera.place(if (rep.hold == RepHold.Free) pose.hips else pose.weight.middle(rep))

    /** Samples the ribbon behind the weight at [progress] into [ribbon], and leaves the athlete where it is then. */
    fun layRibbon(progress: Float) {
        ribbonCount = 0
        if (rep.showsTrail && progress >= 0f) {
            for (i in 0..<RIBBON_STEPS) {
                poseAt(looped(progress - TRAIL_SHARE * (RIBBON_STEPS - 1 - i) / (RIBBON_STEPS - 1)))
                val at = camera.place(pose.weight.middle(rep))
                ribbon[2 * i] = at.x
                ribbon[2 * i + 1] = at.y
            }
            ribbonCount = RIBBON_STEPS
        }
        poseAt(progress)
    }

    /** Active stretch along the dashed trajectory behind [progress] (used in [DemoDisplayMode.Detail]). */
    fun trailTo(progress: Float, share: Float): Path {
        val length = travelled.last()
        activeTrail.rewind()
        if (length <= 0f) return activeTrail
        val spot = looped(progress.coerceAtLeast(0f)) * SAMPLES
        val index = spot.toInt().coerceAtMost(SAMPLES - 1)
        val head = travelled[index] + (travelled[index + 1] - travelled[index]) * (spot - index)
        val tail = head - length * share
        if (tail < 0f) measure.getSegment(length + tail, length, activeTrail, true)
        measure.getSegment(tail.coerceAtLeast(0f), head, activeTrail, true)
        return activeTrail
    }

    /**
     * How far up the picture goes at each step of the rep, at a scale of 1: over what is about to rise and what has
     * just come down, and no faster than an eye follows.
     */
    private fun followed(): FloatArray {
        val scale = camera.scale
        val raw = FloatArray(FOLLOW_STEPS) { Float.MAX_VALUE }
        val room = cloudPerStep
        for (step in 0..<SAMPLES) {
            val into = step * FOLLOW_STEPS / SAMPLES
            for (i in step * room..<(step + 1) * room step POINT) {
                val x = cloud[i]
                val y = cloud[i + 1]
                val z = cloud[i + 2]
                val at = camera.place(x, y, z)
                val top = (at.y - camera.y) / scale - cloud[i + ROOM] * camera.nearness(camera.depthOf(x, y, z))
                raw[into] = min(raw[into], top)
            }
        }
        val tops = FloatArray(FOLLOW_STEPS) { step ->
            var top = Float.MAX_VALUE
            for (d in -FOLLOW_WINDOW..FOLLOW_WINDOW) top = min(top, raw[(step + d).mod(FOLLOW_STEPS)])
            (top - FOLLOW_HEADROOM).coerceAtLeast(low)
        }
        val most = FOLLOW_SPEED * rep.seconds / FOLLOW_STEPS
        repeat(FOLLOW_PASSES) {
            for (step in 0..<FOLLOW_STEPS) {
                tops[step] = min(tops[step], tops[(step - 1).mod(FOLLOW_STEPS)] + most)
            }
            for (step in FOLLOW_STEPS - 1 downTo 0) {
                tops[step] = min(tops[step], tops[(step + 1).mod(FOLLOW_STEPS)] + most)
            }
        }
        return tops
    }

    private fun layPath() {
        val route = path ?: return
        val points = List(SAMPLES + 1) { camera.place(route[3 * it], route[3 * it + 1], route[3 * it + 2]) }
        trajectory.rewind()
        whole.rewind()
        whole.moveTo(points[0].x, points[0].y)
        var drawing = false
        for (index in 1..points.lastIndex) {
            val from = points[index - 1]
            val to = points[index]
            whole.lineTo(to.x, to.y)
            travelled[index] = travelled[index - 1] + (to - from).getDistance()
            val retraced = (1..<index).any {
                travelled[index] - travelled[it] > halo * APART &&
                    distanceToSegment(to, points[it - 1], points[it]) < halo
            }
            if (!retraced) {
                if (!drawing) trajectory.moveTo(from.x, from.y)
                trajectory.lineTo(to.x, to.y)
            }
            drawing = !retraced
        }
        measure.setPath(whole, forceClosed = false)
        keyMarkCount = 0
        for (mark in marks) {
            keyMarks[2 * keyMarkCount] = points[mark].x
            keyMarks[2 * keyMarkCount + 1] = points[mark].y
            keyMarkCount++
        }
    }

    private fun distanceToSegment(point: Offset, from: Offset, to: Offset): Float {
        val along = to - from
        val length = along.getDistanceSquared()
        if (length == 0f) return (point - from).getDistance()
        val share = (((point - from).x * along.x + (point - from).y * along.y) / length).coerceIn(0f, 1f)
        return (point - (from + along * share)).getDistance()
    }

    private fun reachOfMat(reach: MutableList<Float>, mat: Solid) {
        // A corner's three numbers, and no room round it.
        mat.points.forEachIndexed { i, at ->
            reach += at
            if (i % (POINT - 1) == ROOM - 1) reach += 0f
        }
    }

    private fun reachOfProps(reach: MutableList<Float>, highest: Float) {
        fun point(x: Float, y: Float, z: Float, room: Float = 0f) = reach.addAll(listOf(x, y, z, room))
        for (prop in rep.props) {
            when (prop) {
                is RepBench -> for (x in listOf(prop.from, prop.to)) {
                    val deep = Gear.depthOf(prop, beside = lonely)
                    for (z in listOf(deep.start, deep.endInclusive)) {
                        point(x, 0f, z)
                        point(x, prop.height, z)
                    }
                }

                is RepWall -> for (z in listOf(-WALL_HALF, WALL_HALF)) {
                    point(prop.x, 0f, z * HALF)
                    point(prop.x, highest, z * HALF)
                }

                is RepRail -> for (z in listOf(-RAIL_HALF, RAIL_HALF)) {
                    point(prop.at.x, 0f, z)
                    point(prop.at.x, prop.at.y, z, PROP_ROOM)
                }

                is RepBand -> for (end in listOf(prop.from, prop.to)) {
                    if (end is RepBandEnd.Post) {
                        point(end.at.x, 0f, 0f, PROP_ROOM)
                        point(end.at.x, end.at.y, 0f, PROP_ROOM)
                    }
                }
            }
        }
    }

    /** Where on the floor what is in [cloud] is middled: across it, and along it. */
    private fun middleOf(cloud: FloatArray): Offset {
        var fromX = Float.MAX_VALUE
        var toX = -Float.MAX_VALUE
        var fromY = Float.MAX_VALUE
        var toY = -Float.MAX_VALUE
        for (i in cloud.indices step POINT) {
            val y = cloud[i + (if (above) 1 else 2)]
            fromX = min(fromX, cloud[i])
            toX = max(toX, cloud[i])
            fromY = min(fromY, y)
            toY = max(toY, y)
        }
        return Offset((fromX + toX) * HALF, (fromY + toY) * HALF)
    }

    private fun poolOf(cloud: FloatArray): Float {
        var wide = 0f
        for (i in cloud.indices step POINT) {
            wide = max(wide, abs(cloud[i] - poolAt.x))
            if (above) wide = max(wide, abs(cloud[i + 1] - poolAt.y))
        }
        return max(POOL_LEAST, wide + POOL_ROOM)
    }

    companion object {
        const val TRAIL_SHARE = 0.16f
        const val KEY_MARK = 2.5f
        const val WALL_HALF = 0.36f
    }
}

private val middle = Vec()

/** The middle of a weight's own body: of a bell under its handle, else of the handle. */
internal fun Held.middle(rep: ExerciseRep): Vec {
    middle.set(at)
    if (rep.hold == RepHold.Bar || rep.hold == RepHold.Free) return middle
    if (!rep.implement.inFist) middle.add(down, BodyProportions.BELL_HANDLE + BodyProportions.BELL_RADIUS)
    if (rep.implement == RepImplement.DumbbellUpright) middle.add(down, UPRIGHT_DROP)
    return middle
}

private const val HALF = 0.5f
private const val POINT = 4
private const val ROOM = 3
private const val SAMPLES = 120
private const val RIBBON_STEPS = 12
private const val MOST_MARKS = 16
private const val FRAME_PAD = 0.045f

/** How far into a gesture the camera has pulled back to show the whole of it, before the weight is up there. */
private const val PULLS_BACK = 0.16f
private const val APART = 6f
private const val MIN_SPAN = 0.2f
private const val FOLLOW_STEPS = 48
private const val FOLLOW_WINDOW = 4
private const val FOLLOW_HEADROOM = 0.06f
private const val FOLLOW_SPEED = 0.35f
private const val FOLLOW_PASSES = 3
private const val RADIANS = 0.017453292f
private const val SIDE_AROUND = 42f
private const val LYING_AROUND = 28f
private const val SIDE_OVER = 11f
private const val BOX_AROUND = -26f
private const val LYING_OVER = 21f
private const val FRONT_AROUND = -22f
private const val FRONT_OVER = 9f
private const val ABOVE_AROUND = 0f
private const val ABOVE_OVER = 56f

/** A rep no higher than this is done lying down, and one whose shoulders stay under the other on a mat. */
private const val LYING = 0.62f
private const val MAT_BELOW = 0.64f

/** Shoulders this near the floor are on it. */
private const val LIES = 0.12f

/** A picture cropped to end no higher than this shows the floor. */
private const val FLOOR_SHOWS = 0.05f
private const val RAIL_HALF = 0.34f
private const val PROP_ROOM = 0.04f
private const val POOL_LEAST = 0.55f
private const val POOL_ROOM = 0.22f
private const val CELL = 0.03f
private const val THUMB_CELL = 0.05f
private const val UPRIGHT_DROP = 0.048f
