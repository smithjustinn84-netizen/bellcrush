package dev.justinsmith.bellcrush.today

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.justinsmith.bellcrush.history.StartPreview
import dev.justinsmith.bellcrush.history.UpNextItem
import dev.justinsmith.bellcrush.history.preview
import dev.justinsmith.bellcrush.history.shortDay
import dev.justinsmith.bellcrush.timer.Flow
import dev.justinsmith.bellcrush.today.LeadActions
import dev.justinsmith.bellcrush.today.resources.Res
import dev.justinsmith.bellcrush.today.resources.history_edit_plan
import dev.justinsmith.bellcrush.today.resources.history_empty_plan
import dev.justinsmith.bellcrush.today.resources.history_start
import dev.justinsmith.bellcrush.today.resources.home_about_minutes
import dev.justinsmith.bellcrush.today.resources.home_done_text
import dev.justinsmith.bellcrush.today.resources.home_done_title
import dev.justinsmith.bellcrush.today.resources.home_done_today
import dev.justinsmith.bellcrush.today.resources.home_easier_title
import dev.justinsmith.bellcrush.today.resources.home_easier_what
import dev.justinsmith.bellcrush.today.resources.home_empty_line
import dev.justinsmith.bellcrush.today.resources.home_empty_title
import dev.justinsmith.bellcrush.today.resources.home_follow_program
import dev.justinsmith.bellcrush.today.resources.home_lift_me
import dev.justinsmith.bellcrush.today.resources.home_minutes_unit
import dev.justinsmith.bellcrush.today.resources.home_not_today
import dev.justinsmith.bellcrush.today.resources.home_rest_until
import dev.justinsmith.bellcrush.today.resources.home_setup
import dev.justinsmith.bellcrush.today.resources.home_spare
import dev.justinsmith.bellcrush.today.resources.home_title
import dev.justinsmith.bellcrush.today.resources.notice_program_put_off
import dev.justinsmith.bellcrush.today.resources.preview_open_cd
import dev.justinsmith.bellcrush.today.resources.sport_log_it
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.FieldLink
import dev.justinsmith.bellcrush.ui.FieldSlab
import dev.justinsmith.bellcrush.ui.FieldToggle
import dev.justinsmith.bellcrush.ui.JoinedText
import dev.justinsmith.bellcrush.ui.Poster
import dev.justinsmith.bellcrush.ui.SettingsAction
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.StartButton
import dev.justinsmith.bellcrush.ui.WeekdayForm
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.GripStage
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.bellcrush.ui.bell.Moment
import dev.justinsmith.bellcrush.ui.bell.Said
import dev.justinsmith.bellcrush.ui.bell.SetOnStage
import dev.justinsmith.bellcrush.ui.bell.StageCaption
import dev.justinsmith.bellcrush.ui.bell.StageLight
import dev.justinsmith.bellcrush.ui.bell.StagePoster
import dev.justinsmith.bellcrush.ui.bell.StageShare
import dev.justinsmith.bellcrush.ui.bell.bellLine
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.bellcrush.ui.minutesTrained
import dev.justinsmith.bellcrush.ui.weekdayText
import dev.justinsmith.bellcrush.ui.wholeMinutes
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.ui.field
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import org.jetbrains.compose.resources.stringResource

// What Today opens on: the coach, standing on the minutes of what there is to do, or asleep on what the day came to.
// Strength is told by the bell it is done with, everything else by the coach.

/** What stands on Today's stage, and whether the day is over for it. */
@Immutable
private class DayOnStage(val set: SetOnStage, val asleep: Boolean) {
    /** Whether a number stands on it, to be told what it counts. */
    val counts: Boolean get() = set.figures.isNotEmpty()
}

/** The bell for [load]: the one the day is done with, where that is a bell. */
@Composable
internal fun bellFor(load: Load?): BellBody = (load as? Load.Bell)?.let { BellBody(it.kg) } ?: LocalCoach.current

