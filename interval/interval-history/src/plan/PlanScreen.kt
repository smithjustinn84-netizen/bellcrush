@file:OptIn(ExperimentalLayoutApi::class)

package dev.justinsmith.bellcrush.plan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.justinsmith.bellcrush.history.ChipButton
import dev.justinsmith.bellcrush.history.HistoryDay
import dev.justinsmith.bellcrush.history.dayHeading
import dev.justinsmith.bellcrush.history.resources.Res
import dev.justinsmith.bellcrush.history.resources.common_joined
import dev.justinsmith.bellcrush.history.resources.history_streak
import dev.justinsmith.bellcrush.history.resources.history_week_conditioning
import dev.justinsmith.bellcrush.history.resources.history_week_sports
import dev.justinsmith.bellcrush.history.resources.history_week_strength
import dev.justinsmith.bellcrush.history.resources.notice_plan_removed
import dev.justinsmith.bellcrush.history.resources.notice_plan_removed_on
import dev.justinsmith.bellcrush.history.resources.notice_undo
import dev.justinsmith.bellcrush.history.resources.plan_add_on_date
import dev.justinsmith.bellcrush.history.resources.plan_add_weekday_cd
import dev.justinsmith.bellcrush.history.resources.plan_describe_cd
import dev.justinsmith.bellcrush.history.resources.plan_every_week
import dev.justinsmith.bellcrush.history.resources.plan_goal
import dev.justinsmith.bellcrush.history.resources.plan_goal_less_cd
import dev.justinsmith.bellcrush.history.resources.plan_goal_more_cd
import dev.justinsmith.bellcrush.history.resources.plan_goal_off
import dev.justinsmith.bellcrush.history.resources.plan_goal_text
import dev.justinsmith.bellcrush.history.resources.plan_one_offs
import dev.justinsmith.bellcrush.history.resources.plan_one_offs_empty
import dev.justinsmith.bellcrush.history.resources.plan_reminder
import dev.justinsmith.bellcrush.history.resources.plan_reminder_off
import dev.justinsmith.bellcrush.history.resources.plan_reminder_on
import dev.justinsmith.bellcrush.history.resources.plan_remove_cd
import dev.justinsmith.bellcrush.history.resources.plan_remove_on_cd
import dev.justinsmith.bellcrush.history.resources.plan_rest
import dev.justinsmith.bellcrush.history.resources.plan_routine
import dev.justinsmith.bellcrush.history.resources.plan_title
import dev.justinsmith.bellcrush.model.AppSettings
import dev.justinsmith.bellcrush.model.PlanWorkout
import dev.justinsmith.bellcrush.model.Sport
import dev.justinsmith.bellcrush.model.asPlan
import dev.justinsmith.bellcrush.platform.AskToShowNotifications
import dev.justinsmith.bellcrush.platform.days
import dev.justinsmith.bellcrush.timer.DAYS_PER_WEEK
import dev.justinsmith.bellcrush.timer.builtInPresets
import dev.justinsmith.bellcrush.timer.weekdayOf
import dev.justinsmith.bellcrush.ui.BackAction
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.BesideOrUnder
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.IconAction
import dev.justinsmith.bellcrush.ui.LinkRow
import dev.justinsmith.bellcrush.ui.ListCard
import dev.justinsmith.bellcrush.ui.LocalNotices
import dev.justinsmith.bellcrush.ui.NoticeAction
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.RepeatButton
import dev.justinsmith.bellcrush.ui.RollingText
import dev.justinsmith.bellcrush.ui.RowDivider
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.SwatchTile
import dev.justinsmith.bellcrush.ui.TabGrid
import dev.justinsmith.bellcrush.ui.TitledTile
import dev.justinsmith.bellcrush.ui.WeekdayForm
import dev.justinsmith.bellcrush.ui.bell.BellRack
import dev.justinsmith.bellcrush.ui.bell.CoachLight
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.bellcrush.ui.bell.RackBell
import dev.justinsmith.bellcrush.ui.bell.RackPlace
import dev.justinsmith.bellcrush.ui.field
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.bellcrush.ui.joined
import dev.justinsmith.bellcrush.ui.longestWordWidth
import dev.justinsmith.bellcrush.ui.rememberRising
import dev.justinsmith.bellcrush.ui.seam
import dev.justinsmith.bellcrush.ui.tile
import dev.justinsmith.bellcrush.ui.weekdayText
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.ProgramDay
import dev.justinsmith.lift.domain.ProgramId
import dev.justinsmith.lift.domain.program
import dev.justinsmith.lift.ui.field
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Resolves the plan's ViewModel and binds it to [PlanScreen]. */
@Composable
fun PlanRoute(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<PlanViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val notices = LocalNotices.current
    val undo = stringResource(Res.string.notice_undo)
    // Asked as the reminder is turned on, or on opening while it is, unless the app has asked before.
    if (state.reminder.on) AskToShowNotifications()
    PlanScreen(
        state = state,
        onBack = onBack,
        onStepGoal = viewModel::stepGoal,
        onPlanWeekly = viewModel::planWeekly,
        onPlanOnce = viewModel::planOnce,
        onPlanRoutine = viewModel::planDescribed,
        onRemove = { planId, removedText ->
            viewModel.removePlanned(planId)?.let { plan ->
                notices.show(removedText, NoticeAction(undo) { viewModel.restorePlanned(plan) })
            }
        },
        onSetReminder = viewModel::setReminder,
        modifier = modifier,
    )
}

