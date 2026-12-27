@file:OptIn(ExperimentalTestApi::class)

package dev.justinsmith.lift.session

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import dev.justinsmith.bellcrush.platform.LiveHeartRateState
import dev.justinsmith.bellcrush.ui.Celebration
import dev.justinsmith.bellcrush.ui.Motion
import dev.justinsmith.bellcrush.ui.RecordingHaptics
import dev.justinsmith.bellcrush.ui.WithHaptics
import dev.justinsmith.bellcrush.ui.runUiTest
import dev.justinsmith.bellcrush.ui.setThemedContent
import dev.justinsmith.lift.domain.BuiltInExercise
import dev.justinsmith.lift.domain.CustomExercise
import dev.justinsmith.lift.domain.Equipment
import dev.justinsmith.lift.domain.Focus
import dev.justinsmith.lift.domain.LiftSession
import dev.justinsmith.lift.domain.Measure
import dev.justinsmith.lift.domain.RestState
import dev.justinsmith.lift.domain.SetLog
import kotlinx.coroutines.test.advanceTimeBy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The session screen over fixed state: the rest on its stage, and the next lift's figure on its card. */
class SessionScreenTest {
    private val free = SessionUiState(free = true)

    @Test
    fun `a rest counts down over the set it leads to with Log set at the foot`() = runUiTest {
        val clocks = SessionClocks(elapsed = "1:40", sinceLast = "0:10", rest = RestState(90, 80, 0.11f))
        setThemedContent(dark = true) { SessionScreen(free, { clocks }, SessionActions()) }
        // What is left of the rest says how long it has been.
        onNodeWithText("Since last set").assertDoesNotExist()
        onNodeWithText("Rest").assertIsDisplayed()
        onNodeWithText("Skip").assertIsDisplayed()
        val clock = onNodeWithText("1:20").assertIsDisplayed().getUnclippedBoundsInRoot()
        val next = onNodeWithText("Next set").assertIsDisplayed().getUnclippedBoundsInRoot()
        val lift = onNodeWithText("Two-hand swing").assertIsDisplayed().getUnclippedBoundsInRoot()
        val log = onNodeWithText("Log set").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue(next.top >= clock.bottom && lift.top >= next.top && log.top >= lift.bottom, "clock, set, Log set")
    }

