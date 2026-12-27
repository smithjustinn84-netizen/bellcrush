package dev.justinsmith.bellcrush.ui.athlete

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Whatever is nearest is what is seen, in whichever order it comes. */
class RasterTest {
    private val raster = Raster()

    /** Two squares of [SIDE] over each other, the first cut in two triangles: corners 0 to 3, then 4 to 7. */
    private val points = floatArrayOf(2f, 2f, 18f, 2f, 18f, 18f, 2f, 18f, 2f, 2f, 18f, 2f, 18f, 18f, 2f, 18f)

    private fun nears(first: Float, second: Float) = FloatArray(8) { if (it < 4) first else second }

    private fun square(from: Int, nears: FloatArray, color: Int) {
        raster.fill(points, nears, from, from + 1, from + 2, color, Raster.paneOf(from, 1))
        raster.fill(points, nears, from, from + 2, from + 3, color, Raster.paneOf(from, 1))
    }

    private fun at(x: Int, y: Int) = raster.pixels[y * raster.width + x]

    @Test
    fun `the nearer of two is seen whichever is filled first`() {
        val nears = nears(first = 1.1f, second = 1.2f)
        for (order in listOf(listOf(0, 4), listOf(4, 0))) {
            raster.begin(0, 0, SIDE, SIDE)
            order.forEach { square(it, nears, if (it == 0) FAR else NEAR) }
            for (y in 2..<18) for (x in 2..<18) assertEquals(NEAR, at(x, y), "At $x and $y, filled as $order")
        }
    }

    @Test
    fun `two triangles beside each other leave no pixel out between them and take none outside`() {
        raster.begin(0, 0, SIDE, SIDE)
        square(0, nears(first = 1f, second = 1f), NEAR)
        val filled = (0..<SIDE * SIDE).count { raster.pixels[it] == NEAR }
        assertEquals(16 * 16, filled)
    }

    @Test
    fun `two that cross are each seen where they are the nearer`() {
        raster.begin(0, 0, SIDE, SIDE)
        square(0, nears(first = 1.1f, second = 1.1f), FAR)
        // Its left is behind the first and its right before it.
        val tilted = FloatArray(8) {
            if (it < 4) {
                1.1f
            } else if (points[2 * it] < 10f) {
                1f
            } else {
                1.2f
            }
        }
        square(4, tilted, NEAR)
        assertEquals(FAR, at(4, 10))
        assertEquals(NEAR, at(15, 10))
    }

    @Test
    fun `a line is laid over what it is before and hidden by what is nearer`() {
        fun line(near: Float): Int {
            raster.begin(0, 0, SIDE, SIDE)
            square(0, nears(first = 1.1f, second = 1.1f), FAR)
            val ends = floatArrayOf(4f, 10f, 16f, 10f)
            raster.line(
                ends,
                floatArrayOf(
                    near,
                    near,
                ),
                0, 1, NEAR, half = 1f, out = 0f, from = 1f, to = 1f, nearer = 0f,
            )
            return at(10, 10)
        }
        assertEquals(NEAR, line(near = 1.2f))
        assertEquals(FAR, line(near = 1f))
    }

    @Test
    fun `a rectangle off the canvas's corner keeps each pixel where it was`() {
        raster.begin(5, 3, 10, 10)
        square(0, nears(first = 1f, second = 1f), NEAR)
        assertTrue((0..<100).all { raster.pixels[it] == NEAR }, "It is moved by where the rectangle starts")
    }

    private companion object {
        const val SIDE = 20
        const val NEAR = 0xFF3322.inv()
        const val FAR = 0x1144AA.inv()
    }
}
