@file:OptIn(ExperimentalTestApi::class)

package dev.justinsmith.bellcrush.today

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.justinsmith.bellcrush.fakes.hiitPreset
import dev.justinsmith.bellcrush.fakes.tabataPreset
import dev.justinsmith.bellcrush.history.DayCell
import dev.justinsmith.bellcrush.history.DayState
import dev.justinsmith.bellcrush.history.HistoryDay
import dev.justinsmith.bellcrush.history.Streak
import dev.justinsmith.bellcrush.history.UpNextItem
import dev.justinsmith.bellcrush.history.WeekGoal
import dev.justinsmith.bellcrush.model.Sport
import dev.justinsmith.bellcrush.timer.IntervalConfig
import dev.justinsmith.bellcrush.timer.SparringSetup
import dev.justinsmith.bellcrush.timer.builtInPresets
import dev.justinsmith.bellcrush.timer.flowBefore
import dev.justinsmith.bellcrush.timer.formatClock
import dev.justinsmith.bellcrush.ui.Motion
import dev.justinsmith.bellcrush.ui.Window
import dev.justinsmith.bellcrush.ui.runUiTest
import dev.justinsmith.bellcrush.ui.scrollToText
import dev.justinsmith.bellcrush.ui.setThemedContent
import dev.justinsmith.bellcrush.ui.waitForText
import dev.justinsmith.lift.domain.ProgramId
import dev.justinsmith.lift.domain.ProgramKey
import dev.justinsmith.lift.domain.ReadinessReason
import dev.justinsmith.lift.domain.program
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.advanceTimeBy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val THURSDAY = 20_741L

/** Monday to Sunday with nothing done or planned, Thursday being today. */
private val restWeek = List(7) { i ->
    DayCell(THURSDAY - 3 + i, weekday = i + 1, dayOfMonth = 12 + i, DayState.Rest, seconds = 0, today = i == 3)
}

private val empty = HomeUiState(week = restWeek, picks = builtInPresets.fitting(10, IntervalConfig()))

private fun option(text: String): SemanticsMatcher = hasText(text) and isSelectable()

class HomeScreenTest {
    @Test
    fun `nothing planned leads to set up first then to the plan and to the programs`() = runUiTest {
        val calls = mutableListOf<String>()
        setThemedContent {
            HomeScreen(
                empty,
                HomeActions(
                    onPlan = { calls += "plan" },
                    onPrograms = { calls += "programs" },
                    onSetup = { calls += "set up" },
                ),
            )
        }

        onNode(hasContentDescription("Thursday") and isHeading()).assertIsDisplayed()
        onNodeWithText("Nothing planned").assertIsDisplayed()
        onNodeWithText("Set up your week").performClick()
        onNodeWithText("Plan your week").performClick()
        onNodeWithText("Follow a program").performClick()
        assertEquals(listOf("set up", "plan", "programs"), calls)
    }

    @Test
    fun `with the plan done it says so and leads to the plan rather than offering a first one`() = runUiTest {
        var plans = 0
        setThemedContent { HomeScreen(empty.copy(hasPlans = true), HomeActions(onPlan = { plans++ })) }

        onNodeWithText("Nothing more due").assertIsDisplayed()
        onNodeWithText("Nothing planned").assertDoesNotExist()
        onNodeWithText("Set up your week").assertDoesNotExist()
        onNodeWithText("Plan your week").assertDoesNotExist()
        onNodeWithText("Edit plan").performClick()
        assertEquals(1, plans)
    }

    @Test
    fun `the week says how it stands against the goal and leads to one while there is none`() = runUiTest {
        var opened = 0
        var state by mutableStateOf(empty.copy(weekGoal = WeekGoal(count = 2)))
        setThemedContent { HomeScreen(state, HomeActions(onPlan = { opened++ })) }

        onNodeWithText("2 days trained").assertIsDisplayed()
        onNodeWithText("Set a weekly goal").performClick()
        assertEquals(1, opened)

        state = empty.copy(weekGoal = WeekGoal(count = 3, goal = 3, streak = Streak(current = 2, best = 2)))
        onNodeWithText("Goal met").assertIsDisplayed()
        onNodeWithText("2-week streak").assertIsDisplayed()
        onNodeWithText("Set a weekly goal").assertDoesNotExist()
    }