// What the add sheet opens on: closed, a weekday's + (1 to 7), or a date.
private const val ADD_CLOSED = 0
private const val ADD_ON_DATE = -1

/**
 * The plan: the weekly goal's stepper, the reminder's time (its sheet sets it through [onSetReminder], null
 * turning it off), the routine as a row per weekday with its workouts and a + to add one, and the one-offs
 * still to come. Each planned workout comes off with its own remove button, which hands [onRemove] its id and
 * the line saying what went ("Removed Tabata from Monday").
 */
@Suppress("detekt.LongParameterList") // One callback per action, as the screen takes them.
@Composable
fun PlanScreen(
    state: PlanUiState,
    onBack: () -> Unit,
    onStepGoal: (Int) -> Unit,
    onPlanWeekly: (PlanWorkout, Set<Int>) -> Unit,
    onPlanOnce: (PlanWorkout, Long) -> Unit,
    onPlanRoutine: (DescribedRoutine) -> Unit,
    onRemove: (planId: Long, removedText: String) -> Unit,
    onSetReminder: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var adding by rememberSaveable { mutableIntStateOf(ADD_CLOSED) }
    // Whether that sheet opens on the program's days, from the program's own card.
    var placing by rememberSaveable { mutableStateOf(false) }
    var describing by rememberSaveable { mutableStateOf(false) }
    var editingReminder by rememberSaveable { mutableStateOf(false) }
    // One column on a phone; wider, the routine beside the goal and the one-offs.
    TabGrid(
        stringResource(Res.string.plan_title),
        modifier,
        navigation = { BackAction(onBack) },
        actions = {
            IconAction(BellcrushIcons.Describe, stringResource(Res.string.plan_describe_cd), { describing = true })
        },
    ) {
        // Nothing until the first state is built, rather than an empty plan for a moment.
        if (state.loading) return@TabGrid
        // Short of days for the program followed, that leads: it is the one thing here to put right.
        val place = {
            placing = true
            adding = state.routine.firstOrNull { it.plans.isEmpty() }?.weekday ?: state.todayWeekday
        }
        if (state.unplaced) programItem(state, place)
        item(key = "goal") { GoalCard(state, onStepGoal, Modifier.seam()) }
        item(key = "reminder") {
            ReminderCard(state.reminder, { editingReminder = true }, Modifier.seam())
        }
        if (!state.unplaced) programItem(state, place)
        item(key = "routine") {
            val dayWidth = weekdayColumn()
            TitledTile(stringResource(Res.string.plan_routine), Modifier.seam(), note = routineCaption(state)) {
                Column(
                    Modifier.background(BellcrushTheme.palette.background),
                    verticalArrangement = Arrangement.spacedBy(Sizes.seam),
                ) {
                    state.routine.forEach { day ->
                        RoutineRow(day, dayWidth, onAdd = { adding = day.weekday }, onRemove = onRemove)
                    }
                }
            }
        }
        item(key = "oneOffs") {
            OneOffsSection(
                state.oneOffs,
                onAdd = { adding = ADD_ON_DATE },
                onRemove = onRemove,
                modifier = Modifier.seam(),
            )
        }
    }
    if (adding != ADD_CLOSED) {
        AddToPlanSheet(
            choices = state.choices,
            days = state.days,
            onPlanWeekly = onPlanWeekly,
            onPlanOnce = onPlanOnce,
            onDismiss = {
                adding = ADD_CLOSED
                placing = false
            },
            repeat = if (adding == ADD_ON_DATE) PlanRepeat.Once else PlanRepeat.Weekly,
            weekday = if (adding == ADD_ON_DATE) state.todayWeekday else adding,
            lift = LiftChoices(state.programDay),
            sports = true,
            startOnLift = placing,
        )
    }
    if (describing) DescribeRoutineSheet(state, onPlanRoutine, onDismiss = { describing = false })
    if (editingReminder) ReminderSheet(state.reminder, onSetReminder, onDismiss = { editingReminder = false })
}

