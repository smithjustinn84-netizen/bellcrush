@file:OptIn(ExperimentalTestApi::class)

package dev.justinsmith.bellcrush.trends

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import dev.justinsmith.bellcrush.history.WentCounts
import dev.justinsmith.bellcrush.model.Partner
import dev.justinsmith.bellcrush.model.Position
import dev.justinsmith.bellcrush.timer.WeightUnit
import dev.justinsmith.bellcrush.ui.runUiTest
import dev.justinsmith.bellcrush.ui.setThemedContent
import dev.justinsmith.lift.domain.BuiltInExercise
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.PersonalRecord
import dev.justinsmith.lift.domain.TestId
import kotlinx.coroutines.flow.map
import kotlin.test.Test
import kotlin.test.assertEquals

private val weeks = (0 until TREND_WEEKS).map { i ->
    val current = i == TREND_WEEKS - 1
    TrendWeek(weekStart = i * 7L, minutes = if (current) 30 else 60, lifted = 0.0, heartLoad = 0, current = current)
}

private val record = PersonalRecord.Weighted(
    BuiltInExercise.Snatch,
    heaviestKg = 24.0,
    repsAtHeaviest = 12,
    mostReps = 12,
    mostRepsKg = 24.0,
)

private val full = TrendsUiState(
    trends = Trends(
        weeks = weeks,
        recovery = listOf(RecoveryPoint(1, 22), RecoveryPoint(2, 27)),
        records = listOf(RecordMoment(3, "s", record)),
        recordsInWeeks = 1,
        tests = listOf(TestTrend(TestId.SnatchTest, Load.Bell(24.0), listOf(80, 100))),
    ),
    unit = WeightUnit.Kg,
    dates = weeks.indices.map { "Week $it" },
    records = listOf(RecordLine("Nov 19", RecordMoment(3, "s", record))),
    loading = false,
)

class TrendsScreenTest {
    @Test
    fun `nothing logged says how the page fills in`() = runUiTest {
        setThemedContent {
            TrendsScreen(TrendsUiState(Trends(weeks = weeks.map { it.copy(minutes = 0) }), loading = false), {})
        }
        onNodeWithText("Trends are drawn from what you log. Train for a week or two and they fill in.").assertExists()
        onNodeWithContentDescription("Time a week over", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the board says how the week stands and what has nothing to draw is left out`() = runUiTest {
        setThemedContent { TrendsScreen(full, {}) }
        onNode(hasText("30 min") and hasText("this week so far") and hasText("usual week 1h 0m")).assertExists()
        onNodeWithContentDescription("Time a week over", substring = true).assertExists()
        // Time alone was logged, so there is nothing to switch to.
        onNodeWithText("Weight").assertDoesNotExist()
        onNodeWithText("Heart").assertDoesNotExist()
        onNodeWithText("22 → 27 bpm").assertExists()
        onNodeWithText("1 record in 12 weeks").assertExists()
        onNodeWithText("Heaviest 24 kg × 12").assertExists()
        onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Snatch test"))
        onNodeWithText("80 reps → 100 reps").assertExists()
    }

    @Test
    fun `the weight lifted is split by bell and a tap on a bar picks its week`() = runUiTest {
        val lifted = weeks.map { week ->
            val bells = if (week.current) {
                listOf(
                    BellMoved(24.0, 500.0),
                )
            } else {
                listOf(BellMoved(16.0, 400.0), BellMoved(24.0, 600.0))
            }
            week.copy(lifted = bells.sumOf { it.lifted }, moved = bells)
        }
        setThemedContent { TrendsScreen(full.copy(trends = full.trends.copy(weeks = lifted)), {}) }
        onNodeWithText("Weight").performClick()
        onNode(hasText("24 kg") and hasText("500 kg")).assertExists()
        onNodeWithText("16 kg").assertDoesNotExist()

        onNodeWithContentDescription("Lifted a week over", substring = true).performTouchInput { click(centerLeft) }
        onNodeWithText("week of Week 0").assertExists()
        onNode(hasText("16 kg") and hasText("400 kg")).assertExists()
    }

    @Test
    fun `rounds a week show from the first class and the tags once one is tagged`() = runUiTest {
        // Six past weeks of 3 and five of 2: a usual of 2.5 and a bit, said as 3.
        val rounds = weeks.mapIndexed { i, week -> week.copy(rounds = if (week.current) 4 else 2 + (i + 1) % 2) }
        var state by mutableStateOf(full.copy(trends = full.trends.copy(weeks = rounds)))
        setThemedContent { TrendsScreen(state, {}) }
        onNodeWithText("Rounds").performClick()
        onNodeWithContentDescription("Rounds a week over", substring = true).assertExists()
        onNode(hasText("4") and hasText("usual week 3")).assertExists()
        onNodeWithText("Against better").assertDoesNotExist()
        onNodeWithText("Stuck most in").assertDoesNotExist()

        state = state.copy(
            trends = state.trends.copy(
                partners = listOf(PartnerRounds(Partner.Better, 3, WentCounts(well = 1, rough = 2))),
                stuck = listOf(StuckRounds(Position.HalfGuard, 3), StuckRounds(Position.ClosedGuard, 1)),
            ),
        )
        onNodeWithText("Against better").assertExists()
        onNodeWithText("3 rounds · 1 went well · 2 went rough").assertExists()
        onNodeWithText("Half guard × 3 · Closed guard × 1").assertExists()
    }

    @Test
    fun `beside the log it closes rather than going back`() = runUiTest {
        val events = mutableListOf<String>()
        setThemedContent { TrendsScreen(full, { events += "back" }, inPane = true) }
        onNodeWithContentDescription("Back").assertDoesNotExist()
        onNodeWithContentDescription("Close trends").performClick()
        assertEquals(listOf("back"), events)
    }
}
