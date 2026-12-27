package dev.justinsmith.bellcrush.history

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.justinsmith.bellcrush.data.FlowStore
import dev.justinsmith.bellcrush.history.resources.Res
import dev.justinsmith.bellcrush.history.resources.history_earlier
import dev.justinsmith.bellcrush.history.resources.history_empty
import dev.justinsmith.bellcrush.history.resources.history_empty_plan
import dev.justinsmith.bellcrush.history.resources.history_empty_start
import dev.justinsmith.bellcrush.history.resources.history_empty_title
import dev.justinsmith.bellcrush.history.resources.history_setup
import dev.justinsmith.bellcrush.history.resources.history_title
import dev.justinsmith.bellcrush.history.resources.notice_undo
import dev.justinsmith.bellcrush.model.PlanWorkout
import dev.justinsmith.bellcrush.model.Sport
import dev.justinsmith.bellcrush.plan.MovePlanSheet
import dev.justinsmith.bellcrush.timer.DAYS_PER_WEEK
import dev.justinsmith.bellcrush.timer.IntervalConfig
import dev.justinsmith.bellcrush.timer.builtInPresets
import dev.justinsmith.bellcrush.ui.AccentButton
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.GroupLabel
import dev.justinsmith.bellcrush.ui.LocalNotices
import dev.justinsmith.bellcrush.ui.NoticeAction
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.QuietTextButton
import dev.justinsmith.bellcrush.ui.SecondaryButton
import dev.justinsmith.bellcrush.ui.SettingsAction
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.TabGrid
import dev.justinsmith.bellcrush.ui.TitleBar
import dev.justinsmith.bellcrush.ui.fadeThroughContent
import dev.justinsmith.bellcrush.ui.seam
import dev.justinsmith.lift.domain.ProgramId
import dev.justinsmith.lift.domain.ProgramKey
import dev.justinsmith.lift.domain.program
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Resolves the tab's ViewModel and binds it to [HistoryScreen]. Starting a workout puts it on the Timer, then
 * [onStartWorkout]; a flow starts as itself, by the key [onStartWorkout] is handed, and the Timer is left alone.
 * [onOpenWorkout] opens one finished workout, [onOpenLift] one kettlebell session, [onOpenClass] one class recorded
 * on a sensor, [onPlan] the plan,
 * [onShowTimer] the Timer, [onOpenSettings] Settings, [onSetup] Set up. Starting the lift program's day opens
 * [onStartSession].
 * [selectedWorkout] or [selectedLift] is the one open beside the log, on a wide window.
 */
