package dev.justinsmith.bellcrush.ui.athlete

import dev.justinsmith.bellcrush.ui.BodyProportions
import dev.justinsmith.bellcrush.ui.RepBench
import dev.justinsmith.bellcrush.ui.RepRail
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// What the athlete lifts, lies on and hangs from, made in code from their own few numbers: in shares of standing
// height, as everything the figure is. A weight is made about the middle of its handle, hanging down y with the
// handle along z.

/** Collects a mesh of flat panes a surface at a time. */
@Suppress("detekt.MagicNumber") // Three numbers to a corner, three axes, and four corners to a pane.
internal class Shaper {
    private val points = ArrayList<Float>()
    private val panes = ArrayList<Int>()
    private val stuff = ArrayList<Byte>()
    private val sky = ArrayList<Float>()
    private val one = Vec()
    private val other = Vec()
    private val facing = Vec()

    fun solid() = Solid(points.toFloatArray(), panes.toIntArray(), stuff.toByteArray(), sky.toFloatArray())

    private fun point(x: Float, y: Float, z: Float): Int {
        points += listOf(x, y, z)
        return points.size / 3 - 1
    }

    /** A pane between four corners, wound to face [toward]. */
    @Suppress("detekt.LongParameterList") // Its corners, and what it is.
    private fun pane(a: Int, b: Int, c: Int, d: Int, toward: Vec, of: Stuff, open: Float) {
        one.set(
            points[3 * c] - points[3 * a],
            points[3 * c + 1] - points[3 * a + 1],
            points[3 * c + 2] - points[3 * a + 2],
        )
        other.set(
            points[3 * d] - points[3 * b],
            points[3 * d + 1] - points[3 * b + 1],
            points[3 * d + 2] - points[3 * b + 2],
        )
        facing.cross(one, other)
        if (facing.length < TINY) return
        panes += if (facing dot toward >= 0f) listOf(a, b, c, d) else listOf(a, d, c, b)
        stuff += of.ordinal.toByte()
        sky += open
    }

    /**
     * A shape turned about [axis] through ([cx], [cy], [cz]), [around] panes round: [profile] is (along the axis, out
     * from it) a ring, wound so that what comes later along the axis comes later in it on the outside. The [painted]
     * of the bands between them are in the beat's colour.
     */
    @Suppress("detekt.LongParameterList") // A turned shape's own numbers.
    fun turned(
        profile: List<Pair<Float, Float>>,
        axis: Int,
        around: Int,
        of: Stuff,
        cx: Float = 0f,
        cy: Float = 0f,
        cz: Float = 0f,
        startAt: Float = 0f,
        painted: IntRange = IntRange.EMPTY,
        open: (Int) -> Float = { 1f },
    ) {
        val toward = Vec()
        var last = IntArray(0)
        profile.forEachIndexed { ring, (along, out) ->
            val row = IntArray(around) { step ->
                val turn = startAt + 2 * PI.toFloat() * step / around
                val c = cos(turn) * out
                val s = sin(turn) * out
                when (axis) {
                    0 -> point(cx + along, cy + c, cz + s)
                    1 -> point(cx + s, cy + along, cz + c)
                    else -> point(cx + c, cy + s, cz + along)
                }
            }
            if (ring > 0) {
                val (beforeAlong, beforeOut) = profile[ring - 1]
                for (step in 0..<around) {
                    val turn = startAt + 2 * PI.toFloat() * (step + HALF) / around
                    val c = cos(turn) * (along - beforeAlong)
                    val s = sin(turn) * (along - beforeAlong)
                    val back = beforeOut - out
                    when (axis) {
                        0 -> toward.set(back, c, s)
                        1 -> toward.set(s, back, c)
                        else -> toward.set(c, s, back)
                    }
                    val next = (step + 1) % around
                    val paint = if (ring - 1 in painted) Stuff.Weight else of
                    pane(
                        last[step],
                        last[next],
                        row[next],
                        row[step],
                        toward,
                        paint,
                        (open(ring - 1) + open(ring)) * HALF,
                    )
                }
            }
            last = row
        }
    }