    @Test
    fun `a day turning done draws its mark on and reads done throughout`() = runUiTest {
        var week by mutableStateOf(restWeek)
        setThemedContent { HomeScreen(empty.copy(week = week), HomeActions()) }
        onNodeWithContentDescription("Monday, no workout").assertIsDisplayed()
        week = restWeek.mapIndexed { i, day -> if (i == 0) day.copy(state = DayState.Done, seconds = 480) else day }
        onNodeWithContentDescription("Monday, done").assertIsDisplayed()
        mainClock.advanceTimeBy(Motion.ENTER_MILLIS + Motion.STATE_MILLIS.toLong())
        onNodeWithContentDescription("Monday, done").assertIsDisplayed()
    }

    @Test
    fun `each day of the week is a dot read by its state that opens the log`() = runUiTest {
        val opened = mutableListOf<Long?>()
        val week = restWeek.mapIndexed { i, day ->
            when (i) {
                0 -> day.copy(state = DayState.Done, seconds = 480, mobilitySeconds = 480)
                1 -> day.copy(state = DayState.Missed)
                3 -> day.copy(state = DayState.Done, seconds = 0, sport = Sport.Bjj, sportLogged = true)
                5 -> day.copy(state = DayState.Planned)
                else -> day
            }
        }
        setThemedContent { HomeScreen(empty.copy(week = week), HomeActions(onOpenHistory = { opened += it })) }

        onNodeWithContentDescription("Monday, done").assertIsDisplayed()
        onNodeWithContentDescription("Tuesday, missed").assertIsDisplayed()
        onNodeWithContentDescription("Today, done, BJJ logged").performClick()
        onNodeWithContentDescription("Saturday, planned").assertIsDisplayed()
        onNodeWithText("BJJ", useUnmergedTree = true).assertExists()
        assertEquals(listOf<Long?>(THURSDAY), opened)
    }

    @Test
    fun `a planned workout is up next under start with the one thing after it`() = runUiTest {
        val started = mutableListOf<String>()
        val state = empty.copy(
            weekGoal = WeekGoal(count = 1, goal = 3),
            upNext = listOf(
                UpNextItem.Planned(1, THURSDAY, HistoryDay.Today, hiitPreset.name, hiitPreset.config),
                UpNextItem.Planned(2, THURSDAY + 1, HistoryDay.Tomorrow, tabataPreset.name, tabataPreset.config),
                UpNextItem.Planned(3, THURSDAY + 2, HistoryDay.On("Sat"), hiitPreset.name, hiitPreset.config),
            ),
        )
        setThemedContent { HomeScreen(state, HomeActions(onStart = { name, _ -> started += name })) }

        // The step to do now by its name, as its poster's title.
        onNode(hasText(hiitPreset.name) and isHeading()).assertIsDisplayed()
        onNodeWithText("1 of 3 done").assertIsDisplayed()
        onNodeWithText("Then tomorrow · Tabata").assertIsDisplayed()
        // The Start says how long the workout runs.
        onNode(hasText("Start") and hasText(formatClock(hiitPreset.config.totalSeconds))).assertIsDisplayed()
        onNodeWithText("Start").performClick()
        assertEquals(listOf("HIIT 30/30"), started)
    }

    @Test
    fun `a planned workout leading the day can be put off with Not today and a class cannot`() = runUiTest {
        val moved = mutableListOf<Long>()
        var state by mutableStateOf(
            empty.copy(
                upNext = listOf(UpNextItem.Planned(7, THURSDAY, HistoryDay.Today, hiitPreset.name, hiitPreset.config)),
            ),
        )
        setThemedContent { HomeScreen(state, HomeActions(onNotToday = { moved += it })) }

        onNodeWithText("Not today").performClick()
        assertEquals(listOf(7L), moved)

        state =
            empty.copy(upNext = listOf(UpNextItem.SportDay(1, THURSDAY, HistoryDay.Today, Sport.Bjj)), hasPlans = true)
        onNodeWithText("Not today").assertDoesNotExist()
    }

