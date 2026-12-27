package dev.justinsmith.lift.session

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import dev.justinsmith.bellcrush.platform.LiveHeartRateState
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.HeartBeatBadge
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.bell.Moment
import dev.justinsmith.bellcrush.ui.bell.Press
import dev.justinsmith.bellcrush.ui.bell.StagePile
import dev.justinsmith.bellcrush.ui.bell.StageScene
import dev.justinsmith.lift.domain.BuiltInExercise
import dev.justinsmith.lift.domain.EmomClock
import dev.justinsmith.lift.domain.EmomPhase
import dev.justinsmith.lift.domain.EmomState
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.Side
import dev.justinsmith.lift.session.resources.Res
import dev.justinsmith.lift.session.resources.emom_get_ready
import dev.justinsmith.lift.session.resources.emom_minute
import dev.justinsmith.lift.session.resources.emom_minutes_done
import dev.justinsmith.lift.session.resources.emom_rest
import dev.justinsmith.lift.session.resources.emom_set_done
import dev.justinsmith.lift.session.resources.emom_stop_text
import dev.justinsmith.lift.session.resources.emom_stop_title
import dev.justinsmith.lift.session.resources.emom_work
import dev.justinsmith.lift.session.resources.summary_done
import dev.justinsmith.lift.ui.liftName
import dev.justinsmith.lift.ui.setLine
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * An EMOM on the workout's stage ([TimedBlockScaffold]): the bell it is done with waits out the count-in, presses the
 * minute flat until its set is done, then sleeps while what is left of it runs, the next set shown as next. The minutes
 * behind it are the bars it stands on ([StagePile]), and the lifter does the lift ([BlockFigure]), the one every minute
 * is. A haptic marks each change; the beeps come from the view model. As the last minute's set is done
 * the EMOM is landed, and the beat is the firmer one. [heart] is the live heart rate, by the phase while a sensor is in
 * use.
 */
@Composable
fun EmomScreen(
    run: EmomRun,
    state: EmomState,
    onFinishSet: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    progress: () -> Float = { state.minuteProgress },
    heart: @Composable () -> Unit = {},
) {
    val over = state.phase == EmomPhase.Done
    val seconds = if (state.phase == EmomPhase.GetReady) countInSeconds else minuteSeconds
    val block = TimedBlock(
        scene = emomScene(run, state),
        says = emomSays(state),
        phaseWord = stringResource(
            when (state.phase) {
                EmomPhase.GetReady -> Res.string.emom_get_ready
                EmomPhase.Work -> Res.string.emom_work
                EmomPhase.Rest -> Res.string.emom_rest
                EmomPhase.Done -> Res.string.summary_done
            },
        ),
        heading = stringResource(Res.string.emom_minute, state.minute, state.minutes),
        task = taskWords(
            liftName(run.exercise, run.double),
            setLine(run.load, run.reps, run.sideOf(state.minute)),
            next = state.phase == EmomPhase.Rest,
        ),
        action = stringResource(Res.string.emom_set_done),
        stopTitle = stringResource(Res.string.emom_stop_title),
        stopText = stringResource(Res.string.emom_stop_text),
        secondsLeft = state.secondsLeft,
        beat = state.phase to state.minute,
        working = state.phase == EmomPhase.Work,
        over = over,
        landed = state.phase == EmomPhase.Rest && state.minute == state.minutes,
        came = pluralStringResource(Res.plurals.emom_minutes_done, state.minutes, state.minutes),
    )
    TimedBlockScaffold(
        block,
        left = { (1f - progress()) * seconds },
        onFinishSet,
        onStop,
        modifier,
        heart,
        figure = { BlockFigure(run.exercise, run.double, still = over) },
    )
}

/** What the minute does to the number: its set presses it flat, and the rest of the minute lets it rise. */
@Composable
private fun emomScene(run: EmomRun, state: EmomState): StageScene {
    val body = blockBell(run.load)
    // What is left as the set is done is how long this rest is.
    val rest = remember(state.phase, state.minute) { state.secondsLeft }
    // A minute is behind once its set is: its bar comes off the number as Set done is tapped.
    val behind = if (state.phase == EmomPhase.Rest || state.phase == EmomPhase.Done) state.minute else state.minute - 1
    val pile = StagePile(behind, state.minutes, fresh = state.phase == EmomPhase.Rest)
    return when (state.phase) {
        EmomPhase.GetReady -> blockScene(body, Press.Waiting, countInSeconds, run.load, pile)
        EmomPhase.Work -> blockScene(body, Press.Down, minuteSeconds, run.load, pile)
        EmomPhase.Rest -> blockScene(body, Press.Up, maxOf(rest, state.secondsLeft), run.load, pile)
        EmomPhase.Done -> blockScene(body, Press.Standing, 1, run.load, pile, state.minutes.toString())
    }
}

private fun emomSays(state: EmomState): Pair<Moment, Int> = when (state.phase) {
    EmomPhase.GetReady -> Moment.Ready to state.minutes
    EmomPhase.Work -> if (state.minute == state.minutes) Moment.Last to 0 else Moment.Work to state.minute - 1
    EmomPhase.Rest -> Moment.ShortRest to state.minute - 1
    EmomPhase.Done -> Moment.Done to 0
}

/** What a timed block's time runs over: the seconds of its count-in, and of a minute. */
internal val countInSeconds: Int = (EmomClock.COUNT_IN_MILLIS / EmomClock.SECOND_MILLIS).toInt()
internal val minuteSeconds: Int = (EmomClock.MINUTE_MILLIS / EmomClock.SECOND_MILLIS).toInt()

@PreviewFormFactors
@Composable
private fun EmomScreenPreview() {
    BellcrushTheme {
        EmomScreen(
            EmomRun(
                BuiltInExercise.TwoHandSwing,
                Load.Bell(kg = 24.0),
                reps = 10,
                minutes = 10,
                firstSide = Side.Left,
                startedAtMillis = 0,
            ),
            EmomState(EmomPhase.Work, minute = 3, minutes = 10, secondsLeft = 45, minuteProgress = 0.25f),
            onFinishSet = {},
            onStop = {},
        )
    }
}

@PreviewFormFactors
@Composable
private fun EmomScreenHeartPreview() {
    BellcrushTheme {
        EmomScreen(
            EmomRun(
                BuiltInExercise.TwoHandSwing,
                Load.Bell(kg = 24.0),
                reps = 10,
                minutes = 10,
                firstSide = Side.Left,
                startedAtMillis = 0,
            ),
            EmomState(EmomPhase.Work, minute = 3, minutes = 10, secondsLeft = 45, minuteProgress = 0.25f),
            onFinishSet = {},
            onStop = {},
            heart = { HeartBeatBadge(LiveHeartRateState.Reading(bpm = 156)) },
        )
    }
}

@PreviewFormFactors
@Composable
private fun EmomScreenRestPreview() {
    BellcrushTheme {
        EmomScreen(
            EmomRun(
                BuiltInExercise.Press,
                Load.Bell(kg = 16.0),
                reps = 5,
                minutes = 10,
                firstSide = Side.Left,
                startedAtMillis = 0,
            ),
            EmomState(EmomPhase.Rest, minute = 6, minutes = 10, secondsLeft = 12, minuteProgress = 0.8f),
            onFinishSet = {},
            onStop = {},
        )
    }
}
