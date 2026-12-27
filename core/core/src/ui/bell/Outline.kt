@file:Suppress("detekt.MagicNumber") // A curve's own proportions.

package dev.justinsmith.bellcrush.ui.bell

import kotlin.math.hypot
import kotlin.math.min

/**
 * A closed outline of straight sides whose corners are turned, each at a radius of its own: what the figures are cut
 * from. Its corners are kept flat in one array, so a figure can be drawn anew each frame and leave nothing behind.
 */
internal class Outline {
    private var corners = FloatArray(CORNERS * 3)
    var size = 0
        private set

    fun clear(): Outline {
        size = 0
        return this
    }

    /** A corner at [x], [y], turned at [radius]; 0 keeps it sharp. */
    fun to(x: Float, y: Float, radius: Float = 0f): Outline {
        if (size * 3 == corners.size) corners = corners.copyOf(corners.size * 2)
        corners[size * 3] = x
        corners[size * 3 + 1] = y
        corners[size * 3 + 2] = radius
        size++
        return this
    }

    /**
     * Brings the outline of a figure [wide] by [tall] to a plain bar's by [shut], 0 to 1: its inner corners close up,
     * and of the four outer ones only those at the bar's [first] end and its [last] are turned, all the way round.
     */
    fun settle(shut: Float, wide: Float, tall: Float, first: Boolean, last: Boolean) {
        for (i in 0 until size) {
            val x = corners[i * 3]
            val y = corners[i * 3 + 1]
            val atEnd = (first && x <= NEAR_EDGE) || (last && x >= wide - NEAR_EDGE)
            val round = if (atEnd && (y <= NEAR_EDGE || y >= tall - NEAR_EDGE)) tall / 2 else 0f
            corners[i * 3 + 2] += (round - corners[i * 3 + 2]) * shut
        }
    }

    /** Hands [point] the whole way round, no two points further apart than [step], so what they draw can be bent. */
    inline fun walk(step: Float, point: (x: Float, y: Float) -> Unit) {
        if (size < 3) return
        var lastX = Float.NaN
        var lastY = 0f
        var firstX = 0f
        var firstY = 0f
        eachPoint(step * 2) { x, y ->
            if (lastX.isNaN()) {
                firstX = x
                firstY = y
                point(x, y)
            } else {
                between(lastX, lastY, x, y, step, point)
                point(x, y)
            }
            lastX = x
            lastY = y
        }
        between(lastX, lastY, firstX, firstY, step, point)
    }

    @PublishedApi
    internal inline fun between(
        fromX: Float,
        fromY: Float,
        toX: Float,
        toY: Float,
        step: Float,
        point: (x: Float, y: Float) -> Unit,
    ) {
        val parts = (hypot(toX - fromX, toY - fromY) / step).toInt() + 1
        for (i in 1 until parts) {
            val t = i.toFloat() / parts
            point(fromX + (toX - fromX) * t, fromY + (toY - fromY) * t)
        }
    }

    @PublishedApi
    internal inline fun eachPoint(wide: Float, point: (x: Float, y: Float) -> Unit) {
        for (i in 0 until size) {
            val x = x(i)
            val y = y(i)
            val before = (i + size - 1) % size
            val after = (i + 1) % size
            val inX = x(before) - x
            val inY = y(before) - y
            val outX = x(after) - x
            val outY = y(after) - y
            val inLong = hypot(inX, inY)
            val outLong = hypot(outX, outY)
            // Two turned corners share the side between them.
            val radius = min(
                radius(i),
                min(if (radius(before) > 0f) inLong / 2 else inLong, if (radius(after) > 0f) outLong / 2 else outLong),
            )
            if (radius <= SHARP) {
                point(x, y)
                continue
            }
            val startX = x + inX / inLong * radius
            val startY = y + inY / inLong * radius
            val endX = x + outX / outLong * radius
            val endY = y + outY / outLong * radius
            val parts = if (radius > wide) TURN_WIDE else TURN
            for (j in 0..parts) {
                val t = j.toFloat() / parts
                val u = 1 - t
                val a = u * u * u
                val b = 3 * u * u * t
                val c = 3 * u * t * t
                val d = t * t * t
                point(
                    a * startX + b * (startX + (x - startX) * PULL) + c * (endX + (x - endX) * PULL) + d * endX,
                    a * startY + b * (startY + (y - startY) * PULL) + c * (endY + (y - endY) * PULL) + d * endY,
                )
            }
        }
    }

    @PublishedApi
    internal fun x(i: Int): Float = corners[i * 3]

    @PublishedApi
    internal fun y(i: Int): Float = corners[i * 3 + 1]

    @PublishedApi
    internal fun radius(i: Int): Float = corners[i * 3 + 2]

    @PublishedApi
    internal companion object {
        const val CORNERS = 24
        private const val NEAR_EDGE = 0.5f

        /** How many straight pieces a turn is made of. */
        const val TURN = 8

        /** A turn as wide as a bowl's, where eight pieces would be seen. */
        const val TURN_WIDE = 26

        /** How far a turn's curve is pulled to its corner: a little past a circle's 0.55, as cast iron is. */
        const val PULL = 0.6f

        const val SHARP = 0.01f
    }
}
