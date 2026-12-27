package dev.justinsmith.bellcrush.ui.athlete

import androidx.compose.ui.graphics.Canvas
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Fills triangles into a rectangle of pixels, each pixel keeping whatever is nearest the eye there. A canvas has no
 * such test: it paints triangles in the order it is given them, and no order is right where a hand closes round a
 * handle or a knee folds. [Easel] hands it one figure at a time, and one [Raster] serves them all.
 */
internal class Raster {
    /** Rows of [width], each pixel its red, green, blue and opacity from the lowest byte up, premultiplied. */
    var pixels = IntArray(0)
        private set
    private var nearest = FloatArray(0)

    /** Which pane each pixel is of, and what [Stuff.line] that has ([paneOf]); or [INKED], once a line is over it. */
    private var owners = IntArray(0)

    /** Where the rectangle is on the canvas. */
    var left = 0
        private set
    var top = 0
        private set
    var width = 0
        private set
    var height = 0
        private set

    /** Empties a rectangle from ([left], [top]), [width] by [height]. */
    fun begin(left: Int, top: Int, width: Int, height: Int) {
        this.left = left
        this.top = top
        this.width = width
        this.height = height
        val count = width * height
        if (pixels.size < count) {
            pixels = IntArray(count)
            nearest = FloatArray(count)
            owners = IntArray(count)
        } else {
            pixels.fill(0, 0, count)
            nearest.fill(0f, 0, count)
            owners.fill(0, 0, count)
        }
    }

    /**
     * Fills the triangle between the corners [a], [b] and [c] with [color]: [points] is x and y a corner on the canvas,
     * and [nears] how near each is, more being nearer. [owner] is whose it is, a [paneOf].
     */
    @Suppress("detekt.LongParameterList") // A triangle, and the arrays its corners are in.
    fun fill(points: FloatArray, nears: FloatArray, a: Int, b: Int, c: Int, color: Int, owner: Int) {
        val bx = points[2 * b] - points[2 * a]
        val by = points[2 * b + 1] - points[2 * a + 1]
        val cx = points[2 * c] - points[2 * a]
        val cy = points[2 * c + 1] - points[2 * a + 1]
        val area = bx * cy - by * cx
        // One too thin for its slopes to mean anything is as near all over as its middle.
        val flat = abs(area) < LEAST_AREA
        val toB = nears[b] - nears[a]
        val toC = nears[c] - nears[a]
        val nearX = if (flat) 0f else (toB * cy - toC * by) / area
        val nearY = if (flat) 0f else (toC * bx - toB * cx) / area
        val from = if (flat) nears[a] + (toB + toC) / 3f else nears[a]
        spans(points, a, b, c) { first, count, dx, dy ->
            var near = from + dx * nearX + dy * nearY
            for (i in first..<first + count) {
                if (near > nearest[i]) {
                    nearest[i] = near
                    pixels[i] = color
                    owners[i] = owner
                }
                near += nearX
            }
        }
    }

    /**
     * Lays a line with round ends from corner [a] to [b] over what is filled, wherever nothing is nearer than it by
     * more than [nearer]: [half] its width each way, moved [out] pixels to its right, and as strong as [from] at one
     * end and [to] at the other. It hides nothing laid after it.
     */
    @Suppress("detekt.LongParameterList") // A line's own numbers.
    fun line(
        points: FloatArray,
        nears: FloatArray,
        a: Int,
        b: Int,
        color: Int,
        half: Float,
        out: Float,
        from: Float,
        to: Float,
        nearer: Float,
    ) {
        val dx = points[2 * b] - points[2 * a]
        val dy = points[2 * b + 1] - points[2 * a + 1]
        val long = sqrt(dx * dx + dy * dy)
        if (long < LEAST_LONG) return
        val ax = points[2 * a] - left - dy / long * out
        val ay = points[2 * a + 1] - top + dx / long * out
        val reach = half + HALF
        val square = 1f / (long * long)
        val startY = pixel(min(ay, ay + dy) - reach)
        val endY = min(height, pixel(max(ay, ay + dy) + reach))
        // How far along a row the line's own width runs, and where its middle crosses it.
        val slope = if (abs(dy) < LEAST_LONG) 0f else dx / dy
        val across = if (abs(dy) < LEAST_LONG) Float.MAX_VALUE else reach * long / abs(dy)
        val lowX = min(ax, ax + dx) - reach
        val highX = max(ax, ax + dx) + reach
        for (y in startY..<endY) {
            val py = y + HALF - ay
            val middle = ax + py * slope
            val start = pixel(max(lowX, middle - across))
            val end = min(width, pixel(min(highX, middle + across)))
            for (x in start..<end) {
                val px = x + HALF - ax
                val along = ((px * dx + py * dy) * square).coerceIn(0f, 1f)
                val awayX = px - along * dx
                val awayY = py - along * dy
                val away = awayX * awayX + awayY * awayY
                val i = y * width + x
                if (away < reach * reach && nears[a] + (nears[b] - nears[a]) * along + nearer > nearest[i]) {
                    val strength = min(1f, reach - sqrt(away)) * (from + (to - from) * along)
                    pixels[i] = mixed(pixels[i], color, (strength * WHOLE).toInt().coerceIn(0, WHOLE))
                    if (strength > HALF) owners[i] = INKED
                }
            }
        }
    }

