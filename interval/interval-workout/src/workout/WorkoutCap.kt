package dev.justinsmith.bellcrush.workout

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.style.TextAlign
import dev.justinsmith.bellcrush.timer.MILLIS_PER_SECOND
import dev.justinsmith.bellcrush.timer.SECONDS_PER_MINUTE
import dev.justinsmith.bellcrush.timer.formatClock
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.BesideOrUnder
import dev.justinsmith.bellcrush.ui.Corners
import dev.justinsmith.bellcrush.ui.CountUp
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.IntervalSizes
import dev.justinsmith.bellcrush.ui.Opacity
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.bellcrush.ui.surfaceButton
import dev.justinsmith.bellcrush.workout.resources.Res
import dev.justinsmith.bellcrush.workout.resources.workout_cap_best
import dev.justinsmith.bellcrush.workout.resources.workout_cap_pace
import dev.justinsmith.bellcrush.workout.resources.workout_cap_round_time
import dev.justinsmith.bellcrush.workout.resources.workout_cap_rounds
import dev.justinsmith.bellcrush.workout.resources.workout_round_done
import dev.justinsmith.bellcrush.workout.resources.workout_summary_cap
import dev.justinsmith.bellcrush.workout.resources.workout_summary_cap_best
import dev.justinsmith.bellcrush.workout.resources.workout_summary_cap_pace
import dev.justinsmith.bellcrush.workout.resources.workout_undo_round
import dev.justinsmith.bellcrush.workout.resources.workout_undo_round_cd
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

// A time cap on the workout screen: the rounds done in it, rolling up as each is tapped, the best of the same workout
// under them and the pace of the rounds so far, then one big Round done. Undo stands where Back does, which a cap
// has none of.

/**
 * The rounds done in the cap, "14 rounds", its number as tall as a round's is and rolling up as one is done
 * ([CountUp]); beside it the best counted before, "Best: 15", and how long the round under way has run and the average
 * round, "This round 1:12 · 1:25 a round". One under the other where [stacked].
 */
@Composable
internal fun CapTally(cap: CapNow, modifier: Modifier = Modifier, stacked: Boolean = false) {
    BesideOrUnder(
        main = {
            CountUp(cap.rounds, pluralStringResource(Res.plurals.workout_cap_rounds, cap.rounds, cap.rounds))
        },
        trailing = {
            val align = if (stacked) Alignment.Start else Alignment.End
            Column(horizontalAlignment = align, verticalArrangement = Arrangement.spacedBy(Spacing.space4)) {
                cap.best?.let { best ->
                    Text(
                        stringResource(Res.string.workout_cap_best, best),
                        style = BellcrushTheme.type.section,
                        color = BellcrushTheme.workout.onGround,
                    )
                }
                capPaceText(cap)?.let { pace ->
                    Text(
                        pace,
                        style = BellcrushTheme.type.meta,
                        color = BellcrushTheme.workout.onGroundDim,
                        textAlign = if (stacked) TextAlign.Start else TextAlign.End,
                    )
                }
            }
        },
        gap = Spacing.space4,
        modifier = modifier,
        under = stacked || isLargeText(),
    )
}

/** "This round 1:12 · 1:25 a round", or the round's time alone before the first is done; null outside the work. */
@Composable
private fun capPaceText(cap: CapNow): String? {
    val round = cap.roundSeconds ?: return null
    val pace = cap.paceSeconds
    return if (pace == null) {
        stringResource(Res.string.workout_cap_round_time, formatClock(round))
    } else {
        stringResource(Res.string.workout_cap_pace, formatClock(round), formatClock(pace))
    }
}

/**
 * The cap's one big target, the [field]'s slab of ink: a round is done. Live only in the cap's
 * work while the timer runs; it answers with a confirming tap under the thumb.
 */
@Composable
internal fun RoundDoneButton(
    state: WorkoutUiState,
    field: Field,
    onFinishRound: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val live = state.cap?.live == true && state.running
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .heightIn(min = IntervalSizes.roundDone)
            .surfaceButton(
                interaction,
                Corners.control,
                if (live) field.ink else field.ink.copy(alpha = Opacity.DISABLED),
                onFinishRound,
                enabled = live,
                haptic = HapticFeedbackType.Confirm,
            )
            .padding(horizontal = Spacing.space12, vertical = Spacing.space8),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            stringResource(Res.string.workout_round_done),
            style = BellcrushTheme.type.headline,
            color = field.onInk,
        )
    }
}

/** Takes back the last round done in the cap, a tap by mistake; in Back's place, which a cap has none of. */
@Composable
internal fun UndoRoundButton(onUndo: () -> Unit, modifier: Modifier = Modifier) {
    BigButton(
        stringResource(Res.string.workout_undo_round),
        onUndo,
        modifier,
        description = stringResource(Res.string.workout_undo_round_cd),
        haptic = HapticFeedbackType.SegmentTick,
    )
}

/**
 * A workout of time caps: each cap's rounds in its minutes, "14 rounds in 20 min" ("New best: 15 rounds in 20 min"
 * when it beats every one before), with its pace under it, "1:25 a round · fastest 1:10 · slowest 1:41".
 */
@Composable
internal fun CapSummaryLines(state: WorkoutUiState, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.space4)) {
        state.caps.forEach { result ->
            val score = result.score
            val minutes = score.capSeconds / SECONDS_PER_MINUTE
            Text(
                when {
                    // Ended before the cap was up: its rounds, not a claim on its minutes.
                    state.ended -> pluralStringResource(Res.plurals.workout_cap_rounds, score.rounds, score.rounds)

                    result.newBest ->
                        pluralStringResource(Res.plurals.workout_summary_cap_best, score.rounds, score.rounds, minutes)

                    else -> pluralStringResource(Res.plurals.workout_summary_cap, score.rounds, score.rounds, minutes)
                },
                style = BellcrushTheme.type.section,
                color = BellcrushTheme.workout.onGround,
            )
            val pace = score.paceMillis
            val fastest = score.fastestMillis
            val slowest = score.slowestMillis
            if (pace != null && fastest != null && slowest != null) {
                Text(
                    stringResource(
                        Res.string.workout_summary_cap_pace,
                        formatClock((pace / MILLIS_PER_SECOND).toInt()),
                        formatClock((fastest / MILLIS_PER_SECOND).toInt()),
                        formatClock((slowest / MILLIS_PER_SECOND).toInt()),
                    ),
                    style = BellcrushTheme.type.meta,
                    color = BellcrushTheme.workout.onGround,
                )
            }
        }
    }
}
