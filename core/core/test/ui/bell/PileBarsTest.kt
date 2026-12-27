package dev.justinsmith.bellcrush.ui.bell

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What is behind, laid out as bars on the floor. */
class PileBarsTest {

    private data class Bar(val bell: BellBody?, val foot: Float, val tall: Float)

    private val bars = PileBars()

    private fun lay(pile: StagePile?, room: PileRoom = ROOMY, come: Float = 1f): List<Bar> {
        bars.measure(pile, room, come)
        return buildList { bars.walk { bell, foot, tall -> add(Bar(bell, foot, tall)) } }
    }

    @Test
    fun `nothing done is nothing to stand on`() {
        assertEquals(emptyList(), lay(null))
        assertEquals(emptyList(), lay(StagePile(0, of = 10)))
        assertEquals(0f, bars.height)
    }

    @Test
    fun `each stretch done is a bar on the one before with a gap over it`() {
        val laid = lay(StagePile(3, of = 10))
        assertEquals(listOf(0f, 10f, 20f), laid.map { it.foot })
        assertEquals(listOf(8f, 8f, 8f), laid.map { it.tall })
        assertEquals(30f, bars.height)
    }

    @Test
    fun `there is room from the start for all there will be`() {
        // Twenty in a hundred high: five each, whether one is done or all of them.
        assertEquals(5f, lay(StagePile(2, of = 20))[1].foot)
        lay(StagePile(20, of = 20))
        assertEquals(100f, bars.height)
    }

    @Test
    fun `too many for a bar each make one a set and the last is as long as it has got`() {
        val laid = lay(StagePile(10, of = 40, each = 8))
        assertEquals(2, laid.size)
        assertEquals(8 * 2.5f, laid[1].foot)
        assertTrue(laid[1].tall < laid[0].tall)
    }

    @Test
    fun `another bell is another bar however many there are`() {
        val light = BellBody(16.0)
        val heavy = BellBody(24.0)
        val laid = lay(StagePile(8, of = 80, bells = List(3) { light } + List(5) { heavy }))
        assertEquals(listOf<BellBody?>(light, heavy), laid.map { it.bell }.distinct())
        assertEquals(3 * 1.25f, laid.first { it.bell == heavy }.foot)
    }

    @Test
    fun `the last one comes up off the number as it lands`() {
        val half = lay(StagePile(3, of = 10), come = 0.5f)
        assertEquals(25f, bars.height)
        assertEquals(3f, half.last().tall)
        assertEquals(2, lay(StagePile(3, of = 10), come = 0f).size)
    }

    private companion object {
        val ROOMY = PileRoom(high = 100f, thickest = 10f, thinnest = 3f, gap = 2f)
    }
}
