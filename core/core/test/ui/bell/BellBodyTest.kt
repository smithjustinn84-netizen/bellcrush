package dev.justinsmith.bellcrush.ui.bell

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BellBodyTest {
    private val sizes = listOf(4.0, 8.0, 12.0, 16.0, 20.0, 24.0, 28.0, 32.0, 36.0, 40.0, 44.0, 48.0)

    @Test
    fun `each size up is bigger round and heavier on its feet`() {
        for ((smaller, bigger) in sizes.map(::BellBody).zipWithNext()) {
            assertTrue(bigger.girth > smaller.girth, "$smaller, $bigger")
            assertTrue(bigger.heft >= smaller.heft, "$smaller, $bigger")
            assertTrue(bigger.temper >= smaller.temper, "$smaller, $bigger")
        }
    }

    @Test
    fun `a bell between two sizes has a temper all the same`() {
        assertEquals(Temper.Eager, BellBody(12.5).temper)
        assertEquals(Temper.Dry, BellBody(18.0).temper)
        assertEquals(Temper.Steady, BellBody(26.0).temper)
        assertEquals(Temper.Still, BellBody(56.0).temper)
    }
}
