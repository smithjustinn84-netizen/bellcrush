package dev.justinsmith.bellcrush.ui.athlete

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import kotlin.math.max

/**
 * What lies under the athlete and behind it, put on the canvas as triangles in the order they are added: pools of
 * light and shadow, whose colors run between their corners, and a mat. One is kept and drawn with over and over.
 */
@Suppress("detekt.MagicNumber") // Light's shares.
internal class Floor(private val room: Int) {
    private var points = FloatArray(room * 2)
    private var colors = IntArray(room)
    private var count = 0
    private var corners = ShortArray(room * 6)
    private var cornerCount = 0
    private var drawn = 0

    // Skia multiplies the corners' colors by the paint's.
    private val paint = Paint().apply { color = Color.White }
    private lateinit var camera: Camera
    private lateinit var palette: Palette

    fun begin(camera: Camera, palette: Palette) {
        this.camera = camera
        this.palette = palette
        count = 0
        cornerCount = 0
    }

    /** A corner in [color]; its number is for [pane]. */
    fun point(x: Float, y: Float, z: Float, color: Int): Int {
        if (count == colors.size) {
            points = points.copyOf((count + room) * 2)
            colors = colors.copyOf(count + room)
        }
        val at = camera.place(x, y, z)
        points[2 * count] = at.x
        points[2 * count + 1] = at.y
        colors[count] = color
        return count++
    }

    /** Two triangles between four [point]s. */
    fun pane(a: Int, b: Int, c: Int, d: Int) {
        if (cornerCount + 6 > corners.size) corners = corners.copyOf(cornerCount + room * 6)
        corners[cornerCount++] = a.toShort()
        corners[cornerCount++] = b.toShort()
        corners[cornerCount++] = c.toShort()
        corners[cornerCount++] = a.toShort()
        corners[cornerCount++] = c.toShort()
        corners[cornerCount++] = d.toShort()
    }

    /** Adds [solid], a mat: none of it is in front of any other part, so those panes turned to the eye are enough. */
    fun add(solid: Solid) {
        val rest = solid.points
        val panes = solid.panes
        for (pane in 0..<solid.paneCount) {
            val a = 3 * panes[4 * pane]
            val b = 3 * panes[4 * pane + 1]
            val c = 3 * panes[4 * pane + 2]
            val d = 3 * panes[4 * pane + 3]
            edge.set(rest[c] - rest[a], rest[c + 1] - rest[a + 1], rest[c + 2] - rest[a + 2])
            other.set(rest[d] - rest[b], rest[d + 1] - rest[b + 1], rest[d + 2] - rest[b + 2])
            facing.cross(edge, other).unit()
            if (facing dot camera.back <= 0f) continue
            val lit = 0.36f + 0.26f * max(0f, facing dot camera.rise) + 0.10f * (facing dot camera.across)
            val color = palette.colors[solid.stuff[pane] * Palette.STEPS + (lit * (Palette.STEPS - 1)).toInt()]
            pane(
                point(rest[a], rest[a + 1], rest[a + 2], color),
                point(rest[b], rest[b + 1], rest[b + 2], color),
                point(rest[c], rest[c + 1], rest[c + 2], color),
                point(rest[d], rest[d + 1], rest[d + 2], color),
            )
        }
    }

    fun draw(canvas: Canvas, width: Int, height: Int) {
        if (cornerCount == 0) return
        // The canvas takes the array whole, so what was drawn past here last time is cleared.
        corners.fill(0, cornerCount, max(cornerCount, drawn))
        drawn = cornerCount
        canvas.drawTriangles(points, colors, count, corners, cornerCount, paint, width, height)
    }

    companion object {
        val shared by lazy { Floor(room = 2_500) }
        private val edge = Vec()
        private val other = Vec()
        private val facing = Vec()
    }
}