    @Test
    fun `a class today is named under its day and leads up next to be logged`() = runUiTest {
        val logged = mutableListOf<String>()
        val state = empty.copy(
            week = restWeek.map { if (it.today) it.copy(sport = Sport.Bjj) else it },
            upNext = listOf(UpNextItem.SportDay(1, THURSDAY, HistoryDay.Today, Sport.Bjj)),
            hasPlans = true,
        )
        setThemedContent { HomeScreen(state, HomeActions(onLogSport = { sport, text -> logged += "$sport: $text" })) }

        onNodeWithContentDescription("Today, BJJ planned").assertExists()
        onNodeWithText("BJJ", useUnmergedTree = true).assertExists()
        onNodeWithText("BJJ class").assertIsDisplayed()
        onNodeWithText("Counts toward your week").assertIsDisplayed()
        onNodeWithText("Start").assertDoesNotExist()
        onNode(hasContentDescription("Thursday") and isHeading()).assertIsDisplayed()
        onNodeWithText("BJJ today. I'll sit this one out.").assertIsDisplayed()
        onNodeWithText("Log it").performClick()
        assertEquals(listOf("Bjj: BJJ class logged"), logged)
    }

    @Test
    fun `a BJJ day offers the sparring timer and its sheet starts the rounds as set`() = runUiTest {
        val started = mutableListOf<SparringSetup>()
        val state = empty.copy(
            upNext = listOf(UpNextItem.SportDay(1, THURSDAY, HistoryDay.Today, Sport.Bjj)),
            hasPlans = true,
        )
        setThemedContent { HomeScreen(state, HomeActions(onStartSparring = { started += it })) }

        onNodeWithText("Sparring timer").assertIsDisplayed()
        onNodeWithText("Set rounds").performClick()
        waitForText("Start sparring")
        onNodeWithContentDescription("More: Rounds").performClick()
        onNodeWithContentDescription("Less: Rest").performClick()
        onNodeWithText("Start sparring").performClick()
        assertEquals(listOf(SparringSetup(roundSeconds = 300, restSeconds = 30, rounds = 6)), started)
    }

    @Test
    fun `the sparring timer stays once the class is logged and no other sport's day has it`() = runUiTest {
        var state by mutableStateOf(empty.copy(done = listOf(DoneStep.SportLogged(Sport.Bjj)), hasPlans = true))
        setThemedContent { HomeScreen(state, HomeActions()) }
        onNodeWithText("Sparring timer").assertIsDisplayed()

        state = empty.copy(
            upNext = listOf(UpNextItem.SportDay(1, THURSDAY, HistoryDay.Today, Sport.Climbing)),
            hasPlans = true,
        )
        onNodeWithText("Sparring timer").assertDoesNotExist()
    }

    @Test
    fun `a class to come is named up next with nothing to log yet`() = runUiTest {
        val state = empty.copy(
            upNext = listOf(UpNextItem.SportDay(1, THURSDAY + 1, HistoryDay.Tomorrow, Sport.Custom("Judo"))),
            hasPlans = true,
        )
        setThemedContent { HomeScreen(state, HomeActions()) }

        onNodeWithText("Up next · Tomorrow").assertIsDisplayed()
        onNodeWithText("Judo").assertIsDisplayed()
        onNodeWithText("Log it").assertDoesNotExist()
    }

