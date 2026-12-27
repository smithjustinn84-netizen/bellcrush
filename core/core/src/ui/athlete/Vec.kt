package dev.justinsmith.bellcrush.ui.athlete

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A point or a direction, changed in place: the athlete is posed and lit every frame, so nothing here makes
 * another. The figure's own directions are x ahead, y up and z to its right.
 */
@Suppress("detekt.TooManyFunctions") // The whole of a vector's arithmetic, in one place.
internal class Vec(var x: Float = 0f, var y: Float = 0f, var z: Float = 0f) {
    val length: Float get() = sqrt(x * x + y * y + z * z)

    fun set(x: Float, y: Float, z: Float): Vec {
        this.x = x
        this.y = y
        this.z = z
        return this
    }

    fun set(from: Vec): Vec = set(from.x, from.y, from.z)

    /** This, [share] of [other] added. */
    fun add(other: Vec, share: Float = 1f): Vec =
        set(x + other.x * share, y + other.y * share, z + other.z * share)

    fun scale(by: Float): Vec = set(x * by, y * by, z * by)

    infix fun dot(other: Vec): Float = x * other.x + y * other.y + z * other.z

    /** The way from [from] to [to]. */
    fun between(from: Vec, to: Vec): Vec = set(to.x - from.x, to.y - from.y, to.z - from.z)

    fun cross(a: Vec, b: Vec): Vec =
        set(a.y * b.z - a.z * b.y, a.z * b.x - a.x * b.z, a.x * b.y - a.y * b.x)

    /** This made one long, or [fallback] where it is too short to point anywhere. */
    fun unit(fallback: Vec? = null): Vec {
        val long = length
        if (long < TINY) return if (fallback == null) this else set(fallback)
        return scale(1f / long)
    }

    /** What of this is square to [axis], which is one long; made one long too. */
    fun squareTo(axis: Vec, fallback: Vec? = null): Vec {
        add(axis, -(this dot axis))
        if (length < TINY && fallback != null) {
            set(fallback)
            add(axis, -(this dot axis))
        }
        return unit()
    }

    /** This turned [radians] about [axis], which is one long, by the right hand. */
    fun turn(axis: Vec, radians: Float): Vec {
        val c = cos(radians)
        val s = sin(radians)
        val along = (this dot axis) * (1f - c)
        return set(
            x * c + (axis.y * z - axis.z * y) * s + axis.x * along,
            y * c + (axis.z * x - axis.x * z) * s + axis.y * along,
            z * c + (axis.x * y - axis.y * x) * s + axis.z * along,
        )
    }

    /** This moved [share] of the way to [other]. */
    fun toward(other: Vec, share: Float): Vec =
        set(x + (other.x - x) * share, y + (other.y - y) * share, z + (other.z - z) * share)

    override fun toString(): String = "($x, $y, $z)"

    private companion object {
        const val TINY = 1e-6f
    }
}

/** 0 at [low] and before, 1 at [high] and after, eased between. */
internal fun eased(value: Float, low: Float, high: Float): Float {
    val t = ((value - low) / (high - low)).coerceIn(0f, 1f)
    return t * t * (THREE - 2f * t)
}

internal fun mix(from: Float, to: Float, share: Float): Float = from + (to - from) * share

/**
 * Where every bone has gone: a turn and a move for each, twelve numbers in rows. A bone is set by a frame it had at
 * rest and the one it has now, or as halfway between two others.
 */
@Suppress("detekt.MagicNumber") // Twelve numbers a bone, and a quaternion's own arithmetic.
internal class Bones(count: Int) {
    val at = FloatArray(count * STRIDE)
    private val quaternion = FloatArray(8)
    private val side = Vec()

    /**
     * Bone [index] taken from its rest, pointing [restAlong] with [restFront] square to it at [restAt], to pointing
     * [along] with [front] at [to]. Each pair is one long and square.
     */
    @Suppress("detekt.LongParameterList") // Two frames and where they stand.
    fun set(index: Int, restAt: Vec, restAlong: Vec, restFront: Vec, to: Vec, along: Vec, front: Vec) {
        val m = index * STRIDE
        side.cross(restAlong, restFront)
        val rx = side.x
        val ry = side.y
        val rz = side.z
        side.cross(along, front)
        row(m, along.x, front.x, side.x, restAlong, restFront, rx, ry, rz)
        row(m + 4, along.y, front.y, side.y, restAlong, restFront, rx, ry, rz)
        row(m + 8, along.z, front.z, side.z, restAlong, restFront, rx, ry, rz)
        moveTo(index, restAt, to)
    }

    @Suppress("detekt.LongParameterList") // One row of a product.
    private fun row(m: Int, a: Float, f: Float, s: Float, along: Vec, front: Vec, rx: Float, ry: Float, rz: Float) {
        at[m] = a * along.x + f * front.x + s * rx
        at[m + 1] = a * along.y + f * front.y + s * ry
        at[m + 2] = a * along.z + f * front.z + s * rz
    }

    /** Keeps bone [index]'s turn and moves it so that what was at [restAt] is at [to]. */
    fun moveTo(index: Int, restAt: Vec, to: Vec) {
        val m = index * STRIDE
        at[m + 3] = to.x - (at[m] * restAt.x + at[m + 1] * restAt.y + at[m + 2] * restAt.z)
        at[m + 7] = to.y - (at[m + 4] * restAt.x + at[m + 5] * restAt.y + at[m + 6] * restAt.z)
        at[m + 11] = to.z - (at[m + 8] * restAt.x + at[m + 9] * restAt.y + at[m + 10] * restAt.z)
    }

