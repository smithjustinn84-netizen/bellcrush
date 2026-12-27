@file:OptIn(ExperimentalTestApi::class)

package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.PhaseColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** How what a bell says is broken into lines. */
class SaidTest {

    /** The width and height [line] takes in a [column], with room for [lines]. */
    private fun sizeOf(line: String, lines: Int = 1, column: Dp = COLUMN): Pair<Float, Float> {
        var size = 0f to 0f
        runComposeUiTest {
            setContent {
                BellcrushTheme {
                    Box(Modifier.width(column)) { Said(line, PhaseColors.ink, Modifier.testTag("said"), lines) }
                }
            }
            val bounds = onNodeWithTag("said").getUnclippedBoundsInRoot()
            size = bounds.width.value to bounds.height.value
        }
        return size
    }

    @Test
    fun `each sentence has a line of its own where there is room for that many`() {
        val (wide, tall) = sizeOf("I'll keep count. You lift.")
        assertEquals(sizeOf("I'll keep count.").first, wide)
        assertEquals(sizeOf("Up.", lines = 2).second, tall)
    }

    @Test
    fun `two short sentences stay on the one line they fit on`() {
        assertEquals(sizeOf("Up.").second, sizeOf("Up. Down.").second)
    }

    @Test
    fun `the room kept for two lines is as tall as two lines are`() {
        assertEquals(sizeOf("I'll keep count. You lift.").second, sizeOf("Up.", lines = 2).second)
    }

    @Test
    fun `with room for two lines it is set a little smaller before it takes a third`() {
        // Just too narrow for the longer sentence as large as it is set.
        val narrow = (sizeOf("I'll keep count.").first - 4).dp
        val twoLines = sizeOf("Up.", lines = 2, column = narrow).second
        assertEquals(twoLines, sizeOf("I'll keep count. You lift.", lines = 2, column = narrow).second)
        assertTrue(sizeOf("I'll keep count. You lift.", column = narrow).second > twoLines)
    }

    @Test
    fun `it is read out as it is written`() = runComposeUiTest {
        setContent {
            BellcrushTheme { Box(Modifier.width(COLUMN)) { Said("I'll keep count. You lift.", PhaseColors.ink) } }
        }
        onNodeWithText("I'll keep count. You lift.").assertExists()
    }

    private companion object {
        /** Wide enough for either sentence and not for both, at the size a desktop's window gives them. */
        val COLUMN = 560.dp
    }
}
