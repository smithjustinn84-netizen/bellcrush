package dev.justinsmith.bellcrush.today

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import dev.justinsmith.bellcrush.history.UpNextItem
import dev.justinsmith.bellcrush.history.UpNextLater
import dev.justinsmith.bellcrush.history.preview
import dev.justinsmith.bellcrush.history.shortDay
import dev.justinsmith.bellcrush.history.upNextFigure
import dev.justinsmith.bellcrush.history.upNextMeta
import dev.justinsmith.bellcrush.history.upNextName
import dev.justinsmith.bellcrush.model.Sport
import dev.justinsmith.bellcrush.plan.sportTitle
import dev.justinsmith.bellcrush.timer.Activity
import dev.justinsmith.bellcrush.timer.SparringSetup
import dev.justinsmith.bellcrush.timer.formatClock
import dev.justinsmith.bellcrush.timer.isSparring
import dev.justinsmith.bellcrush.timer.restDayFlow
import dev.justinsmith.bellcrush.today.resources.Res
import dev.justinsmith.bellcrush.today.resources.history_kind_conditioning
import dev.justinsmith.bellcrush.today.resources.history_kind_mobility
import dev.justinsmith.bellcrush.today.resources.history_kind_sparring
import dev.justinsmith.bellcrush.today.resources.history_kind_strength
import dev.justinsmith.bellcrush.today.resources.history_lift_any
import dev.justinsmith.bellcrush.today.resources.history_lift_session
import dev.justinsmith.bellcrush.today.resources.history_start
import dev.justinsmith.bellcrush.today.resources.history_up_next
import dev.justinsmith.bellcrush.today.resources.home_do_it_now
import dev.justinsmith.bellcrush.today.resources.home_do_it_today
import dev.justinsmith.bellcrush.today.resources.home_done_cd
import dev.justinsmith.bellcrush.today.resources.home_minutes
import dev.justinsmith.bellcrush.today.resources.home_rest_move
import dev.justinsmith.bellcrush.today.resources.home_resume_session
import dev.justinsmith.bellcrush.today.resources.home_spare
import dev.justinsmith.bellcrush.today.resources.home_sparring
import dev.justinsmith.bellcrush.today.resources.home_sparring_caption
import dev.justinsmith.bellcrush.today.resources.home_sparring_set
import dev.justinsmith.bellcrush.today.resources.preview_open_cd
import dev.justinsmith.bellcrush.today.resources.sport_counts
import dev.justinsmith.bellcrush.today.resources.sport_log_it
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.ExerciseRep
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.Fields
import dev.justinsmith.bellcrush.ui.PoseSwatch
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.SwatchTile
import dev.justinsmith.bellcrush.ui.WeekdayForm
import dev.justinsmith.bellcrush.ui.WorkoutSwatch
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.bellcrush.ui.bell.StageStill
import dev.justinsmith.bellcrush.ui.joined
import dev.justinsmith.bellcrush.ui.minutesTrained
import dev.justinsmith.bellcrush.ui.poseRep
import dev.justinsmith.bellcrush.ui.rep
import dev.justinsmith.bellcrush.ui.swatchDetail
import dev.justinsmith.bellcrush.ui.tile
import dev.justinsmith.bellcrush.ui.workoutDescription
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.program
import dev.justinsmith.lift.ui.blockLine
import dev.justinsmith.lift.ui.demo.FigureStrip
import dev.justinsmith.lift.ui.demo.StripFigure
import dev.justinsmith.lift.ui.demo.rep
import dev.justinsmith.lift.ui.estimateLine
import dev.justinsmith.lift.ui.liftName
import dev.justinsmith.lift.ui.programDayLine
import kotlinx.coroutines.flow.onStart
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.seconds

// The rest of the day under Today's poster, a tile each: what comes after the lead, what is done, and what can wait.

/**
 * A step after the first: its name over what it is, with a quiet button of its own. The program's day stood back
 * behind a class ([spare]) says it is for spare time, and is done now from "Do it now".
 */