    /** A bar of [radius] bent along [path], its ends open. */
    fun tube(path: List<Vec>, radius: (Int) -> Float, around: Int, of: Stuff, open: (Int) -> Float = { 1f }) {
        val side = Vec(0f, 0f, 1f)
        val toward = Vec()
        var last = IntArray(0)
        path.forEachIndexed { i, at ->
            val way = Vec().between(path[max(0, i - 1)], path[minOf(path.lastIndex, i + 1)]).unit()
            side.squareTo(way, if (abs(way.x) < 0.9f) Vec(1f, 0f, 0f) else Vec(0f, 1f, 0f))
            val up = Vec().cross(way, side)
            val row = IntArray(around) { step ->
                val turn = 2 * PI.toFloat() * step / around
                val r = radius(i)
                toward.set(at).add(side, cos(turn) * r).add(up, sin(turn) * r)
                point(toward.x, toward.y, toward.z)
            }
            if (i > 0) {
                for (step in 0..<around) {
                    val turn = 2 * PI.toFloat() * (step + HALF) / around
                    toward.set(0f, 0f, 0f).add(side, cos(turn)).add(up, sin(turn))
                    val next = (step + 1) % around
                    pane(last[step], last[next], row[next], row[step], toward, of, (open(i - 1) + open(i)) * HALF)
                }
            }
            last = row
        }
    }

    /** A box with its edges cut off by [cut]. [open] is how much sky it sees from its foot, 0, to its top, 1. */
    @Suppress("detekt.LongParameterList") // A box's own numbers.
    fun box(low: Vec, high: Vec, cut: Float, of: Stuff, open: (Float) -> Float = { 1f }) {
        val box = CutBox(low, high, cut, of, open)
        for (axis in 0..2) {
            for (end in 0..1) box.side(axis, end)
        }
    }

    private inner class CutBox(
        low: Vec,
        high: Vec,
        cut: Float,
        private val of: Stuff,
        private val open: (Float) -> Float,
    ) {
        private val from = floatArrayOf(low.x, low.y, low.z)
        private val to = floatArrayOf(high.x, high.y, high.z)
        private val toward = FloatArray(3)

        /** Each corner of the box is three, one on each side that meets there. */
        private val at = IntArray(8 * 3) { n ->
            val corner = n / 3
            val q = FloatArray(3) { axis ->
                val far = corner shr axis and 1 == 1
                val end = if (far) to[axis] else from[axis]
                if (axis == n % 3) end else end + if (far) -cut else cut
            }
            point(q[0], q[1], q[2])
        }

        /** The side at one [end] of [axis], and what is cut off between it and the next side round. */
        fun side(axis: Int, end: Int) {
            toward.fill(0f)
            toward[axis] = sign(end)
            add(
                corner(axis, end, 0, 0, axis),
                corner(axis, end, 1, 0, axis),
                corner(axis, end, 1, 1, axis),
                corner(axis, end, 0, 1, axis),
            )
            for (y in 0..1) edge(axis, end, y)
        }

        private fun edge(axis: Int, x: Int, y: Int) {
            val next = (axis + 1) % 3
            toward[next] = sign(y)
            add(
                corner(axis, x, y, 0, axis),
                corner(axis, x, y, 1, axis),
                corner(axis, x, y, 1, next),
                corner(axis, x, y, 0, next),
            )
            if (axis != 0) return
            // Three edges meet in a corner, which is done once.
            for (z in 0..1) {
                toward[2] = sign(z)
                val last = corner(0, x, y, z, 2)
                add(corner(0, x, y, z, 0), corner(0, x, y, z, 1), last, last)
            }
            toward[2] = 0f
        }

        private fun sign(end: Int) = if (end == 1) 1f else -1f

        private fun corner(axis: Int, x: Int, u: Int, v: Int, side: Int) =
            at[((x shl axis) or (u shl (axis + 1) % 3) or (v shl (axis + 2) % 3)) * 3 + side]

        private fun add(a: Int, b: Int, c: Int, d: Int) {
            val middle = (points[3 * a + 1] + points[3 * c + 1]) * HALF
            val share = (middle - from[1]) / (to[1] - from[1])
            pane(a, b, c, d, Vec(toward[0], toward[1], toward[2]), of, open(share))
        }
    }

