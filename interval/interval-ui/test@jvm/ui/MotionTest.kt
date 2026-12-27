@file:OptIn(ExperimentalTestApi::class)

package dev.justinsmith.bellcrush.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import kotlinx.coroutines.test.advanceTimeBy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MotionTest {
    @Test
    fun `rolling text settles on its new value, the old one gone`() = runUiTest {
        var text by mutableStateOf("4:40")
        setThemedContent {
            Column { RollingText(text, rising = true, style = BellcrushTheme.type.display, color = Color.Black) }
        }
        onNodeWithText("4:40").assertIsDisplayed()
        text = "5:00"
        onNodeWithText("5:00").assertIsDisplayed()
        onNodeWithText("4:40").assertDoesNotExist()
        text = "4:30"
        onNodeWithText("4:30").assertIsDisplayed()
        onNodeWithText("5:00").assertDoesNotExist()
    }

    @Test
    fun `an empty state shows its title and its text`() = runUiTest {
        setThemedContent {
            Column { EmptyState(BellcrushIcons.History, title = "No workouts yet", text = "They show up here.") }
        }
        onNodeWithText("No workouts yet").assertIsDisplayed()
        onNodeWithText("They show up here.").assertIsDisplayed()
    }

    @Test
    fun `a count-up starts from nothing and lands on its value unless disabled`() = runUiTest {
        mainClock.autoAdvance = false
        var counted = -1
        var plain = -1
        setThemedContent {
            counted = countUp(40)
            plain = countUp(40, enabled = false)
        }
        mainClock.advanceTimeByFrame()
        assertEquals(40, plain)
        assertTrue(counted < 40, "counted $counted")
        mainClock.advanceTimeBy(Motion.COUNT_UP_MILLIS.toLong() + SETTLE_MILLIS)
        assertEquals(40, counted)
    }
}

/** A little past an animation's end, so its last frame has drawn. */
private const val SETTLE_MILLIS = 100L
