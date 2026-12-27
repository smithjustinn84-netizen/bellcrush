package dev.justinsmith.bellcrush.today

import dev.justinsmith.bellcrush.model.Sport
import dev.justinsmith.bellcrush.timer.IntervalConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The bell a day done stands under on Today. */
class DoneBellTest {
    private val tabata = DoneStep.Workout("Tabata", IntervalConfig(), elapsedSeconds = 240)

    @Test
    fun `a day of strength has the heaviest bell lifted in it`() {
        val light = DoneStep.Session("Get-ups", elapsedSeconds = 300, bellKg = 16.0)
        val heavy = DoneStep.Session("Swings", elapsedSeconds = 600, bellKg = 24.0)
        assertEquals(24.0, listOf(light, tabata, heavy, DoneStep.SportLogged(Sport.Bjj)).bellKg)
    }

    @Test
    fun `a day mostly of the clock or lifted with no bell is the coach's`() {
        assertNull(listOf(tabata, DoneStep.Session("Get-ups", elapsedSeconds = 120, bellKg = 24.0)).bellKg)
        assertNull(listOf(DoneStep.Session("Push-ups", elapsedSeconds = 600)).bellKg)
        assertNull(emptyList<DoneStep>().bellKg)
    }
}