    private companion object {
        const val TINY = 1e-9f
        const val HALF = 0.5f
    }
}

@Suppress("detekt.MagicNumber") // Each thing's own measures.
internal object Gear {
    /** A cast bell: a ball flattened where it stands, and a handle rising from its shoulders. */
    val kettlebell: Solid by lazy {
        val shape = Shaper()
        val radius = BodyProportions.BELL_RADIUS
        val middle = -(BodyProportions.BELL_HANDLE + radius)
        // Up the axis, from the edge of what it stands on to between its shoulders.
        val turns = listOf(0.80f, 0.64f, 0.46f, 0.30f, 0.15f, 0f)
        val ball = turns.map { cos(PI.toFloat() * it) * radius to sin(PI.toFloat() * it) * radius }
        val foot = ball.first()
        shape.turned(
            listOf(foot.first to 0f) + ball,
            axis = 1,
            around = 12,
            of = Stuff.Iron,
            cy = middle,
            painted =
            2..2,
        ) { ring ->
            if (ring < 2) 0.5f else min(1f, 0.55f + 0.15f * ring)
        }
        val half = listOf(0.036f to -0.080f, 0.0455f to -0.044f, 0.0430f to -0.016f, 0.0250f to 0f)
        val path = half.map { (z, y) -> Vec(0f, y, z) } + half.reversed().map { (z, y) -> Vec(0f, y, -z) }
        shape.tube(
            path,
            radius = { i -> if (min(i, path.lastIndex - i) == 0) 0.0155f else 0.0112f },
            around = 6,
            of = Stuff.Iron,
        )
        shape.solid()
    }

    /** A hex dumbbell, its handle along z. */
    val dumbbell: Solid by lazy { dumbbell(upright = false) }

    /** One stood on end and held under its top head, its handle down y. */
    val uprightDumbbell: Solid by lazy { dumbbell(upright = true) }

    private fun dumbbell(upright: Boolean): Solid {
        val shape = Shaper()
        val axis = if (upright) 1 else 2
        val drop = if (upright) -0.048f else 0f
        shape.turned(listOf(-0.032f to 0.0110f, 0.032f to 0.0110f), axis, around = 6, of = Stuff.Steel, cy = drop) {
            0.85f
        }
        for (end in listOf(-1f, 1f)) {
            val head = listOf(
                0.029f to 0f,
                0.029f to 0.033f,
                0.036f to 0.0425f,
                0.058f to 0.0425f,
                0.066f to 0.033f,
                0.066f to 0f,
            )
            val face = if (end > 0) 3..4 else 0..1
            shape.turned(ended(head, end), axis, 6, Stuff.Iron, cy = drop, startAt = PI.toFloat() / 6, painted = face)
        }
        return shape.solid()
    }

    /** A profile drawn for the far end of a thing, for whichever [end] it is. */
    private fun ended(profile: List<Pair<Float, Float>>, end: Float) =
        if (end > 0) profile else profile.reversed().map { (along, out) -> -along to out }

