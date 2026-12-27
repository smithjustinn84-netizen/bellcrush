// The two previews and their sample state take it past a screen file's fifteen.
@file:Suppress("detekt.TooManyFunctions")

package dev.justinsmith.bellcrush.today

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import dev.justinsmith.bellcrush.history.DayCell
import dev.justinsmith.bellcrush.history.DayState
import dev.justinsmith.bellcrush.history.HistoryDay
import dev.justinsmith.bellcrush.history.PreviewHost
import dev.justinsmith.bellcrush.history.StartPreview
import dev.justinsmith.bellcrush.history.Streak
import dev.justinsmith.bellcrush.history.UpNextItem
import dev.justinsmith.bellcrush.history.WeekGoal
import dev.justinsmith.bellcrush.history.WorkoutKind
import dev.justinsmith.bellcrush.history.dayHeading
import dev.justinsmith.bellcrush.history.flowKeyOf
import dev.justinsmith.bellcrush.history.preview
import dev.justinsmith.bellcrush.model.PlanWorkout
import dev.justinsmith.bellcrush.model.Sport
import dev.justinsmith.bellcrush.plan.MovePlanSheet
import dev.justinsmith.bellcrush.plan.sportTitle
import dev.justinsmith.bellcrush.platform.SensorFailure
import dev.justinsmith.bellcrush.platform.rememberBluetoothAccess
import dev.justinsmith.bellcrush.sensor.ClassSensorCard
import dev.justinsmith.bellcrush.sensor.ClassSensorEvent
import dev.justinsmith.bellcrush.sensor.ClassSensorUiState
import dev.justinsmith.bellcrush.sensor.ClassSensorViewModel
import dev.justinsmith.bellcrush.sensor.words
import dev.justinsmith.bellcrush.timer.IntervalConfig
import dev.justinsmith.bellcrush.timer.Preset
import dev.justinsmith.bellcrush.timer.SparringSetup
import dev.justinsmith.bellcrush.timer.builtInPresets
import dev.justinsmith.bellcrush.timer.flowBefore
import dev.justinsmith.bellcrush.timer.formatClock
import dev.justinsmith.bellcrush.timer.restDayFlow
import dev.justinsmith.bellcrush.today.resources.Res
import dev.justinsmith.bellcrush.today.resources.history_kind_conditioning
import dev.justinsmith.bellcrush.today.resources.history_kind_mobility
import dev.justinsmith.bellcrush.today.resources.history_kind_strength
import dev.justinsmith.bellcrush.today.resources.history_lift_any
import dev.justinsmith.bellcrush.today.resources.history_lift_session
import dev.justinsmith.bellcrush.today.resources.history_up_next
import dev.justinsmith.bellcrush.today.resources.home_before_class
import dev.justinsmith.bellcrush.today.resources.home_before_climbing
import dev.justinsmith.bellcrush.today.resources.home_before_run
import dev.justinsmith.bellcrush.today.resources.home_before_sport
import dev.justinsmith.bellcrush.today.resources.home_minutes
import dev.justinsmith.bellcrush.today.resources.home_no_pick
import dev.justinsmith.bellcrush.today.resources.home_no_pick_hint
import dev.justinsmith.bellcrush.today.resources.home_pick_by_time
import dev.justinsmith.bellcrush.today.resources.home_pick_time
import dev.justinsmith.bellcrush.today.resources.home_something_else
import dev.justinsmith.bellcrush.today.resources.home_title
import dev.justinsmith.bellcrush.today.resources.notice_sensor_started
import dev.justinsmith.bellcrush.today.resources.notice_undo
import dev.justinsmith.bellcrush.today.resources.preview_open_cd
import dev.justinsmith.bellcrush.today.resources.sport_counts
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.GroupLabel
import dev.justinsmith.bellcrush.ui.IntervalSizes
import dev.justinsmith.bellcrush.ui.LinkRow
import dev.justinsmith.bellcrush.ui.ListCard
import dev.justinsmith.bellcrush.ui.LocalNotices
import dev.justinsmith.bellcrush.ui.NoticeAction
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.RowDivider
import dev.justinsmith.bellcrush.ui.SegmentedPicker
import dev.justinsmith.bellcrush.ui.SettingsAction
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.StripeMark
import dev.justinsmith.bellcrush.ui.TabGrid
import dev.justinsmith.bellcrush.ui.WorkoutShape
import dev.justinsmith.bellcrush.ui.bell.CoachLight
import dev.justinsmith.bellcrush.ui.configDescription
import dev.justinsmith.bellcrush.ui.joined
import dev.justinsmith.bellcrush.ui.seam
import dev.justinsmith.bellcrush.ui.workoutDescription
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.ProgramId
import dev.justinsmith.lift.domain.ProgramKey
import dev.justinsmith.lift.domain.program
import dev.justinsmith.lift.ui.estimateLine
import dev.justinsmith.lift.ui.programDayLiftsShort
import dev.justinsmith.lift.ui.programDayLine
import dev.justinsmith.lift.ui.programName
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * The Today tab, the app's first: what there is to do now under its bell, with its Start, then this week and the
 * presets that fit a few minutes. [onStartWorkout] opens the workout the Timer was just handed, or the flow it names,
 * which the Timer is not handed, and [onStartSession] the session Lift was just told to start; the rest lead to the
 * plan, Lift's programs, the History tab, the Timer, Settings and Set up, which [onSetup] opens, and Train's Mobility
 * pillar, which [onOpenMobility] does for the First week card. A class synced from the heart-rate sensor opens its
 * page through [onOpenClass], by the moment it started.
 */