/** The one-offs still to come under their label and "Add on a date", or a line saying there are none. */
@Composable
private fun OneOffsSection(
    oneOffs: List<OneOff>,
    onAdd: () -> Unit,
    onRemove: (Long, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    TitledTile(
        stringResource(Res.string.plan_one_offs),
        modifier,
        trailing = { ChipButton(stringResource(Res.string.plan_add_on_date), onAdd) },
    ) {
        if (oneOffs.isEmpty()) {
            Text(
                stringResource(Res.string.plan_one_offs_empty),
                style = BellcrushTheme.type.meta,
                color = BellcrushTheme.palette.textDim,
                modifier = Modifier.padding(start = Spacing.space16, end = Spacing.space16, bottom = Spacing.space16),
            )
        }
        oneOffs.forEachIndexed { index, oneOff ->
            if (index > 0) RowDivider()
            OneOffRow(oneOff, onRemove)
        }
    }
}

/** The reminder: its time on days with a workout planned, or how to set one; tapping opens its sheet. */
@Composable
private fun ReminderCard(reminder: ReminderUi, onEdit: () -> Unit, modifier: Modifier = Modifier) {
    ListCard(modifier) {
        LinkRow(
            stringResource(Res.string.plan_reminder),
            if (reminder.on) {
                stringResource(Res.string.plan_reminder_on, reminder.text)
            } else {
                stringResource(Res.string.plan_reminder_off)
            },
            onClick = onEdit,
        )
    }
}

/**
 * The weekly goal, as the bells it asks for: one for each day, the last of them awake, beside the stepper that sets it,
 * over what counts and the streak while there is one.
 */
@Composable
private fun GoalCard(state: PlanUiState, onStepGoal: (Int) -> Unit, modifier: Modifier = Modifier) {
    val goal = state.goal
    val coach = LocalCoach.current
    val field = CoachLight.night
    Column(
        modifier.fillMaxWidth().field(field).padding(Spacing.space16),
        verticalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        Text(
            stringResource(Res.string.plan_goal),
            style = BellcrushTheme.type.title,
            color = field.ink,
            modifier = Modifier.semantics { heading() },
        )
        BesideOrUnder(
            main = {
                BellRack(
                    List(goal ?: DAYS_PER_WEEK) { day ->
                        val place = when (day) {
                            in 0..<(goal ?: 0) - 1 -> RackPlace.Lifted
                            (goal ?: 0) - 1 -> RackPlace.Next
                            else -> RackPlace.Ahead
                        }
                        RackBell(coach, place)
                    },
                    ink = field.ink,
                )
            },
            trailing = { GoalStepper(goal, field, onStepGoal) },
            gap = Spacing.space16,
            under = isLargeText(),
        )
        val streak = state.streak.takeIf { goal != null && it > 0 }
            ?.let { pluralStringResource(Res.plurals.history_streak, it, it) }
        Text(
            streak?.let { stringResource(Res.string.common_joined, stringResource(Res.string.plan_goal_text), it) }
                ?: stringResource(Res.string.plan_goal_text),
            style = BellcrushTheme.type.meta,
            color = field.dim,
        )
    }
}

/** The goal between − and +, "Off" below one. */
@Composable
private fun GoalStepper(goal: Int?, field: Field, onStepGoal: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.space8)) {
        RepeatButton(
            "−",
            stringResource(Res.string.plan_goal_less_cd),
            enabled = goal != null,
            onStep = { onStepGoal(-1) },
            modifier = Modifier.size(Sizes.segment),
        )
        Box(
            Modifier.width(Sizes.pillWidth).semantics { liveRegion = LiveRegionMode.Polite },
            contentAlignment = Alignment.Center,
        ) {
            RollingText(
                goal?.toString() ?: stringResource(Res.string.plan_goal_off),
                rising = rememberRising(goal ?: 0),
                style = BellcrushTheme.type.stat,
                color = if (goal == null) field.dim else field.ink,
            )
        }
        RepeatButton(
            "+",
            stringResource(Res.string.plan_goal_more_cd),
            enabled = goal == null || goal < AppSettings.WEEKLY_GOAL_RANGE.last,
            onStep = { onStepGoal(1) },
            modifier = Modifier.size(Sizes.segment),
        )
    }
}

