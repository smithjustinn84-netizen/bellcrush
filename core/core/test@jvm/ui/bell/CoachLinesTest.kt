@file:OptIn(ExperimentalTestApi::class)

package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** What the bells say: always something, never much, and never shouted. */
class CoachLinesTest {

    /** Every line there is, by who says it and when. */
    private fun everyLine(check: (Temper, Moment, List<String>) -> Unit) = runComposeUiTest {
        val said = mutableMapOf<Pair<Temper, Moment>, List<String>>()
        setContent {
            Temper.entries.forEach { temper ->
                Moment.entries.forEach { moment ->
                    said[temper to moment] = (0..<TURNS).map { bellLine(temper, moment, it, of = "8 rounds") }
                }
            }
        }
        waitForIdle()
        assertEquals(Temper.entries.size * Moment.entries.size, said.size)
        said.forEach { (whose, lines) -> check(whose.first, whose.second, lines) }
    }

    @Test
    fun `every temper has something to say at every moment`() = everyLine { temper, moment, lines ->
        assertTrue(lines.none { it.isBlank() || '%' in it }, "$temper at $moment: $lines")
    }

    @Test
    fun `no line comes twice in a row where there is more than one`() = everyLine { temper, moment, lines ->
        if (lines.distinct().size > 1) {
            lines.zipWithNext().forEach { (one, next) -> assertNotEquals(one, next, "$temper at $moment") }
        }
    }

    @Test
    fun `what is said under a running clock is read at a glance`() = everyLine { temper, moment, lines ->
        val most = if (moment == Moment.Work || moment == Moment.Last) AT_WORK else ELSEWHERE
        lines.forEach { line ->
            assertTrue(line.split(' ').size <= most, "$temper at $moment: \"$line\"")
            assertTrue('!' !in line, "$temper at $moment: \"$line\"")
        }
    }

    @Test
    fun `another day starts from another line`() = runComposeUiTest {
        val opening = mutableListOf<String>()
        setContent {
            CompositionLocalProvider(LocalCoachDay provides 0) { opening += bellLine(Temper.Eager, Moment.Today) }
            CompositionLocalProvider(LocalCoachDay provides 1) { opening += bellLine(Temper.Eager, Moment.Today) }
        }
        waitForIdle()
        assertNotEquals(opening[0], opening[1])
    }

    private companion object {
        const val TURNS = 12
        const val AT_WORK = 6
        const val ELSEWHERE = 12
    }
}