    @Test
    fun `a rest after the day's last set leads to nothing`() = runUiTest {
        val clocks = SessionClocks(elapsed = "1:40", sinceLast = "0:10", rest = RestState(90, 80, 0.11f))
        setThemedContent(dark = true) { SessionScreen(SessionUiState(dayDone = true), { clocks }, SessionActions()) }
        onNodeWithText("1:20").assertIsDisplayed()
        onNodeWithText("Next:", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the last seconds of a rest tick under the thumb`() = runUiTest {
        val haptics = RecordingHaptics()
        var clocks by mutableStateOf(
            SessionClocks(elapsed = "1:40", sinceLast = "0:10", rest = RestState(90, 4, 0.95f)),
        )
        setThemedContent(dark = true) { WithHaptics(haptics) { SessionScreen(free, { clocks }, SessionActions()) } }
        onNodeWithText("0:04").assertIsDisplayed()
        assertTrue(haptics.performed.isEmpty())
        for (left in 3 downTo 1) {
            clocks = SessionClocks(elapsed = "1:40", sinceLast = "0:10", rest = RestState(90, left, 1f - left / 90f))
            waitForIdle()
        }
        onNodeWithText("0:01").assertIsDisplayed()
        assertEquals(List(3) { HapticFeedbackType.SegmentTick }, haptics.performed)
    }

    @Test
    fun `a record set logged while the screen is up lands with two beats and the figure raises the bell`() = runUiTest {
        val haptics = RecordingHaptics()
        val open = LiftSession("s", 0, null, "Swings", emptyList())
        var state by mutableStateOf(free.copy(session = open))
        setThemedContent(dark = true) {
            WithHaptics(haptics) { SessionScreen(state, { SessionClocks() }, SessionActions()) }
        }
        onNodeWithText("Record").assertDoesNotExist()
        onNode(figure("Raising the bell")).assertDoesNotExist()
        mainClock.autoAdvance = false
        val set = SetLog.of(1, BuiltInExercise.TwoHandSwing, 24.0, 10, null, 0)
        state = state.copy(session = open.copy(sets = listOf(set)), recordSetIds = setOf(1), latestRecord = set)
        mainClock.advanceTimeBy(Motion.ENTER_MILLIS + Motion.RECORD_BEAT_GAP_MILLIS + Motion.CONTENT_MILLIS)
        onNodeWithText("Record").assertExists()
        assertEquals(listOf(HapticFeedbackType.LongPress, HapticFeedbackType.Confirm), haptics.performed)
        // The figure is still up with the bell: its gesture outlasts the tag's landing.
        onNode(figure("Raising the bell")).assertExists()
        mainClock.advanceTimeBy(Celebration.MILLIS.toLong())
        onNode(figure("Raising the bell")).assertDoesNotExist()
    }

    @Test
    fun `a record standing as the screen opens is tagged without a beat`() = runUiTest {
        val haptics = RecordingHaptics()
        val set = SetLog.of(1, BuiltInExercise.TwoHandSwing, 24.0, 10, null, 0)
        val state = free.copy(
            session = LiftSession("s", 0, null, "Swings", listOf(set)),
            recordSetIds = setOf(1),
            latestRecord = set,
        )
        setThemedContent(dark = true) {
            WithHaptics(haptics) { SessionScreen(state, { SessionClocks() }, SessionActions()) }
        }
        mainClock.advanceTimeBy(Motion.ENTER_MILLIS + Motion.RECORD_BEAT_GAP_MILLIS)
        onNodeWithText("Record").assertExists()
        assertTrue(haptics.performed.isEmpty(), "beat ${haptics.performed}")
        onNode(figure("Raising the bell")).assertDoesNotExist()
    }

    private fun figure(doing: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, doing)

    @Test
    fun `with no rest running its words are gone`() = runUiTest {
        val clocks = SessionClocks(elapsed = "1:40", sinceLast = "0:10")
        setThemedContent(dark = true) { SessionScreen(free, { clocks }, SessionActions()) }
        onNodeWithText("Since last set").assertIsDisplayed()
        onNodeWithText("Rest").assertDoesNotExist()
    }

    @Test
    fun `beside a heart rate every number of the session stays`() = runUiTest {
        val beating = LiveHeartRateState.Reading(124)
        val clocks = SessionClocks(elapsed = "1:40", sinceLast = "0:10", liveHeartRate = beating)
        setThemedContent(dark = true) { SessionScreen(free, { clocks }, SessionActions()) }
        onNodeWithText("Time").assertIsDisplayed()
        onNodeWithText("Since last set").assertIsDisplayed()
        onNodeWithText("Moved").assertIsDisplayed()
    }

    @Test
    fun `the Next set card shows a figure doing a built-in lift and none for one of the user's own`() = runUiTest {
        setThemedContent(dark = true) { SessionScreen(free, { SessionClocks() }, SessionActions()) }
        onNodeWithContentDescription("A figure doing Two-hand swing").assertIsDisplayed()
    }

    @Test
    fun `an exercise of the user's own has no figure on the card`() = runUiTest {
        val plank = CustomExercise("e1", "Copenhagen plank", Equipment.Bodyweight, Measure.Time, true, Focus.Core)
        val state = free.copy(draft = SetDraft(exercise = plank))
        setThemedContent(dark = true) { SessionScreen(state, { SessionClocks() }, SessionActions()) }
        onNodeWithText("Copenhagen plank").assertIsDisplayed()
        onNodeWithContentDescription("A figure doing", substring = true).assertDoesNotExist()
    }

    @Test
    fun `with the system's text at twice the size no word on the session breaks inside itself`() = runUiTest {
        val state = free.copy(
            draft = SetDraft(exercise = BuiltInExercise.TwoHandSwing, bellKg = 24.0),
            ownsBells = true,
            bells = listOf(16.0, 24.0),
        )
        val clocks = SessionClocks(elapsed = "14:32", sinceLast = "0:38")
        setThemedContent(dark = true) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                SessionScreen(state, { clocks }, SessionActions())
            }
        }
        // "Finis / h", "Two-ha / nd swing" and "Since" cut from "Since last set" were each a word squeezed narrower
        // than itself.
        listOf("Finish", "Two-hand swing", "Since last set", "How to", "Change").forEach { words ->
            val layout = textLayout(words)
            val shown = layout.getLineEnd(layout.lineCount - 1, visibleEnd = true)
            assertEquals(words.length, shown, "\"$words\" is shown whole, not cut after ${words.take(shown)}")
            for (line in 0 until layout.lineCount - 1) {
                val end = layout.getLineEnd(line)
                assertTrue(words[end - 1] == ' ' || words[end] == ' ', "\"$words\" breaks between words")
            }
        }
    }

    @Test
    fun `with the system's text at twice the size the set a rest leads to is in view under it`() = runUiTest {
        val state = free.copy(
            draft = SetDraft(exercise = BuiltInExercise.GobletSquat, bellKg = 24.0),
            ownsBells = true,
            bells = listOf(16.0, 24.0),
        )
        val clocks = SessionClocks(elapsed = "14:32", sinceLast = "0:38", rest = RestState(90, 52, 0.42f))
        setThemedContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                SessionScreen(state, { clocks }, SessionActions())
            }
        }
        onNodeWithText("0:52").assertIsDisplayed()
        val rest = onNodeWithText("Skip").assertIsDisplayed().getUnclippedBoundsInRoot().bottom
        val lift = onNodeWithText("Goblet squat").assertIsDisplayed().getUnclippedBoundsInRoot()
        val foot = onNodeWithText("Log set").getUnclippedBoundsInRoot().top
        assertTrue(lift.top >= rest && lift.bottom <= foot, "under the rest's $rest and over $foot: $lift")
    }

    private fun DesktopComposeUiTest.textLayout(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        onNodeWithText(text).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        return results.single()
    }
}
