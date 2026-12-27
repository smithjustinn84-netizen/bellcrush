package dev.justinsmith.bellcrush.ui.athlete

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Draws posed meshes as a comic would: each pane one flat color for the way it is turned to the light, and an ink line
 * round every outline and along every hem. A figure is filled pixel by pixel through a [Raster], so what is nearer
 * hides what is behind it however they cross, and the ink is laid over that. It works in arrays it keeps, so every
 * figure on a screen shares the same few: they are drawn one after another. [room] is how many corners it starts with,
 * and grows by.
 */
@Suppress("detekt.TooManyFunctions", "detekt.MagicNumber") // One pass over the arrays a function, and light's shares.
internal class Easel(private val room: Int) {
    /** Each corner on the canvas, x and y; how much larger it is drawn for being near; and where it is. */
    private var points = FloatArray(room * 2)
    private var nears = FloatArray(room)
    private var places = FloatArray(room * 3)
    private var count = 0

    /** The triangles turned to the eye, each its three corners, its color and whose it is, a [Raster.paneOf]. */
    private var triangles = IntArray(room * TRIANGLE)
    private var triangleCount = 0

    /** The lines to lay once those are filled, each two corners, a color, what sort of line it is, and whose. */
    private var lines = IntArray(room * LINE)

    /** How plain each outline is at its two ends. */
    private var gaps = FloatArray(room * 2)
    private var lineCount = 0
    private var paneCount = 0

    /** Of the solid being added, whether each triangle is turned to the eye, and each pane's color. */
    private var fronts = BooleanArray(room)
    private var colors = IntArray(room)

    private val light = Vec()
    private val half = Vec()
    private lateinit var camera: Camera
    private lateinit var palette: Palette

    /** The ink, and how wide a figure's outline is drawn in it; or, for an outline drawn alone, that one's own. */
    private var ink = 0
    private var width = 1f
    private var alone = false

    /** Starts a picture seen from [camera] in [palette]. */
    fun begin(camera: Camera, palette: Palette) {
        this.camera = camera
        this.palette = palette
        count = 0
        triangleCount = 0
        lineCount = 0
        paneCount = 0
        alone = false
        ink = palette.ink
        width = camera.scale * INK_WIDTH
        // The key comes over the viewer's left shoulder, wherever that is.
        light.set(0f, 0f, 0f).add(camera.across, -0.34f).add(camera.upward, 0.62f).add(camera.back, 0.71f).unit()
        half.set(light).add(camera.back).unit()
    }

    /** Draws only the outlines of what follows, [width] pixels wide in [color], each thing hiding what is behind it. */
    fun outline(color: Color, width: Float) {
        alone = true
        ink = premultiplied(color)
        this.width = width
    }

    // Meshes ------------------------------------------------------------------------------------------

    /** Adds [solid], each corner moved by its bones in [bones]. */
    fun add(solid: Solid, bones: Bones) {
        val first = count
        room(solid)
        val at = bones.at
        val which = checkNotNull(solid.bones)
        val shares = checkNotNull(solid.shares)
        val rest = solid.points
        for (v in 0..<solid.pointCount) {
            val px = rest[3 * v]
            val py = rest[3 * v + 1]
            val pz = rest[3 * v + 2]
            var x = 0f
            var y = 0f
            var z = 0f
            for (n in 4 * v..<4 * v + 4) {
                val share = shares[n]
                if (share == 0f) continue
                val m = which[n] * Bones.STRIDE
                x += share * (at[m] * px + at[m + 1] * py + at[m + 2] * pz + at[m + 3])
                y += share * (at[m + 4] * px + at[m + 5] * py + at[m + 6] * pz + at[m + 7])
                z += share * (at[m + 8] * px + at[m + 9] * py + at[m + 10] * pz + at[m + 11])
            }
            put(x, y, z)
        }
        putPanes(solid, first)
    }

    /**
     * Adds [solid] with its middle at [at], its own down along [down] and its handle's way along [handle], drawn out
     * to [long] of its length down and [thick] across.
     */
    @Suppress("detekt.LongParameterList") // Where a thing is held, and which way round.
    fun add(solid: Solid, at: Vec, down: Vec, handle: Vec, long: Float = 1f, thick: Float = 1f) {
        val first = count
        room(solid)
        // Its own x is up across its handle.
        val sx = -down.y * handle.z + down.z * handle.y
        val sy = -down.z * handle.x + down.x * handle.z
        val sz = -down.x * handle.y + down.y * handle.x
        val rest = solid.points
        for (v in 0..<solid.pointCount) {
            val px = rest[3 * v] * thick
            val py = -rest[3 * v + 1] * long
            val pz = rest[3 * v + 2] * thick
            put(
                at.x + sx * px + down.x * py + handle.x * pz,
                at.y + sy * px + down.y * py + handle.y * pz,
                at.z + sz * px + down.z * py + handle.z * pz,
            )
        }
        putPanes(solid, first)
    }