/** The width the routine's day names share: a touch target's, or the widest name's where large text makes it more. */
@Composable
private fun weekdayColumn(): Dp {
    val widest = (1..DAYS_PER_WEEK).maxOf {
        longestWordWidth(weekdayText(it, WeekdayForm.Short), BellcrushTheme.type.section)
    }
    return maxOf(Sizes.pillHeight, with(LocalDensity.current) { widest.toDp() })
}

/** A weekday: its short name, a block per workout planned on it every week, and +; a day with none rests. */
@Composable
private fun RoutineRow(day: RoutineDay, dayWidth: Dp, onAdd: () -> Unit, onRemove: (Long, String) -> Unit) {
    val palette = BellcrushTheme.palette
    val dayName = weekdayText(day.weekday)
    Row(
        Modifier.fillMaxWidth().heightIn(
            min = Sizes.listRow,
        ).tile().padding(start = Spacing.space16, end = Spacing.space4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space8),
    ) {
        Text(
            weekdayText(day.weekday, WeekdayForm.Short),
            style = BellcrushTheme.type.section,
            color = if (day.plans.isEmpty()) palette.textDim else palette.text,
            modifier = Modifier.width(dayWidth).semantics { contentDescription = dayName },
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Sizes.seam)) {
            if (day.plans.isEmpty()) {
                Text(
                    stringResource(Res.string.plan_rest),
                    style = BellcrushTheme.type.meta,
                    color = palette.textDim,
                    modifier = Modifier.padding(start = Spacing.space12),
                )
            }
            day.plans.forEach { plan ->
                val name = planName(plan.workout)
                val removed = stringResource(Res.string.notice_plan_removed_on, name, dayName)
                PlanBlock(plan, stringResource(Res.string.plan_remove_on_cd, name, dayName)) {
                    onRemove(plan.planId, removed)
                }
            }
        }
        IconAction(BellcrushIcons.Add, stringResource(Res.string.plan_add_weekday_cd, dayName), onAdd)
    }
}

/**
 * The routine's caption: "Every week", then what it plans by kind once it holds more than interval workouts,
 * "3 strength · 2 conditioning · 2 sport days".
 */
