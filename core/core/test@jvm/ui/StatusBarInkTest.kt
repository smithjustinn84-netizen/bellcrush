@file:OptIn(ExperimentalTestApi::class)

package dev.justinsmith.bellcrush.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The status bar's icons, by the page under them. */
class StatusBarInkTest {
    @Test
    fun `a page that goes after the next has come leaves the icons as the next one set them`() = runComposeUiTest {
        val ink = StatusBarInk()
        var leaving by mutableStateOf(true)
        var arrived by mutableStateOf(false)
        setContent {
            CompositionLocalProvider(LocalStatusBarInk provides ink) {
                if (leaving) StatusBarOver(Fields.iron)
                if (arrived) StatusBarOver(Fields.done)
            }
        }
        waitForIdle()
        assertEquals(true, ink.light)

        // The page arriving is up before the page leaving has gone.
        arrived = true
        waitForIdle()
        assertEquals(false, ink.light)
        leaving = false
        waitForIdle()
        assertEquals(false, ink.light)

        arrived = false
        waitForIdle()
        assertNull(ink.light)
    }
}