    /** Adds [solid] where it was made. */
    fun add(solid: Solid) = add(solid, ORIGIN, DOWN, ACROSS)

    private fun put(x: Float, y: Float, z: Float) {
        val eye = camera
        val v = count++
        places[3 * v] = x
        places[3 * v + 1] = y
        places[3 * v + 2] = z
        val dx = x - eye.target.x
        val dy = y - eye.target.y
        val dz = z - eye.target.z
        val near = eye.nearness(dx * eye.back.x + dy * eye.back.y + dz * eye.back.z)
        val size = near * eye.scale
        points[2 * v] = eye.x + (dx * eye.across.x + dy * eye.across.y + dz * eye.across.z) * size
        points[2 * v + 1] = eye.y - (dx * eye.upward.x + dy * eye.upward.y + dz * eye.upward.z) * size
        nears[v] = near
    }

    /** Puts in [solid]'s panes that are turned to the eye, and the lines along them. */
    private fun putPanes(solid: Solid, first: Int) {
        for (pane in 0..<solid.paneCount) putPane(solid, first, pane)
        for (edge in solid.edges.indices step Solid.EDGE) putEdge(solid, first, edge)
    }

    private fun putPane(solid: Solid, first: Int, pane: Int) {
        val a = first + solid.panes[4 * pane]
        val b = first + solid.panes[4 * pane + 1]
        val c = first + solid.panes[4 * pane + 2]
        val d = first + solid.panes[4 * pane + 3]
        val one = turnedToEye(a, b, c)
        val two = d != c && turnedToEye(a, c, d)
        fronts[2 * pane] = one
        fronts[2 * pane + 1] = two
        if (!one && !two) return
        val color = if (alone) 0 else palette.inks[solid.stuff[pane] * Palette.STEPS + lit(a, b, c, d, solid, pane)]
        colors[pane] = color
        val owner = Raster.paneOf(paneCount++, LINES[solid.stuff[pane].toInt()])
        if (one) triangle(a, b, c, color, owner)
        if (two) triangle(a, c, d, color, owner)
    }

    /** Puts in the line along an edge, if it is one: past the last pane seen, where two things meet, or two shades. */
    private fun putEdge(solid: Solid, first: Int, edge: Int) {
        val near = solid.edges[edge + 2]
        val far = solid.edges[edge + 3]
        val nearFront = fronts[near]
        val farFront = far >= 0 && fronts[far]
        val a = first + solid.edges[edge]
        val b = first + solid.edges[edge + 1]
        when {
            // Outside is to the right of the edge as its own triangle goes round.
            nearFront && !farFront -> outline(solid, a, b, near / 2)

            farFront && !nearFront -> outline(solid, b, a, far / 2)

            nearFront && near / 2 != far / 2 -> putMeeting(solid, a, b, near / 2, far / 2)
        }
    }

    private fun outline(solid: Solid, a: Int, b: Int, pane: Int) {
        val line = LINES[solid.stuff[pane].toInt()]
        if (line != PLAIN) {
            line(a, b, ink, OUTLINE, line)
        } else if (!alone) {
            line(a, b, colors[pane], MEETING, line)
        }
    }

    /** Between two panes that are both seen: a hem where they are two things, else a shade between theirs. */
    private fun putMeeting(solid: Solid, a: Int, b: Int, one: Int, two: Int) {
        val line = LINES[solid.stuff[one].toInt()]
        val other = LINES[solid.stuff[two].toInt()]
        if (line != other && line != PLAIN && other != PLAIN) {
            line(a, b, ink, HEM, line)
        } else if (!alone && colors[one] != colors[two]) {
            line(a, b, between(colors[one], colors[two]), MEETING, line)
        }
    }

    /** Whether three corners run counterclockwise as seen, with y down the canvas. */
    private fun turnedToEye(a: Int, b: Int, c: Int): Boolean {
        val ax = points[2 * a]
        val ay = points[2 * a + 1]
        return (points[2 * b] - ax) * (points[2 * c + 1] - ay) - (points[2 * b + 1] - ay) * (points[2 * c] - ax) < 0f
    }