    @Test
    fun `on a class day the program's day leads for spare time with the class to log beside it`() = runUiTest {
        val started = mutableListOf<ProgramKey?>()
        val day = program(ProgramId.PressLadders).day(3)
        val state = empty.copy(
            upNext = listOf(
                UpNextItem.Lift(THURSDAY, HistoryDay.Today, day, minutes = 35),
                UpNextItem.SportDay(1, THURSDAY, HistoryDay.Today, Sport.Climbing),
            ),
            hasPlans = true,
        )
        setThemedContent { HomeScreen(state, HomeActions(onStartLift = { started += it })) }

        // The app runs the program's day and only logs the class, so the day leads, said to be for spare time.
        onNode(hasText("Press ladders 1-2-3") and isHeading()).assertIsDisplayed()
        onNodeWithText("If there is time").assertIsDisplayed()
        onNodeWithText("Start day 3").performClick()
        // The class stands under it.
        scrollToText("Log it")
        onNodeWithText("Climbing").assertExists()
        onNodeWithText("Counts toward your week").assertExists()
        assertEquals(listOf<ProgramKey?>(day.program.key), started)
    }

    @Test
    fun `a workout planned on a class day leads and the class is the step after it`() = runUiTest {
        val events = mutableListOf<String>()
        val state = empty.copy(
            upNext = listOf(
                UpNextItem.Planned(1, THURSDAY, HistoryDay.Today, hiitPreset.name, hiitPreset.config),
                UpNextItem.SportDay(2, THURSDAY, HistoryDay.Today, Sport.Bjj),
            ),
            hasPlans = true,
        )
        setThemedContent {
            HomeScreen(
                state,
                HomeActions(
                    onStart = { name, _ -> events += "start $name" },
                    onLogSport = { _, text -> events += text },
                ),
            )
        }

        onNodeWithText("Counts toward your week").assertIsDisplayed()
        onNodeWithText("If there is time").assertDoesNotExist()
        onNodeWithText("Log it").performClick()
        onNodeWithText("Start").performClick()
        assertEquals(listOf("BJJ class logged", "start HIIT 30/30"), events)
    }

    @Test
    fun `a program day starts by its number and a session in progress resumes`() = runUiTest {
        val started = mutableListOf<ProgramKey?>()
        val day = program(ProgramId.PressLadders).day(3)
        var state = empty.copy(upNext = listOf(UpNextItem.Lift(THURSDAY, HistoryDay.Today, day, minutes = 35)))
        setThemedContent { HomeScreen(state, HomeActions(onStartLift = { started += it })) }
        // About how long it takes is on its Start, and the line under the name leads with the day.
        onNode(hasText("Start day 3") and hasText("~35 min")).assertExists()
        onNodeWithText("Day 3 of", substring = true).assertExists()
        onNodeWithText("about 35 min", substring = true).assertDoesNotExist()
        onNodeWithText("Start day 3").performClick()
        assertEquals(listOf<ProgramKey?>(day.program.key), started)

        state = empty.copy(upNext = listOf(UpNextItem.Lift(THURSDAY, HistoryDay.Today, day, resume = true)))
        setThemedContent { HomeScreen(state, HomeActions(onStartLift = { started += it })) }
        onNodeWithText("Resume session").performClick()
        // Resuming names no program: Lift picks up the session it has.
        assertEquals(listOf<ProgramKey?>(day.program.key, null), started)
    }

    @Test
    fun `a session planned with no program followed starts a free one`() = runUiTest {
        val started = mutableListOf<ProgramKey?>()
        val state = empty.copy(upNext = listOf(UpNextItem.Lift(THURSDAY, HistoryDay.Today, programDay = null)))
        setThemedContent { HomeScreen(state, HomeActions(onStartLift = { started += it })) }

        onNodeWithText("Strength session").assertIsDisplayed()
        onNodeWithText("Start session").performClick()
        assertEquals(listOf<ProgramKey?>(null), started)
    }

