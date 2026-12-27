@file:OptIn(ExperimentalTestApi::class)

package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The app's own figures: they fill what they are given, and give way only under what is on them. Each test is a UI test
 * though none shows anything: Compose's paths want its graphics started, which only that does.
 */
class FiguresTest {

    private val figures by lazy { Figures() }

    private fun bounds(text: String, shut: Float = 0f, load: Load? = null): Rect =
        figures.path(text, LEFT, BASE, WIDE, TALL, shut, load).getBounds()

    @Test
    fun `whatever they say they fill the box from side to side and stand on its foot`() = runComposeUiTest {
        listOf("7", "0", "24", "0:15", "12:00", "8888").forEach { text ->
            listOf(0f, 0.5f, 1f).forEach { shut ->
                val box = bounds(text, shut)
                assertTrue(abs(box.left - LEFT) < WIDE * 0.03f, "$text at $shut starts at ${box.left}")
                assertTrue(abs(box.right - (LEFT + WIDE)) < WIDE * 0.03f, "$text at $shut ends at ${box.right}")
                assertTrue(abs(box.bottom - BASE) < 1f, "$text at $shut stands at ${box.bottom}")
                assertTrue(abs(box.top - (BASE - TALL)) < 1f, "$text at $shut tops out at ${box.top}")
            }
        }
    }

    @Test
    fun `no figure at all or no room for one draws nothing`() = runComposeUiTest {
        assertTrue(figures.path("", LEFT, BASE, WIDE, TALL).isEmpty)
        assertTrue(figures.path("30", LEFT, BASE, WIDE, 0f).isEmpty)
    }

    @Test
    fun `a weight on them presses their tops in and leaves their feet where they were`() = runComposeUiTest {
        // Right across the 1's top: all of it goes down with the ball.
        val load = Load(centre = LEFT + WIDE / 2, half = WIDE, sink = TALL * 0.2f)
        val free = bounds("1")
        val pressed = bounds("1", load = load)
        assertTrue(pressed.top > free.top + TALL * 0.05f, "${pressed.top} is no lower than ${free.top}")
        assertEquals(free.bottom, pressed.bottom, 1f)
    }

    private companion object {
        const val LEFT = 20f
        const val BASE = 500f
        const val WIDE = 300f
        const val TALL = 400f
    }
}