@Composable
internal fun LaterTile(
    item: UpNextItem,
    spare: Boolean,
    load: Load?,
    actions: HomeActions,
    modifier: Modifier = Modifier,
) {
    SwatchTile(
        item.swatch,
        upNextName(item),
        modifier,
        caption = stringResource(Res.string.home_spare).takeIf { spare },
        detail = when (item) {
            is UpNextItem.SportDay -> stringResource(Res.string.sport_counts)

            is UpNextItem.Lift -> item.programDay?.let { day ->
                joined(listOfNotNull(item.minutes?.let { estimateLine(it) }, programDayLine(day)))
            } ?: stringResource(Res.string.history_lift_any)

            is UpNextItem.Planned -> swatchDetail(item.config)

            is UpNextItem.Flow -> workoutDescription(item.flow.config)
        },
        art = { StepSwatch(item, load) },
    ) {
        when (item) {
            is UpNextItem.SportDay -> QuietSlab(Res.string.sport_log_it, logSport(item.sport, actions))

            is UpNextItem.Lift -> QuietSlab(
                when {
                    item.resume -> Res.string.home_resume_session
                    spare -> Res.string.home_do_it_now
                    else -> Res.string.history_start
                },
                { actions.onStartLift(item.programDay?.program?.key.takeUnless { item.resume }) },
            )

            is UpNextItem.Planned -> QuietSlab(Res.string.history_start, { actions.onStart(item.name, item.config) })

            is UpNextItem.Flow ->
                QuietSlab(Res.string.history_start, { actions.onStart(item.flow.name, item.flow.config) })
        }
    }
}

/**
 * What comes after today, with nothing left to today: named under its day, opening a look at it, with a quiet
 * button to do it today all the same, and the one thing after it. The program's day stood back behind a class
 * already logged ([waiting]) is today's still, for spare time. A sport's day has no button: it is logged on its day.
 */
@Composable
internal fun NextTile(
    next: UpNextItem,
    later: List<UpNextItem>,
    waiting: Boolean,
    load: Load?,
    actions: HomeActions,
    onLook: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        SwatchTile(
            next.swatch,
            upNextName(next),
            caption = if (waiting) {
                stringResource(Res.string.home_spare)
            } else {
                stringResource(
                    Res.string.history_up_next,
                    shortDay(next.day, next.epochDay, form = WeekdayForm.Name),
                )
            },
            detail = if (next is UpNextItem.Planned) {
                swatchDetail(next.config)
            } else {
                joined(listOfNotNull(upNextMeta(next), upNextFigure(next)))
            },
            onClick = next.preview()?.let { onLook },
            onClickLabel = stringResource(Res.string.preview_open_cd, upNextName(next)),
            art = { StepSwatch(next, load) },
        ) {
            val label = if (waiting) Res.string.home_do_it_now else Res.string.home_do_it_today
            when (next) {
                is UpNextItem.Planned -> QuietSlab(label, { actions.onStart(next.name, next.config) })

                is UpNextItem.Flow -> QuietSlab(label, { actions.onStart(next.flow.name, next.flow.config) })

                is UpNextItem.Lift -> QuietSlab(
                    label,
                    { actions.onStartLift(next.programDay?.program?.key.takeUnless { next.resume }) },
                )

                is UpNextItem.SportDay -> Unit
            }
        }
        ThenTile(later)
    }
}

/** The one thing after what the day holds: "Then Sat · HIIT 30/30". Nothing with none. */
@Composable
internal fun ThenTile(later: List<UpNextItem>, modifier: Modifier = Modifier) {
    if (later.isEmpty()) return
    UpNextLater(later, modifier.padding(horizontal = Spacing.space16, vertical = Spacing.space12), count = 1)
}

/** On a day off, the one flow worth doing behind a quiet Start. */
@Composable
internal fun RestTile(actions: HomeActions, modifier: Modifier = Modifier) {
    val flow = restDayFlow
    SwatchTile(
        Fields.mobility,
        flow.name,
        modifier,
        caption = stringResource(Res.string.home_rest_move),
        detail = joined(listOfNotNull(workoutDescription(flow.config), flow.note)),
        art = { PoseSwatch(flow.poseRep) },
    ) { QuietSlab(Res.string.history_start, { actions.onStart(flow.name, flow.config) }) }
}

/** The sparring timer, on a BJJ day: what its rounds stand at, and the sheet that sets them. */
@Composable
internal fun SparringTile(setup: SparringSetup, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    SwatchTile(
        Fields.work,
        stringResource(Res.string.home_sparring),
        modifier,
        caption = stringResource(Res.string.home_sparring_caption),
        detail = swatchDetail(setup.config),
        onClick = onOpen,
        onClickLabel = stringResource(Res.string.home_sparring_set),
        art = { WorkoutSwatch(setup.config) },
    ) { QuietSlab(Res.string.home_sparring_set, onOpen) }
}

