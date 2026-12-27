package dev.justinsmith.lift.session

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import dev.justinsmith.bellcrush.timer.formatClock
import dev.justinsmith.bellcrush.ui.AccentButton
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Motion
import dev.justinsmith.bellcrush.ui.RollingText
import dev.justinsmith.bellcrush.ui.SecondaryButton
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.lift.domain.HoldPhase
import dev.justinsmith.lift.domain.HoldState
import dev.justinsmith.lift.domain.Side
import dev.justinsmith.lift.session.resources.Res
import dev.justinsmith.lift.session.resources.common_joined
import dev.justinsmith.lift.session.resources.emom_get_ready
import dev.justinsmith.lift.session.resources.hold_hold
import dev.justinsmith.lift.session.resources.hold_other_side
import dev.justinsmith.lift.session.resources.hold_stop
import dev.justinsmith.lift.session.resources.hold_stop_note
import dev.justinsmith.lift.session.resources.hold_time_it
import dev.justinsmith.lift.session.resources.summary_done
import dev.justinsmith.lift.ui.exerciseName
import dev.justinsmith.lift.ui.sideName
import org.jetbrains.compose.resources.stringResource

/**
 * Time it, which counts a hold down for the length on the stage; after a one-sided hold's first side is timed, the
 * [otherSide] for the same length.
 */
@Composable
internal fun ColumnScope.TimeHold(otherSide: Side?, actions: SessionActions) {
    SecondaryButton(stringResource(Res.string.hold_time_it), actions.onTimeHold, Modifier.fillMaxWidth())
    otherSide?.let { side ->
        AccentButton(
            stringResource(Res.string.hold_other_side, sideName(side)),
            actions.onTimeHold,
            Modifier.fillMaxWidth(),
        )
    }
}

/** Once a timed hold is logged the sheet's work is done, as after Log set, unless it offers the other side. */
@Composable
internal fun CloseWhenTimed(timing: Boolean, offering: Boolean, hide: () -> Unit) {
    var wasTiming by remember { mutableStateOf(timing) }
    val close by rememberUpdatedState(hide)
    LaunchedEffect(timing) {
        if (wasTiming && !timing && !offering) close()
        wasTiming = timing
    }
}

/**
 * A hold counting down, in the workout's colours: amber through the count-in, red while held. The clock
 * rolls each second; a haptic marks each phase, the beeps come from the view model. Stop logs what was held.
 */
@Composable
internal fun HoldCountdown(run: HoldRun, state: HoldState, onStop: () -> Unit) {
    val colors = BellcrushTheme.workout
    val phaseColor = when (state.phase) {
        HoldPhase.GetReady -> colors.prep
        HoldPhase.Hold -> colors.work
        HoldPhase.Done -> colors.done
    }
    val color by animateColorAsState(phaseColor, tween(Motion.PHASE_CROSSFADE_MILLIS))
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(state.phase) { haptics.performHapticFeedback(HapticFeedbackType.Confirm) }
    Column(
        Modifier.fillMaxWidth().padding(vertical = Spacing.space16),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.space8),
    ) {
        Text(
            stringResource(
                when (state.phase) {
                    HoldPhase.GetReady -> Res.string.emom_get_ready
                    HoldPhase.Hold -> Res.string.hold_hold
                    HoldPhase.Done -> Res.string.summary_done
                },
            ),
            style = BellcrushTheme.type.stat,
            color = color,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        RollingText(
            formatClock(state.secondsLeft),
            rising = false,
            style = BellcrushTheme.type.display,
            color = BellcrushTheme.palette.text,
        )
        val set = run.set
        Text(
            if (set.exercise.sided(set.doubled)) {
                stringResource(Res.string.common_joined, exerciseName(set.exercise), sideName(set.side))
            } else {
                exerciseName(set.exercise)
            },
            style = BellcrushTheme.type.label,
            color = BellcrushTheme.palette.textDim,
        )
        SecondaryButton(
            stringResource(Res.string.hold_stop),
            onStop,
            Modifier.fillMaxWidth().padding(top = Spacing.space16),
        )
        Text(
            stringResource(Res.string.hold_stop_note),
            style = BellcrushTheme.type.meta,
            color = BellcrushTheme.palette.textDim,
        )
    }
}
