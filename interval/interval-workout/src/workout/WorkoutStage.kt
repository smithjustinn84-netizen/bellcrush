package dev.justinsmith.bellcrush.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import dev.justinsmith.bellcrush.timer.Course
import dev.justinsmith.bellcrush.timer.IntervalConfig
import dev.justinsmith.bellcrush.timer.Phase
import dev.justinsmith.bellcrush.timer.WorkoutEngine
import dev.justinsmith.bellcrush.timer.WorkoutState
import dev.justinsmith.bellcrush.timer.isSparring
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.LARGE_FONT_SCALE
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.TextScaleAtMost
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.BellLine
import dev.justinsmith.bellcrush.ui.bell.CrushStage
import dev.justinsmith.bellcrush.ui.bell.Moment
import dev.justinsmith.bellcrush.ui.bell.Press
import dev.justinsmith.bellcrush.ui.bell.StageLight
import dev.justinsmith.bellcrush.ui.bell.StagePile
import dev.justinsmith.bellcrush.ui.bell.StageScene
import dev.justinsmith.bellcrush.ui.bell.heldToSecond
import dev.justinsmith.bellcrush.ui.bell.restMoment
import dev.justinsmith.bellcrush.ui.bell.saidStyle
import dev.justinsmith.bellcrush.workout.resources.Res
import dev.justinsmith.bellcrush.workout.resources.workout_add_time_cd
import dev.justinsmith.bellcrush.workout.resources.workout_end_cd
import org.jetbrains.compose.resources.stringResource

// The running workout as a stage: the user's bell standing on the time that is left, and what it has to say about it
// under the floor.

/** How far down the page the workout's bars were left, in pixels: the finish picks them up from there. */
@Stable
internal class StageFloor {
    var down by mutableFloatStateOf(0f)
}

/** The bell that coaches this workout. */
internal val WorkoutUiState.bell: BellBody get() = BellBody(bellKg)

/** What the time does to the number: work presses it flat, a rest lets it rise under a sleeping bell. */
internal val WorkoutUiState.scene: StageScene
    get() {
        val body = bell
        val press = when (phase) {
            Phase.Work, Phase.WarmUp, Phase.CoolDown -> Press.Down
            Phase.Rest, Phase.SetRest -> Press.Up
            Phase.Prep, Phase.Done -> Press.Waiting
        }
        val light = if (press == Press.Down) StageLight.day(body) else StageLight.night(body)
        return StageScene(body, press, intervalSeconds.coerceAtLeast(1), light, pile = pile)
    }

/**
 * What is behind it on the floor: every round a bar once its work is done, a set of them one where there are too many;
 * a flow's moves; and in a time cap the rounds tapped off, against its best.
 */
internal val WorkoutUiState.pile: StagePile
    get() {
        if (flow != null) return StagePile(flow.done, flow.of)
        val course = Course.of(config)
        val now = course.indexOfFirst { it.phase == phase && it.block == block && it.set == set && it.round == round }
        // The round just done comes off the number that its rest, or the next round, starts with.
        val fresh = course.getOrNull(now - 1)?.phase == Phase.Work
        if (!config.hasCap) return StagePile(completedRounds, rounds, fresh, each = setRounds)
        val timed = course.filter {
            it.phase == Phase.Work
        }.take(completedRounds).count { !config.blocks[it.block].capped }
        return StagePile(timed + capRounds, maxOf(cap?.best ?: 0, CAP_ROOM))
    }

/** The rounds a time cap's pile has room for before it packs down. */
private const val CAP_ROOM = 10

/** What the bell has something to say about now, and how many times that has come round. */
internal val WorkoutUiState.moment: Pair<Moment, Int>
    get() = when {
        paused -> Moment.Held to completedRounds
        phase == Phase.Work && next == NextUp.LastRound && completedRounds > 0 -> Moment.Last to 0
        phase == Phase.Work -> Moment.Work to completedRounds
        phase == Phase.Rest -> restMoment(intervalSeconds) to completedRounds - 1
        phase == Phase.SetRest -> Moment.LongRest to completedRounds
        phase == Phase.WarmUp || phase == Phase.CoolDown -> Moment.Work to 1
        else -> Moment.Ready to config.rounds
    }

/** Seconds left as the stage draws them, of the share that is left ([progress]). */
internal fun stageSecondsLeft(state: WorkoutUiState, progress: Float): Float =
    heldToSecond(progress * state.intervalSeconds, state.secondsLeft).coerceAtMost(state.intervalSeconds.toFloat())

/**
 * The stage in all the room it is given, the clock said as words for whoever can't see it, with End and the ten seconds
 * more among its actions: those are drawn only when they are likely to be wanted.
 */