/** Something done today: its name over its kind and how long it ran, its bell asleep on it. Read as one row, done. */
@Composable
internal fun DoneTile(step: DoneStep, modifier: Modifier = Modifier) {
    val done = stringResource(Res.string.home_done_cd)
    val name = when (step) {
        is DoneStep.Workout -> step.name ?: workoutDescription(step.config)
        is DoneStep.Session -> step.title.ifBlank { stringResource(Res.string.history_lift_session) }
        is DoneStep.SportLogged -> sportTitle(step.sport)
    }
    val detail = when (step) {
        is DoneStep.Workout -> stringResource(
            when {
                step.config.activity == Activity.Mobility -> Res.string.history_kind_mobility
                step.config.isSparring -> Res.string.history_kind_sparring
                else -> Res.string.history_kind_conditioning
            },
        )

        is DoneStep.Session -> stringResource(Res.string.history_kind_strength)

        is DoneStep.SportLogged -> stringResource(Res.string.sport_counts)
    }
    val minutes = step.seconds.takeIf { it > 0 }?.let { minutesTrained(it) }
    val bell = (step as? DoneStep.Session)?.bellKg?.let(::BellBody) ?: LocalCoach.current
    SwatchTile(
        Fields.iron,
        name,
        modifier.semantics(mergeDescendants = true) { stateDescription = done },
        detail = joined(listOf(done, detail)),
        art = {
            StageStill(bell, minutes?.toString().orEmpty(), Modifier.matchParentSize(), asleep = true)
        },
    ) {
        minutes?.let {
            Text(
                stringResource(Res.string.home_minutes, it),
                style = BellcrushTheme.type.value,
                color = BellcrushTheme.palette.text,
            )
        }
    }
}

/** The stills of what the lead holds, to scan before Start; nothing for one with fewer than [MIN_FIGURES]. */
@Composable
internal fun FiguresTile(item: UpNextItem, modifier: Modifier = Modifier) {
    if (item.figures.size < MIN_FIGURES) return
    FigureStrip(item.stripFigures(), modifier.tile())
}

/** A strip of fewer stills than this is a stray picture or two, so none are shown. */
internal const val MIN_FIGURES = 2

/**
 * The stills of what the step holds, in order, each figure once: a flow's moves that are Lift's exercises, the
 * lifts of a program's day. None for a workout of intervals, a sport, or a free session.
 */
internal val UpNextItem.figures: List<ExerciseRep>
    get() = when (this) {
        is UpNextItem.Flow -> flow.moves.mapNotNull { it.rep }
        is UpNextItem.Lift -> programDay?.takeUnless { resume }?.blocks.orEmpty().mapNotNull { it.exercise.rep }
        is UpNextItem.Planned, is UpNextItem.SportDay -> emptyList()
    }.distinct()

/** [figures] with what each is called and how much of it there is, by the first the step has of it. */
@Composable
private fun UpNextItem.stripFigures(): List<StripFigure> = when (this) {
    is UpNextItem.Flow -> flow.moves.mapNotNull { move ->
        move.rep?.let { StripFigure(it, move.name, formatClock(move.seconds)) }
    }

    is UpNextItem.Lift -> programDay?.blocks.orEmpty().mapNotNull { block ->
        block.exercise.rep?.let {
            StripFigure(it, liftName(block.exercise, block.double), blockLine(block, withLoad = false))
        }
    }

    is UpNextItem.Planned, is UpNextItem.SportDay -> emptyList()
}.distinctBy { it.rep }

/** What a step's swatch is laid in, where its picture isn't a stage of its own. */
private val UpNextItem.swatch: Field get() = if (this is UpNextItem.SportDay) Fields.sport else Fields.mobility

/** A step's picture on the swatch at the start of its tile: its bell on its minutes, its work and rest, or a move. */
@Composable
private fun BoxScope.StepSwatch(item: UpNextItem, load: Load?) {
    when (item) {
        is UpNextItem.Lift -> StageStill(
            bellFor(load),
            item.stageMinutes?.toString().orEmpty(),
            Modifier.matchParentSize(),
            pair = load.isPair,
        )

        is UpNextItem.Planned ->
            if (item.config.isMobility) PoseSwatch(item.flow?.poseRep) else WorkoutSwatch(item.config)

        is UpNextItem.Flow -> PoseSwatch(item.flow.poseRep)

        is UpNextItem.SportDay ->
            Icon(BellcrushIcons.Sport, null, tint = Fields.sport.ink, modifier = Modifier.align(Alignment.Center))
    }
}