@Composable
fun HistoryRoute(
    onOpenWorkout: (Long) -> Unit,
    onOpenLift: (String) -> Unit,
    onPlan: () -> Unit,
    onStartWorkout: (flow: String?) -> Unit,
    onShowTimer: () -> Unit,
    onStartSession: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenClass: (Long) -> Unit = {},
    selectedWorkout: Long? = null,
    selectedLift: String? = null,
    onOpenSettings: () -> Unit = {},
    onSetup: () -> Unit = {},
    onOpenTrends: () -> Unit = {},
    openDay: Long? = null,
    onClearOpenDay: () -> Unit = {},
) {
    val viewModel = koinViewModel<HistoryViewModel>()
    val flows = koinInject<FlowStore>()
    val locale = LocalLocale.current.toLanguageTag()
    LaunchedEffect(locale) { viewModel.setLocale(locale) }
    val clearOpenDay by rememberUpdatedState(onClearOpenDay)
    LaunchedEffect(openDay) {
        if (openDay != null) {
            viewModel.openDay(openDay)
            clearOpenDay()
        }
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    // The actions are remembered once, so they read the latest navigation callbacks rather than the first.
    val startWorkout by rememberUpdatedState(onStartWorkout)
    val openWorkout by rememberUpdatedState(onOpenWorkout)
    val openLift by rememberUpdatedState(onOpenLift)
    val openClass by rememberUpdatedState(onOpenClass)
    val plan by rememberUpdatedState(onPlan)
    val showTimer by rememberUpdatedState(onShowTimer)
    val startSession by rememberUpdatedState(onStartSession)
    val openSettings by rememberUpdatedState(onOpenSettings)
    val setup by rememberUpdatedState(onSetup)
    val trends by rememberUpdatedState(onOpenTrends)
    val notices = LocalNotices.current
    val undo = stringResource(Res.string.notice_undo)
    val actions = remember(viewModel, notices, undo) {
        historyActions(
            viewModel = viewModel,
            flows = flows,
            notices = notices,
            undo = undo,
            startWorkout = { startWorkout(it) },
            openWorkout = { openWorkout(it) },
            openLift = { openLift(it) },
            openClass = { openClass(it) },
            plan = { plan() },
            showTimer = { showTimer() },
            startSession = { startSession() },
            openSettings = { openSettings() },
            setup = { setup() },
            trends = { trends() },
        )
    }
    HistoryScreen(state, actions, modifier, selectedWorkout, selectedLift)
}

@Suppress("detekt.LongParameterList")
private fun historyActions(
    viewModel: HistoryViewModel,
    flows: FlowStore,
    notices: dev.justinsmith.bellcrush.ui.Notices,
    undo: String,
    startWorkout: (String?) -> Unit,
    openWorkout: (Long) -> Unit,
    openLift: (String) -> Unit,
    openClass: (Long) -> Unit,
    plan: () -> Unit,
    showTimer: () -> Unit,
    startSession: () -> Unit,
    openSettings: () -> Unit,
    setup: () -> Unit,
    trends: () -> Unit,
): HistoryActions {
    // Every way off the day sheet to another page closes it first, so it isn't open on the way back.
    fun leavingSheet(go: () -> Unit) {
        viewModel.openDay(null)
        go()
    }
    return HistoryActions(
        onRange = viewModel::setRange,
        onFilter = viewModel::setFilter,
        onQuery = viewModel::setQuery,
        onClearFilters = viewModel::clearFilters,
        onShiftMonth = viewModel::shiftMonth,
        onOpenDay = viewModel::openDay,
        onStart = { name, config ->
            val flow = flowKeyOf(config, flows.flows.value)
            if (flow == null) viewModel.putOnTimer(name, config)
            leavingSheet { startWorkout(flow) }
        },
        onRemovePlanned = { planId, removedText ->
            viewModel.removePlanned(planId)?.let { planned ->
                notices.show(removedText, NoticeAction(undo) { viewModel.restorePlanned(planned) })
            }
        },
        onOpenMove = viewModel::openMove,
        onCloseMove = { viewModel.openMove(null) },
        onMovePlanned = { toDay, movedText ->
            viewModel.movePlanned(toDay)?.let { move ->
                notices.show(movedText, NoticeAction(undo) { viewModel.unmovePlanned(move) })
            }
        },
        onLogSport = { sport, day, loggedText ->
            viewModel.logSport(sport, day)
            notices.show(loggedText, NoticeAction(undo) { viewModel.unlogSport(sport, day) })
        },
        onLogWorkout = { config, day, loggedText ->
            val uid = viewModel.logWorkout(config, day)
            notices.show(loggedText, NoticeAction(undo) { viewModel.unlogWorkout(uid) })
        },
        onLogLift = { title, day, loggedText ->
            viewModel.logLiftDay(title, day)?.let { uid ->
                notices.show(loggedText, NoticeAction(undo) { viewModel.unlogLiftDay(uid) })
            }
        },
        onUnlogSport = { sport, day, removedText ->
            viewModel.unlogSport(sport, day)
            notices.show(removedText, NoticeAction(undo) { viewModel.logSport(sport, day) })
        },
        onPlanWeekly = viewModel::planWeekly,
        onPlanOnce = viewModel::planOnce,
        onOpenWorkout = { leavingSheet { openWorkout(it) } },
        onPlan = { leavingSheet(plan) },
        onShowTimer = showTimer,
        onOpenLift = { leavingSheet { openLift(it) } },
        onOpenClass = { leavingSheet { openClass(it) } },
        onStartLift = { program ->
            // Lift starts nothing while a session is in progress, so with one under way this resumes it.
            viewModel.startLift(program)
            leavingSheet(startSession)
        },
        onOpenSettings = openSettings,
        onSetup = setup,
        onOpenTrends = { leavingSheet(trends) },
    )
}

/** What the History tab's controls do. Each defaults to nothing, so a preview or test sets only its own. */
@Immutable
class HistoryActions(
    val onRange: (TrainingRange) -> Unit = {},
    val onFilter: (LogFilter?) -> Unit = {},
    val onQuery: (String) -> Unit = {},
    val onClearFilters: () -> Unit = {},
    val onShiftMonth: (Int) -> Unit = {},
    /** Opens the day sheet on an epoch day, or closes it with null. */
    val onOpenDay: (Long?) -> Unit = {},
    /** Starts a workout of this name and shape now. */
    val onStart: (String, IntervalConfig) -> Unit = { _, _ -> },
    /** Takes a one-off off the plan, with the line saying so ("Removed Tabata"). */
    val onRemovePlanned: (planId: Long, removedText: String) -> Unit = { _, _ -> },
    /** Opens the move sheet on a plan, by its id, off an epoch day, as the day sheet closes. */
    val onOpenMove: (planId: Long, fromDay: Long) -> Unit = { _, _ -> },
    val onCloseMove: () -> Unit = {},
    /** Moves the move sheet's plan to an epoch day, with the line saying so ("Moved Tabata to Thursday"). */
    val onMovePlanned: (toDay: Long, movedText: String) -> Unit = { _, _ -> },
    /** Logs a day of this sport on an epoch day, with the line saying so ("BJJ class logged"). */
    val onLogSport: (sport: Sport, epochDay: Long, loggedText: String) -> Unit = { _, _, _ -> },
    /** Takes a day of this sport logged off its day, with the line saying so ("Removed BJJ class"). */
    val onUnlogSport: (sport: Sport, epochDay: Long, removedText: String) -> Unit = { _, _, _ -> },
    /**
     * Logs a workout of this shape, done away from the app, on an epoch day, with the line saying so ("Tabata
     * logged").
     */
    val onLogWorkout: (config: IntervalConfig, epochDay: Long, loggedText: String) -> Unit = { _, _, _ -> },
    /**
     * Logs the followed program's next day done as planned on an epoch day, as a session of this title, with the
     * line saying so ("Press ladders logged").
     */
    val onLogLift: (title: String, epochDay: Long, loggedText: String) -> Unit = { _, _, _ -> },
    val onPlanWeekly: (PlanWorkout, Set<Int>) -> Unit = { _, _ -> },
    val onPlanOnce: (PlanWorkout, Long) -> Unit = { _, _ -> },
    val onOpenWorkout: (Long) -> Unit = {},
    val onPlan: () -> Unit = {},
    val onShowTimer: () -> Unit = {},
    /** Opens a kettlebell session's page, by its uid. */
    val onOpenLift: (String) -> Unit = {},
    /** Opens a class recorded on a sensor, by the moment it started. */
    val onOpenClass: (Long) -> Unit = {},
    /** Opens Lifting: on a new day of this program, or with null a free session; either way, on one in progress. */
    val onStartLift: (ProgramKey?) -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    /** Opens Set up, which asks what is trained when and builds the week. */
    val onSetup: () -> Unit = {},
    /** Opens Trends: the twelve weeks' time, weight and heart, recovery, records and tests. */
    val onOpenTrends: () -> Unit = {},
)

/**
 * The training log. A range picker leads to this week (goal, streak and a block per day), a month's
 * calendar, or all time; under it, what is planned next and every finished workout by day. A day opens
 * a sheet of its plans and workouts. The title bar's + logs a workout or plans one; clearing the log is Settings'.
 * The row of [selectedWorkout] or [selectedLift] shows it is the one open beside the log.
 *
 * One column on a phone. With the width for two columns (an upright tablet), the summary keeps a column of
 * its own beside the log, each scrolling by itself, rather than stretching across both over a log that
 * zig-zags between them.
 */
@Composable
fun HistoryScreen(
    state: HistoryUiState,
    actions: HistoryActions,
    modifier: Modifier = Modifier,
    selectedWorkout: Long? = null,
    selectedLift: String? = null,
) {
    // The day the day sheet's Add workout is planning on, while its add sheet is open.
    var addingOn by rememberSaveable { mutableStateOf<Long?>(null) }
    // The day the day sheet's Log a workout is logging on, while its log sheet is open.
    var loggingOn by rememberSaveable { mutableStateOf<Long?>(null) }
    // Logging from the title bar's +, on today unless another of the week behind it is picked.
    var loggingRecent by rememberSaveable { mutableStateOf(false) }
    // Planning from the title bar's +, on any of the next two weeks' days, rather than one day's.
    var planning by rememberSaveable { mutableStateOf(false) }
    // The row of Coming up looked at before Start, by its place.
    var looking by rememberSaveable { mutableStateOf<Int?>(null) }
    val title = stringResource(Res.string.history_title)
    // Two actions, as the board draws them: + for a workout done or one to come, and Settings. The plan is a tap
    // away in the body ("Edit plan", "Set a weekly goal", the day sheet's "Open plan"), and clearing the log lives
    // in Settings beside export.
    val titleActions: @Composable RowScope.() -> Unit = {
        AddAction(
            onLog = {
                loggingRecent = true
                loggingOn = state.today
            },
            onPlan = { planning = true },
        )
        SettingsAction(actions.onOpenSettings)
    }
    val selected = { item: HistoryItem ->
        (item.id != null && item.id == selectedWorkout) || (item.liftUid != null && item.liftUid == selectedLift)
    }
    val groups = remember(state.range, state.sections, state.weekStart) { state.logGroups() }
    BoxWithConstraints(modifier.fillMaxSize()) {
        if (maxWidth >= Sizes.listColumn * 2 && state.hasHistory) {
            SummaryBesideLog(title, titleActions, state, groups, actions, selected, onLook = { looking = it })
        } else {
            TabGrid(title, actions = titleActions) {
                // While loading, neither: no first run's card for a moment, and no summary of nothing.
                if (state.isEmpty) {
                    item(key = "empty", span = StaggeredGridItemSpan.FullLine) {
                        FirstRun(actions, Modifier.animateItem().seam())
                    }
                } else if (!state.loading) {
                    summaryItems(state, actions, onLook = { looking = it })
                }
                filterAndLogItems(state, groups, actions, selected)
            }
        }
    }
    state.daySheet?.let { sheet ->
        DaySheetContent(
            sheet,
            actions,
            onAddWorkout = { addingOn = sheet.epochDay },
            onLogWorkout = { loggingOn = sheet.epochDay },
            programDay = state.programDay,
        )
    }
    state.moveSheet?.let { sheet ->
        MovePlanSheet(sheet, state.today, onMove = actions.onMovePlanned, onDismiss = actions.onCloseMove)
    }
    loggingOn?.let { day ->
        LogOnDaySheet(state, actions, day, recent = loggingRecent, onDay = { loggingOn = it }) {
            loggingOn = null
            loggingRecent = false
        }
    }
    addingOn?.let { day -> PlanOnDaySheet(state, actions, day, onDismiss = { addingOn = null }) }
    LookAndPlanSheets(
        state,
        actions,
        looking = looking,
        onCloseLook = { looking = null },
        planning = planning,
        onClosePlan = { planning = false },
    )
}

/** The page's side margins. */
private val Gutter = Modifier.padding(horizontal = Spacing.space16)

/**
 * The tab laid out in two: the title across the top, and under it the range and its summary in a column of
 * their own beside the log, a day after another down one column, newest first. Each scrolls by itself. The two
 * share the title bar's width evenly, so their edges are its edges and a row has the room the window gives.
 */
@Composable
private fun SummaryBesideLog(
    title: String,
    titleActions: @Composable RowScope.() -> Unit,
    state: HistoryUiState,
    groups: List<Pair<LogGroup?, List<HistorySection>>>,
    actions: HistoryActions,
    selected: (HistoryItem) -> Boolean,
    onLook: (Int) -> Unit,
) {
    Box(Modifier.fillMaxSize().background(BellcrushTheme.palette.background), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = Sizes.listMax).fillMaxSize()) {
            TitleBar(title, actions = titleActions)
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.Center) {
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = Spacing.space24),
                ) {
                    RangePicker(state.range, actions.onRange, Gutter.padding(bottom = Spacing.space16))
                    SummaryFor(state, actions, Modifier.seam())
                    if (state.showsComingUp) {
                        ComingUp(
                            state.upNext,
                            actions,
                            onLook,
                            Modifier.seam(),
                        )
                    }
                    if (state.showsUpNext) UpNextCard(state.upNext, actions, Modifier.seam())
                    if (state.showsMostDone) MostDone(state.mostDone, Modifier.seam())
                }
                LazyColumn(
                    Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = PaddingValues(bottom = Spacing.space24),
                ) {
                    logColumnItems(state, groups, actions, selected)
                }
            }
        }
    }
}