@Composable
private fun routineCaption(state: PlanUiState): String {
    val mixed = state.routineLifts > 0 || state.routineSports > 0
    val parts = listOfNotNull(
        stringResource(Res.string.plan_every_week),
        state.routineLifts.takeIf { it > 0 }?.let { stringResource(Res.string.history_week_strength, it) },
        state.routineIntervals.takeIf { it > 0 && mixed }
            ?.let { stringResource(Res.string.history_week_conditioning, it) },
        state.routineSports.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.history_week_sports, it, it) },
    )
    return joined(parts)
}

@Composable
private fun OneOffRow(oneOff: OneOff, onRemove: (Long, String) -> Unit) {
    val plan = oneOff.entry
    val name = planName(plan.workout)
    val removed = stringResource(Res.string.notice_plan_removed, name)
    SwatchTile(
        plan.ground,
        name,
        detail = joined(listOfNotNull(dayHeading(oneOff.day), blockDetail(plan))),
        art = {
            Box(Modifier.align(Alignment.Center)) { PlanArt(plan, plan.ground) }
        },
    ) {
        IconAction(
            BellcrushIcons.Close,
            stringResource(Res.string.plan_remove_cd, name, dayHeading(oneOff.day)),
            { onRemove(plan.planId, removed) },
            haptic = HapticFeedbackType.SegmentTick,
        )
    }
}

/** The preview's today, a Thursday the 15th, and how far into its program the lift days are. */
private const val PREVIEW_TODAY = 20_741L
private const val PREVIEW_DAYS_DONE = 3

/** What the preview's routine holds on each weekday, Monday first; the weekdays left out rest. */
private val PreviewRoutine: Map<Int, PlanEntry> = mapOf(
    1 to PlanEntry(1, builtInPresets[0].asPlan()),
    2 to PlanEntry(2, PlanWorkout.SportDay(Sport.Bjj)),
    3 to PlanEntry(3, PlanWorkout.Lift.ProgramDay, programDay = PREVIEW_DAYS_DONE + 1, load = Load.Bell(24.0)),
    4 to PlanEntry(4, PlanWorkout.SportDay(Sport.Bjj)),
    6 to PlanEntry(5, PlanWorkout.Lift.ProgramDay, programDay = PREVIEW_DAYS_DONE + 2, load = Load.Bell(24.0)),
)

@PreviewFormFactors
@Composable
private fun PlanScreenPreview() {
    val hiit = builtInPresets[1]
    val state = PlanUiState(
        goal = 4,
        streak = 5,
        routine = (1..7).map { RoutineDay(it, listOfNotNull(PreviewRoutine[it])) },
        oneOffs = listOf(OneOff(PlanEntry(6, hiit.asPlan()), PREVIEW_TODAY + 1, HistoryDay.Tomorrow)),
        choices = builtInPresets.map { PlanChoice(it) },
        days = (0 until 14).map { DayChoice(PREVIEW_TODAY + it, weekdayOf(PREVIEW_TODAY + it), 15 + it) },
        todayWeekday = 4,
        today = PREVIEW_TODAY,
        reminder = ReminderUi(
            on = true,
            minuteOfDay = 7 * 60,
            text = "7:00 AM",
            picks = REMINDER_PICKS.map { ReminderPick(it, "${it / 60}:00") },
        ),
        programDay = program(ProgramId.EasyStrength).dayAfter(PREVIEW_DAYS_DONE),
        programLoad = Load.Bell(24.0),
        programWeekdays = 2,
        routineLifts = 2,
        routineIntervals = 1,
        routineSports = 2,
    )
    BellcrushTheme {
        PlanScreen(
            state = state,
            onBack = {},
            onStepGoal = {},
            onPlanWeekly = { _, _ -> },
            onPlanOnce = { _, _ -> },
            onPlanRoutine = {},
            onRemove = { _, _ -> },
            onSetReminder = {},
        )
    }
}
