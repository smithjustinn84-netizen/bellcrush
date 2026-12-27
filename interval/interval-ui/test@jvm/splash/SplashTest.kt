@file:OptIn(ExperimentalTestApi::class)

package dev.justinsmith.bellcrush.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import dev.justinsmith.bellcrush.ui.PhaseColors
import dev.justinsmith.bellcrush.ui.StateRestoration
import dev.justinsmith.bellcrush.ui.Window
import dev.justinsmith.bellcrush.ui.runUiTest
import dev.justinsmith.bellcrush.ui.setThemedContent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SplashTest {
    @Test
    fun `opens on the splash screen's bell alone on ground`() = runUiTest {
        mainClock.autoAdvance = false
        // Unthemed, as App() hosts it.
        setContent { Splash(ready = false, onFinish = {}) }
        val pixels = onRoot().captureToImage().toPixelMap()
        assertEquals(PhaseColors.ground, pixels[2, 2])
        // The belly's middle, at density 1, under the eyes.
        val belly = pixels[Window.Phone.width / 2, Window.Phone.height / 2 + 38]
        assertTrue(belly.luminance() > 0.2f, "$belly")
        assertFalse(pixels.litBesideTheBell(), "Nothing but the bell is there yet")
    }

    @Test
    fun `the app's name comes up under the bell while the app loads`() = runUiTest {
        mainClock.autoAdvance = false
        setContent { Splash(ready = false, onFinish = {}) }
        mainClock.advanceTimeBy(2_000)
        assertTrue(onRoot().captureToImage().toPixelMap().litBesideTheBell())
    }

    /** Whether anything is lit in the lower half clear of the bell on its left, where the name begins. */
    private fun PixelMap.litBesideTheBell(): Boolean =
        (Window.Phone.height / 2 until Window.Phone.height step 4).any { y ->
            (0 until Window.Phone.width / 2 - 90 step 4).any { x -> this[x, y].luminance() > 0.2f }
        }

    @Test
    fun `holds until the app is ready, then opens onto it and finishes`() = runUiTest {
        mainClock.autoAdvance = false
        var ready by mutableStateOf(false)
        var finished = false
        setThemedContent { Splash(ready = ready, onFinish = { finished = true }) }
        mainClock.advanceTimeBy(5_000)
        assertFalse(finished)
        assertEquals(PhaseColors.ground, onRoot().captureToImage().toPixelMap()[2, 2])

        ready = true
        mainClock.advanceTimeBy(1_000)
        assertTrue(finished)
    }

    @Test
    fun `plays through in under two seconds when the app is ready at once`() = runUiTest {
        mainClock.autoAdvance = false
        var finished = false
        setThemedContent { Splash(ready = true, onFinish = { finished = true }) }
        mainClock.advanceTimeBy(2_000)
        assertTrue(finished)
    }

    @Test
    fun `leaves the app showing once played, and doesn't play again after a restore`() = runUiTest {
        mainClock.autoAdvance = false
        val restoration = StateRestoration(this)
        restoration.setContent {
            WithIntro(ready = true) { Box(Modifier.fillMaxSize().background(Color.Red)) }
        }
        assertEquals(PhaseColors.ground, onRoot().captureToImage().toPixelMap()[2, 2])
        mainClock.advanceTimeBy(2_000)
        assertEquals(Color.Red, onRoot().captureToImage().toPixelMap()[2, 2])

        restoration.emulateSaveAndRestore()
        assertEquals(Color.Red, onRoot().captureToImage().toPixelMap()[2, 2])
    }

    private fun assertEquals(expected: Color, actual: Color) =
        assertEquals(expected.copy(alpha = 1f), actual.copy(alpha = 1f), "$actual is not $expected")
}