private fun LazyListScope.logColumnItems(
    state: HistoryUiState,
    groups: List<Pair<LogGroup?, List<HistorySection>>>,
    actions: HistoryActions,
    selected: (HistoryItem) -> Boolean,
) {
    if (state.showsFilterBar) {
        item(key = "filterBar", contentType = "filterBar") {
            LogFilterBar(
                filter = state.filter,
                query = state.query,
                onFilter = actions.onFilter,
                onQuery = actions.onQuery,
                onClear = actions.onClearFilters,
                modifier = Modifier.animateItem().then(Gutter).padding(bottom = Spacing.space12),
            )
        }
    }
    if (state.filteredEmpty) {
        item(key = "filteredEmpty", contentType = "filteredEmpty") {
            FilteredEmptyCard(onClear = actions.onClearFilters, modifier = Modifier.animateItem().then(Gutter))
        }
        return
    }
    groups.forEach { (heading, sections) ->
        if (heading == LogGroup.Earlier) {
            item(key = heading.name, contentType = heading) { EarlierHeading(Modifier.animateItem()) }
        }
        if (heading == LogGroup.ThisWeek) {
            item(key = DONE_WEEK, contentType = DONE_WEEK) {
                WeekDoneCard(sections, actions, selected, Modifier.animateItem().seam())
            }
        } else {
            items(sections, key = { it.dayNumber }, contentType = { DAY_SECTION }) { section ->
                DaySection(section, actions, selected, Modifier.animateItem().seam())
            }
        }
    }
}

