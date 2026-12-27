@file:OptIn(ExperimentalTestApi::class)

package dev.justinsmith.bellcrush.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import kotlin.test.Test
import kotlin.test.assertEquals

class StartButtonTest {
    private val haptics = RecordingHaptics()
    private var starts = 0
    private var background = Color.Unspecified

    /** Start at the foot of a page of the background colour, with room above it for its ring. */
    private fun DesktopComposeUiTest.setStart() {
        setThemedContent {
            background = BellcrushTheme.palette.background
            WithHaptics(haptics) {
                Box(Modifier.fillMaxSize().background(background)) {
                    StartButton(
                        { starts++ },
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(Spacing.space16),
                    )
                }
            }
        }
    }

    @Test
    fun `Start fires once and confirms under the thumb`() = runUiTest {
        setStart()
        onNodeWithText("Start workout").performClick()
        assertEquals(1, starts)
        assertEquals(listOf(HapticFeedbackType.Confirm), haptics.performed)
    }

    @Test
    fun `Start says how long what it starts takes`() = runUiTest {
        setThemedContent { StartButton(onClick = {}, trailing = "4:00") }
        onNode(hasText("Start workout") and hasText("4:00")).assertIsDisplayed()
    }
}
