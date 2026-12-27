@file:OptIn(ExperimentalTestApi::class)

package dev.justinsmith.bellcrush.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import kotlin.test.Test
import kotlin.test.assertFalse

/** A stat on the card is shown whole however long it runs, shrunk to fit its cell rather than cut. */
class ShareCardStatsTest {
    @Test
    fun `a session past an hour reads whole beside the figure and two other stats`() = runComposeUiTest {
        val values = listOf("4,320", "182", "12:30", "2:06:48")
        setContent {
            ShareCard(
                eyebrow = "Lift",
                title = "Day 3",
                figure = ShareStat(values[0], "Volume", unit = "kg"),
                stats = listOf(
                    ShareStat(values[1], "Peak", unit = "bpm"),
                    ShareStat(values[2], "Under tension"),
                    ShareStat(values[3], "Time"),
                ),
            )
        }
        // The figure is drawn, as wide as the card: only the words beside it could be cut short.
        values.drop(1).forEach { value ->
            val results = mutableListOf<TextLayoutResult>()
            onNodeWithText(value).fetchSemanticsNode()
                .config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
            assertFalse(results.single().isLineEllipsized(0), "\"$value\" is cut short")
        }
    }

    @Test
    fun `a session past an hour reads whole as the last of its stats`() = runComposeUiTest {
        setContent {
            ShareCard(
                eyebrow = "Lift",
                title = "Day 3",
                figure = ShareStat("14,320", "Volume", unit = "kg"),
                stats = listOf(
                    ShareStat("182", "Peak", unit = "bpm"),
                    ShareStat("12:06:48", "Time"),
                ),
            )
        }
        val results = mutableListOf<TextLayoutResult>()
        onNodeWithText("12:06:48").fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        assertFalse(results.single().isLineEllipsized(0), "The time is cut short")
    }
}
