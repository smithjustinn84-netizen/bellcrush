package dev.justinsmith.lift.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import dev.justinsmith.bellcrush.platform.LiveHeartRateState
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.CountUp
import dev.justinsmith.bellcrush.ui.HeartBeatBadge
import dev.justinsmith.bellcrush.ui.LARGE_FONT_SCALE
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.TextScaleAtMost
import dev.justinsmith.bellcrush.ui.bell.Moment
import dev.justinsmith.bellcrush.ui.bell.Press
import dev.justinsmith.bellcrush.ui.bell.StagePile
import dev.justinsmith.lift.domain.BuiltInExercise
import dev.justinsmith.lift.domain.DensityPhase
import dev.justinsmith.lift.domain.DensityState
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.Side
import dev.justinsmith.lift.session.resources.Res
import dev.justinsmith.lift.session.resources.density_best
import dev.justinsmith.lift.session.resources.density_cap
import dev.justinsmith.lift.session.resources.density_go
import dev.justinsmith.lift.session.resources.density_round_done
import dev.justinsmith.lift.session.resources.density_rounds
import dev.justinsmith.lift.session.resources.density_stop_text
import dev.justinsmith.lift.session.resources.density_stop_title
import dev.justinsmith.lift.session.resources.emom_get_ready
import dev.justinsmith.lift.session.resources.summary_done
import dev.justinsmith.lift.ui.liftName
import dev.justinsmith.lift.ui.setLine
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * A density block, on the EMOM's stage ([TimedBlockScaffold]): its bell, two for a lift with one in each
 * hand, presses the whole cap flat while the rounds are done, rolling up under it beside the best to beat, a ghost
 * doing the lift ([BlockFigure]), and one big Round done. A haptic marks each change of phase and each round; the beeps
 * and the calls of the clock come from the session's timers.
 */
@Composable
fun DensityScreen(
    run: DensityRun,
    state: DensityState,
    onFinishRound: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    progress: () -> Float = { state.progress },
    heart: @Composable () -> Unit = {},
) {
    val over = state.phase == DensityPhase.Done
    val body = blockBell(run.load)
    // The rounds on the floor, with the room for as many as the best of the block before.
    val pile = StagePile(state.rounds, maxOf(run.best ?: 0, PILE_ROOM))
    val seconds = if (state.phase == DensityPhase.GetReady) countInSeconds else state.minutes * minuteSeconds
    val block = TimedBlock(
        scene = when (state.phase) {
            DensityPhase.GetReady -> blockScene(body, Press.Waiting, seconds, run.load, pile)
            DensityPhase.Work -> blockScene(body, Press.Down, seconds, run.load, pile)
            DensityPhase.Done -> blockScene(body, Press.Standing, 1, run.load, pile, state.rounds.toString())
        },
        says = when {
            state.phase == DensityPhase.GetReady -> Moment.Ready to state.minutes
            over -> Moment.Done to 0
            state.secondsLeft <= minuteSeconds -> Moment.Last to 0
            else -> Moment.Work to state.rounds
        },
        phaseWord = stringResource(
            when (state.phase) {
                DensityPhase.GetReady -> Res.string.emom_get_ready
                DensityPhase.Work -> Res.string.density_go
                DensityPhase.Done -> Res.string.summary_done
            },
        ),
        heading = stringResource(Res.string.density_cap, state.minutes),
        // A one-sided lift's side turns each round.
        task = taskWords(
            liftName(run.exercise, run.double),
            setLine(run.load, run.reps, run.sideOf(state.rounds + 1)),
        ),
        action = stringResource(Res.string.density_round_done),
        stopTitle = stringResource(Res.string.density_stop_title),
        stopText = stringResource(Res.string.density_stop_text),
        secondsLeft = state.secondsLeft,
        beat = state.phase to state.rounds,
        working = state.phase == DensityPhase.Work,
        over = over,
        came = pluralStringResource(Res.plurals.density_rounds, state.rounds, state.rounds),
    )
    TimedBlockScaffold(
        block,
        left = { (1f - progress()) * seconds },
        onFinishRound,
        onStop,
        modifier,
        heart,
        figure = { BlockFigure(run.exercise, run.double, still = over) },
        track = { Rounds(run, state) },
    )
}

/** The rounds a block's pile has room for before it packs down. */
private const val PILE_ROOM = 10

/** The rounds done, rolling up as each is, and at the other end the best of the block before to beat, "Best: 14". */
@Composable
private fun Rounds(run: DensityRun, state: DensityState) {
    val colors = BellcrushTheme.workout
    // Large as they are, they grow no further than large text begins, which keeps the two on one line.
    TextScaleAtMost(LARGE_FONT_SCALE) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
        ) {
            CountUp(
                state.rounds,
                pluralStringResource(Res.plurals.density_rounds, state.rounds, state.rounds),
                Modifier.alignByBaseline(),
            )
            run.best?.let {
                Text(
                    stringResource(Res.string.density_best, it),
                    Modifier.weight(1f).alignByBaseline(),
                    style = BellcrushTheme.type.section,
                    color = colors.onGround,
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}

@PreviewFormFactors
@Composable
private fun DensityScreenPreview() {
    BellcrushTheme {
        DensityScreen(
            DensityRun(
                BuiltInExercise.ArmorBuildingComplex,
                Load.Bell(kg = 24.0, double = true),
                reps = 1,
                minutes = 20,
                firstSide = Side.Left,
                startedAtMillis = 0,
                rounds = 9,
                best = 14,
            ),
            DensityState(DensityPhase.Work, secondsLeft = 545, rounds = 9, minutes = 20, progress = 0.55f),
            onFinishRound = {},
            onStop = {},
        )
    }
}

@PreviewFormFactors
@Composable
private fun DensityScreenHeartPreview() {
    BellcrushTheme {
        DensityScreen(
            DensityRun(
                BuiltInExercise.ArmorBuildingComplex,
                Load.Bell(kg = 24.0, double = true),
                reps = 1,
                minutes = 20,
                firstSide = Side.Left,
                startedAtMillis = 0,
                rounds = 9,
                best = 14,
            ),
            DensityState(DensityPhase.Work, secondsLeft = 545, rounds = 9, minutes = 20, progress = 0.55f),
            onFinishRound = {},
            onStop = {},
            heart = { HeartBeatBadge(LiveHeartRateState.Reading(bpm = 164)) },
        )
    }
}