@Composable
fun HomeRoute(
    onStartWorkout: (flow: String?) -> Unit,
    onStartSession: () -> Unit,
    onPlan: () -> Unit,
    onPrograms: () -> Unit,
    onOpenHistory: (Long?) -> Unit,
    onOpenTimer: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
    onSetup: () -> Unit = {},
    onOpenMobility: () -> Unit = {},
    onOpenClass: (Long) -> Unit = {},
) {
    val viewModel = koinViewModel<HomeViewModel>()
    val sensors = koinViewModel<ClassSensorViewModel>()
    val sensor by sensors.state.collectAsStateWithLifecycle()
    val bluetooth = rememberBluetoothAccess()
    val openClass by rememberUpdatedState(onOpenClass)
    // Read as a start is tapped: a flow of the user's starts as itself, as a shipped one does.
    val flows = koinInject<FlowStore>()
    val locale = LocalLocale.current.toLanguageTag()
    LaunchedEffect(locale) { viewModel.setLocale(locale) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    // The actions are remembered once, so they read the latest navigation callbacks rather than the first.
    val startWorkout by rememberUpdatedState(onStartWorkout)
    val startSession by rememberUpdatedState(onStartSession)
    val plan by rememberUpdatedState(onPlan)
    val programs by rememberUpdatedState(onPrograms)
    val openHistory by rememberUpdatedState(onOpenHistory)
    val openTimer by rememberUpdatedState(onOpenTimer)
    val openSettings by rememberUpdatedState(onOpenSettings)
    val setup by rememberUpdatedState(onSetup)
    val openMobility by rememberUpdatedState(onOpenMobility)
    val notices = LocalNotices.current
    val undo = stringResource(Res.string.notice_undo)
    val failures by rememberUpdatedState(SensorFailure.entries.associateWith { stringResource(it.words) })
    SensorEvents(sensors, failures, onOpenClass = { openClass(it) })
    val actions = remember(viewModel, sensors, bluetooth, notices, undo) {
        // The sensor is reached only once Bluetooth may be used; a refusal says so as any failure to reach it does.
        fun reaching(work: () -> Unit) = bluetooth.ask { granted ->
            if (granted) work() else notices.show(failures.getValue(SensorFailure.NoAccess))
        }
        HomeActions(
            onStart = { name, config ->
                val flow = flowKeyOf(config, flows.flows.value)
                if (flow == null) viewModel.putOnTimer(name, config)
                startWorkout(flow)
            },
            onStartPick = { preset ->
                val flow = flowKeyOf(preset.config, flows.flows.value)
                if (flow == null) viewModel.putOnTimer(preset)
                startWorkout(flow)
            },
            onStartSparring = { setup ->
                viewModel.startSparring(setup)
                startWorkout(null)
            },
            onStartLift = { program ->
                // Lift starts nothing while a session is in progress, so with one under way this resumes it.
                viewModel.startLift(program)
                startSession()
            },
            onStartLiftEasier = { program ->
                viewModel.startLift(program, easier = true)
                startSession()
            },
            onLogSport = { sport, loggedText ->
                val day = viewModel.logSport(sport)
                notices.show(loggedText, NoticeAction(undo) { viewModel.unlogSport(sport, day) })
            },
            onNotToday = viewModel::openMove,
            onPutOffProgram = { putOffText ->
                notices.show(putOffText, NoticeAction(undo, viewModel.putOffProgramDay()))
            },
            onCloseMove = { viewModel.openMove(null) },
            onMovePlanned = { toDay, movedText ->
                viewModel.movePlanned(toDay)?.let { move ->
                    notices.show(movedText, NoticeAction(undo) { viewModel.unmovePlanned(move) })
                }
            },
            onMinutes = viewModel::setMinutes,
            onPlanWeekly = viewModel::planWeekly,
            onPlanOnce = viewModel::planOnce,
            onPlan = { plan() },
            onPrograms = { programs() },
            onOpenHistory = { openHistory(it) },
            onOpenTimer = { openTimer() },
            onOpenSettings = { openSettings() },
            onSetup = { setup() },
            onOpenMobility = { openMobility() },
            onHideFirstWeek = viewModel::hideFirstWeek,
            onBackUp = viewModel::backUp,
            onBackUpLater = viewModel::backUpLater,
            onRecordClass = { reaching(sensors::record) },
            onSyncClass = { sport -> reaching { sensors.sync(sport) } },
        )
    }
    HomeScreen(state, actions, modifier, sensor)
}

/** The sensor's events as they come: a notice of a recording started or of a failure, and a class synced opened. */
@Composable
private fun SensorEvents(
    sensors: ClassSensorViewModel,
    failures: Map<SensorFailure, String>,
    onOpenClass: (Long) -> Unit,
) {
    val notices = LocalNotices.current
    val recording = stringResource(Res.string.notice_sensor_started)
    val failed by rememberUpdatedState(failures)
    val open by rememberUpdatedState(onOpenClass)
    LaunchedEffect(sensors, notices) {
        sensors.events.collect { event ->
            when (event) {
                ClassSensorEvent.Started -> notices.show(recording)
                is ClassSensorEvent.Synced -> open(event.startedAtEpochMillis)
                is ClassSensorEvent.Failed -> notices.show(failed.getValue(event.why))
            }
        }
    }
}

/** What the Today tab's controls do. Each defaults to nothing, so a preview or test sets only its own. */
@Immutable
class HomeActions(
    /** Starts a planned workout of this name and shape now. */
    val onStart: (String, IntervalConfig) -> Unit = { _, _ -> },
    /** Starts a preset picked by time, or a workout looked at before Start, now. */
    val onStartPick: (Preset) -> Unit = {},
    /** Opens Lifting: on a new day of this program, or with null a free session; either way, on one in progress. */
    val onStartLift: (ProgramKey?) -> Unit = {},
    /** Opens Lifting on a new day of this program with its plan eased, as Lift offers on a taxed day. */
    val onStartLiftEasier: (ProgramKey) -> Unit = {},
    /** Logs a day of this sport today, with the line saying so ("BJJ class logged"). */
    val onLogSport: (sport: Sport, loggedText: String) -> Unit = { _, _ -> },
    /** Opens the move sheet on today's plan, by its id: "Not today". */
    val onNotToday: (planId: Long) -> Unit = {},
    /** Puts the program's day with no plan off to tomorrow, with the line saying so: its "Not today". */
    val onPutOffProgram: (putOffText: String) -> Unit = {},
    val onCloseMove: () -> Unit = {},
    /** Moves the move sheet's plan to an epoch day, with the line saying so ("Moved Tabata to Thursday"). */
    val onMovePlanned: (toDay: Long, movedText: String) -> Unit = { _, _ -> },
    val onMinutes: (Int) -> Unit = {},
    /** Plans a workout looked at before Start, every week or once. */
    val onPlanWeekly: (PlanWorkout, Set<Int>) -> Unit = { _, _ -> },
    val onPlanOnce: (PlanWorkout, Long) -> Unit = { _, _ -> },
    val onPlan: () -> Unit = {},
    val onPrograms: () -> Unit = {},
    val onOpenHistory: (Long?) -> Unit = {},
    val onOpenTimer: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    /** Opens Set up, which builds a week from a few answers. */
    val onSetup: () -> Unit = {},
    /** Opens Train's Mobility pillar, where the flows are. */
    val onOpenMobility: () -> Unit = {},
    /** Puts the First week card away for good. */
    val onHideFirstWeek: () -> Unit = {},
    /** Backs the log up from the ask on Today: the export file, to share or save. */
    val onBackUp: () -> Unit = {},
    /** Puts the ask to back up off for a month. */
    val onBackUpLater: () -> Unit = {},
    /** Starts the sparring timer as its sheet set it, kept for next time. */
    val onStartSparring: (SparringSetup) -> Unit = {},
    /** Sets the heart-rate sensor recording a class. */
    val onRecordClass: () -> Unit = {},
    /** Syncs the class on the sensor, as one of this sport. */
    val onSyncClass: (Sport) -> Unit = {},
)

/**
 * Today, laid out as a coach would. It opens on a poster of the one thing to do now ([todayPoster]), on a field of its
 * own colour, with the tab's one Start; or, once the day is done, on a rest day or with nothing planned, of how it
 * stands. Under it the day in tiles: what comes after ([LaterTile]), what is done ([DoneTile]), then the week, a tile a
 * day ([WeekTile]) and the picks by time, folded to a row on a day that has its plan. In a new install's first week,
 * the few things to do once ([FirstWeekCard]). A wide window sets the tiles side by side. Nothing shows until the
 * first state is built. With a heart-rate [sensor] paired, the way to record a class on a sport's day and to sync one
 * recorded ([ClassSensorCard]).
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    actions: HomeActions,
    modifier: Modifier = Modifier,
    sensor: ClassSensorUiState = ClassSensorUiState(),
) {
    val tile = Modifier.seam()
    // What is being looked at before Start, by where it is: kept by place, so a rotation keeps it open.
    var looking by rememberSaveable { mutableStateOf<String?>(null) }
    // Whether the picks by time are unfolded, on a day whose plan keeps them to a row.
    var picking by rememberSaveable { mutableStateOf(false) }
    // Whether the sparring timer's sheet is open, from a BJJ day's tile.
    var sparring by rememberSaveable { mutableStateOf(false) }
    // Kept while what it is made of is: the plan is worked out again with every state, its lists new each time
    // (TodayPlan's sealed steps are compared by instance), so the day would compose again for any change.
    val plan = remember(state.upNext, state.done) { state.plan }
    val note = state.coachNote(plan)
    val onLook = { looking = LEAD }
    TabGrid(
        stringResource(Res.string.home_title),
        modifier,
        actions = { SettingsAction(actions.onOpenSettings) },
        poster = todayPoster(state, plan, note, actions, onLook),
    ) {
        if (state.loading) return@TabGrid
        dayTiles(state, plan, actions, tile, onLook, onSparring = { sparring = true })
        plan.sensorCard(sensor.card)?.let { shown ->
            item(key = "sensor") {
                ClassSensorCard(
                    shown,
                    sensor.busy,
                    onRecord = actions.onRecordClass,
                    onSync = { actions.onSyncClass(plan.classSport) },
                    modifier = tile,
                )
            }
        }
        item(key = "week") {
            // A day leads to the log, where its sheet opens.
            WeekTile(state.weekGoal, state.week, actions.onPlan, actions.onOpenHistory, tile)
        }
        state.firstWeek?.let { week ->
            // A flow or a sport's day in the lead has no workout under its Start, and another day's has no Start:
            // that one is picked by time.
            val first = plan.featured
            val leads = first is UpNextItem.Planned || first is UpNextItem.Lift
            item(key = "first-week") { FirstWeekCard(week, leads, actions, tile) }
        }
        if (state.backupDue) {
            item(key = "backup") { BackupCard(actions.onBackUp, actions.onBackUpLater, tile) }
        }
        item(key = "picks") {
            if (plan.settled && !picking) {
                SomethingElse(state.minutes, { picking = true }, tile)
            } else {
                Picks(state.minutes, state.strength, state.picks, actions, { looking = "$PICK$it" }, tile)
            }
        }
    }
    looking?.let { state.previewAt(it) }?.let { preview ->
        PreviewHost(
            preview,
            today = state.week.firstOrNull { it.today }?.epochDay ?: 0,
            onStartWorkout = actions.onStartPick,
            onStartLift = { actions.onStartLift(it?.program?.key) },
            onPlanWeekly = actions.onPlanWeekly,
            onPlanOnce = actions.onPlanOnce,
            onDone = { looking = null },
        )
    }
    HomeSheets(state, actions, sparring, onCloseSparring = { sparring = false })
}

/** The sheets over Today: the sparring timer's while it is open ([sparring]), and the one moving a plan. */
@Composable
private fun HomeSheets(state: HomeUiState, actions: HomeActions, sparring: Boolean, onCloseSparring: () -> Unit) {
    if (sparring) SparringSheet(state.sparring, onStart = actions.onStartSparring, onDismiss = onCloseSparring)
    state.moveSheet?.let { sheet ->
        MovePlanSheet(sheet, today = sheet.fromDay, onMove = actions.onMovePlanned, onDismiss = actions.onCloseMove)
    }
}

/**
 * The day's tiles under its poster: the lead's lifts or moves to scan, the steps after it in order, the sparring timer
 * on a BJJ day, what is done, and what comes after; on a rest day the flow worth doing on one.
 */
private fun LazyStaggeredGridScope.dayTiles(
    state: HomeUiState,
    plan: TodayPlan,
    actions: HomeActions,
    tile: Modifier,
    onLook: () -> Unit,
    onSparring: () -> Unit,
) {
    val next = plan.next
    val lead = plan.featured
    if (lead != null && lead.figures.size >= MIN_FIGURES) item(key = "figures") { FiguresTile(lead, tile) }
    plan.steps.filter { it != lead }.forEachIndexed { index, item ->
        item(key = "step-$index") { LaterTile(item, plan.spare(item), state.load, actions, tile) }
    }
    if (plan.sparring) item(key = "sparring") { SparringTile(state.sparring, onSparring, tile) }
    plan.done.forEachIndexed { index, step -> item(key = "done-$index") { DoneTile(step, tile) } }
    if (plan.resting) item(key = "rest") { RestTile(actions, tile) }
    when {
        lead != null -> (listOfNotNull(next) + plan.later).takeIf { it.isNotEmpty() }?.let { after ->
            item(key = "then") { ThenTile(after, tile) }
        }

        next != null -> item(key = "next") {
            NextTile(next, plan.later, plan.waiting, state.load, actions, onLook, tile)
        }
    }
}

/** Whether there is a day to speak of: a plan, or something done. */
private val HomeUiState.coached: Boolean get() = !loading && (hasPlans || done.isNotEmpty())

/** The one thing worth saying of the day, by the week's goal and Lift's reading; null with nothing to say. */
private fun HomeUiState.coachNote(
    plan: TodayPlan,
): CoachNote? = if (coached) plan.note(taxed, trained = weekGoal.count, goal = weekGoal.goal) else null

private const val LEAD = "lead"
private const val PICK = "pick:"

/** The program's day among the picks, by the place [Picks] hands on for it. */
private const val STRENGTH_PLACE = -1

/** What is looked at before Start at [place]: Up next's lead, or a pick by its place in the list. */
private fun HomeUiState.previewAt(place: String): StartPreview? = when {
    place == LEAD -> (plan.featured ?: plan.next)?.preview()

    place == "$PICK$STRENGTH_PLACE" -> strength?.let { StartPreview.Lift(it.day, it.minutes) }

    place.startsWith(PICK) -> picks.getOrNull(place.removePrefix(PICK).toInt())?.let {
        StartPreview.Workout(it.preset, it.totalSeconds, it.flow)
    }

    else -> null
}

/** The line over what leads: the day it is up next on, or, for a flow suggested, the sport it comes before. */
@Composable
internal fun upNextCaption(next: UpNextItem): String = when (next) {
    is UpNextItem.Flow -> when (val sport = next.sport) {
        Sport.Bjj -> stringResource(Res.string.home_before_class)
        Sport.Climbing -> stringResource(Res.string.home_before_climbing)
        Sport.Running -> stringResource(Res.string.home_before_run)
        is Sport.Custom -> stringResource(Res.string.home_before_sport, sport.name)
    }

    else -> stringResource(Res.string.history_up_next, dayHeading(next.day))
}

/** What leads Up next: the plan's name, the program's, a session on Lift, a sport's day or a flow. */
@Composable
internal fun upNextTitle(next: UpNextItem): String = when (next) {
    is UpNextItem.Planned -> next.name

    is UpNextItem.Flow -> next.flow.name

    is UpNextItem.Lift -> next.programDay?.let { programName(it.program) }
        ?: stringResource(Res.string.history_lift_session)

    is UpNextItem.SportDay -> sportTitle(next.sport)
}

/**
 * The line under it: the workout's shape, or about how long the program's day takes, its day and lifts. A
 * workout's length is on its Start ([upNextLength]). Without [withLifts] a day's lifts are left to its look.
 */
@Composable
internal fun upNextDetail(
    next: UpNextItem,
    withLength: Boolean = true,
    withLifts: Boolean = true,
): String = when (next) {
    is UpNextItem.Planned -> workoutDescription(next.config)

    is UpNextItem.Lift -> next.programDay?.let { day ->
        // How long comes first: it is what Today is asked, unless a Start beside it says so ([withLength]).
        val length = next.minutes?.takeIf { withLength }?.let { estimateLine(it) }
        joined(listOfNotNull(length, programDayLine(day), programDayLiftsShort(day).takeIf { withLifts }))
    } ?: stringResource(Res.string.history_lift_any)

    is UpNextItem.SportDay -> stringResource(Res.string.sport_counts)

    is UpNextItem.Flow -> joined(listOfNotNull(workoutDescription(next.flow.config), next.flow.note))
}

/** How long what leads runs, for its Start to say: a workout's or a flow's clock; a session's is only about. */
internal fun upNextLength(next: UpNextItem): String? = when (next) {
    is UpNextItem.Planned -> formatClock(next.config.totalSeconds)
    is UpNextItem.Flow -> formatClock(next.totalSeconds)
    is UpNextItem.Lift, is UpNextItem.SportDay -> null
}

/** The picks by time, folded to a row on a day that has its plan: the length picked, opening them. */
@Composable
private fun SomethingElse(minutes: Int, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    ListCard(modifier) {
        LinkRow(
            stringResource(Res.string.home_something_else),
            stringResource(Res.string.home_pick_time, stringResource(Res.string.home_minutes, minutes)),
            onOpen,
        )
    }
}

/** Or pick by time: a length, then the presets that fit it, or the way to the Timer when none does. */
@Composable
private fun Picks(
    minutes: Int,
    strength: StrengthPick?,
    picks: List<QuickPick>,
    actions: HomeActions,
    onLook: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    // The program's day is looked at by a place of its own, before the presets' from 0.
    Column(modifier) {
        GroupLabel(stringResource(Res.string.home_pick_by_time))
        // Five lengths on a phone's width: at a large font a label breaks over two lines rather than losing "min".
        SegmentedPicker(
            options = PICK_MINUTES,
            selected = minutes,
            label = { stringResource(Res.string.home_minutes, it) },
            onSelect = actions.onMinutes,
            check = false,
            maxLines = 2,
        )
        ListCard(Modifier.padding(top = Spacing.space8)) {
            strength?.let { strength ->
                StrengthRow(strength, onLook = { onLook(STRENGTH_PLACE) })
                if (picks.isNotEmpty()) RowDivider(Modifier.padding(start = Spacing.space4))
            }
            if (picks.isEmpty() && strength == null) {
                LinkRow(
                    stringResource(Res.string.home_no_pick),
                    stringResource(Res.string.home_no_pick_hint),
                    actions.onOpenTimer,
                )
            }
            picks.forEachIndexed { index, pick ->
                if (index > 0) RowDivider(Modifier.padding(start = Spacing.space4))
                PickRow(pick, onLook = { onLook(index) })
            }
        }
    }
}

/**
 * The program's next day, which fits: its name over its kind and day ("Strength · Day 3 of 16 · week 2"), about
 * how long, opening a look at it.
 */
@Composable
private fun StrengthRow(pick: StrengthPick, onLook: () -> Unit, modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    val name = programName(pick.day.program)
    val described = stringResource(Res.string.preview_open_cd, name)
    val detail = joined(listOf(stringResource(Res.string.history_kind_strength), programDayLine(pick.day)))
    Row(
        modifier
            .fillMaxWidth()
            .clickable(onClickLabel = described, onClick = onLook)
            .heightIn(min = Sizes.listRow)
            .padding(horizontal = Spacing.space16, vertical = Spacing.space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        // The accent, as Lift's sessions are marked everywhere.
        StripeMark(palette.accent, height = IntervalSizes.historyMarkHeight)
        Column(Modifier.weight(1f)) {
            Text(name, style = BellcrushTheme.type.label, color = palette.text)
            Text(detail, style = BellcrushTheme.type.meta, color = palette.textDim)
        }
        Text(
            stringResource(Res.string.home_minutes, pick.minutes),
            style = BellcrushTheme.type.value,
            color = palette.text,
        )
        Icon(BellcrushIcons.Chevron, null, tint = palette.textDim, modifier = Modifier.size(Sizes.chipIcon))
    }
}

/**
 * A preset or a flow that fits: its name over its kind and shape ("Conditioning · 20s on · 10s off · ×8",
 * "Mobility · 6 moves") and its length, opening a look at it before Start. The kind is written, not left to the
 * stripe's colour alone.
 */
@Composable
private fun PickRow(pick: QuickPick, onLook: () -> Unit, modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    val described = stringResource(Res.string.preview_open_cd, pick.preset.name)
    val kind = stringResource(
        if (pick.mobility) Res.string.history_kind_mobility else Res.string.history_kind_conditioning,
    )
    Row(
        modifier
            .fillMaxWidth()
            .clickable(onClickLabel = described, onClick = onLook)
            .heightIn(min = Sizes.listRow)
            .padding(horizontal = Spacing.space16, vertical = Spacing.space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        // A flow takes the rest mark, as mobility does on Train and in History.
        StripeMark(
            if (pick.mobility) palette.mobilityMark else CoachLight.paint,
            height = IntervalSizes.historyMarkHeight,
        )
        Column(Modifier.weight(1f)) {
            Text(pick.preset.name, style = BellcrushTheme.type.label, color = palette.text)
            // An interval preset's shape at a glance; a flow's moves are its words.
            val words = joined(listOf(kind, configDescription(pick.preset.config)))
            if (pick.mobility) {
                Text(words, style = BellcrushTheme.type.meta, color = palette.textDim)
            } else {
                WorkoutShape(pick.preset.config, words)
            }
        }
        Text(formatClock(pick.offeredSeconds), style = BellcrushTheme.type.value, color = palette.text)
        Icon(BellcrushIcons.Chevron, null, tint = palette.textDim, modifier = Modifier.size(Sizes.chipIcon))
    }
}

/** The preview's today, a Thursday, how far into its program the lift day is, and the minutes picked. */
private const val PREVIEW_TODAY = 20_741L
private const val PREVIEW_DAYS_DONE = 3
private const val PREVIEW_MINUTES = 20
private const val PREVIEW_KG = 24.0

/** Monday to Sunday, today a Thursday still to do: two days done before it, one missed, two more planned. */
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
        PREVIEW_TODAY - 3 + index,
        index + 1,
        12 + index,
        state,
        seconds,
        today = index == 3,
        planned = WorkoutKind.Strength.takeIf { state == DayState.Planned },
        liftSeconds = if (index == 0) seconds else 0,
        bellKg = PREVIEW_KG.takeIf { index == 0 },
    )
}

/** A week under way with [today] as it stands: three workouts of a goal of four, and the picks by time. */
private fun previewState(today: DayState, upNext: List<UpNextItem>, done: List<DoneStep>) = HomeUiState(
    week = PreviewWeek.map { if (it.today) it.copy(state = today) else it },
    weekGoal = WeekGoal(count = 3, lifts = 1, goal = 4, streak = Streak(current = 5, best = 7), mobility = 1),
    upNext = upNext,
    hasPlans = true,
    minutes = PREVIEW_MINUTES,
    picks = builtInPresets.fitting(PREVIEW_MINUTES, onTimer = IntervalConfig()),
    done = done,
    load = Load.Bell(kg = 24.0),
)

/** A training day: a flow done, the program's day to do now and a planned workout after it. */
@PreviewFormFactors
@Composable
private fun HomeScreenPreview() {
    val (tabata, hiit) = builtInPresets
    val flow = restDayFlow
    BellcrushTheme {
        HomeScreen(
            previewState(
                today = DayState.Done,
                upNext = listOfNotNull(
                    program(ProgramId.EasyStrength).dayAfter(PREVIEW_DAYS_DONE)?.let {
                        UpNextItem.Lift(PREVIEW_TODAY, HistoryDay.Today, it, planId = 1, minutes = 35)
                    },
                    UpNextItem.Planned(planId = 2, PREVIEW_TODAY, HistoryDay.Today, tabata.name, tabata.config),
                    UpNextItem.Planned(planId = 3, PREVIEW_TODAY + 1, HistoryDay.Tomorrow, hiit.name, hiit.config),
                ),
                done = listOf(DoneStep.Workout(flow.name, flow.config, elapsedSeconds = 310)),
            ),
            HomeActions(),
        )
    }
}

/** An interval day: the workout leads, its bars of work and rest across the poster. */
@PreviewFormFactors
@Composable
private fun HomeScreenIntervalDayPreview() {
    val swings = builtInPresets.first { it.name == "Swings on the minute" }
    val tabata = builtInPresets.first()
    BellcrushTheme {
        HomeScreen(
            previewState(
                today = DayState.Planned,
                upNext = listOf(
                    UpNextItem.Planned(planId = 2, PREVIEW_TODAY, HistoryDay.Today, swings.name, swings.config),
                    UpNextItem.Planned(planId = 3, PREVIEW_TODAY + 1, HistoryDay.Tomorrow, tabata.name, tabata.config),
                ),
                done = emptyList(),
            ),
            HomeActions(),
        )
    }
}

/** A rest day: nothing due or done today, and tomorrow's workout standing back. */
@PreviewFormFactors
@Composable
private fun HomeScreenRestDayPreview() {
    val hiit = builtInPresets[1]
    BellcrushTheme {
        HomeScreen(
            previewState(
                today = DayState.Rest,
                upNext = listOf(
                    UpNextItem.Planned(planId = 3, PREVIEW_TODAY + 1, HistoryDay.Tomorrow, hiit.name, hiit.config),
                ),
                done = emptyList(),
            ),
            HomeActions(),
        )
    }
}

/** A BJJ class day: pre-rolling mobility flow first over Start, then the class to log. */
@PreviewFormFactors
@Composable
private fun HomeScreenClassDayPreview() {
    val flow = flowBefore(Sport.Bjj)
    val hiit = builtInPresets[1]
    BellcrushTheme {
        HomeScreen(
            previewState(
                today = DayState.Planned,
                upNext = listOf(
                    UpNextItem.Flow(PREVIEW_TODAY, HistoryDay.Today, flow, Sport.Bjj, totalSeconds = 540),
                    UpNextItem.SportDay(planId = 2, PREVIEW_TODAY, HistoryDay.Today, Sport.Bjj),
                    UpNextItem.Planned(planId = 3, PREVIEW_TODAY + 2, HistoryDay.On("Sat"), hiit.name, hiit.config),
                ),
                done = emptyList(),
            ).copy(
                week = PreviewWeek.map { if (it.today) it.copy(sport = Sport.Bjj) else it },
                weekGoal = WeekGoal(count = 4, lifts = 2, goal = 4, streak = Streak(current = 6, best = 7)),
            ),
            HomeActions(),
        )
    }
}

/** Everything done for today with the week's goal met, and tomorrow's session waiting quietly below. */
@PreviewFormFactors
@Composable
private fun HomeScreenDonePreview() {
    val tabata = builtInPresets[0]
    BellcrushTheme {
        HomeScreen(
            previewState(
                today = DayState.Done,
                upNext = listOf(
                    UpNextItem.Planned(planId = 3, PREVIEW_TODAY + 1, HistoryDay.Tomorrow, tabata.name, tabata.config),
                ),
                done = listOf(DoneStep.Session("Easy Strength", elapsedSeconds = 1_620, bellKg = 24.0)),
            ).copy(
                weekGoal = WeekGoal(count = 4, lifts = 2, goal = 4, streak = Streak(current = 6, best = 7)),
            ),
            HomeActions(),
        )
    }
}

/** Everything done and nothing more due: the way to the plan, on the done day's poster. */
@PreviewFormFactors
@Composable
private fun HomeScreenNothingDuePreview() {
    BellcrushTheme {
        HomeScreen(
            previewState(
                today = DayState.Done,
                upNext = emptyList(),
                done = listOf(DoneStep.Session("Easy Strength", elapsedSeconds = 4_000)),
            ),
            HomeActions(),
        )
    }
}

/** A first workout done before there is any plan: the ways to make one, still on the poster. */
@PreviewFormFactors
@Composable
private fun HomeScreenDoneNoPlanPreview() {
    BellcrushTheme {
        HomeScreen(
            previewState(
                today = DayState.Done,
                upNext = emptyList(),
                done = listOf(DoneStep.Workout("Tabata", builtInPresets[0].config, elapsedSeconds = 240)),
            ).copy(hasPlans = false),
            HomeActions(),
        )
    }
}

/** Nothing planned yet: the empty card inviting the user to set up their week, over the picks by time. */
@PreviewFormFactors
@Composable
private fun HomeScreenEmptyPreview() {
    BellcrushTheme {
        HomeScreen(
            HomeUiState(
                week = PreviewWeek.map { it.copy(state = DayState.Rest, seconds = 0) },
                picks = builtInPresets.fitting(PREVIEW_MINUTES, onTimer = IntervalConfig()),
                minutes = PREVIEW_MINUTES,
            ),
            HomeActions(),
        )
    }
}