    /** Where bone [index] has taken [point] of the figure at rest. */
    fun take(index: Int, point: Vec, into: Vec): Vec {
        val m = index * STRIDE
        return into.set(
            at[m] * point.x + at[m + 1] * point.y + at[m + 2] * point.z + at[m + 3],
            at[m + 4] * point.x + at[m + 5] * point.y + at[m + 6] * point.z + at[m + 7],
            at[m + 8] * point.x + at[m + 9] * point.y + at[m + 10] * point.z + at[m + 11],
        )
    }

    /** Which way bone [index] has turned [way] of the figure at rest. */
    fun turn(index: Int, way: Vec, into: Vec): Vec {
        val m = index * STRIDE
        return into.set(
            at[m] * way.x + at[m + 1] * way.y + at[m + 2] * way.z,
            at[m + 4] * way.x + at[m + 5] * way.y + at[m + 6] * way.z,
            at[m + 8] * way.x + at[m + 9] * way.y + at[m + 10] * way.z,
        )
    }

    /** Swells bone [index] by [by] about [to], where it has taken [restAt]: a breath. */
    fun swell(index: Int, restAt: Vec, to: Vec, by: Float) {
        val m = index * STRIDE
        for (row in 0..<3) for (column in 0..<3) at[m + row * 4 + column] *= by
        moveTo(index, restAt, to)
    }

    /** Bone [index] turned [share] of the way from [a] to [b], with [restAt] at [to]. */
    fun half(index: Int, a: Int, b: Int, restAt: Vec, to: Vec, share: Float = 0.5f) {
        quaternionOf(a, 0)
        quaternionOf(b, 4)
        val q = quaternion
        val same = q[0] * q[4] + q[1] * q[5] + q[2] * q[6] + q[3] * q[7]
        val other = if (same < 0f) -share else share
        val w = q[0] * (1 - share) + q[4] * other
        val x = q[1] * (1 - share) + q[5] * other
        val y = q[2] * (1 - share) + q[6] * other
        val z = q[3] * (1 - share) + q[7] * other
        val size = 1f / sqrt(w * w + x * x + y * y + z * z).coerceAtLeast(1e-6f)
        write(index, w * size, x * size, y * size, z * size)
        moveTo(index, restAt, to)
    }

    private fun write(index: Int, w: Float, x: Float, y: Float, z: Float) {
        val m = index * STRIDE
        at[m] = 1 - 2 * (y * y + z * z)
        at[m + 1] = 2 * (x * y - z * w)
        at[m + 2] = 2 * (x * z + y * w)
        at[m + 4] = 2 * (x * y + z * w)
        at[m + 5] = 1 - 2 * (x * x + z * z)
        at[m + 6] = 2 * (y * z - x * w)
        at[m + 8] = 2 * (x * z - y * w)
        at[m + 9] = 2 * (y * z + x * w)
        at[m + 10] = 1 - 2 * (x * x + y * y)
    }

    private fun quaternionOf(bone: Int, into: Int) {
        val m = bone * STRIDE
        val a = at[m]
        val e = at[m + 5]
        val i = at[m + 10]
        // The largest of the four is found first, so nothing is divided by next to nothing.
        val w = 1 + a + e + i
        val x = 1 + a - e - i
        val y = 1 - a + e - i
        val z = 1 - a - e + i
        val q = quaternion
        when {
            w >= x && w >= y && w >= z -> fill(
                into,
                w,
                at[m + 9] - at[m + 6],
                at[m + 2] - at[m + 8],
                at[m + 4] - at[m + 1],
            )

            x >= y && x >= z -> fill(into, at[m + 9] - at[m + 6], x, at[m + 1] + at[m + 4], at[m + 2] + at[m + 8])

            y >= z -> fill(into, at[m + 2] - at[m + 8], at[m + 1] + at[m + 4], y, at[m + 6] + at[m + 9])

            else -> fill(into, at[m + 4] - at[m + 1], at[m + 2] + at[m + 8], at[m + 6] + at[m + 9], z)
        }
        val size = 1f / sqrt(
            q[into] * q[into] + q[into + 1] * q[into + 1] + q[into + 2] * q[into + 2] + q[into + 3] * q[into + 3],
        )
        for (n in into..<into + 4) q[n] *= size
    }

    private fun fill(into: Int, w: Float, x: Float, y: Float, z: Float) {
        quaternion[into] = w
        quaternion[into + 1] = x
        quaternion[into + 2] = y
        quaternion[into + 3] = z
    }

    companion object {
        const val STRIDE = 12
    }
}

/**
 * The joint between two bones [first] and [second] long that reach from [from] to [to], bending toward [pole]; which
 * way that is, square to the reach, is left in [bent]. A reach past both bones stretches them alike.
 */
@Suppress("detekt.LongParameterList") // What the two bones reach between, and where the answer goes.
internal fun bend(from: Vec, to: Vec, first: Float, second: Float, pole: Vec, joint: Vec, bent: Vec, fallback: Vec) {
    joint.between(from, to)
    val reach = joint.length.coerceAtLeast(abs(first - second) + SHORTEST)
    joint.unit(fallback)
    val wx = joint.x
    val wy = joint.y
    val wz = joint.z
    bent.set(pole).squareTo(joint, fallback)
    if (reach >= first + second) {
        joint.set(from).add(bent, 0f)
        val share = reach * first / (first + second)
        joint.set(from.x + wx * share, from.y + wy * share, from.z + wz * share)
        return
    }
    val along = (first * first - second * second + reach * reach) / (2 * reach)
    val out = sqrt((first * first - along * along).coerceAtLeast(0f))
    joint.set(from.x + wx * along, from.y + wy * along, from.z + wz * along).add(bent, out)
}

private const val SHORTEST = 0.002f
private const val THREE = 3f