private fun LazyStaggeredGridScope.filterAndLogItems(
    state: HistoryUiState,
    groups: List<Pair<LogGroup?, List<HistorySection>>>,
    actions: HistoryActions,
    selected: (HistoryItem) -> Boolean,
) {
    if (state.showsFilterBar) {
        item(key = "filterBar", span = StaggeredGridItemSpan.FullLine) {
            LogFilterBar(
                filter = state.filter,
                query = state.query,
                onFilter = actions.onFilter,
                onQuery = actions.onQuery,
                onClear = actions.onClearFilters,
                modifier = Modifier.animateItem().then(Gutter).padding(vertical = Spacing.space16),
            )
        }
    }
    if (state.filteredEmpty) {
        item(key = "filteredEmpty", span = StaggeredGridItemSpan.FullLine) {
            FilteredEmptyCard(
                onClear = actions.onClearFilters,
                modifier = Modifier.animateItem().then(Gutter).padding(top = Spacing.space12),
            )
        }
    } else {
        logItems(groups, actions, selected)
    }
}

/**
 * The log's days, in their groups under their headings on the week: this week's in one card across the line,
 * Earlier's and the other ranges' a card a day.
 */
private fun LazyStaggeredGridScope.logItems(
    groups: List<Pair<LogGroup?, List<HistorySection>>>,
    actions: HistoryActions,
    selected: (HistoryItem) -> Boolean,
) {
    groups.forEach { (heading, sections) ->
        if (heading == LogGroup.Earlier) {
            item(key = heading.name, contentType = heading, span = StaggeredGridItemSpan.FullLine) {
                EarlierHeading(Modifier.animateItem())
            }
        }
        if (heading == LogGroup.ThisWeek) {
            item(key = DONE_WEEK, contentType = DONE_WEEK, span = StaggeredGridItemSpan.FullLine) {
                WeekDoneCard(sections, actions, selected, Modifier.animateItem().seam())
            }
        } else {
            // A day is one cell, its label with its card, so a column never splits a day.
            items(sections, key = { it.dayNumber }, contentType = { DAY_SECTION }) { section ->
                DaySection(section, actions, selected, Modifier.animateItem().seam())
            }
        }
    }
}