    /** A bar the athlete's own width and a little more, with a bumper plate at each end. */
    val barbell: Solid by lazy {
        val shape = Shaper()
        shape.turned(listOf(-0.32f to 0.0080f, 0.32f to 0.0080f), axis = 2, around = 6, of = Stuff.Steel)
        val rim = BodyProportions.PLATE_RADIUS
        for (end in listOf(-1f, 1f)) {
            // Its dished face, raised rim and tread, from the middle out and back in on the other side.
            val plate = listOf(
                0.320f to 0f,
                0.320f to 0.098f,
                0.314f to 0.106f,
                0.314f to rim - 0.007f,
                0.321f to rim,
                0.346f to rim,
                0.353f to rim - 0.007f,
                0.353f to 0.106f,
                0.347f to 0.098f,
                0.347f to 0.030f,
            )
            val rimmed = if (end > 0) 3..5 else plate.lastIndex - 6..plate.lastIndex - 4
            shape.turned(ended(plate, end), axis = 2, around = 18, of = Stuff.Iron, painted = rimmed)
            val sleeve = listOf(0.347f to 0.030f, 0.356f to 0.026f, 0.356f to 0.0125f, 0.424f to 0.0125f, 0.424f to 0f)
            shape.turned(ended(sleeve, end), axis = 2, around = 8, of = Stuff.Steel)
        }
        shape.solid()
    }

    /** One strand of a band, a height long down y, to be stretched between what holds it. */
    val strand: Solid by lazy {
        val shape = Shaper()
        shape.tube(listOf(Vec(0f, 0f, 0f), Vec(0f, -1f, 0f)), radius = { 0.0085f }, around = 4, of = Stuff.Band)
        shape.solid()
    }

    /**
     * What [prop] is: a solid box to step onto, or a padded bench on two legs. One that is short from end to end is
     * a bench seen from its end, lying across under the middle, or, [beside] it, off to the far side for the hand
     * there to lean on.
     */
    fun bench(prop: RepBench, beside: Boolean): Solid {
        val shape = Shaper()
        val long = prop.to - prop.from
        if (prop.box) {
            val wide = long * 0.42f
            shape.box(Vec(prop.from, 0f, -wide), Vec(prop.to, prop.height, wide), cut = 0.012f, of = Stuff.Pad) {
                0.55f +
                    0.45f * it
            }
            return shape.solid()
        }
        val across = long < BENCH_LONG
        val middle = Vec((prop.from + prop.to) / 2f, 0f, if (across && beside) -BENCH_HALF * 0.75f else 0f)
        val half = if (across) BENCH_HALF else long / 2f
        val wide = if (across) long / 2f else 0.095f
        val under = prop.height - 0.040f

        // A place so far along the bench, high and wide of its middle.
        fun at(along: Float, y: Float, out: Float) =
            if (across) Vec(middle.x + out, y, middle.z + along) else Vec(middle.x + along, y, out)

        fun beam(from: Vec, to: Vec, thick: Float) = shape.tube(listOf(from, to), {
            thick
        }, around = 4, of = Stuff.Frame) { 0.75f }
        shape.box(
            at(-half, under, -wide).least(at(half, under, wide)),
            at(-half, prop.height, -wide).most(at(half, prop.height, wide)),
            cut = 0.012f,
            of = Stuff.Pad,
        )
        val rail = under - 0.013f
        beam(at(-half * 0.82f, rail, 0f), at(half * 0.82f, rail, 0f), 0.017f)
        for (end in listOf(-1f, 1f)) {
            val foot = end * (half * 0.70f + 0.045f)
            for (side in listOf(-1f, 1f)) {
                beam(
                    at(end * half * 0.70f, under, side * wide * 0.45f),
                    at(
                        foot,
                        0.012f,
                        side * wide * 0.78f,
                    ),
                    0.014f,
                )
            }
            beam(at(foot, 0.012f, -wide * 0.95f), at(foot, 0.012f, wide * 0.95f), 0.016f)
        }
        return shape.solid()
    }

    /** How far [prop] goes away from the eye and toward it. */
    fun depthOf(prop: RepBench, beside: Boolean): ClosedFloatingPointRange<Float> {
        val long = prop.to - prop.from
        return when {
            prop.box -> -long * 0.42f..long * 0.42f
            long >= BENCH_LONG -> -0.095f..0.095f
            beside -> -BENCH_HALF * 1.75f..BENCH_HALF * 0.25f
            else -> -BENCH_HALF..BENCH_HALF
        }
    }