/** The day as the bell stands on it: today's minutes, or the time it took; nothing where there is none to say. */
@Composable
private fun dayOnStage(state: HomeUiState, plan: TodayPlan): DayOnStage {
    val lead = plan.featured
    val coach = LocalCoach.current
    val load = state.load.takeIf { lead is UpNextItem.Lift }
    fun on(figures: String, asleep: Boolean, bell: BellBody = coach) =
        DayOnStage(SetOnStage(Unit, bell, figures), asleep)
    return when {
        lead is UpNextItem.SportDay -> on("", asleep = true)

        lead != null -> DayOnStage(
            SetOnStage(
                Unit,
                bellFor(load),
                lead.stageMinutes?.toString().orEmpty(),
                pair = load.isPair,
            ),
            asleep = false,
        )

        plan.done.isNotEmpty() -> plan.done.sumOf { it.seconds }.let { total ->
            val figures = if (total > 0) minutesTrained(total).toString() else ""
            on(figures, asleep = true, bell = plan.done.bellKg?.let(::BellBody) ?: coach)
        }

        plan.resting || state.hasPlans -> on("", asleep = true)

        else -> on(state.minutes.toString(), asleep = false)
    }
}

/** How long a step takes, in whole minutes; null for a session nobody has timed. */
internal val UpNextItem.stageMinutes: Int?
    get() = when (this) {
        is UpNextItem.Lift -> minutes
        is UpNextItem.Planned -> wholeMinutes(config.totalSeconds)
        is UpNextItem.Flow -> wholeMinutes(totalSeconds)
        is UpNextItem.SportDay -> null
    }

/** Whether a set is done with a bell in each hand. */
internal val Load?.isPair: Boolean get() = (this as? Load.Bell)?.double == true

internal val DoneStep.seconds: Int
    get() = when (this) {
        is DoneStep.Workout -> elapsedSeconds
        is DoneStep.Session -> elapsedSeconds
        is DoneStep.SportLogged -> 0
    }

/** What Today opens on, whatever the day comes to; null until there is a day to speak of. */
@Composable
internal fun todayPoster(
    state: HomeUiState,
    plan: TodayPlan,
    note: CoachNote?,
    actions: HomeActions,
    onLook: () -> Unit,
): Poster? {
    if (state.loading) return null
    val day = dayOnStage(state, plan)
    val unit = stringResource(Res.string.home_minutes_unit).takeIf { day.counts }
    val lead = plan.featured
    val light = if (day.asleep) StageLight.night(day.set.body) else StageLight.day(day.set.body)
    // On a taxed day the easier plan is on unless switched off; the bell picked up starts what Start would.
    var eased by rememberSaveable { mutableStateOf(true) }
    val easier = state.easier && lead.canEase
    val start = lead?.takeUnless { it is UpNextItem.SportDay }?.let { { actions.start(it, easier && eased) } }
    var asked by remember(lead) { mutableStateOf(false) }
    return Poster(light.field) { insets ->
        StagePoster(
            day.set.body,
            insets,
            stage = { head, modifier ->
                GripStage(
                    day.set,
                    day.asleep,
                    head,
                    modifier,
                    onTap = { asked = true },
                    onLift = start,
                )
            },
            night = day.asleep,
            share = if (lead != null) StageShare.WHOLE else StageShare.QUIET,
            clear = Spacing.space8,
            bar = { DayBar(state, light.field, actions) },
        ) {
            if (lead == null) {
                DayWords(state, plan, note, unit, light.field, actions)
            } else {
                val line = when {
                    asked && start != null -> stringResource(Res.string.home_lift_me)
                    else -> leadLine(note, day.set.body, state.today)
                }
                LeadWords(lead, line, unit, light.field, plan.spare(lead), lead.preview()?.let { onLook })
                if (easier) {
                    FieldToggle(
                        stringResource(Res.string.home_easier_title),
                        stringResource(Res.string.home_easier_what),
                        checked = eased,
                        field = light.field,
                        onToggle = { eased = !eased },
                        modifier = Modifier.padding(top = Spacing.space16),
                    )
                }
                LeadActions(lead, light.field, easier && eased, start, actions)
            }
        }
    }
}

/** Whether there is a day of the program to make easier, and not one begun already. */
private val UpNextItem?.canEase: Boolean get() = this is UpNextItem.Lift && !resume && programDay != null