@Composable
internal fun WorkoutStage(
    state: WorkoutUiState,
    progress: () -> Float,
    night: () -> Float,
    head: Dp,
    modifier: Modifier = Modifier,
    actions: WorkoutActions? = null,
    floor: StageFloor? = null,
) {
    val end = stringResource(Res.string.workout_end_cd)
    val more = stringResource(Res.string.workout_add_time_cd)
    val now by rememberUpdatedState(state)
    val source by rememberUpdatedState(progress)
    Box(modifier.onGloballyPositioned { floor?.down = it.boundsInRoot().bottom }) {
        CrushStage(
            state.scene,
            secondsLeft = remember { { stageSecondsLeft(now, source()) } },
            running = state.running,
            night = night,
            head = head,
            modifier = Modifier.fillMaxSize(),
        )
        Spacer(
            Modifier.fillMaxSize().clearAndSetSemantics {
                text = AnnotatedString(state.clock)
                actions?.let {
                    customActions = listOfNotNull(
                        CustomAccessibilityAction(end) { it.onEnd().let { true } },
                        CustomAccessibilityAction(more) { it.onAddTime().let { true } }.takeIf { _ -> state.takesTime },
                    )
                }
            },
        )
    }
}

/**
 * Under the floor: what the bell says, as the page's headline; what the phase is and where the workout stands; and what
 * is next, with the [asides] at its end. The headline keeps two lines' room, so the floor never moves.
 */
@Composable
internal fun StageWords(state: WorkoutUiState, asides: @Composable RowScope.() -> Unit, modifier: Modifier = Modifier) {
    val sparring = state.config.isSparring
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.space8, Alignment.Bottom)) {
        TextScaleAtMost(LARGE_FONT_SCALE) {
            if (sparring) {
                PhaseName(stringResource(phaseWord(state)), alone = true)
            } else {
                val (moment, turn) = state.moment
                BellLine(state.bell.temper, moment, turn, BellcrushTheme.workout.onGround, lines = 2)
            }
        }
        WhereItStands(state, stringResource(phaseWord(state)).takeUnless { sparring }, asides)
    }
}

/** Where the workout stands over what is next, and at their end the [asides]: as tall with those as without. */
@Composable
internal fun WhereItStands(state: WorkoutUiState, phase: String?, asides: @Composable RowScope.() -> Unit) = Row(
    Modifier.fillMaxWidth().heightIn(min = Sizes.pillHeight),
    horizontalArrangement = Arrangement.spacedBy(Spacing.space8),
    verticalAlignment = Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.space4)) {
        StatusLine(state, phase)
        if (!state.paused) {
            // Its line is kept with nothing next, so the floor doesn't move; there is only nothing to read out.
            val next = nextText(state)
            val said = if (next.isEmpty()) Modifier.clearAndSetSemantics {} else Modifier
            Text(next, said, style = BellcrushTheme.type.meta, color = BellcrushTheme.workout.onGroundDim)
        }
    }
    asides()
}

/** What the phase is and where the workout stands: "Work Round 1 of 8 · 5:33 left", on two lines in large text. */
@Composable
internal fun StatusLine(state: WorkoutUiState, phase: String?) = FlowRow(
    horizontalArrangement = Arrangement.spacedBy(Spacing.space8),
) {
    phase?.let { PhaseName(it, modifier = Modifier.alignByBaseline()) }
    RoundStatus(state, Modifier.alignByBaseline())
}

/** "Work", said aloud as it changes: at the head of the line, or [alone] as the headline of a workout with no bell. */
@Composable
private fun PhaseName(name: String, modifier: Modifier = Modifier, alone: Boolean = false) = Text(
    name,
    modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    style = if (alone) saidStyle() else BellcrushTheme.type.section,
    color = BellcrushTheme.workout.onGround,
)

/** [previewWork]'s workout [into] its phase by so many milliseconds, [phases] on from the first work. */
private fun previewAt(phases: Int, into: Long): WorkoutState {
    val start = generateSequence(WorkoutEngine.advance(WorkoutEngine.start(IntervalConfig()).state).state) {
        WorkoutEngine.advance(it).state
    }.elementAt(phases)
    return WorkoutEngine.tick(start, into).state
}

@PreviewFormFactors
@Composable
private fun StageStartPreview() = previewAt(phases = 2, into = 0).let {
    WorkoutPreview(it.toUiState(running = true), it.progress)
}

@PreviewFormFactors
@Composable
private fun StageLandingPreview() = previewAt(phases = 2, into = 26_700).let {
    WorkoutPreview(it.toUiState(running = true).copy(bellKg = 24.0), it.progress)
}

@PreviewFormFactors
@Composable
private fun StageRestPreview() = previewAt(phases = 3, into = 5_600).let {
    WorkoutPreview(it.toUiState(running = true), it.progress)
}

@PreviewFormFactors
@Composable
private fun StageHeldPreview() = previewAt(phases = 4, into = 11_600).let {
    WorkoutPreview(it.toUiState(running = false).copy(bellKg = 48.0), it.progress)
}