    @Test
    fun `the minutes picked are handed on and a pick opens a look at it that starts it`() = runUiTest {
        val minutes = mutableListOf<Int>()
        val started = mutableListOf<String>()
        setThemedContent {
            HomeScreen(
                empty,
                HomeActions(onMinutes = { minutes += it }, onStartPick = { started += it.name }),
            )
        }

        onNode(option("10 min")).assertIsSelected()
        onNode(option("20 min")).performClick()
        onNodeWithText("HIIT 30/30").assertIsDisplayed()
        // Each row says its kind before its shape, and a flow's its moves.
        onNodeWithText("Conditioning · 30s on · 30s off", substring = true).assertIsDisplayed()
        onNodeWithText("Mobility · ", substring = true).assertExists()
        // Under the card's three ways to a plan, the third pick is below a phone's first screen.
        onNodeWithText("Hangboard").performScrollTo().performClick()
        // The look's own caption, under the rows' kinds.
        onAllNodesWithText("Conditioning · ", substring = true).onLast().assertExists()
        onNodeWithText("Plan for later").assertExists()
        onNodeWithText("Start").performClick()
        assertEquals(listOf(20), minutes)
        waitUntil { started.isNotEmpty() }
        assertEquals(listOf("Hangboard"), started)
    }

    @Test
    fun `with no preset that short the way leads to the timer`() = runUiTest {
        var opened = 0
        setThemedContent { HomeScreen(empty.copy(picks = emptyList()), HomeActions(onOpenTimer = { opened++ })) }

        onNodeWithText("Nothing that short yet").performClick()
        assertEquals(1, opened)
    }

    @Test
    fun `what is done today is ticked above the step still to do`() = runUiTest {
        val logged = mutableListOf<String>()
        val flow = flowBefore(Sport.Bjj)
        val state = empty.copy(
            upNext = listOf(UpNextItem.SportDay(1, THURSDAY, HistoryDay.Today, Sport.Bjj)),
            done = listOf(DoneStep.Workout(flow.name, flow.config, elapsedSeconds = 540)),
            hasPlans = true,
        )
        setThemedContent { HomeScreen(state, HomeActions(onLogSport = { _, text -> logged += text })) }

        onNodeWithText("Log it").performClick()
        scrollToText("Before rolling")
        onNodeWithText("9 min").assertExists()
        onNode(hasStateDescription("Done")).assertExists()
        assertEquals(listOf("BJJ class logged"), logged)
    }

    @Test
    fun `with today's steps done it says so and what comes after waits behind a quiet button`() = runUiTest {
        val started = mutableListOf<String>()
        val state = empty.copy(
            weekGoal = WeekGoal(count = 3, goal = 3),
            upNext = listOf(
                UpNextItem.Planned(1, THURSDAY + 1, HistoryDay.Tomorrow, tabataPreset.name, tabataPreset.config),
                UpNextItem.Planned(2, THURSDAY + 2, HistoryDay.On("Sat"), hiitPreset.name, hiitPreset.config),
            ),
            done = listOf(DoneStep.Session("Press ladders", 1_200), DoneStep.SportLogged(Sport.Bjj)),
            hasPlans = true,
        )
        setThemedContent { HomeScreen(state, HomeActions(onStart = { name, _ -> started += name })) }

        onNodeWithText("That's the week's goal too. I'm off to sleep.").assertIsDisplayed()
        onNode(hasText("Done for today") and isHeading()).assertIsDisplayed()
        scrollToText("Press ladders")
        onNodeWithText("Counts toward your week", substring = true).assertExists()
        // Tomorrow's is named, with no raised Start: only a quiet way to do it today.
        scrollToText("Then Sat · HIIT 30/30")
        onNodeWithText("Up next · Tomorrow").assertExists()
        onNodeWithText("Start").assertDoesNotExist()
        onNodeWithText("Do it today").performClick()
        assertEquals(listOf("Tabata"), started)
    }