/** The week's done card's key in the lists. */
private const val DONE_WEEK = "doneWeek"
private const val DAY_SECTION = "day"

/** The range picker, its summary card, and Up next or the most done shapes under it. */
private fun LazyStaggeredGridScope.summaryItems(
    state: HistoryUiState,
    actions: HistoryActions,
    onLook: (Int) -> Unit,
) {
    item(key = "range", span = StaggeredGridItemSpan.FullLine) {
        RangePicker(
            state.range,
            actions.onRange,
            Modifier.animateItem().then(Gutter).padding(bottom = Spacing.space16),
        )
    }
    item(key = "summary", span = StaggeredGridItemSpan.FullLine) {
        SummaryFor(state, actions, Modifier.animateItem().seam())
    }
    if (state.showsComingUp) {
        item(key = "comingUp", span = StaggeredGridItemSpan.FullLine) {
            ComingUp(
                state.upNext,
                actions,
                onLook,
                Modifier.animateItem().seam(),
            )
        }
    }
    if (state.showsUpNext) {
        item(key = "upNext", span = StaggeredGridItemSpan.FullLine) {
            UpNextCard(
                state.upNext,
                actions,
                Modifier.animateItem().seam(),
            )
        }
    }
    if (state.showsMostDone) {
        item(key = "mostDone", span = StaggeredGridItemSpan.FullLine) {
            MostDone(state.mostDone, Modifier.animateItem().seam())
        }
    }
}

