@file:OptIn(ExperimentalTestApi::class)

package dev.justinsmith.bellcrush.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A finger drawn across a demonstration turns its athlete, which stays where it was turned to. */
class RepTurnTest {
    @Test
    fun `the athlete turns with the finger and stays turned`() = runComposeUiTest {
        val turn = turning(KettlebellReps.Swing)
        onNodeWithTag(FIGURE).performTouchInput { swipeLeft() }
        waitForIdle()
        val turned = turn.radians
        assertTrue(turned > 1f, "Drawn all the way across it turned $turned")
        mainClock.advanceTimeBy(2_000)
        assertEquals(turned, turn.radians, 0.01f)
        onNodeWithTag(FIGURE).performTouchInput { swipeRight() }
        waitForIdle()
        assertTrue(turn.radians < turned - 1f, "Drawn back it went to ${turn.radians}")
    }

    @Test
    fun `one seen close stays as it is framed`() = runComposeUiTest {
        val turn = turning(KettlebellReps.Swing.copy(crop = Rect(-0.2f, 0.5f, 0.4f, 1.1f)))
        onNodeWithTag(FIGURE).performTouchInput { swipeLeft() }
        waitForIdle()
        assertEquals(0f, turn.radians)
    }

    @Test
    fun `it comes round to its place as it is first shown`() = runComposeUiTest {
        mainClock.autoAdvance = false
        val turn = turning(KettlebellReps.Swing, arrives = true)
        assertTrue(turn.radians != 0f, "It was in its place from the start")
        mainClock.advanceTimeBy(Motion.TURN_MILLIS + 200L)
        assertEquals(0f, turn.radians, 0.001f)
    }

    private fun ComposeUiTest.turning(rep: ExerciseRep, arrives: Boolean = false): RepTurn {
        lateinit var turn: RepTurn
        setContent {
            turn = rememberRepTurn(rep, arrives)
            Box(Modifier.size(300.dp).testTag(FIGURE).turnsAthlete(rep, turn))
        }
        return turn
    }

    private companion object {
        const val FIGURE = "figure"
    }
}