    @Test
    fun `a day done with nothing more due says so over what was done`() = runUiTest {
        val state = empty.copy(done = listOf(DoneStep.Session("Press ladders", 4_000)), hasPlans = true)
        var plans = 0
        setThemedContent { HomeScreen(state, HomeActions(onPlan = { plans++ })) }

        // 66:40 in whole minutes, counted as the Log counts them.
        onNodeWithText("66 min").assertExists()
        // The poster says it, and what was done stands right under it.
        val ticked = onNodeWithText("Press ladders").fetchSemanticsNode().boundsInRoot
        val due = onNodeWithText("Done for today").fetchSemanticsNode().boundsInRoot
        assertTrue(due.bottom < ticked.top)
        onNodeWithText("Nothing more due").assertDoesNotExist()
        // With nothing coming after it, the way to the plan is on it.
        onNodeWithText("Edit plan").performClick()
        assertEquals(1, plans)
    }

    @Test
    fun `a first workout done with no plan still shows the ways to make one`() = runUiTest {
        val calls = mutableListOf<String>()
        setThemedContent {
            HomeScreen(
                empty.copy(done = listOf(DoneStep.Session("Press ladders", 1_200))),
                HomeActions(
                    onSetup = { calls += "set up" },
                    onPlan = { calls += "plan" },
                    onPrograms = { calls += "programs" },
                ),
            )
        }
        onNodeWithText("Done for today").assertIsDisplayed()
        onNodeWithText("Set up your week").performClick()
        onNodeWithText("Plan your week").performClick()
        onNodeWithText("Follow a program").performClick()
        assertEquals(listOf("set up", "plan", "programs"), calls)
    }