private val HomeUiState.today: Long get() = week.firstOrNull { it.today }?.epochDay ?: 0

/** The day by its name, and the way to Settings: the two ends of the bar, either side of the bell's handle. */
@Composable
private fun DayBar(state: HomeUiState, field: Field, actions: HomeActions) {
    val weekday = state.week.firstOrNull { it.today }?.weekday
    // Short, so it stays clear of the handle; said whole.
    val said = weekday?.let { weekdayText(it) } ?: stringResource(Res.string.home_title)
    Text(
        weekday?.let { weekdayText(it, WeekdayForm.Short) } ?: stringResource(Res.string.home_title),
        style = BellcrushTheme.type.section,
        color = field.ink,
        modifier = Modifier.semantics {
            heading()
            contentDescription = said
        },
    )
    // In large text the stage gives the words its room, and the shadow comes up as far as the bar.
    SettingsAction(actions.onOpenSettings, tint = field.ink, ground = field.slab.takeIf { isLargeText() })
}

/** What the bell says of the day's work: what the coach has to say of it, or in its own words, by the day. */
@Composable
private fun leadLine(note: CoachNote?, body: BellBody, today: Long): String =
    note?.let { coachText(it) } ?: bellLine(body.temper, Moment.Today, today.toInt())

/** What the step is, by its name, what the bell has to say of it, and what is in it. */
@Suppress("detekt.LongParameterList") // One step and the words for it.
@Composable
private fun LeadWords(
    item: UpNextItem,
    line: String,
    unit: String?,
    field: Field,
    spare: Boolean,
    onLook: (() -> Unit)?,
) {
    val described = stringResource(Res.string.preview_open_cd, upNextTitle(item))
    val tap = if (onLook != null) Modifier.clickable(onClickLabel = described, onClick = onLook) else Modifier
    Column(Modifier.fillMaxWidth().then(tap)) {
        // A flow says what it comes before, and the program's day beside a class that it is for spare time.
        val over = when {
            spare -> stringResource(Res.string.home_spare)
            item is UpNextItem.Flow -> upNextCaption(item)
            else -> null
        }
        over?.let {
            Text(it, Modifier.padding(bottom = Spacing.space4), style = BellcrushTheme.type.label, color = field.ink)
        }
        SpokenTitle(upNextTitle(item), line, field, unit)
        Row(Modifier.padding(top = Spacing.space8), verticalAlignment = Alignment.CenterVertically) {
            JoinedText(
                upNextDetail(item, withLength = false, withLifts = false),
                style = BellcrushTheme.type.body,
                color = field.ink,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (onLook != null) {
                Icon(BellcrushIcons.Chevron, null, tint = field.ink, modifier = Modifier.size(Sizes.icon))
            }
        }
    }
}

/**
 * [title], small beside the [unit] of the number over it, and what the bell has to say of it, large; with nothing said
 * the title is what the page says.
 */
@Composable
private fun SpokenTitle(title: String, line: String?, field: Field, unit: String? = null) {
    if (line == null && unit == null) {
        Said(title, field.ink, Modifier.semantics { heading() })
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.space8)) {
        StageCaption(title, field.ink, Modifier.fillMaxWidth(), unit)
        line?.let { Said(it, field.ink) }
    }
}

/** Starts [item], as its own button and its bell picked up do; [eased] for the program's day on a taxed one. */
private fun HomeActions.start(item: UpNextItem, eased: Boolean) = when (item) {
    is UpNextItem.Planned -> onStart(item.name, item.config)

    // Started as any workout is, and known for the flow it is by its shape.
    is UpNextItem.Flow -> onStart(item.flow.name, item.flow.config)

    is UpNextItem.Lift -> {
        val program = item.programDay?.program?.key
        if (eased && program != null) onStartLiftEasier(program) else onStartLift(program.takeUnless { item.resume })
    }

    is UpNextItem.SportDay -> Unit
}

/**
 * The step's own button, named for what it does and saying how long it runs: "Start", "Start day 3", "Start day 3,
 * easier", "Resume session", "Log it"; and under it the way to put it off.
 */