    /** How lit a pane between four corners is, in the palette's steps: one light for all of it, however it is bent. */
    @Suppress("detekt.LongParameterList") // Its corners, and which it is.
    private fun lit(a: Int, b: Int, c: Int, d: Int, solid: Solid, pane: Int): Int {
        // Square to both of its diagonals; or, with three corners, to two of its sides.
        val from = if (c == d) a else b
        val to = if (c == d) b else d
        val ux = places[3 * c] - places[3 * a]
        val uy = places[3 * c + 1] - places[3 * a + 1]
        val uz = places[3 * c + 2] - places[3 * a + 2]
        val turned = if (c == d) -1f else 1f
        val vx = (places[3 * to] - places[3 * from]) * turned
        val vy = (places[3 * to + 1] - places[3 * from + 1]) * turned
        val vz = (places[3 * to + 2] - places[3 * from + 2]) * turned
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val long = 1f / sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-9f)
        nx *= long
        ny *= long
        nz *= long
        val rise = camera.rise
        val key = max(0f, (nx * light.x + ny * light.y + nz * light.z + WRAP) / (1f + WRAP))
        val open = solid.sky[pane]
        var value = (0.19f + 0.10f * (nx * rise.x + ny * rise.y + nz * rise.z)) * open +
            0.70f * key * (0.65f + 0.35f * key) * (0.55f + 0.45f * open)
        val gloss = palette.gloss[solid.stuff[pane].toInt()]
        if (gloss > 0f) {
            var glint = max(0f, nx * half.x + ny * half.y + nz * half.z)
            glint *= glint
            glint *= glint
            glint *= glint
            value += gloss * glint * open
        }
        return (value * (Palette.STEPS - 1)).toInt().coerceIn(0, Palette.STEPS - 1)
    }

    private fun triangle(a: Int, b: Int, c: Int, color: Int, owner: Int) {
        val t = TRIANGLE * triangleCount++
        triangles[t] = a
        triangles[t + 1] = b
        triangles[t + 2] = c
        triangles[t + 3] = color
        triangles[t + 4] = owner
    }

    private fun line(a: Int, b: Int, color: Int, sort: Int, of: Int) {
        val l = LINE * lineCount++
        lines[l] = a
        lines[l + 1] = b
        lines[l + 2] = color
        lines[l + 3] = sort
        lines[l + 4] = of
    }

    // Drawing -----------------------------------------------------------------------------------------

    /** Draws all that was added since [begin] on [canvas], [width] by [height], through [print]. */
    fun draw(canvas: Canvas, width: Int, height: Int, print: Print) {
        if (triangleCount == 0 || !frame(width, height, print)) return
        for (t in 0..<triangleCount * TRIANGLE step TRIANGLE) {
            val a = triangles[t]
            raster.fill(points, nears, a, triangles[t + 1], triangles[t + 2], triangles[t + 3], triangles[t + 4])
        }
        // Panes meet softly under the ink.
        eachLine { l, sort ->
            if (sort == MEETING) {
                raster.line(points, nears, lines[l], lines[l + 1], lines[l + 2], HALF, 0f, 1f, 1f, NEARER_MEETING)
            }
        }
        // A line too fine to be a pixel wide is fainter instead.
        val outline = max(LEAST_WIDTH, this.width)
        val strength = if (alone) 1f else min(1f, FAINTEST + this.width * (1f - FAINTEST))
        findGaps(outline)
        eachLine { l, sort ->
            if (sort != MEETING && !raster.speck(points, nears, lines[l], lines[l + 1], NEARER, outline * SPECK)) {
                if (sort == OUTLINE) inkOutline(l, outline, strength) else inkHem(l, outline, strength)
            }
        }
        if (!alone) raster.mend(ink, strength * MENDED)
        print.draw(canvas, raster)
    }

    /** Readies the raster for all of what was added that is on the canvas. False: nothing of it is. */
    private fun frame(width: Int, height: Int, print: Print): Boolean {
        var left = width.toFloat()
        var top = height.toFloat()
        var right = 0f
        var bottom = 0f
        for (v in 0..<count) {
            left = min(left, points[2 * v])
            right = max(right, points[2 * v])
            top = min(top, points[2 * v + 1])
            bottom = max(bottom, points[2 * v + 1])
        }
        val margin = this.width + 2f
        val fromX = (left - margin).toInt().coerceAtLeast(0)
        val fromY = (top - margin).toInt().coerceAtLeast(0)
        val wide = (right + margin).toInt().coerceAtMost(width) - fromX
        val high = (bottom + margin).toInt().coerceAtMost(height) - fromY
        if (wide <= 0 || high <= 0) return false
        // As large as it has been, in steps, so the pixels aren't made anew as the figure moves.
        raster.begin(fromX, fromY, max(print.width, stepped(wide)), max(print.height, stepped(high)))
        return true
    }

    private inline fun eachLine(each: (at: Int, sort: Int) -> Unit) {
        for (l in 0..<lineCount * LINE step LINE) each(l, lines[l + 3])
    }

    /** How plain to draw each outline at its ends. Before any ink is down: what is behind a line says so. */
    private fun findGaps(outline: Float) = eachLine { l, sort ->
        if (sort == OUTLINE) {
            for (end in 0..1) {
                val along = if (end == 0) NEAR_END else 1f - NEAR_END
                gaps[2 * (l / LINE) + end] =
                    raster.gap(points, nears, lines[l], lines[l + 1], lines[l + 4], along, outline + 1f, FLUSH, CLEAR)
            }
        }
    }

    private fun inkOutline(l: Int, outline: Float, strength: Float) {
        val out = if (alone) 0f else max(0f, outline * HALF - INSIDE)
        val from = strength * gaps[2 * (l / LINE)]
        val to = strength * gaps[2 * (l / LINE) + 1]
        if (from <= 0f && to <= 0f) return
        raster.line(points, nears, lines[l], lines[l + 1], lines[l + 2], outline * HALF, out, from, to, NEARER)
    }

    private fun inkHem(l: Int, outline: Float, strength: Float) {
        val half = max(LEAST_WIDTH, outline * HEM_WIDTH) * HALF
        raster.line(points, nears, lines[l], lines[l + 1], lines[l + 2], half, 0f, strength, strength, NEARER)
    }

    private fun stepped(size: Int) = (size + SIZE_STEP - 1) / SIZE_STEP * SIZE_STEP

    /** Makes room for all of [solid]. */
    private fun room(solid: Solid) {
        val corners = count + solid.pointCount
        if (corners > nears.size) {
            points = points.copyOf((corners + room) * 2)
            nears = nears.copyOf(corners + room)
            places = places.copyOf((corners + room) * 3)
        }
        val most = triangleCount + 2 * solid.paneCount
        if (most * TRIANGLE > triangles.size) triangles = triangles.copyOf((most + room) * TRIANGLE)
        val drawn = lineCount + solid.edges.size / Solid.EDGE
        if (drawn * LINE > lines.size) {
            lines = lines.copyOf((drawn + room) * LINE)
            gaps = FloatArray((drawn + room) * 2)
        }
        if (2 * solid.paneCount > fronts.size) fronts = BooleanArray(2 * solid.paneCount)
        if (solid.paneCount > colors.size) colors = IntArray(solid.paneCount)
    }

    companion object {
        /** The one every figure is drawn with, on the one thread that draws. */
        val shared by lazy { Easel(room = 2_000) }
        private val raster = Raster()

        private const val TRIANGLE = 5
        private const val LINE = 5

        /** The sorts of line: round what is seen, where two things meet, and where two panes of one thing do. */
        private const val OUTLINE = 0
        private const val HEM = 1
        private const val MEETING = 2
        private val LINES = IntArray(Stuff.entries.size) { Stuff.entries[it].line }

        /** An outline's width in standing heights, a hem's in outlines, and the least either is, in pixels. */
        private const val INK_WIDTH = 0.0030f
        private const val HEM_WIDTH = 0.8f
        private const val LEAST_WIDTH = 1f
        private const val FAINTEST = 0.35f
        private const val HALF = 0.5f

        /** How far in from the edge an outline starts, in pixels, to cover the steps there. */
        private const val INSIDE = 0.75f

        /** How much nearer than its edge a line counts, so what it runs along doesn't hide it. */
        private const val NEARER = 0.0012f
        private const val NEARER_MEETING = 0.0003f

        /** A line that shows for less than this, in outlines, is left out. */
        private const val SPECK = 1.6f

        /** An outline fades out where what is behind it comes this near: there it is a fold, and not an edge. */
        private const val FLUSH = 0.0035f
        private const val CLEAR = 0.0085f
        private const val NEAR_END = 0.2f

        /** How dark a line is where one thing comes through another, against a hem. */
        private const val MENDED = 0.75f

        private const val WRAP = 0.12f
        private const val SIZE_STEP = 64

        private val ORIGIN = Vec()
        private val DOWN = Vec(0f, -1f, 0f)
        private val ACROSS = Vec(0f, 0f, 1f)

        private const val LANES = 0x00FEFEFE

        /** The color halfway between two opaque ones. */
        private fun between(one: Int, two: Int): Int =
            ((one and LANES) ushr 1) + ((two and LANES) ushr 1) or (0xFF shl 24)

        /** [color] as a [Raster] keeps it. */
        private fun premultiplied(color: Color): Int {
            val argb = color.toArgb()
            val alpha = argb ushr 24
            fun part(shift: Int) = (argb ushr shift and 0xFF) * alpha / 0xFF
            return (alpha shl 24) or (part(0) shl 16) or (part(8) shl 8) or part(16)
        }
    }
}