    /**
     * Whether so little of the line from [a] to [b] shows, by the same test as [line], that it would be a speck by
     * itself: under [least] pixels of one that is over twice that long.
     */
    @Suppress("detekt.LongParameterList") // As above.
    fun speck(points: FloatArray, nears: FloatArray, a: Int, b: Int, nearer: Float, least: Float): Boolean {
        val dx = points[2 * b] - points[2 * a]
        val dy = points[2 * b + 1] - points[2 * a + 1]
        val long = max(abs(dx), abs(dy))
        if (long < least * 2f) return false
        val steps = long.toInt()
        var shown = 0
        for (step in 0..steps) {
            val along = step / steps.toFloat()
            val x = (points[2 * a] + dx * along - left).toInt()
            val y = (points[2 * a + 1] + dy * along - top).toInt()
            if (outside(x, y)) continue
            if (nears[a] + (nears[b] - nears[a]) * along + nearer > nearest[y * width + x]) shown++
            if (shown >= least) return false
        }
        return true
    }

    private fun outside(x: Int, y: Int) = x !in 0..<width || y !in 0..<height

    /**
     * Where one thing comes through another there is no edge to draw along, only pixels of two panes side by side: they
     * are run together, and, [inked] where the two are different things, darkened by [ink] as a hem is.
     */
    fun mend(ink: Int, inked: Float) {
        val share = (inked * WHOLE).toInt()
        for (y in 0..<height - 1) {
            var i = y * width
            var here = owners[i]
            for (x in 1..<width) {
                val beside = owners[i + 1]
                if (beside != here) meet(i, i + 1, ink, share)
                val under = owners[i + width]
                if (under != here) meet(i, i + width, ink, share)
                here = beside
                i++
            }
        }
    }

    private fun meet(one: Int, two: Int, ink: Int, share: Int) {
        val a = owners[one]
        val b = owners[two]
        if (a <= 0 || b <= 0) return
        val first = pixels[one]
        val second = pixels[two]
        if (a and LINES == b and LINES || a and LINES == PLAIN || b and LINES == PLAIN) {
            pixels[one] = mixed(first, second, SOFTLY)
            pixels[two] = mixed(second, first, SOFTLY)
        } else {
            pixels[one] = mixed(first, ink, share)
            pixels[two] = mixed(second, ink, share)
        }
    }