    private fun Vec.least(other: Vec) = Vec(min(x, other.x), min(y, other.y), min(z, other.z))

    private fun Vec.most(other: Vec) = Vec(max(x, other.x), max(y, other.y), max(z, other.z))

    /**
     * A mat under everything a figure lying down reaches: [reach] is x, y, z and the room round it a point, and
     * [fromAbove] whether the floor is z = 0 rather than y = 0. Its top is the floor the figure's own poses have.
     */
    fun mat(reach: List<Float>, fromAbove: Boolean): Solid {
        val across = if (fromAbove) 1 else 2
        var from = Float.MAX_VALUE
        var to = -Float.MAX_VALUE
        var low = Float.MAX_VALUE
        var high = -Float.MAX_VALUE
        for (i in reach.indices step 4) {
            // Only what is on it or near: a leg swung up goes past its end.
            if (reach[i + 3 - across] - reach[i + 3] > MAT_REACHES) continue
            from = minOf(from, reach[i])
            to = maxOf(to, reach[i])
            low = minOf(low, reach[i + across])
            high = maxOf(high, reach[i + across])
        }
        val room = 0.045f
        val half = if (fromAbove) 0.22f else 0.19f
        // One balanced on the hips still has a whole mat to be on.
        val short = max(0f, MAT_LEAST - (to - from)) / 2f
        from -= short
        to += short
        val shape = Shaper()
        val near = minOf(low - room, -half + (low + high) / 2)
        val far = maxOf(high + room, half + (low + high) / 2)
        if (fromAbove) {
            shape.box(Vec(from - room, near, -MAT_THICK), Vec(to + room, far, 0f), 0.006f, Stuff.Mat)
        } else {
            shape.box(Vec(from - room, -MAT_THICK, near), Vec(to + room, 0f, far), 0.006f, Stuff.Mat)
        }
        return shape.solid()
    }

    /** A bar to hang from or pull to, on a post at each end. */
    fun rail(prop: RepRail): Solid {
        val shape = Shaper()
        val half = 0.34f
        val bar = listOf(Vec(prop.at.x, prop.at.y, -half), Vec(prop.at.x, prop.at.y, half))
        shape.tube(bar, radius = { 0.0105f }, around = 6, of = Stuff.Steel)
        for (z in listOf(-half, half)) {
            shape.box(
                Vec(prop.at.x - 0.016f, 0f, z - 0.016f),
                Vec(prop.at.x + 0.016f, prop.at.y + 0.022f, z + 0.016f),
                cut = 0.004f,
                of = Stuff.Frame,
            )
            shape.box(
                Vec(prop.at.x - 0.10f, 0f, z - 0.018f),
                Vec(prop.at.x + 0.10f, 0.018f, z + 0.018f),
                0.004f,
                Stuff.Frame,
            )
        }
        return shape.solid()
    }

    /** What a band is tied to, standing at [x] and as high as [y]. */
    fun post(x: Float, y: Float): Solid {
        val shape = Shaper()
        shape.box(Vec(x - 0.015f, 0f, -0.015f), Vec(x + 0.015f, y + 0.05f, 0.015f), 0.004f, Stuff.Frame)
        shape.box(Vec(x - 0.075f, 0f, -0.075f), Vec(x + 0.075f, 0.016f, 0.075f), 0.004f, Stuff.Frame)
        shape.turned(
            listOf(y - 0.016f to 0.0225f, y + 0.016f to 0.0225f),
            axis = 1,
            around = 10,
            of = Stuff.Steel,
            cx = x,
        )
        return shape.solid()
    }

    const val MAT_THICK = 0.014f
    private const val MAT_REACHES = 0.10f
    private const val MAT_LEAST = 0.95f
    private const val BENCH_LONG = 0.42f
    private const val BENCH_HALF = 0.25f
}