/** The summary card for the range: another range, or another month, fades through, one card's figures for the next. */
@Composable
private fun SummaryFor(state: HistoryUiState, actions: HistoryActions, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = state.range to state.month.title,
        modifier = modifier,
        transitionSpec = { fadeThroughContent() },
        label = "summary",
    ) { (range, _) ->
        // Each card takes only the figures it shows, so a day opened, or anything else the state carries, leaves
        // it as it was.
        when (range) {
            TrainingRange.Week -> WeekSummary(
                state.weekGoal,
                state.byKind,
                state.summary,
                state.week,
                { actions.onOpenDay(it) },
                actions.onPlan,
            )

            TrainingRange.Month -> MonthSummary(
                state.month,
                state.summary,
                actions.onShiftMonth,
                { actions.onOpenDay(it) },
            )

            TrainingRange.AllTime -> AllTimeSummary(
                state.summary,
                state.streak,
                state.goal,
                state.weeks,
                heatmap = state.heatmap,
                onDay = { actions.onOpenDay(it) },
                onTrends = actions.onOpenTrends,
            )
        }
    }
}

/** The week lists what is coming up, every plan of the next seven days, while anything is planned. */
private val HistoryUiState.showsComingUp: Boolean
    get() = upNext.isNotEmpty() && range == TrainingRange.Week

/** The month shows what is up next under its calendar, while anything is planned. */
private val HistoryUiState.showsUpNext: Boolean
    get() = upNext.isNotEmpty() && range == TrainingRange.Month

/**
 * The log's days in their groups: on the week, this week's under "Done this week" and the rest under "Earlier";
 * on the month and all time, every day under no heading, as the summary above already says which.
 */
