package dev.justinsmith.lift.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.justinsmith.bellcrush.timer.WeekStanding
import dev.justinsmith.bellcrush.timer.WeightUnit
import dev.justinsmith.bellcrush.timer.formatCount
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.LocalWeightUnit
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.BellLine
import dev.justinsmith.bellcrush.ui.bell.BellRack
import dev.justinsmith.bellcrush.ui.bell.DropStage
import dev.justinsmith.bellcrush.ui.bell.FinishLights
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.bellcrush.ui.bell.Moment
import dev.justinsmith.bellcrush.ui.bell.RackBell
import dev.justinsmith.bellcrush.ui.bell.RackPlace
import dev.justinsmith.bellcrush.ui.bell.StageCaption
import dev.justinsmith.bellcrush.ui.bell.StageLight
import dev.justinsmith.bellcrush.ui.bell.StagePoster
import dev.justinsmith.bellcrush.ui.bell.StageShare
import dev.justinsmith.bellcrush.ui.tile
import dev.justinsmith.lift.domain.LiftSession
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.formatTabularWeight
import dev.justinsmith.lift.domain.tonnage
import dev.justinsmith.lift.session.resources.Res
import dev.justinsmith.lift.session.resources.next_sets_done
import dev.justinsmith.lift.session.resources.summary_done
import dev.justinsmith.lift.session.resources.summary_moved
import dev.justinsmith.lift.session.resources.summary_program_finished
import dev.justinsmith.lift.session.resources.summary_reps_done
import dev.justinsmith.lift.session.resources.summary_streak
import dev.justinsmith.lift.session.resources.summary_week_count
import dev.justinsmith.lift.session.resources.summary_week_of_goal
import dev.justinsmith.lift.session.resources.today_goal_met
import dev.justinsmith.lift.ui.field
import dev.justinsmith.lift.ui.programName
import dev.justinsmith.lift.ui.unitLabel
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToLong

/** The heaviest of what [this] was done with, whose colour the finish is in; null for one with no weight in it. */
internal val LiftSession.topLoad: Load?
    get() = sets.map { it.load }
        .filter { it is Load.Bell || it is Load.Bar || it is Load.Dumbbell }
        .maxByOrNull { it.movedKg }

/** The bell that lands on what a session came to: the heaviest in it, or the coach where none was. */
internal val LiftSession.bell: BellBody
    @Composable @ReadOnlyComposable
    get() = (topLoad as? Load.Bell)?.let { BellBody(it.kg) } ?: LocalCoach.current

/** The number a session is remembered by, as its stage has it: the weight moved, or its reps with none to move. */
internal fun LiftSession.stageFigure(unit: WeightUnit): String {
    val moved = tonnage(unit)
    return if (moved > 0) moved.roundToLong().toString() else reps.toString()
}

/** What the number a session is remembered by counts: "kg moved", or its reps. */
@Composable
internal fun LiftSession.stageUnit(): String = if (tonnage(LocalWeightUnit.current) > 0) {
    stringResource(Res.string.summary_moved, unitLabel())
} else {
    pluralStringResource(Res.plurals.summary_reps_done, reps)
}

/** What [SummaryPoster] stands on: the dark it ends in, with that bell's colour in it. */
internal val Finished.field: Field
    @Composable @ReadOnlyComposable
    get() = StageLight.night(session.bell).field

/**
 * What a finished session came to, on the stage it was done on: its sets lie there pressed to a bar each, the weight
 * moved (its reps, for a session with none to move) grows out of the last of them, and the heaviest bell in it comes
 * down on that, puts the lights out and goes to sleep ([DropStage]). Under it what the session was and what the bell
 * has to say of it.
 */
@Composable
internal fun SummaryPoster(
    finished: Finished,
    insets: PaddingValues,
    lights: FinishLights,
    modifier: Modifier = Modifier,
    beside: Boolean = false,
) {
    val session = finished.session
    val body = session.bell
    val field = finished.field
    val haptics = LocalHapticFeedback.current
    val firm = finished.records.isNotEmpty() || finished.week?.justMet == true
    val figure = session.stageFigure(LocalWeightUnit.current)
    val coach = LocalCoach.current
    val pile = remember(session, coach) { session.pile(coach, of = session.sets.size) }
    val said = movedLine(session)
    StagePoster(
        body,
        insets,
        stage = { head, room ->
            DropStage(
                body,
                figure,
                head,
                onLand = {
                    haptics.performHapticFeedback(
                        if (firm) HapticFeedbackType.LongPress else HapticFeedbackType.Confirm,
                    )
                },
                room.semantics { contentDescription = said },
                pile,
                lights,
            )
        },
        modifier,
        lights = lights.night,
        share = StageShare.FINISH,
        beside = beside,
        clear = Spacing.space8,
    ) {
        // They are the dark's: they come up as the lights go down.
        Column(Modifier.graphicsLayer { alpha = lights.night() }, Arrangement.spacedBy(Spacing.space12)) {
            StageCaption(
                session.title.ifBlank { stringResource(Res.string.summary_done) },
                field.ink,
                Modifier.fillMaxWidth(),
                session.stageUnit(),
            )
            val sets = session.sets.size
            BellLine(
                body.temper,
                Moment.Done,
                turn = finished.week?.count ?: 0,
                field.ink,
                of = pluralStringResource(Res.plurals.next_sets_done, sets, sets),
            )
            finished.lastDayOf?.let { program ->
                Text(
                    stringResource(Res.string.summary_program_finished, programName(program)),
                    style = BellcrushTheme.type.label,
                    color = field.ink,
                )
            }
        }
    }
}

/** The number the bell came down on, in words: "1,280 kg moved", or its reps. */
@Composable
internal fun movedLine(session: LiftSession): String {
    val moved = session.tonnage(LocalWeightUnit.current)
    return if (moved > 0) {
        "${formatTabularWeight(moved)} ${stringResource(Res.string.summary_moved, unitLabel())}"
    } else {
        "${formatCount(session.reps)} ${pluralStringResource(Res.plurals.summary_reps_done, session.reps)}"
    }
}

/** The week's days as bells, the session's own come down last, over where the week stands with it in. */
@Composable
internal fun SummaryWeek(finished: Finished, modifier: Modifier = Modifier) {
    val week = finished.week ?: return
    val body = finished.session.bell
    Column(
        modifier.fillMaxWidth().tile().padding(Spacing.space16),
        verticalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        BellRack(
            List(maxOf(week.count, week.goal ?: 0)) { day ->
                RackBell(body, if (day < week.count) RackPlace.Lifted else RackPlace.Ahead)
            },
            ink = BellcrushTheme.palette.text,
            lands = true,
        )
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(weekText(week), style = BellcrushTheme.type.label, color = BellcrushTheme.palette.text)
            if (week.streak > 1) {
                Text(
                    pluralStringResource(Res.plurals.summary_streak, week.streak, week.streak),
                    style = BellcrushTheme.type.label,
                    color = BellcrushTheme.palette.textDim,
                )
            }
        }
    }
}

/** "3 of 4 days this week", "Goal met this week", or with no goal set, the count. */
@Composable
private fun weekText(week: WeekStanding): String {
    val goal = week.goal
    return when {
        goal == null -> pluralStringResource(Res.plurals.summary_week_count, week.count, week.count)
        week.goalMet -> stringResource(Res.string.today_goal_met)
        else -> stringResource(Res.string.summary_week_of_goal, week.count, goal)
    }
}