    /**
     * How plainly the edge from [a] to [b] of a thing with this [line] stands off what is behind it, [along] it and
     * [out] pixels to its right: 1 where that is another thing, or nothing; where it is the same, 0 when it is no
     * further back than [flush], up to 1 from [clear] on, or a crease in an arm would be drawn as its edge.
     */
    @Suppress("detekt.LongParameterList") // Where on an edge, and what counts as behind it.
    fun gap(
        points: FloatArray,
        nears: FloatArray,
        a: Int,
        b: Int,
        line: Int,
        along: Float,
        out: Float,
        flush: Float,
        clear: Float,
    ): Float {
        val dx = points[2 * b] - points[2 * a]
        val dy = points[2 * b + 1] - points[2 * a + 1]
        val long = sqrt(dx * dx + dy * dy)
        if (long < LEAST_LONG) return 0f
        val x = (points[2 * a] + dx * along - dy / long * out - left).toInt()
        val y = (points[2 * a + 1] + dy * along + dx / long * out - top).toInt()
        if (outside(x, y)) return 1f
        val i = y * width + x
        if (owners[i] > 0 && owners[i] and LINES != line) return 1f
        val behind = nears[a] + (nears[b] - nears[a]) * along - nearest[i]
        return ((behind - flush) / (clear - flush)).coerceIn(0f, 1f)
    }

    /**
     * Calls [span] for each row of pixels whose middles are in the triangle: its first pixel, how many, and how far the
     * first one's middle is from [a]. Two triangles beside each other work out the edge they share from the same two
     * ends, so no pixel is missed between them.
     */
    @Suppress("detekt.LongParameterList") // As above.
    private inline fun spans(
        points: FloatArray,
        a: Int,
        b: Int,
        c: Int,
        span: (first: Int, count: Int, dx: Float, dy: Float) -> Unit,
    ) {
        var high = a
        var mid = b
        var low = c
        if (points[2 * mid + 1] < points[2 * high + 1]) high = mid.also { mid = high }
        if (points[2 * low + 1] < points[2 * mid + 1]) mid = low.also { low = mid }
        if (points[2 * mid + 1] < points[2 * high + 1]) high = mid.also { mid = high }
        val highX = points[2 * high] - left
        val highY = points[2 * high + 1] - top
        val midX = points[2 * mid] - left
        val midY = points[2 * mid + 1] - top
        val lowX = points[2 * low] - left
        val lowY = points[2 * low + 1] - top
        val whole = (lowX - highX) / (lowY - highY)
        val upper = (midX - highX) / (midY - highY)
        val lower = (lowX - midX) / (lowY - midY)
        val fromX = points[2 * a] - left
        val fromY = points[2 * a + 1] - top
        for (y in pixel(highY)..<min(height, pixel(lowY))) {
            val middle = y + HALF
            val one = highX + (middle - highY) * whole
            val two = if (middle < midY) highX + (middle - highY) * upper else midX + (middle - midY) * lower
            val start = pixel(min(one, two))
            val end = min(width, pixel(max(one, two)))
            if (end > start) span(y * width + start, end - start, start + HALF - fromX, middle - fromY)
        }
    }

    /** The first pixel whose middle is past [at]. */
    private fun pixel(at: Float): Int = (max(0f, at) + HALF).toInt()

    private fun mixed(under: Int, over: Int, share: Int): Int {
        val rest = WHOLE - share
        val one = ((under and LANES) * rest + (over and LANES) * share) ushr LANE and LANES
        val two = (under ushr LANE and LANES) * rest + (over ushr LANE and LANES) * share and LANES.inv()
        return one or two
    }

    companion object {
        /** What [fill] takes for whose a pixel is: the [pane]'s number in the picture, and its [Stuff.line]. */
        fun paneOf(pane: Int, line: Int): Int = (pane + 1 shl LINE_BITS) or line

        private const val LINE_BITS = 5
        private const val LINES = (1 shl LINE_BITS) - 1
        private const val INKED = -1

        private const val HALF = 0.5f
        private const val LEAST_AREA = 0.25f
        private const val LEAST_LONG = 0.05f

        /** How much of the pixel beside it each of two panes' takes on where they meet, in [WHOLE]ths. */
        private const val SOFTLY = 84

        /** Two of a color's four bytes, with room above each to multiply in. */
        private const val LANES = 0x00FF00FF
        private const val LANE = 8
        private const val WHOLE = 256
    }
}

/** What a [Raster]'s pixels are put on a canvas with. Each figure on a screen keeps its own: a canvas may hold it. */
internal interface Print {
    /** The size it was last, which it is quickest kept at. */
    val width: Int
    val height: Int

    /** Draws [raster] where it is on [canvas]. */
    fun draw(canvas: Canvas, raster: Raster)
}

internal expect fun newPrint(): Print