@Composable
private fun ColumnScope.LeadActions(
    item: UpNextItem,
    field: Field,
    eased: Boolean,
    onStart: (() -> Unit)?,
    actions: HomeActions,
) {
    val button = Modifier.fillMaxWidth().padding(top = Spacing.space16)
    if (item is UpNextItem.SportDay) {
        FieldSlab(stringResource(Res.string.sport_log_it), logSport(item.sport, actions), field, button)
    } else {
        val lift = item as? UpNextItem.Lift
        StartButton(
            onStart ?: {},
            button,
            label = lift?.let { liftStartLabel(it, it.programDay.takeUnless { _ -> it.resume }, eased) }
                ?: stringResource(Res.string.history_start),
            trailing = lift?.minutes?.let { stringResource(Res.string.home_about_minutes, it) } ?: upNextLength(item),
            color = field.ink,
        )
    }
    val planId = item.movablePlan
    val putOff = stringResource(Res.string.notice_program_put_off, upNextTitle(item))
    val notToday = when {
        planId != null -> ({ actions.onNotToday(planId) })

        // The program's day with no plan has no day to move: it is put off to tomorrow.
        item.isProgramUnplanned -> ({ actions.onPutOffProgram(putOff) })

        else -> null
    }
    notToday?.let {
        FieldLink(
            stringResource(Res.string.home_not_today),
            it,
            field,
            Modifier.align(Alignment.CenterHorizontally).padding(top = Spacing.space4),
        )
    }
}

/**
 * A day with nothing to start, and how it stands: everything it asked for done, nothing asked of it, or nothing planned
 * yet. With nothing coming after it, the way to the plan, or the ways to make one.
 */
@Composable
private fun DayWords(
    state: HomeUiState,
    plan: TodayPlan,
    note: CoachNote?,
    unit: String?,
    field: Field,
    actions: HomeActions,
) {
    val coach = LocalCoach.current
    val next = plan.next
    when {
        plan.done.isNotEmpty() -> {
            SpokenTitle(stringResource(Res.string.home_done_today), note?.let { coachText(it) }, field, unit)
            when {
                next != null -> Unit
                state.hasPlans -> EditPlan(field, actions)
                else -> WaysToPlan(field, actions)
            }
        }

        plan.resting && next != null -> {
            val until = shortDay(next.day, next.epochDay, midSentence = true, form = WeekdayForm.Name)
            SpokenTitle(stringResource(Res.string.home_rest_until, until), note?.let { coachText(it) }, field)
        }

        state.hasPlans -> {
            SpokenTitle(stringResource(Res.string.home_done_title), bellLine(coach.temper, Moment.Held), field, unit)
            Text(
                stringResource(Res.string.home_done_text),
                Modifier.padding(top = Spacing.space8),
                style = BellcrushTheme.type.body,
                color = field.ink,
            )
            EditPlan(field, actions)
        }

        else -> {
            SpokenTitle(
                stringResource(Res.string.home_empty_title),
                stringResource(Res.string.home_empty_line),
                field,
                unit,
            )
            WaysToPlan(field, actions)
        }
    }
}

@Composable
private fun EditPlan(field: Field, actions: HomeActions) = FieldSlab(
    stringResource(Res.string.history_edit_plan),
    actions.onPlan,
    field,
    Modifier.fillMaxWidth().padding(top = Spacing.space16),
)

/** Set up's questions, and beside them the plan made by hand and a program to follow. */
@Composable
private fun WaysToPlan(field: Field, actions: HomeActions) {
    val wide = Modifier.fillMaxWidth()
    FieldSlab(stringResource(Res.string.home_setup), actions.onSetup, field, wide.padding(top = Spacing.space16))
    FlowRow(wide.padding(top = Spacing.space4), horizontalArrangement = Arrangement.SpaceBetween) {
        FieldLink(stringResource(Res.string.history_empty_plan), actions.onPlan, field)
        FieldLink(stringResource(Res.string.home_follow_program), actions.onPrograms, field)
    }
}

/** Whether what is up next can be looked at before Start. */
internal val UpNextItem.look: StartPreview? get() = preview()
