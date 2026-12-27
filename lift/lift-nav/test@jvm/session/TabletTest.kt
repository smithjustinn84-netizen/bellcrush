@file:OptIn(ExperimentalTestApi::class)

package dev.justinsmith.lift.session

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import dev.justinsmith.bellcrush.ui.Window
import dev.justinsmith.bellcrush.ui.performClick
import dev.justinsmith.bellcrush.ui.waitForText
import dev.justinsmith.lift.ui.liftAppTest
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Lift on a tablet, end to end: the program families side by side, a session upright in one wider column. Each
 * page's tablet layout over fixed state is tested in its own module (`TabletTest` in lift-today, lift-library
 * and lift-session).
 */
class TabletTest {
    @Test
    fun `Programs lays its families side by side`() = liftAppTest(window = Window.Tablet) {
        waitForText("Follow a program")
        onNodeWithText("Follow a program").performClick()
        waitForText("Getting started")
        val beginner = onNodeWithText("Getting started").assertIsDisplayed().getUnclippedBoundsInRoot()
        val classics = onNodeWithText("Classics").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue(classics.left >= beginner.right)
        assertTrue(classics.top == beginner.top)
    }

    @Test
    fun `a session on an upright tablet keeps one wider column`() = liftAppTest(window = Window.TabletPortrait) {
        onNodeWithText("Start session").performClick()
        waitForText("Log set")
        onNodeWithText("Log set").performClick()
        waitForText("16 kg × 10")
        val time = onNodeWithText("Time").assertIsDisplayed().getUnclippedBoundsInRoot()
        val moved = onNodeWithText("Moved").assertIsDisplayed().getUnclippedBoundsInRoot()
        // Straight after a set, its rest counts down on the stage, over the numbers.
        val rest = onNodeWithText("Rest").assertIsDisplayed().getUnclippedBoundsInRoot()
        val log = onNodeWithText("Log set").assertIsDisplayed().getUnclippedBoundsInRoot()
        // One column: the rest, the numbers in a row and Log set at the foot, the sets logged between them.
        assertTrue(moved.top == time.top && moved.left > time.right)
        assertTrue(time.top >= rest.bottom && log.top >= time.bottom)
        val set = onNodeWithText("16 kg × 10").performScrollTo().assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue(set.bottom <= log.top)
    }
}
