@file:OptIn(ExperimentalTestApi::class)

package dev.justinsmith.bellcrush.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Words set large: never broken inside one, and their lines alike. */
class NamesFitTest {

    private fun ComposeUiTest.linesOf(text: String): List<String> {
        val found = mutableListOf<TextLayoutResult>()
        onNodeWithText(text).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(found) }
        val laid = found.single()
        return (0..<laid.lineCount).map { text.substring(laid.getLineStart(it), laid.getLineEnd(it)).trim() }
    }

    @Test
    fun `a name with a word wider than its room is set smaller and never broken inside it`() = runComposeUiTest {
        setContent {
            Box(Modifier.width(160.dp)) { NameText("Kettlebell fundamentals", LARGE) }
        }
        assertEquals(listOf("Kettlebell", "fundamentals"), linesOf("Kettlebell fundamentals"))
    }

    @Test
    fun `a name that fits is left as large as it was`() = runComposeUiTest {
        setContent {
            Box(Modifier.width(400.dp)) {
                NameText("Swings", LARGE, Modifier.testTag("fitted"))
            }
            Text("Swings.", Modifier.testTag("plain"), style = LARGE)
        }
        val fitted = onNodeWithTag("fitted").getUnclippedBoundsInRoot()
        val plain = onNodeWithTag("plain").getUnclippedBoundsInRoot()
        assertEquals((plain.bottom - plain.top).value, (fitted.bottom - fitted.top).value, 1f)
    }

    @Test
    fun `a button too narrow for its word says it smaller in a row as tall as its tallest`() = runComposeUiTest {
        setContent {
            BellcrushTheme {
                Row(Modifier.width(120.dp).height(IntrinsicSize.Min)) {
                    Slab("Repeat", {}, Color.Black, Color.White, Modifier.weight(1f).fillMaxHeight(), padding = 8.dp)
                    Slab("Share it", {}, Color.Black, Color.White, Modifier.weight(1f).fillMaxHeight(), padding = 8.dp)
                }
            }
        }
        assertEquals(listOf("Repeat"), linesOf("Repeat"))
        assertEquals(listOf("Share", "it"), linesOf("Share it"))
    }

    @Test
    fun `lines come out alike with no more of them than there were`() = runComposeUiTest {
        val line = "Put me down and shake your hands out"
        setContent {
            Box(Modifier.width(520.dp)) { Text(line, Modifier.evenLines(), style = LARGE) }
        }
        val lines = linesOf(line)
        assertEquals(2, lines.size)
        assertTrue(lines.minOf { it.length } > lines.maxOf { it.length } / 2, "$lines")
    }

    private companion object {
        val LARGE = TextStyle(fontSize = 40.sp, lineHeight = 44.sp)
    }
}