private fun HistoryUiState.logGroups(): List<Pair<LogGroup?, List<HistorySection>>> {
    if (range != TrainingRange.Week) return listOf(null to sections)
    val (week, earlier) = sections.partition { it.dayNumber >= weekStart }
    return listOfNotNull(
        week.takeIf { it.isNotEmpty() }?.let { LogGroup.ThisWeek to it },
        earlier.takeIf { it.isNotEmpty() }?.let { LogGroup.Earlier to it },
    )
}

/** A group of the log's days on the week. */
private enum class LogGroup { ThisWeek, Earlier }

/** The heading over the days before this week, which each have a tile of their own. */
@Composable
private fun EarlierHeading(modifier: Modifier = Modifier) {
    GroupLabel(stringResource(Res.string.history_earlier), modifier)
}

/** All time lists the shapes done most, once there are any. */
private val HistoryUiState.showsMostDone: Boolean
    get() = range == TrainingRange.AllTime && mostDone.isNotEmpty()

/** All time shows the search and filter bar once there is at least one logged entry. */
private val HistoryUiState.showsFilterBar: Boolean
    get() = !loading && range == TrainingRange.AllTime && hasHistory

/**
 * Before anything is done or planned: what History keeps, and the ways to begin, as Today's empty card has them:
 * Set up first, which builds the whole week from a few answers, then the plan a workout at a time, then a workout now.
 */