    @Test
    fun `the first week's workout points at a start above only when today has one`() = runUiTest {
        val week = FirstWeek(
            listOf(
                FirstWeekStep(FirstWeekStep.Kind.Build, done = true),
                FirstWeekStep(FirstWeekStep.Kind.Workout, done = false),
            ),
        )
        val tomorrow = UpNextItem.Planned(1, THURSDAY + 1, HistoryDay.Tomorrow, tabataPreset.name, tabataPreset.config)
        val today = UpNextItem.Planned(2, THURSDAY, HistoryDay.Today, hiitPreset.name, hiitPreset.config)
        var state by mutableStateOf(empty.copy(upNext = listOf(tomorrow), hasPlans = true, firstWeek = week))
        setThemedContent { HomeScreen(state, HomeActions()) }

        // Tomorrow's leads with no raised Start: the first workout is picked by time.
        onNodeWithText("Pick by time, below").performScrollTo().assertIsDisplayed()
        onNodeWithText("Start, above").assertDoesNotExist()

        state = state.copy(upNext = listOf(today, tomorrow))
        onNodeWithText("Start, above").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `once the class is logged the program's day waits for spare time and the day is done`() = runUiTest {
        val started = mutableListOf<ProgramKey?>()
        val day = program(ProgramId.PressLadders).day(3)
        val state = empty.copy(
            upNext = listOf(UpNextItem.Lift(THURSDAY, HistoryDay.Today, day, minutes = 35)),
            done = listOf(DoneStep.SportLogged(Sport.Bjj)),
            hasPlans = true,
        )
        setThemedContent { HomeScreen(state, HomeActions(onStartLift = { started += it })) }

        onNode(hasText("Done for today") and isHeading()).assertIsDisplayed()
        onNodeWithText("If there is time").assertIsDisplayed()
        onNodeWithText("Start day 3").assertDoesNotExist()
        onNodeWithText("Do it now").performClick()
        assertEquals(listOf<ProgramKey?>(day.program.key), started)
    }

    @Test
    fun `a day with nothing planned is a rest day with a flow to do and tomorrow's standing back`() = runUiTest {
        val started = mutableListOf<String>()
        val state = empty.copy(
            upNext = listOf(
                UpNextItem.Planned(1, THURSDAY + 1, HistoryDay.Tomorrow, tabataPreset.name, tabataPreset.config),
            ),
            hasPlans = true,
        )
        setThemedContent { HomeScreen(state, HomeActions(onStart = { name, _ -> started += name })) }

        onNodeWithText("Rest is part of the week. I'm taking mine.").assertIsDisplayed()
        onNode(hasText("Nothing due until tomorrow") and isHeading()).assertIsDisplayed()
        onNodeWithText("If moving feels good").assertIsDisplayed()
        onNodeWithText("Up next · Tomorrow").assertIsDisplayed()
        onNodeWithText("Start").performClick()
        onNodeWithText("Do it today").performClick()
        assertEquals(listOf("Daily five", "Tabata"), started)
    }

    @Test
    fun `a taxed day says why and starts the program's day easier unless switched off`() = runUiTest {
        val started = mutableListOf<String>()
        val day = program(ProgramId.PressLadders).day(3)
        val state = empty.copy(
            upNext = listOf(UpNextItem.Lift(THURSDAY, HistoryDay.Today, day, minutes = 35)),
            hasPlans = true,
            taxed = ReadinessReason.Mat,
            easier = true,
        )
        setThemedContent {
            HomeScreen(
                state,
                HomeActions(onStartLift = { started += "as planned" }, onStartLiftEasier = { started += "easier" }),
            )
        }

        onNodeWithText("Class has used your grip too. Easier today.").assertIsDisplayed()
        onNodeWithText("Start day 3, easier").performClick()
        onNodeWithText("Easier today").performClick()
        onNodeWithText("Start day 3").performClick()
        assertEquals(listOf("easier", "as planned"), started)
    }

    @Test
    fun `a taxed day with nothing to ease says why and starts the day as it is`() = runUiTest {
        val day = program(ProgramId.PressLadders).day(3)
        val state = empty.copy(
            upNext = listOf(UpNextItem.Lift(THURSDAY, HistoryDay.Today, day, minutes = 35)),
            hasPlans = true,
            taxed = ReadinessReason.HardSession,
        )
        setThemedContent { HomeScreen(state, HomeActions()) }

        onNodeWithText("Last session was hard. Take me easier today.").assertIsDisplayed()
        onNodeWithText("Easier today").assertDoesNotExist()
        onNodeWithText("Start day 3").assertIsDisplayed()
    }

    @Test
    fun `a day taxed by a very hard workout says the workout was`() = runUiTest {
        val day = program(ProgramId.PressLadders).day(3)
        val state = empty.copy(
            upNext = listOf(UpNextItem.Lift(THURSDAY, HistoryDay.Today, day, minutes = 35)),
            hasPlans = true,
            taxed = ReadinessReason.HardConditioning,
        )
        setThemedContent { HomeScreen(state, HomeActions()) }

        onNodeWithText("That last workout was hard. Go easier today.").assertIsDisplayed()
    }

    @Test
    fun `on a day with its plan the picks fold to a row that opens them`() = runUiTest {
        val state = empty.copy(
            minutes = 20,
            upNext = listOf(UpNextItem.Planned(1, THURSDAY, HistoryDay.Today, hiitPreset.name, hiitPreset.config)),
            hasPlans = true,
        )
        setThemedContent { HomeScreen(state, HomeActions()) }

        onNodeWithText("Or pick by time").assertDoesNotExist()
        onNodeWithText("Pick by time · 20 min").assertIsDisplayed()
        onNodeWithText("Something else").performScrollTo().performClick()
        onNodeWithText("Or pick by time").assertExists()
        onNode(option("20 min")).assertExists()
    }

    @Test
    fun `nothing is drawn under the title until the first state is built`() = runUiTest {
        setThemedContent { HomeScreen(HomeUiState.Loading, HomeActions()) }

        onNode(hasText("Today") and isHeading()).assertIsDisplayed()
        onNodeWithText("Nothing planned").assertDoesNotExist()
        onNodeWithText("Or pick by time").assertDoesNotExist()
    }

    @Test
    fun `a tablet sets the cards side by side with every one in view`() = runUiTest(Window.Tablet) {
        setThemedContent { HomeScreen(empty, HomeActions()) }

        onNodeWithText("This week").assertIsDisplayed()
        onNodeWithText("Nothing planned").assertIsDisplayed()
        onNodeWithText("Or pick by time").assertIsDisplayed()
    }
}