@Composable
private fun FirstRun(actions: HistoryActions, modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    SummaryCard(modifier) {
        Text(stringResource(Res.string.history_empty_title), style = BellcrushTheme.type.title, color = palette.text)
        Text(stringResource(Res.string.history_empty), style = BellcrushTheme.type.body, color = palette.textDim)
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.space8)) {
            AccentButton(stringResource(Res.string.history_setup), actions.onSetup, Modifier.fillMaxWidth())
            SecondaryButton(stringResource(Res.string.history_empty_plan), actions.onPlan, Modifier.fillMaxWidth())
            QuietTextButton(
                stringResource(Res.string.history_empty_start),
                actions.onShowTimer,
                Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

/** How far into its program the preview's lift day is. */
private const val PREVIEW_DAYS_DONE = 3
private const val PREVIEW_KG = 24.0

/** Monday to Sunday, today a Thursday: two days done, one missed, and three still planned. */
private val PreviewWeek = listOf(
    DayState.Done to 1_620,
    DayState.Missed to 0,
    DayState.Done to 755,
    DayState.Planned to 0,
    DayState.Planned to 0,
    DayState.Rest to 0,
    DayState.Planned to 0,
).mapIndexed { index, (state, seconds) ->
    DayCell(
        20_738L + index,
        index + 1,
        12 + index,
        state,
        seconds,
        today = index == 3,
        liftSeconds = if (index == 0) seconds else 0,
        bellKg = PREVIEW_KG.takeIf { index == 0 },
    )
}

/** A week half done, with a class in it. */
private val previewState: HistoryUiState
    get() {
        val (tabata, hiit) = builtInPresets
        return HistoryUiState(
            sections = listOf(
                HistorySection(
                    HistoryDay.On("Wednesday, Oct 14"),
                    dayNumber = 20_740,
                    listOf(
                        HistoryItem(
                            hiit.name,
                            hiit.config,
                            endedEarly = false,
                            "7:05 AM",
                            "9:40",
                            id = 2,
                            planned = true,
                        ),
                        HistoryItem(
                            null,
                            tabata.config.copy(workSeconds = 30),
                            endedEarly = false,
                            "6:15 PM",
                            "2:55",
                            id = 3,
                        ),
                    ),
                    sports = listOf(Sport.Bjj),
                    classes = listOf(
                        ClassRow(
                            PREVIEW_CLASS_STARTED,
                            Sport.Bjj,
                            rounds = 5,
                            "1:02:10",
                            WentCounts(well = 2, rough = 1),
                        ),
                    ),
                ),
            ),
            summary = RangeSummary(
                days = 3,
                totalSeconds = 995,
                calories = 149,
                plannedDone = 2,
                plannedDue = 3,
            ),
            weekCount = 3,
            goal = 4,
            streak = Streak(current = 5, best = 7),
            week = PreviewWeek,
            upNext = listOfNotNull(
                program(ProgramId.EasyStrength).dayAfter(PREVIEW_DAYS_DONE)?.let {
                    UpNextItem.Lift(epochDay = 20_741, HistoryDay.Today, it)
                },
                UpNextItem.Planned(planId = 1, epochDay = 20_741, HistoryDay.Today, tabata.name, tabata.config),
                UpNextItem.Planned(planId = 2, epochDay = 20_742, HistoryDay.Tomorrow, hiit.name, hiit.config),
            ),
            hasPlans = true,
        )
    }

@PreviewFormFactors
@Composable
private fun HistoryScreenPreview() {
    BellcrushTheme { HistoryScreen(previewState, HistoryActions()) }
}

@PreviewFormFactors
@Composable
private fun HistoryScreenMonthPreview() {
    BellcrushTheme {
        HistoryScreen(
            previewState.copy(
                range = TrainingRange.Month,
                summary = RangeSummary(
                    days = 14,
                    totalSeconds = 20_100,
                    calories = 2_410,
                    plannedDone = 11,
                    plannedDue = 14,
                ),
                month = MonthView("October 2026", previewMonth, current = true),
            ),
            HistoryActions(),
        )
    }
}

@PreviewFormFactors
@Composable
private fun HistoryScreenAllTimePreview() {
    BellcrushTheme {
        HistoryScreen(
            previewState.copy(
                range = TrainingRange.AllTime,
                summary = RangeSummary(
                    days = 41,
                    totalSeconds = 61_200,
                    calories = 7_310,
                    plannedDone = 30,
                    plannedDue = 38,
                    since = "Aug 3, 2026",
                ),
                heatmap = previewHeatmap,
            ),
            HistoryActions(),
        )
    }
}

/** October 2026 to the 22nd: strength twice a week, intervals and a flow between, a class on Thursdays. */
private val previewMonth = List(PREVIEW_CELLS) { index ->
    val day = index - PREVIEW_LEAD + 1
    val inMonth = day in 1..PREVIEW_MONTH_DAYS
    val weekday = index % DAYS_PER_WEEK + 1
    val done = day <= PREVIEW_TODAY && weekday in setOf(1, 2, 4, 6) && day != PREVIEW_MISSED
    // Longer and heavier as the month goes on, and shorter on some days than on others.
    val minutes = if (done && weekday != PREVIEW_CLASS_WEEKDAY) PREVIEW_SECONDS * (day + weekday * 7) / 20 else 0
    DayCell(
        epochDay = index.toLong(),
        weekday = weekday,
        dayOfMonth = when {
            day < 1 -> day + PREVIEW_MONTH_DAYS - 1
            inMonth -> day
            else -> day - PREVIEW_MONTH_DAYS
        },
        state = when {
            done -> DayState.Done
            day == PREVIEW_MISSED -> DayState.Missed
            weekday in setOf(1, 4) && day > PREVIEW_TODAY -> DayState.Planned
            else -> DayState.Rest
        },
        seconds = minutes,
        today = day == PREVIEW_TODAY,
        inMonth = inMonth,
        liftSeconds = if (weekday == 1) minutes else 0,
        mobilitySeconds = if (weekday == 6) minutes else 0,
        sport = Sport.Bjj.takeIf { weekday == PREVIEW_CLASS_WEEKDAY },
        sportLogged = done && weekday == PREVIEW_CLASS_WEEKDAY,
        bellKg = (if (day < 10) 20.0 else PREVIEW_KG).takeIf { weekday == 1 },
    )
}

private const val PREVIEW_CLASS_STARTED = 1_760_000_000_000L
private const val PREVIEW_CELLS = 35
private const val PREVIEW_LEAD = 3
private const val PREVIEW_MONTH_DAYS = 31
private const val PREVIEW_TODAY = 22
private const val PREVIEW_MISSED = 13
private const val PREVIEW_CLASS_WEEKDAY = 4
private const val PREVIEW_SECONDS = 1_200
